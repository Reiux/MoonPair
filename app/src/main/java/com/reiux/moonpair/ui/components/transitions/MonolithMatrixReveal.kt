package com.reiux.moonpair.ui.components.transitions

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Monolith industrial hardware dot-matrix shutter reveal: clips away [oldFrame]
 * through a solid top wipe preceded by a staggered LED dot-matrix transition band,
 * led by a crimson telemetry scan beam with trailing OLED glow and reticle ticks.
 */
fun DrawScope.drawMonolithMatrixReveal(
    oldFrame: ImageBitmap,
    progress: Float,
    crimsonColor: Color,
    crimsonBright: Color,
    isDark: Boolean,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val p = progress.coerceIn(0f, 1f)
    val edgeFade = if (p > 0.88f) ((1f - p) / 0.12f).coerceIn(0f, 1f) else 1f

    val bandHeight = 52.dp.toPx()
    val scanY = (h + bandHeight) * p
    val solidCutY = (scanY - bandHeight).coerceIn(0f, h)

    val revealPath = Path()
    if (solidCutY > 0f) {
        revealPath.addRect(Rect(0f, 0f, w, solidCutY))
    }

    val cellPitch = 13.dp.toPx()
    val bandMinY = solidCutY - cellPitch
    val bandMaxY = min(scanY + cellPitch, h)
    if (cellPitch > 0f && bandMaxY >= bandMinY) {
        val colCount = ceil(w / cellPitch).toInt()
        val rowStart = floor(bandMinY / cellPitch - 0.5f).toInt().coerceAtLeast(0)
        val rowEnd = floor(bandMaxY / cellPitch - 0.5f).toInt()

        if (rowEnd >= rowStart) {
            for (col in 0 until colCount) {
                val cx = (col + 0.5f) * cellPitch
                val phaseOffset = 0.08f * sin(col * 0.85f)
                for (row in rowStart..rowEnd) {
                    val cy = (row + 0.5f) * cellPitch
                    if (cy < bandMinY || cy > bandMaxY) continue

                    val localT = ((scanY - cy) / bandHeight + phaseOffset).coerceIn(0f, 1f)
                    if (localT > 0.04f) {
                        val cellRadius = (cellPitch * 0.62f) * localT
                        revealPath.addOval(
                            Rect(
                                left = cx - cellRadius,
                                top = cy - cellRadius,
                                right = cx + cellRadius,
                                bottom = cy + cellRadius,
                            ),
                        )
                    }
                }
            }
        }
    }

    val dstSize = IntSize(
        width = w.roundToInt().coerceAtLeast(1),
        height = h.roundToInt().coerceAtLeast(1),
    )

    clipPath(revealPath, clipOp = ClipOp.Difference) {
        drawImage(image = oldFrame, dstSize = dstSize)
    }

    val beamY = scanY.coerceIn(0f, h)
    if (scanY in 1f..(h + 8.dp.toPx()) && edgeFade > 0.01f) {
        // Trailing crimson OLED glow above the scan beam
        val glowHeight = 32.dp.toPx()
        val glowTop = (beamY - glowHeight).coerceAtLeast(0f)
        val visibleGlowHeight = (beamY - glowTop).coerceAtLeast(0f)
        if (visibleGlowHeight > 0f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        crimsonColor.copy(alpha = 0.28f * edgeFade),
                    ),
                    startY = beamY - glowHeight,
                    endY = beamY,
                ),
                topLeft = Offset(0f, glowTop),
                size = Size(w, visibleGlowHeight),
            )
        }

        // Subtle monochrome micro-highlight hairline 6dp above the beam
        val hairlineY = beamY - 6.dp.toPx()
        if (hairlineY >= 0f) {
            val highlightColor = if (isDark) Color.White else Color.Black
            drawLine(
                color = highlightColor.copy(alpha = 0.16f * edgeFade),
                start = Offset(0f, hairlineY),
                end = Offset(w, hairlineY),
                strokeWidth = 1.dp.toPx(),
            )
        }

        // Razor-sharp crimson telemetry scan beam
        drawLine(
            color = crimsonColor.copy(alpha = 0.96f * edgeFade),
            start = Offset(0f, beamY),
            end = Offset(w, beamY),
            strokeWidth = 2.4.dp.toPx(),
        )

        // Left & right hardware reticle corner ticks
        val tickInset = 12.dp.toPx()
        val tickHalfHeight = 6.dp.toPx()
        val tickTop = (beamY - tickHalfHeight).coerceAtLeast(0f)
        val tickBottom = (beamY + tickHalfHeight).coerceAtMost(h)
        val tickStrokeWidth = 2.dp.toPx()
        val tickColor = crimsonBright.copy(alpha = 0.95f * edgeFade)

        if (w > tickInset * 2f) {
            drawLine(
                color = tickColor,
                start = Offset(tickInset, tickTop),
                end = Offset(tickInset, tickBottom),
                strokeWidth = tickStrokeWidth,
            )
            drawLine(
                color = tickColor,
                start = Offset(w - tickInset, tickTop),
                end = Offset(w - tickInset, tickBottom),
                strokeWidth = tickStrokeWidth,
            )
        }

        // Evenly spaced dot-matrix telemetry pips riding 4dp above the scan beam
        val pipY = beamY - 4.dp.toPx()
        if (pipY >= 0f) {
            val pipSpacing = 16.dp.toPx()
            val pipRadius = 1.6.dp.toPx()
            val pipColor = crimsonBright.copy(alpha = 0.86f * edgeFade)
            val usableSpan = (w - tickInset * 2f) - pipSpacing
            if (usableSpan > 0f) {
                val pipCount = (usableSpan / pipSpacing).toInt() + 1
                val totalSpan = (pipCount - 1) * pipSpacing
                val startX = (w - totalSpan) * 0.5f
                for (i in 0 until pipCount) {
                    drawCircle(
                        color = pipColor,
                        radius = pipRadius,
                        center = Offset(startX + i * pipSpacing, pipY),
                    )
                }
            }
        }
    }
}
