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

    private val ADJECTIVES =
        (
            "Brave Gentle Curious Quiet Hidden Polite Rapid Silent Lucky Fuzzy Tidy Wobbly Crisp Mellow Rustic Shiny " +
                "Sleepy Witty Humble Vivid Breezy Frozen Cosmic Rugged Peculiar Tender Hasty Ancient Modest Sincere " +
                "Mild Distant Gradual Hollow Spare Valid"
        ).split(' ')

    private val NOUNS =
        (
            "Walrus Lantern Teapot Harbor Comet Pickle Meadow Biscuit Falcon Pebble Orchard Compass Muffin Canyon " +
                "Puzzle Kettle Badger Ribbon Glacier Pancake Voyage Cactus Banjo Pigeon Saddle Turnip Riddle Anchor " +
                "Paradox Courtesy Momentum Notion Ledger Verdict Mileage Outcome Pastry Uncle"
        ).split(' ')

    private val STEMS =
        mapOf(
            Country.RS to
                "Gile Pera Žika Mare Cane Bane Sale Zoki Dule Kiki Joca Peđa Đole Miki Tasa Vule Cile Gaga Steva " +
                "Kvizoman Znalac Mudrijaš Lale Neša",
            Country.HR to "Ivek Pero Jura Kreše Tonči Mate Duje Frane Šime Bruno",
            Country.BA to "Dado Keno Hari Adi Dino Ena Nedžo Mirza Edo Lejla",
            Country.SI to "Jaka Žiga Miha Gašper Luka Nika Tilen Brina",
            Country.MK to "Аце Гоце Даце Бобе Ристе Вики Зоки Фиданче",
            Country.ME to "Vuko Mirko Bato Ljubo Šćepan Đuro Rade Mićo",
        ).mapValues { (_, stems) -> stems.split(' ') }

    val ALL: List<BotPersona> = build(Random(SEED))
    val IDS: Set<String> = ALL.map { it.id }.toSet()

    private fun build(random: Random): List<BotPersona> {
        val frames = Shop.ITEMS.filter { it.kind == ShopItemKind.FRAME }.map { it.id }
        val crowns = Shop.ITEMS.filter { it.kind == ShopItemKind.CROWN }.map { it.id }
        val taken = mutableSetOf<String>()
        val adjectives = ADJECTIVES.shuffled(random).toMutableList()
        val nouns = NOUNS.shuffled(random).toMutableList()
        val stems = STEMS.mapValues { (_, all) -> all.shuffled(random).toMutableList() }
        return List(SIZE) {
            val country = weighted(random)
            val avatar = Avatars.ALL.random(random)
            val ownStems = stems.getValue(country)
            var name: String
            do {
                val roll = random.nextInt(100)
                name =
                    when {
                        roll < 45 && adjectives.isNotEmpty() -> adjectives.draw() + nouns.draw() + number(random)
                        roll < 75 && ownStems.isNotEmpty() -> tag(ownStems.draw(), random)
                        else -> Nicknames.forAvatar(avatar, random)
                    }
            } while (!taken.add(name))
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

    private fun MutableList<String>.draw(): String = removeAt(lastIndex)

    private fun number(random: Random): Int {
        val digits = listOf(1, 2, 2, 3, 3, 3, 4, 5).random(random)
        return random.nextInt(10.0.pow(digits - 1).toInt(), 10.0.pow(digits).toInt())
    }

    private fun tag(
        stem: String,
        random: Random,
    ): String =
        when (random.nextInt(6)) {
            0 -> {
                "${stem}Pro"
            }

            1 -> {
                "${stem.lowercase()}${random.nextInt(1, 300)}"
            }

            2 -> {
                "$stem${random.nextInt(1995, 2013)}"
            }

            3 -> {
                "${stem}zz"
            }

            4 -> {
                stem
                    .mapIndexed { index, letter ->
                        if (index % 2 ==
                            0
                        ) {
                            letter.uppercaseChar()
                        } else {
                            letter
                        }
                    }.joinToString("")
            }

            else -> {
                stem.lowercase()
            }
        }

    private const val VERSION_MASK = -0xf001L
    private const val VERSION_4 = 0x4000L
    private const val VARIANT_MASK = 0x3fffffffffffffffL
    private const val VARIANT = Long.MIN_VALUE
}
