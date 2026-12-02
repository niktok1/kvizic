package io.ntole.kvizic.shop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import io.ntole.kvizic.core.domain.player.NameSource
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.ShopItem
import io.ntole.kvizic.core.domain.player.ShopItemKind
import io.ntole.kvizic.cutTexts
import io.ntole.kvizic.design.avatar.AvatarArt
import io.ntole.kvizic.design.avatar.CrownArt
import io.ntole.kvizic.design.avatar.FrameArt
import io.ntole.kvizic.design.component.Stage
import io.ntole.kvizic.design.skin.Skin
import io.ntole.kvizic.design.skin.Skins
import io.ntole.kvizic.everyText
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.language.stringsOf
import io.ntole.kvizic.nodes
import io.ntole.kvizic.renderSettled
import io.ntole.kvizic.tap
import io.ntole.kvizic.testThread
import io.ntole.kvizic.texts
import io.ntole.kvizic.theme.GameTheme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShopScreenDrawTest {
    @Test
    fun `the shop cuts no word and moves nothing over its button, on a small phone and at a large font`() {
        val short = STATE.copy(tab = ShopItemKind.FRAME, selected = FrameArt.DRAWN[1])
        val stills =
            listOf(
                "avatar" to STATE.copy(tab = ShopItemKind.AVATAR, selected = AvatarArt.SHOP.first()),
                "frame" to STATE.copy(tab = ShopItemKind.FRAME),
                "crown" to STATE.copy(tab = ShopItemKind.CROWN),
                "buy" to STATE.copy(tab = ShopItemKind.CROWN, selected = CrownArt.DRAWN[3]),
                "worn" to STATE.copy(profile = STATE.profile?.copy(avatarId = AvatarArt.SHOP.first())),
                "short" to short,
                "bubble" to short,
                "coins" to short,
            )
        val runs =
            Skins.ALL.map { Run(it, Language.DEFAULT, 1f) } +
                Language.entries.map { Run(Skins.Default, it, LARGE_FONT) }
        runs.forEach { (skin, language, fontScale) ->
            val words = stringsOf(language).economy
            val tabs =
                stills.map { (name, state) ->
                    val where = "${skin.id} ${language.tag} $name at $fontScale"
                    val scene =
                        ImageComposeScene(
                            width = 360,
                            height = 640,
                            density = Density(1f, fontScale),
                            coroutineContext = testThread(),
                        ) {
                            GameTheme(language, skin) {
                                Stage(Modifier.fillMaxSize()) { ShopScreen(state, ShopActions()) }
                            }
                        }
                    try {
                        when (name) {
                            "bubble" -> words.missing.fill(words.coins.of(FRAME_PRICE - COINS, language))
                            "coins" -> "${words.coins.of(COINS, language)}, ${words.howToEarn}"
                            else -> null
                        }?.let {
                            scene.renderSettled()
                            scene.tap(it)
                            assertTrue(words.howToEarn in scene.everyText(), "$where: no bubble")
                        }
                        val image = scene.renderSettled()
                        if (name == "crown") {
                            assertTrue(words.crownNames.first() in scene.texts(), "$where: not on the first")
                        }
                        System.getenv("KVIZIC_DESIGN_DIR")?.takeIf { it.isNotBlank() }?.let(::File)?.let { directory ->
                            directory.mkdirs()
                            File(directory, "shop-${skin.id}-${language.tag}-$name-$fontScale.png")
                                .writeBytes(checkNotNull(image.encodeToData()).bytes)
                        }
                        assertEquals(emptyList(), scene.cutTexts(), "$where: cut")
                        scene.nodes().single { words.frames in it.texts }.boundsInRoot
                    } finally {
                        scene.close()
                    }
                }
            assertEquals(1, tabs.distinct().size, "${skin.id} ${language.tag} at $fontScale: the tabs moved, $tabs")
        }
    }

    private data class Run(
        val skin: Skin,
        val language: Language,
        val fontScale: Float,
    )

    private companion object {
        const val COINS = 170
        const val FRAME_PRICE = 200
        const val LARGE_FONT = 1.3f

        val ITEMS =
            FrameArt.DRAWN.map { ShopItem(it, ShopItemKind.FRAME, FRAME_PRICE) } +
                CrownArt.DRAWN.map { ShopItem(it, ShopItemKind.CROWN, 150) } +
                AvatarArt.SHOP.map { ShopItem(it, ShopItemKind.AVATAR, 400) }

        val STATE =
            ShopState(
                items = ITEMS,
                profile =
                    Profile(
                        playerId = "p1",
                        displayName = "Брзи Јеж",
                        nameSource = NameSource.GENERATED,
                        avatarId = "hedgehog",
                        playGamesLinked = false,
                        stats = PlayerStats(),
                        coins = COINS,
                        items = listOf(FrameArt.DRAWN.first(), CrownArt.DRAWN.first(), AvatarArt.SHOP.first()),
                        frameId = FrameArt.DRAWN.first(),
                    ),
            )
    }
}
