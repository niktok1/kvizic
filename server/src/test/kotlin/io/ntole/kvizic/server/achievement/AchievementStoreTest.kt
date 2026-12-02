package io.ntole.kvizic.server.achievement

import io.ntole.kvizic.core.api.KvizicApi
import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.lobby.LobbySettingsDto
import io.ntole.kvizic.core.question.Difficulty
import io.ntole.kvizic.core.region.ContentLanguages
import io.ntole.kvizic.server.db.Db
import io.ntole.kvizic.server.db.PlayerTopicStats
import io.ntole.kvizic.server.db.Profiles
import io.ntole.kvizic.server.db.appTables
import io.ntole.kvizic.server.db.connectH2
import io.ntole.kvizic.server.db.h2Url
import io.ntole.kvizic.server.lobby.AnswerRecord
import io.ntole.kvizic.server.lobby.GameRecord
import io.ntole.kvizic.server.lobby.PlayerRecord
import io.ntole.kvizic.server.lobby.QuestionRecord
import io.ntole.kvizic.server.match.ResultWriter
import io.ntole.kvizic.server.player.ProfileStore
import io.ntole.kvizic.server.plugins.ApiFailure
import io.ntole.kvizic.server.question.BankFixtures
import io.ntole.kvizic.server.shop.ShopStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.deleteAll
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import org.slf4j.LoggerFactory
import java.sql.Connection
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AchievementStoreTest {
    private val database =
        connectH2(h2Url("kvizic-achievements-${UUID.randomUUID()}"), Connection.TRANSACTION_READ_COMMITTED)
    private val db = Db(database)
    private val writer =
        ResultWriter(db, CoroutineScope(SupervisorJob()), LoggerFactory.getLogger("test"), clock = { 5_000 })

    init {
        transaction(database) {
            SchemaUtils.create(*appTables)
            BankFixtures.topic("LANGUAGE")
            listOf("ana", "boris").forEach { BankFixtures.player(it) }
            (1..10).forEach { BankFixtures.question("q$it", listOf("LANGUAGE")) }
        }
    }

    private fun <T> read(block: () -> T): T = runBlocking { db.query { block() } }

    @Test
    fun `every achievement has its words in every language, naming its goal, under a group of its own words`() {
        val languages = (ContentLanguages.ALL + "en").toSet()
        Achievements.ALL.forEach { achievement ->
            assertEquals(languages, achievement.name.keys, achievement.id)
            assertEquals(languages, achievement.how.keys, achievement.id)
            assertTrue(achievement.id.length <= KvizicApi.Limits.MAX_ID_LENGTH, achievement.id)
            assertTrue(achievement.group in Achievements.GROUPS, achievement.id)
            if (achievement.goal > 1) {
                assertTrue(achievement.how.values.all { "${achievement.goal}" in it }, achievement.id)
            }
        }
        Achievements.GROUPS.forEach { assertEquals(languages, it.names.keys, it.id) }
        val offered = Achievements.ALL.filterNot { it.retired }
        assertEquals(24 to 14, offered.size to offered.count { it.titled })
    }

    @Test
    fun `a game earns the titles its totals reach, and a title kept stays when the totals fall short`() {
        val questions =
            (1..10).map { slot ->
                QuestionRecord(
                    "q$slot",
                    listOf("LANGUAGE"),
                    mapOf("ana" to AnswerRecord(true, 2_000), "boris" to AnswerRecord(slot <= 3, 1_000)),
                )
            }
        read {
            writer.write(
                GameRecord(
                    gameId = "g1",
                    kind = LobbyKind.PRIVATE,
                    settings = LobbySettingsDto(questionCount = 10),
                    startedAt = 1_000,
                    endedAt = 4_000,
                    endedEarly = false,
                    players =
                        listOf(
                            PlayerRecord(
                                "ana",
                                900,
                                correct = 10,
                                answered = 10,
                                rank = 1,
                                finished = true,
                                won = true,
                            ),
                            PlayerRecord(
                                "boris",
                                100,
                                correct = 3,
                                answered = 10,
                                rank = 2,
                                finished = true,
                                won = false,
                            ),
                        ),
                    questions = questions,
                    spectators = emptyList(),
                ),
            )
        }

        fun counts(id: String) =
            read {
                Profiles
                    .select(Profiles.perfectGames, Profiles.firstRights)
                    .where { Profiles.playerId eq id }
                    .single()
                    .let { it[Profiles.perfectGames] to it[Profiles.firstRights] }
            }
        assertEquals(1 to 7, counts("ana"), "a perfect game, and first right where boris was wrong")
        assertEquals(0 to 3, counts("boris"))
        assertEquals(setOf("title.lucky", "title.brain", "ach.first_game"), read { AchievementStore.earned("ana") })
        assertEquals(setOf("ach.first_game"), read { AchievementStore.earned("boris") })

        read {
            Profiles.update({ Profiles.playerId eq "ana" }) { row ->
                row[gamesWon] = 0
                row[perfectGames] = 0
            }
            PlayerTopicStats.deleteAll()
        }
        val shown = read { AchievementStore.of("ana") }.associateBy { it.id }
        assertEquals(Achievements.ALL.filterNot { it.retired }.map { it.id }, shown.keys.toList(), "none retired")
        assertTrue(shown.getValue("title.lucky").earned && shown.getValue("title.brain").earned, "kept")
        assertEquals(7 to 25, shown.getValue("title.finger").let { it.progress to it.goal })
        assertEquals(false, shown.getValue("title.star").earned)
    }

    @Test
    fun `the games kept and the moments count, packs never do, and only a title is worn`() {
        val six = listOf("ana", "boris", "ceca", "dana", "eva", "fil")
        read {
            six.drop(2).forEach { BankFixtures.player(it) }
            BankFixtures.topic("PACK_FRIENDS")
            (1..10).forEach { BankFixtures.question("p$it", listOf("PACK_FRIENDS")) }
        }
        val questions =
            (1..10).flatMap { slot ->
                listOf(
                    QuestionRecord("q$slot", listOf("LANGUAGE"), mapOf("ana" to AnswerRecord(slot > 1, 1_000))),
                    QuestionRecord("p$slot", listOf("PACK_FRIENDS"), mapOf("ana" to AnswerRecord(true, 1_000))),
                )
            }
        val evening = 1_800_000_000_000
        val room =
            GameRecord(
                gameId = "room",
                kind = LobbyKind.PUBLIC,
                settings = LobbySettingsDto(difficulty = Difficulty.HARD),
                startedAt = 0,
                endedAt = evening,
                endedEarly = false,
                players =
                    six.mapIndexed { place, id ->
                        val right = if (id == "ana") 19 else 0
                        PlayerRecord(id, 0, right, right, place + 1, finished = true, won = id == "ana")
                    },
                questions = questions,
                spectators = emptyList(),
                hostId = "ana",
            )
        val nextDay =
            room.copy(
                gameId = "solo",
                kind = LobbyKind.SOLO,
                endedAt = evening + 86_400_000,
                players = listOf(PlayerRecord("ana", 0, 0, 0, 1, finished = true, won = false)),
                questions = emptyList(),
                hostId = null,
            )
        read {
            writer.write(room)
            writer.write(nextDay)
        }

        val ana = read { AchievementStore.of("ana") }.associateBy { it.id }
        assertEquals(
            setOf("ach.first_game", "title.lucky", "ach.open_door", "ach.only_me", "ach.full_house", "ach.lone_wolf"),
            ana.values
                .filter { it.earned }
                .map { it.id }
                .toSet(),
        )
        val progress =
            mapOf(
                "ach.curious" to 1,
                "ach.host" to 1,
                "ach.old_crew" to 1,
                "ach.magnet" to 5,
                "ach.prof" to 9,
                "ach.tough_nut" to 19,
                "ach.regular" to 2,
            )
        assertEquals(progress, progress.mapValues { (id, _) -> ana.getValue(id).progress })
        assertEquals("topic.LANGUAGE", ana.getValue("ach.prof").icon, "the best topic, never a pack")
        assertEquals(
            Triple("friends", false, "people"),
            ana.getValue("ach.full_house").let { Triple(it.group, it.titled, it.icon) },
        )
        assertEquals(setOf("ach.first_game", "ach.full_house"), read { AchievementStore.earned("boris") })

        val profile = read { assertNotNull(ProfileStore.of("ana")) }
        assertEquals(listOf("start", "moments", "friends", "over_time"), profile.achievementGroups.map { it.id })
        assertFailsWith<ApiFailure>(
            "a badge is no title",
        ) { read { ShopStore.wear("ana", null, "ach.full_house", null) } }
        assertTrue(read { ShopStore.wear("ana", null, "ach.lone_wolf", null) })
    }
}
