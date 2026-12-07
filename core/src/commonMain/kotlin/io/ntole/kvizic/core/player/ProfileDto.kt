package io.ntole.kvizic.core.player

import io.ntole.kvizic.core.region.Country
import kotlinx.serialization.Serializable

/**
 * The bearer's own profile: the name and avatar other players see, and their stats. [displayName] is
 * the Play Games or Game Center name when they signed in with either ([nameSource]), otherwise the nickname
 * the server generated for them. [playGamesLinked] is whether they are linked to either, a name from before
 * Game Center. [country] is the one the server last heard from them, none before it has.
 * [coins] is what their games earned less what the shop took, [items] what they own from the shop, and
 * [frameId], [titleId] and [crownId] the frame, the title and the host crown of those they wear, none for none.
 * [achievements] are every achievement on offer and those they earned, some giving a title, under the headings of
 * [achievementGroups].
 */
@Serializable
public data class ProfileDto(
    public val playerId: String,
    public val displayName: String,
    public val nameSource: NameSource = NameSource.UNKNOWN,
    public val avatarId: String,
    public val playGamesLinked: Boolean = false,
    public val level: PlayerLevelDto = PlayerLevelDto(),
    public val stats: PlayerStatsDto = PlayerStatsDto(),
    public val country: Country? = null,
    public val coins: Int = 0,
    public val items: List<String> = emptyList(),
    public val frameId: String? = null,
    public val titleId: String? = null,
    public val crownId: String? = null,
    public val achievements: List<AchievementDto> = emptyList(),
    public val achievementGroups: List<AchievementGroupDto> = emptyList(),
)

/**
 * Where a player stands in the levels, as the server works it out: [number] is their level, [xpIntoLevel] the
 * experience they have earned in it and [xpForLevel] what it takes to finish it, so the next level is one
 * `xpIntoLevel / xpForLevel` of the way. Every level is for experience from finished games in a room.
 */
@Serializable
public data class PlayerLevelDto(
    public val number: Int = 1,
    public val xpIntoLevel: Int = 0,
    public val xpForLevel: Int = 10,
)

/** Where a player's shown name comes from. */
@Serializable
public enum class NameSource {
    /** An adjective and an animal the server picked when it minted the player. */
    GENERATED,

    /** The player's Play Games name, read from Google at each sign-in. */
    PLAY_GAMES,

    /** The player's Game Center nickname, as the app sent it at each sign-in, cleaned. */
    GAME_CENTER,

    UNKNOWN,
}

/** What a player's finished games add up to. Every field has a default, so one added later decodes on old clients. */
@Serializable
public data class PlayerStatsDto(
    public val gamesPlayed: Int = 0,
    public val gamesWon: Int = 0,
    public val answersGiven: Int = 0,
    public val answersCorrect: Int = 0,
    /** The topic with the best correct rate among those with enough answers, or null before there is one. */
    public val bestTopicId: String? = null,
    public val soloRuns: Int = 0,
    /** The best solo run at medium: every run was medium once, and a build before levels shows it alone. */
    public val soloBestScore: Int? = null,
    public val soloBestVeryEasyScore: Int? = null,
    public val soloBestEasyScore: Int? = null,
    public val soloBestHardScore: Int? = null,
    /** The answers given and right in solo runs, of [answersGiven] and [answersCorrect]: the rest are a room's. */
    public val soloAnswersGiven: Int = 0,
    public val soloAnswersCorrect: Int = 0,
    /** Room games finished in the first three places, of four players or more. */
    public val podiums: Int = 0,
    /** The best score of a room game played to its end, or null before one. */
    public val bestRoomScore: Int? = null,
    /** The three players they finished the most room games with, both to the end, the most first. */
    public val partners: List<PartnerDto> = emptyList(),
    /** The three topics with the best share right of those with enough answers, packs left out, the best first. */
    public val topTopics: List<TopicStatDto> = emptyList(),
)

/** A player [games] room games were finished with, both staying to the end. */
@Serializable
public data class PartnerDto(
    public val name: String,
    public val avatarId: String,
    public val games: Int,
)

/** A topic's answers: [correct] of the [answered] given were right. */
@Serializable
public data class TopicStatDto(
    public val topicId: String,
    public val answered: Int,
    public val correct: Int,
)
