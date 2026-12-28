package io.ntole.kvizic.server.lobby

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.lobby.LobbySettingsDto

/**
 * A finished game, as the database keeps it: who played, how each did, what each question was and who
 * got it right. Written once, after the players have seen their results (`ResultWriter`).
 */
data class GameRecord(
    val gameId: String,
    val kind: LobbyKind,
    val settings: LobbySettingsDto,
    val startedAt: Long,
    val endedAt: Long,
    val endedEarly: Boolean,
    val players: List<PlayerRecord>,
    val questions: List<QuestionRecord>,
    /** Members who watched without playing: they saw every question too. */
    val spectators: List<String>,
    /** Who hosted the room as the game began. */
    val hostId: String? = null,
    /** The players who sent „Упс“ on the reveal of a question they had answered wrong (`Moments`). */
    val laughedOff: Set<String> = emptySet(),
    /** The players who cheered on the reveal of a question another got right and they did not (`Moments`). */
    val cheered: Set<String> = emptySet(),
    /** How many computer players played: they are in nothing else here. */
    val bots: Int = 0,
)

data class PlayerRecord(
    val playerId: String,
    val score: Int,
    val correct: Int,
    val answered: Int,
    val rank: Int,
    val finished: Boolean,
    val won: Boolean,
    /** What the game paid them in coins. */
    val coins: Int = 0,
    /** The most right answers they gave in a row. */
    val bestStreak: Int = 0,
    /** The games they have finished in this room in a row, this one among them, since they took their seat. */
    val inARow: Int = 0,
)

/**
 * One asked question, every topic it is filed under, and each player's answer to it, by player id: none for a
 * player who gave none. [silent] is how many players the question waited for gave none: there and not knowing,
 * not away.
 */
data class QuestionRecord(
    val questionId: String,
    val topicIds: List<String>,
    val answers: Map<String, AnswerRecord>,
    val silent: Int = 0,
    /** The players who passed it. */
    val passed: Set<String> = emptySet(),
)

data class AnswerRecord(
    val correct: Boolean,
    val timeMs: Long,
    /** The points it took, a loss below 0. */
    val points: Int = 0,
)

/** Where finished games go: never waited for by a lobby, whose players have their results already. */
fun interface ResultSink {
    fun submit(record: GameRecord)
}
