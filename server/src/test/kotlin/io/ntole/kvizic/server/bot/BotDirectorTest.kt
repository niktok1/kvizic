package io.ntole.kvizic.server.bot

import io.ntole.kvizic.server.admin.LiveCounts
import io.ntole.kvizic.server.config.BotConfig
import io.ntole.kvizic.server.lobby.GameTimings
import io.ntole.kvizic.server.lobby.LobbyLimits
import io.ntole.kvizic.server.lobby.LobbyRegistry
import io.ntole.kvizic.server.lobby.PickResult
import io.ntole.kvizic.server.rules.ScoringRules
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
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
