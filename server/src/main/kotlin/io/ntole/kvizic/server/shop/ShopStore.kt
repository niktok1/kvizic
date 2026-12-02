package io.ntole.kvizic.server.shop

import io.ntole.kvizic.core.player.ShopItemDto
import io.ntole.kvizic.core.player.ShopItemKind
import io.ntole.kvizic.server.achievement.AchievementStore
import io.ntole.kvizic.server.achievement.Achievements
import io.ntole.kvizic.server.db.PlayerItems
import io.ntole.kvizic.server.db.Players
import io.ntole.kvizic.server.db.Profiles
import io.ntole.kvizic.server.plugins.ApiFailure
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.minus
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.update

/** A player's coins and what they bought with them. Every function must run inside a transaction. */
object ShopStore {
    /**
     * Buys [item] for [playerId] at [now]: nothing for one they own already. The player's row is locked first,
     * as `ResultWriter` locks it before it pays them; the coins come off in one compare-and-set, and the key of
     * what they own refuses a second row, so two buys at once never charge twice.
     */
    fun buy(
        playerId: String,
        item: ShopItemDto,
        now: Long,
    ) {
        Players
            .select(Players.id)
            .where { Players.id eq playerId }
            .forUpdate()
            .singleOrNull()
            ?: throw ApiFailure.unauthorized("unknown player")
        if (owns(playerId, item.id)) return
        val charged =
            Profiles.update({ (Profiles.playerId eq playerId) and (Profiles.coins greaterEq item.price) }) { row ->
                row[coins] = coins - item.price
            }
        if (charged == 0) throw ApiFailure.notEnoughCoins()
        PlayerItems.insert { row ->
            row[PlayerItems.playerId] = playerId
            row[itemId] = item.id
            row[pricePaid] = item.price
            row[boughtAt] = now
        }
    }

    /** Whether [playerId] owns [itemId]. */
    fun owns(
        playerId: String,
        itemId: String,
    ): Boolean =
        PlayerItems
            .select(PlayerItems.itemId)
            .where { (PlayerItems.playerId eq playerId) and (PlayerItems.itemId eq itemId) }
            .any()

    /** What [playerId] owns, in the order they bought it. */
    fun owned(playerId: String): List<String> =
        PlayerItems
            .select(PlayerItems.itemId)
            .where { PlayerItems.playerId eq playerId }
            .orderBy(PlayerItems.boughtAt)
            .map { it[PlayerItems.itemId] }

    /**
     * Puts [frameId], [titleId] and [crownId] on [playerId], a frame and a host crown of theirs and the title of an
     * achievement they earned that gives one (`AchievementStore`), or none: false when there is no such player. One
     * they do not have, or of another kind, is a request no client sends.
     */
    fun wear(
        playerId: String,
        frameId: String?,
        titleId: String?,
        crownId: String?,
    ): Boolean {
        listOf(frameId to ShopItemKind.FRAME, crownId to ShopItemKind.CROWN).forEach { (id, kind) ->
            if (id != null && (Shop.item(id)?.kind != kind || !owns(playerId, id))) {
                throw ApiFailure.validation("not a $kind of theirs: $id")
            }
        }
        val title = titleId?.let(Achievements::of)
        if (titleId != null && (title?.titled != true || titleId !in AchievementStore.earned(playerId))) {
            throw ApiFailure.validation("not a title of theirs: $titleId")
        }
        return Profiles.update({ Profiles.playerId eq playerId }) { row ->
            row[Profiles.frameId] = frameId
            row[Profiles.titleId] = titleId
            row[Profiles.crownId] = crownId
        } > 0
    }
}
