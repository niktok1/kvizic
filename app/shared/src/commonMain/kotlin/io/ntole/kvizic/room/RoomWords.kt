package io.ntole.kvizic.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.vector.ImageVector
import io.ntole.kvizic.core.domain.error.DomainError
import io.ntole.kvizic.core.domain.error.GameError
import io.ntole.kvizic.core.domain.language.SerbianScript
import io.ntole.kvizic.core.domain.lobby.LobbyDifficulty
import io.ntole.kvizic.core.domain.lobby.LobbyExit
import io.ntole.kvizic.core.domain.lobby.LobbyRules
import io.ntole.kvizic.core.domain.lobby.LobbySettings
import io.ntole.kvizic.core.domain.lobby.LobbyVisibility
import io.ntole.kvizic.core.domain.region.ContentLanguages
import io.ntole.kvizic.core.domain.report.QuestionReportReason
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.language.GameStrings
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.language.RoomSettingsStrings
import io.ntole.kvizic.language.Strings
import io.ntole.kvizic.language.failureText
import io.ntole.kvizic.language.fill
import kotlin.time.Duration

/** What the room let the player go for, as Home says it; none for leaving, which they did themselves. */
internal fun GameStrings.exitText(exit: LobbyExit): String? =
    when (exit) {
        LobbyExit.LEFT, LobbyExit.UPGRADE_REQUIRED -> null
        LobbyExit.KICKED -> exitKicked
        LobbyExit.VOTED_OUT -> exitVotedOut
        LobbyExit.NOT_BACK -> exitNotBack
        LobbyExit.LOBBY_CLOSED -> exitClosed
        LobbyExit.LOBBY_GONE -> exitGone
        LobbyExit.REPLACED -> exitReplaced
        LobbyExit.SESSION_ENDED -> exitSessionEnded
        LobbyExit.SERVER_RESTARTING -> exitRestarting
        LobbyExit.CONNECTION_LOST -> exitConnectionLost
    }

/** Why a seat could not be taken, in a few words: the room's own reasons first, then any failure's. */
internal fun Strings.entryFailureText(
    error: DomainError,
    retryAfter: Duration?,
): String =
    when (error) {
        GameError.LOBBY_NOT_FOUND -> game.roomNotFound
        GameError.LOBBY_FULL -> game.roomFull
        GameError.LOBBY_BANNED, GameError.LOBBY_VOTED_OUT -> game.roomBanned
        GameError.TOO_MANY_LOBBIES -> game.tooManyRooms
        GameError.SERVER_DRAINING -> game.serverDraining
        else -> failureText(error, retryAfter)
    }

/** A note the room shows, in words: [changed] are the chips a host's change moved, in a few words each. */
internal fun GameStrings.noteText(
    note: RoomNote,
    changed: List<String> = emptyList(),
): String =
    when (note) {
        RoomNote.OnlyHost -> {
            onlyHost
        }

        RoomNote.Refused -> {
            refused
        }

        RoomNote.TopicsToppedUp -> {
            topicsToppedUp
        }

        RoomNote.GameShortened -> {
            gameShortened
        }

        RoomNote.ServerRestarting -> {
            exitRestarting
        }

        RoomNote.Reported -> {
            reported
        }

        RoomNote.ReportFailed -> {
            refused
        }

        RoomNote.VoteTooSoon -> {
            voteTooSoon
        }

        RoomNote.CodeCopied -> {
            codeCopied
        }

        is RoomNote.HostChanged -> {
            if (note.you) youAreHost else hostChanged.fill(note.name)
        }

        is RoomNote.SettingsChanged -> {
            if (changed.isEmpty()) settingsChangedPlain else settingsChanged.fill(changed.joinToString(", "))
        }

        RoomNote.HostIdle -> {
            hostIdle
        }

        RoomNote.RoomIdle -> {
            roomIdle
        }
    }

/** The icon that names a note's kind, before its words. */
internal fun RoomNote.icon(): ImageVector =
    when (this) {
        RoomNote.OnlyHost, is RoomNote.HostChanged -> KvizicIcons.Mic
        RoomNote.Refused, RoomNote.ReportFailed -> KvizicIcons.Cross
        RoomNote.Reported, RoomNote.CodeCopied -> KvizicIcons.Check
        RoomNote.VoteTooSoon -> KvizicIcons.Clock
        RoomNote.TopicsToppedUp, RoomNote.GameShortened, is RoomNote.SettingsChanged -> KvizicIcons.Sliders
        RoomNote.ServerRestarting, RoomNote.HostIdle, RoomNote.RoomIdle -> KvizicIcons.Hourglass
    }

/** The word on the button of a note that asks something, or none for a note that does not. */
internal fun GameStrings.actionText(note: RoomNote): String? =
    when (note) {
        RoomNote.HostIdle -> stillWaiting
        RoomNote.RoomIdle -> stayInRoom
        else -> null
    }

/** A reason to report a question, as the report's dialog says it. */
internal fun GameStrings.reasonText(reason: QuestionReportReason): String =
    when (reason) {
        QuestionReportReason.WRONG_ANSWER -> reportWrongAnswer
        QuestionReportReason.TYPO -> reportTypo
        QuestionReportReason.AMBIGUOUS -> reportAmbiguous
        QuestionReportReason.OFFENSIVE -> reportOffensive
        QuestionReportReason.OTHER -> reportOther
    }

/** A reaction a room may send: its id on the wire, its icon, and its name for a screen reader. */
internal data class ReactionKind(
    val id: String,
    val icon: ImageVector,
    val name: (GameStrings) -> String,
)

/** The server's reactions, in its order, each with the design system's icon for it. */
internal val REACTIONS: List<ReactionKind> by lazy {
    listOf(
        ReactionKind("bravo", KvizicIcons.ThumbUp) { it.reactionBravo },
        ReactionKind("clap", KvizicIcons.Clap) { it.reactionClap },
        ReactionKind("fire", KvizicIcons.Flame) { it.reactionFire },
        ReactionKind("wow", KvizicIcons.Wow) { it.reactionWow },
        ReactionKind("laugh", KvizicIcons.Laugh) { it.reactionLaugh },
        ReactionKind("oops", KvizicIcons.Oops) { it.reactionOops },
        ReactionKind(LobbyRules.NUDGE, KvizicIcons.Bell) { it.reactionNudge },
    )
}

/** The emotes on the room's bar: every reaction but the nudge, which a member sends with a button of its own. */
internal val EMOTES: List<ReactionKind> by lazy { REACTIONS.filter { it.id != LobbyRules.NUDGE } }

/** The icon of the reaction [id], or none for one this build does not know. */
internal fun reactionIcon(id: String): ImageVector? = REACTIONS.firstOrNull { it.id == id }?.icon

/**
 * A word of the server's in the script shown: a question, an answer, a player's name. A language written in
 * Latin shows Serbian Cyrillic in Latin made from it: a player's name, or a question with no text in the
 * player's language but the Serbian. One written in Cyrillic shows it as written. Latin is left as it is.
 * Macedonian's own letters, ѓ, ќ and ѕ, which Serbian Latin has no spelling for, take North Macedonia's
 * official Latin, gj, kj and dz (the owner, 2026-10-14), so a Macedonian player's name reads „Gjorgji“.
 */
@Composable
@ReadOnlyComposable
internal fun shown(text: String): String = shownIn(text, LocalLanguage.current)

internal fun shownIn(
    text: String,
    language: Language,
): String = if (language.isCyrillic) text else macedonianToLatin(SerbianScript.toLatin(text))

/** Macedonian's own letters, which [SerbianScript.toLatin] leaves, as North Macedonia's Latin: gj, kj, dz. */
private fun macedonianToLatin(text: String): String {
    if (text.none { it in MACEDONIAN_LATIN }) return text
    val latin = StringBuilder(text.length + 4)
    var start = 0
    while (start < text.length) {
        var end = start
        while (end < text.length && text[end].isLetter()) end++
        if (end == start) {
            latin.append(text[start])
            start++
            continue
        }
        val word = text.substring(start, end)
        val inCapitals = word.length > 1 && word.none(Char::isLowerCase)
        word.forEach { letter ->
            val spelled = MACEDONIAN_LATIN[letter]
            when {
                spelled == null -> latin.append(letter)
                inCapitals -> latin.append(spelled.uppercase())
                else -> latin.append(spelled)
            }
        }
        start = end
    }
    return latin.toString()
}

private val MACEDONIAN_LATIN: Map<Char, String> =
    mapOf('Ѓ' to "Gj", 'ѓ' to "gj", 'Ќ' to "Kj", 'ќ' to "kj", 'Ѕ' to "Dz", 'ѕ' to "dz")

/** A topic's name in [language], as [nameIn] finds it. */
internal fun topicName(
    topic: Topic,
    language: Language,
): String = nameIn(language, topic.nameSr, topic.nameEn, topic.names)

/**
 * A name the server gives in several languages, a topic's or a group's, as [language] reads it: its name in
 * the language's content language, else in the nearest the server has (`ContentLanguages.chain`), [nameSr]
 * being the Serbian, and shown in the language's script. English reads the English name. A server before
 * [names] sends none, so a Croatian player reads the Serbian name, in Latin.
 */
internal fun nameIn(
    language: Language,
    nameSr: String,
    nameEn: String,
    names: Map<String, String>,
): String {
    if (language == Language.ENGLISH) return names[Language.ENGLISH.tag] ?: nameEn
    val found =
        ContentLanguages
            .chain(language.contentTag)
            .firstNotNullOfOrNull { tag -> names[tag] ?: nameSr.takeIf { tag == ContentLanguages.SERBIAN } }
            ?: nameSr
    return shownIn(found, language)
}

/** The name of the topic [id] among [topics], or the id itself for one not read yet. */
internal fun topicNameOf(
    id: String,
    topics: List<Topic>,
    language: Language,
): String = topics.firstOrNull { it.id == id }?.let { topicName(it, language) } ?: id

/** The name of [level], as the settings' chips have it. */
internal fun GameStrings.levelName(level: LobbyDifficulty): String =
    when (level) {
        LobbyDifficulty.VERY_EASY -> veryEasy
        LobbyDifficulty.EASY -> easy
        LobbyDifficulty.MEDIUM -> medium
        LobbyDifficulty.HARD -> hard
    }

internal fun RoomSettingsStrings.levelSaid(level: LobbyDifficulty): String =
    when (level) {
        LobbyDifficulty.VERY_EASY -> veryEasySaid
        LobbyDifficulty.EASY -> easySaid
        LobbyDifficulty.MEDIUM -> mediumSaid
        LobbyDifficulty.HARD -> hardSaid
    }

/**
 * One of a room's settings on its chip: a few words, and an icon before them where one says it; [name] and [said]
 * are what a bubble over the chip, or the setting's tile, tells of it, and [id] which setting it is.
 */
internal data class SettingChip(
    val id: String,
    val text: String,
    val name: String,
    val said: String,
    val icon: ImageVector? = null,
)

/**
 * A room's settings, each in a few words, as its chips show them: its difficulty only when not medium. The
 * lobby shows them [whole]: the difficulty always, and its seats and who can join, which a card in the public
 * list says by its count and by being there.
 */
@Composable
@ReadOnlyComposable
internal fun settingsChips(
    settings: LobbySettings,
    topics: List<Topic> = emptyList(),
    whole: Boolean = false,
): List<SettingChip> {
    val words = LocalStrings.current.game
    val said = LocalStrings.current.roomSettings
    val language = LocalLanguage.current
    val public = settings.visibility == LobbyVisibility.PUBLIC
    val questions = words.questionCount.of(settings.questionCount, language)
    val seconds = words.seconds.fill(settings.secondsPerQuestion)
    val penalty = settings.wrongAnswerPenalty
    return listOfNotNull(
        SettingChip("questions", questions, words.questions, said.questionsSaid.fill(questions)),
        SettingChip("time", seconds, words.time, said.timeSaid.fill(seconds), KvizicIcons.Clock),
        SettingChip(
            "topics",
            topicsSummary(settings.topics, topics, language, words.allTopics),
            words.topics,
            topicsSummary(settings.topics, topics, language, words.allTopics, BUBBLE_TOPICS),
        ),
        settings.difficulty.takeIf { whole || it != LobbyDifficulty.MEDIUM }?.let {
            val level = words.levelName(it)
            SettingChip("difficulty", level, words.difficulty, "$level: ${said.levelSaid(it)}")
        },
        SettingChip(
            "penalty",
            if (penalty) words.penaltyOn else words.penaltyOff,
            words.penaltyOn,
            if (penalty) said.penaltyOnSaid else said.penaltyOffSaid,
        ),
        if (whole) {
            SettingChip(
                "players",
                words.seatCount.of(settings.maxPlayers, language),
                words.players,
                said.playersSaid.fill(settings.maxPlayers),
                KvizicIcons.Person,
            )
        } else {
            null
        },
        if (whole) {
            SettingChip(
                "visibility",
                if (public) words.publicShort else words.privateShort,
                said.entry,
                if (public) said.publicSaid else said.privateSaid,
                if (public) KvizicIcons.Globe else KvizicIcons.Lock,
            )
        } else {
            null
        },
    )
}

private const val BUBBLE_TOPICS = 6
