package io.ntole.kvizic.howtoplay

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.design.component.AnswerTileState
import io.ntole.kvizic.design.component.ButtonSize
import io.ntole.kvizic.design.component.Explainer
import io.ntole.kvizic.design.component.ExplainerBox
import io.ntole.kvizic.design.component.Explanation
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.StageButton
import io.ntole.kvizic.design.component.explainedBy
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.cued
import io.ntole.kvizic.language.LocalStrings
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * How the game is played, on five cards swiped through or stepped through with Next: each the game's own screen,
 * drawn whole from a sample room under a veil, the part it tells of left clear and ringed, and a bubble over it
 * with a title and a line or two. Getting into a game, playing with friends, a question read, the others' picks,
 * and the points. A new install's first screen, and Settings' way back to it.
 *
 * [onSkip] leaves the cards from any of them, [onPlay] from the last. [firstCard] is the card shown first.
 */
@Composable
fun HowToPlayScreen(
    onSkip: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    firstCard: Int = 0,
) {
    val words = LocalStrings.current.howToPlay
    val cards =
        listOf(
            Card(Scene.HOME, listOf(Spot.QUICK_PLAY, Spot.CODE), words.joinTitle, words.joinBody, Spot.QUICK_PLAY),
            Card(
                Scene.LOBBY,
                listOf(Spot.INVITE, Spot.START, Spot.ROOM_CODE),
                words.roomTitle,
                words.roomBody,
                Spot.INVITE,
            ),
            Card(Scene.QUESTION, listOf(Spot.QUESTION, Spot.CLOCK), words.questionTitle, words.questionBody),
            Card(Scene.PICKS, listOf(Spot.ANSWERS), words.picksTitle, words.picksBody),
            Card(Scene.REVEAL, listOf(Spot.BOARD), words.pointsTitle, words.pointsBody),
        )
    val pager = rememberPagerState(firstCard) { cards.size }
    HorizontalPager(state = pager, modifier = modifier.fillMaxSize()) { page ->
        CardPage(cards[page], page, pager, onSkip, onPlay)
    }
}

private class Card(
    val scene: Scene,
    val spots: List<Spot>,
    val title: String,
    val body: String,
    val tap: Spot? = null,
)

/** [card], the [page]th of [pager]'s, its bubble pinned at its first spot, with the dots, Skip and Next. */
@Composable
private fun CardPage(
    card: Card,
    page: Int,
    pager: PagerState,
    onSkip: () -> Unit,
    onPlay: () -> Unit,
) {
    val skin = KvizicTheme.skin
    val space = skin.space
    val ink = skin.parts.tile.content(AnswerTileState.IDLE)
    val words = LocalStrings.current.howToPlay
    val scope = rememberCoroutineScope()
    val last = page == pager.pageCount - 1
    val next =
        if (last) {
            tapped("how_to_play.play", onClick = onPlay)
        } else {
            tapped("how_to_play.next") { scope.launch { pager.animateScrollToPage(page + 1) } }
        }
    val skip = cued(Cue.TAP_SOFT, tapped("how_to_play.skip", onClick = onSkip))
    val spots = remember(card.scene) { Spots() }
    val explainer = remember { Explainer().apply { toggle(BUBBLE) } }
    var origin by remember { mutableStateOf(Offset.Zero) }
    ExplainerBox(
        explainer,
        explanationOf = { Explanation(card.body, card.title) },
        modifier = Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() },
        onBubbleTap = null,
        footer = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Dots(count = pager.pageCount, current = page)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .clickable(role = Role.Button, onClick = skip)
                        .heightIn(min = space.touchTarget)
                        .padding(horizontal = space.xs),
                    contentAlignment = Alignment.Center,
                ) {
                    KvizicText(
                        words.skip,
                        style = KvizicTheme.type.label,
                        color = ink,
                    )
                }
            }
            StageButton(
                if (last) words.play else words.next,
                onClick = next,
                modifier = Modifier.fillMaxWidth(),
                size = ButtonSize.SMALL,
            )
        },
    ) {
        Lit(card, spots, Modifier.fillMaxSize()) { SceneScreen(card.scene) }
        Layout(
            content = { Spacer(Modifier.explainedBy(explainer, BUBBLE)) },
            modifier = Modifier.matchParentSize(),
        ) { measurables, constraints ->
            val anchor = card.spots.firstNotNullOfOrNull { spots.places[it] }?.translate(-origin)
            val placeable =
                measurables.single().measure(
                    Constraints.fixed(anchor?.width?.roundToInt() ?: 0, anchor?.height?.roundToInt() ?: 0),
                )
            layout(constraints.maxWidth, constraints.maxHeight) {
                if (anchor != null) placeable.place(anchor.left.roundToInt(), anchor.top.roundToInt())
            }
        }
    }
}

/**
 * [screen], which says nothing to a screen reader and takes no tap, under the skin's veil but over [card]'s spots,
 * each ringed, and a tap's ripple running out from the one it taps.
 */
@Composable
private fun Lit(
    card: Card,
    spots: Spots,
    modifier: Modifier,
    screen: @Composable () -> Unit,
) {
    val skin = KvizicTheme.skin
    val space = skin.space
    val veil = skin.colors.veil
    val ring = skin.colors.onPageAccent
    val ripple =
        rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween(skin.motion.spinnerTurn * 2)))
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.onGloballyPositioned { origin = it.positionInRoot() }) {
        Box(Modifier.fillMaxSize().clearAndSetSemantics {}) {
            CompositionLocalProvider(LocalSpots provides spots) { screen() }
        }
        Spacer(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) {}
                .drawBehind {
                    val corner = CornerRadius(space.md.toPx())
                    val pad = space.xs.toPx()
                    val holes = card.spots.mapNotNull { spots.places[it]?.translate(-origin)?.inflate(pad) }
                    val cover =
                        Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(size.toRect())
                            holes.forEach { addRoundRect(RoundRect(it, corner)) }
                        }
                    drawPath(cover, veil)
                    val line = Stroke(space.stroke.toPx())
                    holes.forEach { drawRoundRect(ring, it.topLeft, it.size, corner, style = line) }
                    card.tap?.let { spots.places[it] }?.translate(-origin)?.let { tap ->
                        val grown = ripple.value
                        drawCircle(
                            ring.copy(alpha = 1f - grown),
                            radius = space.xl.toPx() * (RIPPLE_FROM + (1f - RIPPLE_FROM) * grown),
                            center = tap.center,
                            style = line,
                        )
                    }
                },
        )
    }
}

@Composable
private fun Dots(
    count: Int,
    current: Int,
) {
    val space = KvizicTheme.space
    val colors = KvizicTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(space.xs), modifier = Modifier.clearAndSetSemantics {}) {
        repeat(count) { index ->
            Box(
                Modifier
                    .size(space.sm)
                    .background(
                        if (index == current) colors.primary else colors.onPageMuted,
                        KvizicTheme.shapes.roundButton,
                    ),
            )
        }
    }
}

private const val BUBBLE = "how_to_play"

private const val RIPPLE_FROM = 0.3f
