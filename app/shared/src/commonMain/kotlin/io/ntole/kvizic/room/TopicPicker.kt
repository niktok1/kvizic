package io.ntole.kvizic.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.core.domain.language.SerbianScript
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.core.domain.topic.TopicGroup
import io.ntole.kvizic.design.component.ButtonKind
import io.ntole.kvizic.design.component.ButtonSize
import io.ntole.kvizic.design.component.GroupTile
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.StageButton
import io.ntole.kvizic.design.component.StageIconButton
import io.ntole.kvizic.design.component.TextInput
import io.ntole.kvizic.design.component.TopicDisc
import io.ntole.kvizic.design.component.TopicTile
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.icon.TopicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.navigation.BackTopBar
import io.ntole.kvizic.navigation.SystemBack

/**
 * The topics a room plays, picked from every topic the server lists, so hundreds stay easy to find. First Све теме,
 * which is none picked, and the groups, each a tile with its picture and a bulb for each of its topics, lit as they
 * are picked; a group opened lists its topics as tiles to pick, under a button that picks every topic in it, or none
 * once all are. A topic with fewer questions than a game of [questionCount] takes is greyed, since another topic tops
 * it up. The bar's magnifier searches every topic by any part of its name, whatever the script, case or accents
 * typed. [picked] is what is picked, which [onChange] changes; [onDone] goes back to the settings, as back does from
 * the groups; from a group or the search, back goes to the groups.
 */
@Composable
internal fun TopicPicker(
    picked: List<String>,
    topics: List<Topic>,
    groups: List<TopicGroup>,
    questionCount: Int,
    onChange: (List<String>) -> Unit,
    onDone: () -> Unit,
) {
    val words = LocalStrings.current.game
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    val sections = sectionsOf(topics, groups, words.otherTopics, language)
    val open = sections.indexOfFirst { it.id == opened }.takeIf { it >= 0 }
    val toGroups = {
        searching = false
        query = ""
        opened = null
    }
    SystemBack(enabled = searching || open != null, onBack = toGroups)
    val tile: @Composable (Topic, Int) -> Unit = { topic, tone ->
        val isPicked = topic.id in picked
        TopicTile(
            name = topicName(topic, language),
            icon = TopicIcons.of(topic.id),
            tone = tone,
            picked = isPicked,
            onToggle =
                tapped("topics.topic", mapOf("topic" to topic.id)) {
                    onChange(if (isPicked) picked - topic.id else picked + topic.id)
                },
            thin = topic.questionCount < questionCount,
            note = words.fewQuestions.takeIf { topic.questionCount < questionCount },
        )
    }
    Column(Modifier.fillMaxSize()) {
        BackTopBar(
            onBack = if (searching || open != null) toGroups else onDone,
            title = words.topics,
            actions = {
                if (!searching) {
                    StageIconButton(
                        KvizicIcons.Search,
                        words.searchTopics,
                        onClick =
                            tapped("topics.search") {
                                searching = true
                                opened = null
                            },
                        small = true,
                    )
                }
            },
        )
        Box(Modifier.weight(1f)) {
            Page {
                when {
                    searching -> {
                        Found(query, { query = it }, sections, language, tile)
                    }

                    open != null -> {
                        Opened(sections[open], open, picked, onChange, tile)
                    }

                    else -> {
                        Groups(sections, picked, onChange) {
                            searching = false
                            opened = it
                        }
                    }
                }
                Spacer(Modifier.height(space.md))
                StageButton(
                    if (picked.isEmpty()) {
                        words.done
                    } else {
                        "${words.done} · ${words.topicCount.of(
                            picked.size,
                            language,
                        )}"
                    },
                    onClick = tapped("topics.done", onClick = onDone),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.Groups(
    sections: List<Section>,
    picked: List<String>,
    onChange: (List<String>) -> Unit,
    onOpen: (String) -> Unit,
) {
    val words = LocalStrings.current.game
    val space = KvizicTheme.space
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.sm)) {
        item(key = "all") {
            StageButton(
                words.allTopics,
                onClick = tapped("topics.all") { onChange(emptyList()) },
                modifier = Modifier.fillMaxWidth(),
                kind = if (picked.isEmpty()) ButtonKind.PRIMARY else ButtonKind.DARK,
                size = ButtonSize.SMALL,
            )
        }
        sections.forEachIndexed { tone, section ->
            item(key = "group-${section.id}") {
                val count = section.topics.count { it.id in picked }
                GroupTile(
                    name = section.name,
                    icon = TopicIcons.ofGroup(section.id),
                    tone = tone,
                    picked = count,
                    count = section.topics.size,
                    said = "$count / ${section.topics.size}",
                    onOpen = tapped("topics.group", mapOf("group" to section.id)) { onOpen(section.id) },
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.Opened(
    section: Section,
    tone: Int,
    picked: List<String>,
    onChange: (List<String>) -> Unit,
    tile: @Composable (Topic, Int) -> Unit,
) {
    val words = LocalStrings.current.game
    val space = KvizicTheme.space
    val ids = section.topics.map { it.id }
    val whole = picked.containsAll(ids)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(space.sm)) {
        TopicDisc(TopicIcons.ofGroup(section.id), tone, space.touchTarget)
        KvizicText(section.name, Modifier.weight(1f), style = KvizicTheme.type.headline, maxLines = 1)
    }
    Spacer(Modifier.height(space.sm))
    StageButton(
        words.wholeGroup,
        onClick =
            tapped("topics.whole_group", mapOf("group" to section.id)) {
                onChange(if (whole) picked - ids.toSet() else (picked + ids).distinct())
            },
        modifier = Modifier.fillMaxWidth(),
        kind = if (whole) ButtonKind.PRIMARY else ButtonKind.SECONDARY,
        size = ButtonSize.SMALL,
        icon = KvizicIcons.Check,
    )
    Spacer(Modifier.height(space.sm))
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.xs)) {
        items(section.topics, key = { it.id }) { tile(it, tone) }
    }
}

@Composable
private fun ColumnScope.Found(
    query: String,
    onQuery: (String) -> Unit,
    sections: List<Section>,
    language: Language,
    tile: @Composable (Topic, Int) -> Unit,
) {
    val words = LocalStrings.current.game
    val space = KvizicTheme.space
    val key = searchKey(query)
    val found = sections.mapIndexedNotNull { tone, section -> section.matching(key, language)?.let { tone to it } }
    TextInput(value = query, onValueChange = onQuery, label = words.searchTopics, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(space.sm))
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.xs)) {
        if (found.isEmpty()) {
            item(key = "none") {
                KvizicText(
                    words.noTopicFound,
                    Modifier.padding(vertical = space.md),
                    style = KvizicTheme.type.body,
                    color = KvizicTheme.colors.onPageMuted,
                )
            }
        }
        found.forEach { (tone, section) -> items(section.topics, key = { it.id }) { tile(it, tone) } }
    }
}

/** A group as the picker lists it, or the topics in none under [OTHER]. */
private data class Section(
    val id: String,
    val name: String,
    val topics: List<Topic>,
) {
    /** The section with only the topics [key] finds, or none when it finds none; all of it for no key. */
    fun matching(
        key: String,
        language: Language,
    ): Section? {
        if (key.isEmpty()) return this
        val kept = topics.filter { topic -> searchedNames(topic, language).any { key in searchKey(it) } }
        return if (kept.isEmpty()) null else copy(topics = kept)
    }
}

/** Every group in its order with its topics in theirs, and the topics in no group last, under [otherName]. */
private fun sectionsOf(
    topics: List<Topic>,
    groups: List<TopicGroup>,
    otherName: String,
    language: Language,
): List<Section> {
    val known = groups.map { it.id }.toSet()
    val grouped =
        groups.map { group ->
            Section(group.id, groupName(group, language), topics.filter { it.groupId == group.id })
        }
    val other = Section(OTHER, otherName, topics.filter { it.groupId == null || it.groupId !in known })
    return (grouped + other).filter { it.topics.isNotEmpty() }
}

/** A group's name in [language], as a topic's is (`nameIn`). */
internal fun groupName(
    group: TopicGroup,
    language: Language,
): String = nameIn(language, group.nameSr, group.nameEn, group.names)

/**
 * The names a search finds [topic] by: the one shown in [language], the Serbian, which a player of any of the
 * region's languages may type, and the English.
 */
internal fun searchedNames(
    topic: Topic,
    language: Language,
): List<String> = listOf(topicName(topic, language), topic.nameSr, topic.nameEn)

/**
 * [text] as a search compares it: Latin, lower case, and without its accents, so a query typed in either
 * script, any case, on a keyboard with none of the region's letters, finds a name: *spo*, *Спо* and *SPO* find
 * *Спорт*, *nauka* finds *Наука*, and *djak* and *đak* alike find *Ђак*. Macedonian's own letters are spelled
 * as its Latin spells them, the accents left off: ѓ and ǵ as *gj*, ќ and ḱ as *kj*, ѕ as *dz*.
 */
internal fun searchKey(text: String): String =
    SerbianScript
        .toLatin(text.trim())
        .lowercase()
        .replace("đ", "dj")
        .replace("ѓ", "gj")
        .replace("ǵ", "gj")
        .replace("ќ", "kj")
        .replace("ḱ", "kj")
        .replace("ѕ", "dz")
        .map { char ->
            when (char) {
                'č', 'ć' -> 'c'
                'š' -> 's'
                'ž' -> 'z'
                else -> char
            }
        }.joinToString("")

/**
 * The topics picked, as a room's chip names them: Све теме for none, the names of one or two, and two
 * names and how many more past that.
 */
internal fun topicsSummary(
    picked: List<String>,
    topics: List<Topic>,
    language: Language,
    allTopics: String,
): String {
    if (picked.isEmpty()) return allTopics
    val names = picked.map { topicNameOf(it, topics, language) }
    if (names.size <= SUMMARY_NAMES) return names.joinToString(", ")
    // A count is the same in every language, so it is no string of theirs.
    return names.take(SUMMARY_NAMES).joinToString(", ") + " +" + (names.size - SUMMARY_NAMES)
}

/** The id the topics in no group are listed under. */
private const val OTHER = "_other"

/** How many topics' names a summary gives before it counts the rest. */
private const val SUMMARY_NAMES = 2
