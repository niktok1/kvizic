package io.ntole.kvizic.server.admin

import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ntole.kvizic.core.api.KvizicApi
import io.ntole.kvizic.core.question.AdminBotsDto
import io.ntole.kvizic.core.question.AdminOverviewDto
import io.ntole.kvizic.core.question.StatusCountDto
import io.ntole.kvizic.core.question.TopicCountDto
import io.ntole.kvizic.server.bot.BotSwitch
import io.ntole.kvizic.server.db.Db
import io.ntole.kvizic.server.db.Matches
import io.ntole.kvizic.server.db.Questions
import io.ntole.kvizic.server.plugins.receiveOrReject
import io.ntole.kvizic.server.topic.TopicStore
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.jdbc.select
import kotlin.time.Duration.Companion.days

/** What is live on this instance right now. */
data class LiveCounts(
    val lobbies: Int = 0,
    val games: Int = 0,
    val connectedPlayers: Int = 0,
)

/** The bank and the server at a glance, for the moderator. Inside `adminRoutes`. */
fun Route.overviewRoutes(
    db: Db,
    adminToken: AdminToken,
    live: () -> LiveCounts,
    bots: BotSwitch? = null,
) {
    get(KvizicApi.Paths.ADMIN_OVERVIEW) {
        call.requireAdmin(adminToken)
        val now = System.currentTimeMillis()
        val overview =
            db.query {
                val count = Questions.id.count()
                val byStatus =
                    Questions
                        .select(Questions.status, count)
                        .groupBy(Questions.status)
                        .map { row -> StatusCountDto(row[Questions.status], row[count].toInt()) }
                        .sortedBy { it.status.ordinal }
                AdminOverviewDto(
                    byStatus = byStatus,
                    approvedByTopic = TopicStore.all().map { TopicCountDto(it.id, it.questionCount) },
                    gamesToday = games(Matches.endedAt greaterEq now - 1.days.inWholeMilliseconds),
                    gamesWithBots =
                        games(
                            (Matches.endedAt greaterEq now - 30.days.inWholeMilliseconds) and (Matches.bots greater 0),
                        ),
                )
            }
        val counts = live()
        call.respond(
            overview.copy(
                liveLobbies = counts.lobbies,
                liveGames = counts.games,
                connectedPlayers = counts.connectedPlayers,
                bots = AdminBotsDto(enabled = bots?.on == true, available = bots != null),
            ),
        )
    }
}

private fun games(which: Op<Boolean>): Int =
    Matches
        .select(Matches.id)
        .where { which }
        .count()
        .toInt()

/** The moderator turning the computer players on or off. Inside `adminRoutes`, and only where the server has any. */
fun Route.botRoutes(
    adminToken: AdminToken,
    bots: BotSwitch,
) {
    post(KvizicApi.Paths.ADMIN_BOTS) {
        call.requireAdmin(adminToken)
        val enabled = call.receiveOrReject<AdminBotsDto>("bots").enabled
        bots.set(enabled)
        call.logAdmin("turned the computer players", if (enabled) "on" else "off")
        call.respond(AdminBotsDto(enabled = bots.on, available = true))
    }
}
