package io.ntole.kvizic.design.avatar.wild

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import io.ntole.kvizic.design.avatar.GLINT
import io.ntole.kvizic.design.avatar.LINE
import io.ntole.kvizic.design.avatar.MIDDLE
import io.ntole.kvizic.design.avatar.THIN
import io.ntole.kvizic.design.avatar.art
import io.ntole.kvizic.design.avatar.circle
import io.ntole.kvizic.design.avatar.line
import io.ntole.kvizic.design.avatar.shape
import io.ntole.kvizic.design.avatar.triangle
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun shark(p: AvatarPalette): ImageVector =
    art("shark") {
        shape(p.greyDark, p.ink) {
            moveTo(19.4f, 13f)
            curveTo(22f, 9f, 24.6f, 5f, 28.4f, 1.8f)
            curveTo(28.6f, 6f, 29.4f, 9.6f, 31f, 13f)
            close()
        }
        shape(p.grey) { sharkHead() }
        shape(p.cream) {
            moveTo(6.4f, 28.4f)
            quadTo(MIDDLE, BELLY_ARCH, 41.6f, 28.4f)
            curveTo(40.2f, 36.4f, 33f, 41.6f, MIDDLE, 41.6f)
            curveTo(15f, 41.6f, 7.8f, 36.4f, 6.4f, 28.4f)
            close()
        }
        line(p.ink, LINE) { sharkHead() }
        line(p.greyDark, THIN) {
            SIDES.forEach { side ->
                listOf(0f, 2.4f).forEach { step ->
                    moveTo(MIDDLE + side * (16.4f - step), 19.8f + step)
                    quadTo(MIDDLE + side * (15f - step), 22.6f + step, MIDDLE + side * (16f - step), 25.2f + step)
                }
            }
        }
        SIDES.forEach { side ->
            val x = MIDDLE + side * SHARK_EYE_APART
            shape(p.ink) { sharkEye(x, side) }
            line(p.ink, LINE) { sharkBrow(x, side) }
            shape(p.cream) { circle(x - side * 0.4f, SHARK_EYE_Y + 1.1f, GLINT * 0.7f) }
        }
        shape(p.ink) {
            moveTo(MIDDLE - MOUTH, MOUTH_Y)
            quadTo(MIDDLE, MOUTH_Y - MOUTH_ARCH, MIDDLE + MOUTH, MOUTH_Y)
            quadTo(MIDDLE, MOUTH_Y + MOUTH_SAG, MIDDLE - MOUTH, MOUTH_Y)
            close()
        }
        shape(p.cream) {
            SHARK_TEETH.forEach { x ->
                val t = (x + MOUTH) / (2 * MOUTH)
                val bend = 2 * t * (1 - t)
                val top = MOUTH_Y - bend * MOUTH_ARCH
                val bottom = MOUTH_Y + bend * MOUTH_SAG
                val at = MIDDLE + x
                triangle(at - TOOTH_HALF, top - 0.4f, at + TOOTH_HALF, top - 0.4f, at, top + (bottom - top) * BITE)
            }
        }
    }

private fun eyeEnds(
    x: Float,
    side: Float,
): Pair<Offset, Offset> =
    Offset(x + side * SHARK_EYE * cos(EYE_HIGH), SHARK_EYE_Y - SHARK_EYE * sin(EYE_HIGH)) to
        Offset(x - side * SHARK_EYE * cos(EYE_LOW), SHARK_EYE_Y + SHARK_EYE * sin(EYE_LOW))

private fun PathBuilder.sharkEye(
    x: Float,
    side: Float,
) {
    val (outer, inner) = eyeEnds(x, side)
    val (from, to) = if (side < 0) outer to inner else inner to outer
    moveTo(from.x, from.y)
    arcTo(SHARK_EYE, SHARK_EYE, 0f, isMoreThanHalf = true, isPositiveArc = false, x1 = to.x, y1 = to.y)
    close()
}

private fun PathBuilder.sharkBrow(
    x: Float,
    side: Float,
) {
    val (outer, inner) = eyeEnds(x, side)
    val along = inner - outer
    val lift = Offset(0f, -BROW_LIFT)
    val from = outer - along * BROW_REACH + lift
    val to = inner + along * BROW_REACH + lift
    moveTo(from.x, from.y)
    lineTo(to.x, to.y)
}

private fun PathBuilder.sharkHead() {
    moveTo(MIDDLE, 9.6f)
    curveTo(35f, 9.6f, 42f, 17f, 42f, 26f)
    curveTo(42f, 35f, 34f, 41.6f, MIDDLE, 41.6f)
    curveTo(14f, 41.6f, 6f, 35f, 6f, 26f)
    curveTo(6f, 17f, 13f, 9.6f, MIDDLE, 9.6f)
    close()
}

private val SIDES = listOf(-1f, 1f)
private const val BELLY_ARCH = 24.2f
private const val SHARK_EYE_Y = 21.4f
private const val SHARK_EYE_APART = 10.2f
private const val SHARK_EYE = 2.6f
private val EYE_HIGH = (20 * PI / 180).toFloat()
private val EYE_LOW = (4 * PI / 180).toFloat()
private const val BROW_REACH = 0.4f
private const val BROW_LIFT = 1f
private const val MOUTH = 6.6f
private const val MOUTH_Y = 35.2f
private const val MOUTH_ARCH = 3f
private const val MOUTH_SAG = 2.4f
private val SHARK_TEETH = listOf(-4f, -1.35f, 1.35f, 4f)
private const val TOOTH_HALF = 1.1f
private const val BITE = 0.78f
