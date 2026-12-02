package io.ntole.kvizic.design.avatar.wild

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.group
import io.ntole.kvizic.design.avatar.LINE
import io.ntole.kvizic.design.avatar.MIDDLE
import io.ntole.kvizic.design.avatar.THIN
import io.ntole.kvizic.design.avatar.art
import io.ntole.kvizic.design.avatar.circle
import io.ntole.kvizic.design.avatar.ellipse
import io.ntole.kvizic.design.avatar.line
import io.ntole.kvizic.design.avatar.shape
import io.ntole.kvizic.design.skin.AvatarPalette

internal fun rhino(p: AvatarPalette): ImageVector =
    art("rhino") {
        RHINO_SIDES.forEach { side ->
            group(rotate = side * RHINO_EAR_TILT, pivotX = rhinoSide(side, RHINO_EAR_X), pivotY = RHINO_EAR_Y) {
                shape(p.grey, p.ink) { ellipse(rhinoSide(side, RHINO_EAR_X), RHINO_EAR_Y, 2.7f, 4.9f) }
                shape(p.blush) { ellipse(rhinoSide(side, RHINO_EAR_X), RHINO_EAR_Y - 0.6f, 1.3f, 2.8f) }
            }
        }
        shape(p.grey, p.ink) { rhinoHead() }
        line(p.greyDark, THIN) {
            RHINO_SIDES.forEach { side ->
                moveTo(rhinoSide(side, 11f), 28.4f)
                quadTo(rhinoSide(side, 14.4f), 30f, rhinoSide(side, 15.4f), 34.6f)
            }
        }
        line(p.greyDark, LINE) {
            RHINO_SIDES.forEach { side ->
                moveTo(rhinoSide(side, RHINO_EYE_X - RHINO_BROW_HALF), RHINO_BROW)
                quadTo(
                    rhinoSide(side, RHINO_EYE_X),
                    RHINO_BROW - RHINO_BROW_ARCH,
                    rhinoSide(side, RHINO_EYE_X + RHINO_BROW_HALF),
                    RHINO_BROW,
                )
            }
        }
        shape(p.cream, p.ink, width = THIN) { smallHorn() }
        shape(p.cream, p.ink) { bigHorn() }
        RHINO_SIDES.forEach { side ->
            val x = rhinoSide(side, RHINO_EYE_X)
            shape(p.ink) { ellipse(x, RHINO_EYES, RHINO_EYE, RHINO_EYE * RHINO_EYE_TALL) }
            shape(p.cream) { circle(x + RHINO_GLINT_X, RHINO_EYES - RHINO_GLINT_RISE, RHINO_GLINT) }
        }
        RHINO_SIDES.forEach { side -> shape(p.ink) { ellipse(rhinoSide(side, 18.4f), 37.8f, 1.4f, 1f) } }
        line(p.ink, THIN) {
            moveTo(MIDDLE - RHINO_MOUTH_HALF, RHINO_MOUTH)
            lineTo(MIDDLE + RHINO_MOUTH_HALF, RHINO_MOUTH)
        }
    }

private fun rhinoSide(
    side: Float,
    x: Float,
) = MIDDLE + side * (x - MIDDLE)

private fun PathBuilder.bigHorn() {
    moveTo(19.2f, 35.2f)
    curveTo(19.4f, 29.8f, 21.8f, 25.2f, 25.4f, 22.8f)
    quadTo(27.4f, 21.6f, 27.4f, 23.6f)
    curveTo(26.9f, 26.8f, 28.2f, 30.8f, 28.8f, 35.2f)
    quadTo(24f, 36.8f, 19.2f, 35.2f)
    close()
}

private fun PathBuilder.smallHorn() {
    moveTo(21.8f, 19f)
    curveTo(21.8f, 17.2f, 22.8f, 15.6f, 24.2f, 14.6f)
    quadTo(25.6f, 13.8f, 25.9f, 15.2f)
    curveTo(26.2f, 16.4f, 26.4f, 17.8f, 26.4f, 19f)
    quadTo(24.1f, 20f, 21.8f, 19f)
    close()
}

private fun PathBuilder.rhinoHead() {
    moveTo(24f, 12.5f)
    curveTo(31.5f, 12.5f, 37.5f, 15f, 38.2f, 21.5f)
    curveTo(38.8f, 26.5f, 36.8f, 30f, 35.6f, 33.5f)
    curveTo(36.8f, 37f, 35.6f, 44.6f, 24f, 44.6f)
    curveTo(12.4f, 44.6f, 11.2f, 37f, 12.4f, 33.5f)
    curveTo(11.2f, 30f, 9.2f, 26.5f, 9.8f, 21.5f)
    curveTo(10.5f, 15f, 16.5f, 12.5f, 24f, 12.5f)
    close()
}

private val RHINO_SIDES = listOf(1f, -1f)
private const val RHINO_EAR_X = 13f
private const val RHINO_EAR_Y = 12.6f
private const val RHINO_EAR_TILT = -35f
private const val RHINO_EYES = 24f
private const val RHINO_EYE_X = 15.6f
private const val RHINO_EYE = 2.2f
private const val RHINO_EYE_TALL = 1.2f
private const val RHINO_GLINT = 0.65f
private const val RHINO_GLINT_X = 0.7f
private const val RHINO_GLINT_RISE = 0.8f
private const val RHINO_BROW = 19.8f
private const val RHINO_BROW_HALF = 2.6f
private const val RHINO_BROW_ARCH = 0.6f
private const val RHINO_MOUTH = 41f
private const val RHINO_MOUTH_HALF = 2.8f
