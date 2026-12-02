package io.ntole.kvizic.server.achievement

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.question.Difficulty
import io.ntole.kvizic.server.lobby.GameRecord
import io.ntole.kvizic.server.lobby.PlayerRecord

/**
 * What one finished game adds to each player's counts that no column keeps (`PlayerCounts`), by count id, worked
 * out from the [GameRecord] alone: the moments [Achievements] count with [Count.Times].
 */
object Moments {
    /** Hosted a room's game that two or more started, and finished it. */
    const val HOSTED = "hosted"

    /** Gave [ROLL] or more right answers in a row. */
    const val ON_A_ROLL = "on_a_roll"

    /** Was the only right answer to a question, in a game [CROWD] or more started: one for each such question. */
    const val ONLY_ME = "only_me"

    /** Passed, with the minus on, a question two or more others answered and all got wrong. */
    const val SMART_PASS = "smart_pass"

    /** Laughed off a wrong answer of theirs with [LAUGH_OFF] on its reveal. */
    const val OOPS = "oops"

    /** Cheered with one of [CHEERS] on the reveal of a question another got right and they did not. */
    const val FAIR_PLAY = "fair_play"

    /** Won a game [CROWD] or more finished after trailing the leader by [comebackLeast] at a reveal. */
    const val PHOENIX = "phoenix"

    /** Finished a room's [IN_A_ROW]th game in a row without leaving it. */
    const val ONE_MORE = "one_more"

    /** Right answers in games set to [Difficulty.HARD]. */
    const val HARD_RIGHTS = "hard_rights"

    /** The reaction that laughs off a wrong answer, and those that cheer another's right one. */
    const val LAUGH_OFF = "oops"
    val CHEERS = setOf("bravo", "clap")

    const val ROLL = 5
    const val CROWD = 3
    const val IN_A_ROW = 5
    private const val SMART_PASS_OTHERS = 2

    /**
     * How far behind the leader a win in a game of [questions] must come from to count as [PHOENIX]. The one place
     * to tune it: the achievement's words quote it for games of 5 and 20.
     */
    fun comebackLeast(questions: Int): Int = 10 * questions + 50

    /** What [record] adds to each of its players' counts, by player id: none for a player it adds nothing to. */
    fun of(record: GameRecord): Map<String, Map<String, Int>> =
        record.players
            .associate { player -> player.playerId to of(record, player).filterValues { it > 0 } }
            .filterValues { it.isNotEmpty() }

    private fun of(
        record: GameRecord,
        player: PlayerRecord,
    ): Map<String, Int> {
        val id = player.playerId
        val room = record.kind != LobbyKind.SOLO
        val onlyRight = record.questions.count { q -> q.answers.filterValues { it.correct }.keys == setOf(id) }
        val smartPass =
            record.questions.any { q ->
                id in q.passed && q.answers.size >= SMART_PASS_OTHERS && q.answers.values.none { it.correct }
            }
        val finishers = record.players.count { it.finished }
        val least = comebackLeast(record.questions.size)
        return mapOf(
            HOSTED to once(room && id == record.hostId && player.finished && record.players.size >= 2),
            ON_A_ROLL to once(player.bestStreak >= ROLL),
            ONLY_ME to if (record.players.size >= CROWD) onlyRight else 0,
            SMART_PASS to once(record.settings.wrongAnswerPenalty && smartPass),
            OOPS to once(id in record.laughedOff),
            FAIR_PLAY to once(id in record.cheered),
            PHOENIX to once(player.won && !record.endedEarly && finishers >= CROWD && mostBehind(record, id) >= least),
            ONE_MORE to once(room && player.inARow == IN_A_ROW),
            HARD_RIGHTS to if (record.settings.difficulty == Difficulty.HARD) player.correct else 0,
        )
    }

    private fun once(happened: Boolean) = if (happened) 1 else 0

    /** The most [playerId] trailed the leader by, at any reveal of [record]. */
    private fun mostBehind(
        record: GameRecord,
        playerId: String,
    ): Int =
        record.questions
            .runningFold(record.players.associate { it.playerId to 0 }) { totals, question ->
                totals + question.answers.mapValues { (id, answer) -> totals.getOrDefault(id, 0) + answer.points }
            }.maxOf { totals -> totals.values.max() - totals.getValue(playerId) }
}
