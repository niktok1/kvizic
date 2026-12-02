package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal class FrameRing(
    val center: Offset,
    val outer: Float,
    val width: Float,
) {
    val inner: Float = outer - width
    val middle: Float = outer - width / 2
    val unit: Float = width / SKETCH_BAND
    val line: Float = SKETCH_LINE * unit

    fun radius(sketchRadius: Float): Float = outer - (SKETCH_OUTER - sketchRadius) * unit

    fun point(
        radius: Float,
        degrees: Float,
    ): Offset {
        val radians = degrees * PI / HALF_TURN
        return center + Offset(cos(radians).toFloat() * radius, sin(radians).toFloat() * radius)
    }
}

internal fun DrawScope.onRing(
    ring: FrameRing,
    radius: Float,
    at: Float,
    turn: Float = 0f,
    draw: DrawScope.() -> Unit,
) {
    val point = ring.point(ring.radius(radius), at)
    withTransform({
        translate(point.x, point.y)
        rotate(turn, Offset.Zero)
        scale(ring.unit, ring.unit, Offset.Zero)
    }) { draw() }
}

internal fun DrawScope.onSketch(
    ring: FrameRing,
    x: Float,
    y: Float,
    turn: Float = 0f,
    draw: DrawScope.() -> Unit,
) {
    val dx = x - SKETCH_CENTER
    val dy = y - SKETCH_CENTER
    onRing(ring, hypot(dx, dy), (atan2(dy, dx) * HALF_TURN / PI).toFloat(), turn, draw)
}

internal fun DrawScope.ringArc(
    ring: FrameRing,
    color: Color,
    radius: Float,
    start: Float,
    sweep: Float,
    width: Float,
) {
    val box = Rect(ring.center, radius)
    drawArc(color, start, sweep, false, box.topLeft, box.size, style = Stroke(width * ring.unit, cap = StrokeCap.Round))
}

internal fun DrawScope.inkedBand(
    ring: FrameRing,
    fill: Color,
    ink: Color,
) {
    drawCircle(ink, ring.middle, ring.center, style = Stroke(ring.width))
    drawCircle(fill, ring.middle, ring.center, style = Stroke(ring.width - ring.line * 2))
}

internal fun DrawScope.inked(
    path: Path,
    fill: Color,
    ink: Color,
    line: Float = CROWN_LINE,
    inside: (DrawScope.() -> Unit)? = null,
) {
    drawPath(path, fill)
    inside?.let { clipPath(path, block = it) }
    drawPath(path, ink, style = Stroke(line, join = StrokeJoin.Round, cap = StrokeCap.Round))
}

internal fun svg(data: String): Path = PathParser().parsePathString(data).toPath()

internal const val CROWN_LINE = 1.1f
internal const val CROWN_GRID = 24f

internal const val FULL_TURN = 360f
internal const val HALF_TURN = 180f
internal const val QUARTER_TURN = 90f
internal const val SKETCH_OUTER = 49f
internal const val SKETCH_BAND = 9f

private const val SKETCH_CENTER = 60f
private const val SKETCH_LINE = 1.2f
