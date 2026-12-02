package io.ntole.kvizic.design.avatar.wild

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import io.ntole.kvizic.design.avatar.FINE
import io.ntole.kvizic.design.avatar.LINE
import io.ntole.kvizic.design.avatar.MIDDLE
import io.ntole.kvizic.design.avatar.THIN
import io.ntole.kvizic.design.avatar.art
import io.ntole.kvizic.design.avatar.circle
import io.ntole.kvizic.design.avatar.eyes
import io.ntole.kvizic.design.avatar.line
import io.ntole.kvizic.design.avatar.shape
import io.ntole.kvizic.design.avatar.triangle
import io.ntole.kvizic.design.skin.AvatarPalette

internal fun polarBear(p: AvatarPalette): ImageVector =
    art("polarbear") {
        listOf(1f, -1f).forEach { side ->
            shape(p.cream, p.ink) { circle(MIDDLE - side * POLAR_EAR_OUT, POLAR_EAR_Y, POLAR_EAR) }
            shape(p.grey) { circle(MIDDLE - side * POLAR_EAR_OUT, POLAR_EAR_Y, POLAR_EAR_INSIDE) }
        }
        shape(p.cream, p.ink) { polarHead() }
        eyes(p, y = 22.2f, apart = 6.2f, radius = 1.5f)
        line(p.ink, LINE) {
            moveTo(14f, 19.1f)
            lineTo(21f, 20.1f)
            moveTo(34f, 19.1f)
            lineTo(27f, 20.1f)
        }
        shape(p.ink) {
            moveTo(19.8f, 28f)
            curveTo(19.8f, 25.9f, 28.2f, 25.9f, 28.2f, 28f)
            curveTo(28.2f, 30.2f, 25.5f, 31.8f, MIDDLE, 31.8f)
            curveTo(22.5f, 31.8f, 19.8f, 30.2f, 19.8f, 28f)
            close()
        }
        line(p.ink, THIN) {
            moveTo(MIDDLE, 31.8f)
            verticalLineTo(34.4f)
        }
        shape(p.ink) {
            moveTo(19.2f, 35.8f)
            quadTo(MIDDLE, 33f, 28.8f, 35.8f)
            quadTo(MIDDLE, 37.6f, 19.2f, 35.8f)
            close()
        }
        listOf(1f, -1f).forEach { side ->
            shape(p.cream, p.ink, width = FINE) { polarFang(MIDDLE - side * POLAR_FANG_OUT) }
        }
    }

private fun PathBuilder.polarFang(x: Float) =
    triangle(x - POLAR_FANG_HALF, 35f, x + POLAR_FANG_HALF, 35f, x, POLAR_FANG_TIP)

private fun PathBuilder.polarHead() {
    moveTo(MIDDLE, 8f)
    curveTo(33.5f, 8f, 39.6f, 14.5f, 39.6f, 22.5f)
    curveTo(39.6f, 30f, 35.8f, 35.8f, 32.2f, 39.2f)
    curveTo(30f, 41.4f, 27.2f, 42.4f, MIDDLE, 42.4f)
    curveTo(20.8f, 42.4f, 18f, 41.4f, 15.8f, 39.2f)
    curveTo(12.2f, 35.8f, 8.4f, 30f, 8.4f, 22.5f)
    curveTo(8.4f, 14.5f, 14.5f, 8f, MIDDLE, 8f)
    close()
}

private const val POLAR_EAR_OUT = 12.2f
private const val POLAR_EAR_Y = 12.2f
private const val POLAR_EAR = 3.6f
private const val POLAR_EAR_INSIDE = 1.7f
private const val POLAR_FANG_OUT = 3.1f
private const val POLAR_FANG_HALF = 0.85f
private const val POLAR_FANG_TIP = 37.4f
