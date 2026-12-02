package io.ntole.kvizic.server.shop

import io.ntole.kvizic.core.player.Avatars
import io.ntole.kvizic.core.player.ShopItemDto
import io.ntole.kvizic.core.player.ShopItemKind

/**
 * What the shop sells, in the order it shows them: frames and host crowns, everyday things friends know, most in
 * pairs that go together, and the wild animals, every item of a kind at one price, so nothing worn shows who played
 * more, all drawn by the client, which hides an item it has no drawing for, so a new one goes on sale once a release
 * draws it; and the packs of questions, sold in the topic picker. `SHOP_PRICES` sets any price on a server
 * ([priced]).
 */
object Shop {
    private val FRAMES =
        listOf("spring", "swimring", "autumn", "scarf", "lights", "donut", "doily", "lily") +
            listOf("record", "crayons", "peppers", "honeycomb")
    private val CROWNS =
        listOf("daisies", "hat", "mushroom", "beanie", "party", "dzezva", "cards", "nest") +
            listOf("paper", "chef", "honey")

    /**
     * The packs of questions, each the id of the topic its questions are filed under, at about 1.5 coins for each
     * question it is written to hold. A room asks a pack's questions only when its host owns the pack and picks it.
     */
    val PACKS: Map<String, Int> = mapOf("PACK_FRIENDS" to 450)

    /**
     * What each of the [PACKS] holds, in a sentence a buyer reads before buying, by tag: every content language
     * and English, as a topic's names are.
     */
    val PACK_WORDS: Map<String, Map<String, String>> =
        mapOf(
            "PACK_FRIENDS" to
                mapOf(
                    "sr-Cyrl" to
                        "Рос, Рејчел, Моника, Чендлер, Џои и Фиби кроз свих десет сезона: ликови, везе, чувене " +
                        "сцене и реченице, гости и глумци.",
                    "hr" to
                        "Ross, Rachel, Monica, Chandler, Joey i Phoebe kroz svih deset sezona: likovi, veze, poznate " +
                        "scene i rečenice, gosti i glumci.",
                    "bs" to
                        "Ross, Rachel, Monica, Chandler, Joey i Phoebe kroz svih deset sezona: likovi, veze, poznate " +
                        "scene i rečenice, gosti i glumci.",
                    "sl" to
                        "Ross, Rachel, Monica, Chandler, Joey in Phoebe skozi vseh deset sezon: liki, pari, slavni " +
                        "prizori in replike, gostje in igralci.",
                    "mk" to
                        "Рос, Рејчел, Моника, Чендлер, Џои и Фиби низ сите десет сезони: ликовите, врските, " +
                        "познатите сцени и реплики, гостите и актерите.",
                    "en" to
                        "Ross, Rachel, Monica, Chandler, Joey and Phoebe across all ten seasons: the characters, the " +
                        "couples, famous scenes and lines, guest stars and the cast.",
                ),
        )

    val ITEMS: List<ShopItemDto> =
        FRAMES.map { ShopItemDto("frame.$it", ShopItemKind.FRAME, 200) } +
            CROWNS.map { ShopItemDto("crown.$it", ShopItemKind.CROWN, 150) } +
            Avatars.SHOP.map { ShopItemDto(it, ShopItemKind.AVATAR, 400) } +
            PACKS.map { (id, price) -> ShopItemDto(id, ShopItemKind.PACK, price) }

    private val byId = ITEMS.associateBy { it.id }

    /** The item [id], or null for one the shop does not sell. */
    fun item(id: String): ShopItemDto? = byId[id]

    /** [ITEMS] with [prices] in place of their own, by id. An id the shop does not sell fails at boot. */
    fun priced(prices: Map<String, Int>): List<ShopItemDto> {
        val unknown = prices.keys - ITEMS.map { it.id }.toSet()
        require(unknown.isEmpty()) { "SHOP_PRICES names what the shop does not sell: $unknown" }
        return ITEMS.map { item -> prices[item.id]?.let { item.copy(price = it) } ?: item }
    }
}
