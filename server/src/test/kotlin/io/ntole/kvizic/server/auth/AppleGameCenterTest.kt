package io.ntole.kvizic.server.auth

import io.ntole.kvizic.core.auth.GameCenterSignInRequest
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.nio.ByteBuffer
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

class AppleGameCenterTest {
    private val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    private val now = 1_800_000_000_000L
    private val apple = AppleKeys { pair.public }

    private fun signed(
        teamPlayerId: String = "T:_player",
        bundleId: String = "io.ntole.kvizic",
        timestamp: Long = now,
        publicKeyUrl: String = "https://static.gc.apple.com/public-key/gc-prod-11.cer",
    ): GameCenterSignInRequest {
        val salt = byteArrayOf(7, 1, 9, 4)
        val signature =
            Signature.getInstance("SHA256withRSA").run {
                initSign(pair.private)
                update(teamPlayerId.encodeToByteArray())
                update(bundleId.encodeToByteArray())
                update(ByteBuffer.allocate(Long.SIZE_BYTES).putLong(timestamp).array())
                update(salt)
                sign()
            }
        val base64 = Base64.getEncoder()
        return GameCenterSignInRequest(
            teamPlayerId = teamPlayerId,
            bundleId = bundleId,
            publicKeyUrl = publicKeyUrl,
            signature = base64.encodeToString(signature),
            salt = base64.encodeToString(salt),
            timestamp = timestamp,
            displayName = "Nick",
        )
    }

    private class Case(
        val name: String,
        val proof: GameCenterSignInRequest,
        val expected: GameCenterAnswer,
        val keys: AppleKeys? = null,
    )

    @Test
    fun `a sign-in names its player only when Apple's signature holds`() =
        runBlocking {
            val good = signed()
            val refused = GameCenterAnswer.Refused
            val cases =
                listOf(
                    Case("Apple's signature", good, GameCenterAnswer.Player("T:_player")),
                    Case(
                        "the dev build",
                        signed(bundleId = "io.ntole.kvizic.dev"),
                        GameCenterAnswer.Player("T:_player"),
                    ),
                    Case("another player", good.copy(teamPlayerId = "T:_other"), refused),
                    Case("the other build's bundle id", good.copy(bundleId = "io.ntole.kvizic.dev"), refused),
                    Case("another timestamp", good.copy(timestamp = now + 1), refused),
                    Case("another salt", good.copy(salt = Base64.getEncoder().encodeToString(byteArrayOf(1))), refused),
                    Case("a signature not in base64", good.copy(signature = "not base64!"), refused),
                    Case("another app", signed(bundleId = "com.example.game"), refused),
                    Case("a stale timestamp", signed(timestamp = now - AppleGameCenter.MAX_AGE_MILLIS - 1), refused),
                    Case("a timestamp ahead", signed(timestamp = now + AppleGameCenter.MAX_AGE_MILLIS + 1), refused),
                    Case("plain http", signed(publicKeyUrl = "http://static.gc.apple.com/k.cer"), refused),
                    Case(
                        "a host named like Apple's",
                        signed(publicKeyUrl = "https://static.gc.apple.com.example.com/k.cer"),
                        refused,
                    ),
                    Case("a host ending in apple.com", signed(publicKeyUrl = "https://notapple.com/k.cer"), refused),
                    Case(
                        "a user before Apple's host",
                        signed(publicKeyUrl = "https://static.gc.apple.com@example.com/k.cer"),
                        refused,
                    ),
                    Case("another port", signed(publicKeyUrl = "https://static.gc.apple.com:8443/k.cer"), refused),
                    Case("no key at the URL", good, refused, keys = { null }),
                    Case(
                        "Apple not answering",
                        good,
                        GameCenterAnswer.Unavailable,
                        keys = { throw IOException("down") },
                    ),
                )
            for (case in cases) {
                val answer = AppleGameCenter(case.keys ?: apple, now = { now }).playerOf(case.proof)
                assertEquals(case.expected, answer, case.name)
            }
        }
}
