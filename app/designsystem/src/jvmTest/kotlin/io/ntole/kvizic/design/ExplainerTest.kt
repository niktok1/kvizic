package io.ntole.kvizic.design

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import io.ntole.kvizic.design.component.ButtonKind
import io.ntole.kvizic.design.component.ButtonSize
import io.ntole.kvizic.design.component.Explainer
import io.ntole.kvizic.design.component.ExplainerBox
import io.ntole.kvizic.design.component.Explanation
import io.ntole.kvizic.design.component.LevelBar
import io.ntole.kvizic.design.component.StageButton
import io.ntole.kvizic.design.component.explainedBy
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.skin.Skins
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The bubble that says what a thing is, in every skin: whole under what it explains at the box's top and over it
 * lower down, inside the box at a large font, and gone at a tap anywhere but on what it explains, a tap that still
 * lands. With `KVIZIC_DESIGN_DIR` set, each is written there for the owner to judge.
 */
class ExplainerTest {
    @Test
    fun `a bubble stands whole under what it explains at the top and over it lower down, at a large font too`() {
        Skins.ALL.forEach { skin ->
            listOf(1f, LARGE_FONT).forEach { fontScale ->
                listOf("start" to START, "end" to END, "foot" to FOOT).forEach { (place, key) ->
                    val explainer = Explainer()
                    explainer.toggle(key)
                    val scene = stageScene(skin, WIDTH, HEIGHT, DENSITY, fontScale) { Board(explainer) }
                    val case = "${skin.id} $fontScale $key"
                    try {
                        writeDesign(
                            "explainer-${skin.id}-${(fontScale * 100).toInt()}-$place",
                            scene.renderUpTo(SETTLED),
                        )
                        val bubble = scene.bounds(TEXT)
                        val anchor = scene.bounds(key)
                        if (key == FOOT) {
                            assertTrue(bubble.bottom <= anchor.top, "$case: $bubble is not over $anchor")
                        } else {
                            assertTrue(bubble.top >= anchor.bottom, "$case: $bubble is not under $anchor")
                        }
                        assertTrue(
                            bubble.left >= 0 && bubble.top >= 0 && bubble.right <= WIDTH && bubble.bottom <= HEIGHT,
                            "$case: $bubble leaves the box",
                        )
                        assertEquals(emptyList(), scene.cutTexts(), case)
                    } finally {
                        scene.close()
                    }
                }
            }
        }
    }

    @Test
    fun `a tap on what it explains toggles a bubble, on the bubble closes it, and elsewhere closes it and lands`() {
        Skins.ALL.forEach { skin ->
            val explainer = Explainer()
            var nexts = 0
            val scene = stageScene(skin, WIDTH, HEIGHT, DENSITY) { Board(explainer) { nexts++ } }
            var time = SETTLED

            fun touch(at: Offset) {
                listOf(PointerEventType.Press, PointerEventType.Release).forEach { event ->
                    scene.sendPointerEvent(event, at, type = PointerType.Touch)
                    repeat(TOUCH_FRAMES) {
                        time += FRAME
                        scene.renderAt(time)
                    }
                }
            }
            try {
                scene.renderUpTo(SETTLED)
                listOf(
                    Triple(START, START, 0),
                    Triple(START, null, 0),
                    Triple(START, START, 0),
                    Triple(END, END, 0),
                    Triple(NEXT, null, 1),
                    Triple(END, END, 1),
                    Triple(TEXT, null, 1),
                    Triple(NEXT, null, 2),
                ).forEachIndexed { step, (tapped, open, landed) ->
                    touch(scene.bounds(tapped).center)
                    assertEquals(open, explainer.open, "${skin.id} step $step: a tap on $tapped")
                    assertEquals(landed, nexts, "${skin.id} step $step: taps that landed")
                }
            } finally {
                scene.close()
            }
        }
    }

    @Composable
    private fun Board(
        explainer: Explainer,
        onNext: () -> Unit = {},
    ) {
        val space = KvizicTheme.space
        ExplainerBox(
            explainer,
            explanationOf = { key -> Explanation(TEXT, key) },
            modifier = Modifier.fillMaxSize().padding(space.md),
            footer = { LevelBar(PROGRESS, Modifier.fillMaxWidth().padding(top = space.xs)) },
        ) {
            PLACES.forEach { (key, where) ->
                StageButton(
                    key,
                    onClick = { explainer.toggle(key) },
                    modifier = Modifier.align(where).explainedBy(explainer, key),
                    kind = ButtonKind.SECONDARY,
                    size = ButtonSize.SMALL,
                )
            }
            StageButton(NEXT, onNext, Modifier.align(Alignment.Center).fillMaxWidth())
        }
    }

    private fun ImageComposeScene.bounds(text: String): Rect =
        nodes().single { text in it.texts && (text == TEXT || TEXT !in it.texts) }.boundsInRoot

    private companion object {
        const val WIDTH = 720
        const val HEIGHT = 1_280
        const val DENSITY = 2f
        const val LARGE_FONT = 1.3f
        const val SETTLED = 500L * MILLI
        const val PROGRESS = 0.4f
        const val TOUCH_FRAMES = 30
        const val START = "Време"
        const val END = "Тежина"
        const val FOOT = "Минус"
        const val NEXT = "Даље"
        const val TEXT = "Свако питање траје 15 секунди. Ко одговори брже, добија више поена."
        val PLACES = listOf(START to Alignment.TopStart, END to Alignment.TopEnd, FOOT to Alignment.BottomCenter)
    }
}
