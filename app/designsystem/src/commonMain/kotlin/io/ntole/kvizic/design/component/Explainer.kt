package io.ntole.kvizic.design.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.toRect
import androidx.compose.ui.unit.toSize
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.cued
import kotlin.math.roundToInt

/** What a bubble says: its [title], when it has one, over its [text]. */
@Immutable
data class Explanation(
    val text: String,
    val title: String? = null,
)

/**
 * Which of a screen's explanations is open, by its key, one at most: the [ExplainerBox] shows it in a bubble over the
 * element marked [explainedBy] that key. A bubble opens only when the screen calls [toggle] from a tap.
 */
@Stable
class Explainer internal constructor(
    opened: String?,
) {
    constructor() : this(null)

    /** The key of the explanation open, or null while none is. */
    var open: String? by mutableStateOf(opened)
        private set

    internal val anchors = mutableStateMapOf<String, Rect>()

    internal var spared: List<Rect> = emptyList()

    /** Opens [key]'s explanation in place of any other, or closes it when it is the one open. */
    fun toggle(key: String) {
        open = if (open == key) null else key
    }

    /** Closes the explanation open. */
    fun close() {
        open = null
    }
}

/** An [Explainer] that keeps the key open through a rotation. */
@Composable
fun rememberExplainer(): Explainer = rememberSaveable(saver = ExplainerSaver) { Explainer() }

/**
 * [content] with [explainer]'s open explanation, as [explanationOf] gives it for the key, in a bubble over it: its
 * title over its text and [footer] under them, on a plate like an answer's tile with a plain button's face, its tail
 * at the element marked [explainedBy] the key. The bubble stands over the element where the box has room above it,
 * else under it, kept inside the box's width, and it moves nothing; it comes in in the draw alone. A key
 * [explanationOf] has nothing for closes.
 *
 * A tap on the bubble calls [onBubbleTap]. A tap anywhere else in the box but on the element closes it, and still
 * reaches what it landed on; a tap on the element is the screen's own, which toggles. A screen reader hears the
 * bubble as one button, its words. With no [onBubbleTap] the bubble is pinned: it takes no tap and stays open
 * whatever is tapped, for a bubble whose [footer] has buttons of its own, and a screen reader hears its words as
 * one text. The box belongs outside any scroll, so a scroll never cuts the bubble, which follows its element.
 */
@Composable
fun ExplainerBox(
    explainer: Explainer,
    explanationOf: (String) -> Explanation?,
    modifier: Modifier = Modifier,
    footer: @Composable ColumnScope.(key: String) -> Unit = {},
    onBubbleTap: (() -> Unit)? = explainer::close,
    content: @Composable BoxScope.() -> Unit,
) {
    val key = explainer.open
    val explanation = key?.let(explanationOf)
    if (key != null && explanation == null) SideEffect { explainer.close() }
    Box(if (onBubbleTap == null) modifier else modifier.pointerInput(explainer) { closeOnTapElsewhere(explainer) }) {
        content()
        if (key != null && explanation != null) {
            Bubble(explainer, key, explanation, { footer(key) }, onBubbleTap, Modifier.matchParentSize())
        }
    }
}

/**
 * Marks this element as what [explainer]'s explanation [key] points at: its bubble stands over or under it, and a tap
 * on it leaves the bubble to the element's own tap, which calls [Explainer.toggle] with [key].
 */
fun Modifier.explainedBy(
    explainer: Explainer,
    key: String,
): Modifier = this then AnchorElement(explainer, key)

@Composable
private fun Bubble(
    explainer: Explainer,
    key: String,
    explanation: Explanation,
    footer: @Composable ColumnScope.() -> Unit,
    onTap: (() -> Unit)?,
    modifier: Modifier,
) {
    val skin = KvizicTheme.skin
    val space = skin.space
    val colors = skin.colors
    val shown = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { shown.animateTo(1f, tween(skin.motion.settle)) }
    val plain = skin.parts.button.surface(ButtonKind.SECONDARY, ButtonSize.REGULAR, enabled = true)
    val tile = skin.parts.tile.surface(AnswerTileState.IDLE, 0)
    val look = tile.copy(decor = plain.decor)
    val words = skin.parts.tile.content(AnswerTileState.IDLE)
    Layout(
        modifier = modifier,
        content = {
            Column(
                Modifier
                    .raised(look, skin.depth, skin.motion)
                    .then(
                        if (onTap == null) {
                            Modifier.semantics(mergeDescendants = true) {}
                        } else {
                            Modifier.clickable(role = Role.Button, onClick = cued(Cue.TAP_SOFT, onTap))
                        },
                    ).padding(horizontal = space.md, vertical = space.sm),
            ) {
                explanation.title?.let { KvizicText(it, style = KvizicTheme.type.bodyStrong, color = words) }
                KvizicText(explanation.text, style = KvizicTheme.type.body, color = words)
                footer()
            }
            Spacer(
                Modifier.size(space.md, space.xs).drawBehind {
                    val tail =
                        Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width / 2, size.height)
                            close()
                        }
                    drawPath(tail, look.fill)
                    val line = space.strokeThin.toPx()
                    drawLine(colors.outline, Offset.Zero, Offset(size.width / 2, size.height), line)
                    drawLine(colors.outline, Offset(size.width, 0f), Offset(size.width / 2, size.height), line)
                },
            )
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val plate = measurables[0].measure(Constraints(maxWidth = (width * SHARE).roundToInt()))
        val tail = measurables[1].measure(Constraints())
        val seam = space.strokeThin.roundToPx()
        val corner = space.md.roundToPx()
        val rise = space.sm.toPx()
        layout(width, height) {
            val origin = coordinates?.positionInRoot() ?: return@layout
            val anchor = explainer.anchors[key]?.translate(-origin)
            explainer.spared = listOfNotNull(anchor)
            if (anchor == null || !anchor.overlaps(Rect(0f, 0f, width.toFloat(), height.toFloat()))) return@layout
            val top = anchor.top.roundToInt()
            val centre = anchor.left.roundToInt() + anchor.width.roundToInt() / 2
            val left = (centre - plate.width / 2).coerceIn(0, (width - plate.width).coerceAtLeast(0))
            val tailX =
                (centre - tail.width / 2).coerceIn(
                    left + corner - tail.width / 2,
                    left + plate.width - corner - tail.width / 2,
                )
            val above = top >= plate.height + tail.height - seam
            val tailY = if (above) top - tail.height else anchor.bottom.roundToInt()
            val plateY = if (above) tailY - plate.height + seam else tailY + tail.height - seam
            val away = if (above) rise else -rise
            explainer.spared = listOf(anchor, IntRect(left, plateY, left + plate.width, plateY + plate.height).toRect())
            plate.placeWithLayer(left, plateY) {
                alpha = shown.value
                translationY = (1f - shown.value) * away
            }
            tail.placeWithLayer(tailX, tailY) {
                alpha = shown.value
                translationY = (1f - shown.value) * away
                scaleY = if (above) 1f else -1f
            }
        }
    }
}

private suspend fun PointerInputScope.closeOnTapElsewhere(explainer: Explainer) =
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (explainer.open != null && explainer.spared.none { down.position in it }) explainer.close()
    }

private data class AnchorElement(
    val explainer: Explainer,
    val key: String,
) : ModifierNodeElement<AnchorNode>() {
    override fun create(): AnchorNode = AnchorNode(explainer, key)

    override fun update(node: AnchorNode) {
        val bounds = node.explainer.anchors.remove(node.key)
        node.explainer = explainer
        node.key = key
        bounds?.let { explainer.anchors[key] = it }
    }
}

private class AnchorNode(
    var explainer: Explainer,
    var key: String,
) : Modifier.Node(),
    GlobalPositionAwareModifierNode {
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        explainer.anchors[key] = Rect(coordinates.positionInRoot(), coordinates.size.toSize())
    }

    override fun onDetach() {
        explainer.anchors.remove(key)
    }
}

private val ExplainerSaver = Saver<Explainer, String>(save = { it.open }, restore = { Explainer(it) })

private const val SHARE = 0.8f
