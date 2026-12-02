package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import io.ntole.kvizic.design.skin.AvatarPalette

internal fun DrawScope.recordFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    inkedBand(ring, p.black, p.ink)
    hoop(ring, sheen(ring, p), VINYL_MID, VINYL_WIDTH)
    val groove = SolidColor(p.grey.copy(alpha = GROOVE_ALPHA))
    GROOVES.forEach { hoop(ring, groove, it, GROOVE_LINE) }
    hoop(ring, SolidColor(p.orange), LABEL_MID, LABEL_WIDTH)
    val shine = p.cream.copy(alpha = GLOSS_ALPHA)
    GLOSS_AT.forEach { at ->
        GLOSS.forEach { (radius, sweep) ->
            ringArc(ring, shine, ring.radius(radius), at - sweep / 2, sweep, GLOSS_WIDTH)
        }
    }
}

private fun DrawScope.hoop(
    ring: FrameRing,
    brush: Brush,
    radius: Float,
    width: Float,
) {
    drawCircle(brush, ring.radius(radius), ring.center, style = Stroke(width * ring.unit))
}

private fun sheen(
    ring: FrameRing,
    p: AvatarPalette,
): Brush {
    val clear = p.cream.copy(alpha = 0f)
    val lit = p.cream.copy(alpha = SHEEN_ALPHA)
    val stops =
        GLOSS_AT.flatMap {
            listOf(
                (it - SHEEN_SPREAD) / FULL_TURN to clear,
                it / FULL_TURN to lit,
                (it + SHEEN_SPREAD) / FULL_TURN to clear,
            )
        }
    val all = listOf(0f to clear) + stops + listOf(1f to clear)
    return Brush.sweepGradient(*all.toTypedArray(), center = ring.center)
}

private val GROOVES = listOf(44.9f, 46f, 47f)
private val GLOSS_AT = listOf(145f, 325f)
private val GLOSS = listOf(45.3f to 14f, 46.9f to 26f)

private const val LABEL_MID = 42.6f
private const val LABEL_WIDTH = 2.8f
private const val VINYL_MID = 45.9f
private const val VINYL_WIDTH = 3.8f
private const val GROOVE_LINE = 0.75f
private const val GROOVE_ALPHA = 0.5f
private const val SHEEN_ALPHA = 0.38f
private const val SHEEN_SPREAD = 24f
private const val GLOSS_WIDTH = 1.2f
private const val GLOSS_ALPHA = 0.85f
