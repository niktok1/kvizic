package io.ntole.kvizic.core.auth

import kotlinx.serialization.Serializable

/**
 * Signs in with Apple's Game Center: what `GKLocalPlayer.fetchItemsForIdentityVerificationSignature` gave
 * the app for the player it names, [teamPlayerId], in the app [bundleId]. Apple signed the player, the
 * bundle id, [timestamp] (milliseconds since the epoch) and [salt] with the key at [publicKeyUrl];
 * [signature] and [salt] are in base64. The server checks that signature, so the player's id is never
 * taken on trust. [displayName] is the player's Game Center nickname, which Apple does not sign: the
 * server cleans it as any name. [toString] hides the signature and the salt.
 */
@Serializable
public data class GameCenterSignInRequest(
    public val teamPlayerId: String,
    public val bundleId: String,
    public val publicKeyUrl: String,
    public val signature: String,
    public val salt: String,
    public val timestamp: Long,
    public val displayName: String? = null,
) {
    public override fun toString(): String =
        "GameCenterSignInRequest(teamPlayerId=$teamPlayerId, bundleId=$bundleId, publicKeyUrl=$publicKeyUrl, " +
            "signature=***, salt=***, timestamp=$timestamp, displayName=$displayName)"
}
