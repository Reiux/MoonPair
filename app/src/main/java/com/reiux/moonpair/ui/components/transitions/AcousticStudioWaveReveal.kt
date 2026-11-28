package com.reiux.moonpair.ui.components.transitions

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Bottom-to-top luxury hi-fi dual-harmonic soundwave curtain reveal for Acoustic Studio.
 * Punches out everything below the rising primary acoustic wave from [oldFrame],
 * then overlays a refracted ghost harmonic, metallic specular aura band, and floating shimmer motes.
 */
fun DrawScope.drawAcousticStudioWaveReveal(
    oldFrame: ImageBitmap,
    progress: Float,
    accentColor: Color,
    highlightColor: Color,
    deepColor: Color,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val p = progress.coerceIn(0f, 1f)
    val envelope = sin(p * PI).toFloat()
    val edgeFade = if (p > 0.88f) ((1f - p) / 0.12f).coerceIn(0f, 1f) else 1f
    val dstSize = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1))

    val twoPi = (2.0 * PI).toFloat()
    val maxAmp = 30.dp.toPx()
    val baseY = (h + maxAmp * 1.4f) - (h + maxAmp * 2.8f) * p
    val phase = p * 7.8f

    val amp1 = maxAmp * 0.70f * envelope
    val amp2 = maxAmp * 0.34f * envelope

    fun primaryWaveY(t: Float): Float =
        baseY +
            sin(t * twoPi * 1.25f + phase) * amp1 +
            sin(t * twoPi * 2.4f - phase * 1.3f) * amp2

    val ghostBaseY = baseY + 18.dp.toPx()
    val ghostPhase = phase * 0.85f + 1.4f
    val ghostAmp1 = maxAmp * 0.54f * envelope
    val ghostAmp2 = maxAmp * 0.26f * envelope

    val segments = 64
    val primaryStrokePath = Path()
    val revealPath = Path()
    val ghostStrokePath = Path()

    for (i in 0..segments) {
        val t = i.toFloat() / segments
        val x = w * t
        val y = primaryWaveY(t)
        val ghostY = ghostBaseY -
            sin(t * twoPi * 1.25f + ghostPhase) * ghostAmp1 +
            sin(t * twoPi * 2.4f - ghostPhase * 1.2f) * ghostAmp2

        if (i == 0) {
            primaryStrokePath.moveTo(x, y)
            revealPath.moveTo(x, y)
            ghostStrokePath.moveTo(x, ghostY)
        } else {
            primaryStrokePath.lineTo(x, y)
            revealPath.lineTo(x, y)
            ghostStrokePath.lineTo(x, ghostY)
        }
    }

    val bottomClearance = h + maxAmp * 2.8f
    revealPath.lineTo(w, bottomClearance)
    revealPath.lineTo(0f, bottomClearance)
    revealPath.close()

    clipPath(revealPath, clipOp = ClipOp.Difference) {
        drawImage(image = oldFrame, dstSize = dstSize)
    }

    if (edgeFade <= 0.01f) return

    // Wide soft vertical metallic aura band riding the rising primary wavefront
    val auraHalfHeight = 56.dp.toPx()
    val auraStartY = baseY - auraHalfHeight
    val auraEndY = baseY + auraHalfHeight
    val visibleTop = auraStartY.coerceAtLeast(0f)
    val visibleBottom = auraEndY.coerceAtMost(h)
    if (visibleBottom > visibleTop) {
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.22f to deepColor.copy(alpha = 0.14f * edgeFade),
                    0.44f to accentColor.copy(alpha = 0.22f * edgeFade),
                    0.56f to highlightColor.copy(alpha = 0.22f * edgeFade),
                    0.78f to accentColor.copy(alpha = 0.10f * edgeFade),
                    1.00f to Color.Transparent,
                ),
                startY = auraStartY,
                endY = auraEndY,
            ),
            topLeft = Offset(0f, visibleTop),
            size = Size(w, visibleBottom - visibleTop),
        )
    }

    // Secondary ghost harmonic wave (stereo-depth glass refraction trailing behind baseY)
    drawPath(
        path = ghostStrokePath,
        color = accentColor.copy(alpha = 0.24f * edgeFade),
        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = ghostStrokePath,
        color = highlightColor.copy(alpha = 0.50f * edgeFade),
        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Soft bloom stroke beneath the metallic crest
    drawPath(
        path = primaryStrokePath,
        color = accentColor.copy(alpha = 0.30f * edgeFade),
        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Crisp 5-stop metallic specular wave crest
    drawPath(
        path = primaryStrokePath,
        brush = Brush.horizontalGradient(
            colors = listOf(
                deepColor.copy(alpha = 0.88f * edgeFade),
                accentColor.copy(alpha = 0.94f * edgeFade),
                highlightColor.copy(alpha = 0.98f * edgeFade),
                accentColor.copy(alpha = 0.94f * edgeFade),
                deepColor.copy(alpha = 0.88f * edgeFade),
            ),
            startX = 0f,
            endX = w,
        ),
        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Deterministic luminous shimmer motes drifting gently along the primary wave crest
    val moteBaseAlpha = 0.45f * envelope * edgeFade
    if (moteBaseAlpha > 0.01f) {
        val moteCount = 10
        val verticalDriftSpan = 9.dp.toPx() * envelope
        for (index in 0 until moteCount) {
            val baseT = (index + 0.5f) / moteCount
            val horizontalDrift = sin(p * 3.4f + index * 1.37f) * 0.032f
            val t = (baseT + horizontalDrift).coerceIn(0.03f, 0.97f)
            val x = w * t
            val y = primaryWaveY(t) + cos(p * 5.2f + index * 2.13f) * verticalDriftSpan
            val sizeWave = 0.5f + 0.5f * sin(index * 1.91f + p * 4.2f)
            val moteRadius = (1.5f + 0.9f * sizeWave).dp.toPx()
            val twinkle = 0.72f + 0.28f * sin(p * 6.4f + index * 1.73f)
            val moteAlpha = (moteBaseAlpha * twinkle).coerceIn(0f, 1f)
            val moteColor = if (index % 2 == 0) highlightColor else accentColor

            drawCircle(
                color = moteColor.copy(alpha = moteAlpha * 0.35f),
                radius = moteRadius * 2.1f,
                center = Offset(x, y),
            )
            drawCircle(
                color = moteColor.copy(alpha = moteAlpha),
                radius = moteRadius,
                center = Offset(x, y),
            )
        }
    }
}

/**
 * Velvety metallic radial iris bloom for Acoustic Studio accent swaps (Champagne Gold <-> Studio Cyan).
 * Punches out an expanding circular iris from [oldFrame] and frames it with a dual-ring metallic halo.
 */
fun DrawScope.drawStudioAccentIrisReveal(
    oldFrame: ImageBitmap,
    progress: Float,
    originInRoot: Offset?,
    accentColor: Color,
    highlightColor: Color,
    deepColor: Color,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val p = progress.coerceIn(0f, 1f)
    val edgeFade = if (p > 0.88f) ((1f - p) / 0.12f).coerceIn(0f, 1f) else 1f
    val dstSize = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1))

    val center = originInRoot ?: Offset(w * 0.5f, h * 0.5f)
    val farthestCorner = max(
        max(hypot(center.x, center.y), hypot(w - center.x, center.y)),
        max(hypot(center.x, h - center.y), hypot(w - center.x, h - center.y)),
    )
    val maxRadius = farthestCorner + 28.dp.toPx()
    val radius = maxRadius * p

    val revealPath = Path().apply {
        if (radius > 0f) {
            addOval(
                Rect(
                    left = center.x - radius,
                    top = center.y - radius,
                    right = center.x + radius,
                    bottom = center.y + radius,
                ),
            )
        }
    }

    clipPath(revealPath, clipOp = ClipOp.Difference) {
        drawImage(image = oldFrame, dstSize = dstSize)
    }

    if (radius <= 2f || edgeFade <= 0.01f) return

    // Outer soft aura
    drawCircle(
        color = accentColor.copy(alpha = 0.24f * edgeFade),
        radius = radius,
        center = center,
        style = Stroke(width = 14.dp.toPx()),
    )

    // Primary metallic sweep ring
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                deepColor.copy(alpha = 0.88f * edgeFade),
                accentColor.copy(alpha = 0.94f * edgeFade),
                highlightColor.copy(alpha = 0.98f * edgeFade),
                accentColor.copy(alpha = 0.94f * edgeFade),
                deepColor.copy(alpha = 0.88f * edgeFade),
            ),
            center = center,
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 2.6.dp.toPx()),
    )

    // Delicate trailing inner echo ring
    drawCircle(
        color = highlightColor.copy(alpha = 0.42f * edgeFade),
        radius = (radius - 12.dp.toPx()).coerceAtLeast(1f),
        center = center,
        style = Stroke(width = 1.dp.toPx()),
    )
}
