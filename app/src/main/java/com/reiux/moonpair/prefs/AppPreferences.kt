package com.reiux.moonpair.prefs

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.annotation.StringRes
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.CustomFrCurve
import com.reiux.moonpair.bluetooth.CustomFrParser
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.service.OnConnectScene
import com.reiux.moonpair.service.QsUsbTileAction
import com.reiux.moonpair.service.SceneAutomationEngine
import com.reiux.moonpair.usb.IemRigProfile
import com.reiux.moonpair.usb.RigSwitchPlanner
import com.reiux.moonpair.usb.UsbFactoryVaultEntry
import com.reiux.moonpair.usb.UsbNvramVault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

data class SavedEqPreset(
    val id: String,
    val name: String,
    val preampDb: Float,
    val bands: List<PeEqCodec.Band>,
    val sourceDevice: String? = null,
)

data class PerAppProfileRule(
    val packageName: String,
    val appLabel: String,
    val ancModeName: String? = null,
    val eqPresetId: String? = null,
    val revertOnExit: Boolean = false,
    // Feature #3: Device/Rig scoping & multi-field BT/USB scene actions (all default null/false for v1.0.0 migration)
    val deviceScopeKey: String? = null,
    val eqFlatBypass: Boolean = false,
    val btGainLevelName: String? = null,
    val btSpatialEnabled: Boolean? = null,
    val btDynamicBassEnabled: Boolean? = null,
    val btLedEnabled: Boolean? = null,
    val usbAmpMode: Int? = null,
    val usbGainTier: Int? = null,
    val usbDacFilterIndex: Int? = null,
    val usbMicEnc: Boolean? = null,
    val usbMicMonitor: Boolean? = null,
    val rigId: String? = null,
)

enum class AppThemeStyle(
    val wireKey: String,
    val label: String,
    val subtitle: String,
    @StringRes val labelRes: Int,
    @StringRes val subtitleRes: Int,
) {
    EXPRESSIVE("expressive", "Material Expressive", "Native Android Monet & playful geometry", R.string.theme_expressive_label, R.string.theme_expressive_sub),
    HYPEROS("hyperos", "HyperOS", "Smooth squircles, electric blue & Miuix spring motion", R.string.theme_hyperos_label, R.string.theme_hyperos_sub),
    STUDIO("studio", "Acoustic Studio", "Precision hi-fi slate, atmospheric wash & studio glow", R.string.theme_studio_label, R.string.theme_studio_sub),
    MONOLITH("monolith", "Monolith", "Industrial monochrome, dot-matrix & crimson accents", R.string.theme_monolith_label, R.string.theme_monolith_sub),
    ;

    companion object {
        fun fromKey(key: String?): AppThemeStyle =
            entries.firstOrNull { it.wireKey == key } ?: defaultForDevice()

        fun defaultForDevice(): AppThemeStyle =
            if (LocaleHelper.isHyperOsDevice()) HYPEROS else EXPRESSIVE
    }
}

enum class StudioAccent(val wireKey: String, val label: String, @StringRes val labelRes: Int) {
    CHAMPAGNE("champagne", "Champagne Gold", R.string.theme_accent_champagne),
    CYAN("cyan", "Studio Cyan", R.string.theme_accent_cyan),
    ;

    companion object {
        fun fromKey(key: String?): StudioAccent =
            entries.firstOrNull { it.wireKey == key } ?: CHAMPAGNE
    }
}

enum class AppThemeMode(val wireKey: String, val label: String, @StringRes val labelRes: Int) {
    SYSTEM("system", "System", R.string.theme_mode_system),
    LIGHT("light", "Light", R.string.theme_mode_light),
    DARK("dark", "Dark", R.string.theme_mode_dark),
    ;

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.wireKey == key } ?: SYSTEM
    }
}

enum class AppColorSpec(val wireKey: String, @StringRes val labelRes: Int) {
    SPEC_2021("spec_2021", R.string.color_spec_2021),
    SPEC_2025("spec_2025", R.string.color_spec_2025),
    ;

    companion object {
        fun fromKey(key: String?): AppColorSpec =
            entries.firstOrNull { it.wireKey == key } ?: SPEC_2025
    }
}

enum class AppPaletteStyle(val wireKey: String, @StringRes val labelRes: Int) {
    SYSTEM("system", R.string.palette_system),
    TONAL_SPOT("tonal_spot", R.string.palette_tonal_spot),
    NEUTRAL("neutral", R.string.palette_neutral),
    VIBRANT("vibrant", R.string.palette_vibrant),
    EXPRESSIVE("expressive", R.string.palette_expressive),
    RAINBOW("rainbow", R.string.palette_rainbow),
    FRUIT_SALAD("fruit_salad", R.string.palette_fruit_salad),
    MONOCHROME("monochrome", R.string.palette_monochrome),
    FIDELITY("fidelity", R.string.palette_fidelity),
    CONTENT("content", R.string.palette_content),
    ;

    val supportedSpecs: List<AppColorSpec>
        get() = when (this) {
            SYSTEM, TONAL_SPOT, NEUTRAL, VIBRANT, EXPRESSIVE ->
                listOf(AppColorSpec.SPEC_2021, AppColorSpec.SPEC_2025)
            else -> listOf(AppColorSpec.SPEC_2021)
        }

    fun effectiveSpec(preferredSpec: AppColorSpec): AppColorSpec =
        preferredSpec.takeIf { it in supportedSpecs } ?: supportedSpecs.last()

    companion object {
        fun fromKey(key: String?): AppPaletteStyle =
            entries.firstOrNull { it.wireKey == key } ?: SYSTEM
    }
}

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val themeStyle: AppThemeStyle = AppThemeStyle.EXPRESSIVE,
    val studioAccent: StudioAccent = StudioAccent.CHAMPAGNE,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val amoledDark: Boolean = false,
    val hyperOsFloatingNavBar: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
    val liteVisualEffects: Boolean = false,
    val useDynamicColor: Boolean = true,
    val useHyperOsMonet: Boolean = false,
    val colorSpec: AppColorSpec = AppColorSpec.SPEC_2025,
    val paletteStyle: AppPaletteStyle = AppPaletteStyle.SYSTEM,
    val seedColorArgb: Int = 0xFF3482FF.toInt(),
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val autoPopupEnabled: Boolean = true,
    val nearbyPairingPopupEnabled: Boolean = true,
    val backgroundMonitorEnabled: Boolean = true,
    val hideOnLockScreen: Boolean = true,
    val hideInLandscape: Boolean = true,
    val ongoingNotificationEnabled: Boolean = true,
    val lastTargetId: String? = null,
    val lastSavedPresetId: String? = null,
    val savedEqPresets: List<SavedEqPreset> = emptyList(),
    // Per-app auto-profiles (opt-in, off by default)
    val perAppProfilesEnabled: Boolean = false,
    val perAppRules: List<PerAppProfileRule> = emptyList(),
    // Feature #3: Zero-flicker playback grace-hold, built-in voice-call scene, on-connect defaults & programmable QS tiles
    val playbackGraceHoldEnabled: Boolean = true,
    val voiceCallAutoSceneEnabled: Boolean = false,
    val onConnectScenes: Map<String, OnConnectScene> = emptyMap(),
    val qsUsbTileAction: QsUsbTileAction = QsUsbTileAction.AUTO,
    val qsFavoritePresetIds: Set<String> = emptySet(),
    val lastPresetIdByDevice: Map<String, String> = emptyMap(),
    // USB NVRAM Read-Before-Write Factory Vault & custom slot labels
    val usbFactoryVault: Map<String, UsbFactoryVaultEntry> = emptyMap(),
    val usbSlotNames: Map<String, String> = emptyMap(),
    // Multi-IEM "Gear Rack" virtual rigs for USB-C DACs
    val iemRigs: List<IemRigProfile> = emptyList(),
    val activeRigIdByDac: Map<String, String> = emptyMap(),
    // Feature #5: User-imported custom FR curves bound to BT devices or USB IEM Rigs
    val customFrCurves: Map<String, CustomFrCurve> = emptyMap(),
    // Advanced custom mappings (order: [Normal, ANC, Transparency, Wind])
    val customAncMapEnabled: Boolean = false,
    val customAncMap: List<Int> = listOf(1, 2, 4, 3),
    val forceShowWindToggle: Boolean = false,
    // Advanced gain map (order: [Low, Medium, High], -1 = hidden, 0..9 = device code)
    val customGainMap: List<Int>? = null,
    // Spatial audio tracking display labels (modes 0, 1, 2)
    val spatialTrackingLabels: List<String> = listOf("Off", "30°", "Surround"),
    val spaceTravel2Black: Boolean = false,
    val spaceTravel1White: Boolean = false, // 1st-gen Space Travel: false = Black (default CDN), true = White
    val dotsColorway: Int = 0, // Fallback when hardware 0x00 cmd 0x12 is absent: 0 = Pink, 1 = White, 2 = Black
    val mocaGrey: Boolean = false,
    val edgeGrey: Boolean = false, // 1st-gen MOONDROP Edge: false = Cream (default CDN), true = Grey
    val edge2Colorway: Int = 0, // 0 = Grey (default CDN), 1 = Silver, 2 = Cream, 3 = Burgundy
    val singerWhite: Boolean = false, // MOONDROP Singer: false = Black (default CDN), true = White
    val pillColorway: Int = 0, // MOONDROP Pill: 0 = Green (default CDN), 1 = Red, 2 = Black
    val nekocakeBlack: Boolean = false, // MOONDROP Nekocake: false = White (default CDN), true = Black (Kuroneko)
    // Multi-device testing toggle in Advanced settings
    val simulateSecondEarbud: Boolean = false,
    val simulateOtherEarbuds: Boolean = false,
    val simulateOfficialUsbDacs: Boolean = false,
    val simulateNoDevices: Boolean = false,
)

object AppPreferences {
    private const val PREF_NAME = "moonpair_prefs"
    private const val DEVICE_CACHE_PREF_NAME = "moondrop_device_cache"
    private const val KEY_DEVICE_KEY_SALT = "device_key_salt"
    private const val MAX_PRESET_NAME_LEN = 128
    private const val MAX_SAVED_EQ_PRESETS = 500
    private val HEX_CHARS = "0123456789abcdef".toCharArray()
    private const val KEY_ONBOARDING_DONE = "onboarding_done"
    private const val KEY_THEME_STYLE = "app_theme_style"
    private const val KEY_STUDIO_ACCENT = "studio_accent"
    private const val KEY_THEME_MODE = "app_theme_mode"
    private const val KEY_AMOLED_DARK = "amoled_dark"
    private const val KEY_HYPEROS_FLOATING_NAV = "hyperos_floating_nav_bar"
    private const val KEY_LITE_VISUAL_EFFECTS = "lite_visual_effects"
    private const val KEY_USE_DYNAMIC_COLOR = "use_dynamic_color"
    private const val KEY_USE_HYPEROS_MONET = "use_hyperos_monet"
    private const val KEY_COLOR_SPEC = "color_spec"
    private const val KEY_PALETTE_STYLE = "palette_style"
    private const val KEY_SEED_COLOR_ARGB = "seed_color_argb"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_AUTO_POPUP = "auto_popup"
    private const val KEY_NEARBY_PAIRING_POPUP = "nearby_pairing_popup"
    private const val KEY_BG_MONITOR = "background_monitor_enabled"
    private const val KEY_HIDE_LOCKSCREEN = "hide_lockscreen"
    private const val KEY_ST2_BLACK = "space_travel_2_black"
    private const val KEY_ST1_WHITE = "space_travel_1_white"
    private const val KEY_DOTS_COLORWAY = "dots_colorway"
    private const val KEY_MOCA_GREY = "moca_grey"
    private const val KEY_EDGE_GREY = "edge_grey"
    private const val KEY_EDGE2_COLORWAY = "edge_2_colorway"
    private const val KEY_SINGER_WHITE = "singer_white"
    private const val KEY_PILL_COLORWAY = "pill_colorway"
    private const val KEY_NEKOCAKE_BLACK = "nekocake_black"
    private const val KEY_HIDE_LANDSCAPE = "hide_landscape"
    private const val KEY_ONGOING_NOTIF = "ongoing_notif"
    private const val KEY_LAST_TARGET_ID = "last_target_id"
    private const val KEY_LAST_SAVED_PRESET_ID = "last_saved_preset_id"
    private const val KEY_EQ_PRESETS = "saved_eq_presets_json"
    private const val KEY_PER_APP_ENABLED = "per_app_profiles_enabled"
    private const val KEY_PER_APP_RULES = "per_app_profile_rules_json"
    private const val KEY_PLAYBACK_GRACE_HOLD = "playback_grace_hold_enabled"
    private const val KEY_VOICE_CALL_AUTO_SCENE = "voice_call_auto_scene_enabled"
    private const val KEY_ON_CONNECT_SCENES = "on_connect_scenes_v1"
    private const val KEY_QS_USB_TILE_ACTION = "qs_usb_tile_action"
    private const val KEY_QS_FAVORITE_PRESETS = "qs_favorite_preset_ids"
    private const val KEY_LAST_PRESET_BY_DEVICE = "last_preset_id_by_device_json"
    private const val KEY_USB_FACTORY_VAULT = "usb_factory_vault_json"
    private const val KEY_USB_SLOT_NAMES = "usb_slot_names_json"
    private const val KEY_IEM_RIGS = "iem_rigs_v1"
    private const val KEY_ACTIVE_RIG_BY_DAC = "active_rig_by_dac_json"
    private const val KEY_CUSTOM_FR_CURVES = "custom_fr_curves_v1"

    private const val KEY_CUSTOM_ANC_ENABLED = "custom_anc_enabled"
    private const val KEY_CUSTOM_ANC_MAP = "custom_anc_map"
    private const val KEY_FORCE_SHOW_WIND = "force_show_wind"
    private const val KEY_CUSTOM_GAIN_MAP = "custom_gain_map"
    private const val KEY_TRACK_LABEL_PREFIX = "spatial_track_label_"
    private const val KEY_SIMULATE_SECOND_EARBUD = "simulate_second_earbud"
    private const val KEY_SIMULATE_OTHER_EARBUDS = "simulate_other_earbuds"
    private const val KEY_SIMULATE_ECHO_A = "simulate_echo_a"
    private const val KEY_SIMULATE_OFFICIAL_USB_DACS = "simulate_official_usb_dacs"
    private const val KEY_SIMULATE_NO_DEVICES = "simulate_no_devices"
    private const val KEY_LAST_SIM_DEVICE_MAC = "last_sim_device_mac"

    private val DEFAULT_TRACK_LABELS = listOf("Off", "30°", "Surround")

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    // In-memory BuildConfig.DEBUG-only Desk Mode preview toggle (never persisted or active in Release)
    private val _debugPreviewDeskMode = MutableStateFlow(false)
    val debugPreviewDeskMode: StateFlow<Boolean> = _debugPreviewDeskMode.asStateFlow()

    fun setDebugPreviewDeskMode(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        _debugPreviewDeskMode.value = enabled
    }

    // In-memory BuildConfig.DEBUG-only toggle for Buds/Touch/FW simulator pills on Device hero
    private val _debugShowSimulatorPills = MutableStateFlow(true)
    val debugShowSimulatorPills: StateFlow<Boolean> = _debugShowSimulatorPills.asStateFlow()

    fun setDebugShowSimulatorPills(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        _debugShowSimulatorPills.value = enabled
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    @Volatile
    private var deviceCachePrefs: SharedPreferences? = null

    @Volatile
    private var initialized = false

    private val prefLock = Any()

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            val sp = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val dcp = appCtx.getSharedPreferences(DEVICE_CACHE_PREF_NAME, Context.MODE_PRIVATE)
            synchronized(prefLock) {
                prefs = sp
                deviceCachePrefs = dcp
            }
            val ancMap = decodeIntList(sp.getString(KEY_CUSTOM_ANC_MAP, null), 4) ?: listOf(1, 2, 4, 3)
            val gainMap = decodeIntList(sp.getString(KEY_CUSTOM_GAIN_MAP, null), 3)
            val trackLabels = List(3) { i ->
                sp.getString("$KEY_TRACK_LABEL_PREFIX$i", DEFAULT_TRACK_LABELS[i])
                    ?.takeIf { it.isNotBlank() } ?: DEFAULT_TRACK_LABELS[i]
            }
            _settings.value = AppSettings(
                onboardingCompleted = sp.getBoolean(KEY_ONBOARDING_DONE, false),
                themeStyle = AppThemeStyle.fromKey(sp.getString(KEY_THEME_STYLE, null)),
                studioAccent = StudioAccent.fromKey(sp.getString(KEY_STUDIO_ACCENT, null)),
                themeMode = AppThemeMode.fromKey(sp.getString(KEY_THEME_MODE, null)),
                amoledDark = sp.getBoolean(KEY_AMOLED_DARK, false),
                hyperOsFloatingNavBar = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    sp.getBoolean(KEY_HYPEROS_FLOATING_NAV, true),
                liteVisualEffects = if (sp.contains(KEY_LITE_VISUAL_EFFECTS)) {
                    sp.getBoolean(KEY_LITE_VISUAL_EFFECTS, false)
                } else {
                    isEntryLevelGpuOrLowRam(appCtx)
                },
                useDynamicColor = sp.getBoolean(KEY_USE_DYNAMIC_COLOR, true),
                useHyperOsMonet = sp.getBoolean(KEY_USE_HYPEROS_MONET, false),
                colorSpec = AppColorSpec.fromKey(sp.getString(KEY_COLOR_SPEC, null)),
                paletteStyle = AppPaletteStyle.fromKey(sp.getString(KEY_PALETTE_STYLE, null)),
                seedColorArgb = sp.getInt(KEY_SEED_COLOR_ARGB, 0xFF3482FF.toInt()),
                appLanguage = AppLanguage.fromTag(sp.getString(KEY_APP_LANGUAGE, null)),
                autoPopupEnabled = sp.getBoolean(KEY_AUTO_POPUP, true),
                nearbyPairingPopupEnabled = sp.getBoolean(KEY_NEARBY_PAIRING_POPUP, true),
                backgroundMonitorEnabled = sp.getBoolean(KEY_BG_MONITOR, true),
                hideOnLockScreen = sp.getBoolean(KEY_HIDE_LOCKSCREEN, true),
                hideInLandscape = sp.getBoolean(KEY_HIDE_LANDSCAPE, true),
                ongoingNotificationEnabled = sp.getBoolean(KEY_ONGOING_NOTIF, true),
                lastTargetId = sp.getString(KEY_LAST_TARGET_ID, null),
                lastSavedPresetId = sp.getString(KEY_LAST_SAVED_PRESET_ID, null),
                savedEqPresets = decodePresets(sp.getString(KEY_EQ_PRESETS, null)),
                perAppProfilesEnabled = sp.getBoolean(KEY_PER_APP_ENABLED, false),
                perAppRules = decodePerAppRules(sp.getString(KEY_PER_APP_RULES, null)),
                playbackGraceHoldEnabled = sp.getBoolean(KEY_PLAYBACK_GRACE_HOLD, true),
                voiceCallAutoSceneEnabled = sp.getBoolean(KEY_VOICE_CALL_AUTO_SCENE, false),
                onConnectScenes = SceneAutomationEngine.decodeOnConnectScenes(sp.getString(KEY_ON_CONNECT_SCENES, null)),
                qsUsbTileAction = QsUsbTileAction.fromKey(sp.getString(KEY_QS_USB_TILE_ACTION, null)),
                qsFavoritePresetIds = sp.getString(KEY_QS_FAVORITE_PRESETS, null)
                    ?.split(",")?.mapNotNull { it.trim().ifEmpty { null } }?.toSet() ?: emptySet(),
                lastPresetIdByDevice = decodeStringMap(sp.getString(KEY_LAST_PRESET_BY_DEVICE, null)),
                usbFactoryVault = UsbNvramVault.decodeVaultMap(sp.getString(KEY_USB_FACTORY_VAULT, null)),
                usbSlotNames = decodeStringMap(sp.getString(KEY_USB_SLOT_NAMES, null)),
                iemRigs = RigSwitchPlanner.decodeRigs(sp.getString(KEY_IEM_RIGS, null)),
                activeRigIdByDac = decodeStringMap(sp.getString(KEY_ACTIVE_RIG_BY_DAC, null)),
                customFrCurves = CustomFrParser.decodeCustomFrMap(sp.getString(KEY_CUSTOM_FR_CURVES, null)),
                customAncMapEnabled = sp.getBoolean(KEY_CUSTOM_ANC_ENABLED, false),
                customAncMap = ancMap,
                forceShowWindToggle = sp.getBoolean(KEY_FORCE_SHOW_WIND, false),
                customGainMap = gainMap,
                spatialTrackingLabels = trackLabels,
                spaceTravel2Black = sp.getBoolean(KEY_ST2_BLACK, false),
                spaceTravel1White = sp.getBoolean(KEY_ST1_WHITE, false),
                dotsColorway = sp.getInt(KEY_DOTS_COLORWAY, 0).coerceIn(0, 2),
                mocaGrey = sp.getBoolean(KEY_MOCA_GREY, false),
                edgeGrey = sp.getBoolean(KEY_EDGE_GREY, false),
                edge2Colorway = sp.getInt(KEY_EDGE2_COLORWAY, 0).coerceIn(0, 3),
                singerWhite = sp.getBoolean(KEY_SINGER_WHITE, false),
                pillColorway = sp.getInt(KEY_PILL_COLORWAY, 0).coerceIn(0, 2),
                nekocakeBlack = sp.getBoolean(KEY_NEKOCAKE_BLACK, false),
                simulateSecondEarbud = BuildConfig.DEBUG && sp.getBoolean(KEY_SIMULATE_SECOND_EARBUD, false),
                simulateOtherEarbuds = BuildConfig.DEBUG && sp.getBoolean(KEY_SIMULATE_OTHER_EARBUDS, false),
                simulateOfficialUsbDacs = BuildConfig.DEBUG && (
                    sp.getBoolean(KEY_SIMULATE_OFFICIAL_USB_DACS, false) ||
                        sp.getBoolean(KEY_SIMULATE_ECHO_A, false)
                    ),
                simulateNoDevices = BuildConfig.DEBUG && sp.getBoolean(KEY_SIMULATE_NO_DEVICES, false),
            )
            initialized = true
        }
    }

    fun setOnboardingCompleted(context: Context, done: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_ONBOARDING_DONE, done)?.apply()
        _settings.update { it.copy(onboardingCompleted = done) }
    }

    fun setThemeStyle(context: Context, style: AppThemeStyle) {
        init(context)
        prefs?.edit()?.putString(KEY_THEME_STYLE, style.wireKey)?.apply()
        _settings.update { it.copy(themeStyle = style) }
    }

    fun setStudioAccent(context: Context, accent: StudioAccent) {
        init(context)
        prefs?.edit()?.putString(KEY_STUDIO_ACCENT, accent.wireKey)?.apply()
        _settings.update { it.copy(studioAccent = accent) }
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        init(context)
        prefs?.edit()?.putString(KEY_THEME_MODE, mode.wireKey)?.apply()
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setAmoledDark(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_AMOLED_DARK, enabled)?.apply()
        _settings.update { it.copy(amoledDark = enabled) }
    }

    fun setHyperOsFloatingNavBar(context: Context, enabled: Boolean) {
        init(context)
        val effective = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && enabled
        prefs?.edit()?.putBoolean(KEY_HYPEROS_FLOATING_NAV, effective)?.apply()
        _settings.update { it.copy(hyperOsFloatingNavBar = effective) }
    }

    fun setLiteVisualEffects(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_LITE_VISUAL_EFFECTS, enabled)?.apply()
        _settings.update { it.copy(liteVisualEffects = enabled) }
    }

    fun isEntryLevelGpuOrLowRam(context: Context): Boolean {
        val am = context.getSystemService(ActivityManager::class.java)
        if (am != null) {
            if (am.isLowRamDevice) return true
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            if (memInfo.totalMem in 1L..4_500_000_000L) return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val soc = Build.SOC_MODEL.uppercase()
            if (soc.startsWith("SM4375") ||
                soc.startsWith("SM4450") ||
                soc.startsWith("SM4635") ||
                soc.startsWith("SM6225") ||
                soc.startsWith("MT676") ||
                soc.startsWith("MT678") ||
                soc.startsWith("T6")
            ) {
                return true
            }
        }
        return false
    }

    fun setUseDynamicColor(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_USE_DYNAMIC_COLOR, enabled)?.apply()
        _settings.update { it.copy(useDynamicColor = enabled) }
    }

    fun setUseHyperOsMonet(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_USE_HYPEROS_MONET, enabled)?.apply()
        _settings.update { it.copy(useHyperOsMonet = enabled) }
    }

    fun setColorSpec(context: Context, spec: AppColorSpec) {
        init(context)
        prefs?.edit()?.putString(KEY_COLOR_SPEC, spec.wireKey)?.apply()
        _settings.update { it.copy(colorSpec = spec) }
    }

    fun setPaletteStyle(context: Context, style: AppPaletteStyle) {
        init(context)
        prefs?.edit()?.putString(KEY_PALETTE_STYLE, style.wireKey)?.apply()
        _settings.update { it.copy(paletteStyle = style) }
    }

    fun setSeedColorArgb(context: Context, argb: Int) {
        init(context)
        prefs?.edit()?.putInt(KEY_SEED_COLOR_ARGB, argb)?.apply()
        _settings.update { it.copy(seedColorArgb = argb) }
    }

    fun readSavedLanguageDirect(context: Context): AppLanguage {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromTag(sp.getString(KEY_APP_LANGUAGE, null))
    }

    @android.annotation.SuppressLint("ApplySharedPref")
    fun setAppLanguage(context: Context, language: AppLanguage) {
        init(context)
        prefs?.edit()?.putString(KEY_APP_LANGUAGE, language.tag)?.commit()
        _settings.update { it.copy(appLanguage = language) }
    }

    fun setAutoPopup(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_AUTO_POPUP, enabled)?.apply()
        _settings.update { it.copy(autoPopupEnabled = enabled) }
    }

    fun setNearbyPairingPopup(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_NEARBY_PAIRING_POPUP, enabled)?.apply()
        _settings.update { it.copy(nearbyPairingPopupEnabled = enabled) }
    }

    fun setBackgroundMonitorEnabled(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_BG_MONITOR, enabled)?.apply()
        _settings.update { it.copy(backgroundMonitorEnabled = enabled) }
    }

    fun setSpaceTravel2Black(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_ST2_BLACK, enabled)?.apply()
        _settings.update { it.copy(spaceTravel2Black = enabled) }
    }

    fun setSpaceTravel1White(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_ST1_WHITE, enabled)?.apply()
        _settings.update { it.copy(spaceTravel1White = enabled) }
    }

    fun setDotsColorway(context: Context, colorwayIndex: Int) {
        init(context)
        val clamped = colorwayIndex.coerceIn(0, 2)
        prefs?.edit()?.putInt(KEY_DOTS_COLORWAY, clamped)?.apply()
        _settings.update { it.copy(dotsColorway = clamped) }
    }

    fun setMocaGrey(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_MOCA_GREY, enabled)?.apply()
        _settings.update { it.copy(mocaGrey = enabled) }
    }

    fun setEdgeGrey(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_EDGE_GREY, enabled)?.apply()
        _settings.update { it.copy(edgeGrey = enabled) }
    }

    fun setEdge2Colorway(context: Context, colorwayIndex: Int) {
        init(context)
        val clamped = colorwayIndex.coerceIn(0, 3)
        prefs?.edit()?.putInt(KEY_EDGE2_COLORWAY, clamped)?.apply()
        _settings.update { it.copy(edge2Colorway = clamped) }
    }

    fun setSingerWhite(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_SINGER_WHITE, enabled)?.apply()
        _settings.update { it.copy(singerWhite = enabled) }
    }

    fun setPillColorway(context: Context, colorwayIndex: Int) {
        init(context)
        val clamped = colorwayIndex.coerceIn(0, 2)
        prefs?.edit()?.putInt(KEY_PILL_COLORWAY, clamped)?.apply()
        _settings.update { it.copy(pillColorway = clamped) }
    }

    fun setNekocakeBlack(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_NEKOCAKE_BLACK, enabled)?.apply()
        _settings.update { it.copy(nekocakeBlack = enabled) }
    }

    fun setHideOnLockScreen(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_HIDE_LOCKSCREEN, enabled)?.apply()
        _settings.update { it.copy(hideOnLockScreen = enabled) }
    }

    fun setHideInLandscape(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_HIDE_LANDSCAPE, enabled)?.apply()
        _settings.update { it.copy(hideInLandscape = enabled) }
    }

    fun setOngoingNotification(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_ONGOING_NOTIF, enabled)?.apply()
        _settings.update { it.copy(ongoingNotificationEnabled = enabled) }
    }

    fun setLastTargetId(context: Context, id: String?) {
        init(context)
        synchronized(prefLock) {
            val editor = prefs?.edit()?.putString(KEY_LAST_TARGET_ID, id)
            if (id != null) {
                // Mutually exclusive: selecting an online curve unchecks any saved preset
                editor?.remove(KEY_LAST_SAVED_PRESET_ID)
            }
            editor?.apply()
            _settings.update {
                it.copy(
                    lastTargetId = id,
                    lastSavedPresetId = if (id != null) null else it.lastSavedPresetId,
                )
            }
        }
    }

    fun setLastSavedPresetId(context: Context, id: String?) {
        init(context)
        synchronized(prefLock) {
            val editor = prefs?.edit()?.putString(KEY_LAST_SAVED_PRESET_ID, id)
            if (id != null) {
                // Mutually exclusive: selecting a saved preset unchecks any Models/Reference curve
                editor?.remove(KEY_LAST_TARGET_ID)
            }
            editor?.apply()
            _settings.update {
                it.copy(
                    lastSavedPresetId = id,
                    lastTargetId = if (id != null) null else it.lastTargetId,
                )
            }
        }
    }

    fun clearEqSelection(context: Context) {
        init(context)
        synchronized(prefLock) {
            prefs?.edit()
                ?.remove(KEY_LAST_TARGET_ID)
                ?.remove(KEY_LAST_SAVED_PRESET_ID)
                ?.apply()
            _settings.update { it.copy(lastTargetId = null, lastSavedPresetId = null) }
        }
    }

    fun setSimulateSecondEarbud(context: Context, enabled: Boolean) {
        init(context)
        val effective = BuildConfig.DEBUG && enabled
        prefs?.edit()?.putBoolean(KEY_SIMULATE_SECOND_EARBUD, effective)?.apply()
        _settings.update { it.copy(simulateSecondEarbud = effective) }
    }

    fun setSimulateOtherEarbuds(context: Context, enabled: Boolean) {
        init(context)
        val effective = BuildConfig.DEBUG && enabled
        prefs?.edit()?.putBoolean(KEY_SIMULATE_OTHER_EARBUDS, effective)?.apply()
        _settings.update { it.copy(simulateOtherEarbuds = effective) }
    }

    fun setSimulateOfficialUsbDacs(context: Context, enabled: Boolean) {
        init(context)
        val effective = BuildConfig.DEBUG && enabled
        prefs?.edit()?.apply {
            putBoolean(KEY_SIMULATE_OFFICIAL_USB_DACS, effective)
            if (!effective) remove(KEY_SIMULATE_ECHO_A)
            apply()
        }
        _settings.update { it.copy(simulateOfficialUsbDacs = effective) }
    }

    fun getLastSimulatedDeviceMac(context: Context): String? {
        if (!BuildConfig.DEBUG) return null
        init(context)
        return prefs?.getString(KEY_LAST_SIM_DEVICE_MAC, null)?.takeIf { it.isNotBlank() }
    }

    fun setLastSimulatedDeviceMac(context: Context, mac: String?) {
        if (!BuildConfig.DEBUG) return
        init(context)
        prefs?.edit()?.apply {
            if (mac.isNullOrBlank()) remove(KEY_LAST_SIM_DEVICE_MAC) else putString(KEY_LAST_SIM_DEVICE_MAC, mac)
            apply()
        }
    }

    fun setSimulateNoDevices(context: Context, enabled: Boolean) {
        init(context)
        val effective = BuildConfig.DEBUG && enabled
        prefs?.edit()?.putBoolean(KEY_SIMULATE_NO_DEVICES, effective)?.apply()
        _settings.update { it.copy(simulateNoDevices = effective) }
    }

    /** Atomically saves all 4 ANC mode device codes so untouched slots never regress. */
    fun setCustomAncMap(context: Context, fullMap4: List<Int>) {
        init(context)
        val clean = fullMap4.take(4).map { it.coerceIn(0, 5) }
        if (clean.size != 4) return
        synchronized(prefLock) {
            prefs?.edit()
                ?.putBoolean(KEY_CUSTOM_ANC_ENABLED, true)
                ?.putString(KEY_CUSTOM_ANC_MAP, clean.joinToString(","))
                ?.apply()
            _settings.update { it.copy(customAncMapEnabled = true, customAncMap = clean) }
        }
    }

    fun setForceShowWindToggle(context: Context, show: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_FORCE_SHOW_WIND, show)?.apply()
        _settings.update { it.copy(forceShowWindToggle = show) }
    }

    fun setCustomGainMap(context: Context, fullMap3: List<Int>) {
        init(context)
        val clean = fullMap3.take(3).map { it.coerceIn(-1, 9) }
        if (clean.size != 3) return
        synchronized(prefLock) {
            prefs?.edit()
                ?.putString(KEY_CUSTOM_GAIN_MAP, clean.joinToString(","))
                ?.apply()
            _settings.update { it.copy(customGainMap = clean) }
        }
    }

    fun setSpatialTrackingLabel(context: Context, index: Int, label: String) {
        init(context)
        if (index !in 0..2) return
        val trimmed = label.trim().ifEmpty { DEFAULT_TRACK_LABELS[index] }
        synchronized(prefLock) {
            prefs?.edit()?.putString("$KEY_TRACK_LABEL_PREFIX$index", trimmed)?.apply()
            _settings.update { cur ->
                val next = cur.spatialTrackingLabels.toMutableList()
                next[index] = trimmed
                cur.copy(spatialTrackingLabels = next)
            }
        }
    }

    fun resetCustomMappings(context: Context) {
        init(context)
        synchronized(prefLock) {
            prefs?.edit()?.apply {
                remove(KEY_CUSTOM_ANC_ENABLED)
                remove(KEY_CUSTOM_ANC_MAP)
                remove(KEY_FORCE_SHOW_WIND)
                remove(KEY_CUSTOM_GAIN_MAP)
                for (i in 0..2) remove("$KEY_TRACK_LABEL_PREFIX$i")
                apply()
            }
            _settings.update {
                it.copy(
                    customAncMapEnabled = false,
                    customAncMap = listOf(1, 2, 4, 3),
                    forceShowWindToggle = false,
                    customGainMap = null,
                    spatialTrackingLabels = DEFAULT_TRACK_LABELS,
                )
            }
        }
    }

    fun saveCustomEqPreset(
        context: Context,
        name: String,
        profile: PeEqCodec.Profile,
        sourceDevice: String? = null,
    ): String {
        init(context)
        val trimmed = name.trim().take(MAX_PRESET_NAME_LEN).ifEmpty { "Custom EQ" }
        val newId = UUID.randomUUID().toString()
        val entry = SavedEqPreset(
            id = newId,
            name = trimmed,
            preampDb = profile.preampDb,
            bands = profile.bands.map { it.copy() },
            sourceDevice = sourceDevice?.trim()?.take(MAX_PRESET_NAME_LEN)?.ifEmpty { null },
        )
        synchronized(prefLock) {
            val updated = (listOf(entry) + _settings.value.savedEqPresets).take(MAX_SAVED_EQ_PRESETS)
            prefs?.edit()
                ?.putString(KEY_EQ_PRESETS, encodePresets(updated))
                ?.putString(KEY_LAST_SAVED_PRESET_ID, newId)
                ?.remove(KEY_LAST_TARGET_ID)
                ?.apply()
            _settings.update {
                it.copy(
                    savedEqPresets = updated,
                    lastSavedPresetId = newId,
                    lastTargetId = null,
                )
            }
        }
        return newId
    }

    /**
     * Merges imported presets into the Cross-Device PEQ Library, avoiding exact duplicate IDs/names.
     * Returns the count of newly added presets.
     */
    fun importCustomEqPresets(context: Context, incoming: List<SavedEqPreset>): Int {
        init(context)
        if (incoming.isEmpty()) return 0
        synchronized(prefLock) {
            val existing = _settings.value.savedEqPresets
            val existingIds = existing.map { it.id }.toMutableSet()
            val toAdd = mutableListOf<SavedEqPreset>()
            incoming.forEach { p ->
                val uniqueId = if (p.id.isBlank() || p.id in existingIds) UUID.randomUUID().toString() else p.id
                existingIds.add(uniqueId)
                val cleanName = p.name.trim().take(MAX_PRESET_NAME_LEN).ifEmpty { "Custom EQ" }
                toAdd.add(p.copy(id = uniqueId, name = cleanName))
            }
            val updated = (toAdd + existing).take(MAX_SAVED_EQ_PRESETS)
            prefs?.edit()?.putString(KEY_EQ_PRESETS, encodePresets(updated))?.apply()
            _settings.update { it.copy(savedEqPresets = updated) }
            return minOf(toAdd.size, MAX_SAVED_EQ_PRESETS)
        }
    }

    fun setPerAppProfilesEnabled(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_PER_APP_ENABLED, enabled)?.apply()
        _settings.update { it.copy(perAppProfilesEnabled = enabled) }
    }

    fun upsertPerAppRule(context: Context, rule: PerAppProfileRule) {
        init(context)
        synchronized(prefLock) {
            val updated = listOf(rule) + _settings.value.perAppRules.filterNot {
                it.packageName == rule.packageName && it.deviceScopeKey == rule.deviceScopeKey
            }
            prefs?.edit()?.putString(KEY_PER_APP_RULES, encodePerAppRules(updated))?.apply()
            _settings.update { it.copy(perAppRules = updated) }
        }
    }

    fun deletePerAppRule(context: Context, packageName: String, deviceScopeKey: String? = null, deleteAllScopes: Boolean = false) {
        init(context)
        synchronized(prefLock) {
            val updated = _settings.value.perAppRules.filterNot {
                it.packageName == packageName && (deleteAllScopes || it.deviceScopeKey == deviceScopeKey)
            }
            prefs?.edit()?.putString(KEY_PER_APP_RULES, encodePerAppRules(updated))?.apply()
            _settings.update { it.copy(perAppRules = updated) }
        }
    }

    fun setPlaybackGraceHoldEnabled(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_PLAYBACK_GRACE_HOLD, enabled)?.apply()
        _settings.update { it.copy(playbackGraceHoldEnabled = enabled) }
    }

    fun setVoiceCallAutoSceneEnabled(context: Context, enabled: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_VOICE_CALL_AUTO_SCENE, enabled)?.apply()
        _settings.update { it.copy(voiceCallAutoSceneEnabled = enabled) }
    }

    fun setOnConnectScene(context: Context, scene: OnConnectScene) {
        if (scene.deviceKey.isBlank()) return
        init(context)
        synchronized(prefLock) {
            val next = _settings.value.onConnectScenes.toMutableMap()
            if (scene.hasAnyAction()) next[scene.deviceKey] = scene else next.remove(scene.deviceKey)
            val immutable = next.toMap()
            prefs?.edit()?.putString(KEY_ON_CONNECT_SCENES, SceneAutomationEngine.encodeOnConnectScenes(immutable))?.apply()
            _settings.update { it.copy(onConnectScenes = immutable) }
        }
    }

    fun setQsUsbTileAction(context: Context, action: QsUsbTileAction) {
        init(context)
        prefs?.edit()?.putString(KEY_QS_USB_TILE_ACTION, action.wireKey)?.apply()
        _settings.update { it.copy(qsUsbTileAction = action) }
    }

    fun toggleQsFavoritePreset(context: Context, presetId: String) {
        if (presetId.isBlank()) return
        init(context)
        synchronized(prefLock) {
            val cur = _settings.value.qsFavoritePresetIds
            val next = if (presetId in cur) cur - presetId else cur + presetId
            prefs?.edit()?.putString(KEY_QS_FAVORITE_PRESETS, next.joinToString(","))?.apply()
            _settings.update { it.copy(qsFavoritePresetIds = next) }
        }
    }

    fun setLastPresetIdForDevice(context: Context, deviceKey: String, presetId: String?) {
        if (deviceKey.isBlank()) return
        init(context)
        synchronized(prefLock) {
            val next = _settings.value.lastPresetIdByDevice.toMutableMap()
            if (presetId.isNullOrBlank()) next.remove(deviceKey) else next[deviceKey] = presetId
            val immutable = next.toMap()
            prefs?.edit()?.putString(KEY_LAST_PRESET_BY_DEVICE, encodeStringMap(immutable))?.apply()
            _settings.update { it.copy(lastPresetIdByDevice = immutable) }
        }
    }

    fun setCustomFrCurve(context: Context, bindingKey: String, curve: CustomFrCurve) {
        if (bindingKey.isBlank()) return
        init(context)
        synchronized(prefLock) {
            val next = _settings.value.customFrCurves.toMutableMap()
            next[bindingKey] = curve
            val immutable = next.toMap()
            prefs?.edit()?.putString(KEY_CUSTOM_FR_CURVES, CustomFrParser.encodeCustomFrMap(immutable))?.apply()
            _settings.update { it.copy(customFrCurves = immutable) }
        }
    }

    fun removeCustomFrCurve(context: Context, bindingKey: String) {
        if (bindingKey.isBlank()) return
        init(context)
        synchronized(prefLock) {
            val next = _settings.value.customFrCurves.toMutableMap()
            next.remove(bindingKey)
            val immutable = next.toMap()
            prefs?.edit()?.putString(KEY_CUSTOM_FR_CURVES, CustomFrParser.encodeCustomFrMap(immutable))?.apply()
            _settings.update { it.copy(customFrCurves = immutable) }
        }
    }

    fun resolveCustomFrFor(deviceKey: String?, activeRigId: String?): CustomFrCurve? {
        val map = _settings.value.customFrCurves
        if (!activeRigId.isNullOrBlank()) {
            map["RIG:$activeRigId"]?.let { return it }
        }
        if (!deviceKey.isNullOrBlank()) {
            map[deviceKey]?.let { return it }
        }
        return null
    }

    fun deleteCustomEqPreset(context: Context, id: String) {
        init(context)
        synchronized(prefLock) {
            val updated = _settings.value.savedEqPresets.filterNot { it.id == id }
            val nextLast = if (_settings.value.lastSavedPresetId == id) null else _settings.value.lastSavedPresetId
            prefs?.edit()
                ?.putString(KEY_EQ_PRESETS, encodePresets(updated))
                ?.putString(KEY_LAST_SAVED_PRESET_ID, nextLast)
                ?.apply()
            _settings.update { it.copy(savedEqPresets = updated, lastSavedPresetId = nextLast) }
        }
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX_CHARS[v ushr 4]
            out[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(out)
    }

    private fun getOrCreateDeviceKeySalt(dcp: SharedPreferences): String {
        dcp.getString(KEY_DEVICE_KEY_SALT, null)?.takeIf { it.length == 64 }?.let { return it }
        synchronized(prefLock) {
            dcp.getString(KEY_DEVICE_KEY_SALT, null)?.takeIf { it.length == 64 }?.let { return it }
            val bytes = ByteArray(32)
            SecureRandom().nextBytes(bytes)
            val hex = bytesToHex(bytes)
            dcp.edit().putString(KEY_DEVICE_KEY_SALT, hex).apply()
            return hex
        }
    }

    private fun hashedDeviceKey(dcp: SharedPreferences, deviceKey: String): String {
        val salt = getOrCreateDeviceKeySalt(dcp)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$deviceKey".toByteArray(Charsets.UTF_8))
        return bytesToHex(digest).take(32)
    }

    fun saveDeviceEqProfile(context: Context, deviceKey: String, profile: PeEqCodec.Profile) {
        if (deviceKey.isBlank()) return
        init(context)
        val dcp = deviceCachePrefs ?: return
        val hashedKey = hashedDeviceKey(dcp, deviceKey)
        val encoded = encodePresets(
            listOf(SavedEqPreset(id = hashedKey, name = "device_eq", preampDb = profile.preampDb, bands = profile.bands)),
        )
        dcp.edit().putString("device_eq_$hashedKey", encoded).apply()
        prefs?.edit()
            ?.remove("device_eq_$deviceKey")
            ?.remove("usb_eq_$deviceKey")
            ?.apply()
    }

    fun getDeviceEqProfile(context: Context, deviceKey: String): PeEqCodec.Profile? {
        if (deviceKey.isBlank()) return null
        init(context)
        return getCachedDeviceEqProfile(deviceKey)
    }

    /** Context-free fast read (safe after [init] has run) for state restoration on cold start / update. */
    fun getCachedDeviceEqProfile(deviceKey: String): PeEqCodec.Profile? {
        if (deviceKey.isBlank()) return null
        val dcp = deviceCachePrefs ?: return null
        val hashedKey = hashedDeviceKey(dcp, deviceKey)
        val cacheKey = "device_eq_$hashedKey"
        var raw = dcp.getString(cacheKey, null)
        if (raw == null) {
            synchronized(prefLock) {
                raw = dcp.getString(cacheKey, null)
                if (raw == null) {
                    val sp = prefs
                    val legacyRaw = sp?.getString("device_eq_$deviceKey", null)
                        ?: sp?.getString("usb_eq_$deviceKey", null)
                    if (legacyRaw != null) {
                        val legacyEntry = decodePresets(legacyRaw).firstOrNull()
                        if (legacyEntry != null) {
                            val migrated = encodePresets(
                                listOf(
                                    SavedEqPreset(
                                        id = hashedKey,
                                        name = "device_eq",
                                        preampDb = legacyEntry.preampDb,
                                        bands = legacyEntry.bands,
                                    ),
                                ),
                            )
                            dcp.edit().putString(cacheKey, migrated).apply()
                            raw = migrated
                        }
                        sp?.edit()
                            ?.remove("device_eq_$deviceKey")
                            ?.remove("usb_eq_$deviceKey")
                            ?.apply()
                    }
                }
            }
        }
        val entry = decodePresets(raw ?: return null).firstOrNull() ?: return null
        return PeEqCodec.Profile(entry.preampDb, entry.bands)
    }

    fun saveUsbEqProfile(context: Context, deviceKey: String, profile: PeEqCodec.Profile) {
        saveDeviceEqProfile(context, deviceKey, profile)
    }

    fun getUsbEqProfile(context: Context, deviceKey: String): PeEqCodec.Profile? {
        return getDeviceEqProfile(context, deviceKey)
    }

    fun clearUsbEqProfile(context: Context, deviceKey: String) {
        if (deviceKey.isBlank()) return
        init(context)
        val dcp = deviceCachePrefs
        if (dcp != null) {
            val hashedKey = hashedDeviceKey(dcp, deviceKey)
            dcp.edit().remove("device_eq_$hashedKey").apply()
        }
        prefs?.edit()
            ?.remove("usb_eq_$deviceKey")
            ?.remove("device_eq_$deviceKey")
            ?.apply()
    }

    fun hasUsbFactoryVaultEntry(dacKey: String, slotIndex: Int): Boolean {
        if (dacKey.isBlank()) return false
        return UsbNvramVault.slotKey(dacKey, slotIndex) in _settings.value.usbFactoryVault
    }

    fun getUsbFactoryVaultEntry(dacKey: String, slotIndex: Int): UsbFactoryVaultEntry? {
        if (dacKey.isBlank()) return null
        return _settings.value.usbFactoryVault[UsbNvramVault.slotKey(dacKey, slotIndex)]
    }

    fun captureUsbFactoryVaultIfAbsent(
        context: Context,
        dacKey: String,
        slotIndex: Int,
        hardwareProfile: PeEqCodec.Profile,
    ) {
        if (dacKey.isBlank() || hardwareProfile.bands.isEmpty()) return
        init(context)
        synchronized(prefLock) {
            val current = _settings.value.usbFactoryVault
            val updated = UsbNvramVault.captureIfAbsent(
                existing = current,
                dacKey = dacKey,
                slotIndex = slotIndex,
                hardwareProfile = hardwareProfile,
                nowMs = System.currentTimeMillis(),
            )
            if (updated !== current) {
                prefs?.edit()?.putString(KEY_USB_FACTORY_VAULT, UsbNvramVault.encodeVaultMap(updated))?.apply()
                _settings.update { it.copy(usbFactoryVault = updated) }
            }
        }
    }

    fun setUsbSlotName(context: Context, dacKey: String, slotIndex: Int, name: String?) {
        if (dacKey.isBlank()) return
        init(context)
        val key = UsbNvramVault.slotKey(dacKey, slotIndex)
        val clean = name?.trim()?.take(32).orEmpty()
        synchronized(prefLock) {
            val next = _settings.value.usbSlotNames.toMutableMap()
            if (clean.isEmpty()) next.remove(key) else next[key] = clean
            val immutable = next.toMap()
            prefs?.edit()?.putString(KEY_USB_SLOT_NAMES, encodeStringMap(immutable))?.apply()
            _settings.update { it.copy(usbSlotNames = immutable) }
        }
    }

    fun upsertIemRig(context: Context, rig: IemRigProfile) {
        init(context)
        val clean = rig.copy(name = rig.name.trim().take(48).ifEmpty { "My IEM" })
        synchronized(prefLock) {
            val existing = _settings.value.iemRigs
            val idx = existing.indexOfFirst { it.id == clean.id }
            val updated = if (idx >= 0) {
                existing.toMutableList().apply { this[idx] = clean }
            } else {
                (listOf(clean) + existing).take(64)
            }
            prefs?.edit()?.putString(KEY_IEM_RIGS, RigSwitchPlanner.encodeRigs(updated))?.apply()
            _settings.update { it.copy(iemRigs = updated) }
        }
    }

    fun deleteIemRig(context: Context, rigId: String) {
        init(context)
        synchronized(prefLock) {
            val updated = _settings.value.iemRigs.filterNot { it.id == rigId }
            val nextActive = _settings.value.activeRigIdByDac.filterValues { it != rigId }
            prefs?.edit()
                ?.putString(KEY_IEM_RIGS, RigSwitchPlanner.encodeRigs(updated))
                ?.putString(KEY_ACTIVE_RIG_BY_DAC, encodeStringMap(nextActive))
                ?.apply()
            _settings.update { it.copy(iemRigs = updated, activeRigIdByDac = nextActive) }
        }
    }

    fun setActiveRigForDac(context: Context, dacKey: String, rigId: String?) {
        if (dacKey.isBlank()) return
        init(context)
        synchronized(prefLock) {
            val next = _settings.value.activeRigIdByDac.toMutableMap()
            if (rigId.isNullOrBlank()) next.remove(dacKey) else next[dacKey] = rigId
            val immutable = next.toMap()
            prefs?.edit()?.putString(KEY_ACTIVE_RIG_BY_DAC, encodeStringMap(immutable))?.apply()
            _settings.update { it.copy(activeRigIdByDac = immutable) }
        }
    }

    fun importIemRigs(context: Context, incoming: List<IemRigProfile>): Int {
        if (incoming.isEmpty()) return 0
        init(context)
        synchronized(prefLock) {
            val existing = _settings.value.iemRigs
            val existingIds = existing.map { it.id }.toMutableSet()
            val toAdd = mutableListOf<IemRigProfile>()
            for (r in incoming) {
                val id = if (r.id.isBlank() || r.id in existingIds) UUID.randomUUID().toString() else r.id
                existingIds.add(id)
                toAdd.add(r.copy(id = id, name = r.name.trim().take(48).ifEmpty { "Imported Rig" }))
            }
            val updated = (toAdd + existing).take(64)
            prefs?.edit()?.putString(KEY_IEM_RIGS, RigSwitchPlanner.encodeRigs(updated))?.apply()
            _settings.update { it.copy(iemRigs = updated) }
            return toAdd.size
        }
    }

    internal fun encodeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        for ((k, v) in map) {
            obj.put(k, v)
        }
        return obj.toString()
    }

    internal fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val out = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k).trim()
                if (k.isNotBlank() && v.isNotEmpty()) out[k] = v
            }
            out
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun decodeIntList(raw: String?, expectedSize: Int): List<Int>? {
        if (raw.isNullOrBlank()) return null
        val parsed = raw.split(",").mapNotNull { it.trim().toIntOrNull() }
        return if (parsed.size == expectedSize) parsed else null
    }

    private fun finiteDouble(value: Float, fallback: Double = 0.0): Double =
        if (value.isFinite()) value.toDouble() else fallback

    private fun encodePresets(list: List<SavedEqPreset>): String {
        val arr = JSONArray()
        for (p in list) {
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            obj.put("preamp", finiteDouble(p.preampDb, 0.0))
            if (!p.sourceDevice.isNullOrBlank()) {
                obj.put("sourceDevice", p.sourceDevice)
            }
            val bArr = JSONArray()
            for (b in p.bands) {
                val bo = JSONObject()
                bo.put("f", b.freq.coerceIn(20, 20000))
                bo.put("g", finiteDouble(b.gainDb, 0.0))
                bo.put("q", finiteDouble(b.q, 1.0))
                bo.put("t", b.filterType.wireCode)
                bArr.put(bo)
            }
            obj.put("bands", bArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodePresets(raw: String?): List<SavedEqPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    try {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").trim()
                        val name = obj.optString("name").trim()
                        if (id.isEmpty() || name.isEmpty()) continue
                        val bArr = obj.optJSONArray("bands") ?: continue
                        val bands = buildList {
                            for (j in 0 until bArr.length()) {
                                try {
                                    val bo = bArr.optJSONObject(j) ?: continue
                                    val freq = bo.optInt("f", 1000).coerceIn(20, 20000)
                                    val gainRaw = bo.optDouble("g", 0.0)
                                    val qRaw = bo.optDouble("q", 1.0)
                                    val gainDb = (if (gainRaw.isFinite()) gainRaw.toFloat() else 0f).coerceIn(-12f, 12f)
                                    val q = (if (qRaw.isFinite()) qRaw.toFloat() else 1.0f).coerceIn(0.1f, 12f)
                                    add(
                                        PeEqCodec.Band(
                                            freq = freq,
                                            gainDb = gainDb,
                                            q = q,
                                            filterType = PeEqCodec.FilterType.fromWire(bo.optInt("t", 0))
                                                ?: PeEqCodec.FilterType.PEAKING,
                                        ),
                                    )
                                } catch (_: Throwable) {
                                }
                            }
                        }
                        if (bands.isEmpty()) continue
                        val preampRaw = obj.optDouble("preamp", 0.0)
                        val preampDb = (if (preampRaw.isFinite()) preampRaw.toFloat() else 0f).coerceIn(-12f, 12f)
                        add(
                            SavedEqPreset(
                                id = id,
                                name = name,
                                preampDb = preampDb,
                                bands = bands,
                                sourceDevice = obj.optString("sourceDevice").trim().ifEmpty { null },
                            ),
                        )
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun encodePerAppRules(list: List<PerAppProfileRule>): String {
        val arr = JSONArray()
        for (r in list) {
            val obj = JSONObject()
            obj.put("pkg", r.packageName)
            obj.put("label", r.appLabel)
            if (!r.ancModeName.isNullOrBlank()) obj.put("anc", r.ancModeName)
            if (!r.eqPresetId.isNullOrBlank()) obj.put("eq", r.eqPresetId)
            obj.put("revert", r.revertOnExit)
            if (!r.deviceScopeKey.isNullOrBlank()) obj.put("scope", r.deviceScopeKey)
            if (r.eqFlatBypass) obj.put("eqFlat", true)
            if (!r.btGainLevelName.isNullOrBlank()) obj.put("btGain", r.btGainLevelName)
            r.btSpatialEnabled?.let { obj.put("btSpatial", it) }
            r.btDynamicBassEnabled?.let { obj.put("btBass", it) }
            r.btLedEnabled?.let { obj.put("btLed", it) }
            r.usbAmpMode?.let { obj.put("usbAmp", it) }
            r.usbGainTier?.let { obj.put("usbGain", it) }
            r.usbDacFilterIndex?.let { obj.put("usbFilter", it) }
            r.usbMicEnc?.let { obj.put("usbEnc", it) }
            r.usbMicMonitor?.let { obj.put("usbMon", it) }
            if (!r.rigId.isNullOrBlank()) obj.put("rigId", r.rigId)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodePerAppRules(raw: String?): List<PerAppProfileRule> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pkg = obj.optString("pkg").trim()
                    if (pkg.isEmpty()) continue
                    add(
                        PerAppProfileRule(
                            packageName = pkg,
                            appLabel = obj.optString("label").trim().ifEmpty { pkg },
                            ancModeName = obj.optString("anc").trim().ifEmpty { null },
                            eqPresetId = obj.optString("eq").trim().ifEmpty { null },
                            revertOnExit = obj.optBoolean("revert", false),
                            deviceScopeKey = obj.optString("scope").trim().ifEmpty { null },
                            eqFlatBypass = obj.optBoolean("eqFlat", false),
                            btGainLevelName = obj.optString("btGain").trim().ifEmpty { null },
                            btSpatialEnabled = if (obj.has("btSpatial")) obj.optBoolean("btSpatial") else null,
                            btDynamicBassEnabled = if (obj.has("btBass")) obj.optBoolean("btBass") else null,
                            btLedEnabled = if (obj.has("btLed")) obj.optBoolean("btLed") else null,
                            usbAmpMode = if (obj.has("usbAmp")) obj.optInt("usbAmp").takeIf { it in 0..1 } else null,
                            usbGainTier = if (obj.has("usbGain")) obj.optInt("usbGain").takeIf { it in 0..2 } else null,
                            usbDacFilterIndex = if (obj.has("usbFilter")) obj.optInt("usbFilter").takeIf { it in 1..5 } else null,
                            usbMicEnc = if (obj.has("usbEnc")) obj.optBoolean("usbEnc") else null,
                            usbMicMonitor = if (obj.has("usbMon")) obj.optBoolean("usbMon") else null,
                            rigId = obj.optString("rigId").trim().ifEmpty { null },
                        ),
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
