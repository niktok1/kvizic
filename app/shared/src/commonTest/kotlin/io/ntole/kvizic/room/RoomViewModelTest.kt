package io.ntole.kvizic.room

import io.ntole.kvizic.analytics.RecordingAnalytics
import io.ntole.kvizic.core.domain.analytics.AnalyticsEvent
import io.ntole.kvizic.core.domain.analytics.AnalyticsProperty
import io.ntole.kvizic.core.domain.error.GameError
import io.ntole.kvizic.core.domain.error.KvizicException
import io.ntole.kvizic.core.domain.lobby.GamePhase
import io.ntole.kvizic.core.domain.lobby.LobbyCommandKind
import io.ntole.kvizic.core.domain.lobby.LobbyEvent
import io.ntole.kvizic.core.domain.lobby.LobbyExit
import io.ntole.kvizic.core.domain.lobby.LobbyKind
import io.ntole.kvizic.core.domain.lobby.LobbySessionState
import io.ntole.kvizic.core.domain.lobby.LobbySettings
import io.ntole.kvizic.core.domain.lobby.NoticeKind
import io.ntole.kvizic.core.domain.lobby.RefusalReason
import io.ntole.kvizic.core.domain.report.QuestionReportReason
import io.ntole.kvizic.core.domain.report.ReportQuestion
import io.ntole.kvizic.core.domain.report.ReportRepository
import io.ntole.kvizic.core.domain.session.SessionRepository
import io.ntole.kvizic.core.network.InMemoryTokenStorage
import io.ntole.kvizic.core.network.TokenStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** The room over a scripted session: taking a seat, what the room says meanwhile, and what is reported. */
@OptIn(ExperimentalCoroutinesApi::class)
class RoomViewModelTest {
    private val main: TestDispatcher = StandardTestDispatcher()
    private val session = ScriptedLobbySession()
    private val analytics = RecordingAnalytics()
    private val reports = RecordingReports()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(main)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a seat taken is under way until the room lets the player in and reported once in`() =
        runTest(main) {
            val room = room()

            room.quickPlay()
            testScheduler.advanceUntilIdle()
            assertEquals(Entry.Taking(EntryWay.QUICK_PLAY), room.entry.value)

            session.answerSeat(inLobby(GamePhase.Waiting(null)))
            testScheduler.advanceUntilIdle()

            assertEquals(Entry.None, room.entry.value)
            assertTrue(room.state.value is LobbySessionState.InLobby)
            assertEquals(
                listOf(mapOf(AnalyticsProperty.WAY to "quick_play")),
                analytics.named(AnalyticsEvent.ROOM_ENTERED).map { it.properties },
            )
        }

    @Test
    fun `a seat taken stays under way while its room opens and gives its screen back if the room never does`() =
        runTest(main) {
            val room = room()

            room.quickPlay()
            testScheduler.advanceUntilIdle()
            session.answerSeatOpening()
            testScheduler.advanceTimeBy(1.seconds)
            assertEquals(Entry.Taking(EntryWay.QUICK_PLAY), room.entry.value, "the socket still to say what is in it")

            session.state.value = inLobby(GamePhase.Waiting(null))
            testScheduler.advanceUntilIdle()
            assertEquals(Entry.None, room.entry.value)

            room.leave()
            room.solo()
            testScheduler.advanceUntilIdle()
            session.answerSeatOpening()
            testScheduler.advanceTimeBy(9.seconds)
            assertEquals(Entry.Taking(EntryWay.SOLO), room.entry.value)
            testScheduler.advanceTimeBy(2.seconds)
            assertEquals(Entry.None, room.entry.value, "a socket that never came")
        }

    @Test
    fun `a second tap while a seat is being taken takes none more`() =
        runTest(main) {
            val room = room()

            room.join("482915")
            room.join("482915")
            room.quickPlay()
            testScheduler.advanceUntilIdle()

            assertEquals(listOf("join 482915"), session.commands)
        }

    @Test
    fun `a seat refused says why where it was asked until taken down`() =
        runTest(main) {
            val room = room()

            room.join("111111")
            testScheduler.advanceUntilIdle()
            session.refuseSeat(GameError.LOBBY_NOT_FOUND)
            testScheduler.advanceUntilIdle()

            assertEquals(Entry.Failed(EntryWay.JOIN, GameError.LOBBY_NOT_FOUND), room.entry.value)
            assertEquals(
                listOf(mapOf(AnalyticsProperty.CODE to "LOBBY_NOT_FOUND", AnalyticsProperty.ACTION to "join")),
                analytics.named(AnalyticsEvent.ERROR_SHOWN).map { it.properties },
            )
            room.dismissEntryFailure()
            assertEquals(Entry.None, room.entry.value)
        }

    @Test
    fun `a new room is made with the settings picked`() =
        runTest(main) {
            val room = room()

            room.create(LobbySettings(questionCount = 15))
            testScheduler.advanceUntilIdle()

            assertEquals(listOf("create 15"), session.commands)
        }

    @Test
    fun `each member's last reaction bursts the same one again with a new key`() =
        runTest(main) {
            val room = room()
            testScheduler.advanceUntilIdle()

            session.events.emit(LobbyEvent.Reacted("nina", "fire"))
            testScheduler.advanceUntilIdle()
            val first = room.bursts.value.getValue("nina")
            session.events.emit(LobbyEvent.Reacted("nina", "fire"))
            testScheduler.advanceUntilIdle()
            val second = room.bursts.value.getValue("nina")

            assertEquals("fire", second.reaction)
            assertTrue(second.key != first.key)
        }

    @Test
    fun `a notice or a refusal shows a moment and a room's counts are nothing to keep`() =
        runTest(main) {
            val room = room()
            testScheduler.advanceUntilIdle()

            session.events.emit(LobbyEvent.Refused(LobbyCommandKind.START, RefusalReason.NOT_HOST))
            session.events.emit(LobbyEvent.Presence(online = 128, searching = 7))
            testScheduler.runCurrent()
            assertEquals(RoomNote.OnlyHost, room.note.value)

            session.events.emit(LobbyEvent.Notice(NoticeKind.GAME_SHORTENED))
            testScheduler.runCurrent()
            assertEquals(RoomNote.GameShortened, room.note.value)

            advanceTimeBy(5_000)
            assertNull(room.note.value)
        }

    @Test
    fun `a new host and a change of settings are said to the others but the host's own change is not`() =
        runTest(main) {
            val room = room()
            val before = LobbySettings(secondsPerQuestion = 15)
            val after = before.copy(secondsPerQuestion = 20)
            session.state.value = inLobby(GamePhase.Waiting(null), lobby(settings = before))
            testScheduler.advanceUntilIdle()
            assertNull(room.note.value, "coming into the room says nothing")

            session.state.value = inLobby(GamePhase.Waiting(null), lobby(host = "sova", settings = before))
            testScheduler.runCurrent()
            assertEquals(RoomNote.HostChanged("Мудра Сова", you = false), room.note.value)

            session.state.value = inLobby(GamePhase.Waiting(null), lobby(host = YOU, settings = before))
            testScheduler.runCurrent()
            assertEquals(RoomNote.HostChanged("Марко", you = true), room.note.value)

            // The host's own change is on their chips already.
            advanceTimeBy(5_000)
            session.state.value = inLobby(GamePhase.Waiting(null), lobby(host = YOU, settings = after))
            testScheduler.runCurrent()
            assertNull(room.note.value)

            // Another host's is said, as from what and to what.
            session.state.value = inLobby(GamePhase.Waiting(null), lobby(host = "nina", settings = after))
            testScheduler.runCurrent()
            advanceTimeBy(5_000)
            session.state.value = inLobby(GamePhase.Waiting(null), lobby(host = "nina", settings = before))
            testScheduler.runCurrent()
            assertEquals(RoomNote.SettingsChanged(after, before), room.note.value)
        }

    @Test
    fun `a note that asks stays up for its time and answers to staying and a lesser line does not take it down`() =
        runTest(main) {
            val room = room()
            session.state.value = inLobby(GamePhase.Waiting(null), lobby(host = YOU))
            testScheduler.advanceUntilIdle()

            session.events.emit(LobbyEvent.Notice(NoticeKind.ROOM_IDLE, remainingMs = 60_000))
            testScheduler.runCurrent()
            assertEquals(RoomNote.RoomIdle, room.note.value)
            session.events.emit(LobbyEvent.Refused(LobbyCommandKind.START, RefusalReason.NOT_HOST))
            testScheduler.runCurrent()
            assertEquals(RoomNote.RoomIdle, room.note.value, "a refusal does not take it down")
            advanceTimeBy(30_000)
            assertEquals(RoomNote.RoomIdle, room.note.value, "it is up for as long as the server counted")

            room.stay()
            assertNull(room.note.value)
            assertEquals(listOf("stay"), session.commands)

            // An idle host's note goes when hosting does, and a note about a room waiting when a game starts.
            session.events.emit(LobbyEvent.Notice(NoticeKind.HOST_IDLE, remainingMs = 30_000))
            testScheduler.runCurrent()
            assertEquals(RoomNote.HostIdle, room.note.value)
            session.state.value = inLobby(GamePhase.Waiting(null), lobby(host = "nina"))
            testScheduler.runCurrent()
            assertEquals(RoomNote.HostChanged("Нина", you = false), room.note.value)
            advanceTimeBy(5_000)
            session.events.emit(LobbyEvent.Notice(NoticeKind.ROOM_IDLE, remainingMs = 60_000))
            testScheduler.runCurrent()
            session.state.value = inLobby(GamePhase.Countdown(deadline(5.seconds), null))
            testScheduler.runCurrent()
            assertNull(room.note.value)
        }

    @Test
    fun `a game played to its end is reported once by place and size alone`() =
        runTest(main) {
            val room = room()
            testScheduler.advanceUntilIdle()

            session.state.value = inLobby(GamePhase.Waiting(RESULTS))
            testScheduler.advanceUntilIdle()
            session.state.value = inLobby(GamePhase.Countdown(deadline(kotlin.time.Duration.parse("3s")), RESULTS))
            testScheduler.advanceUntilIdle()

            assertEquals(
                listOf(
                    mapOf(
                        AnalyticsProperty.RANK to 2,
                        AnalyticsProperty.PLAYERS to 5,
                        AnalyticsProperty.QUESTIONS to 10,
                        AnalyticsProperty.SOLO to false,
                    ),
                ),
                analytics.named(AnalyticsEvent.GAME_FINISHED).map { it.properties },
            )
        }

    @Test
    fun `each game is reported started once and then finished or left`() =
        runTest(main) {
            val on = inLobby(answering())
            val over = inLobby(GamePhase.Waiting(RESULTS))
            val inNext = inLobby(reading().copy(gameId = "game-2"))
            val nextOver = inLobby(GamePhase.Waiting(RESULTS.copy(gameId = "game-2")))
            val cases =
                listOf(
                    listOf(inLobby(reading()), on, on.copy(reconnecting = true), inLobby(revealing()), over, over) to
                        listOf("started", "finished"),
                    listOf(on, LobbySessionState.Idle) to listOf("started", "left LEFT"),
                    listOf(on, LobbySessionState.Joining(null)) to listOf("started", "left LEFT"),
                    listOf(on, LobbySessionState.Ended(LobbyExit.KICKED, "482915"), LobbySessionState.Idle) to
                        listOf("started", "left KICKED"),
                    listOf(on, inLobby(GamePhase.Waiting(null))) to listOf("started", "left CONNECTION_LOST"),
                    listOf(on, inNext) to listOf("started", "left CONNECTION_LOST", "started"),
                    listOf(on, LobbySessionState.Idle, on, over) to listOf("started", "left LEFT"),
                    listOf(over, LobbySessionState.Idle) to listOf("started", "finished"),
                    listOf(over, LobbySessionState.Idle, nextOver, LobbySessionState.Idle, over) to
                        listOf("started", "finished", "started", "finished"),
                    listOf(inLobby(answering(players = PLAYERS - YOU)), LobbySessionState.Idle) to emptyList(),
                )
            cases.forEach { (states, reported) -> assertEquals(reported, gamesReported(states), "$states") }
        }

    @Test
    fun `a game gone back to after the app was killed is reported started and finished once`() =
        runTest(main) {
            val storage = InMemoryTokenStorage()
            val on = inLobby(answering())
            val over = inLobby(GamePhase.Waiting(RESULTS))
            val otherOver = inLobby(GamePhase.Waiting(RESULTS.copy(gameId = "game-2")))
            assertEquals(listOf("started"), gamesReported(listOf(on), storage))
            assertEquals(listOf("started", "finished"), gamesReported(listOf(otherOver), storage))
            assertEquals(listOf("finished"), gamesReported(listOf(on, over), storage))
            assertEquals(emptyList(), gamesReported(listOf(over), storage))
        }

    @Test
    fun `a game started or left says its size and where it was and nothing of who or what`() =
        runTest(main) {
            room()
            session.state.value = inLobby(answering(), lobby(kind = LobbyKind.SOLO))
            testScheduler.advanceUntilIdle()
            session.state.value = LobbySessionState.Idle
            testScheduler.advanceUntilIdle()

            val size = mapOf(AnalyticsProperty.QUESTIONS to 10, AnalyticsProperty.PLAYERS to 5)
            assertEquals(
                listOf(
                    size + mapOf(AnalyticsProperty.DIFFICULTY to "medium", AnalyticsProperty.SOLO to true),
                    size + mapOf(AnalyticsProperty.QUESTION to 3, AnalyticsProperty.EXIT to "LEFT"),
                ),
                analytics.events.map { it.properties },
            )
        }

    @Test
    fun `a room that lets the player go is reported by why`() =
        runTest(main) {
            val room = room()
            testScheduler.advanceUntilIdle()

            session.state.value = inLobby(GamePhase.Waiting(null))
            testScheduler.advanceUntilIdle()
            session.state.value = LobbySessionState.Ended(LobbyExit.KICKED, "482915")
            testScheduler.advanceUntilIdle()

            assertEquals(
                listOf(mapOf(AnalyticsProperty.EXIT to "KICKED")),
                analytics.named(AnalyticsEvent.ROOM_EXITED).map { it.properties },
            )
            room.leave()
            assertEquals(LobbySessionState.Idle, room.state.value)
        }

    @Test
    fun `commands go to the session as they are`() =
        runTest(main) {
            val room = room()

            room.answer(2)
            room.start()
            room.kick("roda")
            room.transferHost("nina")
            room.backToLobby()
            room.react("bravo")
            room.updateSettings(LobbySettings(questionCount = 5))
            room.wake()

            assertEquals(
                listOf("answer 2", "start", "kick roda", "host nina", "back", "react bravo", "settings 5", "wake"),
                session.commands,
            )
        }

    @Test
    fun `a question reported says so a moment and a report refused says it could not be`() =
        runTest(main) {
            val room = room()

            room.report("q1", QuestionReportReason.WRONG_ANSWER)
            testScheduler.runCurrent()
            assertEquals(listOf("q1" to QuestionReportReason.WRONG_ANSWER), reports.sent)
            assertEquals(RoomNote.Reported, room.note.value)

            reports.refuseWith = KvizicException(GameError.QUESTION_NOT_FOUND)
            room.report("q2", QuestionReportReason.TYPO)
            testScheduler.runCurrent()
            assertEquals(RoomNote.ReportFailed, room.note.value)
        }

    @Test
    fun `a room's link takes a seat in it at once and is reported as the way in`() =
        runTest(main) {
            val room = room()

            assertTrue(room.joinByLink("482915"))
            testScheduler.advanceUntilIdle()
            assertEquals(Entry.Taking(EntryWay.LINK), room.entry.value)
            session.answerSeat(inLobby(GamePhase.Waiting(null)))
            testScheduler.advanceUntilIdle()

            assertEquals(listOf("join 482915"), session.commands)
            assertEquals(
                listOf(mapOf(AnalyticsProperty.WAY to "link")),
                analytics.named(AnalyticsEvent.ROOM_ENTERED).map { it.properties },
            )
        }

    @Test
    fun `a room's link never takes the player out of the room they are in or a seat being taken`() =
        runTest(main) {
            val room = room()
            session.state.value = inLobby(GamePhase.Waiting(null))
            assertFalse(room.joinByLink("111111"))

            session.state.value = LobbySessionState.Idle
            room.quickPlay()
            testScheduler.advanceUntilIdle()
            assertFalse(room.joinByLink("222222"))
            testScheduler.advanceUntilIdle()

            assertEquals(listOf("quick_play"), session.commands)
        }

    @Test
    fun `a room's link that cannot be joined says why`() =
        runTest(main) {
            val room = room()
            room.joinByLink("482915")
            testScheduler.advanceUntilIdle()
            session.refuseSeat(GameError.LOBBY_NOT_FOUND)
            testScheduler.advanceUntilIdle()
            assertEquals(Entry.Failed(EntryWay.LINK, GameError.LOBBY_NOT_FOUND), room.entry.value)
        }

    private fun room() = RoomViewModel(session, ReportQuestion(reports, NoSession), analytics, InMemoryTokenStorage())

    private fun TestScope.gamesReported(
        states: List<LobbySessionState>,
        storage: TokenStorage = InMemoryTokenStorage(),
    ): List<String> {
        val session = ScriptedLobbySession()
        val analytics = RecordingAnalytics()
        RoomViewModel(session, ReportQuestion(reports, NoSession), analytics, storage)
        states.forEach {
            session.state.value = it
            testScheduler.advanceUntilIdle()
        }
        return analytics.events.filter { it.name.startsWith("game_") }.map {
            listOfNotNull(it.name.removePrefix("game_"), it.properties[AnalyticsProperty.EXIT]).joinToString(" ")
        }
    }

    private class RecordingReports : ReportRepository {
        val sent = mutableListOf<Pair<String, QuestionReportReason>>()
        var refuseWith: KvizicException? = null

        override suspend fun report(
            questionId: String,
            reason: QuestionReportReason,
        ) {
            refuseWith?.let { throw it }
            sent += questionId to reason
        }
    }

    /** A session that is always there. */
    private object NoSession : SessionRepository {
        override suspend fun ensure(): String = YOU
    }
}
