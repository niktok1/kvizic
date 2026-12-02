package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import io.ntole.kvizic.design.skin.AvatarPalette

internal fun DrawScope.daisiesCrown(p: AvatarPalette) {
    inked(LEAF_LEFT, p.green, p.ink)
    inked(LEAF_RIGHT, p.green, p.ink)
    drawPath(STEM, p.ink, style = Stroke(STEM_WIDTH + CROWN_LINE * 2, cap = StrokeCap.Round))
    drawPath(STEM, p.green, style = Stroke(STEM_WIDTH, cap = StrokeCap.Round))
    daisy(Offset(5.6f, 16f), SIDE_DAISY, p)
    daisy(Offset(18.4f, 16f), SIDE_DAISY, p)
    daisy(Offset(12f, 10.2f), MIDDLE_DAISY, p)
}

internal fun DrawScope.springFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    inkedBand(ring, p.green, p.ink)
    repeat(DASHES) { k ->
        val degrees = DASH_START + k * DASH_STEP
        val from = ring.point(ring.radius(DASH_FROM), degrees)
        val to = ring.point(ring.radius(DASH_TO), degrees + DASH_SLANT)
        drawLine(p.greenDark, from, to, DASH_WIDTH * ring.unit, StrokeCap.Round)
    }
    BLOSSOMS.forEachIndexed { k, (degrees, radius) ->
        onRing(ring, radius, degrees, degrees + QUARTER_TURN) { blossom(if (k % 2 == 0) p.cream else p.blush, p) }
    }
}

private fun DrawScope.daisy(
    at: Offset,
    tip: Float,
    p: AvatarPalette,
) {
    val corner = Offset(at.x - tip * PETAL_WIDTH, at.y - tip)
    val petal = Size(tip * PETAL_WIDTH * 2, tip * PETAL_LENGTH)
    petals(at) { drawOval(p.ink, corner, petal, style = Stroke(DAISY_LINE)) }
    petals(at) { drawOval(p.cream, corner, petal) }
    drawCircle(p.gold, tip * HEART, at)
    drawCircle(p.ink, tip * HEART, at, style = Stroke(HEART_LINE))
}

private fun DrawScope.petals(
    at: Offset,
    draw: DrawScope.() -> Unit,
) {
    repeat(PETALS) { k -> withTransform({ rotate(k * FULL_TURN / PETALS, at) }, draw) }
}

private fun DrawScope.blossom(
    fill: Color,
    p: AvatarPalette,
) {
    val outline = Stroke(BLOSSOM_LINE)
    BLOSSOM_PETALS.forEach { drawCircle(p.ink, BLOSSOM_PETAL, it, style = outline) }
    BLOSSOM_PETALS.forEach { drawCircle(fill, BLOSSOM_PETAL, it) }
    drawCircle(p.gold, BLOSSOM_HEART, Offset.Zero)
    drawCircle(p.ink, BLOSSOM_HEART, Offset.Zero, style = outline)
}

private val STEM by lazy { svg("M2.2 18.8Q12 22.2 21.8 18.8") }
private val LEAF_LEFT by lazy { svg("M11.5 20.6Q8.5 20.1 9.2 15.9Q12.1 17.5 11.5 20.6Z") }
private val LEAF_RIGHT by lazy { svg("M12.5 20.6Q15.5 20.1 14.8 15.9Q11.9 17.5 12.5 20.6Z") }

private val BLOSSOM_PETALS =
    listOf(Offset(0f, -3.1f), Offset(2.9f, -1f), Offset(1.8f, 2.5f), Offset(-1.8f, 2.5f), Offset(-2.9f, -1f))
private val BLOSSOMS =
    listOf(
        100f to 42.5f,
        145f to 44.5f,
        180f to 42.5f,
        220f to 44.5f,
        315f to 44.5f,
        352f to 42.5f,
    )

private const val STEM_WIDTH = 1.5f
private const val SIDE_DAISY = 4.5f
private const val MIDDLE_DAISY = 6.1f
private const val PETALS = 8
private const val PETAL_WIDTH = 0.26f
private const val PETAL_LENGTH = 0.94f
private const val DAISY_LINE = 1.6f
private const val HEART = 0.42f
private const val HEART_LINE = 0.6f
private const val DASHES = 15
private const val DASH_START = 276f
private const val DASH_STEP = 24f
private const val DASH_SLANT = 5f
private const val DASH_FROM = 44.5f
private const val DASH_TO = 47.2f
private const val DASH_WIDTH = 2.2f
private const val BLOSSOM_PETAL = 2.9f
private const val BLOSSOM_HEART = 1.7f
private const val BLOSSOM_LINE = 0.9f
