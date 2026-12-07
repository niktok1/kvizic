package io.ntole.kvizic.core.data.mapper

import io.ntole.kvizic.core.domain.lobby.LobbyDifficulty
import io.ntole.kvizic.core.domain.player.Achievement
import io.ntole.kvizic.core.domain.player.AchievementGroup
import io.ntole.kvizic.core.domain.player.Mate
import io.ntole.kvizic.core.domain.player.NameSource
import io.ntole.kvizic.core.domain.player.PlayerLevel
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.TopicShare
import io.ntole.kvizic.core.player.AchievementDto
import io.ntole.kvizic.core.player.AchievementGroupDto
import io.ntole.kvizic.core.player.PartnerDto
import io.ntole.kvizic.core.player.PlayerLevelDto
import io.ntole.kvizic.core.player.PlayerStatsDto
import io.ntole.kvizic.core.player.ProfileDto
import io.ntole.kvizic.core.player.TopicStatDto
import kotlin.test.Test
import kotlin.test.assertEquals
import io.ntole.kvizic.core.player.NameSource as WireNameSource

class ProfileMapperTest {
    @Test
    fun `a profile is mapped whole`() {
        val dto =
            ProfileDto(
                playerId = "p1",
                displayName = "Ана",
                nameSource = WireNameSource.PLAY_GAMES,
                avatarId = "owl",
                playGamesLinked = true,
                level = PlayerLevelDto(number = 7, xpIntoLevel = 30, xpForLevel = 130),
                stats =
                    PlayerStatsDto(
                        gamesPlayed = 10,
                        gamesWon = 3,
                        answersGiven = 100,
                        answersCorrect = 64,
                        bestTopicId = "MUSIC",
                        soloRuns = 2,
                        soloBestScore = 740,
                        soloBestHardScore = 410,
                        soloAnswersGiven = 20,
                        soloAnswersCorrect = 15,
                        podiums = 4,
                        bestRoomScore = 1210,
                        partners = listOf(PartnerDto("Бора", "wolf", 6)),
                        topTopics = listOf(TopicStatDto("MUSIC", 30, 24)),
                    ),
                achievements =
                    listOf(
                        AchievementDto(
                            "ach.first_game",
                            mapOf("sr-Cyrl" to "Прва партија"),
                            progress = 1,
                            earned = true,
                            group = "start",
                            titled = false,
                            icon = "flag",
                        ),
                    ),
                achievementGroups = listOf(AchievementGroupDto("start", mapOf("sr-Cyrl" to "Почетак"))),
            )

        assertEquals(
            Profile(
                playerId = "p1",
                displayName = "Ана",
                nameSource = NameSource.PLAY_GAMES,
                avatarId = "owl",
                playGamesLinked = true,
                level = PlayerLevel(number = 7, xpIntoLevel = 30, xpForLevel = 130),
                stats =
                    PlayerStats(
                        gamesPlayed = 10,
                        gamesWon = 3,
                        answersGiven = 100,
                        answersCorrect = 64,
                        bestTopicId = "MUSIC",
                        soloRuns = 2,
                        soloBests = mapOf(LobbyDifficulty.MEDIUM to 740, LobbyDifficulty.HARD to 410),
                        soloAnswersGiven = 20,
                        soloAnswersCorrect = 15,
                        podiums = 4,
                        bestRoomScore = 1210,
                        bestTopics = listOf(TopicShare("MUSIC", 30, 24)),
                    ),
                achievements =
                    listOf(
                        Achievement(
                            "ach.first_game",
                            mapOf("sr-Cyrl" to "Прва партија"),
                            emptyMap(),
                            progress = 1,
                            goal = 1,
                            earned = true,
                            group = "start",
                            titled = false,
                            icon = "flag",
                        ),
                    ),
                achievementGroups = listOf(AchievementGroup("start", mapOf("sr-Cyrl" to "Почетак"))),
                mates = listOf(Mate("Бора", "wolf", games = 6)),
            ),
            dto.toDomain(),
        )
    }

    @Test
    fun `every name source on the wire has one in the domain`() {
        assertEquals(
            mapOf(
                WireNameSource.GENERATED to NameSource.GENERATED,
                WireNameSource.PLAY_GAMES to NameSource.PLAY_GAMES,
                WireNameSource.GAME_CENTER to NameSource.GAME_CENTER,
                WireNameSource.UNKNOWN to NameSource.OTHER,
            ),
            WireNameSource.entries.associateWith { it.toDomain() },
        )
    }
}
