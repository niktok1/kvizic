package io.ntole.kvizic.server.admin

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ntole.kvizic.core.api.KvizicApi
import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.question.AdminBotsDto
import io.ntole.kvizic.core.question.AdminOverviewDto
import io.ntole.kvizic.server.FLOW_ADMIN_TOKEN
import io.ntole.kvizic.server.config.BotConfig
import io.ntole.kvizic.server.db.Matches
import io.ntole.kvizic.server.db.ServerFlags
import io.ntole.kvizic.server.db.inTransaction
import io.ntole.kvizic.server.db.serverPool
import io.ntole.kvizic.server.runTestServer
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days

/** The moderator turning the computer players on and off, and the switch staying where it was put. */
class BotSwitchFlowTest {
    private suspend fun HttpClient.overview(): AdminOverviewDto =
        get(KvizicApi.Paths.ADMIN_OVERVIEW) {
            header(KvizicApi.Headers.ADMIN_TOKEN, FLOW_ADMIN_TOKEN)
        }.body()

    private suspend fun HttpClient.bots(): AdminBotsDto = overview().bots

    private suspend fun HttpClient.turn(
        enabled: Boolean,
        token: String = FLOW_ADMIN_TOKEN,
    ): HttpResponse =
        post(KvizicApi.Paths.ADMIN_BOTS) {
            header(KvizicApi.Headers.ADMIN_TOKEN, token)
            contentType(ContentType.Application.Json)
            setBody(AdminBotsDto(enabled = enabled))
        }

    @Test
    fun `the bots are on until the moderator turns them off, and the choice is kept in the database`() =
        runTestServer(
            "admin-bot-switch",
            configure = { it.copy(game = it.game.copy(bots = BotConfig(rooms = 1))) },
        ) { client, database ->
            assertEquals(AdminBotsDto(enabled = true, available = true), client.bots())

            assertEquals(HttpStatusCode.Forbidden, client.turn(false, token = "wrong-token-of-a-guesser").status)
            assertEquals(true, client.bots().enabled)

            assertEquals(AdminBotsDto(enabled = false, available = true), client.turn(false).body())
            assertEquals(AdminBotsDto(enabled = false, available = true), client.bots())
            val kept =
                database.serverPool().use { pool ->
                    pool.inTransaction {
                        ServerFlags.selectAll().associate {
                            it[ServerFlags.id] to
                                it[ServerFlags.enabled]
                        }
                    }
                }
            assertEquals(mapOf("bots" to false), kept)

            assertEquals(true, client.turn(true).body<AdminBotsDto>().enabled)
        }

    @Test
    fun `a server with no bots says so, and has no switch to turn`() =
        runTestServer("admin-bot-switch-none") { client, _ ->
            assertEquals(AdminBotsDto(enabled = false, available = false), client.bots())
            assertEquals(HttpStatusCode.NotFound, client.turn(true).status)
        }

    @Test
    fun `the overview counts the games of the last 30 days that had a computer player`() =
        runTestServer("admin-bot-games") { client, database ->
            assertEquals(0, client.overview().gamesWithBots)
            val now = System.currentTimeMillis()
            database.serverPool().use { pool ->
                pool.inTransaction {
                    listOf(null to 1, 0 to 1, 1 to 1, 2 to 29, 1 to 31).forEach { (count, daysAgo) ->
                        Matches.insert {
                            it[id] = "$count-$daysAgo"
                            it[kind] = LobbyKind.PUBLIC
                            it[startedAt] = now - daysAgo.days.inWholeMilliseconds
                            it[endedAt] = now - daysAgo.days.inWholeMilliseconds
                            it[questionCount] = 10
                            it[secondsPerQuestion] = 15
                            it[topics] = ""
                            it[participants] = 1
                            it[endedEarly] = false
                            it[bots] = count
                        }
                    }
                }
            }
            assertEquals(2, client.overview().gamesWithBots)
        }
}
