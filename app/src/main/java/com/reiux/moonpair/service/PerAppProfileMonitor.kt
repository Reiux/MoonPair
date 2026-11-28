package com.reiux.moonpair.service

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.bluetooth.AncMode
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.SquiglinkEqParser
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.PerAppProfileRule
import com.reiux.moonpair.usb.UsbEchoAClient

/**
 * Lightweight, screen-aware foreground-app monitor using Android's UsageStatsManager
 * (`PACKAGE_USAGE_STATS`).
 *
 * Design guarantees:
 *  - Completely opt-in (does nothing unless `perAppProfilesEnabled` is true and Usage Access is granted)
 *  - Pauses automatically when the screen is OFF (`ACTION_SCREEN_OFF`) -> negligible battery impact
 *  - 2.4-second debounce so notification peeks / quick task switches never flicker ANC or EQ
 *  - RAM-only live PEQ switching (`previewEqProfile`) so USB DAC flash memory is never worn
 *  - Supports both Sticky rules (great for music players) and Revert-on-Exit rules (great for Maps/Games/Calls)
 */
object PerAppProfileMonitor {

    private const val POLL_INTERVAL_MS = 1800L
    private const val DEBOUNCE_MS = 2200L
    private const val INITIAL_LOOKBACK_MS = 30 * 60_000L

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
    private var activeRulePkg: String? = null
    private var lastConnectedMac: String? = null

    // Snapshot for Revert-on-Exit rules
    private var revertRule: PerAppProfileRule? = null
    private var savedAncBeforeRule: AncMode? = null
    private var savedEqBeforeRule: PeEqCodec.Profile? = null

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
        val pending = revertRule ?: return
        if (context != null && MoondropStateStore.state.value.isConnected) {
            restoreBeforeRevert(context, pending, overrideRule = null)
        }
    }

    private fun resetTrackingState() {
        activeRulePkg = null
        revertRule = null
        savedAncBeforeRule = null
        savedEqBeforeRule = null
        candidatePkg = null
        candidateSinceMs = 0L
        lastObservedPkg = null
        lastConnectedMac = null
    }

    private fun tick(context: Context) {
        val settings = AppPreferences.settings.value
        val state = MoondropStateStore.state.value
        if (!state.isConnected) {
            resetTrackingState()
            return
        }
        val currentMac = state.macAddress
        if (lastConnectedMac != null && lastConnectedMac != currentMac) {
            resetTrackingState()
        }
        lastConnectedMac = currentMac

        if (!settings.perAppProfilesEnabled || settings.perAppRules.isEmpty()) {
            restorePendingRevertIfConnected(context)
            resetTrackingState()
            return
        }
        if (!hasUsageStatsPermission(context)) return

        val fgPkg = queryForegroundPackage(context) ?: return
        // Ignore MoonPair itself and SystemUI/launchers from triggering revert flicker unless needed
        if (fgPkg == context.packageName || fgPkg == "com.android.systemui") return

        val now = SystemClock.elapsedRealtime()
        if (fgPkg != candidatePkg) {
            candidatePkg = fgPkg
            candidateSinceMs = now
            return
        }
        if (now - candidateSinceMs < DEBOUNCE_MS) return
        if (fgPkg == lastObservedPkg) return
        lastObservedPkg = fgPkg

        val matchedRule = settings.perAppRules.firstOrNull { it.packageName == fgPkg }

        // Handle Revert-on-Exit if we left a revert-enabled app and entered a different app
        val pendingRevert = revertRule
        if (pendingRevert != null && pendingRevert.packageName != fgPkg) {
            restoreBeforeRevert(context, pendingRevert, overrideRule = matchedRule)
            if (matchedRule == null || !matchedRule.revertOnExit) {
                revertRule = null
                savedAncBeforeRule = null
                savedEqBeforeRule = null
            }
        }

        if (matchedRule == null) {
            activeRulePkg = null
            return
        }

        if (activeRulePkg != matchedRule.packageName) {
            applyRule(context, matchedRule)
            activeRulePkg = matchedRule.packageName
        }
    }

    private fun applyRule(context: Context, rule: PerAppProfileRule) {
        val state = MoondropStateStore.state.value
        val settings = AppPreferences.settings.value

        if (rule.revertOnExit) {
            val prevRule = revertRule
            if (prevRule == null || prevRule.ancModeName.isNullOrBlank() || savedAncBeforeRule == null) {
                savedAncBeforeRule = state.ancMode
            }
            if (prevRule == null || prevRule.eqPresetId.isNullOrBlank() || savedEqBeforeRule == null) {
                savedEqBeforeRule = state.eqProfile
            }
            revertRule = rule
        }

        var didChange = false
        // 1. ANC change (only on ANC-capable Bluetooth devices)
        if (!state.isUsbDevice && state.effectiveSupportedAncModes.isNotEmpty() && !rule.ancModeName.isNullOrBlank()) {
            val targetAnc = AncMode.entries.firstOrNull { it.name == rule.ancModeName }
            if (targetAnc != null && targetAnc in state.effectiveSupportedAncModes && state.ancMode != targetAnc) {
                MoondropProtocolClient.setAncMode(targetAnc)
                didChange = true
            }
        }

        // 2. Live RAM PEQ change (only on EQ-capable devices; never flashes DAC EEPROM)
        val canEq = if (state.isUsbDevice) state.usbCapabilities.supportsHardwareEq else state.eqHardwareEditable
        if (canEq && !rule.eqPresetId.isNullOrBlank()) {
            val preset = settings.savedEqPresets.firstOrNull { it.id == rule.eqPresetId }
            if (preset != null) {
                val targetBands = if (state.isUsbDevice) {
                    state.usbCapabilities.bandCount.coerceAtLeast(5)
                } else {
                    state.eqProfile.bands.size.coerceAtLeast(5)
                }
                val adapted = SquiglinkEqParser.adaptProfileToBandCount(
                    PeEqCodec.Profile(preset.preampDb, preset.bands),
                    targetBands,
                )
                if (!rule.revertOnExit) {
                    AppPreferences.setLastSavedPresetId(context, preset.id)
                }
                if (state.isUsbDevice) {
                    UsbEchoAClient.previewEqProfile(adapted, persistToCache = !rule.revertOnExit)
                } else {
                    MoondropProtocolClient.previewEqProfile(adapted)
                }
                didChange = true
            }
        }

        if (didChange) {
            MoondropStateStore.log("Auto-profile applied for ${if (BuildConfig.DEBUG) rule.appLabel else "configured app"}")
            AncTileService.requestRefresh(context)
        }
    }

    private fun restoreBeforeRevert(
        context: Context,
        rule: PerAppProfileRule,
        overrideRule: PerAppProfileRule? = null,
    ) {
        val state = MoondropStateStore.state.value
        val settings = AppPreferences.settings.value
        var didRestore = false

        val willOverrideAnc = overrideRule != null &&
            !state.isUsbDevice &&
            state.effectiveSupportedAncModes.isNotEmpty() &&
            !overrideRule.ancModeName.isNullOrBlank() &&
            AncMode.entries.any { it.name == overrideRule.ancModeName && it in state.effectiveSupportedAncModes }

        if (!willOverrideAnc && !state.isUsbDevice && !rule.ancModeName.isNullOrBlank()) {
            val prevAnc = savedAncBeforeRule
            if (prevAnc != null && prevAnc in state.effectiveSupportedAncModes && state.ancMode != prevAnc) {
                MoondropProtocolClient.setAncMode(prevAnc)
                didRestore = true
            }
        }

        val canEq = if (state.isUsbDevice) state.usbCapabilities.supportsHardwareEq else state.eqHardwareEditable
        val willOverrideEq = overrideRule != null &&
            canEq &&
            !overrideRule.eqPresetId.isNullOrBlank() &&
            settings.savedEqPresets.any { it.id == overrideRule.eqPresetId }

        if (!willOverrideEq && canEq && !rule.eqPresetId.isNullOrBlank()) {
            val prevEq = savedEqBeforeRule
            if (prevEq != null) {
                if (state.isUsbDevice) {
                    UsbEchoAClient.previewEqProfile(prevEq, persistToCache = false)
                } else {
                    MoondropProtocolClient.previewEqProfile(prevEq)
                }
                didRestore = true
            }
        }

        if (didRestore) {
            MoondropStateStore.log("Auto-profile reverted after leaving ${if (BuildConfig.DEBUG) rule.appLabel else "configured app"}")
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
