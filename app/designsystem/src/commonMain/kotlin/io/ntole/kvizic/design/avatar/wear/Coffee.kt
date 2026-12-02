package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.sqrt

internal fun DrawScope.dzezvaCrown(p: AvatarPalette) {
    drawPath(STEAM, p.grey, style = Stroke(STEAM_LINE, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(p.ink, HANDLE_FROM, HANDLE_TO, HANDLE_WIDTH + CROWN_LINE * 2, StrokeCap.Round)
    drawLine(p.brown, HANDLE_FROM, HANDLE_TO, HANDLE_WIDTH, StrokeCap.Round)
    inked(SPOUT, p.orange, p.ink)
    drawPath(BODY, p.orange)
    clipRect(left = SHADE_FROM, right = CROWN_GRID, bottom = CROWN_GRID) {
        drawPath(BODY, p.orangeDark.copy(alpha = SHADE))
    }
    drawPath(SHINE, p.cream.copy(alpha = SHINE_ALPHA), style = Stroke(SHINE_LINE, cap = StrokeCap.Round))
    drawPath(BODY, p.ink, style = Stroke(CROWN_LINE, join = StrokeJoin.Round, cap = StrokeCap.Round))
}

internal fun DrawScope.doughnutFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    inkedBand(ring, p.tan, p.ink)
    val glaze = glaze(ring)
    drawPath(glaze, p.blush)
    drawPath(glaze, p.ink, style = Stroke(ring.line, join = StrokeJoin.Round))
    ringArc(ring, p.cream.copy(alpha = SHINE_ALPHA), ring.radius(SHINE_RADIUS), SHINE_START, SHINE_SWEEP, SHINE_BAND)
    val colours = listOf(p.cream, p.blue, p.gold, p.green)
    SPRINKLES.forEachIndexed { i, (shift, tilt) ->
        val degrees = DRIP_START + (i + 0.5f) * FULL_TURN / DRIPS + shift
        val at = ring.point(ring.radius(if (i % 2 == 0) SPRINKLE_LOW else SPRINKLE_HIGH), degrees)
        val half = ring.point(SPRINKLE_HALF * ring.unit, degrees + tilt) - ring.center
        drawLine(colours[i % colours.size], at - half, at + half, ring.unit * SPRINKLE_WIDTH, StrokeCap.Round)
    }
}

private fun glaze(ring: FrameRing): Path =
    Path().apply {
        fillType = PathFillType.EvenOdd
        val steps = DRIPS * DRIP_STEPS
        for (i in 0 until steps) {
            val t = (i % DRIP_STEPS).toFloat() / DRIP_STEPS * 2 - 1
            val r = VALLEY + (PEAK - VALLEY) * sqrt(1 - t * t)
            val at = ring.point(ring.radius(r), DRIP_START + i * FULL_TURN / steps)
            if (i == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
        }
        close()
        addOval(Rect(ring.center, ring.radius(GLAZE_INNER)))
    }

private val STEAM by lazy { svg("M9.6 5.7q-1.2-1.3 0-2.6t0-2.3M13.4 5.7q-1.2-1.3 0-2.6") }
private val SPOUT by lazy { svg("M8.2 7.9 3.1 6.8Q4.8 10.3 9.3 11.1Z") }
private val BODY by lazy { svg("M4.5 21Q2.7 14.1 8.6 10.4L6.8 7H16.4L14.6 10.4Q20.7 14.1 18.9 21Q11.7 19.7 4.5 21Z") }
private val SHINE by lazy { svg("M6.4 18.4Q5.9 15.4 8.4 13") }

private val HANDLE_FROM = Offset(15f, 10.9f)
private val HANDLE_TO = Offset(21.6f, 6.3f)
private const val HANDLE_WIDTH = 2.4f
private const val STEAM_LINE = 1.3f
private const val SHADE_FROM = 11.9f
private const val SHADE = 0.4f
private const val SHINE_LINE = 1.1f
private const val SHINE_ALPHA = 0.6f

private const val DRIPS = 12
private const val DRIP_STEPS = 24
private const val DRIP_START = -90f
private const val VALLEY = 42.6f
private const val PEAK = 47.6f
private const val GLAZE_INNER = 40.6f
private const val SHINE_RADIUS = 42.2f
private const val SHINE_START = 195f
private const val SHINE_SWEEP = 50f
private const val SHINE_BAND = 1.8f
private const val SPRINKLE_LOW = 43.8f
private const val SPRINKLE_HIGH = 44.6f
private const val SPRINKLE_HALF = 1.8f
private const val SPRINKLE_WIDTH = 2.6f
private val SPRINKLES =
    listOf(
        2f to 20f,
        -3f to 80f,
        4f to -35f,
        -2f to 60f,
        3f to 0f,
        -4f to -60f,
        1f to 35f,
        -3f to 95f,
        4f to 10f,
        -2f to 70f,
        2f to -25f,
        -4f to 50f,
    )
