package io.ntole.kvizic.design.avatar.wild

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import io.ntole.kvizic.design.avatar.FINE
import io.ntole.kvizic.design.avatar.LINE
import io.ntole.kvizic.design.avatar.MIDDLE
import io.ntole.kvizic.design.avatar.art
import io.ntole.kvizic.design.avatar.circle
import io.ntole.kvizic.design.avatar.ellipse
import io.ntole.kvizic.design.avatar.line
import io.ntole.kvizic.design.avatar.shape
import io.ntole.kvizic.design.avatar.triangle
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun crocodile(p: AvatarPalette): ImageVector =
    art("crocodile") {
        SIDES.forEach { side ->
            shape(p.green, p.ink) { circle(MIDDLE + side * CROCODILE_EYE_APART, CROCODILE_EYE_Y, CROCODILE_BUMP) }
        }
        shape(p.cream, p.ink, width = FINE) { SIDES.forEach { crocodileTeeth(it) } }
        shape(p.green, p.ink) { crocodileHead() }
        CROCODILE_SCUTES.forEach { (row, size) ->
            row.forEach { (x, y) -> shape(p.greenDark) { ellipse(x, y, size, size * 0.75f) } }
        }
        listOf(21.4f, 26.6f).forEach { x -> shape(p.ink) { ellipse(x, 41.4f, 1.2f, 1.6f) } }
        SIDES.forEach { side ->
            val x = MIDDLE + side * CROCODILE_EYE_APART
            shape(p.gold) { circle(x, CROCODILE_EYE_Y, CROCODILE_EYE) }
            shape(p.ink) { ellipse(x, CROCODILE_EYE_Y + 0.9f, 0.75f, 1.9f) }
            line(p.ink, FINE) { circle(x, CROCODILE_EYE_Y, CROCODILE_EYE) }
            shape(p.green, p.green, width = 1f) { crocodileLid(x, side) }
            line(p.ink, LINE) { crocodileBrow(x, side) }
        }
    }

private fun lidEnds(
    x: Float,
    side: Float,
): Pair<Offset, Offset> =
    Offset(x + side * CROCODILE_EYE * cos(LID_OUTER), CROCODILE_EYE_Y - CROCODILE_EYE * sin(LID_OUTER)) to
        Offset(x - side * CROCODILE_EYE * cos(LID_INNER), CROCODILE_EYE_Y - CROCODILE_EYE * sin(LID_INNER))

private fun PathBuilder.crocodileLid(
    x: Float,
    side: Float,
) {
    val (outer, inner) = lidEnds(x, side)
    val (from, to) = if (side < 0) outer to inner else inner to outer
    moveTo(from.x, from.y)
    arcTo(CROCODILE_EYE, CROCODILE_EYE, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = to.x, y1 = to.y)
    close()
}

private fun PathBuilder.crocodileBrow(
    x: Float,
    side: Float,
) {
    val (outer, inner) = lidEnds(x, side)
    val along = inner - outer
    val from = outer - along * BROW_OUT
    val to = inner + along * BROW_IN
    moveTo(from.x, from.y)
    lineTo(to.x, to.y)
}

private fun PathBuilder.crocodileTeeth(side: Float) {
    JAW_TEETH.forEach { x ->
        val y = JAW_Y + (x - JAW_INNER) * JAW_DROP
        val at = MIDDLE + side * x
        triangle(at - TOOTH_HALF, y - 1f, at + TOOTH_HALF, y - 1f, at + side * TOOTH_LEAN, y + TOOTH)
    }
    SNOUT_TEETH.forEach { y ->
        val edge = MIDDLE + side * (SNOUT_EDGE - (y - JAW_Y) * SNOUT_TAPER)
        triangle(edge, y - TOOTH_HALF, edge, y + TOOTH_HALF, edge + side * TOOTH, y + TOOTH_HALF + TOOTH_LEAN)
    }
}

private fun PathBuilder.crocodileHead() {
    moveTo(MIDDLE, 12.2f)
    curveTo(35f, 12.2f, 42f, 14.8f, 42f, 20.8f)
    curveTo(42f, 25.4f, 41f, 29.6f, 37.8f, 30.2f)
    lineTo(34.4f, 29.6f)
    quadTo(33.2f, 29.6f, 33.1f, 31.2f)
    lineTo(32.6f, 39.4f)
    curveTo(32.4f, 44.4f, 28.8f, 46f, MIDDLE, 46f)
    curveTo(19.2f, 46f, 15.6f, 44.4f, 15.4f, 39.4f)
    lineTo(14.9f, 31.2f)
    quadTo(14.8f, 29.6f, 13.6f, 29.6f)
    lineTo(10.2f, 30.2f)
    curveTo(7f, 29.6f, 6f, 25.4f, 6f, 20.8f)
    curveTo(6f, 14.8f, 13f, 12.2f, MIDDLE, 12.2f)
    close()
}

private val SIDES = listOf(-1f, 1f)
private const val CROCODILE_EYE_APART = 9f
private const val CROCODILE_EYE_Y = 13f
private const val CROCODILE_BUMP = 5.8f
private const val CROCODILE_EYE = 3.2f
private val LID_OUTER = (48 * PI / 180).toFloat()
private val LID_INNER = (28 * PI / 180).toFloat()
private const val BROW_OUT = 0.1f
private const val BROW_IN = 0.2f
private const val JAW_Y = 29.6f
private const val JAW_INNER = 10.4f
private const val JAW_DROP = 0.176f
private val JAW_TEETH = listOf(12.1f)
private const val SNOUT_EDGE = 9f
private const val SNOUT_TAPER = 0.06f
private val SNOUT_TEETH = listOf(34.4f, 39.4f)
private const val TOOTH = 3.2f
private const val TOOTH_HALF = 1.5f
private const val TOOTH_LEAN = 0.4f
private val CROCODILE_SCUTES_HIGH = listOf(18.8f to 18.4f, MIDDLE to 17.6f, 29.2f to 18.4f)
private val CROCODILE_SCUTES_LOW = listOf(21.2f to 23.2f, 26.8f to 23.2f)
private val CROCODILE_SCUTES = listOf(CROCODILE_SCUTES_HIGH to 2f, CROCODILE_SCUTES_LOW to 1.5f)
