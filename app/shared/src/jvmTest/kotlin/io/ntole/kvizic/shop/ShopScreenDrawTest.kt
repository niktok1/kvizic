package io.ntole.kvizic.shop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.stringsOf
import io.ntole.kvizic.navigation.BackTopBar
import io.ntole.kvizic.renderSettled
import io.ntole.kvizic.testThread
import io.ntole.kvizic.theme.GameTheme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class ShopScreenDrawTest {
    @Test
    fun `the shop cuts no word on a small phone, nor at a large font in any language`() {
        val stills =
            listOf(
                "avatar" to STATE.copy(tab = ShopItemKind.AVATAR, selected = AvatarArt.SHOP.first()),
                "frame" to STATE.copy(tab = ShopItemKind.FRAME, selected = FrameArt.DRAWN.first()),
                "crown" to STATE.copy(tab = ShopItemKind.CROWN, selected = CrownArt.DRAWN[3]),
                "short" to STATE.copy(tab = ShopItemKind.FRAME, selected = FrameArt.DRAWN[1], explaining = true),
            )
        val runs =
            Skins.ALL.flatMap { skin -> stills.map { Run(skin, Language.DEFAULT, it, 1f) } } +
                Language.entries.flatMap { language -> stills.map { Run(Skins.Default, language, it, LARGE_FONT) } }
        runs.forEach { (skin, language, still, fontScale) ->
            val (name, state) = still
            val where = "${skin.id} ${language.tag} $name at $fontScale"
            val scene =
                ImageComposeScene(
                    width = 360,
                    height = 640,
                    density = Density(1f, fontScale),
                    coroutineContext = testThread(),
                ) {
                    GameTheme(language, skin) {
                        Stage(Modifier.fillMaxSize()) {
                            Column(Modifier.fillMaxSize()) {
                                BackTopBar(
                                    onBack = {},
                                    title = stringsOf(language).economy.shop,
                                    actions = { Balance(COINS, onClick = {}) },
                                )
                                Box(Modifier.weight(1f)) { ShopScreen(state, ShopActions()) }
                            }
                        }
                    }
                }
            try {
                val image = scene.renderSettled()
                System.getenv("KVIZIC_DESIGN_DIR")?.takeIf { it.isNotBlank() }?.let(::File)?.let { directory ->
                    directory.mkdirs()
                    File(directory, "shop-${skin.id}-${language.tag}-$name-$fontScale.png")
                        .writeBytes(checkNotNull(image.encodeToData()).bytes)
                }
                assertEquals(emptyList(), scene.cutTexts(), "$where: cut")
            } finally {
                scene.close()
            }
        }
    }

    private data class Run(
        val skin: Skin,
        val language: Language,
        val still: Pair<String, ShopState>,
        val fontScale: Float,
    )

    private companion object {
        const val COINS = 170
        const val LARGE_FONT = 1.3f

        val ITEMS =
            FrameArt.DRAWN.map { ShopItem(it, ShopItemKind.FRAME, 200) } +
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
