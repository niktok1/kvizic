package io.ntole.kvizic.server.lobby

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingCall
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ntole.kvizic.core.api.KvizicApi
import io.ntole.kvizic.core.error.ErrorCode
import io.ntole.kvizic.core.lobby.CreateLobbyRequest
import io.ntole.kvizic.core.lobby.JoinLobbyRequest
import io.ntole.kvizic.core.lobby.LobbyListDto
import io.ntole.kvizic.core.lobby.PublicLobbyDto
import io.ntole.kvizic.core.lobby.TicketDto
import io.ntole.kvizic.core.region.Country
import io.ntole.kvizic.server.auth.JWT_AUTH
import io.ntole.kvizic.server.auth.authenticatedPlayerId
import io.ntole.kvizic.server.auth.authenticatedSessionId
import io.ntole.kvizic.server.db.Db
import io.ntole.kvizic.server.player.PlayerStore
import io.ntole.kvizic.server.plugins.ApiFailure
import io.ntole.kvizic.server.plugins.RouteLimit
import io.ntole.kvizic.server.plugins.clientAddress
import io.ntole.kvizic.server.plugins.rateLimit
import io.ntole.kvizic.server.plugins.receiveOrReject
import io.ntole.kvizic.server.plugins.retryAfterSeconds
import io.ntole.kvizic.server.shop.Shop
import io.ntole.kvizic.server.shop.ShopStore

/**
 * Everything about lobbies outside the socket: opening one, joining one by code, Quick play, a solo run
 * and the public list. Each seat comes back as a [TicketDto] for the socket. A rejoin is a join by the
 * same code, which keeps the seat. A code naming no lobby spends the address's guessing budget
 * ([CodeGuessGuard]).
 */
fun Route.lobbyRoutes(
    db: Db,
    registry: LobbyRegistry,
    guard: CodeGuessGuard,
    topics: () -> Set<String>,
    ticketTtlMs: Long,
    clientIpHeader: String?,
) {
    /**
     * The seat the caller takes, wherever it is taken: in the country their [KvizicApi.Headers.COUNTRY] names,
     * Serbia for none (a 1.0.x client), `UNKNOWN` for one this build does not know. A country said is kept as
     * the player's last; none said leaves what was kept. The packs of questions they own come with it.
     */
    suspend fun RoutingCall.seat(): Seat {
        val playerId = authenticatedPlayerId()
        val sessionId = authenticatedSessionId()
        val country = Country.parse(request.headers[KvizicApi.Headers.COUNTRY])
        // A validly signed token can outlive its player.
        val (player, packs) =
            db.query {
                PlayerStore.find(playerId)?.let {
                    PlayerStore.touch(playerId)
                    if (country != null) PlayerStore.setCountry(playerId, country)
                    it to ShopStore.owned(playerId).filter(Shop.PACKS::containsKey).toSet()
                }
            } ?: throw ApiFailure.unauthorized("unknown player")
        return Seat(
            playerId = playerId,
            sessionId = sessionId,
            name = player.displayName,
            avatar = player.avatarId,
            xp = player.xp,
            country = country ?: Country.RS,
            frame = player.frameId.orEmpty(),
            titleId = player.titleId.orEmpty(),
            crown = player.crownId.orEmpty(),
            packs = packs,
        )
    }

    fun Joined.ticket() =
        TicketDto(lobbyId = lobby.id, code = lobby.code, ticket = ticket, ticketExpiresInMs = ticketTtlMs)

    authenticate(JWT_AUTH) {
        rateLimit(RouteLimit.LOBBY_LIST) {
            get(KvizicApi.Paths.LOBBIES) {
                registry.lookedOn(call.authenticatedPlayerId())
                val (online, searching) = registry.presence()
                call.respond(LobbyListDto(registry.publicList().map { it.toDto() }, online, searching))
            }

            get(KvizicApi.Paths.LOBBY_PREVIEWS) {
                val address = call.request.clientAddress(clientIpHeader)
                guard.lockedOut(address)?.let { wait ->
                    call.response.header(HttpHeaders.RetryAfter, wait.retryAfterSeconds())
                    call.respond(HttpStatusCode.TooManyRequests)
                    return@get
                }
                val summary =
                    LobbyCode.parse(call.parameters["code"].orEmpty())?.let { registry.preview(it) } ?: run {
                        guard.missed(address)
                        throw ApiFailure.lobbyNotFound()
                    }
                call.respond(summary.toDto())
            }
        }

        rateLimit(RouteLimit.LOBBY_CREATES) {
            post(KvizicApi.Paths.LOBBIES) {
                val settings = call.receiveOrReject<CreateLobbyRequest>("lobby").settings.tidied()
                val kind = kindOf(settings)
                val seat = call.seat()
                settingsProblem(settings, kind, topics(), members = 1, locked = lockedPacks(seat.packs))?.let {
                    throw ApiFailure.invalidSettings(it)
                }
                call.respond(HttpStatusCode.Created, registry.create(seat, settings, kind).ticket())
            }
        }

        rateLimit(RouteLimit.LOBBY_JOINS) {
            post(KvizicApi.Paths.LOBBY_JOINS) {
                val address = call.request.clientAddress(clientIpHeader)
                guard.lockedOut(address)?.let { wait ->
                    call.response.header(HttpHeaders.RetryAfter, wait.retryAfterSeconds())
                    call.respond(HttpStatusCode.TooManyRequests)
                    return@post
                }
                val raw = call.receiveOrReject<JoinLobbyRequest>("join").code
                val code =
                    LobbyCode.parse(raw) ?: run {
                        guard.missed(address)
                        throw ApiFailure.lobbyNotFound()
                    }
                val seat = call.seat()
                val joined =
                    try {
                        registry.join(seat, code)
                    } catch (failure: ApiFailure) {
                        if (failure.code == ErrorCode.LOBBY_NOT_FOUND) guard.missed(address)
                        throw failure
                    }
                call.respond(joined.ticket())
            }

            // No code to guess with, so no guard: it seats only where the player sits already.
            post(KvizicApi.Paths.LOBBY_REJOINS) {
                call.respond(registry.rejoin(call.seat()).ticket())
            }
        }

        rateLimit(RouteLimit.QUICK_PLAY) {
            post(KvizicApi.Paths.QUICK_PLAY) {
                call.respond(registry.quickPlay(call.seat()).ticket())
            }
        }

        rateLimit(RouteLimit.SOLO_RUNS) {
            post(KvizicApi.Paths.SOLO_RUNS) {
                call.respond(registry.solo(call.seat()).ticket())
            }
        }
    }
}

private fun LobbySummary.toDto() =
    PublicLobbyDto(
        code = code,
        hostName = hostName,
        hostAvatar = hostAvatar,
        players = seatsTaken,
        maxPlayers = settings.maxPlayers,
        inGame = inGame,
        settings = settings,
    )
