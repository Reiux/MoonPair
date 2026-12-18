package com.reiux.moonpair.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.reiux.moonpair.MainActivity
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.AncMode
import com.reiux.moonpair.bluetooth.DacFilterMode
import com.reiux.moonpair.bluetooth.GainLevel
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.bluetooth.UsbGainStyle
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.LocaleHelper
import com.reiux.moonpair.usb.RigSwitchPlanner
import com.reiux.moonpair.usb.UsbEchoAClient

/**
 * Smart device-aware Quick Settings tile:
 *  - ANC Bluetooth earbuds: cycles ANC -> Transparency -> Normal (with L/R battery subtitle)
 *  - Non-ANC Bluetooth audio with Gain: cycles Low -> Medium -> High gain
 *  - USB DACs with Amp Mode (DAWN PRO 2, MOONRIVER 3, Echo-BP, FreeDSP Pro/Mini): toggles Class-H / Class-AB
 *  - Pure Hardware USB DACs (DAWN PRO, DAWN 3.5/4.4, Moonriver2 Ti): toggles Low / High Gain
 *  - Echo-A & USB DSP with Mic Monitoring: toggles Mic Monitor On / Off
 *  - USB DSP with hardware EQ slots: cycles Slot 1..4
 */
class AncTileService : TileService() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onStartListening() {
        super.onStartListening()
        AppPreferences.init(this)
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        if (isLocked && isSecure) {
            unlockAndRun { handleTileClick() }
            return
        }
        handleTileClick()
    }

    private fun handleTileClick() {
        AppPreferences.init(this)
        val state = MoondropStateStore.state.value
        if (!state.isConnected) {
            openApp()
            return
        }

        if (state.isUsbDevice) {
            val caps = state.usbCapabilities
            val settings = AppPreferences.settings.value
            val dacKey = UsbEchoAClient.currentStableDacKey() ?: state.macAddress
            val handledPreferred = when (settings.qsUsbTileAction) {
                QsUsbTileAction.CYCLE_IEM_RIG -> {
                    val avail = RigSwitchPlanner.availableRigsForDac(settings.iemRigs, dacKey)
                    if (avail.isNotEmpty()) {
                        val curIdx = avail.indexOfFirst { it.id == settings.activeRigIdByDac[dacKey] }
                        val nextRig = avail[(curIdx + 1) % avail.size]
                        UsbEchoAClient.applyIemRig(this, nextRig)
                        true
                    } else false
                }
                QsUsbTileAction.TOGGLE_AMP_MODE -> if (caps.supportsAmpMode) {
                    UsbEchoAClient.setDacWorkMode(if (state.dacWorkMode == 1) 0 else 1)
                    true
                } else false
                QsUsbTileAction.TOGGLE_GAIN -> when (caps.gainStyle) {
                    UsbGainStyle.TWO_STEP_LOW_HIGH -> {
                        UsbEchoAClient.setOutputMode(if (state.usbOutputMode == 1) 0 else 1)
                        true
                    }
                    UsbGainStyle.THREE_STEP_PRESET -> {
                        UsbEchoAClient.setSpvPresetGain(((state.usbPresetGain ?: 0) + 1) % 3)
                        true
                    }
                    UsbGainStyle.NONE -> false
                }
                QsUsbTileAction.CYCLE_DAC_FILTER -> if (caps.supportsDacFilter) {
                    val modes = DacFilterMode.entries
                    val curIdx = modes.indexOfFirst { it.wireCode == state.dacFilterIndex }
                    UsbEchoAClient.setFilterMode(modes[(curIdx + 1) % modes.size].wireCode)
                    true
                } else false
                QsUsbTileAction.TOGGLE_MIC_MONITOR -> if (caps.supportsMicMonitor) {
                    UsbEchoAClient.setMicMonitorEnabled(!state.usbMicMonitorEnabled)
                    true
                } else false
                QsUsbTileAction.AUTO -> false
            }
            if (!handledPreferred) {
                when {
                    caps.supportsAmpMode -> {
                        val next = if (state.dacWorkMode == 1) 0 else 1
                        UsbEchoAClient.setDacWorkMode(next)
                    }
                    caps.gainStyle == UsbGainStyle.TWO_STEP_LOW_HIGH -> {
                        val next = if (state.usbOutputMode == 1) 0 else 1
                        UsbEchoAClient.setOutputMode(next)
                    }
                    caps.gainStyle == UsbGainStyle.THREE_STEP_PRESET -> {
                        val next = ((state.usbPresetGain ?: 0) + 1) % 3
                        UsbEchoAClient.setSpvPresetGain(next)
                    }
                    caps.supportsMicMonitor -> {
                        UsbEchoAClient.setMicMonitorEnabled(!state.usbMicMonitorEnabled)
                    }
                    caps.supportsHardwareEqPresets && state.eqPresetIds.isNotEmpty() -> {
                        val idx = state.eqPresetIds.indexOf(state.currentEqPreset)
                        val nextId = state.eqPresetIds[(idx + 1) % state.eqPresetIds.size]
                        UsbEchoAClient.selectUsbEqPreset(nextId, saveToFlash = false)
                    }
                    else -> {
                        openApp()
                        return
                    }
                }
            }
        } else if (state.effectiveSupportedAncModes.isNotEmpty()) {
            MoondropProtocolClient.cycleAncMode()
        } else if (state.supportsGain) {
            val order = listOf(GainLevel.LOW, GainLevel.MEDIUM, GainLevel.HIGH)
            val idx = order.indexOf(state.gainLevel ?: GainLevel.MEDIUM).coerceAtLeast(0)
            MoondropProtocolClient.setGainLevel(order[(idx + 1) % order.size])
        } else {
            openApp()
            return
        }
        updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = PendingIntent.getActivity(
                this,
                99,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun Tile.setCompatSubtitle(text: CharSequence?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            subtitle = text
        }
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        if (isLocked && isSecure) {
            tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_control)
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.tile_control_label)
            tile.setCompatSubtitle(null)
            tile.updateTile()
            return
        }
        val state = MoondropStateStore.state.value
        val shortName = state.deviceName.replace("MOONDROP ", "", ignoreCase = true).trim()

        if (!state.isConnected) {
            tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_control)
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.tile_control_label)
            tile.setCompatSubtitle(getString(R.string.status_disconnected))
        } else if (state.isUsbDevice) {
            tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_usb_dac)
            val caps = state.usbCapabilities
            val settings = AppPreferences.settings.value
            val dacKey = UsbEchoAClient.currentStableDacKey() ?: state.macAddress
            val renderedCustom = when (settings.qsUsbTileAction) {
                QsUsbTileAction.CYCLE_IEM_RIG -> {
                    val avail = RigSwitchPlanner.availableRigsForDac(settings.iemRigs, dacKey)
                    if (avail.isNotEmpty()) {
                        val active = avail.firstOrNull { it.id == settings.activeRigIdByDac[dacKey] }
                        tile.state = if (active != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                        tile.label = active?.name ?: getString(R.string.gear_rack_title)
                        tile.setCompatSubtitle(shortName)
                        true
                    } else false
                }
                QsUsbTileAction.CYCLE_DAC_FILTER -> if (caps.supportsDacFilter) {
                    val fName = state.dacFilterIndex?.let { DacFilterMode.fromWire(it)?.shortName } ?: "--"
                    tile.state = Tile.STATE_ACTIVE
                    tile.label = fName
                    tile.setCompatSubtitle(shortName)
                    true
                } else false
                QsUsbTileAction.TOGGLE_GAIN -> when (caps.gainStyle) {
                    UsbGainStyle.TWO_STEP_LOW_HIGH -> {
                        val isHigh = state.usbOutputMode == 1
                        tile.state = if (isHigh) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                        tile.label = if (isHigh) getString(R.string.gain_high_full) else getString(R.string.gain_low_full)
                        tile.setCompatSubtitle(shortName)
                        true
                    }
                    UsbGainStyle.THREE_STEP_PRESET -> {
                        val g = state.usbPresetGain ?: 1
                        tile.state = if (g > 0) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                        tile.label = when (g) {
                            0 -> getString(R.string.gain_low_full)
                            2 -> getString(R.string.gain_high_full)
                            else -> getString(R.string.gain_medium_tile)
                        }
                        tile.setCompatSubtitle(shortName)
                        true
                    }
                    UsbGainStyle.NONE -> false
                }
                QsUsbTileAction.TOGGLE_MIC_MONITOR -> if (caps.supportsMicMonitor) {
                    tile.state = if (state.usbMicMonitorEnabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    tile.label = getString(R.string.tile_mic_monitor)
                    val stateLabel = if (state.usbMicMonitorEnabled) getString(R.string.action_on) else getString(R.string.action_off)
                    tile.setCompatSubtitle("$shortName · $stateLabel")
                    true
                } else false
                QsUsbTileAction.TOGGLE_AMP_MODE -> if (caps.supportsAmpMode) {
                    val isAb = state.dacWorkMode == 1
                    tile.state = if (isAb) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    tile.label = if (isAb) "Class-AB" else "Class-H"
                    tile.setCompatSubtitle(shortName)
                    true
                } else false
                QsUsbTileAction.AUTO -> false
            }
            if (!renderedCustom) {
                when {
                    caps.supportsAmpMode -> {
                        val isAb = state.dacWorkMode == 1
                        tile.state = if (isAb) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                        tile.label = if (isAb) "Class-AB" else "Class-H"
                        tile.setCompatSubtitle(shortName)
                    }
                    caps.gainStyle == UsbGainStyle.TWO_STEP_LOW_HIGH -> {
                        val isHigh = state.usbOutputMode == 1
                        tile.state = if (isHigh) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                        tile.label = if (isHigh) getString(R.string.gain_high_full) else getString(R.string.gain_low_full)
                        tile.setCompatSubtitle(shortName)
                    }
                    caps.gainStyle == UsbGainStyle.THREE_STEP_PRESET -> {
                        val g = state.usbPresetGain ?: 1
                        tile.state = if (g > 0) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                        tile.label = when (g) {
                            0 -> getString(R.string.gain_low_full)
                            2 -> getString(R.string.gain_high_full)
                            else -> getString(R.string.gain_medium_tile)
                        }
                        tile.setCompatSubtitle(shortName)
                    }
                    caps.supportsMicMonitor -> {
                        tile.state = if (state.usbMicMonitorEnabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                        tile.label = getString(R.string.tile_mic_monitor)
                        val stateLabel = if (state.usbMicMonitorEnabled) getString(R.string.action_on) else getString(R.string.action_off)
                        tile.setCompatSubtitle("$shortName · $stateLabel")
                    }
                    caps.supportsHardwareEqPresets && state.eqPresetIds.isNotEmpty() -> {
                        val slot = (state.currentEqPreset.coerceAtLeast(0)) + 1
                        tile.state = Tile.STATE_ACTIVE
                        tile.label = getString(R.string.tile_dsp_slot, slot)
                        tile.setCompatSubtitle(shortName)
                    }
                    else -> {
                        tile.state = Tile.STATE_ACTIVE
                        tile.label = shortName
                        tile.setCompatSubtitle(getString(R.string.status_usb_connected))
                    }
                }
            }
        } else if (state.effectiveSupportedAncModes.isNotEmpty()) {
            tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_control)
            tile.state = if (state.ancMode == AncMode.NORMAL) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
            tile.label = getString(state.ancMode.labelRes)
            val left = state.displayLeftBattery
            val right = state.displayRightBattery
            tile.setCompatSubtitle(
                when {
                    state.isSingleBattery && left != null -> "$shortName · $left%"
                    left != null && right != null -> "L $left% · R $right%"
                    left != null -> "$left%"
                    else -> shortName
                },
            )
        } else if (state.supportsGain) {
            tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_earbuds)
            val g = state.gainLevel ?: GainLevel.MEDIUM
            tile.state = if (g == GainLevel.LOW) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
            tile.label = getString(R.string.tile_gain_label, getString(g.labelRes))
            tile.setCompatSubtitle(shortName)
        } else {
            tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_earbuds)
            tile.state = Tile.STATE_ACTIVE
            tile.label = shortName
            tile.setCompatSubtitle(getString(R.string.status_connected))
        }
        tile.updateTile()
    }

    companion object {
        fun requestRefresh(context: Context) {
            try {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, AncTileService::class.java),
                )
            } catch (_: Throwable) {
            }
            EqPresetTileService.requestRefresh(context)
        }
    }
}
