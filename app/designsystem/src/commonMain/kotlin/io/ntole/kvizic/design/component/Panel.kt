package io.ntole.kvizic.design.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.skin.LocalContentColor
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.cued

/**
 * A surface to group things on, of [kind]: a seat, a scoreboard, the question's screen, the board a
 * code is shown on. Its [content] is set in the panel's text colour, [padding] in from its edges, and
 * fills the panel whenever the panel is given a size.
 */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    kind: PanelKind = PanelKind.PLAIN,
    padding: Dp = Dp.Unspecified,
    content: @Composable BoxScope.() -> Unit,
) {
    val skin = KvizicTheme.skin
    val part = skin.parts.panel
    Box(
        modifier = modifier.raised(part.surface(kind), skin.depth, skin.motion),
        propagateMinConstraints = true,
    ) {
        CompositionLocalProvider(LocalContentColor provides part.content(kind)) {
            Box(
                modifier = Modifier.padding(if (padding.isSpecified) padding else skin.space.md),
                content = content,
            )
        }
    }
}

/**
 * A small label on a pill, of [tone], with an [icon] before it, or a [leading] drawing in its place (a coin), and a
 * [trailing] drawing after it (a plus): a setting, a topic, points won. With an [onClick] it is a button, of a touch target's height at the least, and [selected] marks it chosen, which a
 * screen reader is told. A [tall] one is as tall as a small round button, to stand beside one in a bar. One given an
 * [interactionSource] sinks with whatever shares its press. With [autoSize] its label shrinks to stay on one line
 * where its room is short. A [textInDraw] is drawn in the label's place, [text] still laying it out and read: a count
 * that runs in the draw alone.
 */
@Composable
fun Chip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: ChipTone = ChipTone.NEUTRAL,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    tall: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    autoSize: TextAutoSize? = null,
    textInDraw: (() -> String)? = null,
) {
    val skin = KvizicTheme.skin
    val space = skin.space
    val part = skin.parts.chip
    val source = interactionSource ?: remember { MutableInteractionSource() }
    // Its word turns with its face as it is picked or left, never ahead of it.
    val content = rememberSettlingColor(part.content(tone, selected))
    val tap =
        if (onClick != null) {
            Modifier
                .defaultMinSize(minHeight = space.touchTarget)
                .clickable(
                    interactionSource = source,
                    indication = null,
                    role = Role.Button,
                    onClick = cued(Cue.TAP_SOFT, onClick),
                ).semantics { this.selected = selected }
        } else {
            Modifier
        }
    Box(modifier = modifier.then(tap), contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier
                    .height(if (tall) space.button.roundSmall else space.chip.height)
                    .raised(part.surface(tone, selected), skin.depth, skin.motion, source),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides part.content(tone, selected)) {
                Row(
                    modifier = Modifier.padding(horizontal = space.chip.paddingHorizontal),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space.xs),
                ) {
                    if (icon != null) {
                        KvizicIcon(icon, contentDescription = null, size = space.icon.small, tintInDraw = content)
                    }
                    leading?.invoke()
                    KvizicText(
                        text,
                        modifier =
                            textInDraw?.let { Modifier.drawnAs(it, KvizicTheme.type.chip.style, content) } ?: Modifier,
                        style = KvizicTheme.type.chip,
                        maxLines = 1,
                        autoSize = autoSize,
                        colorInDraw = content,
                    )
                    trailing?.invoke()
                }
            }
        }
    }
}

@Composable
private fun Modifier.drawnAs(
    text: () -> String,
    style: TextStyle,
    color: ColorProducer,
): Modifier {
    val measurer = rememberTextMeasurer()
    return drawWithContent { drawText(measurer.measure(text(), style, maxLines = 1), color()) }
}
