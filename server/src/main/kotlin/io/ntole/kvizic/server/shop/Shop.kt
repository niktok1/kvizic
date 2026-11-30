package io.ntole.kvizic.server.shop

import io.ntole.kvizic.core.player.Avatars
import io.ntole.kvizic.core.player.ShopItemDto
import io.ntole.kvizic.core.player.ShopItemKind

/**
 * What the shop sells, in the order it shows them: frames and host crowns, each a ladder from iron to diamond,
 * and the predators, all drawn by the client, which hides an item it has no drawing for, so a new one goes on
 * sale once a release draws it; and the packs of questions, sold in the topic picker. `SHOP_PRICES` sets any
 * price on a server ([priced]).
 */
object Shop {
    private val TIERS = listOf("iron", "bronze", "silver", "gold", "platinum", "diamond")

    /**
     * The packs of questions, each the id of the topic its questions are filed under, at about 1.5 coins for each
     * question it is written to hold. A room asks a pack's questions only when its host owns the pack and picks it.
     */
    val PACKS: Map<String, Int> = mapOf("PACK_FRIENDS" to 450)

    val ITEMS: List<ShopItemDto> =
        TIERS.zip(listOf(100, 250, 500, 1_000, 2_000, 4_000)) { tier, price ->
            ShopItemDto("frame.$tier", ShopItemKind.FRAME, price)
        } +
            TIERS.zip(listOf(80, 200, 400, 800, 1_600, 3_200)) { tier, price ->
                ShopItemDto("crown.$tier", ShopItemKind.CROWN, price)
            } +
            Avatars.SHOP.zip(listOf(300, 400, 500, 600, 700, 800)) { id, price ->
                ShopItemDto(id, ShopItemKind.AVATAR, price)
            } +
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
