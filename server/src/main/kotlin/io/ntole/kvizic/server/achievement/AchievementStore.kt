package io.ntole.kvizic.server.achievement

import io.ntole.kvizic.core.lobby.LobbyKind
import io.ntole.kvizic.core.player.AchievementDto
import io.ntole.kvizic.core.player.AchievementGroupDto
import io.ntole.kvizic.server.db.MatchPlayers
import io.ntole.kvizic.server.db.Matches
import io.ntole.kvizic.server.db.PlayerCounts
import io.ntole.kvizic.server.db.PlayerTitles
import io.ntole.kvizic.server.db.PlayerTopicStats
import io.ntole.kvizic.server.db.Profiles
import io.ntole.kvizic.server.lobby.GameRecord
import io.ntole.kvizic.server.lobby.PlayerRecord
import io.ntole.kvizic.server.match.SharedGames
import io.ntole.kvizic.server.topic.isPack
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.select
import java.time.Instant
import java.time.ZoneId

/**
 * The achievements players earn ([Achievements]): those their totals reach now, and those kept once reached, so
 * a goal that rises later takes none away. Every function must run inside a transaction.
 */
object AchievementStore {
    /** The region's clock, which all six countries share, that tells one day of games from the next. */
    private val REGION_ZONE: ZoneId = ZoneId.of("Europe/Belgrade")

    /** The headings the achievements stand under, as a profile sends them. */
    val groups: List<AchievementGroupDto> = Achievements.GROUPS.map { AchievementGroupDto(it.id, it.names) }

    /** Every achievement on offer to [playerId] and every one they earned, as far as they have come. */
    fun of(playerId: String): List<AchievementDto> {
        val kept = kept(playerId)
        val totals = totals(playerId, open(kept))
        return Achievements.ALL.mapNotNull { achievement ->
            val earned = achievement.id in kept || achievement.reachedBy(totals)
            if (achievement.retired && !earned) return@mapNotNull null
            AchievementDto(
                id = achievement.id,
                title = achievement.name,
                how = achievement.how,
                progress = if (earned) achievement.goal else minOf(achievement.count.of(totals), achievement.goal),
                goal = achievement.goal,
                earned = earned,
                group = achievement.group.id,
                titled = achievement.titled,
                icon = achievement.count.icon(totals) ?: achievement.icon,
            )
        }
    }

    /** The achievements [playerId] has earned. */
    fun earned(playerId: String): Set<String> = kept(playerId).let { it + reached(playerId, it) }

    /** Keeps the achievements [playerId]'s totals reach and not kept yet, at [now]. Call with their row locked. */
    fun keep(
        playerId: String,
        now: Long,
    ) {
        val fresh = reached(playerId, kept(playerId))
        PlayerTitles.batchInsert(fresh, shouldReturnGeneratedValues = false) { id ->
            this[PlayerTitles.playerId] = playerId
            this[PlayerTitles.titleId] = id
            this[PlayerTitles.earnedAt] = now
        }
    }

    private fun open(kept: Set<String>) = Achievements.ALL.filter { !it.retired && it.id !in kept }

    private fun reached(
        playerId: String,
        kept: Set<String>,
    ): Set<String> {
        val open = open(kept)
        if (open.isEmpty()) return emptySet()
        val totals = totals(playerId, open)
        return open
            .filter { it.reachedBy(totals) }
            .map { it.id }
            .toSet()
    }

    private fun Achievement.reachedBy(totals: Totals) = !retired && count.of(totals) >= goal

    private fun kept(playerId: String): Set<String> =
        PlayerTitles
            .select(PlayerTitles.titleId)
            .where { PlayerTitles.playerId eq playerId }
            .map { it[PlayerTitles.titleId] }
            .toSet()

    /** [playerId]'s totals, the games kept read only when one of [open] counts them. */
    private fun totals(
        playerId: String,
        open: List<Achievement>,
    ): Totals {
        val row =
            Profiles
                .select(Profiles.gamesWon, Profiles.answersCorrect, Profiles.perfectGames, Profiles.firstRights)
                .where { Profiles.playerId eq playerId }
                .singleOrNull()
                ?: return Totals()
        return Totals(
            wins = row[Profiles.gamesWon],
            rightAnswers = row[Profiles.answersCorrect],
            perfectGames = row[Profiles.perfectGames],
            firstRights = row[Profiles.firstRights],
            rightByTopic =
                PlayerTopicStats
                    .select(PlayerTopicStats.topicId, PlayerTopicStats.correct)
                    .where { PlayerTopicStats.playerId eq playerId }
                    .associate { it[PlayerTopicStats.topicId] to it[PlayerTopicStats.correct] }
                    .filterKeys { !isPack(it) },
            times =
                PlayerCounts
                    .select(PlayerCounts.countId, PlayerCounts.times)
                    .where { PlayerCounts.playerId eq playerId }
                    .associate { it[PlayerCounts.countId] to it[PlayerCounts.times] },
            history = if (open.any { it.count.fromHistory }) history(playerId) else History(),
        )
    }

    private fun history(playerId: String): History {
        val finished =
            MatchPlayers
                .join(Matches, JoinType.INNER, MatchPlayers.matchId, Matches.id)
                .select(Matches.kind, Matches.participants, Matches.endedAt)
                .where { (MatchPlayers.playerId eq playerId) and (MatchPlayers.finished eq true) }
                .map { Triple(it[Matches.kind], it[Matches.participants], it[Matches.endedAt]) }
        val rooms = finished.filter { (kind) -> kind != LobbyKind.SOLO }
        val days = finished.map { (_, _, at) -> Instant.ofEpochMilli(at).atZone(REGION_ZONE).toLocalDate() }
        val partners =
            SharedGames
                .pairs()
                .select(SharedGames.with, SharedGames.games)
                .where { SharedGames.of(playerId) }
                .groupBy(SharedGames.with)
                .map { it[SharedGames.games].toInt() }
        return History(
            roomGames = rooms.size,
            fullHouses = rooms.count { (_, participants) -> participants >= Count.FULL_HOUSE },
            days = days.distinct().size,
            bestPartner = partners.maxOrNull() ?: 0,
            partners = partners.size,
        )
    }
}

/** Whether [player] answered every question of this game right, in one long enough to count. */
fun GameRecord.isPerfectFor(player: PlayerRecord): Boolean =
    player.finished && !endedEarly && questions.size >= Achievements.PERFECT_LEAST && player.correct == questions.size

/** How many of this game's questions [playerId] was the first to answer right; none in a game of one. */
fun GameRecord.firstRightsOf(playerId: String): Int =
    if (players.size < 2) {
        0
    } else {
        questions.count { question ->
            question.answers.entries
                .filter { it.value.correct }
                .minByOrNull { it.value.timeMs }
                ?.key == playerId
        }
    }
