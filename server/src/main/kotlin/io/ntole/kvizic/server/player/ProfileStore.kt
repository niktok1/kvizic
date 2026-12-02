package io.ntole.kvizic.server.player

import io.ntole.kvizic.core.player.PartnerDto
import io.ntole.kvizic.core.player.PlayerLevelDto
import io.ntole.kvizic.core.player.PlayerStatsDto
import io.ntole.kvizic.core.player.ProfileDto
import io.ntole.kvizic.core.player.TopicStatDto
import io.ntole.kvizic.server.achievement.AchievementStore
import io.ntole.kvizic.server.auth.IdentityStore
import io.ntole.kvizic.server.db.MatchPlayers
import io.ntole.kvizic.server.db.Matches
import io.ntole.kvizic.server.db.PlayerTopicStats
import io.ntole.kvizic.server.db.Players
import io.ntole.kvizic.server.db.Profiles
import io.ntole.kvizic.server.match.SharedGames
import io.ntole.kvizic.server.shop.ShopStore
import io.ntole.kvizic.server.topic.isPack
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.max
import org.jetbrains.exposed.v1.jdbc.select

object ProfileStore {
    /** How many answers in a topic before it can be among a player's best. */
    const val MIN_ANSWERS_FOR_BEST_TOPIC: Int = 20

    /** How many partners and best topics a profile shows. */
    const val TOP: Int = 3

    /** [playerId]'s profile and stats, or null when there is no such player. Must run inside a transaction. */
    fun of(playerId: String): ProfileDto? {
        val row =
            Players
                .join(Profiles, JoinType.INNER, Players.id, Profiles.playerId)
                .selectAll(playerId)
                ?: return null
        val topTopics = topTopics(playerId)
        val level = Levels.of(row[Profiles.xp])
        return ProfileDto(
            playerId = playerId,
            displayName = row[Players.displayName],
            nameSource = row[Players.nameSource],
            avatarId = row[Profiles.avatarId],
            playGamesLinked = IdentityStore.isLinked(playerId),
            country = row[Players.country],
            level = PlayerLevelDto(number = level.number, xpIntoLevel = level.into, xpForLevel = level.span),
            coins = row[Profiles.coins],
            items = ShopStore.owned(playerId),
            frameId = row[Profiles.frameId],
            titleId = row[Profiles.titleId],
            crownId = row[Profiles.crownId],
            achievements = AchievementStore.of(playerId),
            achievementGroups = AchievementStore.groups,
            stats =
                PlayerStatsDto(
                    gamesPlayed = row[Profiles.gamesPlayed],
                    gamesWon = row[Profiles.gamesWon],
                    answersGiven = row[Profiles.answersGiven],
                    answersCorrect = row[Profiles.answersCorrect],
                    bestTopicId = topTopics.firstOrNull()?.topicId,
                    soloRuns = row[Profiles.soloRuns],
                    soloBestScore = row[Profiles.soloBestScore],
                    soloBestVeryEasyScore = row[Profiles.soloBestVeryEasyScore],
                    soloBestEasyScore = row[Profiles.soloBestEasyScore],
                    soloBestHardScore = row[Profiles.soloBestHardScore],
                    soloAnswersGiven = row[Profiles.soloAnswersGiven],
                    soloAnswersCorrect = row[Profiles.soloAnswersCorrect],
                    podiums = row[Profiles.podiums],
                    bestRoomScore = row[Profiles.bestRoomScore],
                    partners = partners(playerId),
                    topTopics = topTopics,
                ),
        )
    }

    private fun topTopics(playerId: String): List<TopicStatDto> =
        PlayerTopicStats
            .select(PlayerTopicStats.topicId, PlayerTopicStats.answered, PlayerTopicStats.correct)
            .where {
                (PlayerTopicStats.playerId eq playerId) and
                    (PlayerTopicStats.answered greaterEq MIN_ANSWERS_FOR_BEST_TOPIC)
            }.map {
                TopicStatDto(
                    it[PlayerTopicStats.topicId],
                    it[PlayerTopicStats.answered],
                    it[PlayerTopicStats.correct],
                )
            }.filterNot { isPack(it.topicId) }
            .sortedWith(
                compareByDescending<TopicStatDto> { it.correct.toDouble() / it.answered }
                    .thenByDescending { it.answered }
                    .thenBy { it.topicId },
            ).take(TOP)

    private fun partners(playerId: String): List<PartnerDto> {
        val last = Matches.endedAt.max()
        return SharedGames
            .pairs()
            .join(Matches, JoinType.INNER, MatchPlayers.matchId, Matches.id)
            .join(Players, JoinType.INNER, SharedGames.with, Players.id)
            .join(Profiles, JoinType.INNER, SharedGames.with, Profiles.playerId)
            .select(Players.displayName, Profiles.avatarId, SharedGames.games, last)
            .where { SharedGames.of(playerId) }
            .groupBy(SharedGames.with, Players.displayName, Profiles.avatarId)
            .orderBy(SharedGames.games to SortOrder.DESC, last to SortOrder.DESC)
            .limit(TOP)
            .map { PartnerDto(it[Players.displayName], it[Profiles.avatarId], it[SharedGames.games].toInt()) }
    }

    private fun org.jetbrains.exposed.v1.core.Join.selectAll(playerId: String) =
        select(
            Players.displayName,
            Players.nameSource,
            Players.country,
            Profiles.avatarId,
            Profiles.xp,
            Profiles.coins,
            Profiles.frameId,
            Profiles.titleId,
            Profiles.crownId,
            Profiles.gamesPlayed,
            Profiles.gamesWon,
            Profiles.answersGiven,
            Profiles.answersCorrect,
            Profiles.soloRuns,
            Profiles.soloBestScore,
            Profiles.soloBestVeryEasyScore,
            Profiles.soloBestEasyScore,
            Profiles.soloBestHardScore,
            Profiles.soloAnswersGiven,
            Profiles.soloAnswersCorrect,
            Profiles.podiums,
            Profiles.bestRoomScore,
        ).where { Players.id eq playerId }
            .singleOrNull()
}
