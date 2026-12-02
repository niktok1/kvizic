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

internal fun gorilla(p: AvatarPalette): ImageVector =
    art("gorilla") {
        listOf(1f, -1f).forEach { side ->
            shape(p.greyDark, p.ink) { circle(MIDDLE - side * GORILLA_EAR_OUT, GORILLA_EAR_Y, GORILLA_EAR) }
            shape(p.black) { circle(MIDDLE - side * GORILLA_EAR_OUT, GORILLA_EAR_Y, GORILLA_EAR_INSIDE) }
        }
        shape(p.greyDark, p.ink) { gorillaHead() }
        group(scaleX = GORILLA_SHEEN, scaleY = GORILLA_SHEEN, pivotX = MIDDLE, pivotY = GORILLA_SHEEN_Y) {
            shape(p.black) { gorillaHead() }
        }
        shape(p.grey, p.ink, width = THIN) { gorillaMask() }
        listOf(1f, -1f).forEach { side ->
            val x = MIDDLE - side * GORILLA_EYE_APART
            shape(p.ink) { ellipse(x, GORILLA_EYE_Y, GORILLA_EYE, GORILLA_EYE * GORILLA_EYE_TALL) }
            shape(p.cream) { circle(x + 0.6f, GORILLA_EYE_Y - 0.7f, 0.6f) }
        }
        shape(p.black, p.ink, width = THIN) {
            moveTo(11.4f, 15.4f)
            curveTo(16f, 13.2f, 21.2f, 14.4f, MIDDLE, 16.2f)
            curveTo(26.8f, 14.4f, 32f, 13.2f, 36.6f, 15.4f)
            quadTo(37.4f, 17f, 36.4f, GORILLA_BROW)
            quadTo(MIDDLE + GORILLA_EYE_APART, GORILLA_BROW - GORILLA_BROW_ARCH, MIDDLE, GORILLA_BROW)
            quadTo(MIDDLE - GORILLA_EYE_APART, GORILLA_BROW - GORILLA_BROW_ARCH, 11.6f, GORILLA_BROW)
            quadTo(10.6f, 17f, 11.4f, 15.4f)
            close()
        }
        shape(p.greyDark, p.ink, width = THIN) {
            moveTo(22.6f, 22.4f)
            curveTo(23.4f, 22f, 24.6f, 22f, 25.4f, 22.4f)
            curveTo(25.8f, 24.4f, 26.6f, 25.5f, 28.2f, 26.5f)
            curveTo(29.9f, 27.5f, 29.9f, 30.1f, 27.7f, 30.3f)
            curveTo(26.4f, 30.4f, 25.2f, 29.8f, MIDDLE, 29.8f)
            curveTo(22.8f, 29.8f, 21.6f, 30.4f, 20.3f, 30.3f)
            curveTo(18.1f, 30.1f, 18.1f, 27.5f, 19.8f, 26.5f)
            curveTo(21.4f, 25.5f, 22.2f, 24.4f, 22.6f, 22.4f)
            close()
        }
        listOf(1f, -1f).forEach { side ->
            shape(p.ink) { ellipse(MIDDLE - side * 2.4f, 28.4f, 1.4f, 1f) }
        }
        line(p.ink, LINE) {
            moveTo(MIDDLE - GORILLA_MOUTH_HALF, GORILLA_MOUTH)
            lineTo(MIDDLE + GORILLA_MOUTH_HALF, GORILLA_MOUTH)
        }
    }

private fun PathBuilder.gorillaHead() {
    moveTo(MIDDLE, 4.2f)
    curveTo(28.2f, 4.9f, 36f, 8.6f, 38.8f, 15f)
    curveTo(40.6f, 20.5f, 41f, 26.5f, 40.3f, 31f)
    curveTo(39f, 38.6f, 32.4f, 43.6f, MIDDLE, 43.6f)
    curveTo(15.6f, 43.6f, 9f, 38.6f, 7.7f, 31f)
    curveTo(7f, 26.5f, 7.4f, 20.5f, 9.2f, 15f)
    curveTo(12f, 8.6f, 19.8f, 4.9f, MIDDLE, 4.2f)
    close()
}

private fun PathBuilder.gorillaMask() {
    moveTo(MIDDLE, 16.8f)
    curveTo(25.6f, 14.4f, 28f, 13.6f, 30f, 13.6f)
    curveTo(33.6f, 13.6f, 35.6f, 16.4f, 35.6f, 19.8f)
    curveTo(35.6f, 22.2f, 34.4f, 23.6f, 34f, 25f)
    curveTo(37f, 27.5f, 38f, 31f, 37.6f, 34f)
    curveTo(37f, 39.5f, 31.5f, 42.2f, MIDDLE, 42.2f)
    curveTo(16.5f, 42.2f, 11f, 39.5f, 10.4f, 34f)
    curveTo(10f, 31f, 11f, 27.5f, 14f, 25f)
    curveTo(13.6f, 23.6f, 12.4f, 22.2f, 12.4f, 19.8f)
    curveTo(12.4f, 16.4f, 14.4f, 13.6f, 18f, 13.6f)
    curveTo(20f, 13.6f, 22.4f, 14.4f, MIDDLE, 16.8f)
    close()
}

private const val GORILLA_SHEEN = 0.92f
private const val GORILLA_SHEEN_Y = 36f
private const val GORILLA_EAR_OUT = 17.4f
private const val GORILLA_EAR_Y = 24.5f
private const val GORILLA_EAR = 3.4f
private const val GORILLA_EAR_INSIDE = 1.6f
private const val GORILLA_EYE_APART = 5.6f
private const val GORILLA_EYE_Y = 21.8f
private const val GORILLA_EYE = 1.9f
private const val GORILLA_EYE_TALL = 1.15f
private const val GORILLA_BROW = 18.6f
private const val GORILLA_BROW_ARCH = 0.6f
private const val GORILLA_MOUTH = 36.4f
private const val GORILLA_MOUTH_HALF = 2.9f
