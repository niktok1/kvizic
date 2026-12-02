package io.ntole.kvizic.design.avatar.wild

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.group
import io.ntole.kvizic.design.avatar.MIDDLE
import io.ntole.kvizic.design.avatar.THIN
import io.ntole.kvizic.design.avatar.art
import io.ntole.kvizic.design.avatar.line
import io.ntole.kvizic.design.avatar.shape
import io.ntole.kvizic.design.skin.AvatarPalette

internal fun panther(p: AvatarPalette): ImageVector =
    art("panther") {
        listOf(1f, -1f).forEach { side ->
            shape(p.black, p.ink) {
                moveTo(MIDDLE - side * 15.8f, 22f)
                curveTo(MIDDLE - side * 17.4f, 14f, MIDDLE - side * 15f, 8.2f, MIDDLE - side * 11.4f, 8.2f)
                curveTo(MIDDLE - side * 8f, 8.2f, MIDDLE - side * 5f, 10.6f, MIDDLE - side * 3.4f, 13.6f)
                close()
            }
            shape(p.greyDark) {
                moveTo(MIDDLE - side * 13.4f, 17.4f)
                curveTo(MIDDLE - side * 14f, 13.6f, MIDDLE - side * 13f, 11.4f, MIDDLE - side * 11.2f, 11.4f)
                curveTo(MIDDLE - side * 9.6f, 11.4f, MIDDLE - side * 8f, 12.6f, MIDDLE - side * 7f, 14.2f)
                close()
            }
        }
        shape(p.greyDark, p.ink) { pantherHead() }
        group(scaleX = PANTHER_SHEEN, scaleY = PANTHER_SHEEN, pivotX = MIDDLE, pivotY = 30f) {
            shape(p.black) { pantherHead() }
        }
        shape(p.greyDark) {
            moveTo(MIDDLE, 28.4f)
            curveTo(28.4f, 28.4f, 31.6f, 30.6f, 31.6f, 34f)
            curveTo(31.6f, 37.8f, 28.2f, 40.4f, MIDDLE, 40.4f)
            curveTo(19.8f, 40.4f, 16.4f, 37.8f, 16.4f, 34f)
            curveTo(16.4f, 30.6f, 19.6f, 28.4f, MIDDLE, 28.4f)
            close()
        }
        listOf(1f, -1f).forEach { side ->
            line(p.greyDark, THIN) {
                moveTo(MIDDLE - side * 12.2f, 17.3f)
                lineTo(MIDDLE - side * 2.6f, 18.9f)
            }
            bigCatEye(p, MIDDLE - side * PANTHER_EYES_APART, PANTHER_EYE_Y, PANTHER_EYE, p.green, side)
        }
        shape(p.ink) {
            moveTo(20.8f, 28.8f)
            lineTo(27.2f, 28.8f)
            quadTo(26.2f, 31.6f, MIDDLE, 32f)
            quadTo(21.8f, 31.6f, 20.8f, 28.8f)
            close()
        }
        line(p.ink, THIN) {
            moveTo(MIDDLE, 32f)
            verticalLineTo(34.4f)
        }
        bigCatMouth(p, 35.8f, 5f)
    }

private fun PathBuilder.pantherHead() {
    moveTo(MIDDLE, 11.8f)
    curveTo(33.4f, 11.8f, 40.4f, 16.4f, 41f, 24f)
    curveTo(41.4f, 30.4f, 37.8f, 35f, 33f, 38.2f)
    curveTo(30.4f, 40.2f, 27.4f, 42f, MIDDLE, 42f)
    curveTo(20.6f, 42f, 17.6f, 40.2f, 15f, 38.2f)
    curveTo(10.2f, 35f, 6.6f, 30.4f, 7f, 24f)
    curveTo(7.6f, 16.4f, 14.6f, 11.8f, MIDDLE, 11.8f)
    close()
}

private const val PANTHER_SHEEN = 0.92f
private const val PANTHER_EYES_APART = 8.2f
private const val PANTHER_EYE_Y = 23f
private const val PANTHER_EYE = 4.6f
