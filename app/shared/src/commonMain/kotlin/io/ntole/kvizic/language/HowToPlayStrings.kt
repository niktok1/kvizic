package io.ntole.kvizic.language

/**
 * The words of the How to play cards, a new install's first screen and Settings' way back to them, as
 * [Strings.howToPlay]: made in each language as the rest of [Strings] is, and checked by the same tests. Each card
 * has a title and a line or two; the samples fill the game's own screens the cards show.
 */
data class HowToPlayStrings(
    /** The screen's name, on Settings' button to it. */
    val title: String,
    /** The way to leave the cards unread. */
    val skip: String,
    /** The button to the next card. */
    val next: String,
    /** The last card's button, to Home. */
    val play: String,
    /** The first card, over Home: Quick play, a friend's code or link. */
    val joinTitle: String,
    val joinBody: String,
    /** The second card, over the player's own room: inviting friends, and starting. */
    val roomTitle: String,
    val roomBody: String,
    /** The third card, over a question: read it, then pick in time. */
    val questionTitle: String,
    val questionBody: String,
    /** The fourth card, over a question answered: the others' picks. */
    val picksTitle: String,
    val picksBody: String,
    /** The fifth card, over a reveal: the points, the minus and the board. */
    val pointsTitle: String,
    val pointsBody: String,
    /** The player's name on the cards' screens. */
    val sampleName: String,
    /** The topic of the cards' question. */
    val sampleTopic: String,
    /** The cards' question, and its four answers, the right one first. */
    val sampleQuestion: String,
    val sampleAnswers: List<String>,
) {
    internal fun map(transform: (String) -> String): HowToPlayStrings =
        HowToPlayStrings(
            title = transform(title),
            skip = transform(skip),
            next = transform(next),
            play = transform(play),
            joinTitle = transform(joinTitle),
            joinBody = transform(joinBody),
            roomTitle = transform(roomTitle),
            roomBody = transform(roomBody),
            questionTitle = transform(questionTitle),
            questionBody = transform(questionBody),
            picksTitle = transform(picksTitle),
            picksBody = transform(picksBody),
            pointsTitle = transform(pointsTitle),
            pointsBody = transform(pointsBody),
            sampleName = transform(sampleName),
            sampleTopic = transform(sampleTopic),
            sampleQuestion = transform(sampleQuestion),
            sampleAnswers = sampleAnswers.map(transform),
        )
}

internal val SerbianCyrillicHowToPlayStrings: HowToPlayStrings =
    HowToPlayStrings(
        title = "Како се игра",
        skip = "Прескочи",
        next = "Даље",
        play = "Играј",
        joinTitle = "Уђи у игру",
        joinBody =
            "Брза игра те одмах спаја с другима. Другар ти је послао к\u043E\u0302д? Укуцај га овде. " +
                "Линк само отвори.",
        roomTitle = "Играј са пријатељима",
        roomBody = "Позови их или им пошаљи к\u043E\u0302д одозго. Почни кад хоћеш, можеш и сам.",
        questionTitle = "Исто питање за све",
        questionBody = "Прво прочитај, па бирај док траје време.",
        picksTitle = "Види ко шта бира",
        picksBody = "Кад одабереш, видиш шта су други изабрали.",
        pointsTitle = "Брзо и тачно",
        pointsBody = "Брз тачан одговор носи највише поена, а погрешан их одузима. Табела показује ко води.",
        sampleName = "Брза Лисица",
        sampleTopic = "Наука",
        sampleQuestion = "Која је највећа планета Сунчевог система?",
        sampleAnswers = listOf("Јупитер", "Сатурн", "Марс", "Венера"),
    )

internal val EnglishHowToPlayStrings: HowToPlayStrings =
    HowToPlayStrings(
        title = "How to play",
        skip = "Skip",
        next = "Next",
        play = "Play",
        joinTitle = "Get into a game",
        joinBody =
            "Quick play puts you in a game with others right away. A friend sent you a code? Type it in here. " +
                "A link? Just open it.",
        roomTitle = "Play with friends",
        roomBody = "Invite them, or send them the code up top. Start whenever you like, even on your own.",
        questionTitle = "One question for all",
        questionBody = "Read it first, then pick while the time runs.",
        picksTitle = "See who picks what",
        picksBody = "Once you pick, you see what the others picked.",
        pointsTitle = "Fast and right",
        pointsBody =
            "A fast right answer earns the most points, a wrong one takes some away. The board shows who leads.",
        sampleName = "Quick Fox",
        sampleTopic = "Science",
        sampleQuestion = "Which is the largest planet in the Solar System?",
        sampleAnswers = listOf("Jupiter", "Saturn", "Mars", "Venus"),
    )
