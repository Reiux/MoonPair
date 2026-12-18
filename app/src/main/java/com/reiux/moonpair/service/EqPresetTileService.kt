package com.reiux.moonpair.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.reiux.moonpair.MainActivity
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.SquiglinkEqParser
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.LocaleHelper
import com.reiux.moonpair.usb.UsbEchoAClient

/**
 * Quick Settings tile that cycles through your Cross-Device PEQ Library presets
 * (automatically adapting band counts across BT earbuds and USB-C DSPs) right from
 * the notification shade.
 */
class EqPresetTileService : TileService() {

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

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun handleTileClick() {
        AppPreferences.init(this)
        val state = MoondropStateStore.state.value
        val presets = AppPreferences.settings.value.savedEqPresets
        val canEditEq = if (state.isUsbDevice) state.usbCapabilities.supportsHardwareEq else state.eqHardwareEditable

        if (!state.isConnected || !canEditEq || presets.isEmpty()) {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pending = PendingIntent.getActivity(
                    this,
                    100,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                startActivityAndCollapse(pending)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
            return
        }

        val settings = AppPreferences.settings.value
        val deviceKey = if (state.isUsbDevice) UsbEchoAClient.currentStableDacKey() ?: state.macAddress else state.macAddress
        val currentId = settings.lastPresetIdByDevice[deviceKey] ?: settings.lastSavedPresetId
        val nextStep = SceneAutomationEngine.nextEqTileStep(
            savedPresets = presets,
            favoritePresetIds = settings.qsFavoritePresetIds,
            currentPresetId = currentId,
            currentlyFlatBypass = currentId == FLAT_BYPASS_SENTINEL,
        ) ?: return
        val targetBands = if (state.isUsbDevice) {
            state.usbCapabilities.bandCount.coerceAtLeast(5)
        } else {
            state.eqProfile.bands.size.coerceAtLeast(5)
        }
        when (nextStep) {
            is SceneAutomationEngine.EqTileStep.Preset -> {
                val nextPreset = nextStep.preset
                val adapted = SquiglinkEqParser.adaptProfileToBandCount(
                    PeEqCodec.Profile(nextPreset.preampDb, nextPreset.bands),
                    targetBands,
                )
                AppPreferences.setLastSavedPresetId(this, nextPreset.id)
                AppPreferences.setLastPresetIdForDevice(this, deviceKey, nextPreset.id)
                // Use live RAM preview so toggling from Quick Settings is instant with zero flash wear or cache clobbering
                MoondropProtocolClient.previewEqProfile(adapted, persistToCache = false)
                MoondropStateStore.log("Quick Settings EQ -> ${nextPreset.name} (${adapted.bands.size}-band)")
            }
            SceneAutomationEngine.EqTileStep.FlatBypass -> {
                val flat = PeEqCodec.defaultPreviewProfile(targetBands)
                AppPreferences.setLastPresetIdForDevice(this, deviceKey, FLAT_BYPASS_SENTINEL)
                MoondropProtocolClient.previewEqProfile(flat, persistToCache = false)
                MoondropStateStore.log("Quick Settings EQ -> Flat Bypass ($targetBands-band)")
            }
        }
        updateTile()
    }

    private fun Tile.setCompatSubtitle(text: CharSequence?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            subtitle = text
        }
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        if (isLocked && isSecure) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.tile_eq_label)
            tile.setCompatSubtitle(null)
            tile.updateTile()
            return
        }
        val state = MoondropStateStore.state.value
        val settings = AppPreferences.settings.value
        val shortName = state.deviceName.replace("MOONDROP ", "", ignoreCase = true).trim()

        val canEditEq = if (state.isUsbDevice) state.usbCapabilities.supportsHardwareEq else state.eqHardwareEditable

        if (!state.isConnected) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.tile_eq_label)
            tile.setCompatSubtitle(getString(R.string.status_disconnected))
        } else if (!canEditEq) {
            tile.state = Tile.STATE_UNAVAILABLE
            tile.label = getString(R.string.tile_eq_label)
            tile.setCompatSubtitle(
                if (state.isUsbDevice) getString(R.string.tile_pure_dac_sub, shortName)
                else shortName,
            )
        } else if (settings.savedEqPresets.isEmpty()) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.tile_eq_label)
            tile.setCompatSubtitle(getString(R.string.tile_save_preset_first))
        } else {
            val deviceKey = if (state.isUsbDevice) UsbEchoAClient.currentStableDacKey() ?: state.macAddress else state.macAddress
            val currentId = settings.lastPresetIdByDevice[deviceKey] ?: settings.lastSavedPresetId
            if (currentId == FLAT_BYPASS_SENTINEL) {
                tile.state = Tile.STATE_INACTIVE
                tile.label = getString(R.string.studio_slot_bypass)
                tile.setCompatSubtitle(shortName)
            } else {
                val active = settings.savedEqPresets.firstOrNull { it.id == currentId }
                tile.state = if (active != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                tile.label = active?.name ?: getString(R.string.tile_eq_label)
                tile.setCompatSubtitle(
                    if (active != null) shortName
                    else getString(R.string.tile_preset_count, settings.savedEqPresets.size),
                )
            }
        }
        tile.updateTile()
    }

    companion object {
        private const val FLAT_BYPASS_SENTINEL = "__flat_bypass__"
        fun requestRefresh(context: Context) {
            try {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, EqPresetTileService::class.java),
                )
            } catch (_: Throwable) {
            }
        }
    }
}
