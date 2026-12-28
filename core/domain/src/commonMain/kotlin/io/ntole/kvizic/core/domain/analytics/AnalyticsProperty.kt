package io.ntole.kvizic.core.domain.analytics

/** The name of every property an [AnalyticsEvent] carries of its own. */
public object AnalyticsProperty {
    /** A screen's name, as the navigator keeps it: `home`, `about` or `update`. */
    public const val SCREEN: String = "screen"

    /** How long something lasted, in whole milliseconds. */
    public const val DURATION_MS: String = "duration_ms"

    /** What was tapped: a stable name, never the text it shows, which changes with the language. */
    public const val ELEMENT: String = "element"

    /** A failure's code, the domain's name for it (`NETWORK`, `LOBBY_FULL`...). */
    public const val CODE: String = "code"

    /** What the platform said of a failure, when it said anything: `NO_ACTIVITY` or its own status. */
    public const val REASON: String = "reason"

    /** What failed: `profile` or `delete_account`, and the game's own as they come. */
    public const val ACTION: String = "action"

    /** Whether the app came from the background rather than being launched. */
    public const val FROM_BACKGROUND: String = "from_background"

    /** Whether something happened by itself, with no tap: a Play Games sign-in at launch. */
    public const val AUTOMATIC: String = "automatic"

    /** Whether a sign-in made this device another player's, the one before left behind. */
    public const val SWITCHED: String = "switched"

    /** A language's tag, as the game shows it: `sr-Cyrl`, `sr-Latn`, `hr`, `bs`, `sl`, `mk` or `en`. */
    public const val LANGUAGE: String = "language"

    /** A country's name, where a player plays from: `RS`, `HR`, `BA`, `SI`, `MK` or `ME`. */
    public const val COUNTRY: String = "country"

    /** Whether a setting the player changed is now on. */
    public const val ENABLED: String = "enabled"

    /** How a seat was taken: `quick_play`, `solo`, `create` or `join`. */
    public const val WAY: String = "way"

    /** Why the player is out of a room, or of a game: a `LobbyExit`'s name. */
    public const val EXIT: String = "exit"

    /** A player's place at a game's end, 1 for the winner. */
    public const val RANK: String = "rank"

    /** How many a game was played by, those who left it included. */
    public const val PLAYERS: String = "players"

    /** How many questions a game had. */
    public const val QUESTIONS: String = "questions"

    /** The question a game was at, 1 for its first. */
    public const val QUESTION: String = "question"

    /** How hard a game was set to be: `very_easy`, `easy`, `medium` or `hard`. */
    public const val DIFFICULTY: String = "difficulty"

    /** Whether a game was a solo run. */
    public const val SOLO: String = "solo"

    /** A shop item's id. */
    public const val ITEM: String = "item"

    /** What a shop item cost, in coins. */
    public const val PRICE: String = "price"
}
