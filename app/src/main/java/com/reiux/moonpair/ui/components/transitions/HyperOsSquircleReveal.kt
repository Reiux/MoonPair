package com.reiux.moonpair.ui.components.transitions

import androidx.compose.ui.geometry.Offset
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
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * HyperOS 2/3 "Alive" Aurora Light-Beam + Liquid Glass Prism Sweep:
 * A curved, volumetric diagonal aurora curtain (indigo -> electric blue -> icy cyan -> pearlescent white)
 * glides smoothly across the viewport from the tap side, framed by a subtle Liquid Glass chromatic
 * dispersion rim (cyan / white specular core / soft violet refraction) and a trailing frosted veil.
 */
fun DrawScope.drawHyperOsSquircleReveal(
    oldFrame: ImageBitmap,
    progress: Float,
    originInRoot: Offset?,
    primaryColor: Color,
    highlightColor: Color,
    deepColor: Color,
    isDark: Boolean = true,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val p = progress.coerceIn(0f, 1f)
    val dstSize = IntSize(
        width = w.roundToInt().coerceAtLeast(1),
        height = h.roundToInt().coerceAtLeast(1),
    )

    // Choose diagonal sweep direction anchored to tap side so it feels directly connected to the touch
    val tapX = originInRoot?.x ?: (w * 0.5f)
    val fromRight = tapX > w * 0.52f
    // Unit direction vector (dx, dy) along the sweep axis (~24 deg off vertical)
    val angleRad = if (fromRight) (PI * 0.63).toFloat() else (PI * 0.37).toFloat()
    val dx = cos(angleRad)
    val dy = sin(angleRad)
    // Perpendicular tangent vector along the frontier line
    val tx = -dy
    val ty = dx

    // Project all 4 viewport corners onto (dx, dy) to find exact min/max sweep bounds
    val corners = arrayOf(
        0f to 0f,
        w to 0f,
        0f to h,
        w to h,
    )
    var minProj = Float.POSITIVE_INFINITY
    var maxProj = Float.NEGATIVE_INFINITY
    var minTang = Float.POSITIVE_INFINITY
    var maxTang = Float.NEGATIVE_INFINITY
    for ((cx, cy) in corners) {
        val proj = cx * dx + cy * dy
        val tang = cx * tx + cy * ty
        if (proj < minProj) minProj = proj
        if (proj > maxProj) maxProj = proj
        if (tang < minTang) minTang = tang
        if (tang > maxTang) maxTang = tang
    }

    val pad = 76.dp.toPx()
    val sweepStart = minProj - pad
    val sweepEnd = maxProj + pad
    val curProj = sweepStart + (sweepEnd - sweepStart) * p

    val tangMid = (minTang + maxTang) * 0.5f
    val tangHalfSpan = (maxTang - minTang) * 0.5f + 64.dp.toPx()

    // Organic HyperOS "Alive" lens bow: swells softly mid-sweep and relaxes cleanly near edges
    val envelope = sin(p * PI).toFloat().coerceIn(0f, 1f)
    val bowAmp = 54.dp.toPx() * (0.28f + 0.72f * envelope)
    val ripplePhase = p * 4.2f
    val rippleAmp = 7.dp.toPx() * envelope

    val segments = 56
    val frontierPts = ArrayList<Offset>(segments + 1)
    for (i in 0..segments) {
        val u = (i.toFloat() / segments) * 2f - 1f // -1..+1 across tangent span
        val tang = tangMid + u * tangHalfSpan
        // Smooth cosine arch + gentle secondary harmonic for fluid glass-curtain feel
        val arch = cos(u * (PI * 0.5).toFloat()).coerceAtLeast(0f)
        val localProj = curProj + arch * bowAmp + sin(u * PI.toFloat() * 1.4f + ripplePhase) * rippleAmp
        val x = localProj * dx + tang * tx
        val y = localProj * dy + tang * ty
        frontierPts.add(Offset(x, y))
    }

    // Build revealed-region polygon (everything behind the frontier back to sweepStart - extra margin)
    val backProj = sweepStart - 160.dp.toPx()
    val revealPath = Path().apply {
        val first = frontierPts.first()
        moveTo(first.x, first.y)
        for (i in 1 until frontierPts.size) {
            val pt = frontierPts[i]
            lineTo(pt.x, pt.y)
        }
        val endTang = tangMid + tangHalfSpan
        val startTang = tangMid - tangHalfSpan
        lineTo(backProj * dx + endTang * tx, backProj * dy + endTang * ty)
        lineTo(backProj * dx + startTang * tx, backProj * dy + startTang * ty)
        close()
    }

    // Clip out the revealed HyperOS region from the outgoing frame snapshot
    clipPath(revealPath, clipOp = ClipOp.Difference) {
        drawImage(image = oldFrame, dstSize = dstSize)
    }

    val edgeFade = when {
        p < 0.06f -> (p / 0.06f).coerceIn(0f, 1f)
        p > 0.84f -> ((1f - p) / 0.16f).coerceIn(0f, 1f)
        else -> 1f
    }
    if (edgeFade <= 0.01f) return

    val frontierPath = Path().apply {
        moveTo(frontierPts[0].x, frontierPts[0].y)
        for (i in 1 until frontierPts.size) {
            lineTo(frontierPts[i].x, frontierPts[i].y)
        }
    }

    // Build a shifted frontier path offset along the sweep normal (dx, dy)
    fun shiftedPath(offsetPx: Float): Path = Path().apply {
        val ox = dx * offsetPx
        val oy = dy * offsetPx
        moveTo(frontierPts[0].x + ox, frontierPts[0].y + oy)
        for (i in 1 until frontierPts.size) {
            lineTo(frontierPts[i].x + ox, frontierPts[i].y + oy)
        }
    }

    // 1. Wide volumetric HyperOS Aurora trail behind the frontier (soft indigo -> electric blue -> icy cyan)
    val trailDepth = 74.dp.toPx()
    val auroraTrailPath = Path().apply {
        moveTo(frontierPts[0].x, frontierPts[0].y)
        for (i in 1 until frontierPts.size) {
            lineTo(frontierPts[i].x, frontierPts[i].y)
        }
        for (i in frontierPts.lastIndex downTo 0) {
            lineTo(frontierPts[i].x - dx * trailDepth, frontierPts[i].y - dy * trailDepth)
        }
        close()
    }
    val midPt = frontierPts[frontierPts.size / 2]
    val trailAlpha = if (isDark) 0.42f else 0.30f
    val icyCyan = Color(0xFF67E8F9)
    val auroraViolet = Color(0xFF818CF8)

    drawPath(
        path = auroraTrailPath,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to icyCyan.copy(alpha = 0.0f),
                0.28f to deepColor.copy(alpha = trailAlpha * 0.45f * edgeFade),
                0.68f to primaryColor.copy(alpha = trailAlpha * 0.85f * edgeFade),
                0.92f to highlightColor.copy(alpha = trailAlpha * edgeFade),
                1.00f to Color.White.copy(alpha = (if (isDark) 0.24f else 0.38f) * edgeFade),
            ),
            start = Offset(midPt.x - dx * trailDepth, midPt.y - dy * trailDepth),
            end = Offset(midPt.x + dx * 4.dp.toPx(), midPt.y + dy * 4.dp.toPx()),
        ),
    )

    // 2. Soft frosted leading halo ahead of the glass frontier
    drawPath(
        path = shiftedPath(6.dp.toPx()),
        color = primaryColor.copy(alpha = (if (isDark) 0.22f else 0.16f) * edgeFade),
        style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // 3. Liquid Glass chromatic prism dispersion rim (trailing soft violet + leading icy cyan)
    val dispersionOffset = 3.5.dp.toPx()
    drawPath(
        path = shiftedPath(-dispersionOffset),
        color = auroraViolet.copy(alpha = (if (isDark) 0.55f else 0.40f) * edgeFade),
        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = shiftedPath(dispersionOffset),
        color = icyCyan.copy(alpha = (if (isDark) 0.62f else 0.48f) * edgeFade),
        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // 4. Primary luminous HyperOS electric-blue / pearlescent specular edge
    val startEdge = frontierPts.first()
    val endEdge = frontierPts.last()
    drawPath(
        path = frontierPath,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to primaryColor.copy(alpha = 0.45f * edgeFade),
                0.30f to highlightColor.copy(alpha = 0.92f * edgeFade),
                0.50f to Color.White.copy(alpha = (if (isDark) 0.94f else 0.98f) * edgeFade),
                0.70f to icyCyan.copy(alpha = 0.88f * edgeFade),
                1.00f to primaryColor.copy(alpha = 0.45f * edgeFade),
            ),
            start = startEdge,
            end = endEdge,
        ),
        style = Stroke(width = 3.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // 5. Crisp trailing glass echo filament
    drawPath(
        path = shiftedPath(-11.dp.toPx()),
        color = highlightColor.copy(alpha = (if (isDark) 0.34f else 0.28f) * edgeFade),
        style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}
