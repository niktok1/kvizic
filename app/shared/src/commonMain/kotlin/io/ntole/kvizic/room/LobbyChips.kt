package io.ntole.kvizic.room

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.design.component.Chip
import io.ntole.kvizic.design.component.Explainer
import io.ntole.kvizic.design.component.explainedBy
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.cued
import io.ntole.kvizic.language.LocalStrings

@Composable
internal fun LobbyChips(
    chips: List<SettingChip>,
    press: MutableInteractionSource,
    onSettings: (() -> Unit)?,
    explainer: Explainer?,
) {
    val space = KvizicTheme.space
    FlowRow(
        modifier =
            Modifier.fillMaxWidth().then(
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
        chips.forEach { chip ->
            val explain = tapped("room.explain", mapOf("setting" to chip.id)) { explainer?.toggle(chip.id) }
            Chip(
                chip.text,
                modifier =
                    if (explainer != null) {
                        Modifier
                            .explainedBy(explainer, chip.id)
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
}
