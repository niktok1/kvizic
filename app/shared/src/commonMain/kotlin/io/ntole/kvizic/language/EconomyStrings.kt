package io.ntole.kvizic.language

import io.ntole.kvizic.design.avatar.AvatarArt

/**
 * The words of the coins and the shop, as [Strings.economy]: made in each language as the rest of [Strings] is,
 * and checked by the same tests. A coin is a ducat, never "points", which are a game's score.
 */
data class EconomyStrings(
    /** The shop: its screen's title, and Home's way there to a screen reader. */
    val shop: String,
    /** A number of coins. */
    val coins: Plural,
    /** How coins are earned, said when the player is short of a price: true whatever a game pays. */
    val howToEarn: String,
    /** The shop's tabs: avatars, frames and host crowns. */
    val frames: String,
    val crowns: String,
    val avatars: String,
    /** The button that buys and the one that does not, the question asked before a buy, and the switch to wear it now. */
    val buy: String,
    val cancel: String,
    val buying: String,
    val wearNow: String,
    /** The way to the locker, the line said once an item is bought, and the one for a tab the player has all of. */
    val toLocker: String,
    val bought: String,
    val soldOut: String,
    /** For a price the player cannot pay yet: how many coins they still need, `{0}`. */
    val missing: String,
    /** The plain frame and the plain crown, which everybody has. */
    val plainFrame: String,
    val plainCrown: String,
    /** Each frame and each crown the shop sells, as `FrameArt.DRAWN` and `CrownArt.DRAWN`. */
    val frameNames: List<String>,
    val crownNames: List<String>,
    /** Each animal the shop sells, as `AvatarArt.SHOP`. */
    val animalNames: List<String>,
) {
    /** These strings with [transform] applied to every one of them, as [Strings.map] asks. */
    internal fun map(transform: (String) -> String): EconomyStrings =
        EconomyStrings(
            shop = transform(shop),
            coins = coins.map(transform),
            howToEarn = transform(howToEarn),
            frames = transform(frames),
            crowns = transform(crowns),
            avatars = transform(avatars),
            buy = transform(buy),
            cancel = transform(cancel),
            buying = transform(buying),
            wearNow = transform(wearNow),
            toLocker = transform(toLocker),
            bought = transform(bought),
            soldOut = transform(soldOut),
            missing = transform(missing),
            plainFrame = transform(plainFrame),
            plainCrown = transform(plainCrown),
            frameNames = frameNames.map(transform),
            crownNames = crownNames.map(transform),
            animalNames = animalNames.map(transform),
        )
}

/** The name of the avatar [id], free or the shop's, to a screen reader: the id itself for one this build cannot name. */
internal fun Strings.avatarName(id: String): String =
    if (id in AvatarArt.SHOP) {
        economy.animalNames.getOrNull(AvatarArt.SHOP.indexOf(id))
    } else {
        game.avatarNames.getOrNull(AvatarArt.DRAWN.indexOf(id))
    } ?: id

/** The source text, written by hand. */
internal val SerbianCyrillicEconomyStrings: EconomyStrings =
    EconomyStrings(
        shop = "Дућан",
        coins = Plural(one = "{0} дукат", two = "{0} дуката", few = "{0} дуката", many = "{0} дуката"),
        howToEarn = "Дукате добијаш у играма са пријатељима кад останеш до краја. Победник добија највише.",
        frames = "Оквири",
        crowns = "Круне",
        avatars = "Аватари",
        buy = "Купи",
        cancel = "Одустани",
        buying = "Купујеш ово?",
        wearNow = "Стави одмах",
        toLocker = "Иди у Ормар",
        bought = "Твоје је! Шта носиш бираш у Ормару, на профилу.",
        soldOut = "Све ово већ имаш!",
        missing = "Треба ти још {0}",
        plainFrame = "Обичан",
        plainCrown = "Обична",
        frameNames =
            listOf("Пролеће", "Шлауф", "Јесен", "Шал", "Лампице", "Крофна", "Миље", "Локвањ") +
                listOf("Плоча", "Бојице", "Паприке", "Саће"),
        crownNames =
            listOf("Венчић", "Шешир", "Печурка", "Капа", "Журка", "Џезва", "Карте", "Гнездо") +
                listOf("Новине", "Кувар", "Мед"),
        animalNames =
            listOf("Орао", "Пантер", "Крокодил", "Ајкула", "Тигар", "Лав") +
                listOf("Слон", "Носорог", "Горила", "Бели медвед"),
    )

internal val CroatianEconomyStrings: EconomyStrings =
    EconomyStrings(
        shop = "Dućan",
        coins = Plural(one = "{0} dukat", two = "{0} dukata", few = "{0} dukata", many = "{0} dukata"),
        howToEarn = "Dukate dobivaš u igrama s prijateljima kad ostaneš do kraja. Pobjednik dobiva najviše.",
        frames = "Okviri",
        crowns = "Krune",
        avatars = "Avatari",
        buy = "Kupi",
        cancel = "Odustani",
        buying = "Kupuješ ovo?",
        wearNow = "Stavi odmah",
        toLocker = "Idi u Ormar",
        bought = "Tvoje je! Što nosiš biraš u Ormaru, na profilu.",
        soldOut = "Sve ovo već imaš!",
        missing = "Treba ti još {0}",
        plainFrame = "Običan",
        plainCrown = "Obična",
        frameNames =
            listOf("Proljeće", "Šlauf", "Jesen", "Šal", "Lampice", "Krafna", "Milje", "Lopoč") +
                listOf("Ploča", "Bojice", "Paprike", "Saće"),
        crownNames =
            listOf("Vjenčić", "Šešir", "Gljiva", "Kapa", "Tulum", "Džezva", "Karte", "Gnijezdo") +
                listOf("Novine", "Kuhar", "Med"),
        animalNames =
            listOf("Orao", "Pantera", "Krokodil", "Morski pas", "Tigar", "Lav") +
                listOf("Slon", "Nosorog", "Gorila", "Bijeli medvjed"),
    )

internal val BosnianEconomyStrings: EconomyStrings =
    EconomyStrings(
        shop = "Dućan",
        coins = Plural(one = "{0} dukat", two = "{0} dukata", few = "{0} dukata", many = "{0} dukata"),
        howToEarn = "Dukate dobijaš u igrama s prijateljima kad ostaneš do kraja. Pobjednik dobija najviše.",
        frames = "Okviri",
        crowns = "Krune",
        avatars = "Avatari",
        buy = "Kupi",
        cancel = "Odustani",
        buying = "Kupuješ ovo?",
        wearNow = "Stavi odmah",
        toLocker = "Idi u Ormar",
        bought = "Tvoje je! Šta nosiš biraš u Ormaru, na profilu.",
        soldOut = "Sve ovo već imaš!",
        missing = "Treba ti još {0}",
        plainFrame = "Običan",
        plainCrown = "Obična",
        frameNames =
            listOf("Proljeće", "Šlauf", "Jesen", "Šal", "Lampice", "Krofna", "Milje", "Lokvanj") +
                listOf("Ploča", "Bojice", "Paprike", "Saće"),
        crownNames =
            listOf("Vjenčić", "Šešir", "Pečurka", "Kapa", "Žurka", "Džezva", "Karte", "Gnijezdo") +
                listOf("Novine", "Kuhar", "Med"),
        animalNames =
            listOf("Orao", "Panter", "Krokodil", "Ajkula", "Tigar", "Lav") +
                listOf("Slon", "Nosorog", "Gorila", "Bijeli medvjed"),
    )

internal val SlovenianEconomyStrings: EconomyStrings =
    EconomyStrings(
        shop = "Trgovina",
        coins = Plural(one = "{0} cekin", two = "{0} cekina", few = "{0} cekini", many = "{0} cekinov"),
        howToEarn = "Cekine dobiš v igrah s prijatelji, če ostaneš do konca. Zmagovalec dobi največ.",
        frames = "Okvirji",
        crowns = "Krone",
        avatars = "Avatarji",
        buy = "Kupi",
        cancel = "Prekliči",
        buying = "Kupiš to?",
        wearNow = "Nadeni takoj",
        toLocker = "Pojdi v Omaro",
        bought = "Tvoje je! Kaj nosiš, izbereš v Omari na profilu.",
        soldOut = "Vse to že imaš!",
        missing = "Rabiš še {0}",
        plainFrame = "Navaden",
        plainCrown = "Navadna",
        frameNames =
            listOf("Pomlad", "Rešilec", "Jesen", "Šal", "Lučke", "Krof", "Prtiček", "Lokvanj") +
                listOf("Plošča", "Barvice", "Paprike", "Satovje"),
        crownNames =
            listOf("Venček", "Klobuk", "Goba", "Kapa", "Zabava", "Džezva", "Karte", "Gnezdo") +
                listOf("Časopis", "Kuhar", "Med"),
        animalNames =
            listOf("Orel", "Panter", "Krokodil", "Morski pes", "Tiger", "Lev") +
                listOf("Slon", "Nosorog", "Gorila", "Beli medved"),
    )

internal val MacedonianEconomyStrings: EconomyStrings =
    EconomyStrings(
        shop = "Дуќан",
        coins = Plural(one = "{0} дукат", two = "{0} дукати", few = "{0} дукати", many = "{0} дукати"),
        howToEarn = "Дукати добиваш во игри со пријатели кога ќе останеш до крај. Победникот добива најмногу.",
        frames = "Рамки",
        crowns = "Круни",
        avatars = "Аватари",
        buy = "Купи",
        cancel = "Откажи",
        buying = "Го купуваш ова?",
        wearNow = "Стави веднаш",
        toLocker = "Оди во Плакар",
        bought = "Твое е! Што носиш избираш во Плакарот, на профилот.",
        soldOut = "Сè ова веќе го имаш!",
        missing = "Ти треба уште {0}",
        plainFrame = "Обична",
        plainCrown = "Обична",
        frameNames =
            listOf("Пролет", "Шлауф", "Есен", "Шал", "Светилки", "Крофна", "Миље", "Локвањ") +
                listOf("Плоча", "Боици", "Пиперки", "Саќе"),
        crownNames =
            listOf("Венче", "Шешир", "Печурка", "Капа", "Журка", "Џезве", "Карти", "Гнездо") +
                listOf("Весник", "Готвач", "Мед"),
        animalNames =
            listOf("Орел", "Пантер", "Крокодил", "Ајкула", "Тигар", "Лав") +
                listOf("Слон", "Носорог", "Горила", "Бела мечка"),
    )

internal val EnglishEconomyStrings: EconomyStrings =
    EconomyStrings(
        shop = "Shop",
        coins = Plural(one = "{0} ducat", two = "{0} ducats", few = "{0} ducats", many = "{0} ducats"),
        howToEarn = "You get ducats in games with friends when you stay to the end. The winner gets the most.",
        frames = "Frames",
        crowns = "Crowns",
        avatars = "Avatars",
        buy = "Buy",
        cancel = "Cancel",
        buying = "Buying this?",
        wearNow = "Put it on now",
        toLocker = "Go to the Locker",
        bought = "It's yours! Pick what you wear in the Locker, on your profile.",
        soldOut = "You already have all of these!",
        missing = "You need {0} more",
        plainFrame = "Plain",
        plainCrown = "Plain",
        frameNames =
            listOf("Spring", "Swim ring", "Autumn", "Scarf", "Fairy lights", "Doughnut", "Doily", "Water lily") +
                listOf("Record", "Crayons", "Peppers", "Honeycomb"),
        crownNames =
            listOf("Daisy chain", "Straw hat", "Mushroom", "Beanie", "Party hat", "Coffee pot", "Cards", "Nest") +
                listOf("Paper hat", "Chef's hat", "Honey jar"),
        animalNames =
            listOf("Eagle", "Panther", "Crocodile", "Shark", "Tiger", "Lion") +
                listOf("Elephant", "Rhino", "Gorilla", "Polar bear"),
    )
