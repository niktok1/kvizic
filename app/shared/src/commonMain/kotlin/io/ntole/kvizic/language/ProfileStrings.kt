package io.ntole.kvizic.language

/** The profile's words, as [Strings.profile]. */
data class ProfileStrings(
    /** The figures: games, the share right, wins, podium finishes and the best score. */
    val games: String,
    val right: String,
    val wins: String,
    val podiums: String,
    val best: String,
    /** What each figure counts, in the bubble a tap on it opens, as a friend would say it. */
    val gamesHow: String,
    val rightHow: String,
    val winsHow: String,
    val podiumsHow: String,
    val bestHow: String,
    /** The headings over the players they play with most and over their best topics. */
    val mates: String,
    val topics: String,
    /** What the players they play with most are, in the bubble a tap on its heading opens. */
    val matesHow: String,
    /** The heading over the slots, and the slots: the avatar, the frame, the crown and the title worn. */
    val locker: String,
    val avatar: String,
    val frame: String,
    val crown: String,
    val title: String,
    /** The title slot with no title worn. */
    val noTitle: String,
    /** The title slot's bubble before any title is earned. */
    val titlesFrom: String,
    /** The heading over the achievements, and an earned one, to a screen reader. */
    val achievements: String,
    val earned: String,
) {
    internal fun map(transform: (String) -> String): ProfileStrings =
        ProfileStrings(
            games = transform(games),
            right = transform(right),
            wins = transform(wins),
            podiums = transform(podiums),
            best = transform(best),
            gamesHow = transform(gamesHow),
            rightHow = transform(rightHow),
            winsHow = transform(winsHow),
            podiumsHow = transform(podiumsHow),
            bestHow = transform(bestHow),
            mates = transform(mates),
            topics = transform(topics),
            matesHow = transform(matesHow),
            locker = transform(locker),
            avatar = transform(avatar),
            frame = transform(frame),
            crown = transform(crown),
            title = transform(title),
            noTitle = transform(noTitle),
            titlesFrom = transform(titlesFrom),
            achievements = transform(achievements),
            earned = transform(earned),
        )
}

internal val SerbianCyrillicProfileStrings: ProfileStrings =
    ProfileStrings(
        games = "Игре",
        right = "Тачно",
        wins = "Победе",
        podiums = "Постоље",
        best = "Рекорд",
        gamesHow = "Све твоје игре са пријатељима. И оне које напустиш пре краја.",
        rightHow = "Колико често погодиш у играма са пријатељима. „Не знам“ се не рачуна.",
        winsHow = "Колико пута си био први. Нерешено се не рачуна.",
        podiumsHow = "Колико пута си био међу прва три. Не рачуна се кад до краја останеш сам.",
        bestHow = "Твој најбољи резултат у једној игри са пријатељима.",
        mates = "Друштво",
        topics = "Теме",
        matesHow = "Другари с којима си највише играо. Рачунају се игре које сте обоје одиграли до краја.",
        locker = "Ормар",
        avatar = "Аватар",
        frame = "Оквир",
        crown = "Круна",
        title = "Титула",
        noTitle = "Без титуле",
        titlesFrom = "Титулу добијаш уз нека достигнућа. Кад је освојиш, стави је овде.",
        achievements = "Достигнућа",
        earned = "Освојено",
    )

internal val EnglishProfileStrings: ProfileStrings =
    ProfileStrings(
        games = "Games",
        right = "Right",
        wins = "Wins",
        podiums = "Podium",
        best = "Best",
        gamesHow = "All your games with friends. Even the ones you leave early.",
        rightHow = "How often you get it right in games with friends. \"I don't know\" doesn't count.",
        winsHow = "How many times you came first. Ties don't count.",
        podiumsHow = "How many times you made the top three. It doesn't count if you're the only one left at the end.",
        bestHow = "Your best score in a single game with friends.",
        mates = "Crew",
        topics = "Topics",
        matesHow = "The friends you've played with most. Only games you both played to the end count.",
        locker = "Locker",
        avatar = "Avatar",
        frame = "Frame",
        crown = "Crown",
        title = "Title",
        noTitle = "No title",
        titlesFrom = "Some achievements come with a title. Once you get one, wear it here.",
        achievements = "Achievements",
        earned = "Earned",
    )

internal val CroatianProfileStrings: ProfileStrings =
    ProfileStrings(
        games = "Igre",
        right = "Točno",
        wins = "Pobjede",
        podiums = "Postolje",
        best = "Rekord",
        gamesHow = "Sve tvoje igre s prijateljima. I one koje napustiš prije kraja.",
        rightHow = "Koliko često pogodiš u igrama s prijateljima. „Ne znam“ se ne računa.",
        winsHow = "Koliko si puta bio prvi. Neriješeno se ne računa.",
        podiumsHow = "Koliko si puta bio među prva tri. Ne računa se kad do kraja ostaneš sam.",
        bestHow = "Tvoj najbolji rezultat u jednoj igri s prijateljima.",
        mates = "Društvo",
        topics = "Teme",
        matesHow = "Prijatelji s kojima si najviše igrao. Računaju se igre koje ste oboje odigrali do kraja.",
        locker = "Ormar",
        avatar = "Avatar",
        frame = "Okvir",
        crown = "Kruna",
        title = "Titula",
        noTitle = "Bez titule",
        titlesFrom = "Titulu dobivaš uz neka postignuća. Kad je osvojiš, stavi je ovdje.",
        achievements = "Postignuća",
        earned = "Osvojeno",
    )

internal val BosnianProfileStrings: ProfileStrings =
    CroatianProfileStrings.copy(
        right = "Tačno",
        gamesHow = "Sve tvoje igre sa prijateljima. I one koje napustiš prije kraja.",
        rightHow = "Koliko često pogodiš u igrama sa prijateljima. „Ne znam“ se ne računa.",
        winsHow = "Koliko puta si bio prvi. Neriješeno se ne računa.",
        podiumsHow = "Koliko puta si bio među prva tri. Ne računa se kad do kraja ostaneš sam.",
        bestHow = "Tvoj najbolji rezultat u jednoj igri sa prijateljima.",
        titlesFrom = "Titulu dobiješ uz neka dostignuća. Kad je osvojiš, stavi je ovdje.",
        matesHow = "Drugari s kojima si najviše igrao. Računaju se igre koje ste oboje odigrali do kraja.",
        achievements = "Dostignuća",
    )

internal val SlovenianProfileStrings: ProfileStrings =
    ProfileStrings(
        games = "Igre",
        right = "Pravilno",
        wins = "Zmage",
        podiums = "Stopničke",
        best = "Rekord",
        gamesHow = "Vse tvoje igre s prijatelji. Tudi tiste, ki jih zapustiš pred koncem.",
        rightHow = "Kako pogosto zadeneš v igrah s prijatelji. „Ne vem“ se ne šteje.",
        winsHow = "Kolikokrat si bil prvi. Neodločeno se ne šteje.",
        podiumsHow = "Kolikokrat si bil med prvimi tremi. Ne šteje, če do konca ostaneš sam.",
        bestHow = "Tvoj najboljši rezultat v eni igri s prijatelji.",
        mates = "Družba",
        topics = "Teme",
        matesHow = "Prijatelji, s katerimi si največ igral. Štejejo igre, ki sta jih oba odigrala do konca.",
        locker = "Omara",
        avatar = "Avatar",
        frame = "Okvir",
        crown = "Krona",
        title = "Naziv",
        noTitle = "Brez naziva",
        titlesFrom = "Nekateri dosežki prinesejo tudi naziv. Ko ga dobiš, si ga nadeni tukaj.",
        achievements = "Dosežki",
        earned = "Osvojeno",
    )

internal val MacedonianProfileStrings: ProfileStrings =
    ProfileStrings(
        games = "Игри",
        right = "Точно",
        wins = "Победи",
        podiums = "Подиум",
        best = "Рекорд",
        gamesHow = "Сите твои игри со пријатели. И оние што ги напушташ пред крајот.",
        rightHow = "Колку често погодуваш во игрите со пријатели. „Не знам“ не се брои.",
        winsHow = "Колку пати си бил прв. Нерешено не се брои.",
        podiumsHow = "Колку пати си бил меѓу првите три. Не се брои кога до крај ќе останеш сам.",
        bestHow = "Твојот најдобар резултат во една игра со пријатели.",
        mates = "Друштво",
        topics = "Теми",
        matesHow = "Другарите со кои најмногу си играл. Се бројат игрите што двајцата сте ги одиграле до крај.",
        locker = "Плакар",
        avatar = "Аватар",
        frame = "Рамка",
        crown = "Круна",
        title = "Титула",
        noTitle = "Без титула",
        titlesFrom = "Титула добиваш со некои достигнувања. Кога ќе ја освоиш, стави ја тука.",
        achievements = "Достигнувања",
        earned = "Освоено",
    )
