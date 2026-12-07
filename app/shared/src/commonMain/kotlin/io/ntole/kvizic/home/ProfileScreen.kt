package io.ntole.kvizic.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.ShopItemKind
import io.ntole.kvizic.core.domain.playgames.GameService
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.design.component.Avatar
import io.ntole.kvizic.design.component.AvatarSize
import io.ntole.kvizic.design.component.ButtonSize
import io.ntole.kvizic.design.component.Chip
import io.ntole.kvizic.design.component.ChipTone
import io.ntole.kvizic.design.component.ExplainerBox
import io.ntole.kvizic.design.component.Explanation
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.LevelBar
import io.ntole.kvizic.design.component.Panel
import io.ntole.kvizic.design.component.PanelKind
import io.ntole.kvizic.design.component.StageButton
import io.ntole.kvizic.design.component.rememberExplainer
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.language.avatarName
import io.ntole.kvizic.language.failureText
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.language.playGamesFailureText
import io.ntole.kvizic.loading.LoadingSpinner
import io.ntole.kvizic.room.shown

/**
 * The player as the server knows them ([state]): their animal wearing its frame and crown, their name, title and
 * level; for a guest a card that says what Play Games keeps and connects it ([onPlayGames]); their games with
 * friends in figures, each saying what it counts at a tap, the players they play with most and their best
 * [topics]; the four slots of what they wear, each opening what they have of it to put on ([onWear]) or more from
 * the shop on its own tab ([onShop]); and the achievements by group.
 */
@Composable
fun ProfileScreen(
    state: HomeState,
    topics: List<Topic>,
    modifier: Modifier = Modifier,
    onWear: (ShopItemKind, String?) -> Unit = { _, _ -> },
    onShop: (ShopItemKind) -> Unit = {},
    onPlayGames: () -> Unit = {},
) {
    val strings = LocalStrings.current
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val profile = state.profile
    var open by rememberSaveable { mutableStateOf<ShopItemKind?>(null) }
    val explainer = rememberExplainer()
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (profile == null) {
            LoadingSpinner(name = strings.loading, modifier = Modifier.padding(space.xl))
            return@Box
        }
        val figures = statsOf(profile.stats)
        val explanation =
            explainer.open?.let { key ->
                figures.explanationOf(key)
                    ?: Explanation(strings.profile.titlesFrom, strings.profile.title).takeIf { key == TITLE_SLOT }
                    ?: Explanation(strings.profile.matesHow, strings.profile.mates).takeIf { key == MATES }
                    ?: profile.achievements.firstOrNull { it.id == key }?.let { explanationOf(it, language) }
            }
        ExplainerBox(
            explainer,
            explanationOf = { explanation },
            modifier = Modifier.widthIn(max = space.contentWidth).fillMaxSize(),
            footer = { key -> profile.achievements.firstOrNull { it.id == key }?.let { AchievementProgress(it) } },
            onBubbleTap = tapped("profile.explain", mapOf("what" to explainer.open), onClick = explainer::close),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = space.screen, vertical = space.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(space.md),
            ) {
                Identity(state, profile)
                if (state.offersPlayGames) {
                    GuestCard(state, onConnect = tapped("profile.play_games", onClick = onPlayGames))
                }
                StatTiles(figures, explainer)
                Company(profile.mates, explainer)
                BestTopics(profile.stats.bestTopics, topics)
                Heading(strings.profile.locker)
                (state.avatarFailure ?: state.wearFailure)?.let { failure ->
                    KvizicText(
                        strings.failureText(failure.error, failure.retryAfter),
                        style = type.caption,
                        color = colors.loss,
                    )
                }
                Slots(state, profile, explainer, onOpen = { open = it })
                if (profile.achievements.isNotEmpty()) {
                    Heading(
                        strings.profile.achievements,
                        "${profile.achievements.count { it.earned }} / ${profile.achievements.size}",
                    )
                    AchievementGrid(profile.achievements, profile.achievementGroups, explainer)
                }
            }
        }
        open?.let { kind ->
            LockerSheet(kind, state, profile, onWear = onWear, onShop = { onShop(kind) }, onClose = { open = null })
        }
    }
}

@Composable
private fun Identity(
    state: HomeState,
    profile: Profile,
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
                profile.achievements.firstOrNull { it.id == profile.titleId }?.let { worn ->
                    Chip(worn.titleIn(language), tone = ChipTone.ACCENT)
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

internal class Figure(
    val value: Int,
    val percent: Boolean = false,
) {
    val said: String get() = if (percent) "$value%" else "$value"
}

@Composable
internal fun Dot() {
    KvizicText("·", style = KvizicTheme.type.bodyStrong, color = KvizicTheme.colors.onPageMuted)
}

@Composable
internal fun Heading(
    text: String,
    count: String? = null,
    modifier: Modifier = Modifier,
) {
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    Row(modifier.fillMaxWidth().padding(top = KvizicTheme.space.sm), verticalAlignment = Alignment.CenterVertically) {
        KvizicText(text, Modifier.weight(1f), style = type.label, color = colors.onPageMuted)
        count?.let { KvizicText(it, style = type.caption, color = colors.onPageMuted) }
    }
}

/**
 * A guest's card: they play as a guest, Play Games or Game Center keeps their level on every device, and Connect, with
 * why the last try failed.
 */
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
                val gameCenter = state.gameService == GameService.GAME_CENTER
                val keeps = if (gameCenter) words.guestKeepsLevelGameCenter else words.guestKeepsLevel
                KvizicText(keeps, style = type.caption, color = colors.onRaisedMuted)
                state.playGamesFailure?.let { failure ->
                    KvizicText(
                        strings.playGamesFailureText(failure.error, failure.retryAfter, state.gameService),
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

internal fun share(
    right: Int,
    given: Int,
): Figure? = if (given > 0) Figure(right * PERCENT / given, percent = true) else null

private const val PERCENT = 100

internal const val GAMES_TOPIC = "GAMES"
