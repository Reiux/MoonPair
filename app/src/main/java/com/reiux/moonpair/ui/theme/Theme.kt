package com.reiux.moonpair.ui.theme

import android.app.Activity
import android.content.ContextWrapper
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.reiux.moonpair.R
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppThemeMode
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.StudioAccent
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.LocalContentColor as MiuixLocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

// 100% SIL OFL Open-Source Fonts (Google Fonts static TTFs)
val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_regular, FontWeight.Light),
    Font(R.font.plus_jakarta_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_bold, FontWeight.ExtraBold),
)

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Light),
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_medium, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
    Font(R.font.space_grotesk_bold, FontWeight.ExtraBold),
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

val DotoDisplayFamily = FontFamily(
    Font(R.font.doto_regular, FontWeight.Normal),
    Font(R.font.doto_bold, FontWeight.Medium),
    Font(R.font.doto_bold, FontWeight.SemiBold),
    Font(R.font.doto_bold, FontWeight.Bold),
)

@Immutable
data class MoondropDesignTokens(
    val style: AppThemeStyle,
    val studioAccent: StudioAccent,
    val isDark: Boolean,
    val accent: Color,
    val accentBright: Color,
    val accentOn: Color,
    val accentFill: Color,
    val accentSecondary: Color,
    val canvas: Color,
    val card: Color,
    val cardElevated: Color,
    val track: Color,
    val glass: Color,
    val border: Color,
    val divider: Color,
    val fgPrimary: Color,
    val fgSecondary: Color,
    val fgMuted: Color,
    val batteryGood: Color,
    val batteryWarn: Color,
    val batteryLow: Color,
    val auraLeft: Color,
    val auraRight: Color,
    val eqCurveStart: Color,
    val eqCurveEnd: Color,
    val bannerPrimaryStart: Color,
    val bannerPrimaryEnd: Color,
    val bannerSecondaryStart: Color,
    val bannerSecondaryEnd: Color,
    val cardRadius: Dp,
    val innerRadius: Dp,
    val cardBorderWidth: Dp,
    val monoFont: FontFamily,
    val displayFont: FontFamily,
)

private val FallbackExpressiveDarkColors = darkColorScheme(
    primary = Color(0xFFB0C6FF),
    onPrimary = Color(0xFF002D6F),
    primaryContainer = Color(0xFF1F428F),
    onPrimaryContainer = Color(0xFFD9E2FF),
    secondary = Color(0xFFC0C6DC),
    onSecondary = Color(0xFF293042),
    secondaryContainer = Color(0xFF404659),
    onSecondaryContainer = Color(0xFFDCE2F9),
    tertiary = Color(0xFFE0BBDD),
    onTertiary = Color(0xFF412742),
    tertiaryContainer = Color(0xFF593E5A),
    onTertiaryContainer = Color(0xFFFDD7FA),
    surface = Color(0xFF121318),
    onSurface = Color(0xFFE3E2E9),
    surfaceVariant = Color(0xFF44464F),
    onSurfaceVariant = Color(0xFFC5C6D0),
)

private fun studioColorScheme(dark: Boolean, accent: StudioAccent): ColorScheme {
    val isGold = accent == StudioAccent.CHAMPAGNE
    return if (dark) {
        val primary = if (isGold) Color(0xFFF2C272) else Color(0xFF00CBEB)
        val onPrimary = if (isGold) Color(0xFF1A1408) else Color(0xFF00161C)
        val secondary = if (isGold) Color(0xFFE09F45) else Color(0xFF3A82F6)
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.copy(alpha = 0.20f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color(0xFF101218),
            secondaryContainer = Color(0xFF23262E),
            onSecondaryContainer = Color(0xFFF2F3F7),
            tertiary = if (isGold) Color(0xFF8AA8D6) else Color(0xFF7B68EE),
            onTertiary = if (isGold) Color(0xFF0E1B2E) else Color.White,
            tertiaryContainer = Color(0xFF222531),
            onTertiaryContainer = Color(0xFFDCE4F5),
            background = Color(0xFF0B0C10),
            onBackground = Color(0xFFF5F6FA),
            surface = Color(0xFF0B0C10),
            onSurface = Color(0xFFF5F6FA),
            surfaceVariant = Color(0xFF23262F),
            onSurfaceVariant = Color(0xFFA5A8B3),
            surfaceContainerLowest = Color(0xFF0E1015),
            surfaceContainerLow = Color(0xFF13151B),
            surfaceContainer = Color(0xFF171920),
            surfaceContainerHigh = Color(0xFF1E212A),
            surfaceContainerHighest = Color(0xFF282C36),
            outline = Color(0x40FFFFFF),
            outlineVariant = Color(0x1AFFFFFF),
            error = Color(0xFFE55B54),
            onError = Color.White,
            inverseSurface = Color(0xFF2E313B),
            inverseOnSurface = Color(0xFFFFFFFF),
            inversePrimary = primary,
        )
    } else {
        val primary = if (isGold) Color(0xFFC28725) else Color(0xFF009EC2)
        val secondary = if (isGold) Color(0xFF8C6223) else Color(0xFF2564F0)
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = if (isGold) Color(0xFF7A500B) else Color(0xFF00647D),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFECEEF4),
            onSecondaryContainer = Color(0xFF14161D),
            tertiary = Color(0xFF5D6B89),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFE8ECF5),
            onTertiaryContainer = Color(0xFF1E273B),
            background = Color(0xFFF3F4F8),
            onBackground = Color(0xFF14161D),
            surface = Color(0xFFF3F4F8),
            onSurface = Color(0xFF14161D),
            surfaceVariant = Color(0xFFEAEDF3),
            onSurfaceVariant = Color(0xFF5C606D),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF8F9FC),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFFFFFFF),
            surfaceContainerHighest = Color(0xFFEBEEF4),
            outline = Color(0x3814161D),
            outlineVariant = Color(0x1614161D),
            error = Color(0xFFD93F39),
            onError = Color.White,
            inverseSurface = Color(0xFF191C24),
            inverseOnSurface = Color.White,
            inversePrimary = primary,
        )
    }
}

private fun monolithColorScheme(dark: Boolean): ColorScheme {
    val crimson = Color(0xFFD71921)
    return if (dark) {
        darkColorScheme(
            primary = crimson,
            onPrimary = Color.White,
            primaryContainer = Color(0x2BD71921),
            onPrimaryContainer = Color(0xFFFF6B70),
            secondary = Color(0xFFF2F0F4),
            onSecondary = Color(0xFF06080A),
            secondaryContainer = Color(0xFF2B2D2F),
            onSecondaryContainer = Color(0xFFF2F0F4),
            tertiary = Color(0xFFA0A0A6),
            onTertiary = Color(0xFF06080A),
            tertiaryContainer = Color(0xFF222426),
            onTertiaryContainer = Color(0xFFE0E0E5),
            background = Color(0xFF000000),
            onBackground = Color(0xFFF2F0F4),
            surface = Color(0xFF000000),
            onSurface = Color(0xFFF2F0F4),
            surfaceVariant = Color(0xFF26282B),
            onSurfaceVariant = Color(0xFF919094),
            surfaceContainerLowest = Color(0xFF08090B),
            surfaceContainerLow = Color(0xFF121315),
            surfaceContainer = Color(0xFF16181A),
            surfaceContainerHigh = Color(0xFF1D1F22),
            surfaceContainerHighest = Color(0xFF2B2D2F),
            outline = Color(0xFF484848),
            outlineVariant = Color(0xFF2D2F32),
            error = crimson,
            onError = Color.White,
            inverseSurface = Color(0xFFF2F0F4),
            inverseOnSurface = Color(0xFF06080A),
            inversePrimary = crimson,
        )
    } else {
        lightColorScheme(
            primary = crimson,
            onPrimary = Color.White,
            primaryContainer = Color(0x1CD71921),
            onPrimaryContainer = Color(0xFFB51219),
            secondary = Color(0xFF121315),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE6E8EA),
            onSecondaryContainer = Color(0xFF06080A),
            tertiary = Color(0xFF5A5C60),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFE9EBEE),
            onTertiaryContainer = Color(0xFF1C1C1C),
            background = Color(0xFFF0F2F2),
            onBackground = Color(0xFF06080A),
            surface = Color(0xFFF0F2F2),
            onSurface = Color(0xFF06080A),
            surfaceVariant = Color(0xFFE5E7E9),
            onSurfaceVariant = Color(0xFF52545A),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF7F8F9),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFFFFFFF),
            surfaceContainerHighest = Color(0xFFE4E6E8),
            outline = Color(0xFFC4C6CA),
            outlineVariant = Color(0xFFDCDEDF),
            error = crimson,
            onError = Color.White,
            inverseSurface = Color(0xFF121315),
            inverseOnSurface = Color(0xFFF2F0F4),
            inversePrimary = crimson,
        )
    }
}

private fun hyperOsColorScheme(dark: Boolean): ColorScheme {
    return if (dark) {
        darkColorScheme(
            primary = Color(0xFF277AF7),
            onPrimary = Color.White,
            primaryContainer = Color(0xFF2B3B54),
            onPrimaryContainer = Color(0xFF6BA8FF),
            secondary = Color(0xFF505050),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF2D2D2D),
            onSecondaryContainer = Color(0xFFE9E9E9),
            tertiary = Color(0xFF5DAAFF),
            onTertiary = Color(0xFF081B33),
            tertiaryContainer = Color(0xFF1F2D42),
            onTertiaryContainer = Color(0xFFAECDFF),
            background = Color.Black,
            onBackground = Color(0xFFF2F2F2),
            surface = Color.Black,
            onSurface = Color(0xFFF2F2F2),
            surfaceVariant = Color(0xFF242424),
            onSurfaceVariant = Color(0xFF9E9E9E),
            surfaceContainerLowest = Color(0xFF0A0A0A),
            surfaceContainerLow = Color(0xFF181818),
            surfaceContainer = Color(0xFF222222),
            surfaceContainerHigh = Color(0xFF2A2A2A),
            surfaceContainerHighest = Color(0xFF343434),
            outline = Color(0xFF404040),
            outlineVariant = Color(0xFF343434),
            error = Color(0xFFF12522),
            onError = Color.White,
            inverseSurface = Color(0xFFF2F2F2),
            inverseOnSurface = Color.Black,
            inversePrimary = Color(0xFF3482FF),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF3482FF),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFEAF2FF),
            onPrimaryContainer = Color(0xFF1A62D6),
            secondary = Color(0xFF6B7280),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFF0F0F0),
            onSecondaryContainer = Color(0xFF1A1A1A),
            tertiary = Color(0xFF5D9BFF),
            onTertiary = Color(0xFF081B33),
            tertiaryContainer = Color(0xFFEAF2FF),
            onTertiaryContainer = Color(0xFF3482FF),
            background = Color(0xFFF7F7F7),
            onBackground = Color(0xFF000000),
            surface = Color(0xFFF7F7F7),
            onSurface = Color(0xFF000000),
            surfaceVariant = Color(0xFFECECEC),
            onSurfaceVariant = Color(0xFF666666),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFFFFFFF),
            surfaceContainerHighest = Color(0xFFEBEBEB),
            outline = Color(0xFFD9D9D9),
            outlineVariant = Color(0xFFE5E5E5),
            error = Color(0xFFE94634),
            onError = Color.White,
            inverseSurface = Color(0xFF1C1C1E),
            inverseOnSurface = Color.White,
            inversePrimary = Color(0xFF5D9BFF),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    largeIncreased = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(32.dp),
    extraExtraLarge = RoundedCornerShape(48.dp),
)

private val HyperOsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val MonolithShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val AppTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 36.sp,
        lineHeight = 44.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.2).sp,
    ),
    headlineLarge = TextStyle(
        fontSize = 32.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.25).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.15.sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.2.sp,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
    ),
    displayLargeEmphasized = TextStyle(
        fontSize = 57.sp,
        lineHeight = 64.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.25).sp,
    ),
    displayMediumEmphasized = TextStyle(
        fontSize = 45.sp,
        lineHeight = 52.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.2).sp,
    ),
    displaySmallEmphasized = TextStyle(
        fontSize = 36.sp,
        lineHeight = 44.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.4).sp,
    ),
    headlineLargeEmphasized = TextStyle(
        fontSize = 32.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.3).sp,
    ),
    headlineMediumEmphasized = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.25).sp,
    ),
    headlineSmallEmphasized = TextStyle(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
    ),
    titleLargeEmphasized = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.15).sp,
    ),
    titleMediumEmphasized = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.sp,
    ),
    titleSmallEmphasized = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.05.sp,
    ),
    bodyLargeEmphasized = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.15.sp,
    ),
    bodyMediumEmphasized = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodySmallEmphasized = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
    ),
    labelLargeEmphasized = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.05.sp,
    ),
    labelMediumEmphasized = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.2.sp,
    ),
    labelSmallEmphasized = TextStyle(
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.3.sp,
    ),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val StudioTypography = Typography(
    displayLarge = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    displayMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    displaySmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineLarge = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
    headlineMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    headlineSmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp),
    titleLarge = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal),
    displayLargeEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    displayMediumEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp),
    displaySmallEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
    headlineLargeEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.25).sp),
    headlineMediumEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp),
    headlineSmallEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.1).sp),
    titleLargeEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold),
    titleMediumEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
    titleSmallEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
    bodyLargeEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyMediumEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
    bodySmallEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium),
    labelLargeEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold),
    labelMediumEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmallEmphasized = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val MonolithTypography = Typography(
    displayLarge = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
    displayMedium = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp),
    displaySmall = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
    headlineLarge = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
    headlineMedium = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
    headlineSmall = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
    titleLarge = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp),
    titleMedium = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.2.sp),
    displayLargeEmphasized = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp),
    displayMediumEmphasized = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp),
    displaySmallEmphasized = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp),
    headlineLargeEmphasized = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp),
    headlineMediumEmphasized = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp),
    headlineSmallEmphasized = TextStyle(fontFamily = DotoDisplayFamily, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp),
    titleLargeEmphasized = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp),
    titleMediumEmphasized = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
    titleSmallEmphasized = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
    bodyLargeEmphasized = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyMediumEmphasized = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
    bodySmallEmphasized = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium),
    labelLargeEmphasized = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
    labelMediumEmphasized = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp),
    labelSmallEmphasized = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
)

private fun applyAmoledToColorScheme(scheme: ColorScheme): ColorScheme = scheme.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF1A1B20),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0B0E),
    surfaceContainer = Color(0xFF111216),
    surfaceContainerHigh = Color(0xFF17181E),
    surfaceContainerHighest = Color(0xFF22242C),
)

private fun buildDesignTokens(
    style: AppThemeStyle,
    accentChoice: StudioAccent,
    dark: Boolean,
    amoled: Boolean,
    scheme: ColorScheme,
): MoondropDesignTokens = when (style) {
    AppThemeStyle.EXPRESSIVE -> MoondropDesignTokens(
        style = style,
        studioAccent = accentChoice,
        isDark = dark,
        accent = scheme.primary,
        accentBright = scheme.primary,
        accentOn = scheme.onPrimary,
        accentFill = scheme.primary.copy(alpha = if (dark) 0.18f else 0.13f),
        accentSecondary = scheme.tertiary,
        canvas = if (dark && amoled) Color.Black else scheme.surface,
        card = if (dark && amoled) Color(0xFF111216) else scheme.surfaceContainer,
        cardElevated = if (dark && amoled) Color(0xFF17181E) else scheme.surfaceContainerHigh,
        track = if (dark && amoled) Color(0xFF22242C) else scheme.surfaceContainerHighest,
        glass = if (dark && amoled) Color(0xFF17181E) else scheme.surfaceContainerHigh,
        border = scheme.outlineVariant,
        divider = scheme.outlineVariant,
        fgPrimary = scheme.onSurface,
        fgSecondary = scheme.onSurfaceVariant,
        fgMuted = scheme.onSurfaceVariant.copy(alpha = 0.78f),
        batteryGood = scheme.primary,
        batteryWarn = scheme.tertiary,
        batteryLow = scheme.error,
        auraLeft = Color.Transparent,
        auraRight = Color.Transparent,
        eqCurveStart = scheme.primary,
        eqCurveEnd = scheme.tertiary,
        bannerPrimaryStart = scheme.primaryContainer,
        bannerPrimaryEnd = scheme.primaryContainer,
        bannerSecondaryStart = scheme.secondaryContainer,
        bannerSecondaryEnd = scheme.secondaryContainer,
        cardRadius = 24.dp,
        innerRadius = 14.dp,
        cardBorderWidth = 0.dp,
        monoFont = JetBrainsMonoFamily,
        displayFont = FontFamily.Default,
    )

    AppThemeStyle.HYPEROS -> {
        val pureBlack = dark && amoled
        MoondropDesignTokens(
            style = style,
            studioAccent = accentChoice,
            isDark = dark,
            accent = scheme.primary,
            accentBright = scheme.primary,
            accentOn = scheme.onPrimary,
            accentFill = scheme.primary.copy(alpha = if (dark) 0.18f else 0.12f),
            accentSecondary = scheme.primary,
            canvas = if (dark) Color.Black else scheme.surface,
            card = when {
                pureBlack -> Color(0xFF121316)
                else -> scheme.surfaceContainer
            },
            cardElevated = when {
                pureBlack -> Color(0xFF1A1B20)
                else -> scheme.surfaceContainerHigh
            },
            track = when {
                pureBlack -> Color(0xFF1E2026)
                else -> scheme.surfaceContainerHighest
            },
            glass = if (pureBlack) Color(0xFF1A1B20) else scheme.surfaceContainer,
            border = if (dark) Color(0x1AFFFFFF) else Color(0x12000000),
            divider = scheme.outlineVariant,
            fgPrimary = scheme.onSurface,
            fgSecondary = scheme.onSurfaceVariant,
            fgMuted = scheme.onSurfaceVariant.copy(alpha = 0.72f),
            batteryGood = if (dark) Color(0xFF34C759) else Color(0xFF28B446),
            batteryWarn = Color(0xFFFF9500),
            batteryLow = scheme.error,
            auraLeft = Color.Transparent,
            auraRight = Color.Transparent,
            eqCurveStart = scheme.tertiary,
            eqCurveEnd = scheme.primary,
            bannerPrimaryStart = scheme.primary,
            bannerPrimaryEnd = scheme.tertiary,
            bannerSecondaryStart = scheme.primaryContainer,
            bannerSecondaryEnd = scheme.primary,
            cardRadius = 16.dp,
            innerRadius = 12.dp,
            cardBorderWidth = 0.dp,
            monoFont = JetBrainsMonoFamily,
            displayFont = FontFamily.Default,
        )
    }

    AppThemeStyle.STUDIO -> {
        val isGold = accentChoice == StudioAccent.CHAMPAGNE
        val primaryAccent = if (isGold) {
            if (dark) Color(0xFFF2C272) else Color(0xFFC28725)
        } else {
            if (dark) Color(0xFF00CBEB) else Color(0xFF009EC2)
        }
        val brightAccent = if (isGold) Color(0xFFFFDE9E) else Color(0xFF5FE9FF)
        val deepAccent = if (isGold) Color(0xFFD68D2E) else Color(0xFF2564F0)
        val pureBlack = dark && amoled
        MoondropDesignTokens(
            style = style,
            studioAccent = accentChoice,
            isDark = dark,
            accent = primaryAccent,
            accentBright = brightAccent,
            accentOn = if (dark) (if (isGold) Color(0xFF1A1408) else Color(0xFF00161C)) else Color.White,
            accentFill = primaryAccent.copy(alpha = if (dark) 0.18f else 0.13f),
            accentSecondary = deepAccent,
            canvas = when {
                pureBlack -> Color.Black
                dark -> Color(0xFF0B0C10)
                else -> Color(0xFFF3F4F8)
            },
            card = when {
                pureBlack -> Color(0xFF0E1015)
                dark -> Color(0xFF171920)
                else -> Color(0xFFFFFFFF)
            },
            cardElevated = when {
                pureBlack -> Color(0xFF161820)
                dark -> Color(0xFF20232C)
                else -> Color(0xFFFFFFFF)
            },
            track = when {
                pureBlack -> Color(0xFF1D202A)
                dark -> Color(0xFF262A34)
                else -> Color(0xFFEDF0F5)
            },
            glass = if (dark) Color(0x20FFFFFF) else Color(0xC2FFFFFF),
            border = if (dark) Color(0x18FFFFFF) else Color(0x1414161D),
            divider = if (dark) Color(0x18FFFFFF) else Color(0x1414161D),
            fgPrimary = if (dark) Color(0xFFF5F6FA) else Color(0xFF14161D),
            fgSecondary = if (dark) Color(0xFFB5B9C4) else Color(0xFF525663),
            fgMuted = if (dark) Color(0xFF7D8291) else Color(0xFF7D8290),
            batteryGood = if (dark) Color(0xFF47C766) else Color(0xFF2FA84F),
            batteryWarn = Color(0xFFE89A2C),
            batteryLow = Color(0xFFE55B54),
            auraLeft = if (isGold) {
                when {
                    pureBlack -> Color(0xFF332612)
                    dark -> Color(0xFF4F3B1D)
                    else -> Color(0xFFF3DFC0)
                }
            } else {
                when {
                    pureBlack -> Color(0xFF0F2D3D)
                    dark -> Color(0xFF18455E)
                    else -> Color(0xFFBBE4F7)
                }
            },
            auraRight = if (isGold) {
                when {
                    pureBlack -> Color(0xFF1A1E33)
                    dark -> Color(0xFF292E4A)
                    else -> Color(0xFFD6DCF0)
                }
            } else {
                when {
                    pureBlack -> Color(0xFF1C2045)
                    dark -> Color(0xFF2E336B)
                    else -> Color(0xFFD3DDF7)
                }
            },
            eqCurveStart = if (isGold) Color(0xFFFFE09A) else Color(0xFF2CE2FF),
            eqCurveEnd = if (isGold) Color(0xFFD48824) else Color(0xFF2564F0),
            bannerPrimaryStart = if (isGold) Color(0xFF2B2520) else Color(0xFF1B5EE6),
            bannerPrimaryEnd = if (isGold) Color(0xFF5E4520) else Color(0xFF12B7D9),
            bannerSecondaryStart = if (isGold) Color(0xFF21263B) else Color(0xFF2E38DF),
            bannerSecondaryEnd = if (isGold) Color(0xFF3E355C) else Color(0xFF681AE3),
            cardRadius = 20.dp,
            innerRadius = 12.dp,
            cardBorderWidth = 0.5.dp,
            monoFont = JetBrainsMonoFamily,
            displayFont = PlusJakartaSansFamily,
        )
    }

    AppThemeStyle.MONOLITH -> {
        val crimson = Color(0xFFD71921)
        val pureBlack = dark && amoled
        MoondropDesignTokens(
            style = style,
            studioAccent = accentChoice,
            isDark = dark,
            accent = crimson,
            accentBright = Color(0xFFFF3B42),
            accentOn = Color.White,
            accentFill = crimson.copy(alpha = if (dark) 0.22f else 0.12f),
            accentSecondary = if (dark) Color(0xFFF2F0F4) else Color(0xFF06080A),
            canvas = if (dark) Color(0xFF000000) else Color(0xFFF0F2F2),
            card = when {
                pureBlack -> Color(0xFF0B0C0E)
                dark -> Color(0xFF16181A)
                else -> Color(0xFFFFFFFF)
            },
            cardElevated = when {
                pureBlack -> Color(0xFF131518)
                dark -> Color(0xFF1E2023)
                else -> Color(0xFFFFFFFF)
            },
            track = when {
                pureBlack -> Color(0xFF1C1E22)
                dark -> Color(0xFF25272A)
                else -> Color(0xFFE7E9EB)
            },
            glass = when {
                pureBlack -> Color(0xFF0B0C0E)
                dark -> Color(0xFF16181A)
                else -> Color(0xFFFFFFFF)
            },
            border = if (dark) Color(0xFF323539) else Color(0xFFD3D6DA),
            divider = if (dark) Color(0xFF2A2C30) else Color(0xFFDCDEE2),
            fgPrimary = if (dark) Color(0xFFF2F0F4) else Color(0xFF06080A),
            fgSecondary = if (dark) Color(0xFFA7A7AC) else Color(0xFF4D4F54),
            fgMuted = if (dark) Color(0xFF727378) else Color(0xFF777A80),
            batteryGood = if (dark) Color(0xFF4CAF50) else Color(0xFF389A3E),
            batteryWarn = Color(0xFFEF8C00),
            batteryLow = crimson,
            auraLeft = Color.Transparent,
            auraRight = Color.Transparent,
            eqCurveStart = crimson,
            eqCurveEnd = if (dark) Color(0xFFF2F0F4) else Color(0xFF111316),
            bannerPrimaryStart = if (dark) Color(0xFF1A1C1F) else Color(0xFF121316),
            bannerPrimaryEnd = if (dark) Color(0xFF1A1C1F) else Color(0xFF121316),
            bannerSecondaryStart = crimson,
            bannerSecondaryEnd = Color(0xFFA81219),
            cardRadius = 16.dp,
            innerRadius = 10.dp,
            cardBorderWidth = 1.dp,
            monoFont = JetBrainsMonoFamily,
            displayFont = DotoDisplayFamily,
        )
    }
}

val LocalAppThemeStyle = staticCompositionLocalOf { AppThemeStyle.EXPRESSIVE }
val LocalDesignTokens = staticCompositionLocalOf {
    buildDesignTokens(AppThemeStyle.EXPRESSIVE, StudioAccent.CHAMPAGNE, true, false, FallbackExpressiveDarkColors)
}
val LocalReducedMotion = staticCompositionLocalOf { false }

object MoondropDesign {
    val style: AppThemeStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeStyle.current

    val tokens: MoondropDesignTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalDesignTokens.current
}

private tailrec fun android.content.Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MoonPairTheme(
    darkTheme: Boolean? = null,
    styleOverride: AppThemeStyle? = null,
    studioAccentOverride: StudioAccent? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    fun readReducedMotion(): Boolean = try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) <= 0f
    } catch (_: Throwable) {
        false
    }
    var isReducedMotion by remember(context) { mutableStateOf(readReducedMotion()) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                isReducedMotion = readReducedMotion()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer,
            )
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }
    AppPreferences.init(context)
    val settings by AppPreferences.settings.collectAsState()
    val activeStyle = styleOverride ?: settings.themeStyle
    val activeStudioAccent = studioAccentOverride ?: settings.studioAccent
    val systemDark = isSystemInDarkTheme()
    val resolvedDark = darkTheme ?: when (settings.themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val useAmoled = resolvedDark && settings.amoledDark

    val resolvedSeedColor: Color = if (settings.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        colorResource(id = android.R.color.system_accent1_500)
    } else {
        Color(settings.seedColorArgb)
    }

    val baseColorScheme = when (activeStyle) {
        AppThemeStyle.EXPRESSIVE -> ColorSpecEngine.resolveExpressiveColorScheme(
            context = context,
            seedColor = resolvedSeedColor,
            isDark = resolvedDark,
            useDynamicColor = settings.useDynamicColor,
            palette = settings.paletteStyle,
            preferredSpec = settings.colorSpec,
        )
        AppThemeStyle.HYPEROS -> if (settings.useHyperOsMonet) {
            ColorSpecEngine.generateMaterialColorScheme(
                seedColor = resolvedSeedColor,
                isDark = resolvedDark,
                palette = settings.paletteStyle,
                preferredSpec = settings.colorSpec,
            )
        } else {
            hyperOsColorScheme(dark = resolvedDark)
        }
        AppThemeStyle.STUDIO -> studioColorScheme(dark = resolvedDark, accent = activeStudioAccent)
        AppThemeStyle.MONOLITH -> monolithColorScheme(dark = resolvedDark)
    }
    val colorScheme = if (useAmoled) applyAmoledToColorScheme(baseColorScheme) else baseColorScheme

    val shapes = when (activeStyle) {
        AppThemeStyle.EXPRESSIVE -> AppShapes
        AppThemeStyle.HYPEROS -> HyperOsShapes
        AppThemeStyle.STUDIO -> StudioShapes
        AppThemeStyle.MONOLITH -> MonolithShapes
    }

    val typography = when (activeStyle) {
        AppThemeStyle.EXPRESSIVE -> AppTypography
        AppThemeStyle.HYPEROS -> AppTypography
        AppThemeStyle.STUDIO -> StudioTypography
        AppThemeStyle.MONOLITH -> MonolithTypography
    }

    if (!view.isInEditMode) {
        SideEffect {
            val activity = context.findActivity()
            if (activity != null && activity !is com.reiux.moonpair.ui.popup.PopupActivity) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !resolvedDark
                controller.isAppearanceLightNavigationBars = !resolvedDark
            }
        }
    }

    val miuixSchemeMode = if (settings.useHyperOsMonet) {
        when {
            darkTheme != null -> if (resolvedDark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight
            settings.themeMode == AppThemeMode.SYSTEM -> ColorSchemeMode.MonetSystem
            settings.themeMode == AppThemeMode.LIGHT -> ColorSchemeMode.MonetLight
            else -> ColorSchemeMode.MonetDark
        }
    } else {
        when {
            darkTheme != null -> if (resolvedDark) ColorSchemeMode.Dark else ColorSchemeMode.Light
            settings.themeMode == AppThemeMode.SYSTEM -> ColorSchemeMode.System
            settings.themeMode == AppThemeMode.LIGHT -> ColorSchemeMode.Light
            else -> ColorSchemeMode.Dark
        }
    }
    val miuixPalette = ColorSpecEngine.toMiuixPaletteStyle(settings.paletteStyle)
    val miuixSpec = ColorSpecEngine.toMiuixColorSpec(settings.paletteStyle, settings.colorSpec)
    val controller = remember(
        miuixSchemeMode,
        settings.useHyperOsMonet,
        resolvedSeedColor,
        miuixPalette,
        miuixSpec,
        resolvedDark,
    ) {
        if (settings.useHyperOsMonet) {
            ThemeController(
                colorSchemeMode = miuixSchemeMode,
                keyColor = resolvedSeedColor,
                colorSpec = miuixSpec,
                paletteStyle = miuixPalette,
                isDark = resolvedDark,
            )
        } else {
            ThemeController(
                colorSchemeMode = miuixSchemeMode,
                isDark = resolvedDark,
            )
        }
    }

    // Keep a single unified composition tree across all 4 themes so switching into or out of
    // HyperOS never tears down remember/pagerState/NavDisplay state inside content().
    MiuixTheme(controller = controller) {
        val rawMiuix = MiuixTheme.colorScheme
        val effectiveMiuix = if (useAmoled) {
            rawMiuix.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceContainer = Color(0xFF121316),
                surfaceContainerHigh = Color(0xFF1A1B20),
                surfaceContainerHighest = Color(0xFF23252C),
                dividerLine = Color(0xFF26272B),
            )
        } else {
            rawMiuix
        }
        val effectiveColorScheme = if (activeStyle == AppThemeStyle.HYPEROS) {
            colorScheme.copy(
                primary = effectiveMiuix.primary,
                onPrimary = effectiveMiuix.onPrimary,
                primaryContainer = effectiveMiuix.primary.copy(alpha = if (resolvedDark) 0.20f else 0.12f),
                onPrimaryContainer = effectiveMiuix.primary,
                tertiary = effectiveMiuix.primary,
                onTertiary = effectiveMiuix.onPrimary,
                tertiaryContainer = effectiveMiuix.surfaceContainerHigh,
                onTertiaryContainer = effectiveMiuix.onSurface,
                background = effectiveMiuix.surface,
                surface = effectiveMiuix.surface,
                onSurface = effectiveMiuix.onSurface,
                onSurfaceVariant = effectiveMiuix.onSurfaceVariantSummary,
                surfaceContainer = effectiveMiuix.surfaceContainer,
                surfaceContainerHigh = effectiveMiuix.surfaceContainerHigh,
                surfaceContainerHighest = effectiveMiuix.surfaceContainerHighest,
                outlineVariant = effectiveMiuix.dividerLine,
                error = effectiveMiuix.error,
            )
        } else {
            colorScheme
        }
        val effectiveTokens = remember(activeStyle, activeStudioAccent, resolvedDark, useAmoled, effectiveColorScheme) {
            buildDesignTokens(activeStyle, activeStudioAccent, resolvedDark, useAmoled, effectiveColorScheme)
        }
        val windowPosture = rememberWindowPosture()
        MiuixTheme(colors = effectiveMiuix) {
            CompositionLocalProvider(
                MiuixLocalContentColor provides effectiveMiuix.onSurface,
                LocalAppThemeStyle provides activeStyle,
                LocalDesignTokens provides effectiveTokens,
                LocalReducedMotion provides isReducedMotion,
                LocalWindowPosture provides windowPosture,
            ) {
                MaterialExpressiveTheme(
                    colorScheme = effectiveColorScheme,
                    motionScheme = if (isReducedMotion) MotionScheme.standard() else MotionScheme.expressive(),
                    shapes = shapes,
                    typography = typography,
                    content = content,
                )
            }
        }
    }
}
