package com.reiux.moonpair.ui.components

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.RadialGradient as AndroidRadialGradient
import android.graphics.Shader as AndroidShader
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpatialAudioOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Label
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import kotlinx.coroutines.launch
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.AncMode
import com.reiux.moonpair.bluetooth.GainLevel
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.network.DeviceArtworkCache
import com.reiux.moonpair.network.MeasuredCurve
import com.reiux.moonpair.prefs.AppColorSpec
import com.reiux.moonpair.prefs.AppPaletteStyle
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.StudioAccent
import com.reiux.moonpair.ui.theme.ColorSpecEngine
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalReducedMotion
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.PRESET_SEED_COLORS
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixHorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator as MiuixInfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Slider as MiuixSlider
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as MiuixSmallTopAppBar
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.TabRowDefaults as MiuixTabRowDefaults
import top.yukonga.miuix.kmp.basic.TabRowWithContour as MiuixTabRowWithContour
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// ============================================================================
// Multi-theme Foundation Primitives
// ============================================================================

@Composable
fun Modifier.hyperOsScrollPhysics(enabled: Boolean = MoondropDesign.style == AppThemeStyle.HYPEROS): Modifier =
    if (enabled) this.scrollEndHaptic().overScrollVertical() else this

/**
 * Draws any Compose [Shape] (including concave Material 3 Expressive polygons such as
 * Cookie9Sided / Cookie4Sided / SoftBurst) directly on a [Canvas] with optional rotation.
 *
 * Avoids Android 8.0–8.1 (API 26–27) HWUI RenderNode clipPath bugs that shear non-convex
 * shapes when combining `graphicsLayer { rotationZ }` with `Modifier.clip(shape)`.
 */
@Composable
fun ExpressiveFilledShape(
    shape: Shape,
    color: Color,
    rotationDegrees: Float = 0f,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val outline = shape.createOutline(size, layoutDirection, this)
        if (rotationDegrees != 0f) {
            rotate(degrees = rotationDegrees) {
                drawOutline(outline = outline, color = color)
            }
        } else {
            drawOutline(outline = outline, color = color)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDitheredRadialGlow(
    color: Color,
    peakAlpha: Float,
    centerX: Float,
    centerY: Float,
    radius: Float,
) {
    if (radius <= 1f || peakAlpha <= 0f) return
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.DITHER_FLAG).apply {
        isDither = true
        shader = AndroidRadialGradient(
            centerX,
            centerY,
            radius,
            intArrayOf(
                color.copy(alpha = peakAlpha).toArgb(),
                color.copy(alpha = peakAlpha * 0.72f).toArgb(),
                color.copy(alpha = peakAlpha * 0.44f).toArgb(),
                color.copy(alpha = peakAlpha * 0.22f).toArgb(),
                color.copy(alpha = peakAlpha * 0.08f).toArgb(),
                color.copy(alpha = peakAlpha * 0.02f).toArgb(),
                color.copy(alpha = 0f).toArgb(),
            ),
            floatArrayOf(0f, 0.18f, 0.36f, 0.56f, 0.74f, 0.88f, 1f),
            AndroidShader.TileMode.CLAMP,
        )
    }
    drawIntoCanvas { canvas ->
        canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
    }
}

@Composable
fun AppThemeBackdrop(
    modifier: Modifier = Modifier,
    showAura: Boolean = true,
    content: @Composable () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                content()
            }
        }

        AppThemeStyle.HYPEROS -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(tokens.canvas),
            ) {
                content()
            }
        }

        AppThemeStyle.STUDIO -> {
            val isAmoled = (AppPreferences.settings.collectAsState().value.amoledDark && tokens.isDark) ||
                tokens.canvas == Color.Black
            val auraIntensity = if (isAmoled) 0.65f else 1f

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(tokens.canvas),
            ) {
                if (showAura) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (size.width <= 0f || size.height <= 0f) return@Canvas
                        val leftAlpha = (if (tokens.isDark) 0.72f else 0.78f) * auraIntensity
                        val rightAlpha = (if (tokens.isDark) 0.62f else 0.70f) * auraIntensity
                        val leftRadius = (size.width * 0.85f).coerceIn(280.dp.toPx(), 540.dp.toPx())
                        val rightRadius = (size.width * 0.80f).coerceIn(260.dp.toPx(), 500.dp.toPx())

                        drawDitheredRadialGlow(
                            color = tokens.auraLeft,
                            peakAlpha = leftAlpha,
                            centerX = size.width * 0.14f,
                            centerY = 20.dp.toPx(),
                            radius = leftRadius,
                        )
                        drawDitheredRadialGlow(
                            color = tokens.auraRight,
                            peakAlpha = rightAlpha,
                            centerX = size.width * 0.86f,
                            centerY = 44.dp.toPx(),
                            radius = rightRadius,
                        )
                    }
                }
                content()
            }
        }

        AppThemeStyle.MONOLITH -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(tokens.canvas),
            ) {
                if (showAura) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .align(Alignment.TopCenter),
                    ) {
                        val stepPx = 16.dp.toPx()
                        val dotRadiusPx = 0.5.dp.toPx()
                        val baseColor = tokens.fgPrimary
                        var y = stepPx * 0.5f
                        while (y <= size.height) {
                            val fadeStart = size.height * 0.65f
                            val fadeFactor = if (y <= fadeStart) {
                                1f
                            } else {
                                (1f - (y - fadeStart) / (size.height - fadeStart)).coerceIn(0f, 1f)
                            }
                            val dotColor = baseColor.copy(alpha = 0.04f * fadeFactor)
                            var x = stepPx * 0.5f
                            while (x <= size.width) {
                                drawCircle(
                                    color = dotColor,
                                    radius = dotRadiusPx,
                                    center = Offset(x, y),
                                )
                                x += stepPx
                            }
                            y += stepPx
                        }
                    }
                }
                content()
            }
        }
    }
}

@Composable
fun ThemedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MoondropDesign.tokens.card,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    if (style == AppThemeStyle.HYPEROS) {
        val cardColors = MiuixCardDefaults.defaultColors(color = containerColor)
        if (onClick != null) {
            MiuixCard(
                modifier = modifier,
                cornerRadius = tokens.cardRadius,
                insideMargin = contentPadding,
                colors = cardColors,
                pressFeedbackType = PressFeedbackType.Tilt,
                showIndication = true,
                onClick = onClick,
                content = content,
            )
        } else {
            MiuixCard(
                modifier = modifier,
                cornerRadius = tokens.cardRadius,
                insideMargin = contentPadding,
                colors = cardColors,
                content = content,
            )
        }
        return
    }

    val shape = if (style == AppThemeStyle.EXPRESSIVE) {
        MaterialTheme.shapes.extraLarge
    } else {
        RoundedCornerShape(tokens.cardRadius)
    }
    val border = if (tokens.cardBorderWidth > 0.dp) {
        BorderStroke(tokens.cardBorderWidth, tokens.border)
    } else {
        null
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.clip(shape),
            shape = shape,
            color = containerColor,
            border = border,
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    }
}

@Composable
fun ThemedDivider(
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    when (style) {
        AppThemeStyle.MONOLITH -> {
            Canvas(
                modifier = modifier
                    .fillMaxWidth()
                    .height(1.dp),
            ) {
                val y = size.height / 2f
                drawLine(
                    color = tokens.divider,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = size.height,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                )
            }
        }

        AppThemeStyle.HYPEROS -> {
            MiuixHorizontalDivider(
                modifier = modifier,
                thickness = 0.75.dp,
                color = tokens.divider,
            )
        }

        AppThemeStyle.EXPRESSIVE, AppThemeStyle.STUDIO -> {
            HorizontalDivider(
                thickness = if (style == AppThemeStyle.STUDIO) 0.5.dp else 1.dp,
                color = tokens.divider,
                modifier = modifier,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemedSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.primary,
                modifier = modifier.padding(start = 8.dp),
            )
        }

        AppThemeStyle.HYPEROS -> {
            MiuixSmallTitle(
                text = title,
                insideMargin = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 2.dp),
                modifier = modifier,
            )
        }

        AppThemeStyle.STUDIO -> {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                ),
                color = tokens.fgMuted,
                modifier = modifier.padding(start = 10.dp),
            )
        }

        AppThemeStyle.MONOLITH -> {
            Row(
                modifier = modifier.padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(tokens.accent),
                )
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.2.sp,
                    ),
                    color = tokens.fgSecondary,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemedSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            LoadingIndicator(modifier = modifier.size(size))
        }

        AppThemeStyle.HYPEROS -> {
            MiuixInfiniteProgressIndicator(
                modifier = modifier.size(size),
                color = tokens.accent,
                size = size,
            )
        }

        AppThemeStyle.STUDIO -> {
            val reducedMotion = LocalReducedMotion.current
            val startAngle = if (reducedMotion) {
                -90f
            } else {
                val infiniteTransition = rememberInfiniteTransition(label = "studioSpinner")
                val angle by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1100, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "studioSpinnerAngle",
                )
                angle - 90f
            }
            Canvas(modifier = modifier.size(size)) {
                val strokePx = 1.6.dp.toPx().coerceAtMost(this.size.minDimension * 0.22f)
                val inset = strokePx / 2f
                val arcSize = Size(
                    width = (this.size.width - strokePx).coerceAtLeast(1f),
                    height = (this.size.height - strokePx).coerceAtLeast(1f),
                )
                drawArc(
                    color = tokens.border,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx),
                )
                drawArc(
                    color = tokens.accent,
                    startAngle = startAngle,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        AppThemeStyle.MONOLITH -> {
            val reducedMotion = LocalReducedMotion.current
            val leadIndex = if (reducedMotion) {
                0
            } else {
                val infiniteTransition = rememberInfiniteTransition(label = "monolithSpinner")
                val phase by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 8f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 880, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "monolithSpinnerPhase",
                )
                floor(phase).toInt().coerceIn(0, 7)
            }
            Canvas(modifier = modifier.size(size)) {
                val dotCount = 8
                val baseRadius = (this.size.minDimension * 0.105f).coerceAtLeast(1.1.dp.toPx())
                val ringRadius = (this.size.minDimension / 2f - baseRadius * 1.15f).coerceAtLeast(1f)
                for (i in 0 until dotCount) {
                    val stepsBehind = (leadIndex - i + dotCount) % dotCount
                    val angleRad = ((i * (360.0 / dotCount)) - 90.0) * (PI / 180.0)
                    val cx = center.x + (ringRadius * cos(angleRad)).toFloat()
                    val cy = center.y + (ringRadius * sin(angleRad)).toFloat()
                    val dotColor = when (stepsBehind) {
                        0 -> Color(0xFFD71921)
                        1 -> tokens.fgPrimary.copy(alpha = 0.82f)
                        2 -> tokens.fgPrimary.copy(alpha = 0.56f)
                        3 -> tokens.fgPrimary.copy(alpha = 0.34f)
                        4 -> tokens.fgPrimary.copy(alpha = 0.18f)
                        else -> tokens.fgMuted.copy(alpha = 0.20f)
                    }
                    val dotRadius = if (stepsBehind == 0) baseRadius * 1.12f else baseRadius
                    drawCircle(
                        color = dotColor,
                        radius = dotRadius,
                        center = Offset(cx, cy),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemedPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 44.dp,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                shapes = ButtonDefaults.shapes(),
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
                modifier = modifier.defaultMinSize(minHeight = maxOf(height, 48.dp)),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AppThemeStyle.HYPEROS -> {
            val fgColor = if (enabled) tokens.accentOn else tokens.accentOn.copy(alpha = 0.65f)
            val resolvedMinHeight = maxOf(height, 48.dp)
            MiuixButton(
                onClick = onClick,
                modifier = modifier.heightIn(min = resolvedMinHeight),
                enabled = enabled,
                cornerRadius = 16.dp,
                minHeight = resolvedMinHeight,
                colors = MiuixButtonDefaults.buttonColorsPrimary(),
                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = fgColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AppThemeStyle.STUDIO -> {
            val bgColor = if (enabled) tokens.accent else tokens.accent.copy(alpha = 0.36f)
            val fgColor = if (enabled) tokens.accentOn else tokens.accentOn.copy(alpha = 0.65f)
            val btnShape = RoundedCornerShape(12.dp)
            val resolvedMinHeight = maxOf(height, 48.dp)
            Surface(
                onClick = onClick,
                enabled = enabled,
                shape = btnShape,
                color = bgColor,
                border = BorderStroke(
                    width = 0.75.dp,
                    color = tokens.accentBright.copy(alpha = if (enabled) 0.45f else 0.20f),
                ),
                modifier = modifier
                    .heightIn(min = resolvedMinHeight)
                    .clip(btnShape),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = fgColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            val bgColor = if (enabled) tokens.accent else tokens.accent.copy(alpha = 0.36f)
            val fgColor = if (enabled) tokens.accentOn else tokens.accentOn.copy(alpha = 0.65f)
            val btnShape = RoundedCornerShape(10.dp)
            val resolvedMinHeight = maxOf(height, 48.dp)
            Surface(
                onClick = onClick,
                enabled = enabled,
                shape = btnShape,
                color = bgColor,
                modifier = modifier
                    .heightIn(min = resolvedMinHeight)
                    .clip(btnShape),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = fgColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemedSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    loading: Boolean = false,
    height: Dp = 44.dp,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val interactive = enabled && !loading

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            FilledTonalButton(
                onClick = onClick,
                enabled = interactive,
                shapes = ButtonDefaults.shapes(),
                contentPadding = ButtonDefaults.ContentPadding,
                modifier = modifier.defaultMinSize(minHeight = maxOf(height, 48.dp)),
            ) {
                if (loading) {
                    ThemedSpinner(size = 16.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AppThemeStyle.HYPEROS -> {
            val fgColor = if (interactive) tokens.fgPrimary else tokens.fgMuted
            val resolvedMinHeight = maxOf(height, 48.dp)
            MiuixButton(
                onClick = onClick,
                modifier = modifier
                    .heightIn(min = resolvedMinHeight)
                    .alpha(if (enabled) 1f else 0.55f),
                enabled = interactive,
                cornerRadius = 16.dp,
                minHeight = resolvedMinHeight,
                colors = MiuixButtonDefaults.buttonColors(),
                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (loading) {
                    ThemedSpinner(size = 16.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = fgColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AppThemeStyle.STUDIO -> {
            val fgColor = if (interactive) tokens.fgPrimary else tokens.fgMuted
            val btnShape = RoundedCornerShape(12.dp)
            val resolvedMinHeight = maxOf(height, 48.dp)
            Surface(
                onClick = onClick,
                enabled = interactive,
                shape = btnShape,
                color = tokens.cardElevated,
                border = BorderStroke(0.75.dp, tokens.border),
                modifier = modifier
                    .heightIn(min = resolvedMinHeight)
                    .clip(btnShape)
                    .alpha(if (enabled) 1f else 0.55f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (loading) {
                        ThemedSpinner(size = 16.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = fgColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            val fgColor = if (interactive) tokens.fgPrimary else tokens.fgMuted
            val btnShape = RoundedCornerShape(10.dp)
            val resolvedMinHeight = maxOf(height, 48.dp)
            Surface(
                onClick = onClick,
                enabled = interactive,
                shape = btnShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, tokens.border),
                modifier = modifier
                    .heightIn(min = resolvedMinHeight)
                    .clip(btnShape)
                    .alpha(if (enabled) 1f else 0.55f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (loading) {
                        ThemedSpinner(size = 16.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                        ),
                        color = fgColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemedSegmentedOptions(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (options.isEmpty()) return
    val posture = LocalWindowPosture.current
    if (options.size >= 4 && posture.isCompactWidth) {
        val chunkSize = ((options.size + 1) / 2).coerceIn(2, 3)
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            var offset = 0
            options.chunked(chunkSize).forEach { rowOptions ->
                val rowStart = offset
                offset += rowOptions.size
                val rowSelected = if (selectedIndex in rowStart until (rowStart + rowOptions.size)) {
                    selectedIndex - rowStart
                } else {
                    -1
                }
                ThemedSegmentedOptions(
                    options = rowOptions,
                    selectedIndex = rowSelected,
                    onSelect = { localIdx -> onSelect(rowStart + localIdx) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled,
                )
            }
        }
        return
    }
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val haptics = LocalHapticFeedback.current
    val enabledAlpha = if (enabled) 1f else 0.45f

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val rowCount = options.size
            ButtonGroup(
                overflowIndicator = {},
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                options.forEachIndexed { index, label ->
                    val selected = index == selectedIndex
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            val itemShapes = when {
                                rowCount <= 1 -> ToggleButtonDefaults.shapes()
                                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                index == rowCount - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = selected,
                                enabled = enabled,
                                onCheckedChange = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                },
                                shapes = itemShapes,
                                interactionSource = interactionSource,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .animateWidth(interactionSource)
                                    .defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = if (selected) {
                                        MaterialTheme.typography.labelLargeEmphasized
                                    } else {
                                        MaterialTheme.typography.labelLarge
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        menuContent = {},
                    )
                }
            }
        }

        AppThemeStyle.HYPEROS -> {
            if (enabled && selectedIndex in options.indices) {
                MiuixTabRowWithContour(
                    tabs = options,
                    selectedTabIndex = selectedIndex,
                    onTabSelected = { idx ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(idx)
                    },
                    modifier = modifier.fillMaxWidth(),
                    colors = MiuixTabRowDefaults.tabRowColors(
                        backgroundColor = tokens.track,
                        contentColor = tokens.fgSecondary,
                        selectedBackgroundColor = tokens.accent,
                        selectedContentColor = tokens.accentOn,
                    ),
                    height = 44.dp,
                    cornerRadius = 10.dp,
                )
            } else {
                Surface(
                    modifier = modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .alpha(enabledAlpha),
                    shape = miuixShape(10.dp),
                    color = tokens.track,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        options.forEachIndexed { index, label ->
                            val selected = index == selectedIndex
                            val pillShape = miuixShape(7.dp)
                            val pillColor by animateColorAsState(
                                targetValue = if (selected) tokens.accent else Color.Transparent,
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                label = "hyperSegPill_$index",
                            )
                            val textColor by animateColorAsState(
                                targetValue = if (selected) tokens.accentOn else tokens.fgSecondary,
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                label = "hyperSegText_$index",
                            )
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                },
                                enabled = enabled,
                                shape = pillShape,
                                color = pillColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(pillShape),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = textColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AppThemeStyle.STUDIO -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .alpha(enabledAlpha),
                shape = RoundedCornerShape(10.dp),
                color = tokens.track,
                border = BorderStroke(0.75.dp, tokens.border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                ) {
                    options.forEachIndexed { index, label ->
                        val selected = index == selectedIndex
                        val pillShape = RoundedCornerShape(7.5.dp)
                        val pillColor by animateColorAsState(
                            targetValue = if (selected) tokens.accent else Color.Transparent,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "studioSegPill_$index",
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (selected) tokens.accentOn else tokens.fgSecondary,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "studioSegText_$index",
                        )
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            },
                            enabled = enabled,
                            shape = pillShape,
                            color = pillColor,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(pillShape),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = textColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .alpha(enabledAlpha),
                shape = RoundedCornerShape(10.dp),
                color = tokens.track,
                border = BorderStroke(1.dp, tokens.border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                ) {
                    options.forEachIndexed { index, label ->
                        val selected = index == selectedIndex
                        val pillShape = RoundedCornerShape(7.5.dp)
                        val pillColor by animateColorAsState(
                            targetValue = if (selected) tokens.accent else Color.Transparent,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "monoSegPill_$index",
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (selected) tokens.accentOn else tokens.fgSecondary,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "monoSegText_$index",
                        )
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            },
                            enabled = enabled,
                            shape = pillShape,
                            color = pillColor,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(pillShape),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            ) {
                                Text(
                                    text = label.uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        letterSpacing = 0.4.sp,
                                    ),
                                    color = textColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemedSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    valueLabel: ((Float) -> String)? = null,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    if (style == AppThemeStyle.HYPEROS) {
        MiuixSlider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
        )
        return
    }

    if (style == AppThemeStyle.EXPRESSIVE) {
        val sliderColors = SliderDefaults.colors()
        if (valueLabel != null) {
            val interactionSource = remember { MutableInteractionSource() }
            Slider(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                valueRange = valueRange,
                steps = steps,
                onValueChangeFinished = onValueChangeFinished,
                colors = sliderColors,
                interactionSource = interactionSource,
                thumb = {
                    Label(
                        label = {
                            PlainTooltip {
                                Text(valueLabel(value))
                            }
                        },
                        interactionSource = interactionSource,
                    ) {
                        SliderDefaults.Thumb(
                            interactionSource = interactionSource,
                            colors = sliderColors,
                            enabled = enabled,
                        )
                    }
                },
            )
        } else {
            Slider(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                valueRange = valueRange,
                steps = steps,
                onValueChangeFinished = onValueChangeFinished,
                colors = sliderColors,
            )
        }
        return
    }

    val haptics = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)

    val start = valueRange.start
    val end = valueRange.endInclusive
    val minVal = minOf(start, end)
    val maxVal = maxOf(start, end)
    val span = end - start
    val fraction = if (span != 0f) {
        ((value.coerceIn(minVal, maxVal) - start) / span).coerceIn(0f, 1f)
    } else {
        0f
    }

    val thumbWidthDp = if (style == AppThemeStyle.STUDIO) 10.dp else 12.dp
    val thumbHeightDp = if (style == AppThemeStyle.STUDIO) 22.dp else 20.dp
    val thumbWidthPx = with(density) { thumbWidthDp.toPx() }

    fun quantizeFromX(x: Float, totalWidth: Float): Float {
        val usable = (totalWidth - thumbWidthPx).coerceAtLeast(1f)
        val raw = ((x - thumbWidthPx / 2f) / usable).coerceIn(0f, 1f)
        val logical = if (isRtl) 1f - raw else raw
        val snapped = if (steps > 0) {
            val intervals = steps + 1
            (logical * intervals).roundToInt().toFloat() / intervals
        } else {
            logical
        }
        return (start + snapped * span).coerceIn(minVal, maxVal)
    }

    fun stepBucketFor(v: Float): Int {
        if (steps <= 0 || span == 0f) return -1
        val norm = ((v - start) / span).coerceIn(0f, 1f)
        return (norm * (steps + 1)).roundToInt()
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.coerceIn(minVal, maxVal),
                    range = minVal..maxVal,
                    steps = steps,
                )
                if (enabled) {
                    setProgress { target ->
                        val clamped = target.coerceIn(minVal, maxVal)
                        currentOnValueChange(clamped)
                        currentOnValueChangeFinished?.invoke()
                        true
                    }
                }
            }
            .pointerInput(enabled, valueRange, steps, isRtl) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val nextVal = quantizeFromX(offset.x, size.width.toFloat())
                    currentOnValueChange(nextVal)
                    if (steps > 0) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentOnValueChangeFinished?.invoke()
                }
            }
            .pointerInput(enabled, valueRange, steps, isRtl) {
                if (!enabled) return@pointerInput
                var lastEmitted = value
                var lastBucket = stepBucketFor(value)
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val nextVal = quantizeFromX(offset.x, size.width.toFloat())
                        lastEmitted = nextVal
                        lastBucket = stepBucketFor(nextVal)
                        currentOnValueChange(nextVal)
                        if (steps > 0) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        currentOnValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        currentOnValueChangeFinished?.invoke()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val nextVal = quantizeFromX(change.position.x, size.width.toFloat())
                        val nextBucket = stepBucketFor(nextVal)
                        if (nextVal != lastEmitted) {
                            lastEmitted = nextVal
                            currentOnValueChange(nextVal)
                            if (steps > 0 && nextBucket != lastBucket) {
                                lastBucket = nextBucket
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    },
                )
            },
    ) {
        val cy = size.height / 2f
        val thumbW = thumbWidthDp.toPx()
        val thumbH = thumbHeightDp.toPx()
        val thumbHalfW = thumbW / 2f
        val trackLeft = thumbHalfW
        val trackRight = (size.width - thumbHalfW).coerceAtLeast(trackLeft + 1f)
        val trackW = trackRight - trackLeft
        val visualFrac = if (isRtl) 1f - fraction else fraction
        val thumbCenterX = trackLeft + visualFrac * trackW
        val activeLeft = if (isRtl) thumbCenterX else trackLeft
        val activeW = if (isRtl) (trackRight - thumbCenterX) else (thumbCenterX - trackLeft)

        if (style == AppThemeStyle.STUDIO) {
            val trackH = 4.dp.toPx()
            val trackTop = cy - trackH / 2f
            val trackCorner = CornerRadius(2.dp.toPx(), 2.dp.toPx())

            drawRoundRect(
                color = tokens.track,
                topLeft = Offset(trackLeft, trackTop),
                size = Size(trackW, trackH),
                cornerRadius = trackCorner,
            )
            drawRoundRect(
                color = tokens.border,
                topLeft = Offset(trackLeft, trackTop),
                size = Size(trackW, trackH),
                cornerRadius = trackCorner,
                style = Stroke(width = 0.5.dp.toPx()),
            )
            if (activeW > 0.5f) {
                drawRoundRect(
                    color = tokens.accent,
                    topLeft = Offset(activeLeft, trackTop),
                    size = Size(activeW, trackH),
                    cornerRadius = trackCorner,
                )
            }
            if (steps in 1..20) {
                val tickRadius = 0.9.dp.toPx()
                for (i in 1..steps) {
                    val tickFrac = i.toFloat() / (steps + 1)
                    val tx = trackLeft + (if (isRtl) 1f - tickFrac else tickFrac) * trackW
                    drawCircle(
                        color = tokens.fgMuted.copy(alpha = 0.45f),
                        radius = tickRadius,
                        center = Offset(tx, cy),
                    )
                }
            }

            val thumbLeft = thumbCenterX - thumbHalfW
            val thumbTop = cy - thumbH / 2f
            val thumbCorner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            val thumbFill = if (tokens.isDark) Color.White else Color(0xFFF6F7FA)
            drawRoundRect(
                color = thumbFill,
                topLeft = Offset(thumbLeft, thumbTop),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
            )
            drawRoundRect(
                color = if (tokens.isDark) Color(0x38000000) else tokens.border,
                topLeft = Offset(thumbLeft, thumbTop),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
                style = Stroke(width = 0.75.dp.toPx()),
            )
            val grooveInset = 4.dp.toPx()
            drawLine(
                color = tokens.fgMuted.copy(alpha = 0.58f),
                start = Offset(thumbCenterX, thumbTop + grooveInset),
                end = Offset(thumbCenterX, thumbTop + thumbH - grooveInset),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        } else {
            val trackH = 2.dp.toPx()
            val trackTop = cy - trackH / 2f
            drawRect(
                color = tokens.divider,
                topLeft = Offset(trackLeft, trackTop),
                size = Size(trackW, trackH),
            )

            val tickStroke = 1.dp.toPx()
            val tickHalfH = 3.dp.toPx()
            if (steps in 1..20) {
                for (i in 0..(steps + 1)) {
                    val tickFrac = i.toFloat() / (steps + 1)
                    val tx = trackLeft + (if (isRtl) 1f - tickFrac else tickFrac) * trackW
                    drawLine(
                        color = tokens.fgMuted.copy(alpha = 0.48f),
                        start = Offset(tx, cy - tickHalfH),
                        end = Offset(tx, cy + tickHalfH),
                        strokeWidth = tickStroke,
                    )
                }
            } else {
                for (tickFrac in listOf(0f, 0.25f, 0.5f, 0.75f, 1f)) {
                    val tx = trackLeft + tickFrac * trackW
                    drawLine(
                        color = tokens.fgMuted.copy(alpha = 0.36f),
                        start = Offset(tx, cy - tickHalfH),
                        end = Offset(tx, cy + tickHalfH),
                        strokeWidth = tickStroke,
                    )
                }
            }

            val activeH = 3.dp.toPx()
            val activeTop = cy - activeH / 2f
            if (activeW > 0.5f) {
                drawRect(
                    color = tokens.accent,
                    topLeft = Offset(activeLeft, activeTop),
                    size = Size(activeW, activeH),
                )
            }

            val thumbLeft = thumbCenterX - thumbHalfW
            val thumbTop = cy - thumbH / 2f
            val thumbCorner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            drawRoundRect(
                color = tokens.fgPrimary,
                topLeft = Offset(thumbLeft, thumbTop),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
            )
            drawRoundRect(
                color = tokens.border,
                topLeft = Offset(thumbLeft, thumbTop),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
                style = Stroke(width = 1.dp.toPx()),
            )
            val slitInset = 4.dp.toPx()
            drawLine(
                color = tokens.accent,
                start = Offset(thumbCenterX, thumbTop + slitInset),
                end = Offset(thumbCenterX, thumbTop + thumbH - slitInset),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Butt,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemedSubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val topBarColors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            )
            val navIcon: @Composable () -> Unit = {
                FilledTonalIconButton(
                    onClick = onBack,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            }
            if (!subtitle.isNullOrBlank()) {
                TopAppBar(
                    title = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    subtitle = {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = modifier,
                    navigationIcon = navIcon,
                    actions = { trailingContent?.invoke() },
                    windowInsets = WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal),
                    colors = topBarColors,
                    scrollBehavior = scrollBehavior,
                )
            } else {
                TopAppBar(
                    title = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = modifier,
                    navigationIcon = navIcon,
                    actions = { trailingContent?.invoke() },
                    windowInsets = WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal),
                    colors = topBarColors,
                    scrollBehavior = scrollBehavior,
                )
            }
        }

        AppThemeStyle.HYPEROS -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .background(tokens.canvas)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
            ) {
                MiuixSmallTopAppBar(
                    title = title,
                    color = tokens.canvas,
                    titleColor = tokens.fgPrimary,
                    defaultWindowInsetsPadding = false,
                    navigationIcon = {
                        MiuixIconButton(
                            onClick = onBack,
                            modifier = Modifier.padding(start = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = tokens.fgPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                    actions = {
                        if (trailingContent != null) {
                            Box(
                                modifier = Modifier.padding(end = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                trailingContent()
                            }
                        }
                    },
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MiuixTheme.textStyles.footnote1,
                        color = tokens.fgMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 8.dp),
                    )
                }
            }
        }

        AppThemeStyle.STUDIO -> {
            Column(modifier = modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        .defaultMinSize(minHeight = 48.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    val backShape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(48.dp)
                            .clip(backShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(backShape)
                                .background(tokens.glass)
                                .border(0.5.dp, tokens.border, backShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = tokens.fgPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.fgPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                ),
                                color = tokens.fgMuted,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (trailingContent != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            trailingContent()
                        }
                    }
                }
                ThemedDivider()
            }
        }

        AppThemeStyle.MONOLITH -> {
            Column(modifier = modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val backShape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(backShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(backShape)
                                .border(1.dp, tokens.border, backShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = tokens.fgPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title.uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = DotoDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = tokens.fgPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    letterSpacing = 0.3.sp,
                                ),
                                color = tokens.fgMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (trailingContent != null) {
                        trailingContent()
                    }
                }
                ThemedDivider()
            }
        }
    }
}

@Composable
fun ThemedBatteryIcon(
    percent: Int?,
    modifier: Modifier = Modifier,
    width: Dp = 22.dp,
    height: Dp = 11.dp,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val clamped = percent?.coerceIn(0, 100)
    val fillColor = when {
        clamped == null -> Color.Transparent
        clamped >= 40 -> tokens.batteryGood
        clamped >= 20 -> tokens.batteryWarn
        else -> tokens.batteryLow
    }
    val outlineColor = if (clamped == null) {
        tokens.fgMuted.copy(alpha = 0.55f)
    } else {
        tokens.fgSecondary.copy(alpha = 0.72f)
    }

    Canvas(
        modifier = modifier.size(width = width, height = height),
    ) {
        val strokePx = 1.15.dp.toPx()
        val nubWidth = 1.8.dp.toPx()
        val nubGap = 1.dp.toPx()
        val bodyWidth = (size.width - nubWidth - nubGap).coerceAtLeast(4f)
        val bodyHeight = size.height
        val cornerPx = (if (style == AppThemeStyle.MONOLITH) 1.8.dp else 2.8.dp).toPx()

        // Outer battery shell
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(strokePx / 2f, strokePx / 2f),
            size = Size(bodyWidth - strokePx, bodyHeight - strokePx),
            cornerRadius = CornerRadius(cornerPx, cornerPx),
            style = Stroke(width = strokePx),
        )

        // Terminal nub on right
        val nubHeight = bodyHeight * 0.44f
        val nubTop = (bodyHeight - nubHeight) / 2f
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(bodyWidth + nubGap, nubTop),
            size = Size(nubWidth, nubHeight),
            cornerRadius = CornerRadius(nubWidth * 0.45f, nubWidth * 0.45f),
        )

        // Smooth level fill
        if (clamped != null && clamped > 0) {
            val inset = strokePx + 1.1.dp.toPx()
            val maxFillW = (bodyWidth - inset * 2f).coerceAtLeast(0f)
            val fillH = (bodyHeight - inset * 2f).coerceAtLeast(0f)
            val fillW = (maxFillW * (clamped / 100f)).coerceAtLeast(1.5.dp.toPx().coerceAtMost(maxFillW))
            val innerCorner = (cornerPx - inset * 0.6f).coerceAtLeast(0.8f)
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(inset, inset),
                size = Size(fillW, fillH),
                cornerRadius = CornerRadius(innerCorner, innerCorner),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemedHeroBatteryStrip(
    items: List<Triple<String, String, Int?>>,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    chargingBadges: Set<String> = emptySet(),
) {
    if (items.isEmpty()) return
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (posture.isCompactWidth) 10.dp else 18.dp, horizontalAlignment),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (badgeLetter, _, percent) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when (style) {
                    AppThemeStyle.EXPRESSIVE -> {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(MaterialShapes.Cookie4Sided.toShape())
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = badgeLetter,
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                            )
                        }
                    }

                    AppThemeStyle.HYPEROS -> {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(miuixShape(6.dp))
                                .background(tokens.accentFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = badgeLetter,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                ),
                                color = tokens.accent,
                                maxLines = 1,
                            )
                        }
                    }

                    AppThemeStyle.STUDIO -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tokens.track,
                            border = BorderStroke(0.5.dp, tokens.border),
                            modifier = Modifier.size(19.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = badgeLetter,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                    ),
                                    color = tokens.fgSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    AppThemeStyle.MONOLITH -> {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, tokens.border),
                            modifier = Modifier.size(19.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = badgeLetter.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                    color = tokens.fgPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                ThemedBatteryIcon(percent = percent)

                val isSideOffline = percent == null && (badgeLetter == "L" || badgeLetter == "R" || badgeLetter == "C")
                val bolt = if (percent != null && badgeLetter in chargingBadges) "⚡" else ""
                Text(
                    text = percent?.let { "$it%$bolt" } ?: if (isSideOffline) stringResource(R.string.battery_offline) else "--",
                    style = when (style) {
                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        )
                        AppThemeStyle.HYPEROS -> MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        )
                        AppThemeStyle.STUDIO -> MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                        )
                        AppThemeStyle.MONOLITH -> MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    color = if (percent != null) tokens.fgPrimary else tokens.fgMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ThemedHomeEqPreview(
    profile: PeEqCodec.Profile,
    originalCurve: MeasuredCurve? = null,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val hasMeasured = originalCurve != null
    val minDb = if (hasMeasured) -27f else -12f
    val maxDb = if (hasMeasured) 18f else 12f

    val samples = remember(profile, originalCurve) {
        val count = 96
        FloatArray(count) { i ->
            val t = i / (count - 1).toDouble()
            val hz = 20.0 * 1000.0.pow(t)
            val base = originalCurve?.splAt(hz) ?: 0.0
            (base + PeEqCodec.magnitudeDb(profile, hz)).toFloat().coerceIn(minDb, maxDb)
        }
    }

    val bandPoints = remember(profile, originalCurve) {
        profile.bands.map { band ->
            val hz = band.freq.coerceIn(20, 20000).toDouble()
            val xNorm = (log10(hz / 20.0) / 3.0)
                .toFloat()
                .coerceIn(0f, 1f)
            val base = originalCurve?.splAt(hz) ?: 0.0
            val db = (base + PeEqCodec.magnitudeDb(profile, hz))
                .toFloat()
                .coerceIn(minDb, maxDb)
            xNorm to db
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp),
    ) {
        val padY = 6.dp.toPx()
        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
        val dbSpan = (maxDb - minDb).coerceAtLeast(1f)

        fun dbToY(db: Float): Float =
            padY + (1f - (db - minDb) / dbSpan) * usableH

        val yZero = dbToY(0f)

        val curvePath = Path()
        val fillPath = Path()
        val n = samples.size
        if (n >= 2) {
            val firstY = dbToY(samples[0])
            curvePath.moveTo(0f, firstY)
            fillPath.moveTo(0f, size.height)
            fillPath.lineTo(0f, firstY)

            for (i in 1 until n) {
                val xPrev = ((i - 1).toFloat() / (n - 1)) * size.width
                val yPrev = dbToY(samples[i - 1])
                val xCur = (i.toFloat() / (n - 1)) * size.width
                val yCur = dbToY(samples[i])
                val midX = (xPrev + xCur) * 0.5f
                val midY = (yPrev + yCur) * 0.5f
                curvePath.quadraticTo(xPrev, yPrev, midX, midY)
                fillPath.quadraticTo(xPrev, yPrev, midX, midY)
            }
            val lastY = dbToY(samples[n - 1])
            curvePath.lineTo(size.width, lastY)
            fillPath.lineTo(size.width, lastY)
            fillPath.lineTo(size.width, size.height)
            fillPath.close()
        }

        when (style) {
            AppThemeStyle.STUDIO -> {
                val hairlineWidth = 0.75.dp.toPx()
                val gridColor = tokens.divider
                for (frac in listOf(0.2f, 0.4f, 0.6f, 0.8f)) {
                    val gx = size.width * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(gx, 0f),
                        end = Offset(gx, size.height),
                        strokeWidth = hairlineWidth,
                    )
                }
                drawLine(
                    color = gridColor.copy(alpha = (gridColor.alpha * 1.15f).coerceAtMost(1f)),
                    start = Offset(0f, yZero),
                    end = Offset(size.width, yZero),
                    strokeWidth = hairlineWidth,
                )

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to tokens.eqCurveStart.copy(alpha = 0.24f),
                            0.65f to tokens.eqCurveEnd.copy(alpha = 0.08f),
                            1.0f to Color.Transparent,
                        ),
                    ),
                )

                val curveBrush = Brush.horizontalGradient(
                    colors = listOf(tokens.eqCurveStart, tokens.eqCurveEnd),
                )
                // Soft atmospheric outer glow
                drawPath(
                    path = curvePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            tokens.eqCurveStart.copy(alpha = 0.26f),
                            tokens.eqCurveEnd.copy(alpha = 0.26f),
                        ),
                    ),
                    style = Stroke(
                        width = 6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                // Main glowing curve
                drawPath(
                    path = curvePath,
                    brush = curveBrush,
                    style = Stroke(
                        width = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }

            AppThemeStyle.MONOLITH -> {
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f)
                val gridStroke = 0.9.dp.toPx()
                for (frac in listOf(0.2f, 0.4f, 0.6f, 0.8f)) {
                    val gx = size.width * frac
                    drawLine(
                        color = tokens.divider,
                        start = Offset(gx, 0f),
                        end = Offset(gx, size.height),
                        strokeWidth = gridStroke,
                        pathEffect = dashEffect,
                    )
                }
                drawLine(
                    color = tokens.divider,
                    start = Offset(0f, yZero),
                    end = Offset(size.width, yZero),
                    strokeWidth = gridStroke,
                    pathEffect = dashEffect,
                )

                // Crisp crimson technical stroke
                drawPath(
                    path = curvePath,
                    color = Color(0xFFD71921),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                // Sharp band nodes
                val outerR = 3.5.dp.toPx()
                val innerR = 2.2.dp.toPx()
                bandPoints.forEach { (xNorm, db) ->
                    val center = Offset(xNorm * size.width, dbToY(db))
                    drawCircle(
                        color = tokens.card,
                        radius = outerR,
                        center = center,
                    )
                    drawCircle(
                        color = Color(0xFFD71921),
                        radius = innerR,
                        center = center,
                    )
                }
            }

            AppThemeStyle.EXPRESSIVE -> {
                drawLine(
                    color = tokens.divider,
                    start = Offset(0f, yZero),
                    end = Offset(size.width, yZero),
                    strokeWidth = 0.8.dp.toPx(),
                )
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            tokens.eqCurveStart.copy(alpha = 0.22f),
                            Color.Transparent,
                        ),
                    ),
                )
                drawPath(
                    path = curvePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(tokens.eqCurveStart, tokens.eqCurveEnd),
                    ),
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }

            AppThemeStyle.HYPEROS -> {
                val hairlineWidth = 0.75.dp.toPx()
                val gridColor = tokens.divider.copy(alpha = 0.72f)
                for (frac in listOf(0.2f, 0.4f, 0.6f, 0.8f)) {
                    val gx = size.width * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(gx, 0f),
                        end = Offset(gx, size.height),
                        strokeWidth = hairlineWidth,
                    )
                }
                drawLine(
                    color = tokens.divider,
                    start = Offset(0f, yZero),
                    end = Offset(size.width, yZero),
                    strokeWidth = hairlineWidth,
                )

                val curveStart = tokens.eqCurveStart
                val curveEnd = tokens.eqCurveEnd

                // Soft electric-blue glow fill
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to curveStart.copy(alpha = 0.24f),
                            0.65f to curveEnd.copy(alpha = 0.08f),
                            1.0f to Color.Transparent,
                        ),
                    ),
                )
                // Soft outer blue halo
                drawPath(
                    path = curvePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            curveStart.copy(alpha = 0.22f),
                            curveEnd.copy(alpha = 0.22f),
                        ),
                    ),
                    style = Stroke(
                        width = 5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                // Smooth electric blue gradient curve
                drawPath(
                    path = curvePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(curveStart, curveEnd),
                    ),
                    style = Stroke(
                        width = 2.3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

// ============================================================================
// Multi-theme Adaptive Core Components
// ============================================================================

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectionStatusPill(
    isConnecting: Boolean,
    isConnected: Boolean,
    subtitle: String? = null,
    disconnectedLabel: String? = null,
    connectingLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val statusText = when {
        isConnecting -> connectingLabel ?: stringResource(R.string.status_connecting)
        isConnected -> subtitle ?: stringResource(R.string.status_connected)
        else -> disconnectedLabel ?: stringResource(R.string.status_disconnected)
    }

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val containerColor by animateColorAsState(
                targetValue = when {
                    isConnecting -> MaterialTheme.colorScheme.secondaryContainer
                    isConnected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                },
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "pillContainer",
            )
            val contentColor by animateColorAsState(
                targetValue = when {
                    isConnecting -> MaterialTheme.colorScheme.onSecondaryContainer
                    isConnected -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "pillContent",
            )

            Surface(
                modifier = modifier,
                shape = CircleShape,
                color = containerColor,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isConnecting) {
                        LoadingIndicator(modifier = Modifier.size(16.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isConnected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.outline,
                                ),
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                    )
                }
            }
        }

        AppThemeStyle.HYPEROS -> {
            val connectedInk = if (tokens.isDark) tokens.batteryGood else Color(0xFF157A34)
            val containerColor by animateColorAsState(
                targetValue = when {
                    isConnecting -> tokens.accentFill
                    isConnected -> connectedInk.copy(alpha = if (tokens.isDark) 0.18f else 0.13f)
                    else -> tokens.track
                },
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "hyperPillContainer",
            )
            val contentColor by animateColorAsState(
                targetValue = when {
                    isConnecting -> tokens.accent
                    isConnected -> connectedInk
                    else -> tokens.fgMuted
                },
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "hyperPillContent",
            )

            Surface(
                modifier = modifier,
                shape = miuixShape(10.dp),
                color = containerColor,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (isConnecting) {
                        ThemedSpinner(size = 13.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(contentColor),
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        AppThemeStyle.STUDIO -> {
            val dotColor by animateColorAsState(
                targetValue = if (isConnected) tokens.batteryGood else tokens.fgMuted,
                animationSpec = tween(160),
                label = "studioStatusDot",
            )
            Row(
                modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (isConnecting) {
                    ThemedSpinner(size = 13.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = if (isConnected) tokens.fgSecondary else tokens.fgMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AppThemeStyle.MONOLITH -> {
            val reducedMotion = LocalReducedMotion.current
            val pulseAlpha = if (isConnected && !isConnecting && !reducedMotion) {
                val transition = rememberInfiniteTransition(label = "monolithStatusPulse")
                val animated by transition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 0.45f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1200),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "monolithDotAlpha",
                )
                animated
            } else {
                1f
            }

            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(8.dp),
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isConnected) tokens.border else tokens.divider,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (isConnecting) {
                        ThemedSpinner(size = 13.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isConnected) tokens.accent.copy(alpha = pulseAlpha)
                                    else tokens.fgMuted.copy(alpha = 0.6f),
                                ),
                        )
                    }
                    Text(
                        text = statusText.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                        ),
                        color = if (isConnected) tokens.fgPrimary else tokens.fgMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private data class HeroArtSnapshot(
    val deviceName: String,
    val bitmap: Bitmap?,
    val caseBitmap: Bitmap?,
    @DrawableRes val fallbackRes: Int,
    val earbudColorCode: Int? = null,
)

fun isMoondropDotsModel(deviceName: String): Boolean =
    deviceName.contains("dots", ignoreCase = true)

/**
 * Maps Moondrop GAIA `GET_EARBUD_COLOR` (`0x00` cmd `0x12`) codes (`0xF0..0xF5` or `0..5`)
 * and user-selected colorway finishes (e.g. MOONDROP Dots Pink/White/Black) to a studio-accurate
 * [ColorFilter] over the base CDN artwork.
 */
fun earbudColorFilterFor(
    deviceName: String,
    colorCode: Int?,
    dotsColorway: Int = com.reiux.moonpair.prefs.AppPreferences.settings.value.dotsColorway,
): ColorFilter? {
    if (isMoondropDotsModel(deviceName)) {
        // MOONDROP Dots base CDN artwork is Pink.
        // If real hardware reported a color byte via F_BASIC 0x00 cmd 0x12, follow hardware directly;
        // otherwise fall back to the user's manual selection (0 = Pink, 1 = White, 2 = Black).
        val hw = when (colorCode) {
            null -> null
            in 0xF0..0xF5 -> colorCode
            in 0..5 -> 0xF0 + colorCode
            else -> null
        }
        val resolvedMode = if (hw != null) {
            when (hw) {
                0xF4, 0xF1 -> 1 // White / Light Grey
                0xF5 -> 2       // Black / Graphite
                else -> 0       // Pink (0xF0 etc.)
            }
        } else {
            dotsColorway.coerceIn(0, 2)
        }
        return when (resolvedMode) {
            1 -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.18f, 0.72f, 0.56f, 0f, 4f,
                        -0.18f, 0.73f, 0.56f, 0f, 4f,
                        -0.18f, 0.70f, 0.55f, 0f, 3f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            2 -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.14f, 0.36f, 0.26f, 0f, -20f,
                        -0.14f, 0.36f, 0.26f, 0f, -19f,
                        -0.14f, 0.36f, 0.27f, 0f, -18f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            else -> null
        }
    }
    if (!deviceName.contains("pudding", ignoreCase = true)) return null
    val normalized = when (colorCode) {
        null -> return null
        in 0xF0..0xF5 -> colorCode
        in 0..5 -> 0xF0 + colorCode
        else -> return null
    }
    // Helper for MOONDROP Pudding chroma-selective recoloring:
    // c = 0.5*R + 0.5*G - B is 0 on neutral white/grey (clear acrylic lid & translucent
    // silicone eartips stay 100% untouched!) and strongly positive on the yellow shell.
    fun puddingChromaMatrix(kR: Float, kG: Float, kB: Float): ColorFilter = ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1f + 0.5f * kR, 0.5f * kR, -kR, 0f, 0f,
                0.5f * kG, 1f + 0.5f * kG, -kG, 0f, 0f,
                0.5f * kB, 0.5f * kB, 1f - kB, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )

    return when (normalized) {
        // ColorF3Coffee: warm creamy cocoa-coffee brown (#A69386)
        0xF3 -> puddingChromaMatrix(kR = -0.62f, kG = -0.38f, kB = 0.26f)
        // ColorF4Grey: exact warm stone-grey colorway (#B8B6AE, zero pink/green cast)
        0xF4 -> {
            val m = ColorMatrix().apply { setToSaturation(0.10f) }
            val tint = ColorMatrix(
                floatArrayOf(
                    0.94f, 0f, 0f, 0f, 0f,
                    0f, 0.93f, 0f, 0f, 0f,
                    0f, 0f, 0.90f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            m.timesAssign(tint)
            ColorFilter.colorMatrix(m)
        }
        // ColorF5Black: eyedropper-matched cool matte obsidian-slate (#2B3038) from official
        // MOONDROP Pudding Black render — preserves ribbed faceplate & 3D contours on dark/light
        // themes while keeping the clear acrylic lid and translucent white eartips untouched.
        0xF5 -> puddingChromaMatrix(kR = -2.14f, kG = -1.52f, kB = -0.66f)
        // ColorF2Yellow (default studio render)
        else -> null
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EarbudProductHero(
    deviceName: String,
    isConnecting: Boolean,
    isConnected: Boolean,
    @DrawableRes fallbackRes: Int = R.drawable.ic_earbud_fallback,
    imageHeight: Dp = 124.dp,
    maxWidthFraction: Float = 0.62f,
    slideDirection: Int = 1,
    showCaseArtwork: Boolean = false,
    earbudColorCode: Int? = null,
    leftOnline: Boolean = true,
    rightOnline: Boolean = true,
    onEarbudTap: ((isLeft: Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val context = LocalContext.current
    val artVersion by DeviceArtworkCache.version.collectAsState()
    val appSettings by com.reiux.moonpair.prefs.AppPreferences.settings.collectAsState()
    val useSt2Black = appSettings.spaceTravel2Black && DeviceArtworkCache.isStandardSpaceTravel2(deviceName)
    val useSt1White = appSettings.spaceTravel1White && DeviceArtworkCache.isStandardSpaceTravel1(deviceName)
    val useMocaGrey = appSettings.mocaGrey && DeviceArtworkCache.isStandardMoca(deviceName)
    val useEdgeGrey = appSettings.edgeGrey && DeviceArtworkCache.isStandardEdge(deviceName)
    val useSingerWhite = appSettings.singerWhite && DeviceArtworkCache.isStandardSinger(deviceName)
    val edge2Mode = if (DeviceArtworkCache.isEdge2(deviceName)) appSettings.edge2Colorway else 0
    val pillMode = if (DeviceArtworkCache.isStandardPill(deviceName)) appSettings.pillColorway else 0
    val useNekoBlack = appSettings.nekocakeBlack && DeviceArtworkCache.isStandardNekocake(deviceName)
    val cachedBitmap = remember(deviceName, artVersion, useSt2Black, useSt1White, useMocaGrey, useEdgeGrey, useSingerWhite, edge2Mode, pillMode, useNekoBlack) {
        val raw = DeviceArtworkCache.getCachedBitmap(context, deviceName)
        when {
            raw != null && useSt2Black -> DeviceArtworkCache.getSpaceTravel2BlackBitmap(raw, isSingleEarbud = false)
            raw != null && useSt1White -> DeviceArtworkCache.getSpaceTravel1WhiteBitmap(raw)
            raw != null && useMocaGrey -> DeviceArtworkCache.getMocaGreyBitmap(raw)
            raw != null && useEdgeGrey -> DeviceArtworkCache.getEdgeGreyBitmap(raw)
            raw != null && useSingerWhite -> DeviceArtworkCache.getSingerWhiteBitmap(raw)
            raw != null && edge2Mode != 0 -> DeviceArtworkCache.getEdge2ColorwayBitmap(raw, edge2Mode)
            raw != null && pillMode != 0 -> DeviceArtworkCache.getPillColorwayBitmap(raw, pillMode)
            raw != null && useNekoBlack -> DeviceArtworkCache.getNekocakeBlackBitmap(raw)
            else -> raw
        }
    }
    val cachedCaseBitmap = remember(deviceName, showCaseArtwork, artVersion) {
        if (showCaseArtwork) DeviceArtworkCache.getCachedCaseBitmap(context, deviceName) else null
    }
    val singleSideOffline = !leftOnline || !rightOnline
    val cachedLeftBitmap = remember(deviceName, singleSideOffline, artVersion, useSt2Black, useSt1White, pillMode, useNekoBlack) {
        val raw = if (singleSideOffline) DeviceArtworkCache.getCachedLeftEarbudBitmap(context, deviceName) else null
        when {
            raw != null && useSt2Black -> DeviceArtworkCache.getSpaceTravel2BlackBitmap(raw, isSingleEarbud = true)
            raw != null && useSt1White -> DeviceArtworkCache.getSpaceTravel1WhiteBitmap(raw)
            raw != null && pillMode != 0 -> DeviceArtworkCache.getPillColorwayBitmap(raw, pillMode)
            raw != null && useNekoBlack -> DeviceArtworkCache.getNekocakeBlackBitmap(raw)
            else -> raw
        }
    }
    val cachedRightBitmap = remember(deviceName, singleSideOffline, artVersion, useSt2Black, useSt1White, pillMode, useNekoBlack) {
        val raw = if (singleSideOffline) DeviceArtworkCache.getCachedRightEarbudBitmap(context, deviceName) else null
        when {
            raw != null && useSt2Black -> DeviceArtworkCache.getSpaceTravel2BlackBitmap(raw, isSingleEarbud = true)
            raw != null && useSt1White -> DeviceArtworkCache.getSpaceTravel1WhiteBitmap(raw)
            raw != null && pillMode != 0 -> DeviceArtworkCache.getPillColorwayBitmap(raw, pillMode)
            raw != null && useNekoBlack -> DeviceArtworkCache.getNekocakeBlackBitmap(raw)
            else -> raw
        }
    }

    // Avoid flashing placeholder on split-second loads: only show fallback if uncached after 220ms
    var allowFallback by remember(deviceName) { mutableStateOf(false) }
    LaunchedEffect(deviceName, showCaseArtwork, singleSideOffline) {
        allowFallback = false
        DeviceArtworkCache.ensureArtworkLoaded(context, deviceName)
        if (showCaseArtwork) {
            DeviceArtworkCache.ensureCaseArtworkLoaded(context, deviceName)
        }
        if (singleSideOffline) {
            DeviceArtworkCache.ensureSideEarbudArtworksLoaded(context, deviceName)
        }
        delay(220L)
        allowFallback = true
    }

    val offlineDarkFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(0.18f)
                val dark = ColorMatrix(
                    floatArrayOf(
                        0.42f, 0f, 0f, 0f, 0f,
                        0f, 0.42f, 0f, 0f, 0f,
                        0f, 0f, 0.42f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                timesAssign(dark)
            },
        )
    }
    val effectsSpec = if (style == AppThemeStyle.EXPRESSIVE) {
        MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    } else {
        tween(160)
    }
    val spatialSpec = if (style == AppThemeStyle.EXPRESSIVE) {
        MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    } else {
        spring(dampingRatio = 0.82f, stiffness = 480f)
    }
    val leftSideAlpha by animateFloatAsState(
        targetValue = if (leftOnline) 1f else 0.30f,
        animationSpec = effectsSpec,
        label = "heroLeftAlpha",
    )
    val rightSideAlpha by animateFloatAsState(
        targetValue = if (rightOnline) 1f else 0.30f,
        animationSpec = effectsSpec,
        label = "heroRightAlpha",
    )
    val leftSideScale by animateFloatAsState(
        targetValue = if (leftOnline) 1f else 0.88f,
        animationSpec = spatialSpec,
        label = "heroLeftScale",
    )
    val rightSideScale by animateFloatAsState(
        targetValue = if (rightOnline) 1f else 0.88f,
        animationSpec = spatialSpec,
        label = "heroRightScale",
    )

    val scale by animateFloatAsState(
        targetValue = if (isConnected) 1f else 0.94f,
        animationSpec = spatialSpec,
        label = "heroScale",
    )
    val imageAlpha by animateFloatAsState(
        targetValue = if (isConnected || isConnecting) 1f else 0.72f,
        animationSpec = effectsSpec,
        label = "heroAlpha",
    )

    // Snapshot bundles deviceName + bitmap + caseBitmap + fallbackRes together so exiting Echo-A
    // keeps ic_echo_a instead of flashing the fallback indicator during crossfade
    val snapshot = remember(deviceName, cachedBitmap, cachedCaseBitmap, fallbackRes, earbudColorCode) {
        HeroArtSnapshot(deviceName, cachedBitmap, cachedCaseBitmap, fallbackRes, earbudColorCode)
    }

    val motion = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.motionScheme else null
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(imageHeight),
        contentAlignment = Alignment.Center,
    ) {
        if (style == AppThemeStyle.STUDIO) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                drawDitheredRadialGlow(
                    color = tokens.accent,
                    peakAlpha = if (tokens.isDark) 0.12f else 0.09f,
                    centerX = center.x,
                    centerY = center.y,
                    radius = size.minDimension * 0.50f,
                )
            }
        }

        AnimatedContent(
            targetState = snapshot,
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
            transitionSpec = {
                val enterFade = if (motion != null) {
                    fadeIn(animationSpec = motion.fastEffectsSpec())
                } else {
                    fadeIn(animationSpec = tween(160))
                }
                val exitFade = if (motion != null) {
                    fadeOut(animationSpec = motion.fastEffectsSpec())
                } else {
                    fadeOut(animationSpec = tween(160))
                }
                val sameDevice = targetState.deviceName == initialState.deviceName
                if (sameDevice) {
                    // Same device artwork finished downloading: clean soft fade without sliding
                    val enterScale = if (motion != null) {
                        scaleIn(initialScale = 0.94f, animationSpec = motion.defaultSpatialSpec())
                    } else {
                        scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.82f, stiffness = 480f))
                    }
                    (enterScale + enterFade) togetherWith exitFade
                } else {
                    val dir = if (slideDirection >= 0) 1 else -1
                    val enterSlide = if (motion != null) {
                        slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) { w -> dir * (w / 4) }
                    } else {
                        slideInHorizontally(animationSpec = spring(dampingRatio = 0.82f, stiffness = 480f)) { w -> dir * (w / 4) }
                    }
                    val enterScale = if (motion != null) {
                        scaleIn(initialScale = 0.84f, animationSpec = motion.defaultSpatialSpec())
                    } else {
                        scaleIn(initialScale = 0.84f, animationSpec = spring(dampingRatio = 0.82f, stiffness = 480f))
                    }
                    val exitSlide = if (motion != null) {
                        slideOutHorizontally(animationSpec = motion.fastSpatialSpec()) { w -> -dir * (w / 5) }
                    } else {
                        slideOutHorizontally(animationSpec = spring(dampingRatio = 0.85f, stiffness = 560f)) { w -> -dir * (w / 5) }
                    }
                    val exitScale = if (motion != null) {
                        scaleOut(targetScale = 0.88f, animationSpec = motion.fastSpatialSpec())
                    } else {
                        scaleOut(targetScale = 0.88f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 560f))
                    }
                    (enterSlide + enterScale + enterFade) togetherWith (exitSlide + exitScale + exitFade)
                }
            },
            label = "earbudHeroArt",
        ) { art ->
            val artColorFilter = remember(art.deviceName, art.earbudColorCode, appSettings.dotsColorway) {
                earbudColorFilterFor(art.deviceName, art.earbudColorCode, appSettings.dotsColorway)
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                if (art.bitmap != null && art.caseBitmap != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .widthIn(max = 360.dp)
                            .height(imageHeight)
                            .scale(scale)
                            .alpha(imageAlpha),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(imageHeight),
                        ) {
                            if (singleSideOffline && cachedLeftBitmap != null && cachedRightBitmap != null) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Image(
                                        bitmap = cachedLeftBitmap.asImageBitmap(),
                                        contentDescription = "${art.deviceName} Left",
                                        contentScale = ContentScale.Fit,
                                        colorFilter = if (leftOnline) artColorFilter else offlineDarkFilter,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .scale(leftSideScale)
                                            .alpha(leftSideAlpha),
                                    )
                                    Image(
                                        bitmap = cachedRightBitmap.asImageBitmap(),
                                        contentDescription = "${art.deviceName} Right",
                                        contentScale = ContentScale.Fit,
                                        colorFilter = if (rightOnline) artColorFilter else offlineDarkFilter,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .scale(rightSideScale)
                                            .alpha(rightSideAlpha),
                                    )
                                }
                            } else {
                                Image(
                                    bitmap = art.bitmap.asImageBitmap(),
                                    contentDescription = art.deviceName,
                                    contentScale = ContentScale.Fit,
                                    colorFilter = artColorFilter,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (onEarbudTap != null) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) { onEarbudTap(true) },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) { onEarbudTap(false) },
                                    )
                                }
                            }
                        }
                        Image(
                            bitmap = art.caseBitmap.asImageBitmap(),
                            contentDescription = "${art.deviceName} Case",
                            contentScale = ContentScale.Fit,
                            colorFilter = artColorFilter,
                            modifier = Modifier
                                .weight(1f)
                                .height(imageHeight),
                        )
                    }
                } else if (art.bitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(maxWidthFraction)
                            .widthIn(max = 224.dp)
                            .height(imageHeight)
                            .scale(scale)
                            .alpha(imageAlpha),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (singleSideOffline && cachedLeftBitmap != null && cachedRightBitmap != null) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    bitmap = cachedLeftBitmap.asImageBitmap(),
                                    contentDescription = "${art.deviceName} Left",
                                    contentScale = ContentScale.Fit,
                                    colorFilter = if (leftOnline) artColorFilter else offlineDarkFilter,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .scale(leftSideScale)
                                        .alpha(leftSideAlpha),
                                )
                                Image(
                                    bitmap = cachedRightBitmap.asImageBitmap(),
                                    contentDescription = "${art.deviceName} Right",
                                    contentScale = ContentScale.Fit,
                                    colorFilter = if (rightOnline) artColorFilter else offlineDarkFilter,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .scale(rightSideScale)
                                        .alpha(rightSideAlpha),
                                )
                            }
                        } else {
                            Image(
                                bitmap = art.bitmap.asImageBitmap(),
                                contentDescription = art.deviceName,
                                contentScale = ContentScale.Fit,
                                colorFilter = artColorFilter,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        if (onEarbudTap != null) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) { onEarbudTap(true) },
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) { onEarbudTap(false) },
                                )
                            }
                        }
                    }
                } else if (art.fallbackRes != R.drawable.ic_earbud_fallback) {
                    // Bundled full-color transparent PNG product artwork (e.g. Echo-A USB-C DAC)
                    Image(
                        painter = painterResource(id = art.fallbackRes),
                        contentDescription = art.deviceName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(maxWidthFraction)
                            .widthIn(max = 224.dp)
                            .height(imageHeight)
                            .scale(scale)
                            .alpha(imageAlpha),
                    )
                } else if (allowFallback) {
                    // Only show spinner if image genuinely isn't on disk after 220ms
                    ThemedSpinner(size = if (style == AppThemeStyle.EXPRESSIVE) 44.dp else 32.dp)
                } else {
                    Spacer(modifier = Modifier.height(imageHeight))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BatteryStatCard(
    badgeLetter: String,
    label: String,
    percent: Int?,
    useTertiaryAccent: Boolean = false,
    compact: Boolean = false,
    isCharging: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isSideOffline = percent == null && (badgeLetter == "L" || badgeLetter == "R" || badgeLetter == "C")
    val bolt = if (isCharging && percent != null) "⚡" else ""
    val valueText = percent?.let { "$it%$bolt" } ?: if (isSideOffline) stringResource(R.string.battery_offline) else "--"
    val progress by animateFloatAsState(
        targetValue = ((percent ?: 0).coerceIn(0, 100)) / 100f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "batteryProgress_$label",
    )

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val badgeBg = if (useTertiaryAccent) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
            val badgeFg = if (useTertiaryAccent) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            }

            Surface(
                modifier = modifier,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                if (compact) {
                    // 3-card layout (Left · Right · Case): stacked header + percentage so "94%" / "100%" never wraps
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(
                                        if (badgeLetter.equals("C", ignoreCase = true)) {
                                            MaterialShapes.Clover4Leaf.toShape()
                                        } else {
                                            MaterialShapes.Cookie4Sided.toShape()
                                        },
                                    )
                                    .background(badgeBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = badgeLetter,
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    color = badgeFg,
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Text(
                            text = valueText,
                            style = if (isSideOffline) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium) else MaterialTheme.typography.titleLargeEmphasized,
                            color = if (isSideOffline) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )

                        LinearWavyProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(
                                            if (badgeLetter.equals("C", ignoreCase = true)) {
                                                MaterialShapes.Clover4Leaf.toShape()
                                            } else {
                                                MaterialShapes.Cookie4Sided.toShape()
                                            },
                                        )
                                        .background(badgeBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = badgeLetter,
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        color = badgeFg,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            Text(
                                text = valueText,
                                style = if (isSideOffline) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium) else MaterialTheme.typography.titleLarge,
                                color = if (isSideOffline) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }

                        LinearWavyProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                        )
                    }
                }
            }
        }

        AppThemeStyle.HYPEROS -> {
            val barColor = when {
                percent == null -> tokens.fgMuted.copy(alpha = 0.35f)
                percent >= 40 -> tokens.batteryGood
                percent >= 20 -> tokens.batteryWarn
                else -> tokens.batteryLow
            }
            MiuixCard(
                modifier = modifier,
                cornerRadius = 16.dp,
                insideMargin = if (compact) {
                    PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                } else {
                    PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                },
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                if (compact) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(miuixShape(7.dp))
                                    .background(if (useTertiaryAccent) tokens.track else tokens.accentFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = badgeLetter,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (useTertiaryAccent) tokens.fgSecondary else tokens.accent,
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.fgSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = valueText,
                            style = if (isSideOffline) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium) else MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isSideOffline) tokens.fgMuted else tokens.fgPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(miuixShape(4.dp))
                                .background(tokens.track),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .clip(miuixShape(4.dp))
                                    .background(barColor),
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(miuixShape(8.dp))
                                        .background(if (useTertiaryAccent) tokens.track else tokens.accentFill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = badgeLetter,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (useTertiaryAccent) tokens.fgSecondary else tokens.accent,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.fgSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Text(
                                text = valueText,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = if (isSideOffline) 16.sp else MaterialTheme.typography.titleLarge.fontSize,
                                    fontWeight = if (isSideOffline) FontWeight.Medium else FontWeight.Bold,
                                ),
                                color = if (isSideOffline) tokens.fgMuted else tokens.fgPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(miuixShape(4.dp))
                                .background(tokens.track),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .clip(miuixShape(4.dp))
                                    .background(barColor),
                            )
                        }
                    }
                }
            }
        }

        AppThemeStyle.STUDIO -> {
            val barColor = when {
                percent == null -> tokens.fgMuted.copy(alpha = 0.35f)
                percent >= 40 -> tokens.batteryGood
                percent >= 20 -> tokens.batteryWarn
                else -> tokens.batteryLow
            }
            ThemedCard(
                modifier = modifier,
                contentPadding = if (compact) {
                    PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                } else {
                    PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                },
            ) {
                if (compact) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (useTertiaryAccent) tokens.track else tokens.accentFill,
                                border = BorderStroke(0.5.dp, tokens.border),
                                modifier = Modifier.size(22.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = badgeLetter,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (useTertiaryAccent) tokens.fgSecondary else tokens.accent,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.fgSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = valueText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = if (isSideOffline) 16.sp else MaterialTheme.typography.titleLarge.fontSize,
                                fontWeight = if (isSideOffline) FontWeight.Medium else FontWeight.Bold,
                            ),
                            color = if (isSideOffline) tokens.fgMuted else tokens.fgPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(tokens.track),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(barColor),
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (useTertiaryAccent) tokens.track else tokens.accentFill,
                                    border = BorderStroke(0.5.dp, tokens.border),
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = badgeLetter,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (useTertiaryAccent) tokens.fgSecondary else tokens.accent,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.fgSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Text(
                                text = valueText,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = if (isSideOffline) 16.sp else MaterialTheme.typography.titleLarge.fontSize,
                                    fontWeight = if (isSideOffline) FontWeight.Medium else FontWeight.SemiBold,
                                ),
                                color = if (isSideOffline) tokens.fgMuted else tokens.fgPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(tokens.track),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(barColor),
                            )
                        }
                    }
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            val barColor = when {
                percent == null -> tokens.fgMuted.copy(alpha = 0.35f)
                percent >= 40 -> tokens.batteryGood
                percent >= 20 -> tokens.batteryWarn
                else -> tokens.batteryLow
            }
            ThemedCard(
                modifier = modifier,
                contentPadding = if (compact) {
                    PaddingValues(horizontal = 10.dp, vertical = 11.dp)
                } else {
                    PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                },
            ) {
                if (compact) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, tokens.border),
                                modifier = Modifier.size(22.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = badgeLetter.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (useTertiaryAccent) tokens.fgSecondary else tokens.accent,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Text(
                                text = label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    letterSpacing = 0.4.sp,
                                ),
                                color = tokens.fgSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = valueText.uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = if (isSideOffline) 14.sp else MaterialTheme.typography.titleLarge.fontSize,
                                fontWeight = if (isSideOffline) FontWeight.SemiBold else FontWeight.Bold,
                            ),
                            color = if (isSideOffline) tokens.fgMuted else tokens.fgPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        MonolithSegmentedBar(
                            progress = progress,
                            activeColor = barColor,
                            inactiveColor = tokens.track,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, tokens.border),
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = badgeLetter.uppercase(),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = if (useTertiaryAccent) tokens.fgSecondary else tokens.accent,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Text(
                                    text = label.uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.monoFont,
                                        letterSpacing = 0.5.sp,
                                    ),
                                    color = tokens.fgSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Text(
                                text = valueText.uppercase(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = if (isSideOffline) 14.sp else MaterialTheme.typography.titleLarge.fontSize,
                                    fontWeight = if (isSideOffline) FontWeight.SemiBold else FontWeight.Bold,
                                ),
                                color = if (isSideOffline) tokens.fgMuted else tokens.fgPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        MonolithSegmentedBar(
                            progress = progress,
                            activeColor = barColor,
                            inactiveColor = tokens.track,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonolithSegmentedBar(
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    segments: Int = 10,
) {
    Canvas(modifier = modifier) {
        val gap = 2.dp.toPx()
        val segWidth = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(1f)
        val corner = 1.dp.toPx()
        val filledCount = (progress.coerceIn(0f, 1f) * segments).toInt()
        val partial = (progress.coerceIn(0f, 1f) * segments) - filledCount
        for (i in 0 until segments) {
            val left = i * (segWidth + gap)
            val color = when {
                i < filledCount -> activeColor
                i == filledCount && partial > 0.25f -> activeColor.copy(alpha = 0.55f)
                else -> inactiveColor
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(left, 0f),
                size = Size(segWidth, size.height),
                cornerRadius = CornerRadius(corner, corner),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HyperOsBatteryCard(
    leftBattery: Int?,
    rightBattery: Int?,
    caseBattery: Int?,
    overallBattery: Int?,
    isSingleBattery: Boolean,
    showCase: Boolean = caseBattery != null,
    leftCharging: Boolean = false,
    rightCharging: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tokens = MoondropDesign.tokens

    fun barColorFor(percent: Int?): Color = when {
        percent == null -> tokens.fgMuted.copy(alpha = 0.30f)
        percent >= 40 -> tokens.batteryGood
        percent >= 20 -> tokens.batteryWarn
        else -> tokens.batteryLow
    }

    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = tokens.cardRadius,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
    ) {
        if (isSingleBattery) {
            val pct = overallBattery ?: leftBattery ?: rightBattery
            val progress by animateFloatAsState(
                targetValue = ((pct ?: 0).coerceIn(0, 100)) / 100f,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "hyperSingleBatteryProgress",
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.device_battery),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = tokens.fgSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = pct?.let { "$it%" } ?: stringResource(R.string.battery_offline),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (pct != null) tokens.fgPrimary else tokens.fgMuted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(miuixShape(4.dp))
                        .background(tokens.track),
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .clip(miuixShape(4.dp))
                                .background(barColorFor(pct)),
                        )
                    }
                }
            }
        } else {
            val leftLabel = stringResource(R.string.device_left)
            val rightLabel = stringResource(R.string.device_right)
            val caseLabel = stringResource(R.string.device_case)
            val columns = buildList {
                add(Triple(leftLabel, leftBattery, leftCharging))
                add(Triple(rightLabel, rightBattery, rightCharging))
                if (showCase || caseBattery != null) {
                    add(Triple(caseLabel, caseBattery, false))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                columns.forEachIndexed { index, (label, pct, charging) ->
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .width(0.75.dp)
                                .height(42.dp)
                                .background(tokens.divider),
                        )
                    }
                    val colProgress by animateFloatAsState(
                        targetValue = ((pct ?: 0).coerceIn(0, 100)) / 100f,
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                        label = "hyperBatteryCol_$index",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(
                                start = if (index == 0) 0.dp else 12.dp,
                                end = if (index == columns.lastIndex) 0.dp else 12.dp,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.4.sp,
                            ),
                            color = tokens.fgMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val isSideOffline = pct == null
                        val bolt = if (charging && pct != null) "⚡" else ""
                        Text(
                            text = pct?.let { "$it%$bolt" } ?: if (isSideOffline) stringResource(R.string.battery_offline) else "--",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (isSideOffline) 16.sp else 20.sp,
                                fontWeight = if (isSideOffline) FontWeight.Medium else FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (pct != null) tokens.fgPrimary else tokens.fgMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(miuixShape(4.dp))
                                .background(tokens.track),
                        ) {
                            if (colProgress > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(colProgress)
                                        .fillMaxHeight()
                                        .clip(miuixShape(4.dp))
                                        .background(barColorFor(pct)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ancModeIcon(mode: AncMode): ImageVector = when (mode) {
    AncMode.ANC -> Icons.Rounded.SpatialAudioOff
    AncMode.NORMAL -> Icons.Rounded.NoiseControlOff
    AncMode.TRANSPARENCY -> Icons.Rounded.Hearing
    AncMode.WIND -> Icons.Rounded.Air
    AncMode.ADAPTIVE -> Icons.Rounded.AutoAwesome
}

@Composable
private fun ancModeDisplayLabel(mode: AncMode, compact: Boolean): String {
    return if (compact && mode == AncMode.TRANSPARENCY) {
        stringResource(R.string.anc_transparency_short)
    } else {
        stringResource(mode.labelRes)
    }
}

/**
 * Shared spring-animated draggable sliding pill selector for Noise Control (HyperOS, Studio, Monolith).
 * Supports both tap-to-slide and finger-drag scrubbing across all ANC modes with notch haptics.
 */
@Composable
private fun SlidingAncTrack(
    modes: List<AncMode>,
    selectedIndex: Int,
    onSelect: (AncMode) -> Unit,
    trackColor: Color,
    trackShape: Shape,
    trackBorder: BorderStroke?,
    trackHeight: Dp,
    innerPadding: Dp,
    pillColor: Color,
    pillShape: Shape,
    pillElevation: Dp,
    activeIconColor: Color,
    inactiveIconColor: Color,
    activeLabelColor: Color,
    inactiveLabelColor: Color,
    iconSize: Dp,
    uppercaseLabels: Boolean,
    useMonoLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val scope = rememberCoroutineScope()
    val count = modes.size
    val safeSelected = selectedIndex.coerceIn(0, (count - 1).coerceAtLeast(0))
    val compactLabels = count >= 4

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastHapticIdx by remember { mutableIntStateOf(safeSelected) }

    val modesUpdated by rememberUpdatedState(modes)
    val selectedIdxUpdated by rememberUpdatedState(safeSelected)
    val onSelectUpdated by rememberUpdatedState(onSelect)

    val reducedMotion = LocalReducedMotion.current
    val slidePos = remember { Animatable(safeSelected.toFloat()) }
    LaunchedEffect(safeSelected, count, reducedMotion) {
        if (!isDragging) {
            val target = safeSelected.toFloat().coerceIn(0f, (count - 1).coerceAtLeast(0).toFloat())
            if (reducedMotion) {
                slidePos.snapTo(target)
            } else {
                slidePos.animateTo(
                    targetValue = target,
                    animationSpec = spring(dampingRatio = 0.76f, stiffness = 520f),
                )
            }
            lastHapticIdx = safeSelected
        }
    }

    val pillPressScale by animateFloatAsState(
        targetValue = if (isDragging && !reducedMotion) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "ancPillPressScale",
    )

    val padPx = with(density) { innerPadding.toPx() }
    val innerWidthPx = (trackWidthPx - padPx * 2f).coerceAtLeast(0f)
    val slotWidthPx = if (count > 0) innerWidthPx / count else 0f
    val activePreviewIdx by remember(count) {
        derivedStateOf {
            slidePos.value.fastRoundToInt().fastCoerceIn(0, (count - 1).coerceAtLeast(0))
        }
    }

    fun indexForX(x: Float): Int {
        if (slotWidthPx <= 0f) return selectedIdxUpdated
        val logicalX = if (isLtr) x else trackWidthPx - x
        return ((logicalX - padPx) / slotWidthPx).toInt().fastCoerceIn(0, count - 1)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight),
            shape = trackShape,
            color = trackColor,
            border = trackBorder,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        trackWidthPx = coords.size.width.toFloat()
                    }
                    .pointerInput(count, isLtr) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            isDragging = true
                            try {
                                val startIdx = indexForX(down.position.x)
                                var moved = false
                                horizontalDrag(down.id) { change ->
                                    val dx = change.positionChange().x
                                    if (kotlin.math.abs(dx) > 0.5f && slotWidthPx > 0f) {
                                        moved = true
                                        change.consume()
                                        val deltaSlot = (dx / slotWidthPx) * if (isLtr) 1f else -1f
                                        val nextVal = (slidePos.value + deltaSlot)
                                            .fastCoerceIn(0f, (count - 1).toFloat())
                                        scope.launch { slidePos.snapTo(nextVal) }
                                        val hovered = nextVal.fastRoundToInt().fastCoerceIn(0, count - 1)
                                        if (hovered != lastHapticIdx) {
                                            lastHapticIdx = hovered
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                                val targetIdx = if (moved) {
                                    slidePos.value.fastRoundToInt().fastCoerceIn(0, count - 1)
                                } else {
                                    startIdx
                                }
                                isDragging = false
                                val currentModes = modesUpdated
                                if (targetIdx in currentModes.indices) {
                                    if (targetIdx != selectedIdxUpdated || !moved) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectUpdated(currentModes[targetIdx])
                                }
                                scope.launch {
                                    slidePos.animateTo(
                                        targetValue = targetIdx.toFloat(),
                                        animationSpec = spring(dampingRatio = 0.76f, stiffness = 520f),
                                    )
                                }
                            } finally {
                                isDragging = false
                            }
                        }
                    }
                    .padding(innerPadding),
                contentAlignment = Alignment.CenterStart,
            ) {
                // Single spring-animated sliding pill
                if (slotWidthPx > 0f) {
                    val slotWidthDp = with(density) { slotWidthPx.toDp() }
                    Surface(
                        shape = pillShape,
                        color = pillColor,
                        shadowElevation = pillElevation,
                        modifier = Modifier
                            .width(slotWidthDp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                val tx = slidePos.value * slotWidthPx
                                translationX = if (isLtr) tx else -tx
                                scaleX = pillPressScale
                                scaleY = pillPressScale
                            },
                    ) {}
                }

                // Foreground icon row
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    modes.forEachIndexed { idx, mode ->
                        val isHighlighted = idx == activePreviewIdx
                        val iconTint by animateColorAsState(
                            targetValue = if (isHighlighted) activeIconColor else inactiveIconColor,
                            animationSpec = if (style == AppThemeStyle.EXPRESSIVE) {
                                MaterialTheme.motionScheme.fastEffectsSpec()
                            } else {
                                tween(160)
                            },
                            label = "ancSlideIconTint_${mode.name}",
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isHighlighted) 1.08f else 1.0f,
                            animationSpec = if (style == AppThemeStyle.EXPRESSIVE) {
                                MaterialTheme.motionScheme.fastSpatialSpec()
                            } else {
                                spring(dampingRatio = 0.82f, stiffness = 480f)
                            },
                            label = "ancSlideIconScale_${mode.name}",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = ancModeIcon(mode),
                                contentDescription = stringResource(mode.labelRes),
                                tint = iconTint,
                                modifier = Modifier
                                    .size(iconSize)
                                    .scale(iconScale),
                            )
                        }
                    }
                }
            }
        }

        // Clean label row underneath (using compact "Transp." when 4+ modes so zero ellipsis!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = innerPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            modes.forEachIndexed { idx, mode ->
                val isHighlighted = idx == activePreviewIdx
                val labelColor by animateColorAsState(
                    targetValue = if (isHighlighted) activeLabelColor else inactiveLabelColor,
                    animationSpec = if (style == AppThemeStyle.EXPRESSIVE) {
                        MaterialTheme.motionScheme.fastEffectsSpec()
                    } else {
                        tween(160)
                    },
                    label = "ancSlideLabel_${mode.name}",
                )
                val rawText = ancModeDisplayLabel(mode, compact = compactLabels)
                val displayText = if (uppercaseLabels) rawText.uppercase() else rawText
                val isCompactMany = posture.isCompactWidth && count >= 4
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 32.dp)
                        .semantics {
                            role = Role.Tab
                            selected = isHighlighted
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(mode)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = if (useMonoLabels) tokens.monoFont else MaterialTheme.typography.labelSmall.fontFamily,
                            fontSize = when {
                                isCompactMany -> 9.sp
                                useMonoLabels && count >= 5 -> 9.5.sp
                                useMonoLabels -> 10.sp
                                count >= 5 -> 11.sp
                                else -> 12.sp
                            },
                            lineHeight = if (isCompactMany) 11.sp else 14.sp,
                            fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = if (useMonoLabels && !isCompactMany) 0.2.sp else 0.sp,
                        ),
                        color = labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = if (isCompactMany) 2 else 1,
                        softWrap = isCompactMany,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Adaptive noise-control selector across Expressive, HyperOS, Studio, and Monolith themes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AncModeSelector(
    modes: List<AncMode>,
    selected: AncMode,
    onSelect: (AncMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (modes.isEmpty()) return
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val haptics = LocalHapticFeedback.current

    fun isModeSelected(mode: AncMode): Boolean =
        mode == selected ||
            (mode == AncMode.ANC && selected == AncMode.WIND && AncMode.WIND !in modes)

    val selectedIndex = modes.indexOfFirst { isModeSelected(it) }.coerceAtLeast(0)

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val rows = when {
                modes.size <= 3 -> listOf(modes)
                modes.size == 4 -> modes.chunked(2)
                else -> modes.chunked(3)
            }
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rows.forEach { rowModes ->
                    val rowCount = rowModes.size
                    ButtonGroup(
                        overflowIndicator = {},
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    ) {
                        rowModes.forEachIndexed { index, mode ->
                            val isSelected = isModeSelected(mode)
                            val icon = ancModeIcon(mode)
                            customItem(
                                buttonGroupContent = {
                                    val interactionSource = remember { MutableInteractionSource() }
                                    val itemShapes = when {
                                        rowCount <= 1 -> ToggleButtonDefaults.shapes()
                                        index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        index == rowCount - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }
                                    val iconScale by animateFloatAsState(
                                        targetValue = if (isSelected) 1.16f else 1.0f,
                                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                        label = "ancIconScale_${mode.name}",
                                    )
                                    ToggleButton(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelect(mode)
                                        },
                                        shapes = itemShapes,
                                        interactionSource = interactionSource,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .animateWidth(interactionSource)
                                            .defaultMinSize(minHeight = 64.dp),
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .scale(iconScale),
                                            )
                                            Text(
                                                text = ancModeDisplayLabel(mode, compact = rowModes.size >= 3 && modes.size >= 5),
                                                style = if (isSelected) {
                                                    MaterialTheme.typography.labelMediumEmphasized
                                                } else {
                                                    MaterialTheme.typography.labelMedium
                                                },
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                },
                                menuContent = {},
                            )
                        }
                    }
                }
            }
        }

        AppThemeStyle.HYPEROS -> {
            SlidingAncTrack(
                modes = modes,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                trackColor = tokens.track,
                trackShape = miuixShape(14.dp),
                trackBorder = null,
                trackHeight = 52.dp,
                innerPadding = 4.dp,
                pillColor = if (tokens.isDark) tokens.accent else Color.White,
                pillShape = miuixShape(10.dp),
                pillElevation = if (tokens.isDark) 0.dp else 2.dp,
                activeIconColor = if (tokens.isDark) tokens.accentOn else tokens.accent,
                inactiveIconColor = tokens.fgSecondary,
                activeLabelColor = if (tokens.isDark) tokens.fgPrimary else tokens.accent,
                inactiveLabelColor = tokens.fgMuted,
                iconSize = 21.dp,
                uppercaseLabels = false,
                useMonoLabels = false,
                modifier = modifier,
            )
        }

        AppThemeStyle.STUDIO -> {
            SlidingAncTrack(
                modes = modes,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                trackColor = tokens.track,
                trackShape = RoundedCornerShape(14.dp),
                trackBorder = BorderStroke(0.75.dp, tokens.border),
                trackHeight = 50.dp,
                innerPadding = 3.dp,
                pillColor = tokens.accent,
                pillShape = RoundedCornerShape(11.dp),
                pillElevation = 0.dp,
                activeIconColor = tokens.accentOn,
                inactiveIconColor = tokens.fgSecondary,
                activeLabelColor = tokens.fgPrimary,
                inactiveLabelColor = tokens.fgMuted,
                iconSize = 21.dp,
                uppercaseLabels = false,
                useMonoLabels = true,
                modifier = modifier,
            )
        }

        AppThemeStyle.MONOLITH -> {
            SlidingAncTrack(
                modes = modes,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                trackColor = tokens.track,
                trackShape = RoundedCornerShape(12.dp),
                trackBorder = BorderStroke(1.dp, tokens.border),
                trackHeight = 50.dp,
                innerPadding = 3.dp,
                pillColor = tokens.accent,
                pillShape = RoundedCornerShape(9.dp),
                pillElevation = 0.dp,
                activeIconColor = tokens.accentOn,
                inactiveIconColor = tokens.fgSecondary,
                activeLabelColor = tokens.fgPrimary,
                inactiveLabelColor = tokens.fgMuted,
                iconSize = 20.dp,
                uppercaseLabels = true,
                useMonoLabels = true,
                modifier = modifier,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GainLevelSelector(
    selected: GainLevel?,
    onSelect: (GainLevel) -> Unit,
    visibleLevels: List<GainLevel> = GainLevel.entries,
    modifier: Modifier = Modifier,
) {
    if (visibleLevels.isEmpty()) return
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val haptics = LocalHapticFeedback.current

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val rowCount = visibleLevels.size
            ButtonGroup(
                overflowIndicator = {},
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                visibleLevels.forEachIndexed { index, level ->
                    val isSelected = level == selected
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            val itemShapes = when {
                                rowCount <= 1 -> ToggleButtonDefaults.shapes()
                                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                index == rowCount - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            val iconScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.15f else 1.0f,
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                label = "gainIconScale_${level.name}",
                            )
                            ToggleButton(
                                checked = isSelected,
                                onCheckedChange = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(level)
                                },
                                shapes = itemShapes,
                                interactionSource = interactionSource,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .animateWidth(interactionSource)
                                    .defaultMinSize(minHeight = 48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .scale(iconScale),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(level.labelRes),
                                    style = if (isSelected) {
                                        MaterialTheme.typography.labelLargeEmphasized
                                    } else {
                                        MaterialTheme.typography.labelLarge
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        menuContent = {},
                    )
                }
            }
        }

        AppThemeStyle.HYPEROS -> {
            val selectedIdx = visibleLevels.indexOf(selected)
            if (selected != null && selectedIdx in visibleLevels.indices) {
                val tabLabels = visibleLevels.map { stringResource(it.labelRes) }
                MiuixTabRowWithContour(
                    tabs = tabLabels,
                    selectedTabIndex = selectedIdx,
                    onTabSelected = { idx ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        visibleLevels.getOrNull(idx)?.let(onSelect)
                    },
                    modifier = modifier.fillMaxWidth(),
                    colors = MiuixTabRowDefaults.tabRowColors(
                        backgroundColor = tokens.track,
                        contentColor = tokens.fgSecondary,
                        selectedBackgroundColor = tokens.accent,
                        selectedContentColor = tokens.accentOn,
                    ),
                    height = 48.dp,
                    cornerRadius = 12.dp,
                )
            } else {
                MiuixCard(
                    modifier = modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    cornerRadius = 12.dp,
                    insideMargin = PaddingValues(3.dp),
                    colors = MiuixCardDefaults.defaultColors(color = tokens.track),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        visibleLevels.forEach { level ->
                            val isSelected = level == selected
                            val pillColor by animateColorAsState(
                                targetValue = if (isSelected) tokens.accent else Color.Transparent,
                                animationSpec = tween(160),
                                label = "hyperGainPill_${level.name}",
                            )
                            val contentColor by animateColorAsState(
                                targetValue = if (isSelected) tokens.accentOn else tokens.fgSecondary,
                                animationSpec = tween(160),
                                label = "hyperGainFg_${level.name}",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(miuixShape(9.dp))
                                    .background(pillColor)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(level)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(level.labelRes),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = contentColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AppThemeStyle.STUDIO -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                color = tokens.track,
                border = BorderStroke(0.75.dp, tokens.border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    visibleLevels.forEach { level ->
                        val isSelected = level == selected
                        val pillShape = RoundedCornerShape(9.dp)
                        val pillColor by animateColorAsState(
                            targetValue = if (isSelected) tokens.accent else Color.Transparent,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "studioGainPill_${level.name}",
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) tokens.accentOn else tokens.fgSecondary,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "studioGainFg_${level.name}",
                        )
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(level)
                            },
                            shape = pillShape,
                            color = pillColor,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(pillShape),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(level.labelRes),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = contentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                color = tokens.track,
                border = BorderStroke(1.dp, tokens.border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    visibleLevels.forEach { level ->
                        val isSelected = level == selected
                        val pillShape = RoundedCornerShape(7.dp)
                        val pillColor by animateColorAsState(
                            targetValue = if (isSelected) tokens.accent else Color.Transparent,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "monoGainPill_${level.name}",
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) tokens.accentOn else tokens.fgSecondary,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "monoGainFg_${level.name}",
                        )
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(level)
                            },
                            shape = pillShape,
                            color = pillColor,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(pillShape),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(level.labelRes).uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        letterSpacing = 0.4.sp,
                                    ),
                                    color = contentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Multi-theme Switch:
 * - EXPRESSIVE: Material 3 Expressive spring switch (52x32dp pill, Check/Close thumb)
 * - HYPEROS: Native Miuix Switch (HyperOS squircle-feel toggle with electric blue active track)
 * - STUDIO: Sleek 48x29dp gradient switch (accentBright -> accent) with crisp white circular thumb
 * - MONOLITH: Stark monochrome/crimson industrial toggle (48x28dp, 1dp border when off, crimson when on)
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            androidx.compose.material3.Switch(
                checked = checked,
                onCheckedChange = { next ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(next)
                },
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedIconColor = MaterialTheme.colorScheme.primary,
                ),
                thumbContent = {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                },
                modifier = modifier,
            )
        }

        AppThemeStyle.HYPEROS -> {
            MiuixSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = modifier,
            )
        }

        AppThemeStyle.STUDIO -> {
            // 48x29dp pill; 23dp circular white thumb travels from x=3dp (off) to x=22dp (on)
            val thumbSize by animateDpAsState(
                targetValue = if (pressed) 24.dp else 23.dp,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 480f),
                label = "studioSwThumbSize",
            )
            val thumbCenterX by animateDpAsState(
                targetValue = if (checked) 33.5.dp else 14.5.dp,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 480f),
                label = "studioSwThumbX",
            )
            val gradientAlpha by animateFloatAsState(
                targetValue = if (checked) 1f else 0f,
                animationSpec = tween(160),
                label = "studioSwGradAlpha",
            )

            Box(
                modifier = modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .alpha(if (enabled) 1f else 0.45f)
                    .toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        interactionSource = interactionSource,
                        indication = null,
                        onValueChange = { next ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckedChange(next)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 29.dp)
                        .clip(CircleShape)
                        .background(tokens.track),
                ) {
                    if (gradientAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(gradientAlpha)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(tokens.accentBright, tokens.accent),
                                    ),
                                ),
                        )
                    }
                    val studioThumbColor by animateColorAsState(
                        targetValue = if (checked && tokens.isDark) tokens.accentOn else Color.White,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "studioSwThumbColor",
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset { IntOffset((thumbCenterX - (thumbSize / 2)).roundToPx(), 0) }
                            .size(thumbSize),
                        shape = CircleShape,
                        color = studioThumbColor,
                        shadowElevation = 2.dp,
                    ) {}
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            // Stark 48x28dp industrial toggle: 1dp border when off, crimson track when on, crisp white circle thumb
            val trackColor by animateColorAsState(
                targetValue = if (checked) tokens.accent else tokens.track,
                animationSpec = tween(160),
                label = "monoSwTrack",
            )
            val thumbSize by animateDpAsState(
                targetValue = when {
                    pressed -> 22.dp
                    checked -> 20.dp
                    else -> 18.dp
                },
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 480f),
                label = "monoSwThumbSize",
            )
            val thumbCenterX by animateDpAsState(
                targetValue = if (checked) 34.dp else 14.dp,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 480f),
                label = "monoSwThumbX",
            )
            val thumbColor by animateColorAsState(
                targetValue = if (checked) tokens.accentOn else tokens.fgPrimary,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "monoSwThumbColor",
            )

            Box(
                modifier = modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .alpha(if (enabled) 1f else 0.45f)
                    .toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        interactionSource = interactionSource,
                        indication = null,
                        onValueChange = { next ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckedChange(next)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.size(width = 48.dp, height = 28.dp),
                    shape = CircleShape,
                    color = trackColor,
                    border = if (!checked) BorderStroke(1.dp, tokens.border) else null,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset { IntOffset((thumbCenterX - (thumbSize / 2)).roundToPx(), 0) }
                                .size(thumbSize)
                                .clip(CircleShape)
                                .background(thumbColor),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ColorSwatchGrid(
    selectedSeedArgb: Int,
    paletteStyle: AppPaletteStyle,
    colorSpec: AppColorSpec,
    onSelectSeedArgb: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val outerShape = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.large
        AppThemeStyle.HYPEROS -> miuixShape(16.dp)
        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.innerRadius)
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = (maxWidth / 64.dp).toInt().coerceIn(4, 6)
        val isNarrowSwatch = maxWidth < 280.dp
        val swatchOuterSize = if (isNarrowSwatch) 48.dp else 54.dp
        val swatchInnerSize = if (isNarrowSwatch) 34.dp else 40.dp
        val swatchCenterSize = if (isNarrowSwatch) 18.dp else 20.dp
        val swatchSpacing = if (isNarrowSwatch) 8.dp else 10.dp
        val rows = remember(columns) { PRESET_SEED_COLORS.chunked(columns) }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(swatchSpacing),
        ) {
            rows.forEachIndexed { rowIdx, rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(swatchSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    rowPresets.forEachIndexed { colIdx, preset ->
                        val swatchIndex = rowIdx * columns + colIdx + 1
                        val swatchCd = stringResource(R.string.cd_select_color_swatch, swatchIndex)
                        val seedArgb = preset.color.toArgb()
                        val isSelected = seedArgb == selectedSeedArgb
                        val previewScheme = remember(preset.color, paletteStyle, colorSpec) {
                            ColorSpecEngine.generateMaterialColorScheme(
                                seedColor = preset.color,
                                isDark = false,
                                palette = paletteStyle,
                                preferredSpec = colorSpec,
                            )
                        }

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSeedArgb(seedArgb)
                                },
                                modifier = Modifier
                                    .size(swatchOuterSize)
                                    .clip(outerShape)
                                    .semantics {
                                        contentDescription = swatchCd
                                        role = Role.RadioButton
                                        selected = isSelected
                                    },
                                shape = outerShape,
                                color = previewScheme.primary.copy(
                                    alpha = if (isSelected) 0.34f else 0.20f,
                                ),
                                border = if (isSelected) {
                                    BorderStroke(1.5.dp, previewScheme.primary)
                                } else {
                                    null
                                },
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .size(swatchInnerSize)
                                            .clip(CircleShape),
                                    ) {
                                        drawArc(
                                            color = previewScheme.primaryContainer,
                                            startAngle = 180f,
                                            sweepAngle = 180f,
                                            useCenter = true,
                                        )
                                        drawArc(
                                            color = previewScheme.tertiaryContainer,
                                            startAngle = 90f,
                                            sweepAngle = 90f,
                                            useCenter = true,
                                        )
                                        drawArc(
                                            color = previewScheme.secondaryContainer,
                                            startAngle = 0f,
                                            sweepAngle = 90f,
                                            useCenter = true,
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(swatchCenterSize)
                                            .clip(CircleShape)
                                            .background(previewScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = previewScheme.onPrimary,
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    repeat(columns - rowPresets.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * Material 3 Expressive Search Bar (56dp full-pill borderless tonal container with spring-animated
 * clear button), matching m3.material.io/components/search for Expressive search surfaces.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.action_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            },
            trailingIcon = {
                AnimatedVisibility(
                    visible = query.isNotEmpty(),
                    enter = scaleIn(initialScale = 0.9f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                        fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                    exit = scaleOut(targetScale = 0.9f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                        fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                ) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * 4-theme native selectable chip with strict `.clip(shape)` so press and hold highlights
 * always match the exact rounded corners or squircle (never sharp rectangular overflow).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemedSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val reducedMotion = LocalReducedMotion.current
    val motion = MaterialTheme.motionScheme
    val haptics = LocalHapticFeedback.current
    val isMonolith = style == AppThemeStyle.MONOLITH
    var lastLeadingIcon by remember { mutableStateOf(leadingIcon) }
    if (leadingIcon != null) lastLeadingIcon = leadingIcon

    if (style == AppThemeStyle.EXPRESSIVE) {
        val expressiveShapes = if (reducedMotion) {
            ToggleButtonShapes(
                shape = CircleShape,
                pressedShape = CircleShape,
                checkedShape = CircleShape,
            )
        } else {
            ToggleButtonDefaults.shapes()
        }
        ToggleButton(
            checked = selected,
            enabled = enabled,
            onCheckedChange = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            shapes = expressiveShapes,
            colors = ToggleButtonDefaults.toggleButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            modifier = modifier.defaultMinSize(minHeight = 40.dp),
        ) {
            AnimatedVisibility(
                visible = leadingIcon != null,
                enter = if (reducedMotion) {
                    fadeIn(tween(140))
                } else {
                    fadeIn(motion.fastEffectsSpec()) +
                        scaleIn(initialScale = 0.85f, animationSpec = motion.fastSpatialSpec()) +
                        expandHorizontally(animationSpec = motion.fastSpatialSpec(), expandFrom = Alignment.Start)
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(110))
                } else {
                    fadeOut(motion.fastEffectsSpec()) +
                        scaleOut(targetScale = 0.85f, animationSpec = motion.fastSpatialSpec()) +
                        shrinkHorizontally(animationSpec = motion.fastSpatialSpec(), shrinkTowards = Alignment.Start)
                },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    lastLeadingIcon?.let { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                }
            }
            Text(
                text = label,
                style = if (selected) {
                    MaterialTheme.typography.labelLargeEmphasized
                } else {
                    MaterialTheme.typography.labelLarge
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    val chipShape = when (style) {
        AppThemeStyle.HYPEROS -> miuixShape(10.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(8.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(4.dp)
        AppThemeStyle.EXPRESSIVE -> CircleShape
    }
    val targetBg = when {
        selected && style == AppThemeStyle.MONOLITH -> tokens.accent
        selected -> tokens.accentFill
        else -> tokens.track
    }
    val targetFg = when {
        selected && style == AppThemeStyle.MONOLITH -> tokens.accentOn
        selected && style == AppThemeStyle.STUDIO && !tokens.isDark -> MaterialTheme.colorScheme.onPrimaryContainer
        selected -> tokens.accent
        else -> tokens.fgSecondary
    }
    val targetBorderColor = when (style) {
        AppThemeStyle.HYPEROS, AppThemeStyle.EXPRESSIVE -> Color.Transparent
        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> if (selected) tokens.accent else tokens.border
    }
    val colorSpec = tween<Color>(durationMillis = 160, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f))
    val bg by animateColorAsState(targetValue = targetBg, animationSpec = colorSpec, label = "chipBg")
    val fg by animateColorAsState(targetValue = targetFg, animationSpec = colorSpec, label = "chipFg")
    val borderColor by animateColorAsState(targetValue = targetBorderColor, animationSpec = colorSpec, label = "chipBorder")
    val border = when (style) {
        AppThemeStyle.HYPEROS, AppThemeStyle.EXPRESSIVE -> null
        AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, borderColor)
        AppThemeStyle.MONOLITH -> BorderStroke(1.dp, borderColor)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)),
        label = "chipPressScale",
    )

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = chipShape,
        color = bg,
        border = border,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .heightIn(min = 40.dp)
            .clip(chipShape)
            .alpha(if (enabled) 1f else 0.45f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            AnimatedVisibility(
                visible = leadingIcon != null,
                enter = if (reducedMotion) {
                    fadeIn(tween(140))
                } else {
                    fadeIn(motion.fastEffectsSpec()) +
                        scaleIn(initialScale = 0.85f, animationSpec = motion.fastSpatialSpec()) +
                        expandHorizontally(animationSpec = motion.fastSpatialSpec(), expandFrom = Alignment.Start)
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(110))
                } else {
                    fadeOut(motion.fastEffectsSpec()) +
                        scaleOut(targetScale = 0.85f, animationSpec = motion.fastSpatialSpec()) +
                        shrinkHorizontally(animationSpec = motion.fastSpatialSpec(), shrinkTowards = Alignment.Start)
                },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    lastLeadingIcon?.let { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                }
            }
            Text(
                text = if (isMonolith) label.uppercase() else label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = if (isMonolith || style == AppThemeStyle.STUDIO) tokens.monoFont else MaterialTheme.typography.labelMedium.fontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 4-theme native text input:
 * - EXPRESSIVE: Material 3 OutlinedTextField
 * - HYPEROS: Native MiuixTextField with explicit foreground text style
 * - STUDIO / MONOLITH: Crisp bordered container with BasicTextField and theme typography
 */
@Composable
fun ThemedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                maxLines = maxLines,
                keyboardOptions = keyboardOptions,
                label = label?.let { { Text(it) } },
                placeholder = placeholder?.let { { Text(it) } },
                modifier = modifier.fillMaxWidth(),
            )
        }

        AppThemeStyle.HYPEROS -> {
            MiuixTextField(
                value = value,
                onValueChange = onValueChange,
                label = label ?: placeholder.orEmpty(),
                textStyle = MiuixTheme.textStyles.main.copy(color = tokens.fgPrimary),
                singleLine = singleLine,
                maxLines = maxLines,
                modifier = modifier.fillMaxWidth(),
            )
        }

        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> {
            val fieldShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!label.isNullOrBlank()) {
                    Text(
                        text = if (isMonolith) label.uppercase() else label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = if (isMonolith) tokens.monoFont else MaterialTheme.typography.labelMedium.fontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = tokens.fgSecondary,
                    )
                }
                Surface(
                    shape = fieldShape,
                    color = tokens.track,
                    border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (value.isEmpty() && !placeholder.isNullOrBlank()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.fgMuted,
                                maxLines = maxLines,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            singleLine = singleLine,
                            maxLines = maxLines,
                            keyboardOptions = keyboardOptions,
                            cursorBrush = SolidColor(tokens.accent),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = tokens.fgPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Theme-native bottom sheet drag handle with press/hold animation and zero rectangular
 * Material 3 ripple box highlight. Uses [PointerEventPass.Initial] without consuming events
 * so sheet swipe-to-dismiss remains 100% native.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemedSheetDragHandle(
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val reducedMotion = LocalReducedMotion.current
    val motion = MaterialTheme.motionScheme
    var isHeld by remember { mutableStateOf(false) }

    val targetWidth = when (style) {
        AppThemeStyle.EXPRESSIVE -> if (isHeld && !reducedMotion) 44.dp else 32.dp
        AppThemeStyle.HYPEROS -> if (isHeld && !reducedMotion) 46.dp else 36.dp
        AppThemeStyle.STUDIO -> if (isHeld && !reducedMotion) 48.dp else 36.dp
        AppThemeStyle.MONOLITH -> if (isHeld && !reducedMotion) 44.dp else 32.dp
    }
    val targetHeight = when (style) {
        AppThemeStyle.EXPRESSIVE -> if (isHeld && !reducedMotion) 5.dp else 4.dp
        AppThemeStyle.HYPEROS -> if (isHeld && !reducedMotion) 4.5.dp else 4.dp
        AppThemeStyle.STUDIO -> if (isHeld && !reducedMotion) 2.5.dp else 2.dp
        AppThemeStyle.MONOLITH -> 2.dp
    }
    val targetColor = when (style) {
        AppThemeStyle.EXPRESSIVE ->
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isHeld) 0.72f else 0.40f)
        AppThemeStyle.HYPEROS ->
            tokens.fgMuted.copy(alpha = if (isHeld) 0.60f else 0.35f)
        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH ->
            if (isHeld) tokens.accent else tokens.border
    }

    val width by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = when {
            reducedMotion -> tween(100)
            style == AppThemeStyle.EXPRESSIVE -> motion.fastSpatialSpec()
            style == AppThemeStyle.STUDIO -> tween(160, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            style == AppThemeStyle.MONOLITH -> tween(110, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
            else -> tween(140)
        },
        label = "sheetHandleW",
    )
    val height by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = when {
            reducedMotion -> tween(100)
            style == AppThemeStyle.EXPRESSIVE -> motion.fastSpatialSpec()
            style == AppThemeStyle.STUDIO -> tween(160, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            else -> tween(110)
        },
        label = "sheetHandleH",
    )
    val handleColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = when {
            reducedMotion -> tween(100)
            style == AppThemeStyle.EXPRESSIVE -> motion.fastEffectsSpec()
            style == AppThemeStyle.STUDIO -> tween(140)
            else -> tween(100)
        },
        label = "sheetHandleColor",
    )

    val handleShape = if (style == AppThemeStyle.MONOLITH) RoundedCornerShape(1.dp) else CircleShape

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        isHeld = ev.changes.any { it.pressed }
                    }
                }
            }
            .padding(top = 12.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = width, height = height)
                .clip(handleShape)
                .background(handleColor),
        )
    }
}
