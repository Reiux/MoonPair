package com.reiux.moonpair.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.DynamicScheme
import com.materialkolor.scheme.SchemeContent
import com.materialkolor.scheme.SchemeExpressive
import com.materialkolor.scheme.SchemeFidelity
import com.materialkolor.scheme.SchemeFruitSalad
import com.materialkolor.scheme.SchemeMonochrome
import com.materialkolor.scheme.SchemeNeutral
import com.materialkolor.scheme.SchemeRainbow
import com.materialkolor.scheme.SchemeTonalSpot
import com.materialkolor.scheme.SchemeVibrant
import com.reiux.moonpair.prefs.AppColorSpec
import com.reiux.moonpair.prefs.AppPaletteStyle
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import java.util.concurrent.ConcurrentHashMap

data class SeedColorPreset(
    val key: String,
    val color: Color,
)

/**
 * 18 curated seed colors (adapted from InstallerX-Revived's PresetColors with HyperOS blue).
 */
val PRESET_SEED_COLORS: List<SeedColorPreset> = listOf(
    SeedColorPreset("hyper_blue", Color(0xFF3482FF)),
    SeedColorPreset("default", Color(0xFF4A672D)),
    SeedColorPreset("pink", Color(0xFFB94073)),
    SeedColorPreset("red", Color(0xFFBA1A1A)),
    SeedColorPreset("orange", Color(0xFF944A00)),
    SeedColorPreset("amber", Color(0xFF8C5300)),
    SeedColorPreset("yellow", Color(0xFF795900)),
    SeedColorPreset("lime", Color(0xFF5E6400)),
    SeedColorPreset("green", Color(0xFF006D39)),
    SeedColorPreset("cyan", Color(0xFF006A64)),
    SeedColorPreset("teal", Color(0xFF006874)),
    SeedColorPreset("light_blue", Color(0xFF00639B)),
    SeedColorPreset("blue", Color(0xFF335BBC)),
    SeedColorPreset("indigo", Color(0xFF5355A9)),
    SeedColorPreset("purple", Color(0xFF6750A4)),
    SeedColorPreset("deep_purple", Color(0xFF7E42A4)),
    SeedColorPreset("blue_grey", Color(0xFF575D7E)),
    SeedColorPreset("brown", Color(0xFF7D524A)),
)

object ColorSpecEngine {

    private val schemeCache = ConcurrentHashMap<String, ColorScheme>()
    private val dynamicColors = MaterialDynamicColors()

    fun toMiuixPaletteStyle(style: AppPaletteStyle): ThemePaletteStyle = when (style) {
        AppPaletteStyle.SYSTEM,
        AppPaletteStyle.TONAL_SPOT -> ThemePaletteStyle.TonalSpot
        AppPaletteStyle.NEUTRAL -> ThemePaletteStyle.Neutral
        AppPaletteStyle.VIBRANT -> ThemePaletteStyle.Vibrant
        AppPaletteStyle.EXPRESSIVE -> ThemePaletteStyle.Expressive
        AppPaletteStyle.RAINBOW -> ThemePaletteStyle.Rainbow
        AppPaletteStyle.FRUIT_SALAD -> ThemePaletteStyle.FruitSalad
        AppPaletteStyle.MONOCHROME -> ThemePaletteStyle.Monochrome
        AppPaletteStyle.FIDELITY -> ThemePaletteStyle.Fidelity
        AppPaletteStyle.CONTENT -> ThemePaletteStyle.Content
    }

    fun toMiuixColorSpec(palette: AppPaletteStyle, preferred: AppColorSpec): ThemeColorSpec {
        return when (palette.effectiveSpec(preferred)) {
            AppColorSpec.SPEC_2021 -> ThemeColorSpec.Spec2021
            AppColorSpec.SPEC_2025 -> ThemeColorSpec.Spec2025
        }
    }

    fun resolveExpressiveColorScheme(
        context: Context,
        seedColor: Color,
        isDark: Boolean,
        useDynamicColor: Boolean,
        palette: AppPaletteStyle,
        preferredSpec: AppColorSpec,
    ): ColorScheme {
        if (useDynamicColor && palette == AppPaletteStyle.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        return generateMaterialColorScheme(
            seedColor = seedColor,
            isDark = isDark,
            palette = palette,
            preferredSpec = preferredSpec,
        )
    }

    fun generateMaterialColorScheme(
        seedColor: Color,
        isDark: Boolean,
        palette: AppPaletteStyle,
        preferredSpec: AppColorSpec,
    ): ColorScheme {
        val effectiveSpec = palette.effectiveSpec(preferredSpec)
        val argb = seedColor.toArgb()
        val key = "${argb}_${isDark}_${palette.name}_${effectiveSpec.name}"
        schemeCache[key]?.let { return it }

        val specVersion = when (effectiveSpec) {
            AppColorSpec.SPEC_2021 -> ColorSpec.SpecVersion.SPEC_2021
            AppColorSpec.SPEC_2025 -> ColorSpec.SpecVersion.SPEC_2025
        }
        val hct = Hct.fromInt(argb)
        val scheme: DynamicScheme = when (palette) {
            AppPaletteStyle.SYSTEM,
            AppPaletteStyle.TONAL_SPOT -> SchemeTonalSpot(hct, isDark, 0.0, specVersion)
            AppPaletteStyle.NEUTRAL -> SchemeNeutral(hct, isDark, 0.0, specVersion)
            AppPaletteStyle.VIBRANT -> SchemeVibrant(hct, isDark, 0.0, specVersion)
            AppPaletteStyle.EXPRESSIVE -> SchemeExpressive(hct, isDark, 0.0, specVersion)
            AppPaletteStyle.RAINBOW -> SchemeRainbow(hct, isDark, 0.0, specVersion)
            AppPaletteStyle.FRUIT_SALAD -> SchemeFruitSalad(hct, isDark, 0.0, specVersion)
            AppPaletteStyle.MONOCHROME -> SchemeMonochrome(hct, isDark, 0.0, specVersion)
            AppPaletteStyle.FIDELITY -> SchemeFidelity(hct, isDark, 0.0, specVersion)
            AppPaletteStyle.CONTENT -> SchemeContent(hct, isDark, 0.0, specVersion)
        }

        val c = dynamicColors
        val built = ColorScheme(
            primary = Color(c.primary().getArgb(scheme)),
            onPrimary = Color(c.onPrimary().getArgb(scheme)),
            primaryContainer = Color(c.primaryContainer().getArgb(scheme)),
            onPrimaryContainer = Color(c.onPrimaryContainer().getArgb(scheme)),
            inversePrimary = Color(c.inversePrimary().getArgb(scheme)),
            secondary = Color(c.secondary().getArgb(scheme)),
            onSecondary = Color(c.onSecondary().getArgb(scheme)),
            secondaryContainer = Color(c.secondaryContainer().getArgb(scheme)),
            onSecondaryContainer = Color(c.onSecondaryContainer().getArgb(scheme)),
            tertiary = Color(c.tertiary().getArgb(scheme)),
            onTertiary = Color(c.onTertiary().getArgb(scheme)),
            tertiaryContainer = Color(c.tertiaryContainer().getArgb(scheme)),
            onTertiaryContainer = Color(c.onTertiaryContainer().getArgb(scheme)),
            background = Color(c.background().getArgb(scheme)),
            onBackground = Color(c.onBackground().getArgb(scheme)),
            surface = Color(c.surface().getArgb(scheme)),
            onSurface = Color(c.onSurface().getArgb(scheme)),
            surfaceVariant = Color(c.surfaceVariant().getArgb(scheme)),
            onSurfaceVariant = Color(c.onSurfaceVariant().getArgb(scheme)),
            surfaceTint = Color(c.surfaceTint().getArgb(scheme)),
            inverseSurface = Color(c.inverseSurface().getArgb(scheme)),
            inverseOnSurface = Color(c.inverseOnSurface().getArgb(scheme)),
            error = Color(c.error().getArgb(scheme)),
            onError = Color(c.onError().getArgb(scheme)),
            errorContainer = Color(c.errorContainer().getArgb(scheme)),
            onErrorContainer = Color(c.onErrorContainer().getArgb(scheme)),
            outline = Color(c.outline().getArgb(scheme)),
            outlineVariant = Color(c.outlineVariant().getArgb(scheme)),
            scrim = Color(c.scrim().getArgb(scheme)),
            surfaceBright = Color(c.surfaceBright().getArgb(scheme)),
            surfaceDim = Color(c.surfaceDim().getArgb(scheme)),
            surfaceContainer = Color(c.surfaceContainer().getArgb(scheme)),
            surfaceContainerHigh = Color(c.surfaceContainerHigh().getArgb(scheme)),
            surfaceContainerHighest = Color(c.surfaceContainerHighest().getArgb(scheme)),
            surfaceContainerLow = Color(c.surfaceContainerLow().getArgb(scheme)),
            surfaceContainerLowest = Color(c.surfaceContainerLowest().getArgb(scheme)),
            primaryFixed = Color(c.primaryFixed().getArgb(scheme)),
            primaryFixedDim = Color(c.primaryFixedDim().getArgb(scheme)),
            onPrimaryFixed = Color(c.onPrimaryFixed().getArgb(scheme)),
            onPrimaryFixedVariant = Color(c.onPrimaryFixedVariant().getArgb(scheme)),
            secondaryFixed = Color(c.secondaryFixed().getArgb(scheme)),
            secondaryFixedDim = Color(c.secondaryFixedDim().getArgb(scheme)),
            onSecondaryFixed = Color(c.onSecondaryFixed().getArgb(scheme)),
            onSecondaryFixedVariant = Color(c.onSecondaryFixedVariant().getArgb(scheme)),
            tertiaryFixed = Color(c.tertiaryFixed().getArgb(scheme)),
            tertiaryFixedDim = Color(c.tertiaryFixedDim().getArgb(scheme)),
            onTertiaryFixed = Color(c.onTertiaryFixed().getArgb(scheme)),
            onTertiaryFixedVariant = Color(c.onTertiaryFixedVariant().getArgb(scheme)),
        )
        schemeCache[key] = built
        return built
    }
}
