package com.reiux.moonpair.service

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.bluetooth.AncMode
import com.reiux.moonpair.bluetooth.GainLevel
import com.reiux.moonpair.bluetooth.MoondropDeviceState
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.SquiglinkEqParser
import com.reiux.moonpair.bluetooth.UsbGainStyle
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.PerAppProfileRule
import com.reiux.moonpair.usb.UsbEchoAClient

/**
 * Zero-flicker, playback-aware & device-scoped scene automation monitor.
 *
 * Design guarantees:
 *  - Opt-in (`perAppProfilesEnabled` or `voiceCallAutoSceneEnabled` or `onConnectScenes`)
 *  - Zero extra permissions for Voice Call detection (`AudioManager.mode` / `activePlaybackConfigurations`)
 *  - Playback Grace-Hold prevents ANC/EQ flicker when multitasking while audio keeps playing
 *  - RAM-only live PEQ switching (`persistToCache = false`) so USB DAC flash is never worn
 *  - Full multi-field revert snapshot restores ANC, EQ, BT Gain/Spatial/Bass/LED, and USB Amp/Gain/Filter/Mic
 */
object PerAppProfileMonitor {

    private const val POLL_INTERVAL_MS = 1800L
    private const val DEBOUNCE_MS = 2200L
    private const val INITIAL_LOOKBACK_MS = 30 * 60_000L
    private const val LAUNCHER_CACHE_TTL_MS = 60_000L

    private var cachedLauncherPackages: Set<String> = emptySet()
    private var launcherCacheLoadedAtMs: Long = 0L

    @Volatile
    private var threadStarted = false

    private val monitorThread: HandlerThread by lazy {
        threadStarted = true
        HandlerThread("MoonPair-PerAppMonitor").apply { start() }
    }

    private val handler: Handler by lazy {
        Handler(monitorThread.looper)
    }

    private var appContext: Context? = null
    private var running = false
    private var screenInteractive = true

    private var lastObservedPkg: String? = null
    private var candidatePkg: String? = null
    private var candidateSinceMs: Long = 0L
    private var activeAppliedRule: PerAppProfileRule? = null
    private var lastConnectedMac: String? = null
    private var lastOnConnectAppliedMac: String? = null

    // Multi-field snapshots for Revert-on-Exit & Voice Call Auto-Scene
    private var ruleRevertSnapshot: SceneRevertSnapshot? = null
    private var voiceCallSceneActive: Boolean = false
    private var voiceCallRevertSnapshot: SceneRevertSnapshot? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            handler.post {
                when (action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        screenInteractive = false
                        handler.removeCallbacks(pollRunnable)
                    }
                    Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                        screenInteractive = true
                        if (running) {
                            handler.removeCallbacks(pollRunnable)
                            handler.postDelayed(pollRunnable, 800L)
                        }
                    }
                }
            }
        }
    }

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (!running || !screenInteractive) return
            val ctx = appContext ?: return
            try {
                tick(ctx)
            } catch (_: Throwable) {
            }
            if (running && screenInteractive) {
                handler.postDelayed(this, POLL_INTERVAL_MS)
            }
        }
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun start(context: Context) {
        val ctx = context.applicationContext
        handler.post { startInternal(ctx) }
    }

    private fun startInternal(ctx: Context) {
        appContext = ctx
        if (running) {
            handler.removeCallbacks(pollRunnable)
            if (screenInteractive) handler.postDelayed(pollRunnable, 500L)
            return
        }
        running = true
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        screenInteractive = pm?.isInteractive ?: true
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        try {
            ContextCompat.registerReceiver(ctx, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        } catch (_: Throwable) {
        }
        if (screenInteractive) {
            handler.postDelayed(pollRunnable, 1200L)
        }
    }

    fun stop() {
        if (!threadStarted) return
        handler.post { stopInternal() }
    }

    private fun stopInternal() {
        running = false
        handler.removeCallbacks(pollRunnable)
        val ctx = appContext
        if (ctx != null) {
            try {
                ctx.unregisterReceiver(screenReceiver)
            } catch (_: Throwable) {
            }
        }
        restorePendingRevertIfConnected(ctx)
        resetTrackingState()
    }

    private fun restorePendingRevertIfConnected(context: Context?) {
        if (context == null || !MoondropStateStore.state.value.isConnected) return
        if (voiceCallSceneActive) {
            voiceCallRevertSnapshot?.let { restoreSnapshot(context, it, overrideRule = null) }
            voiceCallSceneActive = false
            voiceCallRevertSnapshot = null
        }
        val active = activeAppliedRule
        if (active != null && active.revertOnExit) {
            ruleRevertSnapshot?.let { restoreSnapshot(context, it, overrideRule = null) }
        }
    }

    private fun resetTrackingState() {
        activeAppliedRule = null
        ruleRevertSnapshot = null
        voiceCallSceneActive = false
        voiceCallRevertSnapshot = null
        candidatePkg = null
        candidateSinceMs = 0L
        lastObservedPkg = null
        lastConnectedMac = null
    }

    internal fun shouldIgnoreForegroundPackage(
        fgPkg: String,
        ownPkg: String,
        launcherPackages: Set<String>,
        configuredRulePackages: Set<String>,
    ): Boolean {
        if (fgPkg == ownPkg || fgPkg == "com.android.systemui") return true
        if (fgPkg in configuredRulePackages) return false
        return fgPkg in launcherPackages
    }

    private fun resolveLauncherPackages(context: Context, nowMs: Long): Set<String> {
        if (launcherCacheLoadedAtMs != 0L && nowMs - launcherCacheLoadedAtMs < LAUNCHER_CACHE_TTL_MS) {
            return cachedLauncherPackages
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val pkgs = try {
            context.packageManager
                .queryIntentActivities(homeIntent, 0)
                .mapNotNull { it.activityInfo?.packageName?.takeIf(String::isNotBlank) }
                .toSet()
        } catch (_: Throwable) {
            cachedLauncherPackages
        }
        cachedLauncherPackages = pkgs
        launcherCacheLoadedAtMs = nowMs
        return pkgs
    }

    private fun detectAudioPlaybackState(context: Context): Pair<Boolean, Boolean> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return (false to false)
        var isVoiceCall = am.mode == AudioManager.MODE_IN_COMMUNICATION || am.mode == AudioManager.MODE_IN_CALL
        var isMediaPlaying = am.isMusicActive
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val configs = am.activePlaybackConfigurations
                for (cfg in configs) {
                    val usage = cfg.audioAttributes.usage
                    if (usage == AudioAttributes.USAGE_VOICE_COMMUNICATION ||
                        usage == AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING
                    ) {
                        isVoiceCall = true
                    } else if (usage == AudioAttributes.USAGE_MEDIA || usage == AudioAttributes.USAGE_GAME) {
                        isMediaPlaying = true
                    }
                }
            } catch (_: Throwable) {
            }
        }
        return isMediaPlaying to isVoiceCall
    }

    private fun activeDeviceKeyFor(state: MoondropDeviceState): String =
        if (state.isUsbDevice) UsbEchoAClient.currentStableDacKey() ?: state.macAddress else state.macAddress

    private fun tick(context: Context) {
        val settings = AppPreferences.settings.value
        val state = MoondropStateStore.state.value
        if (!state.isConnected) {
            resetTrackingState()
            lastOnConnectAppliedMac = null
            return
        }
        // Wait for USB initial hardware status load before firing on-connect scenes or snapshots.
        if (state.isUsbDevice && !UsbEchoAClient.isInitialStatusReady()) {
            return
        }
        val currentMac = state.macAddress
        val deviceKey = activeDeviceKeyFor(state)
        if (lastConnectedMac != null && lastConnectedMac != currentMac) {
            resetTrackingState()
        }
        lastConnectedMac = currentMac

        // On-Connect Default Scene (runs once per device connection session)
        if (lastOnConnectAppliedMac != currentMac) {
            lastOnConnectAppliedMac = currentMac
            settings.onConnectScenes[deviceKey]?.let { onConnect ->
                applyOnConnectScene(context, state, onConnect)
            }
        }

        val (isMediaPlaying, isVoiceCall) = detectAudioPlaybackState(context)

        // Voice Call auto-scene can run even without Usage Access permission!
        val voiceEnabled = settings.voiceCallAutoSceneEnabled
        val perAppActive = settings.perAppProfilesEnabled && settings.perAppRules.isNotEmpty() && hasUsageStatsPermission(context)

        if (!voiceEnabled && !perAppActive) {
            restorePendingRevertIfConnected(context)
            activeAppliedRule = null
            ruleRevertSnapshot = null
            return
        }

        var stablePkg: String? = lastObservedPkg
        if (perAppActive) {
            val fgPkg = queryForegroundPackage(context)
            if (fgPkg != null) {
                val now = SystemClock.elapsedRealtime()
                val configuredRulePackages = settings.perAppRules.mapTo(HashSet()) { it.packageName }
                val launcherPackages = resolveLauncherPackages(context, now)
                if (!shouldIgnoreForegroundPackage(fgPkg, context.packageName, launcherPackages, configuredRulePackages)) {
                    if (fgPkg != candidatePkg) {
                        candidatePkg = fgPkg
                        candidateSinceMs = now
                    } else if (now - candidateSinceMs >= DEBOUNCE_MS) {
                        lastObservedPkg = fgPkg
                        stablePkg = fgPkg
                    }
                }
            }
        } else {
            stablePkg = null
        }

        val activeRigId = if (state.isUsbDevice) settings.activeRigIdByDac[deviceKey] else null
        val decision = SceneAutomationEngine.evaluateTransition(
            foregroundPackage = stablePkg,
            rules = if (perAppActive) settings.perAppRules else emptyList(),
            activeDeviceKey = deviceKey,
            activeRigId = activeRigId,
            activeAppliedRule = activeAppliedRule,
            voiceCallAutoSceneEnabled = voiceEnabled,
            isVoiceCallActive = isVoiceCall,
            isVoiceCallSceneActive = voiceCallSceneActive,
            playbackGraceHoldEnabled = settings.playbackGraceHoldEnabled,
            isMediaAudioPlaying = isMediaPlaying,
        )

        when (decision.type) {
            SceneDecisionType.APPLY_VOICE_CALL -> {
                voiceCallRevertSnapshot = captureSnapshot(state)
                voiceCallSceneActive = true
                applyVoiceCallScene(context, state)
            }
            SceneDecisionType.REVERT_VOICE_CALL -> {
                voiceCallRevertSnapshot?.let { restoreSnapshot(context, it, overrideRule = null) }
                voiceCallSceneActive = false
                voiceCallRevertSnapshot = null
            }
            SceneDecisionType.APPLY_RULE -> {
                val nextRule = decision.rule ?: return
                val prevRule = activeAppliedRule
                if (prevRule != null && prevRule.revertOnExit && prevRule != nextRule) {
                    ruleRevertSnapshot?.let { restoreSnapshot(context, it, overrideRule = nextRule) }
                    if (!nextRule.revertOnExit) ruleRevertSnapshot = null
                }
                if (nextRule.revertOnExit && ruleRevertSnapshot == null) {
                    ruleRevertSnapshot = captureSnapshot(MoondropStateStore.state.value)
                }
                applyRule(context, nextRule)
                activeAppliedRule = nextRule
            }
            SceneDecisionType.REVERT_RULE -> {
                ruleRevertSnapshot?.let { restoreSnapshot(context, it, overrideRule = null) }
                activeAppliedRule = null
                ruleRevertSnapshot = null
            }
            SceneDecisionType.HOLD_PLAYBACK_GRACE,
            SceneDecisionType.NO_OP -> Unit
        }
    }

    private fun captureSnapshot(state: MoondropDeviceState): SceneRevertSnapshot =
        SceneRevertSnapshot(
            ancMode = if (!state.isUsbDevice && state.effectiveSupportedAncModes.isNotEmpty()) state.ancMode else null,
            eqProfile = state.eqProfile,
            btGainLevel = state.gainLevel?.ordinal,
            btSpatialEnabled = if (state.supportsSpatial) state.spatialAudioEnabled else null,
            btDynamicBassEnabled = if (state.effectiveDynamicBassSupported) state.dynamicBassEnabled else null,
            btLedEnabled = if (state.supportsLed) state.ledEnabled else null,
            usbAmpMode = if (state.isUsbDevice && state.usbCapabilities.supportsAmpMode) state.dacWorkMode else null,
            usbOutputMode = if (state.isUsbDevice && state.usbCapabilities.gainStyle == UsbGainStyle.TWO_STEP_LOW_HIGH) state.usbOutputMode else null,
            usbPresetGain = if (state.isUsbDevice && state.usbCapabilities.gainStyle == UsbGainStyle.THREE_STEP_PRESET) state.usbPresetGain else null,
            usbDacFilterIndex = if (state.isUsbDevice && state.usbCapabilities.supportsDacFilter) state.dacFilterIndex else null,
            usbMicEnc = if (state.isUsbDevice && state.usbCapabilities.supportsMicEnc) state.usbMicEncEnabled else null,
            usbMicMonitor = if (state.isUsbDevice && state.usbCapabilities.supportsMicMonitor) state.usbMicMonitorEnabled else null,
        )

    private fun applyVoiceCallScene(context: Context, state: MoondropDeviceState) {
        var changed = false
        if (!state.isUsbDevice && AncMode.TRANSPARENCY in state.effectiveSupportedAncModes && state.ancMode != AncMode.TRANSPARENCY) {
            MoondropProtocolClient.setAncMode(AncMode.TRANSPARENCY)
            changed = true
        } else if (state.isUsbDevice && state.usbCapabilities.supportsMicMonitor && !state.usbMicMonitorEnabled) {
            UsbEchoAClient.setMicMonitorEnabled(true)
            changed = true
        }
        if (changed) {
            MoondropStateStore.log("Voice Call auto-scene active")
            AncTileService.requestRefresh(context)
        }
    }

    private fun applyOnConnectScene(context: Context, state: MoondropDeviceState, scene: OnConnectScene) {
        val syntheticRule = PerAppProfileRule(
            packageName = "__on_connect__",
            appLabel = "On-Connect",
            ancModeName = scene.ancModeName,
            eqPresetId = scene.eqPresetId,
            revertOnExit = false,
            eqFlatBypass = scene.eqFlatBypass,
            btGainLevelName = scene.btGainLevelName,
            btSpatialEnabled = scene.btSpatialEnabled,
            btDynamicBassEnabled = scene.btDynamicBassEnabled,
            btLedEnabled = scene.btLedEnabled,
            usbAmpMode = scene.usbAmpMode,
            usbGainTier = scene.usbGainTier,
            usbDacFilterIndex = scene.usbDacFilterIndex,
            usbMicEnc = scene.usbMicEnc,
            usbMicMonitor = scene.usbMicMonitor,
        )
        applyRule(context, syntheticRule)
    }

    private fun applyRule(context: Context, rule: PerAppProfileRule) {
        val state = MoondropStateStore.state.value
        val settings = AppPreferences.settings.value
        var didChange = false

        // Optional IEM Rig switch on USB (enforcing pinned DAC affinity)
        var rigHandledPeq = false
        if (state.isUsbDevice && !rule.rigId.isNullOrBlank()) {
            val dacKey = activeDeviceKeyFor(state)
            settings.iemRigs.firstOrNull { it.id == rule.rigId && it.appliesToDac(dacKey) }?.let { rig ->
                UsbEchoAClient.applyIemRig(context, rig)
                rigHandledPeq = !rig.peqPresetId.isNullOrBlank() || rig.hardwareSlotIndex != null
                didChange = true
            }
        }

        // 1. ANC change (BT)
        if (!state.isUsbDevice && state.effectiveSupportedAncModes.isNotEmpty() && !rule.ancModeName.isNullOrBlank()) {
            val targetAnc = AncMode.entries.firstOrNull { it.name == rule.ancModeName }
            if (targetAnc != null && targetAnc in state.effectiveSupportedAncModes && state.ancMode != targetAnc) {
                MoondropProtocolClient.setAncMode(targetAnc)
                didChange = true
            }
        }

        // 2. BT hardware toggles (capability-checked)
        if (!state.isUsbDevice) {
            if (state.supportsGain && !rule.btGainLevelName.isNullOrBlank()) {
                GainLevel.entries.firstOrNull { it.name == rule.btGainLevelName }?.let { lvl ->
                    if (state.gainLevel != lvl) {
                        MoondropProtocolClient.setGainLevel(lvl)
                        didChange = true
                    }
                }
            }
            if (state.supportsSpatial && rule.btSpatialEnabled != null && state.spatialAudioEnabled != rule.btSpatialEnabled) {
                MoondropProtocolClient.setSpatialAudioEnabled(rule.btSpatialEnabled)
                didChange = true
            }
            if (state.effectiveDynamicBassSupported && rule.btDynamicBassEnabled != null && state.dynamicBassEnabled != rule.btDynamicBassEnabled) {
                MoondropProtocolClient.setDynamicBassEnabled(rule.btDynamicBassEnabled)
                didChange = true
            }
            if (state.supportsLed && rule.btLedEnabled != null && state.ledEnabled != rule.btLedEnabled) {
                MoondropProtocolClient.setLedEnabled(rule.btLedEnabled)
                didChange = true
            }
        } else {
            // 3. USB DAC hardware controls (capability-checked)
            val caps = state.usbCapabilities
            if (caps.supportsAmpMode && rule.usbAmpMode != null && state.dacWorkMode != rule.usbAmpMode) {
                UsbEchoAClient.setDacWorkMode(rule.usbAmpMode)
                didChange = true
            }
            if (rule.usbGainTier != null) {
                when (caps.gainStyle) {
                    UsbGainStyle.TWO_STEP_LOW_HIGH -> {
                        val g = rule.usbGainTier.coerceIn(0, 1)
                        if (state.usbOutputMode != g) {
                            UsbEchoAClient.setOutputMode(g)
                            didChange = true
                        }
                    }
                    UsbGainStyle.THREE_STEP_PRESET -> {
                        val g = rule.usbGainTier.coerceIn(0, 2)
                        if (state.usbPresetGain != g) {
                            UsbEchoAClient.setSpvPresetGain(g)
                            didChange = true
                        }
                    }
                    UsbGainStyle.NONE -> Unit
                }
            }
            if (caps.supportsDacFilter && rule.usbDacFilterIndex != null && state.dacFilterIndex != rule.usbDacFilterIndex) {
                UsbEchoAClient.setFilterMode(rule.usbDacFilterIndex)
                didChange = true
            }
            if (caps.supportsMicEnc && rule.usbMicEnc != null && state.usbMicEncEnabled != rule.usbMicEnc) {
                UsbEchoAClient.setMicEncEnabled(rule.usbMicEnc)
                didChange = true
            }
            if (caps.supportsMicMonitor && rule.usbMicMonitor != null && state.usbMicMonitorEnabled != rule.usbMicMonitor) {
                UsbEchoAClient.setMicMonitorEnabled(rule.usbMicMonitor)
                didChange = true
            }
        }

        // 4. Live RAM PEQ or Flat Bypass (never flashes DAC EEPROM!)
        val canEq = if (state.isUsbDevice) state.usbCapabilities.supportsHardwareEq else state.eqHardwareEditable
        if (canEq && !rigHandledPeq) {
            val targetBands = if (state.isUsbDevice) {
                state.usbCapabilities.bandCount.coerceAtLeast(5)
            } else {
                state.eqProfile.bands.size.coerceAtLeast(5)
            }
            if (rule.eqFlatBypass) {
                val flat = PeEqCodec.defaultPreviewProfile(targetBands)
                if (state.isUsbDevice) {
                    UsbEchoAClient.previewEqProfile(flat, persistToCache = false)
                } else {
                    MoondropProtocolClient.previewEqProfile(flat, persistToCache = false)
                }
                didChange = true
            } else if (!rule.eqPresetId.isNullOrBlank()) {
                val preset = settings.savedEqPresets.firstOrNull { it.id == rule.eqPresetId }
                if (preset != null) {
                    val adapted = SquiglinkEqParser.adaptProfileToBandCount(
                        PeEqCodec.Profile(preset.preampDb, preset.bands),
                        targetBands,
                    )
                    if (!rule.revertOnExit) {
                        AppPreferences.setLastSavedPresetId(context, preset.id)
                        AppPreferences.setLastPresetIdForDevice(context, activeDeviceKeyFor(state), preset.id)
                    }
                    if (state.isUsbDevice) {
                        UsbEchoAClient.previewEqProfile(adapted, persistToCache = false)
                    } else {
                        MoondropProtocolClient.previewEqProfile(adapted, persistToCache = false)
                    }
                    didChange = true
                }
            }
        }

        if (didChange) {
            MoondropStateStore.log("Scene applied for ${if (BuildConfig.DEBUG) rule.appLabel else "configured app"}")
            AncTileService.requestRefresh(context)
        }
    }

    private fun restoreSnapshot(
        context: Context,
        snap: SceneRevertSnapshot,
        overrideRule: PerAppProfileRule?,
    ) {
        val state = MoondropStateStore.state.value
        var didRestore = false

        if (!state.isUsbDevice) {
            if (overrideRule?.ancModeName.isNullOrBlank() && snap.ancMode != null &&
                snap.ancMode in state.effectiveSupportedAncModes && state.ancMode != snap.ancMode
            ) {
                MoondropProtocolClient.setAncMode(snap.ancMode)
                didRestore = true
            }
            if (overrideRule?.btGainLevelName.isNullOrBlank() && snap.btGainLevel != null && state.supportsGain) {
                GainLevel.entries.getOrNull(snap.btGainLevel)?.let { lvl ->
                    if (state.gainLevel != lvl) {
                        MoondropProtocolClient.setGainLevel(lvl)
                        didRestore = true
                    }
                }
            }
            if (overrideRule?.btSpatialEnabled == null && snap.btSpatialEnabled != null &&
                state.supportsSpatial && state.spatialAudioEnabled != snap.btSpatialEnabled
            ) {
                MoondropProtocolClient.setSpatialAudioEnabled(snap.btSpatialEnabled)
                didRestore = true
            }
            if (overrideRule?.btDynamicBassEnabled == null && snap.btDynamicBassEnabled != null &&
                state.effectiveDynamicBassSupported && state.dynamicBassEnabled != snap.btDynamicBassEnabled
            ) {
                MoondropProtocolClient.setDynamicBassEnabled(snap.btDynamicBassEnabled)
                didRestore = true
            }
            if (overrideRule?.btLedEnabled == null && snap.btLedEnabled != null &&
                state.supportsLed && state.ledEnabled != snap.btLedEnabled
            ) {
                MoondropProtocolClient.setLedEnabled(snap.btLedEnabled)
                didRestore = true
            }
        } else {
            val caps = state.usbCapabilities
            if (overrideRule?.usbAmpMode == null && snap.usbAmpMode != null && caps.supportsAmpMode && state.dacWorkMode != snap.usbAmpMode) {
                UsbEchoAClient.setDacWorkMode(snap.usbAmpMode)
                didRestore = true
            }
            if (overrideRule?.usbGainTier == null) {
                if (snap.usbOutputMode != null && caps.gainStyle == UsbGainStyle.TWO_STEP_LOW_HIGH && state.usbOutputMode != snap.usbOutputMode) {
                    UsbEchoAClient.setOutputMode(snap.usbOutputMode)
                    didRestore = true
                }
                if (snap.usbPresetGain != null && caps.gainStyle == UsbGainStyle.THREE_STEP_PRESET && state.usbPresetGain != snap.usbPresetGain) {
                    UsbEchoAClient.setSpvPresetGain(snap.usbPresetGain)
                    didRestore = true
                }
            }
            if (overrideRule?.usbDacFilterIndex == null && snap.usbDacFilterIndex != null && caps.supportsDacFilter && state.dacFilterIndex != snap.usbDacFilterIndex) {
                UsbEchoAClient.setFilterMode(snap.usbDacFilterIndex)
                didRestore = true
            }
            if (overrideRule?.usbMicEnc == null && snap.usbMicEnc != null && caps.supportsMicEnc && state.usbMicEncEnabled != snap.usbMicEnc) {
                UsbEchoAClient.setMicEncEnabled(snap.usbMicEnc)
                didRestore = true
            }
            if (overrideRule?.usbMicMonitor == null && snap.usbMicMonitor != null && caps.supportsMicMonitor && state.usbMicMonitorEnabled != snap.usbMicMonitor) {
                UsbEchoAClient.setMicMonitorEnabled(snap.usbMicMonitor)
                didRestore = true
            }
        }

        val canEq = if (state.isUsbDevice) state.usbCapabilities.supportsHardwareEq else state.eqHardwareEditable
        val willOverrideEq = overrideRule != null && (overrideRule.eqFlatBypass || !overrideRule.eqPresetId.isNullOrBlank())
        if (canEq && !willOverrideEq && snap.eqProfile != null) {
            if (state.isUsbDevice) {
                UsbEchoAClient.previewEqProfile(snap.eqProfile, persistToCache = false)
            } else {
                MoondropProtocolClient.previewEqProfile(snap.eqProfile, persistToCache = false)
            }
            didRestore = true
        }

        if (didRestore) {
            MoondropStateStore.log("Scene reverted to previous hardware state")
            AncTileService.requestRefresh(context)
        }
    }

    private fun queryForegroundPackage(context: Context): String? {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val recent = scanLatestResumedPackage(usm, end - 12_000L, end)
        if (recent != null) return recent
        if (lastObservedPkg == null) {
            val wider = scanLatestResumedPackage(usm, end - INITIAL_LOOKBACK_MS, end)
            if (wider != null) return wider
        }
        return lastObservedPkg
    }

    private fun scanLatestResumedPackage(
        usm: UsageStatsManager,
        start: Long,
        end: Long,
    ): String? {
        val events = usm.queryEvents(start, end) ?: return null
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTs = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResumed = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && event.eventType == @Suppress("DEPRECATION") UsageEvents.Event.MOVE_TO_FOREGROUND)
            if (isResumed && event.timeStamp >= latestTs && !event.packageName.isNullOrBlank()) {
                latestTs = event.timeStamp
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }
}
