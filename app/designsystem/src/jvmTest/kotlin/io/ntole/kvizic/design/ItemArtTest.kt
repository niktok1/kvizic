package io.ntole.kvizic.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import io.ntole.kvizic.design.avatar.CrownArt
import io.ntole.kvizic.design.avatar.FrameArt
import io.ntole.kvizic.design.component.CrownAlone
import io.ntole.kvizic.design.component.FrameAlone
import io.ntole.kvizic.design.skin.KvizicSkin
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.skin.Skin
import io.ntole.kvizic.design.skin.Skins
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every frame and every crown drawn alone, in every skin, each its own and an unknown one as the plain one; with
 * `KVIZIC_DESIGN_DIR` set, a sheet of them at a shop card's size and at a seat's is written there.
 */
class ItemArtTest {
    @Test
    fun `every frame and crown drawn alone is its own, an unknown one the plain one, in every skin`() {
        val kinds: List<Pair<List<String>, @Composable (String?, Modifier) -> Unit>> =
            listOf(
                FrameArt.DRAWN to { id, modifier -> FrameAlone(id, modifier) },
                CrownArt.DRAWN to { id, modifier -> CrownAlone(id, modifier) },
            )
        Skins.ALL.forEach { skin ->
            kinds.forEach { (ids, alone) ->
                val plain = pixels(skin) { alone(null, it) }
                val each = ids.map { id -> pixels(skin) { alone(id, it) } }
                assertTrue(plain.any { it != 0 }, "${skin.id}: the plain one of $ids draws nothing")
                assertEquals(ids.size + 1, (each + listOf(plain)).toSet().size, "${skin.id}: two of $ids draw alike")
                assertEquals(
                    plain,
                    pixels(skin) { alone(UNKNOWN, it) },
                    "${skin.id}: an unknown id is not the plain one",
                )
            }
            val scene =
                stageScene(skin, SHEET_WIDTH, SHEET_HEIGHT, density = 2f) {
                    val space = KvizicTheme.space
                    Column(Modifier.padding(space.lg), verticalArrangement = Arrangement.spacedBy(space.md)) {
                        kinds.forEach { (ids, alone) ->
                            listOf(space.avatar.xl, space.avatar.md).forEach { size ->
                                Row(horizontalArrangement = Arrangement.spacedBy(space.md)) {
                                    (listOf(null) + ids).forEach { id -> alone(id, Modifier.size(size)) }
                                }
                            }
                        }
                    }
                }
            try {
                writeDesign("item-art-${skin.id}", scene.renderUpTo(SETTLED))
            } finally {
                scene.close()
            }
        }
    }

    private fun pixels(
        skin: Skin,
        content: @Composable (Modifier) -> Unit,
    ): List<Int> {
        val scene =
            ImageComposeScene(CANVAS, CANVAS, Density(1f), coroutineContext = testThread()) {
                KvizicSkin(skin) { content(Modifier.fillMaxSize()) }
            }
        return try {
            scene.renderAt(0)
            pixelsOf(scene.render(0)).toList()
        } finally {
            scene.close()
        }
    }

    private companion object {
        const val CANVAS = 96
        const val SHEET_WIDTH = 1_400
        const val SHEET_HEIGHT = 840
        const val SETTLED = 500L * MILLI
        const val UNKNOWN = "frame.unknown"
    }
}
