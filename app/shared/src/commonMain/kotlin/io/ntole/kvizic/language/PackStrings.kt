package io.ntole.kvizic.language

/**
 * The words of the packs of questions in the topic picker, as [Strings.packs]: the name they are listed under, the
 * line under them that more are coming, and the button that puts the card selling one away.
 */
data class PackStrings(
    val packs: String,
    val comingSoon: String,
    val later: String,
) {
    internal fun map(transform: (String) -> String): PackStrings =
        PackStrings(packs = transform(packs), comingSoon = transform(comingSoon), later = transform(later))
}

internal val SerbianCyrillicPackStrings: PackStrings =
    PackStrings(packs = "Пакети", comingSoon = "Ускоро још пакета.", later = "Касније")

internal val CroatianPackStrings: PackStrings =
    PackStrings(packs = "Paketi", comingSoon = "Uskoro još paketa.", later = "Kasnije")

internal val BosnianPackStrings: PackStrings =
    PackStrings(packs = "Paketi", comingSoon = "Uskoro još paketa.", later = "Kasnije")

internal val SlovenianPackStrings: PackStrings =
    PackStrings(packs = "Paketi", comingSoon = "Kmalu še več paketov.", later = "Kasneje")

internal val MacedonianPackStrings: PackStrings =
    PackStrings(packs = "Пакети", comingSoon = "Наскоро уште пакети.", later = "Подоцна")

internal val EnglishPackStrings: PackStrings =
    PackStrings(packs = "Packs", comingSoon = "More packs coming soon.", later = "Later")
