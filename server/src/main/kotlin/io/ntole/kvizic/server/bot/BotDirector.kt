package io.ntole.kvizic.server.bot

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.lobby.LobbySettingsDto
import io.ntole.kvizic.core.lobby.Visibility
import io.ntole.kvizic.core.question.Difficulty
import io.ntole.kvizic.core.region.ContentLanguages
import io.ntole.kvizic.server.config.BotConfig
import io.ntole.kvizic.server.lobby.Delivery
import io.ntole.kvizic.server.lobby.Joined
import io.ntole.kvizic.server.lobby.Lobby
import io.ntole.kvizic.server.lobby.LobbyCommand
import io.ntole.kvizic.server.lobby.LobbyRegistry
import io.ntole.kvizic.server.lobby.LobbySummary
import io.ntole.kvizic.server.shop.Shop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.slf4j.LoggerFactory
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Keeps a public room open now and then while the game is young, so a player who looks for company finds
 * someone: at most [BotConfig.rooms] rooms at once, never while a person already waits in a public room, at the
 * hours people play and with long gaps, so the same name is not always there. Now and then a second computer
 * player joins a room, and one sits down beside a person alone in a public room within seconds, from the person's
 * country, never the same person twice in 20 minutes. One who starts a game alone in a room Quick play opened gets
 * one every time, during the countdown. Nobody is kept company by the computer player they met in the last 20
 * minutes, nor in a room of two seats, which is made for a friend. All share the [BotConfig.rooms]. All of it
 * stops when the moderator turns the [switch] off or once [BotConfig.offAtOnline] people are online: no new room
 * opens and the computer players leave a room as soon as nobody is in it.
 */
class BotDirector(
    private val config: BotConfig,
    private val switch: BotSwitch,
    private val registry: LobbyRegistry,
    private val scope: CoroutineScope,
    private val timeSource: TimeSource.WithComparableMarks,
    private val topics: () -> Set<String>,
    private val random: Random = Random.Default,
    private val clock: () -> Long = System::currentTimeMillis,
    private val hour: () -> Int = { ZonedDateTime.now(BELGRADE).hour },
) {
    private val rooms = ConcurrentHashMap<String, AtomicInteger>()
    private val busy = ConcurrentHashMap.newKeySet<String>()
    private val lone = HashMap<String, ComparableTimeMark>()
    private val keptCompany = HashMap<String, ComparableTimeMark>()
    private val met = HashMap<Pair<String, String>, ComparableTimeMark>()
    private val seating = Mutex()

    @Volatile
    private var quietUntil: ComparableTimeMark = timeSource.markNow()

    /** Starts the director's loop, and beside it the one that keeps a lone person company. */
    fun start(): Job =
        scope.launch(CoroutineName("bot-director")) {
            launch(CoroutineName("bot-company")) {
                while (isActive) {
                    delay(COMPANY_TICK)
                    try {
                        if (!registry.draining && !isRetired()) seating.withLock { keepCompany() }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failed: Exception) {
                        log.warn("bots: a round of company failed: ${failed::class.simpleName}")
                    }
                }
            }
            log.info("bots: up to ${config.rooms} rooms, off at ${config.offAtOnline} people online")
            while (isActive) {
                delay(between(MIN_TICK, MAX_TICK))
                try {
                    switch.refresh()
                    seating.withLock { tick() }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failed: Exception) {
                    log.warn("bots: a round of the director failed: ${failed::class.simpleName}")
                }
            }
        }

    private suspend fun tick() {
        if (registry.draining || isRetired()) return
        val waiting = registry.publicRooms().filter { !it.inGame && it.hasRoom }
        if (rooms.size >= config.rooms || timeSource.markNow() < quietUntil) return
        if (random.nextInt(100) >= openChance(hour()) || waiting.any { it.humansConnected.isNotEmpty() }) return
        val persona = pick { true } ?: return
        val lobby = seat(persona) { registry.create(persona.seat(clock()), roomSettings(persona), LobbyKind.PUBLIC) }
        quietUntil = timeSource.markNow() + between(MIN_GAP_OPEN, MAX_GAP_OPEN)
        if (random.nextInt(100) < SECOND_BOT) {
            scope.launch {
                delay(between(MIN_SECOND, MAX_SECOND))
                addSecond(lobby, persona)
            }
        }
    }

    private suspend fun keepCompany() {
        val now = timeSource.markNow()
        val open = registry.publicRooms()
        open.forEach { room ->
            room.humansConnected.forEach { person -> room.bots.forEach { met[person to it] = now } }
        }
        listOf(met, keptCompany).forEach { marks -> marks.values.removeAll { now - it >= SAME_PERSON_GAP } }
        val alone =
            open.filter { it.settings.maxPlayers > 2 && it.seatsTaken == 1 && it.humansConnected.size == 1 }
        lone.keys.retainAll(alone.filter { !it.inGame }.map { it.code }.toSet())
        for (room in alone) {
            val person = room.humansConnected.single()
            if (!isDue(room, person, now) || rooms.size >= config.rooms) continue
            val persona = pick { it.country in room.connectedCountries && person to it.id !in met } ?: continue
            try {
                seat(persona, guest = true) { registry.join(persona.seat(clock()), room.code) }
                keptCompany[person] = now
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failed: Exception) {
                log.info("bots: no company for room ${room.code}: ${failed::class.simpleName}")
            }
        }
    }

    private fun isDue(
        room: LobbySummary,
        person: String,
        now: ComparableTimeMark,
    ): Boolean {
        if (room.inGame) return room.quickPlay && room.startsAt?.let { it - now <= SEATED_BEFORE_START } == true
        val due =
            lone.getOrPut(room.code) {
                val wanted = person !in keptCompany && random.nextInt(100) < joinChance(hour())
                now + if (wanted) between(MIN_JOIN_WAIT, MAX_JOIN_WAIT) else NEVER
            }
        return due <= now && person !in keptCompany
    }

    private suspend fun addSecond(
        lobby: Lobby,
        first: BotPersona,
    ) {
        val summary = lobby.summary.value
        if (summary.closed || summary.inGame || !summary.hasRoom || !rooms.containsKey(lobby.code)) return
        val persona = pick { it.country == first.country } ?: return
        try {
            seat(persona) { registry.join(persona.seat(clock()), lobby.code) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failed: Exception) {
            log.info("bots: no second bot for room ${lobby.code}: ${failed::class.simpleName}")
        }
    }

    private suspend fun seat(
        persona: BotPersona,
        guest: Boolean = false,
        take: suspend () -> Joined,
    ): Lobby {
        busy += persona.id
        val joined =
            try {
                take()
            } catch (failed: Exception) {
                busy -= persona.id
                throw failed
            }
        val lobby = joined.lobby
        rooms.computeIfAbsent(lobby.code) { AtomicInteger() }.incrementAndGet()
        val bot =
            BotPlayer(persona, lobby, scope, timeSource, Random(random.nextLong()), guest, ::isRetired) {
                gone(persona, lobby.code)
            }
        bot.start()
        if (lobby.deliver(LobbyCommand.Attach(bot)) != Delivery.QUEUED) gone(persona, lobby.code)
        return lobby
    }

    private fun gone(
        persona: BotPersona,
        code: String,
    ) {
        busy -= persona.id
        if (rooms[code]?.decrementAndGet() == 0) {
            rooms.remove(code)
            quietUntil = timeSource.markNow() + between(MIN_GAP_CLOSED, MAX_GAP_CLOSED)
        }
    }

    private fun isRetired(): Boolean =
        !switch.on || (config.offAtOnline > 0 && registry.humansOnline() >= config.offAtOnline)

    private fun pick(fits: (BotPersona) -> Boolean): BotPersona? =
        BotPersonas.ALL.filter { it.id !in busy && fits(it) }.randomOrNull(random)

    private fun between(
        least: Duration,
        most: Duration,
    ): Duration = random.nextLong(least.inWholeMilliseconds, most.inWholeMilliseconds).milliseconds

    private fun roomSettings(persona: BotPersona): LobbySettingsDto {
        val chosen = topics().filter { it !in Shop.PACKS }.shuffled(random).take(random.nextInt(1, 3))
        return LobbySettingsDto(
            questionCount = listOf(5, 10, 10, 10, 15, 20).random(random),
            secondsPerQuestion = listOf(15, 15, 15, 20, 10, 30).random(random),
            topics = if (random.nextInt(100) < TOPICS_CHANCE) chosen else emptyList(),
            maxPlayers = listOf(8, 8, 8, 6, 4).random(random),
            visibility = Visibility.PUBLIC,
            wrongAnswerPenalty = random.nextInt(100) >= NO_MINUS_CHANCE,
            difficulty =
                when (random.nextInt(100)) {
                    in 0..64 -> Difficulty.EASY
                    in 65..94 -> Difficulty.MEDIUM
                    else -> Difficulty.HARD
                },
            name = ROOM_NAMES.getValue(persona.language).random(random).takeIf { random.nextInt(100) < NAMED_CHANCE },
        )
    }

    private fun joinChance(hour: Int): Int = if (hour in 0..6) 15 else 67

    private fun openChance(hour: Int): Int =
        when (hour) {
            in 0..6 -> 5
            in 7..9 -> 35
            in 10..16 -> 50
            else -> 70
        }

    private companion object {
        val log = LoggerFactory.getLogger(BotDirector::class.java)
        val BELGRADE: ZoneId = ZoneId.of("Europe/Belgrade")
        val MIN_TICK = 20.seconds
        val MAX_TICK = 60.seconds
        val MIN_GAP_OPEN = 5.minutes
        val MAX_GAP_OPEN = 15.minutes
        val MIN_GAP_CLOSED = 8.minutes
        val MAX_GAP_CLOSED = 35.minutes
        val MIN_SECOND = 45.seconds
        val MAX_SECOND = 180.seconds
        val COMPANY_TICK = 2.seconds
        val MIN_JOIN_WAIT = 8.seconds
        val MAX_JOIN_WAIT = 12.seconds
        val SEATED_BEFORE_START = 4.seconds
        val SAME_PERSON_GAP = 20.minutes
        val NEVER = 365.days
        const val SECOND_BOT = 35
        const val TOPICS_CHANCE = 25
        const val NO_MINUS_CHANCE = 20
        const val NAMED_CHANCE = 25

        val ROOM_NAMES: Map<String, List<String>> =
            mapOf(
                ContentLanguages.SERBIAN to "Ко зна, зна|Квиз за опуштање|Дођи па играј|Брзи квиз|За добро друштво",
                ContentLanguages.CROATIAN to "Tko zna, zna|Kviz za opuštanje|Dođi i igraj|Brzi kviz|Za dobro društvo",
                ContentLanguages.BOSNIAN to "Ko zna, zna|Kviz za opuštanje|Dođi i igraj|Brzi kviz|Za dobro društvo",
                ContentLanguages.SLOVENIAN to
                    "Kdor zna, zna|Kviz za sprostitev|Pridi in igraj|Hitri kviz|Za dobro družbo",
                ContentLanguages.MACEDONIAN to
                    "Кој знае, знае|Квиз за релаксација|Дојди и играј|Брз квиз|За добро друштво",
            ).mapValues { (_, names) -> names.split('|') }
    }
}
