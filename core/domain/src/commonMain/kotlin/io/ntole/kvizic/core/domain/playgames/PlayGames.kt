package io.ntole.kvizic.core.domain.playgames

/**
 * The platform's game service on this device, which vouches for who the player is to the game's server:
 * Google Play Games Services on an Android build with it set up, Apple's Game Center on iPhone ([service]).
 * Everywhere else it is [None], which is never [available].
 *
 * The server checks every [proof] with Google or Apple, so nothing the client says about who the player
 * is gets taken on trust.
 *
 * Nothing here throws but the caller's cancellation: a failure is a sign-in that did not happen, or no
 * proof.
 */
public interface PlayGames {
    /** Whether this build has the service at all: an Android build given its project's ids, or iPhone. */
    public val available: Boolean

    /** Which service this is, for a screen to name it. */
    public val service: GameService get() = GameService.PLAY_GAMES

    /**
     * Whether the player is signed in to the service on this device. Play Games v2 and Game Center sign a
     * player in by themselves as the game starts, so asked at launch this is that sign-in's outcome.
     */
    public suspend fun isAuthenticated(): Boolean

    /** Asks the player to sign in to the service, as a tap asks: whether they are signed in after it. */
    public suspend fun signIn(): Boolean

    /** A new proof of who the player is for the game's server, or null when the service gave none. */
    public suspend fun proof(): SignInProof?

    /** Why the last call answered nothing, when the platform said: for analytics, never for a decision. */
    public val lastFailure: String? get() = null

    public companion object {
        /** No Play Games: a build or a platform without it, and the tests. */
        public val None: PlayGames = NoPlayGames
    }
}

private object NoPlayGames : PlayGames {
    override val available: Boolean = false

    override suspend fun isAuthenticated(): Boolean = false

    override suspend fun signIn(): Boolean = false

    override suspend fun proof(): SignInProof? = null
}

/** A platform's game service. */
public enum class GameService {
    PLAY_GAMES,
    GAME_CENTER,
}

/** What a game service vouches for the player with, which the game's server checks. */
public sealed interface SignInProof {
    /** A one-time Play Games server auth code, which the server exchanges with Google. [toString] hides it. */
    public data class PlayGamesCode(
        public val serverAuthCode: String,
    ) : SignInProof {
        override fun toString(): String = "PlayGamesCode(***)"
    }

    /**
     * Game Center's identity signature: Apple's over [teamPlayerId], [bundleId], [timestamp] and [salt],
     * with the key at [publicKeyUrl], [signature] and [salt] in base64, and the player's [nickname], which
     * Apple does not sign. [toString] hides the signature and the salt.
     */
    public data class GameCenter(
        public val teamPlayerId: String,
        public val bundleId: String,
        public val publicKeyUrl: String,
        public val signature: String,
        public val salt: String,
        public val timestamp: Long,
        public val nickname: String?,
    ) : SignInProof {
        override fun toString(): String = "GameCenter(teamPlayerId=$teamPlayerId, bundleId=$bundleId, ***)"
    }
}
