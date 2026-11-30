package io.ntole.kvizic.design.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.LocalCues
import io.ntole.kvizic.design.sound.cued

/** [icon] on a disc [size] across, in the colour of the answer at [tone]: its group's colour; unlit while not [lit]. */
@Composable
fun TopicDisc(
    icon: ImageVector,
    tone: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    lit: Boolean = true,
) {
    val colors = KvizicTheme.colors
    val line = KvizicTheme.space.strokeThin
    Box(
        modifier.size(size).drawBehind {
            drawCircle(if (lit) colors.letter(tone) else colors.letterUnlit)
            drawCircle(colors.outline, style = Stroke(line.toPx()))
        },
        contentAlignment = Alignment.Center,
    ) {
        KvizicIcon(
            icon,
            contentDescription = null,
            tint = if (lit) colors.onLetter else colors.onLetterUnlit,
            size = size * ICON_SHARE,
        )
    }
}

/**
 * A group of topics as a tile to open: its [icon] on a disc of the [tone]th colour, its [name], a bulb for each of its
 * [count] topics, the first [picked] of them lit, and a chevron; lit itself while any of its topics is picked.
 * [onOpen] opens it; a screen reader hears [said] as its state.
 */
@Composable
fun GroupTile(
    name: String,
    icon: ImageVector,
    tone: Int,
    picked: Int,
    count: Int,
    said: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = KvizicTheme.skin
    val space = skin.space
    val colors = skin.colors
    val kind = if (picked > 0) ButtonKind.PRIMARY else ButtonKind.DARK
    val words = rememberSettlingColor(skin.parts.button.content(kind, true))
    val presses = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .raised(skin.parts.button.surface(kind, ButtonSize.REGULAR, true), skin.depth, skin.motion, presses)
            .clickable(
                interactionSource = presses,
                indication = null,
                role = Role.Button,
                onClick = cued(Cue.TAP_SOFT, onOpen),
            ).semantics { stateDescription = said }
            .padding(horizontal = space.md, vertical = space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space.md),
    ) {
        TopicDisc(icon, tone, space.touchTarget)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.xxs)) {
            KvizicText(name, style = KvizicTheme.type.headline, maxLines = 1, colorInDraw = words)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(space.xxs),
                verticalArrangement = Arrangement.spacedBy(space.xxs),
            ) {
                repeat(count) { i ->
                    val lamp = rememberSettlingColor(if (i < picked) colors.bulbOn else colors.bulbOff)
                    Spacer(
                        Modifier.size(space.sm).drawBehind {
                            drawCircle(lamp())
                            drawCircle(colors.outline, style = Stroke(space.strokeThin.toPx()))
                        },
                    )
                }
            }
        }
        KvizicIcon(KvizicIcons.ChevronRight, contentDescription = null, size = space.icon.small, tintInDraw = words)
    }
}

/**
 * A topic as a tile to pick: its [icon] on its group's disc, the [tone]th colour, its [name] and [note] under it,
 * greyed while [thin]; lit with a tick while [picked]. [onToggle] picks it or leaves it, which a screen reader hears
 * as a box ticked or not. A [locked] one, a pack not owned, shows a lock and is a button that [onToggle] offers.
 */
@Composable
fun TopicTile(
    name: String,
    icon: ImageVector,
    tone: Int,
    picked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    thin: Boolean = false,
    note: String? = null,
    locked: Boolean = false,
) {
    val skin = KvizicTheme.skin
    val space = skin.space
    val cues = LocalCues.current
    val kind = if (picked) ButtonKind.PRIMARY else ButtonKind.DARK
    val words = rememberSettlingColor(skin.parts.button.content(kind, true))
    val presses = remember { MutableInteractionSource() }
    val look =
        skin.parts.button
            .surface(
                kind,
                ButtonSize.SMALL,
                true,
            ).copy(
                shape =
                    skin.parts.panel
                        .surface(PanelKind.PLAIN)
                        .shape,
            )
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = space.touchTarget + space.sm)
            .graphicsLayer { alpha = if (thin) THIN else 1f }
            .raised(look, skin.depth, skin.motion, presses)
            .then(
                if (locked) {
                    Modifier.clickable(
                        interactionSource = presses,
                        indication = null,
                        role = Role.Button,
                        onClick = cued(Cue.TAP_SOFT, onToggle),
                    )
                } else {
                    Modifier.toggleable(
                        value = picked,
                        interactionSource = presses,
                        indication = null,
                        role = Role.Checkbox,
                        onValueChange = {
                            cues.play(if (it) Cue.TOGGLE_ON else Cue.TOGGLE_OFF)
                            onToggle()
                        },
                    )
                },
            ).padding(horizontal = space.md, vertical = space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space.md),
    ) {
        TopicDisc(icon, tone, space.icon.large + space.sm)
        Column(Modifier.weight(1f)) {
            KvizicText(name, style = KvizicTheme.type.bodyStrong, maxLines = 2, colorInDraw = words)
            if (note != null) KvizicText(note, style = KvizicTheme.type.caption, maxLines = 1, colorInDraw = words)
        }
        if (picked || locked) {
            KvizicIcon(
                if (locked) KvizicIcons.Lock else KvizicIcons.Check,
                contentDescription = null,
                size = space.icon.small,
                tintInDraw = words,
            )
        }
    }
}

private const val ICON_SHARE = 0.6f

private const val THIN = 0.55f
