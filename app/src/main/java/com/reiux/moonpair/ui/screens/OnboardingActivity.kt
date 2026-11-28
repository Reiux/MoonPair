package com.reiux.moonpair.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.StatusBarManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.BluetoothMonitorService
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.LocaleHelper
import com.reiux.moonpair.service.AncTileService
import com.reiux.moonpair.service.EqPresetTileService
import com.reiux.moonpair.ui.components.ThemeTransitionHost
import com.reiux.moonpair.ui.theme.MoonPairTheme

class OnboardingActivity : ComponentActivity() {

    companion object {
        const val EXTRA_ALLOW_SKIP = "allow_skip"
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = getSystemService(PowerManager::class.java) ?: return false
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    @SuppressLint("BatteryLife")
    private fun requestUnrestrictedBattery() {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName"),
                ),
            )
            return
        } catch (_: Throwable) {
        }
        try {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        } catch (_: Throwable) {
        }
    }

    private fun requestAddQsTile(
        serviceClass: Class<*>,
        labelRes: Int,
        iconRes: Int,
        onAdded: () -> Unit,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val sbm = getSystemService(StatusBarManager::class.java) ?: return
        try {
            sbm.requestAddTileService(
                ComponentName(this, serviceClass),
                getString(labelRes),
                Icon.createWithResource(this, iconRes),
                mainExecutor,
            ) { result ->
                if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                    result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                ) {
                    onAdded()
                }
            }
        } catch (_: Throwable) {
        }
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
            ThemeTransitionHost {
                MoonPairTheme {
                    val lifecycleOwner = LocalLifecycleOwner.current
                    val state by MoondropStateStore.state.collectAsState()
                    val settings by AppPreferences.settings.collectAsState()

                    val bluetoothPermissions = remember {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            arrayOf(
                                Manifest.permission.BLUETOOTH_CONNECT,
                                Manifest.permission.BLUETOOTH_SCAN,
                            )
                        } else {
                            emptyArray()
                        }
                    }
                    val requiredPermissions = remember {
                        buildList {
                            addAll(bluetoothPermissions)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }.toTypedArray()
                    }

                    fun checkRuntime(): Boolean = bluetoothPermissions.all {
                        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
                    }

                    var hasBluetoothPermissions by remember { mutableStateOf(checkRuntime()) }
                    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(this)) }
                    var isBatteryUnrestricted by remember { mutableStateOf(isIgnoringBatteryOptimizations()) }
                    var controlTileAdded by rememberSaveable { mutableStateOf(false) }
                    var eqTileAdded by rememberSaveable { mutableStateOf(false) }

                    val showInAppLanguageChip = remember {
                        !LocaleHelper.supportsNativeAppInfoLocale(this)
                    }
                    val supportsQuickTileRequest = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

                    DisposableEffect(lifecycleOwner) {
                        val obs = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                hasBluetoothPermissions = checkRuntime()
                                hasOverlayPermission = Settings.canDrawOverlays(this@OnboardingActivity)
                                isBatteryUnrestricted = isIgnoringBatteryOptimizations()
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(obs)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
                    }

                    val permissionLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestMultiplePermissions(),
                    ) { _ ->
                        hasBluetoothPermissions = checkRuntime()
                        if (hasBluetoothPermissions && !state.isMonitoring) {
                            BluetoothMonitorService.start(this)
                        }
                    }

                    val allowSkip = remember {
                        intent.getBooleanExtra(EXTRA_ALLOW_SKIP, false)
                    }
                    OnboardingScreen(
                        selectedThemeStyle = settings.themeStyle,
                        selectedStudioAccent = settings.studioAccent,
                        selectedThemeMode = settings.themeMode,
                        selectedLanguage = if (showInAppLanguageChip) {
                            settings.appLanguage
                        } else {
                            LocaleHelper.getCurrentSystemPerAppLanguage(this)
                        },
                        showInAppLanguageChip = showInAppLanguageChip,
                        allowSkip = allowSkip,
                        hasRuntimePermissions = hasBluetoothPermissions,
                        hasOverlayPermission = hasOverlayPermission,
                        isBatteryUnrestricted = isBatteryUnrestricted,
                        supportsQuickTileRequest = supportsQuickTileRequest,
                        controlTileAdded = controlTileAdded,
                        eqTileAdded = eqTileAdded,
                        onSelectThemeStyle = { AppPreferences.setThemeStyle(this, it) },
                        onSelectStudioAccent = { AppPreferences.setStudioAccent(this, it) },
                        onSelectThemeMode = { AppPreferences.setThemeMode(this, it) },
                        onSelectLanguage = { lang ->
                            if (lang != settings.appLanguage) {
                                LocaleHelper.applyInAppLanguage(this, lang)
                                recreate()
                            }
                        },
                        onOpenSystemLanguage = { LocaleHelper.openSystemAppLocaleSettings(this) },
                        onRequestRuntimePermissions = { permissionLauncher.launch(requiredPermissions) },
                        onRequestOverlayPermission = {
                            val packageUri = Uri.parse("package:$packageName")
                            try {
                                startActivity(
                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri),
                                )
                            } catch (_: ActivityNotFoundException) {
                                try {
                                    startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri),
                                    )
                                } catch (_: ActivityNotFoundException) {
                                }
                            }
                        },
                        onRequestBatteryOptimization = { requestUnrestrictedBattery() },
                        onRefreshPermissions = {
                            hasBluetoothPermissions = checkRuntime()
                            hasOverlayPermission = Settings.canDrawOverlays(this)
                            isBatteryUnrestricted = isIgnoringBatteryOptimizations()
                        },
                        onRequestAddControlTile = {
                            requestAddQsTile(
                                serviceClass = AncTileService::class.java,
                                labelRes = R.string.tile_control_label,
                                iconRes = R.drawable.ic_qs_control,
                            ) { controlTileAdded = true }
                        },
                        onRequestAddEqTile = {
                            requestAddQsTile(
                                serviceClass = EqPresetTileService::class.java,
                                labelRes = R.string.tile_eq_label,
                                iconRes = R.drawable.ic_qs_eq,
                            ) { eqTileAdded = true }
                        },
                        onFinish = {
                            AppPreferences.setOnboardingCompleted(this, true)
                            if (hasBluetoothPermissions && !state.isMonitoring) {
                                BluetoothMonitorService.start(this)
                            }
                            finish()
                        },
                    )
                }
            }
        }
    }
}
