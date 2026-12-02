package io.ntole.kvizic.server.achievement

import io.ntole.kvizic.core.region.ContentLanguages

/**
 * The achievements in the order a profile lists them, under their [GROUPS]: some give a title a player wears
 * under their name, the rest are badges alone. A goal, the words, or a new achievement over a [Count] the server
 * keeps changes here with no client release; a goal and the words that name it change together. One once earned
 * is kept (`AchievementStore`), so a goal may rise and an achievement may retire, which leaves it, and its title,
 * with those who have it.
 */
object Achievements {
    private val LANGUAGES = ContentLanguages.ALL + "en"

    /** A perfect game has at least this many questions. */
    const val PERFECT_LEAST = 10

    private val BEHIND_IN_5 = Moments.comebackLeast(5)
    private val BEHIND_IN_20 = Moments.comebackLeast(20)

    val START = group("start", "Почетак", "Početak", "Početak", "Začetek", "Почеток", "Getting started")
    val MOMENTS = group("moments", "Тренуци", "Trenuci", "Trenuci", "Trenutki", "Моменти", "Moments")
    val FRIENDS = group("friends", "Друштво", "Društvo", "Društvo", "Družba", "Друштво", "Friends")
    val OVER_TIME = group("over_time", "Временом", "S vremenom", "Vremenom", "Sčasoma", "Со време", "Over time")

    /** The headings achievements stand under, in the order a profile shows them. */
    val GROUPS: List<Group> = listOf(START, MOMENTS, FRIENDS, OVER_TIME)

    val ALL: List<Achievement> =
        listOf(
            achievement(
                "ach.first_game",
                START,
                Count.RoomGames,
                1,
                "flag",
                listOf("Прва партија", "Prva partija", "Prva partija", "Prva partija", "Прва партија", "First game"),
                listOf(
                    "Одиграј прву игру са пријатељима до краја.",
                    "Odigraj prvu igru s prijateljima do kraja.",
                    "Odigraj prvu igru sa prijateljima do kraja.",
                    "Odigraj prvo igro s prijatelji do konca.",
                    "Одиграј ја првата игра со пријатели до крај.",
                    "Play your first game with friends to the end.",
                ),
                titled = false,
            ),
            achievement(
                "title.lucky",
                START,
                Count.Wins,
                1,
                "thumb_up",
                listOf("Срећна рука", "Sretna ruka", "Sretna ruka", "Srečna roka", "Среќна рака", "Lucky hand"),
                listOf(
                    "Победи први пут. Нерешено се не рачуна.",
                    "Pobijedi prvi put. Neriješeno se ne računa.",
                    "Pobijedi prvi put. Neriješeno se ne računa.",
                    "Zmagaj prvič. Izenačenje ne šteje.",
                    "Победи прв пат. Нерешено не се брои.",
                    "Win for the first time. A tie doesn't count.",
                ),
            ),
            achievement(
                "ach.open_door",
                START,
                Count.Times(Moments.HOSTED),
                1,
                "share",
                listOf(
                    "Отворена врата",
                    "Otvorena vrata",
                    "Otvorena vrata",
                    "Odprta vrata",
                    "Отворена врата",
                    "Open door",
                ),
                listOf(
                    "Буди водитељ игре са пријатељима и одиграј је до краја.",
                    "Budi domaćin igre s prijateljima i odigraj je do kraja.",
                    "Budi voditelj igre sa prijateljima i odigraj je do kraja.",
                    "Bodi gostitelj igre s prijatelji in jo odigraj do konca.",
                    "Биди домаќин на игра со пријатели и одиграј ја до крај.",
                    "Host a game with friends and play it to the end.",
                ),
                titled = false,
            ),
            achievement(
                "ach.curious",
                START,
                Count.TopicsWith(1),
                8,
                "search",
                listOf(
                    "Радозналица",
                    "Radoznalica",
                    "Radoznalica",
                    "Radovedna glava",
                    "Љубопитна глава",
                    "Curious mind",
                ),
                listOf(
                    "Погоди бар по једно питање из 8 различитих тема.",
                    "Pogodi barem po jedno pitanje iz 8 različitih tema.",
                    "Pogodi bar po jedno pitanje iz 8 različitih tema.",
                    "Zadeni vsaj po eno vprašanje iz 8 različnih tem.",
                    "Погоди барем по едно прашање од 8 различни теми.",
                    "Get at least one question right in 8 different topics.",
                ),
                titled = false,
            ),
            achievement(
                "ach.on_a_roll",
                MOMENTS,
                Count.Times(Moments.ON_A_ROLL),
                1,
                "flame",
                listOf("На таласу", "Na valu", "Na talasu", "Na valu", "На бранот", "On a roll"),
                listOf(
                    "Погоди 5 питања заредом у једној игри.",
                    "Pogodi 5 pitanja zaredom u jednoj igri.",
                    "Pogodi 5 pitanja zaredom u jednoj igri.",
                    "Zadeni 5 vprašanj zapored v eni igri.",
                    "Погоди 5 прашања по ред во една игра.",
                    "Get 5 questions right in a row in one game.",
                ),
                titled = false,
            ),
            achievement(
                "title.brain",
                MOMENTS,
                Count.PerfectGames,
                1,
                "topic.MATH",
                listOf("Мозак", "Mozak", "Mozak", "Možgani", "Мозок", "Brain"),
                listOf(
                    "Погоди сва питања у игри од бар $PERFECT_LEAST питања.",
                    "Pogodi sva pitanja u igri od barem $PERFECT_LEAST pitanja.",
                    "Pogodi sva pitanja u igri od bar $PERFECT_LEAST pitanja.",
                    "Zadeni vsa vprašanja v igri z vsaj $PERFECT_LEAST vprašanji.",
                    "Погоди ги сите прашања во игра од барем $PERFECT_LEAST прашања.",
                    "Get every question right in a game of $PERFECT_LEAST or more.",
                ),
            ),
            achievement(
                "ach.only_me",
                MOMENTS,
                Count.Times(Moments.ONLY_ME),
                1,
                "person",
                listOf("Само ја", "Samo ja", "Samo ja", "Samo jaz", "Само јас", "Only me"),
                listOf(
                    "Погоди питање које нико други није, кад вас игра бар троје.",
                    "Pogodi pitanje koje nitko drugi nije, kad vas igra barem troje.",
                    "Pogodi pitanje koje niko drugi nije, kad vas igra bar troje.",
                    "Zadeni vprašanje, ki ga nihče drug ni, ko igrate vsaj trije.",
                    "Погоди прашање што никој друг не го погоди, кога играте барем тројца.",
                    "Get a question right that nobody else did, with at least 3 playing.",
                ),
                titled = false,
            ),
            achievement(
                "ach.smart_pass",
                MOMENTS,
                Count.Times(Moments.SMART_PASS),
                1,
                "skip",
                listOf(
                    "Ћутање је злато",
                    "Šutnja je zlato",
                    "Šutnja je zlato",
                    "Molk je zlato",
                    "Молчењето е злато",
                    "Silence is golden",
                ),
                listOf(
                    "Кажи „Не знам“ кад сви остали погреше, а минус је укључен.",
                    "Reci „Ne znam“ kad svi ostali pogriješe, a minus je uključen.",
                    "Reci „Ne znam“ kad svi ostali pogriješe, a minus je uključen.",
                    "Reci „Ne vem“, ko se vsi drugi zmotijo, minus pa je vklopljen.",
                    "Кажи „Не знам“ кога сите други ќе згрешат, а минусот е вклучен.",
                    "Say ‘I don't know’ when everyone else gets it wrong, with the minus on.",
                ),
                titled = false,
            ),
            achievement(
                "ach.oops",
                MOMENTS,
                Count.Times(Moments.OOPS),
                1,
                "oops",
                listOf("Бива и то", "Događa se", "Biva i to", "Zgodi se", "Се случува", "It happens"),
                listOf(
                    "Кад погрешиш, пошаљи „Упс“.",
                    "Kad pogriješiš, pošalji „Ups“.",
                    "Kad pogriješiš, pošalji „Ups“.",
                    "Ko se zmotiš, pošlji „Ups“.",
                    "Кога ќе згрешиш, испрати „Упс“.",
                    "When you get one wrong, send ‘Oops’.",
                ),
                titled = false,
            ),
            achievement(
                "ach.phoenix",
                MOMENTS,
                Count.Times(Moments.PHOENIX),
                1,
                "phoenix",
                listOf("Феникс", "Feniks", "Feniks", "Feniks", "Феникс", "Phoenix"),
                listOf(
                    "Победи после великог заостатка: $BEHIND_IN_5 поена у игри од 5 питања, " +
                        "$BEHIND_IN_20 у игри од 20. Важи кад вас игра бар троје.",
                    "Pobijedi nakon velikog zaostatka: $BEHIND_IN_5 bodova u igri od 5 pitanja, " +
                        "$BEHIND_IN_20 u igri od 20. Vrijedi kad vas igra barem troje.",
                    "Pobijedi nakon velikog zaostatka: $BEHIND_IN_5 bodova u igri od 5 pitanja, " +
                        "$BEHIND_IN_20 u igri od 20. Važi kad vas igra bar troje.",
                    "Zmagaj po velikem zaostanku: $BEHIND_IN_5 točk v igri s 5 vprašanji, " +
                        "$BEHIND_IN_20 v igri z 20. Velja, ko igrate vsaj trije.",
                    "Победи по големо заостанување: $BEHIND_IN_5 поени во игра од 5 прашања, " +
                        "$BEHIND_IN_20 во игра од 20. Важи кога играте барем тројца.",
                    "Win after falling far behind: $BEHIND_IN_5 points in a game of 5 questions, " +
                        "$BEHIND_IN_20 in one of 20. At least 3 must play.",
                ),
            ),
            achievement(
                "ach.fair_play",
                FRIENDS,
                Count.Times(Moments.FAIR_PLAY),
                1,
                "clap",
                listOf("Фер-плеј", "Fair play", "Fer-plej", "Fair play", "Фер-плеј", "Fair play"),
                listOf(
                    "Пошаљи браво или аплауз неком ко је погодио, кад ти ниси.",
                    "Pošalji bravo ili pljesak nekome tko je pogodio, kad ti nisi.",
                    "Pošalji bravo ili aplauz nekome ko je pogodio, kad ti nisi.",
                    "Pošlji bravo ali aplavz nekomu, ki je zadel, ko ti nisi.",
                    "Испрати браво или аплауз на некој што погоди, а ти не.",
                    "Send bravo or applause to someone who got it right when you didn't.",
                ),
                titled = false,
            ),
            achievement(
                "ach.full_house",
                FRIENDS,
                Count.FullHouses,
                1,
                "people",
                listOf("Пуна кућа", "Puna kuća", "Puna kuća", "Polna hiša", "Полна куќа", "Full house"),
                listOf(
                    "Одиграј игру до краја кад вас је бар шесторо.",
                    "Odigraj igru do kraja kad vas je barem šestero.",
                    "Odigraj igru do kraja kad vas je bar šestero.",
                    "Odigraj igro do konca, ko vas je vsaj šest.",
                    "Одиграј игра до крај кога сте барем шестмина.",
                    "Play a game to the end with at least 6 players.",
                ),
                titled = false,
            ),
            achievement(
                "ach.one_more",
                FRIENDS,
                Count.Times(Moments.ONE_MORE),
                1,
                "arrows",
                listOf(
                    "Још само једна",
                    "Još samo jedna",
                    "Još samo jedna",
                    "Samo še ena",
                    "Уште само една",
                    "Just one more",
                ),
                listOf(
                    "Одиграј 5 игара заредом, а да не изађеш из собе.",
                    "Odigraj 5 igara zaredom, a da ne izađeš iz sobe.",
                    "Odigraj 5 igara zaredom, a da ne izađeš iz sobe.",
                    "Odigraj 5 iger zapored brez izhoda iz sobe.",
                    "Одиграј 5 игри по ред без да излезеш од собата.",
                    "Play 5 games in a row without leaving the room.",
                ),
                titled = false,
            ),
            achievement(
                "ach.old_crew",
                FRIENDS,
                Count.BestPartner,
                15,
                "heart",
                listOf("Стара екипа", "Stara ekipa", "Stara ekipa", "Stara ekipa", "Стара екипа", "Old crew"),
                listOf(
                    "Одиграј 15 игара до краја са истим пријатељем.",
                    "Odigraj 15 igara do kraja s istim prijateljem.",
                    "Odigraj 15 igara do kraja sa istim prijateljem.",
                    "Odigraj 15 iger do konca z istim prijateljem.",
                    "Одиграј 15 игри до крај со истиот пријател.",
                    "Play 15 games to the end with the same friend.",
                ),
            ),
            achievement(
                "ach.magnet",
                FRIENDS,
                Count.Partners,
                10,
                "magnet",
                listOf("Магнет", "Magnet", "Magnet", "Magnet", "Магнет", "Magnet"),
                listOf(
                    "Одиграј игре до краја са 10 различитих људи.",
                    "Odigraj igre do kraja s 10 različitih ljudi.",
                    "Odigraj igre do kraja sa 10 različitih ljudi.",
                    "Odigraj igre do konca z 10 različnimi ljudmi.",
                    "Одиграј игри до крај со 10 различни луѓе.",
                    "Play games to the end with 10 different people.",
                ),
            ),
            achievement(
                "ach.host",
                FRIENDS,
                Count.Times(Moments.HOSTED),
                10,
                "crown",
                listOf(
                    "Душа друштва",
                    "Duša društva",
                    "Duša društva",
                    "Duša družbe",
                    "Душа на друштвото",
                    "Life of the party",
                ),
                listOf(
                    "Буди водитељ 10 игара са пријатељима.",
                    "Budi domaćin 10 igara s prijateljima.",
                    "Budi voditelj 10 igara sa prijateljima.",
                    "Bodi gostitelj 10 iger s prijatelji.",
                    "Биди домаќин на 10 игри со пријатели.",
                    "Host 10 games with friends.",
                ),
            ),
            achievement(
                "title.finger",
                OVER_TIME,
                Count.FirstRights,
                25,
                "bolt",
                listOf("Брзи прст", "Brzi prst", "Brzi prst", "Hitri prst", "Брз прст", "Fast finger"),
                listOf(
                    "Погоди пре свих, 25 пута.",
                    "Pogodi prije svih, 25 puta.",
                    "Pogodi prije svih, 25 puta.",
                    "Zadeni pred vsemi, 25-krat.",
                    "Погоди пред сите, 25 пати.",
                    "Get it right before everyone else, 25 times.",
                ),
            ),
            achievement(
                "ach.lone_wolf",
                OVER_TIME,
                Count.Times(Moments.ONLY_ME),
                5,
                "avatar.wolf",
                listOf("Вук самотњак", "Vuk samotnjak", "Vuk samotnjak", "Volk samotar", "Волк самотник", "Lone wolf"),
                listOf(
                    "Погоди 5 питања која нико други није, кад вас игра бар троје.",
                    "Pogodi 5 pitanja koja nitko drugi nije, kad vas igra barem troje.",
                    "Pogodi 5 pitanja koja niko drugi nije, kad vas igra bar troje.",
                    "Zadeni 5 vprašanj, ki jih nihče drug ni, ko igrate vsaj trije.",
                    "Погоди 5 прашања што никој друг не ги погоди, кога играте барем тројца.",
                    "Get 5 questions right that nobody else did, with at least 3 playing.",
                ),
            ),
            achievement(
                "ach.prof",
                OVER_TIME,
                Count.MostInOneTopic,
                50,
                "topic.LANGUAGE",
                listOf("Профа", "Profa", "Profa", "Prof", "Проф", "Prof"),
                listOf(
                    "Погоди 50 питања из исте теме.",
                    "Pogodi 50 pitanja iz iste teme.",
                    "Pogodi 50 pitanja iz iste teme.",
                    "Zadeni 50 vprašanj iz iste teme.",
                    "Погоди 50 прашања од иста тема.",
                    "Get 50 questions right in one topic.",
                ),
            ),
            achievement(
                "title.knowall",
                OVER_TIME,
                Count.TopicsWith(5),
                12,
                "globe",
                listOf("Свезналица", "Sveznalica", "Sveznalica", "Vseved", "Сезнајко", "Know-it-all"),
                listOf(
                    "Погоди по 5 питања из 12 различитих тема.",
                    "Pogodi po 5 pitanja iz 12 različitih tema.",
                    "Pogodi po 5 pitanja iz 12 različitih tema.",
                    "Zadeni po 5 vprašanj iz 12 različnih tem.",
                    "Погоди по 5 прашања од 12 различни теми.",
                    "Get 5 questions right in each of 12 topics.",
                ),
            ),
            achievement(
                "ach.tough_nut",
                OVER_TIME,
                Count.Times(Moments.HARD_RIGHTS),
                25,
                "walnut",
                listOf("Тврд орах", "Tvrd orah", "Tvrd orah", "Trd oreh", "Тврд орев", "Tough nut"),
                listOf(
                    "Погоди 25 питања на тежини Тешко.",
                    "Pogodi 25 pitanja na težini Teško.",
                    "Pogodi 25 pitanja na težini Teško.",
                    "Zadeni 25 vprašanj na težavnosti Težko.",
                    "Погоди 25 прашања на тежина Тешко.",
                    "Get 25 questions right on Hard.",
                ),
            ),
            achievement(
                "title.star",
                OVER_TIME,
                Count.Wins,
                10,
                "topic.CELEBRITIES",
                listOf("Звезда", "Zvijezda", "Zvijezda", "Zvezda", "Ѕвезда", "Star"),
                listOf(
                    "Победи 10 пута.",
                    "Pobijedi 10 puta.",
                    "Pobijedi 10 puta.",
                    "Zmagaj 10-krat.",
                    "Победи 10 пати.",
                    "Win 10 times.",
                ),
            ),
            achievement(
                "title.encyclopedia",
                OVER_TIME,
                Count.RightAnswers,
                300,
                "topic.KNOWLEDGE",
                listOf(
                    "Енциклопедија",
                    "Enciklopedija",
                    "Enciklopedija",
                    "Enciklopedija",
                    "Енциклопедија",
                    "Encyclopedia",
                ),
                listOf(
                    "Погоди 300 питања.",
                    "Pogodi 300 pitanja.",
                    "Pogodi 300 pitanja.",
                    "Zadeni 300 vprašanj.",
                    "Погоди 300 прашања.",
                    "Get 300 questions right.",
                ),
            ),
            achievement(
                "ach.regular",
                OVER_TIME,
                Count.Days,
                10,
                "clock",
                listOf(
                    "Стална муштерија",
                    "Stalna mušterija",
                    "Stalna mušterija",
                    "Stalna stranka",
                    "Редовна муштерија",
                    "Regular",
                ),
                listOf(
                    "Играј у 10 различитих дана. Не мора заредом.",
                    "Igraj u 10 različitih dana. Ne mora zaredom.",
                    "Igraj u 10 različitih dana. Ne mora zaredom.",
                    "Igraj v 10 različnih dneh. Ni treba zapored.",
                    "Играј во 10 различни дена. Не мора по ред.",
                    "Play on 10 different days. They don't have to be in a row.",
                ),
            ),
            achievement(
                "title.bookworm",
                OVER_TIME,
                Count.RightIn("LANGUAGE"),
                100,
                "topic.LANGUAGE",
                listOf("Књишки мољац", "Knjiški moljac", "Knjiški moljac", "Knjižni molj", "Книжен молец", "Bookworm"),
                listOf(
                    "Погоди 100 питања из Језика и књижевности.",
                    "Pogodi 100 pitanja iz Jezika i književnosti.",
                    "Pogodi 100 pitanja iz Jezika i književnosti.",
                    "Zadeni 100 vprašanj iz Jezika in književnosti.",
                    "Погоди 100 прашања од Јазик и книжевност.",
                    "Get 100 questions right in Language & literature.",
                ),
                retired = true,
            ),
            achievement(
                "title.legend",
                OVER_TIME,
                Count.Wins,
                50,
                "trophy",
                listOf("Легенда", "Legenda", "Legenda", "Legenda", "Легенда", "Legend"),
                listOf(
                    "Победи 50 пута.",
                    "Pobijedi 50 puta.",
                    "Pobijedi 50 puta.",
                    "Zmagaj 50-krat.",
                    "Победи 50 пати.",
                    "Win 50 times.",
                ),
                retired = true,
            ),
        )

    private val byId = ALL.associateBy { it.id }

    /** The achievement [id], or null for none. */
    fun of(id: String): Achievement? = byId[id]

    /** The words of the title [id] for a reader of the content language [lang], the nearest there are; none for none. */
    fun titleIn(
        id: String,
        lang: String,
    ): String {
        val names = of(id)?.takeIf { it.titled }?.name ?: return ""
        return ContentLanguages.chain(lang).firstNotNullOfOrNull { names[it] }.orEmpty()
    }

    private fun group(
        id: String,
        vararg names: String,
    ) = Group(id, words(names.toList()))

    private fun achievement(
        id: String,
        group: Group,
        count: Count,
        goal: Int,
        icon: String,
        name: List<String>,
        how: List<String>,
        titled: Boolean = true,
        retired: Boolean = false,
    ) = Achievement(id, group, count, goal, words(name), words(how), icon, titled, retired)

    private fun words(list: List<String>) = LANGUAGES.zip(list).toMap()
}

/** A heading achievements stand under, [names] by content language and English. */
data class Group(
    val id: String,
    val names: Map<String, String>,
)

/**
 * Reaching [goal] of [count] earns the achievement [id], under [group], whose words are [name], its title's when
 * [titled]; [how] says what earns it and [icon] names its picture (`AchievementDto.icon`). A [retired] one is earned
 * no more, and stays with those who have it.
 */
data class Achievement(
    val id: String,
    val group: Group,
    val count: Count,
    val goal: Int,
    val name: Map<String, String>,
    val how: Map<String, String>,
    val icon: String,
    val titled: Boolean = true,
    val retired: Boolean = false,
)

/** What an achievement counts in a player's [Totals]. */
sealed interface Count {
    fun of(totals: Totals): Int

    /** The picture these totals give the achievement, or null for its own. */
    fun icon(totals: Totals): String? = null

    /** Whether it counts [Totals.history], which is read only while an achievement over it is still to earn. */
    val fromHistory: Boolean get() = false

    /** Games won in a room. */
    data object Wins : Count {
        override fun of(totals: Totals) = totals.wins
    }

    /** Right answers, in rooms and solo. */
    data object RightAnswers : Count {
        override fun of(totals: Totals) = totals.rightAnswers
    }

    /** Games with every answer right, of at least [Achievements.PERFECT_LEAST] questions, in rooms and solo. */
    data object PerfectGames : Count {
        override fun of(totals: Totals) = totals.perfectGames
    }

    /** Questions the player was the first to answer right, in games of two or more. */
    data object FirstRights : Count {
        override fun of(totals: Totals) = totals.firstRights
    }

    /** Right answers to questions of [topicId]. */
    data class RightIn(
        val topicId: String,
    ) : Count {
        override fun of(totals: Totals) = totals.rightByTopic[topicId] ?: 0
    }

    /** Topics with at least [right] right answers. */
    data class TopicsWith(
        val right: Int,
    ) : Count {
        override fun of(totals: Totals) = totals.rightByTopic.values.count { it >= right }
    }

    /** The right answers in the topic with the most, whose picture the achievement shows. */
    data object MostInOneTopic : Count {
        override fun of(totals: Totals) = totals.rightByTopic.values.maxOrNull() ?: 0

        override fun icon(totals: Totals) =
            totals.rightByTopic.entries
                .maxWithOrNull(compareBy<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key })
                ?.let { "topic.${it.key}" }
    }

    /** What games added to the count [id] (`Moments`). */
    data class Times(
        val id: String,
    ) : Count {
        override fun of(totals: Totals) = totals.times[id] ?: 0
    }

    /** A count of [Totals.history]. */
    sealed interface HistoryCount : Count {
        override val fromHistory get() = true
    }

    /** Games finished in a room. */
    data object RoomGames : HistoryCount {
        override fun of(totals: Totals) = totals.history.roomGames
    }

    /** Games finished in a room that [FULL_HOUSE] or more started. */
    data object FullHouses : HistoryCount {
        override fun of(totals: Totals) = totals.history.fullHouses
    }

    /** Days a game was finished on, in rooms and solo, by the region's clock. */
    data object Days : HistoryCount {
        override fun of(totals: Totals) = totals.history.days
    }

    /** The most games finished in a room with any one other player, both staying to the end. */
    data object BestPartner : HistoryCount {
        override fun of(totals: Totals) = totals.history.bestPartner
    }

    /** The other players a game in a room was finished with, both staying to the end. */
    data object Partners : HistoryCount {
        override fun of(totals: Totals) = totals.history.partners
    }

    companion object {
        const val FULL_HOUSE = 6
    }
}

/** What a player's games add up to, as far as achievements count them. [rightByTopic] leaves the packs out. */
data class Totals(
    val wins: Int = 0,
    val rightAnswers: Int = 0,
    val perfectGames: Int = 0,
    val firstRights: Int = 0,
    val rightByTopic: Map<String, Int> = emptyMap(),
    val times: Map<String, Int> = emptyMap(),
    val history: History = History(),
)

/** What the games kept say of a player, as the [Count]s that read them count it. */
data class History(
    val roomGames: Int = 0,
    val fullHouses: Int = 0,
    val days: Int = 0,
    val bestPartner: Int = 0,
    val partners: Int = 0,
)
