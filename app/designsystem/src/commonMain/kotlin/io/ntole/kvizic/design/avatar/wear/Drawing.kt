package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.tan

internal fun DrawScope.paperHatCrown(p: AvatarPalette) {
    val print = Stroke(PRINT_LINE, cap = StrokeCap.Round)
    inked(HAT, p.cream, p.ink) {
        drawRect(p.greyDark.copy(alpha = FOLD_SHADE / 2), Offset(SEAM_X, 0f), Size(CROWN_GRID, CROWN_GRID))
        drawRect(p.grey, PHOTO_AT, PHOTO)
        drawPath(HEADLINE, p.greyDark, style = Stroke(HEADLINE_LINE, cap = StrokeCap.Round))
        drawPath(HAT_PRINT, p.greyDark, style = print)
        drawLine(p.ink, Offset(SEAM_X, 0f), Offset(SEAM_X, CROWN_GRID), SEAM_LINE)
        splat(p.orange, ORANGE_DOT)
    }
    inked(BRIM, p.cream, p.ink) {
        drawPath(BRIM, p.greyDark.copy(alpha = FOLD_SHADE))
        drawPath(BRIM_PRINT, p.greyDark, style = print)
        splat(p.green, GREEN_DOT)
    }
}

internal fun DrawScope.crayonsFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    drawCircle(p.ink, ring.middle, ring.center, style = Stroke(ring.width))
    val sticks = Sticks(ring)
    val colours =
        listOf(
            p.tan to p.tanDark,
            p.green to p.greenDark,
            p.blue to p.blueDark,
            p.orange to p.orangeDark,
            p.red to p.redDark,
            p.brown to p.brownDark,
            p.gold to p.tanDark,
            p.blush to p.red,
        )
    colours.forEachIndexed { k, (wax, paper) -> sticks.at(this, k) { body(sticks, wax, paper, p) } }
    colours.forEachIndexed { k, (wax, _) -> sticks.at(this, k) { tip(sticks, wax, p) } }
}

private class Sticks(
    val ring: FrameRing,
) {
    val outer = ring.outer - ring.line * EDGE_IN
    val inner = ring.inner * SIDE_COS + ring.line / 2
    val thick = outer - inner
    val half = thick / 2
    val end = outer * SIDE_TAN
    val tip = end - thick * TIP_LENGTH
    val apothem = (outer + inner) / 2

    fun at(
        scope: DrawScope,
        k: Int,
        draw: DrawScope.() -> Unit,
    ) {
        val degrees = FIRST_SIDE + k * SIDE_TURN
        val point = ring.point(apothem, degrees)
        scope.withTransform({
            translate(point.x, point.y)
            rotate(degrees + QUARTER_TURN, Offset.Zero)
        }) { draw() }
    }
}

private fun DrawScope.body(
    s: Sticks,
    wax: Color,
    paper: Color,
    p: AvatarPalette,
) {
    val at = Offset(-s.end, -s.half)
    val size = Size(s.tip + s.end, s.thick)
    val round = CornerRadius(s.thick * BUTT_ROUND)
    drawRoundRect(wax, at, size, round)
    val stripe = size.width * STRIPE
    listOf(-s.end + size.width * WRAP_FROM, s.tip - size.width * WRAP_TO - stripe).forEach { x ->
        drawRect(paper, Offset(x, -s.half), Size(stripe, s.thick))
    }
    val shine = -s.half * SHINE_AT
    drawLine(
        p.cream.copy(alpha = SHINE_ALPHA),
        Offset(-s.end + s.thick * SHINE_IN, shine),
        Offset(s.tip - s.thick * SHINE_IN, shine),
        s.thick * SHINE_WIDTH,
        StrokeCap.Round,
    )
    drawRoundRect(p.ink, at, size, round, style = Stroke(s.ring.line, join = StrokeJoin.Round))
}

private fun DrawScope.tip(
    s: Sticks,
    wax: Color,
    p: AvatarPalette,
) {
    withTransform({
        translate(s.tip, 0f)
        scale(s.thick, s.thick, Offset.Zero)
    }) {
        drawPath(TIP, wax)
        drawPath(TIP, p.ink, style = Stroke(s.ring.line / s.thick, join = StrokeJoin.Round))
    }
}

private fun DrawScope.splat(
    colour: Color,
    at: Offset,
) {
    drawCircle(colour, DOT, at)
    drawCircle(colour, DROP, at + DROP_AT)
}

private val HAT by lazy { svg("M12 3.2L22.9 14.8V16.4H1.1V14.8Z") }
private val BRIM by lazy { svg("M0.8 14.4Q12 12 23.2 14.4L23.4 20.2Q12 17.8 0.6 20.2Z") }
private val HEADLINE by lazy { svg("M8.8 8.4H10.8") }
private val HAT_PRINT by lazy { svg("M6.4 10.2H10.8M4.9 11.8H10.8M3.5 13.3H10.8M13.4 13.3H20.4") }
private val BRIM_PRINT by lazy { svg("M9.6 15.1Q15.6 14.6 21.6 15.6M9.6 17.1Q15.6 16.6 21.6 17.6") }
private val TIP by lazy { svg("M0 -0.5L0.86 -0.19Q0.98 0 0.86 0.19L0 0.5Z") }

private val PHOTO_AT = Offset(12.9f, 7.4f)
private val PHOTO = Size(2.8f, 2.4f)
private val ORANGE_DOT = Offset(15.2f, 11.2f)
private val GREEN_DOT = Offset(5f, 16.7f)
private val DROP_AT = Offset(1.9f, 0.9f)

private const val PRINT_LINE = 0.7f
private const val HEADLINE_LINE = 1.6f
private const val FOLD_SHADE = 0.16f
private const val DOT = 1.55f
private const val DROP = 0.55f
private const val SEAM_X = 12f
private const val SEAM_LINE = 0.6f

private const val SIDES = 8
private const val SIDE_TURN = FULL_TURN / SIDES
private const val FIRST_SIDE = 270f
private val SIDE_COS = cos(PI / SIDES).toFloat()
private val SIDE_TAN = tan(PI / SIDES).toFloat()
private const val EDGE_IN = 0.7f
private const val TIP_LENGTH = 0.86f
private const val BUTT_ROUND = 0.14f
private const val WRAP_FROM = 0.16f
private const val WRAP_TO = 0.1f
private const val STRIPE = 0.13f
private const val SHINE_AT = 0.42f
private const val SHINE_IN = 0.35f
private const val SHINE_WIDTH = 0.14f
private const val SHINE_ALPHA = 0.4f
