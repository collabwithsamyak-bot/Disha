package com.disha.app.ui.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Deterministic seeded ink geometry engine modeled after Looseleaf's drawing recipe architecture.
 * Every contour is reproducible for a given [seed], preventing flicker across Compose recompositions.
 */
object SketchInkEngine {

    private class SeededPrng(seed: Int) {
        private var state: Long = (seed.toLong() xor 0x5DEECE66DL) and ((1L shl 48) - 1L)

        fun nextFloat(): Float {
            state = (state * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1L)
            return ((state ushr 24).toFloat() / (1 shl 24).toFloat())
        }

        fun signed(amplitude: Float): Float = (nextFloat() * 2f - 1f) * amplitude
    }

    /**
     * Builds an organic hand-drawn rounded rectangle path with slight natural pen wobble.
     */
    fun buildSketchRoundedRectPath(
        width: Float,
        height: Float,
        cornerRadius: Float,
        seed: Int,
        wobblePx: Float = 1.6f,
        insetPx: Float = 1.5f,
    ): Path {
        val rng = SeededPrng(seed)
        val left = insetPx
        val top = insetPx
        val right = (width - insetPx).coerceAtLeast(left + 4f)
        val bottom = (height - insetPx).coerceAtLeast(top + 4f)
        val r = cornerRadius.coerceAtMost((right - left) / 2.2f).coerceAtMost((bottom - top) / 2.2f)

        val jTLx = left + rng.signed(wobblePx * 0.5f)
        val jTLy = top + rng.signed(wobblePx * 0.5f)
        val jTRx = right + rng.signed(wobblePx * 0.5f)
        val jTRy = top + rng.signed(wobblePx * 0.5f)
        val jBRx = right + rng.signed(wobblePx * 0.5f)
        val jBRy = bottom + rng.signed(wobblePx * 0.5f)
        val jBLx = left + rng.signed(wobblePx * 0.5f)
        val jBLy = bottom + rng.signed(wobblePx * 0.5f)

        return Path().apply {
            moveTo(jTLx + r, jTLy)
            // Top edge with subtle organic bow
            quadraticTo(
                (jTLx + jTRx) * 0.5f,
                jTLy + rng.signed(wobblePx),
                jTRx - r,
                jTRy
            )
            // Top-right corner
            quadraticTo(jTRx, jTRy, jTRx, jTRy + r)
            // Right edge
            quadraticTo(
                jTRx + rng.signed(wobblePx),
                (jTRy + jBRy) * 0.5f,
                jBRx,
                jBRy - r
            )
            // Bottom-right corner
            quadraticTo(jBRx, jBRy, jBRx - r, jBRy)
            // Bottom edge
            quadraticTo(
                (jBRx + jBLx) * 0.5f,
                jBRy + rng.signed(wobblePx),
                jBLx + r,
                jBLy
            )
            // Bottom-left corner
            quadraticTo(jBLx, jBLy, jBLx, jBLy - r)
            // Left edge
            quadraticTo(
                jBLx + rng.signed(wobblePx),
                (jBLy + jTLy) * 0.5f,
                jTLx,
                jTLy + r
            )
            // Top-left corner
            quadraticTo(jTLx, jTLy, jTLx + r, jTLy)
            close()
        }
    }

    /**
     * Builds a subtle organic hand-drawn line (for dividers and underlined headings).
     */
    fun buildWavyLinePath(
        startX: Float,
        endX: Float,
        y: Float,
        seed: Int,
        amplitudePx: Float = 1.8f,
        segments: Int = 6,
    ): Path {
        val rng = SeededPrng(seed)
        val segCount = segments.coerceAtLeast(2)
        val step = (endX - startX) / segCount
        return Path().apply {
            moveTo(startX, y + rng.signed(amplitudePx * 0.4f))
            for (i in 0 until segCount) {
                val x1 = startX + step * (i + 0.5f)
                val x2 = startX + step * (i + 1f)
                val cy = y + rng.signed(amplitudePx)
                val ey = y + rng.signed(amplitudePx * 0.5f)
                quadraticTo(x1, cy, x2, ey)
            }
        }
    }

    /**
     * Builds an organic hand-drawn circle (for radio buttons, avatars, and badges).
     */
    fun buildSketchCirclePath(
        center: Offset,
        radius: Float,
        seed: Int,
        wobblePx: Float = 1.2f,
    ): Path {
        val rng = SeededPrng(seed)
        val points = 12
        val coords = List(points) { i ->
            val angle = (2.0 * PI * i / points)
            val r = radius + rng.signed(wobblePx)
            Offset(
                x = center.x + (cos(angle) * r).toFloat(),
                y = center.y + (sin(angle) * r).toFloat(),
            )
        }
        return Path().apply {
            val startMid = Offset(
                (coords.last().x + coords.first().x) / 2f,
                (coords.last().y + coords.first().y) / 2f
            )
            moveTo(startMid.x, startMid.y)
            for (i in coords.indices) {
                val curr = coords[i]
                val next = coords[(i + 1) % coords.size]
                val mid = Offset((curr.x + next.x) / 2f, (curr.y + next.y) / 2f)
                quadraticTo(curr.x, curr.y, mid.x, mid.y)
            }
            close()
        }
    }

    /**
     * Builds a fountain-pen style checkmark inside a square of [size].
     */
    fun buildSketchCheckmarkPath(size: Float, seed: Int): Path {
        val rng = SeededPrng(seed)
        val start = Offset(size * 0.22f, size * 0.54f + rng.signed(size * 0.03f))
        val mid = Offset(size * 0.43f, size * 0.74f + rng.signed(size * 0.03f))
        val end = Offset(size * 0.80f, size * 0.26f + rng.signed(size * 0.03f))
        return Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(
                (start.x + mid.x) / 2f,
                (start.y + mid.y) / 2f + size * 0.03f,
                mid.x,
                mid.y
            )
            quadraticTo(
                (mid.x + end.x) / 2f - size * 0.02f,
                (mid.y + end.y) / 2f + size * 0.02f,
                end.x,
                end.y
            )
        }
    }
}

fun Modifier.sketchSurface(
    fillColor: Color,
    strokeColor: Color,
    shadowColor: Color = Color.Transparent,
    cornerRadius: Dp = 14.dp,
    strokeWidth: Dp = 1.5.dp,
    wobble: Dp = 1.5.dp,
    shadowOffset: Dp = 2.dp,
    seed: Int = 101,
): Modifier = drawBehind {
    val radiusPx = cornerRadius.toPx()
    val strokePx = strokeWidth.toPx()
    val wobblePx = wobble.toPx()
    val shadowPx = shadowOffset.toPx()

    if (shadowColor != Color.Transparent && shadowPx > 0f) {
        val shadowPath = SketchInkEngine.buildSketchRoundedRectPath(
            width = size.width,
            height = size.height,
            cornerRadius = radiusPx,
            seed = seed + 17,
            wobblePx = wobblePx * 0.6f,
            insetPx = strokePx,
        )
        shadowPath.translate(Offset(shadowPx, shadowPx))
        drawPath(path = shadowPath, color = shadowColor)
    }

    val borderPath = SketchInkEngine.buildSketchRoundedRectPath(
        width = size.width,
        height = size.height,
        cornerRadius = radiusPx,
        seed = seed,
        wobblePx = wobblePx,
        insetPx = strokePx,
    )
    drawPath(path = borderPath, color = fillColor)
    drawPath(
        path = borderPath,
        color = strokeColor,
        style = Stroke(
            width = strokePx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}
