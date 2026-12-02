package io.ntole.kvizic.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.ntole.kvizic.analytics.tappedAt
import io.ntole.kvizic.core.domain.player.Achievement
import io.ntole.kvizic.core.domain.player.AchievementGroup
import io.ntole.kvizic.core.region.ContentLanguages
import io.ntole.kvizic.design.component.AnswerTileState
import io.ntole.kvizic.design.component.Avatar
import io.ntole.kvizic.design.component.AvatarSize
import io.ntole.kvizic.design.component.Explainer
import io.ntole.kvizic.design.component.Explanation
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.LevelBar
import io.ntole.kvizic.design.component.TopicDisc
import io.ntole.kvizic.design.component.explainedBy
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
internal fun AchievementGrid(
    achievements: List<Achievement>,
    groups: List<AchievementGroup>,
    explainer: Explainer,
) {
    val words = LocalStrings.current.profile
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val known = groups.map { it.id }.toSet()
    val shelves =
        groups.map { group -> wordsIn(group.names, language) to achievements.filter { it.group == group.id } } +
            (words.achievements to achievements.filter { it.group !in known })
    val pick = tappedAt("profile.achievement") { index -> explainer.toggle(achievements[index].id) }
    shelves.filter { (_, shelf) -> shelf.isNotEmpty() }.forEach { (name, shelf) ->
        if (groups.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                KvizicText(name, Modifier.weight(1f), style = type.caption, color = colors.onPageMuted)
                KvizicText(
                    "${shelf.count { it.earned }} / ${shelf.size}",
                    style = type.caption,
                    color = colors.onPageMuted,
                )
            }
        }
        shelf.chunked(COLUMNS).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(space.sm)) {
                row.forEach { achievement ->
                    val index = achievements.indexOf(achievement)
                    Cell(
                        achievement,
                        index,
                        Modifier.weight(1f).explainedBy(explainer, achievement.id),
                        onClick = { pick(index) },
                    )
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

internal fun explanationOf(
    achievement: Achievement,
    language: Language,
): Explanation = Explanation(wordsIn(achievement.how, language), achievement.titleIn(language))

@Composable
internal fun AchievementProgress(achievement: Achievement) {
    if (achievement.earned || achievement.goal <= 1) return
    val space = KvizicTheme.space
    Row(
        Modifier.fillMaxWidth().padding(top = space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space.sm),
    ) {
        LevelBar(achievement.progress.toFloat() / achievement.goal, Modifier.weight(1f))
        KvizicText(
            "${achievement.progress} / ${achievement.goal}",
            style = KvizicTheme.type.caption,
            color =
                KvizicTheme.skin.parts.tile
                    .content(AnswerTileState.IDLE),
        )
    }
}

@Composable
private fun Cell(
    achievement: Achievement,
    index: Int,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val title = achievement.titleIn(language)
    val swept = achievement.progress.toFloat() / achievement.goal.coerceAtLeast(1)
    val said =
        listOfNotNull(
            "$title: ${wordsIn(achievement.how, language)}",
            standingOf(achievement),
        ).joinToString(", ")
    Column(
        modifier
            .semantics(mergeDescendants = true) { contentDescription = said }
            .clickable(role = Role.Button, onClick = cued(Cue.TAP_SOFT, onClick)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(space.xxs),
    ) {
        Box(
            Modifier.size(space.avatar.md + space.sm).drawBehind {
                if (!achievement.earned && achievement.goal > 1) {
                    val line = space.xxs.toPx()
                    val ring = Stroke(line)
                    drawCircle(
                        colors.onPageMuted,
                        radius = size.minDimension / 2 - line / 2,
                        alpha = TRACK,
                        style = ring,
                    )
                    drawArc(
                        colors.onPageAccent,
                        startAngle = -QUARTER,
                        sweepAngle = WHOLE * swept,
                        useCenter = false,
                        topLeft = Offset(line / 2, line / 2),
                        size = Size(size.width - line, size.height - line),
                        style = ring,
                    )
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            if (achievement.icon.startsWith(AVATAR)) {
                Avatar(
                    achievement.icon.removePrefix(AVATAR),
                    seat = index,
                    size = AvatarSize.MD,
                    dimmed = !achievement.earned,
                )
            } else {
                TopicDisc(achievementIcon(achievement), index, space.avatar.md, lit = achievement.earned)
            }
        }
        KvizicText(
            title,
            style = type.caption,
            color = if (achievement.earned) colors.onPage else colors.onPageMuted,
            maxLines = 2,
            textAlign = TextAlign.Center,
            autoSize = TextAutoSize.StepBased(type.caption.style.fontSize * NAME_LEAST, type.caption.style.fontSize),
        )
    }
}

@Composable
private fun standingOf(achievement: Achievement): String? {
    val strings = LocalStrings.current
    return when {
        achievement.earned -> strings.profile.earned
        achievement.goal > 1 -> strings.titles.progress.fill(achievement.progress, achievement.goal)
        else -> null
    }
}

private fun achievementIcon(achievement: Achievement): ImageVector {
    val key = achievement.icon
    return ICONS[key]
        ?: key.removePrefix(TOPIC).takeIf { key.startsWith(TOPIC) }?.let(TopicIcons::ofGroup)
        ?: when (achievement.id) {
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
}

private val ICONS: Map<String, ImageVector> by lazy {
    mapOf(
        "flag" to KvizicIcons.Flag,
        "thumb_up" to KvizicIcons.ThumbUp,
        "share" to KvizicIcons.Share,
        "search" to KvizicIcons.Search,
        "flame" to KvizicIcons.Flame,
        "person" to KvizicIcons.Person,
        "skip" to KvizicIcons.Skip,
        "oops" to KvizicIcons.Oops,
        "clap" to KvizicIcons.Clap,
        "people" to KvizicIcons.People,
        "heart" to KvizicIcons.Heart,
        "crown" to KvizicIcons.Crown,
        "bolt" to KvizicIcons.Bolt,
        "globe" to KvizicIcons.Globe,
        "clock" to KvizicIcons.Clock,
        "trophy" to KvizicIcons.Trophy,
        "phoenix" to KvizicIcons.Phoenix,
        "arrows" to KvizicIcons.Arrows,
        "magnet" to KvizicIcons.Magnet,
        "walnut" to KvizicIcons.Walnut,
    )
}

private const val TOPIC = "topic."

private const val AVATAR = "avatar."

private const val COLUMNS = 3

private const val NAME_LEAST = 0.75f

private const val TRACK = 0.3f

private const val QUARTER = 90f

private const val WHOLE = 360f

/** The words of this achievement's title in [language]. */
internal fun Achievement.titleIn(language: Language): String = wordsIn(title, language)

private fun wordsIn(
    words: Map<String, String>,
    language: Language,
): String = nameIn(language, words[ContentLanguages.SERBIAN].orEmpty(), words[Language.ENGLISH.tag].orEmpty(), words)
