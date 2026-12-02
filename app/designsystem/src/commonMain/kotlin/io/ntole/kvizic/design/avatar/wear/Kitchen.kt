package io.ntole.kvizic.design.avatar.wear

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.pow
import kotlin.math.sqrt

internal fun DrawScope.chefHatCrown(p: AvatarPalette) {
    inked(BAND, p.cream, p.ink) { drawPath(PLEATS, p.tanDark, style = Stroke(PLEAT_LINE, cap = StrokeCap.Round)) }
    inked(PUFF, p.cream, p.ink) {
        val shade = p.tan.copy(alpha = SHADOW)
        drawRect(Brush.verticalGradient(listOf(shade.copy(alpha = 0f), shade), SHADOW_TOP, SHADOW_BOTTOM))
    }
    drawPath(CREASES, p.ink, style = Stroke(CREASE_LINE, cap = StrokeCap.Round))
}

internal fun DrawScope.peppersFrame(
    ring: FrameRing,
    p: AvatarPalette,
) {
    inkedBand(ring, p.brownDark, p.ink)
    drawCircle(p.tan, ring.radius(STRING), ring.center, style = Stroke(STRING_LINE * ring.unit))
    val step = FULL_TURN / PODS
    val starts = List(PODS) { SEAM + it * step }
    starts.forEach { from ->
        val root = ring.podPoint(from, 0f, 0f, 0f)
        val tie = ring.point(ring.radius(STEM_TIE), from - STEM_BACK)
        drawLine(p.ink, root, tie, STEM_WIDTH * ring.unit + ring.line, StrokeCap.Round)
        drawLine(p.greenDark, root, tie, STEM_WIDTH * ring.unit, StrokeCap.Round)
    }
    starts.forEachIndexed { i, from -> pod(ring, from, step * POD_SPAN, i in ORANGE, p) }
}

private fun DrawScope.pod(
    ring: FrameRing,
    from: Float,
    span: Float,
    ripe: Boolean,
    p: AvatarPalette,
) {
    val root = ring.podPoint(from, span, 0f, 0f)
    inked(ring.podPath(from, span), if (ripe) p.orangeDark else p.redDark, p.ink, ring.line) {
        drawPath(ring.podPath(from, span, BODY_INWARD), if (ripe) p.orange else p.red)
        drawPath(
            ring.podLine(from, span, GLOSS_SIDE, GLOSS_FROM, GLOSS_TO),
            p.cream.copy(alpha = GLOSS_ALPHA),
            style = Stroke(GLOSS_LINE * ring.unit, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(p.greenDark, CAP * ring.unit, root)
        drawCircle(p.ink, CAP * ring.unit, root, style = Stroke(ring.line))
    }
}

private fun FrameRing.podPoint(
    from: Float,
    span: Float,
    t: Float,
    side: Float,
): Offset {
    val half =
        if (t < SHOULDER) {
            POD_HALF * sqrt(1 - ((SHOULDER - t) / SHOULDER).pow(2))
        } else {
            POD_HALF * ((1 - t) / (1 - SHOULDER)).pow(TAPER)
        }
    return point(radius(STEM_RADIUS + (TIP_RADIUS - STEM_RADIUS) * t.pow(CURVE) + side * half), from + span * t)
}

private fun FrameRing.podPath(
    from: Float,
    span: Float,
    inward: Float = 1f,
): Path =
    podLine(from, span, 1f, 0f, 1f).apply {
        for (k in STEPS downTo 0) podPoint(from, span, k.toFloat() / STEPS, -inward).let { lineTo(it.x, it.y) }
        close()
    }

private fun FrameRing.podLine(
    from: Float,
    span: Float,
    side: Float,
    start: Float,
    end: Float,
): Path =
    Path().apply {
        for (k in 0..STEPS) {
            val at = podPoint(from, span, start + (end - start) * k / STEPS, side)
            if (k == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
        }
    }

private fun circle(
    x: Float,
    y: Float,
    r: Float,
): Path = Path().apply { addOval(Rect(Offset(x, y), r)) }

private val BAND by lazy { svg("M6.3 15.6Q12 14.2 17.7 15.6L18.3 21Q12 19.4 5.7 21Z") }
private val PLEATS by lazy { svg("M8.2 15L7.9 21M10.1 14.6V20.6M12 14.4V20.4M13.9 14.6V20.6M15.8 15L16.1 21") }
private val PUFF by lazy {
    listOf(circle(6.2f, 10.4f, 4.1f), circle(12f, 6f, 4.9f), circle(17.8f, 10.4f, 4.1f)).fold(
        svg("M6.8 16L7.4 10H16.6L17.2 16Q12 14.9 6.8 16Z"),
    ) { shape, puff -> Path.combine(PathOperation.Union, shape, puff) }
}
private val CREASES by lazy { svg("M7.4 7.1Q8 10.4 10.8 10.9M16.6 7.1Q16 10.4 13.2 10.9") }
private val ORANGE = setOf(2, 5, 8)

private const val PLEAT_LINE = 0.7f
private const val CREASE_LINE = 0.8f
private const val SHADOW = 0.7f
private const val SHADOW_TOP = 10.6f
private const val SHADOW_BOTTOM = 15.6f

private const val STRING = 47.4f
private const val STRING_LINE = 1.1f
private const val PODS = 9
private const val SEAM = 270f
private const val POD_SPAN = 1.12f
private const val STEPS = 24
private const val STEM_RADIUS = 44.8f
private const val TIP_RADIUS = 41.2f
private const val CURVE = 2f
private const val POD_HALF = 3.5f
private const val SHOULDER = 0.16f
private const val TAPER = 1f
private const val BODY_INWARD = 0.4f
private const val GLOSS_SIDE = 0.55f
private const val GLOSS_FROM = 0.14f
private const val GLOSS_TO = 0.36f
private const val GLOSS_LINE = 1.2f
private const val GLOSS_ALPHA = 0.75f
private const val CAP = 2f
private const val STEM_TIE = 46.8f
private const val STEM_BACK = 4f
private const val STEM_WIDTH = 1.3f
