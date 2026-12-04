package io.ntole.kvizic.server.bot

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.lobby.LobbySettingsDto
import io.ntole.kvizic.core.lobby.Visibility
import io.ntole.kvizic.core.protocol.ServerMessage
import io.ntole.kvizic.server.config.BotConfig
import io.ntole.kvizic.server.config.ServerConfig
import io.ntole.kvizic.server.lobby.LobbyCommand
import io.ntole.kvizic.server.lobby.LobbyScenario
import io.ntole.kvizic.server.lobby.ReserveResult
import io.ntole.kvizic.server.player.DisplayNames
import kotlinx.coroutines.test.runTest
import java.util.UUID
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class BotPlayerTest {
    @Test
    fun `a bot hosts, keeps the room for a person who comes late, plays a game with them, and is in no record`() =
        runTest {
            val scenario =
                LobbyScenario(
                    this,
                    LobbySettingsDto(questionCount = 3, visibility = Visibility.PUBLIC),
                    kind = LobbyKind.PUBLIC,
                )
            val persona = BotPersonas.ALL.first()
            val bot =
                BotPlayer(
                    persona,
                    scenario.lobby,
                    backgroundScope,
                    scenario.timeSource,
                    Random(5),
                    false,
                    { false },
                    {},
                )
            assertEquals(ReserveResult.Reserved, scenario.lobby.reserve(persona.seat(0)))
            bot.start()
            scenario.lobby.deliver(LobbyCommand.Attach(bot))
            scenario.settle()
            scenario.wait(5.minutes)
            val human = scenario.player("human").join()
            assertEquals(
                persona.id,
                human.last<ServerMessage.Snapshot>().lobby.host,
                "a host that waited alone keeps it",
            )

            scenario.wait(100.seconds)
            if (!scenario.summary().inGame) human.start()
            var answered = 0
            scenario.waitUntil(20.minutes) {
                val opened = human.all<ServerMessage.AnswersOpened>().size
                if (opened > answered) {
                    answered = opened
                    human.answerRight()
                }
                human.all<ServerMessage.GameOver>().isNotEmpty()
            }

            val record = scenario.records.single()
            assertEquals(listOf("human"), record.players.map { it.playerId })
            assertTrue(record.questions.all { persona.id !in it.answers.keys })
            assertTrue(record.questions.any { it.answers.keys == setOf("human") }, "the person's answers are kept")
            assertEquals(setOf(persona.id), scenario.summary().bots)
            val shown = human.all<ServerMessage.Revealed>().flatMap { it.reveal.results }
            assertTrue(shown.any { it.player == persona.id && it.option != null }, "the bot answered a question")
            assertTrue(
                persona.id in
                    human
                        .last<ServerMessage.GameOver>()
                        .results.standings
                        .map { it.player },
            )
        }

    @Test
    fun `every persona is a name a person could have, an id like any player's, and a look the shop sells`() {
        val all = BotPersonas.ALL
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(all.size, all.map { it.name }.toSet().size)
        all.forEach { persona ->
            assertEquals(persona.name, DisplayNames.clean(persona.name), persona.name)
            assertEquals(4, persona.id[14].digitToInt(), "a version 4 id, as a guest's is")
            assertEquals(persona.id, UUID.fromString(persona.id).toString())
        }
        val soon = all.first().seat(0).xp
        assertTrue(all.first().seat(31 * 86_400_000L + 1_796_342_400_000L).xp > soon, "levels climb with the days")
    }

    @Test
    fun `BOTS and BOTS_OFF_AT are whole numbers, unset for none`() {
        assertEquals(BotConfig(), ServerConfig.parseBots(null, " "))
        assertEquals(BotConfig(2, 30), ServerConfig.parseBots("2", "30"))
        listOf("5", "-1", "two").forEach { raw ->
            assertFailsWith<IllegalArgumentException>(raw) { ServerConfig.parseBots(raw, null) }
        }
        assertFailsWith<IllegalArgumentException> { ServerConfig.parseBots("1", "many") }
    }

    private fun LobbyScenario.waitUntil(
        limit: Duration = 60.seconds,
        done: () -> Boolean,
    ) {
        var left = limit
        while (!done() && left.isPositive()) {
            wait(500.milliseconds)
            left -= 500.milliseconds
        }
        assertTrue(done(), "it came to pass")
    }
}
