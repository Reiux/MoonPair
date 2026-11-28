package com.reiux.moonpair.usb

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.bluetooth.ComtureLedMode
import com.reiux.moonpair.bluetooth.DacFilterMode
import com.reiux.moonpair.bluetooth.DeviceProfiles
import com.reiux.moonpair.bluetooth.KnownMoondropDevice
import com.reiux.moonpair.bluetooth.MoondropDeviceState
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.UsbAudioProduct
import com.reiux.moonpair.bluetooth.UsbProtocolFamily
import com.reiux.moonpair.network.DeviceArtworkCache
import com.reiux.moonpair.prefs.AppPreferences
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Unified USB-C DAC / DSP host client supporting:
 *   - MOONDROP Echo-A (WalkPlay Scheme 11, VID 0x3302 / PID 0x12C5 — derived from com.ttgk.musicbox)
 *   - Comture USB DACs (DAWN PRO, DAWN 4.4/3.5, Moonriver2 Ti)
 *   - SPV & JieliUSB DACs/DSP (DAWN PRO 2, MOONRIVER 3, Blue Rose, FreeDSP Pro/Mini, Rays, Marigold, Position, E.S. combo, DHA15, Echo-BP, GM01 Pro, Gaming Maestro)
 *   - Jiu / CDSP 5-band USB DSP (CHU2 DSP, CDSP, JIU, Old Fashioned)
 *   - Synopsys / Conexant Freeman3 9-band USB DSP (ECHO-B, FreeDSP, MAY, DUSK-SP, Starlight, Click)
 */
object UsbEchoAClient {

    private const val TAG = "UsbDacClient"
    private const val ACTION_USB_PERMISSION = "${com.reiux.moonpair.BuildConfig.APPLICATION_ID}.USB_PERMISSION"

    // WalkPlay Scheme 11 (Echo-A) constants
    private const val FRAME_HEADER: Byte = 0x4B
    private const val DIR_WRITE: Byte = 0x01
    private const val DIR_READ: Byte = 0x80.toByte()
    private const val PACKET_SIZE = 64

    private const val CMD_SAVE_EQ_FLASH: Byte = 0x01
    private const val CMD_ADC_OFFSET: Byte = 0x02
    private const val CMD_DAC_OFFSET: Byte = 0x03
    private const val CMD_SAVE_ADC_DAC_OFFSET: Byte = 0x04
    private const val CMD_RESET_EQ_DEFAULT: Byte = 0x05
    private const val CMD_EQ_DATA: Byte = 0x09
    private const val CMD_UPDATE_EQ_REG: Byte = 0x0A
    private const val CMD_FW_VERSION: Byte = 0x0C
    private const val CMD_FILTER_MODE: Byte = 0x11
    private const val CMD_SOUND_TRACK: Byte = 0x16
    private const val CMD_OUTPUT_MODE: Byte = 0x19
    private const val CMD_ENC_MODE: Byte = 0x1B
    private const val CMD_DAC_WORK_MODE: Byte = 0x1D
    private const val CMD_MONITOR_STATUS: Byte = 0x60

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var activeDevice: UsbDevice? = null

    @Volatile
    private var activeProduct: UsbAudioProduct? = null

    @Volatile
    private var usbConnection: UsbDeviceConnection? = null

    @Volatile
    private var usbInterface: UsbInterface? = null

    @Volatile
    private var inEndpoint: UsbEndpoint? = null

    @Volatile
    private var outEndpoint: UsbEndpoint? = null

    @Volatile
    private var spvSession: SpvUsbProtocol.Session? = null

    @Volatile
    private var synopsysHidInterfaceIndex: Int = 3

    private val sessionLock = Any()

    private val permissionReceiverRegistered = AtomicBoolean(false)

    @Volatile
    private var pendingOpenDeviceId: Int = -1

    private val pendingCallbacks = ConcurrentHashMap<Int, (Boolean, String) -> Unit>()

    private val connected = AtomicBoolean(false)

    fun ensureAppContext(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    fun usbAddressFor(device: UsbDevice): String =
        "USB:%04X:%04X:%d".format(device.vendorId, device.productId, device.deviceId)

    fun isUsbAddress(address: String?): Boolean =
        address?.startsWith("USB:") == true

    fun isSupportedUsbDevice(device: UsbDevice?): Boolean =
        DeviceProfiles.resolveUsbProduct(device) != null

    fun findAttachedSupportedDevices(context: Context): List<Pair<UsbDevice, UsbAudioProduct>> {
        val usbManager = context.getSystemService(UsbManager::class.java) ?: return emptyList()
        return usbManager.deviceList.values
            .mapNotNull { dev ->
                DeviceProfiles.resolveUsbProduct(dev)?.let { prod -> dev to prod }
            }
            .sortedBy { it.second.displayModel }
    }

    fun getKnownUsbDevices(context: Context): List<KnownMoondropDevice> =
        findAttachedSupportedDevices(context).map { (dev, prod) ->
            KnownMoondropDevice(
                name = prod.displayModel,
                macAddress = usbAddressFor(dev),
                isOsConnected = true,
                isSimulated = false,
                isUsb = true,
            )
        }

    fun hasPermission(context: Context, device: UsbDevice): Boolean {
        val usbManager = context.getSystemService(UsbManager::class.java) ?: return false
        return usbManager.hasPermission(device)
    }

    fun isLinkActive(): Boolean = connected.get() && usbConnection != null

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != ACTION_USB_PERMISSION) return
            val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
            }
            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
            val cb = device?.let { pendingCallbacks.remove(it.deviceId) }
            val product = DeviceProfiles.resolveUsbProduct(device)
            if (granted && device != null && product != null) {
                logInfo("USB permission granted for ${product.displayModel}")
                if (lastAutoPromptedDeviceId == device.deviceId) {
                    lastAutoPromptedDeviceId = -1
                }
                connect(context, device, requestPermissionIfNeeded = false, onResult = cb)
            } else {
                val label = product?.displayModel
                    ?: (if (BuildConfig.DEBUG) device?.productName else null)
                    ?: "USB DAC"
                logInfo("USB permission denied for $label")
                if (device != null) {
                    lastAutoPromptedDeviceId = device.deviceId
                    MoondropStateStore.updateForDevice(usbAddressFor(device)) { it.copy(isConnecting = false) }
                } else {
                    MoondropStateStore.update { it.copy(isConnecting = false) }
                }
                cb?.invoke(false, "USB permission denied for $label")
            }
        }
    }

    private fun ensurePermissionReceiver(context: Context) {
        if (!permissionReceiverRegistered.compareAndSet(false, true)) return
        val app = context.applicationContext
        val filter = IntentFilter(ACTION_USB_PERMISSION)
        try {
            ContextCompat.registerReceiver(app, permissionReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        } catch (t: Throwable) {
            permissionReceiverRegistered.set(false)
            throw t
        }
    }

    fun requestPermission(
        context: Context,
        device: UsbDevice,
        onResult: ((Boolean, String) -> Unit)? = null,
    ) {
        appContext = context.applicationContext
        val lctx = com.reiux.moonpair.prefs.LocaleHelper.wrapContext(context)
        val usbManager = context.getSystemService(UsbManager::class.java)
        if (usbManager == null) {
            onResult?.invoke(false, lctx.getString(com.reiux.moonpair.R.string.fb_usb_host_unavailable))
            return
        }
        ensurePermissionReceiver(context)
        if (onResult != null) {
            pendingCallbacks[device.deviceId] = onResult
        }
        val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
        val intent = Intent(ACTION_USB_PERMISSION).setPackage(context.packageName)
        val pi = PendingIntent.getBroadcast(context, device.deviceId, intent, flags)
        val label = DeviceProfiles.resolveUsbProduct(device)?.displayModel
            ?: (if (BuildConfig.DEBUG) device.productName else null)
            ?: "USB DAC"
        logInfo("Requesting USB permission for $label")
        usbManager.requestPermission(device, pi)
    }

    fun connect(
        context: Context,
        device: UsbDevice,
        requestPermissionIfNeeded: Boolean = true,
        onResult: ((Boolean, String) -> Unit)? = null,
    ) {
        appContext = context.applicationContext
        val lctx = com.reiux.moonpair.prefs.LocaleHelper.wrapContext(context)
        val product = DeviceProfiles.resolveUsbProduct(device) ?: run {
            onResult?.invoke(false, lctx.getString(com.reiux.moonpair.R.string.fb_usb_unsupported))
            return
        }
        val usbManager = context.getSystemService(UsbManager::class.java) ?: run {
            onResult?.invoke(false, lctx.getString(com.reiux.moonpair.R.string.fb_usb_host_unavailable))
            return
        }

        if (synchronized(sessionLock) { pendingOpenDeviceId == device.deviceId }) {
            onResult?.invoke(false, "Already connecting to ${product.displayModel}")
            return
        }

        if (product.protocolFamily != UsbProtocolFamily.WALKPLAY_ECHO_A) {
            DeviceArtworkCache.prefetchAsync(context, product.displayModel)
        }

        val addr = usbAddressFor(device)
        if (!usbManager.hasPermission(device) &&
            synchronized(sessionLock) { activeDevice != null && activeDevice?.deviceId != device.deviceId }
        ) {
            disconnect()
        }
        if (MoondropStateStore.state.value.macAddress != addr) {
            MoondropStateStore.saveSnapshotForActive()
            MoondropProtocolClient.disconnect()
        }
        MoondropStateStore.restoreOrInitForDevice(
            name = product.displayModel,
            macAddress = addr,
            isConnected = false,
            isSimulated = false,
            isUsb = true,
            usbCapabilities = product.capabilities,
        )

        if (!usbManager.hasPermission(device)) {
            if (requestPermissionIfNeeded) {
                MoondropStateStore.updateForDevice(addr) { it.copy(isConnecting = true) }
                requestPermission(context, device, onResult)
            } else {
                MoondropStateStore.updateForDevice(addr) { it.copy(isConnecting = false, isConnected = false) }
                onResult?.invoke(false, lctx.getString(com.reiux.moonpair.R.string.fb_usb_tap_reconnect_perm, product.displayModel))
            }
            return
        }

        val alreadyConnected = synchronized(sessionLock) {
            isLinkActive() && activeDevice?.deviceId == device.deviceId
        }
        if (alreadyConnected) {
            MoondropStateStore.updateForDevice(addr) {
                it.copy(
                    isConnecting = false,
                    isConnected = true,
                    isUsbDevice = true,
                    usbCapabilities = product.capabilities,
                    protocolType = product.protocolFamily.protocolType,
                )
            }
            ioExecutor.execute { queryAllStatusInternal(context, addr, product, device.deviceId) }
            onResult?.invoke(true, lctx.getString(com.reiux.moonpair.R.string.fb_usb_connected, product.displayModel))
            return
        }

        val claimedPending = synchronized(sessionLock) {
            if (pendingOpenDeviceId == device.deviceId) {
                false
            } else {
                pendingOpenDeviceId = device.deviceId
                true
            }
        }
        if (!claimedPending) {
            onResult?.invoke(false, "Already connecting to ${product.displayModel}")
            return
        }

        MoondropStateStore.updateForDevice(addr) { it.copy(isConnecting = true) }
        ioExecutor.execute {
            closeInternal()
            val stillPendingBeforeOpen = synchronized(sessionLock) {
                pendingOpenDeviceId == device.deviceId
            }
            if (!stillPendingBeforeOpen) {
                MoondropStateStore.updateForDevice(addr) {
                    it.copy(isConnecting = false, isConnected = false, isUsbDevice = true)
                }
                mainHandler.post {
                    onResult?.invoke(false, "USB device detached")
                }
                return@execute
            }

            val opened = openUsbForProduct(usbManager, device, product)
            if (!opened) {
                synchronized(sessionLock) {
                    if (pendingOpenDeviceId == device.deviceId) {
                        pendingOpenDeviceId = -1
                    }
                }
                MoondropStateStore.updateForDevice(addr) {
                    it.copy(isConnecting = false, isConnected = false, isUsbDevice = true)
                }
                mainHandler.post {
                    onResult?.invoke(false, lctx.getString(com.reiux.moonpair.R.string.fb_usb_open_failed, product.displayModel))
                }
                return@execute
            }

            // Re-check pendingOpenDeviceId right after openUsbForProduct() returns; if handleDetached()
            // or disconnect() cleared it while open was in flight, immediately close the newly opened
            // handle and do NOT mark connected. Assign activeDevice BEFORE clearing pendingOpenDeviceId.
            val committed = synchronized(sessionLock) {
                if (pendingOpenDeviceId != device.deviceId) {
                    false
                } else {
                    activeDevice = device
                    activeProduct = product
                    connected.set(true)
                    pendingOpenDeviceId = -1
                    true
                }
            }
            if (!committed) {
                closeInternal()
                MoondropStateStore.updateForDevice(addr) {
                    it.copy(isConnecting = false, isConnected = false, isUsbDevice = true)
                }
                mainHandler.post {
                    onResult?.invoke(false, "USB device detached")
                }
                return@execute
            }

            val caps = product.capabilities
            val bandCount = caps.bandCount.coerceAtLeast(5)
            val savedEq = if (caps.supportsHardwareEq) {
                AppPreferences.getUsbEqProfile(context, addr)
                    ?: PeEqCodec.defaultPreviewProfile(bandCount)
            } else {
                PeEqCodec.defaultPreviewProfile(5)
            }

            MoondropStateStore.updateForDevice(addr) {
                it.copy(
                    deviceName = product.displayModel,
                    activeProfileName = product.keyword,
                    deviceImageRes = product.fallbackImageRes,
                    macAddress = addr,
                    isSimulatedDevice = false,
                    isUsbDevice = true,
                    isSingleBattery = false,
                    isSpeaker = false,
                    leftBattery = null,
                    rightBattery = null,
                    caseBattery = null,
                    overallBattery = null,
                    supportedAncModes = emptyList(),
                    supportsWind = false,
                    supportsGain = false,
                    supportsLed = false,
                    supportsSpatial = false,
                    dualDeviceSupported = false,
                    promptSoundSupported = false,
                    usbCapabilities = caps,
                    maxBandCount = bandCount,
                    isConnecting = false,
                    isConnected = true,
                    protocolType = product.protocolFamily.protocolType,
                    eqPresetIds = if (caps.supportsHardwareEqPresets) listOf(0, 1, 2, 3) else emptyList(),
                    eqProfile = savedEq,
                    eqHardwareEditable = caps.supportsHardwareEq,
                    eqStatusMessage = if (caps.supportsHardwareEq) {
                        "${caps.bandCount}-band DSP ready (${caps.sampleRateLabel})"
                    } else {
                        "Hardware DAC controls active"
                    },
                )
            }
            logInfo(
                "USB opened: ${product.displayModel} [${product.protocolFamily.name}] " +
                    "(VID=0x${device.vendorId.toString(16)}, PID=0x${device.productId.toString(16)})",
            )
            queryAllStatusInternal(context, addr, product, device.deviceId)
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            mainHandler.post {
                onResult?.invoke(true, lctx.getString(com.reiux.moonpair.R.string.fb_usb_connected, product.displayModel))
            }
        }
    }

    @Volatile
    private var lastAutoPromptedDeviceId: Int = -1

    fun refreshStatus(
        context: Context,
        userInitiated: Boolean = false,
        autoRequestPermissionOnce: Boolean = false,
    ) {
        appContext = context.applicationContext
        val cur = MoondropStateStore.state.value
        val attached = findAttachedSupportedDevices(context)
        val match = attached.firstOrNull { usbAddressFor(it.first) == cur.macAddress }
            ?: attached.firstOrNull()

        if (match == null) {
            if (isLinkActive() || (cur.isUsbDevice && !cur.isSimulatedDevice)) {
                handleDetached(context)
            } else {
                MoondropStateStore.update { it.copy(isRefreshing = false) }
            }
            return
        }

        val (device, product) = match
        if (userInitiated) {
            MoondropStateStore.update { it.copy(isRefreshing = true) }
            mainHandler.postDelayed({
                MoondropStateStore.update { it.copy(isRefreshing = false) }
            }, 900L)
        }

        if (isLinkActive() && activeDevice?.deviceId == device.deviceId) {
            val addr = usbAddressFor(device)
            val devId = device.deviceId
            ioExecutor.execute {
                queryAllStatusInternal(context, addr, product, devId)
                MoondropStateStore.update { it.copy(isRefreshing = false) }
            }
        } else {
            val shouldRequestPerm = userInitiated ||
                (autoRequestPermissionOnce && !hasPermission(context, device) && lastAutoPromptedDeviceId != device.deviceId)
            if (shouldRequestPerm && !userInitiated) {
                lastAutoPromptedDeviceId = device.deviceId
            }
            connect(context, device, requestPermissionIfNeeded = shouldRequestPerm) { _, _ ->
                MoondropStateStore.update { it.copy(isRefreshing = false) }
            }
        }
    }

    private val _usbTopologyVersion = kotlinx.coroutines.flow.MutableStateFlow(0)
    val usbTopologyVersion: kotlinx.coroutines.flow.StateFlow<Int> = _usbTopologyVersion

    fun notifyUsbTopologyChanged() {
        _usbTopologyVersion.value += 1
    }

    fun handleDetached(context: Context, detachedDevice: UsbDevice? = null) {
        if (detachedDevice == null || detachedDevice.deviceId == lastAutoPromptedDeviceId) {
            lastAutoPromptedDeviceId = -1
        }
        notifyUsbTopologyChanged()
        if (detachedDevice != null) {
            val detachedId = detachedDevice.deviceId
            val leakedCallback = pendingCallbacks.remove(detachedId)
            val matchesSession = synchronized(sessionLock) {
                val matchesActive = detachedId == activeDevice?.deviceId
                val matchesPending = detachedId == pendingOpenDeviceId
                if (matchesPending) {
                    pendingOpenDeviceId = -1
                }
                matchesActive || matchesPending
            }
            if (leakedCallback != null) {
                mainHandler.post {
                    leakedCallback.invoke(false, "USB device detached")
                }
            }
            if (!matchesSession) {
                if (leakedCallback != null) {
                    MoondropStateStore.updateForDevice(usbAddressFor(detachedDevice)) {
                        it.copy(isConnecting = false, isConnected = false, isRefreshing = false)
                    }
                }
                return
            }
        } else {
            synchronized(sessionLock) {
                pendingOpenDeviceId = -1
            }
            val pendingIds = pendingCallbacks.keys.toList()
            for (id in pendingIds) {
                pendingCallbacks.remove(id)?.let { cb ->
                    mainHandler.post { cb.invoke(false, "USB device detached") }
                }
            }
        }
        val shouldClearConnected = if (detachedDevice == null) {
            true
        } else {
            val detachedId = detachedDevice.deviceId
            synchronized(sessionLock) {
                pendingOpenDeviceId == -1 || pendingOpenDeviceId == detachedId
            }
        }
        if (shouldClearConnected) {
            connected.set(false)
        }
        logInfo("USB DAC detached")
        val targetDeviceId = detachedDevice?.deviceId
        ioExecutor.execute {
            closeInternal(targetDeviceId)
        }
        val wasUsbActive = MoondropStateStore.state.value.isUsbDevice && !MoondropStateStore.state.value.isSimulatedDevice
        if (wasUsbActive) {
            MoondropStateStore.update {
                it.copy(
                    isConnected = false,
                    isConnecting = false,
                    isRefreshing = false,
                    eqHardwareEditable = false,
                )
            }
        }
        MoondropProtocolClient.refreshKnownDevices(context)
        MoondropProtocolClient.syncExternalSurfaceRefresh()
    }

    fun disconnect() {
        synchronized(sessionLock) {
            pendingOpenDeviceId = -1
        }
        connected.set(false)
        ioExecutor.execute { closeInternal() }
    }

    // ────────────────────────── Unified Hardware Controls ──────────────────────────

    fun setDacWorkMode(mode: Int) {
        val clamped = mode.coerceIn(0, 1)
        val state = MoondropStateStore.state.value
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(dacWorkMode = clamped) }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo USB DAC_WORK_MODE -> ${if (clamped == 1) "Class-AB" else "Class-H"}")
            return
        }
        val dev = activeDevice ?: return
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        updateActiveUsbState(addr) { it.copy(dacWorkMode = clamped) }
        MoondropProtocolClient.syncExternalSurfaceRefresh()
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            when (activeProduct?.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> {
                    val pkt = ByteArray(PACKET_SIZE).apply {
                        this[0] = FRAME_HEADER
                        this[1] = DIR_WRITE
                        this[2] = CMD_DAC_WORK_MODE
                        this[3] = 0x01
                        this[4] = clamped.toByte()
                    }
                    if (writeEchoAPacket(pkt)) {
                        logInfo("TX Echo-A DAC_WORK_MODE -> ${if (clamped == 1) "Class-AB" else "Class-H"}")
                        readEchoADacWorkModeInternal(addr)
                        MoondropProtocolClient.syncExternalSurfaceRefresh()
                    }
                }
                UsbProtocolFamily.SPV -> {
                    val s = spvSession ?: return@execute
                    if (SpvUsbProtocol.setCs43131WorkMode(s, clamped)) {
                        logInfo("TX SPV CS43131_WORK_MODE -> ${if (clamped == 1) "Class-AB" else "Class-H"}")
                        SpvUsbProtocol.readCs43131WorkMode(s)?.let { v ->
                            if (isLinkActive() && activeDevice?.deviceId == devId) {
                                updateActiveUsbState(addr) { it.copy(dacWorkMode = v) }
                            }
                        }
                        MoondropProtocolClient.syncExternalSurfaceRefresh()
                    }
                }
                else -> Unit
            }
        }
    }

    fun setOutputMode(mode: Int) {
        val clamped = mode.coerceIn(0, 1)
        val state = MoondropStateStore.state.value
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbOutputMode = clamped) }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo USB OUTPUT_GAIN -> ${if (clamped == 1) "High Gain" else "Low Gain"}")
            return
        }
        val dev = activeDevice ?: return
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        updateActiveUsbState(addr) { it.copy(usbOutputMode = clamped) }
        MoondropProtocolClient.syncExternalSurfaceRefresh()
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            when (activeProduct?.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> {
                    val pkt = ByteArray(PACKET_SIZE).apply {
                        this[0] = FRAME_HEADER
                        this[1] = DIR_WRITE
                        this[2] = CMD_OUTPUT_MODE
                        this[3] = 0x01
                        this[4] = clamped.toByte()
                        this[5] = 0x00
                    }
                    if (writeEchoAPacket(pkt)) {
                        logInfo("TX Echo-A OUTPUT_MODE -> ${if (clamped == 1) "High Gain" else "Low Gain"}")
                        readEchoAOutputModeInternal(addr)
                        MoondropProtocolClient.syncExternalSurfaceRefresh()
                    }
                }
                UsbProtocolFamily.COMTURE -> {
                    val conn = usbConnection ?: return@execute
                    if (ComtureUsbProtocol.setGain(conn, clamped, isStillConnected = { connected.get() })) {
                        logInfo("TX Comture GAIN -> ${if (clamped == 1) "High Gain" else "Low Gain"}")
                        MoondropProtocolClient.syncExternalSurfaceRefresh()
                    }
                }
                else -> Unit
            }
        }
    }

    fun setSpvPresetGain(index: Int) {
        val clamped = index.coerceIn(0, 2)
        val state = MoondropStateStore.state.value
        val label = when (clamped) {
            0 -> "Low"
            1 -> "Medium"
            else -> "High"
        }
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbPresetGain = clamped) }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo SPV PRESET_GAIN -> $label ($clamped)")
            return
        }
        val dev = activeDevice ?: return
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        updateActiveUsbState(addr) { it.copy(usbPresetGain = clamped) }
        MoondropProtocolClient.syncExternalSurfaceRefresh()
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            val s = spvSession ?: return@execute
            if (SpvUsbProtocol.setPresetGain(s, clamped)) {
                logInfo("TX SPV PRESET_GAIN -> $label ($clamped)")
                SpvUsbProtocol.readPresetGain(s)?.let { v ->
                    if (isLinkActive() && activeDevice?.deviceId == devId) {
                        updateActiveUsbState(addr) { it.copy(usbPresetGain = v) }
                    }
                }
                MoondropProtocolClient.syncExternalSurfaceRefresh()
            }
        }
    }

    fun setFilterMode(filterWireCode: Int) {
        val clamped = filterWireCode.coerceIn(1, 5)
        val state = MoondropStateStore.state.value
        val name = DacFilterMode.fromWire(clamped)?.shortName ?: "Filter $clamped"
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(dacFilterIndex = clamped) }
            logInfo("Demo USB FILTER_MODE -> $name ($clamped)")
            return
        }
        val dev = activeDevice ?: return
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        updateActiveUsbState(addr) { it.copy(dacFilterIndex = clamped) }
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            when (activeProduct?.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> {
                    val pkt = ByteArray(PACKET_SIZE).apply {
                        this[0] = FRAME_HEADER
                        this[1] = DIR_WRITE
                        this[2] = CMD_FILTER_MODE
                        this[3] = 0x01
                        this[4] = clamped.toByte()
                    }
                    if (writeEchoAPacket(pkt)) {
                        logInfo("TX Echo-A FILTER_MODE -> $name ($clamped)")
                        readEchoAFilterModeInternal(addr)
                    }
                }
                UsbProtocolFamily.COMTURE -> {
                    val conn = usbConnection ?: return@execute
                    if (ComtureUsbProtocol.setFilter(conn, clamped, isStillConnected = { connected.get() })) {
                        logInfo("TX Comture FILTER_MODE -> $name (wire=${clamped - 1})")
                    }
                }
                UsbProtocolFamily.SPV -> {
                    val s = spvSession ?: return@execute
                    if (SpvUsbProtocol.setCs43131Filter(s, clamped)) {
                        logInfo("TX SPV CS43131_FILTER -> $name ($clamped)")
                        SpvUsbProtocol.readCs43131Filter(s)?.let { v ->
                            if (isLinkActive() && activeDevice?.deviceId == devId) {
                                updateActiveUsbState(addr) { it.copy(dacFilterIndex = v) }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    fun setUsbVolume(volume0To100: Int) {
        val clamped = volume0To100.coerceIn(0, 100)
        val state = MoondropStateStore.state.value
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbVolume = clamped) }
            logInfo("Demo Comture VOLUME -> $clamped%")
            return
        }
        val dev = activeDevice ?: return
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        updateActiveUsbState(addr) { it.copy(usbVolume = clamped) }
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            if (activeProduct?.protocolFamily == UsbProtocolFamily.COMTURE) {
                val conn = usbConnection ?: return@execute
                if (ComtureUsbProtocol.setVolume(conn, clamped, isStillConnected = { connected.get() })) {
                    logInfo("TX Comture VOLUME -> $clamped%")
                }
            }
        }
    }

    fun setUsbLedMode(mode: Int) {
        val state = MoondropStateStore.state.value
        val caps = state.usbCapabilities
        val clamped = if (caps.protocolFamily == UsbProtocolFamily.COMTURE) mode.coerceIn(0, 2) else mode.coerceIn(0, 1)
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbLedMode = clamped) }
            val label = if (caps.protocolFamily == UsbProtocolFamily.COMTURE) {
                ComtureLedMode.fromWire(clamped)?.shortLabel ?: "$clamped"
            } else {
                if (clamped == 1) "On" else "Off"
            }
            logInfo("Demo USB LED -> $label")
            return
        }
        val dev = activeDevice ?: return
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        updateActiveUsbState(addr) { it.copy(usbLedMode = clamped) }
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            when (activeProduct?.protocolFamily) {
                UsbProtocolFamily.COMTURE -> {
                    val conn = usbConnection ?: return@execute
                    if (ComtureUsbProtocol.setLedMode(conn, clamped, isStillConnected = { connected.get() })) {
                        logInfo("TX Comture LED -> ${ComtureLedMode.fromWire(clamped)?.shortLabel ?: clamped}")
                    }
                }
                UsbProtocolFamily.SPV -> {
                    val s = spvSession ?: return@execute
                    if (SpvUsbProtocol.setDacLedEnabled(s, clamped != 0)) {
                        logInfo("TX SPV DAC_LED -> ${if (clamped != 0) "On" else "Off"}")
                    }
                }
                else -> Unit
            }
        }
    }

    fun setMicGainDb(gainDb: Float) {
        val safeGain = if (gainDb.isFinite()) gainDb.coerceIn(-12f, 12f) else 0f
        val clamped = (safeGain * 2f).roundToInt() / 2f
        val state = MoondropStateStore.state.value
        MoondropStateStore.update { it.copy(usbMicGainDb = clamped) }
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            logInfo("Demo USB MIC_GAIN -> ${"%.1f".format(clamped)} dB")
            return
        }
        val devId = activeDevice?.deviceId ?: return
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            when (activeProduct?.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> {
                    val q88 = (clamped * 256f).roundToInt().coerceIn(-3072, 3072)
                    val pkt = ByteArray(PACKET_SIZE).apply {
                        this[0] = FRAME_HEADER
                        this[1] = DIR_WRITE
                        this[2] = CMD_ADC_OFFSET
                        this[3] = 0x02
                        this[4] = (q88 and 0xFF).toByte()
                        this[5] = ((q88 ushr 8) and 0xFF).toByte()
                    }
                    if (writeEchoAPacket(pkt)) {
                        val savePkt = ByteArray(PACKET_SIZE).apply {
                            this[0] = FRAME_HEADER
                            this[1] = DIR_WRITE
                            this[2] = CMD_SAVE_ADC_DAC_OFFSET
                            this[3] = 0x01
                            this[4] = 0x00
                        }
                        writeEchoAPacket(savePkt)
                        logInfo("TX Echo-A MIC_GAIN -> ${"%.1f".format(clamped)} dB (saved to flash)")
                    }
                }
                UsbProtocolFamily.SPV -> {
                    val s = spvSession ?: return@execute
                    if (SpvUsbProtocol.setMicGainDb(s, clamped)) {
                        logInfo("TX SPV MIC_GAIN -> ${"%.1f".format(clamped)} dB (saved to flash)")
                    }
                }
                else -> Unit
            }
        }
    }

    fun setMicEncEnabled(enabled: Boolean) {
        val state = MoondropStateStore.state.value
        MoondropStateStore.update { it.copy(usbMicEncEnabled = enabled) }
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            logInfo("Demo Echo-A MIC_ENC -> ${if (enabled) "On" else "Off"}")
            return
        }
        val devId = activeDevice?.deviceId ?: return
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId || activeProduct?.protocolFamily != UsbProtocolFamily.WALKPLAY_ECHO_A) return@execute
            val pkt = ByteArray(PACKET_SIZE).apply {
                this[0] = FRAME_HEADER
                this[1] = DIR_WRITE
                this[2] = CMD_ENC_MODE
                this[3] = 0x01
                this[4] = if (enabled) 0x01 else 0x00
            }
            if (writeEchoAPacket(pkt)) {
                logInfo("TX Echo-A MIC_ENC -> ${if (enabled) "On" else "Off"}")
                readEchoAEncStatusInternal()
            }
        }
    }

    fun setMicMonitorEnabled(enabled: Boolean) {
        val state = MoondropStateStore.state.value
        MoondropStateStore.update { it.copy(usbMicMonitorEnabled = enabled) }
        MoondropProtocolClient.syncExternalSurfaceRefresh()
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            logInfo("Demo Echo-A MIC_MONITOR -> ${if (enabled) "On" else "Off"}")
            return
        }
        val devId = activeDevice?.deviceId ?: return
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId || activeProduct?.protocolFamily != UsbProtocolFamily.WALKPLAY_ECHO_A) return@execute
            val pkt = ByteArray(PACKET_SIZE).apply {
                this[0] = FRAME_HEADER
                this[1] = DIR_WRITE
                this[2] = CMD_MONITOR_STATUS
                this[3] = 0x01
                this[4] = if (enabled) 0x01 else 0x00
            }
            if (writeEchoAPacket(pkt)) {
                logInfo("TX Echo-A MIC_MONITOR -> ${if (enabled) "On" else "Off"}")
                readEchoAMonitorStatusInternal()
                MoondropProtocolClient.syncExternalSurfaceRefresh()
            }
        }
    }

    fun setEqPostGainEnabled(enabled: Boolean) {
        val state = MoondropStateStore.state.value
        MoondropStateStore.update { it.copy(usbEqPostGainEnabled = enabled) }
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            logInfo("Demo SPV EQ_POST_GAIN_SWITCH -> ${if (enabled) "On" else "Off"}")
            return
        }
        val devId = activeDevice?.deviceId ?: return
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            val s = spvSession ?: return@execute
            if (SpvUsbProtocol.setEqPostGainEnabled(s, enabled)) {
                logInfo("TX SPV EQ_POST_GAIN_SWITCH -> ${if (enabled) "On" else "Off"}")
            }
        }
    }

    fun setEqPostGainDb(db: Float) {
        val safeDb = if (db.isFinite()) db.coerceIn(0f, 15f) else 0f
        val clamped = (safeDb * 10f).roundToInt() / 10f
        val state = MoondropStateStore.state.value
        MoondropStateStore.update { it.copy(usbEqPostGainDb = clamped) }
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            logInfo("Demo SPV EQ_POST_GAIN -> +${"%.1f".format(clamped)} dB")
            return
        }
        val devId = activeDevice?.deviceId ?: return
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            val s = spvSession ?: return@execute
            if (SpvUsbProtocol.setEqPostGainDb(s, clamped)) {
                logInfo("TX SPV EQ_POST_GAIN -> +${"%.1f".format(clamped)} dB")
            }
        }
    }

    fun selectUsbEqPreset(presetId: Int, saveToFlash: Boolean = true) {
        val state = MoondropStateStore.state.value
        val clamped = presetId.coerceIn(0, 7)
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            if (!state.usbCapabilities.supportsHardwareEqPresets) return
            MoondropStateStore.update { it.copy(currentEqPreset = clamped) }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo USB EQ_PRESET -> $clamped")
            return
        }
        val ctx = appContext
        val dev = activeDevice ?: return
        val prod = activeProduct ?: return
        if (!prod.capabilities.supportsHardwareEqPresets) return
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        updateActiveUsbState(addr) { it.copy(currentEqPreset = clamped) }
        MoondropProtocolClient.syncExternalSurfaceRefresh()
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            when (prod.protocolFamily) {
                UsbProtocolFamily.SPV -> {
                    val s = spvSession ?: return@execute
                    if (SpvUsbProtocol.selectEqPreset(s, clamped, saveToFlash = saveToFlash)) {
                        logInfo("TX SPV SELECT_EQ_PRESET -> $clamped (saveToFlash=$saveToFlash)")
                        val readBack = SpvUsbProtocol.readPeqProfile(
                            session = s,
                            bandCount = prod.bandCount,
                            supportsPreGain = prod.capabilities.supportsPreGain,
                        )
                        if (readBack != null && isLinkActive() && activeDevice?.deviceId == devId) {
                            if (ctx != null) {
                                AppPreferences.saveUsbEqProfile(ctx, addr, readBack)
                            }
                            updateActiveUsbState(addr) {
                                it.copy(
                                    eqProfile = readBack,
                                    eqHardwareEditable = true,
                                    eqStatusMessage = "Loaded SPV Preset ${clamped + 1}",
                                )
                            }
                        }
                        MoondropProtocolClient.syncExternalSurfaceRefresh()
                    }
                }
                UsbProtocolFamily.SYNOPSYS -> {
                    val conn = usbConnection ?: return@execute
                    if (SynopsysUsbProtocol.switchEqMode(conn, synopsysHidInterfaceIndex, clamped, isStillConnected = { isLinkActive() })) {
                        logInfo("TX Synopsys SWITCH_EQ_MODE -> $clamped")
                        val readBack = SynopsysUsbProtocol.readEqProfileFromFlash(
                            conn,
                            synopsysHidInterfaceIndex,
                            prod.bandCount,
                            isStillConnected = { isLinkActive() },
                        )
                        if (readBack != null && isLinkActive() && activeDevice?.deviceId == devId) {
                            if (ctx != null) {
                                AppPreferences.saveUsbEqProfile(ctx, addr, readBack)
                            }
                            updateActiveUsbState(addr) {
                                it.copy(
                                    eqProfile = readBack,
                                    eqHardwareEditable = true,
                                    eqStatusMessage = "Loaded Synopsys Preset ${clamped + 1}",
                                )
                            }
                        }
                        MoondropProtocolClient.syncExternalSurfaceRefresh()
                    }
                }
                else -> Unit
            }
        }
    }

    fun factoryResetUsbDevice(onResult: ((Boolean, String) -> Unit)? = null) {
        val state = MoondropStateStore.state.value
        val lctx = appContext?.let { com.reiux.moonpair.prefs.LocaleHelper.wrapContext(it) }
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            logInfo("Demo SPV FACTORY_RESET")
            mainHandler.post {
                onResult?.invoke(true, lctx?.getString(com.reiux.moonpair.R.string.fb_demo_reset_done) ?: "Demo factory reset complete")
            }
            return
        }
        ioExecutor.execute {
            val s = spvSession
            if (!isLinkActive() || activeProduct?.protocolFamily != UsbProtocolFamily.SPV || s == null) {
                mainHandler.post {
                    onResult?.invoke(false, lctx?.getString(com.reiux.moonpair.R.string.fb_spv_not_connected) ?: "SPV USB device not connected")
                }
                return@execute
            }
            val ok = SpvUsbProtocol.factoryReset(s)
            logInfo(if (ok) "TX SPV FACTORY_RESET OK" else "TX SPV FACTORY_RESET failed")
            if (ok) {
                val ctx = appContext
                val dev = activeDevice
                val prod = activeProduct
                if (ctx != null && dev != null && prod != null) {
                    AppPreferences.clearUsbEqProfile(ctx, usbAddressFor(dev))
                    queryAllStatusInternal(ctx, usbAddressFor(dev), prod, dev.deviceId)
                }
                MoondropProtocolClient.syncExternalSurfaceRefresh()
            }
            mainHandler.post {
                val msg = if (ok) {
                    lctx?.getString(com.reiux.moonpair.R.string.fb_factory_reset_ok) ?: "Factory defaults restored"
                } else {
                    lctx?.getString(com.reiux.moonpair.R.string.fb_factory_reset_failed) ?: "Factory reset failed"
                }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun setChannelBalance(balance: Int) {
        val clamped = balance.coerceIn(-12, 12)
        MoondropStateStore.update { it.copy(channelBalance = clamped) }
        if (BuildConfig.DEBUG && MoondropStateStore.state.value.isSimulatedDevice) {
            logInfo("Demo USB BALANCE -> $clamped")
            return
        }
        val devId = activeDevice?.deviceId ?: return
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId || activeProduct?.protocolFamily != UsbProtocolFamily.WALKPLAY_ECHO_A) return@execute
            val leftSlider: Int
            val rightSlider: Int
            when {
                clamped > 0 -> {
                    leftSlider = -abs(clamped)
                    rightSlider = 0
                }
                clamped < 0 -> {
                    leftSlider = 0
                    rightSlider = -abs(clamped)
                }
                else -> {
                    leftSlider = 0
                    rightSlider = 0
                }
            }
            sendEchoAChannelBalancePacket(channel = 0x00, deviceVal = sliderToDeviceValue(leftSlider))
            sendEchoAChannelBalancePacket(channel = 0x01, deviceVal = sliderToDeviceValue(rightSlider))
            logInfo("TX Echo-A BALANCE -> $clamped (L=$leftSlider, R=$rightSlider)")
        }
    }

    // ────────────────────────── Unified Hardware PEQ ──────────────────────────

    fun fetchEq() {
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsHardwareEq) return
        if (BuildConfig.DEBUG && state.isSimulatedDevice && state.isUsbDevice) {
            MoondropStateStore.update {
                it.copy(
                    eqHardwareEditable = true,
                    eqStatusMessage = "Demo · ${it.eqProfile.bands.size}-band DSP synced (${it.usbCapabilities.sampleRateLabel})",
                )
            }
            return
        }
        val ctx = appContext ?: return
        val dev = activeDevice ?: return
        val prod = activeProduct ?: return
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            val readProfile: PeEqCodec.Profile? = when (prod.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> {
                    readEchoADacOffsetInternal()
                    readEchoAEqTagInternal(addr)
                    AppPreferences.getUsbEqProfile(ctx, addr)
                }
                UsbProtocolFamily.SPV -> {
                    spvSession?.let {
                        SpvUsbProtocol.readPeqProfile(
                            session = it,
                            bandCount = prod.bandCount,
                            supportsPreGain = prod.capabilities.supportsPreGain,
                        )
                    }
                }
                UsbProtocolFamily.JIU -> {
                    val conn = usbConnection
                    val inEp = inEndpoint
                    val outEp = outEndpoint
                    if (conn != null && inEp != null && outEp != null) {
                        JiuUsbProtocol.readEqProfile(conn, inEp, outEp, isStillConnected = { connected.get() })
                    } else null
                }
                UsbProtocolFamily.SYNOPSYS -> {
                    usbConnection?.let {
                        SynopsysUsbProtocol.readEqProfileFromFlash(
                            it,
                            synopsysHidInterfaceIndex,
                            prod.bandCount,
                            isStillConnected = { isLinkActive() },
                        )
                    }
                }
                UsbProtocolFamily.COMTURE -> null
            }

            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute

            val resolved = readProfile
                ?: AppPreferences.getUsbEqProfile(ctx, addr)
                ?: PeEqCodec.defaultPreviewProfile(prod.bandCount.coerceAtLeast(5))

            if (readProfile != null) {
                AppPreferences.saveUsbEqProfile(ctx, addr, readProfile)
                logInfo("Read ${readProfile.bands.size}-band EQ from ${prod.displayModel} hardware")
            }

            updateActiveUsbState(addr) {
                it.copy(
                    eqProfile = resolved,
                    eqHardwareEditable = true,
                    eqStatusMessage = "${resolved.bands.size}-band DSP synced (${prod.capabilities.sampleRateLabel})",
                )
            }
        }
    }

    fun previewEqProfile(profile: PeEqCodec.Profile, persistToCache: Boolean = true) {
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsHardwareEq) return
        val targetBands = activeProduct?.bandCount?.takeIf { it > 0 } ?: state.maxBandCount.coerceAtLeast(5)
        val fitted = PeEqCodec.fitBandCount(profile, targetBands)
        if (BuildConfig.DEBUG && state.isSimulatedDevice && state.isUsbDevice) {
            MoondropStateStore.update {
                it.copy(
                    eqProfile = fitted,
                    eqHardwareEditable = true,
                    eqStatusMessage = "Demo · live $targetBands-band preview (${"%.1f".format(fitted.preampDb)} dB preamp)",
                )
            }
            return
        }
        val ctx = appContext
        val dev = activeDevice ?: return
        val prod = activeProduct ?: return
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            val ok = when (prod.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> writeEchoAEqToRegistersInternal(fitted)
                UsbProtocolFamily.SPV -> spvSession?.let {
                    SpvUsbProtocol.writePeqToRegisters(
                        session = it,
                        profile = fitted,
                        supportsPreGain = prod.capabilities.supportsPreGain,
                        writeMode = prod.capabilities.spvPeqWriteMode,
                    )
                } == true
                UsbProtocolFamily.JIU -> {
                    val conn = usbConnection
                    val outEp = outEndpoint
                    conn != null && outEp != null && JiuUsbProtocol.writeEqProfile(conn, outEp, fitted, isStillConnected = { connected.get() })
                }
                UsbProtocolFamily.SYNOPSYS -> {
                    usbConnection?.let {
                        SynopsysUsbProtocol.writeEqLive(
                            it,
                            synopsysHidInterfaceIndex,
                            fitted,
                            targetBands,
                            isStillConnected = { isLinkActive() },
                        )
                    } == true
                }
                UsbProtocolFamily.COMTURE -> false
            }
            if (ok && isLinkActive() && activeDevice?.deviceId == devId) {
                updateActiveUsbState(addr) { it.copy(eqProfile = fitted) }
                if (persistToCache && ctx != null) {
                    AppPreferences.saveUsbEqProfile(ctx, addr, fitted)
                }
            }
        }
    }

    fun applyEqProfile(profile: PeEqCodec.Profile) {
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsHardwareEq) return
        val targetBands = activeProduct?.bandCount?.takeIf { it > 0 } ?: state.maxBandCount.coerceAtLeast(5)
        val fitted = PeEqCodec.fitBandCount(profile, targetBands)
        val shortName = state.deviceName.replace("MOONDROP ", "", ignoreCase = true).trim()

        if (BuildConfig.DEBUG && state.isSimulatedDevice && state.isUsbDevice) {
            appContext?.let { AppPreferences.saveUsbEqProfile(it, state.macAddress, fitted) }
            MoondropStateStore.update {
                it.copy(
                    eqProfile = fitted,
                    eqHardwareEditable = true,
                    eqStatusMessage = "Demo · ${fitted.bands.size}-band EQ saved to $shortName flash",
                )
            }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo USB APPLY_EQ (${fitted.bands.size} bands) -> $shortName")
            return
        }
        val ctx = appContext
        val dev = activeDevice
        val prod = activeProduct
        if (dev == null || prod == null) {
            MoondropStateStore.updateForDevice(state.macAddress) {
                if (it.isUsbDevice) it.copy(eqStatusMessage = "Connect $shortName over USB-C first") else it
            }
            return
        }
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        updateActiveUsbState(addr) {
            it.copy(eqProfile = fitted, eqStatusMessage = "Writing ${fitted.bands.size}-band EQ to $shortName flash…")
        }
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) {
                updateActiveUsbState(addr) { it.copy(eqStatusMessage = "Connect $shortName over USB-C first") }
                return@execute
            }
            val ok = when (prod.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> {
                    writeEchoAEqToRegistersInternal(fitted) && saveEchoAEqToFlashInternal()
                }
                UsbProtocolFamily.SPV -> {
                    val s = spvSession
                    s != null &&
                        SpvUsbProtocol.writePeqToRegisters(
                            session = s,
                            profile = fitted,
                            supportsPreGain = prod.capabilities.supportsPreGain,
                            writeMode = prod.capabilities.spvPeqWriteMode,
                        ) &&
                        SpvUsbProtocol.savePeqToFlash(s)
                }
                UsbProtocolFamily.JIU -> {
                    val conn = usbConnection
                    val outEp = outEndpoint
                    conn != null && outEp != null &&
                        JiuUsbProtocol.writeEqProfile(conn, outEp, fitted, isStillConnected = { connected.get() }) &&
                        JiuUsbProtocol.saveRegistersToFlash(conn, outEp, isStillConnected = { connected.get() })
                }
                UsbProtocolFamily.SYNOPSYS -> {
                    val conn = usbConnection
                    conn != null &&
                        SynopsysUsbProtocol.writeEqLive(
                            conn,
                            synopsysHidInterfaceIndex,
                            fitted,
                            targetBands,
                            isStillConnected = { isLinkActive() },
                        ) &&
                        SynopsysUsbProtocol.saveEqToFlash(
                            conn,
                            synopsysHidInterfaceIndex,
                            fitted,
                            targetBands,
                            isStillConnected = { isLinkActive() },
                        )
                }
                UsbProtocolFamily.COMTURE -> false
            }
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            if (ok && ctx != null) {
                AppPreferences.saveUsbEqProfile(ctx, addr, fitted)
                logInfo("TX ${prod.protocolFamily.name} APPLY_EQ (${fitted.bands.size} bands) -> flash OK")
            }
            updateActiveUsbState(addr) {
                it.copy(
                    eqProfile = fitted,
                    eqHardwareEditable = true,
                    eqStatusMessage = if (ok) {
                        "${fitted.bands.size}-band EQ saved to $shortName flash"
                    } else {
                        "USB write failed — reconnect $shortName and retry"
                    },
                )
            }
            if (ok) {
                MoondropProtocolClient.syncExternalSurfaceRefresh()
            }
        }
    }

    fun resetEqToHardwareDefault() {
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsHardwareEq) return
        val count = activeProduct?.bandCount?.takeIf { it > 0 } ?: state.maxBandCount.coerceAtLeast(5)
        val flat = PeEqCodec.defaultPreviewProfile(count)
        val shortName = state.deviceName.replace("MOONDROP ", "", ignoreCase = true).trim()

        if (BuildConfig.DEBUG && state.isSimulatedDevice && state.isUsbDevice) {
            appContext?.let { AppPreferences.clearUsbEqProfile(it, state.macAddress) }
            MoondropStateStore.update {
                it.copy(
                    eqProfile = flat,
                    eqStatusMessage = "Demo · reset to $shortName default (flat $count-band)",
                )
            }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo USB RESET_EQ_DEFAULT -> $shortName")
            return
        }
        val ctx = appContext
        val dev = activeDevice ?: return
        val prod = activeProduct ?: return
        val addr = usbAddressFor(dev)
        val devId = dev.deviceId
        updateActiveUsbState(addr) {
            it.copy(eqProfile = flat, eqStatusMessage = "Resetting $shortName DSP to flat…")
        }
        ioExecutor.execute {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            val ok = when (prod.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> {
                    val pkt = ByteArray(PACKET_SIZE).apply {
                        this[0] = FRAME_HEADER
                        this[1] = DIR_WRITE
                        this[2] = CMD_RESET_EQ_DEFAULT
                        this[3] = 0x01
                        this[4] = 0x04
                    }
                    writeEchoAPacket(pkt)
                }
                UsbProtocolFamily.SPV -> spvSession?.let { SpvUsbProtocol.resetEq(it) } == true
                UsbProtocolFamily.JIU -> {
                    val conn = usbConnection
                    val outEp = outEndpoint
                    conn != null && outEp != null &&
                        JiuUsbProtocol.writeEqProfile(conn, outEp, flat, isStillConnected = { connected.get() }) &&
                        JiuUsbProtocol.saveRegistersToFlash(conn, outEp, isStillConnected = { connected.get() })
                }
                UsbProtocolFamily.SYNOPSYS -> {
                    val conn = usbConnection
                    conn != null &&
                        SynopsysUsbProtocol.writeEqLive(
                            conn,
                            synopsysHidInterfaceIndex,
                            flat,
                            count,
                            isStillConnected = { isLinkActive() },
                        ) &&
                        SynopsysUsbProtocol.saveEqToFlash(
                            conn,
                            synopsysHidInterfaceIndex,
                            flat,
                            count,
                            isStillConnected = { isLinkActive() },
                        )
                }
                UsbProtocolFamily.COMTURE -> false
            }
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            if (ok) {
                if (ctx != null) {
                    AppPreferences.clearUsbEqProfile(ctx, addr)
                }
                logInfo("TX ${prod.protocolFamily.name} RESET_EQ_DEFAULT OK")
            }
            updateActiveUsbState(addr) {
                it.copy(
                    eqProfile = flat,
                    eqStatusMessage = if (ok) "Reset to $shortName default (flat $count-band)" else "Reset failed",
                )
            }
            if (ok) {
                MoondropProtocolClient.syncExternalSurfaceRefresh()
            }
        }
    }

    // ────────────────────────── Status Query Dispatch ──────────────────────────

    private inline fun updateActiveUsbState(
        expectedAddr: String? = activeDevice?.let { usbAddressFor(it) },
        crossinline transform: (MoondropDeviceState) -> MoondropDeviceState,
    ) {
        val target = expectedAddr ?: return
        MoondropStateStore.updateForDevice(target) { cur ->
            if (cur.isUsbDevice) transform(cur) else cur
        }
    }

    private fun queryAllStatusInternal(
        context: Context,
        addr: String,
        product: UsbAudioProduct,
        devId: Int = activeDevice?.deviceId ?: -1,
    ) {
        if (!isLinkActive() || activeDevice?.deviceId != devId) return
        if (MoondropStateStore.state.value.macAddress != addr) return
        when (product.protocolFamily) {
            UsbProtocolFamily.WALKPLAY_ECHO_A -> queryEchoAStatusInternal(context, addr, devId)
            UsbProtocolFamily.COMTURE -> queryComtureStatusInternal(addr, devId)
            UsbProtocolFamily.SPV -> querySpvStatusInternal(context, addr, product, devId)
            UsbProtocolFamily.JIU -> queryJiuStatusInternal(context, addr, devId)
            UsbProtocolFamily.SYNOPSYS -> querySynopsysStatusInternal(context, addr, product, devId)
        }
    }

    private fun queryComtureStatusInternal(addr: String, devId: Int) {
        val conn = usbConnection ?: return
        ComtureUsbProtocol.readStatus(conn, isStillConnected = { connected.get() })?.let { st ->
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            logInfo(
                "Comture Status -> filter=${DacFilterMode.fromWire(st.filterWire1To5)?.shortName ?: st.filterWire1To5}, " +
                    "gain=${if (st.gainLow0High1 == 1) "High" else "Low"}, " +
                    "led=${ComtureLedMode.fromWire(st.ledMode0To2)?.shortLabel ?: st.ledMode0To2}",
            )
            updateActiveUsbState(addr) {
                it.copy(
                    dacFilterIndex = st.filterWire1To5,
                    usbOutputMode = st.gainLow0High1,
                    usbLedMode = st.ledMode0To2,
                )
            }
        }
        if (!isLinkActive() || activeDevice?.deviceId != devId) return
        ComtureUsbProtocol.readVolume(conn, isStillConnected = { connected.get() })?.let { vol ->
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            logInfo("Comture Volume -> $vol%")
            updateActiveUsbState(addr) { it.copy(usbVolume = vol) }
        }
    }

    private fun querySpvStatusInternal(context: Context, addr: String, product: UsbAudioProduct, devId: Int) {
        var session = spvSession ?: return
        var fw = SpvUsbProtocol.readFirmwareVersion(session)
        // Auto-fallback from HID_INTERRUPT to HID_CONTROL if interrupt read returns nothing
        if (fw == null && session.transport == SpvUsbProtocol.Transport.HID_INTERRUPT && isLinkActive() && activeDevice?.deviceId == devId) {
            val ctrlSession = SpvUsbProtocol.Session(
                connection = session.connection,
                transport = SpvUsbProtocol.Transport.HID_CONTROL,
                hidInterfaceId = session.hidInterfaceId,
                inEndpoint = session.inEndpoint,
                outEndpoint = session.outEndpoint,
                isStillConnected = { isLinkActive() },
            )
            val ctrlFw = SpvUsbProtocol.readFirmwareVersion(ctrlSession)
            if (ctrlFw != null && isLinkActive() && activeDevice?.deviceId == devId) {
                logInfo("SPV switched transport -> HID_CONTROL")
                spvSession = ctrlSession
                session = ctrlSession
                fw = ctrlFw
            }
        }

        if (!isLinkActive() || activeDevice?.deviceId != devId) return
        if (fw != null) {
            logInfo("SPV FW -> $fw")
            updateActiveUsbState(addr) { it.copy(firmwareVersion = fw) }
            com.reiux.moonpair.network.FirmwareUpdateChecker.checkAndNotifyAsync(
                context = context,
                deviceName = product.displayModel,
                currentVersion = fw,
                isUsbDevice = true,
            )
        }

        val caps = product.capabilities
        if (caps.supportsAmpMode) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            SpvUsbProtocol.readCs43131WorkMode(session)?.let { v ->
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV CS43131 Mode -> ${if (v == 1) "Class-AB" else "Class-H"}")
                updateActiveUsbState(addr) { it.copy(dacWorkMode = v) }
            }
        }
        if (caps.supportsDacFilter) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            SpvUsbProtocol.readCs43131Filter(session)?.let { v ->
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV CS43131 Filter -> ${DacFilterMode.fromWire(v)?.shortName ?: v}")
                updateActiveUsbState(addr) { it.copy(dacFilterIndex = v) }
            }
        }
        if (caps.ledStyle != com.reiux.moonpair.bluetooth.UsbLedStyle.NONE) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            SpvUsbProtocol.readDacLedEnabled(session)?.let { on ->
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV DAC LED -> ${if (on) "On" else "Off"}")
                updateActiveUsbState(addr) { it.copy(usbLedMode = if (on) 1 else 0) }
            }
        }
        if (caps.gainStyle == com.reiux.moonpair.bluetooth.UsbGainStyle.THREE_STEP_PRESET) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            SpvUsbProtocol.readPresetGain(session)?.let { g ->
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV Preset Gain -> $g")
                updateActiveUsbState(addr) { it.copy(usbPresetGain = g) }
            }
        }
        if (caps.supportsMicGain) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            SpvUsbProtocol.readMicGainDb(session)?.let { db ->
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV Mic Gain -> ${"%.1f".format(db)} dB")
                updateActiveUsbState(addr) { it.copy(usbMicGainDb = db) }
            }
        }
        if (caps.supportsEqPostGain) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            SpvUsbProtocol.readEqPostGainEnabled(session)?.let { en ->
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                updateActiveUsbState(addr) { it.copy(usbEqPostGainEnabled = en) }
            }
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            SpvUsbProtocol.readEqPostGainDb(session)?.let { db ->
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                updateActiveUsbState(addr) { it.copy(usbEqPostGainDb = db) }
            }
        }
        if (caps.supportsHardwareEqPresets) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            SpvUsbProtocol.readSelectedEqPreset(session)?.let { p ->
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV EQ Preset -> $p")
                updateActiveUsbState(addr) { it.copy(currentEqPreset = p) }
            }
        }
        if (caps.supportsHardwareEq) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            val hwEq = SpvUsbProtocol.readPeqProfile(
                session = session,
                bandCount = product.bandCount,
                supportsPreGain = caps.supportsPreGain,
            )
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            val resolved = hwEq ?: AppPreferences.getUsbEqProfile(context, addr)
            if (hwEq != null) {
                AppPreferences.saveUsbEqProfile(context, addr, hwEq)
                logInfo("SPV read ${hwEq.bands.size}-band PEQ (preamp=${"%.1f".format(hwEq.preampDb)} dB)")
            }
            if (resolved != null) {
                updateActiveUsbState(addr) {
                    it.copy(
                        eqProfile = resolved,
                        eqHardwareEditable = true,
                        eqStatusMessage = "${resolved.bands.size}-band SPV DSP synced (96 kHz)",
                    )
                }
            }
        }
    }

    private fun queryJiuStatusInternal(context: Context, addr: String, devId: Int) {
        val conn = usbConnection ?: return
        val inEp = inEndpoint ?: return
        val outEp = outEndpoint ?: return
        val hwEq = JiuUsbProtocol.readEqProfile(conn, inEp, outEp, isStillConnected = { connected.get() })
        if (!isLinkActive() || activeDevice?.deviceId != devId) return
        val resolved = hwEq ?: AppPreferences.getUsbEqProfile(context, addr)
        if (hwEq != null) {
            AppPreferences.saveUsbEqProfile(context, addr, hwEq)
            logInfo("Jiu DSP read 5-band PEQ from hardware")
        }
        if (resolved != null) {
            updateActiveUsbState(addr) {
                it.copy(
                    eqProfile = resolved,
                    eqHardwareEditable = true,
                    eqStatusMessage = "5-band Jiu DSP synced",
                )
            }
        }
    }

    private fun querySynopsysStatusInternal(context: Context, addr: String, product: UsbAudioProduct, devId: Int) {
        val conn = usbConnection ?: return
        SynopsysUsbProtocol.readFirmwareVersion(conn, synopsysHidInterfaceIndex, isStillConnected = { isLinkActive() })?.let { fw ->
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            logInfo("Synopsys FW -> $fw")
            updateActiveUsbState(addr) { it.copy(firmwareVersion = fw) }
            com.reiux.moonpair.network.FirmwareUpdateChecker.checkAndNotifyAsync(
                context = context,
                deviceName = product.displayModel,
                currentVersion = fw,
                isUsbDevice = true,
            )
        }
        if (!isLinkActive() || activeDevice?.deviceId != devId) return
        SynopsysUsbProtocol.readEqMode(conn, synopsysHidInterfaceIndex, isStillConnected = { isLinkActive() })?.let { mode ->
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            logInfo("Synopsys EQ Mode -> $mode")
            updateActiveUsbState(addr) { it.copy(currentEqPreset = mode) }
        }
        if (!isLinkActive() || activeDevice?.deviceId != devId) return
        val hwEq = SynopsysUsbProtocol.readEqProfileFromFlash(conn, synopsysHidInterfaceIndex, product.bandCount, isStillConnected = { isLinkActive() })
        if (!isLinkActive() || activeDevice?.deviceId != devId) return
        val resolved = hwEq ?: AppPreferences.getUsbEqProfile(context, addr)
        if (hwEq != null) {
            AppPreferences.saveUsbEqProfile(context, addr, hwEq)
            logInfo("Synopsys read ${hwEq.bands.size}-band PEQ from flash")
        }
        if (resolved != null) {
            updateActiveUsbState(addr) {
                it.copy(
                    eqProfile = resolved,
                    eqHardwareEditable = true,
                    eqStatusMessage = "${resolved.bands.size}-band Synopsys DSP synced",
                )
            }
        }
    }

    // ────────────────────────── WalkPlay Scheme 11 (Echo-A) ──────────────────────────

    private fun queryEchoAStatusInternal(context: Context, addr: String, devId: Int) {
        readEchoAFirmwareVersionInternal(addr)
        readEchoAAdcOffsetInternal(addr)
        readEchoAEncStatusInternal(addr)
        readEchoAMonitorStatusInternal(addr)
        val dacOffset = readEchoADacOffsetInternal()
        readEchoAEqTagInternal(addr)
        if (!isLinkActive() || activeDevice?.deviceId != devId) return
        val saved = AppPreferences.getUsbEqProfile(context, addr)
        if (saved != null) {
            updateActiveUsbState(addr) { it.copy(eqProfile = saved, eqHardwareEditable = true) }
        } else if (dacOffset != null) {
            updateActiveUsbState(addr) {
                it.copy(
                    eqProfile = it.eqProfile.copy(preampDb = dacOffset),
                    eqHardwareEditable = true,
                )
            }
        }
    }

    private fun readEchoAAdcOffsetInternal(addr: String? = activeDevice?.let { usbAddressFor(it) }) {
        val req = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_READ
            this[2] = CMD_ADC_OFFSET
            this[3] = 0x01
        }
        if (!writeEchoAPacket(req)) return
        val rx = readEchoAPacket(expectedCmd = CMD_ADC_OFFSET) ?: return
        if (rx.size >= 6) {
            val db = (readShortLE(rx, 4) / 256f).coerceIn(-12f, 12f)
            logInfo("Echo-A Mic Gain -> ${"%.1f".format(db)} dB")
            updateActiveUsbState(addr) { it.copy(usbMicGainDb = db) }
        }
    }

    private fun readEchoAEncStatusInternal(addr: String? = activeDevice?.let { usbAddressFor(it) }) {
        val req = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_READ
            this[2] = CMD_ENC_MODE
            this[3] = 0x01
        }
        if (!writeEchoAPacket(req)) return
        val rx = readEchoAPacket(expectedCmd = CMD_ENC_MODE) ?: return
        if (rx.size >= 6) {
            val on = readShortLE(rx, 4) != 0
            logInfo("Echo-A Mic ENC -> ${if (on) "On" else "Off"}")
            updateActiveUsbState(addr) { it.copy(usbMicEncEnabled = on) }
        }
    }

    private fun readEchoAMonitorStatusInternal(addr: String? = activeDevice?.let { usbAddressFor(it) }) {
        val req = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_READ
            this[2] = CMD_MONITOR_STATUS
            this[3] = 0x01
        }
        if (!writeEchoAPacket(req)) return
        val rx = readEchoAPacket(expectedCmd = CMD_MONITOR_STATUS) ?: return
        if (rx.size >= 5) {
            val on = (rx[4].toInt() and 0xFF) == 1
            logInfo("Echo-A Mic Monitoring -> ${if (on) "On" else "Off"}")
            updateActiveUsbState(addr) { it.copy(usbMicMonitorEnabled = on) }
        }
    }

    private fun readEchoAFirmwareVersionInternal(addr: String? = activeDevice?.let { usbAddressFor(it) }) {
        val req = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_READ
            this[2] = CMD_FW_VERSION
            this[3] = 0x00
        }
        repeat(3) {
            if (!writeEchoAPacket(req)) return@repeat
            val rx = readEchoAPacket(expectedCmd = CMD_FW_VERSION, timeoutMs = 2000)
            if (rx != null && rx.size >= 7 && !(rx[4] == 0.toByte() && rx[5] == 0.toByte() && rx[6] == 0.toByte())) {
                val ver = String(rx, 4, 3, Charsets.US_ASCII)
                    .filter { it.isLetterOrDigit() || it == '.' || it == '-' }
                    .trim()
                if (ver.isNotEmpty()) {
                    logInfo("Echo-A FW version -> $ver")
                    updateActiveUsbState(addr) { it.copy(firmwareVersion = ver) }
                    return
                }
            }
        }
    }

    private fun readEchoADacWorkModeInternal(addr: String? = activeDevice?.let { usbAddressFor(it) }) {
        val req = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_READ
            this[2] = CMD_DAC_WORK_MODE
            this[3] = 0x01
        }
        if (!writeEchoAPacket(req)) return
        val rx = readEchoAPacket(expectedCmd = CMD_DAC_WORK_MODE) ?: return
        if (rx.size >= 6) {
            val v = readShortLE(rx, 4).coerceIn(0, 1)
            logInfo("Echo-A DAC Work Mode -> ${if (v == 1) "Class-AB" else "Class-H"} ($v)")
            updateActiveUsbState(addr) { it.copy(dacWorkMode = v) }
        }
    }

    private fun readEchoAOutputModeInternal(addr: String? = activeDevice?.let { usbAddressFor(it) }) {
        val req = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_READ
            this[2] = CMD_OUTPUT_MODE
            this[3] = 0x01
        }
        if (!writeEchoAPacket(req)) return
        val rx = readEchoAPacket(expectedCmd = CMD_OUTPUT_MODE) ?: return
        if (rx.size >= 6) {
            val v = readShortLE(rx, 4).coerceIn(0, 1)
            logInfo("Echo-A Output Mode -> ${if (v == 1) "High Gain" else "Low Gain"} ($v)")
            updateActiveUsbState(addr) { it.copy(usbOutputMode = v) }
        }
    }

    private fun readEchoAFilterModeInternal(addr: String? = activeDevice?.let { usbAddressFor(it) }) {
        val req = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_READ
            this[2] = CMD_FILTER_MODE
            this[3] = 0x01
        }
        if (!writeEchoAPacket(req)) return
        val rx = readEchoAPacket(expectedCmd = CMD_FILTER_MODE) ?: return
        if (rx.size >= 6) {
            val v = readShortLE(rx, 4).coerceIn(1, 5)
            logInfo("Echo-A Filter Mode -> ${DacFilterMode.fromWire(v)?.shortName ?: v}")
            updateActiveUsbState(addr) { it.copy(dacFilterIndex = v) }
        }
    }

    private fun readEchoAChannelBalanceInternal() {
        val leftSlider = readEchoASingleChannelSlider(channel = 0x00) ?: return
        val rightSlider = readEchoASingleChannelSlider(channel = 0x01) ?: return
        val correctedLeft = -leftSlider
        val correctedRight = -rightSlider
        val total = when {
            correctedLeft == 0 && correctedRight != 0 -> -correctedRight
            correctedRight == 0 && correctedLeft != 0 -> correctedLeft
            else -> 0
        }.coerceIn(-12, 12)
        logInfo("Echo-A Channel Balance -> $total (L=$leftSlider, R=$rightSlider)")
        updateActiveUsbState { it.copy(channelBalance = total) }
    }

    private fun readEchoASingleChannelSlider(channel: Byte): Int? {
        val req = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_READ
            this[2] = CMD_SOUND_TRACK
            this[3] = 0x04
            this[4] = channel
            this[5] = 0x00
        }
        if (!writeEchoAPacket(req)) return null
        val rx = readEchoAPacket(expectedCmd = CMD_SOUND_TRACK) ?: return null
        if (rx.size < 8) return null
        val raw = ((rx[6].toInt() and 0xFF) shl 8) or (rx[7].toInt() and 0xFF)
        return deviceValueToSlider(raw)
    }

    private fun readEchoADacOffsetInternal(): Float? {
        val req = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_READ
            this[2] = CMD_DAC_OFFSET
            this[3] = 0x01
        }
        if (!writeEchoAPacket(req)) return null
        val rx = readEchoAPacket(expectedCmd = CMD_DAC_OFFSET) ?: return null
        if (rx.size < 6) return null
        val db = (readShortLE(rx, 4) / 256f).coerceIn(-12f, 12f)
        logInfo("Echo-A Preamp Offset -> ${"%.1f".format(db)} dB")
        return db
    }

    private fun readEchoAEqTagInternal(addr: String? = activeDevice?.let { usbAddressFor(it) }) {
        val req = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_READ
            this[2] = CMD_EQ_DATA
            this[3] = 0x00
        }
        if (!writeEchoAPacket(req)) return
        val rx = readEchoAPacket(expectedCmd = CMD_EQ_DATA) ?: return
        if (rx.size > 36) {
            val tag = rx[36].toInt() and 0xFF
            logInfo("Echo-A EQ tag -> $tag")
            updateActiveUsbState(addr) { it.copy(currentEqPreset = tag) }
        }
    }

    private fun writeEchoAEqToRegistersInternal(profile: PeEqCodec.Profile): Boolean {
        val bands = profile.bands.take(32)
        if (bands.isEmpty()) return false
        for (i in bands.indices) {
            val rawBand = bands[i]
            val freq = rawBand.freq.coerceIn(20, 20000)
            val safeGain = if (rawBand.gainDb.isFinite()) rawBand.gainDb.coerceIn(-12f, 12f) else 0f
            val safeQ = if (rawBand.q.isFinite()) rawBand.q.coerceIn(0.2f, 12f) else 0.707f
            val band = rawBand.copy(freq = freq, gainDb = safeGain, q = safeQ)
            val biquad = PeEqCodec.encodeWalkPlayBiquad(band)
            val pkt = ByteArray(PACKET_SIZE)
            pkt[0] = FRAME_HEADER
            pkt[1] = DIR_WRITE
            pkt[2] = CMD_EQ_DATA
            pkt[3] = (biquad.size + 4).toByte()
            pkt[4] = 0x00
            pkt[5] = (i and 0xFF).toByte()
            pkt[6] = 0x00
            pkt[7] = 0x00
            biquad.copyInto(pkt, destinationOffset = 8)

            val gainQ8 = (safeGain * 256.0).roundToInt().coerceIn(-3072, 3072)
            val qQ8 = (safeQ * 256.0).roundToInt().coerceIn(25, 32767)
            val filterWire = PeEqCodec.walkPlayFilterWireCode(band.filterType)

            pkt[28] = (freq and 0xFF).toByte()
            pkt[29] = ((freq ushr 8) and 0xFF).toByte()
            pkt[30] = (qQ8 and 0xFF).toByte()
            pkt[31] = ((qQ8 ushr 8) and 0xFF).toByte()
            pkt[32] = (gainQ8 and 0xFF).toByte()
            pkt[33] = ((gainQ8 ushr 8) and 0xFF).toByte()
            pkt[34] = filterWire.toByte()
            pkt[35] = 0x00
            pkt[36] = 0x00

            if (!writeEchoAPacket(pkt)) return false
        }

        val safePreamp = if (profile.preampDb.isFinite()) profile.preampDb.coerceIn(-12f, 12f) else 0f
        val preampQ8 = (safePreamp * 256f).roundToInt().coerceIn(-3072, 3072)
        val offsetPkt = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_WRITE
            this[2] = CMD_DAC_OFFSET
            this[3] = 0x02
            this[4] = (preampQ8 and 0xFF).toByte()
            this[5] = ((preampQ8 ushr 8) and 0xFF).toByte()
        }
        if (!writeEchoAPacket(offsetPkt)) return false

        val regPkt = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_WRITE
            this[2] = CMD_UPDATE_EQ_REG
            this[3] = 0x04
            this[4] = 0x00
            this[5] = 0x00
            this[6] = 0xFF.toByte()
            this[7] = 0xFF.toByte()
        }
        val ok = writeEchoAPacket(regPkt)
        if (ok) {
            logInfo("TX Echo-A EQ (${bands.size} bands @ 96kHz, preamp=${"%.1f".format(profile.preampDb)}dB) -> register")
        }
        return ok
    }

    private fun saveEchoAEqToFlashInternal(): Boolean {
        val pkt = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_WRITE
            this[2] = CMD_SAVE_EQ_FLASH
            this[3] = 0x01
            this[4] = 0x00
        }
        val ok = writeEchoAPacket(pkt)
        if (ok) {
            logInfo("TX Echo-A SAVE_EQ_FLASH")
        }
        return ok
    }

    private fun sendEchoAChannelBalancePacket(channel: Byte, deviceVal: Int): Boolean {
        val pkt = byteArrayOf(
            FRAME_HEADER,
            DIR_WRITE,
            CMD_SOUND_TRACK,
            0x04,
            channel,
            0x00,
            ((deviceVal ushr 8) and 0xFF).toByte(),
            (deviceVal and 0xFF).toByte(),
        )
        return writeEchoAPacket(pkt)
    }

    // ────────────────────────── USB Interface Opening ──────────────────────────

    private fun openUsbForProduct(
        usbManager: UsbManager,
        device: UsbDevice,
        product: UsbAudioProduct,
    ): Boolean {
        val conn = usbManager.openDevice(device) ?: return false

        // Special case from official Moondrop APK (Lgg5.o): MD-QT-072 uses Vendor EP0 without claimInterface
        if (device.vendorId == DeviceProfiles.VID_MOONDROP && device.productId == DeviceProfiles.PID_SPV_VENDOR_EP0) {
            usbConnection = conn
            spvSession = SpvUsbProtocol.Session(
                connection = conn,
                transport = SpvUsbProtocol.Transport.VENDOR_EP0,
                hidInterfaceId = 0,
                inEndpoint = null,
                outEndpoint = null,
                isStillConnected = { isLinkActive() },
            )
            return true
        }

        // Comture uses Vendor EP0 controlTransfer (0x43/0xA0 & 0xC3/0xA1); optionally claim HID interface if present
        if (product.protocolFamily == UsbProtocolFamily.COMTURE) {
            val hid = findBestHidInterface(device)
            if (hid != null && conn.claimInterface(hid.intf, true)) {
                usbInterface = hid.intf
                inEndpoint = hid.inEp
                outEndpoint = hid.outEp
            }
            usbConnection = conn
            return true
        }

        // Synopsys Freeman3 uses HID controlTransfer on interface 3 (if HID) or the last HID interface
        if (product.protocolFamily == UsbProtocolFamily.SYNOPSYS) {
            val hidInterfaces = (0 until device.interfaceCount)
                .map { device.getInterface(it) }
                .filter { it.interfaceClass == UsbConstants.USB_CLASS_HID }
            val targetIntf = hidInterfaces.firstOrNull { it.id == 3 }
                ?: device.takeIf { it.interfaceCount > 3 }
                    ?.getInterface(3)
                    ?.takeIf { it.interfaceClass == UsbConstants.USB_CLASS_HID }
                ?: hidInterfaces.lastOrNull()
            if (targetIntf == null || !conn.claimInterface(targetIntf, true)) {
                conn.close()
                return false
            }
            usbInterface = targetIntf
            inEndpoint = null
            outEndpoint = null
            synopsysHidInterfaceIndex = targetIntf.id
            usbConnection = conn
            return true
        }

        // SPV / WalkPlay Echo-A / Jiu: claim best HID interface with interrupt IN/OUT endpoints
        val hid = findBestHidInterface(device)
        if (hid == null) {
            conn.close()
            return false
        }
        if (!conn.claimInterface(hid.intf, true)) {
            conn.close()
            return false
        }
        conn.setInterface(hid.intf)

        if (product.protocolFamily == UsbProtocolFamily.WALKPLAY_ECHO_A || product.protocolFamily == UsbProtocolFamily.JIU) {
            if (hid.inEp == null || hid.outEp == null) {
                conn.releaseInterface(hid.intf)
                conn.close()
                return false
            }
        }

        usbConnection = conn
        usbInterface = hid.intf
        inEndpoint = hid.inEp
        outEndpoint = hid.outEp

        if (product.protocolFamily == UsbProtocolFamily.SPV) {
            val transport = if (hid.inEp != null && hid.outEp != null) {
                SpvUsbProtocol.Transport.HID_INTERRUPT
            } else {
                SpvUsbProtocol.Transport.HID_CONTROL
            }
            spvSession = SpvUsbProtocol.Session(
                connection = conn,
                transport = transport,
                hidInterfaceId = hid.intf.id,
                inEndpoint = hid.inEp,
                outEndpoint = hid.outEp,
                isStillConnected = { isLinkActive() },
            )
        }
        return true
    }

    private data class HidCandidate(
        val intf: UsbInterface,
        val inEp: UsbEndpoint?,
        val outEp: UsbEndpoint?,
        val score: Int,
    )

    private fun findBestHidInterface(device: UsbDevice): HidCandidate? {
        val candidates = mutableListOf<HidCandidate>()
        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            if (intf.interfaceClass != UsbConstants.USB_CLASS_HID) continue
            var foundIn: UsbEndpoint? = null
            var foundOut: UsbEndpoint? = null
            for (e in 0 until intf.endpointCount) {
                val ep = intf.getEndpoint(e)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_INT) {
                    if (ep.direction == UsbConstants.USB_DIR_IN && foundIn == null) foundIn = ep
                    else if (ep.direction == UsbConstants.USB_DIR_OUT && foundOut == null) foundOut = ep
                }
            }
            // Prefer HID interfaces with both IN and OUT endpoints & 64-byte packets (app command interface)
            var score = 0
            if (foundIn != null && foundOut != null) score += 100
            else if (foundIn != null) score += 20
            if ((foundOut?.maxPacketSize ?: 0) >= 64) score += 30
            if ((foundIn?.maxPacketSize ?: 0) >= 64) score += 20
            candidates.add(HidCandidate(intf, foundIn, foundOut, score))
        }
        return candidates.maxByOrNull { it.score }
    }

    private fun closeInternal(expectedDeviceId: Int? = null) {
        synchronized(sessionLock) {
            if (expectedDeviceId != null && activeDevice?.deviceId != expectedDeviceId) return
            connected.set(false)
            activeDevice = null
            activeProduct = null
        }
        val conn = usbConnection
        val intf = usbInterface
        usbConnection = null
        usbInterface = null
        inEndpoint = null
        outEndpoint = null
        spvSession = null
        if (conn != null) {
            try {
                if (intf != null) conn.releaseInterface(intf)
            } catch (_: Throwable) {
            }
            try {
                conn.close()
            } catch (_: Throwable) {
            }
        }
    }

    private fun writeEchoAPacket(data: ByteArray, timeoutMs: Int = 1000): Boolean {
        if (!connected.get()) return false
        val conn = usbConnection ?: return false
        val ep = outEndpoint ?: return false
        val sent = conn.bulkTransfer(ep, data, data.size, timeoutMs)
        if (sent < 0) return false
        if (connected.get()) {
            try {
                Thread.sleep(50L)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
        return sent == data.size
    }

    private fun readEchoAPacket(expectedCmd: Byte, size: Int = PACKET_SIZE, timeoutMs: Int = 1000): ByteArray? {
        if (!connected.get()) return null
        val conn = usbConnection ?: return null
        val ep = inEndpoint ?: return null
        val buf = ByteArray(size)
        val read = conn.bulkTransfer(ep, buf, size, timeoutMs)
        if (read < 4) return null
        val pkt = if (read < size) buf.copyOf(read) else buf
        if (pkt[0] != FRAME_HEADER || pkt[2] != expectedCmd) return null
        return pkt
    }

    private fun readShortLE(bytes: ByteArray, offset: Int): Int {
        val raw = (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
        return if (raw >= 0x8000) raw - 0x10000 else raw
    }

    private fun sliderToDeviceValue(slider: Int): Int {
        val s = slider.coerceIn(-12, 12)
        return when {
            s < 0 -> (s * 512) and 0xFFFF
            s == 0 -> 0
            else -> when (s) {
                1 -> 0x104A
                2 -> 0x1054
                3 -> 0x105D
                4 -> 0x1066
                5 -> 0x1070
                6 -> 0x1079
                7 -> 0x1082
                8 -> 0x108C
                9 -> 0x1095
                10 -> 0x109E
                11 -> 0x10A8
                else -> 0x10B1
            }
        }
    }

    private fun deviceValueToSlider(raw: Int): Int {
        val u16 = raw and 0xFFFF
        return when (u16) {
            0x0000 -> 0
            0xFE00 -> -1
            0xFC00 -> -2
            0xFA00 -> -3
            0xF800 -> -4
            0xF600 -> -5
            0xF400 -> -6
            0xF200 -> -7
            0xF000 -> -8
            0xEE00 -> -9
            0xEC00 -> -10
            0xEA00 -> -11
            0xE800 -> -12
            0x104A -> 1
            0x1054 -> 2
            0x105D -> 3
            0x1066 -> 4
            0x1070 -> 5
            0x1079 -> 6
            0x1082 -> 7
            0x108C -> 8
            0x1095 -> 9
            0x109E -> 10
            0x10A8 -> 11
            0x10B1 -> 12
            else -> 0
        }
    }

    private fun logInfo(msg: String) {
        if (com.reiux.moonpair.BuildConfig.DEBUG) {
            Log.d(TAG, msg)
        }
        MoondropStateStore.log(msg)
    }
}
