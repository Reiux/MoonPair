package com.reiux.moonpair.prefs

import android.app.LocaleManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.provider.Settings
import androidx.annotation.StringRes
import com.reiux.moonpair.R
import java.util.Locale

enum class AppLanguage(val tag: String, val nativeName: String, @StringRes val labelRes: Int) {
    SYSTEM("", "System Default", R.string.lang_system),
    ENGLISH("en", "English", R.string.lang_english),
    CHINESE_SIMPLIFIED("zh-Hans", "简体中文", R.string.lang_zh_hans),
    CHINESE_TRADITIONAL("zh-Hant", "繁體中文", R.string.lang_zh_hant),
    ;

    companion object {
        fun fromTag(tag: String?): AppLanguage = when {
            tag.isNullOrBlank() -> SYSTEM
            tag.equals("en", ignoreCase = true) || tag.startsWith("en-", ignoreCase = true) -> ENGLISH
            tag.equals("zh-Hans", ignoreCase = true) ||
                tag.equals("zh-CN", ignoreCase = true) ||
                tag.equals("zh-SG", ignoreCase = true) ||
                tag.startsWith("zh-Hans", ignoreCase = true) -> CHINESE_SIMPLIFIED
            tag.equals("zh-Hant", ignoreCase = true) ||
                tag.equals("zh-TW", ignoreCase = true) ||
                tag.equals("zh-HK", ignoreCase = true) ||
                tag.equals("zh-MO", ignoreCase = true) ||
                tag.startsWith("zh-Hant", ignoreCase = true) -> CHINESE_TRADITIONAL
            else -> SYSTEM
        }
    }
}

object LocaleHelper {

    private fun getSystemProperty(key: String): String {
        return try {
            val cls = Class.forName("android.os.SystemProperties")
            val get = cls.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, key, "") as? String).orEmpty()
        } catch (_: Throwable) {
            ""
        }
    }

    /**
     * True on Xiaomi / Redmi / POCO devices running HyperOS or MIUI.
     * Used to auto-select the Miuix-powered HyperOS theme on first launch.
     */
    fun isHyperOsDevice(): Boolean {
        val mfr = Build.MANUFACTURER.lowercase(Locale.ROOT)
        val brand = Build.BRAND.lowercase(Locale.ROOT)
        val display = Build.DISPLAY.lowercase(Locale.ROOT)
        return mfr in setOf("xiaomi", "redmi", "poco", "blackshark") ||
            brand in setOf("xiaomi", "redmi", "poco") ||
            getSystemProperty("ro.mi.os.version.name").isNotEmpty() ||
            getSystemProperty("ro.miui.ui.version.name").isNotEmpty() ||
            display.contains("hyperos") ||
            display.contains("miui")
    }

    /**
     * Detects OEM Android skins (HyperOS/MIUI, ColorOS/RealmeUI/OxygenOS-ColorOS,
     * OriginOS/FuntouchOS, MagicOS/EMUI, Flyme, HiOS/XOS) that commonly hide or omit
     * Android's native per-app Language setting inside App Info.
     */
    fun isOemHidingAppLocale(): Boolean {
        val mfr = Build.MANUFACTURER.lowercase(Locale.ROOT)
        val brand = Build.BRAND.lowercase(Locale.ROOT)
        val display = Build.DISPLAY.lowercase(Locale.ROOT)

        if (mfr in setOf("xiaomi", "redmi", "poco", "blackshark") ||
            brand in setOf("xiaomi", "redmi", "poco") ||
            getSystemProperty("ro.miui.ui.version.name").isNotEmpty() ||
            getSystemProperty("ro.mi.os.version.name").isNotEmpty()
        ) {
            return true
        }

        if (mfr in setOf("oppo", "realme", "oneplus") ||
            brand in setOf("oppo", "realme", "oneplus") ||
            getSystemProperty("ro.build.version.oplusrom").isNotEmpty() ||
            getSystemProperty("ro.build.version.opporom").isNotEmpty()
        ) {
            return true
        }

        if (mfr in setOf("vivo", "iqoo") ||
            brand in setOf("vivo", "iqoo") ||
            getSystemProperty("ro.vivo.os.version").isNotEmpty()
        ) {
            return true
        }

        if (mfr in setOf("huawei", "honor") ||
            brand in setOf("huawei", "honor") ||
            getSystemProperty("ro.build.version.emui").isNotEmpty() ||
            getSystemProperty("ro.build.version.magic").isNotEmpty()
        ) {
            return true
        }

        if (mfr in setOf("meizu", "nubia", "tecno", "infinix", "itel") ||
            display.contains("hyperos") ||
            display.contains("miui") ||
            display.contains("coloros") ||
            display.contains("originos") ||
            display.contains("funtouch") ||
            display.contains("flyme")
        ) {
            return true
        }

        return false
    }

    /**
     * True on Android 13+ (including Android 16/17) devices whose App Info screen exposes
     * Android's native Per-App Language picker (Stock/Pixel/AOSP/OneUI).
     * False on Android 8–12 or custom skins (HyperOS, ColorOS, etc.) where we expose our
     * built-in language selector directly in Settings.
     */
    fun supportsNativeAppInfoLocale(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        if (isOemHidingAppLocale()) return false
        val intent = Intent(
            Settings.ACTION_APP_LOCALE_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        return intent.resolveActivity(context.packageManager) != null
    }

    fun openSystemAppLocaleSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeIntent = Intent(
                Settings.ACTION_APP_LOCALE_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (localeIntent.resolveActivity(context.packageManager) != null) {
                try {
                    context.startActivity(localeIntent)
                    return
                } catch (_: Throwable) {
                }
            }
        }
        try {
            val detailsIntent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(detailsIntent)
        } catch (_: Throwable) {
        }
    }

    fun getCurrentSystemPerAppLanguage(context: Context): AppLanguage {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = try {
                context.getSystemService(LocaleManager::class.java)?.applicationLocales
            } catch (_: Throwable) {
                null
            }
            if (locales != null && !locales.isEmpty) {
                return AppLanguage.fromTag(locales.get(0).toLanguageTag())
            }
            if (supportsNativeAppInfoLocale(context)) {
                return AppLanguage.SYSTEM
            }
        }
        return AppPreferences.readSavedLanguageDirect(context)
    }

    fun resolveActiveLocale(context: Context): Locale {
        val saved = AppPreferences.settings.value.appLanguage
        if (saved != AppLanguage.SYSTEM) {
            return Locale.forLanguageTag(saved.tag)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val appLocales = try {
                context.getSystemService(LocaleManager::class.java)?.applicationLocales
            } catch (_: Throwable) {
                null
            }
            if (appLocales != null && !appLocales.isEmpty) {
                appLocales.get(0)?.let { return it }
            }
        }
        return context.resources.configuration.locales.get(0) ?: Locale.getDefault()
    }

    fun applyInAppLanguage(context: Context, language: AppLanguage) {
        AppPreferences.setAppLanguage(context, language)
        com.reiux.moonpair.network.TargetLibraryRepository.invalidateLocalizationCache()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val lm = context.getSystemService(LocaleManager::class.java)
                if (lm != null) {
                    lm.applicationLocales = if (language == AppLanguage.SYSTEM) {
                        LocaleList.getEmptyLocaleList()
                    } else {
                        LocaleList.forLanguageTags(language.tag)
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun wrapContext(base: Context): Context {
        // On devices using native App Info per-app locale (API 33+ non-OEM), Android already
        // applies the user's chosen LocaleManager locale automatically unless an in-app
        // override was explicitly saved.
        val saved = AppPreferences.readSavedLanguageDirect(base)
        if (saved == AppLanguage.SYSTEM) return base

        val locale = Locale.forLanguageTag(saved.tag)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }
}
