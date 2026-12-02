package io.ntole.kvizic.howtoplay

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf

/** A part of a real screen that a How to play card can light. */
internal enum class Spot { QUICK_PLAY, CODE, ROOM_CODE, INVITE, START, CLOCK, QUESTION, ANSWERS, BOARD }

/** Where each [Spot] of the screen a card draws stands, in the window's coordinates. */
@Stable
internal class Spots {
    val places = mutableStateMapOf<Spot, Rect>()
}

/** The [Spots] a card's screen reports to; none on the real screens, where [spot] does nothing. */
internal val LocalSpots = staticCompositionLocalOf<Spots?> { null }

/** Reports where this element stands as [spot], when a How to play card draws the screen. */
internal fun Modifier.spot(spot: Spot): Modifier = this then SpotElement(spot)

private data class SpotElement(
    val spot: Spot,
) : ModifierNodeElement<SpotNode>() {
    override fun create(): SpotNode = SpotNode(spot)

    override fun update(node: SpotNode) {
        node.spot = spot
    }
}

private class SpotNode(
    var spot: Spot,
) : Modifier.Node(),
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        currentValueOf(LocalSpots)?.places?.set(spot, coordinates.boundsInRoot())
    }
}
