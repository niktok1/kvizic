package io.ntole.kvizic.design.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import io.ntole.kvizic.design.avatar.AvatarArt
import io.ntole.kvizic.design.avatar.CrownArt
import io.ntole.kvizic.design.avatar.FrameArt
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.skin.SkinSpace

/**
 * A member's avatar: the animal of [avatarId] (a silhouette for one this build has not drawn), on a disc in a
 * deep shade of the colour of their [seat], in the plain ring everybody wears, and, for the room's [host], a
 * crown above its head. [order] marks the member's place among the first to answer right, on a badge of its own.
 * [level] is the member's level, on a badge at the bottom end, in the skin's secondary colours; the room's seats
 * and the podium show it, a line of a board is too small to. [frame] is one the member wears in place of the
 * plain ring ([FrameArt]), and [crown] one a host wears in place of the plain crown ([CrownArt]); one this build
 * does not draw shows the plain one. [dimmed] greys it out: a member who has not answered yet.
 * [contentDescription] names the member to a screen reader.
 */
@Composable
fun Avatar(
    avatarId: String,
    seat: Int,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.MD,
    host: Boolean = false,
    order: Int? = null,
    level: Int? = null,
    frame: String? = null,
    crown: String? = null,
    dimmed: Boolean = false,
    contentDescription: String? = null,
) {
    val skin = KvizicTheme.skin
    val part = skin.parts.avatar
    val whole = skin.space.sizeOf(size)
    val seatColor = skin.colors.seat(seat)
    val art = AvatarArt.of(avatarId, skin.avatarPalette)
    val described =
        if (contentDescription !=
            null
        ) {
            Modifier.semantics { this.contentDescription = contentDescription }
        } else {
            Modifier
        }
    Box(modifier.size(whole).then(described)) {
        Spacer(Modifier.matchParentSize().drawBehind { with(part) { drawUnder(seatColor, dimmed) } })
        Image(
            painter = rememberVectorPainter(art),
            contentDescription = null,
            modifier = Modifier.align(Alignment.Center).size(whole - part.artInset * 2).clip(skin.shapes.avatar),
            colorFilter = if (dimmed) Greyed else null,
            alpha = if (dimmed) DIMMED_ALPHA else 1f,
        )
        Spacer(
            Modifier.matchParentSize().drawBehind {
                with(part) { drawOver(seatColor, dimmed) }
                if (frame != null && FrameArt.isDrawn(frame)) {
                    greyedIf(dimmed) {
                        with(FrameArt) { drawFrame(frame, part.artInset.toPx(), skin.metals, skin.avatarPalette.ink) }
                    }
                }
            },
        )
        if (host) {
            // A crown worn above the head, over the avatar's top edge, so nothing crowds the face.
            val worn = whole * CROWN_FRACTION
            val above = Modifier.align(Alignment.TopCenter).offset(y = -worn * CROWN_LIFT)
            if (crown != null && CrownArt.isDrawn(crown)) {
                Spacer(
                    above.size(worn).drawBehind {
                        with(CrownArt) { drawCrown(crown, skin.metals, skin.avatarPalette.ink) }
                    },
                )
            } else {
                KvizicIcon(
                    KvizicIcons.Crown,
                    contentDescription = null,
                    tint = part.hostCrown,
                    size = worn,
                    modifier = above,
                )
            }
        }
        if (level != null) {
            // The same badge as the host's, wider for two digits, with a number on it.
            val badge = max(whole * skin.space.avatar.levelFraction, skin.space.icon.small)
            val across = if (level >= TWO_DIGITS) badge * TWO_DIGIT_BADGE else badge
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(across)
                        .drawBehind { with(part) { drawLevelBadge() } },
                contentAlignment = Alignment.Center,
            ) {
                val type = KvizicTheme.type.level
                KvizicText(
                    minOf(level, LEVEL_SHOWN_LEAST).toString(),
                    modifier = Modifier.padding(horizontal = skin.space.xxs),
                    style = type,
                    color = part.levelText,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(type.style.fontSize * LEVEL_LEAST, type.style.fontSize),
                )
            }
        }
        if (order != null) {
            // Never smaller than its number: the smallest avatars badge the order at a size it reads at.
            // At the top start, where the next avatar of a stack, laid over this one's end, leaves it clear.
            val badge = max(whole * skin.space.avatar.badgeFraction, skin.space.icon.small)
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .offset(x = -badge / BADGE_OUT, y = -badge / BADGE_OUT)
                        .size(badge)
                        .drawBehind { with(part) { drawHostBadge() } },
                contentAlignment = Alignment.Center,
            ) {
                KvizicText(order.toString(), style = KvizicTheme.type.badge, color = part.hostIcon, maxLines = 1)
            }
        }
    }
}

/** An avatar to show in a row of them, by its id and its member's seat, and its place among the first right. */
@Immutable
data class AvatarChip(
    val avatarId: String,
    val seat: Int,
    val order: Int? = null,
)

/**
 * Several avatars, each over the one before by the skin's overlap, closer where their room is short: who
 * picked an answer. [contentDescription] says it to a screen reader in a word, since the avatars do not.
 */
@Composable
fun AvatarStack(
    avatars: List<AvatarChip>,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.XS,
    contentDescription: String? = null,
) {
    val space = KvizicTheme.space
    val step = space.sizeOf(size) * (1 - space.avatar.stackOverlap)
    val described =
        if (contentDescription !=
            null
        ) {
            Modifier.semantics { this.contentDescription = contentDescription }
        } else {
            Modifier
        }
    val closest = space.sizeOf(size) * (1 - space.avatar.crowdOverlap)
    Layout(
        content = { avatars.forEach { Avatar(it.avatarId, it.seat, size = size, order = it.order) } },
        modifier = modifier.then(described),
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val last = placeables.lastOrNull()?.width ?: 0
        // Short of room, the stack closes up, each avatar over more of the one before, down to the
        // skin's closest: past that it runs over its room, as a stack of more than a room holds would.
        val fitting =
            if (placeables.size > 1 && constraints.hasBoundedWidth) {
                (constraints.maxWidth - last) / (placeables.size - 1)
            } else {
                Int.MAX_VALUE
            }
        val stepPx = fitting.coerceIn(closest.roundToPx(), step.roundToPx())
        val width = if (placeables.isEmpty()) 0 else stepPx * (placeables.size - 1) + last
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            placeables.forEachIndexed { i, placeable -> placeable.place(i * stepPx, 0) }
        }
    }
}

/**
 * The least width, in pixels, an [AvatarStack] of [count] avatars of [size] closes up to short of room: a crowd,
 * each face over the one before by the skin's closest.
 */
internal fun Density.crowdWidth(
    space: SkinSpace,
    count: Int,
    size: AvatarSize = AvatarSize.XS,
): Int =
    if (count <= 0) {
        0
    } else {
        (space.sizeOf(size) * (1 - space.avatar.crowdOverlap)).roundToPx() * (count - 1) +
            space.sizeOf(size).roundToPx()
    }

/** The size of an avatar of [size]. */
internal fun SkinSpace.sizeOf(size: AvatarSize): Dp =
    when (size) {
        AvatarSize.XS -> avatar.xs
        AvatarSize.SM -> avatar.sm
        AvatarSize.MD -> avatar.md
        AvatarSize.LG -> avatar.lg
        AvatarSize.XL -> avatar.xl
    }

/** A member who has not answered yet: their avatar drained of colour and faded. */
private val Greyed = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
private const val DIMMED_ALPHA = 0.55f

private val GreyedLayer by lazy {
    Paint().apply {
        colorFilter = Greyed
        alpha = DIMMED_ALPHA
    }
}

private fun DrawScope.greyedIf(
    dimmed: Boolean,
    draw: DrawScope.() -> Unit,
) {
    if (!dimmed) return draw()
    drawIntoCanvas { canvas ->
        canvas.saveLayer(size.toRect(), GreyedLayer)
        draw()
        canvas.restore()
    }
}

/** The host's crown: its size as a share of the avatar's, and how much of it stands above the avatar's top edge. */
private const val CROWN_FRACTION = 0.42f
private const val CROWN_LIFT = 0.7f

/** A level's badge is wider from this number, and shows no more than [LEVEL_SHOWN_LEAST]: two digits are all it holds. */
private const val TWO_DIGITS = 10
private const val TWO_DIGIT_BADGE = 1.2f
private const val LEVEL_SHOWN_LEAST = 99
private const val LEVEL_LEAST = 0.7f

/** How far an order's badge hangs past the avatar's corner, as a share of its own size. */
private const val BADGE_OUT = 4
