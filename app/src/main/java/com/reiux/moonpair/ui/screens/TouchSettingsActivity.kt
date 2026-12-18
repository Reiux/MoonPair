package com.reiux.moonpair.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SpatialAudioOff
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.LegacyTouchEar
import com.reiux.moonpair.bluetooth.LegacyTouchGesture
import com.reiux.moonpair.bluetooth.LegacyTouchSlot
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.bluetooth.TouchAction
import com.reiux.moonpair.bluetooth.TouchGestureSlot
import com.reiux.moonpair.bluetooth.TouchProtocol
import com.reiux.moonpair.network.DeviceArtworkCache
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.LocaleHelper
import com.reiux.moonpair.ui.components.AppThemeBackdrop
import com.reiux.moonpair.ui.components.ExpressiveSwitch
import com.reiux.moonpair.ui.components.ThemeTransitionHost
import com.reiux.moonpair.ui.components.ThemedCard
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedPrimaryButton
import com.reiux.moonpair.ui.components.ThemedSecondaryButton
import com.reiux.moonpair.ui.components.ThemedSubScreenTopBar
import com.reiux.moonpair.ui.components.earbudColorFilterFor
import com.reiux.moonpair.ui.components.hyperOsScrollPhysics
import com.reiux.moonpair.ui.theme.ApplyDeskModeDialogGravity
import com.reiux.moonpair.ui.theme.DeskAwareWindowDialog
import com.reiux.moonpair.ui.theme.EdgeToEdgeDialogProperties
import com.reiux.moonpair.ui.theme.adaptiveEdgeToEdgeDialogModifier
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.MoonPairTheme
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import com.reiux.moonpair.ui.theme.adaptiveAlertDialogBodyMaxHeight
import com.reiux.moonpair.ui.theme.rememberDeskTopStageSpec
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.extra.WindowDropdown
import top.yukonga.miuix.kmp.theme.miuixShape

class TouchSettingsActivity : ComponentActivity() {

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

        val initialLeft = intent.getBooleanExtra(EXTRA_INITIAL_LEFT, true)

        setContent {
            ThemeTransitionHost {
                MoonPairTheme {
                    TouchSettingsScreen(
                        initialIsLeft = initialLeft,
                        onBack = { finish() },
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_INITIAL_LEFT = "extra_initial_left"

        fun createIntent(context: Context, initialLeft: Boolean): Intent =
            Intent(context, TouchSettingsActivity::class.java).apply {
                putExtra(EXTRA_INITIAL_LEFT, initialLeft)
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TouchSettingsScreen(
    initialIsLeft: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val motion = MaterialTheme.motionScheme
    val state by MoondropStateStore.state.collectAsState()
    val artVersion by DeviceArtworkCache.version.collectAsState()

    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val isLegacyProtocol = state.touchProtocol == TouchProtocol.LEGACY_EARBUD_V1

    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    val midShape = RoundedCornerShape(8.dp)
    val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    val singleShape = RoundedCornerShape(24.dp)

    var selectedLeft by rememberSaveable { mutableStateOf(initialIsLeft) }
    var hasEdited by rememberSaveable(state.macAddress) { mutableStateOf(false) }
    var draftModernConfig by remember(state.macAddress) { mutableStateOf(state.touchConfig) }
    var draftLegacyConfig by remember(state.macAddress) { mutableStateOf(state.legacyTouchConfig) }
    var editingModernSlot by remember { mutableStateOf<TouchGestureSlot?>(null) }
    var editingLegacySlot by remember { mutableStateOf<LegacyTouchSlot?>(null) }
    var lastLegacySlot by remember { mutableStateOf<LegacyTouchSlot?>(null) }
    var lastModernSlot by remember { mutableStateOf<TouchGestureSlot?>(null) }

    LaunchedEffect(state.macAddress, state.touchConfig, state.legacyTouchConfig) {
        if (!hasEdited) {
            draftModernConfig = state.touchConfig
            draftLegacyConfig = state.legacyTouchConfig
        }
    }

    LaunchedEffect(state.deviceName, state.macAddress) {
        if (state.deviceName.isNotBlank()) {
            DeviceArtworkCache.ensureSideEarbudArtworksLoaded(context, state.deviceName)
        }
        MoondropProtocolClient.refreshTouchConfig()
    }

    val appSettings by AppPreferences.settings.collectAsState()
    val useSt2Black = appSettings.spaceTravel2Black && DeviceArtworkCache.isStandardSpaceTravel2(state.deviceName)
    val useSt1White = appSettings.spaceTravel1White && DeviceArtworkCache.isStandardSpaceTravel1(state.deviceName)
    val useMocaGrey = appSettings.mocaGrey && DeviceArtworkCache.isStandardMoca(state.deviceName)
    val pillMode = if (DeviceArtworkCache.isStandardPill(state.deviceName)) appSettings.pillColorway else 0
    val useNekoBlack = appSettings.nekocakeBlack && DeviceArtworkCache.isStandardNekocake(state.deviceName)
    val leftBmp = remember(state.deviceName, artVersion, useSt2Black, useSt1White, useMocaGrey, pillMode, useNekoBlack) {
        val raw = DeviceArtworkCache.getCachedLeftEarbudBitmap(context, state.deviceName)
        when {
            raw != null && useSt2Black -> DeviceArtworkCache.getSpaceTravel2BlackBitmap(raw, isSingleEarbud = true)
            raw != null && useSt1White -> DeviceArtworkCache.getSpaceTravel1WhiteBitmap(raw)
            raw != null && useMocaGrey -> DeviceArtworkCache.getMocaGreyBitmap(raw)
            raw != null && pillMode != 0 -> DeviceArtworkCache.getPillColorwayBitmap(raw, pillMode)
            raw != null && useNekoBlack -> DeviceArtworkCache.getNekocakeBlackBitmap(raw)
            else -> raw
        }
    }
    val rightBmp = remember(state.deviceName, artVersion, useSt2Black, useSt1White, useMocaGrey, pillMode, useNekoBlack) {
        val raw = DeviceArtworkCache.getCachedRightEarbudBitmap(context, state.deviceName)
        when {
            raw != null && useSt2Black -> DeviceArtworkCache.getSpaceTravel2BlackBitmap(raw, isSingleEarbud = true)
            raw != null && useSt1White -> DeviceArtworkCache.getSpaceTravel1WhiteBitmap(raw)
            raw != null && useMocaGrey -> DeviceArtworkCache.getMocaGreyBitmap(raw)
            raw != null && pillMode != 0 -> DeviceArtworkCache.getPillColorwayBitmap(raw, pillMode)
            raw != null && useNekoBlack -> DeviceArtworkCache.getNekocakeBlackBitmap(raw)
            else -> raw
        }
    }
    val colorFilter = remember(state.deviceName, state.earbudColorCode, appSettings.dotsColorway) {
        earbudColorFilterFor(state.deviceName, state.earbudColorCode, appSettings.dotsColorway)
    }

    var showResetConfirm by remember { mutableStateOf(false) }

    fun performReset() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        hasEdited = false
        if (isLegacyProtocol) {
            val curSize = draftLegacyConfig.entries.size
            val defEntries = state.legacyTouchDefaultConfig.entries
            val matched = if (curSize > 0 && defEntries.size >= curSize) defEntries.take(curSize) else defEntries
            draftLegacyConfig = draftLegacyConfig.copy(enabled = true, entries = matched)
            MoondropProtocolClient.resetLegacyTouchConfig()
        } else {
            draftModernConfig = state.touchDefaultConfig
            MoondropProtocolClient.resetTouchConfig()
        }
    }

    fun performApply() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        hasEdited = false
        if (isLegacyProtocol) {
            MoondropProtocolClient.setLegacyTouchConfig(draftLegacyConfig)
        } else {
            MoondropProtocolClient.setTouchConfig(draftModernConfig)
        }
        onBack()
    }

    AppThemeBackdrop(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ThemedSubScreenTopBar(
                    title = stringResource(R.string.touch_settings_title),
                    onBack = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    trailingContent = {
                        when (style) {
                            AppThemeStyle.EXPRESSIVE -> {
                                IconButton(
                                    onClick = { showResetConfirm = true },
                                    shapes = IconButtonDefaults.shapes(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = stringResource(R.string.touch_reset_default),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            AppThemeStyle.HYPEROS -> {
                                MiuixIconButton(onClick = { showResetConfirm = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = stringResource(R.string.touch_reset_default),
                                        tint = tokens.accent,
                                    )
                                }
                            }
                            AppThemeStyle.MONOLITH -> {
                                val resetShape = RoundedCornerShape(10.dp)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(resetShape)
                                        .clickable { showResetConfirm = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(resetShape)
                                            .border(1.dp, tokens.border, resetShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = stringResource(R.string.touch_reset_default),
                                            tint = tokens.fgPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            AppThemeStyle.STUDIO -> {
                                val resetShape = RoundedCornerShape(10.dp)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(resetShape)
                                        .clickable { showResetConfirm = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(resetShape)
                                            .background(tokens.glass)
                                            .border(0.5.dp, tokens.border, resetShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = stringResource(R.string.touch_reset_default),
                                            tint = tokens.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
            },
            bottomBar = {
                Surface(
                    color = if (isExpressive) MaterialTheme.colorScheme.surfaceContainer else tokens.canvas.copy(alpha = 0.96f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (isMonolith || isStudio) {
                            ThemedDivider()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = if (posture.isTwoPaneContent) 1040.dp else 760.dp)
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                                .padding(horizontal = if (posture.isCompactWidth) 12.dp else 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (isExpressive) {
                                Button(
                                    onClick = ::performApply,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.action_apply),
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            } else {
                                ThemedPrimaryButton(
                                    text = stringResource(R.string.action_apply),
                                    onClick = ::performApply,
                                    icon = Icons.Rounded.Check,
                                    height = 48.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            val horizontalPad = if (isHyperOs) 12.dp else 16.dp
            val artworkHeight = when {
                posture.isTabletopPosture -> if (posture.screenHeightDp >= 640) 116.dp else 84.dp
                posture.isCompactHeight -> 72.dp
                else -> 104.dp
            }

            val earbudSwitcherStage: @Composable () -> Unit = {
                // Borderless floating Left & Right earbuds stage — proportional sizing
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 288.dp)
                        .padding(top = 6.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FloatingEarbudSwitcherItem(
                        badge = "L",
                        isLeftSide = true,
                        bitmap = leftBmp,
                        colorFilter = colorFilter,
                        selected = selectedLeft,
                        style = style,
                        artworkHeight = artworkHeight,
                        onClick = {
                            if (!selectedLeft) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedLeft = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    FloatingEarbudSwitcherItem(
                        badge = "R",
                        isLeftSide = false,
                        bitmap = rightBmp,
                        colorFilter = colorFilter,
                        selected = !selectedLeft,
                        style = style,
                        artworkHeight = artworkHeight,
                        onClick = {
                            if (selectedLeft) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedLeft = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val gestureListContent: @Composable () -> Unit = {
                // Directional spring-animated gesture/action list when switching Left <-> Right
                AnimatedContent(
                    targetState = selectedLeft,
                    transitionSpec = {
                        val dir = if (targetState) -1 else 1
                        val enterSpec = when (style) {
                            AppThemeStyle.EXPRESSIVE -> motion.defaultSpatialSpec<IntOffset>()
                            AppThemeStyle.HYPEROS -> spring<IntOffset>(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = 340f,
                            )
                            AppThemeStyle.MONOLITH -> spring<IntOffset>(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = 500f,
                            )
                            AppThemeStyle.STUDIO -> motion.defaultSpatialSpec<IntOffset>()
                        }
                        val enterScaleSpec = when (style) {
                            AppThemeStyle.EXPRESSIVE -> motion.defaultSpatialSpec<Float>()
                            AppThemeStyle.HYPEROS -> spring<Float>(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = 340f,
                            )
                            AppThemeStyle.MONOLITH -> spring<Float>(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = 500f,
                            )
                            AppThemeStyle.STUDIO -> motion.defaultSpatialSpec<Float>()
                        }
                        (slideInHorizontally(animationSpec = enterSpec) { w -> dir * (w / 2) } +
                            scaleIn(
                                initialScale = if (style == AppThemeStyle.EXPRESSIVE) 0.90f else 0.95f,
                                animationSpec = enterScaleSpec,
                            ) +
                            fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                            (slideOutHorizontally(animationSpec = motion.fastSpatialSpec()) { w -> -dir * (w / 2) } +
                                scaleOut(targetScale = 0.95f, animationSpec = motion.fastSpatialSpec()) +
                                fadeOut(animationSpec = motion.fastEffectsSpec()))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = "touchFullScreenSideSlide",
                ) { isLeft ->
                    val rowsContent: @Composable () -> Unit = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(if (isExpressive) 4.dp else 0.dp),
                        ) {
                            if (isLegacyProtocol) {
                                // Legacy GAIA F_EARBUD (0x01) — Space Travel 2, ST2 Ultra, Robin, Moca, Pill, etc.
                                val defaultBySlot = state.legacyTouchDefaultConfig.entries.associateBy { it.slot }
                                val supportsAnc = state.supportedAncModes.isNotEmpty()
                                val filteredEntries = draftLegacyConfig.entries.filter { entry ->
                                    val sideMatch = when (entry.ear) {
                                        LegacyTouchEar.LEFT -> isLeft
                                        LegacyTouchEar.RIGHT -> !isLeft
                                        LegacyTouchEar.BOTH -> true
                                    }
                                    if (!sideMatch) return@filter false
                                    if (!supportsAnc &&
                                        (entry.slot == LegacyTouchSlot.ENABLE_ANC || entry.slot == LegacyTouchSlot.DISABLE_ANC)
                                    ) {
                                        return@filter false
                                    }
                                    if (entry.slot == LegacyTouchSlot.VOLUME_UP || entry.slot == LegacyTouchSlot.VOLUME_DOWN) {
                                        val defGesture = defaultBySlot[entry.slot]?.gesture ?: LegacyTouchGesture.UNDEFINED
                                        defGesture != LegacyTouchGesture.UNDEFINED
                                    } else {
                                        true
                                    }
                                }
                                val nonCall = filteredEntries.filter {
                                    it.slot != LegacyTouchSlot.DECLINE_CALL && it.slot != LegacyTouchSlot.ANSWER_END_CALL
                                }
                                val callTail = filteredEntries.filter {
                                    it.slot == LegacyTouchSlot.DECLINE_CALL || it.slot == LegacyTouchSlot.ANSWER_END_CALL
                                }.sortedBy { if (it.slot == LegacyTouchSlot.DECLINE_CALL) 0 else 1 }
                                val visibleEntries = nonCall + callTail

                                visibleEntries.forEachIndexed { idx, entry ->
                                    val slotLabel = stringResource(entry.slot.labelRes)
                                    val sidePill = stringResource(entry.ear.tagRes)
                                    val gestureLabel = stringResource(entry.gesture.labelRes)
                                    val isUnset = entry.gesture == LegacyTouchGesture.UNDEFINED
                                    val openPicker = {
                                        lastLegacySlot = entry.slot
                                        editingLegacySlot = entry.slot
                                    }

                                    if (isHyperOs) {
                                        val gestureLabels = LegacyTouchGesture.entries.map { opt ->
                                            stringResource(opt.labelRes)
                                        }
                                        val selectedIdx = LegacyTouchGesture.entries.indexOf(entry.gesture).coerceAtLeast(0)
                                        WindowDropdown(
                                            items = gestureLabels,
                                            selectedIndex = selectedIdx,
                                            title = slotLabel,
                                            summary = sidePill,
                                            maxHeight = 300.dp,
                                            showValue = true,
                                            onSelectedIndexChange = { selIdx ->
                                                val option = LegacyTouchGesture.entries.getOrNull(selIdx) ?: return@WindowDropdown
                                                var updated = draftLegacyConfig.withGesture(entry.slot, option)
                                                when (entry.slot) {
                                                    LegacyTouchSlot.ENABLE_ANC ->
                                                        updated = updated.withGesture(LegacyTouchSlot.DISABLE_ANC, option)
                                                    LegacyTouchSlot.DISABLE_ANC ->
                                                        updated = updated.withGesture(LegacyTouchSlot.ENABLE_ANC, option)
                                                    LegacyTouchSlot.VOLUME_UP ->
                                                        updated = updated.withGesture(LegacyTouchSlot.VOLUME_DOWN, option)
                                                    LegacyTouchSlot.VOLUME_DOWN ->
                                                        updated = updated.withGesture(LegacyTouchSlot.VOLUME_UP, option)
                                                    else -> Unit
                                                }
                                                draftLegacyConfig = updated
                                                hasEdited = true
                                            },
                                        )
                                    } else if (isExpressive) {
                                        val itemShape = when {
                                            visibleEntries.size == 1 -> singleShape
                                            idx == 0 -> topShape
                                            idx == visibleEntries.lastIndex -> botShape
                                            else -> midShape
                                        }
                                        val badgeShape = when (idx % 5) {
                                            0 -> MaterialShapes.SoftBurst.toShape()
                                            1 -> MaterialShapes.Gem.toShape()
                                            2 -> MaterialShapes.Sunny.toShape()
                                            3 -> MaterialShapes.Clover4Leaf.toShape()
                                            else -> MaterialShapes.Flower.toShape()
                                        }
                                        val (badgeBg, badgeFg) = when (idx % 3) {
                                            0 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                            1 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                            else -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                                        }
                                        val slotIcon = when (entry.slot) {
                                            LegacyTouchSlot.PLAY_PAUSE -> Icons.Rounded.PlayArrow
                                            LegacyTouchSlot.PREVIOUS -> Icons.Rounded.SkipPrevious
                                            LegacyTouchSlot.NEXT -> Icons.Rounded.SkipNext
                                            LegacyTouchSlot.VOLUME_UP -> Icons.AutoMirrored.Rounded.VolumeUp
                                            LegacyTouchSlot.VOLUME_DOWN -> Icons.AutoMirrored.Rounded.VolumeDown
                                            LegacyTouchSlot.ANSWER_END_CALL -> Icons.Rounded.Call
                                            LegacyTouchSlot.DECLINE_CALL -> Icons.Rounded.CallEnd
                                            LegacyTouchSlot.START_VA, LegacyTouchSlot.CLOSE_VA -> Icons.Rounded.RecordVoiceOver
                                            LegacyTouchSlot.ENABLE_ANC -> Icons.Rounded.SpatialAudioOff
                                            LegacyTouchSlot.DISABLE_ANC -> Icons.Rounded.NoiseControlOff
                                        }
                                        Surface(
                                            onClick = openPicker,
                                            shape = itemShape,
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(badgeShape)
                                                        .background(badgeBg),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = slotIcon,
                                                        contentDescription = null,
                                                        tint = badgeFg,
                                                        modifier = Modifier.size(19.dp),
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = slotLabel,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = sidePill,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (isUnset) {
                                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                                        } else {
                                                            MaterialTheme.colorScheme.secondaryContainer
                                                        },
                                                        modifier = Modifier.widthIn(max = if (posture.isCompactWidth) 116.dp else 148.dp),
                                                    ) {
                                                        Text(
                                                            text = gestureLabel,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = if (isUnset) {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            } else {
                                                                MaterialTheme.colorScheme.onSecondaryContainer
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Rounded.ChevronRight,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(onClick = openPicker)
                                                .padding(horizontal = 18.dp, vertical = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = if (isMonolith) slotLabel.uppercase() else slotLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                                    fontSize = if (isMonolith) 12.5.sp else MaterialTheme.typography.titleSmall.fontSize,
                                                ),
                                                color = tokens.fgPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            val tagShape = if (isMonolith) RoundedCornerShape(4.dp) else RoundedCornerShape(6.dp)
                                            Box(
                                                modifier = Modifier
                                                    .clip(tagShape)
                                                    .background(if (isMonolith) Color.Transparent else tokens.track)
                                                    .then(
                                                        if (isMonolith || isStudio) {
                                                            Modifier.border(if (isMonolith) 1.dp else 0.5.dp, tokens.border, tagShape)
                                                        } else {
                                                            Modifier
                                                        },
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = if (isMonolith || isStudio) sidePill.uppercase() else sidePill,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                                                    ),
                                                    color = tokens.fgSecondary,
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = if (isMonolith || isStudio) gestureLabel.uppercase() else gestureLabel,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Medium,
                                                        fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                                        fontSize = if (isMonolith || isStudio) 12.sp else MaterialTheme.typography.bodyMedium.fontSize,
                                                    ),
                                                    color = if (isUnset) tokens.fgMuted else tokens.accent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = if (posture.isCompactWidth) Modifier.widthIn(max = 124.dp) else Modifier,
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.ChevronRight,
                                                    contentDescription = null,
                                                    tint = tokens.fgMuted,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        if (idx < visibleEntries.lastIndex) {
                                            ThemedDivider(modifier = Modifier.padding(horizontal = 18.dp))
                                        }
                                    }
                                }
                            } else {
                                // Modern GAIA TOUCHV2 / V3 / V4 (0x16 / 0x1A / 0x1F)
                                val sideConfig = if (isLeft) draftModernConfig.left else draftModernConfig.right
                                val visibleModernSlots = TouchGestureSlot.entries.filter { slot ->
                                    when {
                                        slot.isV3Knock -> state.touchProtocol == TouchProtocol.MODERN_V3
                                        slot == TouchGestureSlot.SINGLE_CLICK && state.hidesSingleTapTouch -> false
                                        else -> true
                                    }
                                }
                                visibleModernSlots.forEachIndexed { idx, slot ->
                                    val action = sideConfig.actionFor(slot)
                                    val slotLabel = stringResource(slot.labelRes)
                                    val actionLabel = stringResource(action.labelRes)
                                    val isUnset = action == TouchAction.UNDEFINED
                                    val openPicker = {
                                        lastModernSlot = slot
                                        editingModernSlot = slot
                                    }

                                    if (isHyperOs) {
                                        val allowedModernActions = TouchAction.entries.filter { opt ->
                                            opt != TouchAction.ANC_SWITCH || state.supportedAncModes.isNotEmpty()
                                        }
                                        val actionLabels = allowedModernActions.map { opt ->
                                            stringResource(opt.labelRes)
                                        }
                                        val selectedIdx = allowedModernActions.indexOf(action).coerceAtLeast(0)
                                        WindowDropdown(
                                            items = actionLabels,
                                            selectedIndex = selectedIdx,
                                            title = slotLabel,
                                            maxHeight = 320.dp,
                                            showValue = true,
                                            onSelectedIndexChange = { selIdx ->
                                                val option = allowedModernActions.getOrNull(selIdx) ?: return@WindowDropdown
                                                val updatedSide = sideConfig.withAction(slot, option)
                                                draftModernConfig = if (isLeft) {
                                                    draftModernConfig.copy(left = updatedSide)
                                                } else {
                                                    draftModernConfig.copy(right = updatedSide)
                                                }
                                                hasEdited = true
                                            },
                                        )
                                    } else if (isExpressive) {
                                        val itemShape = when {
                                            visibleModernSlots.size == 1 -> singleShape
                                            idx == 0 -> topShape
                                            idx == visibleModernSlots.lastIndex -> botShape
                                            else -> midShape
                                        }
                                        val badgeShape = when (idx % 5) {
                                            0 -> MaterialShapes.SoftBurst.toShape()
                                            1 -> MaterialShapes.Gem.toShape()
                                            2 -> MaterialShapes.Sunny.toShape()
                                            3 -> MaterialShapes.Clover4Leaf.toShape()
                                            else -> MaterialShapes.Flower.toShape()
                                        }
                                        val (badgeBg, badgeFg) = when (idx % 3) {
                                            0 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                            1 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                            else -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                                        }
                                        Surface(
                                            onClick = openPicker,
                                            shape = itemShape,
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(badgeShape)
                                                        .background(badgeBg),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.TouchApp,
                                                        contentDescription = null,
                                                        tint = badgeFg,
                                                        modifier = Modifier.size(19.dp),
                                                    )
                                                }
                                                Text(
                                                    text = slotLabel,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (isUnset) {
                                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                                        } else {
                                                            MaterialTheme.colorScheme.secondaryContainer
                                                        },
                                                        modifier = Modifier.widthIn(max = if (posture.isCompactWidth) 116.dp else 148.dp),
                                                    ) {
                                                        Text(
                                                            text = actionLabel,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = if (isUnset) {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            } else {
                                                                MaterialTheme.colorScheme.onSecondaryContainer
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Rounded.ChevronRight,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(onClick = openPicker)
                                                .padding(horizontal = 18.dp, vertical = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = if (isMonolith) slotLabel.uppercase() else slotLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                                    fontSize = if (isMonolith) 12.5.sp else MaterialTheme.typography.titleSmall.fontSize,
                                                ),
                                                color = tokens.fgPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = if (isMonolith || isStudio) actionLabel.uppercase() else actionLabel,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Medium,
                                                        fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                                        fontSize = if (isMonolith || isStudio) 12.sp else MaterialTheme.typography.bodyMedium.fontSize,
                                                    ),
                                                    color = if (isUnset) tokens.fgMuted else tokens.accent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = if (posture.isCompactWidth) Modifier.widthIn(max = 124.dp) else Modifier,
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.ChevronRight,
                                                    contentDescription = null,
                                                    tint = tokens.fgMuted,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        if (idx < visibleModernSlots.lastIndex) {
                                            ThemedDivider(modifier = Modifier.padding(horizontal = 18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    when {
                        isHyperOs -> {
                            MiuixCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = tokens.cardRadius,
                                insideMargin = PaddingValues(0.dp),
                                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                            ) {
                                rowsContent()
                            }
                        }
                        isExpressive -> {
                            rowsContent()
                        }
                        else -> {
                            ThemedCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                rowsContent()
                            }
                        }
                    }
                }
            }

            val touchV4Section: @Composable () -> Unit = {
                // TouchV4 (`0x1F`) continuous knock volume control switch
                if (state.touchProtocol == TouchProtocol.MODERN_V4) {
                    if (isHyperOs) {
                        MiuixCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = tokens.cardRadius,
                            insideMargin = PaddingValues(0.dp),
                            colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                        ) {
                            SuperSwitch(
                                checked = state.touchKnockVolumeEnabled,
                                onCheckedChange = { MoondropProtocolClient.setTouchKnockVolumeEnabled(it) },
                                title = stringResource(R.string.touch_v4_knock_volume_title),
                                summary = stringResource(R.string.touch_v4_knock_volume_sub),
                            )
                        }
                    } else if (isExpressive) {
                        Surface(
                            onClick = {
                                MoondropProtocolClient.setTouchKnockVolumeEnabled(!state.touchKnockVolumeEnabled)
                            },
                            shape = singleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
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
                                        .clip(MaterialShapes.Gem.toShape())
                                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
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
                                        text = stringResource(R.string.touch_v4_knock_volume_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.touch_v4_knock_volume_sub),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                ExpressiveSwitch(
                                    checked = state.touchKnockVolumeEnabled,
                                    onCheckedChange = { MoondropProtocolClient.setTouchKnockVolumeEnabled(it) },
                                )
                            }
                        }
                    } else {
                        ThemedCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Switch) {
                                        MoondropProtocolClient.setTouchKnockVolumeEnabled(!state.touchKnockVolumeEnabled)
                                    }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMonolith) {
                                            stringResource(R.string.touch_v4_knock_volume_title).uppercase()
                                        } else {
                                            stringResource(R.string.touch_v4_knock_volume_title)
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                            fontSize = if (isMonolith) 12.5.sp else MaterialTheme.typography.titleSmall.fontSize,
                                        ),
                                        color = tokens.fgPrimary,
                                    )
                                    Text(
                                        text = stringResource(R.string.touch_v4_knock_volume_sub),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                        ),
                                        color = tokens.fgSecondary,
                                    )
                                }
                                ExpressiveSwitch(
                                    checked = state.touchKnockVolumeEnabled,
                                    onCheckedChange = { MoondropProtocolClient.setTouchKnockVolumeEnabled(it) },
                                )
                            }
                        }
                    }
                }
            }

            CompositionLocalProvider(
                LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (posture.isTabletopPosture) {
                        // Desk Mode (Tabletop / Flex): L/R Earbud Visual Stage above hinge; scrollable gestures + V4 switch below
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
                                earbudSwitcherStage()
                            }
                            Spacer(Modifier.height(posture.tabletopVerticalGap(12.dp)))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .hyperOsScrollPhysics(isHyperOs)
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                gestureListContent()
                                touchV4Section()
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                    } else if (posture.isTwoPaneContent) {
                        val startWeight = posture.twoPaneStartWeight(0.42f)
                        val endWeight = (1f - startWeight).coerceAtLeast(0.35f)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(posture.twoPaneHorizontalGap(16.dp)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(startWeight)
                                    .fillMaxHeight()
                                    .hyperOsScrollPhysics(isHyperOs)
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                earbudSwitcherStage()
                                touchV4Section()
                            }
                            Column(
                                modifier = Modifier
                                    .weight(endWeight)
                                    .fillMaxHeight()
                                    .hyperOsScrollPhysics(isHyperOs)
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                gestureListContent()
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                                .hyperOsScrollPhysics(isHyperOs)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = horizontalPad, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            earbudSwitcherStage()
                            gestureListContent()
                            touchV4Section()
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }

    // Legacy Touch (0x01) Gesture Picker Dialog — themed across all 4 design languages
    val legacyDialogSlot = editingLegacySlot ?: lastLegacySlot
    if (legacyDialogSlot != null) {
        val currentEntry = draftLegacyConfig.entries.firstOrNull { it.slot == legacyDialogSlot }
        val currentGesture = currentEntry?.gesture ?: LegacyTouchGesture.UNDEFINED
        TouchOptionPickerDialog(
            show = editingLegacySlot != null,
            title = stringResource(legacyDialogSlot.labelRes),
            options = LegacyTouchGesture.entries.map { option ->
                stringResource(option.labelRes) to (option == currentGesture)
            },
            onSelectIndex = { idx ->
                val option = LegacyTouchGesture.entries.getOrNull(idx) ?: return@TouchOptionPickerDialog
                var updated = draftLegacyConfig.withGesture(legacyDialogSlot, option)
                when (legacyDialogSlot) {
                    LegacyTouchSlot.ENABLE_ANC ->
                        updated = updated.withGesture(LegacyTouchSlot.DISABLE_ANC, option)
                    LegacyTouchSlot.DISABLE_ANC ->
                        updated = updated.withGesture(LegacyTouchSlot.ENABLE_ANC, option)
                    LegacyTouchSlot.VOLUME_UP ->
                        updated = updated.withGesture(LegacyTouchSlot.VOLUME_DOWN, option)
                    LegacyTouchSlot.VOLUME_DOWN ->
                        updated = updated.withGesture(LegacyTouchSlot.VOLUME_UP, option)
                    else -> Unit
                }
                draftLegacyConfig = updated
                hasEdited = true
                editingLegacySlot = null
            },
            onDismiss = { editingLegacySlot = null },
        )
    }

    // Modern Touch V2/V3/V4 Action Picker Dialog — themed across all 4 design languages
    val modernDialogSlot = editingModernSlot ?: lastModernSlot
    if (modernDialogSlot != null) {
        val currentSide = if (selectedLeft) draftModernConfig.left else draftModernConfig.right
        val currentAction = currentSide.actionFor(modernDialogSlot)
        val allowedModernActions = TouchAction.entries.filter { opt ->
            opt != TouchAction.ANC_SWITCH || state.supportedAncModes.isNotEmpty()
        }
        TouchOptionPickerDialog(
            show = editingModernSlot != null,
            title = stringResource(modernDialogSlot.labelRes),
            options = allowedModernActions.map { option ->
                stringResource(option.labelRes) to (option == currentAction)
            },
            onSelectIndex = { idx ->
                val option = allowedModernActions.getOrNull(idx) ?: return@TouchOptionPickerDialog
                val updatedSide = currentSide.withAction(modernDialogSlot, option)
                draftModernConfig = if (selectedLeft) {
                    draftModernConfig.copy(left = updatedSide)
                } else {
                    draftModernConfig.copy(right = updatedSide)
                }
                hasEdited = true
                editingModernSlot = null
            },
            onDismiss = { editingModernSlot = null },
        )
    }

    // Reset-to-default confirmation dialog (guards against accidental instant hardware write)
    TouchResetConfirmDialog(
        show = showResetConfirm,
        onDismiss = { showResetConfirm = false },
        onConfirm = {
            showResetConfirm = false
            performReset()
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TouchResetConfirmDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val title = stringResource(R.string.touch_reset_confirm_title)
    val body = stringResource(R.string.touch_reset_confirm_body)

    if (style == AppThemeStyle.HYPEROS) {
        DeskAwareWindowDialog(
            show = show,
            title = title,
            summary = body,
            onDismissRequest = onDismiss,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MiuixButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    minHeight = 48.dp,
                    colors = MiuixButtonDefaults.buttonColors(),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.fgPrimary,
                    )
                }
                MiuixButton(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    minHeight = 48.dp,
                    colors = MiuixButtonDefaults.buttonColors(color = tokens.batteryLow),
                ) {
                    Text(
                        text = stringResource(R.string.action_reset),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }
        }
        return
    }

    if (!show) return

    if (style == AppThemeStyle.EXPRESSIVE) {
        AlertDialog(
            onDismissRequest = onDismiss,
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            icon = if (posture.isTabletopPosture) null else {
                {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            },
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                FilledTonalButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirm,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            },
        )
    } else {
        val isMonolith = style == AppThemeStyle.MONOLITH
        Dialog(
            onDismissRequest = onDismiss,
            properties = EdgeToEdgeDialogProperties,
        ) {
            ApplyDeskModeDialogGravity()
            Surface(
                shape = RoundedCornerShape(if (isMonolith) 14.dp else 18.dp),
                color = tokens.cardElevated,
                tonalElevation = 0.dp,
                border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 440.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (isMonolith) title.uppercase() else title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.fgPrimary,
                        textAlign = TextAlign.Center,
                    )
                    ThemedDivider()
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.fgSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThemedSecondaryButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = onDismiss,
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                        )
                        val resetBtnShape = RoundedCornerShape(if (isMonolith) 10.dp else 12.dp)
                        Surface(
                            onClick = onConfirm,
                            shape = resetBtnShape,
                            color = tokens.batteryLow,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(resetBtnShape),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (isMonolith) stringResource(R.string.action_reset).uppercase() else stringResource(R.string.action_reset),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TouchOptionPickerDialog(
    show: Boolean,
    title: String,
    options: List<Pair<String, Boolean>>,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val deskListMaxHeight = adaptiveAlertDialogBodyMaxHeight(hasIcon = false)
    val listMaxHeight = if (posture.isTabletopPosture) {
        deskListMaxHeight
    } else {
        (posture.screenHeightDp * 0.42f).dp.coerceIn(130.dp, 320.dp)
    }
    if (style == AppThemeStyle.HYPEROS || !show) return

    if (style == AppThemeStyle.EXPRESSIVE) {
        val topShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
        val midShape = RoundedCornerShape(8.dp)
        val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
        val singleShape = RoundedCornerShape(20.dp)

        AlertDialog(
            onDismissRequest = onDismiss,
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            icon = if (posture.isTabletopPosture) null else {
                {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(MaterialShapes.SoftBurst.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = listMaxHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    options.forEachIndexed { idx, (label, selected) ->
                        val itemShape = when {
                            options.size == 1 -> singleShape
                            idx == 0 -> topShape
                            idx == options.lastIndex -> botShape
                            else -> midShape
                        }
                        Surface(
                            onClick = { onSelectIndex(idx) },
                            shape = itemShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(itemShape),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = label,
                                    style = if (selected) {
                                        MaterialTheme.typography.titleSmallEmphasized
                                    } else {
                                        MaterialTheme.typography.bodyLarge
                                    },
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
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
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
        return
    }

    val isMonolith = style == AppThemeStyle.MONOLITH
    val optionRowShape = RoundedCornerShape(if (isMonolith) 10.dp else 12.dp)
    val dialogShape = RoundedCornerShape(if (isMonolith) 16.dp else 20.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = EdgeToEdgeDialogProperties,
    ) {
        ApplyDeskModeDialogGravity()
        Surface(
            shape = dialogShape,
            color = tokens.cardElevated,
            border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val iconShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(iconShape)
                            .background(tokens.accentFill)
                            .border(
                                width = if (isMonolith) 1.dp else 0.5.dp,
                                color = tokens.accent.copy(alpha = 0.45f),
                                shape = iconShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Text(
                        text = if (isMonolith) title.uppercase() else title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                            fontWeight = if (isMonolith) FontWeight.Bold else FontWeight.SemiBold,
                            letterSpacing = if (isMonolith) 0.6.sp else 0.sp,
                        ),
                        color = tokens.fgPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                ThemedDivider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = listMaxHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    options.forEachIndexed { idx, (label, selected) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(optionRowShape)
                                .background(if (selected) tokens.accentFill else Color.Transparent)
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = if (isMonolith) 1.dp else 0.75.dp,
                                            color = tokens.accent.copy(alpha = if (isMonolith) 0.9f else 0.5f),
                                            shape = optionRowShape,
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable { onSelectIndex(idx) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isMonolith) label.uppercase() else label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                    fontSize = if (isMonolith) 13.sp else MaterialTheme.typography.bodyLarge.fontSize,
                                ),
                                color = if (selected) tokens.accent else tokens.fgPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                if (isMonolith) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(tokens.accent),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = tokens.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                ThemedDivider()

                ThemedSecondaryButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = onDismiss,
                    height = 40.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingEarbudSwitcherItem(
    badge: String,
    isLeftSide: Boolean,
    bitmap: Bitmap?,
    colorFilter: ColorFilter?,
    selected: Boolean,
    style: AppThemeStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artworkHeight: Dp = 104.dp,
) {
    val tokens = MoondropDesign.tokens
    val motion = MaterialTheme.motionScheme
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO

    val spatialFloatSpec = when (style) {
        AppThemeStyle.EXPRESSIVE -> motion.defaultSpatialSpec<Float>()
        AppThemeStyle.HYPEROS -> spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 320f,
        )
        AppThemeStyle.STUDIO -> spring<Float>(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = 280f,
        )
        AppThemeStyle.MONOLITH -> spring<Float>(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = 480f,
        )
    }

    val spatialDpSpec = when (style) {
        AppThemeStyle.EXPRESSIVE -> motion.defaultSpatialSpec<Dp>()
        AppThemeStyle.HYPEROS -> spring<Dp>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 320f,
        )
        AppThemeStyle.STUDIO -> spring<Dp>(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = 280f,
        )
        AppThemeStyle.MONOLITH -> spring<Dp>(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = 480f,
        )
    }

    val targetScale = when (style) {
        AppThemeStyle.EXPRESSIVE -> if (selected) 1.12f else 0.80f
        AppThemeStyle.HYPEROS -> if (selected) 1.10f else 0.83f
        AppThemeStyle.STUDIO -> if (selected) 1.10f else 0.84f
        AppThemeStyle.MONOLITH -> if (selected) 1.11f else 0.82f
    }
    val targetLift = when (style) {
        AppThemeStyle.EXPRESSIVE -> if (selected) (-7).dp else 5.dp
        AppThemeStyle.HYPEROS -> if (selected) (-5).dp else 4.dp
        AppThemeStyle.STUDIO -> if (selected) (-5).dp else 3.dp
        AppThemeStyle.MONOLITH -> if (selected) (-5).dp else 4.dp
    }
    val targetAlpha = when (style) {
        AppThemeStyle.MONOLITH -> if (selected) 1f else 0.26f
        else -> if (selected) 1f else 0.34f
    }
    val targetTilt = when {
        style == AppThemeStyle.EXPRESSIVE && selected -> if (isLeftSide) -5f else 5f
        style == AppThemeStyle.STUDIO && selected -> if (isLeftSide) -2f else 2f
        else -> 0f
    }

    val artScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spatialFloatSpec,
        label = "earbudPopScale_$badge",
    )
    val artAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = if (isExpressive) motion.fastEffectsSpec() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f),
        label = "earbudPopAlpha_$badge",
    )
    val liftOffset by animateDpAsState(
        targetValue = targetLift,
        animationSpec = spatialDpSpec,
        label = "earbudPopLift_$badge",
    )
    val rotationDeg by animateFloatAsState(
        targetValue = targetTilt,
        animationSpec = spatialFloatSpec,
        label = "earbudPopTilt_$badge",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (selected) {
            when (style) {
                AppThemeStyle.STUDIO -> if (tokens.isDark) 0.22f else 0.14f
                AppThemeStyle.EXPRESSIVE -> if (tokens.isDark) 0.18f else 0.12f
                AppThemeStyle.HYPEROS -> if (tokens.isDark) 0.12f else 0.08f
                AppThemeStyle.MONOLITH -> 0f
            }
        } else {
            0f
        },
        animationSpec = if (isExpressive) motion.fastEffectsSpec() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 360f),
        label = "earbudGlowAlpha_$badge",
    )
    val indicatorColor by animateColorAsState(
        targetValue = when {
            isExpressive && selected -> MaterialTheme.colorScheme.primary
            isExpressive -> MaterialTheme.colorScheme.onSurfaceVariant
            selected -> tokens.accent
            else -> tokens.fgMuted.copy(alpha = 0.45f)
        },
        animationSpec = if (isExpressive) motion.fastEffectsSpec() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 400f),
        label = "earbudIndicatorColor_$badge",
    )

    Column(
        modifier = modifier
            .then(
                if (isExpressive) {
                    Modifier
                        .clip(MaterialTheme.shapes.large)
                        .clickable(onClick = onClick)
                } else {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick,
                    )
                },
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(artworkHeight),
            contentAlignment = Alignment.Center,
        ) {
            if (glowAlpha > 0.005f) {
                val glowColor = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.minDimension <= 0f) return@Canvas
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowColor.copy(alpha = glowAlpha),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = size.minDimension * 0.50f,
                        ),
                        radius = size.minDimension * 0.50f,
                        center = center,
                    )
                }
            }

            if (bitmap != null) {
                val isWideBeanBud = bitmap.height > 0 && (bitmap.width.toFloat() / bitmap.height.toFloat()) > 0.70f
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = badge,
                    contentScale = ContentScale.Fit,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isWideBeanBud) 24.dp else 16.dp,
                            vertical = if (isWideBeanBud) 16.dp else 10.dp,
                        )
                        .offset(y = liftOffset)
                        .graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                            rotationZ = rotationDeg
                            alpha = artAlpha
                        },
                )
            } else {
                val fallbackShape = when (style) {
                    AppThemeStyle.HYPEROS -> miuixShape(16.dp)
                    AppThemeStyle.MONOLITH -> RoundedCornerShape(10.dp)
                    AppThemeStyle.EXPRESSIVE, AppThemeStyle.STUDIO -> CircleShape
                }
                Box(
                    modifier = Modifier
                        .size(if (artworkHeight < 90.dp) 52.dp else 64.dp)
                        .offset(y = liftOffset)
                        .graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                            alpha = artAlpha
                        }
                        .clip(fallbackShape)
                        .background(
                            when {
                                isExpressive && selected -> MaterialTheme.colorScheme.primaryContainer
                                isExpressive -> MaterialTheme.colorScheme.surfaceContainerHighest
                                selected -> tokens.accentFill
                                else -> tokens.track
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = if (isMonolith) DotoDisplayFamily else MaterialTheme.typography.headlineSmall.fontFamily,
                        ),
                        color = when {
                            isExpressive && selected -> MaterialTheme.colorScheme.onPrimaryContainer
                            isExpressive -> MaterialTheme.colorScheme.onSurfaceVariant
                            selected -> tokens.accent
                            else -> tokens.fgSecondary
                        },
                    )
                }
            }
        }

        // Theme-native minimal indicator under floating L / R earbud
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = if (isExpressive) Modifier else Modifier.alpha(if (selected) 1f else 0.5f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!isStudio) {
                    val dotShape = when (style) {
                        AppThemeStyle.HYPEROS -> miuixShape(if (selected) 3.dp else 2.dp)
                        AppThemeStyle.MONOLITH -> RoundedCornerShape(1.5.dp)
                        AppThemeStyle.EXPRESSIVE, AppThemeStyle.STUDIO -> CircleShape
                    }
                    Box(
                        modifier = Modifier
                            .size(if (selected) 6.dp else 4.dp)
                            .clip(dotShape)
                            .background(indicatorColor),
                    )
                }
                Text(
                    text = badge,
                    style = when {
                        isExpressive && selected -> MaterialTheme.typography.titleSmallEmphasized
                        isExpressive -> MaterialTheme.typography.labelLarge
                        else -> MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = when {
                                isMonolith -> DotoDisplayFamily
                                isStudio -> JetBrainsMonoFamily
                                else -> MaterialTheme.typography.labelLarge.fontFamily
                            },
                            fontSize = if (isMonolith) 16.sp else MaterialTheme.typography.labelLarge.fontSize,
                        )
                    },
                    color = if (isExpressive) {
                        if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        if (selected) tokens.fgPrimary else tokens.fgMuted
                    },
                )
            }
            if (isStudio) {
                Box(
                    modifier = Modifier
                        .width(if (selected) 18.dp else 8.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(indicatorColor),
                )
            }
        }
    }
}
