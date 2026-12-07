package io.ntole.kvizic.core.domain.playgames

/**
 * Signing in to the game's server with Play Games or Game Center, and whether this device has settled who
 * plays on it. Implemented in `:core:data`.
 */
public interface PlayGamesRepository {
    /**
     * Whether who plays on this device is settled, so a launch signs in with the game service no more: by
     * such a sign-in, a logout or an account's deletion, each the player's own doing. A fresh install is
     * not, nor a device whose session died and was replaced by a fresh guest, and then a launch signs in
     * by itself.
     */
    public fun isSettled(): Boolean

    /**
     * Signs in with [proof]: the server answers with a session of the player the service names, which is
     * stored in place of this device's and settles it. Returns the player id of that session: the player
     * playing before, now linked, or another the service's player was linked to already. Returns null,
     * with nothing stored, when the device became another player while the sign-in was in flight, which
     * stands.
     *
     * @throws io.ntole.kvizic.core.domain.error.KvizicException on any failure, the stored session left as
     *   it was: `PLAY_GAMES_CODE_REFUSED` for a proof Google or Apple refused, `PLAY_GAMES_UNAVAILABLE` for
     *   a server that could not ask them.
     */
    public suspend fun signIn(proof: SignInProof): String?
}
