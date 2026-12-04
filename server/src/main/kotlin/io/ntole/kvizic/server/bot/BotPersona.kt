package io.ntole.kvizic.server.bot

import io.ntole.kvizic.core.player.Avatars
import io.ntole.kvizic.core.player.ShopItemKind
import io.ntole.kvizic.core.region.ContentLanguages
import io.ntole.kvizic.core.region.Country
import io.ntole.kvizic.server.lobby.Seat
import io.ntole.kvizic.server.player.Levels
import io.ntole.kvizic.server.player.Nicknames
import io.ntole.kvizic.server.shop.Shop
import java.util.UUID
import kotlin.math.pow
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * A computer player's lasting self: the name, avatar and look it wears, how good, quick and talkative it is, and
 * a level that climbs with the days, as a person who plays a little every day does. The same persona in two
 * rooms is the same player, which is what keeps a regular from meeting a stranger every time.
 */
class BotPersona(
    val id: String,
    val name: String,
    val avatar: String,
    val country: Country,
    private val startXp: Int,
    private val xpPerDay: Double,
    val frame: String,
    val crown: String,
    /** How much of an average player's right answers it gets, a little under 1. */
    val skill: Double,
    /** How long it takes next to an average player, 1 being as long. */
    val pace: Double,
    /** How often it reacts, 0 never to 1 always when a reaction would fit. */
    val chatty: Double,
    /** How often it lets a question run out without an answer. */
    val careless: Double,
    val rtt: Duration,
) {
    val language: String = LANGUAGES.getValue(country)

    /** The seat it takes in a room, its level as of [nowMillis]. */
    fun seat(nowMillis: Long): Seat {
        val days = (nowMillis - EPOCH_MILLIS).coerceAtLeast(0) / DAY_MILLIS.toDouble()
        val xp = (startXp + xpPerDay * days).toLong().coerceAtMost(Levels.startOf(TOP_LEVEL))
        return Seat(id, "session-$id", name, avatar, xp.toInt(), country, frame, "", crown, bot = true)
    }

    private companion object {
        val LANGUAGES =
            mapOf(
                Country.RS to ContentLanguages.SERBIAN,
                Country.ME to ContentLanguages.SERBIAN,
                Country.HR to ContentLanguages.CROATIAN,
                Country.BA to ContentLanguages.BOSNIAN,
                Country.SI to ContentLanguages.SLOVENIAN,
                Country.MK to ContentLanguages.MACEDONIAN,
                Country.UNKNOWN to ContentLanguages.SERBIAN,
            )
        const val EPOCH_MILLIS = 1_796_342_400_000L
        const val DAY_MILLIS = 86_400_000L
        const val TOP_LEVEL = 25
    }
}

/** The pool of personas the computer players are drawn from: fixed, so a name seen once is seen again. */
object BotPersonas {
    private const val SIZE = 40
    private const val SEED = 20_261_204

    private val WEIGHTS =
        listOf(Country.RS to 60, Country.HR to 12, Country.BA to 10, Country.SI to 6, Country.MK to 6, Country.ME to 6)

    private val FIRST_NAMES =
        mapOf(
            Country.RS to
                "Marko Nikola Stefan Luka Milica Jelena Ana Teodora Nemanja Dušan Ivana Jovana Filip Mihailo " +
                "Katarina Aleksa Sara Vuk Petar Maja",
            Country.HR to "Ivan Matej Ivo Lana Tea Mia Josip Karlo Petra Ante Marta Luka",
            Country.BA to "Amra Emir Kenan Lejla Dino Nermin Selma Haris Adnan Amina Tarik",
            Country.SI to "Nejc Žiga Maja Tina Jure Katja Tjaša Anže Rok Špela Urša",
            Country.MK to "Мартин Стефан Ана Јована Дарко Билјана Игор Марија Филип Горан",
            Country.ME to "Luka Nikola Milena Vasilije Jovana Andrija Marija Stevan Anja",
        ).mapValues { (_, names) -> names.split(' ') }

    val ALL: List<BotPersona> = build(Random(SEED))
    val IDS: Set<String> = ALL.map { it.id }.toSet()

    private fun build(random: Random): List<BotPersona> {
        val frames = Shop.ITEMS.filter { it.kind == ShopItemKind.FRAME }.map { it.id }
        val crowns = Shop.ITEMS.filter { it.kind == ShopItemKind.CROWN }.map { it.id }
        val taken = mutableSetOf<String>()
        return List(SIZE) {
            val country = weighted(random)
            val avatar = Avatars.ALL.random(random)
            var name = nameFor(country, avatar, random)
            while (!taken.add(name)) name = nameFor(country, avatar, random)
            val level = 2 + (random.nextDouble().pow(1.7) * 11).toInt()
            BotPersona(
                id = idFrom(random),
                name = name,
                avatar = avatar,
                country = country,
                startXp = Levels.startOf(level).toInt() + random.nextInt(10 * (2 * level - 1)),
                xpPerDay = 4 + random.nextDouble() * 18,
                frame = if (random.nextInt(100) < 20) frames.random(random) else "",
                crown = if (random.nextInt(100) < 20) crowns.random(random) else "",
                skill = 0.78 + random.nextDouble() * 0.17,
                pace = 0.75 + random.nextDouble() * 0.7,
                chatty = 0.2 + random.nextDouble() * 0.8,
                careless = 0.02 + random.nextDouble() * 0.05,
                rtt = (35 + random.nextInt(105)).milliseconds,
            )
        }
    }

    private fun idFrom(random: Random): String =
        UUID(random.nextLong() and VERSION_MASK or VERSION_4, random.nextLong() and VARIANT_MASK or VARIANT).toString()

    private fun weighted(random: Random): Country {
        var left = random.nextInt(WEIGHTS.sumOf { it.second })
        for ((country, weight) in WEIGHTS) {
            if (left < weight) return country
            left -= weight
        }
        return Country.RS
    }

    private fun nameFor(
        country: Country,
        avatar: String,
        random: Random,
    ): String {
        val first = FIRST_NAMES.getValue(country).random(random)
        val year = if (random.nextBoolean()) "${random.nextInt(85, 100)}" else "0${random.nextInt(0, 10)}"
        return when (random.nextInt(100)) {
            in 0..29 -> first
            in 30..44 -> "$first ${('A'..'Z').random(random)}."
            in 45..59 -> "${first.lowercase()}_$year"
            in 60..69 -> "$first$year"
            in 70..79 -> first.lowercase()
            else -> Nicknames.forAvatar(avatar, random)
        }
    }

    private const val VERSION_MASK = -0xf001L
    private const val VERSION_4 = 0x4000L
    private const val VARIANT_MASK = 0x3fffffffffffffffL
    private const val VARIANT = Long.MIN_VALUE
}
