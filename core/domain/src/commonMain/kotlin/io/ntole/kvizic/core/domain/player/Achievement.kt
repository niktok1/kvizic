package io.ntole.kvizic.core.domain.player

/**
 * An achievement, [id], as far as the player has come: [progress] of [goal], [earned] once reached. [title] (its
 * name) and [how] (what earns it) are the server's words by content language, `en` too. It stands under [group],
 * an [AchievementGroup]'s id; [titled] says whether it gives a title the player may wear, its name, or is a badge
 * alone. [icon] names its picture: an icon's name in snake case, `topic.<id>`, `avatar.<id>`, or one this build
 * does not know.
 */
public data class Achievement(
    public val id: String,
    public val title: Map<String, String>,
    public val how: Map<String, String>,
    public val progress: Int,
    public val goal: Int,
    public val earned: Boolean,
    public val group: String = "",
    public val titled: Boolean = true,
    public val icon: String = "",
)

/** A heading the profile shows achievements under, [names] by content language, `en` too. */
public data class AchievementGroup(
    public val id: String,
    public val names: Map<String, String>,
)
