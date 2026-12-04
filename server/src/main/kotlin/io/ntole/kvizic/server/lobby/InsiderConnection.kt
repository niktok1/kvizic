package io.ntole.kvizic.server.lobby

import io.ntole.kvizic.core.question.Difficulty

/**
 * What a computer player is told just before a question's answers open, which no socket's client ever is: where
 * the right answer stands among the [options] as shown, and how the question plays and what it is filed under.
 */
data class QuestionInsight(
    val index: Int,
    val correct: Int,
    val options: Int,
    val difficulty: Difficulty,
    val topic: String,
)

/** A connection inside the server, a computer player's, which is given each question's [QuestionInsight]. */
interface InsiderConnection : LobbyConnection {
    fun insight(insight: QuestionInsight)
}
