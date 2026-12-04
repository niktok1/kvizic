package io.ntole.kvizic.update

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler
import io.ntole.kvizic.about.openIfAble
import platform.Foundation.NSBundle

/**
 * The game's page in the App Store, by the id the `KVIZIC_APP_STORE_ID` Info.plist key holds, which the build
 * setting of the same name in `Config.xcconfig` fills in; none while that is blank, so the screen says only
 * that a new version is available.
 */
@Composable
internal actual fun rememberUpdateButton(): UpdateButton? {
    val uris = LocalUriHandler.current
    return remember(uris) {
        appStoreId()?.let { id -> UpdateButton(UpdateWay.STORE) { uris.openIfAble("$APP_STORE_PAGE$id") } }
    }
}

private fun appStoreId(): String? =
    NSBundle.mainBundle
        .objectForInfoDictionaryKey(APP_STORE_ID_KEY)
        ?.toString()
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

private const val APP_STORE_ID_KEY = "KVIZIC_APP_STORE_ID"
private const val APP_STORE_PAGE = "https://apps.apple.com/app/id"
