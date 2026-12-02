package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.min

internal fun DrawScope.nestCrown(p: AvatarPalette) {
    TWIGS.forEach { (from, to) -> drawLine(p.ink, from, to, TWIG_INKED, StrokeCap.Round) }
    TWIGS.forEach { (from, to) -> drawLine(p.tan, from, to, TWIG_LINE, StrokeCap.Round) }
    inked(HOLLOW, p.brownDark, p.ink)
    drawCircle(p.gold, CHICK, CHICK_AT)
    drawCircle(p.ink, CHICK, CHICK_AT, style = Stroke(CROWN_LINE))
    drawPath(TUFT, p.ink, style = Stroke(TUFT_LINE, cap = StrokeCap.Round))
    EYES.forEach { drawCircle(p.ink, EYE, it) }
    CHEEKS.forEach { drawCircle(p.blush, CHEEK, it) }
    inked(BEAK_UP, p.orange, p.ink, BEAK_LINE)
    inked(BEAK_DOWN, p.orange, p.ink, BEAK_LINE)
    inked(BOWL, p.brown, p.ink) {
        drawPath(WEAVE, p.brownDark, style = Stroke(WEAVE_LINE, cap = StrokeCap.Round))
        drawPath(STRAWS, p.tan, style = Stroke(WEAVE_LINE, cap = StrokeCap.Round))
    }
    drawPath(RIM, p.tan, style = Stroke(RIM_LINE, cap = StrokeCap.Round))
}

internal fun DrawScope.lilyFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    inkedBand(ring, p.blue, p.ink)
    RIPPLES.forEach { (radius, start, end) ->
        ringArc(ring, p.cream.copy(alpha = RIPPLE_ALPHA), ring.radius(radius), start, end - start, RIPPLE_LINE)
    }
    val fit = FrameRing(ring.center, ring.outer, min(ring.width, ring.outer * SKETCH_BAND / SKETCH_OUTER))
    onSketch(fit, 101.2f, 43.3f, 150f) { pad(1f, p) }
    onSketch(fit, 36.4f, 22.2f, 20f) { pad(SMALL_PAD, p) }
    onSketch(fit, 30.4f, 97.6f, 28f) { lily(p) }
}

private fun DrawScope.pad(
    scale: Float,
    p: AvatarPalette,
) {
    withTransform({ scale(scale, scale, Offset.Zero) }) { inked(PAD, p.green, p.ink, SKETCH_INK) }
}

private fun DrawScope.lily(p: AvatarPalette) {
    withTransform({ scale(LILY, LILY, Offset.Zero) }) {
        drawOval(p.green, LILY_PAD_AT, LILY_PAD)
        drawOval(p.ink, LILY_PAD_AT, LILY_PAD, style = Stroke(SKETCH_INK))
        OUTER_PETALS.forEach { petal(it, 1f, p.blush, p) }
        INNER_PETALS.forEach { petal(it, INNER_PETAL, p.cream, p) }
        drawCircle(p.gold, HEART, HEART_AT)
        drawCircle(p.ink, HEART, HEART_AT, style = Stroke(SKETCH_INK))
    }
}

private fun DrawScope.petal(
    degrees: Float,
    scale: Float,
    fill: Color,
    p: AvatarPalette,
) {
    withTransform({
        rotate(degrees, Offset.Zero)
        scale(scale, scale, Offset.Zero)
    }) {
        drawPath(PETAL, fill)
        drawPath(PETAL, p.ink, style = Stroke(SKETCH_INK / scale, join = StrokeJoin.Round))
    }
}

private val HOLLOW by lazy { svg("M2 14Q12 9.6 22 14Q12 18.4 2 14Z") }
private val BOWL by lazy { svg("M2 14Q12 17.4 22 14L20.4 18.6Q12 22.6 3.6 18.6Z") }
private val RIM by lazy { svg("M3 14.7Q12 17.6 21 14.7") }
private val WEAVE by lazy { svg("M2 15.2Q12 21.4 22.4 16M1.6 17.8Q8 21.8 21.4 18M5 21Q14 17.6 22 15.4") }
private val STRAWS by lazy { svg("M2.6 16.8Q13 19.8 21.8 15.2M3.6 19.8Q13 22.2 21 17.8") }
private val TUFT by lazy { svg("M12 4.1Q10.9 2.2 12.9 1.6") }
private val BEAK_UP by lazy { svg("M10.3 11.1H13.7L12 12.7Z") }
private val BEAK_DOWN by lazy { svg("M10.8 13H13.2L12 14.2Z") }
private val PAD by lazy { svg("M0 0L7 -2.2A7.3 7.3 0 1 0 7 2.2Z") }
private val PETAL by lazy { svg("M0 0Q4.6 -7 0 -15Q-4.6 -7 0 0Z") }

private val TWIGS =
    listOf(
        Offset(4.6f, 15.2f) to Offset(1.4f, 12.2f),
        Offset(4.6f, 17.6f) to Offset(1.4f, 17.4f),
        Offset(19.4f, 15.2f) to Offset(22.4f, 13f),
        Offset(19.6f, 17.8f) to Offset(22.6f, 18.6f),
        Offset(21.2f, 18.2f) to Offset(22.4f, 16.6f),
    )
private val CHICK_AT = Offset(12f, 10.2f)
private val EYES = listOf(Offset(9.9f, 9.4f), Offset(14.1f, 9.4f))
private val CHEEKS = listOf(Offset(8.4f, 11.6f), Offset(15.6f, 11.6f))
private val RIPPLES = listOf(Triple(46f, 300f, 318f), Triple(43f, 196f, 214f), Triple(46.2f, 40f, 58f))
private val OUTER_PETALS = listOf(-72f, -40f, 40f, 72f)
private val INNER_PETALS = listOf(-18f, 18f, 0f)
private val LILY_PAD_AT = Offset(-12f, -2.3f)
private val LILY_PAD = Size(24f, 7.6f)
private val HEART_AT = Offset(0f, -2f)

private const val CHICK = 6.1f
private const val EYE = 0.85f
private const val CHEEK = 0.9f
private const val TUFT_LINE = 0.9f
private const val BEAK_LINE = 0.5f
private const val WEAVE_LINE = 0.8f
private const val RIM_LINE = 1.2f
private const val TWIG_INKED = 2.2f
private const val TWIG_LINE = 1f
private const val RIPPLE_ALPHA = 0.75f
private const val RIPPLE_LINE = 1.4f
private const val SKETCH_INK = 1f
private const val SMALL_PAD = 0.8f
private const val INNER_PETAL = 0.8f
private const val HEART = 2.6f
private const val LILY = 1.35f
