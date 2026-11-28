package com.reiux.moonpair.ui.screens

import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.LocaleHelper
import com.reiux.moonpair.ui.theme.MoonPairTheme

class AdvancedSettingsActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppPreferences.init(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            MoonPairTheme {
                val state by MoondropStateStore.state.collectAsState()
                val settings by AppPreferences.settings.collectAsState()

                AdvancedSettingsScreen(
                    state = state,
                    settings = settings,
                    onUpdateAncMap = { AppPreferences.setCustomAncMap(this, it) },
                    onToggleForceShowWind = { AppPreferences.setForceShowWindToggle(this, it) },
                    onUpdateGainMap = { AppPreferences.setCustomGainMap(this, it) },
                    onUpdateSpatialLabel = { idx, label -> AppPreferences.setSpatialTrackingLabel(this, idx, label) },
                    onToggleSimulateOtherEarbuds = { enabled ->
                        if (BuildConfig.DEBUG) {
                            if (enabled) AppPreferences.setSimulateNoDevices(this, false)
                            AppPreferences.setSimulateSecondEarbud(this, false)
                            AppPreferences.setSimulateOtherEarbuds(this, enabled)
                            MoondropProtocolClient.refreshKnownDevices(this)
                            if (enabled) {
                                MoondropProtocolClient.switchToDevice(this, MoondropStateStore.SIM_PUDDING_MAC)
                            }
                        }
                    },
                    onToggleSimulateEchoA = { enabled ->
                        if (BuildConfig.DEBUG) {
                            if (enabled) AppPreferences.setSimulateNoDevices(this, false)
                            AppPreferences.setSimulateEchoA(this, enabled)
                            MoondropProtocolClient.refreshKnownDevices(this)
                            if (enabled) {
                                MoondropProtocolClient.switchToDevice(this, MoondropStateStore.SIM_ECHO_A_MAC)
                            }
                        }
                    },
                    onToggleSimulateOfficialUsbDacs = { enabled ->
                        if (BuildConfig.DEBUG) {
                            if (enabled) AppPreferences.setSimulateNoDevices(this, false)
                            AppPreferences.setSimulateOfficialUsbDacs(this, enabled)
                            MoondropProtocolClient.refreshKnownDevices(this)
                            if (enabled) {
                                MoondropProtocolClient.switchToDevice(this, MoondropStateStore.SIM_DAWN_PRO_2_MAC)
                            }
                        }
                    },
                    onToggleSimulateNoDevices = { enabled ->
                        if (BuildConfig.DEBUG) {
                            if (enabled) {
                                AppPreferences.setSimulateSecondEarbud(this, false)
                                AppPreferences.setSimulateOtherEarbuds(this, false)
                                AppPreferences.setSimulateEchoA(this, false)
                                AppPreferences.setSimulateOfficialUsbDacs(this, false)
                            }
                            AppPreferences.setSimulateNoDevices(this, enabled)
                            MoondropProtocolClient.refreshKnownDevices(this)
                            if (!enabled) {
                                MoondropProtocolClient.refreshStatusNow(this, userInitiated = false)
                            }
                        }
                    },
                    onResetAllMappings = { AppPreferences.resetCustomMappings(this) },
                    onBack = { finish() },
                )
            }
        }
    }
}
