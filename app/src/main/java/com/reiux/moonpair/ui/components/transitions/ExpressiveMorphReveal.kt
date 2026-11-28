package com.reiux.moonpair.ui.components.transitions

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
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

private const val LOBE_COUNT = 9
private val TWO_PI = (2.0 * PI).toFloat()

/**
 * Material 3 Expressive 9-lobed scalloped blossom reveal that organically rotates
 * and relaxes into a soft circle as it clears the viewport, accented with layered
 * Monet tonal petal strokes along the blooming frontier.
 */
fun DrawScope.drawExpressiveMorphReveal(
    oldFrame: ImageBitmap,
    progress: Float,
    originInRoot: Offset?,
    primaryColor: Color,
    tertiaryColor: Color,
    containerColor: Color,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val center = originInRoot ?: Offset(w * 0.5f, h * 0.5f)
    val maxRadius = max(
        max(hypot(center.x, center.y), hypot(w - center.x, center.y)),
        max(hypot(center.x, h - center.y), hypot(w - center.x, h - center.y)),
    ) + 36.dp.toPx()

    val p = progress.coerceIn(0f, 1f)
    val radius = maxRadius * p
    val lobeAmplitude = 0.088f * (1f - (p * 0.82f)).coerceAtLeast(0.012f)
    val rotationRad = p * 0.65f

    val primaryBlossomPath = buildBlossomPath(
        cx = center.x,
        cy = center.y,
        baseR = radius,
        amp = lobeAmplitude,
        rotRad = rotationRad,
    )

    val dstSize = IntSize(
        width = w.roundToInt().coerceAtLeast(1),
        height = h.roundToInt().coerceAtLeast(1),
    )

    clipPath(primaryBlossomPath, clipOp = ClipOp.Difference) {
        drawImage(image = oldFrame, dstSize = dstSize)
    }

    val edgeFade = if (p > 0.86f) ((1f - p) / 0.14f).coerceIn(0f, 1f) else 1f
    if (radius > 2f && edgeFade > 0.01f) {
        // Outer soft scalloped halo stroke
        drawPath(
            path = primaryBlossomPath,
            color = containerColor.copy(alpha = 0.34f * edgeFade),
            style = Stroke(width = 14.dp.toPx(), join = StrokeJoin.Round),
        )

        // Counter-rotated subtle secondary scalloped petal ribbon
        val secondaryBlossomPath = buildBlossomPath(
            cx = center.x,
            cy = center.y,
            baseR = radius * 0.965f,
            amp = lobeAmplitude,
            rotRad = -p * 0.40f,
        )
        drawPath(
            path = secondaryBlossomPath,
            color = tertiaryColor.copy(alpha = 0.42f * edgeFade),
            style = Stroke(width = 4.5.dp.toPx(), join = StrokeJoin.Round),
        )

        // Crisp primary scalloped rim
        drawPath(
            path = primaryBlossomPath,
            color = primaryColor.copy(alpha = 0.90f * edgeFade),
            style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round),
        )

        // Soft inner specular highlight
        val innerRadius = (radius - 2.dp.toPx()).coerceAtLeast(1f)
        val innerSpecularPath = buildBlossomPath(
            cx = center.x,
            cy = center.y,
            baseR = innerRadius,
            amp = lobeAmplitude,
            rotRad = rotationRad,
        )
        drawPath(
            path = innerSpecularPath,
            color = Color.White.copy(alpha = 0.50f * edgeFade),
            style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round),
        )
    }
}

private fun buildBlossomPath(
    cx: Float,
    cy: Float,
    baseR: Float,
    amp: Float,
    rotRad: Float,
    samples: Int = 108,
): Path {
    val path = Path()
    if (baseR <= 0f || samples < 3) return path

    val step = TWO_PI / samples
    for (i in 0 until samples) {
        val theta = i * step
        val r = baseR * (1f + amp * cos(LOBE_COUNT * (theta - rotRad)))
        val x = cx + r * cos(theta)
        val y = cy + r * sin(theta)
        if (i == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    path.close()
    return path
}
