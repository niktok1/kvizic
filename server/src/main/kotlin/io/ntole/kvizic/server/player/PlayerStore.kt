package io.ntole.kvizic.server.player

import io.ntole.kvizic.core.player.Avatars
import io.ntole.kvizic.core.player.NameSource
import io.ntole.kvizic.core.region.Country
import io.ntole.kvizic.server.db.Players
import io.ntole.kvizic.server.db.Profiles
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.update
import java.util.UUID
import kotlin.random.Random

object PlayerStore {
    /** How stale "last seen" may be, so it is a write a few minutes and no more. */
    const val TOUCH_EVERY_MILLIS: Long = 5 * 60 * 1_000L

    /** Away this long, a player who comes back begins a new session: a launch, whatever the app was doing. */
    const val SESSION_GAP_MILLIS: Long = 30 * 60 * 1_000L

    /** A player as others see them in a lobby. */
    data class Player(
        val id: String,
        val displayName: String,
        val nameSource: NameSource,
        val avatarId: String,
        /** What they have earned in games, which their level is worked out from. */
        val xp: Int = 0,
        /** The frame, the title and the host crown they wear, none for none. */
        val frameId: String? = null,
        val titleId: String? = null,
        val crownId: String? = null,
    )

    /**
     * Mints a guest with a random avatar and a nickname to match it, and their profile, with no session
     * yet: the mint opens one in the same transaction. Must run inside a transaction.
     */
    fun createGuest(
        random: Random = Random.Default,
        now: Long = System.currentTimeMillis(),
    ): Player {
        val id = UUID.randomUUID().toString()
        val avatar = Avatars.ALL.random(random)
        val name = Nicknames.forAvatar(avatar, random)

        Players.insert { row ->
            row[Players.id] = id
            row[createdAt] = now
            row[displayName] = name
            row[nameSource] = NameSource.GENERATED
            row[lastSeenAt] = now
        }
        Profiles.insert { row ->
            row[playerId] = id
            row[avatarId] = avatar
        }

        return Player(id = id, displayName = name, nameSource = NameSource.GENERATED, avatarId = avatar)
    }

    /**
     * Notes that [id] is here at [now], at most once in [TOUCH_EVERY_MILLIS]: one `UPDATE` whose `WHERE` holds
     * the age, so a busy player costs a write a few minutes, never one a request, and two at once write once.
     * True when this touch is the one that began a session: it wrote, and the player was last seen more than
     * [SESSION_GAP_MILLIS] ago or never. Must run inside a transaction.
     */
    fun touch(
        id: String,
        now: Long = System.currentTimeMillis(),
    ): Boolean {
        val before =
            Players
                .select(
                    Players.lastSeenAt,
                ).where { Players.id eq id }
                .firstOrNull()
                ?.get(Players.lastSeenAt)
        val written =
            Players.update({
                (Players.id eq id) and
                    (Players.lastSeenAt.isNull() or (Players.lastSeenAt less now - TOUCH_EVERY_MILLIS))
            }) { row ->
                row[lastSeenAt] = now
            }
        return written > 0 && (before == null || now - before > SESSION_GAP_MILLIS)
    }

    /**
     * Notes that [id] plays from [country], as a seat-taking said: one `UPDATE` whose `WHERE` holds the value, a
     * compare-and-set, so the same country said again writes nothing. [Country.UNKNOWN] is never kept (it is no
     * country the column holds), so it writes nothing either. True when it wrote. Must run inside a transaction.
     */
    fun setCountry(
        id: String,
        country: Country,
    ): Boolean {
        if (country == Country.UNKNOWN) return false
        return Players.update({
            (Players.id eq id) and (Players.country.isNull() or (Players.country neq country))
        }) { row ->
            row[Players.country] = country
        } > 0
    }

    /** The player [id], or null when there is none. Must run inside a transaction. */
    fun find(id: String): Player? =
        Players
            .join(Profiles, JoinType.INNER, Players.id, Profiles.playerId)
            .select(
                Players.id,
                Players.displayName,
                Players.nameSource,
                Profiles.avatarId,
                Profiles.xp,
                Profiles.frameId,
                Profiles.titleId,
                Profiles.crownId,
            ).where { Players.id eq id }
            .limit(1)
            .firstOrNull()
            ?.let { row ->
                Player(
                    id = row[Players.id],
                    displayName = row[Players.displayName],
                    nameSource = row[Players.nameSource],
                    avatarId = row[Profiles.avatarId],
                    xp = row[Profiles.xp],
                    frameId = row[Profiles.frameId],
                    titleId = row[Profiles.titleId],
                    crownId = row[Profiles.crownId],
                )
            }

    /** Names [id] by their name on a sign-in service, [source], already cleaned. Must run inside a transaction. */
    fun setServiceName(
        id: String,
        name: String,
        source: NameSource,
    ) {
        Players.update({ Players.id eq id }) { row ->
            row[displayName] = name
            row[nameSource] = source
        }
    }

    /** Gives [id] the avatar [avatarId], free or theirs, and returns whether there was such a player. */
    fun setAvatar(
        id: String,
        avatarId: String,
    ): Boolean = Profiles.update({ Profiles.playerId eq id }) { row -> row[Profiles.avatarId] = avatarId } > 0
}
