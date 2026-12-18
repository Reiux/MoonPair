package com.reiux.moonpair.ui.screens

import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.reiux.moonpair.bluetooth.DeviceProfiles
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.network.MeasuredCurve
import com.reiux.moonpair.network.TargetLibraryEntry
import com.reiux.moonpair.network.TargetLibraryRepository
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.LocaleHelper
import com.reiux.moonpair.ui.theme.MoonPairTheme
import kotlinx.coroutines.launch

class SoundStudioActivity : ComponentActivity() {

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
                SoundStudioRoute(onBack = { finish() })
            }
        }
    }
}

@Composable
internal fun SoundStudioRoute(
    onBack: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val state by MoondropStateStore.state.collectAsState()
    val settings by AppPreferences.settings.collectAsState()

    val configLocaleTag = androidx.compose.ui.platform.LocalConfiguration.current.locales.get(0)?.toLanguageTag().orEmpty()
    var originalCurve by remember { mutableStateOf<MeasuredCurve?>(null) }
    var catalogEntries by remember { mutableStateOf<List<TargetLibraryEntry>>(emptyList()) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var loadingCatalog by remember { mutableStateOf(false) }
    var catalogJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun loadCatalog(force: Boolean = false) {
        catalogJob?.cancel()
        lateinit var job: kotlinx.coroutines.Job
        job = scope.launch {
            loadingCatalog = true
            catalogError = null
            try {
                val res = TargetLibraryRepository.fetchCatalog(
                    forceRefresh = force,
                    activeLocale = LocaleHelper.resolveActiveLocale(context),
                )
                catalogEntries = res.entries
                catalogError = res.error
            } finally {
                if (catalogJob === job) {
                    loadingCatalog = false
                }
            }
        }
        catalogJob = job
    }

    LaunchedEffect(settings.appLanguage, configLocaleTag) {
        loadCatalog(force = false)
    }

    LaunchedEffect(
        state.deviceName,
        state.macAddress,
        state.isUsbDevice,
        state.isConnected,
        settings.customFrCurves,
        settings.activeRigIdByDac,
    ) {
        val activeKey = if (state.isUsbDevice) {
            com.reiux.moonpair.usb.UsbEchoAClient.currentStableDacKey() ?: state.macAddress
        } else {
            state.macAddress
        }
        val activeRigId = if (state.isUsbDevice) settings.activeRigIdByDac[activeKey] else null
        val customFr = AppPreferences.resolveCustomFrFor(activeKey, activeRigId)
        if (customFr != null) {
            originalCurve = customFr.toMeasuredCurve()
        } else {
            val profile = DeviceProfiles.resolve(state.deviceName)
            val path = profile.originalCurvePath
            originalCurve = if (!path.isNullOrBlank()) {
                TargetLibraryRepository.loadOriginalModelCurve(profile.displayModel, path)
            } else {
                null
            }
        }
    }

    SoundStudioScreen(
        state = state,
        originalCurve = originalCurve,
        catalogEntries = catalogEntries,
        catalogError = catalogError,
        loadingCatalog = loadingCatalog,
        lastTargetId = settings.lastTargetId,
        lastSavedPresetId = settings.lastSavedPresetId,
        savedPresets = settings.savedEqPresets,
        onReloadCatalog = { loadCatalog(force = true) },
        onSelectTargetId = { AppPreferences.setLastTargetId(context, it) },
        onSelectSavedPresetId = { AppPreferences.setLastSavedPresetId(context, it) },
        onLivePreviewProfile = { MoondropProtocolClient.previewEqProfile(it) },
        onApplyProfile = { MoondropProtocolClient.applyEqProfile(it) },
        onSaveCustomPreset = { name, profile ->
            AppPreferences.saveCustomEqPreset(
                context = context,
                name = name,
                profile = profile,
                sourceDevice = state.deviceName,
            )
            com.reiux.moonpair.service.EqPresetTileService.requestRefresh(context)
        },
        onBack = onBack,
    )
}
