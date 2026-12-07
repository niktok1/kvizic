package io.ntole.kvizic.server.bot

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.lobby.LobbySettingsDto
import io.ntole.kvizic.core.lobby.Visibility
import io.ntole.kvizic.core.protocol.ClientMessage
import io.ntole.kvizic.core.region.Country
import io.ntole.kvizic.server.admin.LiveCounts
import io.ntole.kvizic.server.config.BotConfig
import io.ntole.kvizic.server.lobby.GameTimings
import io.ntole.kvizic.server.lobby.LobbyCommand
import io.ntole.kvizic.server.lobby.LobbyLimits
import io.ntole.kvizic.server.lobby.LobbyRegistry
import io.ntole.kvizic.server.lobby.PickResult
import io.ntole.kvizic.server.lobby.Seat
import io.ntole.kvizic.server.lobby.TestConnection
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
            lobby.send(LobbyCommand.FromClient(socket, ClientMessage.Leave, testScheduler.timeSource.markNow(), ZERO))
            advanceTimeBy(30.seconds)
            runCurrent()
            assertTrue(open.publicRooms().isEmpty(), "the computer player left with the person")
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
            questions = { PickResult(emptyList()) },
            results = {},
            topics = ids,
        )
}
