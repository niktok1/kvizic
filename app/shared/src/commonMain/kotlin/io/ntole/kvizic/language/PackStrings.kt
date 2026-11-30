package io.ntole.kvizic.language

/**
 * The words of the packs of questions in the topic picker, as [Strings.packs]: the name they are listed under,
 * what the card that sells one says, and its button that puts the card away.
 */
data class PackStrings(
    val packs: String,
    /** Why to buy a pack: the host's packs are the whole room's. */
    val forRoom: String,
    val later: String,
) {
    internal fun map(transform: (String) -> String): PackStrings =
        PackStrings(packs = transform(packs), forRoom = transform(forRoom), later = transform(later))
}

internal val SerbianCyrillicPackStrings: PackStrings =
    PackStrings(packs = "Пакети", forRoom = "Сви у твојој соби га играју.", later = "Касније")

internal val CroatianPackStrings: PackStrings =
    PackStrings(packs = "Paketi", forRoom = "Svi u tvojoj sobi ga igraju.", later = "Kasnije")

internal val BosnianPackStrings: PackStrings =
    PackStrings(packs = "Paketi", forRoom = "Svi u tvojoj sobi ga igraju.", later = "Kasnije")

internal val SlovenianPackStrings: PackStrings =
    PackStrings(packs = "Paketi", forRoom = "Vsi v tvoji sobi ga igrajo.", later = "Kasneje")

internal val MacedonianPackStrings: PackStrings =
    PackStrings(packs = "Пакети", forRoom = "Сите во твојата соба го играат.", later = "Подоцна")

internal val EnglishPackStrings: PackStrings =
    PackStrings(packs = "Packs", forRoom = "Everyone in your room plays it.", later = "Later")
