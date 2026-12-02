package io.ntole.kvizic.server.match

import io.ntole.kvizic.server.db.MatchPlayers
import org.jetbrains.exposed.v1.core.Join
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.neq

/** The kept games two players finished together, both to the end: [pairs] where [of] a player, grouped by [with]. */
object SharedGames {
    private val other = MatchPlayers.alias("other")

    /** The other player of a pair. */
    val with = other[MatchPlayers.playerId]

    /** How many games a pair shares, grouped by [with]. */
    val games = with.count()

    /** Every two players of one kept game, the first in [MatchPlayers]. */
    fun pairs(): Join = MatchPlayers.join(other, JoinType.INNER, MatchPlayers.matchId, other[MatchPlayers.matchId])

    /** The pairs of [playerId] and another, both finished. */
    fun of(playerId: String): Op<Boolean> =
        (MatchPlayers.playerId eq playerId) and (MatchPlayers.finished eq true) and
            (with neq playerId) and (other[MatchPlayers.finished] eq true)
}
