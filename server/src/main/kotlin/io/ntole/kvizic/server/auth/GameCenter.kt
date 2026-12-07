package io.ntole.kvizic.server.auth

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.isSuccess
import io.ntole.kvizic.core.auth.GameCenterSignInRequest
import io.ntole.kvizic.server.db.Identities
import kotlinx.coroutines.CancellationException
import org.slf4j.LoggerFactory
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.PublicKey
import java.security.Signature
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import javax.naming.ldap.LdapName
import kotlin.math.abs

/** Who a Game Center sign-in names. */
sealed interface GameCenterAnswer {
    /** The Game Center player Apple signed for, by the id Apple gives them across this developer's games. */
    data class Player(
        val teamPlayerId: String,
    ) : GameCenterAnswer

    /** The signature does not hold, or it names another app, a moment long gone, or a key that is not Apple's. */
    data object Refused : GameCenterAnswer

    /** Apple's key could not be read. Already logged. */
    data object Unavailable : GameCenterAnswer
}

/** Checks a Game Center sign-in: [AppleGameCenter] in production. */
fun interface GameCenterVerifier {
    /** Never throws but for its caller's cancellation. */
    suspend fun playerOf(proof: GameCenterSignInRequest): GameCenterAnswer
}

/** Apple's public key at a URL already checked as Apple's: [DownloadedAppleKeys] in production. */
fun interface AppleKeys {
    /**
     * The key of the certificate at [url], or null when there is none worth trusting there: not found, not a
     * certificate, not Apple's, or out of date. Throws when Apple could not be asked.
     */
    suspend fun keyAt(url: Url): PublicKey?
}

/**
 * Checks a Game Center identity signature the way Apple says to. The key's URL is https on an apple.com host, the bundle
 * id one of [BUNDLE_IDS] and the timestamp within [MAX_AGE_MILLIS] of [now]. Then SHA256withRSA, over the player id and
 * the bundle id in UTF-8, the timestamp as a big-endian 64-bit number and the salt, holds under the key [keys] reads
 * from that URL. The https download is what proves the key is Apple's.
 *
 * A refusal is logged by its reason alone, never with the signature or the salt.
 */
class AppleGameCenter(
    private val keys: AppleKeys,
    private val now: () -> Long = System::currentTimeMillis,
) : GameCenterVerifier {
    override suspend fun playerOf(proof: GameCenterSignInRequest): GameCenterAnswer {
        val url = appleKeyUrl(proof.publicKeyUrl)
        val age = now() - proof.timestamp
        val refusal =
            when {
                proof.bundleId !in BUNDLE_IDS -> "another app's bundle id"
                !isSubject(proof.teamPlayerId) -> "a player id this server cannot keep"
                abs(age) > MAX_AGE_MILLIS -> "a timestamp ${age / 1_000} s old"
                url == null -> "a key URL that is not Apple's"
                proof.signature.length > MAX_SIGNATURE_LENGTH -> "an oversized signature"
                proof.salt.length > MAX_SALT_LENGTH -> "an oversized salt"
                else -> null
            }
        if (refusal != null || url == null) return refused(refusal)
        val key =
            try {
                keys.keyAt(url)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failed: Exception) {
                log.warn("Apple's Game Center key at $url could not be read: ${failed::class.java.simpleName}")
                return GameCenterAnswer.Unavailable
            }
        if (key == null) return refused("no Apple key at $url")
        if (!holds(proof, key)) return refused("a signature that does not hold")
        return GameCenterAnswer.Player(proof.teamPlayerId)
    }

    private fun refused(reason: String?): GameCenterAnswer {
        log.info("Refused a Game Center sign-in: $reason")
        return GameCenterAnswer.Refused
    }

    private fun holds(
        proof: GameCenterSignInRequest,
        key: PublicKey,
    ): Boolean =
        try {
            val decoder = Base64.getDecoder()
            Signature.getInstance("SHA256withRSA").run {
                initVerify(key)
                update(proof.teamPlayerId.encodeToByteArray())
                update(proof.bundleId.encodeToByteArray())
                update(ByteBuffer.allocate(Long.SIZE_BYTES).putLong(proof.timestamp).array())
                update(decoder.decode(proof.salt))
                verify(decoder.decode(proof.signature))
            }
        } catch (_: IllegalArgumentException) {
            false
        } catch (_: GeneralSecurityException) {
            false
        }

    private fun isSubject(id: String): Boolean =
        id.isNotEmpty() && id.length <= Identities.MAX_SUBJECT_LENGTH && id.all { it in '!'..'~' }

    companion object {
        /** The game's apps: the release, on prod, and the debug build, on dev. */
        val BUNDLE_IDS: Set<String> = setOf("io.ntole.kvizic", "io.ntole.kvizic.dev")

        /** How far a signature's timestamp may be from the server's clock, either way. */
        const val MAX_AGE_MILLIS: Long = 10 * 60 * 1_000L

        private const val MAX_URL_LENGTH = 512
        private const val MAX_SIGNATURE_LENGTH = 2_048
        private const val MAX_SALT_LENGTH = 256

        private val log = LoggerFactory.getLogger(AppleGameCenter::class.java)

        /** [text] as a URL Apple's key may be read from (https, port 443, on apple.com or under it), or null. */
        internal fun appleKeyUrl(text: String): Url? {
            if (text.length > MAX_URL_LENGTH) return null
            val url =
                try {
                    Url(text)
                } catch (_: Exception) {
                    return null
                }
            val host = url.host.lowercase()
            val apple = host == "apple.com" || host.endsWith(".apple.com")
            return url.takeIf { it.protocol == URLProtocol.HTTPS && it.port == 443 && it.user == null && apple }
        }
    }
}

/**
 * Reads Apple's key over [http] (a client with timeouts, [io.ntole.kvizic.server.google.googleHttpClient]): the X.509
 * certificate at the URL, trusted only while it names Apple Inc. as its organisation and is in date. Apple signs with a
 * certificate a year or more, so each one read is kept until it expires, a few at most.
 */
class DownloadedAppleKeys(
    private val http: HttpClient,
) : AppleKeys {
    private class Kept(
        val key: PublicKey,
        val until: Long,
    )

    private val kept = ConcurrentHashMap<Url, Kept>()

    override suspend fun keyAt(url: Url): PublicKey? {
        val now = System.currentTimeMillis()
        kept[url]?.takeIf { now < it.until }?.let { return it.key }
        val response = http.get(url)
        if (!response.status.isSuccess()) {
            log.info("Apple answered ${response.status.value} for the Game Center key at $url")
            return null
        }
        val certificate =
            try {
                CertificateFactory
                    .getInstance("X.509")
                    .generateCertificate(response.readRawBytes().inputStream()) as? X509Certificate
            } catch (_: CertificateException) {
                null
            }
        if (certificate == null || !namesApple(certificate) || !inDate(certificate)) {
            log.warn("The Game Center key at $url is not an Apple certificate in date")
            return null
        }
        if (kept.size >= MAX_KEPT) kept.clear()
        kept[url] = Kept(certificate.publicKey, certificate.notAfter.time)
        return certificate.publicKey
    }

    private fun namesApple(certificate: X509Certificate): Boolean {
        val names = LdapName(certificate.subjectX500Principal.name).rdns
        return names.any { it.type.equals("O", true) && it.value == "Apple Inc." }
    }

    private fun inDate(certificate: X509Certificate): Boolean =
        try {
            certificate.checkValidity()
            true
        } catch (_: CertificateException) {
            false
        }

    private companion object {
        const val MAX_KEPT = 8
        val log = LoggerFactory.getLogger(DownloadedAppleKeys::class.java)
    }
}
