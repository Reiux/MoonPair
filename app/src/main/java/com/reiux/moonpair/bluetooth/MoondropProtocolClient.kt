package com.reiux.moonpair.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.network.DeviceArtworkCache
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.service.AncTileService
import com.reiux.moonpair.usb.UsbEchoAClient
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Pure BLE GAIA framing helpers for Airoha's 4-byte BLE wrapper (`[0xFF, 0x01, 0x00, len]`,
 * matching official Moondrop Link `Ll23.i` / `Lk23.invoke`) so unit tests can verify them on JVM.
 */
internal object GaiaBleFraming {
    private const val SOF = 0xFF
    private const val GAIA_VENDOR_QUALCOMM = 0x001D

    fun isAirohaWrapped(bytes: ByteArray): Boolean =
        bytes.size >= 8 &&
            (bytes[0].toInt() and 0xFF) == SOF &&
            (bytes[1].toInt() and 0xFF) == 0x01 &&
            (bytes[2].toInt() and 0xFF) == 0x00 &&
            (bytes[4].toInt() and 0xFF) == 0x00 &&
            (bytes[5].toInt() and 0xFF) == GAIA_VENDOR_QUALCOMM

    fun unwrap(bytes: ByteArray): ByteArray =
        if (isAirohaWrapped(bytes)) bytes.copyOfRange(4, bytes.size) else bytes

    fun wrap(pdu: ByteArray, useAirohaWrapper: Boolean): ByteArray {
        if (!useAirohaWrapper) return pdu
        val wrapped = ByteArray(4 + pdu.size)
        wrapped[0] = SOF.toByte()
        wrapped[1] = 0x01
        wrapped[2] = 0x00
        wrapped[3] = (pdu.size and 0xFF).toByte()
        pdu.copyInto(wrapped, destinationOffset = 4)
        return wrapped
    }
}

internal class EqPreviewSequencer {
    private val seq = AtomicInteger(0)

    fun next(): Int = seq.incrementAndGet()

    fun isCurrent(expectedSeq: Int): Boolean = seq.get() == expectedSeq
}

internal object CustomAncOverrideMapper {
    fun txCode(mode: AncMode, customMap: List<Int>): Int? {
        if (customMap.size < 4) return null
        return when (mode) {
            AncMode.NORMAL -> customMap[0]
            AncMode.ANC -> customMap[1]
            AncMode.TRANSPARENCY -> customMap[2]
            AncMode.WIND -> customMap[3]
            AncMode.ADAPTIVE -> customMap.getOrNull(4)
        }
    }

    fun rxMode(dev: Int, customMap: List<Int>): AncMode? {
        if (customMap.size < 4) return null
        return when {
            dev == customMap[0] -> AncMode.NORMAL
            dev == customMap[1] -> AncMode.ANC
            dev == customMap[2] -> AncMode.TRANSPARENCY
            dev == customMap[3] -> AncMode.WIND
            customMap.size >= 5 && dev == customMap[4] -> AncMode.ADAPTIVE
            else -> null
        }
    }
}

internal data class BatteryReading(
    val percent: Int,
    val isCharging: Boolean?,
)

internal object GaiaBatteryDecoder {
    /**
     * Decodes a GAIA battery byte:
     * - `1..100`: online percentage, charging state unknown (`null`, e.g., Bluetrum ST2).
     * - `129..228` (`0x80 | 1..100`): Jieli / BES charging bit 7 set -> `isCharging = true`.
     * - `0` or `>= 229` (`0xFF`): offline / in-case (`null`).
     */
    fun decode(raw: Int): BatteryReading? = when {
        raw in 1..100 -> BatteryReading(percent = raw, isCharging = null)
        raw in 129..228 -> BatteryReading(percent = raw and 0x7F, isCharging = true)
        else -> null
    }
}

object MoondropProtocolClient {

    private const val TAG = "MoondropProtocol"

    val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")
    val GAIA_RFCOMM_UUID: UUID = UUID.fromString("00001107-d102-11e1-9b23-00025b00a5a5")
    val GAIA_SERVICE_UUID: UUID = UUID.fromString("00001100-d102-11e1-9b23-00025b00a5a5")
    val GAIA_CMD_UUID: UUID = UUID.fromString("00001101-d102-11e1-9b23-00025b00a5a5")
    val GAIA_RSP_UUID: UUID = UUID.fromString("00001102-d102-11e1-9b23-00025b00a5a5")
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private const val GAIA_VENDOR_QUALCOMM = 0x001D
    private const val SOF = 0xFF
    private const val FLAG_CHECKSUM = 0x01
    private const val FLAG_LENGTH_EXTENSION = 0x02

    private const val PDU_COMMAND = 0
    private const val PDU_NOTIFICATION = 1
    private const val PDU_RESPONSE = 2
    private const val PDU_ERROR = 3

    private const val F_BASIC = 0x00
    private const val F_EARBUD = 0x01
    private const val F_ANC_V1 = 0x02
    private const val F_MUSIC_PROCESSING = 0x05
    private const val F_AUDIO_CURATION = 0x08
    private const val F_BATTERY = 0x0D
    private const val F_VOICE = 0x0E
    private const val F_CODEC_TYPE = 0x10
    private const val F_LIGHT_SENSOR = 0x11
    private const val F_SPATIAL_AUDIO = 0x12
    private const val F_ONEBRINGTWO = 0x14
    private const val F_TOUCHV2 = 0x16
    private const val F_TOUCHV3 = 0x1A
    private const val F_DYBASS = 0x1B
    private const val F_TOUCHV4 = 0x1F
    private const val F_ANC_V2 = 0x20
    private const val F_ANC_V3 = 0x21

    private const val C_EARBUD_GET_DEFAULT_ACTION = 0x01
    private const val C_EARBUD_GET_CURRENT_ACTION = 0x02
    private const val C_EARBUD_SET_BUTTON_ACTION = 0x03

    private const val C_BASIC_GET_GAIA_VERSION = 0x00
    private const val C_BASIC_GET_SUPPORTED_FEATURES = 0x01
    private const val C_BASIC_GET_SUPPORTED_FEATURES_NEXT = 0x02
    private const val C_BASIC_GET_SERIAL_NUMBER = 0x03
    private const val C_BASIC_GET_APPLICATION_VERSION = 0x05
    private const val C_BASIC_REGISTER_NOTIFICATION = 0x07
    private const val C_BASIC_GET_EARBUD_COLOR = 0x12
    private const val C_BASIC_GET_EARBUD_SN_L = 0x14
    private const val C_BASIC_GET_EARBUD_SN_R = 0x15

    private const val C_BATT_GET_SUPPORTED = 0x00
    private const val C_BATT_GET_BATTERY_LEVELS = 0x01
    private const val STATUS_POLL_INTERVAL_MS = 3000L
    private const val ROLE_SWITCH_RECONNECT_DELAY_MS = 1600L
    private const val ROLE_SWITCH_RECONNECT_COOLDOWN_MS = 15_000L
    private const val SILENT_POLLS_BEFORE_RECOVER = 3

    private const val C_AC_GET_CURRENT_MODE = 0x03
    private const val C_AC_SET_MODE = 0x04
    private const val C_AC_GET_SWITCH_CONF = 0x29
    private const val C_AC_SET_SWITCH_CONF = 0x2A

    private const val C_ANC2_GET_CURRENT_MODE = 0x03
    private const val C_ANC2_SET_MODE = 0x04

    // Official V3AncV3Plugin (classes2.dex Lgl5; feature 0x21)
    private const val C_ANC3_GET_CURRENT_MODE = 0x03
    private const val C_ANC3_SET_MODE = 0x04
    private const val C_ANC3_GET_ANTI_WIND = 0x05
    private const val C_ANC3_SET_ANTI_WIND = 0x06
    private const val C_ANC3_SET_STRENGTH = 0x07
    private const val C_ANC3_GET_STRENGTH = 0x08

    private const val C_TOUCH_V2_V3_GET_DEFAULT = 0x01
    private const val C_TOUCH_V2_V3_GET_CURRENT = 0x02
    private const val C_TOUCH_V2_V3_SET = 0x03
    private const val C_TOUCH_V4_GET_KNOCK = 0x01
    private const val C_TOUCH_V4_SET_KNOCK = 0x02
    private const val C_TOUCH_V4_GET_DEFAULT = 0x03
    private const val C_TOUCH_V4_GET_CURRENT = 0x04
    private const val C_TOUCH_V4_SET = 0x05

    private const val C_ANC1_SET_STATE = 0x02

    private const val C_GAIN_GET = 0x01
    private const val C_GAIN_SET = 0x02

    private const val C_VOICE_GET = 0x01
    private const val C_VOICE_SET = 0x02

    private const val C_CODEC_GET_LC3 = 0x01
    private const val C_CODEC_GET_LDAC = 0x02
    private const val C_CODEC_SET_LC3 = 0x03
    private const val C_CODEC_SET_LDAC = 0x04
    private const val C_CODEC_GET_LHDC = 0x05
    private const val C_CODEC_SET_LHDC = 0x06

    private const val C_SENSOR_GET = 0x01
    private const val C_SENSOR_SET = 0x02

    private const val C_DYBASS_GET = 0x01
    private const val C_DYBASS_SET = 0x02

    private const val C_LED_GET = 0x01
    private const val C_LED_SET = 0x02

    private const val C_DUAL_GET_STATE = 0x01
    private const val C_DUAL_SET_STATE = 0x02
    private const val C_DUAL_GET_TIMEOUT = 0x03
    private const val C_DUAL_SET_TIMEOUT = 0x04
    private const val C_DUAL_GET_CURRENT_DEVICE = 0x05
    private const val C_DUAL_GET_NEXT_DEVICE = 0x06
    private const val C_DUAL_DISCONNECT_DEVICE = 0x07

    private const val C_SPATIAL_GET_STATE = 0x01
    private const val C_SPATIAL_SET_STATE = 0x02
    private const val C_SPATIAL_GET_TRACKING = 0x03
    private const val C_SPATIAL_SET_TRACKING = 0x04

    private const val C_EQ_GET_PRESETS = 0x01
    private const val C_EQ_GET_CURRENT_PRESET = 0x02
    private const val C_EQ_SET_PRESET = 0x03
    private const val C_EQ_GET_USER_CURVE = 0x05
    private const val C_EQ_SET_USER_CURVE = 0x06
    private const val C_EQ_SET_AIROHA_META = 0x07

    private const val FRAME_V4 = 0
    private const val FRAME_V3 = 1
    private const val FRAME_BARE = 2
    private const val FRAME_V1 = 3

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var socket: BluetoothSocket? = null

    private val linkLock = Any()

    @Volatile
    private var activeGatt: BluetoothGatt? = null

    @Volatile
    private var bleCmdChar: BluetoothGattCharacteristic? = null

    private val rfcommRunning = AtomicBoolean(false)
    private val bleReady = AtomicBoolean(false)
    private val connectingInFlight = AtomicBoolean(false)

    // Serialized BLE GATT write queue (prevents Android BluetoothGatt from dropping concurrent writes)
    private val bleWriteLock = Any()
    private val bleWriteQueue = ArrayDeque<ByteArray>()
    private var bleWriteInFlight: Boolean = false
    private var bleWriteWatchdog: Runnable? = null
    private var bleMtuTimeoutRunnable: Runnable? = null
    private var bleDiscoveryStarted: Boolean = false
    private var bleWriteRetryRunnable: Runnable? = null
    @Volatile
    private var bleUseAirohaWrapper: Boolean = false
    @Volatile
    private var bleConnectingAddress: String? = null
    @Volatile
    private var ancV3AntiWindEnabled: Boolean = false

    private fun clearBleWriteQueueLocked() {
        bleWriteQueue.clear()
        bleWriteInFlight = false
        bleWriteWatchdog?.let { mainHandler.removeCallbacks(it) }
        bleWriteWatchdog = null
        bleWriteRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        bleWriteRetryRunnable = null
    }

    private fun clearBleWriteQueue() {
        synchronized(bleWriteLock) {
            clearBleWriteQueueLocked()
        }
    }

    private fun cancelBleMtuTimeoutLocked() {
        bleMtuTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        bleMtuTimeoutRunnable = null
        bleDiscoveryStarted = false
    }

    private fun detachActiveGattLocked(expectedGatt: BluetoothGatt? = null): BluetoothGatt? {
        val current = activeGatt
        if (expectedGatt != null && current !== expectedGatt) {
            return null
        }
        activeGatt = null
        bleReady.set(false)
        bleCmdChar = null
        bleUseAirohaWrapper = false
        bleConnectingAddress = null
        cancelBleMtuTimeoutLocked()
        return current
    }

    @Volatile
    private var intentionalClose: Boolean = false

    @Volatile
    private var connectingAddress: String? = null

    @Volatile
    private var connectedDevice: BluetoothDevice? = null

    @Volatile
    private var activeProfile: DeviceProfile = DeviceProfiles.DEFAULT

    @Volatile
    private var lockedFrameMode: Int = -1

    @Volatile
    private var currentFrameMode: Int = FRAME_V4

    @Volatile
    private var detectedAncPath: Int = -1

    @Volatile
    private var receivedAnyGaia: Boolean = false

    @Volatile
    private var lastRawEqSize: Int = 0

    @Volatile
    private var lastEqHasPreamp: Boolean = true

    @Volatile
    private var lastEqBandCount: Int = 0

    @Volatile
    private var eqFollowUpRequested: Boolean = false

    @Volatile
    private var eqEmptyFallbackRetried: Boolean = false

    private val eqBandBufferLock = Any()
    private val eqReceivedBands = LinkedHashMap<Int, PeEqCodec.Band>()
    private var eqReceivedPreampDb: Float = 0f

    @Volatile
    private var lastRefreshMs: Long = 0L

    @Volatile
    private var lastGaiaRxMs: Long = 0L

    @Volatile
    private var consecutiveSilentPolls: Int = 0

    @Volatile
    private var lastAutoRecoverMs: Long = 0L

    private val roleSwitchRecoverLock = Any()

    @Volatile
    private var pendingConnectRunnable: Runnable? = null

    @Volatile
    private var pendingRoleSwitchRecoverRunnable: Runnable? = null

    private fun cancelPendingRoleSwitchRecover() {
        synchronized(roleSwitchRecoverLock) {
            pendingRoleSwitchRecoverRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingRoleSwitchRecoverRunnable = null
        }
    }

    @SuppressLint("MissingPermission")
    private fun scheduleRoleSwitchAutoRecover(context: Context, device: BluetoothDevice, reason: String) {
        val targetAddr = device.address
        synchronized(roleSwitchRecoverLock) {
            if (intentionalClose) return
            val now = System.currentTimeMillis()
            if (now - lastAutoRecoverMs < ROLE_SWITCH_RECONNECT_COOLDOWN_MS) {
                return
            }
            lastAutoRecoverMs = now
            pendingRoleSwitchRecoverRunnable?.let { mainHandler.removeCallbacks(it) }
            val runnable = Runnable {
                synchronized(roleSwitchRecoverLock) {
                    pendingRoleSwitchRecoverRunnable = null
                    if (intentionalClose) return@Runnable
                }
                val state = MoondropStateStore.state.value
                if (state.isUsbDevice || state.isSimulatedDevice || state.macAddress != targetAddr) return@Runnable
                if (!isDeviceConnectedAtOs(device)) return@Runnable
                logInfo("Auto-recovering GAIA link ($reason)...")
                inspectDevice(context, device, forceReconnect = true, delayMs = 0L)
            }
            pendingRoleSwitchRecoverRunnable = runnable
            mainHandler.postDelayed(runnable, ROLE_SWITCH_RECONNECT_DELAY_MS)
        }
    }

    private val bleReconnectLock = Any()
    private var pendingBleReconnectSuccess: (() -> Unit)? = null
    private var pendingBleReconnectFailure: (() -> Unit)? = null
    private var pendingBleReconnectTimeout: Runnable? = null

    private fun clearPendingBleReconnect() {
        synchronized(bleReconnectLock) {
            pendingBleReconnectTimeout?.let { mainHandler.removeCallbacks(it) }
            pendingBleReconnectTimeout = null
            pendingBleReconnectSuccess = null
            pendingBleReconnectFailure = null
        }
    }

    private fun armPendingBleReconnect(
        onSuccess: () -> Unit,
        onFailure: () -> Unit,
        timeoutMs: Long = 6000L,
    ) {
        synchronized(bleReconnectLock) {
            pendingBleReconnectTimeout?.let { mainHandler.removeCallbacks(it) }
            pendingBleReconnectSuccess = onSuccess
            pendingBleReconnectFailure = onFailure
            lateinit var timeoutTask: Runnable
            timeoutTask = Runnable {
                val fail = synchronized(bleReconnectLock) {
                    if (pendingBleReconnectTimeout !== timeoutTask) return@synchronized null
                    pendingBleReconnectTimeout = null
                    pendingBleReconnectSuccess = null
                    val cb = pendingBleReconnectFailure
                    pendingBleReconnectFailure = null
                    cb
                }
                fail?.invoke()
            }
            pendingBleReconnectTimeout = timeoutTask
            mainHandler.postDelayed(timeoutTask, timeoutMs)
        }
    }

    private fun takePendingBleReconnectSuccess(): (() -> Unit)? = synchronized(bleReconnectLock) {
        val cb = pendingBleReconnectSuccess
        pendingBleReconnectTimeout?.let { mainHandler.removeCallbacks(it) }
        pendingBleReconnectTimeout = null
        pendingBleReconnectSuccess = null
        pendingBleReconnectFailure = null
        cb
    }

    private fun takePendingBleReconnectCallbacks(): Pair<(() -> Unit)?, (() -> Unit)?> = synchronized(bleReconnectLock) {
        val pair = pendingBleReconnectSuccess to pendingBleReconnectFailure
        pendingBleReconnectTimeout?.let { mainHandler.removeCallbacks(it) }
        pendingBleReconnectTimeout = null
        pendingBleReconnectSuccess = null
        pendingBleReconnectFailure = null
        pair
    }

    private fun invokeAndClearBleReconnectFailure() {
        val fail = synchronized(bleReconnectLock) {
            val cb = pendingBleReconnectFailure
            pendingBleReconnectTimeout?.let { mainHandler.removeCallbacks(it) }
            pendingBleReconnectTimeout = null
            pendingBleReconnectSuccess = null
            pendingBleReconnectFailure = null
            cb
        }
        if (fail != null) {
            mainHandler.post(fail)
        }
    }

    @Volatile
    private var pendingDualStateReadback: Runnable? = null

    @Volatile
    private var lastDualStateWriteMs: Long = 0L

    @Volatile
    private var lastAncSwitchWriteMs: Long = 0L

    @Volatile
    private var ancSwitchOrderWrittenThisSession: Boolean = false

    @Volatile
    private var pendingDualTimeoutReadback: Runnable? = null

    @Volatile
    private var lastDualTimeoutWriteMs: Long = 0L

    private val supportedFeatures: MutableSet<Int> = ConcurrentHashMap.newKeySet<Int>()
    private val registeredNotifications: MutableSet<Int> = ConcurrentHashMap.newKeySet<Int>()
    private val featurePageCount = AtomicInteger(0)
    private val eqPreviewSequencer = EqPreviewSequencer()
    private val supportedBatteryIds = LinkedHashSet<Int>()
    @Volatile
    private var batterySplitRetried: Boolean = false

    @Volatile
    private var caseBatteryQueryRejected: Boolean = false
    private val rxBuffer = ArrayList<Byte>(512)

    private val probeTimerLock = Any()
    private var pendingProbeBackfillRunnable: Runnable? = null
    private var pendingFrameV3FallbackRunnable: Runnable? = null
    private var pendingFrameV1FallbackRunnable: Runnable? = null
    private var pendingFrameBareFallbackRunnable: Runnable? = null
    private var pendingBleAirohaFallbackRunnable: Runnable? = null

    private fun cancelPendingProbeRunnables() {
        synchronized(probeTimerLock) {
            pendingProbeBackfillRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingProbeBackfillRunnable = null
            pendingFrameV3FallbackRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingFrameV3FallbackRunnable = null
            pendingFrameV1FallbackRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingFrameV1FallbackRunnable = null
            pendingFrameBareFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingFrameBareFallbackRunnable = null
            pendingBleAirohaFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingBleAirohaFallbackRunnable = null
        }
    }

    private fun hasBtConnectPerm(context: Context?): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val ctx = context ?: return false
        return ContextCompat.checkSelfPermission(
            ctx,
            Manifest.permission.BLUETOOTH_CONNECT,
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice?, context: Context? = appContext): String? {
        if (device == null || !hasBtConnectPerm(context)) return null
        return try {
            device.name
        } catch (_: SecurityException) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private fun safeBondedDevices(context: Context): Set<BluetoothDevice> {
        if (!hasBtConnectPerm(context)) return emptySet()
        val btManager = context.getSystemService(BluetoothManager::class.java)
        return try {
            btManager?.adapter?.bondedDevices.orEmpty()
        } catch (_: SecurityException) {
            emptySet()
        }
    }

    private fun updateBtDeviceState(
        expectedMac: String,
        transform: (MoondropDeviceState) -> MoondropDeviceState,
    ) {
        MoondropStateStore.updateForDevice(expectedMac) { cur ->
            if (cur.isUsbDevice) cur else transform(cur)
        }
    }

    fun isMoondropDevice(name: String?): Boolean = DeviceProfiles.isMoondropDevice(name)

    fun isLinkActive(): Boolean =
        (rfcommRunning.get() && socket?.isConnected == true) ||
            synchronized(linkLock) { bleReady.get() && activeGatt != null }

    @SuppressLint("MissingPermission")
    fun isDeviceConnectedAtOs(device: BluetoothDevice): Boolean {
        return try {
            val method = device.javaClass.getMethod("isConnected")
            method.invoke(device) as? Boolean ?: false
        } catch (_: Throwable) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun readSystemBatteryLevel(device: BluetoothDevice): Int? {
        return try {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val level = method.invoke(device) as? Int
            if (level != null && level in 0..100) level else null
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Safely connects to a Moondrop device with single-flight protection & coalescing,
     * preventing rapid RFCOMM open/close storms that can drop the earbuds' ACL link.
     */
    @SuppressLint("MissingPermission")
    fun inspectDevice(
        context: Context,
        device: BluetoothDevice,
        forceReconnect: Boolean = false,
        delayMs: Long = 0L,
    ) {
        if (com.reiux.moonpair.BuildConfig.DEBUG && AppPreferences.settings.value.simulateNoDevices) {
            return
        }
        appContext = context.applicationContext
        val rawName = safeDeviceName(device, context) ?: "MOONDROP Earbuds"
        val profile = DeviceProfiles.resolveBt(rawName)
        activeProfile = profile
        val osConnected = isDeviceConnectedAtOs(device)
        val sysBattery = if (osConnected) readSystemBatteryLevel(device) else null
        DeviceArtworkCache.prefetchAsync(context, rawName)

        // Ensure clean transport switch: snapshot any previous device (e.g. USB DAC),
        // close USB host polling if active, and cleanly restore/init BT state with isUsbDevice = false.
        val prevState = MoondropStateStore.state.value
        if (prevState.macAddress != device.address) {
            MoondropStateStore.saveSnapshotForActive()
            lastEqBandCount = 0
            lastRawEqSize = 0
            if (prevState.isUsbDevice || UsbEchoAClient.isLinkActive()) {
                UsbEchoAClient.disconnect()
            }
            MoondropStateStore.restoreOrInitForDevice(
                name = rawName,
                macAddress = device.address,
                isConnected = osConnected || (isLinkActive() && connectedDevice?.address == device.address),
                isSimulated = false,
                isUsb = false,
            )
        }

        MoondropStateStore.updateForDevice(device.address) {
            it.copy(
                deviceName = rawName,
                activeProfileName = profile.keyword,
                deviceImageRes = profile.imageRes,
                macAddress = device.address,
                isSimulatedDevice = false,
                isUsbDevice = false,
                isSingleBattery = profile.isSingleBattery,
                isSpeaker = profile.isSpeaker,
                isConnected = osConnected || (isLinkActive() && connectedDevice?.address == device.address),
                overallBattery = sysBattery ?: if (osConnected) it.overallBattery else null,
                supportedAncModes = profile.supportedAncModes,
                supportsWind = profile.supportsWind,
                supportsGain = profile.supportsGain,
                supportsLed = profile.supportsLed,
                supportsSpatial = profile.supportsSpatial,
                supportsCaseBattery = profile.supportsCaseBattery || it.supportsCaseBattery,
            )
        }
        syncSystemSurfaces()

        if (!forceReconnect) {
            // Guard 1: already connecting to this exact device -> ignore duplicate triggers
            val alreadyConnecting = synchronized(linkLock) {
                (connectingInFlight.get() && connectingAddress == device.address) ||
                    (bleConnectingAddress == device.address && activeGatt != null && !bleReady.get())
            }
            if (alreadyConnecting) {
                logInfo("Ignored duplicate connect (in-flight for ${device.address})")
                return
            }

            // Guard 2: already connected to this exact device -> never tear down!
            if (isLinkActive() && connectedDevice?.address == device.address) {
                MoondropStateStore.update { it.copy(isConnecting = false, isConnected = true) }
                val now = System.currentTimeMillis()
                if (now - lastRefreshMs > 5000L) {
                    lastRefreshMs = now
                    logInfo("Link active; refreshing battery & status")
                    ioExecutor.execute { queryAllStatus() }
                }
                return
            }
        }

        // Coalesce multiple connect triggers into a single scheduled attempt
        pendingConnectRunnable?.let { mainHandler.removeCallbacks(it) }
        cancelPendingRoleSwitchRecover()
        if (delayMs > 0L) {
            MoondropStateStore.updateForDevice(device.address) { it.copy(isConnecting = true) }
        }
        val runnable = Runnable {
            pendingConnectRunnable = null
            if (!forceReconnect && isLinkActive() && connectedDevice?.address == device.address) {
                return@Runnable
            }
            if (!hasBtConnectPerm(context)) {
                logInfo("Skipped connect: missing BLUETOOTH_CONNECT permission")
                MoondropStateStore.updateForDevice(device.address) { it.copy(isConnecting = false) }
                syncSystemSurfaces()
                return@Runnable
            }
            if (!forceReconnect && !isDeviceConnectedAtOs(device)) {
                logInfo("Skipped RFCOMM connect: ${if (BuildConfig.DEBUG) (safeDeviceName(device, context) ?: rawName) else profile.displayModel} is not connected at OS level")
                MoondropStateStore.update { it.copy(isConnecting = false, isConnected = false) }
                syncSystemSurfaces()
                return@Runnable
            }

            val claimed = synchronized(linkLock) {
                if (!forceReconnect && connectingInFlight.get() && connectingAddress == device.address) {
                    false
                } else {
                    connectingInFlight.set(true)
                    connectingAddress = device.address
                    true
                }
            }
            if (!claimed) return@Runnable
            MoondropStateStore.updateForDevice(device.address) { it.copy(isConnecting = true) }
            logInfo("Connecting to ${if (BuildConfig.DEBUG) rawName else profile.displayModel} (${device.address}), profile=${profile.keyword}")

            ioExecutor.execute {
                try {
                    val hadOpenLink = isLinkActive()
                    if (forceReconnect || !hadOpenLink || connectedDevice?.address != device.address) {
                        closeLinksInternal()
                        if (hadOpenLink) {
                            // Give Qualcomm QCC earbuds time to release the previous RFCOMM channel
                            try {
                                Thread.sleep(if (forceReconnect) 450L else 300L)
                            } catch (_: InterruptedException) {
                            }
                        }
                    }
                    MoondropStateStore.updateForDevice(device.address) { it.copy(isConnecting = true) }
                    connectedDevice = device
                    fun armInspectBleTimeout() {
                        armPendingBleReconnect(
                            onSuccess = {},
                            onFailure = {
                                if (!synchronized(linkLock) { bleReady.get() }) {
                                    logInfo("BLE inspect timeout (7s) for ${device.address}")
                                    closeBleOnlyOnTimeout()
                                }
                                val stillOs = isDeviceConnectedAtOs(device)
                                MoondropStateStore.updateForDevice(device.address) {
                                    it.copy(isConnecting = false, isConnected = stillOs || isLinkActive())
                                }
                                syncSystemSurfaces()
                            },
                            timeoutMs = 7000L,
                        )
                    }
                    if (profile.prefersBleFirst) {
                        armInspectBleTimeout()
                        connectBle(context.applicationContext, device)
                    } else {
                        val ok = connectRfcomm(device)
                        if (!ok && isDeviceConnectedAtOs(device)) {
                            logInfo("RFCOMM unavailable, trying BLE GATT fallback...")
                            armInspectBleTimeout()
                            connectBle(context.applicationContext, device)
                        } else if (!ok) {
                            MoondropStateStore.update {
                                it.copy(isConnecting = false, isConnected = isDeviceConnectedAtOs(device))
                            }
                        }
                    }
                } finally {
                    synchronized(linkLock) {
                        connectingInFlight.set(false)
                        if (connectingAddress == device.address) {
                            connectingAddress = null
                        }
                    }
                }
            }
        }
        pendingConnectRunnable = runnable
        if (delayMs > 0L) {
            mainHandler.postDelayed(runnable, delayMs)
        } else {
            mainHandler.post(runnable)
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshKnownDevices(context: Context): List<KnownMoondropDevice> {
        appContext = context.applicationContext
        UsbEchoAClient.ensureAppContext(context)
        if (com.reiux.moonpair.BuildConfig.DEBUG && AppPreferences.settings.value.simulateNoDevices) {
            disconnect()
            UsbEchoAClient.disconnect()
            MoondropStateStore.update {
                it.copy(
                    knownDevices = emptyList(),
                    deviceName = "",
                    activeProfileName = "DEFAULT",
                    macAddress = "",
                    isSimulatedDevice = false,
                    isUsbDevice = false,
                    isConnected = false,
                    isConnecting = false,
                    firmwareVersion = null,
                    leftBattery = null,
                    rightBattery = null,
                    caseBattery = null,
                    supportsCaseBattery = false,
                    overallBattery = null,
                    earbudColorCode = null,
                    eqHardwareEditable = false,
                )
            }
            return emptyList()
        }
        val bonded = safeBondedDevices(context)

        val usbList = UsbEchoAClient.getKnownUsbDevices(context)

        val realList = (usbList + bonded
            .mapNotNull { dev ->
                val name = safeDeviceName(dev, context) ?: return@mapNotNull null
                if (!isMoondropDevice(name)) return@mapNotNull null
                KnownMoondropDevice(
                    name = name,
                    macAddress = dev.address,
                    isOsConnected = isDeviceConnectedAtOs(dev),
                    isSimulated = false,
                    isUsb = false,
                )
            }
            .sortedWith(compareByDescending<KnownMoondropDevice> { it.isOsConnected }.thenBy { it.name }))

        val includeSimOtherEarbuds = com.reiux.moonpair.BuildConfig.DEBUG &&
            (AppPreferences.settings.value.simulateOtherEarbuds ||
                AppPreferences.settings.value.simulateSecondEarbud)
        val includeSimOfficialUsb = com.reiux.moonpair.BuildConfig.DEBUG &&
            AppPreferences.settings.value.simulateOfficialUsbDacs
        val combined = buildList {
            addAll(realList)
            if (includeSimOtherEarbuds) {
                MoondropStateStore.OTHER_SIM_EARBUD_SPECS.forEach { (simMac, simName) ->
                    add(
                        KnownMoondropDevice(
                            name = simName,
                            macAddress = simMac,
                            isOsConnected = true,
                            isSimulated = true,
                        ),
                    )
                }
            }
            if (includeSimOfficialUsb) {
                MoondropStateStore.OFFICIAL_SIM_USB_SPECS.forEach { (simMac, simName) ->
                    add(
                        KnownMoondropDevice(
                            name = simName,
                            macAddress = simMac,
                            isOsConnected = true,
                            isSimulated = true,
                            isUsb = true,
                        ),
                    )
                }
            }
        }

        MoondropStateStore.update { cur ->
            val firstReal = realList.firstOrNull { it.isOsConnected } ?: realList.firstOrNull()
            if (cur.macAddress.isEmpty() && firstReal != null) {
                val prof = if (firstReal.isUsb) {
                    DeviceProfiles.resolve(firstReal.name)
                } else {
                    DeviceProfiles.resolveBt(firstReal.name)
                }
                val isUsbDev = firstReal.isUsb || prof.isUsbDevice
                val persistedEq = AppPreferences.getCachedDeviceEqProfile(firstReal.macAddress)
                cur.copy(
                    knownDevices = combined,
                    deviceName = firstReal.name,
                    activeProfileName = prof.keyword,
                    deviceImageRes = prof.imageRes,
                    macAddress = firstReal.macAddress,
                    isUsbDevice = isUsbDev,
                    isSingleBattery = if (isUsbDev) false else prof.isSingleBattery,
                    isSpeaker = if (isUsbDev) false else prof.isSpeaker,
                    supportedAncModes = if (isUsbDev) emptyList() else prof.supportedAncModes,
                    supportsWind = if (isUsbDev) false else prof.supportsWind,
                    supportsGain = if (isUsbDev) false else prof.supportsGain,
                    supportsLed = if (isUsbDev) false else prof.supportsLed,
                    supportsSpatial = if (isUsbDev) false else prof.supportsSpatial,
                    supportsCaseBattery = if (isUsbDev) false else prof.supportsCaseBattery,
                    dualDeviceSupported = if (isUsbDev) false else prof.supportsDualDevice,
                    promptSoundSupported = if (isUsbDev) false else prof.supportsPromptSound,
                    promptVoiceSwitchSupported = if (isUsbDev) false else prof.supportsPromptVoiceSwitch,
                    ancSwitchConfSupported = if (isUsbDev) false else prof.supportsAncSwitchConf,
                    touchSupported = if (isUsbDev) false else prof.supportsTouchSettings,
                    usbCapabilities = prof.usbCapabilities ?: cur.usbCapabilities,
                    maxBandCount = prof.defaultBandCount,
                    eqProfile = persistedEq ?: PeEqCodec.defaultPreviewProfile(prof.defaultBandCount),
                )
            } else {
                cur.copy(knownDevices = combined)
            }
        }

        // If user turned off simulation while viewing the simulated device, switch back to a real device
        val cur = MoondropStateStore.state.value
        val turningOffSim = if (com.reiux.moonpair.BuildConfig.DEBUG && cur.isSimulatedDevice) {
            val otherSimMacs = MoondropStateStore.OTHER_SIM_EARBUD_SPECS.map { it.first }.toSet()
            val turningOffSimOtherEarbuds = !includeSimOtherEarbuds && cur.macAddress in otherSimMacs
            val officialSimMacs = MoondropStateStore.OFFICIAL_SIM_USB_SPECS.map { it.first }.toSet()
            val turningOffSimOfficialUsb = !includeSimOfficialUsb && cur.macAddress in officialSimMacs
            turningOffSimOtherEarbuds || turningOffSimOfficialUsb
        } else {
            false
        }
        if (turningOffSim) {
            val fallback = combined.firstOrNull()
            if (fallback != null) {
                switchToDevice(context, fallback.macAddress)
            } else {
                MoondropStateStore.update {
                    it.copy(
                        deviceName = "",
                        activeProfileName = "DEFAULT",
                        macAddress = "",
                        isSimulatedDevice = false,
                        isUsbDevice = false,
                        isConnected = false,
                        isConnecting = false,
                        firmwareVersion = null,
                        dacWorkMode = null,
                        usbOutputMode = null,
                        dacFilterIndex = null,
                        channelBalance = 0,
                        maxBandCount = 5,
                        leftBattery = null,
                        rightBattery = null,
                        caseBattery = null,
                        supportsCaseBattery = false,
                        overallBattery = null,
                    )
                }
            }
        } else if (cur.isUsbDevice && !cur.isSimulatedDevice && usbList.none { it.macAddress == cur.macAddress }) {
            // Active USB DAC was unplugged
            val fallback = realList.firstOrNull { !it.isUsb && it.isOsConnected } ?: realList.firstOrNull { !it.isUsb }
            if (fallback != null && fallback.isOsConnected) {
                switchToDevice(context, fallback.macAddress)
            } else {
                MoondropStateStore.update {
                    it.copy(
                        isConnected = false,
                        isConnecting = false,
                        eqHardwareEditable = false,
                    )
                }
            }
        }

        if (com.reiux.moonpair.BuildConfig.DEBUG && !turningOffSim) {
            val latest = MoondropStateStore.state.value
            val simDevices = combined.filter { it.isSimulated }
            if (simDevices.isNotEmpty() &&
                !latest.isConnected &&
                !latest.isSimulatedDevice &&
                realList.none { it.isOsConnected }
            ) {
                val lastSimMac = AppPreferences.getLastSimulatedDeviceMac(context)
                val targetSim = simDevices.firstOrNull { it.macAddress == lastSimMac } ?: simDevices.first()
                switchToDevice(context, targetSim.macAddress)
            }
        }
        return combined
    }

    @SuppressLint("MissingPermission")
    fun switchToDevice(context: Context, macAddress: String) {
        appContext = context.applicationContext
        val cur = MoondropStateStore.state.value
        if (cur.macAddress == macAddress) return

        MoondropStateStore.saveSnapshotForActive()
        // Clear previous device's cached wire band count so switching from a 5-band earbud
        // to an 8/10-band device never truncates the new device's EQ profile down to 5 bands.
        lastEqBandCount = 0
        lastRawEqSize = 0

        if (com.reiux.moonpair.BuildConfig.DEBUG) {
            if (macAddress == MoondropStateStore.SIM_PUDDING_MAC) {
                DeviceArtworkCache.prefetchAsync(context, "MOONDROP Pudding")
                activeProfile = DeviceProfiles.resolve("MOONDROP Pudding")
                MoondropStateStore.loadSimulatedPudding()
                syncSystemSurfaces()
                return
            }

            val otherSim = MoondropStateStore.OTHER_SIM_EARBUD_SPECS.firstOrNull { it.first == macAddress }
            if (otherSim != null) {
                AppPreferences.setLastSimulatedDeviceMac(context, macAddress)
                DeviceArtworkCache.prefetchAsync(context, otherSim.second)
                activeProfile = DeviceProfiles.resolve(otherSim.second)
                MoondropStateStore.loadSimulatedEarbud(otherSim.first, otherSim.second)
                syncSystemSurfaces()
                return
            }

            if (macAddress == MoondropStateStore.SIM_ECHO_A_MAC) {
                AppPreferences.setLastSimulatedDeviceMac(context, macAddress)
                activeProfile = DeviceProfiles.resolve("MOONDROP Echo-A")
                val savedEq = AppPreferences.getUsbEqProfile(context, MoondropStateStore.SIM_ECHO_A_MAC)
                MoondropStateStore.loadSimulatedEchoA(savedEq)
                syncSystemSurfaces()
                return
            }

            val officialSimUsb = MoondropStateStore.OFFICIAL_SIM_USB_SPECS.firstOrNull { it.first == macAddress }
            if (officialSimUsb != null) {
                AppPreferences.setLastSimulatedDeviceMac(context, macAddress)
                DeviceArtworkCache.prefetchAsync(context, officialSimUsb.second)
                activeProfile = DeviceProfiles.resolve(officialSimUsb.second)
                val savedEq = AppPreferences.getUsbEqProfile(context, officialSimUsb.first)
                MoondropStateStore.loadSimulatedOfficialUsb(officialSimUsb.first, officialSimUsb.second, savedEq)
                syncSystemSurfaces()
                return
            }
        }

        AppPreferences.setLastSimulatedDeviceMac(context, null)

        if (UsbEchoAClient.isUsbAddress(macAddress)) {
            disconnect()
            val match = UsbEchoAClient.findAttachedSupportedDevices(context)
                .firstOrNull { UsbEchoAClient.usbAddressFor(it.first) == macAddress }
                ?: UsbEchoAClient.findAttachedSupportedDevices(context).firstOrNull()
            if (match != null) {
                activeProfile = DeviceProfiles.resolve(match.second.displayModel)
                UsbEchoAClient.connect(context, match.first, requestPermissionIfNeeded = true)
            } else {
                MoondropStateStore.update {
                    it.copy(isConnected = false, isConnecting = false, isUsbDevice = true)
                }
            }
            syncSystemSurfaces()
            return
        }

        UsbEchoAClient.disconnect()

        val target = safeBondedDevices(context).firstOrNull { it.address == macAddress } ?: return

        val rawName = safeDeviceName(target, context) ?: "MOONDROP Earbuds"
        val osConnected = isDeviceConnectedAtOs(target)
        activeProfile = DeviceProfiles.resolveBt(rawName)
        DeviceArtworkCache.prefetchAsync(context, rawName)
        MoondropStateStore.restoreOrInitForDevice(
            name = rawName,
            macAddress = target.address,
            isConnected = osConnected,
            isSimulated = false,
        )
        logInfo("Switched active device to ${if (BuildConfig.DEBUG) rawName else activeProfile.displayModel} (osConnected=$osConnected)")

        if (osConnected) {
            inspectDevice(context, target, forceReconnect = false, delayMs = 0L)
        } else {
            disconnect()
            syncSystemSurfaces()
        }
    }

    /**
     * Triggered by the Home screen "Reconnect" button.
     * Cleanly resets & re-establishes the active earbud's GAIA link (with a 450ms QCC settle pause)
     * and always delivers human-readable feedback to the UI.
     */
    @SuppressLint("MissingPermission")
    fun reconnectActiveDevice(
        context: Context,
        onFeedback: (message: String, showOpenBluetooth: Boolean) -> Unit,
    ) {
        appContext = context.applicationContext
        val lctx = com.reiux.moonpair.prefs.LocaleHelper.wrapContext(context)
        val curState = MoondropStateStore.state.value
        val shortCurName = curState.deviceName.replace("MOONDROP ", "", ignoreCase = true).trim().ifEmpty { curState.deviceName }
        if (curState.isSimulatedDevice) {
            if (!curState.isConnected) {
                MoondropStateStore.update { it.copy(isConnected = true, isConnecting = false) }
                onFeedback(lctx.getString(com.reiux.moonpair.R.string.fb_reconnected, shortCurName), false)
                return
            }
            val msg = if (curState.isUsbDevice) {
                lctx.getString(com.reiux.moonpair.R.string.fb_demo_usb_active, shortCurName)
            } else {
                lctx.getString(com.reiux.moonpair.R.string.fb_sim_bt_active, shortCurName)
            }
            onFeedback(msg, false)
            return
        }

        if (curState.isUsbDevice || UsbEchoAClient.isUsbAddress(curState.macAddress)) {
            val match = UsbEchoAClient.findAttachedSupportedDevices(context)
                .firstOrNull { UsbEchoAClient.usbAddressFor(it.first) == curState.macAddress }
                ?: UsbEchoAClient.findAttachedSupportedDevices(context).firstOrNull()
            if (match == null) {
                onFeedback(lctx.getString(com.reiux.moonpair.R.string.fb_no_usb_dac), false)
                return
            }
            UsbEchoAClient.connect(context, match.first, requestPermissionIfNeeded = true) { _, msg ->
                mainHandler.post {
                    refreshKnownDevices(context)
                    onFeedback(msg, false)
                }
            }
            return
        }

        refreshKnownDevices(context)

        val usbAttached = UsbEchoAClient.findAttachedSupportedDevices(context).firstOrNull()
        val bonded = safeBondedDevices(context).filter { isMoondropDevice(safeDeviceName(it, context)) }

        if (bonded.isEmpty() && usbAttached != null) {
            UsbEchoAClient.connect(context, usbAttached.first, requestPermissionIfNeeded = true) { _, msg ->
                mainHandler.post {
                    refreshKnownDevices(context)
                    onFeedback(msg, false)
                }
            }
            return
        }

        if (bonded.isEmpty()) {
            onFeedback(lctx.getString(com.reiux.moonpair.R.string.fb_no_paired_device), true)
            return
        }

        val target = bonded.firstOrNull { it.address == curState.macAddress }
            ?: bonded.firstOrNull { isDeviceConnectedAtOs(it) }
            ?: bonded.first()

        val rawName = safeDeviceName(target, context) ?: "MOONDROP Earbuds"
        val toastName = rawName.replace("MOONDROP ", "", ignoreCase = true).trim().ifEmpty { rawName }
        val profile = DeviceProfiles.resolveBt(rawName)
        activeProfile = profile
        DeviceArtworkCache.prefetchAsync(context, rawName)

        pendingConnectRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingConnectRunnable = null
        cancelPendingRoleSwitchRecover()

        UsbEchoAClient.disconnect()
        if (MoondropStateStore.state.value.macAddress != target.address) {
            MoondropStateStore.saveSnapshotForActive()
            lastEqBandCount = 0
            lastRawEqSize = 0
            MoondropStateStore.restoreOrInitForDevice(
                name = rawName,
                macAddress = target.address,
                isConnected = false,
                isSimulated = false,
                isUsb = false,
            )
        }

        MoondropStateStore.updateForDevice(target.address) {
            it.copy(
                deviceName = rawName,
                activeProfileName = profile.keyword,
                deviceImageRes = profile.imageRes,
                macAddress = target.address,
                isSimulatedDevice = false,
                isUsbDevice = false,
                isSingleBattery = profile.isSingleBattery,
                isSpeaker = profile.isSpeaker,
                isConnecting = true,
                supportedAncModes = profile.supportedAncModes,
                supportsWind = profile.supportsWind,
                supportsGain = profile.supportsGain,
                supportsLed = profile.supportsLed,
                supportsSpatial = profile.supportsSpatial,
                supportsCaseBattery = profile.supportsCaseBattery || it.supportsCaseBattery,
            )
        }
        logInfo("Manual reconnect requested for ${if (BuildConfig.DEBUG) rawName else profile.displayModel} (${target.address})")

        ioExecutor.execute {
            synchronized(linkLock) {
                connectingInFlight.set(true)
                connectingAddress = target.address
            }
            try {
                val hadOpenLink = isLinkActive()
                closeLinksInternal()
                if (hadOpenLink) {
                    try {
                        Thread.sleep(450L)
                    } catch (_: InterruptedException) {
                    }
                }
                MoondropStateStore.updateForDevice(target.address) { it.copy(isConnecting = true) }
                connectedDevice = target

                val osConnected = isDeviceConnectedAtOs(target)
                var asyncBlePending = false
                fun armReconnectBleCallbacks() {
                    armPendingBleReconnect(
                        onSuccess = {
                            refreshKnownDevices(context)
                            onFeedback(lctx.getString(com.reiux.moonpair.R.string.fb_reconnected, toastName), false)
                        },
                        onFailure = {
                            val stillOs = isDeviceConnectedAtOs(target)
                            MoondropStateStore.update { it.copy(isConnecting = false, isConnected = stillOs) }
                            refreshKnownDevices(context)
                            if (stillOs) {
                                onFeedback(lctx.getString(com.reiux.moonpair.R.string.fb_control_link_failed, toastName), false)
                            } else {
                                onFeedback(lctx.getString(com.reiux.moonpair.R.string.fb_device_not_connected, toastName), true)
                            }
                        },
                        timeoutMs = 6000L,
                    )
                }
                val ok = if (profile.prefersBleFirst) {
                    if (osConnected) {
                        armReconnectBleCallbacks()
                        asyncBlePending = true
                        connectBle(context.applicationContext, target)
                        true
                    } else {
                        false
                    }
                } else {
                    val rfOk = connectRfcomm(target)
                    if (!rfOk && isDeviceConnectedAtOs(target)) {
                        logInfo("RFCOMM retry unavailable, trying BLE GATT fallback...")
                        armReconnectBleCallbacks()
                        asyncBlePending = true
                        connectBle(context.applicationContext, target)
                        true
                    } else {
                        rfOk
                    }
                }

                if (ok && !asyncBlePending) {
                    mainHandler.post {
                        refreshKnownDevices(context)
                        onFeedback(lctx.getString(com.reiux.moonpair.R.string.fb_reconnected, toastName), false)
                    }
                } else if (!ok) {
                    val stillOs = isDeviceConnectedAtOs(target)
                    MoondropStateStore.update {
                        it.copy(
                            isConnecting = false,
                            isConnected = stillOs,
                            leftBattery = if (stillOs) it.leftBattery else null,
                            rightBattery = if (stillOs) it.rightBattery else null,
                            caseBattery = if (stillOs) it.caseBattery else null,
                            overallBattery = if (stillOs) readSystemBatteryLevel(target) else null,
                        )
                    }
                    syncSystemSurfaces()
                    mainHandler.post {
                        refreshKnownDevices(context)
                        if (stillOs) {
                            onFeedback(lctx.getString(com.reiux.moonpair.R.string.fb_control_link_failed, toastName), false)
                        } else {
                            onFeedback(lctx.getString(com.reiux.moonpair.R.string.fb_device_not_connected, toastName), true)
                        }
                    }
                }
            } finally {
                synchronized(linkLock) {
                    connectingInFlight.set(false)
                    if (connectingAddress == target.address) {
                        connectingAddress = null
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectRfcomm(device: BluetoothDevice): Boolean {
        if (!hasBtConnectPerm(appContext)) {
            logInfo("Bluetooth permission denied for RFCOMM")
            MoondropStateStore.update { it.copy(isConnecting = false) }
            return false
        }
        intentionalClose = false
        var newSocket: BluetoothSocket? = null
        try {
            if (device.bondState != BluetoothDevice.BOND_BONDED) {
                logInfo("RFCOMM refused: device ${device.address} is not bonded (bondState=${device.bondState})")
                MoondropStateStore.update { it.copy(isConnecting = false) }
                return false
            }
            // Match official Moondrop Link (classes2.dex Lpg4 / Lp63): prefer standard SPP (0x1101)
            // and fall back to Qualcomm GAIA RFCOMM UUID (0x1107) if advertised or if 0x1101 fails.
            val advertisedUuids = try {
                device.uuids?.map { it.uuid }?.toSet().orEmpty()
            } catch (_: Throwable) {
                emptySet()
            }
            val candidateUuids = when {
                GAIA_RFCOMM_UUID in advertisedUuids && SPP_UUID !in advertisedUuids ->
                    listOf(GAIA_RFCOMM_UUID, SPP_UUID)
                else ->
                    listOf(SPP_UUID, GAIA_RFCOMM_UUID)
            }
            var lastConnectError: Throwable? = null
            for (uuid in candidateUuids) {
                var candidate: BluetoothSocket? = null
                try {
                    candidate = device.createRfcommSocketToServiceRecord(uuid)
                    candidate.connect()
                    newSocket = candidate
                    logInfo("RFCOMM connected via UUID $uuid")
                    break
                } catch (se: SecurityException) {
                    try {
                        candidate?.close()
                    } catch (_: Throwable) {
                    }
                    throw se
                } catch (t: Throwable) {
                    lastConnectError = t
                    try {
                        candidate?.close()
                    } catch (_: Throwable) {
                    }
                    logInfo("RFCOMM UUID $uuid failed: ${t.message}")
                }
            }
            if (newSocket == null) {
                throw (lastConnectError ?: IOException("All RFCOMM UUIDs failed"))
            }

            socket = newSocket
            rfcommRunning.set(true)
            resetSessionProbeState()
            lastRefreshMs = System.currentTimeMillis()
            lastGaiaRxMs = lastRefreshMs
            consecutiveSilentPolls = 0

            MoondropStateStore.updateForDevice(device.address) {
                it.copy(
                    isConnecting = false,
                    isConnected = true,
                    isUsbDevice = false,
                    gaiaBatteryFallbackAllowed = false,
                    protocolType = ProtocolType.GAIA_RFCOMM,
                )
            }
            appContext?.let { ctx ->
                NearbyPairingManager.onMoondropDeviceConnected(ctx, device.address, safeDeviceName(device, ctx))
            }
            syncSystemSurfaces()
            logInfo("RFCOMM SPP connected to ${if (BuildConfig.DEBUG) (safeDeviceName(device) ?: device.address) else activeProfile.displayModel}")

            startReaderThread(newSocket)
            // Let Jieli/Bluetrum SPP + GAIA RX pipeline settle after socket.connect() so initial
            // F_BASIC (firmware version, colorway) & status probes aren't silently swallowed.
            try {
                Thread.sleep(280L)
            } catch (_: InterruptedException) {
            }
            if (rfcommRunning.get() && socket === newSocket) {
                startInitialProbes()
                startStatusPoll()
            }
            return true
        } catch (e: SecurityException) {
            logInfo("Bluetooth permission denied: ${e.message}")
            try {
                newSocket?.close()
            } catch (_: Throwable) {
            }
            rfcommRunning.set(false)
            socket = null
            MoondropStateStore.update { it.copy(isConnecting = false) }
            return false
        } catch (t: Throwable) {
            logInfo("RFCOMM connect failed: ${t.message}")
            try {
                newSocket?.close()
            } catch (_: Throwable) {
            }
            rfcommRunning.set(false)
            socket = null
            MoondropStateStore.update { it.copy(isConnecting = false) }
            return false
        }
    }

    private fun closeBleOnlyOnTimeout() {
        val gatt = synchronized(linkLock) {
            detachActiveGattLocked()
        }
        clearBleWriteQueue()
        if (gatt != null) {
            try {
                gatt.disconnect()
            } catch (_: Throwable) {
            }
            try {
                gatt.close()
            } catch (_: Throwable) {
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectBle(context: Context, device: BluetoothDevice) {
        if (!hasBtConnectPerm(context)) {
            logInfo("BLE connect denied: missing BLUETOOTH_CONNECT")
            synchronized(linkLock) {
                detachActiveGattLocked()
            }
            MoondropStateStore.update { it.copy(isConnecting = false) }
            invokeAndClearBleReconnectFailure()
            return
        }
        try {
            val prior = synchronized(linkLock) {
                intentionalClose = false
                detachActiveGattLocked()
            }
            clearBleWriteQueue()
            if (prior != null) {
                try {
                    prior.disconnect()
                } catch (_: Throwable) {
                }
                try {
                    prior.close()
                } catch (_: Throwable) {
                }
            }
            resetSessionProbeState()
            val gatt = synchronized(linkLock) {
                if (intentionalClose) {
                    null
                } else {
                    val created = device.connectGatt(
                        context,
                        false,
                        bleCallback,
                        BluetoothDevice.TRANSPORT_LE,
                    )
                    activeGatt = created
                    bleConnectingAddress = if (created != null) device.address else null
                    created
                }
            }
            if (gatt == null) {
                if (!intentionalClose) {
                    logInfo("BLE connectGatt returned null")
                    MoondropStateStore.update { it.copy(isConnecting = false) }
                    invokeAndClearBleReconnectFailure()
                }
                return
            }
            logInfo("Initiated BLE GATT connection to ${device.address}")
        } catch (e: SecurityException) {
            logInfo("BLE connect denied: ${e.message}")
            synchronized(linkLock) {
                detachActiveGattLocked()
            }
            MoondropStateStore.update { it.copy(isConnecting = false) }
            invokeAndClearBleReconnectFailure()
        }
    }

    private fun resetSessionProbeState() {
        receivedAnyGaia = false
        lockedFrameMode = -1
        currentFrameMode = FRAME_V4
        detectedAncPath = -1
        ancSwitchOrderWrittenThisSession = false
        lastRawEqSize = 0
        lastEqHasPreamp = true
        lastEqBandCount = 0
        eqFollowUpRequested = false
        eqEmptyFallbackRetried = false
        bleUseAirohaWrapper = false
        synchronized(eqBandBufferLock) {
            eqReceivedBands.clear()
            eqReceivedPreampDb = 0f
        }
        supportedFeatures.clear()
        registeredNotifications.clear()
        featurePageCount.set(0)
        synchronized(supportedBatteryIds) { supportedBatteryIds.clear() }
        batterySplitRetried = false
        caseBatteryQueryRejected = false
        synchronized(rxBuffer) { rxBuffer.clear() }
    }

    @SuppressLint("MissingPermission")
    private fun startBleDiscoverServicesOnce(gatt: BluetoothGatt) {
        val shouldStart = synchronized(linkLock) {
            if (gatt !== activeGatt || bleDiscoveryStarted) {
                false
            } else {
                bleDiscoveryStarted = true
                bleMtuTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                bleMtuTimeoutRunnable = null
                true
            }
        }
        if (!shouldStart) return
        try {
            if (!gatt.discoverServices()) {
                logInfo("BLE discoverServices() returned false")
                synchronized(linkLock) {
                    detachActiveGattLocked(gatt)
                }
                try {
                    gatt.close()
                } catch (_: Throwable) {
                }
                MoondropStateStore.update { it.copy(isConnecting = false) }
                invokeAndClearBleReconnectFailure()
            }
        } catch (e: SecurityException) {
            logInfo("BLE discoverServices denied: ${e.message}")
            synchronized(linkLock) {
                detachActiveGattLocked(gatt)
            }
            try {
                gatt.close()
            } catch (_: Throwable) {
            }
            MoondropStateStore.update { it.copy(isConnecting = false) }
            invokeAndClearBleReconnectFailure()
        }
    }

    /**
     * Unwraps Airoha's 4-byte BLE GAIA prefix `[0xFF, 0x01, 0x00, len]` (official `Lk23.invoke`)
     * when present, locking `bleUseAirohaWrapper = true` for outgoing BLE writes in this session.
     */
    internal fun unwrapBleIncomingPdu(bytes: ByteArray): ByteArray {
        if (GaiaBleFraming.isAirohaWrapped(bytes)) {
            if (!bleUseAirohaWrapper) {
                bleUseAirohaWrapper = true
                logInfo("Detected Airoha BLE 4-byte GAIA wrapper; enabled wrapper mode")
            }
            return GaiaBleFraming.unwrap(bytes)
        }
        return bytes
    }

    internal fun wrapBleOutgoingPdu(pdu: ByteArray, useAirohaWrapper: Boolean): ByteArray =
        GaiaBleFraming.wrap(pdu, useAirohaWrapper)

    @SuppressLint("MissingPermission")
    private fun enqueueBleWrite(pdu: ByteArray) {
        val shouldDrain = synchronized(bleWriteLock) {
            if (bleWriteQueue.size >= 64) {
                bleWriteQueue.removeFirst()
            }
            bleWriteQueue.addLast(pdu)
            !bleWriteInFlight
        }
        if (shouldDrain) {
            drainBleWriteQueue()
        }
    }

    @SuppressLint("MissingPermission")
    private fun drainBleWriteQueue() {
        // Snapshot link state BEFORE acquiring bleWriteLock (strict non-nesting: never hold both locks).
        val (ready, gatt, ch, useWrapper) = synchronized(linkLock) {
            QuadLinkSnapshot(bleReady.get(), activeGatt, bleCmdChar, bleUseAirohaWrapper)
        }
        if (!ready || gatt == null || ch == null || !hasBtConnectPerm(appContext)) {
            clearBleWriteQueue()
            return
        }
        var activeWatchdog: Runnable? = null
        val wireBytes: ByteArray = synchronized(bleWriteLock) {
            if (bleWriteInFlight) return
            val nextPdu = bleWriteQueue.removeFirstOrNull()
            if (nextPdu == null) {
                bleWriteWatchdog?.let { mainHandler.removeCallbacks(it) }
                bleWriteWatchdog = null
                return
            }
            bleWriteInFlight = true
            bleWriteWatchdog?.let { mainHandler.removeCallbacks(it) }
            bleWriteRetryRunnable?.let { mainHandler.removeCallbacks(it) }
            bleWriteRetryRunnable = null
            lateinit var watchdog: Runnable
            watchdog = Runnable {
                val expired = synchronized(bleWriteLock) {
                    if (bleWriteWatchdog === watchdog && bleWriteInFlight) {
                        logInfo("BLE write callback watchdog expired; advancing queue")
                        bleWriteWatchdog = null
                        bleWriteInFlight = false
                        true
                    } else {
                        false
                    }
                }
                if (expired) {
                    drainBleWriteQueue()
                }
            }
            bleWriteWatchdog = watchdog
            activeWatchdog = watchdog
            mainHandler.postDelayed(watchdog, 600L)
            wrapBleOutgoingPdu(nextPdu, useWrapper)
        }

        // Perform GATT Binder IPC outside both locks so disconnects/callbacks never deadlock.
        val accepted = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(ch, wireBytes, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) ==
                    android.bluetooth.BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                ch.value = wireBytes
                @Suppress("DEPRECATION")
                ch.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(ch)
            }
        } catch (e: SecurityException) {
            logInfo("BLE write denied: ${e.message}")
            clearBleWriteQueue()
            ioExecutor.execute { closeLinksInternal() }
            return
        } catch (e: Exception) {
            logInfo("BLE write failed: ${e.message}")
            false
        }
        if (!accepted) {
            logInfo("BLE writeCharacteristic rejected (${wireBytes.size}B); advancing queue")
            synchronized(bleWriteLock) {
                activeWatchdog?.let { wd ->
                    if (bleWriteWatchdog === wd) {
                        mainHandler.removeCallbacks(wd)
                        bleWriteWatchdog = null
                    }
                }
                bleWriteInFlight = false
                bleWriteRetryRunnable?.let { mainHandler.removeCallbacks(it) }
                lateinit var retry: Runnable
                retry = Runnable {
                    val shouldRun = synchronized(bleWriteLock) {
                        if (bleWriteRetryRunnable === retry) {
                            bleWriteRetryRunnable = null
                            !bleWriteInFlight
                        } else {
                            false
                        }
                    }
                    if (shouldRun) drainBleWriteQueue()
                }
                bleWriteRetryRunnable = retry
                mainHandler.postDelayed(retry, 40L)
            }
        }
    }

    private data class QuadLinkSnapshot(
        val ready: Boolean,
        val gatt: BluetoothGatt?,
        val ch: BluetoothGattCharacteristic?,
        val useWrapper: Boolean,
    )

    private val bleCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (synchronized(linkLock) { gatt !== activeGatt }) {
                try {
                    gatt.close()
                } catch (_: Throwable) {
                }
                return
            }
            try {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        logInfo("BLE GATT connect failed: status=$status")
                        synchronized(linkLock) {
                            detachActiveGattLocked(gatt)
                        }
                        try {
                            gatt.close()
                        } catch (_: Throwable) {
                        }
                        MoondropStateStore.update { it.copy(isConnecting = false) }
                        invokeAndClearBleReconnectFailure()
                        return
                    }
                    logInfo("BLE GATT connected, requesting MTU 512 before service discovery...")
                    val mtuTimeout = Runnable {
                        logInfo("BLE MTU negotiation timed out; proceeding to service discovery")
                        startBleDiscoverServicesOnce(gatt)
                    }
                    synchronized(linkLock) {
                        bleDiscoveryStarted = false
                        bleMtuTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                        bleMtuTimeoutRunnable = mtuTimeout
                    }
                    mainHandler.postDelayed(mtuTimeout, 1200L)
                    val mtuRequested = try {
                        gatt.requestMtu(512)
                    } catch (_: Throwable) {
                        false
                    }
                    if (!mtuRequested) {
                        startBleDiscoverServicesOnce(gatt)
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    synchronized(linkLock) {
                        detachActiveGattLocked(gatt)
                    }
                    clearBleWriteQueue()
                    try {
                        gatt.close()
                    } catch (_: Throwable) {
                    }
                    MoondropStateStore.update { it.copy(isConnecting = false) }
                    logInfo("BLE GATT disconnected (status=$status)")
                    if (intentionalClose) {
                        clearPendingBleReconnect()
                        return
                    }
                    if (activeProfile.prefersBleFirst && !receivedAnyGaia) {
                        val dev = connectedDevice
                        if (dev != null && isDeviceConnectedAtOs(dev)) {
                            val (onSuccessCb, onFailureCb) = takePendingBleReconnectCallbacks()
                            ioExecutor.execute {
                                if (!intentionalClose) {
                                    val ok = connectRfcomm(dev)
                                    if (ok) {
                                        onSuccessCb?.let { mainHandler.post(it) }
                                    } else {
                                        onFailureCb?.let { mainHandler.post(it) }
                                    }
                                }
                            }
                            return
                        }
                    }
                    invokeAndClearBleReconnectFailure()
                }
            } catch (e: SecurityException) {
                logInfo("BLE connection state callback denied: ${e.message}")
                synchronized(linkLock) {
                    detachActiveGattLocked(gatt)
                }
                clearBleWriteQueue()
                try {
                    gatt.close()
                } catch (_: Throwable) {
                }
                MoondropStateStore.update { it.copy(isConnecting = false) }
                invokeAndClearBleReconnectFailure()
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (synchronized(linkLock) { gatt !== activeGatt }) {
                try {
                    gatt.close()
                } catch (_: Throwable) {
                }
                return
            }
            try {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    logInfo("BLE service discovery failed: status=$status")
                    synchronized(linkLock) {
                        detachActiveGattLocked(gatt)
                    }
                    try {
                        gatt.close()
                    } catch (_: Throwable) {
                    }
                    MoondropStateStore.update { it.copy(isConnecting = false) }
                    invokeAndClearBleReconnectFailure()
                    return
                }
                val gaiaService = gatt.getService(GAIA_SERVICE_UUID)
                if (gaiaService == null) {
                    logInfo("BLE GAIA service not found on ${gatt.device.address}")
                    synchronized(linkLock) {
                        detachActiveGattLocked(gatt)
                    }
                    try {
                        gatt.disconnect()
                    } catch (_: Throwable) {
                    }
                    try {
                        gatt.close()
                    } catch (_: Throwable) {
                    }
                    MoondropStateStore.update { it.copy(isConnecting = false) }
                    invokeAndClearBleReconnectFailure()
                    return
                }
                val cmd = gaiaService.getCharacteristic(GAIA_CMD_UUID)
                val rsp = gaiaService.getCharacteristic(GAIA_RSP_UUID)
                if (cmd == null || rsp == null) {
                    logInfo("BLE GAIA characteristics incomplete")
                    synchronized(linkLock) {
                        detachActiveGattLocked(gatt)
                    }
                    try {
                        gatt.disconnect()
                    } catch (_: Throwable) {
                    }
                    try {
                        gatt.close()
                    } catch (_: Throwable) {
                    }
                    MoondropStateStore.update { it.copy(isConnecting = false) }
                    invokeAndClearBleReconnectFailure()
                    return
                }
                val stillActive = synchronized(linkLock) {
                    if (gatt !== activeGatt) {
                        false
                    } else {
                        bleCmdChar = cmd
                        true
                    }
                }
                if (!stillActive) {
                    try {
                        gatt.close()
                    } catch (_: Throwable) {
                    }
                    return
                }
                gatt.setCharacteristicNotification(rsp, true)
                val cccd = rsp.getDescriptor(CCCD_UUID)
                if (cccd != null) {
                    val wrote = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) ==
                            android.bluetooth.BluetoothStatusCodes.SUCCESS
                    } else {
                        @Suppress("DEPRECATION")
                        cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        gatt.writeDescriptor(cccd)
                    }
                    if (!wrote) {
                        logInfo("BLE writeDescriptor failed")
                        synchronized(linkLock) {
                            detachActiveGattLocked(gatt)
                        }
                        try {
                            gatt.disconnect()
                        } catch (_: Throwable) {
                        }
                        try {
                            gatt.close()
                        } catch (_: Throwable) {
                        }
                        MoondropStateStore.update { it.copy(isConnecting = false) }
                        invokeAndClearBleReconnectFailure()
                    }
                } else {
                    onBleGaiaReady(gatt)
                }
            } catch (e: SecurityException) {
                logInfo("BLE service discovery denied: ${e.message}")
                synchronized(linkLock) {
                    detachActiveGattLocked(gatt)
                }
                try {
                    gatt.close()
                } catch (_: Throwable) {
                }
                MoondropStateStore.update { it.copy(isConnecting = false) }
                invokeAndClearBleReconnectFailure()
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
        ) {
            if (synchronized(linkLock) { gatt !== activeGatt }) {
                try {
                    gatt.close()
                } catch (_: Throwable) {
                }
                return
            }
            if (descriptor.uuid == CCCD_UUID) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    onBleGaiaReady(gatt)
                } else {
                    logInfo("BLE CCCD write failed: status=$status")
                    synchronized(linkLock) {
                        detachActiveGattLocked(gatt)
                    }
                    try {
                        gatt.disconnect()
                    } catch (_: Throwable) {
                    }
                    try {
                        gatt.close()
                    } catch (_: Throwable) {
                    }
                    MoondropStateStore.update { it.copy(isConnecting = false) }
                    invokeAndClearBleReconnectFailure()
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            if (synchronized(linkLock) { gatt !== activeGatt }) return
            logInfo("BLE MTU changed -> mtu=$mtu, status=$status")
            startBleDiscoverServicesOnce(gatt)
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            if (synchronized(linkLock) { gatt !== activeGatt }) return
            synchronized(bleWriteLock) {
                bleWriteInFlight = false
                bleWriteWatchdog?.let { mainHandler.removeCallbacks(it) }
                bleWriteWatchdog = null
            }
            drainBleWriteQueue()
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            if (synchronized(linkLock) { gatt !== activeGatt }) return
            @Suppress("DEPRECATION")
            val bytes = characteristic.value ?: return
            handleGaiaPdu(unwrapBleIncomingPdu(bytes))
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            if (synchronized(linkLock) { gatt !== activeGatt }) return
            handleGaiaPdu(unwrapBleIncomingPdu(value))
        }
    }

    private fun onBleGaiaReady(gatt: BluetoothGatt) {
        val accepted = synchronized(linkLock) {
            if (gatt !== activeGatt || intentionalClose) {
                false
            } else {
                bleReady.set(true)
                bleConnectingAddress = null
                true
            }
        }
        if (!accepted) {
            try {
                gatt.close()
            } catch (_: Throwable) {
            }
            return
        }
        val bleSuccess = takePendingBleReconnectSuccess()
        if (bleSuccess != null) {
            mainHandler.post(bleSuccess)
        }
        val btAddr = connectedDevice?.address
        if (btAddr != null) {
            MoondropStateStore.updateForDevice(btAddr) {
                it.copy(
                    isConnecting = false,
                    isConnected = true,
                    isUsbDevice = false,
                    gaiaBatteryFallbackAllowed = false,
                    protocolType = ProtocolType.GAIA_BLE,
                )
            }
            appContext?.let { ctx ->
                NearbyPairingManager.onMoondropDeviceConnected(ctx, btAddr, connectedDevice?.let { d -> safeDeviceName(d, ctx) })
            }
        }
        syncSystemSurfaces()
        logInfo("BLE GAIA channel ready")
        ioExecutor.execute { startInitialProbes() }
        startStatusPoll()
    }

    private fun startReaderThread(btSocket: BluetoothSocket) {
        Thread({
            val chunk = ByteArray(1024)
            try {
                val input = btSocket.inputStream
                while (rfcommRunning.get()) {
                    val count = input.read(chunk)
                    if (count <= 0) break
                    val packets = parseRfcommChunk(chunk.copyOf(count))
                    for (pdu in packets) {
                        handleGaiaPdu(pdu)
                    }
                }
            } catch (e: IOException) {
                if (rfcommRunning.get()) {
                    logInfo("RFCOMM stream closed: ${e.message}")
                }
            } finally {
                val recoverDev = connectedDevice
                val recoverCtx = appContext
                val unexpectedDrop = !intentionalClose && socket === btSocket
                if (socket === btSocket) {
                    rfcommRunning.set(false)
                    socket = null
                    try {
                        btSocket.close()
                    } catch (_: IOException) {
                    }
                    if (!synchronized(linkLock) { bleReady.get() && activeGatt != null }) {
                        stopStatusPoll()
                    }
                    MoondropStateStore.update { it.copy(isConnecting = false) }
                } else if (!isLinkActive()) {
                    stopStatusPoll()
                }
                if (unexpectedDrop && recoverDev != null && recoverCtx != null &&
                    !synchronized(linkLock) { bleReady.get() && activeGatt != null }
                ) {
                    scheduleRoleSwitchAutoRecover(recoverCtx, recoverDev, "RFCOMM closed while OS connected")
                }
            }
        }, "Moondrop-RFCOMM-Reader").apply {
            isDaemon = true
            start()
        }
    }

    private fun startInitialProbes() {
        cancelPendingProbeRunnables()
        sendCommandPaced(F_BASIC, C_BASIC_GET_GAIA_VERSION)
        sendCommandPaced(F_BASIC, C_BASIC_GET_SUPPORTED_FEATURES)
        sendCommandPaced(F_BASIC, C_BASIC_GET_EARBUD_COLOR)
        sendCommandPaced(F_BASIC, C_BASIC_GET_SERIAL_NUMBER)
        sendCommandPaced(F_BASIC, C_BASIC_GET_APPLICATION_VERSION)
        sendCommandPaced(F_BASIC, C_BASIC_GET_EARBUD_SN_L)
        sendCommandPaced(F_BASIC, C_BASIC_GET_EARBUD_SN_R)
        queryAllStatus()

        // One-shot backfill check 2.2s after initial probes: if any slow/busy Jieli or Bluetrum
        // firmware dropped a single early packet (firmware version, colorway, gain, prompt sound),
        // cleanly re-request only the missing fields once.
        val probeAddr = connectedDevice?.address
        val backfillRunnable = Runnable {
            synchronized(probeTimerLock) {
                pendingProbeBackfillRunnable = null
            }
            if (!isLinkActive() || connectedDevice?.address != probeAddr) return@Runnable
            val snap = MoondropStateStore.state.value
            if (snap.isUsbDevice || snap.isSimulatedDevice) return@Runnable
            val needFw = snap.firmwareVersion.isNullOrBlank()
            val needColor = snap.earbudColorCode == null
            val needGain = activeProfile.supportsGain && snap.gainLevel == null
            val needPrompt = activeProfile.supportsPromptSound && !snap.promptSoundSynced
            val needBatteryFallback = !snap.isSingleBattery &&
                snap.leftBattery == null &&
                snap.rightBattery == null &&
                !snap.gaiaBatteryFallbackAllowed
            if (needBatteryFallback && probeAddr != null) {
                // If GAIA still hasn't delivered per-earbud battery 2.2s after initial probes
                // (e.g., firmware lacks F_BATTERY), allow HFP overallBattery fallback cleanly.
                MoondropStateStore.updateForDevice(probeAddr) {
                    if (it.leftBattery == null && it.rightBattery == null) {
                        it.copy(gaiaBatteryFallbackAllowed = true)
                    } else {
                        it
                    }
                }
                syncSystemSurfaces()
            }
            if (needFw || needColor || needGain || needPrompt) {
                ioExecutor.execute {
                    if (!isLinkActive() || connectedDevice?.address != probeAddr) return@execute
                    if (needFw) sendCommandPaced(F_BASIC, C_BASIC_GET_APPLICATION_VERSION)
                    if (needColor) sendCommandPaced(F_BASIC, C_BASIC_GET_EARBUD_COLOR)
                    if (needGain) sendCommandPaced(activeProfile.gainFeatureId, C_GAIN_GET)
                    if (needPrompt) sendCommandPaced(F_VOICE, C_VOICE_GET)
                }
            }
        }
        synchronized(probeTimerLock) {
            pendingProbeBackfillRunnable = backfillRunnable
        }
        mainHandler.postDelayed(backfillRunnable, 2200L)

        if (rfcommRunning.get()) {
            val v3FallbackRunnable = Runnable {
                synchronized(probeTimerLock) {
                    pendingFrameV3FallbackRunnable = null
                }
                if (rfcommRunning.get() && !receivedAnyGaia && lockedFrameMode == -1 && connectedDevice?.address == probeAddr) {
                    currentFrameMode = FRAME_V3
                    logInfo("No RX on v4 framing, trying v3 framing...")
                    ioExecutor.execute {
                        sendCommandPaced(F_BASIC, C_BASIC_GET_GAIA_VERSION)
                        sendCommandPaced(F_BASIC, C_BASIC_GET_SUPPORTED_FEATURES)
                        queryAllStatus()
                    }
                }
            }
            val v1FallbackRunnable = Runnable {
                synchronized(probeTimerLock) {
                    pendingFrameV1FallbackRunnable = null
                }
                if (rfcommRunning.get() && !receivedAnyGaia && lockedFrameMode == -1 && connectedDevice?.address == probeAddr) {
                    currentFrameMode = FRAME_V1
                    logInfo("No RX on v3 framing, trying v1 framing (0xFF 0x01)...")
                    ioExecutor.execute {
                        sendCommandPaced(F_BASIC, C_BASIC_GET_GAIA_VERSION)
                        sendCommandPaced(F_BASIC, C_BASIC_GET_SUPPORTED_FEATURES)
                        queryAllStatus()
                    }
                }
            }
            val bareFallbackRunnable = Runnable {
                synchronized(probeTimerLock) {
                    pendingFrameBareFallbackRunnable = null
                }
                if (rfcommRunning.get() && !receivedAnyGaia && lockedFrameMode == -1 && connectedDevice?.address == probeAddr) {
                    currentFrameMode = FRAME_BARE
                    logInfo("No RX on v1 framing, trying bare framing...")
                    ioExecutor.execute {
                        sendCommandPaced(F_BASIC, C_BASIC_GET_GAIA_VERSION)
                        sendCommandPaced(F_BASIC, C_BASIC_GET_SUPPORTED_FEATURES)
                        queryAllStatus()
                    }
                }
            }
            synchronized(probeTimerLock) {
                pendingFrameV3FallbackRunnable = v3FallbackRunnable
                pendingFrameV1FallbackRunnable = v1FallbackRunnable
                pendingFrameBareFallbackRunnable = bareFallbackRunnable
            }
            mainHandler.postDelayed(v3FallbackRunnable, 1800)
            mainHandler.postDelayed(v1FallbackRunnable, 3200)
            mainHandler.postDelayed(bareFallbackRunnable, 4600)
        } else if (bleReady.get()) {
            // Airoha BLE GAIA requires a 4-byte [0xFF, 0x01, 0x00, len] wrapper (official Ll23.i).
            // If bare BLE gets zero responses within 1.6s, auto-probe with the Airoha wrapper once.
            val bleAirohaFallbackRunnable = Runnable {
                synchronized(probeTimerLock) {
                    pendingBleAirohaFallbackRunnable = null
                }
                if (bleReady.get() && !receivedAnyGaia && !bleUseAirohaWrapper && connectedDevice?.address == probeAddr) {
                    bleUseAirohaWrapper = true
                    logInfo("No RX on bare BLE GAIA, trying Airoha 4-byte BLE wrapper...")
                    ioExecutor.execute {
                        sendCommandPaced(F_BASIC, C_BASIC_GET_GAIA_VERSION)
                        sendCommandPaced(F_BASIC, C_BASIC_GET_SUPPORTED_FEATURES)
                        queryAllStatus()
                    }
                }
            }
            synchronized(probeTimerLock) {
                pendingBleAirohaFallbackRunnable = bleAirohaFallbackRunnable
            }
            mainHandler.postDelayed(bleAirohaFallbackRunnable, 1600)
        }
    }

    /**
     * Triggered by Pull-to-Refresh, manual refresh icon, or app ON_RESUME.
     * Re-checks live Bluetooth state and queries battery + controls without spamming RFCOMM.
     */
    @SuppressLint("MissingPermission")
    fun refreshStatusNow(
        context: Context,
        userInitiated: Boolean = false,
        autoRequestUsbPermissionOnce: Boolean = false,
    ) {
        appContext = context.applicationContext
        refreshKnownDevices(context)
        if (com.reiux.moonpair.BuildConfig.DEBUG && AppPreferences.settings.value.simulateNoDevices) {
            return
        }

        if (MoondropStateStore.state.value.isSimulatedDevice) {
            if (userInitiated) {
                MoondropStateStore.update { it.copy(isRefreshing = true) }
                mainHandler.postDelayed({
                    MoondropStateStore.update { it.copy(isRefreshing = false) }
                }, 500L)
            }
            return
        }

        if (MoondropStateStore.state.value.isUsbDevice ||
            (MoondropStateStore.state.value.macAddress.isEmpty() && UsbEchoAClient.findAttachedSupportedDevices(context).isNotEmpty())
        ) {
            UsbEchoAClient.refreshStatus(
                context = context,
                userInitiated = userInitiated,
                autoRequestPermissionOnce = autoRequestUsbPermissionOnce,
            )
            return
        }

        val now = System.currentTimeMillis()
        if (!userInitiated && now - lastRefreshMs < 2500L) {
            return
        }

        val bonded = safeBondedDevices(context)
        val activeMac = MoondropStateStore.state.value.macAddress
        val connectedMoondrops = bonded.filter {
            isMoondropDevice(safeDeviceName(it, context)) && isDeviceConnectedAtOs(it)
        }

        val activeBtDevice = connectedMoondrops.firstOrNull { it.address == activeMac }
            ?: connectedMoondrops.firstOrNull()

        if (activeBtDevice == null) {
            if (MoondropStateStore.state.value.isConnected || isLinkActive()) {
                logInfo("Refresh check: earbuds are disconnected")
                MoondropStateStore.update {
                    it.copy(
                        isConnected = false,
                        isConnecting = false,
                        isRefreshing = false,
                        leftBattery = null,
                        rightBattery = null,
                        caseBattery = null,
                        overallBattery = null,
                        gaiaBatteryFallbackAllowed = false,
                        protocolType = ProtocolType.UNKNOWN,
                    )
                }
                disconnect()
            } else {
                MoondropStateStore.update { it.copy(isRefreshing = false) }
            }
            return
        }

        lastRefreshMs = now
        if (userInitiated) {
            MoondropStateStore.update { it.copy(isRefreshing = true) }
            mainHandler.postDelayed({
                MoondropStateStore.update { it.copy(isRefreshing = false) }
            }, 900L)
        }

        val sysBat = readSystemBatteryLevel(activeBtDevice)
        if (sysBat != null) {
            MoondropStateStore.update { it.copy(overallBattery = sysBat) }
        }

        if (isLinkActive() && connectedDevice?.address == activeBtDevice.address) {
            logInfo(if (userInitiated) "Manual refresh: querying earbuds..." else "Resume sync: querying earbuds...")
            ioExecutor.execute { queryAllStatus() }
        } else {
            inspectDevice(context, activeBtDevice, forceReconnect = false, delayMs = 0L)
        }
    }

    @Volatile
    private var statusPollRunning = false

    private val statusPollRunnable = object : Runnable {
        override fun run() {
            if (!statusPollRunning) return
            val ctx = appContext
            val state = MoondropStateStore.state.value
            val screenOn = try {
                val pm = ctx?.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
                pm?.isInteractive ?: true
            } catch (_: Throwable) {
                true
            }
            if (screenOn && isLinkActive() && !state.isUsbDevice && !state.isSimulatedDevice) {
                ioExecutor.execute {
                    if (!isLinkActive()) return@execute
                    val now = System.currentTimeMillis()
                    if (rfcommRunning.get() && receivedAnyGaia && lastGaiaRxMs > 0L && now - lastGaiaRxMs >= STATUS_POLL_INTERVAL_MS * 2) {
                        consecutiveSilentPolls++
                        if (consecutiveSilentPolls >= SILENT_POLLS_BEFORE_RECOVER) {
                            consecutiveSilentPolls = 0
                            val dev = connectedDevice
                            if (dev != null && ctx != null && isDeviceConnectedAtOs(dev)) {
                                scheduleRoleSwitchAutoRecover(ctx, dev, "RFCOMM silent after TWS role switch")
                            }
                            return@execute
                        }
                    }
                    pollAncAndBatteriesInternal()
                }
            }
            if (statusPollRunning) {
                mainHandler.postDelayed(this, STATUS_POLL_INTERVAL_MS)
            }
        }
    }

    private fun startStatusPoll() {
        statusPollRunning = true
        mainHandler.removeCallbacks(statusPollRunnable)
        mainHandler.postDelayed(statusPollRunnable, STATUS_POLL_INTERVAL_MS)
    }

    private fun stopStatusPoll() {
        statusPollRunning = false
        mainHandler.removeCallbacks(statusPollRunnable)
    }

    /**
     * Lightweight ~3s earbud-side mode & 3-way battery sync (matches PuddingPods protocol):
     * queries active ANC mode (0x08 cmd 0x02 or 0x20 cmd 0x03) + supported batteries (0x0D cmd 0x00)
     * + Left/Right/Case battery levels (0x0D cmd 0x01 [1,2,3]).
     */
    private fun pollAncAndBatteriesInternal() {
        if (activeProfile.supportedAncModes.isNotEmpty()) {
            when (detectedAncPath) {
                F_AUDIO_CURATION -> sendCommandPaced(F_AUDIO_CURATION, C_AC_GET_CURRENT_MODE)
                F_ANC_V2 -> sendCommandPaced(F_ANC_V2, C_ANC2_GET_CURRENT_MODE)
                F_ANC_V3 -> {
                    sendCommandPaced(F_ANC_V3, C_ANC3_GET_CURRENT_MODE)
                    sendCommandPaced(F_ANC_V3, C_ANC3_GET_ANTI_WIND)
                }
                else -> {
                    when {
                        supportedFeatures.contains(F_ANC_V3) || activeProfile.ancSwitchFeatureId == F_ANC_V3 -> {
                            sendCommandPaced(F_ANC_V3, C_ANC3_GET_CURRENT_MODE)
                            sendCommandPaced(F_ANC_V3, C_ANC3_GET_ANTI_WIND)
                        }
                        supportedFeatures.contains(F_ANC_V2) || activeProfile.ancV2SetMap != null -> {
                            sendCommandPaced(F_ANC_V2, C_ANC2_GET_CURRENT_MODE)
                        }
                        else -> {
                            sendCommandPaced(F_AUDIO_CURATION, C_AC_GET_CURRENT_MODE)
                        }
                    }
                }
            }
        }
        queryThreeWayBatteryInternal()
    }

    private fun queryThreeWayBatteryInternal() {
        val knownIds: LinkedHashSet<Int> = synchronized(supportedBatteryIds) {
            LinkedHashSet(supportedBatteryIds)
        }
        // Always refresh GET_SUPPORTED_BATTERIES (0x0D cmd 0x00) on dual-earbud TWS models
        // so single-earbud insertion/removal and case lid transitions are never missed.
        if (knownIds.isEmpty() || !activeProfile.isSingleBattery || activeProfile.supportsCaseBattery || MoondropStateStore.state.value.supportsCaseBattery) {
            sendCommandPaced(F_BATTERY, C_BATT_GET_SUPPORTED)
        }
        val queryIds = when {
            activeProfile.isSingleBattery -> {
                if (knownIds.isNotEmpty()) ByteArray(knownIds.size) { idx -> knownIds.elementAt(idx).toByte() }
                else byteArrayOf(0x00, 0x01, 0x02)
            }
            else -> {
                // On dual-earbud TWS models, always request both Left (0x01) and Right (0x02)
                // even if an earlier single-earbud boot only reported one side in supportedBatteryIds.
                val ids = LinkedHashSet<Int>()
                ids.add(1)
                ids.add(2)
                if (!caseBatteryQueryRejected &&
                    (3 in knownIds || activeProfile.supportsCaseBattery || MoondropStateStore.state.value.supportsCaseBattery)
                ) {
                    ids.add(3)
                }
                ByteArray(ids.size) { idx -> ids.elementAt(idx).toByte() }
            }
        }
        sendCommandPaced(F_BATTERY, C_BATT_GET_BATTERY_LEVELS, queryIds)
    }

    private fun queryAllStatus() {
        val cur = MoondropStateStore.state.value
        if (cur.firmwareVersion.isNullOrBlank()) {
            sendCommandPaced(F_BASIC, C_BASIC_GET_APPLICATION_VERSION)
        }
        if (cur.earbudColorCode == null) {
            sendCommandPaced(F_BASIC, C_BASIC_GET_EARBUD_COLOR)
        }
        queryThreeWayBatteryInternal()
        if (activeProfile.supportedAncModes.isNotEmpty()) {
            val ancSwitchFeat = resolveAncSwitchFeatureId()
            when (detectedAncPath) {
                F_AUDIO_CURATION -> {
                    sendCommandPaced(F_AUDIO_CURATION, C_AC_GET_CURRENT_MODE)
                    sendCommandPaced(ancSwitchFeat, C_AC_GET_SWITCH_CONF)
                }
                F_ANC_V2 -> {
                    sendCommandPaced(F_ANC_V2, C_ANC2_GET_CURRENT_MODE)
                    sendCommandPaced(ancSwitchFeat, C_AC_GET_SWITCH_CONF)
                }
                F_ANC_V3 -> {
                    sendCommandPaced(F_ANC_V3, C_ANC3_GET_CURRENT_MODE)
                    sendCommandPaced(F_ANC_V3, C_ANC3_GET_ANTI_WIND)
                    sendCommandPaced(ancSwitchFeat, C_AC_GET_SWITCH_CONF)
                }
                else -> {
                    if (supportedFeatures.contains(F_ANC_V3) || activeProfile.ancSwitchFeatureId == F_ANC_V3) {
                        sendCommandPaced(F_ANC_V3, C_ANC3_GET_CURRENT_MODE)
                        sendCommandPaced(F_ANC_V3, C_ANC3_GET_ANTI_WIND)
                    }
                    sendCommandPaced(F_AUDIO_CURATION, C_AC_GET_CURRENT_MODE)
                    sendCommandPaced(F_ANC_V2, C_ANC2_GET_CURRENT_MODE)
                    sendCommandPaced(ancSwitchFeat, C_AC_GET_SWITCH_CONF)
                }
            }
        }
        if (activeProfile.supportsTouchSettings ||
            supportedFeatures.contains(F_TOUCHV2) ||
            supportedFeatures.contains(F_TOUCHV3) ||
            supportedFeatures.contains(F_TOUCHV4) ||
            supportedFeatures.contains(F_EARBUD)
        ) {
            queryTouchConfigInternal()
        }
        if (activeProfile.supportsGain) {
            sendCommandPaced(activeProfile.gainFeatureId, C_GAIN_GET)
        }
        if (activeProfile.supportsLed) {
            sendCommandPaced(activeProfile.ledFeatureId, C_LED_GET)
        }
        if (activeProfile.supportsSpatial || supportedFeatures.contains(F_SPATIAL_AUDIO)) {
            sendCommandPaced(F_SPATIAL_AUDIO, C_SPATIAL_GET_STATE)
            sendCommandPaced(F_SPATIAL_AUDIO, C_SPATIAL_GET_TRACKING)
        }
        if (activeProfile.supportsWearDetection || supportedFeatures.contains(F_LIGHT_SENSOR)) {
            sendCommandPaced(F_LIGHT_SENSOR, C_SENSOR_GET)
        }
        if (activeProfile.supportsDynamicBass || supportedFeatures.contains(F_DYBASS)) {
            sendCommandPaced(F_DYBASS, C_DYBASS_GET)
        }
        sendCommandPaced(F_VOICE, C_VOICE_GET)
        if (activeProfile.supportsLhdc || supportedFeatures.contains(F_CODEC_TYPE)) {
            sendCommandPaced(F_CODEC_TYPE, C_CODEC_GET_LHDC)
        }
        if (activeProfile.supportsLdac || supportedFeatures.contains(F_CODEC_TYPE)) {
            sendCommandPaced(F_CODEC_TYPE, C_CODEC_GET_LDAC)
        }
        if (activeProfile.supportsLc3 || supportedFeatures.contains(F_CODEC_TYPE)) {
            sendCommandPaced(F_CODEC_TYPE, C_CODEC_GET_LC3)
        }
        sendCommandPaced(F_ONEBRINGTWO, C_DUAL_GET_STATE)
        sendCommandPaced(F_ONEBRINGTWO, C_DUAL_GET_TIMEOUT)
        sendCommandPaced(F_ONEBRINGTWO, C_DUAL_GET_CURRENT_DEVICE)
        sendCommandPaced(F_ONEBRINGTWO, C_DUAL_GET_NEXT_DEVICE)
        fetchEqInternal()
    }

    fun fetchEq() {
        if (MoondropStateStore.state.value.isUsbDevice) {
            UsbEchoAClient.fetchEq()
            return
        }
        ioExecutor.execute { fetchEqInternal() }
    }

    private fun sendGetUserCurveChunksInternal() {
        val expectedBands = activeProfile.defaultBandCount
        if (expectedBands > 7) {
            // Official MusicProcessingRepository (Lwl3.b -> Ltf2.w):
            // Query >7-band curves in chunks of at most 7 bands: [0..6] then [7..N-1].
            var start = 0
            while (start < expectedBands) {
                val end = minOf(start + 7, expectedBands) - 1
                sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_GET_USER_CURVE, byteArrayOf(start.toByte(), end.toByte()))
                start = end + 1
            }
        } else {
            sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_GET_USER_CURVE)
        }
    }

    private fun fetchEqInternal() {
        sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_GET_PRESETS)
        sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_GET_CURRENT_PRESET)
        sendGetUserCurveChunksInternal()
    }

    private fun effectiveAcSetMap(): Map<AncMode, Int> {
        val prefs = AppPreferences.settings.value
        if (prefs.customAncMapEnabled && prefs.customAncMap.size >= 4) {
            return mapOf(
                AncMode.NORMAL to prefs.customAncMap[0],
                AncMode.ANC to prefs.customAncMap[1],
                AncMode.TRANSPARENCY to prefs.customAncMap[2],
                AncMode.WIND to prefs.customAncMap[3],
            )
        }
        return activeProfile.acSetMap
    }

    private fun effectiveGainSetMap(): Map<GainLevel, Int> {
        val custom = AppPreferences.settings.value.customGainMap
        if (custom != null && custom.size >= 3) {
            return mapOf(
                GainLevel.LOW to custom[0],
                GainLevel.MEDIUM to custom[1],
                GainLevel.HIGH to custom[2],
            )
        }
        return activeProfile.gainSetMap
    }

    fun getEffectiveAncList4(): List<Int> {
        val m = effectiveAcSetMap()
        return listOf(
            m[AncMode.NORMAL] ?: 1,
            m[AncMode.ANC] ?: 2,
            m[AncMode.TRANSPARENCY] ?: 4,
            m[AncMode.WIND] ?: 3,
        )
    }

    fun getEffectiveGainList3(): List<Int> {
        val m = effectiveGainSetMap()
        return listOf(
            m[GainLevel.LOW] ?: 2,
            m[GainLevel.MEDIUM] ?: 1,
            m[GainLevel.HIGH] ?: 0,
        )
    }

    fun setAncMode(mode: AncMode) {
        val cur = MoondropStateStore.state.value
        if (!cur.isConnected || cur.isUsbDevice) return
        if (cur.effectiveSupportedAncModes.isNotEmpty() && mode !in cur.effectiveSupportedAncModes) return
        ancV3AntiWindEnabled = (mode == AncMode.WIND)
        MoondropStateStore.updateForDevice(cur.macAddress) { it.copy(ancMode = mode) }
        syncSystemSurfaces()
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute

            val path = when {
                detectedAncPath != -1 -> detectedAncPath
                supportedFeatures.contains(F_ANC_V3) -> F_ANC_V3
                supportedFeatures.contains(F_ANC_V2) -> F_ANC_V2
                supportedFeatures.contains(F_AUDIO_CURATION) -> F_AUDIO_CURATION
                supportedFeatures.contains(F_ANC_V1) -> F_ANC_V1
                activeProfile.ancSwitchFeatureId == F_ANC_V3 -> F_ANC_V3
                activeProfile.ancV2SetMap != null -> F_ANC_V2
                else -> F_AUDIO_CURATION
            }

            when (path) {
                F_AUDIO_CURATION -> {
                    val devValue = (effectiveAcSetMap()[mode] ?: 1).toByte()
                    logInfo("TX AC_V1 SET_MODE (${mode.label} -> dev=$devValue)")
                    sendCommand(F_AUDIO_CURATION, C_AC_SET_MODE, byteArrayOf(devValue))
                }
                F_ANC_V2, F_ANC_V3 -> {
                    val prefs = AppPreferences.settings.value
                    val devValue = if (prefs.customAncMapEnabled && prefs.customAncMap.size >= 4) {
                        CustomAncOverrideMapper.txCode(mode, prefs.customAncMap)
                            ?: activeProfile.ancV2SetMap?.get(mode)
                            ?: mode.gaiaV2Value.toInt()
                    } else {
                        activeProfile.ancV2SetMap?.get(mode) ?: mode.gaiaV2Value.toInt()
                    }.toByte()
                    if (path == F_ANC_V3) {
                        logInfo("TX ANC_V3 SET_MODE (${mode.label} -> dev=$devValue)")
                        sendCommand(F_ANC_V3, C_ANC3_SET_MODE, byteArrayOf(devValue))
                        // Official V3AncV3Plugin (classes2.dex Lgl5): Anti-Wind is a dedicated 0/1 command (0x06)
                        if (mode == AncMode.WIND) {
                            sendCommandPaced(F_ANC_V3, C_ANC3_SET_ANTI_WIND, byteArrayOf(0x01))
                        } else if (activeProfile.supportsWind) {
                            sendCommandPaced(F_ANC_V3, C_ANC3_SET_ANTI_WIND, byteArrayOf(0x00))
                        }
                    } else {
                        logInfo("TX ANC_V2 SET_MODE (${mode.label} -> dev=$devValue)")
                        sendCommand(F_ANC_V2, C_ANC2_SET_MODE, byteArrayOf(devValue))
                    }
                }
                F_ANC_V1 -> {
                    val devValue: Byte = if (mode == AncMode.NORMAL) 0x00 else 0x01
                    logInfo("TX ANC_V1 SET_STATE (${mode.label} -> dev=$devValue)")
                    sendCommand(F_ANC_V1, C_ANC1_SET_STATE, byteArrayOf(devValue))
                }
            }
        }
    }

    fun cycleAncMode() {
        val state = MoondropStateStore.state.value
        val modes = state.effectiveSupportedAncModes.ifEmpty { listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY) }
        val idx = modes.indexOf(state.ancMode)
        val next = modes[(idx + 1) % modes.size]
        setAncMode(next)
    }

    private fun resolveAncSwitchFeatureId(): Int = when {
        supportedFeatures.contains(F_ANC_V3) || activeProfile.ancSwitchFeatureId == F_ANC_V3 -> F_ANC_V3
        supportedFeatures.contains(F_ANC_V2) || detectedAncPath == F_ANC_V2 || activeProfile.ancV2SetMap != null -> F_ANC_V2
        else -> F_AUDIO_CURATION
    }

    private fun queryTouchConfigInternal() {
        when {
            supportedFeatures.contains(F_TOUCHV4) -> {
                sendCommandPaced(F_TOUCHV4, C_TOUCH_V4_GET_CURRENT)
                sendCommandPaced(F_TOUCHV4, C_TOUCH_V4_GET_DEFAULT)
                sendCommandPaced(F_TOUCHV4, C_TOUCH_V4_GET_KNOCK, byteArrayOf(0xFF.toByte()))
            }
            supportedFeatures.contains(F_TOUCHV3) -> {
                sendCommandPaced(F_TOUCHV3, C_TOUCH_V2_V3_GET_CURRENT)
                sendCommandPaced(F_TOUCHV3, C_TOUCH_V2_V3_GET_DEFAULT)
            }
            supportedFeatures.contains(F_TOUCHV2) || activeProfile.touchProtocol == TouchProtocol.MODERN_V2 -> {
                sendCommandPaced(F_TOUCHV2, C_TOUCH_V2_V3_GET_CURRENT)
                sendCommandPaced(F_TOUCHV2, C_TOUCH_V2_V3_GET_DEFAULT)
            }
            else -> {
                // Legacy Earbud Touch (Space Travel 2, ST2 Ultra, Robin, Moca, Pill, Klukai, etc.)
                sendCommandPaced(F_EARBUD, C_EARBUD_GET_CURRENT_ACTION)
                sendCommandPaced(F_EARBUD, C_EARBUD_GET_DEFAULT_ACTION)
            }
        }
    }

    fun refreshAncSwitchConf() {
        val state = MoondropStateStore.state.value
        if (state.isUsbDevice || state.isSimulatedDevice) return
        ioExecutor.execute {
            if (!isLinkActive()) return@execute
            sendCommandPaced(resolveAncSwitchFeatureId(), C_AC_GET_SWITCH_CONF)
        }
    }

    fun refreshTouchConfig() {
        val state = MoondropStateStore.state.value
        if (state.isUsbDevice || state.isSimulatedDevice) return
        ioExecutor.execute {
            if (!isLinkActive()) return@execute
            queryTouchConfigInternal()
        }
    }

    fun setAncSwitchConf(
        order: AncSwitchOrder,
        enabledModes: Set<AncMode>,
        masterEnabled: Boolean? = null,
    ) {
        val path = resolveAncSwitchFeatureId()
        // Disassembled from Moondrop Link Flutter `0x607380`:
        // - V1 AUDIO_CURATION (0x08 — Space Travel 2, ST2 Ultra, Robin, Moca, GA2, etc.) ONLY
        //   accepts wire byte[4] = 0 (ON_OFF_TP, clockwise) or 1 (OFF_ON_TP, counter-clockwise);
        //   values 2..5 are rejected/reset to 0 by Bluetrum V1 firmware!
        // - V2/V3 (0x20 / 0x21 — Pudding, Mirage, Sparxie, Dots) accept all 6 codes 0..5.
        val effectiveOrder = if (path == F_AUDIO_CURATION) {
            when (order) {
                AncSwitchOrder.ON_TP_OFF,
                AncSwitchOrder.OFF_ON_TP,
                AncSwitchOrder.TP_OFF_ON,
                -> AncSwitchOrder.OFF_ON_TP // 0x01 (reverse cycle)
                else -> AncSwitchOrder.ON_OFF_TP // 0x00 (forward cycle)
            }
        } else {
            order
        }
        val effectiveMaster = masterEnabled ?: if (path == F_AUDIO_CURATION) {
            MoondropStateStore.state.value.ancSwitchMasterEnabled
        } else {
            enabledModes.isNotEmpty()
        }
        val masterByte: Byte = if (effectiveMaster) 0x01 else 0x00
        val payload = byteArrayOf(
            masterByte,
            if (AncMode.ANC in enabledModes) 0x01 else 0x00,
            if (AncMode.NORMAL in enabledModes) 0x01 else 0x00,
            if (AncMode.TRANSPARENCY in enabledModes) 0x01 else 0x00,
            effectiveOrder.wireCode.toByte(),
        )
        lastAncSwitchWriteMs = System.currentTimeMillis()
        ancSwitchOrderWrittenThisSession = true
        MoondropStateStore.update {
            it.copy(
                // Keep the exact 3-item order the user arranged in UI while transmitting
                // the firmware-accepted wire code (0/1 for V1 0x08, 0..5 for V2/V3 0x20/0x21).
                ancSwitchOrder = order,
                ancSwitchEnabledModes = enabledModes,
                ancSwitchMasterEnabled = masterByte.toInt() != 0,
            )
        }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val payloadSuffix = if (BuildConfig.DEBUG) "bytes=${payload.joinToString(" ") { "%02X".format(it) }}" else "${payload.size}B"
            logInfo("TX ANC SET_SWITCH_CONF (feat=0x${path.toString(16)}, ui=${order.name} -> wire=${effectiveOrder.name}, $payloadSuffix)")
            sendCommand(path, C_AC_SET_SWITCH_CONF, payload)
            // Only do a 0x29 readback on V2/V3 (0x20/0x21). Bluetrum V1 (0x08) firmware
            // echoes the accepted 5 bytes on 0x2A ACK, whereas 0x29 always reads byte[4]=0x00
            // (matching Moondrop Link's /ancSetting which never re-queries 0x29 after 0x2A).
            if (path != F_AUDIO_CURATION) {
                mainHandler.postDelayed({
                    ioExecutor.execute {
                        if (isLinkActive()) sendCommandPaced(path, C_AC_GET_SWITCH_CONF)
                    }
                }, 800)
            }
        }
    }

    fun setLegacyTouchConfig(config: LegacyTouchConfig) {
        MoondropStateStore.update { it.copy(legacyTouchConfig = config, touchProtocol = TouchProtocol.LEGACY_EARBUD_V1) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val payload = config.toSetPayload()
            val payloadSuffix = if (BuildConfig.DEBUG) "len=${payload.size}, bytes=${payload.joinToString(" ") { "%02X".format(it) }}" else "${payload.size}B"
            logInfo("TX EARBUD SET_BUTTON_ACTION (0x01 cmd 0x03, $payloadSuffix)")
            sendCommand(F_EARBUD, C_EARBUD_SET_BUTTON_ACTION, payload)
            mainHandler.postDelayed({
                ioExecutor.execute {
                    if (isLinkActive()) sendCommandPaced(F_EARBUD, C_EARBUD_GET_CURRENT_ACTION)
                }
            }, 450)
        }
    }

    fun resetLegacyTouchConfig() {
        val state = MoondropStateStore.state.value
        val curSize = state.legacyTouchConfig.entries.size
        val defEntries = state.legacyTouchDefaultConfig.entries
        val matched = if (curSize > 0 && defEntries.size >= curSize) defEntries.take(curSize) else defEntries
        setLegacyTouchConfig(LegacyTouchConfig(enabled = true, entries = matched))
    }

    fun setTouchConfig(config: TouchConfig) {
        MoondropStateStore.update { it.copy(touchConfig = config) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val proto = MoondropStateStore.state.value.touchProtocol
            val (feat, setCmd, getCmd, payload) = when {
                proto == TouchProtocol.MODERN_V4 || supportedFeatures.contains(F_TOUCHV4) -> {
                    val p = config.toPayload()
                    Quad(F_TOUCHV4, C_TOUCH_V4_SET, C_TOUCH_V4_GET_CURRENT, p)
                }
                proto == TouchProtocol.MODERN_V3 || supportedFeatures.contains(F_TOUCHV3) -> {
                    val p7 = config.toPayloadV3()
                    Quad(F_TOUCHV3, C_TOUCH_V2_V3_SET, C_TOUCH_V2_V3_GET_CURRENT, p7)
                }
                else -> {
                    val p = config.toPayload()
                    Quad(F_TOUCHV2, C_TOUCH_V2_V3_SET, C_TOUCH_V2_V3_GET_CURRENT, p)
                }
            }
            val payloadSuffix = if (BuildConfig.DEBUG) "bytes=${payload.joinToString(" ") { "%02X".format(it) }}" else "${payload.size}B"
            logInfo("TX TOUCH SET (feat=0x${feat.toString(16)}, cmd=0x${setCmd.toString(16)}, $payloadSuffix)")
            sendCommand(feat, setCmd, payload)
            mainHandler.postDelayed({
                ioExecutor.execute {
                    if (isLinkActive()) sendCommandPaced(feat, getCmd)
                }
            }, 450)
        }
    }

    fun resetTouchConfig() {
        val state = MoondropStateStore.state.value
        if (state.touchProtocol == TouchProtocol.LEGACY_EARBUD_V1) {
            resetLegacyTouchConfig()
        } else {
            setTouchConfig(state.touchDefaultConfig)
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    fun setGainLevel(level: GainLevel) {
        MoondropStateStore.update { it.copy(gainLevel = level) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val devInt = effectiveGainSetMap()[level] ?: 1
            if (devInt < 0) return@execute
            val devByte = devInt.toByte()
            logInfo("TX DAC_GAIN (${level.label} -> dev=$devByte)")
            sendCommand(activeProfile.gainFeatureId, C_GAIN_SET, byteArrayOf(devByte))
            mainHandler.postDelayed({
                ioExecutor.execute { sendCommand(activeProfile.gainFeatureId, C_GAIN_GET) }
            }, 350)
        }
    }

    fun setSpatialAudioEnabled(enabled: Boolean) {
        MoondropStateStore.update { it.copy(spatialAudioEnabled = enabled) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            logInfo("TX SPATIAL_AUDIO (enabled=$enabled)")
            sendCommand(F_SPATIAL_AUDIO, C_SPATIAL_SET_STATE, byteArrayOf(if (enabled) 0x01 else 0x00))
            mainHandler.postDelayed({
                ioExecutor.execute { sendCommand(F_SPATIAL_AUDIO, C_SPATIAL_GET_STATE) }
            }, 400)
        }
    }

    fun setHeadTrackingMode(mode: Int) {
        val clamped = mode.coerceIn(0, 2)
        MoondropStateStore.update { it.copy(headTrackingMode = clamped) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            logInfo("TX HEAD_TRACKING (mode=$clamped)")
            sendCommand(F_SPATIAL_AUDIO, C_SPATIAL_SET_TRACKING, byteArrayOf(clamped.toByte()))
            mainHandler.postDelayed({
                ioExecutor.execute { sendCommand(F_SPATIAL_AUDIO, C_SPATIAL_GET_TRACKING) }
            }, 400)
        }
    }

    fun setWindNoiseReduction(enabled: Boolean) {
        setAncMode(if (enabled) AncMode.WIND else AncMode.ANC)
    }

    fun setLedEnabled(enabled: Boolean) {
        MoondropStateStore.update { it.copy(ledEnabled = enabled) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val value: Byte = if (enabled) 0x01 else 0x00
            logInfo("TX LED (enabled=$enabled, feature=0x${activeProfile.ledFeatureId.toString(16)})")
            sendCommand(activeProfile.ledFeatureId, C_LED_SET, byteArrayOf(value))
            mainHandler.postDelayed({
                ioExecutor.execute { sendCommand(activeProfile.ledFeatureId, C_LED_GET) }
            }, 350)
        }
    }

    fun setDualDeviceEnabled(enabled: Boolean) {
        lastDualStateWriteMs = System.currentTimeMillis()
        pendingDualStateReadback?.let { mainHandler.removeCallbacks(it) }
        MoondropStateStore.update { it.copy(dualDeviceEnabled = enabled) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val v: Byte = if (enabled) 0x01 else 0x00
            logInfo("TX ONEBRINGTWO SET_STATE (enabled=$enabled)")
            sendCommand(F_ONEBRINGTWO, C_DUAL_SET_STATE, byteArrayOf(v))
            val rb = Runnable {
                ioExecutor.execute {
                    sendCommand(F_ONEBRINGTWO, C_DUAL_GET_STATE)
                    if (enabled) {
                        sendCommandPaced(F_ONEBRINGTWO, C_DUAL_GET_CURRENT_DEVICE)
                        sendCommandPaced(F_ONEBRINGTWO, C_DUAL_GET_NEXT_DEVICE)
                    }
                }
            }
            pendingDualStateReadback = rb
            mainHandler.postDelayed(rb, 1600)
        }
    }

    /**
     * Queries both connected host device slots from F_ONEBRINGTWO (0x14) cmds 0x05 & 0x06.
     */
    fun refreshDualConnectedHosts() {
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            sendCommandPaced(F_ONEBRINGTWO, C_DUAL_GET_CURRENT_DEVICE)
            sendCommandPaced(F_ONEBRINGTWO, C_DUAL_GET_NEXT_DEVICE)
        }
    }

    /**
     * Disconnects a specific host device from the earbuds via official Moondrop F_ONEBRINGTWO
     * command 0x07 with the 6-byte raw MAC address payload (derived from Lhd1.a + Lex0.w).
     */
    fun disconnectDualDeviceHost(macAddress: String) {
        val hex = macAddress.replace(":", "").trim()
        if (hex.length != 12) return
        val macBytes = try {
            ByteArray(6) { idx ->
                hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        } catch (_: Throwable) {
            return
        }
        MoondropStateStore.update { cur ->
            cur.copy(
                dualConnectedHosts = cur.dualConnectedHosts.filterNot {
                    it.macAddress.equals(macAddress, ignoreCase = true)
                },
            )
        }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            logInfo("TX ONEBRINGTWO DISCONNECT_DEVICE ($macAddress)")
            sendCommand(F_ONEBRINGTWO, C_DUAL_DISCONNECT_DEVICE, macBytes)
            mainHandler.postDelayed({
                refreshDualConnectedHosts()
            }, 900L)
        }
    }

    fun setDualDeviceTimeout(timeoutCode: Int) {
        val clamped = timeoutCode.coerceIn(0, 5)
        lastDualTimeoutWriteMs = System.currentTimeMillis()
        pendingDualTimeoutReadback?.let { mainHandler.removeCallbacks(it) }
        MoondropStateStore.update { it.copy(dualDeviceTimeoutCode = clamped) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            logInfo("TX ONEBRINGTWO SET_TIMEOUT (code=$clamped)")
            sendCommand(F_ONEBRINGTWO, C_DUAL_SET_TIMEOUT, byteArrayOf(clamped.toByte()))
            val rb = Runnable {
                ioExecutor.execute { sendCommand(F_ONEBRINGTWO, C_DUAL_GET_TIMEOUT) }
            }
            pendingDualTimeoutReadback = rb
            mainHandler.postDelayed(rb, 1600)
        }
    }

    fun setPromptSound(enabled: Boolean, volume: Int, voiceIndex: Int = MoondropStateStore.state.value.promptSoundVoiceIndex) {
        val clampedVol = volume.coerceIn(0, 100)
        val clampedIdx = voiceIndex.coerceIn(0, 1)
        MoondropStateStore.update {
            it.copy(
                promptSoundEnabled = enabled,
                promptSoundVolume = clampedVol,
                promptSoundVoiceIndex = clampedIdx,
            )
        }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val payload = byteArrayOf(
                if (enabled) 0x01 else 0x00,
                clampedVol.toByte(),
                clampedIdx.toByte(),
            )
            logInfo("TX VOICE_CONF (enabled=$enabled, vol=$clampedVol, idx=$clampedIdx)")
            sendCommand(F_VOICE, C_VOICE_SET, payload)
            mainHandler.postDelayed({
                ioExecutor.execute { sendCommand(F_VOICE, C_VOICE_GET) }
            }, 350)
        }
    }

    fun setTouchKnockVolumeEnabled(enabled: Boolean) {
        MoondropStateStore.update { it.copy(touchKnockVolumeEnabled = enabled) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val v: Byte = if (enabled) 0x01 else 0x00
            logInfo("TX TOUCHV4 SET_KNOCK_STATE (enabled=$enabled)")
            sendCommand(F_TOUCHV4, C_TOUCH_V4_SET_KNOCK, byteArrayOf(v))
        }
    }

    fun setLhdcEnabled(enabled: Boolean) {
        MoondropStateStore.update { it.copy(lhdcEnabled = enabled) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val v: Byte = if (enabled) 0x01 else 0x00
            logInfo("TX CODEC_TYPE SET_LHDC (enabled=$enabled)")
            sendCommand(F_CODEC_TYPE, C_CODEC_SET_LHDC, byteArrayOf(v))
            mainHandler.postDelayed({
                ioExecutor.execute { sendCommand(F_CODEC_TYPE, C_CODEC_GET_LHDC) }
            }, 450)
        }
    }

    fun setLdacEnabled(enabled: Boolean) {
        MoondropStateStore.update { it.copy(ldacEnabled = enabled) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val v: Byte = if (enabled) 0x01 else 0x00
            logInfo("TX CODEC_TYPE SET_LDAC (enabled=$enabled)")
            sendCommand(F_CODEC_TYPE, C_CODEC_SET_LDAC, byteArrayOf(v))
            mainHandler.postDelayed({
                ioExecutor.execute { sendCommand(F_CODEC_TYPE, C_CODEC_GET_LDAC) }
            }, 450)
        }
    }

    fun setLc3Enabled(enabled: Boolean) {
        MoondropStateStore.update { it.copy(lc3Enabled = enabled) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val v: Byte = if (enabled) 0x01 else 0x00
            logInfo("TX CODEC_TYPE SET_LC3 (enabled=$enabled)")
            sendCommand(F_CODEC_TYPE, C_CODEC_SET_LC3, byteArrayOf(v))
            mainHandler.postDelayed({
                ioExecutor.execute { sendCommand(F_CODEC_TYPE, C_CODEC_GET_LC3) }
            }, 450)
        }
    }

    fun setWearDetectionEnabled(enabled: Boolean) {
        MoondropStateStore.update { it.copy(wearDetectionEnabled = enabled) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val v: Byte = if (enabled) 0x01 else 0x00
            logInfo("TX LIGHT_SENSOR SET (enabled=$enabled)")
            sendCommand(F_LIGHT_SENSOR, C_SENSOR_SET, byteArrayOf(v))
            mainHandler.postDelayed({
                ioExecutor.execute { sendCommand(F_LIGHT_SENSOR, C_SENSOR_GET) }
            }, 400)
        }
    }

    fun setDynamicBassEnabled(enabled: Boolean) {
        MoondropStateStore.update { it.copy(dynamicBassEnabled = enabled) }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            val v: Byte = if (enabled) 0x01 else 0x00
            logInfo("TX DYBASS SET (enabled=$enabled)")
            sendCommand(F_DYBASS, C_DYBASS_SET, byteArrayOf(v))
            mainHandler.postDelayed({
                ioExecutor.execute { sendCommand(F_DYBASS, C_DYBASS_GET) }
            }, 400)
        }
    }

    fun setEqPreset(presetId: Int) {
        if (MoondropStateStore.state.value.isUsbDevice) {
            UsbEchoAClient.selectUsbEqPreset(presetId)
            return
        }
        MoondropStateStore.update {
            it.copy(currentEqPreset = presetId, eqStatusMessage = "Applying preset #$presetId…")
        }
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) return@execute
            logInfo("TX EQ SET_PRESET ($presetId)")
            sendCommand(F_MUSIC_PROCESSING, C_EQ_SET_PRESET, byteArrayOf(presetId.toByte()))
            mainHandler.postDelayed({
                ioExecutor.execute {
                    sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_GET_CURRENT_PRESET)
                    sendGetUserCurveChunksInternal()
                }
            }, 400)
        }
    }

    /**
     * Lightweight real-time EQ write for live auditioning while dragging faders/sliders
     * in Sound Studio—skips noisy readbacks so playback stays responsive.
     */
    fun previewEqProfile(profile: PeEqCodec.Profile, persistToCache: Boolean = false) {
        val state = MoondropStateStore.state.value
        if (state.isUsbDevice) {
            UsbEchoAClient.previewEqProfile(profile, persistToCache = persistToCache)
            return
        }
        if (state.isSimulatedDevice) {
            val simTargetBands = state.maxBandCount.coerceAtLeast(profile.bands.size.coerceAtLeast(5))
            val simFitted = PeEqCodec.fitBandCount(profile, simTargetBands)
            MoondropStateStore.update {
                it.copy(
                    eqProfile = simFitted,
                    eqHardwareEditable = true,
                    eqStatusMessage = "Demo · live ${simFitted.bands.size}-band preview (${"%.1f".format(simFitted.preampDb)} dB preamp)",
                )
            }
            MoondropStateStore.saveSnapshotForActive()
            return
        }
        val targetBands = when {
            lastEqBandCount > 0 -> lastEqBandCount
            lastRawEqSize > 0 -> PeEqCodec.bandsForSize(lastRawEqSize) ?: profile.bands.size
            else -> profile.bands.size
        }
        val fitted = PeEqCodec.fitBandCount(profile, targetBands)
        val expectedMac = state.macAddress
        if (expectedMac.isNotBlank()) {
            updateBtDeviceState(expectedMac) { it.copy(eqProfile = fitted) }
        } else {
            MoondropStateStore.update { it.copy(eqProfile = fitted) }
        }
        val previewSeq = eqPreviewSequencer.next()
        ioExecutor.execute {
            if (!isLinkActive() || !eqPreviewSequencer.isCurrent(previewSeq)) return@execute
            val useAiroha = activeProfile.usesAirohaPeq

            val curPreset = MoondropStateStore.state.value.currentEqPreset
            if (curPreset != 0x3F) {
                sendCommand(F_MUSIC_PROCESSING, C_EQ_SET_PRESET, byteArrayOf(0x3F))
                if (expectedMac.isNotBlank()) {
                    updateBtDeviceState(expectedMac) { it.copy(currentEqPreset = 0x3F) }
                } else {
                    MoondropStateStore.update { it.copy(currentEqPreset = 0x3F) }
                }
                try {
                    Thread.sleep(90)
                } catch (_: InterruptedException) {
                }
            }

            if (useAiroha) {
                val airohaChunks = try {
                    AirohaPeqCodec.encodeGaiaChunks(fitted)
                } catch (_: Exception) {
                    return@execute
                }
                val meta = try {
                    AirohaPeqCodec.encodeMetadataPacket(fitted)
                } catch (_: Exception) {
                    return@execute
                }
                for (chunk in airohaChunks) {
                    if (!isLinkActive() || !eqPreviewSequencer.isCurrent(previewSeq)) return@execute
                    sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_SET_USER_CURVE, chunk)
                }
                if (isLinkActive() && eqPreviewSequencer.isCurrent(previewSeq)) {
                    sendCommand(F_MUSIC_PROCESSING, C_EQ_SET_AIROHA_META, meta)
                }
                return@execute
            }

            val chunks = try {
                PeEqCodec.encodeChunks(fitted, maxBandsPerChunk = 7, hasPreamp = lastEqHasPreamp)
            } catch (_: Exception) {
                return@execute
            }
            for ((idx, chunk) in chunks.withIndex()) {
                if (!isLinkActive() || !eqPreviewSequencer.isCurrent(previewSeq)) return@execute
                if (idx + 1 < chunks.size) {
                    sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_SET_USER_CURVE, chunk)
                } else {
                    sendCommand(F_MUSIC_PROCESSING, C_EQ_SET_USER_CURVE, chunk)
                }
            }
        }
    }

    fun applyEqProfile(profile: PeEqCodec.Profile) {
        val state = MoondropStateStore.state.value
        if (state.isUsbDevice) {
            UsbEchoAClient.applyEqProfile(profile)
            return
        }
        if (state.isSimulatedDevice) {
            val simTargetBands = state.maxBandCount.coerceAtLeast(profile.bands.size.coerceAtLeast(5))
            val simFitted = PeEqCodec.fitBandCount(profile, simTargetBands)
            MoondropStateStore.update {
                it.copy(
                    eqProfile = simFitted,
                    eqHardwareEditable = true,
                    eqStatusMessage = "Demo · ${simFitted.bands.size}-band EQ saved",
                )
            }
            MoondropStateStore.saveSnapshotForActive()
            syncSystemSurfaces()
            return
        }
        val targetBands = when {
            lastEqBandCount > 0 -> lastEqBandCount
            lastRawEqSize > 0 -> PeEqCodec.bandsForSize(lastRawEqSize) ?: profile.bands.size
            else -> profile.bands.size
        }
        val fitted = PeEqCodec.fitBandCount(profile, targetBands)
        if (!state.isSimulatedDevice && state.macAddress.isNotBlank()) {
            appContext?.let { ctx ->
                AppPreferences.saveDeviceEqProfile(ctx, state.macAddress, fitted)
            }
        }
        MoondropStateStore.update {
            it.copy(eqProfile = fitted, eqStatusMessage = "Saving EQ to device…")
        }
        // Cancel any in-flight live preview so the final commit takes priority cleanly
        eqPreviewSequencer.next()
        ioExecutor.execute {
            if (!ensureConnectedOnIo()) {
                MoondropStateStore.update { it.copy(eqStatusMessage = "Connect device first") }
                return@execute
            }

            val curPreset = MoondropStateStore.state.value.currentEqPreset
            if (curPreset != 0x3F) {
                sendCommand(F_MUSIC_PROCESSING, C_EQ_SET_PRESET, byteArrayOf(0x3F))
                Thread.sleep(150)
            }

            if (activeProfile.usesAirohaPeq) {
                val airohaChunks = try {
                    AirohaPeqCodec.encodeGaiaChunks(fitted)
                } catch (_: Exception) {
                    MoondropStateStore.update { it.copy(eqStatusMessage = "Invalid EQ curve") }
                    return@execute
                }
                val meta = try {
                    AirohaPeqCodec.encodeMetadataPacket(fitted)
                } catch (_: Exception) {
                    MoondropStateStore.update { it.copy(eqStatusMessage = "Invalid EQ curve") }
                    return@execute
                }
                for ((idx, chunk) in airohaChunks.withIndex()) {
                    logInfo("TX AIROHA EQ chunk ${idx + 1}/${airohaChunks.size} (${chunk.size}B)")
                    sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_SET_USER_CURVE, chunk)
                }
                logInfo("TX AIROHA EQ metadata cmd 0x07 (${meta.size}B)${if (BuildConfig.DEBUG) ": ${meta.toHex()}" else ""}")
                sendCommand(F_MUSIC_PROCESSING, C_EQ_SET_AIROHA_META, meta)
            } else {
                val chunks = try {
                    PeEqCodec.encodeChunks(fitted, maxBandsPerChunk = 7, hasPreamp = lastEqHasPreamp)
                } catch (_: Exception) {
                    MoondropStateStore.update { it.copy(eqStatusMessage = "Invalid EQ curve") }
                    return@execute
                }
                for ((idx, chunk) in chunks.withIndex()) {
                    logInfo("TX EQ SET_USER_CURVE chunk ${idx + 1}/${chunks.size} (${chunk.size}B)${if (BuildConfig.DEBUG) ": ${chunk.toHex()}" else ""}")
                    if (idx + 1 < chunks.size) {
                        sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_SET_USER_CURVE, chunk)
                    } else {
                        sendCommand(F_MUSIC_PROCESSING, C_EQ_SET_USER_CURVE, chunk)
                    }
                }
            }

            mainHandler.postDelayed({
                ioExecutor.execute {
                    sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_GET_CURRENT_PRESET)
                    sendGetUserCurveChunksInternal()
                }
            }, 550)
        }
    }

    private fun ensureConnectedOnIo(): Boolean {
        if (MoondropStateStore.state.value.isSimulatedDevice) return false
        if (isLinkActive()) return true
        val dev = connectedDevice ?: return false
        if (!isDeviceConnectedAtOs(dev)) return false
        val claimed = synchronized(linkLock) {
            if (connectingInFlight.get()) {
                false
            } else {
                connectingInFlight.set(true)
                connectingAddress = dev.address
                true
            }
        }
        if (!claimed) return false
        return try {
            connectRfcomm(dev)
        } finally {
            synchronized(linkLock) {
                connectingInFlight.set(false)
                if (connectingAddress == dev.address) {
                    connectingAddress = null
                }
            }
        }
    }

    private fun sendCommandPaced(feature: Int, command: Int, payload: ByteArray = byteArrayOf()) {
        sendCommand(feature, command, payload)
        try {
            Thread.sleep(70)
        } catch (_: InterruptedException) {
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendCommand(feature: Int, command: Int, payload: ByteArray = byteArrayOf()) {
        val pdu = buildGaiaV3Pdu(feature, PDU_COMMAND, command, payload)

        if (rfcommRunning.get() && socket?.isConnected == true) {
            val frameMode = if (lockedFrameMode != -1) lockedFrameMode else currentFrameMode
            val wireBytes = when (frameMode) {
                FRAME_V4 -> wrapRfcomm(pdu, version = 4)
                FRAME_V3 -> wrapRfcomm(pdu, version = 3)
                FRAME_V1 -> wrapRfcomm(pdu, version = 1)
                else -> pdu
            }
            try {
                val out = socket?.outputStream ?: return
                out.write(wireBytes)
                out.flush()
                val txSuffix = if (BuildConfig.DEBUG) wireBytes.toHex() else "${wireBytes.size}B"
                logInfo("TX(spp) f=0x${feature.toString(16)} c=0x${command.toString(16)}: $txSuffix")
            } catch (e: IOException) {
                logInfo("RFCOMM write failed: ${e.message}")
            }
            return
        }

        val (ready, gatt, ch) = synchronized(linkLock) {
            Triple(bleReady.get(), activeGatt, bleCmdChar)
        }
        if (ready && gatt != null && ch != null) {
            if (!hasBtConnectPerm(appContext)) {
                logInfo("BLE write skipped: missing BLUETOOTH_CONNECT")
                return
            }
            enqueueBleWrite(pdu)
            val txSuffix = if (BuildConfig.DEBUG) pdu.toHex() else "${pdu.size}B"
            logInfo("TX(ble${if (bleUseAirohaWrapper) ":airoha" else ""}) f=0x${feature.toString(16)} c=0x${command.toString(16)}: $txSuffix")
        }
    }

    private fun buildGaiaV3Pdu(
        feature: Int,
        pduType: Int,
        command: Int,
        payload: ByteArray = byteArrayOf(),
    ): ByteArray {
        val cmdHeader = (feature shl 9) or ((pduType and 0x03) shl 7) or (command and 0x7F)
        val out = ByteArray(4 + payload.size)
        out[0] = ((GAIA_VENDOR_QUALCOMM shr 8) and 0xFF).toByte()
        out[1] = (GAIA_VENDOR_QUALCOMM and 0xFF).toByte()
        out[2] = ((cmdHeader shr 8) and 0xFF).toByte()
        out[3] = (cmdHeader and 0xFF).toByte()
        payload.copyInto(out, destinationOffset = 4)
        return out
    }

    private fun wrapRfcomm(pdu: ByteArray, version: Int): ByteArray {
        val payloadLen = (pdu.size - 4).coerceAtLeast(0)
        val useExtLen = version >= 4 && payloadLen > 255
        val headerSize = if (useExtLen) 5 else 4
        val frame = ByteArray(headerSize + pdu.size)
        frame[0] = SOF.toByte()
        frame[1] = version.toByte()
        frame[2] = (if (useExtLen) FLAG_LENGTH_EXTENSION else 0x00).toByte()
        if (useExtLen) {
            frame[3] = ((payloadLen shr 8) and 0xFF).toByte()
            frame[4] = (payloadLen and 0xFF).toByte()
        } else {
            frame[3] = (payloadLen and 0xFF).toByte()
        }
        pdu.copyInto(frame, destinationOffset = headerSize)
        return frame
    }

    private fun parseRfcommChunk(chunk: ByteArray): List<ByteArray> {
        val results = mutableListOf<ByteArray>()
        synchronized(rxBuffer) {
            if (rxBuffer.size + chunk.size > 16384) {
                logInfo("RFCOMM RX buffer overflow (${rxBuffer.size + chunk.size}B); clearing & resyncing")
                rxBuffer.clear()
                if (chunk.size > 16384) return results
            }
            for (b in chunk) rxBuffer.add(b)

            while (rxBuffer.size >= 2) {
                val b0 = rxBuffer[0].toInt() and 0xFF
                val b1 = rxBuffer[1].toInt() and 0xFF

                if (b0 == SOF && b1 in 1..4) {
                    if (rxBuffer.size < 4) break
                    val flags = rxBuffer[2].toInt() and 0xFF
                    val hasExtLen = b1 >= 4 && (flags and FLAG_LENGTH_EXTENSION) != 0
                    val hasChecksum = (flags and FLAG_CHECKSUM) != 0
                    val headerSize = if (hasExtLen) 5 else 4
                    if (rxBuffer.size < headerSize) break

                    val payloadLen = if (hasExtLen) {
                        ((rxBuffer[3].toInt() and 0xFF) shl 8) or (rxBuffer[4].toInt() and 0xFF)
                    } else {
                        rxBuffer[3].toInt() and 0xFF
                    }
                    if (payloadLen > 4096) {
                        logInfo("RFCOMM frame payloadLen=$payloadLen > 4096; skipping bad SOF")
                        rxBuffer.removeAt(0)
                        continue
                    }
                    val totalSize = headerSize + 4 + payloadLen + (if (hasChecksum) 1 else 0)
                    if (rxBuffer.size < totalSize) break

                    if (hasChecksum) {
                        var xor = 0
                        for (i in 0 until totalSize - 1) {
                            xor = xor xor (rxBuffer[i].toInt() and 0xFF)
                        }
                        val frameChecksum = rxBuffer[totalSize - 1].toInt() and 0xFF
                        if (xor != frameChecksum) {
                            rxBuffer.subList(0, totalSize).clear()
                            logInfo("Dropped GAIA v$b1 frame: checksum mismatch")
                            continue
                        }
                    }

                    val pdu = ByteArray(4 + payloadLen)
                    for (i in pdu.indices) {
                        pdu[i] = rxBuffer[headerSize + i]
                    }
                    rxBuffer.subList(0, totalSize).clear()
                    if (lockedFrameMode == -1) {
                        lockedFrameMode = when (b1) {
                            4 -> FRAME_V4
                            3 -> FRAME_V3
                            else -> FRAME_V1
                        }
                        logInfo("Locked RFCOMM framing to v$b1")
                    }
                    results.add(pdu)
                } else if (currentFrameMode == FRAME_BARE &&
                    b0 == 0x00 && b1 == GAIA_VENDOR_QUALCOMM &&
                    (lockedFrameMode == -1 || lockedFrameMode == FRAME_BARE)
                ) {
                    if (rxBuffer.size < 4) break
                    val pdu = ByteArray(rxBuffer.size)
                    for (i in pdu.indices) pdu[i] = rxBuffer[i]
                    rxBuffer.clear()
                    if (lockedFrameMode == -1) {
                        lockedFrameMode = FRAME_BARE
                        logInfo("Locked RFCOMM framing to bare")
                    }
                    results.add(pdu)
                } else {
                    var dropCount = 1
                    val limit = rxBuffer.size
                    while (dropCount < limit) {
                        val byteVal = rxBuffer[dropCount].toInt() and 0xFF
                        if (byteVal == SOF) break
                        if (currentFrameMode == FRAME_BARE &&
                            byteVal == 0x00 &&
                            (dropCount + 1 == limit || (rxBuffer[dropCount + 1].toInt() and 0xFF) == GAIA_VENDOR_QUALCOMM)
                        ) {
                            break
                        }
                        dropCount++
                    }
                    rxBuffer.subList(0, dropCount).clear()
                }
            }
        }
        return results
    }

    private fun registerNotificationIfNeeded(feature: Int) {
        if (registeredNotifications.add(feature)) {
            sendCommandPaced(F_BASIC, C_BASIC_REGISTER_NOTIFICATION, byteArrayOf(feature.toByte()))
        }
    }

    private fun handleGaiaPdu(pdu: ByteArray) {
        if (pdu.size < 4) return
        val vendor = ((pdu[0].toInt() and 0xFF) shl 8) or (pdu[1].toInt() and 0xFF)
        if (vendor != GAIA_VENDOR_QUALCOMM) return
        // Ignore stale BT packets if the user has switched to a USB DAC or another device
        val activeBtMac = connectedDevice?.address ?: return
        val activeUiState = MoondropStateStore.state.value
        if (activeUiState.isUsbDevice || activeUiState.macAddress != activeBtMac) {
            return
        }

        val cmdHeader = ((pdu[2].toInt() and 0xFF) shl 8) or (pdu[3].toInt() and 0xFF)
        val feature = (cmdHeader shr 9) and 0x7F
        val pduType = (cmdHeader shr 7) and 0x03
        val command = cmdHeader and 0x7F
        val payload = if (pdu.size > 4) pdu.copyOfRange(4, pdu.size) else byteArrayOf()

        lastGaiaRxMs = System.currentTimeMillis()
        consecutiveSilentPolls = 0

        if (!receivedAnyGaia) {
            receivedAnyGaia = true
            ioExecutor.execute {
                registerNotificationIfNeeded(F_AUDIO_CURATION)
                registerNotificationIfNeeded(F_ANC_V2)
                if (activeProfile.ancSwitchFeatureId == F_ANC_V3 || supportedFeatures.contains(F_ANC_V3)) {
                    registerNotificationIfNeeded(F_ANC_V3)
                }
                registerNotificationIfNeeded(F_BATTERY)
                if (activeProfile.supportsGain) {
                    registerNotificationIfNeeded(activeProfile.gainFeatureId)
                }
                if (activeProfile.supportsLed) {
                    registerNotificationIfNeeded(activeProfile.ledFeatureId)
                }
                registerNotificationIfNeeded(F_VOICE)
                registerNotificationIfNeeded(F_ONEBRINGTWO)
            }
        }

        val rxSuffix = if (BuildConfig.DEBUG) payload.toHex() else "${payload.size}B"
        logInfo("RX f=0x${feature.toString(16)} t=$pduType c=0x${command.toString(16)}: $rxSuffix")
        if (pduType == PDU_ERROR) {
            when (feature) {
                F_VOICE -> {
                    if (command == C_VOICE_GET) {
                        updateBtDeviceState(activeBtMac) { it.copy(promptSoundSupported = false) }
                    }
                }
                F_CODEC_TYPE -> {
                    when (command) {
                        C_CODEC_GET_LHDC -> updateBtDeviceState(activeBtMac) { it.copy(lhdcSupported = false) }
                        C_CODEC_GET_LDAC -> updateBtDeviceState(activeBtMac) { it.copy(ldacSupported = false) }
                        C_CODEC_GET_LC3 -> updateBtDeviceState(activeBtMac) { it.copy(lc3Supported = false) }
                    }
                }
                F_LIGHT_SENSOR -> {
                    if (command == C_SENSOR_GET) {
                        updateBtDeviceState(activeBtMac) { it.copy(wearDetectionSupported = false) }
                    }
                }
                F_DYBASS -> {
                    if (command == C_DYBASS_GET) {
                        updateBtDeviceState(activeBtMac) { it.copy(dynamicBassSupported = false) }
                    }
                }
                F_SPATIAL_AUDIO -> {
                    if (command == C_SPATIAL_GET_STATE) {
                        updateBtDeviceState(activeBtMac) { it.copy(supportsSpatial = false) }
                    }
                }
                F_ONEBRINGTWO -> {
                    if (command == C_DUAL_GET_STATE) {
                        updateBtDeviceState(activeBtMac) { it.copy(dualDeviceSupported = false) }
                    }
                }
                activeProfile.gainFeatureId -> {
                    if (command == C_GAIN_GET) {
                        updateBtDeviceState(activeBtMac) { it.copy(supportsGain = false) }
                    }
                }
                activeProfile.ledFeatureId -> {
                    if (command == C_LED_GET) {
                        updateBtDeviceState(activeBtMac) { it.copy(supportsLed = false) }
                    }
                }
                F_AUDIO_CURATION, F_ANC_V2, F_ANC_V3 -> {
                    if (command == C_AC_GET_SWITCH_CONF && feature == resolveAncSwitchFeatureId()) {
                        updateBtDeviceState(activeBtMac) { it.copy(ancSwitchConfSupported = false) }
                    }
                }
                F_MUSIC_PROCESSING -> {
                    // If a >7-band firmware rejects chunked [start, end] GET_USER_CURVE, fall back once to empty payload.
                    if (command == C_EQ_GET_USER_CURVE && activeProfile.defaultBandCount > 7 && !eqEmptyFallbackRetried) {
                        eqEmptyFallbackRetried = true
                        ioExecutor.execute {
                            if (isLinkActive()) {
                                sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_GET_USER_CURVE)
                            }
                        }
                    }
                }
                F_BATTERY -> {
                    // Some firmwares reject combined [1, 2, 3] if case is asleep/unsupported;
                    // retry [1, 2] and [3] separately once, and if [3] itself errors mark case
                    // queries suppressed until GET_SUPPORTED reports ID 3 again.
                    if (command == C_BATT_GET_BATTERY_LEVELS) {
                        if (!batterySplitRetried) {
                            batterySplitRetried = true
                            ioExecutor.execute {
                                sendCommandPaced(F_BATTERY, C_BATT_GET_BATTERY_LEVELS, byteArrayOf(0x01, 0x02))
                                if (!caseBatteryQueryRejected &&
                                    (activeProfile.supportsCaseBattery || synchronized(supportedBatteryIds) { 3 in supportedBatteryIds })
                                ) {
                                    sendCommandPaced(F_BATTERY, C_BATT_GET_BATTERY_LEVELS, byteArrayOf(0x03))
                                }
                            }
                        } else {
                            caseBatteryQueryRejected = true
                            updateBtDeviceState(activeBtMac) {
                                if (it.leftBattery == null && it.rightBattery == null) {
                                    it.copy(gaiaBatteryFallbackAllowed = true)
                                } else {
                                    it
                                }
                            }
                        }
                    } else if (command == C_BATT_GET_SUPPORTED) {
                        updateBtDeviceState(activeBtMac) {
                            if (it.leftBattery == null && it.rightBattery == null) {
                                it.copy(gaiaBatteryFallbackAllowed = true)
                            } else {
                                it
                            }
                        }
                    }
                }
            }
            return
        }

        when (feature) {
            F_BASIC -> {
                when (command) {
                    C_BASIC_GET_SUPPORTED_FEATURES, C_BASIC_GET_SUPPORTED_FEATURES_NEXT -> {
                        parseSupportedFeatures(payload, activeBtMac)
                    }
                    C_BASIC_GET_EARBUD_COLOR -> {
                        if (payload.isNotEmpty()) {
                            val code = payload[0].toInt() and 0xFF
                            logInfo("GAIA Earbud Color -> code=$code (0x${code.toString(16)})")
                            updateBtDeviceState(activeBtMac) { it.copy(earbudColorCode = code) }
                        }
                    }
                    C_BASIC_GET_SERIAL_NUMBER, C_BASIC_GET_EARBUD_SN_L, C_BASIC_GET_EARBUD_SN_R -> {
                        val sn = String(payload, Charsets.US_ASCII)
                            .filterNot { it.isISOControl() }
                            .trim()
                            .take(64)
                        if (sn.isNotEmpty()) {
                            logInfo("GAIA Serial (cmd=0x${command.toString(16)}) -> ${if (BuildConfig.DEBUG) sn else "[redacted]"}")
                            updateBtDeviceState(activeBtMac) { it.copy(earbudSerial = sn) }
                        }
                    }
                    C_BASIC_GET_APPLICATION_VERSION -> {
                        val fw = String(payload, Charsets.UTF_8)
                            .filterNot { it.isISOControl() }
                            .trim()
                            .removePrefix("v").removePrefix("V")
                            .take(64)
                        if (fw.isNotEmpty()) {
                            logInfo("GAIA Firmware Version -> $fw")
                            updateBtDeviceState(activeBtMac) { it.copy(firmwareVersion = fw) }
                            appContext?.let { ctx ->
                                val devName = MoondropStateStore.state.value.deviceName.ifBlank { activeProfile.displayModel }
                                com.reiux.moonpair.network.FirmwareUpdateChecker.checkAndNotifyAsync(
                                    context = ctx,
                                    deviceName = devName,
                                    currentVersion = fw,
                                    isUsbDevice = false,
                                )
                            }
                        } else {
                            logInfo("GAIA Firmware Version payload empty (${payload.size}B)")
                        }
                    }
                }
            }

            F_BATTERY -> {
                when (command) {
                    C_BATT_GET_SUPPORTED -> parseSupportedBatteriesPayload(payload, activeBtMac)
                    C_BATT_GET_BATTERY_LEVELS -> parseBatteryPayload(
                        payload = payload,
                        activeBtMac = activeBtMac,
                        isResponse = pduType == PDU_RESPONSE,
                    )
                }
            }

            F_AUDIO_CURATION -> {
                if (detectedAncPath == -1) {
                    detectedAncPath = F_AUDIO_CURATION
                    logInfo("Locked ANC path: AUDIO_CURATION (0x08)")
                }
                if (command == C_AC_GET_SWITCH_CONF) {
                    parseAncSwitchConfPayload(payload, activeBtMac)
                } else if (command == C_AC_GET_CURRENT_MODE || command == C_AC_SET_MODE || pduType == PDU_NOTIFICATION) {
                    parseAudioCurationMode(payload, activeBtMac)
                }
            }

            F_ANC_V2 -> {
                if (detectedAncPath == -1) {
                    detectedAncPath = F_ANC_V2
                    logInfo("Locked ANC path: ANC_V2 (0x20)")
                }
                // V3AncV2Plugin notifications use command 0x01 for mode changes (0x02 is switch conf)
                if (command == C_AC_GET_SWITCH_CONF || (pduType == PDU_NOTIFICATION && command == 0x02)) {
                    parseAncSwitchConfPayload(payload, activeBtMac)
                } else if (command == C_ANC2_GET_CURRENT_MODE || command == C_ANC2_SET_MODE ||
                    (pduType == PDU_NOTIFICATION && command == 0x01)
                ) {
                    parseAncV2Mode(payload, activeBtMac)
                }
            }

            F_ANC_V3 -> {
                if (detectedAncPath == -1 || detectedAncPath != F_ANC_V3) {
                    detectedAncPath = F_ANC_V3
                    logInfo("Locked ANC path: ANC_V3 (0x21)")
                }
                // Official V3AncV3Plugin (classes2.dex Lgl5):
                // Notifications: 0x01 = Mode, 0x02 = SwitchConf, 0x03 = AntiWind
                // Responses:     0x03 = Mode, 0x05 = AntiWind, 0x29 = SwitchConf
                when {
                    command == C_AC_GET_SWITCH_CONF || (pduType == PDU_NOTIFICATION && command == 0x02) -> {
                        parseAncSwitchConfPayload(payload, activeBtMac)
                    }
                    command == C_ANC3_GET_ANTI_WIND || (pduType == PDU_NOTIFICATION && command == 0x03) -> {
                        if (payload.isNotEmpty()) {
                            val wasWind = ancV3AntiWindEnabled
                            val windOn = (payload[0].toInt() and 0xFF) == 1
                            ancV3AntiWindEnabled = windOn
                            logInfo("ANC_V3 Anti-Wind -> enabled=$windOn")
                            if (windOn && activeProfile.supportsWind) {
                                if (MoondropStateStore.state.value.ancMode != AncMode.WIND) {
                                    updateBtDeviceState(activeBtMac) { it.copy(ancMode = AncMode.WIND) }
                                    syncSystemSurfaces()
                                }
                            } else if (wasWind && !windOn && MoondropStateStore.state.value.ancMode == AncMode.WIND) {
                                ioExecutor.execute {
                                    if (isLinkActive()) sendCommandPaced(F_ANC_V3, C_ANC3_GET_CURRENT_MODE)
                                }
                            }
                        }
                    }
                    command == C_ANC3_GET_CURRENT_MODE || command == C_ANC3_SET_MODE ||
                        (pduType == PDU_NOTIFICATION && command == 0x01) -> {
                        if (!ancV3AntiWindEnabled || command == C_ANC3_SET_MODE) {
                            parseAncV2Mode(payload, activeBtMac)
                        }
                    }
                }
            }

            F_EARBUD -> {
                when (command) {
                    C_EARBUD_GET_CURRENT_ACTION -> {
                        val parsed = LegacyTouchConfig.fromCurrentPayload(payload)
                        if (parsed != null) {
                            logInfo("EARBUD Legacy Touch current synced (${parsed.entries.size} slots, enabled=${parsed.enabled})")
                            updateBtDeviceState(activeBtMac) {
                                it.copy(
                                    touchSupported = true,
                                    touchProtocol = TouchProtocol.LEGACY_EARBUD_V1,
                                    legacyTouchConfig = parsed,
                                )
                            }
                        }
                    }
                    C_EARBUD_GET_DEFAULT_ACTION -> {
                        val parsed = LegacyTouchConfig.fromDefaultPayload(payload)
                        if (parsed != null) {
                            logInfo("EARBUD Legacy Touch default synced (${parsed.entries.size} slots)")
                            updateBtDeviceState(activeBtMac) {
                                it.copy(
                                    touchSupported = true,
                                    touchProtocol = TouchProtocol.LEGACY_EARBUD_V1,
                                    legacyTouchDefaultConfig = parsed,
                                )
                            }
                        }
                    }
                }
            }

            F_TOUCHV2, F_TOUCHV3 -> {
                if (payload.size >= 5) {
                    val parsed = TouchConfig.fromPayload(payload)
                    val proto = if (feature == F_TOUCHV3) TouchProtocol.MODERN_V3 else TouchProtocol.MODERN_V2
                    val extra = if (feature == F_TOUCHV3 && payload.size >= 7) {
                        byteArrayOf(payload[5], payload[6])
                    } else {
                        MoondropStateStore.state.value.touchExtraBytesV3
                    }
                    when (command) {
                        C_TOUCH_V2_V3_GET_CURRENT -> {
                            logInfo("Touch ${proto.name} current config synced")
                            updateBtDeviceState(activeBtMac) {
                                it.copy(
                                    touchSupported = true,
                                    touchProtocol = proto,
                                    touchConfig = parsed,
                                    touchExtraBytesV3 = extra,
                                )
                            }
                        }
                        C_TOUCH_V2_V3_GET_DEFAULT -> {
                            logInfo("Touch ${proto.name} default config synced")
                            updateBtDeviceState(activeBtMac) {
                                it.copy(
                                    touchSupported = true,
                                    touchProtocol = proto,
                                    touchDefaultConfig = parsed,
                                )
                            }
                        }
                    }
                }
            }

            F_TOUCHV4 -> {
                if (command == C_TOUCH_V4_GET_KNOCK && payload.isNotEmpty()) {
                    val on = (payload[0].toInt() and 0xFF) == 1
                    logInfo("Touch V4 KnockState -> $on")
                    updateBtDeviceState(activeBtMac) { it.copy(touchKnockVolumeEnabled = on) }
                } else if (payload.size >= 5) {
                    val parsed = TouchConfig.fromPayload(payload)
                    when (command) {
                        C_TOUCH_V4_GET_CURRENT -> {
                            logInfo("Touch V4 current config synced")
                            updateBtDeviceState(activeBtMac) {
                                it.copy(
                                    touchSupported = true,
                                    touchProtocol = TouchProtocol.MODERN_V4,
                                    touchConfig = parsed,
                                )
                            }
                        }
                        C_TOUCH_V4_GET_DEFAULT -> {
                            logInfo("Touch V4 default config synced")
                            updateBtDeviceState(activeBtMac) {
                                it.copy(
                                    touchSupported = true,
                                    touchProtocol = TouchProtocol.MODERN_V4,
                                    touchDefaultConfig = parsed,
                                )
                            }
                        }
                    }
                }
            }

            activeProfile.gainFeatureId -> {
                if (command == C_GAIN_GET || pduType == PDU_NOTIFICATION) {
                    parseGainPayload(payload, activeBtMac)
                }
            }

            activeProfile.ledFeatureId -> {
                if (command == C_LED_GET || pduType == PDU_NOTIFICATION) {
                    if (payload.isNotEmpty()) {
                        val on = (payload[0].toInt() and 0xFF) != 0
                        logInfo("LED state -> $on")
                        updateBtDeviceState(activeBtMac) { it.copy(ledEnabled = on, supportsLed = true) }
                    }
                }
            }

            F_VOICE -> {
                if (command == C_VOICE_GET || pduType == PDU_NOTIFICATION) {
                    parseVoiceConfPayload(payload, activeBtMac)
                }
            }

            F_CODEC_TYPE -> {
                if (payload.isNotEmpty()) {
                    val enabled = (payload[0].toInt() and 0xFF) == 1
                    when (command) {
                        C_CODEC_GET_LHDC -> {
                            val cached = cachedPhoneLhdcByMac[activeBtMac]
                            if (cached != null) {
                                logInfo("CODEC_TYPE LHDC -> enabled=$enabled, phoneSupports=$cached")
                                updateBtDeviceState(activeBtMac) {
                                    it.copy(lhdcSupported = cached, lhdcEnabled = enabled)
                                }
                            } else {
                                updateBtDeviceState(activeBtMac) {
                                    it.copy(lhdcEnabled = enabled)
                                }
                                val targetDev = connectedDevice?.takeIf { it.address == activeBtMac }
                                ioExecutor.execute {
                                    val phoneSupports = if (targetDev != null) checkPhoneSupportsLhdc(targetDev) else false
                                    logInfo("CODEC_TYPE LHDC -> enabled=$enabled, phoneSupports=$phoneSupports")
                                    updateBtDeviceState(activeBtMac) {
                                        it.copy(lhdcSupported = phoneSupports)
                                    }
                                }
                            }
                        }
                        C_CODEC_GET_LDAC -> {
                            updateBtDeviceState(activeBtMac) {
                                it.copy(ldacEnabled = enabled)
                            }
                            val targetDev = connectedDevice?.takeIf { it.address == activeBtMac }
                            ioExecutor.execute {
                                val phoneSupports = if (targetDev != null) checkPhoneSupportsLdac(targetDev) else true
                                logInfo("CODEC_TYPE LDAC -> enabled=$enabled, phoneSupports=$phoneSupports")
                                updateBtDeviceState(activeBtMac) {
                                    it.copy(ldacSupported = phoneSupports)
                                }
                            }
                        }
                        C_CODEC_GET_LC3 -> {
                            val phoneSupports = checkPhoneSupportsLc3()
                            logInfo("CODEC_TYPE LC3 -> enabled=$enabled, phoneSupports=$phoneSupports")
                            updateBtDeviceState(activeBtMac) {
                                it.copy(lc3Supported = phoneSupports, lc3Enabled = enabled)
                            }
                        }
                    }
                }
            }

            F_LIGHT_SENSOR -> {
                if ((command == C_SENSOR_GET || pduType == PDU_NOTIFICATION) && payload.isNotEmpty()) {
                    val on = (payload[0].toInt() and 0xFF) != 0
                    logInfo("LIGHT_SENSOR Wear Detection -> $on")
                    updateBtDeviceState(activeBtMac) {
                        it.copy(wearDetectionSupported = true, wearDetectionEnabled = on)
                    }
                }
            }

            F_DYBASS -> {
                if ((command == C_DYBASS_GET || pduType == PDU_NOTIFICATION) && payload.isNotEmpty()) {
                    val on = (payload[0].toInt() and 0xFF) != 0
                    logInfo("DYBASS -> $on")
                    updateBtDeviceState(activeBtMac) {
                        it.copy(dynamicBassSupported = true, dynamicBassEnabled = on)
                    }
                }
            }

            F_SPATIAL_AUDIO -> {
                if (payload.isNotEmpty()) {
                    val v = payload[0].toInt() and 0xFF
                    when (command) {
                        C_SPATIAL_GET_STATE -> {
                            logInfo("Spatial Audio -> enabled=${v != 0}")
                            updateBtDeviceState(activeBtMac) {
                                it.copy(supportsSpatial = true, spatialAudioEnabled = v != 0)
                            }
                        }
                        C_SPATIAL_GET_TRACKING -> {
                            logInfo("Head Tracking -> mode=$v")
                            updateBtDeviceState(activeBtMac) {
                                it.copy(supportsSpatial = true, headTrackingMode = v.coerceIn(0, 2))
                            }
                        }
                    }
                }
            }

            F_ONEBRINGTWO -> {
                if (payload.isNotEmpty()) {
                    val v = payload[0].toInt() and 0xFF
                    val now = System.currentTimeMillis()
                    when (command) {
                        C_DUAL_GET_STATE -> {
                            if (now - lastDualStateWriteMs < 1300L) {
                                logInfo("Ignored stale Dual Device RX during NVRAM commit (v=$v)")
                            } else {
                                val on = v != 0
                                logInfo("Dual Device -> enabled=$on")
                                updateBtDeviceState(activeBtMac) {
                                    it.copy(
                                        dualDeviceSupported = true,
                                        dualDeviceSynced = true,
                                        dualDeviceEnabled = on,
                                    )
                                }
                            }
                        }
                        C_DUAL_GET_TIMEOUT -> {
                            if (now - lastDualTimeoutWriteMs < 1300L) {
                                logInfo("Ignored stale Dual Timeout RX during NVRAM commit (code=$v)")
                            } else {
                                logInfo("Dual Device Timeout -> code=$v")
                                updateBtDeviceState(activeBtMac) {
                                    it.copy(
                                        dualDeviceSupported = true,
                                        dualDeviceSynced = true,
                                        dualDeviceTimeoutCode = v,
                                    )
                                }
                            }
                        }
                        C_DUAL_GET_CURRENT_DEVICE, C_DUAL_GET_NEXT_DEVICE -> {
                            // Official Lxc1 payload: [0]=deviceNum, [1..6]=6-byte MAC, [7..end]=UTF-8 host name
                            val slotIndex = if (command == C_DUAL_GET_CURRENT_DEVICE) 0 else 1
                            if (payload.size >= 7) {
                                val deviceNum = payload[0].toInt() and 0xFF
                                val macBytes = payload.copyOfRange(1, 7)
                                val allZero = macBytes.all { it == 0.toByte() }
                                val macStr = macBytes.joinToString(":") { b -> "%02X".format(b.toInt() and 0xFF) }
                                val hostName = if (payload.size > 7) {
                                    String(payload, 7, (payload.size - 7).coerceAtMost(256), Charsets.UTF_8)
                                        .filterNot { it.isISOControl() }
                                        .trim()
                                        .take(64)
                                } else {
                                    ""
                                }
                                logInfo(
                                    "Dual Device Slot $slotIndex -> num=$deviceNum mac=$macStr " +
                                        "name='${if (BuildConfig.DEBUG) hostName else "[redacted]"}'",
                                )
                                updateBtDeviceState(activeBtMac) { cur ->
                                    val filtered = cur.dualConnectedHosts.filterNot { it.slotIndex == slotIndex }
                                    val nextHosts = if (!allZero && (hostName.isNotEmpty() || deviceNum > 0)) {
                                        val entry = DualConnectedHost(
                                            slotIndex = slotIndex,
                                            macAddress = macStr,
                                            name = hostName.ifEmpty { macStr },
                                            deviceNum = deviceNum,
                                        )
                                        (filtered.filterNot { it.macAddress.equals(macStr, ignoreCase = true) } + entry)
                                            .sortedBy { it.slotIndex }
                                    } else {
                                        filtered
                                    }
                                    cur.copy(
                                        dualDeviceSupported = true,
                                        dualConnectedHosts = nextHosts,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            F_MUSIC_PROCESSING -> {
                handleEqResponse(command, payload, activeBtMac)
            }
        }
    }

    private fun parseSupportedFeatures(payload: ByteArray, activeBtMac: String) {
        if (payload.isEmpty()) return
        if (payload.size % 2 == 1) {
            val more = (payload[0].toInt() and 0xFF) != 0
            var i = 1
            while (i + 1 < payload.size && supportedFeatures.size < 128) {
                val fid = payload[i].toInt() and 0xFF
                if (fid in 0..127) supportedFeatures.add(fid)
                i += 2
            }
            if (more && payload.size >= 3 && featurePageCount.incrementAndGet() <= 8) {
                ioExecutor.execute { sendCommandPaced(F_BASIC, C_BASIC_GET_SUPPORTED_FEATURES_NEXT) }
            }
        } else if (payload.size % 4 == 0) {
            val maxWords = (payload.size / 4).coerceAtMost(4)
            for (wordIdx in 0 until maxWords) {
                val base = wordIdx * 4
                val word = ((payload[base].toInt() and 0xFF) shl 24) or
                    ((payload[base + 1].toInt() and 0xFF) shl 16) or
                    ((payload[base + 2].toInt() and 0xFF) shl 8) or
                    (payload[base + 3].toInt() and 0xFF)
                for (bit in 0 until 32) {
                    if ((word and (1 shl bit)) != 0) {
                        supportedFeatures.add(wordIdx * 32 + bit)
                    }
                }
            }
        }
        logInfo("Features: ${supportedFeatures.joinToString { "0x${it.toString(16)}" }}")
        updateBtDeviceState(activeBtMac) {
            it.copy(
                dualDeviceSupported = supportedFeatures.contains(F_ONEBRINGTWO),
                supportsSpatial = activeProfile.supportsSpatial || supportedFeatures.contains(F_SPATIAL_AUDIO),
                supportsLed = activeProfile.supportsLed || supportedFeatures.contains(activeProfile.ledFeatureId),
                supportsGain = activeProfile.supportsGain || supportedFeatures.contains(activeProfile.gainFeatureId),
                wearDetectionSupported = it.wearDetectionSupported || supportedFeatures.contains(F_LIGHT_SENSOR),
                dynamicBassSupported = it.dynamicBassSupported || supportedFeatures.contains(F_DYBASS),
            )
        }
        // Match official Moondrop Link (Ls74.f -> Lml5.b): register notifications for EVERY discovered
        // relevant feature and query newly discovered capabilities that weren't statically enabled.
        val discoveredSnapshot = supportedFeatures.toList()
        ioExecutor.execute {
            if (!isLinkActive()) return@execute
            val notifiable = setOf(
                F_EARBUD, F_MUSIC_PROCESSING, F_AUDIO_CURATION, F_BATTERY, F_VOICE,
                activeProfile.gainFeatureId, F_CODEC_TYPE, F_LIGHT_SENSOR, F_SPATIAL_AUDIO,
                activeProfile.ledFeatureId, F_ONEBRINGTWO, F_TOUCHV2, F_TOUCHV3, F_DYBASS,
                F_TOUCHV4, F_ANC_V2, F_ANC_V3,
            )
            for (feat in discoveredSnapshot) {
                if (feat in notifiable) {
                    registerNotificationIfNeeded(feat)
                }
            }
            if (F_ANC_V3 in discoveredSnapshot && detectedAncPath != F_ANC_V3) {
                sendCommandPaced(F_ANC_V3, C_ANC3_GET_CURRENT_MODE)
                sendCommandPaced(F_ANC_V3, C_ANC3_GET_ANTI_WIND)
                sendCommandPaced(F_ANC_V3, C_AC_GET_SWITCH_CONF)
            }
            if (F_SPATIAL_AUDIO in discoveredSnapshot && !activeProfile.supportsSpatial) {
                sendCommandPaced(F_SPATIAL_AUDIO, C_SPATIAL_GET_STATE)
                sendCommandPaced(F_SPATIAL_AUDIO, C_SPATIAL_GET_TRACKING)
            }
            if (F_LIGHT_SENSOR in discoveredSnapshot && !activeProfile.supportsWearDetection) {
                sendCommandPaced(F_LIGHT_SENSOR, C_SENSOR_GET)
            }
            if (F_DYBASS in discoveredSnapshot && !activeProfile.supportsDynamicBass) {
                sendCommandPaced(F_DYBASS, C_DYBASS_GET)
            }
            if (F_CODEC_TYPE in discoveredSnapshot && !activeProfile.supportsLhdc && !activeProfile.supportsLdac && !activeProfile.supportsLc3) {
                sendCommandPaced(F_CODEC_TYPE, C_CODEC_GET_LHDC)
                sendCommandPaced(F_CODEC_TYPE, C_CODEC_GET_LDAC)
                sendCommandPaced(F_CODEC_TYPE, C_CODEC_GET_LC3)
            }
            if ((F_TOUCHV4 in discoveredSnapshot || F_TOUCHV3 in discoveredSnapshot || F_TOUCHV2 in discoveredSnapshot) &&
                !activeProfile.supportsTouchSettings
            ) {
                queryTouchConfigInternal()
            }
        }
    }

    private fun parseSupportedBatteriesPayload(payload: ByteArray, activeBtMac: String) {
        if (payload.isEmpty()) return
        val ids = LinkedHashSet<Int>()
        for (b in payload) {
            val id = b.toInt() and 0xFF
            if (id in 0..3) {
                ids.add(id)
            }
        }
        if (ids.isEmpty()) return
        val changed = synchronized(supportedBatteryIds) {
            val diff = supportedBatteryIds != ids
            if (diff) {
                supportedBatteryIds.clear()
                supportedBatteryIds.addAll(ids)
            }
            diff
        }
        if (3 in ids) {
            caseBatteryQueryRejected = false
            updateBtDeviceState(activeBtMac) { it.copy(supportsCaseBattery = true) }
        }
        // Clear offline earbud side immediately if firmware drops ID 1 or 2 from supported batteries (single-earbud mode)
        if (!activeProfile.isSingleBattery) {
            if (1 !in ids && 2 in ids) {
                updateBtDeviceState(activeBtMac) { it.copy(leftBattery = null) }
            } else if (2 !in ids && 1 in ids) {
                updateBtDeviceState(activeBtMac) { it.copy(rightBattery = null) }
            }
        }
        if (changed) {
            logInfo("GAIA Supported Batteries -> $ids")
            // Immediately query battery levels when the set of online batteries changes (e.g. case lid opened!)
            val query = ByteArray(ids.size) { idx -> ids.elementAt(idx).toByte() }
            ioExecutor.execute {
                sendCommandPaced(F_BATTERY, C_BATT_GET_BATTERY_LEVELS, query)
            }
        }
    }

    private fun parseBatteryPayload(payload: ByteArray, activeBtMac: String, isResponse: Boolean = false) {
        var single: Int? = null
        var left: Int? = null
        var right: Int? = null
        var leftCharging: Boolean? = null
        var rightCharging: Boolean? = null
        var caseBat: Int? = null
        var hasLeftSlot = false
        var hasRightSlot = false
        var hasCaseSlot = false
        var caseRaw: Int? = null
        var i = 0
        while (i + 1 < payload.size) {
            val id = payload[i].toInt() and 0xFF
            val rawLevel = payload[i + 1].toInt() and 0xFF
            when (id) {
                1 -> hasLeftSlot = true
                2 -> hasRightSlot = true
                3 -> {
                    hasCaseSlot = true
                    caseRaw = rawLevel
                }
            }
            val reading = GaiaBatteryDecoder.decode(rawLevel)
            if (reading != null) {
                when (id) {
                    0 -> single = reading.percent
                    1 -> {
                        left = reading.percent
                        leftCharging = reading.isCharging
                    }
                    2 -> {
                        right = reading.percent
                        rightCharging = reading.isCharging
                    }
                    3 -> caseBat = reading.percent
                }
            }
            i += 2
        }
        // When we explicitly queried [0x01, 0x02] on a dual-earbud TWS model and firmware responds
        // with only one earbud slot (omitting the in-case earbud instead of sending 0x00/0xFF),
        // treat the omitted side as offline so it never stays frozen at a stale percentage.
        val clearMissingLeft = isResponse && !activeProfile.isSingleBattery && hasRightSlot && !hasLeftSlot
        val clearMissingRight = isResponse && !activeProfile.isSingleBattery && hasLeftSlot && !hasRightSlot
        if (single != null || left != null || right != null || caseBat != null || hasLeftSlot || hasRightSlot || hasCaseSlot) {
            if (caseBat != null) {
                batterySplitRetried = false
                caseBatteryQueryRejected = false
            }
            val prevState = MoondropStateStore.state.value
            val resolvedCase = caseBat ?: prevState.caseBattery
            if (hasCaseSlot && !prevState.supportsCaseBattery) {
                appContext?.let { ctx ->
                    DeviceArtworkCache.prefetchAsync(ctx, prevState.deviceName)
                }
            }
            logInfo(
                "GAIA Battery -> " + buildList {
                    single?.let { add("Single=$it%") }
                    if (left != null) add("L=$left%${if (leftCharging == true) "⚡" else ""}") else if (hasLeftSlot || clearMissingLeft) add("L=offline")
                    if (right != null) add("R=$right%${if (rightCharging == true) "⚡" else ""}") else if (hasRightSlot || clearMissingRight) add("R=offline")
                    when {
                        caseBat != null -> add("Case=$caseBat%")
                        hasCaseSlot && resolvedCase != null -> add("Case=$resolvedCase% (cached)")
                        hasCaseSlot -> add("Case=offline (0x${(caseRaw ?: 0xFF).toString(16).uppercase()})")
                    }
                }.joinToString(", "),
            )
            updateBtDeviceState(activeBtMac) {
                it.copy(
                    overallBattery = single ?: it.overallBattery,
                    // If slot 1 or 2 is explicitly reported as 0x00/0xFF or omitted in a full L+R response,
                    // clear that earbud's battery so single-earbud mode is detected accurately!
                    leftBattery = when {
                        hasLeftSlot -> left
                        clearMissingLeft -> null
                        else -> it.leftBattery
                    },
                    rightBattery = when {
                        hasRightSlot -> right
                        clearMissingRight -> null
                        else -> it.rightBattery
                    },
                    leftCharging = when {
                        hasLeftSlot -> leftCharging
                        clearMissingLeft -> null
                        else -> it.leftCharging
                    },
                    rightCharging = when {
                        hasRightSlot -> rightCharging
                        clearMissingRight -> null
                        else -> it.rightCharging
                    },
                    caseBattery = caseBat ?: it.caseBattery,
                    supportsCaseBattery = it.supportsCaseBattery || hasCaseSlot,
                )
            }
            syncSystemSurfaces()
        }
    }

    private fun parseAncSwitchConfPayload(payload: ByteArray, activeBtMac: String) {
        if (payload.size < 5) return
        // Verified 5-byte layout across 0x08 (AUDIO_CURATION), 0x20 (ANC_V2), and 0x21 (ANC_V3):
        // byte[0] = ENABLED/STATE (0=DISABLED, 1=ENABLED, 0xFF=DISABLED)
        // byte[1] = ANC_ON (0/1/0xFF)
        // byte[2] = ANC_OFF / NORMAL (0/1/0xFF)
        // byte[3] = TP / TRANSPARENCY (0/1/0xFF)
        // byte[4] = ORDER (0..5, 0xFF -> ON_OFF_TP)
        val masterEnabled = (payload[0].toInt() and 0xFF) == 1
        val ancOn = (payload[1].toInt() and 0xFF) == 1
        val ancOff = (payload[2].toInt() and 0xFF) == 1
        val tp = (payload[3].toInt() and 0xFF) == 1
        val orderRaw = payload[4].toInt() and 0xFF
        val order = if (orderRaw == 0xFF) AncSwitchOrder.ON_OFF_TP else AncSwitchOrder.fromWire(orderRaw)
        val enabled = buildSet {
            if (ancOn) add(AncMode.ANC)
            if (ancOff) add(AncMode.NORMAL)
            if (tp) add(AncMode.TRANSPARENCY)
        }.ifEmpty { setOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY) }
        logInfo("ANC Switch Conf RX -> bytes=${payload.take(5).joinToString(" ") { "%02X".format(it) }}, order=${order.name}, enabled=$enabled")
        if (System.currentTimeMillis() - lastAncSwitchWriteMs < 1100L) {
            logInfo("Ignored stale ANC Switch Conf RX during NVRAM commit")
            return
        }
        val preserveV1Order = resolveAncSwitchFeatureId() == F_AUDIO_CURATION &&
            ancSwitchOrderWrittenThisSession &&
            orderRaw == 0
        updateBtDeviceState(activeBtMac) {
            it.copy(
                ancSwitchConfSupported = true,
                ancSwitchOrder = if (preserveV1Order) it.ancSwitchOrder else order,
                ancSwitchEnabledModes = enabled,
                ancSwitchMasterEnabled = masterEnabled,
            )
        }
    }

    private fun parseAudioCurationMode(payload: ByteArray, activeBtMac: String) {
        if (payload.isEmpty()) return
        val dev = payload[0].toInt() and 0xFF
        val prefs = AppPreferences.settings.value
        val mapped = (if (prefs.customAncMapEnabled) CustomAncOverrideMapper.rxMode(dev, prefs.customAncMap) else null)
            ?: activeProfile.acGetMap?.get(dev)
            ?: activeProfile.acSetMap.entries.firstOrNull { it.value == dev }?.key
            ?: return
        val changed = MoondropStateStore.state.value.ancMode != mapped
        if (changed) {
            logInfo("AC_V1 mode synced -> ${mapped.label} (dev=$dev)")
            updateBtDeviceState(activeBtMac) { it.copy(ancMode = mapped) }
            syncSystemSurfaces()
            // Immediately refresh Left/Right/Case battery when earbud-side ANC changes
            ioExecutor.execute { queryThreeWayBatteryInternal() }
        }
    }

    private fun parseAncV2Mode(payload: ByteArray, activeBtMac: String) {
        if (payload.isEmpty()) return
        val dev = payload[0].toInt() and 0xFF
        val prefs = AppPreferences.settings.value
        val mapped = (if (prefs.customAncMapEnabled) CustomAncOverrideMapper.rxMode(dev, prefs.customAncMap) else null)
            ?: activeProfile.ancV2GetMap?.get(dev)
            ?: when (dev) {
                0 -> AncMode.NORMAL
                1 -> AncMode.ANC
                2 -> AncMode.TRANSPARENCY
                3 -> AncMode.WIND
                4 -> AncMode.ADAPTIVE
                else -> null
            } ?: return
        val changed = MoondropStateStore.state.value.ancMode != mapped
        if (changed) {
            logInfo("ANC_V2 mode synced -> ${mapped.label} (dev=$dev)")
            updateBtDeviceState(activeBtMac) { it.copy(ancMode = mapped) }
            syncSystemSurfaces()
            // Immediately refresh Left/Right/Case battery when earbud-side ANC changes
            ioExecutor.execute { queryThreeWayBatteryInternal() }
        }
    }

    private fun parseGainPayload(payload: ByteArray, activeBtMac: String) {
        if (payload.isEmpty()) return
        val dev = payload[0].toInt() and 0xFF
        val level = effectiveGainSetMap().entries.firstOrNull { it.value == dev }?.key ?: return
        logInfo("DAC Gain -> ${level.label} (dev=$dev)")
        updateBtDeviceState(activeBtMac) { it.copy(gainLevel = level, supportsGain = true) }
    }

    private fun parseVoiceConfPayload(payload: ByteArray, activeBtMac: String) {
        if (payload.size >= 3) {
            val enabled = (payload[0].toInt() and 0xFF) == 1
            val volume = (payload[1].toInt() and 0xFF).coerceIn(0, 100)
            val index = payload[2].toInt() and 0xFF
            logInfo("Prompt Sound V2 -> enabled=$enabled, volume=$volume, index=$index")
            updateBtDeviceState(activeBtMac) {
                it.copy(
                    promptSoundSupported = true,
                    promptSoundSynced = true,
                    promptSoundEnabled = enabled,
                    promptSoundVolume = volume,
                    promptSoundVoiceIndex = index,
                )
            }
        } else if (payload.isNotEmpty()) {
            val index = if (payload.size >= 2) payload[1].toInt() and 0xFF else payload[0].toInt() and 0xFF
            logInfo("Prompt Sound V1 (legacy index only) -> index=$index")
            updateBtDeviceState(activeBtMac) {
                it.copy(
                    promptSoundSupported = false,
                    promptSoundVoiceIndex = index,
                )
            }
        }
    }

    private fun handleEqResponse(command: Int, payload: ByteArray, activeBtMac: String) {
        when (command) {
            C_EQ_GET_PRESETS -> {
                if (payload.size >= 3) {
                    val count = payload[0].toInt() and 0xFF
                    val end = minOf(1 + count, payload.size)
                    val ids = (1 until end).map { payload[it].toInt() and 0xFF }.filter { it in 0..31 }
                    if (ids.isNotEmpty()) {
                        updateBtDeviceState(activeBtMac) { it.copy(eqPresetIds = ids) }
                        logInfo("EQ presets: $ids")
                    }
                }
            }

            C_EQ_GET_CURRENT_PRESET -> {
                if (payload.isNotEmpty()) {
                    val preset = payload[0].toInt() and 0xFF
                    updateBtDeviceState(activeBtMac) {
                        it.copy(
                            currentEqPreset = preset,
                            eqStatusMessage = "Synced with device",
                        )
                    }
                    logInfo("EQ current preset: $preset")
                }
            }

            C_EQ_GET_USER_CURVE -> {
                val chunk = PeEqCodec.decodeChunk(payload)
                if (chunk != null) {
                    lastRawEqSize = payload.size
                    lastEqHasPreamp = chunk.hasPreamp
                    val editable = PeEqCodec.roundTrips(payload)

                    val mergedProfile = synchronized(eqBandBufferLock) {
                        if (chunk.startBand == 0) {
                            eqReceivedBands.clear()
                        }
                        if (chunk.hasPreamp || chunk.startBand == 0) {
                            eqReceivedPreampDb = chunk.preampDb
                        }
                        chunk.bands.forEachIndexed { idx, band ->
                            val bandIdx = chunk.startBand + idx
                            if (bandIdx in 0 until PeEqCodec.MAX_BANDS) {
                                eqReceivedBands[bandIdx] = band
                            }
                        }
                        val sorted = eqReceivedBands.entries
                            .sortedBy { it.key }
                            .take(PeEqCodec.MAX_BANDS)
                            .map { it.value }
                        PeEqCodec.Profile(preampDb = eqReceivedPreampDb, bands = sorted)
                    }

                    val waitingForMoreChunks = chunk.startBand == 0 &&
                        chunk.endBand == 6 &&
                        activeProfile.defaultBandCount > 7 &&
                        mergedProfile.bands.size < activeProfile.defaultBandCount
                    if (!waitingForMoreChunks) {
                        lastEqBandCount = mergedProfile.bands.size.coerceAtMost(PeEqCodec.MAX_BANDS)
                    }
                    // Official 10-band Bluetrum firmwares may return bands 0..6 first (7-band chunk);
                    // request the remaining bands [7..N-1] once if needed.
                    if (waitingForMoreChunks && !eqFollowUpRequested) {
                        eqFollowUpRequested = true
                        val nextStart = (chunk.endBand + 1).toByte()
                        val nextEnd = (activeProfile.defaultBandCount - 1).toByte()
                        ioExecutor.execute {
                            if (isLinkActive()) {
                                sendCommandPaced(F_MUSIC_PROCESSING, C_EQ_GET_USER_CURVE, byteArrayOf(nextStart, nextEnd))
                            }
                        }
                    }

                    val curState = MoondropStateStore.state.value
                    if (!waitingForMoreChunks &&
                        activeBtMac.isNotBlank() &&
                        curState.macAddress == activeBtMac &&
                        !curState.isSimulatedDevice
                    ) {
                        appContext?.let { ctx ->
                            AppPreferences.saveDeviceEqProfile(ctx, activeBtMac, mergedProfile)
                        }
                    }
                    updateBtDeviceState(activeBtMac) {
                        it.copy(
                            eqProfile = mergedProfile,
                            eqHardwareEditable = editable,
                            btEqHasPreamp = chunk.hasPreamp,
                            eqStatusMessage = if (editable) {
                                "${mergedProfile.bands.size}-band PEQ synced"
                            } else {
                                "Read-only (${mergedProfile.bands.size} bands)"
                            },
                        )
                    }
                    logInfo(
                        "EQ curve chunk [${chunk.startBand}..${chunk.endBand}] decoded " +
                            "(total=${mergedProfile.bands.size} bands, hasPreamp=${chunk.hasPreamp}, editable=$editable)",
                    )
                }
            }
        }
    }

    fun disconnect() {
        pendingConnectRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingConnectRunnable = null
        cancelPendingRoleSwitchRecover()
        cancelPendingProbeRunnables()
        clearPendingBleReconnect()
        synchronized(linkLock) {
            connectingInFlight.set(false)
            connectingAddress = null
        }
        ioExecutor.execute {
            closeLinksInternal()
            syncSystemSurfaces()
        }
    }

    /**
     * Actively disconnects the current Bluetooth earbuds:
     * 1. Sends F_ONEBRINGTWO (0x14) DISCONNECT_DEVICE (0x07) with this phone's MAC (from slot 0)
     *    so the earbuds themselves drop the Bluetooth link cleanly without needing root.
     * 2. Closes GAIA SPP/BLE links and attempts Android A2DP/Headset profile disconnect as backup.
     */
    @SuppressLint("MissingPermission")
    fun disconnectBluetoothDevice(context: Context, onDone: (String) -> Unit = {}) {
        appContext = context.applicationContext
        val cur = MoondropStateStore.state.value
        val deviceLabel = cur.deviceName.ifBlank { "Moondrop" }

        if (cur.isSimulatedDevice) {
            MoondropStateStore.update {
                it.copy(
                    isConnected = false,
                    isConnecting = false,
                    leftBattery = null,
                    rightBattery = null,
                    caseBattery = null,
                    overallBattery = null,
                )
            }
            syncSystemSurfaces()
            mainHandler.post { onDone(deviceLabel) }
            return
        }

        val target = connectedDevice ?: safeBondedDevices(context).firstOrNull {
            it.address.equals(cur.macAddress, ignoreCase = true)
        }
        val selfHostMac = cur.dualConnectedHosts.firstOrNull { it.slotIndex == 0 }?.macAddress
            ?: cur.dualConnectedHosts.firstOrNull()?.macAddress

        pendingConnectRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingConnectRunnable = null
        cancelPendingRoleSwitchRecover()
        cancelPendingProbeRunnables()
        clearPendingBleReconnect()
        synchronized(linkLock) {
            connectingInFlight.set(false)
            connectingAddress = null
        }

        ioExecutor.execute {
            // Mark intentionalClose BEFORE sending DISCONNECT_SELF so an immediate RFCOMM EOF
            // during the 200ms settle window never triggers scheduleRoleSwitchAutoRecover().
            intentionalClose = true
            // 1. Earbud-side Bluetooth disconnect via GAIA F_ONEBRINGTWO cmd 0x07 (no root required!)
            if (isLinkActive() && !selfHostMac.isNullOrBlank()) {
                val hex = selfHostMac.replace(":", "").trim()
                if (hex.length == 12) {
                    try {
                        val macBytes = ByteArray(6) { idx ->
                            hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
                        }
                        logInfo("TX DISCONNECT_SELF ($selfHostMac)")
                        sendCommand(F_ONEBRINGTWO, C_DUAL_DISCONNECT_DEVICE, macBytes)
                        Thread.sleep(200)
                    } catch (_: Throwable) {
                    }
                }
            }

            // 2. Close GAIA SPP/BLE sockets
            closeLinksInternal()

            // 3. Best-effort Android Bluetooth profile disconnect (A2DP + HFP) for non-dual-device models
            if (target != null) {
                requestOsProfileDisconnect(context.applicationContext, target)
            }

            MoondropStateStore.update {
                it.copy(
                    isConnected = false,
                    isConnecting = false,
                    leftBattery = null,
                    rightBattery = null,
                    caseBattery = null,
                    overallBattery = null,
                    gaiaBatteryFallbackAllowed = false,
                    protocolType = ProtocolType.UNKNOWN,
                    dualConnectedHosts = emptyList(),
                )
            }
            syncSystemSurfaces()
            mainHandler.post { onDone(deviceLabel) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestOsProfileDisconnect(context: Context, device: BluetoothDevice) {
        if (!hasBtConnectPerm(context)) return
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return
        val profiles = buildList {
            add(BluetoothProfile.A2DP)
            add(BluetoothProfile.HEADSET)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(BluetoothProfile.LE_AUDIO)
            }
        }
        for (profileId in profiles) {
            try {
                adapter.getProfileProxy(
                    context,
                    object : BluetoothProfile.ServiceListener {
                        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                            try {
                                val m = proxy.javaClass.getMethod("disconnect", BluetoothDevice::class.java)
                                m.invoke(proxy, device)
                                logInfo("Requested OS profile $profile disconnect for ${if (BuildConfig.DEBUG) (safeDeviceName(device, context) ?: device.address) else "BT device"}")
                            } catch (_: Throwable) {
                            } finally {
                                try {
                                    adapter.closeProfileProxy(profile, proxy)
                                } catch (_: Throwable) {
                                }
                            }
                        }

                        override fun onServiceDisconnected(profile: Int) {}
                    },
                    profileId,
                )
            } catch (_: Throwable) {
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun closeLinksInternal() {
        cancelPendingProbeRunnables()
        stopStatusPoll()
        clearPendingBleReconnect()
        rfcommRunning.set(false)
        val oldGatt = synchronized(linkLock) {
            intentionalClose = true
            detachActiveGattLocked()
        }
        clearBleWriteQueue()
        ancV3AntiWindEnabled = false
        val oldSocket = socket
        socket = null
        try {
            oldSocket?.close()
        } catch (_: IOException) {
        }
        try {
            oldGatt?.disconnect()
        } catch (_: Throwable) {
        }
        try {
            oldGatt?.close()
        } catch (_: Throwable) {
        }
        MoondropStateStore.update { it.copy(isConnecting = false) }
    }

    fun syncExternalSurfaceRefresh() {
        syncSystemSurfaces()
    }

    private fun syncSystemSurfaces() {
        val ctx = appContext ?: return
        mainHandler.post {
            BluetoothMonitorService.refreshNotification(ctx)
            AncTileService.requestRefresh(ctx)
        }
    }

    private val cachedPhoneLhdcByMac = ConcurrentHashMap<String, Boolean>()

    @SuppressLint("MissingPermission")
    private fun checkPhoneSupportsLhdc(device: BluetoothDevice): Boolean {
        val mac = device.address
        if (!mac.isNullOrBlank()) {
            cachedPhoneLhdcByMac[mac]?.let { return it }
        }
        val ctx = appContext ?: return false
        val adapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter ?: return false
        var supported = false
        var resolved = false
        val latch = java.util.concurrent.CountDownLatch(1)
        try {
            val requested = adapter.getProfileProxy(
                ctx,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                        try {
                            val getCodecStatus = proxy.javaClass.getMethod("getCodecStatus", BluetoothDevice::class.java)
                            val status = getCodecStatus.invoke(proxy, device)
                            if (status != null) {
                                val getSelectable = status.javaClass.getMethod("getCodecsSelectableCapabilities")
                                val caps = getSelectable.invoke(status) as? List<*>
                                if (caps != null) {
                                    for (cap in caps) {
                                        if (cap == null) continue
                                        val name = try {
                                            cap.javaClass.getMethod("getCodecName").invoke(cap) as? String
                                        } catch (_: Throwable) {
                                            null
                                        }
                                        val type = try {
                                            cap.javaClass.getMethod("getCodecType").invoke(cap) as? Int
                                        } catch (_: Throwable) {
                                            null
                                        }
                                        // Android AOSP / OEM LHDC codec names or type IDs (LHDCv2/v3/v4/v5/LLAC)
                                        if ((name != null && name.contains("LHDC", ignoreCase = true)) ||
                                            (type != null && type in 7..11)
                                        ) {
                                            supported = true
                                            break
                                        }
                                    }
                                }
                            }
                            resolved = true
                        } catch (_: Throwable) {
                        } finally {
                            try {
                                adapter.closeProfileProxy(profile, proxy)
                            } catch (_: Throwable) {
                            }
                            latch.countDown()
                        }
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        latch.countDown()
                    }
                },
                BluetoothProfile.A2DP,
            )
            if (requested) {
                latch.await(600, java.util.concurrent.TimeUnit.MILLISECONDS)
            }
        } catch (_: Throwable) {
        }
        if (resolved && !mac.isNullOrBlank()) {
            cachedPhoneLhdcByMac[mac] = supported
        }
        return supported
    }

    @SuppressLint("MissingPermission")
    private fun checkPhoneSupportsLdac(device: BluetoothDevice): Boolean {
        val ctx = appContext ?: return true
        val adapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter ?: return true
        var foundSelectable = false
        var hasLdac = false
        val latch = java.util.concurrent.CountDownLatch(1)
        try {
            val requested = adapter.getProfileProxy(
                ctx,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                        try {
                            val getCodecStatus = proxy.javaClass.getMethod("getCodecStatus", BluetoothDevice::class.java)
                            val status = getCodecStatus.invoke(proxy, device)
                            val caps = status?.javaClass?.getMethod("getCodecsSelectableCapabilities")?.invoke(status) as? List<*>
                            if (!caps.isNullOrEmpty()) {
                                foundSelectable = true
                                for (cap in caps) {
                                    if (cap == null) continue
                                    val name = try {
                                        cap.javaClass.getMethod("getCodecName").invoke(cap) as? String
                                    } catch (_: Throwable) {
                                        null
                                    }
                                    val type = try {
                                        cap.javaClass.getMethod("getCodecType").invoke(cap) as? Int
                                    } catch (_: Throwable) {
                                        null
                                    }
                                    if ((name != null && name.contains("LDAC", ignoreCase = true)) || type == 4) {
                                        hasLdac = true
                                        break
                                    }
                                }
                            }
                        } catch (_: Throwable) {
                        } finally {
                            try {
                                adapter.closeProfileProxy(profile, proxy)
                            } catch (_: Throwable) {
                            }
                            latch.countDown()
                        }
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        latch.countDown()
                    }
                },
                BluetoothProfile.A2DP,
            )
            if (requested) {
                latch.await(600, java.util.concurrent.TimeUnit.MILLISECONDS)
            }
        } catch (_: Throwable) {
        }
        return if (foundSelectable) hasLdac else true
    }

    @SuppressLint("MissingPermission")
    private fun checkPhoneSupportsLc3(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val ctx = appContext ?: return false
        val adapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter ?: return false
        return try {
            adapter.isLeAudioSupported == android.bluetooth.BluetoothStatusCodes.FEATURE_SUPPORTED
        } catch (_: Throwable) {
            false
        }
    }

    private fun ByteArray.toHex(): String = joinToString(" ") { "%02X".format(it) }

    private fun logInfo(msg: String) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, msg)
        }
        MoondropStateStore.log(msg)
    }
}
