package io.ntole.kvizic.design.skin

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * A metal a coin is struck in: its [face], and the [shade] of its rim, its beads and its К. A skin tints it by
 * changing these alone.
 */
@Immutable
data class Metal(
    val face: Color,
    val shade: Color,
)
