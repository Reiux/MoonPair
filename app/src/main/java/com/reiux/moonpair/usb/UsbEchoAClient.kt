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
import android.media.AudioManager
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
import com.reiux.moonpair.bluetooth.UsbCapabilities
import com.reiux.moonpair.bluetooth.UsbGainStyle
import com.reiux.moonpair.bluetooth.UsbLedStyle
import com.reiux.moonpair.bluetooth.UsbProtocolFamily
import com.reiux.moonpair.network.DeviceArtworkCache
import com.reiux.moonpair.prefs.AppPreferences
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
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

    @Volatile
    private var effectiveUsbCaps: UsbCapabilities? = null

    /** Hardware-confirmed active EQ preset/mode slot, mutated only inside [ioExecutor]. */
    @Volatile
    private var hardwareActiveSlot: Int = 0

    private val initialStatusReady = AtomicBoolean(false)

    private val writeGeneration = AtomicLong(0L)

    private data class PendingPreviewRequest(
        val generation: Long,
        val deviceId: Int,
        val addr: String,
        val product: UsbAudioProduct,
        val profile: PeEqCodec.Profile,
        val targetBands: Int,
        val persistToCache: Boolean,
    )

    private val pendingPreview = AtomicReference<PendingPreviewRequest?>(null)
    private val previewDrainScheduled = AtomicBoolean(false)

    private val sessionLock = Any()

    private val permissionReceiverRegistered = AtomicBoolean(false)

    @Volatile
    private var pendingOpenDeviceId: Int = -1

    private val pendingCallbacks = ConcurrentHashMap<Int, (Boolean, String) -> Unit>()

    private val connected = AtomicBoolean(false)

    private data class ActiveUsbSession(
        val device: UsbDevice,
        val product: UsbAudioProduct,
        val caps: UsbCapabilities,
    )

    private fun snapshotActiveSession(): ActiveUsbSession? = synchronized(sessionLock) {
        val dev = activeDevice ?: return null
        val prod = activeProduct ?: return null
        val caps = effectiveUsbCaps ?: prod.capabilities
        ActiveUsbSession(dev, prod, caps)
    }

    private fun invalidateQueuedPreviews() {
        writeGeneration.incrementAndGet()
        pendingPreview.set(null)
    }

    /** True once the initial post-connect hardware status read has finished on [ioExecutor]. */
    fun isInitialStatusReady(): Boolean = connected.get() && initialStatusReady.get()

    fun ensureAppContext(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    fun usbAddressFor(device: UsbDevice): String =
        "USB:%04X:%04X:%d".format(device.vendorId, device.productId, device.deviceId)

    /** Stable, privacy-safe DAC key that persists across USB replugs and reboots. */
    fun stableDacKeyFor(device: UsbDevice, product: UsbAudioProduct? = DeviceProfiles.resolveUsbProduct(device)): String {
        val serial = try {
            device.serialNumber
        } catch (_: SecurityException) {
            null
        } catch (_: Throwable) {
            null
        }
        return UsbDacIdentity.stableKey(
            vendorId = device.vendorId,
            productId = device.productId,
            serialNumber = serial,
            modelFallback = product?.displayModel ?: device.productName.orEmpty(),
        )
    }

    fun currentStableDacKey(): String? {
        val dev = activeDevice ?: return null
        return stableDacKeyFor(dev, activeProduct)
    }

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
                    effectiveUsbCaps = product.capabilities
                    hardwareActiveSlot = 0
                    initialStatusReady.set(false)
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
            if (isLinkActive() && activeDevice?.deviceId == device.deviceId) {
                initialStatusReady.set(true)
            }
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
            initialStatusReady.set(false)
            invalidateQueuedPreviews()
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
        initialStatusReady.set(false)
        invalidateQueuedPreviews()
        ioExecutor.execute { closeInternal() }
    }

    // ────────────────────────── Unified Hardware Controls ──────────────────────────

    fun setDacWorkMode(mode: Int) {
        val clamped = mode.coerceIn(0, 1)
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsAmpMode) return
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(dacWorkMode = clamped) }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo USB DAC_WORK_MODE -> ${if (clamped == 1) "Class-AB" else "Class-H"}")
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsAmpMode) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        updateActiveUsbState(addr) { it.copy(dacWorkMode = clamped) }
        MoondropProtocolClient.syncExternalSurfaceRefresh()
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsAmpMode) return@execute
            when (cur.product.protocolFamily) {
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
                        logInfo("TX SPV DAC Mode -> ${if (clamped == 1) "Class-AB" else "Class-H"}")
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
        if (state.usbCapabilities.gainStyle != UsbGainStyle.TWO_STEP_LOW_HIGH) return
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbOutputMode = clamped) }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo USB OUTPUT_GAIN -> ${if (clamped == 1) "High Gain" else "Low Gain"}")
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (snap.caps.gainStyle != UsbGainStyle.TWO_STEP_LOW_HIGH) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        val previousMode = state.usbOutputMode
        updateActiveUsbState(addr) { it.copy(usbOutputMode = clamped) }
        MoondropProtocolClient.syncExternalSurfaceRefresh()
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || cur.caps.gainStyle != UsbGainStyle.TWO_STEP_LOW_HIGH) return@execute
            when (cur.product.protocolFamily) {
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
                    } else if (isLinkActive() && activeDevice?.deviceId == devId) {
                        updateActiveUsbState(addr) { it.copy(usbOutputMode = previousMode) }
                    }
                }
                UsbProtocolFamily.COMTURE -> {
                    val conn = usbConnection ?: return@execute
                    if (ComtureUsbProtocol.setGain(conn, clamped, isStillConnected = { connected.get() })) {
                        logInfo("TX Comture GAIN -> ${if (clamped == 1) "High Gain" else "Low Gain"}")
                        MoondropProtocolClient.syncExternalSurfaceRefresh()
                    } else if (isLinkActive() && activeDevice?.deviceId == devId) {
                        updateActiveUsbState(addr) { it.copy(usbOutputMode = previousMode) }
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
        if (state.usbCapabilities.gainStyle != UsbGainStyle.THREE_STEP_PRESET) return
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
        val snap = snapshotActiveSession() ?: return
        if (snap.caps.gainStyle != UsbGainStyle.THREE_STEP_PRESET) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        updateActiveUsbState(addr) { it.copy(usbPresetGain = clamped) }
        MoondropProtocolClient.syncExternalSurfaceRefresh()
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || cur.caps.gainStyle != UsbGainStyle.THREE_STEP_PRESET) return@execute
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
        if (!state.usbCapabilities.supportsDacFilter) return
        val name = DacFilterMode.fromWire(clamped)?.shortName ?: "Filter $clamped"
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(dacFilterIndex = clamped) }
            logInfo("Demo USB FILTER_MODE -> $name ($clamped)")
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsDacFilter) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        val previousFilter = state.dacFilterIndex
        updateActiveUsbState(addr) { it.copy(dacFilterIndex = clamped) }
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsDacFilter) return@execute
            when (cur.product.protocolFamily) {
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
                    } else if (isLinkActive() && activeDevice?.deviceId == devId) {
                        updateActiveUsbState(addr) { it.copy(dacFilterIndex = previousFilter) }
                    }
                }
                UsbProtocolFamily.COMTURE -> {
                    val conn = usbConnection ?: return@execute
                    if (ComtureUsbProtocol.setFilter(conn, clamped, isStillConnected = { connected.get() })) {
                        logInfo("TX Comture FILTER_MODE -> $name (wire=${clamped - 1})")
                    } else if (isLinkActive() && activeDevice?.deviceId == devId) {
                        updateActiveUsbState(addr) { it.copy(dacFilterIndex = previousFilter) }
                    }
                }
                UsbProtocolFamily.SPV -> {
                    val s = spvSession ?: return@execute
                    if (SpvUsbProtocol.setCs43131Filter(s, clamped)) {
                        logInfo("TX SPV DAC Filter -> $name ($clamped)")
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
        if (!state.usbCapabilities.supportsVolume) return
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbVolume = clamped) }
            logInfo("Demo Comture VOLUME -> $clamped%")
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsVolume) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        val previousVol = state.usbVolume
        updateActiveUsbState(addr) { it.copy(usbVolume = clamped) }
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsVolume) return@execute
            if (cur.product.protocolFamily == UsbProtocolFamily.COMTURE) {
                val conn = usbConnection ?: return@execute
                if (ComtureUsbProtocol.setVolume(conn, clamped, isStillConnected = { connected.get() })) {
                    logInfo("TX Comture VOLUME -> $clamped%")
                } else if (isLinkActive() && activeDevice?.deviceId == devId) {
                    updateActiveUsbState(addr) { it.copy(usbVolume = previousVol) }
                }
            }
        }
    }

    fun setUsbLedMode(mode: Int) {
        val state = MoondropStateStore.state.value
        val caps = state.usbCapabilities
        if (caps.ledStyle == UsbLedStyle.NONE) return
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
        val snap = snapshotActiveSession() ?: return
        if (snap.caps.ledStyle == UsbLedStyle.NONE) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        val previousLed = state.usbLedMode
        updateActiveUsbState(addr) { it.copy(usbLedMode = clamped) }
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || cur.caps.ledStyle == UsbLedStyle.NONE) return@execute
            when (cur.product.protocolFamily) {
                UsbProtocolFamily.COMTURE -> {
                    val conn = usbConnection ?: return@execute
                    if (ComtureUsbProtocol.setLedMode(conn, clamped, isStillConnected = { connected.get() })) {
                        logInfo("TX Comture LED -> ${ComtureLedMode.fromWire(clamped)?.shortLabel ?: clamped}")
                    } else if (isLinkActive() && activeDevice?.deviceId == devId) {
                        updateActiveUsbState(addr) { it.copy(usbLedMode = previousLed) }
                    }
                }
                UsbProtocolFamily.SPV -> {
                    val s = spvSession ?: return@execute
                    if (SpvUsbProtocol.setDacLedEnabled(s, clamped != 0)) {
                        logInfo("TX SPV DAC_LED -> ${if (clamped != 0) "On" else "Off"}")
                    } else if (isLinkActive() && activeDevice?.deviceId == devId) {
                        updateActiveUsbState(addr) { it.copy(usbLedMode = previousLed) }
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
        if (!state.usbCapabilities.supportsMicGain) return
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbMicGainDb = clamped) }
            logInfo("Demo USB MIC_GAIN -> ${"%.1f".format(clamped)} dB")
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsMicGain) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        updateActiveUsbState(addr) { it.copy(usbMicGainDb = clamped) }
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsMicGain) return@execute
            when (cur.product.protocolFamily) {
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
        if (!state.usbCapabilities.supportsMicEnc) return
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbMicEncEnabled = enabled) }
            logInfo("Demo Echo-A MIC_ENC -> ${if (enabled) "On" else "Off"}")
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsMicEnc) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        updateActiveUsbState(addr) { it.copy(usbMicEncEnabled = enabled) }
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsMicEnc || cur.product.protocolFamily != UsbProtocolFamily.WALKPLAY_ECHO_A) return@execute
            val pkt = ByteArray(PACKET_SIZE).apply {
                this[0] = FRAME_HEADER
                this[1] = DIR_WRITE
                this[2] = CMD_ENC_MODE
                this[3] = 0x01
                this[4] = if (enabled) 0x01 else 0x00
            }
            if (writeEchoAPacket(pkt)) {
                logInfo("TX Echo-A MIC_ENC -> ${if (enabled) "On" else "Off"}")
                readEchoAEncStatusInternal(addr)
            }
        }
    }

    fun setMicMonitorEnabled(enabled: Boolean) {
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsMicMonitor) return
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbMicMonitorEnabled = enabled) }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo Echo-A MIC_MONITOR -> ${if (enabled) "On" else "Off"}")
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsMicMonitor) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        updateActiveUsbState(addr) { it.copy(usbMicMonitorEnabled = enabled) }
        MoondropProtocolClient.syncExternalSurfaceRefresh()
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsMicMonitor || cur.product.protocolFamily != UsbProtocolFamily.WALKPLAY_ECHO_A) return@execute
            val pkt = ByteArray(PACKET_SIZE).apply {
                this[0] = FRAME_HEADER
                this[1] = DIR_WRITE
                this[2] = CMD_MONITOR_STATUS
                this[3] = 0x01
                this[4] = if (enabled) 0x01 else 0x00
            }
            if (writeEchoAPacket(pkt)) {
                logInfo("TX Echo-A MIC_MONITOR -> ${if (enabled) "On" else "Off"}")
                readEchoAMonitorStatusInternal(addr)
                MoondropProtocolClient.syncExternalSurfaceRefresh()
            }
        }
    }

    fun setEqPostGainEnabled(enabled: Boolean) {
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsEqPostGain) return
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbEqPostGainEnabled = enabled) }
            logInfo("Demo SPV EQ_POST_GAIN_SWITCH -> ${if (enabled) "On" else "Off"}")
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsEqPostGain) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        val previous = state.usbEqPostGainEnabled
        updateActiveUsbState(addr) { it.copy(usbEqPostGainEnabled = enabled) }
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsEqPostGain) return@execute
            val s = spvSession ?: return@execute
            if (SpvUsbProtocol.setEqPostGainEnabled(s, enabled)) {
                logInfo("TX SPV EQ_POST_GAIN_SWITCH -> ${if (enabled) "On" else "Off"}")
            } else if (isLinkActive() && activeDevice?.deviceId == devId) {
                updateActiveUsbState(addr) { it.copy(usbEqPostGainEnabled = previous) }
                logInfo("SPV EQ_POST_GAIN_SWITCH readback mismatch; reverted UI state")
            }
        }
    }

    fun setEqPostGainDb(db: Float) {
        val safeDb = if (db.isFinite()) db.coerceIn(0f, 15f) else 0f
        val clamped = (safeDb * 10f).roundToInt() / 10f
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsEqPostGain) return
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbEqPostGainDb = clamped) }
            logInfo("Demo SPV EQ_POST_GAIN -> +${"%.1f".format(clamped)} dB")
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsEqPostGain) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        val previous = state.usbEqPostGainDb
        updateActiveUsbState(addr) { it.copy(usbEqPostGainDb = clamped) }
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsEqPostGain) return@execute
            val s = spvSession ?: return@execute
            if (SpvUsbProtocol.setEqPostGainDb(s, clamped)) {
                logInfo("TX SPV EQ_POST_GAIN -> +${"%.1f".format(clamped)} dB")
            } else if (isLinkActive() && activeDevice?.deviceId == devId) {
                updateActiveUsbState(addr) { it.copy(usbEqPostGainDb = previous) }
                logInfo("SPV EQ_POST_GAIN readback mismatch; reverted UI state")
            }
        }
    }

    fun selectUsbEqPreset(presetId: Int, saveToFlash: Boolean = true) {
        val state = MoondropStateStore.state.value
        val maxSlot = (state.usbAvailableSlotCount.coerceIn(1, 8) - 1)
        val clamped = presetId.coerceIn(0, maxSlot)
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            if (!state.usbCapabilities.supportsHardwareEqPresets) return
            MoondropStateStore.update { it.copy(currentEqPreset = clamped) }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo USB EQ_PRESET -> $clamped")
            return
        }
        val ctx = appContext
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsHardwareEqPresets) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        invalidateQueuedPreviews()
        updateActiveUsbState(addr) { it.copy(currentEqPreset = clamped) }
        MoondropProtocolClient.syncExternalSurfaceRefresh()
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsHardwareEqPresets) return@execute
            val prod = cur.product
            val caps = cur.caps
            val persist = saveToFlash && caps.supportsFlashSave
            when (prod.protocolFamily) {
                UsbProtocolFamily.SPV -> {
                    val s = spvSession ?: return@execute
                    if (SpvUsbProtocol.selectEqPreset(s, clamped, saveToFlash = persist)) {
                        hardwareActiveSlot = clamped
                        logInfo("TX SPV SELECT_EQ_PRESET -> $clamped (saveToFlash=$persist)")
                        val readBack = SpvUsbProtocol.readPeqProfile(
                            session = s,
                            bandCount = prod.bandCount,
                            supportsPreGain = caps.supportsPreGain,
                        )
                        if (readBack != null && isLinkActive() && activeDevice?.deviceId == devId) {
                            if (ctx != null) {
                                AppPreferences.saveUsbEqProfile(ctx, addr, readBack)
                            }
                            updateActiveUsbState(addr) {
                                it.copy(
                                    currentEqPreset = clamped,
                                    eqProfile = readBack,
                                    eqHardwareEditable = true,
                                    eqStatusMessage = "Loaded Slot ${clamped + 1}",
                                )
                            }
                        }
                        MoondropProtocolClient.syncExternalSurfaceRefresh()
                    }
                }
                UsbProtocolFamily.SYNOPSYS -> {
                    val conn = usbConnection ?: return@execute
                    if (SynopsysUsbProtocol.switchEqMode(conn, synopsysHidInterfaceIndex, clamped, isStillConnected = { isLinkActive() })) {
                        hardwareActiveSlot = clamped
                        if (persist) {
                            SynopsysUsbProtocol.commitEqToFlash(conn, synopsysHidInterfaceIndex, isStillConnected = { isLinkActive() })
                        }
                        logInfo("TX Synopsys SWITCH_EQ_MODE -> $clamped (saveToFlash=$persist)")
                        if (clamped == 0) {
                            // Mode 0 is the only writable custom PEQ slot on Freeman3; CMD 0x1DD always reads Mode 0.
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
                                        currentEqPreset = 0,
                                        eqProfile = readBack,
                                        eqHardwareEditable = true,
                                        usbHardwareEqBypassed = false,
                                        eqStatusMessage = "Loaded Custom slot",
                                    )
                                }
                            }
                        } else if (isLinkActive() && activeDevice?.deviceId == devId) {
                            updateActiveUsbState(addr) {
                                it.copy(
                                    currentEqPreset = clamped,
                                    eqHardwareEditable = true,
                                    usbHardwareEqBypassed = false,
                                    eqStatusMessage = "Factory Preset ${clamped + 1} active",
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
        if (!state.usbCapabilities.supportsFactoryReset) {
            mainHandler.post {
                onResult?.invoke(false, lctx?.getString(com.reiux.moonpair.R.string.fb_factory_reset_failed) ?: "Factory reset unsupported on this device")
            }
            return
        }
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            logInfo("Demo SPV FACTORY_RESET")
            mainHandler.post {
                onResult?.invoke(true, lctx?.getString(com.reiux.moonpair.R.string.fb_demo_reset_done) ?: "Demo factory reset complete")
            }
            return
        }
        invalidateQueuedPreviews()
        ioExecutor.execute {
            val cur = snapshotActiveSession()
            val s = spvSession
            if (!isLinkActive() || cur == null || cur.product.protocolFamily != UsbProtocolFamily.SPV || !cur.caps.supportsFactoryReset || s == null) {
                mainHandler.post {
                    onResult?.invoke(false, lctx?.getString(com.reiux.moonpair.R.string.fb_spv_not_connected) ?: "SPV USB device not connected")
                }
                return@execute
            }
            val ok = SpvUsbProtocol.factoryReset(s)
            logInfo(if (ok) "TX SPV FACTORY_RESET OK" else "TX SPV FACTORY_RESET failed")
            if (ok) {
                val ctx = appContext
                if (ctx != null) {
                    AppPreferences.clearUsbEqProfile(ctx, usbAddressFor(cur.device))
                    queryAllStatusInternal(ctx, usbAddressFor(cur.device), cur.product, cur.device.deviceId)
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
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsChannelBalance) return
        val clamped = balance.coerceIn(-12, 12)
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(channelBalance = clamped) }
            logInfo("Demo USB BALANCE -> $clamped")
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsChannelBalance) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        updateActiveUsbState(addr) { it.copy(channelBalance = clamped) }
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsChannelBalance || cur.product.protocolFamily != UsbProtocolFamily.WALKPLAY_ECHO_A) return@execute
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

    private fun captureFactoryVaultIfAbsentInternal(
        ctx: Context?,
        dev: UsbDevice,
        prod: UsbAudioProduct,
        caps: UsbCapabilities,
        targetSlot: Int,
    ): Boolean {
        if (ctx == null) return false
        // On Synopsys Freeman3, Mode 0 is the only writable custom slot; never vault factory modes 1..7.
        if (prod.protocolFamily == UsbProtocolFamily.SYNOPSYS && targetSlot != 0) return false
        val dacKey = stableDacKeyFor(dev, prod)
        if (AppPreferences.hasUsbFactoryVaultEntry(dacKey, targetSlot)) return true
        val existingHw = when (prod.protocolFamily) {
            UsbProtocolFamily.SPV -> spvSession?.let {
                SpvUsbProtocol.readPeqProfile(it, caps.bandCount, caps.supportsPreGain)
            }
            UsbProtocolFamily.SYNOPSYS -> usbConnection?.let {
                SynopsysUsbProtocol.readEqProfileFromFlash(
                    it,
                    synopsysHidInterfaceIndex,
                    caps.bandCount,
                    isStillConnected = { isLinkActive() },
                )
            }
            UsbProtocolFamily.JIU -> {
                val c = usbConnection
                val iEp = inEndpoint
                val oEp = outEndpoint
                if (c != null && iEp != null && oEp != null) {
                    JiuUsbProtocol.readEqProfile(c, iEp, oEp, isStillConnected = { connected.get() })
                } else {
                    null
                }
            }
            else -> null
        }
        if (existingHw != null) {
            AppPreferences.captureUsbFactoryVaultIfAbsent(ctx, dacKey, targetSlot, existingHw)
            logInfo("Vaulted factory Slot ${targetSlot + 1} for ${prod.displayModel} before first flash write")
            return true
        }
        return false
    }

    fun previewEqProfile(profile: PeEqCodec.Profile, persistToCache: Boolean = true) {
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsHardwareEq) return
        val snap = snapshotActiveSession()
        val targetBands = if (state.isSimulatedDevice) {
            state.maxBandCount.coerceAtLeast(5)
        } else {
            snap?.caps?.bandCount?.takeIf { it > 0 } ?: state.maxBandCount.coerceAtLeast(5)
        }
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
        if (snap == null || !snap.caps.supportsHardwareEq) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        // Single-slot latest-wins preview coalescer: drops stale intermediate slider frames and
        // automatically cancels if applyEqProfile / selectUsbEqPreset / reset / disconnect occurs.
        val req = PendingPreviewRequest(
            generation = writeGeneration.get(),
            deviceId = devId,
            addr = addr,
            product = snap.product,
            profile = fitted,
            targetBands = targetBands,
            persistToCache = persistToCache,
        )
        pendingPreview.set(req)
        if (previewDrainScheduled.compareAndSet(false, true)) {
            ioExecutor.execute { drainPendingPreviewsInternal() }
        }
    }

    private fun drainPendingPreviewsInternal() {
        val ctx = appContext
        while (true) {
            val req = pendingPreview.getAndSet(null)
            if (req == null) {
                previewDrainScheduled.set(false)
                if (pendingPreview.get() == null) break
                if (!previewDrainScheduled.compareAndSet(false, true)) break
                continue
            }
            if (req.generation != writeGeneration.get()) continue
            val cur = snapshotActiveSession() ?: continue
            if (!isLinkActive() || cur.device.deviceId != req.deviceId || !cur.caps.supportsHardwareEq) continue
            val prod = cur.product
            val caps = cur.caps
            val activeSlot = if (prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) 0 else hardwareActiveSlot.coerceIn(0, 7)
            captureFactoryVaultIfAbsentInternal(ctx, cur.device, prod, caps, activeSlot)

            val ok = when (prod.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> writeEchoAEqToRegistersInternal(req.profile)
                UsbProtocolFamily.SPV -> spvSession?.let {
                    SpvUsbProtocol.writePeqToRegisters(
                        session = it,
                        profile = req.profile,
                        supportsPreGain = caps.supportsPreGain,
                        writeMode = caps.spvPeqWriteMode,
                    )
                } == true
                UsbProtocolFamily.JIU -> {
                    val conn = usbConnection
                    val outEp = outEndpoint
                    conn != null && outEp != null &&
                        JiuUsbProtocol.writeEqProfile(conn, outEp, req.profile, isStillConnected = { connected.get() })
                }
                UsbProtocolFamily.SYNOPSYS -> {
                    usbConnection?.let {
                        SynopsysUsbProtocol.writeEqLive(
                            it,
                            synopsysHidInterfaceIndex,
                            req.profile,
                            req.targetBands,
                            isStillConnected = { isLinkActive() },
                        )
                    } == true
                }
                UsbProtocolFamily.COMTURE -> false
            }
            if (ok && req.generation == writeGeneration.get() && isLinkActive() && activeDevice?.deviceId == req.deviceId) {
                updateActiveUsbState(req.addr) {
                    it.copy(
                        eqProfile = req.profile,
                        usbHardwareEqBypassed = if (prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) false else it.usbHardwareEqBypassed,
                    )
                }
                if (req.persistToCache && ctx != null) {
                    AppPreferences.saveUsbEqProfile(ctx, req.addr, req.profile)
                }
            }
        }
    }

    fun setSynopsysEqEnabled(enabled: Boolean) {
        val state = MoondropStateStore.state.value
        if (!state.isUsbDevice || state.usbCapabilities.protocolFamily != UsbProtocolFamily.SYNOPSYS) return
        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            MoondropStateStore.update { it.copy(usbHardwareEqBypassed = !enabled) }
            return
        }
        val snap = snapshotActiveSession() ?: return
        if (snap.product.protocolFamily != UsbProtocolFamily.SYNOPSYS || !snap.caps.supportsHardwareEq) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        val activeProfile = state.eqProfile
        invalidateQueuedPreviews()
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || cur.product.protocolFamily != UsbProtocolFamily.SYNOPSYS) return@execute
            val conn = usbConnection ?: return@execute
            val targetBands = cur.caps.bandCount.coerceAtLeast(5)
            // Emulate bypass safely via RAM-only flat 0 dB biquads instead of sending unverified
            // CMD 0xBC w0=0; re-enable restores active profile into RAM via 0xBC(1) -> 0xBB(0) -> 0xBE.
            val ramProfile = if (enabled) activeProfile else PeEqCodec.defaultPreviewProfile(targetBands)
            if (SynopsysUsbProtocol.writeEqLive(conn, synopsysHidInterfaceIndex, ramProfile, targetBands, isStillConnected = { isLinkActive() })) {
                updateActiveUsbState(addr) { it.copy(usbHardwareEqBypassed = !enabled) }
                logInfo("Synopsys HW EQ ${if (enabled) "enabled" else "bypassed (RAM flat 0 dB)"}")
            }
        }
    }

    fun applyEqProfile(profile: PeEqCodec.Profile) {
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsHardwareEq) return
        val snap = snapshotActiveSession()
        val targetBands = if (state.isSimulatedDevice) {
            state.maxBandCount.coerceAtLeast(5)
        } else {
            snap?.caps?.bandCount?.takeIf { it > 0 } ?: state.maxBandCount.coerceAtLeast(5)
        }
        val fitted = PeEqCodec.fitBandCount(profile, targetBands)
        val shortName = state.deviceName.replace("MOONDROP ", "", ignoreCase = true).trim()

        if (BuildConfig.DEBUG && state.isSimulatedDevice && state.isUsbDevice) {
            appContext?.let { AppPreferences.saveUsbEqProfile(it, state.macAddress, fitted) }
            MoondropStateStore.update {
                it.copy(
                    eqProfile = fitted,
                    eqHardwareEditable = true,
                    eqStatusMessage = "Demo · ${fitted.bands.size}-band EQ saved to $shortName",
                )
            }
            MoondropProtocolClient.syncExternalSurfaceRefresh()
            logInfo("Demo USB APPLY_EQ (${fitted.bands.size} bands) -> $shortName")
            return
        }
        val ctx = appContext
        if (snap == null || !snap.caps.supportsHardwareEq) {
            MoondropStateStore.updateForDevice(state.macAddress) {
                if (it.isUsbDevice) it.copy(eqStatusMessage = "Connect $shortName over USB-C first") else it
            }
            return
        }
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        val willFlash = snap.caps.supportsFlashSave
        invalidateQueuedPreviews()
        updateActiveUsbState(addr) {
            it.copy(
                eqProfile = fitted,
                eqStatusMessage = if (willFlash) {
                    "Saving ${fitted.bands.size}-band EQ to $shortName…"
                } else {
                    "Applying ${fitted.bands.size}-band temporary EQ to $shortName…"
                },
            )
        }
        ioExecutor.execute {
            val cur = snapshotActiveSession()
            if (!isLinkActive() || cur == null || cur.device.deviceId != devId || !cur.caps.supportsHardwareEq) {
                updateActiveUsbState(addr) { it.copy(eqStatusMessage = "Connect $shortName over USB-C first") }
                return@execute
            }
            val prod = cur.product
            val caps = cur.caps
            val canFlash = caps.supportsFlashSave
            val activeSlot = if (prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) 0 else hardwareActiveSlot.coerceIn(0, 7)
            captureFactoryVaultIfAbsentInternal(ctx, cur.device, prod, caps, activeSlot)

            val ok = when (prod.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> {
                    writeEchoAEqToRegistersInternal(fitted) && (!canFlash || saveEchoAEqToFlashInternal())
                }
                UsbProtocolFamily.SPV -> {
                    val s = spvSession
                    s != null &&
                        SpvUsbProtocol.writePeqToRegisters(
                            session = s,
                            profile = fitted,
                            supportsPreGain = caps.supportsPreGain,
                            writeMode = caps.spvPeqWriteMode,
                        ) &&
                        (!canFlash || SpvUsbProtocol.savePeqToFlash(s, saveDacAdc = caps.supportsPreGain))
                }
                UsbProtocolFamily.JIU -> {
                    val conn = usbConnection
                    val outEp = outEndpoint
                    conn != null && outEp != null &&
                        JiuUsbProtocol.writeEqProfile(conn, outEp, fitted, isStillConnected = { connected.get() }) &&
                        (!canFlash || JiuUsbProtocol.saveRegistersToFlash(conn, outEp, isStillConnected = { connected.get() }))
                }
                UsbProtocolFamily.SYNOPSYS -> {
                    val conn = usbConnection
                    if (conn == null) {
                        false
                    } else {
                        // Freeman3 Mode 0 is the only writable custom slot; switch before saving to flash.
                        val modeReady = if (hardwareActiveSlot != 0) {
                            SynopsysUsbProtocol.switchEqMode(conn, synopsysHidInterfaceIndex, 0, isStillConnected = { isLinkActive() })
                                .also { switched -> if (switched) hardwareActiveSlot = 0 }
                        } else {
                            true
                        }
                        modeReady &&
                            SynopsysUsbProtocol.writeEqLive(
                                conn,
                                synopsysHidInterfaceIndex,
                                fitted,
                                targetBands,
                                isStillConnected = { isLinkActive() },
                            ) &&
                            (!canFlash || SynopsysUsbProtocol.saveEqToFlash(
                                conn,
                                synopsysHidInterfaceIndex,
                                fitted,
                                targetBands,
                                isStillConnected = { isLinkActive() },
                            ))
                    }
                }
                UsbProtocolFamily.COMTURE -> false
            }
            if (!isLinkActive() || activeDevice?.deviceId != devId) return@execute
            if (ok && ctx != null) {
                AppPreferences.saveUsbEqProfile(ctx, addr, fitted)
                logInfo("TX ${prod.protocolFamily.name} APPLY_EQ (${fitted.bands.size} bands) -> ${if (canFlash) "flash" else "RAM"} OK")
            }
            updateActiveUsbState(addr) {
                it.copy(
                    currentEqPreset = if (ok && prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) 0 else it.currentEqPreset,
                    eqProfile = fitted,
                    eqHardwareEditable = true,
                    usbHardwareEqBypassed = if (ok && prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) false else it.usbHardwareEqBypassed,
                    eqStatusMessage = if (ok) {
                        if (canFlash) {
                            "${fitted.bands.size}-band EQ saved to $shortName"
                        } else {
                            "${fitted.bands.size}-band EQ applied temporarily"
                        }
                    } else {
                        "Couldn't save EQ — reconnect $shortName and try again"
                    },
                )
            }
            if (ok) {
                MoondropProtocolClient.syncExternalSurfaceRefresh()
            }
        }
    }

    /** Restores a vaulted factory USB DSP slot, selecting [slotIndex] on hardware first before writing. */
    fun restoreFactorySlot(slotIndex: Int) {
        val ctx = appContext ?: return
        val snap = snapshotActiveSession() ?: return
        if (!snap.caps.supportsHardwareEq) return
        val targetSlot = if (snap.product.protocolFamily == UsbProtocolFamily.SYNOPSYS) 0 else slotIndex.coerceIn(0, 7)
        val dacKey = stableDacKeyFor(snap.device, snap.product)
        val entry = AppPreferences.getUsbFactoryVaultEntry(dacKey, targetSlot) ?: return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        val targetBands = snap.caps.bandCount.coerceAtLeast(5)
        val fitted = PeEqCodec.fitBandCount(entry.profile, targetBands)
        invalidateQueuedPreviews()
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsHardwareEq) return@execute
            val prod = cur.product
            val caps = cur.caps
            val slotReady = when {
                !caps.supportsHardwareEqPresets -> true
                hardwareActiveSlot == targetSlot -> true
                prod.protocolFamily == UsbProtocolFamily.SPV -> {
                    val s = spvSession ?: return@execute
                    SpvUsbProtocol.selectEqPreset(s, targetSlot, saveToFlash = false).also { ok ->
                        if (ok) hardwareActiveSlot = targetSlot
                    }
                }
                prod.protocolFamily == UsbProtocolFamily.SYNOPSYS -> {
                    val conn = usbConnection ?: return@execute
                    SynopsysUsbProtocol.switchEqMode(conn, synopsysHidInterfaceIndex, 0, isStillConnected = { isLinkActive() }).also { ok ->
                        if (ok) hardwareActiveSlot = 0
                    }
                }
                else -> true
            }
            if (!slotReady) {
                logInfo("Factory slot restore aborted: failed to select Slot ${targetSlot + 1}")
                return@execute
            }
            val canFlash = caps.supportsFlashSave
            val ok = when (prod.protocolFamily) {
                UsbProtocolFamily.SPV -> {
                    val s = spvSession
                    s != null &&
                        SpvUsbProtocol.writePeqToRegisters(s, fitted, caps.supportsPreGain, caps.spvPeqWriteMode) &&
                        (!canFlash || SpvUsbProtocol.savePeqToFlash(s, saveDacAdc = caps.supportsPreGain))
                }
                UsbProtocolFamily.JIU -> {
                    val conn = usbConnection
                    val outEp = outEndpoint
                    conn != null && outEp != null &&
                        JiuUsbProtocol.writeEqProfile(conn, outEp, fitted, isStillConnected = { connected.get() }) &&
                        (!canFlash || JiuUsbProtocol.saveRegistersToFlash(conn, outEp, isStillConnected = { connected.get() }))
                }
                UsbProtocolFamily.SYNOPSYS -> {
                    val conn = usbConnection
                    conn != null &&
                        SynopsysUsbProtocol.writeEqLive(conn, synopsysHidInterfaceIndex, fitted, targetBands, isStillConnected = { isLinkActive() }) &&
                        (!canFlash || SynopsysUsbProtocol.saveEqToFlash(conn, synopsysHidInterfaceIndex, fitted, targetBands, isStillConnected = { isLinkActive() }))
                }
                else -> false
            }
            if (ok && isLinkActive() && activeDevice?.deviceId == devId) {
                AppPreferences.saveUsbEqProfile(ctx, addr, fitted)
                updateActiveUsbState(addr) {
                    it.copy(
                        currentEqPreset = targetSlot,
                        eqProfile = fitted,
                        usbHardwareEqBypassed = if (prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) false else it.usbHardwareEqBypassed,
                        eqStatusMessage = "Restored factory backup to Slot ${targetSlot + 1}",
                    )
                }
                logInfo("Restored factory vault Slot ${targetSlot + 1} for ${prod.displayModel}")
                MoondropProtocolClient.syncExternalSurfaceRefresh()
            }
        }
    }

    @Volatile
    private var lastAutoAppliedRigDevId: Int = -1

    /**
     * Applies a Multi-IEM "Gear Rack" virtual rig atomically on [ioExecutor]:
     * 1. Enforces pinned DAC affinity (`rig.appliesToDac(dacKey)`)
     * 2. Downward-only safe volume cap FIRST (Android STREAM_MUSIC or Comture HW volume)
     * 3. Capability-filtered DAC overrides (Filter, Gain, Amp, Mic)
     * 4. Live RAM PEQ preview (`persistToCache = false`, zero flash wear) or linked HW slot
     */
    fun applyIemRig(context: Context, rig: IemRigProfile) {
        val state = MoondropStateStore.state.value
        if (!state.isUsbDevice || !state.isConnected) return
        val dacKey = currentStableDacKey() ?: state.macAddress
        if (!rig.appliesToDac(dacKey)) return

        val snap = snapshotActiveSession()
        val caps = snap?.caps ?: state.usbCapabilities
        val audioMgr = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val curMediaPct = audioMgr?.let { am ->
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            RigSwitchPlanner.percentForMediaIndex(curVol, maxVol)
        }
        val plan = RigSwitchPlanner.planSwitch(
            rig = rig,
            caps = caps,
            savedPresets = AppPreferences.settings.value.savedEqPresets,
            currentHardwareVolPct = state.usbVolume,
            currentMediaVolPct = curMediaPct,
        )

        // Android media stream downward cap runs immediately before any USB gain/EQ step
        if (plan.volumeCapTarget == VolumeCapTarget.ANDROID_MEDIA_STREAM) {
            val targetPct = plan.targetVolumePct
            if (targetPct != null && audioMgr != null) {
                val maxVol = audioMgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val targetIdx = RigSwitchPlanner.mediaIndexForPercentCap(targetPct, maxVol)
                val curIdx = audioMgr.getStreamVolume(AudioManager.STREAM_MUSIC)
                if (curIdx > targetIdx) {
                    try {
                        audioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, targetIdx, 0)
                    } catch (_: SecurityException) {
                    }
                }
            }
        }

        if (BuildConfig.DEBUG && state.isSimulatedDevice) {
            if (plan.volumeCapTarget == VolumeCapTarget.HARDWARE_COMTURE) {
                plan.targetVolumePct?.let { setUsbVolume(it) }
            }
            plan.dacFilterIndex?.let { setFilterMode(it) }
            plan.twoStepOutputMode?.let { setOutputMode(it) }
            plan.threeStepPresetGain?.let { setSpvPresetGain(it) }
            plan.ampMode?.let { setDacWorkMode(it) }
            plan.micEncEnabled?.let { setMicEncEnabled(it) }
            plan.micMonitorEnabled?.let { setMicMonitorEnabled(it) }
            val peq = plan.ramPeqPreset
            if (peq != null) {
                val adapted = com.reiux.moonpair.bluetooth.SquiglinkEqParser.adaptProfileToBandCount(
                    PeEqCodec.Profile(peq.preampDb, peq.bands),
                    caps.bandCount.coerceAtLeast(5),
                )
                previewEqProfile(adapted, persistToCache = false)
            } else {
                plan.hardwareSlotIndex?.let { selectUsbEqPreset(it, saveToFlash = false) }
            }
            AppPreferences.setActiveRigForDac(context, dacKey, rig.id)
            logInfo("Applied IEM Rig '${rig.name}' on $dacKey")
            return
        }

        if (snap == null) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        val maxSlot = (state.usbAvailableSlotCount.coerceIn(1, 8) - 1)
        invalidateQueuedPreviews()

        // Execute the entire USB rig sequence atomically in one ioExecutor task so concurrent
        // tiles or monitors cannot interleave volume, gain, filter, and PEQ writes.
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId) return@execute
            val prod = cur.product
            val liveCaps = cur.caps

            if (plan.volumeCapTarget == VolumeCapTarget.HARDWARE_COMTURE && liveCaps.supportsVolume) {
                val targetVol = plan.targetVolumePct?.coerceIn(0, 100)
                val conn = usbConnection
                if (targetVol != null && conn != null && prod.protocolFamily == UsbProtocolFamily.COMTURE) {
                    if (ComtureUsbProtocol.setVolume(conn, targetVol, isStillConnected = { connected.get() })) {
                        updateActiveUsbState(addr) { it.copy(usbVolume = targetVol) }
                    }
                }
            }

            plan.dacFilterIndex?.takeIf { liveCaps.supportsDacFilter && it in 1..5 }?.let { filterCode ->
                val ok = when (prod.protocolFamily) {
                    UsbProtocolFamily.COMTURE -> usbConnection?.let {
                        ComtureUsbProtocol.setFilter(it, filterCode, isStillConnected = { connected.get() })
                    } == true
                    UsbProtocolFamily.SPV -> spvSession?.let {
                        SpvUsbProtocol.setCs43131Filter(it, filterCode)
                    } == true
                    else -> false
                }
                if (ok) updateActiveUsbState(addr) { it.copy(dacFilterIndex = filterCode) }
            }

            plan.twoStepOutputMode?.takeIf { liveCaps.gainStyle == UsbGainStyle.TWO_STEP_LOW_HIGH }?.let { g ->
                val clamped = g.coerceIn(0, 1)
                if (prod.protocolFamily == UsbProtocolFamily.COMTURE) {
                    val conn = usbConnection
                    if (conn != null && ComtureUsbProtocol.setGain(conn, clamped, isStillConnected = { connected.get() })) {
                        updateActiveUsbState(addr) { it.copy(usbOutputMode = clamped) }
                    }
                }
            }

            plan.threeStepPresetGain?.takeIf { liveCaps.gainStyle == UsbGainStyle.THREE_STEP_PRESET }?.let { g ->
                val clamped = g.coerceIn(0, 2)
                spvSession?.let { s ->
                    if (SpvUsbProtocol.setPresetGain(s, clamped)) {
                        updateActiveUsbState(addr) { it.copy(usbPresetGain = clamped) }
                    }
                }
            }

            plan.ampMode?.takeIf { liveCaps.supportsAmpMode }?.let { m ->
                val clamped = m.coerceIn(0, 1)
                spvSession?.let { s ->
                    if (SpvUsbProtocol.setCs43131WorkMode(s, clamped)) {
                        updateActiveUsbState(addr) { it.copy(dacWorkMode = clamped) }
                    }
                }
            }

            plan.micEncEnabled?.takeIf { liveCaps.supportsMicEnc && prod.protocolFamily == UsbProtocolFamily.WALKPLAY_ECHO_A }?.let { en ->
                val pkt = ByteArray(PACKET_SIZE).apply {
                    this[0] = FRAME_HEADER; this[1] = DIR_WRITE; this[2] = CMD_ENC_MODE
                    this[3] = 0x01; this[4] = if (en) 0x01 else 0x00
                }
                if (writeEchoAPacket(pkt)) updateActiveUsbState(addr) { it.copy(usbMicEncEnabled = en) }
            }

            plan.micMonitorEnabled?.takeIf { liveCaps.supportsMicMonitor && prod.protocolFamily == UsbProtocolFamily.WALKPLAY_ECHO_A }?.let { en ->
                val pkt = ByteArray(PACKET_SIZE).apply {
                    this[0] = FRAME_HEADER; this[1] = DIR_WRITE; this[2] = CMD_MONITOR_STATUS
                    this[3] = 0x01; this[4] = if (en) 0x01 else 0x00
                }
                if (writeEchoAPacket(pkt)) updateActiveUsbState(addr) { it.copy(usbMicMonitorEnabled = en) }
            }

            val peq = plan.ramPeqPreset
            if (peq != null && liveCaps.supportsHardwareEq) {
                val targetBands = liveCaps.bandCount.coerceAtLeast(5)
                val adapted = com.reiux.moonpair.bluetooth.SquiglinkEqParser.adaptProfileToBandCount(
                    PeEqCodec.Profile(peq.preampDb, peq.bands),
                    targetBands,
                )
                val fitted = PeEqCodec.fitBandCount(adapted, targetBands)
                val activeSlot = if (prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) 0 else hardwareActiveSlot.coerceIn(0, 7)
                captureFactoryVaultIfAbsentInternal(appContext, cur.device, prod, liveCaps, activeSlot)
                val ok = when (prod.protocolFamily) {
                    UsbProtocolFamily.WALKPLAY_ECHO_A -> writeEchoAEqToRegistersInternal(fitted)
                    UsbProtocolFamily.SPV -> spvSession?.let {
                        SpvUsbProtocol.writePeqToRegisters(it, fitted, liveCaps.supportsPreGain, liveCaps.spvPeqWriteMode)
                    } == true
                    UsbProtocolFamily.JIU -> {
                        val conn = usbConnection; val outEp = outEndpoint
                        conn != null && outEp != null && JiuUsbProtocol.writeEqProfile(conn, outEp, fitted, isStillConnected = { connected.get() })
                    }
                    UsbProtocolFamily.SYNOPSYS -> usbConnection?.let {
                        SynopsysUsbProtocol.writeEqLive(it, synopsysHidInterfaceIndex, fitted, targetBands, isStillConnected = { isLinkActive() })
                    } == true
                    UsbProtocolFamily.COMTURE -> false
                }
                if (ok && isLinkActive() && activeDevice?.deviceId == devId) {
                    updateActiveUsbState(addr) {
                        it.copy(
                            eqProfile = fitted,
                            usbHardwareEqBypassed = if (prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) false else it.usbHardwareEqBypassed,
                        )
                    }
                }
            } else {
                val slot = plan.hardwareSlotIndex?.takeIf { liveCaps.supportsHardwareEqPresets && it in 0..maxSlot }
                if (slot != null) {
                    when (prod.protocolFamily) {
                        UsbProtocolFamily.SPV -> spvSession?.let { s ->
                            if (SpvUsbProtocol.selectEqPreset(s, slot, saveToFlash = false)) {
                                hardwareActiveSlot = slot
                                updateActiveUsbState(addr) { it.copy(currentEqPreset = slot) }
                            }
                        }
                        UsbProtocolFamily.SYNOPSYS -> usbConnection?.let { conn ->
                            if (SynopsysUsbProtocol.switchEqMode(conn, synopsysHidInterfaceIndex, slot, isStillConnected = { isLinkActive() })) {
                                hardwareActiveSlot = slot
                                updateActiveUsbState(addr) { it.copy(currentEqPreset = slot, usbHardwareEqBypassed = false) }
                            }
                        }
                        else -> Unit
                    }
                }
            }

            AppPreferences.setActiveRigForDac(context, dacKey, rig.id)
            logInfo("Applied IEM Rig '${rig.name}' on $dacKey")
            MoondropProtocolClient.syncExternalSurfaceRefresh()
        }
    }

    /**
     * Safe no-op: probing out-of-range hardware slots 5..8 (`4..7`) requires sending live
     * preset-switch commands that clobber unsaved RAM PEQ and can load uninitialized slots on
     * 4-slot firmwares. Keeps the device's verified default slot count intact.
     */
    fun probeExtendedSlots() {
        val state = MoondropStateStore.state.value
        if (!state.isUsbDevice || !state.usbCapabilities.supportsHardwareEqPresets) return
        val safeSlots = state.usbAvailableSlotCount.coerceIn(1, 4)
        logInfo("Extended slot probe skipped for hardware safety (keeping $safeSlots verified slots)")
    }

    fun resetEqToHardwareDefault() {
        val state = MoondropStateStore.state.value
        if (!state.usbCapabilities.supportsHardwareEq) return
        val snap = snapshotActiveSession()
        val count = if (state.isSimulatedDevice) {
            state.maxBandCount.coerceAtLeast(5)
        } else {
            snap?.caps?.bandCount?.takeIf { it > 0 } ?: state.maxBandCount.coerceAtLeast(5)
        }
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
        if (snap == null || !snap.caps.supportsHardwareEq) return
        val addr = usbAddressFor(snap.device)
        val devId = snap.device.deviceId
        invalidateQueuedPreviews()
        updateActiveUsbState(addr) {
            it.copy(eqStatusMessage = "Resetting $shortName DSP to flat…")
        }
        ioExecutor.execute {
            val cur = snapshotActiveSession() ?: return@execute
            if (!isLinkActive() || cur.device.deviceId != devId || !cur.caps.supportsHardwareEq) return@execute
            val prod = cur.product
            val caps = cur.caps
            val canFlash = caps.supportsFlashSave
            val activeSlot = if (prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) 0 else hardwareActiveSlot.coerceIn(0, 7)
            val hasVaultBackup = captureFactoryVaultIfAbsentInternal(ctx, cur.device, prod, caps, activeSlot)

            // Jiu/CDSP DSP IEMs store factory acoustic tuning in flash with no hardware reset opcode.
            // Refuse to flash flat 0 dB unless a verified Factory Vault backup exists.
            if (prod.protocolFamily == UsbProtocolFamily.JIU && !hasVaultBackup) {
                logInfo("Blocked Jiu RESET_EQ: could not capture valid Factory Vault backup first")
                updateActiveUsbState(addr) {
                    it.copy(eqStatusMessage = "Reset blocked — sync EQ first to back up stock tuning")
                }
                return@execute
            }

            val ok = when (prod.protocolFamily) {
                UsbProtocolFamily.WALKPLAY_ECHO_A -> {
                    // Safe flat-0 dB reset instead of raw CMD_RESET_EQ_DEFAULT (0x05 [0x04]).
                    writeEchoAEqToRegistersInternal(flat) && (!canFlash || saveEchoAEqToFlashInternal())
                }
                UsbProtocolFamily.SPV -> {
                    val s = spvSession
                    s != null && if (canFlash) {
                        SpvUsbProtocol.resetEqFlatSafely(
                            session = s,
                            flatProfile = flat,
                            supportsPreGain = caps.supportsPreGain,
                            writeMode = caps.spvPeqWriteMode,
                        )
                    } else {
                        SpvUsbProtocol.writePeqToRegisters(
                            session = s,
                            profile = flat,
                            supportsPreGain = caps.supportsPreGain,
                            writeMode = caps.spvPeqWriteMode,
                        )
                    }
                }
                UsbProtocolFamily.JIU -> {
                    val conn = usbConnection
                    val outEp = outEndpoint
                    conn != null && outEp != null &&
                        JiuUsbProtocol.writeEqProfile(conn, outEp, flat, isStillConnected = { connected.get() }) &&
                        (!canFlash || JiuUsbProtocol.saveRegistersToFlash(conn, outEp, isStillConnected = { connected.get() }))
                }
                UsbProtocolFamily.SYNOPSYS -> {
                    val conn = usbConnection
                    if (conn == null) {
                        false
                    } else {
                        val modeReady = if (hardwareActiveSlot != 0) {
                            SynopsysUsbProtocol.switchEqMode(conn, synopsysHidInterfaceIndex, 0, isStillConnected = { isLinkActive() })
                                .also { switched -> if (switched) hardwareActiveSlot = 0 }
                        } else {
                            true
                        }
                        modeReady &&
                            SynopsysUsbProtocol.writeEqLive(
                                conn,
                                synopsysHidInterfaceIndex,
                                flat,
                                count,
                                isStillConnected = { isLinkActive() },
                            ) &&
                            (!canFlash || SynopsysUsbProtocol.saveEqToFlash(
                                conn,
                                synopsysHidInterfaceIndex,
                                flat,
                                count,
                                isStillConnected = { isLinkActive() },
                            ))
                    }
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
                    currentEqPreset = if (ok && prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) 0 else it.currentEqPreset,
                    eqProfile = if (ok) flat else it.eqProfile,
                    usbHardwareEqBypassed = if (ok && prod.protocolFamily == UsbProtocolFamily.SYNOPSYS) false else it.usbHardwareEqBypassed,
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
        // Auto-apply last-used IEM Rig once per USB attach (user-confirmed frictionless flow)
        if (devId >= 0 && lastAutoAppliedRigDevId != devId && isLinkActive() && activeDevice?.deviceId == devId) {
            lastAutoAppliedRigDevId = devId
            val dev = activeDevice
            if (dev != null) {
                val dacKey = stableDacKeyFor(dev, product)
                val settings = AppPreferences.settings.value
                val lastRigId = settings.activeRigIdByDac[dacKey]
                val matchingRig = lastRigId?.let { id ->
                    RigSwitchPlanner.availableRigsForDac(settings.iemRigs, dacKey).firstOrNull { it.id == id }
                }
                if (matchingRig != null) {
                    applyIemRig(context, matchingRig)
                }
            }
        }
    }

    private fun queryComtureStatusInternal(addr: String, devId: Int) {
        val conn = usbConnection ?: return
        ComtureUsbProtocol.readStatus(conn, isStillConnected = { connected.get() })?.let { st ->
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            logInfo(
                "Comture Status -> filter=${st.filterWire1To5?.let { DacFilterMode.fromWire(it)?.shortName ?: it } ?: "--"}, " +
                    "gain=${st.gainLow0High1?.let { if (it == 1) "High" else "Low" } ?: "--"}, " +
                    "led=${st.ledMode0To2?.let { ComtureLedMode.fromWire(it)?.shortLabel ?: it } ?: "--"}",
            )
            updateActiveUsbState(addr) { cur ->
                cur.copy(
                    dacFilterIndex = st.filterWire1To5 ?: cur.dacFilterIndex,
                    usbOutputMode = st.gainLow0High1 ?: cur.usbOutputMode,
                    usbLedMode = st.ledMode0To2 ?: cur.usbLedMode,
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

    private val dynamicallyProbedSpvKeywords = setOf(
        "MOONRIVER 3", "BLUE ROSE", "FREEDSP PRO", "FREEDSP MINI", "DHA15", "ECHO-BP",
    )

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
                packetSize = session.packetSize,
                tnHidReadDir = session.tnHidReadDir,
                productName = session.productName,
                firmwareVersion = session.firmwareVersion,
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
            session = SpvUsbProtocol.Session(
                connection = session.connection,
                transport = session.transport,
                hidInterfaceId = session.hidInterfaceId,
                inEndpoint = session.inEndpoint,
                outEndpoint = session.outEndpoint,
                isStillConnected = session.isStillConnected,
                packetSize = session.packetSize,
                tnHidReadDir = session.tnHidReadDir,
                productName = session.productName,
                firmwareVersion = fw,
            )
            spvSession = session
            logInfo("SPV FW -> $fw")
            updateActiveUsbState(addr) { it.copy(firmwareVersion = fw) }
            com.reiux.moonpair.network.FirmwareUpdateChecker.checkAndNotifyAsync(
                context = context,
                deviceName = product.displayModel,
                currentVersion = fw,
                isUsbDevice = true,
            )
        }

        val probeCaps = fw != null && product.keyword in dynamicallyProbedSpvKeywords
        var refinedCaps = effectiveUsbCaps ?: product.capabilities

        if (refinedCaps.supportsAmpMode) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            val mode = SpvUsbProtocol.readCs43131WorkMode(session)
            if (mode != null) {
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV DAC Mode -> ${if (mode == 1) "Class-AB" else "Class-H"}")
                updateActiveUsbState(addr) { it.copy(dacWorkMode = mode) }
            } else if (probeCaps) {
                refinedCaps = refinedCaps.copy(supportsAmpMode = false)
            }
        }
        if (refinedCaps.supportsDacFilter) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            val filter = SpvUsbProtocol.readCs43131Filter(session)
            if (filter != null) {
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV DAC Filter -> ${DacFilterMode.fromWire(filter)?.shortName ?: filter}")
                updateActiveUsbState(addr) { it.copy(dacFilterIndex = filter) }
            } else if (probeCaps) {
                refinedCaps = refinedCaps.copy(supportsDacFilter = false)
            }
        }
        if (refinedCaps.ledStyle != UsbLedStyle.NONE) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            val led = SpvUsbProtocol.readDacLedEnabled(session)
            if (led != null) {
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV DAC LED -> ${if (led) "On" else "Off"}")
                updateActiveUsbState(addr) { it.copy(usbLedMode = if (led) 1 else 0) }
            } else if (probeCaps) {
                refinedCaps = refinedCaps.copy(ledStyle = UsbLedStyle.NONE)
            }
        }
        if (refinedCaps.gainStyle == UsbGainStyle.THREE_STEP_PRESET) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            val g = SpvUsbProtocol.readPresetGain(session)
            if (g != null) {
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV Preset Gain -> $g")
                updateActiveUsbState(addr) { it.copy(usbPresetGain = g) }
            } else if (probeCaps) {
                refinedCaps = refinedCaps.copy(gainStyle = UsbGainStyle.NONE)
            }
        }
        if (refinedCaps.supportsMicGain) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            val db = SpvUsbProtocol.readMicGainDb(session)
            if (db != null) {
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                logInfo("SPV Mic Gain -> ${"%.1f".format(db)} dB")
                updateActiveUsbState(addr) { it.copy(usbMicGainDb = db) }
            } else if (probeCaps) {
                refinedCaps = refinedCaps.copy(supportsMicGain = false)
            }
        }
        if (refinedCaps.supportsEqPostGain) {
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
        if (refinedCaps.supportsHardwareEqPresets) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            val p = SpvUsbProtocol.readSelectedEqPreset(session)
            if (p != null) {
                if (!isLinkActive() || activeDevice?.deviceId != devId) return
                hardwareActiveSlot = p
                logInfo("SPV EQ Preset -> $p")
                updateActiveUsbState(addr) { it.copy(currentEqPreset = p) }
            } else if (probeCaps) {
                refinedCaps = refinedCaps.copy(supportsHardwareEqPresets = false)
            }
        }
        if (refinedCaps != (effectiveUsbCaps ?: product.capabilities) && isLinkActive() && activeDevice?.deviceId == devId) {
            effectiveUsbCaps = refinedCaps
            updateActiveUsbState(addr) {
                it.copy(
                    usbCapabilities = refinedCaps,
                    eqPresetIds = if (refinedCaps.supportsHardwareEqPresets) it.eqPresetIds else emptyList(),
                )
            }
            logInfo("Refined ${product.displayModel} capabilities from live readback")
        }
        if (refinedCaps.supportsHardwareEq) {
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            val hwEq = SpvUsbProtocol.readPeqProfile(
                session = session,
                bandCount = refinedCaps.bandCount,
                supportsPreGain = refinedCaps.supportsPreGain,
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
                        eqStatusMessage = "${resolved.bands.size}-band DSP synced",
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
                    eqStatusMessage = "5-band DSP synced",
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
        val liveSr = SynopsysUsbProtocol.readCurrentSampleRate(conn, synopsysHidInterfaceIndex, isStillConnected = { isLinkActive() })
        if (!isLinkActive() || activeDevice?.deviceId != devId) return
        updateActiveUsbState(addr) { it.copy(usbLiveSampleRateHz = liveSr, usbHardwareEqBypassed = false) }
        logInfo("Synopsys live sample rate -> ${liveSr}Hz")
        SynopsysUsbProtocol.readEqMode(conn, synopsysHidInterfaceIndex, isStillConnected = { isLinkActive() })?.let { mode ->
            if (!isLinkActive() || activeDevice?.deviceId != devId) return
            hardwareActiveSlot = mode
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
                    eqStatusMessage = "${resolved.bands.size}-band DSP synced",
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
                    appContext?.let { ctx ->
                        com.reiux.moonpair.network.FirmwareUpdateChecker.checkAndNotifyAsync(
                            context = ctx,
                            deviceName = activeProduct?.displayModel ?: "MOONDROP Echo-A",
                            currentVersion = ver,
                            isUsbDevice = true,
                        )
                    }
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
            pkt[3] = 33.toByte() // bytes [4..36] = 33 bytes (header + 20B biquad + params)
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

        val mask = if (bands.size >= 8) 0xFF else ((1 shl bands.size) - 1)
        val regPkt = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_WRITE
            this[2] = CMD_UPDATE_EQ_REG
            this[3] = 0x04
            this[4] = 0x00
            this[5] = 0x00
            this[6] = mask.toByte()
            this[7] = mask.toByte()
        }
        val ok = writeEchoAPacket(regPkt)
        if (ok) {
            logInfo("TX Echo-A EQ (${bands.size} bands @ 96kHz, preamp=${"%.1f".format(profile.preampDb)}dB) -> register")
        }
        return ok
    }

    private fun saveEchoAEqToFlashInternal(): Boolean {
        val eqSavePkt = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_WRITE
            this[2] = CMD_SAVE_EQ_FLASH
            this[3] = 0x01
            this[4] = 0x00
        }
        if (!writeEchoAPacket(eqSavePkt, settleMs = 200L)) return false
        val offsetSavePkt = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_WRITE
            this[2] = CMD_SAVE_ADC_DAC_OFFSET
            this[3] = 0x01
            this[4] = 0x00
        }
        val ok = writeEchoAPacket(offsetSavePkt, settleMs = 200L)
        if (ok) {
            logInfo("TX Echo-A SAVE_EQ_FLASH + SAVE_ADC_DAC_OFFSET")
        }
        return ok
    }

    private fun sendEchoAChannelBalancePacket(channel: Byte, deviceVal: Int): Boolean {
        val pkt = ByteArray(PACKET_SIZE).apply {
            this[0] = FRAME_HEADER
            this[1] = DIR_WRITE
            this[2] = CMD_SOUND_TRACK
            this[3] = 0x04
            this[4] = channel
            this[5] = 0x00
            this[6] = ((deviceVal ushr 8) and 0xFF).toByte()
            this[7] = (deviceVal and 0xFF).toByte()
        }
        return writeEchoAPacket(pkt)
    }

    // ────────────────────────── USB Interface Opening ──────────────────────────

    private fun openUsbForProduct(
        usbManager: UsbManager,
        device: UsbDevice,
        product: UsbAudioProduct,
    ): Boolean {
        val conn = usbManager.openDevice(device) ?: return false

        // MD-QT-072 (0x35D8:0x012F) uses Vendor EP0 without claimInterface
        if (device.vendorId == DeviceProfiles.VID_MOONDROP && device.productId == DeviceProfiles.PID_SPV_VENDOR_EP0) {
            usbConnection = conn
            spvSession = SpvUsbProtocol.Session(
                connection = conn,
                transport = SpvUsbProtocol.Transport.VENDOR_EP0,
                hidInterfaceId = 0,
                inEndpoint = null,
                outEndpoint = null,
                isStillConnected = { isLinkActive() },
                packetSize = product.capabilities.spvPacketSize,
                productName = device.productName ?: product.displayModel,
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

        // SPV / WalkPlay Echo-A / Jiu: claim best HID interface without issuing SET_INTERFACE
        val hid = findBestHidInterface(device, preferredPacketSize = product.capabilities.spvPacketSize)
        if (hid == null) {
            conn.close()
            return false
        }
        if (!conn.claimInterface(hid.intf, true)) {
            conn.close()
            return false
        }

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
            val descBuf = ByteArray(512)
            val descLen = conn.controlTransfer(0x81, 0x06, 0x2200, hid.intf.id, descBuf, descBuf.size, 300)
            val isTnHid = descLen > 0 && SpvUsbProtocol.isTnHidReportDescriptor(descBuf.copyOf(descLen))
            if (isTnHid) {
                logInfo("SPV HID descriptor detected tnHid mode (DIR_READ=0x01)")
            }
            spvSession = SpvUsbProtocol.Session(
                connection = conn,
                transport = transport,
                hidInterfaceId = hid.intf.id,
                inEndpoint = hid.inEp,
                outEndpoint = hid.outEp,
                isStillConnected = { isLinkActive() },
                packetSize = product.capabilities.spvPacketSize,
                tnHidReadDir = isTnHid,
                productName = device.productName ?: product.displayModel,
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

    private fun findBestHidInterface(device: UsbDevice, preferredPacketSize: Int = 64): HidCandidate? {
        val candidates = mutableListOf<HidCandidate>()
        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            if (intf.interfaceClass != UsbConstants.USB_CLASS_HID) continue
            val inEps = mutableListOf<UsbEndpoint>()
            val outEps = mutableListOf<UsbEndpoint>()
            for (e in 0 until intf.endpointCount) {
                val ep = intf.getEndpoint(e)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_INT) {
                    if (ep.direction == UsbConstants.USB_DIR_IN) inEps.add(ep)
                    else if (ep.direction == UsbConstants.USB_DIR_OUT) outEps.add(ep)
                }
            }
            // Prefer matched IN/OUT endpoint numbers (prioritizing EP4 for SPV/Jiu command pipes).
            val matchedPairs = outEps.mapNotNull { o ->
                inEps.firstOrNull { it.endpointNumber == o.endpointNumber }?.let { it to o }
            }
            val bestPair = matchedPairs.firstOrNull { it.first.endpointNumber == 4 }
                ?: matchedPairs.firstOrNull()
                ?: if (inEps.isNotEmpty() && outEps.isNotEmpty()) (inEps.first() to outEps.first()) else null

            val foundIn = bestPair?.first ?: inEps.firstOrNull()
            val foundOut = bestPair?.second ?: outEps.firstOrNull()
            var score = 0
            if (foundIn != null && foundOut != null) {
                score += 100
                if (foundIn.endpointNumber == foundOut.endpointNumber) score += 40
                if (foundIn.endpointNumber == 4 && foundOut.endpointNumber == 4) score += 50
            } else if (foundIn != null) {
                score += 20
            }
            if ((foundOut?.maxPacketSize ?: 0) >= preferredPacketSize) score += 30
            if ((foundIn?.maxPacketSize ?: 0) >= preferredPacketSize) score += 20
            candidates.add(HidCandidate(intf, foundIn, foundOut, score))
        }
        return candidates.maxByOrNull { it.score }
    }

    private fun closeInternal(expectedDeviceId: Int? = null) {
        synchronized(sessionLock) {
            if (expectedDeviceId != null && activeDevice?.deviceId != expectedDeviceId) return
            connected.set(false)
            initialStatusReady.set(false)
            invalidateQueuedPreviews()
            activeDevice = null
            activeProduct = null
            effectiveUsbCaps = null
            hardwareActiveSlot = 0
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

    private fun writeEchoAPacket(data: ByteArray, timeoutMs: Int = 1000, settleMs: Long = 50L): Boolean {
        if (!connected.get()) return false
        val conn = usbConnection ?: return false
        val ep = outEndpoint ?: return false
        val sent = conn.bulkTransfer(ep, data, data.size, timeoutMs)
        if (sent < 0) return false
        if (connected.get() && settleMs > 0L) {
            try {
                Thread.sleep(settleMs)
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
        repeat(4) {
            if (!connected.get()) return null
            val read = conn.bulkTransfer(ep, buf, size, timeoutMs)
            if (read < 4) return null
            if (buf[0] == FRAME_HEADER && buf[1] == DIR_READ && buf[2] == expectedCmd) {
                return if (read < size) buf.copyOf(read) else buf.copyOf()
            }
        }
        return null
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
