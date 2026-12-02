package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.min
import kotlin.math.sqrt

internal fun DrawScope.toadstoolCrown(p: AvatarPalette) {
    inked(GILLS, p.cream, p.ink) { drawPath(GILL_LINES, p.tanDark, style = Stroke(GILL_LINE, cap = StrokeCap.Round)) }
    inked(CAP, p.red, p.ink)
    DOTS.forEach { (x, y, r) -> drawCircle(p.cream, r, Offset(x, y)) }
    drawPath(SHINE, p.cream.copy(alpha = SHINE_ALPHA), style = Stroke(CROWN_LINE, cap = StrokeCap.Round))
}

internal fun DrawScope.autumnFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    inkedBand(ring, p.brownDark, p.ink)
    drawCircle(
        p.brown,
        ring.radius(GRAIN_RADIUS),
        ring.center,
        style =
            Stroke(
                GRAIN_WIDTH * ring.unit,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(GRAIN_DASH * ring.unit, GRAIN_GAP * ring.unit)),
            ),
    )
    val shrink = sqrt(min(1f, ring.outer * FULL_LEAVES / ring.width))
    val hues = listOf(p.orange to p.orangeDark, p.gold to p.tanDark, p.red to p.redDark, p.tan to p.brown)
    LEAF_ORDER.forEach {
        val (fill, rib) = hues[it.hue]
        leaf(ring, it, shrink, fill, rib, p.ink)
    }
}

private class Leaf(
    val degrees: Float,
    val radius: Float,
    val tilt: Float,
    val size: Float,
    val hue: Int,
)

private fun DrawScope.leaf(
    ring: FrameRing,
    leaf: Leaf,
    shrink: Float,
    fill: Color,
    rib: Color,
    ink: Color,
) {
    val size = leaf.size * shrink
    onRing(ring, SKETCH_OUTER - (SKETCH_OUTER - leaf.radius) * shrink, leaf.degrees, leaf.tilt) {
        scale(size, Offset.Zero) {
            drawPath(LEAF, fill)
            drawLine(rib, Offset(-6.5f, 0f), Offset(5f, 0f), RIB_LINE / size, cap = StrokeCap.Round)
            drawPath(LEAF, ink, style = Stroke(LEAF_LINE / size, join = StrokeJoin.Round))
        }
    }
}

private val CAP by lazy { svg("M1 17.2C0.8 9.4 5.7 3.6 12 3.6C18.3 3.6 23.2 9.4 23 17.2Q12 13 1 17.2Z") }
private val GILLS by lazy { svg("M1.4 16.8Q12 12.6 22.6 16.8L22.2 19.6Q12 16.4 1.8 19.6Z") }
private val GILL_LINES by lazy {
    svg(
        "M6.9 21L3.1 13M10.2 21L9 13M13.8 21L15 13M17.1 21L20.9 13M6 13L7.3 16.9M12 13V16.6M18 13L16.7 16.9",
    )
}
private val SHINE by lazy { svg("M3.6 11Q4.4 6.9 8.2 5.6") }
private val DOTS =
    listOf(
        Triple(7f, 10.2f, 2f),
        Triple(12.6f, 6.8f, 1.6f),
        Triple(17.3f, 10.6f, 2.2f),
        Triple(11.6f, 12.4f, 1.5f),
        Triple(3.8f, 14f, 1.2f),
        Triple(20.3f, 14.4f, 1.2f),
    )
private val LEAF by lazy { svg("M-8 0Q-2 -11 8 0Q-2 11 -8 0Z") }
private val LEAVES =
    listOf(
        Leaf(-90f, 39.9f, 25f, 1.2f, 0),
        Leaf(-67f, 44f, 333f, 1.05f, 1),
        Leaf(-52f, 43.1f, 73f, 1.3f, 2),
        Leaf(-26f, 41.8f, 24f, 1.1f, 0),
        Leaf(-13f, 41.2f, 57f, 1.25f, 3),
        Leaf(12f, 41.8f, 117f, 1f, 1),
        Leaf(26f, 40f, 156f, 1.3f, 2),
        Leaf(51f, 44.6f, 86f, 1.15f, 0),
        Leaf(73f, 42.3f, 193f, 1.05f, 1),
        Leaf(88f, 40.5f, 153f, 1.25f, 3),
        Leaf(110f, 40.4f, 250f, 1.1f, 2),
        Leaf(134f, 45.2f, 179f, 1.3f, 1),
        Leaf(147f, 45.9f, 267f, 1f, 0),
        Leaf(172f, 40.3f, 287f, 1.2f, 2),
        Leaf(189f, 41.2f, 264f, 1.15f, 1),
        Leaf(213f, 44.7f, 268f, 1.3f, 3),
        Leaf(226f, 46.5f, 1f, 1.05f, 0),
        Leaf(251f, 41.2f, 311f, 1.2f, 2),
    )
private val LEAF_ORDER = LEAVES.filterIndexed { i, _ -> i % 2 == 0 } + LEAVES.filterIndexed { i, _ -> i % 2 == 1 }

private const val GILL_LINE = 0.4f
private const val SHINE_ALPHA = 0.45f
private const val GRAIN_RADIUS = 44.5f
private const val GRAIN_WIDTH = 1.4f
private const val GRAIN_DASH = 10f
private const val GRAIN_GAP = 6f
private const val FULL_LEAVES = 0.18f
private const val LEAF_LINE = 1.1f
private const val RIB_LINE = 0.8f
