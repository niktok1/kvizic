package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val CARD by lazy { Path().apply { addRoundRect(RoundRect(8.4f, 6f, 15.6f, 20.5f, CornerRadius(1.2f))) } }
private val DIAMOND by lazy { svg("M10.4 7.2L11.7 9.1L10.4 11L9.1 9.1Z") }
private val SPADE by lazy {
    svg("M10.6 7.2c-1.3 1.3-1.6 2-1.4 2.6c.2.6.9.7 1.2.3l-.4 1h1.2l-.4-1c.3.4 1 .3 1.2-.3c.2-.6-.1-1.3-1.4-2.6Z")
}
private val HEART by lazy {
    svg("M12 16.5c-3.8-2.6-3.3-6.3-1.2-6.2c.6 0 1.1.5 1.2 1c.1-.5.6-1 1.2-1c2.1-.1 2.6 3.6-1.2 6.2Z")
}
private val PIVOT = Offset(12f, 28f)

internal fun DrawScope.cardsCrown(p: AvatarPalette) {
    card(-OUTER_CARD, DIAMOND, p.red, p)
    card(OUTER_CARD, DIAMOND, p.red, p)
    card(-INNER_CARD, SPADE, p.ink, p)
    card(INNER_CARD, SPADE, p.ink, p)
    withTransform({ translate(0f, -PULLED) }) {
        inked(CARD, p.cream, p.ink)
        inked(HEART, p.red, p.ink, HEART_LINE)
    }
}

private fun DrawScope.card(
    degrees: Float,
    pip: Path,
    colour: Color,
    p: AvatarPalette,
) {
    withTransform({ rotate(degrees, PIVOT) }) {
        inked(CARD, p.cream, p.ink)
        withTransform({ if (degrees > 0) scale(-1f, 1f, Offset(CROWN_GRID / 2, 0f)) }) { drawPath(pip, colour) }
    }
}

internal fun DrawScope.doilyFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    val edge = EDGE * ring.unit
    val peak = ring.outer - edge / 2
    val dip = ring.radius(DIP)
    val centre = ((peak * peak - dip * dip) / (2 * (peak - dip * cos(PI / SCALLOPS)))).toFloat()
    val step = FULL_TURN / SCALLOPS
    val swing = (atan2(-dip * sin(PI / SCALLOPS), dip * cos(PI / SCALLOPS) - centre) * HALF_TURN / PI).toFloat()
    val lace =
        Path().apply {
            fillType = PathFillType.EvenOdd
            repeat(SCALLOPS) { k ->
                val at = TOP + k * step
                arcTo(Rect(ring.point(centre, at), peak - centre), at + swing, -2 * swing, k == 0)
            }
            close()
            addOval(Rect(ring.center, ring.radius(INNER)))
        }
    drawCircle(p.disc, (ring.outer + dip - edge) / 2, ring.center, style = Stroke(ring.outer - dip + edge))
    drawPath(lace, p.cream)
    drawPath(lace, p.ink, style = Stroke(edge, join = StrokeJoin.Round))
    repeat(SCALLOPS) { k ->
        val at = TOP + k * step
        drawCircle(p.greyDark, BIG_HOLE * ring.unit, ring.point(ring.radius(BIG_HOLE_AT), at))
        drawCircle(p.greyDark, SMALL_HOLE * ring.unit, ring.point(ring.radius(SMALL_HOLE_AT), at + step / 2))
    }
}

private const val OUTER_CARD = 22f
private const val INNER_CARD = 11f
private const val HEART_LINE = 0.7f
private const val PULLED = 1.5f
private const val SCALLOPS = 14
private const val TOP = 270f
private const val EDGE = 1.6f
private const val DIP = 44.2f
private const val INNER = 39.5f
private const val BIG_HOLE = 2.1f
private const val BIG_HOLE_AT = 45.1f
private const val SMALL_HOLE = 1.4f
private const val SMALL_HOLE_AT = 41.9f
