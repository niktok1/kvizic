package io.ntole.kvizic.design.avatar.wild

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import io.ntole.kvizic.design.avatar.MIDDLE
import io.ntole.kvizic.design.avatar.THIN
import io.ntole.kvizic.design.avatar.art
import io.ntole.kvizic.design.avatar.circle
import io.ntole.kvizic.design.avatar.ellipse
import io.ntole.kvizic.design.avatar.line
import io.ntole.kvizic.design.avatar.shape
import io.ntole.kvizic.design.skin.AvatarPalette

internal fun elephant(p: AvatarPalette): ImageVector =
    art("elephant") {
        ELEPHANT_SIDES.forEach { side ->
            shape(p.grey, p.ink) { elephantEar(side) }
            shape(p.blush) { elephantEarInside(side) }
        }
        ELEPHANT_SIDES.forEach { side -> shape(p.cream, p.ink, width = THIN) { tusk(side) } }
        shape(p.grey, p.ink) { elephantHead() }
        line(p.greyDark, THIN) {
            moveTo(21.6f, 35.4f)
            quadTo(24f, 36.4f, 26.4f, 35.4f)
            moveTo(21.8f, 38.6f)
            quadTo(24f, 39.6f, 26.2f, 38.6f)
            ELEPHANT_SIDES.forEach { side ->
                moveTo(elephantSide(side, ELEPHANT_EYE_X - ELEPHANT_BROW_HALF), ELEPHANT_BROW)
                quadTo(
                    elephantSide(side, ELEPHANT_EYE_X),
                    ELEPHANT_BROW - ELEPHANT_BROW_ARCH,
                    elephantSide(side, ELEPHANT_EYE_X + ELEPHANT_BROW_HALF),
                    ELEPHANT_BROW,
                )
            }
        }
        ELEPHANT_SIDES.forEach { side ->
            val x = elephantSide(side, ELEPHANT_EYE_X)
            shape(p.ink) { ellipse(x, ELEPHANT_EYES, ELEPHANT_EYE, ELEPHANT_EYE * ELEPHANT_EYE_TALL) }
            shape(p.cream) { circle(x + ELEPHANT_GLINT_X, ELEPHANT_EYES - ELEPHANT_GLINT_RISE, ELEPHANT_GLINT) }
        }
    }

private fun elephantSide(
    side: Float,
    x: Float,
) = MIDDLE + side * (x - MIDDLE)

private fun PathBuilder.elephantEar(side: Float) {
    moveTo(elephantSide(side, 16f), 11.5f)
    curveTo(elephantSide(side, 10f), 6.5f, elephantSide(side, 3f), 8.5f, elephantSide(side, 3f), 18.5f)
    curveTo(elephantSide(side, 3f), 28f, elephantSide(side, 6f), 36.5f, elephantSide(side, 11.8f), 37f)
    curveTo(elephantSide(side, 14.8f), 37.2f, elephantSide(side, 16.6f), 33.6f, elephantSide(side, 17f), 29f)
    close()
}

private fun PathBuilder.elephantEarInside(side: Float) {
    moveTo(elephantSide(side, 14f), 14f)
    curveTo(elephantSide(side, 10f), 10.6f, elephantSide(side, 5.6f), 12.4f, elephantSide(side, 5.6f), 19f)
    curveTo(elephantSide(side, 5.6f), 26f, elephantSide(side, 8.4f), 32.6f, elephantSide(side, 12f), 33f)
    curveTo(elephantSide(side, 13.5f), 31.7f, elephantSide(side, 14.5f), 30f, elephantSide(side, 14.8f), 28f)
    close()
}

private fun PathBuilder.tusk(side: Float) {
    moveTo(elephantSide(side, 18.2f), 31f)
    curveTo(elephantSide(side, 18f), 35f, elephantSide(side, 17f), 38f, elephantSide(side, 15f), 40.4f)
    curveTo(elephantSide(side, 18.8f), 39.4f, elephantSide(side, 21.2f), 36.4f, elephantSide(side, 21.8f), 32f)
    close()
}

private fun PathBuilder.elephantHead() {
    moveTo(24f, 8.5f)
    curveTo(31.5f, 8.5f, 36f, 14f, 36f, 21f)
    curveTo(36f, 26.5f, 32.5f, 30.5f, 27.6f, 32.5f)
    curveTo(27f, 34.5f, 27f, 37f, 27.6f, 38.4f)
    curveTo(28f, 39f, 28.6f, 38.6f, 29f, 38f)
    curveTo(30.5f, 37f, 33.2f, 38.6f, 33f, 40.2f)
    curveTo(32.5f, 43.5f, 29f, 44.8f, 25.5f, 44.8f)
    curveTo(22f, 44.8f, 20.6f, 42f, 20.6f, 38f)
    curveTo(20.6f, 36f, 20.4f, 34f, 20.2f, 32.5f)
    curveTo(15.5f, 30.5f, 12f, 26.5f, 12f, 21f)
    curveTo(12f, 14f, 16.5f, 8.5f, 24f, 8.5f)
    close()
}

private val ELEPHANT_SIDES = listOf(1f, -1f)
private const val ELEPHANT_EYES = 22f
private const val ELEPHANT_EYE_X = 17.6f
private const val ELEPHANT_EYE = 2.1f
private const val ELEPHANT_EYE_TALL = 1.2f
private const val ELEPHANT_GLINT = 0.65f
private const val ELEPHANT_GLINT_X = 0.7f
private const val ELEPHANT_GLINT_RISE = 0.8f
private const val ELEPHANT_BROW = 18.3f
private const val ELEPHANT_BROW_HALF = 2.1f
private const val ELEPHANT_BROW_ARCH = 0.8f
