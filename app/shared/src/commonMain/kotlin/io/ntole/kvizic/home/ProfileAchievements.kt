package io.ntole.kvizic.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.ntole.kvizic.analytics.tappedAt
import io.ntole.kvizic.core.domain.player.Achievement
import io.ntole.kvizic.core.region.ContentLanguages
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.LevelBar
import io.ntole.kvizic.design.component.Panel
import io.ntole.kvizic.design.component.PanelKind
import io.ntole.kvizic.design.component.TopicDisc
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.icon.TopicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.cued
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.room.nameIn

@Composable
internal fun Achievements(achievements: List<Achievement>) {
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val language = LocalLanguage.current
    val ordered = achievements.sortedByDescending { it.earned }
    var picked by rememberSaveable { mutableStateOf((ordered.firstOrNull { !it.earned } ?: ordered.first()).id) }
    val pick = tappedAt("profile.achievement") { index -> picked = ordered[index].id }
    Panel(Modifier.fillMaxWidth(), kind = PanelKind.WELL, padding = space.sm) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(space.sm)) {
            ordered.forEachIndexed { index, achievement ->
                Badge(achievement, index, chosen = achievement.id == picked, onClick = { pick(index) })
            }
        }
    }
    ordered.firstOrNull { it.id == picked }?.let { shown ->
        Column(Modifier.fillMaxWidth().clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(space.xxs)) {
            KvizicText(shown.titleIn(language), style = type.bodyStrong)
            KvizicText(wordsIn(shown.how, language), style = type.caption, color = colors.onPageMuted)
        }
    }
}

@Composable
private fun Badge(
    achievement: Achievement,
    index: Int,
    chosen: Boolean,
    onClick: () -> Unit,
) {
    val strings = LocalStrings.current
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val title = achievement.titleIn(language)
    val standing =
        if (achievement.earned) {
            strings.profile.earned
        } else {
            strings.titles.progress.fill(achievement.progress, achievement.goal)
        }
    Column(
        Modifier
            .widthIn(min = space.avatar.xl)
            .semantics(mergeDescendants = true) {
                contentDescription = "$title: ${wordsIn(achievement.how, language)}, $standing"
                selected = chosen
            }.clickable(role = Role.Button, onClick = cued(Cue.TAP_SOFT, onClick)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(space.xxs),
    ) {
        TopicDisc(achievementIcon(achievement.id), index, space.avatar.md, lit = achievement.earned)
        if (achievement.earned) {
            KvizicText(
                title,
                style = type.caption,
                color = if (chosen) colors.primary else colors.onPage,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
        } else {
            LevelBar(
                achievement.progress.toFloat() / achievement.goal.coerceAtLeast(1),
                Modifier.width(space.avatar.md),
            )
            KvizicText(
                "${achievement.progress} / ${achievement.goal}",
                style = type.caption,
                color = if (chosen) colors.primary else colors.onPageMuted,
            )
        }
    }
}

private fun achievementIcon(id: String): ImageVector =
    when (id) {
        "title.lucky" -> KvizicIcons.ThumbUp
        "title.finger" -> KvizicIcons.Bolt
        "title.bookworm" -> TopicIcons.of("LANGUAGE")
        "title.brain" -> TopicIcons.of("MATH")
        "title.star" -> KvizicIcons.Flame
        "title.knowall" -> KvizicIcons.Globe
        "title.encyclopedia" -> TopicIcons.of("KNOWLEDGE")
        "title.legend" -> KvizicIcons.Trophy
        else -> KvizicIcons.Clap
    }

/** The words of this achievement's title in [language]. */
internal fun Achievement.titleIn(language: Language): String = wordsIn(title, language)

private fun wordsIn(
    words: Map<String, String>,
    language: Language,
): String = nameIn(language, words[ContentLanguages.SERBIAN].orEmpty(), words[Language.ENGLISH.tag].orEmpty(), words)
