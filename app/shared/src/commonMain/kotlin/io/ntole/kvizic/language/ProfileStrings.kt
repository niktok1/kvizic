package io.ntole.kvizic.language

/** The profile's words, as [Strings.profile]. */
data class ProfileStrings(
    /** The board's columns: games in a room, and solo runs. */
    val rooms: String,
    val solo: String,
    /** The board's lines: games, the share right, wins, podium finishes and the best score. */
    val games: String,
    val right: String,
    val wins: String,
    val podiums: String,
    val best: String,
    /** A board line's figure in a room and in solo, to a screen reader: `{0}` the figure. */
    val inRooms: String,
    val inSolo: String,
    /** The heading over the slots, and the slots: the animal, the frame, the crown and the title worn. */
    val locker: String,
    val animal: String,
    val frame: String,
    val crown: String,
    val title: String,
    /** The title slot with no title worn. */
    val noTitle: String,
    /** The heading over the achievements, and an earned one to a screen reader. */
    val achievements: String,
    val earned: String,
) {
    internal fun map(transform: (String) -> String): ProfileStrings =
        ProfileStrings(
            rooms = transform(rooms),
            solo = transform(solo),
            games = transform(games),
            right = transform(right),
            wins = transform(wins),
            podiums = transform(podiums),
            best = transform(best),
            inRooms = transform(inRooms),
            inSolo = transform(inSolo),
            locker = transform(locker),
            animal = transform(animal),
            frame = transform(frame),
            crown = transform(crown),
            title = transform(title),
            noTitle = transform(noTitle),
            achievements = transform(achievements),
            earned = transform(earned),
        )
}

internal val SerbianCyrillicProfileStrings: ProfileStrings =
    ProfileStrings(
        rooms = "Собе",
        solo = "Соло",
        games = "Игре",
        right = "Тачно",
        wins = "Победе",
        podiums = "Постоље",
        best = "Рекорд",
        inRooms = "у собама {0}",
        inSolo = "соло {0}",
        locker = "Ормар",
        animal = "Звер",
        frame = "Оквир",
        crown = "Круна",
        title = "Титула",
        noTitle = "Без титуле",
        achievements = "Достигнућа",
        earned = "Освојено",
    )

internal val EnglishProfileStrings: ProfileStrings =
    ProfileStrings(
        rooms = "Rooms",
        solo = "Solo",
        games = "Games",
        right = "Right",
        wins = "Wins",
        podiums = "Podium",
        best = "Best",
        inRooms = "in rooms {0}",
        inSolo = "solo {0}",
        locker = "Locker",
        animal = "Animal",
        frame = "Frame",
        crown = "Crown",
        title = "Title",
        noTitle = "No title",
        achievements = "Achievements",
        earned = "Earned",
    )

internal val CroatianProfileStrings: ProfileStrings =
    ProfileStrings(
        rooms = "Sobe",
        solo = "Solo",
        games = "Igre",
        right = "Točno",
        wins = "Pobjede",
        podiums = "Postolje",
        best = "Rekord",
        inRooms = "u sobama {0}",
        inSolo = "solo {0}",
        locker = "Ormar",
        animal = "Zvijer",
        frame = "Okvir",
        crown = "Kruna",
        title = "Titula",
        noTitle = "Bez titule",
        achievements = "Postignuća",
        earned = "Osvojeno",
    )

internal val BosnianProfileStrings: ProfileStrings =
    CroatianProfileStrings.copy(right = "Tačno", achievements = "Dostignuća")

internal val SlovenianProfileStrings: ProfileStrings =
    ProfileStrings(
        rooms = "Sobe",
        solo = "Solo",
        games = "Igre",
        right = "Pravilno",
        wins = "Zmage",
        podiums = "Stopničke",
        best = "Rekord",
        inRooms = "v sobah {0}",
        inSolo = "solo {0}",
        locker = "Omara",
        animal = "Zver",
        frame = "Okvir",
        crown = "Krona",
        title = "Naziv",
        noTitle = "Brez naziva",
        achievements = "Dosežki",
        earned = "Osvojeno",
    )

internal val MacedonianProfileStrings: ProfileStrings =
    ProfileStrings(
        rooms = "Соби",
        solo = "Соло",
        games = "Игри",
        right = "Точно",
        wins = "Победи",
        podiums = "Подиум",
        best = "Рекорд",
        inRooms = "во соби {0}",
        inSolo = "соло {0}",
        locker = "Плакар",
        animal = "Ѕвер",
        frame = "Рамка",
        crown = "Круна",
        title = "Титула",
        noTitle = "Без титула",
        achievements = "Достигнувања",
        earned = "Освоено",
    )
