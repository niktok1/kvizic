package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal fun DrawScope.strawHatCrown(p: AvatarPalette) {
    inked(BRIM, p.tan, p.ink)
    drawPath(BRIM_WEAVE, p.tanDark, style = Stroke(WEAVE_LINE))
    inked(DOME, p.tan, p.ink) {
        drawPath(DOME_WEAVE, p.tanDark, style = Stroke(WEAVE_LINE, cap = StrokeCap.Round))
        inked(BAND, p.red, p.ink, BAND_LINE)
    }
    flower(p)
}

internal fun DrawScope.swimRingFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    inkedBand(ring, p.cream, p.ink)
    val fill = Stroke(ring.width - ring.line * 2)
    val box = Rect(ring.center, ring.middle)
    for (k in 0 until SECTORS step 2) {
        drawArc(p.orange, k * SECTOR - SECTOR / 2, SECTOR, false, box.topLeft, box.size, style = fill)
    }
    for (k in 0 until SECTORS) {
        val degrees = k * SECTOR + SECTOR / 2
        drawLine(
            p.ink,
            ring.point(ring.inner + ring.line, degrees),
            ring.point(ring.outer - ring.line, degrees),
            SEAM * ring.unit,
        )
    }
    val shade = ring.inner + SHADE_IN * ring.unit
    ringArc(ring, p.ink.copy(alpha = SHADE_ALPHA), shade, SHADE_FROM, SHADE_SWEEP, SHADE_WIDTH)
    val gloss = ring.outer - GLOSS_IN * ring.unit
    ringArc(ring, p.cream.copy(alpha = GLOSS_ALPHA), gloss, GLOSS_FROM, GLOSS_SWEEP, GLOSS_WIDTH)
    duck(ring, p)
}

private fun DrawScope.flower(p: AvatarPalette) {
    val outline = Stroke(FLOWER_LINE)
    PETALS.forEach { drawCircle(p.ink, PETAL, FLOWER + it, style = outline) }
    PETALS.forEach { drawCircle(p.cream, PETAL, FLOWER + it) }
    drawCircle(p.gold, FLOWER_HEART, FLOWER)
}

private fun DrawScope.duck(
    ring: FrameRing,
    p: AvatarPalette,
) {
    val scale = min(ring.unit, ring.outer * DUCK_SHARE)
    val at = ring.point(ring.outer + scale * DUCK_OUT, DUCK_DEGREES)
    withTransform({
        translate(at.x, at.y)
        scale(scale, scale, Offset.Zero)
    }) {
        drawCircle(p.gold, DUCK_HEAD, Offset.Zero)
        drawCircle(p.ink, DUCK_HEAD, Offset.Zero, style = Stroke(DUCK_LINE))
        drawCircle(p.cream.copy(alpha = GLOSS_ALPHA), DUCK_SHINE, DUCK_SHINE_AT)
        drawPath(BEAK, p.orange)
        drawPath(BEAK, p.ink, style = Stroke(BEAK_LINE, join = StrokeJoin.Round))
        drawCircle(p.ink, DUCK_EYE, DUCK_EYE_AT)
    }
}

private val BRIM by lazy { svg("M0.7 18.8A11.3 3.6 0 1 0 23.3 18.8A11.3 3.6 0 1 0 0.7 18.8Z") }
private val BRIM_WEAVE by lazy { svg("M3 19A9 2.4 0 1 0 21 19A9 2.4 0 1 0 3 19Z") }
private val DOME by lazy { svg("M6.8 18.2C6.6 11 8.6 8 12 8C15.4 8 17.4 11 17.2 18.2Q12 20.2 6.8 18.2Z") }
private val DOME_WEAVE by lazy { svg("M6 11.4Q12 13.4 18 11.4") }
private val BAND by lazy { svg("M5 14.7Q12 16.9 19 14.7L19 22L5 22Z") }
private val BEAK by lazy { svg("M-5.8 -1C-8.6 -2 -12.6 -1.6 -12.6 0.8C-12.6 2.9 -8.8 3.8 -5.8 2.8Z") }

private val FLOWER = Offset(15.2f, 17.1f)
private val PETALS = List(PETAL_COUNT) { petalAt(it) }
private val DUCK_SHINE_AT = Offset(2.2f, -3f)
private val DUCK_EYE_AT = Offset(-1.4f, -2.1f)

private fun petalAt(k: Int): Offset {
    val radians = (k * PETAL_TURN - QUARTER_TURN) * PI / HALF_TURN
    return Offset(
        (cos(radians) * PETAL_OUT).toFloat(),
        (sin(radians) * PETAL_OUT).toFloat(),
    )
}

private const val WEAVE_LINE = 0.6f
private const val BAND_LINE = 0.9f
private const val FLOWER_LINE = 0.45f
private const val PETAL_COUNT = 5
private const val PETAL_TURN = 72
private const val PETAL = 1.15f
private const val PETAL_OUT = 1f
private const val FLOWER_HEART = 0.75f

private const val SECTORS = 8
private const val SECTOR = 45f
private const val SEAM = 0.8f
private const val SHADE_IN = 2f
private const val SHADE_WIDTH = 2.4f
private const val SHADE_ALPHA = 0.16f
private const val SHADE_FROM = -20f
private const val SHADE_SWEEP = 200f
private const val GLOSS_IN = 3.2f
private const val GLOSS_WIDTH = 2f
private const val GLOSS_ALPHA = 0.6f
private const val GLOSS_FROM = 168f
private const val GLOSS_SWEEP = 74f

private const val DUCK_SHARE = 0.02f
private const val DUCK_OUT = 1f
private const val DUCK_DEGREES = 135f
private const val DUCK_HEAD = 7f
private const val DUCK_LINE = 1.2f
private const val DUCK_SHINE = 1.6f
private const val DUCK_EYE = 1.25f
private const val BEAK_LINE = 1f
