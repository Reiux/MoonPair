package com.reiux.moonpair.bluetooth

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.network.DeviceArtworkCache
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.service.AncTileService
import com.reiux.moonpair.ui.popup.PopupActivity

class BluetoothConnectionReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in ALLOWED_ACTIONS) return
        AppPreferences.init(context)

        if (action == Intent.ACTION_BOOT_COMPLETED) {
            if (AppPreferences.settings.value.backgroundMonitorEnabled &&
                BluetoothMonitorService.canStartConnectedDeviceFgs(context)
            ) {
                try {
                    BluetoothMonitorService.start(context)
                } catch (_: Throwable) {
                }
            }
            return
        }

        val device: BluetoothDevice? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
        } catch (_: Throwable) {
            null
        }

        val deviceName = try {
            device?.name
        } catch (_: SecurityException) {
            null
        }

        if (device == null || !MoondropProtocolClient.isMoondropDevice(deviceName)) {
            return
        }

        val profileState = try {
            intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
        } catch (_: Throwable) {
            -1
        }
        val batteryLevel = if (action == ACTION_BATTERY_LEVEL_CHANGED) {
            try {
                intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
            } catch (_: Throwable) {
                -1
            }
        } else {
            -1
        }
        val eventKey = if (action == ACTION_BATTERY_LEVEL_CHANGED) {
            "$action:${device.address}:$batteryLevel"
        } else {
            "$action:${device.address}:$profileState"
        }
        val now = System.currentTimeMillis()
        synchronized(eventLock) {
            val iter = recentEvents.entries.iterator()
            while (iter.hasNext()) {
                if (now - iter.next().value >= EVENT_DEDUP_MS) {
                    iter.remove()
                }
            }
            val prevMs = recentEvents[eventKey]
            if (prevMs != null && now - prevMs < EVENT_DEDUP_MS) {
                return
            }
            recentEvents[eventKey] = now
        }

        when (action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                val bondState = try {
                    device.bondState
                } catch (_: SecurityException) {
                    BluetoothDevice.BOND_NONE
                }
                if (bondState == BluetoothDevice.BOND_BONDING) {
                    MoondropStateStore.log("ACL connected mid-pairing; waiting for bond completion")
                    return
                }
                MoondropStateStore.log("ACL connected: ${if (BuildConfig.DEBUG) deviceName else "BT device"}")
                if (AppPreferences.settings.value.backgroundMonitorEnabled &&
                    !MoondropStateStore.state.value.isMonitoring &&
                    BluetoothMonitorService.canStartConnectedDeviceFgs(context)
                ) {
                    BluetoothMonitorService.start(context)
                }
                DeviceArtworkCache.prefetchAsync(context, deviceName ?: "")
                MoondropProtocolClient.refreshKnownDevices(context)
                // Wait 1100ms so Android's SDP + A2DP + HFP + encryption completes before SPP opens
                MoondropProtocolClient.inspectDevice(context, device, forceReconnect = false, delayMs = 1100L)
                val handledByNearby = NearbyPairingManager.onMoondropDeviceConnected(context, device.address, deviceName)
                if (!handledByNearby) {
                    launchPopupIfAllowed(context)
                }
            }

            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                if (profileState == BluetoothProfile.STATE_CONNECTED) {
                    MoondropStateStore.log("A2DP connected: ${if (BuildConfig.DEBUG) deviceName else "BT device"}")
                    if (AppPreferences.settings.value.backgroundMonitorEnabled &&
                        !MoondropStateStore.state.value.isMonitoring &&
                        BluetoothMonitorService.canStartConnectedDeviceFgs(context)
                    ) {
                        BluetoothMonitorService.start(context)
                    }
                    DeviceArtworkCache.prefetchAsync(context, deviceName ?: "")
                    MoondropProtocolClient.refreshKnownDevices(context)
                    MoondropProtocolClient.inspectDevice(context, device, forceReconnect = false, delayMs = 700L)
                    val handledByNearby = NearbyPairingManager.onMoondropDeviceConnected(context, device.address, deviceName)
                    if (!handledByNearby) {
                        launchPopupIfAllowed(context)
                    }
                } else if (profileState == BluetoothProfile.STATE_DISCONNECTED) {
                    if (!MoondropProtocolClient.isDeviceConnectedAtOs(device)) {
                        handleDisconnect(context, device, deviceName)
                    }
                }
            }

            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                if (profileState == BluetoothProfile.STATE_DISCONNECTED) {
                    if (!MoondropProtocolClient.isDeviceConnectedAtOs(device)) {
                        handleDisconnect(context, device, deviceName)
                    }
                }
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                handleDisconnect(context, device, deviceName)
            }

            ACTION_BATTERY_LEVEL_CHANGED -> {
                if (batteryLevel in 0..100 && MoondropProtocolClient.isDeviceConnectedAtOs(device)) {
                    val osLevel = MoondropProtocolClient.readSystemBatteryLevel(device)
                    val verifiedLevel = if (osLevel != null && osLevel in 0..100) osLevel else batteryLevel
                    val cur = MoondropStateStore.state.value
                    if (!cur.isUsbDevice && cur.macAddress == device.address) {
                        MoondropStateStore.updateForDevice(device.address) { it.copy(overallBattery = verifiedLevel) }
                        MoondropStateStore.log("System battery update: $verifiedLevel%")
                        BluetoothMonitorService.refreshNotification(context)
                        AncTileService.requestRefresh(context)
                    }
                }
            }
        }
    }

    private fun handleDisconnect(context: Context, device: BluetoothDevice, deviceName: String?) {
        MoondropProtocolClient.refreshKnownDevices(context)
        val cur = MoondropStateStore.state.value
        if (cur.isUsbDevice || cur.macAddress.isEmpty() || cur.macAddress != device.address) {
            MoondropStateStore.log("Background disconnect ignored for inactive device")
            return
        }
        lastPopupLaunchMs = 0L
        MoondropStateStore.updateForDevice(device.address) {
            it.copy(
                isConnected = false,
                isConnecting = false,
                leftBattery = null,
                rightBattery = null,
                caseBattery = null,
                overallBattery = null,
                gaiaBatteryFallbackAllowed = false,
                gainLevel = null,
                eqHardwareEditable = false,
                protocolType = ProtocolType.UNKNOWN,
            )
        }
        MoondropStateStore.log("Disconnected: ${if (BuildConfig.DEBUG) deviceName else "BT device"}")
        MoondropProtocolClient.disconnect()
        NearbyPairingManager.onMoondropDeviceDisconnected(context)
        BluetoothMonitorService.refreshNotification(context)
        AncTileService.requestRefresh(context)
    }

    companion object {
        private const val POPUP_DEBOUNCE_MS = 5000L
        private const val EVENT_DEDUP_MS = 2500L
        private const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"

        internal fun resetPopupDebounce() {
            lastPopupLaunchMs = 0L
        }

        internal fun launchPopupIfAllowed(context: Context) {
            val prefs = AppPreferences.settings.value
            if (!prefs.autoPopupEnabled) return

            if (prefs.hideOnLockScreen) {
                val km = context.getSystemService(KeyguardManager::class.java)
                if (km?.isKeyguardLocked == true) {
                    MoondropStateStore.log("Popup suppressed (lock screen)")
                    return
                }
            }

            if (prefs.hideInLandscape) {
                val orientation = context.resources.configuration.orientation
                if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
                    MoondropStateStore.log("Popup suppressed (landscape)")
                    return
                }
            }

            val now = System.currentTimeMillis()
            if (now - lastPopupLaunchMs < POPUP_DEBOUNCE_MS) return
            lastPopupLaunchMs = now

            if (Settings.canDrawOverlays(context)) {
                val popupIntent = Intent(context, PopupActivity::class.java).apply {
                    putExtra(PopupActivity.EXTRA_IS_PREVIEW, false)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                context.startActivity(popupIntent)
            } else {
                BluetoothMonitorService.postPopupNotification(context)
            }
        }

        internal fun launchNearbyPopupIfAllowed(context: Context): Boolean {
            val prefs = AppPreferences.settings.value
            if (!prefs.autoPopupEnabled || !prefs.nearbyPairingPopupEnabled) return false

            if (prefs.hideOnLockScreen) {
                val km = context.getSystemService(KeyguardManager::class.java)
                if (km?.isKeyguardLocked == true) {
                    MoondropStateStore.log("Nearby popup suppressed (lock screen)")
                    return false
                }
            }

            if (prefs.hideInLandscape) {
                val orientation = context.resources.configuration.orientation
                if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
                    MoondropStateStore.log("Nearby popup suppressed (landscape)")
                    return false
                }
            }

            val nearby = NearbyPairingManager.state.value ?: return false

            if (Settings.canDrawOverlays(context)) {
                val popupIntent = Intent(context, PopupActivity::class.java).apply {
                    putExtra(PopupActivity.EXTRA_IS_PREVIEW, false)
                    putExtra(PopupActivity.EXTRA_NEARBY_MODE, true)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                try {
                    context.startActivity(popupIntent)
                    return true
                } catch (_: Throwable) {
                    BluetoothMonitorService.postNearbyPopupNotification(
                        context = context,
                        displayModel = nearby.displayModel,
                        isAlreadyBonded = nearby.isAlreadyBonded,
                    )
                    return true
                }
            } else {
                BluetoothMonitorService.postNearbyPopupNotification(
                    context = context,
                    displayModel = nearby.displayModel,
                    isAlreadyBonded = nearby.isAlreadyBonded,
                )
                return true
            }
        }

        private val ALLOWED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            BluetoothDevice.ACTION_ACL_CONNECTED,
            BluetoothDevice.ACTION_ACL_DISCONNECTED,
            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
            ACTION_BATTERY_LEVEL_CHANGED,
        )

        private val eventLock = Any()
        private val recentEvents = HashMap<String, Long>()

        @Volatile
        private var lastPopupLaunchMs: Long = 0L
    }
}
