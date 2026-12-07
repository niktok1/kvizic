package io.ntole.kvizic.services

import io.ntole.kvizic.core.domain.playgames.GameService
import io.ntole.kvizic.core.domain.playgames.PlayGames
import io.ntole.kvizic.core.domain.playgames.SignInProof
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.Foundation.NSBundle
import platform.Foundation.NSError
import platform.Foundation.base64EncodedStringWithOptions
import platform.GameKit.GKLocalPlayer
import platform.GameKit.setAuthenticateHandler
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Apple's Game Center on this iPhone, as [PlayGames] is Play Games on Android: GameKit signs the player in by
 * itself once the game asks, which the first [isAuthenticated] does. When GameKit hands over its own sign-in
 * screen instead, the game shows it once by itself and any later one on a tap ([signIn]). Backing out of it
 * leaves a guest: GameKit asks no more in that launch, and the phone's Settings sign the player in.
 *
 * Everything runs on the main thread, where GameKit answers.
 */
internal class IosGameCenter : PlayGames {
    override val available: Boolean = true

    override val service: GameService = GameService.GAME_CENTER

    override var lastFailure: String? = null
        private set

    private val player get() = GKLocalPlayer.localPlayer
    private val answers = MutableStateFlow(0)
    private var started = false
    private var shownByItself = false
    private var screen: UIViewController? = null

    override suspend fun isAuthenticated(): Boolean =
        withContext(Dispatchers.Main) {
            if (!started) authenticate()
            if (!shownByItself && screen != null) {
                shownByItself = true
                show()
            }
            player.isAuthenticated()
        }

    override suspend fun signIn(): Boolean =
        withContext(Dispatchers.Main) {
            if (!started) authenticate()
            show()
            player.isAuthenticated()
        }

    override suspend fun proof(): SignInProof? =
        withContext(Dispatchers.Main) {
            if (!player.isAuthenticated()) return@withContext null
            val bundleId = NSBundle.mainBundle.bundleIdentifier ?: return@withContext null
            suspendCancellableCoroutine { answered ->
                player.fetchItemsForIdentityVerificationSignature { url, signature, salt, timestamp, error ->
                    val proof =
                        if (url != null && signature != null && salt != null && error == null) {
                            SignInProof.GameCenter(
                                teamPlayerId = player.teamPlayerID,
                                bundleId = bundleId,
                                publicKeyUrl = url.absoluteString.orEmpty(),
                                signature = signature.base64EncodedStringWithOptions(0u),
                                salt = salt.base64EncodedStringWithOptions(0u),
                                timestamp = timestamp.toLong(),
                                nickname = player.alias,
                            )
                        } else {
                            fail(error)
                            null
                        }
                    answered.resume(proof)
                }
            }
        }

    /** Asks GameKit to sign the player in, as setting its handler does, and waits for its answer. */
    private suspend fun authenticate() {
        started = true
        val before = answers.value
        player.setAuthenticateHandler { controller, error ->
            screen = controller
            lastFailure = null
            if (controller == null && !player.isAuthenticated()) fail(error)
            answers.value += 1
        }
        withTimeoutOrNull(ANSWER_WAIT) { answers.first { it > before } }
    }

    /** Shows GameKit's sign-in screen over the game and waits for GameKit's answer once the player is done. */
    private suspend fun show() {
        val controller = screen ?: return
        screen = null
        val top = topController() ?: return
        val before = answers.value
        top.presentViewController(controller, animated = true, completion = null)
        withTimeoutOrNull(SCREEN_WAIT) { answers.first { it > before } }
    }

    private fun topController(): UIViewController? {
        val window =
            UIApplication.sharedApplication.connectedScenes
                .filterIsInstance<UIWindowScene>()
                .flatMap { it.windows.filterIsInstance<UIWindow>() }
                .firstOrNull { it.isKeyWindow() }
        var top = window?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }

    private fun fail(error: NSError?) {
        lastFailure = error?.let { "GK_${it.code}" } ?: "NOT_AUTHENTICATED"
    }

    private companion object {
        val ANSWER_WAIT = 20.seconds
        val SCREEN_WAIT = 5.minutes
    }
}
