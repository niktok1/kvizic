package io.ntole.kvizic.server.lobby

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.lobby.LobbySettingsDto
import io.ntole.kvizic.core.protocol.LeaveReason
import io.ntole.kvizic.server.admin.LiveCounts
import io.ntole.kvizic.server.plugins.ApiFailure
import io.ntole.kvizic.server.rules.CoinRules
import io.ntole.kvizic.server.rules.ScoringRules
import io.ntole.kvizic.server.shop.Shop
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** A seat held, and the ticket its socket presents. */
data class Joined(
    val lobby: Lobby,
    val ticket: String,
)

/**
 * Every live lobby on this instance, by id and by code, and which lobby each player is in: one at a
 * time, so joining one leaves the one before. Everything that changes membership through REST, a
 * create, a join, Quick play or a solo run, goes one at a time under one lock; each is a message to a
 * lobby and back, so the lock is held for moments. The public list, Quick play and presence read the
 * lobbies' published summaries, never their state.
 */
class LobbyRegistry(
    private val scope: CoroutineScope,
    private val timeSource: TimeSource.WithComparableMarks,
    private val timings: GameTimings,
    private val limits: LobbyLimits,
    private val scoring: ScoringRules,
    private val questions: QuestionSource,
    private val results: ResultSink,
    private val topics: () -> Set<String>,
    private val random: Random = Random.Default,
    private val coins: CoinRules = CoinRules.DEFAULT,
) {
    val tickets = Tickets(timeSource, timings.ticketTtl)

    private val lobbies = ConcurrentHashMap<String, Lobby>()
    private val byCode = ConcurrentHashMap<String, String>()
    private val recentlyClosed = ConcurrentHashMap<String, ComparableTimeMark>()
    private val playerLobby = ConcurrentHashMap<String, String>()

    /** When each player last read the public list: Home and the list read it every few seconds while shown. */
    private val lookingOn = ConcurrentHashMap<String, ComparableTimeMark>()
    private val lock = Mutex()
    private val opened = AtomicLong()

    @Volatile
    var draining: Boolean = false
        private set

    private val events =
        object : LobbyEvents {
            override fun memberGone(
                lobby: Lobby,
                playerId: String,
            ) {
                playerLobby.remove(playerId, lobby.id)
            }

            override fun closed(lobby: Lobby) {
                lobbies.remove(lobby.id)
                byCode.remove(lobby.code, lobby.id)
                recentlyClosed[lobby.code] = timeSource.markNow()
                playerLobby.values.removeIf { it == lobby.id }
            }
        }

    /** Starts the registry's own loop: presence for waiting lobbies, and forgetting what expired. */
    fun start(): Job =
        scope.launch(CoroutineName("lobby-registry")) {
            while (isActive) {
                delay(timings.pingEvery)
                tickets.sweep()
                val now = timeSource.markNow()
                recentlyClosed.entries.removeIf { now - it.value >= CODE_COOLDOWN }
                lookingOn.entries.removeIf { now - it.value >= LOOKING_ON }
                val presence = presence()
                lobbies.values.forEach { it.send(LobbyCommand.Presence(presence.first, presence.second)) }
            }
        }

    fun lobby(id: String): Lobby? = lobbies[id]

    /** Opens a lobby with [seat] as its host. */
    suspend fun create(
        seat: Seat,
        settings: LobbySettingsDto,
        kind: LobbyKind,
    ): Joined =
        lock.withLock {
            refuseWhileDraining()
            if (lobbies.size >= limits.maxLobbies) throw ApiFailure.tooManyLobbies()
            val lobby = open(settings, kind)
            seatIn(lobby, seat)
        }

    /** A seat in the lobby with [code], or the one the player holds there already. */
    suspend fun join(
        seat: Seat,
        code: String,
    ): Joined =
        lock.withLock {
            refuseWhileDraining()
            val lobby = byCode[code]?.let { lobbies[it] } ?: throw ApiFailure.lobbyNotFound()
            // A solo run has a code only for its own player's rejoin: nobody else learns it is there.
            if (lobby.summary.value.kind == LobbyKind.SOLO && lobbyOf(seat.playerId) != lobby) {
                throw ApiFailure.lobbyNotFound()
            }
            seatIn(lobby, seat)
        }

    /**
     * The seat [seat]'s player holds still, with a new ticket, wherever it is: for a client that lost the
     * lobby's code. Never a fresh seat: LOBBY_NOT_FOUND when they hold none.
     */
    suspend fun rejoin(seat: Seat): Joined =
        lock.withLock {
            refuseWhileDraining()
            val lobby = lobbyOf(seat.playerId) ?: throw ApiFailure.lobbyNotFound()
            seatIn(lobby, seat, heldOnly = true)
        }

    /** A seat for the player in the lobby they are in, for a rejoin: none when they are in none. */
    fun lobbyOf(playerId: String): Lobby? = playerLobby[playerId]?.let { lobbies[it] }

    /** [playerId] bought [itemId]: the lobby they sit in hears of a pack, so as its host they may pick it at once. */
    fun bought(
        playerId: String,
        itemId: String,
    ) {
        if (itemId in Shop.PACKS) lobbyOf(playerId)?.send(LobbyCommand.PackBought(playerId, itemId))
    }

    /**
     * Quick play: the player's own public lobby if they wait in one; otherwise a public lobby with room, one
     * whose connected members all play from the player's country first, so its games can ask that country's
     * questions; then the fullest waiting one, the oldest first among equals, then one mid-game, whose next
     * game they play; otherwise a new public lobby of [LobbySettingsDto.QUICK_PLAY] with them as its host. A lobby
     * with nobody connected (a host whose socket is still coming, members all away) is of no other country,
     * so it keeps its place in that order: while every seat is Serbian, the order is as it always was.
     */
    suspend fun quickPlay(seat: Seat): Joined =
        lock.withLock {
            refuseWhileDraining()
            lobbyOf(seat.playerId)?.takeIf { it.kind == LobbyKind.PUBLIC }?.let { return@withLock seatIn(it, seat) }
            // Each lobby read once, so the order is of one moment's state.
            val candidates =
                lobbies.values
                    .map { lobby ->
                        val summary = lobby.summary.value
                        val ownCountry = summary.connectedCountries.all { it == seat.country }
                        QuickPlayCandidate(lobby, summary, ownCountry)
                    }.filter { (_, summary) ->
                        summary.kind == LobbyKind.PUBLIC && !summary.draining && !summary.closed &&
                            summary.hasRoom
                    }.sortedWith(
                        compareByDescending<QuickPlayCandidate> { it.ownCountry }
                            .thenBy { it.summary.inGame }
                            .thenByDescending { it.summary.seatsTaken }
                            .thenBy { it.summary.openedOrder },
                    ).take(QUICK_PLAY_TRIES)
            for (candidate in candidates) {
                val joined = trySeat(candidate.lobby, seat)
                if (joined != null) return@withLock joined
            }
            if (lobbies.size >= limits.maxLobbies) throw ApiFailure.tooManyLobbies()
            seatIn(open(LobbySettingsDto.QUICK_PLAY, LobbyKind.PUBLIC, quickPlay = true), seat)
        }

    /** A solo run: a one-seat lobby of the fixed format, never listed. */
    suspend fun solo(seat: Seat): Joined =
        lock.withLock {
            refuseWhileDraining()
            lobbyOf(seat.playerId)?.takeIf { it.kind == LobbyKind.SOLO }?.let { return@withLock seatIn(it, seat) }
            if (lobbies.size >= limits.maxLobbies) throw ApiFailure.tooManyLobbies()
            seatIn(open(LobbySettingsDto.SOLO, LobbyKind.SOLO), seat)
        }

    /**
     * What the lobby with [code] shows outside itself, public or private, for a player to see before they join:
     * none for a code naming no open lobby. A solo run is nobody else's to see, as in a join.
     */
    fun preview(code: String): LobbySummary? =
        byCode[code]
            ?.let { lobbies[it] }
            ?.summary
            ?.value
            ?.takeIf { it.kind != LobbyKind.SOLO && !it.closed }

    /** The open public lobbies with someone connected for the list: waiting ones first, fullest first, at most [PUBLIC_LIST_SIZE]. */
    fun publicList(): List<LobbySummary> =
        publicRooms()
            .sortedWith(
                compareBy<LobbySummary> { it.inGame }.thenByDescending { it.seatsTaken }.thenBy { it.openedOrder },
            ).take(PUBLIC_LIST_SIZE)

    /** Every open public lobby with someone connected, in no order and however many. */
    fun publicRooms(): List<LobbySummary> =
        lobbies.values
            .map { it.summary.value }
            .filter { it.kind == LobbyKind.PUBLIC && !it.closed && !it.draining && it.connected.isNotEmpty() }

    /** [playerId] read the public list: they have the app open, on Home or the list, and count as online. */
    fun lookedOn(playerId: String) {
        lookingOn[playerId] = timeSource.markNow()
    }

    /**
     * Players online, with the app open, in a lobby with a socket or on a screen that read the public list
     * in the last [LOOKING_ON]; and searching, waiting in a public lobby.
     */
    fun presence(): Pair<Int, Int> {
        val summaries = lobbies.values.map { it.summary.value }
        val now = timeSource.markNow()
        val looking = lookingOn.filterValues { now - it < LOOKING_ON }.keys
        val online = (summaries.flatMap { it.connected } + looking).toSet().size
        val searching = summaries.filter { it.kind == LobbyKind.PUBLIC && !it.inGame }.sumOf { it.connected.size }
        return online to searching
    }

    /** Players online as [presence] counts them, the computer players left out: what the bot rooms are judged by. */
    fun humansOnline(): Int {
        val now = timeSource.markNow()
        val looking = lookingOn.filterValues { now - it < LOOKING_ON }.keys
        return (lobbies.values.flatMap { it.summary.value.humansConnected } + looking).toSet().size
    }

    /** What is live, for the moderator: the computer players and the rooms only they sit in are left out. */
    fun live(): LiveCounts {
        val summaries = lobbies.values.map { it.summary.value }.filter { it.hasHumans }
        return LiveCounts(
            lobbies = summaries.size,
            games = summaries.count { it.inGame },
            connectedPlayers = summaries.flatMap { it.humansConnected }.toSet().size,
        )
    }

    /**
     * Takes [playerId] out of their lobby at once: their session [sessionId] ended, a logout, while it held
     * their seat; or, with none, their account is gone.
     */
    fun sessionEnded(
        playerId: String,
        sessionId: String?,
    ) {
        lobbyOf(playerId)?.send(LobbyCommand.Remove(playerId, LeaveReason.SESSION_ENDED, sessionId))
    }

    /**
     * Stops taking new seats and tells every lobby the server stops by [deadline]; returns once every
     * lobby has closed, or at the deadline.
     */
    suspend fun drain(deadline: ComparableTimeMark) {
        draining = true
        lobbies.values.forEach { it.send(LobbyCommand.Drain(deadline)) }
        val left = deadline - timeSource.markNow()
        if (left.isPositive()) {
            withTimeoutOrNull(left) {
                while (lobbies.isNotEmpty()) delay(DRAIN_POLL)
            }
        }
    }

    val lobbyCount: Int get() = lobbies.size

    private fun refuseWhileDraining() {
        if (draining) throw ApiFailure.draining()
    }

    private fun open(
        settings: LobbySettingsDto,
        kind: LobbyKind,
        quickPlay: Boolean = false,
    ): Lobby {
        val now = timeSource.markNow()
        val code =
            LobbyCode.generate { candidate ->
                byCode.containsKey(candidate) || recentlyClosed[candidate]?.let { now - it < CODE_COOLDOWN } == true
            }
        val lobby =
            Lobby(
                id = UUID.randomUUID().toString(),
                code = code,
                kind = kind,
                settings = settings,
                openedOrder = opened.incrementAndGet(),
                env =
                    LobbyEnvironment(
                        scope = scope,
                        timeSource = timeSource,
                        timings = timings,
                        scoring = scoring,
                        questions = questions,
                        results = results,
                        knownTopics = topics,
                        random = random,
                        events = events,
                        coins = coins,
                    ),
                quickPlay = quickPlay,
            )
        lobbies[lobby.id] = lobby
        byCode[code] = lobby.id
        lobby.start()
        return lobby
    }

    /** Seats [seat] in [lobby], leaving the one they were in, or throws what refused it. */
    private suspend fun seatIn(
        lobby: Lobby,
        seat: Seat,
        heldOnly: Boolean = false,
    ): Joined =
        when (val result = seatOrRefusal(lobby, seat, heldOnly)) {
            is Seated -> result.joined
            is Refused -> throw result.failure
        }

    /** [seatIn], but null rather than a refusal, for Quick play to try the next lobby. */
    private suspend fun trySeat(
        lobby: Lobby,
        seat: Seat,
    ): Joined? = (seatOrRefusal(lobby, seat) as? Seated)?.joined

    private suspend fun seatOrRefusal(
        lobby: Lobby,
        seat: Seat,
        heldOnly: Boolean = false,
    ): SeatOutcome {
        val result = lobby.reserve(seat, heldOnly)
        if (result != ReserveResult.Reserved) {
            return Refused(
                when (result) {
                    ReserveResult.Full -> ApiFailure.lobbyFull()
                    is ReserveResult.Banned -> ApiFailure.lobbyBanned(result.reason)
                    ReserveResult.Draining -> ApiFailure.draining()
                    else -> ApiFailure.lobbyNotFound()
                },
            )
        }
        val previous = playerLobby.put(seat.playerId, lobby.id)
        if (previous != null && previous != lobby.id) {
            lobbies[previous]?.send(LobbyCommand.Remove(seat.playerId, LeaveReason.JOINED_ANOTHER))
        }
        return Seated(Joined(lobby, tickets.issue(seat.playerId, seat.sessionId, lobby.id)))
    }

    /** A lobby Quick play may seat a player in, as it stood: [ownCountry] when nobody connected plays from another. */
    private data class QuickPlayCandidate(
        val lobby: Lobby,
        val summary: LobbySummary,
        val ownCountry: Boolean,
    )

    private sealed interface SeatOutcome

    private class Seated(
        val joined: Joined,
    ) : SeatOutcome

    private class Refused(
        val failure: ApiFailure,
    ) : SeatOutcome

    private companion object {
        /** How long a closed lobby's code is not reused, so an old link never lands in a stranger's lobby. */
        val CODE_COOLDOWN: Duration = 30.minutes
        const val QUICK_PLAY_TRIES = 3

        /** How long a read of the public list counts its player online: three of Home's polls. */
        val LOOKING_ON: Duration = 30.seconds
        const val PUBLIC_LIST_SIZE = 50
        val DRAIN_POLL: Duration = 100.milliseconds
    }
}
