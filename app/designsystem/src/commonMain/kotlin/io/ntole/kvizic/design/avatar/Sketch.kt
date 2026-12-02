package io.ntole.kvizic.design.avatar

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import io.ntole.kvizic.design.skin.AvatarPalette

/** Two eyes [apart] either side of the middle at [y], each with a glint. */
internal fun ImageVector.Builder.eyes(
    p: AvatarPalette,
    y: Float,
    apart: Float,
    radius: Float,
) {
    listOf(MIDDLE - apart, MIDDLE + apart).forEach { x ->
        shape(p.ink) { ellipse(x, y, radius, radius * EYE_TALL) }
        shape(p.cream) { circle(x + radius * GLINT_SHARE, y - radius * GLINT_SHARE, radius * GLINT_SIZE) }
    }
}

internal fun art(
    name: String,
    draw: ImageVector.Builder.() -> Unit,
): ImageVector =
    ImageVector
        .Builder(
            name = "avatar-$name",
            defaultWidth = GRID.dp,
            defaultHeight = GRID.dp,
            viewportWidth = GRID,
            viewportHeight = GRID,
        ).apply(draw)
        .build()

/** A shape filled in [fill], outlined in [outline] if given. */
internal fun ImageVector.Builder.shape(
    fill: Color,
    outline: Color? = null,
    width: Float = LINE,
    draw: PathBuilder.() -> Unit,
) {
    path(
        fill = SolidColor(fill),
        stroke = outline?.let { SolidColor(it) },
        strokeLineWidth = if (outline != null) width else 0f,
        strokeLineJoin = StrokeJoin.Round,
        strokeLineCap = StrokeCap.Round,
        pathBuilder = draw,
    )
}

/** A line of [width] in [color], nothing filled. */
internal fun ImageVector.Builder.line(
    color: Color,
    width: Float,
    draw: PathBuilder.() -> Unit,
) {
    path(
        stroke = SolidColor(color),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = draw,
    )
}

internal fun PathBuilder.triangle(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    x3: Float,
    y3: Float,
) {
    moveTo(x1, y1)
    lineTo(x2, y2)
    lineTo(x3, y3)
    close()
}

internal fun PathBuilder.circle(
    x: Float,
    y: Float,
    radius: Float,
) = ellipse(x, y, radius, radius)

internal fun PathBuilder.ellipse(
    x: Float,
    y: Float,
    rx: Float,
    ry: Float,
) {
    moveTo(x - rx, y)
    arcTo(rx, ry, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = x + rx, y1 = y)
    arcTo(rx, ry, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = x - rx, y1 = y)
    close()
}

private const val GRID = 48f
internal const val MIDDLE = GRID / 2
internal const val LINE = 2.4f
internal const val THIN = 1.7f
internal const val FINE = 0.9f
internal const val GLINT = 0.95f
internal const val GLINT_X = 1.1f
private const val EYE_TALL = 1.2f
private const val GLINT_SHARE = 0.35f
private const val GLINT_SIZE = 0.36f
