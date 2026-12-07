package io.ntole.kvizic.core.domain.player

import io.ntole.kvizic.core.domain.lobby.LobbyDifficulty

/**
 * The player on this device as the server knows them: the name and avatar other players see, and their
 * stats. The client never works any of it out itself.
 *
 * Deliberately not the wire's `ProfileDto`: domain code never sees a DTO, and `:core:data` maps one into
 * the other.
 *
 * [displayName] is the Play Games or Game Center name when the player signed in with either ([nameSource]),
 * otherwise the nickname the server generated. [playGamesLinked] is whether they did. [avatarId] names one of the game's avatars, which the
 * client draws; an id this build has no drawing for is still a player's avatar, shown as a silhouette.
 * [coins] is what their games earned less what the shop took, [items] the shop's items they own, and
 * [frameId], [titleId] and [crownId] the frame, the title and the host crown of those they wear, none for none.
 * [achievements] are every achievement on offer, under the headings of [achievementGroups], some giving a title.
 * [mates] are the players they finished the most games with, the most first.
 */
public data class Profile(
    public val playerId: String,
    public val displayName: String,
    public val nameSource: NameSource,
    public val avatarId: String,
    public val playGamesLinked: Boolean,
    public val stats: PlayerStats,
    public val level: PlayerLevel = PlayerLevel(),
    public val coins: Int = 0,
    public val items: List<String> = emptyList(),
    public val frameId: String? = null,
    public val titleId: String? = null,
    public val crownId: String? = null,
    public val achievements: List<Achievement> = emptyList(),
    public val achievementGroups: List<AchievementGroup> = emptyList(),
    public val mates: List<Mate> = emptyList(),
)

/** A player finished [games] games with, as others see them now: their [name] and [avatarId]. */
public data class Mate(
    public val name: String,
    public val avatarId: String,
    public val games: Int,
)

/** A topic the player is best at, [correct] of their [answered] answers in it right. */
public data class TopicShare(
    public val topicId: String,
    public val answered: Int,
    public val correct: Int,
)

/** Where a player's shown name comes from. */
public enum class NameSource {
    /** An adjective and an animal the server picked when it minted the player. */
    GENERATED,

    /** The player's Play Games name, read from Google at each sign-in. */
    PLAY_GAMES,

    /** The player's Game Center nickname, sent at each sign-in. */
    GAME_CENTER,

    /** A source this build cannot name, which a newer server may send. */
    OTHER,
}

/**
 * Where a player stands in the levels, as the server works it out: their [number], the experience they have
 * earned in it ([xpIntoLevel]) and what it takes to finish it ([xpForLevel]). Only finished games in a room earn
 * any; the levels are for nothing yet but to show.
 */
public data class PlayerLevel(
    public val number: Int = 1,
    public val xpIntoLevel: Int = 0,
    public val xpForLevel: Int = 10,
) {
    /** How far through the level the player is, from 0 to 1. */
    public val progress: Float
        get() = if (xpForLevel <= 0) 0f else (xpIntoLevel.toFloat() / xpForLevel).coerceIn(0f, 1f)
}

/**
 * What a player's finished games add up to, as the server counts them: [gamesPlayed] and the answers count rooms
 * and solo runs together, of which [soloRuns] and the solo answers are the runs'; [gamesWon], [podiums] (the first
 * three places of four players or more) and [bestRoomScore] count rooms alone.
 */
public data class PlayerStats(
    public val gamesPlayed: Int = 0,
    public val gamesWon: Int = 0,
    public val answersGiven: Int = 0,
    public val answersCorrect: Int = 0,
    /** The topic with the best correct rate among those with enough answers, or null before there is one. */
    public val bestTopicId: String? = null,
    public val soloRuns: Int = 0,
    /** The best solo run at each level, none at a level not run yet: an easy run never beats a hard one. */
    public val soloBests: Map<LobbyDifficulty, Int> = emptyMap(),
    public val soloAnswersGiven: Int = 0,
    public val soloAnswersCorrect: Int = 0,
    public val podiums: Int = 0,
    public val bestRoomScore: Int? = null,
    /** The topics with the best share right, the best first. */
    public val bestTopics: List<TopicShare> = emptyList(),
) {
    /** The games played in a room. */
    public val roomGames: Int get() = (gamesPlayed - soloRuns).coerceAtLeast(0)

    /** The answers given and right in rooms. */
    public val roomAnswersGiven: Int get() = (answersGiven - soloAnswersGiven).coerceAtLeast(0)
    public val roomAnswersCorrect: Int get() = (answersCorrect - soloAnswersCorrect).coerceAtLeast(0)
}
