package com.reiux.moonpair.ui.components

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.colorResource
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.StudioAccent
import com.reiux.moonpair.ui.components.transitions.drawAcousticStudioWaveReveal
import com.reiux.moonpair.ui.components.transitions.drawExpressiveMorphReveal
import com.reiux.moonpair.ui.components.transitions.drawHyperOsSquircleReveal
import com.reiux.moonpair.ui.components.transitions.drawMonolithMatrixReveal
import com.reiux.moonpair.ui.components.transitions.drawStudioAccentIrisReveal
import com.reiux.moonpair.ui.theme.ColorSpecEngine
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ThemeRevealKind {
    EXPRESSIVE_BLOSSOM, // Material 3 Expressive 9-lobe morphing blossom + Monet ribbons
    HYPEROS_SQUIRCLE,   // HyperOS continuous superellipse squircle glass bloom
    STUDIO_WAVE,        // Acoustic Studio dual-harmonic Champagne/Cyan soundwave curtain
    STUDIO_IRIS,        // Acoustic Studio Champagne <-> Cyan metallic radial iris bloom
    MONOLITH_MATRIX,    // Monolith staggered dot-matrix aperture + crimson scanline shutter
}

@Immutable
private data class ActiveThemeTransition(
    val oldFrame: ImageBitmap,
    val kind: ThemeRevealKind,
    val originInRoot: Offset?,
    val primaryColor: Color,
    val secondaryColor: Color,
    val tertiaryColor: Color,
    val isDark: Boolean,
)

class ThemeTransitionController(
    private val trigger: (
        kind: ThemeRevealKind,
        originInRoot: Offset?,
        primaryColor: Color,
        secondaryColor: Color,
        tertiaryColor: Color,
        isDark: Boolean,
        onCommit: () -> Unit,
    ) -> Unit,
) {
    fun switchStyle(
        targetStyle: AppThemeStyle,
        studioAccent: StudioAccent,
        expressivePrimary: Color,
        expressiveTertiary: Color,
        expressiveContainer: Color,
        isDark: Boolean,
        originInRoot: Offset?,
        onCommit: () -> Unit,
    ) {
        when (targetStyle) {
            AppThemeStyle.EXPRESSIVE -> trigger(
                ThemeRevealKind.EXPRESSIVE_BLOSSOM,
                originInRoot,
                expressivePrimary,
                expressiveTertiary,
                expressiveContainer,
                isDark,
                onCommit,
            )
            AppThemeStyle.HYPEROS -> trigger(
                ThemeRevealKind.HYPEROS_SQUIRCLE,
                originInRoot,
                if (isDark) Color(0xFF277AF7) else Color(0xFF3482FF),
                Color(0xFF7CB4FF),
                Color(0xFF1A5CD6),
                isDark,
                onCommit,
            )
            AppThemeStyle.STUDIO -> {
                val (accent, highlight, deep) = studioPalette(studioAccent)
                trigger(
                    ThemeRevealKind.STUDIO_WAVE,
                    originInRoot,
                    accent,
                    highlight,
                    deep,
                    isDark,
                    onCommit,
                )
            }
            AppThemeStyle.MONOLITH -> trigger(
                ThemeRevealKind.MONOLITH_MATRIX,
                originInRoot,
                Color(0xFFD71921),
                Color(0xFFFF5C62),
                Color(0xFF991117),
                isDark,
                onCommit,
            )
        }
    }

    fun switchStudioAccent(
        accent: StudioAccent,
        isDark: Boolean,
        originInRoot: Offset?,
        onCommit: () -> Unit,
    ) {
        val (primary, highlight, deep) = studioPalette(accent)
        trigger(
            ThemeRevealKind.STUDIO_IRIS,
            originInRoot,
            primary,
            highlight,
            deep,
            isDark,
            onCommit,
        )
    }

    private fun studioPalette(accent: StudioAccent): Triple<Color, Color, Color> =
        if (accent == StudioAccent.CHAMPAGNE) {
            Triple(Color(0xFFF2C272), Color(0xFFFFE5B4), Color(0xFFC28725))
        } else {
            Triple(Color(0xFF00CBEB), Color(0xFF7CF0FF), Color(0xFF2564F0))
        }
}

val LocalThemeTransitionController = staticCompositionLocalOf<ThemeTransitionController?> { null }

/**
 * Zero-flicker 120fps luxury theme transition host using Compose GraphicsLayer frame snapshots.
 * Captures the outgoing theme frame into an ImageBitmap, commits the new theme immediately
 * underneath with theme-native incoming scale physics, and reveals it through each theme's
 * signature animated Canvas transition.
 */
@Composable
fun ThemeTransitionHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()

    AppPreferences.init(context)
    val settings by AppPreferences.settings.collectAsState()

    var activeTransition by remember { mutableStateOf<ActiveThemeTransition?>(null) }
    var capturePending by remember { mutableStateOf(false) }
    var pendingCaptureSignal by remember { mutableStateOf<CompletableDeferred<Unit>?>(null) }
    val progress = remember { Animatable(0f) }
    val incomingScale = remember { Animatable(1f) }
    var runningJob by remember { mutableStateOf<Job?>(null) }

    val controller = remember(context, scope, graphicsLayer) {
        ThemeTransitionController { kind, origin, primary, secondary, tertiary, isDark, onCommit ->
            val animScale = try {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                )
            } catch (_: Throwable) {
                1f
            }
            if (animScale <= 0f || AppPreferences.settings.value.liteVisualEffects) {
                runningJob?.cancel()
                capturePending = false
                pendingCaptureSignal = null
                activeTransition = null
                onCommit()
                return@ThemeTransitionController
            }

            runningJob?.cancel()
            runningJob = scope.launch {
                val ready = CompletableDeferred<Unit>()
                pendingCaptureSignal = ready
                capturePending = true
                val snapshot = try {
                    withTimeoutOrNull(180L) { ready.await() }
                    graphicsLayer.toImageBitmap()
                } catch (_: Throwable) {
                    null
                } finally {
                    capturePending = false
                    pendingCaptureSignal = null
                }
                if (snapshot == null || snapshot.width <= 0 || snapshot.height <= 0) {
                    activeTransition = null
                    incomingScale.snapTo(1f)
                    onCommit()
                    return@launch
                }

                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                progress.snapTo(0f)
                val startScale = when (kind) {
                    ThemeRevealKind.EXPRESSIVE_BLOSSOM -> 0.972f
                    ThemeRevealKind.HYPEROS_SQUIRCLE -> 0.974f
                    ThemeRevealKind.STUDIO_WAVE -> 1.016f
                    ThemeRevealKind.STUDIO_IRIS -> 1.008f
                    ThemeRevealKind.MONOLITH_MATRIX -> 1.0f
                }
                incomingScale.snapTo(startScale)
                val transitionInstance = ActiveThemeTransition(
                    oldFrame = snapshot,
                    kind = kind,
                    originInRoot = origin,
                    primaryColor = primary,
                    secondaryColor = secondary,
                    tertiaryColor = tertiary,
                    isDark = isDark,
                )
                activeTransition = transitionInstance
                onCommit()

                val durationMs = when (kind) {
                    ThemeRevealKind.EXPRESSIVE_BLOSSOM -> 1050
                    ThemeRevealKind.HYPEROS_SQUIRCLE -> 740
                    ThemeRevealKind.STUDIO_WAVE -> 1100
                    ThemeRevealKind.STUDIO_IRIS -> 900
                    ThemeRevealKind.MONOLITH_MATRIX -> 1000
                }
                val easing = when (kind) {
                    ThemeRevealKind.EXPRESSIVE_BLOSSOM -> CubicBezierEasing(0.26f, 0.0f, 0.20f, 1.0f)
                    ThemeRevealKind.HYPEROS_SQUIRCLE -> CubicBezierEasing(0.20f, 0.0f, 0.16f, 1.0f)
                    ThemeRevealKind.STUDIO_WAVE -> CubicBezierEasing(0.30f, 0.0f, 0.22f, 1.0f)
                    ThemeRevealKind.STUDIO_IRIS -> CubicBezierEasing(0.24f, 0.65f, 0.22f, 1.0f)
                    ThemeRevealKind.MONOLITH_MATRIX -> CubicBezierEasing(0.26f, 0.0f, 0.22f, 1.0f)
                }

                try {
                    coroutineScope {
                        // Incoming layer luxury depth physics running alongside the mask reveal
                        if (startScale != 1f) {
                            launch {
                                if (kind == ThemeRevealKind.EXPRESSIVE_BLOSSOM) {
                                    incomingScale.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.78f,
                                            stiffness = Spring.StiffnessLow,
                                        ),
                                    )
                                } else if (kind == ThemeRevealKind.HYPEROS_SQUIRCLE) {
                                    incomingScale.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.86f,
                                            stiffness = 260f,
                                        ),
                                    )
                                } else {
                                    incomingScale.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = (durationMs * 0.92f).toInt(),
                                            easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f),
                                        ),
                                    )
                                }
                            }
                        }

                        progress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = durationMs, easing = easing),
                        )
                    }
                    // Tactile lock-in micro-tick when Monolith hardware scan completes
                    if (kind == ThemeRevealKind.MONOLITH_MATRIX) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                } finally {
                    withContext(NonCancellable) {
                        incomingScale.snapTo(1f)
                        if (activeTransition === transitionInstance) {
                            activeTransition = null
                        }
                    }
                }
            }
        }
    }

    val transition = activeTransition
    val resolvedSeedColor: Color = if (settings.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        colorResource(id = android.R.color.system_accent1_500)
    } else {
        Color(settings.seedColorArgb)
    }
    val incomingCanvasColor = if (transition != null) {
        val isDark = transition.isDark
        val useAmoled = isDark && settings.amoledDark
        when (transition.kind) {
            ThemeRevealKind.EXPRESSIVE_BLOSSOM -> {
                if (useAmoled) {
                    Color.Black
                } else {
                    ColorSpecEngine.resolveExpressiveColorScheme(
                        context = context,
                        seedColor = resolvedSeedColor,
                        isDark = isDark,
                        useDynamicColor = settings.useDynamicColor,
                        palette = settings.paletteStyle,
                        preferredSpec = settings.colorSpec,
                    ).surface
                }
            }
            ThemeRevealKind.HYPEROS_SQUIRCLE -> {
                if (isDark) {
                    Color.Black
                } else if (settings.useHyperOsMonet) {
                    ColorSpecEngine.generateMaterialColorScheme(
                        seedColor = resolvedSeedColor,
                        isDark = false,
                        palette = settings.paletteStyle,
                        preferredSpec = settings.colorSpec,
                    ).surface
                } else {
                    Color(0xFFF7F7F7)
                }
            }
            ThemeRevealKind.STUDIO_WAVE, ThemeRevealKind.STUDIO_IRIS -> when {
                useAmoled -> Color.Black
                isDark -> Color(0xFF0B0C10)
                else -> Color(0xFFF3F4F8)
            }
            ThemeRevealKind.MONOLITH_MATRIX -> if (isDark) Color.Black else Color(0xFFF0F2F2)
        }
    } else {
        Color.Transparent
    }

    CompositionLocalProvider(LocalThemeTransitionController provides controller) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .then(
                    if (transition != null) Modifier.background(incomingCanvasColor)
                    else Modifier,
                )
                .onSizeChanged { newSize ->
                    val active = activeTransition ?: return@onSizeChanged
                    if (
                        abs(newSize.width - active.oldFrame.width) > 8 ||
                        abs(newSize.height - active.oldFrame.height) > 8
                    ) {
                        activeTransition = null
                        runningJob?.cancel()
                        scope.launch { incomingScale.snapTo(1f) }
                    }
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = incomingScale.value
                        scaleX = scale
                        scaleY = scale
                    }
                    .then(
                        if (capturePending) {
                            Modifier.drawWithContent {
                                graphicsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(graphicsLayer)
                                pendingCaptureSignal?.complete(Unit)
                            }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                content()
            }

            if (transition != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = progress.value.coerceIn(0f, 1f)
                    val widthDiff = abs(size.width.roundToInt() - transition.oldFrame.width)
                    val heightDiff = abs(size.height.roundToInt() - transition.oldFrame.height)
                    if (widthDiff > 8 || heightDiff > 8) {
                        return@Canvas
                    }
                    when (transition.kind) {
                        ThemeRevealKind.EXPRESSIVE_BLOSSOM -> drawExpressiveMorphReveal(
                            oldFrame = transition.oldFrame,
                            progress = p,
                            originInRoot = transition.originInRoot,
                            primaryColor = transition.primaryColor,
                            tertiaryColor = transition.secondaryColor,
                            containerColor = transition.tertiaryColor,
                        )

                        ThemeRevealKind.HYPEROS_SQUIRCLE -> drawHyperOsSquircleReveal(
                            oldFrame = transition.oldFrame,
                            progress = p,
                            originInRoot = transition.originInRoot,
                            primaryColor = transition.primaryColor,
                            highlightColor = transition.secondaryColor,
                            deepColor = transition.tertiaryColor,
                            isDark = transition.isDark,
                        )

                        ThemeRevealKind.STUDIO_WAVE -> drawAcousticStudioWaveReveal(
                            oldFrame = transition.oldFrame,
                            progress = p,
                            accentColor = transition.primaryColor,
                            highlightColor = transition.secondaryColor,
                            deepColor = transition.tertiaryColor,
                        )

                        ThemeRevealKind.STUDIO_IRIS -> drawStudioAccentIrisReveal(
                            oldFrame = transition.oldFrame,
                            progress = p,
                            originInRoot = transition.originInRoot,
                            accentColor = transition.primaryColor,
                            highlightColor = transition.secondaryColor,
                            deepColor = transition.tertiaryColor,
                        )

                        ThemeRevealKind.MONOLITH_MATRIX -> drawMonolithMatrixReveal(
                            oldFrame = transition.oldFrame,
                            progress = p,
                            crimsonColor = transition.primaryColor,
                            crimsonBright = transition.secondaryColor,
                            isDark = transition.isDark,
                        )
                    }
                }
            }
        }
    }
}
