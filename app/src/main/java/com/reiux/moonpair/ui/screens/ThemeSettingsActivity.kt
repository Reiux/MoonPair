package com.reiux.moonpair.ui.screens

import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reiux.moonpair.R
import com.reiux.moonpair.prefs.AppColorSpec
import com.reiux.moonpair.prefs.AppPaletteStyle
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppSettings
import com.reiux.moonpair.prefs.AppThemeMode
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.LocaleHelper
import com.reiux.moonpair.prefs.StudioAccent
import com.reiux.moonpair.ui.components.AppThemeBackdrop
import com.reiux.moonpair.ui.components.ColorSwatchGrid
import com.reiux.moonpair.ui.components.ExpressiveSwitch
import com.reiux.moonpair.ui.components.LocalThemeTransitionController
import com.reiux.moonpair.ui.components.ThemeTransitionHost
import com.reiux.moonpair.ui.components.ThemedCard
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedSectionHeader
import com.reiux.moonpair.ui.components.ThemedSegmentedOptions
import com.reiux.moonpair.ui.components.ThemedSubScreenTopBar
import com.reiux.moonpair.ui.components.hyperOsScrollPhysics
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.MoonPairTheme
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import com.reiux.moonpair.ui.theme.rememberDeskTopStageSpec
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.extra.WindowDropdown
import top.yukonga.miuix.kmp.theme.miuixShape

class ThemeSettingsActivity : ComponentActivity() {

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
            ThemeTransitionHost {
                MoonPairTheme {
                    val settings by AppPreferences.settings.collectAsState()
                    ThemeSettingsScreen(
                        settings = settings,
                        onBack = { finish() },
                        onSelectThemeStyle = { AppPreferences.setThemeStyle(this, it) },
                        onSelectStudioAccent = { AppPreferences.setStudioAccent(this, it) },
                        onSelectThemeMode = { AppPreferences.setThemeMode(this, it) },
                        onToggleAmoledDark = { AppPreferences.setAmoledDark(this, it) },
                        onToggleFloatingNavBar = { AppPreferences.setHyperOsFloatingNavBar(this, it) },
                        onToggleLiteVisualEffects = { AppPreferences.setLiteVisualEffects(this, it) },
                        onToggleDynamicColor = { AppPreferences.setUseDynamicColor(this, it) },
                        onToggleHyperOsMonet = { AppPreferences.setUseHyperOsMonet(this, it) },
                        onSelectColorSpec = { AppPreferences.setColorSpec(this, it) },
                        onSelectPaletteStyle = { AppPreferences.setPaletteStyle(this, it) },
                        onSelectSeedColorArgb = { AppPreferences.setSeedColorArgb(this, it) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun ThemeSettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectStudioAccent: (StudioAccent) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleAmoledDark: (Boolean) -> Unit,
    onToggleFloatingNavBar: (Boolean) -> Unit,
    onToggleLiteVisualEffects: (Boolean) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleHyperOsMonet: (Boolean) -> Unit,
    onSelectColorSpec: (AppColorSpec) -> Unit,
    onSelectPaletteStyle: (AppPaletteStyle) -> Unit,
    onSelectSeedColorArgb: (Int) -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val motion = MaterialTheme.motionScheme
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isDark = tokens.isDark
    val effectiveSpec = settings.paletteStyle.effectiveSpec(settings.colorSpec)
    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    val midShape = RoundedCornerShape(8.dp)
    val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizontalPad = if (isHyperOs) 12.dp else 16.dp

    AppThemeBackdrop(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ThemedSubScreenTopBar(
                    title = stringResource(R.string.settings_theme_appearance_title),
                    onBack = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                )
            },
        ) { innerPadding ->
            val displaySection: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemedSectionHeader(stringResource(R.string.theme_section_display))
                    if (isHyperOs) {
                        val modeItems = AppThemeMode.entries.map { stringResource(it.labelRes) }
                        val modeIdx = AppThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0)
                        MiuixCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = tokens.cardRadius,
                            insideMargin = PaddingValues(0.dp),
                            colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                        ) {
                            WindowDropdown(
                                items = modeItems,
                                selectedIndex = modeIdx,
                                title = stringResource(R.string.theme_mode_label),
                                showValue = true,
                                onSelectedIndexChange = { idx ->
                                    AppThemeMode.entries.getOrNull(idx)?.let(onSelectThemeMode)
                                },
                            )
                            SuperSwitch(
                                checked = settings.amoledDark,
                                onCheckedChange = onToggleAmoledDark,
                                title = stringResource(R.string.theme_amoled_title),
                                summary = if (isDark) {
                                    stringResource(R.string.theme_amoled_sub_dark)
                                } else {
                                    stringResource(R.string.theme_amoled_sub_light)
                                },
                                enabled = isDark,
                            )
                            val supportsLiquidNav = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            SuperSwitch(
                                checked = supportsLiquidNav && settings.hyperOsFloatingNavBar,
                                onCheckedChange = onToggleFloatingNavBar,
                                title = stringResource(R.string.theme_floating_bar_title),
                                summary = stringResource(
                                    if (supportsLiquidNav) {
                                        R.string.theme_floating_bar_sub
                                    } else {
                                        R.string.theme_floating_bar_sub_legacy
                                    },
                                ),
                                enabled = supportsLiquidNav,
                            )
                            SuperSwitch(
                                checked = settings.liteVisualEffects,
                                onCheckedChange = onToggleLiteVisualEffects,
                                title = stringResource(R.string.theme_lite_visuals_title),
                                summary = stringResource(R.string.theme_lite_visuals_sub),
                            )
                        }
                    } else if (isExpressive) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = topShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(MaterialShapes.Sunny.toShape())
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LightMode,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.theme_mode_label),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    ThemedSegmentedOptions(
                                        options = AppThemeMode.entries.map { stringResource(it.labelRes) },
                                        selectedIndex = AppThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                                        onSelect = { idx -> onSelectThemeMode(AppThemeMode.entries[idx]) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            Surface(
                                onClick = { onToggleAmoledDark(!settings.amoledDark) },
                                enabled = isDark,
                                shape = midShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(midShape),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                        .alpha(if (isDark) 1f else 0.48f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(MaterialShapes.Gem.toShape())
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DarkMode,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 4.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.theme_amoled_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (isDark) {
                                                stringResource(R.string.theme_amoled_sub_dark)
                                            } else {
                                                stringResource(R.string.theme_amoled_sub_light)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    ExpressiveSwitch(
                                        checked = settings.amoledDark,
                                        onCheckedChange = onToggleAmoledDark,
                                        enabled = isDark,
                                    )
                                }
                            }
                            Surface(
                                onClick = { onToggleLiteVisualEffects(!settings.liteVisualEffects) },
                                shape = botShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(botShape),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(MaterialShapes.Cookie4Sided.toShape())
                                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 4.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.theme_lite_visuals_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = stringResource(R.string.theme_lite_visuals_sub),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    ExpressiveSwitch(
                                        checked = settings.liteVisualEffects,
                                        onCheckedChange = onToggleLiteVisualEffects,
                                    )
                                }
                            }
                        }
                    } else {
                        ThemedCard(
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val isMonolith = style == AppThemeStyle.MONOLITH
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 16.dp,
                                        bottom = 14.dp,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = if (isMonolith) {
                                            stringResource(R.string.theme_mode_label).uppercase()
                                        } else {
                                            stringResource(R.string.theme_mode_label)
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                            letterSpacing = if (isMonolith) 0.8.sp else 0.sp,
                                        ),
                                        color = tokens.fgPrimary,
                                    )
                                    ThemedSegmentedOptions(
                                        options = AppThemeMode.entries.map { stringResource(it.labelRes) },
                                        selectedIndex = AppThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                                        onSelect = { idx -> onSelectThemeMode(AppThemeMode.entries[idx]) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                ThemeSwitchRow(
                                    title = stringResource(R.string.theme_amoled_title),
                                    subtitle = if (isDark) {
                                        stringResource(R.string.theme_amoled_sub_dark)
                                    } else {
                                        stringResource(R.string.theme_amoled_sub_light)
                                    },
                                    checked = settings.amoledDark,
                                    onCheckedChange = onToggleAmoledDark,
                                    enabled = isDark,
                                )
                                ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                ThemeSwitchRow(
                                    title = stringResource(R.string.theme_lite_visuals_title),
                                    subtitle = stringResource(R.string.theme_lite_visuals_sub),
                                    checked = settings.liteVisualEffects,
                                    onCheckedChange = onToggleLiteVisualEffects,
                                )
                            }
                        }
                    }
                }
            }

            val colorsSection: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemedSectionHeader(stringResource(R.string.theme_section_colors))
                    if (isHyperOs) {
                        val paletteItems = AppPaletteStyle.entries.map { stringResource(it.labelRes) }
                        val selectedPaletteIdx = AppPaletteStyle.entries.indexOf(settings.paletteStyle).coerceAtLeast(0)
                        val colorSpecItems = AppColorSpec.entries.map { stringResource(it.labelRes) }
                        val selectedSpecIdx = AppColorSpec.entries.indexOf(effectiveSpec).coerceAtLeast(0)

                        MiuixCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = tokens.cardRadius,
                            insideMargin = PaddingValues(0.dp),
                            colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                        ) {
                            SuperSwitch(
                                checked = settings.useHyperOsMonet,
                                onCheckedChange = onToggleHyperOsMonet,
                                title = stringResource(R.string.theme_custom_colors_title),
                                summary = stringResource(R.string.theme_custom_colors_sub),
                            )
                            AnimatedVisibility(
                                visible = settings.useHyperOsMonet,
                                enter = expandVertically(animationSpec = spring(0.85f, 450f)) +
                                    fadeIn(animationSpec = tween(200)),
                                exit = shrinkVertically(animationSpec = spring(0.85f, 450f)) +
                                    fadeOut(animationSpec = tween(200)),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        SuperSwitch(
                                            checked = settings.useDynamicColor,
                                            onCheckedChange = onToggleDynamicColor,
                                            title = stringResource(R.string.theme_dynamic_color_title),
                                            summary = stringResource(R.string.theme_dynamic_color_sub),
                                        )
                                    }
                                    WindowDropdown(
                                        items = paletteItems,
                                        selectedIndex = selectedPaletteIdx,
                                        title = stringResource(R.string.theme_palette_style_title),
                                        showValue = true,
                                        onSelectedIndexChange = { idx ->
                                            AppPaletteStyle.entries.getOrNull(idx)?.let(onSelectPaletteStyle)
                                        },
                                    )
                                    WindowDropdown(
                                        items = colorSpecItems,
                                        selectedIndex = selectedSpecIdx,
                                        title = stringResource(R.string.theme_color_spec_title),
                                        enabled = !(settings.useDynamicColor &&
                                            settings.paletteStyle == AppPaletteStyle.SYSTEM &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) &&
                                            settings.paletteStyle.supportedSpecs.size > 1,
                                        showValue = true,
                                        onSelectedIndexChange = { idx ->
                                            AppColorSpec.entries.getOrNull(idx)?.let(onSelectColorSpec)
                                        },
                                    )
                                    AnimatedVisibility(
                                        visible = !settings.useDynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S,
                                        enter = expandVertically(animationSpec = spring(0.85f, 450f)) +
                                            fadeIn(animationSpec = tween(200)),
                                        exit = shrinkVertically(animationSpec = spring(0.85f, 450f)) +
                                            fadeOut(animationSpec = tween(200)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                                        ) {
                                            ColorSwatchGrid(
                                                selectedSeedArgb = settings.seedColorArgb,
                                                paletteStyle = settings.paletteStyle,
                                                colorSpec = settings.colorSpec,
                                                onSelectSeedArgb = onSelectSeedColorArgb,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val showDynamicToggle = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        val showSwatchGrid = !settings.useDynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (showDynamicToggle) {
                                Surface(
                                    onClick = { onToggleDynamicColor(!settings.useDynamicColor) },
                                    shape = topShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(topShape),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(MaterialShapes.Flower.toShape())
                                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 4.dp),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.theme_dynamic_color_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = stringResource(R.string.theme_dynamic_color_sub),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        ExpressiveSwitch(
                                            checked = settings.useDynamicColor,
                                            onCheckedChange = onToggleDynamicColor,
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = if (showDynamicToggle) midShape else topShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(MaterialShapes.Clover4Leaf.toShape())
                                                .background(MaterialTheme.colorScheme.secondaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ColorLens,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.theme_palette_style_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    val paletteChip: @Composable (AppPaletteStyle) -> Unit = { pal ->
                                        val isSelected = pal == settings.paletteStyle
                                        ToggleButton(
                                            checked = isSelected,
                                            onCheckedChange = { onSelectPaletteStyle(pal) },
                                            shapes = ToggleButtonDefaults.shapes(),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = stringResource(pal.labelRes),
                                                style = if (isSelected) {
                                                    MaterialTheme.typography.labelLargeEmphasized
                                                } else {
                                                    MaterialTheme.typography.labelLarge
                                                },
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                    if (posture.isWideWidth) {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            AppPaletteStyle.entries.forEach { pal ->
                                                paletteChip(pal)
                                            }
                                        }
                                    } else {
                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            items(AppPaletteStyle.entries, key = { it.name }) { pal ->
                                                paletteChip(pal)
                                            }
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = if (showSwatchGrid) midShape else botShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(MaterialShapes.Clover4Leaf.toShape())
                                                .background(MaterialTheme.colorScheme.secondaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.theme_color_spec_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    ThemedSegmentedOptions(
                                        options = AppColorSpec.entries.map { stringResource(it.labelRes) },
                                        selectedIndex = AppColorSpec.entries.indexOf(effectiveSpec).coerceAtLeast(0),
                                        onSelect = { idx ->
                                            AppColorSpec.entries.getOrNull(idx)?.let(onSelectColorSpec)
                                        },
                                        enabled = !(settings.useDynamicColor &&
                                            settings.paletteStyle == AppPaletteStyle.SYSTEM &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) &&
                                            settings.paletteStyle.supportedSpecs.size > 1,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = showSwatchGrid,
                                enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) +
                                    fadeIn(animationSpec = motion.fastEffectsSpec()),
                                exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) +
                                    fadeOut(animationSpec = motion.fastEffectsSpec()),
                            ) {
                                Surface(
                                    shape = botShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                    ) {
                                        ColorSwatchGrid(
                                            selectedSeedArgb = settings.seedColorArgb,
                                            paletteStyle = settings.paletteStyle,
                                            colorSpec = settings.colorSpec,
                                            onSelectSeedArgb = onSelectSeedColorArgb,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter,
            ) {
                CompositionLocalProvider(
                    LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
                ) {
                    if (posture.isTabletopPosture) {
                        val (deskMeasureMod, deskTopHeight) = rememberDeskTopStageSpec(posture)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(deskMeasureMod)
                                .widthIn(max = 760.dp)
                                .padding(horizontal = horizontalPad),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(deskTopHeight)
                                    .hyperOsScrollPhysics(isHyperOs)
                                    .verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ThemedSectionHeader(stringResource(R.string.theme_section_style))
                                    ThemeStylePreviewGrid(
                                        selectedStyle = settings.themeStyle,
                                        selectedStudioAccent = settings.studioAccent,
                                        onSelectThemeStyle = onSelectThemeStyle,
                                        onSelectStudioAccent = onSelectStudioAccent,
                                    )
                                }
                            }
                            Spacer(Modifier.height(posture.tabletopVerticalGap(12.dp)))
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .hyperOsScrollPhysics(isHyperOs),
                                contentPadding = PaddingValues(
                                    top = 4.dp,
                                    bottom = 24.dp + navBottomPadding,
                                ),
                                verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 16.dp else 18.dp),
                            ) {
                                item { displaySection() }
                                if (style == AppThemeStyle.HYPEROS || style == AppThemeStyle.EXPRESSIVE) {
                                    item { colorsSection() }
                                }
                                item { Spacer(Modifier.height(12.dp)) }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = LocalWindowPosture.current.adaptiveSheetMaxWidth(760.dp))
                                .hyperOsScrollPhysics(isHyperOs),
                            contentPadding = PaddingValues(
                                start = horizontalPad,
                                end = horizontalPad,
                                top = 12.dp,
                                bottom = 24.dp + navBottomPadding,
                            ),
                            verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 16.dp else 18.dp),
                        ) {
                            // Section 1: Clean 2x2 Visual Theme Preview Grid (no double-nested boxes!)
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    ThemedSectionHeader(stringResource(R.string.theme_section_style))
                                    ThemeStylePreviewGrid(
                                        selectedStyle = settings.themeStyle,
                                        selectedStudioAccent = settings.studioAccent,
                                        onSelectThemeStyle = onSelectThemeStyle,
                                        onSelectStudioAccent = onSelectStudioAccent,
                                    )
                                }
                            }

                            // Section 2: Display (Theme Mode, AMOLED Black, Floating Bottom Bar)
                            item { displaySection() }

                            // Section 3: Unified Colors & Color Spec card (HyperOS & Material Expressive)
                            if (style == AppThemeStyle.HYPEROS || style == AppThemeStyle.EXPRESSIVE) {
                                item { colorsSection() }
                            }

                            item { Spacer(Modifier.height(12.dp)) }
                        }
                    }
                }
            }
        }
    }
}

private data class ThemeMiniPalette(
    val canvas: Color,
    val card: Color,
    val accent: Color,
    val secondary: Color,
    val textLine: Color,
    val isSharp: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemeStylePreviewGrid(
    selectedStyle: AppThemeStyle,
    selectedStudioAccent: StudioAccent,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectStudioAccent: (StudioAccent) -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val activeStyle = MoondropDesign.style
    val isExpressiveActive = activeStyle == AppThemeStyle.EXPRESSIVE
    val motion = MaterialTheme.motionScheme
    val expressiveScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val isDark = tokens.isDark
    val transitionController = LocalThemeTransitionController.current

    val settings by com.reiux.moonpair.prefs.AppPreferences.settings.collectAsState()
    val resolvedSeedColor: Color = if (settings.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        androidx.compose.ui.res.colorResource(id = android.R.color.system_accent1_500)
    } else {
        Color(settings.seedColorArgb)
    }
    val expressivePalette = remember(
        context,
        isDark,
        isExpressiveActive,
        expressiveScheme,
        resolvedSeedColor,
        settings.useDynamicColor,
        settings.paletteStyle,
        settings.colorSpec,
    ) {
        if (isExpressiveActive) {
            Triple(expressiveScheme.primary, expressiveScheme.tertiary, expressiveScheme.primaryContainer)
        } else {
            val scheme = com.reiux.moonpair.ui.theme.ColorSpecEngine.resolveExpressiveColorScheme(
                context = context,
                seedColor = resolvedSeedColor,
                isDark = isDark,
                useDynamicColor = settings.useDynamicColor,
                palette = settings.paletteStyle,
                preferredSpec = settings.colorSpec,
            )
            Triple(scheme.primary, scheme.tertiary, scheme.primaryContainer)
        }
    }

    val tileShape = when (activeStyle) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.extraLarge
        AppThemeStyle.HYPEROS -> miuixShape(tokens.cardRadius)
        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.cardRadius)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gridMaxWidth = maxWidth
        val columns = if (gridMaxWidth >= 580.dp) 4 else 2
        val narrowTitle = gridMaxWidth < 340.dp
        val stackStudioAccent = gridMaxWidth < 360.dp

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val rows = AppThemeStyle.entries.chunked(columns)
            rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { option ->
                    val isSelected = option == selectedStyle
                    var tileCoords by remember(option) { mutableStateOf<LayoutCoordinates?>(null) }
                    var tileTapInRoot by remember(option) { mutableStateOf<Offset?>(null) }

                    val mini = when (option) {
                        AppThemeStyle.EXPRESSIVE -> if (isExpressiveActive) {
                            ThemeMiniPalette(
                                canvas = expressiveScheme.surface,
                                card = expressiveScheme.surfaceContainerHigh,
                                accent = expressiveScheme.primary,
                                secondary = expressiveScheme.tertiary,
                                textLine = expressiveScheme.onSurface,
                            )
                        } else if (isDark) {
                            ThemeMiniPalette(
                                canvas = Color(0xFF131520),
                                card = Color(0xFF212436),
                                accent = expressivePalette.first,
                                secondary = expressivePalette.second,
                                textLine = Color(0xFFE2E5F5),
                            )
                        } else {
                            ThemeMiniPalette(
                                canvas = Color(0xFFF4F6FF),
                                card = Color(0xFFFFFFFF),
                                accent = expressivePalette.first,
                                secondary = expressivePalette.second,
                                textLine = Color(0xFF1C2030),
                            )
                        }
                        AppThemeStyle.HYPEROS -> if (isDark) {
                            ThemeMiniPalette(
                                canvas = Color(0xFF0A0B0D),
                                card = Color(0xFF1C1D22),
                                accent = Color(0xFF3482FF),
                                secondary = Color(0xFF7CB4FF),
                                textLine = Color(0xFFF2F2F2),
                            )
                        } else {
                            ThemeMiniPalette(
                                canvas = Color(0xFFF5F6F8),
                                card = Color(0xFFFFFFFF),
                                accent = Color(0xFF3482FF),
                                secondary = Color(0xFF8CBAFF),
                                textLine = Color(0xFF1A1A1A),
                            )
                        }
                        AppThemeStyle.STUDIO -> {
                            val gold = selectedStudioAccent == StudioAccent.CHAMPAGNE
                            if (isDark) {
                                ThemeMiniPalette(
                                    canvas = Color(0xFF0B0C10),
                                    card = Color(0xFF181B24),
                                    accent = if (gold) Color(0xFFF2C272) else Color(0xFF00CBEB),
                                    secondary = if (gold) Color(0xFF7A5A2B) else Color(0xFF2564F0),
                                    textLine = Color(0xFFF2F3F7),
                                )
                            } else {
                                ThemeMiniPalette(
                                    canvas = Color(0xFFF2F4F8),
                                    card = Color(0xFFFFFFFF),
                                    accent = if (gold) Color(0xFFC28725) else Color(0xFF009EC2),
                                    secondary = if (gold) Color(0xFFEBD2A6) else Color(0xFF7ADCF0),
                                    textLine = Color(0xFF14161D),
                                )
                            }
                        }
                        AppThemeStyle.MONOLITH -> if (isDark) {
                            ThemeMiniPalette(
                                canvas = Color(0xFF000000),
                                card = Color(0xFF16181A),
                                accent = Color(0xFFD71921),
                                secondary = Color(0xFF42454A),
                                textLine = Color(0xFFF2F0F4),
                                isSharp = true,
                            )
                        } else {
                            ThemeMiniPalette(
                                canvas = Color(0xFFECEEEF),
                                card = Color(0xFFFFFFFF),
                                accent = Color(0xFFD71921),
                                secondary = Color(0xFF16181A),
                                textLine = Color(0xFF06080A),
                                isSharp = true,
                            )
                        }
                    }

                    val cardBg by animateColorAsState(
                        targetValue = if (isExpressiveActive) {
                            if (isSelected) expressiveScheme.primaryContainer else expressiveScheme.surfaceContainer
                        } else {
                            if (isSelected) tokens.accentFill else tokens.card
                        },
                        animationSpec = if (isExpressiveActive) motion.fastEffectsSpec() else tween(180),
                        label = "themeTileBg_${option.name}",
                    )
                    val cardBorder by animateColorAsState(
                        targetValue = if (isSelected) tokens.accent else tokens.border,
                        animationSpec = if (isExpressiveActive) motion.fastEffectsSpec() else tween(180),
                        label = "themeTileBorder_${option.name}",
                    )

                    val isHyperOsActive = activeStyle == AppThemeStyle.HYPEROS
                    val isMonolithActive = activeStyle == AppThemeStyle.MONOLITH

                    Surface(
                        onClick = {
                            if (!isSelected) {
                                val origin = tileTapInRoot ?: tileCoords?.let {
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
                        shape = tileShape,
                        color = cardBg,
                        border = when {
                            isExpressiveActive -> null
                            isHyperOsActive -> if (isSelected) BorderStroke(1.5.dp, cardBorder) else null
                            isMonolithActive -> BorderStroke(if (isSelected) 1.75.dp else 1.dp, cardBorder)
                            else -> BorderStroke(if (isSelected) 1.5.dp else 0.75.dp, cardBorder)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clip(tileShape)
                            .onGloballyPositioned { tileCoords = it }
                            .pointerInput(option) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val c = tileCoords
                                    if (c != null && c.isAttached) {
                                        tileTapInRoot = c.localToRoot(down.position)
                                    }
                                }
                            },
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Miniature live-styled UI mockup
                            val previewShape = when {
                                mini.isSharp -> RoundedCornerShape(8.dp)
                                isHyperOsActive -> miuixShape(11.dp)
                                isExpressiveActive -> MaterialTheme.shapes.medium
                                else -> RoundedCornerShape(12.dp)
                            }
                            val innerControlShape = when {
                                isExpressiveActive && !mini.isSharp -> MaterialTheme.shapes.small
                                isHyperOsActive && !mini.isSharp -> miuixShape(8.dp)
                                else -> RoundedCornerShape(if (mini.isSharp) 5.dp else 8.dp)
                            }
                            val innerPillShape = when {
                                isExpressiveActive && !mini.isSharp -> MaterialTheme.shapes.small
                                isHyperOsActive && !mini.isSharp -> miuixShape(6.dp)
                                else -> RoundedCornerShape(if (mini.isSharp) 3.dp else 7.dp)
                            }
                            val headerBarShape = when {
                                isHyperOsActive -> miuixShape(3.dp)
                                isMonolithActive || mini.isSharp -> RoundedCornerShape(2.dp)
                                else -> CircleShape
                            }
                            val headerDotShape = when {
                                isHyperOsActive -> miuixShape(3.dp)
                                isMonolithActive || mini.isSharp -> RoundedCornerShape(2.dp)
                                else -> CircleShape
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .clip(previewShape)
                                    .background(mini.canvas)
                                    .then(
                                        when {
                                            isExpressiveActive || isHyperOsActive -> Modifier
                                            isMonolithActive -> Modifier.border(1.dp, tokens.border, previewShape)
                                            else -> Modifier.border(0.6.dp, tokens.border.copy(alpha = 0.7f), previewShape)
                                        },
                                    )
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                // Mini card header bar
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(34.dp)
                                            .height(6.dp)
                                            .clip(headerBarShape)
                                            .background(mini.textLine.copy(alpha = 0.85f)),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(headerDotShape)
                                            .background(mini.accent),
                                    )
                                }
                                // Mini device control card inside mockup
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(26.dp)
                                        .clip(innerControlShape)
                                        .background(mini.card)
                                        .padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(14.dp)
                                            .clip(innerPillShape)
                                            .background(mini.accent),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(14.dp)
                                            .clip(innerPillShape)
                                            .background(mini.secondary.copy(alpha = 0.45f)),
                                    )
                                }
                            }

                            // Clean single-line title + check indicator
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                val optionLabel = stringResource(option.labelRes)
                                Text(
                                    text = if (isMonolithActive) optionLabel.uppercase() else optionLabel,
                                    style = if (isExpressiveActive) {
                                        if (isSelected) {
                                            MaterialTheme.typography.titleSmallEmphasized
                                        } else {
                                            MaterialTheme.typography.titleSmall
                                        }
                                    } else {
                                        MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = if (isMonolithActive) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = if (isMonolithActive) 12.5.sp else MaterialTheme.typography.titleSmall.fontSize,
                                        )
                                    },
                                    color = if (isExpressiveActive) {
                                        if (isSelected) expressiveScheme.onPrimaryContainer else expressiveScheme.onSurface
                                    } else {
                                        tokens.fgPrimary
                                    },
                                    maxLines = if (narrowTitle) 2 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSelected) {
                                    val checkShape = when {
                                        isExpressiveActive -> CircleShape
                                        isHyperOsActive -> miuixShape(6.dp)
                                        isMonolithActive -> RoundedCornerShape(3.dp)
                                        else -> RoundedCornerShape(6.dp)
                                    }
                                    val checkBg = when {
                                        isExpressiveActive -> expressiveScheme.primary
                                        isMonolithActive -> Color(0xFFD71921)
                                        else -> tokens.accent
                                    }
                                    val checkFg = when {
                                        isExpressiveActive -> expressiveScheme.onPrimary
                                        isMonolithActive -> Color.White
                                        else -> tokens.accentOn
                                    }
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 6.dp)
                                            .size(20.dp)
                                            .clip(checkShape)
                                            .background(checkBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = stringResource(R.string.action_selected),
                                            tint = checkFg,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Studio Accent selector (only visible when Acoustic Studio is active)
        AnimatedVisibility(
            visible = selectedStyle == AppThemeStyle.STUDIO,
            enter = expandVertically(animationSpec = if (isExpressiveActive) motion.defaultSpatialSpec() else spring(0.85f, 450f)) +
                fadeIn(animationSpec = if (isExpressiveActive) motion.fastEffectsSpec() else tween(200)),
            exit = shrinkVertically(animationSpec = if (isExpressiveActive) motion.fastSpatialSpec() else spring(0.85f, 450f)) +
                fadeOut(animationSpec = if (isExpressiveActive) motion.fastEffectsSpec() else tween(180)),
        ) {
            val studioAccentChip: @Composable (StudioAccent, Modifier) -> Unit = { accentOption, chipModifier ->
                val isAccentSelected = accentOption == selectedStudioAccent
                var accentCoords by remember(accentOption) { mutableStateOf<LayoutCoordinates?>(null) }
                var accentTapInRoot by remember(accentOption) { mutableStateOf<Offset?>(null) }
                val swatchColor = if (accentOption == StudioAccent.CHAMPAGNE) {
                    if (isDark) Color(0xFFF2C272) else Color(0xFFC28725)
                } else {
                    if (isDark) Color(0xFF00CBEB) else Color(0xFF009EC2)
                }
                val accentChipShape = RoundedCornerShape(10.dp)
                Surface(
                    onClick = {
                        if (!isAccentSelected) {
                            val origin = accentTapInRoot ?: accentCoords?.let {
                                if (it.isAttached) it.boundsInRoot().center else null
                            }
                            if (transitionController != null) {
                                transitionController.switchStudioAccent(
                                    accent = accentOption,
                                    isDark = isDark,
                                    originInRoot = origin,
                                ) {
                                    onSelectStudioAccent(accentOption)
                                }
                            } else {
                                onSelectStudioAccent(accentOption)
                            }
                        }
                    },
                    shape = accentChipShape,
                    color = if (isAccentSelected) tokens.accentFill else tokens.card,
                    border = BorderStroke(
                        width = if (isAccentSelected) 1.5.dp else 0.75.dp,
                        color = if (isAccentSelected) swatchColor else tokens.border,
                    ),
                    modifier = chipModifier
                        .heightIn(min = 48.dp)
                        .clip(accentChipShape)
                        .onGloballyPositioned { accentCoords = it }
                        .pointerInput(accentOption) {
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
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(swatchColor),
                        )
                        Text(
                            text = stringResource(accentOption.labelRes),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = if (activeStyle == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                fontWeight = if (isAccentSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isAccentSelected) tokens.fgPrimary else tokens.fgSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (stackStudioAccent) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioAccent.entries.forEach { accentOption ->
                        studioAccentChip(accentOption, Modifier.fillMaxWidth())
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StudioAccent.entries.forEach { accentOption ->
                        studioAccentChip(accentOption, Modifier.weight(1f))
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ThemeSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .alpha(if (enabled) 1f else 0.48f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = if (isMonolith) title.uppercase() else title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                    fontWeight = if (isMonolith) FontWeight.Bold else MaterialTheme.typography.titleMedium.fontWeight,
                    fontSize = if (isMonolith) 13.5.sp else MaterialTheme.typography.titleMedium.fontSize,
                ),
                color = tokens.fgPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.fgSecondary,
            )
        }
        ExpressiveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}
