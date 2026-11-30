package io.ntole.kvizic.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.core.domain.lobby.LobbyDifficulty
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.ShopItemKind
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.design.component.Avatar
import io.ntole.kvizic.design.component.AvatarSize
import io.ntole.kvizic.design.component.ButtonSize
import io.ntole.kvizic.design.component.Chip
import io.ntole.kvizic.design.component.ChipTone
import io.ntole.kvizic.design.component.FlapSize
import io.ntole.kvizic.design.component.FlipNumber
import io.ntole.kvizic.design.component.GaugeArt
import io.ntole.kvizic.design.component.KvizicIcon
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.LevelBar
import io.ntole.kvizic.design.component.Panel
import io.ntole.kvizic.design.component.PanelKind
import io.ntole.kvizic.design.component.StageButton
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.icon.TopicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.language.avatarName
import io.ntole.kvizic.language.failureText
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.language.playGamesFailureText
import io.ntole.kvizic.loading.LoadingSpinner
import io.ntole.kvizic.room.levelName
import io.ntole.kvizic.room.shown
import io.ntole.kvizic.room.topicNameOf

/**
 * The player as the server knows them ([state]): their animal wearing its frame and crown, their name, title, best
 * topic and level; for a guest a card that says what Play Games keeps and connects it ([onPlayGames]); a board of
 * their games in rooms beside their solo runs, with the best solo run at each level; the four slots of what they
 * wear, each opening what they have of it to put on ([onWear]) or more from the shop ([onShop]); and the
 * achievements that earn the titles. [topics] name the best topic.
 */
@Composable
fun ProfileScreen(
    state: HomeState,
    topics: List<Topic>,
    modifier: Modifier = Modifier,
    onWear: (ShopItemKind, String?) -> Unit = { _, _ -> },
    onShop: () -> Unit = {},
    onPlayGames: () -> Unit = {},
) {
    val strings = LocalStrings.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val profile = state.profile
    var open by rememberSaveable { mutableStateOf<ShopItemKind?>(null) }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (profile == null) {
            LoadingSpinner(name = strings.loading, modifier = Modifier.padding(space.xl))
            return@Box
        }
        Column(
            Modifier
                .widthIn(max = space.contentWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = space.screen, vertical = space.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space.md),
        ) {
            Identity(state, profile, topics)
            if (state.offersPlayGames) {
                GuestCard(state, onConnect = tapped("profile.play_games", onClick = onPlayGames))
            }
            Board(profile.stats)
            Heading(strings.profile.locker)
            (state.avatarFailure ?: state.wearFailure)?.let { failure ->
                KvizicText(
                    strings.failureText(failure.error, failure.retryAfter),
                    style = type.caption,
                    color = colors.loss,
                )
            }
            Slots(state, profile, onOpen = { open = it })
            if (profile.achievements.isNotEmpty()) {
                Heading(
                    strings.profile.achievements,
                    "${profile.achievements.count { it.earned }} / ${profile.achievements.size}",
                )
                Achievements(profile.achievements)
            }
        }
        open?.let { kind ->
            LockerSheet(kind, state, profile, onWear = onWear, onShop = onShop, onClose = { open = null })
        }
    }
}

@Composable
private fun Identity(
    state: HomeState,
    profile: Profile,
    topics: List<Topic>,
) {
    val strings = LocalStrings.current
    val words = strings.game
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val animal = state.changingAvatar ?: profile.avatarId
    val level = profile.level
    Panel(Modifier.fillMaxWidth(), kind = PanelKind.SCREEN, padding = space.md) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(space.md)) {
            Avatar(
                animal,
                seat = 0,
                modifier = Modifier.padding(top = space.lg),
                size = AvatarSize.LG,
                host = profile.crownId != null,
                level = level.number,
                frame = profile.frameId,
                crown = profile.crownId,
                contentDescription = "${strings.avatarName(animal)}, ${words.level.fill(level.number)}",
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.xs)) {
                KvizicText(shown(profile.displayName), style = type.headline)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(space.xs),
                    verticalArrangement = Arrangement.spacedBy(space.xs),
                ) {
                    profile.achievements.firstOrNull { it.id == profile.titleId }?.let { worn ->
                        Chip(worn.titleIn(language), tone = ChipTone.ACCENT)
                    }
                    profile.stats.bestTopicId?.let { id ->
                        val name = topicNameOf(id, topics, language)
                        Chip(
                            name,
                            Modifier.clearAndSetSemantics { contentDescription = words.bestTopic.fill(name) },
                            icon = TopicIcons.of(id),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space.sm),
                ) {
                    LevelBar(
                        level.progress,
                        Modifier.weight(1f),
                        contentDescription = words.xpProgress.fill(level.xpIntoLevel, level.xpForLevel),
                    )
                    KvizicText(
                        "${level.xpIntoLevel} / ${level.xpForLevel}",
                        style = type.caption,
                        color = colors.onRaisedMuted,
                    )
                }
            }
        }
    }
}

private class Figure(
    val value: Int,
    val percent: Boolean = false,
) {
    val said: String get() = if (percent) "$value%" else "$value"
}

private class Line(
    val icon: ImageVector,
    val tint: Color,
    val word: String,
    val rooms: Figure?,
    val solo: Figure? = null,
)

@Composable
private fun Board(stats: PlayerStats) {
    val strings = LocalStrings.current
    val words = strings.profile
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val lines =
        listOf(
            Line(
                TopicIcons.of(GAMES_TOPIC),
                colors.onPage,
                words.games,
                Figure(stats.roomGames),
                Figure(stats.soloRuns),
            ),
            Line(
                KvizicIcons.Check,
                colors.gain,
                words.right,
                share(stats.roomAnswersCorrect, stats.roomAnswersGiven),
                share(stats.soloAnswersCorrect, stats.soloAnswersGiven),
            ),
            Line(KvizicIcons.Trophy, colors.primary, words.wins, Figure(stats.gamesWon)),
            Line(KvizicIcons.Podium, colors.onPage, words.podiums, Figure(stats.podiums)),
            Line(KvizicIcons.Bolt, colors.primary, words.best, stats.bestRoomScore?.let(::Figure)),
        )
    Panel(Modifier.fillMaxWidth(), kind = PanelKind.WELL, padding = space.md) {
        Column(verticalArrangement = Arrangement.spacedBy(space.sm)) {
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(WORD_SHARE))
                listOf(KvizicIcons.People to words.rooms, KvizicIcons.Person to words.solo).forEach { (icon, name) ->
                    Row(
                        Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space.xxs, Alignment.CenterHorizontally),
                    ) {
                        KvizicIcon(icon, contentDescription = null, tint = colors.onPage, size = space.icon.small)
                        KvizicText(name, style = type.label, maxLines = 1)
                    }
                }
            }
            lines.forEach { line ->
                val said =
                    listOfNotNull(
                        line.rooms?.let { words.inRooms.fill(it.said) },
                        line.solo?.let { words.inSolo.fill(it.said) },
                    ).joinToString(", ", prefix = "${line.word}: ")
                Row(
                    Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = said },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(WORD_SHARE),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space.xs),
                    ) {
                        KvizicIcon(line.icon, contentDescription = null, tint = line.tint, size = space.icon.small)
                        KvizicText(line.word, style = type.caption, color = colors.onPageMuted, maxLines = 1)
                    }
                    Cell(line.rooms, Modifier.weight(1f))
                    Cell(line.solo, Modifier.weight(1f))
                }
            }
            SoloBests(stats)
        }
    }
}

@Composable
private fun Cell(
    figure: Figure?,
    modifier: Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (figure == null) {
            Dot()
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FlipNumber(figure.value, size = FlapSize.SMALL)
                if (figure.percent) KvizicText("%", style = KvizicTheme.type.bodyStrong)
            }
        }
    }
}

@Composable
private fun Dot() {
    KvizicText("·", style = KvizicTheme.type.bodyStrong, color = KvizicTheme.colors.onPageMuted)
}

@Composable
private fun SoloBests(stats: PlayerStats) {
    val words = LocalStrings.current.game
    val space = KvizicTheme.space
    val levels = LobbyDifficulty.entries
    val bests = levels.mapNotNull { level -> stats.soloBests[level]?.let { "${words.levelName(level)} $it" } }
    Row(
        Modifier.fillMaxWidth().padding(top = space.xs).clearAndSetSemantics {
            if (bests.isNotEmpty()) contentDescription = words.soloBest.fill(bests.joinToString(", "))
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KvizicIcon(
            KvizicIcons.Person,
            contentDescription = null,
            tint = KvizicTheme.colors.onPage,
            size = space.icon.small,
        )
        levels.forEachIndexed { index, level ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                GaugeArt(index, levels.size, across = space.icon.large)
                stats.soloBests[level]?.let { FlipNumber(it, size = FlapSize.SMALL) } ?: Dot()
            }
        }
    }
}

@Composable
private fun Heading(
    text: String,
    count: String? = null,
) {
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    Row(Modifier.fillMaxWidth().padding(top = KvizicTheme.space.sm), verticalAlignment = Alignment.CenterVertically) {
        KvizicText(text, Modifier.weight(1f), style = type.label, color = colors.onPageMuted)
        count?.let { KvizicText(it, style = type.caption, color = colors.onPageMuted) }
    }
}

/** A guest's card: they play as a guest, Play Games keeps their level on every device, and Connect, with why the last try failed. */
@Composable
private fun GuestCard(
    state: HomeState,
    onConnect: () -> Unit,
) {
    val strings = LocalStrings.current
    val words = strings.game
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    Panel(Modifier.fillMaxWidth(), padding = space.md) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(space.md)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.xxs)) {
                KvizicText(words.guest, style = type.bodyStrong)
                KvizicText(words.guestKeepsLevel, style = type.caption, color = colors.onRaisedMuted)
                state.playGamesFailure?.let { failure ->
                    KvizicText(
                        strings.playGamesFailureText(failure.error, failure.retryAfter),
                        style = type.caption,
                        color = colors.loss,
                    )
                }
            }
            StageButton(
                words.connectPlayGames,
                onClick = onConnect,
                size = ButtonSize.SMALL,
                enabled = !state.linkingPlayGames,
            )
        }
    }
}

private fun share(
    right: Int,
    given: Int,
): Figure? = if (given > 0) Figure(right * PERCENT / given, percent = true) else null

private const val PERCENT = 100

private const val GAMES_TOPIC = "GAMES"

private const val WORD_SHARE = 1.2f
