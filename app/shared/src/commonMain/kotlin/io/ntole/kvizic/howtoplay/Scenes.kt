package io.ntole.kvizic.howtoplay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.ntole.kvizic.analytics.LocalAnalytics
import io.ntole.kvizic.core.domain.analytics.Analytics
import io.ntole.kvizic.core.domain.lobby.AnswerResult
import io.ntole.kvizic.core.domain.lobby.AskedQuestion
import io.ntole.kvizic.core.domain.lobby.Deadline
import io.ntole.kvizic.core.domain.lobby.GamePhase
import io.ntole.kvizic.core.domain.lobby.Lobby
import io.ntole.kvizic.core.domain.lobby.LobbyKind
import io.ntole.kvizic.core.domain.lobby.LobbyMember
import io.ntole.kvizic.core.domain.lobby.LobbySessionState
import io.ntole.kvizic.core.domain.lobby.LobbySettings
import io.ntole.kvizic.core.domain.lobby.QuestionKind
import io.ntole.kvizic.core.domain.lobby.Reveal
import io.ntole.kvizic.core.domain.lobby.Standing
import io.ntole.kvizic.core.domain.player.NameSource
import io.ntole.kvizic.core.domain.player.PlayerLevel
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.design.sound.Cues
import io.ntole.kvizic.design.sound.LocalCues
import io.ntole.kvizic.home.HomeActions
import io.ntole.kvizic.home.HomeCounts
import io.ntole.kvizic.home.HomeScreen
import io.ntole.kvizic.home.HomeState
import io.ntole.kvizic.language.HowToPlayStrings
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.room.QuestionScreen
import io.ntole.kvizic.room.RevealScreen
import io.ntole.kvizic.room.RoomActions
import io.ntole.kvizic.room.Waiting
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** A real screen of the game a How to play card draws, from sample data. */
internal enum class Scene { HOME, LOBBY, QUESTION, PICKS, REVEAL }

/**
 * [scene] as the game draws it, from a sample room and player in the player's language, silent: no sound, no buzz
 * of the phone and no tap counted, and nothing asked of the server. A question's clock, and the reveal's, start
 * over each time they run out, so the screen never stands still at none left.
 */
@Composable
internal fun SceneScreen(scene: Scene) {
    val words = LocalStrings.current.howToPlay
    CompositionLocalProvider(
        LocalCues provides Cues.None,
        LocalHapticFeedback provides NoHaptics,
        LocalAnalytics provides Analytics.None,
    ) {
        when (scene) {
            Scene.HOME -> {
                HomeScreen(HomeState(profile = profile(words)), HomeActions(), counts = HomeCounts(128, 9, 14))
            }

            Scene.LOBBY -> {
                Waiting(inLobby(words, GamePhase.Waiting(null)), null, emptyMap(), RoomActions(), onLeave = {})
            }

            Scene.QUESTION -> {
                val phase = looping(QUESTION_TIME, words) { answering(it) }
                QuestionScreen(inLobby(words, phase), phase, topics(words), RoomActions())
            }

            Scene.PICKS -> {
                val phase = looping(QUESTION_TIME, words) { answering(it, mapOf("ana" to 0, "luka" to 2, "mila" to 0)) }
                QuestionScreen(inLobby(words, phase), phase, topics(words), RoomActions())
            }

            Scene.REVEAL -> {
                val phase = looping(REVEAL_TIME, words) { revealing(it) }
                RevealScreen(inLobby(words, phase), phase, topics(words))
            }
        }
    }
}

/** What [make] makes from [words], made again each [every]. */
@Composable
private fun <T> looping(
    every: Duration,
    words: HowToPlayStrings,
    make: (HowToPlayStrings) -> T,
): T {
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) {
        delay(every)
        round++
    }
    return remember(round, words) { make(words) }
}

private object NoHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

private const val YOU = "you"

private const val TOPIC = "how_to_play"

private val QUESTION_TIME = 15.seconds

private val REVEAL_TIME = 5.seconds

private fun profile(words: HowToPlayStrings) =
    Profile(
        playerId = YOU,
        displayName = words.sampleName,
        nameSource = NameSource.GENERATED,
        avatarId = "fox",
        playGamesLinked = true,
        stats = PlayerStats(),
        level = PlayerLevel(number = 3, xpIntoLevel = 40, xpForLevel = 90),
        coins = 120,
    )

private fun member(
    id: String,
    name: String,
    avatar: String,
    seat: Int,
    level: Int,
) = LobbyMember(id, name, avatar, seat, connected = true, onResults = false, playing = false, level = level)

private fun inLobby(
    words: HowToPlayStrings,
    phase: GamePhase,
): LobbySessionState.InLobby {
    val members =
        listOf(
            member(YOU, words.sampleName, "fox", 0, 3),
            member("ana", "Ана", "owl", 1, 8),
            member("luka", "Лука", "bear", 2, 5),
            member("mila", "Мила", "hedgehog", 3, 2),
        )
    val lobby = Lobby("how-to-play", "482915", LobbyKind.PRIVATE, LobbySettings(), YOU, members)
    return LobbySessionState.InLobby(YOU, lobby, phase, reconnecting = false)
}

private val PLAYERS = listOf(YOU, "ana", "luka", "mila")

private val STANDINGS =
    listOf(
        Standing("ana", 1180, 1, 3),
        Standing(YOU, 1045, 2, 3),
        Standing("luka", 870, 3, 2),
        Standing("mila", 655, 4, 1),
    )

private fun topics(words: HowToPlayStrings) = listOf(Topic(TOPIC, words.sampleTopic, words.sampleTopic, 0))

private fun question(words: HowToPlayStrings) =
    AskedQuestion(2, 10, words.sampleQuestion, TOPIC, words.sampleAnswers.size, QuestionKind.CHOICE)

private fun deadline(time: Duration) = Deadline(TimeSource.Monotonic.markNow() + time, time)

/** The question answered by Ана alone, or, with [picks], by all, the player's own pick the right answer. */
private fun answering(
    words: HowToPlayStrings,
    picks: Map<String, Int>? = null,
) = GamePhase.Answering(
    "how-to-play",
    PLAYERS,
    question(words),
    words.sampleAnswers,
    deadline(QUESTION_TIME),
    if (picks == null) setOf("ana") else PLAYERS.toSet(),
    if (picks == null) null else 0,
    picks.orEmpty(),
    STANDINGS,
)

private fun revealing(words: HowToPlayStrings) =
    GamePhase.Revealing(
        "how-to-play",
        PLAYERS,
        Reveal(
            index = 2,
            count = 10,
            questionId = "how-to-play",
            text = words.sampleQuestion,
            options = words.sampleAnswers,
            correct = 0,
            results =
                listOf(
                    AnswerResult("ana", 0, 92, 1_900L, 1),
                    AnswerResult(YOU, 0, 81, 2_600L, 2),
                    AnswerResult("luka", 2, -25, 3_400L, null),
                    AnswerResult("mila", 0, 64, 5_100L, 3),
                ),
            standings = STANDINGS,
            explanation = null,
            last = false,
        ),
        deadline(REVEAL_TIME),
    )
