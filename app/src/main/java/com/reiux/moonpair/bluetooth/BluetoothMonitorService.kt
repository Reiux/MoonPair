package com.reiux.moonpair.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.MainActivity
import com.reiux.moonpair.R
import com.reiux.moonpair.network.DeviceArtworkCache
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.LocaleHelper
import com.reiux.moonpair.ui.popup.PopupActivity
import com.reiux.moonpair.usb.UsbEchoAClient

class BluetoothMonitorService : Service() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    private val receiver = BluetoothConnectionReceiver()
    private val recentUsbAttachLock = Any()
    private val recentUsbAttachMs = HashMap<Int, Long>()
    private val usbAudioHandler = Handler(Looper.getMainLooper())
    private var pendingUsbAudioProbe: Runnable? = null
    private var usbAudioCallback: AudioDeviceCallback? = null

    private val usbReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            if (action != UsbManager.ACTION_USB_DEVICE_ATTACHED &&
                action != UsbManager.ACTION_USB_DEVICE_DETACHED
            ) {
                return
            }
            val device: UsbDevice? = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                }
            } catch (_: Throwable) {
                null
            }
            when (action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    if (device != null) {
                        handleUsbDeviceAttached(context, device)
                    }
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    handleUsbDeviceDetached(context, device)
                }
            }
        }
    }

    private fun isUsbAudioDevice(info: AudioDeviceInfo): Boolean =
        info.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            info.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
            info.type == AudioDeviceInfo.TYPE_USB_ACCESSORY

    private fun handleUsbDeviceAttached(context: Context, device: UsbDevice) {
        val product = DeviceProfiles.resolveUsbProduct(device) ?: return
        val now = System.currentTimeMillis()
        synchronized(recentUsbAttachLock) {
            val iter = recentUsbAttachMs.entries.iterator()
            while (iter.hasNext()) {
                if (now - iter.next().value >= USB_ATTACH_DEDUP_MS) {
                    iter.remove()
                }
            }
            val prev = recentUsbAttachMs[device.deviceId]
            if (prev != null && now - prev < USB_ATTACH_DEDUP_MS) {
                return
            }
            recentUsbAttachMs[device.deviceId] = now
        }

        MoondropStateStore.log("USB DAC attached: ${product.displayModel}")
        UsbEchoAClient.notifyUsbTopologyChanged()
        if (product.protocolFamily != UsbProtocolFamily.WALKPLAY_ECHO_A) {
            DeviceArtworkCache.prefetchAsync(context, product.displayModel)
        }
        MoondropProtocolClient.refreshKnownDevices(context)
        var shouldShowPopup = false
        if (UsbEchoAClient.hasPermission(context, device)) {
            UsbEchoAClient.connect(context, device, requestPermissionIfNeeded = false)
            shouldShowPopup = true
        } else {
            val cur = MoondropStateStore.state.value
            if (!cur.isConnected || cur.isUsbDevice) {
                MoondropStateStore.restoreOrInitForDevice(
                    name = product.displayModel,
                    macAddress = UsbEchoAClient.usbAddressFor(device),
                    isConnected = false,
                    isSimulated = false,
                    isUsb = true,
                    usbCapabilities = product.capabilities,
                )
                shouldShowPopup = true
            }
        }
        refreshNotification(context)
        if (shouldShowPopup) {
            BluetoothConnectionReceiver.launchPopupIfAllowed(context)
        }
    }

    private fun handleUsbDeviceDetached(context: Context, device: UsbDevice?) {
        synchronized(recentUsbAttachLock) {
            if (device != null) {
                recentUsbAttachMs.remove(device.deviceId)
            } else {
                recentUsbAttachMs.clear()
            }
        }
        if (device != null && DeviceProfiles.resolveUsbProduct(device) == null) {
            return
        }
        BluetoothConnectionReceiver.resetPopupDebounce()
        UsbEchoAClient.handleDetached(context, device)
        refreshNotification(context)
    }

    private var foregroundStarted = false
    private var isAborting = false

    private fun startForegroundSafely(): Boolean {
        return try {
            ServiceCompat.startForeground(
                this,
                MONITOR_NOTIFICATION_ID,
                buildStatusNotification(this),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                } else {
                    0
                },
            )
            foregroundStarted = true
            true
        } catch (e: SecurityException) {
            MoondropStateStore.log("Monitor startForeground denied: ${e.message}")
            false
        } catch (e: Throwable) {
            MoondropStateStore.log("Monitor startForeground failed: ${e.message}")
            false
        }
    }

    override fun onCreate() {
        super.onCreate()
        AppPreferences.init(this)
        ensureChannels(this)
        if (!canStartConnectedDeviceFgs(this)) {
            MoondropStateStore.log("Monitor FGS aborted: missing connectedDevice permission")
            // On API < 34, startForegroundService() requires startForeground() before stopSelf()
            // or Android throws ForegroundServiceDidNotStartInTimeException. On API 34+, skip
            // calling startForeground() when permission is missing to avoid a SecurityException.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForegroundSafely()
            }
            isAborting = true
            stopSelf()
            return
        }
        if (!startForegroundSafely()) {
            isAborting = true
            stopSelf()
            return
        }

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        val usbFilter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(this, usbReceiver, usbFilter, ContextCompat.RECEIVER_EXPORTED)

        // Fallback for ROMs (e.g. HyperOS 2) that suppress background ACTION_USB_DEVICE_ATTACHED
        // broadcasts: AudioDeviceCallback still fires reliably when a USB DAC/DSP enumerates.
        val audioManager = getSystemService(AudioManager::class.java)
        if (audioManager != null) {
            val callback = object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                    if (!addedDevices.any(::isUsbAudioDevice)) return
                    pendingUsbAudioProbe?.let { usbAudioHandler.removeCallbacks(it) }
                    pendingUsbAudioProbe = null
                    val matches = UsbEchoAClient.findAttachedSupportedDevices(this@BluetoothMonitorService)
                    if (matches.isNotEmpty()) {
                        matches.forEach { (dev, _) -> handleUsbDeviceAttached(this@BluetoothMonitorService, dev) }
                    } else {
                        val probe = Runnable {
                            pendingUsbAudioProbe = null
                            UsbEchoAClient.findAttachedSupportedDevices(this@BluetoothMonitorService)
                                .forEach { (dev, _) -> handleUsbDeviceAttached(this@BluetoothMonitorService, dev) }
                        }
                        pendingUsbAudioProbe = probe
                        usbAudioHandler.postDelayed(probe, 350L)
                    }
                }

                override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                    if (!removedDevices.any(::isUsbAudioDevice)) return
                    pendingUsbAudioProbe?.let { usbAudioHandler.removeCallbacks(it) }
                    pendingUsbAudioProbe = null
                    val remaining = UsbEchoAClient.findAttachedSupportedDevices(this@BluetoothMonitorService)
                    val remainingIds = remaining.map { it.first.deviceId }.toSet()
                    synchronized(recentUsbAttachLock) {
                        recentUsbAttachMs.keys.retainAll(remainingIds)
                    }
                    if (remaining.isEmpty() && MoondropStateStore.state.value.isUsbDevice) {
                        handleUsbDeviceDetached(this@BluetoothMonitorService, null)
                    }
                }
            }
            usbAudioCallback = callback
            audioManager.registerAudioDeviceCallback(callback, usbAudioHandler)
        }

        MoondropStateStore.update { it.copy(isMonitoring = true) }
        MoondropStateStore.log("Background monitor started")
        if (AppPreferences.settings.value.perAppProfilesEnabled) {
            com.reiux.moonpair.service.PerAppProfileMonitor.start(this)
        }
        checkAlreadyConnectedDevices()
        NearbyPairingManager.startMonitoring(this)
    }

    @SuppressLint("MissingPermission")
    private fun checkAlreadyConnectedDevices() {
        MoondropProtocolClient.refreshKnownDevices(this)
        val btManager = getSystemService(BluetoothManager::class.java)
        val adapter: BluetoothAdapter? = btManager?.adapter
        try {
            val bonded = adapter?.bondedDevices
            if (bonded != null) {
                for (device in bonded) {
                    if (MoondropProtocolClient.isMoondropDevice(device.name) &&
                        MoondropProtocolClient.isDeviceConnectedAtOs(device)
                    ) {
                        MoondropStateStore.log("Found already-connected device: ${if (BuildConfig.DEBUG) device.name else "BT device"}")
                        DeviceArtworkCache.prefetchAsync(this, device.name ?: "")
                        MoondropProtocolClient.inspectDevice(this, device, forceReconnect = false, delayMs = 400L)
                        return
                    }
                }
            }
        } catch (e: SecurityException) {
            MoondropStateStore.log("Missing Bluetooth permission: ${e.message}")
        }

        val usbMatch = UsbEchoAClient.findAttachedSupportedDevices(this).firstOrNull()
        if (usbMatch != null && UsbEchoAClient.hasPermission(this, usbMatch.first)) {
            MoondropStateStore.log("Found already-attached USB DAC: ${usbMatch.second.displayModel}")
            UsbEchoAClient.connect(this, usbMatch.first, requestPermissionIfNeeded = false)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (isAborting) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (!foregroundStarted) {
            if (!canStartConnectedDeviceFgs(this)) {
                MoondropStateStore.log("Monitor FGS start aborted: missing connectedDevice permission")
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForegroundSafely()
                }
                isAborting = true
                stopSelf(startId)
                return START_NOT_STICKY
            }
            if (!startForegroundSafely()) {
                isAborting = true
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }
        if (!canStartConnectedDeviceFgs(this) || !hasPersistentBluetoothFgsPermission(this)) {
            return START_NOT_STICKY
        }
        NearbyPairingManager.refreshScanningState(this)
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isAborting) {
            try {
                unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
            }
            try {
                unregisterReceiver(usbReceiver)
            } catch (_: IllegalArgumentException) {
            }
            usbAudioHandler.removeCallbacksAndMessages(null)
            pendingUsbAudioProbe = null
            usbAudioCallback?.let { cb ->
                getSystemService(AudioManager::class.java)?.unregisterAudioDeviceCallback(cb)
            }
            usbAudioCallback = null
            NearbyPairingManager.stopMonitoring(this)
            com.reiux.moonpair.service.PerAppProfileMonitor.stop()
            MoondropStateStore.update { it.copy(isMonitoring = false) }
            MoondropStateStore.log("Background monitor stopped")
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val MONITOR_CHANNEL_ID = "moondrop_monitor"
        private const val POPUP_CHANNEL_ID = "moondrop_popup"
        private const val FIRMWARE_CHANNEL_ID = "moondrop_firmware_updates"
        private const val MONITOR_NOTIFICATION_ID = 1001
        private const val POPUP_NOTIFICATION_ID = 1002
        private const val FIRMWARE_NOTIFICATION_ID_BASE = 1100
        private const val USB_ATTACH_DEDUP_MS = 4000L

        private fun hasPersistentBluetoothFgsPermission(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
            val hasBtConnect = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
            val hasBtScan = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN,
            ) == PackageManager.PERMISSION_GRANTED
            return hasBtConnect || hasBtScan
        }

        fun canStartConnectedDeviceFgs(context: Context): Boolean =
            hasPersistentBluetoothFgsPermission(context)

        fun start(context: Context) {
            if (!hasPersistentBluetoothFgsPermission(context)) {
                MoondropStateStore.log("Skipped monitor FGS start: missing connectedDevice permission")
                return
            }
            val intent = Intent(context, BluetoothMonitorService::class.java)
            try {
                context.startForegroundService(intent)
            } catch (e: SecurityException) {
                MoondropStateStore.log("Monitor FGS permission denied: ${e.message}")
            } catch (e: Throwable) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    e is android.app.ForegroundServiceStartNotAllowedException
                ) {
                    MoondropStateStore.log("Monitor FGS start not allowed: ${e.message}")
                } else {
                    MoondropStateStore.log("Failed to start monitor FGS: ${e.message}")
                }
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, BluetoothMonitorService::class.java))
        }

        fun ensureChannels(context: Context) {
            val lctx = LocaleHelper.wrapContext(context)
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(
                NotificationChannel(
                    MONITOR_CHANNEL_ID,
                    lctx.getString(R.string.notif_channel_status),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    POPUP_CHANNEL_ID,
                    lctx.getString(R.string.notif_channel_popup),
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    FIRMWARE_CHANNEL_ID,
                    lctx.getString(R.string.notif_channel_firmware),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }

        fun refreshNotification(context: Context) {
            val state = MoondropStateStore.state.value
            if (!state.isMonitoring) return
            ensureChannels(context)
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.notify(MONITOR_NOTIFICATION_ID, buildStatusNotification(context))
        }

        fun buildStatusNotification(context: Context): Notification {
            val lctx = LocaleHelper.wrapContext(context)
            val state = MoondropStateStore.state.value
            val prefs = AppPreferences.settings.value

            val openIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

            val builder = NotificationCompat.Builder(context, MONITOR_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_qs_earbuds)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setContentIntent(openIntent)

            if (prefs.hideOnLockScreen) {
                builder.setVisibility(NotificationCompat.VISIBILITY_SECRET)
            } else {
                val publicNotification = NotificationCompat.Builder(context, MONITOR_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_qs_earbuds)
                    .setContentTitle(lctx.getString(R.string.app_name))
                    .setContentText(lctx.getString(R.string.notif_channel_status))
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setSilent(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .build()
                builder
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(publicNotification)
            }

            if (state.isConnected && prefs.ongoingNotificationEnabled) {
                val collapsed = buildCollapsedRemoteViews(context, lctx, state)
                val expanded = buildExpandedRemoteViews(context, lctx, state)
                builder
                    .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                    .setCustomContentView(collapsed)
                    .setCustomBigContentView(expanded)
            } else {
                builder
                    .setContentTitle(lctx.getString(R.string.notif_ready_title))
                    .setContentText(lctx.getString(R.string.notif_ready_sub))
            }

            return builder.build()
        }

        internal data class NotificationAncPills(
            val hasAncRow: Boolean,
            val showAnc: Boolean,
            val showNormal: Boolean,
            val showTransparency: Boolean,
            val showAdaptive: Boolean,
            val showWind: Boolean,
        )

        internal fun resolveNotificationAncPills(
            state: MoondropDeviceState,
            forceShowWindToggle: Boolean,
        ): NotificationAncPills {
            val modes = state.effectiveSupportedAncModes
            if (modes.isEmpty()) {
                return NotificationAncPills(
                    hasAncRow = false,
                    showAnc = false,
                    showNormal = false,
                    showTransparency = false,
                    showAdaptive = false,
                    showWind = false,
                )
            }
            return NotificationAncPills(
                hasAncRow = true,
                showAnc = AncMode.ANC in modes,
                showNormal = AncMode.NORMAL in modes,
                showTransparency = AncMode.TRANSPARENCY in modes,
                showAdaptive = AncMode.ADAPTIVE in modes,
                showWind = AncMode.WIND in modes || state.effectiveSupportsWind || forceShowWindToggle,
            )
        }

        private fun buildCollapsedRemoteViews(
            context: Context,
            lctx: Context,
            state: MoondropDeviceState,
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.notification_earbuds_collapsed)
            val artBmp = DeviceArtworkCache.getCachedBitmap(context, state.deviceName)
            if (artBmp != null) {
                rv.setImageViewBitmap(R.id.notif_thumb, artBmp)
            } else {
                rv.setImageViewResource(R.id.notif_thumb, state.deviceImageRes)
            }
            rv.setTextViewText(R.id.notif_title, state.deviceName.ifBlank { lctx.getString(R.string.app_name) })

            val batLine = if (state.isUsbDevice) {
                val caps = state.usbCapabilities
                buildString {
                    append(state.protocolType.label)
                    when {
                        caps.supportsVolume && state.usbVolume != null -> {
                            append(" · ${lctx.getString(R.string.notif_vol_short, "${state.usbVolume}%")}")
                        }
                        caps.supportsAmpMode && state.dacWorkMode != null -> {
                            append(if (state.dacWorkMode == 1) " · Class-AB" else " · Class-H")
                        }
                        caps.supportsHardwareEq -> {
                            append(" · ${lctx.getString(R.string.status_band_eq, caps.bandCount)}")
                        }
                    }
                    when (caps.gainStyle) {
                        UsbGainStyle.TWO_STEP_LOW_HIGH -> state.usbOutputMode?.let {
                            append(if (it == 1) " · ${lctx.getString(R.string.gain_high)}" else " · ${lctx.getString(R.string.gain_low)}")
                        }
                        UsbGainStyle.THREE_STEP_PRESET -> state.usbPresetGain?.let {
                            append(
                                when (it) {
                                    0 -> " · ${lctx.getString(R.string.gain_low)}"
                                    1 -> " · ${lctx.getString(R.string.gain_medium_short)}"
                                    else -> " · ${lctx.getString(R.string.gain_high)}"
                                },
                            )
                        }
                        UsbGainStyle.NONE -> Unit
                    }
                }
            } else {
                val left = state.displayLeftBattery
                val right = state.displayRightBattery
                val leftBolt = if (state.leftCharging == true) "⚡" else ""
                val rightBolt = if (state.rightCharging == true) "⚡" else ""
                buildString {
                    if (left != null) append("L $left%$leftBolt")
                    if (left != null && right != null) append("  ·  ")
                    if (right != null) append("R $right%$rightBolt")
                    if (state.caseBattery != null) append("  ·  C ${state.caseBattery}%")
                    if (isEmpty()) append(lctx.getString(R.string.status_connected))
                }
            }
            rv.setTextViewText(R.id.notif_battery, batLine)

            if (state.effectiveSupportedAncModes.isNotEmpty()) {
                rv.setViewVisibility(R.id.notif_mode_badge, View.VISIBLE)
                rv.setTextViewText(R.id.notif_mode_badge, lctx.getString(state.ancMode.labelRes))
            } else {
                rv.setViewVisibility(R.id.notif_mode_badge, View.GONE)
            }
            return rv
        }

        private fun buildExpandedRemoteViews(
            context: Context,
            lctx: Context,
            state: MoondropDeviceState,
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.notification_earbuds_expanded)
            val artBmp = DeviceArtworkCache.getCachedBitmap(context, state.deviceName)
            if (artBmp != null) {
                rv.setImageViewBitmap(R.id.notif_thumb, artBmp)
            } else {
                rv.setImageViewResource(R.id.notif_thumb, state.deviceImageRes)
            }
            rv.setTextViewText(R.id.notif_title, state.deviceName.ifBlank { lctx.getString(R.string.app_name) })

            if (state.isUsbDevice) {
                val caps = state.usbCapabilities
                val leftBadge = when {
                    caps.supportsVolume -> lctx.getString(
                        R.string.notif_vol_short,
                        state.usbVolume?.let { "$it%" } ?: "--",
                    )
                    caps.supportsAmpMode -> if (state.dacWorkMode == 1) "Class-AB" else "Class-H"
                    caps.supportsHardwareEq && caps.bandCount > 0 -> lctx.getString(R.string.status_band_dsp, caps.bandCount)
                    else -> caps.sampleRateLabel
                }
                val rightBadge = when (caps.gainStyle) {
                    UsbGainStyle.TWO_STEP_LOW_HIGH -> {
                        if (state.usbOutputMode == 1) lctx.getString(R.string.gain_high_full)
                        else lctx.getString(R.string.gain_low_full)
                    }
                    UsbGainStyle.THREE_STEP_PRESET -> when (state.usbPresetGain) {
                        0 -> lctx.getString(R.string.gain_low_full)
                        1 -> lctx.getString(R.string.gain_medium_tile)
                        2 -> lctx.getString(R.string.gain_high_full)
                        else -> lctx.getString(R.string.notif_gain_unknown)
                    }
                    UsbGainStyle.NONE -> when {
                        (caps.supportsVolume || caps.supportsAmpMode) && caps.supportsHardwareEq && caps.bandCount > 0 ->
                            lctx.getString(R.string.status_band_eq, caps.bandCount)
                        state.usbLiveSampleRateHz != null -> {
                            val hz = state.usbLiveSampleRateHz
                            if (hz % 1000 == 0) "${hz / 1000} kHz" else "${"%.1f".format(hz / 1000f)} kHz"
                        }
                        caps.supportsHardwareEq && caps.sampleRateLabel.endsWith("kHz") ->
                            "${caps.sampleRateLabel} DSP"
                        else -> caps.sampleRateLabel
                    }
                }
                rv.setTextViewText(R.id.notif_left_badge, leftBadge)
                rv.setTextViewText(R.id.notif_right_badge, rightBadge)
                rv.setViewVisibility(R.id.notif_case_badge, View.GONE)
            } else {
                val left = state.displayLeftBattery
                val right = state.displayRightBattery
                val leftBolt = if (state.leftCharging == true) "⚡" else ""
                val rightBolt = if (state.rightCharging == true) "⚡" else ""
                rv.setTextViewText(R.id.notif_left_badge, "L ${left?.let { "$it%$leftBolt" } ?: "--"}")
                rv.setTextViewText(R.id.notif_right_badge, "R ${right?.let { "$it%$rightBolt" } ?: "--"}")

                if (state.supportsCaseBattery || state.caseBattery != null) {
                    rv.setViewVisibility(R.id.notif_case_badge, View.VISIBLE)
                    rv.setTextViewText(R.id.notif_case_badge, "C ${state.caseBattery?.let { "$it%" } ?: "--"}")
                } else {
                    rv.setViewVisibility(R.id.notif_case_badge, View.GONE)
                }
            }

            val prefs = AppPreferences.settings.value
            val ancPills = resolveNotificationAncPills(state, prefs.forceShowWindToggle)
            if (!ancPills.hasAncRow) {
                rv.setViewVisibility(R.id.notif_anc_row, View.GONE)
                rv.setViewVisibility(R.id.notif_anc_row_extra, View.GONE)
                return rv
            }
            rv.setViewVisibility(R.id.notif_anc_row, View.VISIBLE)

            val activeFg = ContextCompat.getColor(context, R.color.notif_pill_active_fg)
            val inactiveFg = ContextCompat.getColor(context, R.color.notif_pill_inactive_fg)

            fun bindPill(
                btnId: Int,
                iconId: Int,
                txtId: Int,
                mode: AncMode,
                visible: Boolean,
                reqCode: Int,
            ) {
                if (!visible) {
                    rv.setViewVisibility(btnId, View.GONE)
                    return
                }
                rv.setViewVisibility(btnId, View.VISIBLE)
                val active = state.ancMode == mode
                rv.setInt(
                    btnId,
                    "setBackgroundResource",
                    if (active) R.drawable.bg_notif_pill_active else R.drawable.bg_notif_pill_inactive,
                )
                val fgColor = if (active) activeFg else inactiveFg
                rv.setTextViewText(txtId, lctx.getString(mode.labelRes))
                rv.setTextColor(txtId, fgColor)
                rv.setInt(iconId, "setColorFilter", fgColor)

                val actionIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_SET_ANC
                    putExtra(NotificationActionReceiver.EXTRA_ANC_MODE, mode.name)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    reqCode,
                    actionIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                rv.setOnClickPendingIntent(btnId, pi)
            }

            val showAnc = ancPills.showAnc
            val showNormal = ancPills.showNormal
            val showTransparency = ancPills.showTransparency
            val showAdaptive = ancPills.showAdaptive
            val showWind = ancPills.showWind

            bindPill(R.id.btn_anc, R.id.ic_anc, R.id.txt_anc, AncMode.ANC, showAnc, 301)
            bindPill(R.id.btn_normal, R.id.ic_normal, R.id.txt_normal, AncMode.NORMAL, showNormal, 302)
            bindPill(
                R.id.btn_transparency,
                R.id.ic_transparency,
                R.id.txt_transparency,
                AncMode.TRANSPARENCY,
                showTransparency,
                303,
            )

            if (showAdaptive || showWind) {
                rv.setViewVisibility(R.id.notif_anc_row_extra, View.VISIBLE)
                rv.setViewVisibility(
                    R.id.notif_extra_spacer,
                    if (showAdaptive && showWind) View.VISIBLE else View.GONE,
                )
                bindPill(R.id.btn_adaptive, R.id.ic_adaptive, R.id.txt_adaptive, AncMode.ADAPTIVE, showAdaptive, 304)
                bindPill(R.id.btn_wind, R.id.ic_wind, R.id.txt_wind, AncMode.WIND, showWind, 305)
            } else {
                rv.setViewVisibility(R.id.notif_anc_row_extra, View.GONE)
            }

            return rv
        }

        fun postPopupNotification(context: Context) {
            val lctx = LocaleHelper.wrapContext(context)
            ensureChannels(context)
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val popupIntent = Intent(context, PopupActivity::class.java).apply {
                putExtra(PopupActivity.EXTRA_IS_PREVIEW, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val pending = PendingIntent.getActivity(
                context,
                1,
                popupIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val state = MoondropStateStore.state.value
            val left = state.displayLeftBattery
            val right = state.displayRightBattery
            val batteryText = when {
                left != null && right != null -> lctx.getString(R.string.notif_battery_lr, left, right)
                left != null -> lctx.getString(R.string.notif_battery_single, left)
                else -> lctx.getString(R.string.notif_tap_controls)
            }
            val prefs = AppPreferences.settings.value
            val builder = NotificationCompat.Builder(context, POPUP_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_qs_earbuds)
                .setContentTitle(lctx.getString(R.string.notif_connected_title, state.deviceName))
                .setContentText(batteryText)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending)
            if (prefs.hideOnLockScreen) {
                builder.setVisibility(NotificationCompat.VISIBILITY_SECRET)
            } else {
                val publicNotification = NotificationCompat.Builder(context, POPUP_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_qs_earbuds)
                    .setContentTitle(lctx.getString(R.string.app_name))
                    .setContentText(lctx.getString(R.string.notif_tap_controls))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .build()
                builder
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(publicNotification)
            }
            nm.notify(POPUP_NOTIFICATION_ID, builder.build())
        }

        fun postNearbyPopupNotification(context: Context, displayModel: String, isAlreadyBonded: Boolean) {
            val lctx = LocaleHelper.wrapContext(context)
            ensureChannels(context)
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val popupIntent = Intent(context, PopupActivity::class.java).apply {
                putExtra(PopupActivity.EXTRA_IS_PREVIEW, false)
                putExtra(PopupActivity.EXTRA_NEARBY_MODE, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val pending = PendingIntent.getActivity(
                context,
                2,
                popupIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val deleteIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_DISMISS_NEARBY
            }
            val deletePending = PendingIntent.getBroadcast(
                context,
                3,
                deleteIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val body = lctx.getString(
                if (isAlreadyBonded) R.string.nearby_status_ready_to_connect else R.string.nearby_status_ready_to_pair,
            )
            val prefs = AppPreferences.settings.value
            val builder = NotificationCompat.Builder(context, POPUP_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_qs_earbuds)
                .setContentTitle(displayModel)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .setDeleteIntent(deletePending)
            if (prefs.hideOnLockScreen) {
                builder.setVisibility(NotificationCompat.VISIBILITY_SECRET)
            } else {
                val publicNotification = NotificationCompat.Builder(context, POPUP_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_qs_earbuds)
                    .setContentTitle(lctx.getString(R.string.app_name))
                    .setContentText(body)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .build()
                builder
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(publicNotification)
            }
            nm.notify(POPUP_NOTIFICATION_ID, builder.build())
        }

        private fun renderNotificationLargeIcon(src: android.graphics.Bitmap): android.graphics.Bitmap? {
            if (src.isRecycled || src.width <= 0 || src.height <= 0) return null
            val size = 192
            val pad = 16f
            val maxInner = size - pad * 2f
            val scale = minOf(maxInner / src.width.coerceAtLeast(1), maxInner / src.height.coerceAtLeast(1))
            val dstW = src.width * scale
            val dstH = src.height * scale
            val left = (size - dstW) / 2f
            val top = (size - dstH) / 2f
            val out = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(out)
            val paint = android.graphics.Paint(
                android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG,
            )
            canvas.drawBitmap(
                src,
                null,
                android.graphics.RectF(left, top, left + dstW, top + dstH),
                paint,
            )
            return out
        }

        fun postFirmwareUpdateNotification(
            context: Context,
            deviceName: String,
            info: com.reiux.moonpair.network.FirmwareUpdateInfo,
            deviceKey: String,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val lctx = LocaleHelper.wrapContext(context)
            ensureChannels(context)
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val openIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val notifId = FIRMWARE_NOTIFICATION_ID_BASE + (deviceKey.hashCode() and 0x7FFF)
            val pending = PendingIntent.getActivity(
                context,
                notifId * 2,
                openIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val officialLaunch = try {
                context.packageManager.getLaunchIntentForPackage("com.moondroplab.moondrop.moondrop_app")?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } catch (_: Throwable) {
                null
            }
            val cleanDeviceTitle = deviceName
                .replace(Regex("^MOONDROP\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifEmpty { deviceName }
            val summaryBody = lctx.getString(
                R.string.notif_fw_compact_body,
                info.currentVersion,
                info.latestVersion,
            )
            val conciseNotes = info.releaseNotes
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(4)
                .joinToString("\n")
            val expandedBody = when {
                conciseNotes.isNotBlank() && officialLaunch != null -> "$summaryBody\n$conciseNotes"
                conciseNotes.isNotBlank() -> "$summaryBody\n$conciseNotes\n\n${lctx.getString(R.string.notif_fw_footer)}"
                officialLaunch != null -> summaryBody
                else -> "$summaryBody · ${lctx.getString(R.string.notif_fw_footer)}"
            }
            val artBmp = DeviceArtworkCache.getCachedBitmap(context, deviceName)
                ?.let { renderNotificationLargeIcon(it) }
            val prefs = AppPreferences.settings.value
            val builder = NotificationCompat.Builder(context, FIRMWARE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_qs_earbuds)
                .setContentTitle("$cleanDeviceTitle · v${info.latestVersion}")
                .setContentText(summaryBody)
                .setStyle(NotificationCompat.BigTextStyle().bigText(expandedBody))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pending)
            if (artBmp != null) {
                builder.setLargeIcon(artBmp)
            }
            if (officialLaunch != null) {
                val officialPending = PendingIntent.getActivity(
                    context,
                    notifId * 2 + 1,
                    officialLaunch,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                builder.addAction(
                    0,
                    lctx.getString(R.string.notif_fw_action_open_official),
                    officialPending,
                )
            }
            if (prefs.hideOnLockScreen) {
                builder.setVisibility(NotificationCompat.VISIBILITY_SECRET)
            } else {
                val publicNotification = NotificationCompat.Builder(context, FIRMWARE_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_qs_earbuds)
                    .setContentTitle(lctx.getString(R.string.app_name))
                    .setContentText(lctx.getString(R.string.notif_fw_update_title))
                    .setAutoCancel(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .build()
                builder
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(publicNotification)
            }
            nm.notify(notifId, builder.build())
        }
    }
}
