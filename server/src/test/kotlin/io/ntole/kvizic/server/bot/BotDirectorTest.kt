package io.ntole.kvizic.server.bot

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.lobby.LobbySettingsDto
import io.ntole.kvizic.core.lobby.Visibility
import io.ntole.kvizic.core.protocol.ClientMessage
import io.ntole.kvizic.core.protocol.ServerMessage
import io.ntole.kvizic.core.region.Country
import io.ntole.kvizic.server.admin.LiveCounts
import io.ntole.kvizic.server.config.BotConfig
import io.ntole.kvizic.server.lobby.GameTimings
import io.ntole.kvizic.server.lobby.Lobby
import io.ntole.kvizic.server.lobby.LobbyCommand
import io.ntole.kvizic.server.lobby.LobbyLimits
import io.ntole.kvizic.server.lobby.LobbyRegistry
import io.ntole.kvizic.server.lobby.PickResult
import io.ntole.kvizic.server.lobby.Seat
import io.ntole.kvizic.server.lobby.TestConnection
import io.ntole.kvizic.server.lobby.sampleQuestions
import io.ntole.kvizic.server.rules.ScoringRules
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class BotDirectorTest {
    @Test
    fun `a bot room opens by day and counts as nobody for the moderator`() =
        runTest {
            val open = registry()
            director(open).start()
            advanceTimeBy(10.minutes)
            runCurrent()

            val listed = open.publicList().single()
            assertTrue(listed.bots.size in 1..2)
            assertEquals(LiveCounts(), open.live())
            assertEquals(0, open.humansOnline())
            assertEquals(listed.bots.size to listed.bots.size, open.presence())
        }

    @Test
    fun `no bot room opens while the moderator has them off or enough people are online, and one does once on`() =
        runTest {
            val crowded = registry()
            director(crowded).start()
            repeat(60) {
                crowded.lookedOn("one")
                crowded.lookedOn("two")
                advanceTimeBy(10.seconds)
                runCurrent()
            }
            assertTrue(crowded.publicList().isEmpty(), "no bot room with two people online")

            val switched = registry()
            val switch = BotSwitch().also { it.set(false) }
            director(switched, switch).start()
            advanceTimeBy(30.minutes)
            runCurrent()
            assertTrue(switched.publicList().isEmpty(), "no bot room while the switch is off")

            switch.set(true)
            advanceTimeBy(10.minutes)
            runCurrent()
            assertEquals(1, switched.publicList().size)
        }

    @Test
    fun `a person alone in a public room gets a computer player from their country, who leaves with them`() =
        runTest {
            val open = registry()
            val seat = Seat("person", "session-person", "Пера", "fox", country = Country.HR)
            val lobby = open.create(seat, LobbySettingsDto(visibility = Visibility.PUBLIC), LobbyKind.PUBLIC).lobby
            val socket = TestConnection(1, "person", "session-person")
            lobby.deliver(LobbyCommand.Attach(socket))
            director(open).start()
            var waited = ZERO
            while (lobby.summary.value.bots
                    .isEmpty() && waited < 10.minutes
            ) {
                advanceTimeBy(1.seconds)
                runCurrent()
                waited += 1.seconds
            }

            val bot = BotPersonas.ALL.single { it.id in lobby.summary.value.bots }
            assertEquals(Country.HR, bot.country)
            assertTrue(waited in 8.seconds..16.seconds, "within seconds, never the first eight: $waited")
            assertEquals(1, open.publicRooms().size, "and no room of its own opens beside theirs")
            say(lobby, socket, ClientMessage.Leave)
            advanceTimeBy(30.seconds)
            runCurrent()
            assertTrue(open.publicRooms().isEmpty(), "the computer player left with the person")
        }

    @Test
    fun `a person alone who starts gets a computer player in the countdown, in Quick play's room for more than two`() =
        runTest {
            val settings = LobbySettingsDto.QUICK_PLAY
            val cases = listOf(Triple(true, 8, 1), Triple(true, 2, 0), Triple(false, 8, 0))
            for ((quickPlay, seats, bots) in cases) {
                val name = "by Quick play $quickPlay, $seats seats"
                val registry = registry()
                director(registry).start()
                val joined =
                    if (quickPlay) registry.quickPlay(PERSON) else registry.create(PERSON, settings, LobbyKind.PUBLIC)
                val lobby = joined.lobby
                val socket = TestConnection(1, PERSON.playerId, PERSON.sessionId)
                lobby.deliver(LobbyCommand.Attach(socket))
                say(lobby, socket, ClientMessage.UpdateSettings(1, settings.copy(maxPlayers = seats)))
                advanceTimeBy(3.seconds)
                say(lobby, socket, ClientMessage.Start(2))
                advanceTimeBy(1.seconds)
                assertEquals(0, lobby.summary.value.bots.size, "$name: not at once")
                advanceTimeBy(2.seconds)
                runCurrent()
                assertEquals(bots, lobby.summary.value.bots.size, name)
                advanceTimeBy(2.seconds)
                runCurrent()
                val started = socket.messages.filterIsInstance<ServerMessage.GameStarted>().single()
                assertEquals(1 + bots, started.players.size, "$name: who plays")
            }
        }

    @Test
    fun `a person who starts alone again and again never gets the same computer player twice in 20 minutes`() =
        runTest {
            val open = registry()
            director(open).start()
            val pool = BotPersonas.ALL.count { it.country == PERSON.country }
            val company =
                List(pool + 1) { round ->
                    val lobby = open.quickPlay(PERSON).lobby
                    val socket = TestConnection(round.toLong(), PERSON.playerId, PERSON.sessionId)
                    lobby.deliver(LobbyCommand.Attach(socket))
                    say(lobby, socket, ClientMessage.Start(1))
                    advanceTimeBy(4.seconds)
                    runCurrent()
                    lobby.summary.value.bots.also {
                        say(lobby, socket, ClientMessage.Leave)
                        advanceTimeBy(15.seconds)
                    }
                }
            assertEquals(pool, company.flatten().toSet().size, "each of them once")
            assertTrue(company.last().isEmpty(), "and then nobody")
        }

    private fun TestScope.say(
        lobby: Lobby,
        socket: TestConnection,
        message: ClientMessage,
    ) {
        lobby.send(LobbyCommand.FromClient(socket, message, testScheduler.timeSource.markNow(), ZERO))
        runCurrent()
    }

    private fun TestScope.director(
        registry: LobbyRegistry,
        switch: BotSwitch = BotSwitch(),
    ) = BotDirector(
        BotConfig(rooms = 1, offAtOnline = 2),
        switch,
        registry,
        backgroundScope,
        testScheduler.timeSource,
        ids,
        Random(1),
        hour = { 18 },
    )

    private val ids = { setOf("GEOGRAPHY", "HISTORY") }

    private fun TestScope.registry() =
        LobbyRegistry(
            scope = backgroundScope,
            timeSource = testScheduler.timeSource,
            timings = GameTimings.DEFAULT,
            limits = LobbyLimits.DEFAULT,
            scoring = ScoringRules.DEFAULT,
            questions = { PickResult(sampleQuestions(it.count)) },
            results = {},
            topics = ids,
        )

    private companion object {
        val PERSON = Seat("person", "session-person", "Пера", "fox")
    }
}
