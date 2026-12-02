package io.ntole.kvizic.core.player

import kotlinx.serialization.Serializable

/**
 * An achievement, [id], as far as the player has come: [progress] of [goal], [earned] once reached and kept from
 * then on. [title] is its name and [how] what earns it, words by content language (`ContentLanguages`), `en` too.
 * It stands under [group] (an [AchievementGroupDto]'s id), and [titled] says whether it gives a title the player
 * may wear under their name, the name its title; one that does not is a badge alone. [icon] names its picture: a
 * `KvizicIcons` name in snake case (`thumb_up`), `topic.<id>` for a topic's or a group's picture, `avatar.<id>`
 * for an animal's, or one this build does not know. The server holds the list, so a goal or an achievement
 * changes with no release.
 */
@Serializable
public data class AchievementDto(
    public val id: String,
    public val title: Map<String, String> = emptyMap(),
    public val how: Map<String, String> = emptyMap(),
    public val progress: Int = 0,
    public val goal: Int = 1,
    public val earned: Boolean = false,
    public val group: String = "",
    public val titled: Boolean = true,
    public val icon: String = "",
)

/** A heading a profile shows achievements under, in the order they come: [names] by content language, `en` too. */
@Serializable
public data class AchievementGroupDto(
    public val id: String,
    public val names: Map<String, String> = emptyMap(),
)
