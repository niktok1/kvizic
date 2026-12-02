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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.core.domain.language.SerbianScript
import io.ntole.kvizic.core.domain.region.ContentLanguages
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.core.domain.topic.TopicGroup
import io.ntole.kvizic.design.component.ButtonKind
import io.ntole.kvizic.design.component.ButtonSize
import io.ntole.kvizic.design.component.Ducat
import io.ntole.kvizic.design.component.GroupTile
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.StageButton
import io.ntole.kvizic.design.component.StageDialog
import io.ntole.kvizic.design.component.StageIconButton
import io.ntole.kvizic.design.component.TextInput
import io.ntole.kvizic.design.component.TopicDisc
import io.ntole.kvizic.design.component.TopicTile
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.icon.TopicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.home.HomeFailure
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.language.failureText
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.navigation.BackTopBar
import io.ntole.kvizic.navigation.SystemBack
import io.ntole.kvizic.shop.ShopAction

/**
 * The player's side of the packs of questions a picker lists: those they [owned]; what buying the one [offer]ed
 * costs them ([buy], none until the shop is read); whether a buy is [busy], and why the last one [failure]d.
 * [confirm] buys the pack offered, and [dismissFailure] takes the failure down.
 */
@Immutable
class PackOffer(
    val owned: Set<String> = emptySet(),
    val buy: ShopAction.Buy? = null,
    val busy: Boolean = false,
    val failure: HomeFailure? = null,
    val offer: (String) -> Unit = {},
    val confirm: () -> Unit = {},
    val dismissFailure: () -> Unit = {},
)

/**
 * The topics a room plays, picked from every topic the server lists, so hundreds stay easy to find. First Све теме,
 * which is none picked, and the groups, each a tile with its picture and a bulb for each of its topics, lit as they
 * are picked; a group opened lists its topics as tiles to pick, under a button that picks every topic in it, or none
 * once all are. A topic with fewer questions than a game of [questionCount] takes is greyed, since another topic tops
 * it up. The bar's magnifier searches every topic by any part of its name, whatever the script, case or accents
 * typed. [picked] is what is picked, which [onChange] changes; [onDone] goes back to the settings, as back does from
 * the groups; from a group or the search, back goes to the groups. The packs of questions come last, under Пакети: one
 * the player has in [packs], or one picked already, as a room handed on keeps it, is a topic like any other; one they
 * have not shows its price and opens a card that sells it, the pack picked once it is bought; under them, that more
 * are coming.
 */
@Composable
internal fun TopicPicker(
    picked: List<String>,
    topics: List<Topic>,
    groups: List<TopicGroup>,
    questionCount: Int,
    onChange: (List<String>) -> Unit,
    onDone: () -> Unit,
    packs: PackOffer = PackOffer(),
) {
    val strings = LocalStrings.current
    val words = strings.game
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    var offered by rememberSaveable { mutableStateOf<String?>(null) }
    val sections = sectionsOf(topics, groups, words.otherTopics, strings.packs.packs, language)
    LaunchedEffect(offered, packs.owned) {
        val bought = offered?.takeIf { it in packs.owned } ?: return@LaunchedEffect
        offered = null
        if (bought !in picked) onChange(picked + bought)
    }
    val open = sections.indexOfFirst { it.id == opened }.takeIf { it >= 0 }
    val toGroups = {
        searching = false
        query = ""
        opened = null
    }
    SystemBack(enabled = searching || open != null, onBack = toGroups)
    val tile: @Composable (Topic, Int) -> Unit = { topic, tone ->
        val isPicked = topic.id in picked
        val price = topic.price?.takeIf { topic.id !in packs.owned && !isPicked }
        val thin = price == null && topic.questionCount < questionCount
        TopicTile(
            name = topicName(topic, language),
            icon = TopicIcons.of(topic.id),
            tone = tone,
            picked = isPicked && price == null,
            onToggle =
                if (price != null) {
                    tapped("topics.pack", mapOf("pack" to topic.id)) {
                        packs.offer(topic.id)
                        offered = topic.id
                    }
                } else {
                    tapped("topics.topic", mapOf("topic" to topic.id)) {
                        onChange(if (isPicked) picked - topic.id else picked + topic.id)
                    }
                },
            thin = thin,
            note =
                price?.let {
                    "${words.questionCount.of(
                        topic.questionCount,
                        language,
                    )} · ${strings.economy.coins.of(it, language)}"
                } ?: words.fewQuestions.takeIf { thin },
            locked = price != null,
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
                        Opened(sections[open], open, picked, onChange, tile, packs = sections[open].id == PACKS)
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
    topics.firstOrNull { it.id == offered && it.price != null }?.let { pack ->
        PackCard(pack, packs) {
            offered = null
            packs.dismissFailure()
        }
    }
}

/** The card that sells [pack]: what it holds, how many questions, and its price, or how many coins the player lacks. */
@Composable
internal fun PackCard(
    pack: Topic,
    offer: PackOffer,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val language = LocalLanguage.current
    val economy = strings.economy
    val buy = offer.buy
    val failure = offer.failure
    val said =
        listOfNotNull(
            nameIn(language, pack.descriptions[ContentLanguages.SERBIAN].orEmpty(), "", pack.descriptions)
                .takeIf { it.isNotBlank() },
            strings.game.questionCount.of(pack.questionCount, language),
            buy?.takeIf { it.missing > 0 }?.let { economy.missing.fill(economy.coins.of(it.missing, language)) },
            failure?.let { strings.failureText(it.error, it.retryAfter) },
        ).joinToString("\n")
    StageDialog(onDismiss = onDismiss, title = topicName(pack, language), text = said) {
        StageButton(
            strings.packs.later,
            onClick = tapped("topics.pack_later", onClick = onDismiss),
            kind = ButtonKind.SECONDARY,
            size = ButtonSize.SMALL,
        )
        StageButton(
            (buy?.price ?: pack.price ?: 0).toString(),
            onClick = tapped("topics.pack_buy", mapOf("pack" to pack.id), onClick = offer.confirm),
            size = ButtonSize.SMALL,
            enabled = buy != null && buy.missing == 0 && !offer.busy,
            trailing = { Ducat(KvizicTheme.space.icon.medium) },
        )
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
    packs: Boolean,
) {
    val words = LocalStrings.current.game
    val space = KvizicTheme.space
    val ids = section.topics.map { it.id }
    val all = picked.containsAll(ids)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(space.sm)) {
        TopicDisc(TopicIcons.ofGroup(section.id), tone, space.touchTarget)
        KvizicText(section.name, Modifier.weight(1f), style = KvizicTheme.type.headline, maxLines = 1)
    }
    Spacer(Modifier.height(space.sm))
    if (!packs) {
        StageButton(
            words.wholeGroup,
            onClick =
                tapped("topics.whole_group", mapOf("group" to section.id)) {
                    onChange(if (all) picked - ids.toSet() else (picked + ids).distinct())
                },
            modifier = Modifier.fillMaxWidth(),
            kind = if (all) ButtonKind.PRIMARY else ButtonKind.SECONDARY,
            size = ButtonSize.SMALL,
            icon = KvizicIcons.Check,
        )
        Spacer(Modifier.height(space.sm))
    }
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.xs)) {
        items(section.topics, key = { it.id }) { tile(it, tone) }
        if (packs) {
            item(key = "coming") {
                KvizicText(
                    LocalStrings.current.packs.comingSoon,
                    Modifier.fillMaxWidth().padding(vertical = space.md),
                    style = KvizicTheme.type.body,
                    color = KvizicTheme.colors.onPageMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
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

/**
 * Every group in its order with its topics in theirs, the topics in no group under [otherName], and last the packs
 * of questions under [packsName].
 */
private fun sectionsOf(
    topics: List<Topic>,
    groups: List<TopicGroup>,
    otherName: String,
    packsName: String,
    language: Language,
): List<Section> {
    val known = groups.map { it.id }.toSet()
    val (packs, plain) = topics.partition { it.price != null }
    val grouped =
        groups.map { group ->
            Section(group.id, groupName(group, language), plain.filter { it.groupId == group.id })
        }
    val other = Section(OTHER, otherName, plain.filter { it.groupId == null || it.groupId !in known })
    return (grouped + other + Section(PACKS, packsName, packs)).filter { it.topics.isNotEmpty() }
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
 * The topics picked, as a room's chip names them: Све теме for none, the names of up to [named], two unless said,
 * and how many more past that.
 */
internal fun topicsSummary(
    picked: List<String>,
    topics: List<Topic>,
    language: Language,
    allTopics: String,
    named: Int = SUMMARY_NAMES,
): String {
    if (picked.isEmpty()) return allTopics
    val names = picked.map { topicNameOf(it, topics, language) }
    if (names.size <= named) return names.joinToString(", ")
    // A count is the same in every language, so it is no string of theirs.
    return names.take(named).joinToString(", ") + " +" + (names.size - named)
}

/** The id the topics in no group are listed under. */
private const val OTHER = "_other"

/** The id the packs of questions are listed under, which is also their picture's. */
private const val PACKS = "PACKS"

/** How many topics' names a summary gives before it counts the rest. */
private const val SUMMARY_NAMES = 2
