package io.ntole.kvizic.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.core.domain.lobby.LobbyDifficulty
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.design.component.FlapSize
import io.ntole.kvizic.design.component.FlipNumber
import io.ntole.kvizic.design.component.GaugeArt
import io.ntole.kvizic.design.component.KvizicIcon
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.StageIconButton
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.language.fill

/**
 * A solo run's level as the page's middle: a large gauge between ‹ and ›, which step it one level easier or harder
 * through [onChoose] (none while the run counts down), its name under it, and the player's best at it on flaps, a
 * dash before their first run there. At the foot, from [stats], how many solo runs they have played and the share of
 * their answers right, once there are any.
 */
@Composable
internal fun ColumnScope.SoloDesk(
    level: LobbyDifficulty,
    stats: PlayerStats?,
    onChoose: ((LobbyDifficulty) -> Unit)?,
) {
    val strings = LocalStrings.current
    val words = strings.game
    val said = strings.roomSettings
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val levels = LobbyDifficulty.entries
    val name = words.levelName(level)
    val step: @Composable (LobbyDifficulty?, Boolean) -> Unit = { to, harder ->
        StageIconButton(
            if (harder) KvizicIcons.ChevronRight else KvizicIcons.ChevronLeft,
            "${words.difficulty}, ${if (harder) said.more else said.less}",
            onClick =
                tapped("room.difficulty", mapOf("difficulty" to to?.name?.lowercase())) {
                    if (to != null) onChoose?.invoke(to)
                },
            enabled = to != null && onChoose != null,
        )
    }
    Spacer(Modifier.weight(1f))
    KvizicText(
        words.difficulty,
        Modifier.fillMaxWidth(),
        style = type.label,
        color = colors.onPageMuted,
        textAlign = TextAlign.Center,
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        step(levels.getOrNull(level.ordinal - 1), false)
        Box(Modifier.semantics { contentDescription = "${words.difficulty}: $name" }) {
            GaugeArt(level.ordinal, levels.size, across = space.timer.regular * GAUGE_SCALE)
        }
        step(levels.getOrNull(level.ordinal + 1), true)
    }
    KvizicText(
        name,
        Modifier.fillMaxWidth(),
        style = type.headline,
        color = colors.onPageAccent,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(space.md))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(space.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KvizicIcon(KvizicIcons.Crown, contentDescription = null, tint = colors.primary, size = space.icon.small)
        KvizicText(said.record, style = type.label, color = colors.onPageMuted)
    }
    Spacer(Modifier.height(space.xs))
    val best = stats?.soloBests?.get(level)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (best != null) {
            FlipNumber(best, size = FlapSize.LARGE, contentDescription = "${said.record}: $best")
        } else {
            KvizicText(NONE, style = type.hero, color = colors.onPageMuted)
        }
    }
    Spacer(Modifier.weight(1f))
    if (stats != null && stats.soloRuns > 0) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            KvizicText(words.games.of(stats.soloRuns, language), style = type.bodyStrong, color = colors.onPageMuted)
            if (stats.soloAnswersGiven > 0) {
                KvizicText(
                    words.correctShare.fill(stats.soloAnswersCorrect * PERCENT / stats.soloAnswersGiven),
                    style = type.bodyStrong,
                    color = colors.onPageMuted,
                )
            }
        }
        Spacer(Modifier.height(space.md))
    }
}

private const val GAUGE_SCALE = 1.4f

private const val PERCENT = 100

private const val NONE = "—"
