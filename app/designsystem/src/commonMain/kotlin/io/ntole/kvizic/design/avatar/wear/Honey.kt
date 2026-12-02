package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal fun DrawScope.honeyJarCrown(p: AvatarPalette) {
    inked(JAR, p.orange, p.ink) {
        drawRoundRect(p.gold, HONEY_AT, HONEY_SIZE, CornerRadius(HONEY_CORNER))
        drawLine(p.cream.copy(alpha = GLOSS_ALPHA), GLOSS_FROM, GLOSS_TO, GLOSS_LINE, StrokeCap.Round)
    }
    inked(JAR_DRIP, p.gold, p.ink)
    inked(CLOTH, p.blush, p.ink)
    drawPath(CLOTH_SHINE, p.cream.copy(alpha = SHINE_ALPHA), style = Stroke(GLOSS_LINE, cap = StrokeCap.Round))
    drawPath(STRING, p.ink, style = Stroke(STRING_LINE + CROWN_LINE, cap = StrokeCap.Round))
    drawPath(STRING, p.tan, style = Stroke(STRING_LINE, cap = StrokeCap.Round))
    drawPath(BOW, p.ink, style = Stroke(BOW_LINE, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal fun DrawScope.honeycombFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    drawCircle(p.gold, ring.middle, ring.center, style = Stroke(ring.width))
    val comb = Comb(ring)
    val cells = List(CELLS) { CELL_START + it * STEP }
    cells.forEachIndexed { k, at ->
        if (k in ORANGE_UPPER) drawPath(comb.half(comb.top, at), p.orange)
        if (k in ORANGE_LOWER) drawPath(comb.half(comb.low, at), p.orange)
        if (k in ORANGE) drawPath(comb.hex(at), p.orange)
        if (k in DARK) drawPath(comb.hex(at), p.orangeDark)
        if (k in GLINTS) {
            val from = ring.point(comb.mid + (comb.top - comb.mid) * GLINT_LOW, at - SIDE * GLINT_WIDE)
            val to = ring.point(comb.mid + (comb.top - comb.mid) * GLINT_HIGH, at - SIDE * GLINT_NARROW)
            drawLine(p.cream.copy(alpha = GLOSS_ALPHA), from, to, ring.line, StrokeCap.Round)
        }
    }
    val walls = Stroke(ring.line * WALL, join = StrokeJoin.Round)
    cells.forEach { at ->
        drawPath(comb.half(comb.top, at), p.ink, style = walls)
        drawPath(comb.half(comb.low, at), p.ink, style = walls)
    }
    drawCircle(p.ink, comb.top, ring.center, style = Stroke(ring.line))
    drawCircle(p.ink, comb.low, ring.center, style = Stroke(ring.line))
    DRIPS.forEach { (degrees, length) -> bandDrip(ring, degrees, length, p) }
    bee(ring, p)
}

private class Comb(
    private val ring: FrameRing,
) {
    val top = ring.outer - ring.line / 2
    val mid = ring.middle
    val low = ring.inner + ring.line / 2

    fun hex(at: Float): Path =
        polygon(
            mid to at - SIDE,
            top to at - SIDE / 2,
            top to at + SIDE / 2,
            mid to at + SIDE,
            low to at + SIDE / 2,
            low to at - SIDE / 2,
        )

    fun half(
        edge: Float,
        after: Float,
    ): Path {
        val at = after + STEP / 2
        return polygon(edge to at - SIDE, mid to at - SIDE / 2, mid to at + SIDE / 2, edge to at + SIDE)
    }

    private fun polygon(vararg corners: Pair<Float, Float>): Path =
        Path().apply {
            corners.forEachIndexed { i, (radius, degrees) ->
                val point = ring.point(radius, degrees)
                if (i == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
            }
            close()
        }
}

private fun DrawScope.bandDrip(
    ring: FrameRing,
    degrees: Float,
    length: Float,
    p: AvatarPalette,
) {
    val edge = ring.inner + ring.line / 2
    val path = drip(ring, edge, degrees, length)
    clipPath(disc(ring, edge + ring.line)) { drawPath(path, p.gold) }
    clipPath(disc(ring, edge)) { drawPath(path, p.ink, style = Stroke(ring.line, join = StrokeJoin.Round)) }
}

private fun disc(
    ring: FrameRing,
    radius: Float,
): Path = Path().apply { addOval(Rect(ring.center, radius)) }

private fun drip(
    ring: FrameRing,
    edge: Float,
    degrees: Float,
    length: Float,
): Path {
    val u = ring.unit
    val left = ring.point(edge, degrees - DRIP_SPREAD)
    val right = ring.point(edge, degrees + DRIP_SPREAD)
    val x = ring.point(edge, degrees).x
    val neck = maxOf(left.y, right.y) + DRIP_FILLET * u
    val reach = DRIP_CURL * u / (neck - minOf(left.y, right.y))
    val end = neck + length * u
    val tip = end + DRIP_END * u
    val thin = DRIP_NECK * u
    val wide = (DRIP_NECK + DRIP_SWELL) * u
    val swell = DRIP_SWELL * u
    val curl = DRIP_CURL * u
    return Path().apply {
        val back = ring.point(edge + ring.line * 2, degrees - DRIP_SPREAD)
        val front = ring.point(edge + ring.line * 2, degrees + DRIP_SPREAD)
        moveTo(back.x, back.y)
        lineTo(front.x, front.y)
        lineTo(right.x, right.y)
        val fromRight = right - along(degrees + DRIP_SPREAD) * (reach * (neck - right.y))
        cubicTo(fromRight.x, fromRight.y, x + thin, neck - curl, x + thin, neck)
        lineTo(x + wide, end)
        cubicTo(x + wide, tip, x + swell, tip, x, tip)
        cubicTo(x - swell, tip, x - wide, tip, x - wide, end)
        lineTo(x - thin, neck)
        val toLeft = left + along(degrees - DRIP_SPREAD) * (reach * (neck - left.y))
        cubicTo(x - thin, neck - curl, toLeft.x, toLeft.y, left.x, left.y)
        close()
    }
}

private fun along(degrees: Float): Offset {
    val radians = degrees * PI.toFloat() / HALF_TURN
    return Offset(-sin(radians), cos(radians))
}

private fun DrawScope.bee(
    ring: FrameRing,
    p: AvatarPalette,
) {
    val scale = min(ring.unit, ring.outer * BEE_SHARE)
    val at = ring.point(ring.outer + scale * BEE_OUT, BEE_DEGREES)
    withTransform({
        translate(at.x, at.y)
        scale(scale, scale, Offset.Zero)
    }) {
        rotate(BEE_TILT, Offset.Zero) {
            WINGS.forEach { (offset, tilt) ->
                rotate(tilt, offset) {
                    drawOval(p.cream, offset - WING_HALF, WING)
                    drawOval(p.ink, offset - WING_HALF, WING, style = Stroke(BEE_LINE))
                }
            }
            val body = Path().apply { addOval(Rect(-BODY_HALF, BEE_BODY)) }
            inked(body, p.gold, p.ink, BEE_LINE) {
                STRIPES.forEach { drawRect(p.ink, Offset(it, -BEE_BODY.height), Size(STRIPE, BEE_BODY.height * 2)) }
                drawCircle(p.ink, BEE_HEAD, HEAD_AT)
            }
        }
    }
}

private val JAR by lazy {
    svg(
        "M6.6 10.4H17.4Q19.7 10.4 19.7 12.8V18.4" +
            "Q19.7 20.9 17.3 20.9Q12 20.1 6.7 20.9Q4.3 20.9 4.3 18.4V12.8Q4.3 10.4 6.6 10.4Z",
    )
}
private val JAR_DRIP by lazy { svg("M16.8 11.6H20L20.2 14.8C21.3 15.8 20.9 18.2 18.9 18.2C17 18.2 16.6 16 17.6 15Z") }
private val CLOTH by lazy {
    svg(
        "M7 9C4.6 8.4 4.6 4.2 12 4C19.4 4.2 19.4 8.4 17 9L20.4 12.4Q19 13.8 17.7 12.7Q16.3 14 14.9 12.8" +
            "Q13.4 14.1 12 12.9Q10.6 14.1 9.1 12.8Q7.7 14 6.3 12.7Q5 13.8 3.6 12.4Z",
    )
}
private val CLOTH_SHINE by lazy { svg("M7.2 7Q7.6 5.4 10.2 5") }
private val STRING by lazy { svg("M6.4 9.2Q12 10.4 17.6 9.2") }
private val BOW by lazy {
    svg("M14.6 9.8Q13 7.8 12.6 9.4Q13.4 10.6 14.6 9.8Q16.4 8 16.6 9.6Q16 10.8 14.6 9.8L13.8 12M14.6 9.8L15.8 11.8")
}

private val HONEY_AT = Offset(4f, 10f)
private val HONEY_SIZE = Size(13.4f, 9.2f)
private val GLOSS_FROM = Offset(6.6f, 13.6f)
private val GLOSS_TO = Offset(6.6f, 17.6f)

private val DRIPS = listOf(225f to 3.4f, 315f to 1.8f)
private val DARK = setOf(2, 7)
private val ORANGE = setOf(4, 10)
private val GLINTS = setOf(1, 3, 6, 8, 11)
private val ORANGE_UPPER = setOf(0, 3, 6, 8, 11)
private val ORANGE_LOWER = setOf(2, 4, 7, 9)
private val WING = Size(5f, 3f)
private val WING_HALF = Offset(WING.width / 2, WING.height / 2)
private val WINGS = listOf(Offset(-1.9f, -4.8f) to 55f, Offset(2.3f, -4.8f) to -55f)
private val BEE_BODY = Size(9.6f, 7f)
private val BODY_HALF = Offset(BEE_BODY.width / 2, BEE_BODY.height / 2)
private val STRIPES = listOf(-0.4f, 2.4f)
private val HEAD_AT = Offset(-5.2f, 0f)

private const val HONEY_CORNER = 3f
private const val GLOSS_LINE = 1.4f
private const val GLOSS_ALPHA = 0.7f
private const val SHINE_ALPHA = 0.5f
private const val GLINT_LOW = 0.3f
private const val GLINT_HIGH = 0.5f
private const val GLINT_WIDE = 0.6f
private const val GLINT_NARROW = 0.15f
private const val STRING_LINE = 1.2f
private const val BOW_LINE = 0.8f

private const val CELLS = 12
private const val STEP = FULL_TURN / CELLS
private const val SIDE = STEP / 3
private const val CELL_START = -90f
private const val WALL = 0.85f
private const val DRIP_SPREAD = 8f
private const val DRIP_FILLET = 2.4f
private const val DRIP_CURL = 1.5f
private const val DRIP_NECK = 1.8f
private const val DRIP_SWELL = 0.4f
private const val DRIP_END = 2.8f
private const val BEE_SHARE = 0.03f
private const val BEE_OUT = 2f
private const val BEE_DEGREES = 135f
private const val BEE_TILT = -20f
private const val BEE_LINE = 1f
private const val BEE_HEAD = 2.8f
private const val STRIPE = 1.4f
