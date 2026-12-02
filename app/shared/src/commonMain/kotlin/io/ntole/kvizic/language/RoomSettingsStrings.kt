package io.ntole.kvizic.language

/**
 * The words of a room's settings tiles, as [Strings.roomSettings]: the name of the one the game's words have no
 * short name for and what each tile's bubble says. `{0}` is the value in the game's own words (`10 питања`,
 * `15 с`, `8`).
 */
data class RoomSettingsStrings(
    /** The name of the tile that says who may come into the room. */
    val entry: String,
    val questionsSaid: String,
    val timeSaid: String,
    val veryEasySaid: String,
    val easySaid: String,
    val mediumSaid: String,
    val hardSaid: String,
    val playersSaid: String,
    val publicSaid: String,
    val privateSaid: String,
    val penaltyOnSaid: String,
    val penaltyOffSaid: String,
    /** What a screen reader says of a step key's halves, after the setting's name. */
    val less: String,
    val more: String,
    /** Over a solo run's best score at the level picked. */
    val record: String,
) {
    internal fun map(transform: (String) -> String): RoomSettingsStrings =
        RoomSettingsStrings(
            entry = transform(entry),
            questionsSaid = transform(questionsSaid),
            timeSaid = transform(timeSaid),
            veryEasySaid = transform(veryEasySaid),
            easySaid = transform(easySaid),
            mediumSaid = transform(mediumSaid),
            hardSaid = transform(hardSaid),
            playersSaid = transform(playersSaid),
            publicSaid = transform(publicSaid),
            privateSaid = transform(privateSaid),
            penaltyOnSaid = transform(penaltyOnSaid),
            penaltyOffSaid = transform(penaltyOffSaid),
            less = transform(less),
            more = transform(more),
            record = transform(record),
        )
}

internal val SerbianCyrillicRoomSettingsStrings: RoomSettingsStrings =
    RoomSettingsStrings(
        entry = "Улаз",
        questionsSaid = "Одговараш на {0}",
        timeSaid = "Имаш {0} за свако питање",
        veryEasySaid = "Питања која скоро свако зна",
        easySaid = "Углавном лака, понеко теже",
        mediumSaid = "Ни лако ни тешко",
        hardSaid = "Углавном тешка, понеко лакше",
        playersSaid = "У собу стаје до {0} играча",
        publicSaid = "Свако може да нађе собу и уђе",
        privateSaid = "Уђу само они којима даш к\u043E\u0302д",
        penaltyOnSaid = "Ако погрешиш, губиш поене",
        penaltyOffSaid = "Ако погрешиш, ништа не губиш",
        less = "мање",
        more = "више",
        record = "Рекорд",
    )

internal val EnglishRoomSettingsStrings: RoomSettingsStrings =
    RoomSettingsStrings(
        entry = "Entry",
        questionsSaid = "You answer {0}",
        timeSaid = "You have {0} for each question",
        veryEasySaid = "Questions almost everyone knows",
        easySaid = "Mostly easy, a few harder",
        mediumSaid = "Not too easy, not too hard",
        hardSaid = "Mostly hard, a few easier",
        playersSaid = "Room for up to {0} players",
        publicSaid = "Anyone can find the room and join",
        privateSaid = "Only those you give the code can join",
        penaltyOnSaid = "Get it wrong and you lose points",
        penaltyOffSaid = "Get it wrong and you lose nothing",
        less = "less",
        more = "more",
        record = "Best",
    )

internal val CroatianRoomSettingsStrings: RoomSettingsStrings =
    RoomSettingsStrings(
        entry = "Ulaz",
        questionsSaid = "Odgovaraš na {0}",
        timeSaid = "Imaš {0} za svako pitanje",
        veryEasySaid = "Pitanja koja gotovo svatko zna",
        easySaid = "Uglavnom laka, poneko teže",
        mediumSaid = "Ni lako ni teško",
        hardSaid = "Uglavnom teška, poneko lakše",
        playersSaid = "U sobu stane do {0} igrača",
        publicSaid = "Svatko može pronaći sobu i ući",
        privateSaid = "Uđu samo oni kojima daš ko\u0302d",
        penaltyOnSaid = "Ako pogriješiš, gubiš bodove",
        penaltyOffSaid = "Ako pogriješiš, ništa ne gubiš",
        less = "manje",
        more = "više",
        record = "Rekord",
    )

internal val BosnianRoomSettingsStrings: RoomSettingsStrings =
    RoomSettingsStrings(
        entry = "Ulaz",
        questionsSaid = "Odgovaraš na {0}",
        timeSaid = "Imaš {0} za svako pitanje",
        veryEasySaid = "Pitanja koja skoro svako zna",
        easySaid = "Uglavnom laka, poneko teže",
        mediumSaid = "Ni lako ni teško",
        hardSaid = "Uglavnom teška, poneko lakše",
        playersSaid = "U sobu stane do {0} igrača",
        publicSaid = "Svako može naći sobu i ući",
        privateSaid = "Uđu samo oni kojima daš ko\u0302d",
        penaltyOnSaid = "Ako pogriješiš, gubiš bodove",
        penaltyOffSaid = "Ako pogriješiš, ništa ne gubiš",
        less = "manje",
        more = "više",
        record = "Rekord",
    )

internal val SlovenianRoomSettingsStrings: RoomSettingsStrings =
    RoomSettingsStrings(
        entry = "Vstop",
        questionsSaid = "Odgovarjaš na {0}",
        timeSaid = "Imaš {0} za vsako vprašanje",
        veryEasySaid = "Vprašanja, ki jih ve skoraj vsak",
        easySaid = "Večinoma lahka, nekaj težjih",
        mediumSaid = "Ne prelahko, ne pretežko",
        hardSaid = "Večinoma težka, nekaj lažjih",
        playersSaid = "V sobo lahko pride do {0} igralcev",
        publicSaid = "Vsak lahko najde sobo in vstopi",
        privateSaid = "Vstopijo samo tisti, ki jim daš kodo",
        penaltyOnSaid = "Če se zmotiš, izgubiš točke",
        penaltyOffSaid = "Če se zmotiš, ne izgubiš nič",
        less = "manj",
        more = "več",
        record = "Rekord",
    )

internal val MacedonianRoomSettingsStrings: RoomSettingsStrings =
    RoomSettingsStrings(
        entry = "Влез",
        questionsSaid = "Одговараш на {0}",
        timeSaid = "Имаш {0} за секое прашање",
        veryEasySaid = "Прашања што речиси секој ги знае",
        easySaid = "Главно лесни, по некое потешко",
        mediumSaid = "Ни лесно ни тешко",
        hardSaid = "Главно тешки, по некое полесно",
        playersSaid = "Во собата собира до {0} играчи",
        publicSaid = "Секој може да ја најде собата и да влезе",
        privateSaid = "Влегуваат само тие на кои ќе им го дадеш кодот",
        penaltyOnSaid = "Ако згрешиш, губиш поени",
        penaltyOffSaid = "Ако згрешиш, ништо не губиш",
        less = "помалку",
        more = "повеќе",
        record = "Рекорд",
    )
