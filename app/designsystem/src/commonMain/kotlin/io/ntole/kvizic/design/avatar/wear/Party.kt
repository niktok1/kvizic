package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import io.ntole.kvizic.design.skin.AvatarPalette

internal fun DrawScope.partyHatCrown(p: AvatarPalette) {
    rotate(HAT_TILT, Offset(12f, 20f)) {
        inked(CONE, p.blush, p.ink) {
            drawRect(p.cream, Offset(0f, 8.6f), Size(CROWN_GRID, STRIPE))
            drawRect(p.cream, Offset(0f, 13.6f), Size(CROWN_GRID, STRIPE))
        }
        inked(FRILL, p.gold, p.ink, FRILL_LINE)
        drawCircle(p.gold, POMPOM, TIP)
        drawCircle(p.ink, POMPOM, TIP, style = Stroke(1f))
    }
}

internal fun DrawScope.fairyLightsFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    inkedBand(ring, p.black, p.ink)
    drawCircle(p.greenDark, ring.radius(WIRE), ring.center, style = Stroke(WIRE_LINE * ring.unit))
    val colours = listOf(p.gold, p.red, p.blue, p.green)
    val lit = BULBS.mapIndexed { i, at -> at to colours[i % colours.size] }
    val band =
        Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(Rect(ring.center, ring.outer))
            addOval(Rect(ring.center, ring.inner))
        }
    clipPath(band) {
        lit.forEach { (at, colour) ->
            val glow = colour.copy(alpha = 0.75f)
            val halo =
                Brush.radialGradient(
                    0.45f to glow,
                    1f to glow.copy(alpha = 0f),
                    center = Offset.Zero,
                    radius = GLOW,
                )
            bulb(ring, at) { drawCircle(halo, GLOW, Offset.Zero) }
        }
    }
    lit.forEach { (at, colour) ->
        bulb(ring, at) {
            drawRoundRect(p.grey, SOCKET_AT, SOCKET, CornerRadius(0.6f))
            drawRoundRect(p.ink, SOCKET_AT, SOCKET, CornerRadius(0.6f), style = Stroke(0.8f))
            drawOval(colour, BODY_AT, BODY)
            drawOval(p.ink, BODY_AT, BODY, style = Stroke(1f))
        }
        bulb(ring, at, upright = true) { drawCircle(p.cream, 1f, GLINT) }
    }
}

private fun DrawScope.bulb(
    ring: FrameRing,
    degrees: Float,
    upright: Boolean = false,
    draw: DrawScope.() -> Unit,
) {
    onRing(ring, BULB, degrees, if (upright) 0f else degrees + QUARTER_TURN, draw)
}

private val CONE by lazy { svg("M4.6 19.6L12.2 3.4L19.8 19.6Z") }
private val FRILL by lazy {
    svg("M3.6 19.2l1.4 2.3l1.4-1.9l1.4 2l1.4-2l1.4 2l1.4-2l1.4 2l1.4-2l1.4 2l1.4-2l1.4 2l1.4-2.4z")
}
private val TIP = Offset(12.2f, 3.4f)
private val BULBS = listOf(300f, 335f, 10f, 84f, 122f, 160f, 198f, 236f)
private val BODY = Size(7f, 8.2f)
private val BODY_AT = Offset(-3.5f, -4.1f)
private val SOCKET = Size(3.4f, 3f)
private val SOCKET_AT = Offset(-1.7f, 2.8f)
private val GLINT = Offset(-1.3f, -1.5f)

private const val HAT_TILT = -9f
private const val POMPOM = 2.5f
private const val STRIPE = 2.2f
private const val FRILL_LINE = 0.8f
private const val WIRE = 41.8f
private const val WIRE_LINE = 1f
private const val BULB = 44.4f
private const val GLOW = 8.5f
