package io.ntole.kvizic.room

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.design.component.Chip
import io.ntole.kvizic.design.component.SettingBubble
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.cued
import io.ntole.kvizic.language.LocalStrings
import kotlin.math.roundToInt

internal class ChipBubble {
    var open by mutableStateOf<Int?>(null)
    var row: LayoutCoordinates? = null
    val chips = mutableMapOf<Int, LayoutCoordinates>()
    private var atPress: Int? = null

    fun press() {
        atPress = open
        open = null
    }

    fun tap(chip: Int) {
        open = chip.takeIf { it != atPress && it != open }
        atPress = null
    }
}

internal fun Modifier.closingOnPress(bubble: ChipBubble): Modifier =
    pointerInput(bubble) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            bubble.press()
        }
    }

@Composable
internal fun LobbyChips(
    chips: List<SettingChip>,
    press: MutableInteractionSource,
    onSettings: (() -> Unit)?,
    bubble: ChipBubble?,
) {
    val space = KvizicTheme.space
    val opened = bubble?.open?.takeIf { it in chips.indices }
    val close = tapped("room.explain", mapOf("setting" to opened?.let { chips[it].id })) { bubble?.open = null }
    Box(Modifier.fillMaxWidth()) {
        FlowRow(
            modifier =
                Modifier.fillMaxWidth().onPlaced { bubble?.row = it }.then(
                    if (onSettings != null) {
                        Modifier.clickable(
                            interactionSource = press,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = LocalStrings.current.game.settings,
                            onClick = onSettings,
                        )
                    } else {
                        Modifier
                    },
                ),
            horizontalArrangement = Arrangement.spacedBy(space.xs),
            verticalArrangement = Arrangement.spacedBy(space.xs),
        ) {
            chips.forEachIndexed { index, chip ->
                val explain = tapped("room.explain", mapOf("setting" to chip.id)) { bubble?.tap(index) }
                Chip(
                    chip.text,
                    modifier =
                        if (bubble != null) {
                            Modifier
                                .onPlaced { bubble.chips[index] = it }
                                .clickable(
                                    interactionSource = null,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = cued(Cue.TAP_SOFT, explain),
                                )
                        } else {
                            Modifier
                        },
                    icon = chip.icon,
                    interactionSource = press,
                )
            }
        }
        val open = opened ?: return@Box
        val row = bubble?.row ?: return@Box
        val placed = bubble.chips[open] ?: return@Box
        val at = row.localPositionOf(placed, Offset.Zero)
        SettingBubble(
            title = chips[open].name,
            text = chips[open].said,
            index = (at.x + placed.size.width / 2f).roundToInt(),
            count = row.size.width,
            gap = 0.dp,
            onClose = close,
            modifier = Modifier.fillMaxWidth().offset { IntOffset(0, at.y.roundToInt()) },
        )
    }
}
