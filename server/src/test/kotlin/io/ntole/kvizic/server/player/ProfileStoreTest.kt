package io.ntole.kvizic.server.player

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.player.PartnerDto
import io.ntole.kvizic.core.player.PlayerLevelDto
import io.ntole.kvizic.server.db.MatchPlayers
import io.ntole.kvizic.server.db.Matches
import io.ntole.kvizic.server.db.PlayerTopicStats
import io.ntole.kvizic.server.db.Profiles
import io.ntole.kvizic.server.db.appTables
import io.ntole.kvizic.server.db.connectH2
import io.ntole.kvizic.server.db.h2Url
import io.ntole.kvizic.server.question.BankFixtures
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.sql.Connection
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a player's profile says of their level, their partners and their best topics. */
class ProfileStoreTest {
    private val database =
        connectH2(h2Url("kvizic-profile-${UUID.randomUUID()}"), Connection.TRANSACTION_READ_COMMITTED)

    init {
        transaction(database) { SchemaUtils.create(*appTables) }
    }

    @Test
    fun `a new player is at the first level, and one with experience is where it puts them`() {
        val id = transaction(database) { PlayerStore.createGuest().id }
        assertEquals(PlayerLevelDto(1, 0, 10), transaction(database) { ProfileStore.of(id) }?.level)

        transaction(database) { Profiles.update({ Profiles.playerId eq id }) { it[xp] = 95 } }

        assertEquals(
            PlayerLevelDto(number = 4, xpIntoLevel = 5, xpForLevel = 70),
            transaction(database) {
                ProfileStore.of(id)
            }?.level,
        )
    }

    @Test
    fun `a profile names the three players most games were finished with, and the three best topics`() {
        transaction(database) {
            listOf("ana", "boris", "ceca", "dana", "eva").forEach { BankFixtures.player(it) }
            listOf(
                "m1" to listOf("ana" to true, "boris" to true, "ceca" to true),
                "m2" to listOf("ana" to true, "boris" to true, "dana" to false),
                "m3" to listOf("ana" to true, "dana" to true),
                "m4" to listOf("ana" to false, "eva" to true),
                "m5" to listOf("boris" to true, "eva" to true),
            ).forEachIndexed { at, (match, players) ->
                Matches.insert { row ->
                    row[id] = match
                    row[kind] = LobbyKind.PRIVATE
                    row[startedAt] = at.toLong()
                    row[endedAt] = at.toLong()
                    row[questionCount] = 10
                    row[secondsPerQuestion] = 20
                    row[topics] = ""
                    row[participants] = players.size
                    row[endedEarly] = false
                }
                players.forEachIndexed { place, (player, stayed) ->
                    MatchPlayers.insert { row ->
                        row[matchId] = match
                        row[playerId] = player
                        row[score] = 0
                        row[correct] = 0
                        row[answered] = 0
                        row[standing] = place + 1
                        row[finished] = stayed
                    }
                }
            }
            listOf(
                Triple("GEOGRAPHY", 20, 18),
                Triple("MUSIC", 40, 36),
                Triple("SPORT", 20, 10),
                Triple("ART", 20, 12),
                Triple("HISTORY", 19, 19),
                Triple("PACK_FRIENDS", 30, 30),
            ).forEach { (topic, given, right) ->
                BankFixtures.topic(topic)
                PlayerTopicStats.insert { row ->
                    row[playerId] = "ana"
                    row[topicId] = topic
                    row[answered] = given
                    row[correct] = right
                }
            }
        }

        val stats = transaction(database) { ProfileStore.of("ana") }?.stats
        assertEquals(
            listOf(PartnerDto("boris", "fox", 2), PartnerDto("dana", "fox", 1), PartnerDto("ceca", "fox", 1)),
            stats?.partners,
        )
        assertEquals(listOf("MUSIC", "GEOGRAPHY", "ART"), stats?.topTopics?.map { it.topicId })
        assertEquals("MUSIC", stats?.bestTopicId)
    }
}
