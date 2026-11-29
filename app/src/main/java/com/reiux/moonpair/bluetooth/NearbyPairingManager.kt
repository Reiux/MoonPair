package com.reiux.moonpair.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.network.DeviceArtworkCache
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.ui.popup.PopupActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class NearbyPairingPhase {
    DETECTED,
    PAIRING,
    CONNECTING,
    FAILED,
}

data class NearbyPairingUiState(
    val deviceName: String,
    val displayModel: String,
    val macAddress: String,
    val bleMacAddress: String = macAddress,
    @DrawableRes val imageRes: Int,
    val rssi: Int,
    val isAlreadyBonded: Boolean,
    val deviceType: Int,
    val phase: NearbyPairingPhase = NearbyPairingPhase.DETECTED,
    val failureIsCanceled: Boolean = false,
    val isSimulated: Boolean = false,
    val detectedAtMs: Long = System.currentTimeMillis(),
)

/** Parsed fields from raw BLE advertisement payload (AD types 0x01, 0x08/0x09, 0xFF). */
data class ParsedBleAdvertisement(
    val flags: Int?,
    val localName: String?,
    val manufacturerCompanyId: Int?,
)

sealed class SightingDecision {
    data object Ignored : SightingDecision()
    data class TriggerPopup(
        val profile: DeviceProfile,
        val displayModel: String,
    ) : SightingDecision()
}

/**
 * Pure, stateful-in-memory BLE sighting filter with RSSI gating, discoverable-flag verification,
 * multi-hit confirmation, bounded tracking table, and per-MAC cooldowns.
 *
 * Calibrated against measured Moondrop Space Travel 2 pairing advertisements:
 * - Raw packet: `02 01 02 03 FF 42 06 0F 09 53 70 61 63 65 20 54 72 61 76 65 6C 20 32`
 * - Flags `0x02` (LE General Discoverable, BR/EDR supported), Company ID `0x0642` (Bluetrum)
 * - Advertising interval ~303 ms, measured RSSI -62 dBm right beside phone -> `-72 dBm` gate.
 */
internal class NearbySightingTracker(
    private val minRssiDbm: Int = DEFAULT_MIN_RSSI_DBM,
    private val maxPlausibleRssiDbm: Int = MAX_PLAUSIBLE_RSSI_DBM,
    private val requiredHits: Int = DEFAULT_REQUIRED_HITS,
    private val hitWindowMs: Long = DEFAULT_HIT_WINDOW_MS,
    private val staleSightingMs: Long = DEFAULT_STALE_SIGHTING_MS,
    private val reappearGapMs: Long = DEFAULT_REAPPEAR_GAP_MS,
    private val maxTrackedDevices: Int = DEFAULT_MAX_TRACKED_DEVICES,
) {
    private data class SightingRecord(
        val windowStartMs: Long,
        val lastSeenMs: Long,
        val hits: Int,
        val bestRssi: Int,
    )

    private val lock = Any()
    private val sightings = LinkedHashMap<String, SightingRecord>()
    private val suppressedLastSeenMs = HashMap<String, Long>()

    fun recordSighting(
        macAddress: String,
        deviceName: String?,
        rssi: Int,
        advertiseFlags: Int,
        isBonded: Boolean,
        isOsConnected: Boolean,
        nowMs: Long,
    ): SightingDecision {
        val cleanMac = macAddress.trim().uppercase(Locale.US)
        val cleanName = deviceName?.trim().orEmpty()
        if (cleanMac.isEmpty() || cleanName.isEmpty()) return SightingDecision.Ignored
        // Only show the Nearby Pairing popup for genuinely unpaired earbuds; already-paired
        // earbuds auto-reconnect via Android and should show the normal connected popup directly.
        if (isBonded || isOsConnected) return SightingDecision.Ignored
        if (rssi < minRssiDbm || rssi > maxPlausibleRssiDbm) return SightingDecision.Ignored
        if (!isDiscoverableAd(advertiseFlags)) return SightingDecision.Ignored
        if (!DeviceProfiles.isMoondropBtDevice(cleanName)) return SightingDecision.Ignored

        synchronized(lock) {
            val lastSuppressed = suppressedLastSeenMs[cleanMac]
            if (lastSuppressed != null) {
                val gapMs = nowMs - lastSuppressed
                if (gapMs < reappearGapMs) {
                    // Device is still continuously advertising from the dismissed/launched session;
                    // slide the presence timestamp forward so it stays quiet until put back in the case.
                    suppressedLastSeenMs[cleanMac] = nowMs
                    return SightingDecision.Ignored
                } else {
                    // Device went silent for >= reappearGapMs (e.g. put back in case) and reappeared.
                    suppressedLastSeenMs.remove(cleanMac)
                    if (BuildConfig.DEBUG) {
                        MoondropStateStore.log("Nearby re-armed after ${gapMs}ms silence")
                    }
                }
            }

            pruneStaleLocked(nowMs)

            val prev = sightings[cleanMac]
            val nextRecord = if (prev == null || nowMs - prev.windowStartMs > hitWindowMs) {
                SightingRecord(
                    windowStartMs = nowMs,
                    lastSeenMs = nowMs,
                    hits = 1,
                    bestRssi = rssi,
                )
            } else {
                SightingRecord(
                    windowStartMs = prev.windowStartMs,
                    lastSeenMs = nowMs,
                    hits = prev.hits + 1,
                    bestRssi = maxOf(prev.bestRssi, rssi),
                )
            }

            if (nextRecord.hits >= requiredHits) {
                sightings.remove(cleanMac)
                suppressedLastSeenMs[cleanMac] = nowMs
                enforceSuppressionBoundsLocked(nowMs)
                val profile = DeviceProfiles.resolveBt(cleanName)
                val displayModel = if (profile.keyword != "DEFAULT") profile.displayModel else cleanName
                return SightingDecision.TriggerPopup(
                    profile = profile,
                    displayModel = displayModel,
                )
            }

            sightings[cleanMac] = nextRecord
            enforceBoundsLocked()
            return SightingDecision.Ignored
        }
    }

    fun markDismissed(macAddress: String, nowMs: Long) {
        val cleanMac = macAddress.trim().uppercase(Locale.US)
        if (cleanMac.isEmpty()) return
        synchronized(lock) {
            sightings.remove(cleanMac)
            suppressedLastSeenMs[cleanMac] = nowMs
            enforceSuppressionBoundsLocked(nowMs)
        }
    }

    fun clearCooldown(macAddress: String) {
        val cleanMac = macAddress.trim().uppercase(Locale.US)
        if (cleanMac.isEmpty()) return
        synchronized(lock) {
            suppressedLastSeenMs.remove(cleanMac)
            sightings.remove(cleanMac)
        }
    }

    fun clearAll() {
        synchronized(lock) {
            sightings.clear()
            suppressedLastSeenMs.clear()
        }
    }

    private fun pruneStaleLocked(nowMs: Long) {
        val sIter = sightings.entries.iterator()
        while (sIter.hasNext()) {
            if (nowMs - sIter.next().value.lastSeenMs > staleSightingMs) {
                sIter.remove()
            }
        }
        val cIter = suppressedLastSeenMs.entries.iterator()
        while (cIter.hasNext()) {
            if (nowMs - cIter.next().value >= reappearGapMs) {
                cIter.remove()
            }
        }
    }

    private fun enforceBoundsLocked() {
        while (sightings.size > maxTrackedDevices) {
            val oldestKey = sightings.entries.minByOrNull { it.value.lastSeenMs }?.key ?: break
            sightings.remove(oldestKey)
        }
    }

    private fun enforceSuppressionBoundsLocked(nowMs: Long) {
        pruneStaleLocked(nowMs)
        while (suppressedLastSeenMs.size > maxTrackedDevices * 2) {
            val oldestKey = suppressedLastSeenMs.entries.minByOrNull { it.value }?.key ?: break
            suppressedLastSeenMs.remove(oldestKey)
        }
    }

    companion object {
        const val DEFAULT_MIN_RSSI_DBM = -72
        const val MAX_PLAUSIBLE_RSSI_DBM = 10
        const val DEFAULT_REQUIRED_HITS = 2
        const val DEFAULT_HIT_WINDOW_MS = 6_500L
        const val DEFAULT_STALE_SIGHTING_MS = 15_000L
        const val DEFAULT_REAPPEAR_GAP_MS = 4_500L
        const val DEFAULT_MAX_TRACKED_DEVICES = 32

        /**
         * Requires AD Type `0x01` Flags with LE Limited (`0x01`) or LE General (`0x02`)
         * Discoverable bit set. Rejects `-1` (missing flags) and non-discoverable beacons.
         */
        fun isDiscoverableAd(advertiseFlags: Int): Boolean =
            advertiseFlags >= 0 && (advertiseFlags and 0x03) != 0

        /**
         * Pure classifier for dual-MAC earbuds (e.g. Bluetrum Space Travel 2):
         * BLE advertisements come from an uncategorized MAC (`CoD 0x001F00`, `63:A3`), whereas
         * the pairable Classic BR/EDR audio endpoint has `Major.AUDIO_VIDEO` (`CoD 0x240404`, `63:F6`).
         */
        fun needsClassicAudioResolution(deviceType: Int, majorDeviceClass: Int?): Boolean {
            if (deviceType == BluetoothDevice.DEVICE_TYPE_LE) return true
            return majorDeviceClass != BluetoothClass.Device.Major.AUDIO_VIDEO
        }

        fun isClassicAudioCandidate(
            candidateName: String?,
            targetName: String,
            candidateType: Int,
            candidateMajorDeviceClass: Int?,
        ): Boolean {
            if (candidateType == BluetoothDevice.DEVICE_TYPE_LE) return false
            if (candidateMajorDeviceClass != BluetoothClass.Device.Major.AUDIO_VIDEO) return false
            val cleanCandidate = candidateName?.trim().orEmpty()
            val cleanTarget = targetName.trim()
            if (cleanCandidate.isEmpty() || cleanTarget.isEmpty()) return false
            if (cleanCandidate.equals(cleanTarget, ignoreCase = true)) return true
            val candProfile = DeviceProfiles.resolveBt(cleanCandidate)
            val targProfile = DeviceProfiles.resolveBt(cleanTarget)
            return candProfile.keyword != "DEFAULT" && candProfile.keyword == targProfile.keyword
        }

        /** Parses raw BLE EIR/AD bytes (e.g. from `ScanRecord.bytes`) for verification and fallback. */
        fun parseRawBleAdvertisement(rawBytes: ByteArray): ParsedBleAdvertisement {
            var flags: Int? = null
            var localName: String? = null
            var companyId: Int? = null
            var i = 0
            while (i < rawBytes.size) {
                val len = rawBytes[i].toInt() and 0xFF
                if (len == 0) break
                val typeIdx = i + 1
                val payloadStart = i + 2
                val payloadEnd = i + 1 + len
                if (typeIdx >= rawBytes.size || payloadEnd > rawBytes.size) break
                val adType = rawBytes[typeIdx].toInt() and 0xFF
                val payloadLen = payloadEnd - payloadStart
                when (adType) {
                    0x01 -> if (payloadLen >= 1) {
                        flags = rawBytes[payloadStart].toInt() and 0xFF
                    }
                    0x09 -> if (payloadLen >= 1) {
                        localName = String(rawBytes, payloadStart, payloadLen, Charsets.UTF_8).trim()
                    }
                    0x08 -> if (localName == null && payloadLen >= 1) {
                        localName = String(rawBytes, payloadStart, payloadLen, Charsets.UTF_8).trim()
                    }
                    0xFF -> if (payloadLen >= 2) {
                        val lo = rawBytes[payloadStart].toInt() and 0xFF
                        val hi = rawBytes[payloadStart + 1].toInt() and 0xFF
                        companyId = (hi shl 8) or lo
                    }
                }
                i = payloadEnd
            }
            return ParsedBleAdvertisement(
                flags = flags,
                localName = localName?.takeIf { it.isNotEmpty() },
                manufacturerCompanyId = companyId,
            )
        }
    }
}

/**
 * Passive BLE nearby-pairing discovery and one-tap bonding coordinator (Android 12+, zero Location permission).
 * Hosted by [BluetoothMonitorService]: scans only while the screen is interactively on and unlocked,
 * auto-pauses whenever a Moondrop Bluetooth device is connected, and hands off seamlessly into
 * [MoondropStateStore] + [PopupActivity] once bonding and connection succeed.
 */
object NearbyPairingManager {
    private const val PAIRING_TIMEOUT_MS = 20_000L
    private const val CLASSIC_LOOKUP_TIMEOUT_MS = 6_000L
    private const val SIM_NEARBY_MAC = "SIM:NEARBY:ST2"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val tracker = NearbySightingTracker()
    private val stateLock = Any()

    private val _state = MutableStateFlow<NearbyPairingUiState?>(null)
    val state: StateFlow<NearbyPairingUiState?> = _state.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var monitoringActive: Boolean = false

    @Volatile
    private var isScanning: Boolean = false

    @Volatile
    private var activeScanner: BluetoothLeScanner? = null

    @Volatile
    private var classicLookupTargetName: String? = null

    @Volatile
    private var classicLookupFallbackDevice: BluetoothDevice? = null

    private var pairingTimeoutRunnable: Runnable? = null
    private var classicLookupTimeoutRunnable: Runnable? = null
    private var simStepRunnable: Runnable? = null
    private var receiverRegistered: Boolean = false
    private var btEventsReceiverRegistered: Boolean = false
    private var classicDiscoveryReceiverRegistered: Boolean = false

    fun isSupportedOnDevice(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun isAwaitingSystemPairingDialog(): Boolean =
        _state.value?.let { !it.isSimulated && it.phase == NearbyPairingPhase.PAIRING } == true

    private val systemReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            when (action) {
                Intent.ACTION_SCREEN_ON,
                Intent.ACTION_SCREEN_OFF,
                Intent.ACTION_USER_PRESENT,
                -> {
                    refreshScanningState(context)
                }
            }
        }
    }

    private val btEventsReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            when (action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    refreshScanningState(context)
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device = extractBluetoothDevice(intent) ?: return
                    val prev = intent.getIntExtra(BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE, BluetoothDevice.BOND_NONE)
                    val next = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    handleBondStateChanged(context, device, prev, next)
                }
            }
        }
    }

    private val classicDiscoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            if (action != BluetoothDevice.ACTION_FOUND &&
                action != BluetoothDevice.ACTION_NAME_CHANGED
            ) {
                return
            }
            val targetName = classicLookupTargetName ?: return
            val device = extractBluetoothDevice(intent) ?: return
            val extraName = intent.getStringExtra(BluetoothDevice.EXTRA_NAME)
            val extraClass = extractBluetoothClass(intent)
            handleClassicDeviceFound(context, device, targetName, extraName, extraClass)
        }
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val ctx = appContext ?: return
            handleBleScanResult(ctx, result)
        }

        @SuppressLint("MissingPermission")
        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            val ctx = appContext ?: return
            for (res in results) {
                handleBleScanResult(ctx, res)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            isScanning = false
            activeScanner = null
            MoondropStateStore.log("Nearby BLE scan failed (code $errorCode)")
        }
    }

    fun startMonitoring(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        synchronized(stateLock) {
            if (monitoringActive) {
                refreshScanningState(appCtx)
                return
            }
            monitoringActive = true
            if (!receiverRegistered) {
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_USER_PRESENT)
                }
                ContextCompat.registerReceiver(appCtx, systemReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
                receiverRegistered = true
            }
            if (!btEventsReceiverRegistered) {
                val btFilter = IntentFilter().apply {
                    addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                    addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                }
                // com.android.bluetooth (uid=1002) sends explicit/targeted broadcasts that require RECEIVER_EXPORTED on API 34+
                ContextCompat.registerReceiver(appCtx, btEventsReceiver, btFilter, ContextCompat.RECEIVER_EXPORTED)
                btEventsReceiverRegistered = true
            }
        }
        refreshScanningState(appCtx)
    }

    fun stopMonitoring(context: Context) {
        val appCtx = context.applicationContext
        synchronized(stateLock) {
            monitoringActive = false
            cancelPendingTimersLocked()
            stopClassicLookupLocked(appCtx)
            stopBleScanLocked()
            if (receiverRegistered) {
                try {
                    appCtx.unregisterReceiver(systemReceiver)
                } catch (_: IllegalArgumentException) {
                }
                receiverRegistered = false
            }
            if (btEventsReceiverRegistered) {
                try {
                    appCtx.unregisterReceiver(btEventsReceiver)
                } catch (_: IllegalArgumentException) {
                }
                btEventsReceiverRegistered = false
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshScanningState(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        synchronized(stateLock) {
            if (shouldRunPassiveBleScanLocked(appCtx)) {
                startBleScanLocked(appCtx)
            } else {
                stopBleScanLocked()
            }
        }
    }

    private fun shouldRunPassiveBleScanLocked(context: Context): Boolean {
        if (!isSupportedOnDevice()) return false
        if (!monitoringActive) return false
        val prefs = AppPreferences.settings.value
        if (!prefs.autoPopupEnabled || !prefs.nearbyPairingPopupEnabled) return false
        if (_state.value != null) return false

        val activeDevice = MoondropStateStore.state.value
        if ((activeDevice.isConnected || activeDevice.isConnecting) &&
            !activeDevice.isUsbDevice &&
            !activeDevice.isSimulatedDevice
        ) {
            return false
        }

        if (!hasNearbyScanPermissions(context)) return false

        val pm = context.getSystemService(PowerManager::class.java)
        if (pm != null && !pm.isInteractive) return false

        if (prefs.hideOnLockScreen) {
            val km = context.getSystemService(KeyguardManager::class.java)
            if (km?.isKeyguardLocked == true) return false
        }

        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null || !adapter.isEnabled) return false

        return true
    }

    private fun hasNearbyScanPermissions(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val hasScan = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_SCAN,
        ) == PackageManager.PERMISSION_GRANTED
        val hasConnect = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT,
        ) == PackageManager.PERMISSION_GRANTED
        return hasScan && hasConnect
    }

    @SuppressLint("MissingPermission")
    private fun startBleScanLocked(context: Context) {
        if (isScanning) return
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return
        if (!adapter.isEnabled) return
        val scanner = try {
            adapter.bluetoothLeScanner
        } catch (_: Throwable) {
            null
        } ?: return

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_BALANCED)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .build()

        try {
            scanner.startScan(null, settings, scanCallback)
            activeScanner = scanner
            isScanning = true
        } catch (e: SecurityException) {
            MoondropStateStore.log("Nearby BLE scan permission denied: ${e.message}")
            isScanning = false
            activeScanner = null
        } catch (e: Throwable) {
            MoondropStateStore.log("Nearby BLE scan start failed: ${e.message}")
            isScanning = false
            activeScanner = null
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopBleScanLocked() {
        if (!isScanning) return
        val scanner = activeScanner
        isScanning = false
        activeScanner = null
        if (scanner != null) {
            try {
                scanner.stopScan(scanCallback)
            } catch (_: Throwable) {
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleBleScanResult(context: Context, result: ScanResult) {
        val prefs = AppPreferences.settings.value
        if (!prefs.autoPopupEnabled || !prefs.nearbyPairingPopupEnabled) return
        if (_state.value != null) return

        val activeDevice = MoondropStateStore.state.value
        if ((activeDevice.isConnected || activeDevice.isConnecting) &&
            !activeDevice.isUsbDevice &&
            !activeDevice.isSimulatedDevice
        ) {
            refreshScanningState(context)
            return
        }

        val device = result.device ?: return
        val mac = device.address ?: return
        val scanRecord = result.scanRecord
        val rawName = scanRecord?.deviceName?.trim()?.takeIf { it.isNotEmpty() }
            ?: try {
                device.name?.trim()
            } catch (_: SecurityException) {
                null
            }
            ?: scanRecord?.bytes?.let { NearbySightingTracker.parseRawBleAdvertisement(it).localName }
        if (rawName.isNullOrBlank()) return

        val rawFlags = scanRecord?.advertiseFlags?.takeIf { it >= 0 }
            ?: scanRecord?.bytes?.let { NearbySightingTracker.parseRawBleAdvertisement(it).flags }
            ?: -1

        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        val matchedBondedAudio = findMatchingBondedAudioDevice(adapter, rawName)
        val isBonded = matchedBondedAudio != null || try {
            device.bondState == BluetoothDevice.BOND_BONDED
        } catch (_: SecurityException) {
            false
        }
        val isOsConnected = (matchedBondedAudio != null && MoondropProtocolClient.isDeviceConnectedAtOs(matchedBondedAudio)) ||
            (isBonded && MoondropProtocolClient.isDeviceConnectedAtOs(device))
        val nowMs = System.currentTimeMillis()

        val decision = tracker.recordSighting(
            macAddress = mac,
            deviceName = rawName,
            rssi = result.rssi,
            advertiseFlags = rawFlags,
            isBonded = isBonded,
            isOsConnected = isOsConnected,
            nowMs = nowMs,
        )

        if (decision is SightingDecision.TriggerPopup) {
            val deviceType = try {
                device.type
            } catch (_: SecurityException) {
                BluetoothDevice.DEVICE_TYPE_UNKNOWN
            }
            val uiState = NearbyPairingUiState(
                deviceName = rawName,
                displayModel = decision.displayModel,
                macAddress = mac,
                imageRes = decision.profile.imageRes,
                rssi = result.rssi,
                isAlreadyBonded = isBonded,
                deviceType = deviceType,
                phase = NearbyPairingPhase.DETECTED,
                detectedAtMs = nowMs,
            )
            synchronized(stateLock) {
                if (_state.value != null) return
                _state.value = uiState
                stopBleScanLocked()
            }
            MoondropStateStore.log(
                "Nearby Moondrop detected: ${if (BuildConfig.DEBUG) rawName else decision.displayModel} (${result.rssi} dBm)",
            )
            DeviceArtworkCache.prefetchAsync(context, decision.displayModel)
            if (!decision.displayModel.equals(rawName, ignoreCase = true)) {
                DeviceArtworkCache.prefetchAsync(context, rawName)
            }
            mainHandler.post {
                val launched = BluetoothConnectionReceiver.launchNearbyPopupIfAllowed(context)
                if (!launched) {
                    dismissCurrent(context, applyCooldown = false)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startConnectOrPair(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        val current = _state.value ?: return
        if (current.phase == NearbyPairingPhase.PAIRING || current.phase == NearbyPairingPhase.CONNECTING) {
            return
        }

        if (current.isSimulated) {
            runSimulatedConnectSequence(appCtx)
            return
        }

        if (!hasNearbyScanPermissions(appCtx)) {
            _state.update { it?.copy(phase = NearbyPairingPhase.FAILED, failureIsCanceled = false) }
            return
        }

        val adapter = appCtx.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null || !adapter.isEnabled) {
            _state.update { it?.copy(phase = NearbyPairingPhase.FAILED, failureIsCanceled = false) }
            return
        }

        val device = try {
            adapter.getRemoteDevice(current.macAddress)
        } catch (_: IllegalArgumentException) {
            _state.update { it?.copy(phase = NearbyPairingPhase.FAILED, failureIsCanceled = false) }
            return
        }

        synchronized(stateLock) {
            stopBleScanLocked()
            cancelPendingTimersLocked()
        }

        // Dual-MAC earbuds (e.g. Bluetrum Space Travel 2) advertise BLE on an uncategorized MAC (63:A3)
        // while the real Classic BR/EDR audio device sits on an AUDIO_VIDEO MAC (63:F6).
        // First check if a matching bonded AUDIO_VIDEO device already exists so we reconnect it directly.
        val bondedAudio = findMatchingBondedAudioDevice(adapter, current.deviceName)
        if (bondedAudio != null) {
            _state.update {
                it?.copy(
                    macAddress = bondedAudio.address ?: it.macAddress,
                    isAlreadyBonded = true,
                    phase = NearbyPairingPhase.CONNECTING,
                    failureIsCanceled = false,
                )
            }
            schedulePairingTimeout(appCtx)
            requestAudioProfilesAndProtocolConnect(appCtx, bondedAudio)
            return
        }

        val bondState = try {
            device.bondState
        } catch (_: SecurityException) {
            BluetoothDevice.BOND_NONE
        }
        val majorClass = try {
            device.bluetoothClass?.majorDeviceClass
        } catch (_: SecurityException) {
            null
        }

        when (bondState) {
            BluetoothDevice.BOND_BONDED -> {
                _state.update {
                    it?.copy(
                        isAlreadyBonded = true,
                        phase = NearbyPairingPhase.CONNECTING,
                        failureIsCanceled = false,
                    )
                }
                schedulePairingTimeout(appCtx)
                requestAudioProfilesAndProtocolConnect(appCtx, device)
            }

            BluetoothDevice.BOND_BONDING -> {
                _state.update { it?.copy(phase = NearbyPairingPhase.PAIRING, failureIsCanceled = false) }
                schedulePairingTimeout(appCtx)
            }

            else -> {
                _state.update { it?.copy(phase = NearbyPairingPhase.PAIRING, failureIsCanceled = false) }
                schedulePairingTimeout(appCtx)
                if (NearbySightingTracker.needsClassicAudioResolution(current.deviceType, majorClass)) {
                    MoondropStateStore.log(
                        "Resolving Classic BR/EDR audio address for ${if (BuildConfig.DEBUG) current.deviceName else current.displayModel}",
                    )
                    startTargetedClassicLookupThenBond(appCtx, adapter, current.deviceName, device)
                } else {
                    initiateBond(appCtx, device)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun findMatchingBondedAudioDevice(
        adapter: BluetoothAdapter?,
        targetName: String,
    ): BluetoothDevice? {
        val bonded = try {
            adapter?.bondedDevices
        } catch (_: SecurityException) {
            null
        } ?: return null
        return bonded.firstOrNull { dev ->
            val devName = try {
                dev.name?.trim()
            } catch (_: SecurityException) {
                null
            }
            val devType = try {
                dev.type
            } catch (_: SecurityException) {
                BluetoothDevice.DEVICE_TYPE_UNKNOWN
            }
            val major = try {
                dev.bluetoothClass?.majorDeviceClass
            } catch (_: SecurityException) {
                null
            }
            NearbySightingTracker.isClassicAudioCandidate(devName, targetName, devType, major)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startTargetedClassicLookupThenBond(
        context: Context,
        adapter: BluetoothAdapter,
        targetName: String,
        fallbackBleDevice: BluetoothDevice,
    ) {
        synchronized(stateLock) {
            classicLookupTargetName = targetName
            classicLookupFallbackDevice = fallbackBleDevice
            if (!classicDiscoveryReceiverRegistered) {
                val foundFilter = IntentFilter().apply {
                    addAction(BluetoothDevice.ACTION_FOUND)
                    addAction(BluetoothDevice.ACTION_NAME_CHANGED)
                }
                // Android 14+ delivers package-targeted ACTION_FOUND from com.android.bluetooth (uid=1002),
                // which is rejected unless the receiver specifies RECEIVER_EXPORTED.
                ContextCompat.registerReceiver(
                    context.applicationContext,
                    classicDiscoveryReceiver,
                    foundFilter,
                    ContextCompat.RECEIVER_EXPORTED,
                )
                classicDiscoveryReceiverRegistered = true
            }
            classicLookupTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
            val timeout = Runnable {
                val fallback = synchronized(stateLock) {
                    val fb = classicLookupFallbackDevice
                    stopClassicLookupLocked(context)
                    fb
                }
                if (fallback != null && _state.value?.phase == NearbyPairingPhase.PAIRING) {
                    MoondropStateStore.log("Classic lookup timed out; bonding via detected BLE device")
                    initiateBond(context, fallback)
                }
            }
            classicLookupTimeoutRunnable = timeout
            mainHandler.postDelayed(timeout, CLASSIC_LOOKUP_TIMEOUT_MS)
        }
        val started = try {
            if (adapter.isDiscovering) adapter.cancelDiscovery()
            adapter.startDiscovery()
        } catch (_: Throwable) {
            false
        }
        if (!started) {
            synchronized(stateLock) { stopClassicLookupLocked(context) }
            initiateBond(context, fallbackBleDevice)
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleClassicDeviceFound(
        context: Context,
        found: BluetoothDevice,
        targetName: String,
        extraName: String? = null,
        extraClass: BluetoothClass? = null,
    ) {
        val foundType = try {
            found.type
        } catch (_: SecurityException) {
            BluetoothDevice.DEVICE_TYPE_UNKNOWN
        }
        val foundMajor = extraClass?.majorDeviceClass ?: try {
            found.bluetoothClass?.majorDeviceClass
        } catch (_: SecurityException) {
            null
        }
        val foundName = extraName?.trim()?.takeIf { it.isNotEmpty() } ?: try {
            found.name?.trim()
        } catch (_: SecurityException) {
            null
        }
        if (!NearbySightingTracker.isClassicAudioCandidate(foundName, targetName, foundType, foundMajor)) return

        synchronized(stateLock) {
            if (classicLookupTargetName == null) return
            stopClassicLookupLocked(context)
        }
        MoondropStateStore.log(
            "Resolved Classic BR/EDR audio device: ${if (BuildConfig.DEBUG) "${found.address} ($foundName)" else "audio headset"}",
        )
        _state.update {
            it?.copy(
                macAddress = found.address ?: it.macAddress,
                deviceType = foundType,
            )
        }
        initiateBond(context, found)
    }

    @SuppressLint("MissingPermission")
    private fun initiateBond(context: Context, device: BluetoothDevice) {
        val started = try {
            device.createBond()
        } catch (e: SecurityException) {
            MoondropStateStore.log("createBond permission denied: ${e.message}")
            false
        } catch (e: Throwable) {
            MoondropStateStore.log("createBond failed: ${e.message}")
            false
        }
        if (!started) {
            val nowBonded = try {
                device.bondState == BluetoothDevice.BOND_BONDED
            } catch (_: SecurityException) {
                false
            }
            if (nowBonded) {
                _state.update {
                    it?.copy(
                        isAlreadyBonded = true,
                        phase = NearbyPairingPhase.CONNECTING,
                        failureIsCanceled = false,
                    )
                }
                requestAudioProfilesAndProtocolConnect(context, device)
            } else {
                synchronized(stateLock) { cancelPendingTimersLocked() }
                _state.update { it?.copy(phase = NearbyPairingPhase.FAILED, failureIsCanceled = false) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleBondStateChanged(
        context: Context,
        device: BluetoothDevice,
        prevState: Int,
        newState: Int,
    ) {
        val current = _state.value ?: return
        if (current.isSimulated) return
        val devAddr = device.address ?: return
        val devName = try {
            device.name?.trim()
        } catch (_: SecurityException) {
            null
        }
        val matchesCurrent = devAddr.equals(current.macAddress, ignoreCase = true) ||
            (!devName.isNullOrBlank() && devName.equals(current.deviceName, ignoreCase = true))
        if (!matchesCurrent) return

        when (newState) {
            BluetoothDevice.BOND_BONDING -> {
                _state.update {
                    it?.copy(
                        macAddress = devAddr,
                        phase = NearbyPairingPhase.PAIRING,
                        failureIsCanceled = false,
                    )
                }
                schedulePairingTimeout(context)
            }

            BluetoothDevice.BOND_BONDED -> {
                MoondropStateStore.log("Nearby device bonded: ${if (BuildConfig.DEBUG) devName ?: current.displayModel else current.displayModel}")
                _state.update {
                    it?.copy(
                        macAddress = devAddr,
                        isAlreadyBonded = true,
                        phase = NearbyPairingPhase.CONNECTING,
                        failureIsCanceled = false,
                    )
                }
                schedulePairingTimeout(context)
                requestAudioProfilesAndProtocolConnect(context, device)
            }

            BluetoothDevice.BOND_NONE -> {
                if (prevState == BluetoothDevice.BOND_BONDING || current.phase == NearbyPairingPhase.PAIRING) {
                    synchronized(stateLock) {
                        cancelPendingTimersLocked()
                        stopClassicLookupLocked(context)
                    }
                    _state.update {
                        it?.copy(
                            phase = NearbyPairingPhase.FAILED,
                            failureIsCanceled = true,
                        )
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestAudioProfilesAndProtocolConnect(context: Context, device: BluetoothDevice) {
        val display = _state.value?.displayModel ?: device.name.orEmpty()
        DeviceArtworkCache.prefetchAsync(context, display)
        MoondropProtocolClient.refreshKnownDevices(context)
        MoondropProtocolClient.inspectDevice(context, device, forceReconnect = true, delayMs = 900L)

        // Best-effort A2DP + HFP profile proxy connect (OS usually auto-connects after bonding;
        // for already-bonded devices, invoking hidden connect() if accessible speeds up reconnect).
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return
        for (profileId in intArrayOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)) {
            try {
                adapter.getProfileProxy(
                    context,
                    object : BluetoothProfile.ServiceListener {
                        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                            try {
                                val connectMethod = proxy.javaClass.getMethod("connect", BluetoothDevice::class.java)
                                connectMethod.invoke(proxy, device)
                            } catch (_: Throwable) {
                            } finally {
                                try {
                                    adapter.closeProfileProxy(profile, proxy)
                                } catch (_: Throwable) {
                                }
                            }
                        }

                        override fun onServiceDisconnected(profile: Int) = Unit
                    },
                    profileId,
                )
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Called when a real Moondrop Bluetooth device connects at OS/protocol level.
     * Clears any matching nearby-pairing overlay cleanly so [PopupActivity] morphs in-place
     * into the live battery + ANC card, and pauses passive BLE scanning.
     *
     * Returns `true` if an open nearby-pairing popup already owns the transition (so caller
     * doesn't need to re-fire a separate popup launch).
     */
    fun onMoondropDeviceConnected(
        context: Context,
        macAddress: String?,
        deviceName: String? = null,
    ): Boolean {
        val current = _state.value
        val sameModel = current != null && !deviceName.isNullOrBlank() && (
            deviceName.trim().equals(current.deviceName, ignoreCase = true) ||
                DeviceProfiles.resolveBt(deviceName).let { p ->
                    p.keyword != "DEFAULT" && p.keyword == DeviceProfiles.resolveBt(current.deviceName).keyword
                }
            )
        val matchedNearby = current != null && !current.isSimulated && (
            macAddress.isNullOrBlank() ||
                current.macAddress.equals(macAddress, ignoreCase = true) ||
                current.bleMacAddress.equals(macAddress, ignoreCase = true) ||
                sameModel ||
                current.phase == NearbyPairingPhase.CONNECTING ||
                current.phase == NearbyPairingPhase.PAIRING
            )
        if (matchedNearby) {
            val storeNow = MoondropStateStore.state.value
            val storeReady = storeNow.isConnected &&
                (macAddress.isNullOrBlank() || storeNow.macAddress.equals(macAddress, ignoreCase = true))
            if (storeReady) {
                synchronized(stateLock) {
                    cancelPendingTimersLocked()
                    stopClassicLookupLocked(context)
                    _state.value = null
                }
                if (!macAddress.isNullOrBlank()) {
                    tracker.clearCooldown(macAddress)
                }
                if (!current.bleMacAddress.equals(macAddress, ignoreCase = true)) {
                    tracker.clearCooldown(current.bleMacAddress)
                }
            } else {
                _state.update {
                    it?.copy(
                        macAddress = macAddress?.takeIf { m -> m.isNotBlank() } ?: it.macAddress,
                        isAlreadyBonded = true,
                        phase = NearbyPairingPhase.CONNECTING,
                        failureIsCanceled = false,
                    )
                }
            }
        }
        refreshScanningState(context)
        return matchedNearby
    }

    fun onMoondropDeviceDisconnected(context: Context) {
        refreshScanningState(context)
    }

    fun dismissCurrent(context: Context, applyCooldown: Boolean) {
        val current = synchronized(stateLock) {
            val prev = _state.value
            cancelPendingTimersLocked()
            stopClassicLookupLocked(context)
            _state.value = null
            prev
        }
        if (applyCooldown && current != null && !current.isSimulated) {
            val nowMs = System.currentTimeMillis()
            tracker.markDismissed(current.bleMacAddress, nowMs)
            if (!current.macAddress.equals(current.bleMacAddress, ignoreCase = true)) {
                tracker.markDismissed(current.macAddress, nowMs)
            }
        }
        refreshScanningState(context)
    }

    /**
     * Debug-only preview trigger for testing the Nearby Pairing Popup across all 4 themes
     * and watching the full `Detected -> Pairing -> Connecting -> Connected` morph without
     * unpairing real earbuds.
     */
    fun triggerDebugPreview(context: Context) {
        if (!BuildConfig.DEBUG) return
        val appCtx = context.applicationContext
        appContext = appCtx
        val profile = DeviceProfiles.resolveBt("MOONDROP Space Travel 2")
        DeviceArtworkCache.prefetchAsync(appCtx, profile.displayModel)
        synchronized(stateLock) {
            cancelPendingTimersLocked()
            _state.value = NearbyPairingUiState(
                deviceName = "Space Travel 2",
                displayModel = profile.displayModel,
                macAddress = SIM_NEARBY_MAC,
                imageRes = profile.imageRes,
                rssi = -62,
                isAlreadyBonded = false,
                deviceType = BluetoothDevice.DEVICE_TYPE_DUAL,
                phase = NearbyPairingPhase.DETECTED,
                isSimulated = true,
            )
        }
        context.startActivity(
            Intent(context, PopupActivity::class.java).apply {
                putExtra(PopupActivity.EXTRA_IS_PREVIEW, true)
                putExtra(PopupActivity.EXTRA_NEARBY_MODE, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
        )
    }

    private fun runSimulatedConnectSequence(context: Context) {
        if (!BuildConfig.DEBUG) return
        synchronized(stateLock) {
            simStepRunnable?.let { mainHandler.removeCallbacks(it) }
        }
        _state.update { it?.copy(phase = NearbyPairingPhase.PAIRING, failureIsCanceled = false) }
        val stepToConnecting = Runnable {
            if (_state.value?.isSimulated != true) return@Runnable
            _state.update { it?.copy(phase = NearbyPairingPhase.CONNECTING) }
            val stepToConnected = Runnable {
                if (_state.value?.isSimulated != true) return@Runnable
                MoondropStateStore.loadDemoSpaceTravel2()
                _state.value = null
            }
            synchronized(stateLock) { simStepRunnable = stepToConnected }
            mainHandler.postDelayed(stepToConnected, 1000L)
        }
        synchronized(stateLock) { simStepRunnable = stepToConnecting }
        mainHandler.postDelayed(stepToConnecting, 1000L)
    }

    private fun schedulePairingTimeout(context: Context) {
        synchronized(stateLock) {
            pairingTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
            val timeout = Runnable {
                val cur = _state.value ?: return@Runnable
                if (cur.phase == NearbyPairingPhase.PAIRING || cur.phase == NearbyPairingPhase.CONNECTING) {
                    synchronized(stateLock) { stopClassicLookupLocked(context) }
                    _state.update { it?.copy(phase = NearbyPairingPhase.FAILED, failureIsCanceled = false) }
                }
            }
            pairingTimeoutRunnable = timeout
            mainHandler.postDelayed(timeout, PAIRING_TIMEOUT_MS)
        }
    }

    private fun cancelPendingTimersLocked() {
        pairingTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        pairingTimeoutRunnable = null
        classicLookupTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        classicLookupTimeoutRunnable = null
        simStepRunnable?.let { mainHandler.removeCallbacks(it) }
        simStepRunnable = null
    }

    @SuppressLint("MissingPermission")
    private fun stopClassicLookupLocked(context: Context) {
        classicLookupTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        classicLookupTimeoutRunnable = null
        val wasActive = classicLookupTargetName != null
        classicLookupTargetName = null
        classicLookupFallbackDevice = null
        if (classicDiscoveryReceiverRegistered) {
            try {
                context.applicationContext.unregisterReceiver(classicDiscoveryReceiver)
            } catch (_: IllegalArgumentException) {
            }
            classicDiscoveryReceiverRegistered = false
        }
        if (wasActive) {
            try {
                val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
                if (adapter?.isDiscovering == true) {
                    adapter.cancelDiscovery()
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun extractBluetoothClass(intent: Intent): BluetoothClass? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_CLASS, BluetoothClass::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_CLASS)
        }
    } catch (_: Throwable) {
        null
    }

    private fun extractBluetoothDevice(intent: Intent): BluetoothDevice? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    } catch (_: Throwable) {
        null
    }
}
