package io.ntole.kvizic.design.avatar.wild

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import io.ntole.kvizic.design.avatar.MIDDLE
import io.ntole.kvizic.design.avatar.THIN
import io.ntole.kvizic.design.avatar.art
import io.ntole.kvizic.design.avatar.circle
import io.ntole.kvizic.design.avatar.line
import io.ntole.kvizic.design.avatar.shape
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun lion(p: AvatarPalette): ImageVector =
    art("lion") {
        shape(p.orangeDark, p.ink) { mane() }
        listOf(LION_EAR_LEFT, LION_EAR_RIGHT).forEach { x ->
            shape(p.tan, p.ink) { circle(x, LION_EAR_Y, LION_EAR) }
            shape(p.tanDark) { circle(x, LION_EAR_Y, LION_EAR_INSIDE) }
        }
        shape(p.tan, p.ink) {
            moveTo(24f, 13.4f)
            curveTo(31.6f, 13.4f, 36.4f, 18.4f, 36.4f, 25.2f)
            curveTo(36.4f, 31.6f, 34.4f, 36.4f, 30.6f, 38.6f)
            curveTo(28.6f, 39.6f, 26.4f, 40f, 24f, 40f)
            curveTo(21.6f, 40f, 19.4f, 39.6f, 17.4f, 38.6f)
            curveTo(13.6f, 36.4f, 11.6f, 31.6f, 11.6f, 25.2f)
            curveTo(11.6f, 18.4f, 16.4f, 13.4f, 24f, 13.4f)
            close()
        }
        shape(p.tanDark) {
            moveTo(22.2f, 20.6f)
            quadTo(MIDDLE, 18.8f, 25.8f, 20.6f)
            lineTo(27.4f, 29f)
            lineTo(20.6f, 29f)
            close()
        }
        shape(p.cream) {
            moveTo(MIDDLE, 29.4f)
            curveTo(28.6f, 29.4f, 30.8f, 31.8f, 30.8f, 34.2f)
            curveTo(30.8f, 37f, 27.8f, 38.6f, MIDDLE, 38.6f)
            curveTo(20.2f, 38.6f, 17.2f, 37f, 17.2f, 34.2f)
            curveTo(17.2f, 31.8f, 19.4f, 29.4f, MIDDLE, 29.4f)
            close()
        }
        listOf(1f, -1f).forEach { side ->
            bigCatEye(p, MIDDLE - side * LION_EYES_APART, LION_EYE_Y, LION_EYE, p.gold, side)
        }
        shape(p.brownDark, p.ink, width = THIN) {
            moveTo(21f, 28.2f)
            lineTo(27f, 28.2f)
            quadTo(26f, 30.8f, 24f, 31.2f)
            quadTo(22f, 30.8f, 21f, 28.2f)
            close()
        }
        line(p.ink, THIN) {
            moveTo(24f, 31.2f)
            verticalLineTo(32.8f)
        }
        bigCatMouth(p, 34.2f, 4.4f)
    }

private fun PathBuilder.mane() {
    for (i in 0..MANE_TUFTS) {
        val angle = 2 * PI * i / MANE_TUFTS - PI / 2
        val x = MIDDLE + MANE_INNER * cos(angle).toFloat()
        val y = MANE_Y + MANE_INNER * sin(angle).toFloat()
        if (i == 0) {
            moveTo(x, y)
        } else {
            val tip = angle - PI / MANE_TUFTS
            quadTo(MIDDLE + MANE_OUTER * cos(tip).toFloat(), MANE_Y + MANE_OUTER * sin(tip).toFloat(), x, y)
        }
    }
    close()
}

private const val LION_EAR_LEFT = 15.4f
private const val LION_EAR_RIGHT = 32.6f
private const val LION_EAR_Y = 14.6f
private const val LION_EAR = 3.8f
private const val LION_EAR_INSIDE = 1.9f
private const val LION_EYES_APART = 6.4f
private const val LION_EYE_Y = 23.6f
private const val LION_EYE = 3.3f
private const val MANE_TUFTS = 15
private const val MANE_Y = 25.4f
private const val MANE_INNER = 17.4f
private const val MANE_OUTER = 25.4f
