package io.ntole.kvizic.design.avatar.wild

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import io.ntole.kvizic.design.avatar.LINE
import io.ntole.kvizic.design.avatar.MIDDLE
import io.ntole.kvizic.design.avatar.THIN
import io.ntole.kvizic.design.avatar.art
import io.ntole.kvizic.design.avatar.circle
import io.ntole.kvizic.design.avatar.line
import io.ntole.kvizic.design.avatar.shape
import io.ntole.kvizic.design.skin.AvatarPalette

internal fun eagle(p: AvatarPalette): ImageVector =
    art("eagle") {
        shape(p.brown) { eagleHead() }
        shape(p.tan) {
            moveTo(7.6f, 19f)
            curveTo(8.5f, 11.5f, 15f, 6.5f, 24f, 6.5f)
            curveTo(33f, 6.5f, 39.5f, 11.5f, 40.4f, 19f)
            curveTo(35.5f, 15.4f, 29.5f, 14.6f, 24f, 17f)
            curveTo(18.5f, 14.6f, 12.5f, 15.4f, 7.6f, 19f)
            close()
        }
        line(p.ink, LINE) { eagleHead() }
        listOf(MIDDLE - 7.6f, MIDDLE + 7.6f).forEach { x ->
            shape(p.gold) { circle(x, 23f, 3f) }
            shape(p.ink) { circle(x, 23.2f, 1.6f) }
        }
        line(p.ink, LINE) {
            moveTo(11.6f, 18.8f)
            lineTo(21.4f, 21.6f)
            moveTo(36.4f, 18.8f)
            lineTo(26.6f, 21.6f)
        }
        shape(p.gold, p.ink) {
            moveTo(19.2f, 25.4f)
            curveTo(20.6f, 23.6f, 27.4f, 23.6f, 28.8f, 25.4f)
            curveTo(30.4f, 29f, 29.6f, 34f, 26.8f, 38f)
            curveTo(25.8f, 39.4f, 24.8f, 40.8f, 24f, 42f)
            curveTo(23.2f, 40.8f, 22.2f, 39.4f, 21.2f, 38f)
            curveTo(18.4f, 34f, 17.6f, 29f, 19.2f, 25.4f)
            close()
        }
        shape(p.greyDark) {
            moveTo(21.4f, 36f)
            curveTo(22.8f, 36.8f, 25.2f, 36.8f, 26.6f, 36f)
            curveTo(25.8f, 38.6f, 24.8f, 40.6f, 24f, 41.4f)
            curveTo(23.2f, 40.6f, 22.2f, 38.6f, 21.4f, 36f)
            close()
        }
        line(p.ink, THIN) {
            moveTo(18.6f, 30f)
            lineTo(15.4f, 31.6f)
            moveTo(29.4f, 30f)
            lineTo(32.6f, 31.6f)
        }
    }

private fun PathBuilder.eagleHead() {
    moveTo(24f, 6.5f)
    curveTo(34f, 6.5f, 41f, 13.5f, 41f, 23f)
    lineTo(44.5f, 30.5f)
    lineTo(39.8f, 30.4f)
    lineTo(41.6f, 37.6f)
    lineTo(36.4f, 35.4f)
    lineTo(35.6f, 42.6f)
    lineTo(30.8f, 38.8f)
    lineTo(28.4f, 45.4f)
    lineTo(24f, 41f)
    lineTo(19.6f, 45.4f)
    lineTo(17.2f, 38.8f)
    lineTo(12.4f, 42.6f)
    lineTo(11.6f, 35.4f)
    lineTo(6.4f, 37.6f)
    lineTo(8.2f, 30.4f)
    lineTo(3.5f, 30.5f)
    lineTo(7f, 23f)
    curveTo(7f, 13.5f, 14f, 6.5f, 24f, 6.5f)
    close()
}
