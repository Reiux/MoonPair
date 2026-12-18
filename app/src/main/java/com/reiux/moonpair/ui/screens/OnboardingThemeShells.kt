package com.reiux.moonpair.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SpatialAudioOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reiux.moonpair.R
import com.reiux.moonpair.prefs.AppLanguage
import com.reiux.moonpair.prefs.AppThemeMode
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.StudioAccent
import com.reiux.moonpair.ui.components.LocalThemeTransitionController
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedSegmentedOptions
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalReducedMotion
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.Surface as MiuixSurface
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class OnboardingShellProps(
    val pagerState: PagerState,
    val totalPages: Int,
    val isWideLayout: Boolean,
    val allowSkip: Boolean = false,
    val selectedThemeStyle: AppThemeStyle,
    val selectedStudioAccent: StudioAccent,
    val selectedThemeMode: AppThemeMode,
    val selectedLanguage: AppLanguage,
    val hasRuntimePermissions: Boolean,
    val hasOverlayPermission: Boolean,
    val isBatteryUnrestricted: Boolean,
    val supportsQuickTileRequest: Boolean,
    val controlTileAdded: Boolean,
    val eqTileAdded: Boolean,
    val onOpenLanguage: () -> Unit,
    val onSelectThemeStyle: (AppThemeStyle) -> Unit,
    val onSelectStudioAccent: (StudioAccent) -> Unit,
    val onSelectThemeMode: (AppThemeMode) -> Unit,
    val onRequestRuntimePermissions: () -> Unit,
    val onRequestOverlayPermission: () -> Unit,
    val onRequestBatteryOptimization: () -> Unit,
    val onRefreshPermissions: () -> Unit,
    val onRequestAddControlTile: () -> Unit,
    val onRequestAddEqTile: () -> Unit,
    val onBackStep: () -> Unit,
    val onForwardStep: () -> Unit,
    val onFinish: () -> Unit,
)

@Composable
internal fun resolveActiveLanguageDisplayName(selectedLanguage: AppLanguage): String {
    if (selectedLanguage != AppLanguage.SYSTEM) return selectedLanguage.nativeName
    val context = LocalContext.current
    val locale = context.resources.configuration.locales.get(0) ?: java.util.Locale.getDefault()
    val lang = locale.language.lowercase(java.util.Locale.ROOT)
    return if (lang == "zh") {
        val script = locale.script.lowercase(java.util.Locale.ROOT)
        val country = locale.country.uppercase(java.util.Locale.ROOT)
        if (script == "hant" || country == "TW" || country == "HK" || country == "MO") {
            AppLanguage.CHINESE_TRADITIONAL.nativeName
        } else {
            AppLanguage.CHINESE_SIMPLIFIED.nativeName
        }
    } else {
        AppLanguage.ENGLISH.nativeName
    }
}

@Composable
private fun rememberExpressivePreviewPalette(isDark: Boolean): Triple<Color, Color, Color> {
    val context = LocalContext.current
    return remember(context, isDark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (isDark) {
                androidx.compose.material3.dynamicDarkColorScheme(context)
            } else {
                androidx.compose.material3.dynamicLightColorScheme(context)
            }
            Triple(scheme.primary, scheme.tertiary, scheme.primaryContainer)
        } else {
            if (isDark) {
                Triple(Color(0xFFB0C6FF), Color(0xFFE0BBDD), Color(0xFF1F428F))
            } else {
                Triple(Color(0xFF3B5BA9), Color(0xFF725572), Color(0xFFD9E2FF))
            }
        }
    }
}

private fun themeSwatchesFor(
    option: AppThemeStyle,
    selectedStudioAccent: StudioAccent,
    isDark: Boolean,
): List<Color> = when (option) {
    AppThemeStyle.EXPRESSIVE -> listOf(Color(0xFF3B5BA9), Color(0xFF725572), Color(0xFFD9E2FF))
    AppThemeStyle.HYPEROS -> if (isDark) {
        listOf(Color(0xFF222222), Color(0xFF277AF7), Color(0xFFF7F7F7))
    } else {
        listOf(Color(0xFFF7F7F7), Color(0xFF3482FF), Color(0xFF222222))
    }
    AppThemeStyle.STUDIO -> if (selectedStudioAccent == StudioAccent.CHAMPAGNE) {
        listOf(Color(0xFF171920), Color(0xFFF2C272), Color(0xFF4F3B1D))
    } else {
        listOf(Color(0xFF171920), Color(0xFF00CBEB), Color(0xFF2564F0))
    }
    AppThemeStyle.MONOLITH -> listOf(Color(0xFF000000), Color(0xFFF2F0F4), Color(0xFFD71921))
}

// =================================================================================================
// 1. HYPEROS PROVISION OOBE (1:1 Xiaomi HyperOS / HyperCeiler `library/provision` design language)
// =================================================================================================

@Composable
private fun HyperOsProvisionAuroraBackdrop(
    visible: Boolean,
    isDark: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    val reducedMotion = LocalReducedMotion.current
    val phase = if (reducedMotion) {
        0.4f
    } else {
        val infinite = rememberInfiniteTransition(label = "hyperProvisionAurora")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "hyperAuroraPhase",
        ).value
    }
    // Palette derived directly from HyperCeiler GlowPainter.java:
    // uColorBlack = (0.961, 0.157, 0.157), uColorMid = (0.604, 0.659, 0.961), uColorWhite = (0.302, 0.290, 0.843)
    val coral = Color(0xFFF52828)
    val periwinkle = Color(0xFF9AA8F5)
    val indigo = Color(0xFF4D4AD7)
    val alphaScale = if (isDark) 0.36f else 0.28f

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val w = size.width
        val h = size.height
        val c1 = Offset(w * (0.50f + 0.16f * cos(phase)), h * (0.30f + 0.06f * sin(phase)))
        val c2 = Offset(w * (0.18f + 0.14f * sin(phase * 0.8f)), h * (0.48f + 0.08f * cos(phase)))
        val c3 = Offset(w * (0.84f - 0.14f * cos(phase * 1.1f)), h * (0.44f + 0.08f * sin(phase * 0.7f)))
        val c4 = Offset(w * (0.50f - 0.10f * sin(phase * 0.6f)), h * (0.20f + 0.05f * cos(phase * 0.9f)))

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(indigo.copy(alpha = alphaScale), Color.Transparent),
                center = c1,
                radius = w * 1.42f,
            ),
            radius = w * 1.42f,
            center = c1,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(periwinkle.copy(alpha = alphaScale * 0.92f), Color.Transparent),
                center = c2,
                radius = w * 1.28f,
            ),
            radius = w * 1.28f,
            center = c2,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(coral.copy(alpha = alphaScale * 0.50f), Color.Transparent),
                center = c3,
                radius = w * 1.16f,
            ),
            radius = w * 1.16f,
            center = c3,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = alphaScale * 0.45f), Color.Transparent),
                center = c4,
                radius = w * 1.24f,
            ),
            radius = w * 1.24f,
            center = c4,
        )
    }
}

@Composable
internal fun HyperOsProvisionOnboarding(props: OnboardingShellProps) {
    val tokens = MoondropDesign.tokens
    val page = props.pagerState.currentPage
    val lastPage = props.totalPages - 1
    val showAurora = page == 0 || page == lastPage

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas),
    ) {
        HyperOsProvisionAuroraBackdrop(
            visible = showAurora,
            isDark = tokens.isDark,
            accent = tokens.accent,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Exact HyperOS Provision top action bar (`provision_actionbar_layout.xml`: 56dp height, 20dp horizontal)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (page == 0) {
                    MiuixSurface(
                        onClick = props.onOpenLanguage,
                        shape = miuixShape(18.dp),
                        color = tokens.card.copy(alpha = if (tokens.isDark) 0.72f else 0.86f),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 9.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            MiuixIcon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = stringResource(R.string.settings_language),
                                tint = tokens.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = resolveActiveLanguageDisplayName(props.selectedLanguage),
                                style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.Medium),
                                color = tokens.fgPrimary,
                                maxLines = 1,
                            )
                            MiuixIcon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = tokens.fgSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                } else {
                    MiuixIconButton(
                        onClick = props.onBackStep,
                        modifier = Modifier.size(40.dp),
                    ) {
                        MiuixIcon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = tokens.fgPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                if (props.allowSkip && page < lastPage) {
                    MiuixTextButton(
                        text = stringResource(R.string.action_skip),
                        onClick = props.onFinish,
                        minHeight = 36.dp,
                        cornerRadius = 12.dp,
                        colors = MiuixButtonDefaults.textButtonColors(
                            color = Color.Transparent,
                            textColor = tokens.fgSecondary,
                        ),
                        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }
            }

            HorizontalPager(
                state = props.pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> HyperOsStartupPage(
                        onStart = props.onForwardStep,
                        isWideLayout = props.isWideLayout,
                    )
                    1 -> HyperOsDetailPageScaffold(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(R.string.onboard_features_title),
                        subtitle = stringResource(R.string.onboard_features_sub),
                        primaryLabel = stringResource(R.string.action_continue),
                        onPrimaryClick = props.onForwardStep,
                        isWideLayout = props.isWideLayout,
                    ) {
                        MiuixCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = tokens.cardRadius,
                            insideMargin = PaddingValues(0.dp),
                            colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                        ) {
                            HyperOsProvisionFeatureRow(
                                icon = Icons.Rounded.SpatialAudioOff,
                                title = stringResource(R.string.onboard_feat_popup_title),
                                subtitle = stringResource(R.string.onboard_feat_popup_desc),
                                accentIcon = true,
                            )
                            ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            HyperOsProvisionFeatureRow(
                                icon = Icons.Rounded.NotificationsActive,
                                title = stringResource(R.string.onboard_feat_tiles_title),
                                subtitle = stringResource(R.string.onboard_feat_tiles_desc),
                                accentIcon = false,
                            )
                            ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            HyperOsProvisionFeatureRow(
                                icon = Icons.Rounded.Equalizer,
                                title = stringResource(R.string.onboard_feat_studio_title),
                                subtitle = stringResource(R.string.onboard_feat_studio_desc),
                                accentIcon = false,
                            )
                        }
                    }
                    2 -> HyperOsDetailPageScaffold(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.onboard_style_title),
                        subtitle = stringResource(R.string.onboard_style_sub),
                        primaryLabel = stringResource(R.string.action_continue),
                        onPrimaryClick = props.onForwardStep,
                        isWideLayout = props.isWideLayout,
                    ) {
                        HyperOsProvisionStyleContent(
                            selectedStyle = props.selectedThemeStyle,
                            selectedStudioAccent = props.selectedStudioAccent,
                            selectedThemeMode = props.selectedThemeMode,
                            onSelectThemeStyle = props.onSelectThemeStyle,
                            onSelectStudioAccent = props.onSelectStudioAccent,
                            onSelectThemeMode = props.onSelectThemeMode,
                        )
                    }
                    3 -> HyperOsDetailPageScaffold(
                        icon = Icons.Rounded.Security,
                        title = stringResource(R.string.onboard_setup_title),
                        subtitle = stringResource(R.string.onboard_setup_sub),
                        primaryLabel = stringResource(R.string.action_continue),
                        onPrimaryClick = props.onForwardStep,
                        isWideLayout = props.isWideLayout,
                    ) {
                        // Matches HyperCeiler `provision_permission_layout.xml`:
                        // individual rounded cards separated by 10dp vertical spacing!
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HyperOsProvisionPermissionCard(
                                icon = Icons.Rounded.Bluetooth,
                                title = stringResource(R.string.onboard_perm_bt_title),
                                subtitle = stringResource(R.string.onboard_perm_bt_desc),
                                granted = props.hasRuntimePermissions,
                                actionLabel = stringResource(R.string.action_allow),
                                onAction = props.onRequestRuntimePermissions,
                            )
                            HyperOsProvisionPermissionCard(
                                icon = Icons.Rounded.Layers,
                                title = stringResource(R.string.onboard_perm_overlay_title),
                                subtitle = stringResource(R.string.onboard_perm_overlay_desc),
                                granted = props.hasOverlayPermission,
                                actionLabel = stringResource(R.string.action_enable),
                                onAction = props.onRequestOverlayPermission,
                            )
                            HyperOsProvisionPermissionCard(
                                icon = Icons.Rounded.Bolt,
                                title = stringResource(R.string.onboard_perm_battery_title),
                                subtitle = stringResource(R.string.onboard_perm_battery_desc),
                                granted = props.isBatteryUnrestricted,
                                actionLabel = stringResource(R.string.action_allow),
                                onAction = props.onRequestBatteryOptimization,
                            )
                            if (!props.hasOverlayPermission || !props.isBatteryUnrestricted) {
                                MiuixTextButton(
                                    text = stringResource(R.string.onboard_check_again),
                                    onClick = props.onRefreshPermissions,
                                    minHeight = 36.dp,
                                    cornerRadius = 12.dp,
                                    colors = MiuixButtonDefaults.textButtonColors(
                                        color = Color.Transparent,
                                        textColor = tokens.accent,
                                    ),
                                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                )
                            }
                        }
                    }
                    else -> HyperOsCongratulationPage(
                        isWideLayout = props.isWideLayout,
                        supportsQuickTileRequest = props.supportsQuickTileRequest,
                        controlTileAdded = props.controlTileAdded,
                        eqTileAdded = props.eqTileAdded,
                        onRequestAddControlTile = props.onRequestAddControlTile,
                        onRequestAddEqTile = props.onRequestAddEqTile,
                        onFinish = props.onFinish,
                    )
                }
            }
        }
    }
}

/**
 * 1:1 HyperCeiler `provision_startup_layout.xml`:
 * Top spacer weight -> 90dp centered squircle icon -> 20dp -> centered title/tagline ->
 * bottom centered 70dp circular HyperOS arrow launch button!
 */
@Composable
private fun HyperOsStartupPage(
    onStart: () -> Unit,
    isWideLayout: Boolean,
) {
    val tokens = MoondropDesign.tokens
    val isCompactHeight = LocalWindowPosture.current.isCompactHeight
    val iconSize = if (isCompactHeight) 72.dp else 92.dp
    val ctaSize = if (isCompactHeight) 56.dp else 70.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = if (isWideLayout) 840.dp else 680.dp)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Box(
                    modifier = Modifier.weight(0.4f),
                    contentAlignment = Alignment.Center,
                ) {
                    MiuixSurface(
                        modifier = Modifier.size(iconSize),
                        shape = miuixShape(if (isCompactHeight) 20.dp else 24.dp),
                        shadowElevation = 10.dp,
                    ) {
                        OnboardingLogoBox()
                    }
                }
                Column(
                    modifier = Modifier.weight(0.6f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MiuixTheme.textStyles.title1.copy(
                            fontSize = if (isCompactHeight) 28.sp else 32.sp,
                            lineHeight = if (isCompactHeight) 34.sp else 38.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.4).sp,
                        ),
                        color = tokens.fgPrimary,
                    )
                    Text(
                        text = stringResource(R.string.onboard_welcome_body),
                        style = MiuixTheme.textStyles.body2.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        ),
                        color = tokens.fgSecondary,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                MiuixSurface(
                    modifier = Modifier.size(iconSize),
                    shape = miuixShape(if (isCompactHeight) 20.dp else 24.dp),
                    shadowElevation = 10.dp,
                ) {
                    OnboardingLogoBox()
                }

                Spacer(Modifier.height(if (isCompactHeight) 14.dp else 22.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MiuixTheme.textStyles.title1.copy(
                        fontSize = if (isCompactHeight) 26.sp else 32.sp,
                        lineHeight = if (isCompactHeight) 32.sp else 38.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp,
                    ),
                    color = tokens.fgPrimary,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(if (isCompactHeight) 6.dp else 10.dp))

                Text(
                    text = stringResource(R.string.onboard_welcome_body),
                    style = MiuixTheme.textStyles.body2.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                    color = tokens.fgSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp),
                )
            }
        }

        // Iconic 70dp circular HyperOS OOBE start arrow button (`provision_next_button_size = 70dp`)
        Box(
            modifier = Modifier.padding(top = 12.dp, bottom = if (isCompactHeight) 16.dp else 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            MiuixSurface(
                onClick = onStart,
                shape = CircleShape,
                color = tokens.accent,
                shadowElevation = 8.dp,
                modifier = Modifier.size(ctaSize),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MiuixIcon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = stringResource(R.string.action_continue),
                        tint = tokens.accentOn,
                        modifier = Modifier.size(if (isCompactHeight) 24.dp else 28.dp),
                    )
                }
            }
        }
    }
}

/**
 * 1:1 HyperCeiler `provision_detail_layout.xml` + `provision_lyt_title_layout.xml`:
 * Centered 70dp preview emblem -> centered 32sp title -> centered 14sp subtitle ->
 * scrollable content -> centered 50dp max-336dp Miuix TextButton at bottom.
 */
@Composable
private fun HyperOsDetailPageScaffold(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    isWideLayout: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val isCompactHeight = LocalWindowPosture.current.isCompactHeight
    val emblemSize = if (isCompactHeight) 52.dp else 70.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = if (isWideLayout) 840.dp else 680.dp)
            .padding(horizontal = if (isWideLayout) 24.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(emblemSize)
                            .clip(miuixShape(if (isCompactHeight) 16.dp else 20.dp))
                            .background(tokens.accentFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        MiuixIcon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(if (isCompactHeight) 26.dp else 34.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MiuixTheme.textStyles.title1.copy(
                            fontSize = if (isCompactHeight) 24.sp else 28.sp,
                            lineHeight = if (isCompactHeight) 30.sp else 34.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = tokens.fgPrimary,
                    )
                    Text(
                        text = subtitle,
                        style = MiuixTheme.textStyles.body2.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        ),
                        color = tokens.fgSecondary,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.62f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                ) {
                    content()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(if (isCompactHeight) 4.dp else 8.dp))
                Box(
                    modifier = Modifier
                        .size(emblemSize)
                        .clip(miuixShape(if (isCompactHeight) 16.dp else 20.dp))
                        .background(tokens.accentFill),
                    contentAlignment = Alignment.Center,
                ) {
                    MiuixIcon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(if (isCompactHeight) 26.dp else 34.dp),
                    )
                }
                Spacer(Modifier.height(if (isCompactHeight) 10.dp else 14.dp))
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.title1.copy(
                        fontSize = if (isCompactHeight) 24.sp else 30.sp,
                        lineHeight = if (isCompactHeight) 30.sp else 36.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = tokens.fgPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.body2.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                    color = tokens.fgSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(if (isCompactHeight) 14.dp else 26.dp))
                content()
                Spacer(Modifier.height(if (isCompactHeight) 12.dp else 20.dp))
            }
        }

        // Exact `provision_navigation_button_width = 336dp`, `height = 50dp`
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (isCompactHeight) 8.dp else 12.dp, bottom = if (isCompactHeight) 12.dp else 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            MiuixTextButton(
                text = primaryLabel,
                onClick = onPrimaryClick,
                colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 336.dp),
            )
        }
    }
}

@Composable
private fun HyperOsProvisionFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentIcon: Boolean,
) {
    val tokens = MoondropDesign.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(miuixShape(12.dp))
                .background(if (accentIcon) tokens.accentFill else tokens.track),
            contentAlignment = Alignment.Center,
        ) {
            MiuixIcon(
                imageVector = icon,
                contentDescription = null,
                tint = if (accentIcon) tokens.accent else tokens.fgPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.headline2.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.fgPrimary,
            )
            Text(
                text = subtitle,
                style = MiuixTheme.textStyles.footnote1,
                color = tokens.fgSecondary,
            )
        }
    }
}

@Composable
private fun HyperOsProvisionStyleContent(
    selectedStyle: AppThemeStyle,
    selectedStudioAccent: StudioAccent,
    selectedThemeMode: AppThemeMode,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectStudioAccent: (StudioAccent) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val isDark = tokens.isDark
    val transitionController = LocalThemeTransitionController.current
    val expressivePalette = rememberExpressivePreviewPalette(isDark)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MiuixCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = tokens.cardRadius,
            insideMargin = PaddingValues(0.dp),
            colors = MiuixCardDefaults.defaultColors(color = tokens.card),
        ) {
            AppThemeStyle.entries.forEachIndexed { idx, option ->
                val isSelected = option == selectedStyle
                var rowCoords by remember(option) { mutableStateOf<LayoutCoordinates?>(null) }
                var rowTapInRoot by remember(option) { mutableStateOf<Offset?>(null) }
                val swatches = themeSwatchesFor(option, selectedStudioAccent, isDark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSelected) tokens.accentFill else Color.Transparent)
                        .onGloballyPositioned { rowCoords = it }
                        .pointerInput(option) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val c = rowCoords
                                if (c != null && c.isAttached) {
                                    rowTapInRoot = c.localToRoot(down.position)
                                }
                            }
                        }
                        .clickable {
                            if (!isSelected) {
                                val origin = rowTapInRoot ?: rowCoords?.let {
                                    if (it.isAttached) it.boundsInRoot().center else null
                                }
                                if (transitionController != null) {
                                    transitionController.switchStyle(
                                        targetStyle = option,
                                        studioAccent = selectedStudioAccent,
                                        expressivePrimary = expressivePalette.first,
                                        expressiveTertiary = expressivePalette.second,
                                        expressiveContainer = expressivePalette.third,
                                        isDark = isDark,
                                        originInRoot = origin,
                                    ) {
                                        onSelectThemeStyle(option)
                                    }
                                } else {
                                    onSelectThemeStyle(option)
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MiuixSurface(
                        shape = miuixShape(10.dp),
                        color = swatches[0],
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            swatches.forEach { swatch ->
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(swatch),
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(option.labelRes),
                            style = MiuixTheme.textStyles.body2.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) tokens.accent else tokens.fgPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = stringResource(option.subtitleRes),
                            style = MiuixTheme.textStyles.footnote1,
                            color = tokens.fgSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isSelected) {
                        MiuixIcon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.action_selected),
                            tint = tokens.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (idx < AppThemeStyle.entries.lastIndex) {
                    ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }

        MiuixCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = tokens.cardRadius,
            insideMargin = PaddingValues(14.dp),
            colors = MiuixCardDefaults.defaultColors(color = tokens.card),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.theme_mode_label),
                        style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                        color = tokens.fgPrimary,
                    )
                    Text(
                        text = stringResource(selectedThemeMode.labelRes),
                        style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.Medium),
                        color = tokens.accent,
                    )
                }
                ThemedSegmentedOptions(
                    options = AppThemeMode.entries.map { stringResource(it.labelRes) },
                    selectedIndex = AppThemeMode.entries.indexOf(selectedThemeMode).coerceAtLeast(0),
                    onSelect = { idx -> onSelectThemeMode(AppThemeMode.entries[idx]) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun HyperOsProvisionPermissionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = tokens.cardRadius,
        insideMargin = PaddingValues(0.dp),
        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !granted, onClick = onAction)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(miuixShape(12.dp))
                    .background(if (granted) tokens.accentFill else tokens.track),
                contentAlignment = Alignment.Center,
            ) {
                MiuixIcon(
                    imageVector = if (granted) Icons.Rounded.Check else icon,
                    contentDescription = null,
                    tint = if (granted) tokens.accent else tokens.fgPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                    color = tokens.fgPrimary,
                )
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.footnote1,
                    color = tokens.fgSecondary,
                )
            }
            if (granted) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(tokens.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    MiuixIcon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.action_done),
                        tint = tokens.accentOn,
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                MiuixButton(
                    onClick = onAction,
                    cornerRadius = 12.dp,
                    minWidth = 56.dp,
                    minHeight = 32.dp,
                    colors = MiuixButtonDefaults.buttonColors(
                        color = tokens.accentFill,
                        contentColor = tokens.accent,
                    ),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.accent,
                    )
                }
            }
        }
    }
}

/**
 * 1:1 HyperCeiler `provision_congratulation_layout.xml`:
 * Aurora glow -> 90dp centered squircle emblem -> 24sp "All set!" headline ->
 * optional quick tiles -> bottom 50dp max-336dp Miuix primary TextButton.
 */
@Composable
private fun HyperOsCongratulationPage(
    isWideLayout: Boolean,
    supportsQuickTileRequest: Boolean,
    controlTileAdded: Boolean,
    eqTileAdded: Boolean,
    onRequestAddControlTile: () -> Unit,
    onRequestAddEqTile: () -> Unit,
    onFinish: () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val isCompactHeight = LocalWindowPosture.current.isCompactHeight
    val iconSize = if (isCompactHeight) 72.dp else 92.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = if (isWideLayout) 840.dp else 680.dp)
            .padding(horizontal = if (isWideLayout) 24.dp else 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Box(
                    modifier = Modifier.weight(0.38f),
                    contentAlignment = Alignment.Center,
                ) {
                    MiuixSurface(
                        modifier = Modifier.size(iconSize),
                        shape = miuixShape(if (isCompactHeight) 20.dp else 24.dp),
                        shadowElevation = 10.dp,
                    ) {
                        OnboardingLogoBox()
                    }
                }
                Column(
                    modifier = Modifier.weight(0.62f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.onboard_ready_title),
                        style = MiuixTheme.textStyles.title2.copy(
                            fontSize = if (isCompactHeight) 22.sp else 26.sp,
                            lineHeight = if (isCompactHeight) 28.sp else 32.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = tokens.fgPrimary,
                    )
                    Text(
                        text = stringResource(R.string.onboard_ready_body),
                        style = MiuixTheme.textStyles.body2.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        ),
                        color = tokens.fgSecondary,
                    )
                    if (supportsQuickTileRequest) {
                        Spacer(Modifier.height(6.dp))
                        QuickTileChipsGroup(
                            controlTileAdded = controlTileAdded,
                            eqTileAdded = eqTileAdded,
                            onRequestAddControlTile = onRequestAddControlTile,
                            onRequestAddEqTile = onRequestAddEqTile,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                MiuixSurface(
                    modifier = Modifier.size(iconSize),
                    shape = miuixShape(if (isCompactHeight) 20.dp else 24.dp),
                    shadowElevation = 10.dp,
                ) {
                    OnboardingLogoBox()
                }

                Spacer(Modifier.height(if (isCompactHeight) 14.dp else 24.dp))

                Text(
                    text = stringResource(R.string.onboard_ready_title),
                    style = MiuixTheme.textStyles.title2.copy(
                        fontSize = if (isCompactHeight) 22.sp else 26.sp,
                        lineHeight = if (isCompactHeight) 28.sp else 32.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = tokens.fgPrimary,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.onboard_ready_body),
                    style = MiuixTheme.textStyles.body2.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                    color = tokens.fgSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp),
                )

                if (supportsQuickTileRequest) {
                    Spacer(Modifier.height(if (isCompactHeight) 14.dp else 24.dp))
                    QuickTileChipsGroup(
                        controlTileAdded = controlTileAdded,
                        eqTileAdded = eqTileAdded,
                        onRequestAddControlTile = onRequestAddControlTile,
                        onRequestAddEqTile = onRequestAddEqTile,
                        modifier = Modifier.widthIn(max = 360.dp),
                    )
                }
            }
        }

        MiuixTextButton(
            text = stringResource(R.string.action_get_started),
            onClick = onFinish,
            colors = MiuixButtonDefaults.textButtonColorsPrimary(),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 336.dp)
                .padding(top = if (isCompactHeight) 8.dp else 12.dp, bottom = if (isCompactHeight) 14.dp else 28.dp),
        )
    }
}

// =================================================================================================
// 2. MONOLITH ONBOARDING (1:1 Nothing X / Nothing OS industrial hardware design language)
// =================================================================================================

@Composable
private fun MonolithDotMatrixCanvas(
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val step = 18.dp.toPx()
        val radius = 1.dp.toPx()
        var y = step
        while (y < size.height) {
            var x = step
            while (x < size.width) {
                drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

@Composable
internal fun MonolithOnboarding(props: OnboardingShellProps) {
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isCompactHeight = posture.isCompactHeight
    val page = props.pagerState.currentPage
    val lastPage = props.totalPages - 1
    val stepText = "0${page + 1} / 0${props.totalPages}"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas),
    ) {
        if (page == 0 || page == lastPage) {
            MonolithDotMatrixCanvas(
                dotColor = tokens.fgPrimary.copy(alpha = if (tokens.isDark) 0.06f else 0.05f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (props.isWideLayout) 840.dp else 760.dp)
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = if (props.isWideLayout) 28.dp else 20.dp, vertical = if (isCompactHeight) 6.dp else 10.dp),
        ) {
            // Nothing X industrial top bar: outlined circular back or mono language badge + `01 / 05` + `SKIP`
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (page == 0) {
                    val langChipShape = RoundedCornerShape(8.dp)
                    Surface(
                        onClick = props.onOpenLanguage,
                        shape = langChipShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(langChipShape),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 7.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = stringResource(R.string.settings_language),
                                tint = tokens.accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = resolveActiveLanguageDisplayName(props.selectedLanguage).uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    letterSpacing = 0.5.sp,
                                ),
                                color = tokens.fgPrimary,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = tokens.fgSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                } else {
                    val backShape = RoundedCornerShape(8.dp)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(backShape)
                            .clickable(onClick = props.onBackStep),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = backShape,
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, tokens.border),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back),
                                    tint = tokens.fgPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = tokens.fgMuted,
                    )
                    if (props.allowSkip && page < lastPage) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = props.onFinish)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.action_skip).uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = tokens.fgSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 5-segment crisp rectangular Nothing X progress rail (zero Material dots)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(props.totalPages) { idx ->
                    val segColor by animateColorAsState(
                        targetValue = when {
                            idx == page -> tokens.accent
                            idx < page -> tokens.fgPrimary
                            else -> tokens.border
                        },
                        label = "monoSeg_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.5.dp)
                            .background(segColor),
                    )
                }
            }

            HorizontalPager(
                state = props.pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> MonolithWelcomePage(isWideLayout = props.isWideLayout)
                    1 -> MonolithFeaturesPage(isWideLayout = props.isWideLayout)
                    2 -> MonolithStylePage(
                        isWideLayout = props.isWideLayout,
                        selectedStyle = props.selectedThemeStyle,
                        selectedStudioAccent = props.selectedStudioAccent,
                        selectedThemeMode = props.selectedThemeMode,
                        onSelectThemeStyle = props.onSelectThemeStyle,
                        onSelectStudioAccent = props.onSelectStudioAccent,
                        onSelectThemeMode = props.onSelectThemeMode,
                    )
                    3 -> MonolithPermissionsPage(
                        isWideLayout = props.isWideLayout,
                        hasRuntimePermissions = props.hasRuntimePermissions,
                        hasOverlayPermission = props.hasOverlayPermission,
                        isBatteryUnrestricted = props.isBatteryUnrestricted,
                        onRequestRuntimePermissions = props.onRequestRuntimePermissions,
                        onRequestOverlayPermission = props.onRequestOverlayPermission,
                        onRequestBatteryOptimization = props.onRequestBatteryOptimization,
                        onRefreshPermissions = props.onRefreshPermissions,
                    )
                    else -> MonolithReadyPage(
                        isWideLayout = props.isWideLayout,
                        supportsQuickTileRequest = props.supportsQuickTileRequest,
                        controlTileAdded = props.controlTileAdded,
                        eqTileAdded = props.eqTileAdded,
                        onRequestAddControlTile = props.onRequestAddControlTile,
                        onRequestAddEqTile = props.onRequestAddEqTile,
                    )
                }
            }

            // Signature Nothing X stark inverted pill CTA (White on Black / Black on White)
            val ctaBg = if (tokens.isDark) Color(0xFFF2F0F4) else Color(0xFF06080A)
            val ctaFg = if (tokens.isDark) Color(0xFF06080A) else Color(0xFFF2F0F4)
            val primaryLabel = stringResource(
                if (page < lastPage) R.string.action_continue else R.string.action_get_started,
            ).uppercase()

            val monoCtaShape = RoundedCornerShape(10.dp)
            Surface(
                onClick = props.onForwardStep,
                shape = monoCtaShape,
                color = ctaBg,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (isCompactHeight) 6.dp else 10.dp, bottom = if (isCompactHeight) 4.dp else 10.dp)
                    .height(if (isCompactHeight) 48.dp else 54.dp)
                    .clip(monoCtaShape),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                        color = ctaFg,
                    )
                    if (page < lastPage) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = ctaFg,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonolithWelcomePage(isWideLayout: Boolean) {
    val tokens = MoondropDesign.tokens
    val isCompactHeight = LocalWindowPosture.current.isCompactHeight
    val reducedMotion = LocalReducedMotion.current
    val spin = if (reducedMotion) {
        0f
    } else {
        rememberInfiniteTransition(label = "monoWelcomeDial").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "monoDialDeg",
        ).value
    }

    val outerSize = when {
        isCompactHeight -> 124.dp
        isWideLayout -> 150.dp
        else -> 176.dp
    }
    val innerSize = when {
        isCompactHeight -> 86.dp
        isWideLayout -> 104.dp
        else -> 120.dp
    }

    val emblem: @Composable () -> Unit = {
        Box(
            modifier = Modifier.size(outerSize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                rotate(spin) {
                    drawCircle(
                        color = tokens.border,
                        radius = size.minDimension * 0.48f,
                        style = Stroke(
                            width = 1.25.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f),
                        ),
                    )
                }
                drawCircle(
                    color = tokens.accent,
                    radius = 3.5.dp.toPx(),
                    center = Offset(size.width * 0.84f, size.height * 0.16f),
                )
            }
            Surface(
                modifier = Modifier.size(innerSize),
                shape = CircleShape,
                border = BorderStroke(1.dp, tokens.border),
                color = tokens.card,
            ) {
                OnboardingLogoBox()
            }
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Box(modifier = Modifier.weight(0.4f), contentAlignment = Alignment.Center) {
                emblem()
            }
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(tokens.accent),
                    )
                    Text(
                        text = "MOONPAIR",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = DotoDisplayFamily,
                            fontSize = if (isCompactHeight) 24.sp else 28.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                        color = tokens.fgPrimary,
                    )
                }
                Text(
                    text = stringResource(R.string.onboard_welcome_body),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = tokens.fgSecondary,
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            emblem()

            Spacer(Modifier.height(if (isCompactHeight) 16.dp else 32.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(tokens.accent),
                )
                Text(
                    text = "MOONPAIR",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = DotoDisplayFamily,
                        fontSize = if (isCompactHeight) 24.sp else 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = tokens.fgPrimary,
                )
            }

            Spacer(Modifier.height(if (isCompactHeight) 8.dp else 12.dp))

            Text(
                text = stringResource(R.string.onboard_welcome_body),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = tokens.fgSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
private fun MonolithSectionPageHeader(
    tag: String,
    title: String,
    subtitle: String,
) {
    val tokens = MoondropDesign.tokens
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(tokens.accent),
            )
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    letterSpacing = 1.2.sp,
                ),
                color = tokens.accent,
            )
        }
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = DotoDisplayFamily,
                fontSize = 24.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
            ),
            color = tokens.fgPrimary,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
            color = tokens.fgSecondary,
        )
        Spacer(Modifier.height(4.dp))
        ThemedDivider()
    }
}

@Composable
private fun MonolithFeaturesPage(isWideLayout: Boolean) {
    val tokens = MoondropDesign.tokens
    val rows = listOf(
        Triple("01", Icons.Rounded.SpatialAudioOff, stringResource(R.string.onboard_feat_popup_title) to stringResource(R.string.onboard_feat_popup_desc)),
        Triple("02", Icons.Rounded.NotificationsActive, stringResource(R.string.onboard_feat_tiles_title) to stringResource(R.string.onboard_feat_tiles_desc)),
        Triple("03", Icons.Rounded.Equalizer, stringResource(R.string.onboard_feat_studio_title) to stringResource(R.string.onboard_feat_studio_desc)),
    )

    val featuresCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = tokens.card,
            border = BorderStroke(1.dp, tokens.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                rows.forEachIndexed { idx, (code, icon, textPair) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, if (idx == 0) tokens.accent else tokens.border, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (idx == 0) tokens.accent else tokens.fgPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = code,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = tokens.accent,
                                )
                                Text(
                                    text = textPair.first.uppercase(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = tokens.fgPrimary,
                                )
                            }
                            Text(
                                text = textPair.second,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = tokens.fgSecondary,
                            )
                        }
                    }
                    if (idx < rows.lastIndex) {
                        ThemedDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    }
                }
            }
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .verticalScroll(rememberScrollState()),
            ) {
                MonolithSectionPageHeader(
                    tag = stringResource(R.string.onboard_eyebrow_capabilities).uppercase(),
                    title = stringResource(R.string.onboard_features_title),
                    subtitle = stringResource(R.string.onboard_features_sub),
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                featuresCard()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            MonolithSectionPageHeader(
                tag = stringResource(R.string.onboard_eyebrow_capabilities).uppercase(),
                title = stringResource(R.string.onboard_features_title),
                subtitle = stringResource(R.string.onboard_features_sub),
            )
            Spacer(Modifier.height(16.dp))
            featuresCard()
        }
    }
}

@Composable
private fun MonolithStylePage(
    isWideLayout: Boolean,
    selectedStyle: AppThemeStyle,
    selectedStudioAccent: StudioAccent,
    selectedThemeMode: AppThemeMode,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectStudioAccent: (StudioAccent) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val isDark = tokens.isDark
    val transitionController = LocalThemeTransitionController.current
    val expressivePalette = rememberExpressivePreviewPalette(isDark)

    val styleContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeStyle.entries.forEach { option ->
                val isSelected = option == selectedStyle
                var rowCoords by remember(option) { mutableStateOf<LayoutCoordinates?>(null) }
                var rowTapInRoot by remember(option) { mutableStateOf<Offset?>(null) }
                val swatches = themeSwatchesFor(option, selectedStudioAccent, isDark)
                Surface(
                    onClick = {
                        if (!isSelected) {
                            val origin = rowTapInRoot ?: rowCoords?.let {
                                if (it.isAttached) it.boundsInRoot().center else null
                            }
                            if (transitionController != null) {
                                transitionController.switchStyle(
                                    targetStyle = option,
                                    studioAccent = selectedStudioAccent,
                                    expressivePrimary = expressivePalette.first,
                                    expressiveTertiary = expressivePalette.second,
                                    expressiveContainer = expressivePalette.third,
                                    isDark = isDark,
                                    originInRoot = origin,
                                ) {
                                    onSelectThemeStyle(option)
                                }
                            } else {
                                onSelectThemeStyle(option)
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.card,
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) tokens.accent else tokens.border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .onGloballyPositioned { rowCoords = it }
                        .pointerInput(option) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val c = rowCoords
                                if (c != null && c.isAttached) {
                                    rowTapInRoot = c.localToRoot(down.position)
                                }
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            swatches.forEach { swatch ->
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(swatch)
                                        .border(0.5.dp, tokens.border, RoundedCornerShape(2.dp)),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(option.labelRes).uppercase(),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = tokens.fgPrimary,
                            )
                            Text(
                                text = stringResource(option.subtitleRes),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = tokens.fgSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) tokens.accent else tokens.border),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            ThemedSegmentedOptions(
                options = AppThemeMode.entries.map { stringResource(it.labelRes) },
                selectedIndex = AppThemeMode.entries.indexOf(selectedThemeMode).coerceAtLeast(0),
                onSelect = { idx -> onSelectThemeMode(AppThemeMode.entries[idx]) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .verticalScroll(rememberScrollState()),
            ) {
                MonolithSectionPageHeader(
                    tag = stringResource(R.string.onboard_eyebrow_theme).uppercase(),
                    title = stringResource(R.string.onboard_style_title),
                    subtitle = stringResource(R.string.onboard_style_sub),
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                styleContent()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            MonolithSectionPageHeader(
                tag = stringResource(R.string.onboard_eyebrow_theme).uppercase(),
                title = stringResource(R.string.onboard_style_title),
                subtitle = stringResource(R.string.onboard_style_sub),
            )
            Spacer(Modifier.height(14.dp))
            styleContent()
        }
    }
}

@Composable
private fun MonolithPermissionsPage(
    isWideLayout: Boolean,
    hasRuntimePermissions: Boolean,
    hasOverlayPermission: Boolean,
    isBatteryUnrestricted: Boolean,
    onRequestRuntimePermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onRefreshPermissions: () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val permCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = tokens.card,
            border = BorderStroke(1.dp, tokens.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                MonolithPermRow(
                    code = "01",
                    title = stringResource(R.string.onboard_perm_bt_title),
                    subtitle = stringResource(R.string.onboard_perm_bt_desc),
                    granted = hasRuntimePermissions,
                    actionLabel = stringResource(R.string.action_allow),
                    onAction = onRequestRuntimePermissions,
                )
                ThemedDivider(modifier = Modifier.padding(horizontal = 14.dp))
                MonolithPermRow(
                    code = "02",
                    title = stringResource(R.string.onboard_perm_overlay_title),
                    subtitle = stringResource(R.string.onboard_perm_overlay_desc),
                    granted = hasOverlayPermission,
                    actionLabel = stringResource(R.string.action_enable),
                    onAction = onRequestOverlayPermission,
                )
                ThemedDivider(modifier = Modifier.padding(horizontal = 14.dp))
                MonolithPermRow(
                    code = "03",
                    title = stringResource(R.string.onboard_perm_battery_title),
                    subtitle = stringResource(R.string.onboard_perm_battery_desc),
                    granted = isBatteryUnrestricted,
                    actionLabel = stringResource(R.string.action_allow),
                    onAction = onRequestBatteryOptimization,
                )
            }
        }
    }

    val refreshBadge: @Composable (Modifier) -> Unit = { mod ->
        val refreshShape = RoundedCornerShape(8.dp)
        Surface(
            onClick = onRefreshPermissions,
            shape = refreshShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, tokens.border),
            modifier = mod
                .heightIn(min = 40.dp)
                .clip(refreshShape),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.onboard_check_again).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        letterSpacing = 0.6.sp,
                    ),
                    color = tokens.accent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MonolithSectionPageHeader(
                    tag = stringResource(R.string.onboard_eyebrow_access).uppercase(),
                    title = stringResource(R.string.onboard_setup_title),
                    subtitle = stringResource(R.string.onboard_setup_sub),
                )
                if (!hasOverlayPermission || !isBatteryUnrestricted) {
                    refreshBadge(Modifier.align(Alignment.Start))
                }
            }
            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                permCard()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            MonolithSectionPageHeader(
                tag = stringResource(R.string.onboard_eyebrow_access).uppercase(),
                title = stringResource(R.string.onboard_setup_title),
                subtitle = stringResource(R.string.onboard_setup_sub),
            )
            Spacer(Modifier.height(14.dp))
            permCard()
            if (!hasOverlayPermission || !isBatteryUnrestricted) {
                Spacer(Modifier.height(10.dp))
                refreshBadge(Modifier.align(Alignment.End))
            }
        }
    }
}

@Composable
private fun MonolithPermRow(
    code: String,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, onClick = onAction)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = if (granted) tokens.batteryGood else tokens.accent,
                )
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = tokens.fgPrimary,
                )
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.fgSecondary)
        }
        if (granted) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(tokens.batteryGood),
                )
                Text(
                    text = stringResource(R.string.action_done).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = tokens.batteryGood,
                )
            }
        } else {
            val actionShape = RoundedCornerShape(8.dp)
            Surface(
                shape = actionShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, tokens.accent),
                modifier = Modifier.heightIn(min = 36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = actionLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonolithReadyPage(
    isWideLayout: Boolean,
    supportsQuickTileRequest: Boolean,
    controlTileAdded: Boolean,
    eqTileAdded: Boolean,
    onRequestAddControlTile: () -> Unit,
    onRequestAddEqTile: () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val isCompactHeight = LocalWindowPosture.current.isCompactHeight
    val reducedMotion = LocalReducedMotion.current
    val spin = if (reducedMotion) {
        0f
    } else {
        rememberInfiniteTransition(label = "monoReadyRing").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 20000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "monoReadyDeg",
        ).value
    }

    val outerSize = when {
        isCompactHeight -> 108.dp
        isWideLayout -> 128.dp
        else -> 144.dp
    }
    val innerSize = when {
        isCompactHeight -> 76.dp
        isWideLayout -> 92.dp
        else -> 102.dp
    }

    val badge: @Composable () -> Unit = {
        Box(
            modifier = Modifier.size(outerSize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                rotate(spin) {
                    drawCircle(
                        color = tokens.accent,
                        radius = size.minDimension * 0.47f,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                        ),
                    )
                }
            }
            Surface(
                modifier = Modifier.size(innerSize),
                shape = CircleShape,
                color = tokens.card,
                border = BorderStroke(1.dp, tokens.border),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.status_ready),
                        tint = tokens.accent,
                        modifier = Modifier.size(if (isCompactHeight) 36.dp else 46.dp),
                    )
                }
            }
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Box(modifier = Modifier.weight(0.4f), contentAlignment = Alignment.Center) {
                badge()
            }
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboard_ready_title).uppercase(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = DotoDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = tokens.fgPrimary,
                )
                Text(
                    text = stringResource(R.string.onboard_ready_body),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = tokens.fgSecondary,
                )
                if (supportsQuickTileRequest) {
                    Spacer(Modifier.height(6.dp))
                    QuickTileChipsGroup(
                        controlTileAdded = controlTileAdded,
                        eqTileAdded = eqTileAdded,
                        onRequestAddControlTile = onRequestAddControlTile,
                        onRequestAddEqTile = onRequestAddEqTile,
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            badge()

            Spacer(Modifier.height(if (isCompactHeight) 16.dp else 28.dp))

            Text(
                text = stringResource(R.string.onboard_ready_title).uppercase(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = DotoDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = tokens.fgPrimary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(if (isCompactHeight) 8.dp else 10.dp))

            Text(
                text = stringResource(R.string.onboard_ready_body),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = tokens.fgSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )

            if (supportsQuickTileRequest) {
                Spacer(Modifier.height(if (isCompactHeight) 14.dp else 22.dp))
                QuickTileChipsGroup(
                    controlTileAdded = controlTileAdded,
                    eqTileAdded = eqTileAdded,
                    onRequestAddControlTile = onRequestAddControlTile,
                    onRequestAddEqTile = onRequestAddEqTile,
                )
            }
        }
    }
}

// =================================================================================================
// 3. ACOUSTIC STUDIO ONBOARDING (1:1 Panasonic / Technics Audio Connect Hi-Fi design language)
// =================================================================================================

@Composable
internal fun StudioOnboarding(props: OnboardingShellProps) {
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isCompactHeight = posture.isCompactHeight
    val page = props.pagerState.currentPage
    val lastPage = props.totalPages - 1
    val progressFrac by animateFloatAsState(
        targetValue = (page + 1) / props.totalPages.toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
        label = "studioOnbProgress",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas),
    ) {
        // Warm Champagne Gold or Studio Cyan hi-fi listening-room spotlight behind top/center stage
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val center = Offset(size.width * 0.5f, size.height * 0.28f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.accent.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = size.width * 0.78f,
                ),
                radius = size.width * 0.78f,
                center = center,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (props.isWideLayout) 840.dp else 760.dp)
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = if (props.isWideLayout) 28.dp else 20.dp, vertical = if (isCompactHeight) 6.dp else 10.dp),
        ) {
            // Technics Audio Connect minimal top bar: back / language, step indicator, skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (page == 0) {
                    val studioLangShape = RoundedCornerShape(10.dp)
                    Surface(
                        onClick = props.onOpenLanguage,
                        shape = studioLangShape,
                        color = tokens.glass,
                        border = BorderStroke(0.75.dp, tokens.border),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(studioLangShape),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 11.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = stringResource(R.string.settings_language),
                                tint = tokens.accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = resolveActiveLanguageDisplayName(props.selectedLanguage).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    letterSpacing = 0.5.sp,
                                ),
                                color = tokens.fgPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = tokens.fgSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                } else {
                    val studioBackShape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(studioBackShape)
                            .clickable(onClick = props.onBackStep),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = studioBackShape,
                            color = tokens.glass,
                            border = BorderStroke(0.5.dp, tokens.border),
                            tonalElevation = 0.dp,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back),
                                    tint = tokens.fgPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (posture.isCompactWidth) {
                        "%02d/%02d".format(page + 1, props.totalPages)
                    } else {
                        stringResource(R.string.onboard_eyebrow_step, page + 1, props.totalPages).uppercase()
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = if (posture.isCompactWidth) 0.8.sp else 1.4.sp,
                    ),
                    color = tokens.fgMuted,
                    maxLines = 1,
                )

                if (props.allowSkip && page < lastPage) {
                    val studioSkipShape = RoundedCornerShape(10.dp)
                    Surface(
                        onClick = props.onFinish,
                        shape = studioSkipShape,
                        color = Color.Transparent,
                        border = BorderStroke(0.5.dp, tokens.border),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(studioSkipShape),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.action_skip),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = tokens.fgSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(44.dp))
                }
            }

            Spacer(Modifier.height(6.dp))

            // Ultra-thin 1.5dp precision hairline progress indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(tokens.divider),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFrac)
                        .fillMaxHeight()
                        .background(tokens.accent),
                )
            }

            HorizontalPager(
                state = props.pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> StudioWelcomePage(isWideLayout = props.isWideLayout)
                    1 -> StudioFeaturesPage(isWideLayout = props.isWideLayout)
                    2 -> StudioStylePage(
                        isWideLayout = props.isWideLayout,
                        selectedStyle = props.selectedThemeStyle,
                        selectedStudioAccent = props.selectedStudioAccent,
                        selectedThemeMode = props.selectedThemeMode,
                        onSelectThemeStyle = props.onSelectThemeStyle,
                        onSelectStudioAccent = props.onSelectStudioAccent,
                        onSelectThemeMode = props.onSelectThemeMode,
                    )
                    3 -> StudioPermissionsPage(
                        isWideLayout = props.isWideLayout,
                        hasRuntimePermissions = props.hasRuntimePermissions,
                        hasOverlayPermission = props.hasOverlayPermission,
                        isBatteryUnrestricted = props.isBatteryUnrestricted,
                        onRequestRuntimePermissions = props.onRequestRuntimePermissions,
                        onRequestOverlayPermission = props.onRequestOverlayPermission,
                        onRequestBatteryOptimization = props.onRequestBatteryOptimization,
                        onRefreshPermissions = props.onRefreshPermissions,
                    )
                    else -> StudioReadyPage(
                        isWideLayout = props.isWideLayout,
                        supportsQuickTileRequest = props.supportsQuickTileRequest,
                        controlTileAdded = props.controlTileAdded,
                        eqTileAdded = props.eqTileAdded,
                        onRequestAddControlTile = props.onRequestAddControlTile,
                        onRequestAddEqTile = props.onRequestAddEqTile,
                    )
                }
            }

            // Sleek full-width Technics Acoustic Studio hardware CTA
            val primaryLabel = stringResource(
                if (page < lastPage) R.string.action_continue else R.string.action_get_started,
            )
            val studioCtaShape = RoundedCornerShape(12.dp)
            Surface(
                onClick = props.onForwardStep,
                shape = studioCtaShape,
                color = tokens.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (isCompactHeight) 6.dp else 10.dp, bottom = if (isCompactHeight) 4.dp else 10.dp)
                    .height(if (isCompactHeight) 48.dp else 52.dp)
                    .clip(studioCtaShape),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp,
                        ),
                        color = tokens.accentOn,
                    )
                    if (page < lastPage) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = tokens.accentOn,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioWelcomePage(isWideLayout: Boolean) {
    val tokens = MoondropDesign.tokens
    val isCompactHeight = LocalWindowPosture.current.isCompactHeight
    val reducedMotion = LocalReducedMotion.current
    val pulse = if (reducedMotion) {
        0.42f
    } else {
        rememberInfiniteTransition(label = "studioHalo").animateFloat(
            initialValue = 0.28f,
            targetValue = 0.56f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "studioHaloAlpha",
        ).value
    }

    val outerSize = when {
        isCompactHeight -> 126.dp
        isWideLayout -> 152.dp
        else -> 180.dp
    }
    val innerSize = when {
        isCompactHeight -> 86.dp
        isWideLayout -> 104.dp
        else -> 120.dp
    }

    val emblem: @Composable () -> Unit = {
        Box(
            modifier = Modifier.size(outerSize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = tokens.accent.copy(alpha = pulse * 0.45f),
                    radius = size.minDimension * 0.49f,
                    style = Stroke(width = 0.75.dp.toPx()),
                )
                drawCircle(
                    color = tokens.border,
                    radius = size.minDimension * 0.41f,
                    style = Stroke(width = 0.75.dp.toPx()),
                )
            }
            Surface(
                modifier = Modifier.size(innerSize),
                shape = CircleShape,
                border = BorderStroke(0.75.dp, tokens.accent.copy(alpha = 0.55f)),
                shadowElevation = 10.dp,
            ) {
                OnboardingLogoBox()
            }
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Box(modifier = Modifier.weight(0.4f), contentAlignment = Alignment.Center) {
                emblem()
            }
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboard_eyebrow_companion).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.8.sp,
                    ),
                    color = tokens.accent,
                )
                Text(
                    text = stringResource(R.string.onboard_welcome_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = tokens.fgPrimary,
                )
                Text(
                    text = stringResource(R.string.onboard_welcome_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.fgSecondary,
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            emblem()

            Spacer(Modifier.height(if (isCompactHeight) 16.dp else 28.dp))

            Text(
                text = stringResource(R.string.onboard_eyebrow_companion).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.8.sp,
                ),
                color = tokens.accent,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.onboard_welcome_title_multiline),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                ),
                color = tokens.fgPrimary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.onboard_welcome_body),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.fgSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun StudioSectionHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    centered: Boolean = true,
) {
    val tokens = MoondropDesign.tokens
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
            ),
            color = tokens.accent,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = tokens.fgPrimary,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.fgSecondary,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            modifier = if (centered) Modifier.padding(horizontal = 12.dp) else Modifier,
        )
    }
}

@Composable
private fun StudioFeaturesPage(isWideLayout: Boolean) {
    val tokens = MoondropDesign.tokens
    val items = listOf(
        Triple(Icons.Rounded.SpatialAudioOff, stringResource(R.string.onboard_feat_popup_title), stringResource(R.string.onboard_feat_popup_desc)),
        Triple(Icons.Rounded.NotificationsActive, stringResource(R.string.onboard_feat_tiles_title), stringResource(R.string.onboard_feat_tiles_desc)),
        Triple(Icons.Rounded.Equalizer, stringResource(R.string.onboard_feat_studio_title), stringResource(R.string.onboard_feat_studio_desc)),
    )

    val featuresCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = tokens.card,
            border = BorderStroke(0.5.dp, tokens.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                items.forEachIndexed { idx, (icon, title, subtitle) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (idx == 0) tokens.accentFill else tokens.track)
                                .border(0.5.dp, if (idx == 0) tokens.accent.copy(alpha = 0.5f) else tokens.border, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (idx == 0) tokens.accent else tokens.fgPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.fgPrimary)
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.fgSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(if (idx == 0) tokens.accent else tokens.border),
                        )
                    }
                    if (idx < items.lastIndex) {
                        ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .verticalScroll(rememberScrollState()),
            ) {
                StudioSectionHeader(
                    eyebrow = stringResource(R.string.onboard_eyebrow_sound_control).uppercase(),
                    title = stringResource(R.string.onboard_features_title),
                    subtitle = stringResource(R.string.onboard_features_sub),
                    centered = false,
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                featuresCard()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            StudioSectionHeader(
                eyebrow = stringResource(R.string.onboard_eyebrow_sound_control).uppercase(),
                title = stringResource(R.string.onboard_features_title),
                subtitle = stringResource(R.string.onboard_features_sub),
            )
            Spacer(Modifier.height(20.dp))
            featuresCard()
        }
    }
}

@Composable
private fun StudioStylePage(
    isWideLayout: Boolean,
    selectedStyle: AppThemeStyle,
    selectedStudioAccent: StudioAccent,
    selectedThemeMode: AppThemeMode,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectStudioAccent: (StudioAccent) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val isDark = tokens.isDark
    val transitionController = LocalThemeTransitionController.current
    val expressivePalette = rememberExpressivePreviewPalette(isDark)

    val styleCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = tokens.card,
            border = BorderStroke(0.5.dp, tokens.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeStyle.entries.forEach { option ->
                    val isSelected = option == selectedStyle
                    var rowCoords by remember(option) { mutableStateOf<LayoutCoordinates?>(null) }
                    var rowTapInRoot by remember(option) { mutableStateOf<Offset?>(null) }
                    val swatches = themeSwatchesFor(option, selectedStudioAccent, isDark)
                    Surface(
                        onClick = {
                            if (!isSelected) {
                                val origin = rowTapInRoot ?: rowCoords?.let {
                                    if (it.isAttached) it.boundsInRoot().center else null
                                }
                                if (transitionController != null) {
                                    transitionController.switchStyle(
                                        targetStyle = option,
                                        studioAccent = selectedStudioAccent,
                                        expressivePrimary = expressivePalette.first,
                                        expressiveTertiary = expressivePalette.second,
                                        expressiveContainer = expressivePalette.third,
                                        isDark = isDark,
                                        originInRoot = origin,
                                    ) {
                                        onSelectThemeStyle(option)
                                    }
                                } else {
                                    onSelectThemeStyle(option)
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) tokens.accentFill else tokens.glass,
                        border = BorderStroke(0.75.dp, if (isSelected) tokens.accent else tokens.border),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .onGloballyPositioned { rowCoords = it }
                            .pointerInput(option) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val c = rowCoords
                                    if (c != null && c.isAttached) {
                                        rowTapInRoot = c.localToRoot(down.position)
                                    }
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                swatches.forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(swatch),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(option.labelRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.fgPrimary,
                                )
                                Text(
                                    text = stringResource(option.subtitleRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.fgSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(if (isSelected) 18.dp else 8.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) tokens.accent else tokens.border),
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = selectedStyle == AppThemeStyle.STUDIO,
                    enter = expandVertically(
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                    ) + fadeIn(animationSpec = tween(220)),
                    exit = shrinkVertically(
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                    ) + fadeOut(animationSpec = tween(220)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioAccent.entries.forEach { accentOpt ->
                            val isAccentSelected = accentOpt == selectedStudioAccent
                            var accentCoords by remember(accentOpt) { mutableStateOf<LayoutCoordinates?>(null) }
                            var accentTapInRoot by remember(accentOpt) { mutableStateOf<Offset?>(null) }
                            val swatchColor = if (accentOpt == StudioAccent.CHAMPAGNE) {
                                if (isDark) Color(0xFFF2C272) else Color(0xFF9A6400)
                            } else {
                                if (isDark) Color(0xFF00CBEB) else Color(0xFF007B94)
                            }
                            val accentShape = RoundedCornerShape(10.dp)
                            Surface(
                                onClick = {
                                    if (!isAccentSelected) {
                                        val origin = accentTapInRoot ?: accentCoords?.let {
                                            if (it.isAttached) it.boundsInRoot().center else null
                                        }
                                        if (transitionController != null) {
                                            transitionController.switchStudioAccent(
                                                accent = accentOpt,
                                                isDark = isDark,
                                                originInRoot = origin,
                                            ) {
                                                onSelectStudioAccent(accentOpt)
                                            }
                                        } else {
                                            onSelectStudioAccent(accentOpt)
                                        }
                                    }
                                },
                                shape = accentShape,
                                color = if (isAccentSelected) tokens.accentFill else tokens.glass,
                                border = BorderStroke(0.75.dp, if (isAccentSelected) swatchColor else tokens.border),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(accentShape)
                                    .onGloballyPositioned { accentCoords = it }
                                    .pointerInput(accentOpt) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val c = accentCoords
                                            if (c != null && c.isAttached) {
                                                accentTapInRoot = c.localToRoot(down.position)
                                            }
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor),
                                    )
                                    Text(
                                        text = stringResource(accentOpt.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isAccentSelected) tokens.fgPrimary else tokens.fgSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                ThemedDivider(modifier = Modifier.padding(vertical = 2.dp))

                ThemedSegmentedOptions(
                    options = AppThemeMode.entries.map { stringResource(it.labelRes) },
                    selectedIndex = AppThemeMode.entries.indexOf(selectedThemeMode).coerceAtLeast(0),
                    onSelect = { idx -> onSelectThemeMode(AppThemeMode.entries[idx]) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .verticalScroll(rememberScrollState()),
            ) {
                StudioSectionHeader(
                    eyebrow = stringResource(R.string.onboard_eyebrow_visual_finish).uppercase(),
                    title = stringResource(R.string.onboard_style_title),
                    subtitle = stringResource(R.string.onboard_style_sub),
                    centered = false,
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                styleCard()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            StudioSectionHeader(
                eyebrow = stringResource(R.string.onboard_eyebrow_visual_finish).uppercase(),
                title = stringResource(R.string.onboard_style_title),
                subtitle = stringResource(R.string.onboard_style_sub),
            )
            Spacer(Modifier.height(16.dp))
            styleCard()
        }
    }
}

@Composable
private fun StudioPermissionsPage(
    isWideLayout: Boolean,
    hasRuntimePermissions: Boolean,
    hasOverlayPermission: Boolean,
    isBatteryUnrestricted: Boolean,
    onRequestRuntimePermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onRefreshPermissions: () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val permCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = tokens.card,
            border = BorderStroke(0.5.dp, tokens.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                StudioPermRow(
                    icon = Icons.Rounded.Bluetooth,
                    title = stringResource(R.string.onboard_perm_bt_title),
                    subtitle = stringResource(R.string.onboard_perm_bt_desc),
                    granted = hasRuntimePermissions,
                    actionLabel = stringResource(R.string.action_allow),
                    onAction = onRequestRuntimePermissions,
                )
                ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                StudioPermRow(
                    icon = Icons.Rounded.Layers,
                    title = stringResource(R.string.onboard_perm_overlay_title),
                    subtitle = stringResource(R.string.onboard_perm_overlay_desc),
                    granted = hasOverlayPermission,
                    actionLabel = stringResource(R.string.action_enable),
                    onAction = onRequestOverlayPermission,
                )
                ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                StudioPermRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.onboard_perm_battery_title),
                    subtitle = stringResource(R.string.onboard_perm_battery_desc),
                    granted = isBatteryUnrestricted,
                    actionLabel = stringResource(R.string.action_allow),
                    onAction = onRequestBatteryOptimization,
                )
            }
        }
    }

    val refreshChip: @Composable (Modifier) -> Unit = { mod ->
        val refreshShape = RoundedCornerShape(10.dp)
        Surface(
            onClick = onRefreshPermissions,
            shape = refreshShape,
            color = Color.Transparent,
            border = BorderStroke(0.5.dp, tokens.accent.copy(alpha = 0.5f)),
            tonalElevation = 0.dp,
            modifier = mod
                .heightIn(min = 40.dp)
                .clip(refreshShape),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.onboard_check_again).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp,
                    ),
                    color = tokens.accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StudioSectionHeader(
                    eyebrow = stringResource(R.string.onboard_eyebrow_device_link).uppercase(),
                    title = stringResource(R.string.onboard_setup_title),
                    subtitle = stringResource(R.string.onboard_setup_sub),
                    centered = false,
                )
                if (!hasOverlayPermission || !isBatteryUnrestricted) {
                    refreshChip(Modifier.align(Alignment.Start))
                }
            }
            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                permCard()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            StudioSectionHeader(
                eyebrow = stringResource(R.string.onboard_eyebrow_device_link).uppercase(),
                title = stringResource(R.string.onboard_setup_title),
                subtitle = stringResource(R.string.onboard_setup_sub),
            )
            Spacer(Modifier.height(18.dp))
            permCard()
            if (!hasOverlayPermission || !isBatteryUnrestricted) {
                Spacer(Modifier.height(8.dp))
                refreshChip(Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable
private fun StudioPermRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, onClick = onAction)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (granted) tokens.accentFill else tokens.track)
                .border(0.5.dp, if (granted) tokens.accent else tokens.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.Check else icon,
                contentDescription = null,
                tint = if (granted) tokens.accent else tokens.fgPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.fgPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.fgSecondary)
        }
        if (granted) {
            Text(
                text = stringResource(R.string.action_done).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                ),
                color = tokens.accent,
            )
        } else {
            val actionShape = RoundedCornerShape(10.dp)
            Surface(
                shape = actionShape,
                color = tokens.glass,
                border = BorderStroke(0.75.dp, tokens.border),
                tonalElevation = 0.dp,
                modifier = Modifier.heightIn(min = 36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = actionLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = tokens.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioReadyPage(
    isWideLayout: Boolean,
    supportsQuickTileRequest: Boolean,
    controlTileAdded: Boolean,
    eqTileAdded: Boolean,
    onRequestAddControlTile: () -> Unit,
    onRequestAddEqTile: () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val isCompactHeight = LocalWindowPosture.current.isCompactHeight
    val outerSize = when {
        isCompactHeight -> 110.dp
        isWideLayout -> 132.dp
        else -> 152.dp
    }
    val innerSize = when {
        isCompactHeight -> 74.dp
        isWideLayout -> 86.dp
        else -> 96.dp
    }

    val badge: @Composable () -> Unit = {
        Box(
            modifier = Modifier.size(outerSize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = tokens.accent.copy(alpha = 0.35f),
                    radius = size.minDimension * 0.48f,
                    style = Stroke(width = 0.75.dp.toPx()),
                )
                drawCircle(
                    color = tokens.border,
                    radius = size.minDimension * 0.40f,
                    style = Stroke(width = 0.5.dp.toPx()),
                )
            }
            Box(
                modifier = Modifier
                    .size(innerSize)
                    .clip(CircleShape)
                    .background(tokens.accentFill)
                    .border(0.75.dp, tokens.accent.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.status_ready),
                    tint = tokens.accent,
                    modifier = Modifier.size(if (isCompactHeight) 34.dp else 44.dp),
                )
            }
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Box(modifier = Modifier.weight(0.4f), contentAlignment = Alignment.Center) {
                badge()
            }
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboard_eyebrow_ready).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp,
                    ),
                    color = tokens.accent,
                )
                Text(
                    text = stringResource(R.string.onboard_ready_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = tokens.fgPrimary,
                )
                Text(
                    text = stringResource(R.string.onboard_ready_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.fgSecondary,
                )
                if (supportsQuickTileRequest) {
                    Spacer(Modifier.height(6.dp))
                    QuickTileChipsGroup(
                        controlTileAdded = controlTileAdded,
                        eqTileAdded = eqTileAdded,
                        onRequestAddControlTile = onRequestAddControlTile,
                        onRequestAddEqTile = onRequestAddEqTile,
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            badge()

            Spacer(Modifier.height(if (isCompactHeight) 16.dp else 26.dp))

            Text(
                text = stringResource(R.string.onboard_eyebrow_ready).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                ),
                color = tokens.accent,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboard_ready_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = tokens.fgPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.onboard_ready_body),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.fgSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            if (supportsQuickTileRequest) {
                Spacer(Modifier.height(if (isCompactHeight) 14.dp else 22.dp))
                QuickTileChipsGroup(
                    controlTileAdded = controlTileAdded,
                    eqTileAdded = eqTileAdded,
                    onRequestAddControlTile = onRequestAddControlTile,
                    onRequestAddEqTile = onRequestAddEqTile,
                )
            }
        }
    }
}
