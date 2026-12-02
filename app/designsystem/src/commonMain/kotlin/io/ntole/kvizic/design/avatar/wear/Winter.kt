package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun DrawScope.beanieCrown(p: AvatarPalette) {
    inked(DOME, p.blue, p.ink) { drawCircle(p.orange, STRIPE_RADIUS, HEAD, style = Stroke(STRIPE_WIDTH)) }
    inked(POMPOM, p.cream, p.ink)
    inked(CUFF, p.blueDark, p.ink) { ribs(p.blue) }
}

private fun DrawScope.ribs(color: Color) {
    for (k in -RIBS..RIBS) {
        val radians = k * RIB_STEP * PI.toFloat() / HALF_TURN
        val way = Offset(sin(radians), -cos(radians))
        drawLine(color, HEAD + way * RIB_FROM, HEAD + way * RIB_TO, RIB_WIDTH)
    }
}

internal fun DrawScope.scarfFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    inkedBand(ring, p.red, p.ink)
    knitStripes(ring, p.redDark)
    val reach = min(1f, ring.outer / (ring.unit * ROOM))
    onSketch(ring, KNOT_X, KNOT_Y) {
        scale(reach, Offset.Zero) {
            scarfEnd(p, SIDE_END, SIDE_LENGTH)
            scarfEnd(p, DOWN_END, DOWN_LENGTH)
        }
        scale((1 + reach) / 2, Offset.Zero) {
            rotate(KNOT_TILT, Offset.Zero) { knitted(KNOT, p) { drawPath(TWIST, p.redDark, style = TWIST_LINE) } }
        }
    }
}

private fun DrawScope.knitStripes(
    ring: FrameRing,
    color: Color,
) {
    val around = 2 * PI.toFloat() * ring.middle
    val step = around / (around / (STRIPE_EVERY * ring.unit)).roundToInt().coerceAtLeast(1)
    val dash = PathEffect.dashPathEffect(floatArrayOf(step * STRIPE_SHARE, step * (1 - STRIPE_SHARE)))
    drawCircle(color, ring.middle, ring.center, style = Stroke(ring.width - ring.line * 2, pathEffect = dash))
}

private fun DrawScope.scarfEnd(
    p: AvatarPalette,
    degrees: Float,
    length: Float,
) {
    rotate(degrees, Offset.Zero) {
        val from = length - 1f
        val to = length + TASSEL
        TASSEL_ROWS.forEach {
            drawLine(p.ink, Offset(from, it), Offset(to, it), TASSEL_WIDTH + KNIT_LINE * 2, StrokeCap.Round)
        }
        TASSEL_ROWS.forEach { drawLine(p.cream, Offset(from, it), Offset(to, it), TASSEL_WIDTH, StrokeCap.Round) }
        val strip =
            Path().apply {
                moveTo(0f, -END_ROOT)
                lineTo(length, -END_TIP)
                lineTo(length, END_TIP)
                lineTo(0f, END_ROOT)
                close()
            }
        knitted(strip, p) {
            BANDS.forEach {
                drawLine(p.redDark, Offset(length - it, -END_TIP), Offset(length - it, END_TIP), BAND_WIDTH)
            }
        }
    }
}

private fun DrawScope.knitted(
    shape: Path,
    p: AvatarPalette,
    stripes: DrawScope.() -> Unit,
) = inked(shape, p.red, p.ink, KNIT_LINE, stripes)

private val DOME by lazy { svg("M3.4 18.6C3.4 10.6 7.2 6.8 12 6.8C16.8 6.8 20.6 10.6 20.6 18.6Z") }

private val CUFF by lazy {
    svg(
        "M3.7 17.2A29.4 29.4 0 0 1 20.3 17.2Q21.6 17.61 21.53 18.91L21.37 21.76Q21.3 23.06 20 22.56" +
            "A24.2 24.2 0 0 0 4 22.56Q2.7 23.06 2.63 21.76L2.47 18.91Q2.4 17.61 3.7 17.2Z",
    )
}

private val POMPOM by lazy {
    svg(
        "M12 1.7A1 1 0 0 1 13.82 2.29A1 1 0 0 1 14.95 3.84A1 1 0 0 1 14.95 5.76A1 1 0 0 1 13.82 7.31" +
            "A1 1 0 0 1 12 7.9A1 1 0 0 1 10.18 7.31A1 1 0 0 1 9.05 5.76A1 1 0 0 1 9.05 3.84" +
            "A1 1 0 0 1 10.18 2.29A1 1 0 0 1 12 1.7Z",
    )
}

private val KNOT by lazy {
    Path().apply { addOval(Rect(-KNOT_LONG, -KNOT_SHORT, KNOT_LONG, KNOT_SHORT)) }
}

private val TWIST by lazy { svg("M-8.4 -6.6L0.8 6.6M-4.6 -6.6L4.6 6.6M-0.8 -6.6L8.4 6.6") }

private val HEAD = Offset(12f, 45.4f)
private val TWIST_LINE = Stroke(TWIST_WIDTH)
private val TASSEL_ROWS = List(TASSELS) { (it - (TASSELS - 1) / 2f) * TASSEL_GAP }
private val BANDS = listOf(BAND_NEAR, BAND_FAR)

private const val STRIPE_RADIUS = 33.8f
private const val STRIPE_WIDTH = 2.4f
private const val RIBS = 4
private const val RIB_STEP = 4.4f
private const val RIB_FROM = 25.1f
private const val RIB_TO = 28.5f
private const val RIB_WIDTH = 0.85f

private const val KNIT_LINE = 1.2f
private const val STRIPE_EVERY = 9.4f
private const val STRIPE_SHARE = 0.32f
private const val ROOM = 50f
private const val KNOT_X = 33.3f
private const val KNOT_Y = 93.7f
private const val KNOT_TILT = 38f
private const val KNOT_LONG = 6.6f
private const val KNOT_SHORT = 5.5f
private const val TWIST_WIDTH = 1.4f
private const val SIDE_END = 171f
private const val SIDE_LENGTH = 16.5f
private const val DOWN_END = 144f
private const val DOWN_LENGTH = 14.5f
private const val END_ROOT = 3f
private const val END_TIP = 3.6f
private const val BAND_NEAR = 5.8f
private const val BAND_FAR = 2.8f
private const val BAND_WIDTH = 1.5f
private const val TASSEL = 2.6f
private const val TASSELS = 4
private const val TASSEL_GAP = 1.85f
private const val TASSEL_WIDTH = 1.4f
