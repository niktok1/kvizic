package io.ntole.kvizic.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.analytics.tappedAt
import io.ntole.kvizic.core.domain.player.Mate
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.player.TopicShare
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.design.component.Avatar
import io.ntole.kvizic.design.component.AvatarSize
import io.ntole.kvizic.design.component.Explainer
import io.ntole.kvizic.design.component.Explanation
import io.ntole.kvizic.design.component.FlapSize
import io.ntole.kvizic.design.component.FlipNumber
import io.ntole.kvizic.design.component.KvizicIcon
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.LevelBar
import io.ntole.kvizic.design.component.Panel
import io.ntole.kvizic.design.component.PanelKind
import io.ntole.kvizic.design.component.TopicDisc
import io.ntole.kvizic.design.component.explainedBy
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.icon.TopicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.cued
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.room.shown
import io.ntole.kvizic.room.topicNameOf

internal class Stat(
    val icon: ImageVector,
    val tint: Color,
    val word: String,
    val figure: Figure?,
    val counts: String,
)

@Composable
internal fun statsOf(stats: PlayerStats): List<Stat> {
    val words = LocalStrings.current.profile
    val colors = KvizicTheme.colors
    return listOf(
        Stat(
            TopicIcons.of(GAMES_TOPIC),
            colors.onPage,
            words.games,
            Figure(stats.roomGames),
            words.gamesHow,
        ),
        Stat(
            KvizicIcons.Check,
            colors.gain,
            words.right,
            share(stats.roomAnswersCorrect, stats.roomAnswersGiven),
            words.rightHow,
        ),
        Stat(KvizicIcons.Trophy, colors.primary, words.wins, Figure(stats.gamesWon), words.winsHow),
        Stat(KvizicIcons.Podium, colors.onPage, words.podiums, Figure(stats.podiums), words.podiumsHow),
        Stat(
            KvizicIcons.Bolt,
            colors.primary,
            words.best,
            stats.bestRoomScore?.let(::Figure),
            words.bestHow,
        ),
    )
}

internal fun List<Stat>.explanationOf(key: String): Explanation? =
    indices.firstOrNull { statKey(it) == key }?.let { Explanation(this[it].counts, this[it].word) }

@Composable
internal fun StatTiles(
    tiles: List<Stat>,
    explainer: Explainer,
) {
    val space = KvizicTheme.space
    val explain = tappedAt("profile.stat") { index -> explainer.toggle(statKey(index)) }
    Column(verticalArrangement = Arrangement.spacedBy(space.sm)) {
        tiles.chunked(IN_A_ROW).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(space.sm)) {
                pair.forEachIndexed { column, tile ->
                    val at = row * IN_A_ROW + column
                    StatTile(
                        tile,
                        Modifier.weight(1f).explainedBy(explainer, statKey(at)),
                        onClick = { explain(at) },
                    )
                }
            }
        }
    }
}

private fun statKey(index: Int): String = "stat.$index"

@Composable
private fun StatTile(
    stat: Stat,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val tap = cued(Cue.TAP_SOFT, onClick)
    Panel(
        modifier
            .clearAndSetSemantics {
                contentDescription = "${stat.word}: ${stat.figure?.said.orEmpty()}"
                role = Role.Button
                onClick {
                    tap()
                    true
                }
            }.clickable(onClick = tap),
        padding = space.sm,
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space.xs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space.xs),
            ) {
                KvizicIcon(stat.icon, contentDescription = null, tint = stat.tint, size = space.icon.small)
                KvizicText(
                    stat.word,
                    style = type.label,
                    color = KvizicTheme.colors.onRaisedMuted,
                    maxLines = 1,
                    autoSize =
                        TextAutoSize.StepBased(
                            type.label.style.fontSize * WORD_LEAST,
                            type.label.style.fontSize,
                        ),
                )
            }
            val figure = stat.figure
            if (figure == null) {
                Dot()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlipNumber(figure.value, size = FlapSize.MEDIUM)
                    if (figure.percent) KvizicText("%", style = type.headline)
                }
            }
        }
    }
}

@Composable
internal fun Company(
    players: List<Mate>,
    explainer: Explainer,
) {
    if (players.isEmpty()) return
    val strings = LocalStrings.current
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val explain = cued(Cue.TAP_SOFT, tapped("profile.mates") { explainer.toggle(MATES) })
    Heading(
        strings.profile.mates,
        modifier = Modifier.explainedBy(explainer, MATES).clickable(role = Role.Button, onClick = explain),
    )
    Panel(Modifier.fillMaxWidth(), kind = PanelKind.WELL, padding = space.sm) {
        Column(verticalArrangement = Arrangement.spacedBy(space.sm)) {
            players.forEachIndexed { index, player ->
                val games = strings.game.games.of(player.games, language)
                val name = shown(player.name)
                Row(
                    Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "$name, $games" },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space.sm),
                ) {
                    Avatar(player.avatarId, seat = index + 1, size = AvatarSize.SM)
                    KvizicText(
                        name,
                        Modifier.weight(1f),
                        style = type.bodyStrong,
                        maxLines = 1,
                        autoSize =
                            TextAutoSize.StepBased(
                                type.bodyStrong.style.fontSize * WORD_LEAST,
                                type.bodyStrong.style.fontSize,
                            ),
                    )
                    KvizicText(games, style = type.caption, color = colors.onPageMuted, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun BestTopics(
    shares: List<TopicShare>,
    topics: List<Topic>,
) {
    if (shares.isEmpty()) return
    val words = LocalStrings.current.profile
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    Heading(words.topics)
    Panel(Modifier.fillMaxWidth(), kind = PanelKind.WELL, padding = space.sm) {
        Column(verticalArrangement = Arrangement.spacedBy(space.sm)) {
            shares.forEachIndexed { index, topic ->
                val name = topicNameOf(topic.topicId, topics, language)
                val percent = topic.correct * PERCENT / topic.answered.coerceAtLeast(1)
                Row(
                    Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "$name, $percent%" },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space.sm),
                ) {
                    TopicDisc(TopicIcons.of(topic.topicId), index, space.avatar.sm)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.xxs)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KvizicText(
                                name,
                                Modifier.weight(1f),
                                style = type.bodyStrong,
                                maxLines = 1,
                                autoSize =
                                    TextAutoSize.StepBased(
                                        type.bodyStrong.style.fontSize * WORD_LEAST,
                                        type.bodyStrong.style.fontSize,
                                    ),
                            )
                            KvizicText("$percent%", style = type.bodyStrong)
                        }
                        LevelBar(percent / PERCENT.toFloat(), Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

internal const val MATES = "mates"

private const val IN_A_ROW = 2

private const val WORD_LEAST = 0.6f

private const val PERCENT = 100
