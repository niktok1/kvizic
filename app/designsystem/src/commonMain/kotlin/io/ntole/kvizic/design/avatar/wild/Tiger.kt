package io.ntole.kvizic.design.avatar.wild

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import io.ntole.kvizic.design.avatar.FINE
import io.ntole.kvizic.design.avatar.LINE
import io.ntole.kvizic.design.avatar.MIDDLE
import io.ntole.kvizic.design.avatar.THIN
import io.ntole.kvizic.design.avatar.art
import io.ntole.kvizic.design.avatar.circle
import io.ntole.kvizic.design.avatar.ellipse
import io.ntole.kvizic.design.avatar.line
import io.ntole.kvizic.design.avatar.shape
import io.ntole.kvizic.design.avatar.triangle
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.sqrt

internal fun tiger(p: AvatarPalette): ImageVector =
    art("tiger") {
        listOf(TIGER_EAR_LEFT, TIGER_EAR_RIGHT).forEach { x ->
            shape(p.orange, p.ink) { circle(x, TIGER_EAR_Y, TIGER_EAR) }
            shape(p.cream) { circle(x, TIGER_EAR_Y + 0.6f, TIGER_EAR_INSIDE) }
        }
        shape(p.orange) { tigerHead() }
        shape(p.cream) {
            moveTo(8.6f, 29.6f)
            curveTo(13f, 28.4f, 18f, 29f, 24f, 31.6f)
            curveTo(30f, 29f, 35f, 28.4f, 39.4f, 29.6f)
            curveTo(37f, 37.6f, 31f, 42.6f, 24f, 42.6f)
            curveTo(17f, 42.6f, 11f, 37.6f, 8.6f, 29.6f)
            close()
        }
        shape(p.ink) {
            wedge(24f, 11.2f, 3.4f, 24f, 18.4f)
            wedge(18.6f, 12f, 2.6f, 20.2f, 16.6f)
            wedge(29.4f, 12f, 2.6f, 27.8f, 16.6f)
            listOf(1f, -1f).forEach { side ->
                wedge(MIDDLE - side * 17.2f, 22.4f, 2.6f, MIDDLE - side * 11.6f, 24.2f)
                wedge(MIDDLE - side * 17.6f, 27.4f, 2.6f, MIDDLE - side * 12.4f, 28.4f)
                wedge(MIDDLE - side * 15f, 34.6f, 2.2f, MIDDLE - side * 11.6f, 33.4f)
            }
        }
        line(p.ink, LINE) { tigerHead() }
        listOf(1f, -1f).forEach { side ->
            val x = MIDDLE - side * TIGER_EYES_APART
            shape(p.cream) {
                moveTo(x - side * 4.6f, 19.6f)
                quadTo(x - side * 1.4f, 16f, x + side * 4.3f, 21.4f)
                close()
            }
            bigCatEye(p, x, TIGER_EYE_Y, TIGER_EYE, p.gold, side)
        }
        shape(p.blush, p.ink, width = THIN) {
            moveTo(20.8f, 30.2f)
            lineTo(27.2f, 30.2f)
            quadTo(26f, 33f, 24f, 33.4f)
            quadTo(22f, 33f, 20.8f, 30.2f)
            close()
        }
        line(p.ink, THIN) {
            moveTo(24f, 33.4f)
            verticalLineTo(35.4f)
        }
        bigCatMouth(p, 36.8f, 4.8f)
    }

internal fun ImageVector.Builder.bigCatEye(
    p: AvatarPalette,
    x: Float,
    y: Float,
    half: Float,
    iris: Color,
    side: Float,
) {
    shape(iris, p.ink, width = EYE_LINE) {
        moveTo(x - half, y)
        quadTo(x, y - half * EYE_LID, x + half, y)
        quadTo(x, y + half * EYE_BELOW, x - half, y)
        close()
    }
    shape(p.ink) { ellipse(x, y + half * PUPIL_DROP, half * PUPIL_WIDE, half * PUPIL_TALL) }
    line(p.ink, LINE) {
        moveTo(x - side * half * BROW_OUT, y - half * BROW_HIGH)
        lineTo(x + side * half * BROW_IN, y - half * BROW_LOW)
    }
}

internal fun ImageVector.Builder.bigCatMouth(
    p: AvatarPalette,
    y: Float,
    half: Float,
) {
    shape(p.ink, p.ink, width = FINE) {
        moveTo(MIDDLE - half, y)
        quadTo(MIDDLE, y - MOUTH_LIFT * 2, MIDDLE + half, y)
        quadTo(MIDDLE, y + MOUTH_OPEN, MIDDLE - half, y)
        close()
    }
    listOf(1f, -1f).forEach { side ->
        val x = MIDDLE - side * half * FANG_AT
        val top = y - MOUTH_LIFT * (1 - FANG_AT * FANG_AT)
        shape(p.cream, p.ink, width = FINE) {
            triangle(x - FANG_HALF, top, x + FANG_HALF, top, x, top + FANG_LONG)
        }
    }
}

private fun PathBuilder.tigerHead() {
    moveTo(24f, 10.4f)
    curveTo(33.6f, 10.4f, 39.4f, 15f, 40.4f, 21.6f)
    lineTo(44.6f, 26.6f)
    lineTo(40.6f, 27.8f)
    lineTo(43.4f, 32.6f)
    lineTo(38.6f, 33f)
    curveTo(35.6f, 39.4f, 30.4f, 42.8f, 24f, 42.8f)
    curveTo(17.6f, 42.8f, 12.4f, 39.4f, 9.4f, 33f)
    lineTo(4.6f, 32.6f)
    lineTo(7.4f, 27.8f)
    lineTo(3.4f, 26.6f)
    lineTo(7.6f, 21.6f)
    curveTo(8.6f, 15f, 14.4f, 10.4f, 24f, 10.4f)
    close()
}

private fun PathBuilder.wedge(
    x: Float,
    y: Float,
    width: Float,
    tipX: Float,
    tipY: Float,
) {
    val along = tipX - x to tipY - y
    val length = sqrt(along.first * along.first + along.second * along.second)
    val across = -along.second / length * width / 2 to along.first / length * width / 2
    moveTo(x + across.first, y + across.second)
    lineTo(tipX, tipY)
    lineTo(x - across.first, y - across.second)
    close()
}

private const val TIGER_EAR_LEFT = 11.4f
private const val TIGER_EAR_RIGHT = 36.6f
private const val TIGER_EAR_Y = 13.4f
private const val TIGER_EAR = 5.2f
private const val TIGER_EAR_INSIDE = 2.6f
private const val TIGER_EYES_APART = 7f
private const val TIGER_EYE_Y = 24f
private const val TIGER_EYE = 3.4f
private const val EYE_LINE = 1.3f
private const val EYE_LID = 1.5f
private const val EYE_BELOW = 1.7f
private const val PUPIL_DROP = 0.2f
private const val PUPIL_WIDE = 0.36f
private const val PUPIL_TALL = 0.56f
private const val BROW_OUT = 1.35f
private const val BROW_IN = 1.25f
private const val BROW_HIGH = 0.95f
private const val BROW_LOW = 0.5f
private const val MOUTH_LIFT = 1.2f
private const val MOUTH_OPEN = 1.2f
private const val FANG_AT = 0.55f
private const val FANG_HALF = 0.9f
private const val FANG_LONG = 2.8f
