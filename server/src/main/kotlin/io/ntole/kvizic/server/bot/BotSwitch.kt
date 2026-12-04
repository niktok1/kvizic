package io.ntole.kvizic.server.bot

import io.ntole.kvizic.server.db.Db
import io.ntole.kvizic.server.db.ServerFlags
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.upsert

/**
 * Whether the computer players may play, which the moderator sets: on until someone turns it off, and kept in the
 * database when there is one ([db]), so a deploy or a restart leaves it as it was. [on] is what the last read or
 * write said, for the bots to ask as often as they like.
 */
class BotSwitch(
    private val db: Db? = null,
) {
    @Volatile
    var on: Boolean = true
        private set

    /** Reads the switch again, for a change another instance made. */
    suspend fun refresh() {
        val kept = db?.query { ServerFlags.select(ServerFlags.enabled).where { ServerFlags.id eq FLAG }.firstOrNull() }
        if (kept != null) on = kept[ServerFlags.enabled]
    }

    suspend fun set(value: Boolean) {
        db?.query {
            ServerFlags.upsert {
                it[id] = FLAG
                it[enabled] = value
            }
        }
        on = value
    }

    private companion object {
        const val FLAG = "bots"
    }
}
