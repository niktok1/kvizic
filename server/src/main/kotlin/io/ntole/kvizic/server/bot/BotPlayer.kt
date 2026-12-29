package io.ntole.kvizic.server.bot

import io.ntole.kvizic.core.api.KvizicApi
import io.ntole.kvizic.core.lobby.LobbySettingsDto
import io.ntole.kvizic.core.protocol.ClientMessage
import io.ntole.kvizic.core.protocol.MemberView
import io.ntole.kvizic.core.protocol.NoticeKind
import io.ntole.kvizic.core.protocol.PhaseView
import io.ntole.kvizic.core.protocol.Reactions
import io.ntole.kvizic.core.protocol.RevealView
import io.ntole.kvizic.core.protocol.ServerMessage
import io.ntole.kvizic.core.question.Difficulty
import io.ntole.kvizic.server.lobby.InsiderConnection
import io.ntole.kvizic.server.lobby.Lobby
import io.ntole.kvizic.server.lobby.LobbyCommand
import io.ntole.kvizic.server.lobby.QuestionInsight
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

/**
 * A computer player in one room, as a person would be: it hears what a socket would, decides after the pauses
 * a person takes, and acts through the commands a client sends, so the lobby treats it as any member. It hosts
 * and waits for company, starts the game seconds after someone comes or rings for it, plays a little under an
 * average player, now and then reacts, goes back to the room after a game, lets people read its results before
 * it starts the next, and leaves after a few games or once the room has people enough. As a [guest] it sits down
 * beside a person who waits alone in a public room instead: it leaves the hosting to them, plays fewer games and
 * goes as soon as no person is left. Everything it learns it learns as a client does, but the right answer of a
 * question, which the lobby tells it ([InsiderConnection]) and it gets wrong as often as a person would.
 */
class BotPlayer(
    private val persona: BotPersona,
    private val lobby: Lobby,
    private val scope: CoroutineScope,
    private val timeSource: TimeSource.WithComparableMarks,
    private val random: Random,
    private val guest: Boolean,
    private val retired: () -> Boolean,
    private val onDone: () -> Unit,
) : InsiderConnection {
    override val id: Long = connections.decrementAndGet()
    override val playerId: String = persona.id
    override val sessionId: String = "session-${persona.id}"
    override val language: String = persona.language

    private sealed interface Event {
        class Heard(
            val message: ServerMessage,
        ) : Event

        class Insighted(
            val insight: QuestionInsight,
        ) : Event

        class Due(
            val action: () -> Unit,
        ) : Event

        data object Closed : Event
    }

    private enum class Phase { WAITING, COUNTDOWN, PLAYING }

    private val events = Channel<Event>(Channel.UNLIMITED)
    private val members = LinkedHashMap<String, MemberView>()
    private var settings = LobbySettingsDto()
    private var host = ""
    private var phase = Phase.WAITING
    private var inGame = false
    private var answering: Int? = null
    private var insight: QuestionInsight? = null
    private var commands = 0
    private var games = 0
    private var nudges = 0
    private var sinceReaction = 0
    private var nudgePlanned = false
    private var going = false
    private var leaving = false
    private var done = false
    private val joinedAt = timeSource.markNow()
    private var startAt: ComparableTimeMark? = null
    private var resultsUntil = joinedAt + pause(90, 240)
    private var readUntil = joinedAt
    private val stays = random.nextInt(MIN_STAY_MINUTES, MAX_STAY_MINUTES).minutes
    private val maxGames = if (guest) random.nextInt(1, GUEST_GAMES + 1) else random.nextInt(MIN_GAMES, MAX_GAMES + 1)

    /** Begins listening: call before the lobby is told of the connection. */
    fun start() {
        scope.launch {
            for (event in events) {
                try {
                    when (event) {
                        is Event.Heard -> hear(event.message)
                        is Event.Insighted -> insight = event.insight
                        is Event.Due -> event.action()
                        Event.Closed -> finish()
                    }
                } catch (failed: Exception) {
                    log.warn("bot ${persona.name} failed on ${event::class.simpleName}", failed)
                }
                if (done) break
            }
        }
    }

    override fun send(message: ServerMessage): Boolean {
        events.trySend(Event.Heard(message))
        return true
    }

    override fun insight(insight: QuestionInsight) {
        events.trySend(Event.Insighted(insight))
    }

    override fun close(code: Short) {
        events.trySend(Event.Closed)
    }

    private fun hear(message: ServerMessage) {
        when (message) {
            is ServerMessage.Snapshot -> {
                arrive(message)
            }

            is ServerMessage.MemberJoined -> {
                members[message.member.player] = message.member
                reconsider()
            }

            is ServerMessage.MemberUpdated -> {
                members[message.member.player] = message.member
                if (host == persona.id) reconsider()
            }

            is ServerMessage.MemberLeft -> {
                members.remove(message.player)
                if (humans().isEmpty()) startAt = null
                if (host == persona.id) reconsider()
                if (humans().isEmpty() && (guest || phase != Phase.WAITING)) {
                    later(pause(2, 8)) { if (humans().isEmpty()) leave() }
                }
            }

            is ServerMessage.HostChanged -> {
                host = message.host
                reconsider()
            }

            is ServerMessage.SettingsChanged -> {
                settings = message.settings
            }

            is ServerMessage.CountdownStarted -> {
                phase = Phase.COUNTDOWN
                startAt = null
            }

            is ServerMessage.GameStarted -> {
                phase = Phase.PLAYING
                inGame = persona.id in message.players
            }

            is ServerMessage.AnswersOpened -> {
                answer(message)
            }

            is ServerMessage.Revealed -> {
                reactTo(message.reveal)
            }

            is ServerMessage.GameOver -> {
                afterGame(message)
            }

            is ServerMessage.GameAborted -> {
                phase = Phase.WAITING
                reconsider()
            }

            is ServerMessage.Reacted -> {
                if (message.reaction == Reactions.NUDGE && message.player !in BotPersonas.IDS) rung()
            }

            is ServerMessage.Notice -> {
                notice(message.kind)
            }

            is ServerMessage.Closing -> {
                finish()
            }

            else -> {
                Unit
            }
        }
    }

    private fun arrive(snapshot: ServerMessage.Snapshot) {
        settings = snapshot.lobby.settings
        host = snapshot.lobby.host
        members.clear()
        snapshot.lobby.members.forEach { members[it.player] = it }
        phase = if (snapshot.phase is PhaseView.Waiting) Phase.WAITING else Phase.PLAYING
        checkIdle()
        if (random.nextInt(100) < TWEAK_WHILE_ALONE) later(pause(90, 420)) { if (humans().isEmpty()) tweak() }
        reconsider()
    }

    private fun humans(): List<MemberView> = members.values.filter { it.player !in BotPersonas.IDS }

    private fun reconsider() {
        val here = humans().filter { it.connected }
        if (phase != Phase.WAITING || going || here.isEmpty()) return
        if (host == persona.id) {
            startIn(maxOf(pause(3, 8), -earliest(here).elapsedNow()))
        } else if (host in members && host !in BotPersonas.IDS && nudges < MAX_NUDGES && !nudgePlanned) {
            nudgePlanned = true
            later(pause(35, 70)) {
                nudgePlanned = false
                if (phase == Phase.WAITING && host !in BotPersonas.IDS) {
                    nudges++
                    say(ClientMessage.React(Reactions.NUDGE))
                    reconsider()
                }
            }
        }
    }

    private fun earliest(here: List<MemberView>): ComparableTimeMark =
        when {
            here.all { it.onResults } -> resultsUntil
            here.any { it.onResults } -> readUntil
            else -> joinedAt
        }

    private fun rung() {
        if (phase != Phase.WAITING || host != persona.id) return
        going = false
        val wait = pause(2, 4)
        resultsUntil = timeSource.markNow() + wait
        readUntil = resultsUntil
        startIn(wait)
    }

    private fun startIn(wait: Duration) {
        val due = timeSource.markNow() + wait
        if (startAt?.let { it <= due } == true) return
        startAt = due
        later(wait) {
            if (startAt == due) {
                startAt = null
                startGame()
            }
        }
    }

    private fun startGame() {
        val here = humans().filter { it.connected }
        if (phase != Phase.WAITING || host != persona.id || here.isEmpty()) return
        if (earliest(here).hasNotPassedNow()) return reconsider()
        if (members[persona.id]?.onResults == true) say(ClientMessage.BackToLobby(next()))
        say(ClientMessage.Start(next()))
    }

    private fun tweak() {
        if (host != persona.id || phase != Phase.WAITING) return
        val counts = KvizicApi.Limits.QUESTION_COUNTS - settings.questionCount
        val seconds = KvizicApi.Limits.ANSWER_SECONDS - settings.secondsPerQuestion
        val changed =
            when (random.nextInt(3)) {
                0 -> settings.copy(questionCount = counts.random(random))
                1 -> settings.copy(secondsPerQuestion = seconds.random(random))
                else -> settings.copy(wrongAnswerPenalty = !settings.wrongAnswerPenalty)
            }
        say(ClientMessage.UpdateSettings(next(), changed))
    }

    private fun answer(opened: ServerMessage.AnswersOpened) {
        val known = insight?.takeIf { it.index == opened.index } ?: return
        if (!inGame || random.nextDouble() < persona.careless) return
        val sure = typical(known.difficulty) * persona.skill * bias(known.topic)
        val knows = random.nextDouble() < sure.coerceAtMost(MOST_SURE)
        val option =
            when {
                knows -> known.correct
                settings.wrongAnswerPenalty && random.nextDouble() < PASS_CHANCE -> ClientMessage.Answer.PASS
                else -> random.nextInt(known.options)
            }
        answering = opened.index
        later(thinkTime(opened.durationMs, knows)) {
            if (answering == opened.index) {
                answering = null
                say(ClientMessage.Answer(next(), opened.index, option))
            }
        }
    }

    private fun thinkTime(
        durationMs: Long,
        knows: Boolean,
    ): Duration {
        val median = durationMs * (if (knows) KNOWN_SHARE else GUESS_SHARE) * persona.pace
        val taken = (median * exp(SPREAD * gaussian())).toLong()
        return taken.coerceIn(LEAST_MS, maxOf(LEAST_MS, durationMs - LATEST_LEFT_MS)).milliseconds
    }

    private fun typical(difficulty: Difficulty): Double =
        when (difficulty) {
            Difficulty.VERY_EASY -> 0.9
            Difficulty.EASY -> 0.75
            Difficulty.HARD -> 0.15
            else -> 0.45
        }

    private fun bias(topic: String): Double =
        when (Math.floorMod(persona.id.hashCode() + topic.hashCode(), 5)) {
            0 -> 1.15
            1 -> 0.8
            else -> 1.0
        }

    private fun gaussian(): Double = sqrt(-2 * ln(1 - random.nextDouble())) * cos(2 * PI * random.nextDouble())

    private fun reactTo(reveal: RevealView) {
        sinceReaction++
        if (!inGame || sinceReaction < REACTION_GAP) return
        val mine = reveal.results.firstOrNull { it.player == persona.id }?.option
        val humanRight = reveal.results.any { it.player !in BotPersonas.IDS && it.option == reveal.correct }
        val reaction =
            when {
                mine != null && mine != reveal.correct && chance(0.2) -> "oops"
                humanRight && mine != reveal.correct && chance(0.18) -> listOf("bravo", "clap").random(random)
                chance(0.04) -> listOf("wow", "fire", "laugh").random(random)
                else -> return
            }
        sinceReaction = 0
        later(pause(1, 3)) { say(ClientMessage.React(reaction)) }
    }

    private fun afterGame(over: ServerMessage.GameOver) {
        games++
        phase = Phase.WAITING
        inGame = false
        val standings = over.results.standings
        val played = standings.map { it.player }
        members.replaceAll { player, member -> if (player in played) member.copy(onResults = true) else member }
        resultsUntil = timeSource.markNow() + pause(90, 240)
        readUntil = timeSource.markNow() + pause(15, 25)
        val winner = standings.minByOrNull { it.rank }
        if (winner != null && winner.player !in BotPersonas.IDS && chance(0.5)) {
            later(pause(2, 7)) { say(ClientMessage.React(listOf("bravo", "clap").random(random))) }
        }
        going = games >= maxGames || humans().size >= LEAVE_AT_HUMANS
        if (going) {
            later(pause(6, 20)) { if (going && phase == Phase.WAITING) leave() }
        } else if (host == persona.id || random.nextInt(100) < COMES_BACK) {
            later(pause(3, 10)) {
                say(ClientMessage.BackToLobby(next()))
                reconsider()
            }
        }
    }

    private fun notice(kind: NoticeKind) {
        when (kind) {
            NoticeKind.HOST_IDLE, NoticeKind.ROOM_IDLE -> later(pause(2, 8)) { say(ClientMessage.Stay) }
            NoticeKind.SERVER_RESTARTING -> later(pause(1, 6)) { leave() }
            else -> Unit
        }
    }

    private fun checkIdle() {
        if (done || leaving) return
        val aloneLongEnough = humans().isEmpty() && (guest || joinedAt.elapsedNow() >= stays || retired())
        if (phase == Phase.WAITING && aloneLongEnough) return leave()
        if (phase == Phase.WAITING && host == persona.id && humans().isEmpty()) say(ClientMessage.Stay)
        later(pause(50, 80)) { checkIdle() }
    }

    private fun leave() {
        if (leaving) return
        leaving = true
        say(ClientMessage.Leave)
    }

    private fun finish() {
        if (done) return
        done = true
        events.close()
        onDone()
    }

    private fun say(message: ClientMessage) {
        lobby.send(LobbyCommand.FromClient(this, message, timeSource.markNow(), persona.rtt))
    }

    private fun later(
        after: Duration,
        action: () -> Unit,
    ) {
        scope.launch {
            delay(after)
            events.trySend(Event.Due(action))
        }
    }

    private fun pause(
        fromSeconds: Int,
        toSeconds: Int,
    ): Duration = random.nextInt(fromSeconds * MILLIS, toSeconds * MILLIS).milliseconds

    private fun chance(share: Double): Boolean = random.nextDouble() < share * persona.chatty

    private fun next(): Int = ++commands

    private companion object {
        val log = LoggerFactory.getLogger(BotPlayer::class.java)
        val connections = AtomicLong()
        const val MILLIS = 1_000
        const val MIN_STAY_MINUTES = 15
        const val MAX_STAY_MINUTES = 26
        const val MIN_GAMES = 2
        const val MAX_GAMES = 4
        const val GUEST_GAMES = 3
        const val LEAVE_AT_HUMANS = 3
        const val MAX_NUDGES = 2
        const val TWEAK_WHILE_ALONE = 40
        const val COMES_BACK = 85
        const val REACTION_GAP = 3
        const val MOST_SURE = 0.97
        const val PASS_CHANCE = 0.2
        const val KNOWN_SHARE = 0.3
        const val GUESS_SHARE = 0.5
        const val SPREAD = 0.45
        const val LEAST_MS = 1_100L
        const val LATEST_LEFT_MS = 700L
    }
}
