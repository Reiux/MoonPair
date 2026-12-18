package com.reiux.moonpair.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SpatialAudioOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.reiux.moonpair.R
import com.reiux.moonpair.prefs.AppLanguage
import com.reiux.moonpair.prefs.AppThemeMode
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.StudioAccent
import com.reiux.moonpair.ui.components.AppThemeBackdrop
import com.reiux.moonpair.ui.components.ExpressiveFilledShape
import com.reiux.moonpair.ui.components.LocalThemeTransitionController
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedSecondaryButton
import com.reiux.moonpair.ui.components.ThemedSegmentedOptions
import com.reiux.moonpair.ui.theme.ApplyDeskModeDialogGravity
import com.reiux.moonpair.ui.theme.DeskAwareWindowDialog
import com.reiux.moonpair.ui.theme.EdgeToEdgeDialogProperties
import com.reiux.moonpair.ui.theme.adaptiveEdgeToEdgeDialogModifier
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalReducedMotion
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import com.reiux.moonpair.ui.theme.adaptiveAlertDialogBodyMaxHeight
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.Surface as MiuixSurface
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingScreen(
    selectedThemeStyle: AppThemeStyle,
    selectedStudioAccent: StudioAccent,
    selectedThemeMode: AppThemeMode,
    selectedLanguage: AppLanguage,
    showInAppLanguageChip: Boolean,
    hasRuntimePermissions: Boolean,
    hasOverlayPermission: Boolean,
    isBatteryUnrestricted: Boolean,
    supportsQuickTileRequest: Boolean,
    controlTileAdded: Boolean,
    eqTileAdded: Boolean,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectStudioAccent: (StudioAccent) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenSystemLanguage: () -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onRequestAddControlTile: () -> Unit,
    onRequestAddEqTile: () -> Unit,
    onFinish: () -> Unit,
    allowSkip: Boolean = false,
) {
    val totalPages = 5
    val lastPageIndex = totalPages - 1
    val pagerState = rememberPagerState(pageCount = { totalPages })
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme
    val haptics = LocalHapticFeedback.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

    // Step back on pages 1..4; on page 0 leave back unhandled so Android SystemUI plays native Predictive Back
    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    val isWideLayout = posture.isTwoPaneContent
    val deskListMaxHeight = adaptiveAlertDialogBodyMaxHeight(hasIcon = false)
    val langListMaxHeight = if (posture.isTabletopPosture) {
        deskListMaxHeight
    } else {
        (posture.screenHeightDp * 0.50f).dp.coerceIn(120.dp, 340.dp)
    }

    if (isHyperOs) {
        DeskAwareWindowDialog(
            show = showLanguageDialog,
            title = stringResource(R.string.onboard_lang_dialog_title),
            onDismissRequest = { showLanguageDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = posture.adaptiveDialogMaxHeight()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = langListMaxHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val isSelected = lang == selectedLanguage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(miuixShape(12.dp))
                                .background(if (isSelected) tokens.accentFill else Color.Transparent)
                                .clickable {
                                    showLanguageDialog = false
                                    onSelectLanguage(lang)
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(lang.labelRes),
                                style = MiuixTheme.textStyles.body2.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (isSelected) tokens.accent else tokens.fgPrimary,
                            )
                            if (isSelected) {
                                MiuixIcon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(R.string.action_selected),
                                    tint = tokens.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                MiuixTextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showLanguageDialog = false },
                    colors = MiuixButtonDefaults.textButtonColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else if (showLanguageDialog && isExpressive) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            icon = null,
            title = {
                Text(
                    text = stringResource(R.string.onboard_lang_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = langListMaxHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val isSelected = lang == selectedLanguage
                        Surface(
                            onClick = {
                                showLanguageDialog = false
                                onSelectLanguage(lang)
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(lang.labelRes),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = stringResource(R.string.action_selected),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showLanguageDialog = false },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    } else if (showLanguageDialog) {
        Dialog(
            onDismissRequest = { showLanguageDialog = false },
            properties = EdgeToEdgeDialogProperties,
        ) {
            ApplyDeskModeDialogGravity()
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = tokens.cardElevated,
                tonalElevation = 0.dp,
                border = BorderStroke(
                    width = if (isMonolith) 1.dp else 0.75.dp,
                    color = tokens.border,
                ),
                modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.onboard_lang_dialog_title).uppercase()
                        } else {
                            stringResource(R.string.onboard_lang_dialog_title)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (isMonolith) 0.6.sp else 0.sp,
                        ),
                        color = tokens.fgPrimary,
                    )
                    ThemedDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = langListMaxHeight)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val isSelected = lang == selectedLanguage
                            val langItemShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                            Surface(
                                onClick = {
                                    showLanguageDialog = false
                                    onSelectLanguage(lang)
                                },
                                shape = langItemShape,
                                color = when {
                                    isMonolith -> if (isSelected) tokens.card else Color.Transparent
                                    isSelected -> tokens.accentFill
                                    else -> tokens.glass
                                },
                                border = BorderStroke(
                                    width = if (isMonolith) {
                                        if (isSelected) 1.5.dp else 1.dp
                                    } else {
                                        0.75.dp
                                    },
                                    color = if (isSelected) tokens.accent else tokens.border,
                                ),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(langItemShape),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (isMonolith) {
                                            stringResource(lang.labelRes).uppercase()
                                        } else {
                                            stringResource(lang.labelRes)
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                            letterSpacing = if (isMonolith) 0.5.sp else 0.sp,
                                        ),
                                        color = tokens.fgPrimary,
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = stringResource(R.string.action_selected),
                                            tint = tokens.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    ThemedSecondaryButton(
                        text = stringResource(R.string.action_close),
                        onClick = { showLanguageDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    val onOpenLanguageAction: () -> Unit = {
        if (showInAppLanguageChip) {
            showLanguageDialog = true
        } else {
            onOpenSystemLanguage()
        }
    }
    val onBackStepAction: () -> Unit = {
        if (pagerState.currentPage > 0) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        }
    }
    val onForwardStepAction: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (pagerState.currentPage < lastPageIndex) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        } else {
            onFinish()
        }
    }

    if (style != AppThemeStyle.EXPRESSIVE) {
        val shellProps = OnboardingShellProps(
            pagerState = pagerState,
            totalPages = totalPages,
            isWideLayout = isWideLayout,
            allowSkip = allowSkip,
            selectedThemeStyle = selectedThemeStyle,
            selectedStudioAccent = selectedStudioAccent,
            selectedThemeMode = selectedThemeMode,
            selectedLanguage = selectedLanguage,
            hasRuntimePermissions = hasRuntimePermissions,
            hasOverlayPermission = hasOverlayPermission,
            isBatteryUnrestricted = isBatteryUnrestricted,
            supportsQuickTileRequest = supportsQuickTileRequest,
            controlTileAdded = controlTileAdded,
            eqTileAdded = eqTileAdded,
            onOpenLanguage = onOpenLanguageAction,
            onSelectThemeStyle = onSelectThemeStyle,
            onSelectStudioAccent = onSelectStudioAccent,
            onSelectThemeMode = onSelectThemeMode,
            onRequestRuntimePermissions = onRequestRuntimePermissions,
            onRequestOverlayPermission = onRequestOverlayPermission,
            onRequestBatteryOptimization = onRequestBatteryOptimization,
            onRefreshPermissions = onRefreshPermissions,
            onRequestAddControlTile = onRequestAddControlTile,
            onRequestAddEqTile = onRequestAddEqTile,
            onBackStep = onBackStepAction,
            onForwardStep = onForwardStepAction,
            onFinish = onFinish,
        )
        when (style) {
            AppThemeStyle.HYPEROS -> HyperOsProvisionOnboarding(shellProps)
            AppThemeStyle.MONOLITH -> MonolithOnboarding(shellProps)
            AppThemeStyle.STUDIO -> StudioOnboarding(shellProps)
            AppThemeStyle.EXPRESSIVE -> Unit
        }
        return
    }

    AppThemeBackdrop(
        modifier = Modifier.fillMaxSize(),
        showAura = true,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = if (isWideLayout) 28.dp else 20.dp, vertical = if (isWideLayout || posture.isCompactHeight) 8.dp else 12.dp),
            ) {
                // Top bar: Language chip on Welcome page (top-left) & Skip on top-right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (pagerState.currentPage == 0) {
                        Surface(
                            onClick = {
                                if (showInAppLanguageChip) {
                                    showLanguageDialog = true
                                } else {
                                    onOpenSystemLanguage()
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 9.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = stringResource(R.string.settings_language),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = resolveActiveLanguageDisplayName(selectedLanguage),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    if (allowSkip && pagerState.currentPage < lastPageIndex) {
                        TextButton(
                            onClick = onFinish,
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(
                                text = stringResource(R.string.action_skip),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { page ->
                    when (page) {
                        0 -> WelcomeHeroPage(isWideLayout = isWideLayout)
                        1 -> FeaturesOverviewPage(isWideLayout = isWideLayout)
                        2 -> StylePickerPage(
                            isWideLayout = isWideLayout,
                            selectedStyle = selectedThemeStyle,
                            selectedStudioAccent = selectedStudioAccent,
                            selectedThemeMode = selectedThemeMode,
                            onSelectThemeStyle = onSelectThemeStyle,
                            onSelectStudioAccent = onSelectStudioAccent,
                            onSelectThemeMode = onSelectThemeMode,
                        )
                        3 -> PermissionsSetupPage(
                            isWideLayout = isWideLayout,
                            hasRuntimePermissions = hasRuntimePermissions,
                            hasOverlayPermission = hasOverlayPermission,
                            isBatteryUnrestricted = isBatteryUnrestricted,
                            onRequestRuntimePermissions = onRequestRuntimePermissions,
                            onRequestOverlayPermission = onRequestOverlayPermission,
                            onRequestBatteryOptimization = onRequestBatteryOptimization,
                            onRefreshPermissions = onRefreshPermissions,
                        )
                        else -> ReadyToListenPage(
                            isWideLayout = isWideLayout,
                            supportsQuickTileRequest = supportsQuickTileRequest,
                            controlTileAdded = controlTileAdded,
                            eqTileAdded = eqTileAdded,
                            onRequestAddControlTile = onRequestAddControlTile,
                            onRequestAddEqTile = onRequestAddEqTile,
                        )
                    }
                }

                // Bottom indicator + navigation buttons (inline row in landscape/tablet)
                val dotsRow: @Composable () -> Unit = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(totalPages) { idx ->
                            val active = idx == pagerState.currentPage
                            val w by animateDpAsState(
                                targetValue = if (active) 28.dp else 8.dp,
                                animationSpec = motion.fastSpatialSpec(),
                                label = "onbDotW_$idx",
                            )
                            val color by animateColorAsState(
                                targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                animationSpec = motion.fastEffectsSpec(),
                                label = "onbDotC_$idx",
                            )
                            Box(
                                modifier = Modifier
                                    .width(w)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(color),
                            )
                        }
                    }
                }

                val onBackStep = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    Unit
                }
                val onForwardStep = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (pagerState.currentPage < lastPageIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinish()
                    }
                    Unit
                }
                val primaryLabel = stringResource(
                    if (pagerState.currentPage < lastPageIndex) R.string.action_continue else R.string.action_get_started,
                )

                if (isWideLayout) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        dotsRow()
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (pagerState.currentPage > 0) {
                                FilledTonalButton(
                                    onClick = onBackStep,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(stringResource(R.string.action_back))
                                }
                            }
                            Button(
                                onClick = onForwardStep,
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text(
                                    text = primaryLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                if (pagerState.currentPage < lastPageIndex) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (posture.isCompactHeight) 4.dp else 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (posture.isCompactHeight) 10.dp else 18.dp),
                    ) {
                        dotsRow()

                        val buttonHeight = if (posture.isCompactHeight) 46.dp else 54.dp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (pagerState.currentPage > 0) {
                                FilledTonalButton(
                                    onClick = onBackStep,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(buttonHeight),
                                ) {
                                    Text(stringResource(R.string.action_back))
                                }
                            }

                            Button(
                                onClick = onForwardStep,
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier
                                    .weight(if (pagerState.currentPage > 0) 1.4f else 1f)
                                    .height(buttonHeight),
                            ) {
                                Text(
                                    text = primaryLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                if (pagerState.currentPage < lastPageIndex) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WelcomeHeroPage(isWideLayout: Boolean) {
    val posture = LocalWindowPosture.current
    val isCompactHeight = posture.isCompactHeight

    val emblem: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.size(
                when {
                    isCompactHeight -> 110.dp
                    isWideLayout -> 136.dp
                    else -> 168.dp
                },
            ),
            shape = MaterialShapes.Cookie9Sided.toShape(),
            shadowElevation = 8.dp,
            tonalElevation = 4.dp,
        ) {
            OnboardingLogoBox()
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(32.dp),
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
                Text(
                    text = stringResource(R.string.onboard_welcome_title),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.onboard_welcome_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                text = stringResource(R.string.onboard_welcome_title_multiline),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(if (isCompactHeight) 8.dp else 12.dp))
            Text(
                text = stringResource(R.string.onboard_welcome_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
internal fun OnboardingLogoBox() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = stringResource(R.string.cd_app_logo),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FeaturesOverviewPage(isWideLayout: Boolean) {
    val cards: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FeatureHighlightRow(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
                badgeShape = MaterialShapes.Cookie4Sided.toShape(),
                badgeColor = MaterialTheme.colorScheme.primaryContainer,
                badgeContent = MaterialTheme.colorScheme.onPrimaryContainer,
                icon = Icons.Rounded.SpatialAudioOff,
                title = stringResource(R.string.onboard_feat_popup_title),
                subtitle = stringResource(R.string.onboard_feat_popup_desc),
            )
            FeatureHighlightRow(
                shape = RoundedCornerShape(8.dp),
                badgeShape = MaterialShapes.Cookie9Sided.toShape(),
                badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                badgeContent = MaterialTheme.colorScheme.onSecondaryContainer,
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(R.string.onboard_feat_tiles_title),
                subtitle = stringResource(R.string.onboard_feat_tiles_desc),
            )
            FeatureHighlightRow(
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
                badgeShape = MaterialShapes.SoftBurst.toShape(),
                badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                badgeContent = MaterialTheme.colorScheme.onTertiaryContainer,
                icon = Icons.Rounded.Equalizer,
                title = stringResource(R.string.onboard_feat_studio_title),
                subtitle = stringResource(R.string.onboard_feat_studio_desc),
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
                modifier = Modifier.weight(0.36f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboard_features_title),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.onboard_features_sub),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.64f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                cards()
            }
        }
    } else {
        val isCompactHeight = LocalWindowPosture.current.isCompactHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.onboard_features_title),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.onboard_features_sub),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(if (isCompactHeight) 14.dp else 22.dp))
            cards()
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    shape: Shape,
    badgeShape: Shape,
    badgeColor: Color,
    badgeContent: Color,
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(badgeShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = badgeContent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StylePickerPage(
    isWideLayout: Boolean,
    selectedStyle: AppThemeStyle,
    selectedStudioAccent: StudioAccent,
    selectedThemeMode: AppThemeMode,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectStudioAccent: (StudioAccent) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val motion = MaterialTheme.motionScheme
    val context = LocalContext.current
    val isDark = tokens.isDark
    val transitionController = LocalThemeTransitionController.current

    val expressivePalette = remember(context, isDark) {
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

    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    val midShape = RoundedCornerShape(8.dp)
    val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)

    val styleRows: @Composable () -> Unit = {
        val entries = AppThemeStyle.entries
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            entries.forEachIndexed { idx, option ->
                val isSelected = option == selectedStyle
                var rowCoords by remember(option) { mutableStateOf<LayoutCoordinates?>(null) }
                var rowTapInRoot by remember(option) { mutableStateOf<Offset?>(null) }
                val swatches: List<Color> = when (option) {
                    AppThemeStyle.EXPRESSIVE -> listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary,
                        MaterialTheme.colorScheme.primaryContainer,
                    )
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
                    AppThemeStyle.MONOLITH -> listOf(
                        Color(0xFF000000),
                        Color(0xFFF2F0F4),
                        Color(0xFFD71921),
                    )
                }
                val itemBg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    animationSpec = motion.fastEffectsSpec(),
                    label = "onbThemeBg_${option.name}",
                )
                val itemContentColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    animationSpec = motion.fastEffectsSpec(),
                    label = "onbThemeFg_${option.name}",
                )
                val rowShape = when {
                    entries.size == 1 -> RoundedCornerShape(24.dp)
                    idx == 0 -> topShape
                    idx == entries.lastIndex -> botShape
                    else -> midShape
                }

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
                    shape = rowShape,
                    color = itemBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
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
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = 0.5.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape,
                                            ),
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(option.labelRes),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                ),
                                color = itemContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(option.subtitleRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                )
                                .border(
                                    width = if (isSelected) 0.dp else 1.2.dp,
                                    color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(R.string.action_selected),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val styleCard: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            styleRows()

            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.theme_mode_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(selectedThemeMode.labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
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

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier.weight(0.36f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboard_style_title),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.onboard_style_sub),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.64f)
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
            Text(
                text = stringResource(R.string.onboard_style_title),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.onboard_style_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            styleCard()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PermissionsSetupPage(
    isWideLayout: Boolean,
    hasRuntimePermissions: Boolean,
    hasOverlayPermission: Boolean,
    isBatteryUnrestricted: Boolean,
    onRequestRuntimePermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onRefreshPermissions: () -> Unit,
) {
    val permCards: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PermissionStepCard(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
                icon = Icons.Rounded.Bluetooth,
                title = stringResource(R.string.onboard_perm_bt_title),
                subtitle = stringResource(R.string.onboard_perm_bt_desc),
                granted = hasRuntimePermissions,
                actionLabel = stringResource(R.string.action_allow),
                onAction = onRequestRuntimePermissions,
            )
            PermissionStepCard(
                shape = RoundedCornerShape(8.dp),
                icon = Icons.Rounded.Layers,
                title = stringResource(R.string.onboard_perm_overlay_title),
                subtitle = stringResource(R.string.onboard_perm_overlay_desc),
                granted = hasOverlayPermission,
                actionLabel = stringResource(R.string.action_enable),
                onAction = onRequestOverlayPermission,
            )
            PermissionStepCard(
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
                icon = Icons.Rounded.Bolt,
                title = stringResource(R.string.onboard_perm_battery_title),
                subtitle = stringResource(R.string.onboard_perm_battery_desc),
                granted = isBatteryUnrestricted,
                actionLabel = stringResource(R.string.action_allow),
                onAction = onRequestBatteryOptimization,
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
                modifier = Modifier.weight(0.38f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboard_setup_title),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.onboard_setup_sub),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!hasOverlayPermission || !isBatteryUnrestricted) {
                    TextButton(
                        onClick = onRefreshPermissions,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(
                            text = stringResource(R.string.onboard_check_again),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                permCards()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.onboard_setup_title),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.onboard_setup_sub),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(22.dp))
            permCards()
            if (!hasOverlayPermission || !isBatteryUnrestricted) {
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = onRefreshPermissions,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        text = stringResource(R.string.onboard_check_again),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PermissionStepCard(
    shape: Shape,
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val badgeScale by animateFloatAsState(
        targetValue = if (granted) 1.08f else 1.0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "permScale_$title",
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .scale(badgeScale)
                    .clip(MaterialShapes.Cookie4Sided.toShape())
                    .background(
                        if (granted) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.Check else icon,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Text(
                    text = stringResource(R.string.action_done),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                FilledTonalButton(
                    onClick = onAction,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReadyToListenPage(
    isWideLayout: Boolean,
    supportsQuickTileRequest: Boolean,
    controlTileAdded: Boolean,
    eqTileAdded: Boolean,
    onRequestAddControlTile: () -> Unit,
    onRequestAddEqTile: () -> Unit,
) {
    val posture = LocalWindowPosture.current
    val isCompactHeight = posture.isCompactHeight

    val quickTilesBlock: @Composable () -> Unit = {
        if (supportsQuickTileRequest) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (isCompactHeight) 12.dp else 18.dp),
                horizontalAlignment = if (isWideLayout) Alignment.Start else Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboard_add_tiles_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                QuickTileChipsGroup(
                    controlTileAdded = controlTileAdded,
                    eqTileAdded = eqTileAdded,
                    onRequestAddControlTile = onRequestAddControlTile,
                    onRequestAddEqTile = onRequestAddEqTile,
                )
            }
        }
    }

    val badge: @Composable () -> Unit = {
        val badgeSize = when {
            isCompactHeight -> 102.dp
            isWideLayout -> 124.dp
            else -> 144.dp
        }
        val reducedMotion = LocalReducedMotion.current
        val spin = if (reducedMotion) {
            0f
        } else {
            val infiniteTransition = rememberInfiniteTransition(label = "readySpin")
            val animatedSpin by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 14000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "readySpinAngle",
            )
            animatedSpin
        }
        Box(
            modifier = Modifier.size(badgeSize),
            contentAlignment = Alignment.Center,
        ) {
            ExpressiveFilledShape(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
                rotationDegrees = spin,
                modifier = Modifier.fillMaxSize(),
            )
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.status_ready),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(if (isCompactHeight) 42.dp else if (isWideLayout) 54.dp else 64.dp),
            )
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(32.dp),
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
                    text = stringResource(R.string.onboard_ready_title),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.onboard_ready_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                quickTilesBlock()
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
                text = stringResource(R.string.onboard_ready_title),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(if (isCompactHeight) 8.dp else 10.dp))
            Text(
                text = stringResource(R.string.onboard_ready_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
            quickTilesBlock()
        }
    }
}

@Composable
internal fun QuickTileChipsGroup(
    controlTileAdded: Boolean,
    eqTileAdded: Boolean,
    onRequestAddControlTile: () -> Unit,
    onRequestAddEqTile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val posture = LocalWindowPosture.current
    if (posture.isCompactWidth) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickTileChip(
                label = stringResource(R.string.onboard_add_control_tile),
                added = controlTileAdded,
                onClick = onRequestAddControlTile,
                modifier = Modifier.fillMaxWidth(),
            )
            QuickTileChip(
                label = stringResource(R.string.onboard_add_eq_tile),
                added = eqTileAdded,
                onClick = onRequestAddEqTile,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickTileChip(
                label = stringResource(R.string.onboard_add_control_tile),
                added = controlTileAdded,
                onClick = onRequestAddControlTile,
                modifier = Modifier.weight(1f),
            )
            QuickTileChip(
                label = stringResource(R.string.onboard_add_eq_tile),
                added = eqTileAdded,
                onClick = onRequestAddEqTile,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun QuickTileChip(
    label: String,
    added: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val bg = if (added) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val fg = if (added) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            Surface(
                onClick = onClick,
                enabled = !added,
                shape = CircleShape,
                color = bg,
                border = null,
                modifier = modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = if (added) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (added) stringResource(R.string.onboard_tile_added) else label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        AppThemeStyle.HYPEROS -> {
            val bg = if (added) tokens.accentFill else tokens.cardElevated
            val fg = if (added) tokens.accent else tokens.fgPrimary
            val border = if (added) BorderStroke(1.dp, tokens.accent) else null
            MiuixSurface(
                onClick = onClick,
                enabled = !added,
                shape = miuixShape(12.dp),
                color = bg,
                border = border,
                modifier = modifier,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                ) {
                    MiuixIcon(
                        imageVector = if (added) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (added) stringResource(R.string.onboard_tile_added) else label,
                        style = MiuixTheme.textStyles.footnote1.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        AppThemeStyle.STUDIO -> {
            val bg = if (added) tokens.accentFill else tokens.glass
            val fg = if (added) tokens.accent else tokens.fgPrimary
            val border = BorderStroke(0.75.dp, if (added) tokens.accent else tokens.border)
            val studioTileShape = RoundedCornerShape(10.dp)
            Surface(
                onClick = onClick,
                enabled = !added,
                shape = studioTileShape,
                color = bg,
                border = border,
                tonalElevation = 0.dp,
                modifier = modifier
                    .heightIn(min = 48.dp)
                    .clip(studioTileShape),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = if (added) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (added) stringResource(R.string.onboard_tile_added) else label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            val bg = if (added) tokens.card else tokens.cardElevated
            val fg = tokens.fgPrimary
            val monolithTileShape = RoundedCornerShape(8.dp)
            val border = BorderStroke(
                width = if (added) 1.5.dp else 1.dp,
                color = if (added) tokens.accent else tokens.border,
            )
            Surface(
                onClick = onClick,
                enabled = !added,
                shape = monolithTileShape,
                color = bg,
                border = border,
                tonalElevation = 0.dp,
                modifier = modifier
                    .heightIn(min = 48.dp)
                    .clip(monolithTileShape),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                ) {
                    if (added) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(tokens.accent, RoundedCornerShape(1.5.dp)),
                        )
                    }
                    Icon(
                        imageVector = if (added) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                        tint = if (added) tokens.accent else fg,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = (if (added) stringResource(R.string.onboard_tile_added) else label).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                        ),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
