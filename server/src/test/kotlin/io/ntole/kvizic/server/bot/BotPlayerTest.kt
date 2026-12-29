package io.ntole.kvizic.server.bot

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.lobby.LobbySettingsDto
import io.ntole.kvizic.core.lobby.Visibility
import io.ntole.kvizic.core.protocol.ClientMessage
import io.ntole.kvizic.core.protocol.Reactions
import io.ntole.kvizic.core.protocol.ServerMessage
import io.ntole.kvizic.server.config.BotConfig
import io.ntole.kvizic.server.config.ServerConfig
import io.ntole.kvizic.server.lobby.LobbyCommand
import io.ntole.kvizic.server.lobby.LobbyScenario
import io.ntole.kvizic.server.lobby.ReserveResult
import io.ntole.kvizic.server.player.DisplayNames
import kotlinx.coroutines.test.TestScope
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
            val scenario = hosted(seed = 5)
            scenario.wait(5.minutes)
            val human = scenario.player("human").join()
            assertEquals(
                persona.id,
                human.last<ServerMessage.Snapshot>().lobby.host,
                "a host that waited alone keeps it",
            )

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
            assertEquals(1, record.bots, "but how many computer players there were")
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
    fun `a bot host starts soon after a person comes, sooner when they ring, and changes nothing first`() =
        runTest {
            for ((rings, window) in listOf(false to 3.seconds..8.seconds, true to 2.seconds..4.seconds)) {
                repeat(20) { seed ->
                    val scenario = hosted(seed)
                    val human = scenario.player("human").join()
                    if (rings) human.say(ClientMessage.React(Reactions.NUDGE))
                    val waited = scenario.waitUntil { human.all<ServerMessage.CountdownStarted>().isNotEmpty() }
                    assertTrue(waited in window, "rings $rings, seed $seed: $waited")
                    assertTrue(human.all<ServerMessage.SettingsChanged>().isEmpty())
                    assertTrue(human.all<ServerMessage.HostChanged>().isEmpty())
                }
            }
        }

    @Test
    fun `after a game a bot host leaves people to the results, and starts soon after one is back`() =
        runTest {
            for ((comesBack, window) in listOf(true to 3.seconds..8.seconds, false to 30.seconds..180.seconds)) {
                repeat(10) { seed ->
                    val scenario = hosted(seed)
                    val human = scenario.player("human").join()
                    scenario.waitUntil(5.minutes) { human.all<ServerMessage.GameOver>().isNotEmpty() }
                    human.clear()
                    scenario.wait(60.seconds)
                    assertTrue(human.all<ServerMessage.CountdownStarted>().isEmpty(), "seed $seed: a minute to read")
                    if (comesBack) human.back()
                    val waited =
                        scenario.waitUntil(4.minutes) { human.all<ServerMessage.CountdownStarted>().isNotEmpty() }
                    assertTrue(waited in window, "back $comesBack, seed $seed: $waited")
                }
            }
        }

    @Test
    fun `someone who came during the game does not cut the others' results short, until the last of them goes`() =
        runTest {
            val read = 15.seconds..25.seconds
            for ((does, window) in listOf("reads" to read, "drops" to read, "leaves" to 14.seconds..19.seconds)) {
                repeat(10) { seed ->
                    val scenario = hosted(seed)
                    val human = scenario.player("human").join()
                    scenario.waitUntil { human.all<ServerMessage.AnswersOpened>().isNotEmpty() }
                    val late = scenario.player("late").join()
                    scenario.waitUntil(5.minutes) { late.all<ServerMessage.GameOver>().isNotEmpty() }
                    late.clear()
                    scenario.wait(1.seconds)
                    if (does == "drops") human.drop()
                    scenario.wait(1.seconds)
                    if (does == "drops") human.join()
                    scenario.wait(9.seconds)
                    if (does == "leaves") human.leave()
                    val waited =
                        11.seconds + scenario.waitUntil { late.all<ServerMessage.CountdownStarted>().isNotEmpty() }
                    assertTrue(waited in window, "$does, seed $seed: $waited")
                }
            }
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

    private val persona = BotPersonas.ALL.first()

    private suspend fun TestScope.hosted(seed: Int): LobbyScenario {
        val settings = LobbySettingsDto(questionCount = 3, visibility = Visibility.PUBLIC)
        val scenario = LobbyScenario(this, settings, kind = LobbyKind.PUBLIC)
        val bot =
            BotPlayer(
                persona,
                scenario.lobby,
                backgroundScope,
                scenario.timeSource,
                Random(seed),
                false,
                { false },
                {},
            )
        assertEquals(ReserveResult.Reserved, scenario.lobby.reserve(persona.seat(0)))
        bot.start()
        scenario.lobby.deliver(LobbyCommand.Attach(bot))
        scenario.settle()
        return scenario
    }

    private fun LobbyScenario.waitUntil(
        limit: Duration = 60.seconds,
        done: () -> Boolean,
    ): Duration {
        var waited = Duration.ZERO
        while (!done() && waited < limit) {
            wait(100.milliseconds)
            waited += 100.milliseconds
        }
        assertTrue(done(), "it came to pass")
        return waited
    }
}
