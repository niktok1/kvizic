package io.ntole.kvizic.server.achievement

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.lobby.LobbySettingsDto
import io.ntole.kvizic.core.question.Difficulty
import io.ntole.kvizic.server.achievement.Moments.FAIR_PLAY
import io.ntole.kvizic.server.achievement.Moments.HARD_RIGHTS
import io.ntole.kvizic.server.achievement.Moments.HOSTED
import io.ntole.kvizic.server.achievement.Moments.ONE_MORE
import io.ntole.kvizic.server.achievement.Moments.ONLY_ME
import io.ntole.kvizic.server.achievement.Moments.ON_A_ROLL
import io.ntole.kvizic.server.achievement.Moments.OOPS
import io.ntole.kvizic.server.achievement.Moments.PHOENIX
import io.ntole.kvizic.server.achievement.Moments.SMART_PASS
import io.ntole.kvizic.server.lobby.AnswerRecord
import io.ntole.kvizic.server.lobby.GameRecord
import io.ntole.kvizic.server.lobby.PlayerRecord
import io.ntole.kvizic.server.lobby.QuestionRecord
import kotlin.test.Test
import kotlin.test.assertEquals

class MomentsTest {
    private fun player(
        id: String,
        finished: Boolean = true,
        won: Boolean = false,
        correct: Int = 0,
        bestStreak: Int = 0,
        inARow: Int = 0,
    ) = PlayerRecord(id, 0, correct, correct, 1, finished, won, bestStreak = bestStreak, inARow = inARow)

    private val trio = listOf(player("ana"), player("boris"), player("ceca"))

    private fun asked(
        vararg answers: Pair<String, Int>,
        passed: Set<String> = emptySet(),
    ) = QuestionRecord(
        "q",
        listOf("GEOGRAPHY"),
        answers.associate { (id, points) -> id to AnswerRecord(points > 0, 1_000, points) },
        passed = passed,
    )

    private fun game(
        players: List<PlayerRecord> = trio,
        questions: List<QuestionRecord> = emptyList(),
        kind: LobbyKind = LobbyKind.PRIVATE,
        settings: LobbySettingsDto = LobbySettingsDto(),
        endedEarly: Boolean = false,
        hostId: String? = null,
        laughedOff: Set<String> = emptySet(),
        cheered: Set<String> = emptySet(),
    ) = GameRecord("g", kind, settings, 0, 1, endedEarly, players, questions, emptyList(), hostId, laughedOff, cheered)

    @Test
    fun `a game adds to each player's counts what its record shows`() {
        fun comeback(behind: Int) =
            listOf(asked("ana" to -20, "boris" to behind - 20, "ceca" to 10)) +
                List(3) { asked("ana" to 100, "boris" to -20, "ceca" to 10) }
        val phoenix = listOf(player("ana", won = true), player("boris"), player("ceca"))
        val cases =
            listOf(
                game(hostId = "ana") to mapOf("ana" to mapOf(HOSTED to 1)),
                game(players = listOf(player("ana")), hostId = "ana") to emptyMap(),
                game(players = listOf(player("ana"), player("boris", finished = false)), hostId = "ana") to
                    mapOf("ana" to mapOf(HOSTED to 1)),
                game(players = listOf(player("ana", finished = false), player("boris")), hostId = "ana") to emptyMap(),
                game(players = listOf(player("ana")), kind = LobbyKind.SOLO, hostId = "ana") to emptyMap(),
                game(players = listOf(player("ana", bestStreak = 5), player("boris", bestStreak = 4))) to
                    mapOf("ana" to mapOf(ON_A_ROLL to 1)),
                game(questions = listOf(asked("ana" to 50, "boris" to -20), asked("ana" to 50, "ceca" to 50))) to
                    mapOf("ana" to mapOf(ONLY_ME to 1)),
                game(players = trio.take(2), questions = listOf(asked("ana" to 50, "boris" to -20))) to emptyMap(),
                game(questions = List(2) { asked("boris" to -20, "ceca" to -30, passed = setOf("ana")) }) to
                    mapOf("ana" to mapOf(SMART_PASS to 1)),
                game(
                    questions = listOf(asked("boris" to -20, "ceca" to -30, passed = setOf("ana"))),
                    settings = LobbySettingsDto(wrongAnswerPenalty = false),
                ) to emptyMap(),
                game(questions = listOf(asked("boris" to -20, passed = setOf("ana", "ceca")))) to emptyMap(),
                game(questions = listOf(asked("boris" to -20, "ceca" to 50, passed = setOf("ana")))) to
                    mapOf("ceca" to mapOf(ONLY_ME to 1)),
                game(laughedOff = setOf("boris"), cheered = setOf("ceca")) to
                    mapOf("boris" to mapOf(OOPS to 1), "ceca" to mapOf(FAIR_PLAY to 1)),
                game(players = phoenix, questions = comeback(90)) to mapOf("ana" to mapOf(PHOENIX to 1)),
                game(players = phoenix, questions = comeback(90), endedEarly = true) to emptyMap(),
                game(players = phoenix.take(2) + player("ceca", finished = false), questions = comeback(90)) to
                    emptyMap(),
                game(players = phoenix, questions = comeback(89)) to emptyMap(),
                game(players = listOf(player("ana", inARow = 5), player("boris", inARow = 6))) to
                    mapOf("ana" to mapOf(ONE_MORE to 1)),
                game(
                    players = listOf(player("ana", correct = 3), player("boris")),
                    settings = LobbySettingsDto(difficulty = Difficulty.HARD),
                ) to mapOf("ana" to mapOf(HARD_RIGHTS to 3)),
                game(players = listOf(player("ana", correct = 3))) to emptyMap(),
            )
        cases.forEachIndexed { index, (record, expected) ->
            assertEquals(expected, Moments.of(record), "case $index")
        }
    }
}
