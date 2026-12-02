package io.ntole.kvizic.design.avatar

import androidx.compose.ui.graphics.drawscope.DrawScope
import io.ntole.kvizic.design.avatar.wear.FrameRing
import io.ntole.kvizic.design.avatar.wear.autumnFrame
import io.ntole.kvizic.design.avatar.wear.crayonsFrame
import io.ntole.kvizic.design.avatar.wear.doilyFrame
import io.ntole.kvizic.design.avatar.wear.doughnutFrame
import io.ntole.kvizic.design.avatar.wear.fairyLightsFrame
import io.ntole.kvizic.design.avatar.wear.honeycombFrame
import io.ntole.kvizic.design.avatar.wear.lilyFrame
import io.ntole.kvizic.design.avatar.wear.peppersFrame
import io.ntole.kvizic.design.avatar.wear.recordFrame
import io.ntole.kvizic.design.avatar.wear.scarfFrame
import io.ntole.kvizic.design.avatar.wear.springFrame
import io.ntole.kvizic.design.avatar.wear.swimRingFrame
import io.ntole.kvizic.design.skin.AvatarPalette
import kotlin.math.max

/**
 * The frames an avatar may wear in place of the plain ring everybody has, by id: everyday things friends know, each
 * its own shape and none worth more than another, drawn by hand round the avatar's edge in the skin's
 * [AvatarPalette], so they look drawn by the hand that drew the animals and every skin tints them. Each covers the
 * whole band the plain ring takes, some growing in over the animal's edge where the motif needs it, and stays inside
 * the avatar's box; the small things on one (blossoms, lights, a duck, a knot, lily pads) keep off the top, where a
 * host's crown stands, and the bottom end, where the level's badge sits. Any other id, a newer server's, draws
 * nothing, so the plain ring shows.
 */
object FrameArt {
    const val SPRING: String = "frame.spring"
    const val SWIM_RING: String = "frame.swimring"
    const val AUTUMN: String = "frame.autumn"
    const val SCARF: String = "frame.scarf"
    const val LIGHTS: String = "frame.lights"
    const val DOUGHNUT: String = "frame.donut"
    const val DOILY: String = "frame.doily"
    const val LILY: String = "frame.lily"
    const val RECORD: String = "frame.record"
    const val CRAYONS: String = "frame.crayons"
    const val PEPPERS: String = "frame.peppers"
    const val HONEYCOMB: String = "frame.honeycomb"

    /** The frames this build draws, in the shop's order. */
    val DRAWN: List<String> =
        listOf(SPRING, SWIM_RING, AUTUMN, SCARF, LIGHTS, DOUGHNUT, DOILY, LILY) +
            listOf(RECORD, CRAYONS, PEPPERS, HONEYCOMB)

    /** Whether [id] has a drawing of its own here. */
    fun isDrawn(id: String): Boolean = id in DRAWN

    /**
     * Frame [id] round the edge of this scope, an avatar's box: over the [band], in pixels, its plain ring takes,
     * and on a large avatar a little more, in [palette]. Nothing for an id not drawn here.
     */
    fun DrawScope.drawFrame(
        id: String,
        band: Float,
        palette: AvatarPalette,
    ) {
        val outer = size.minDimension / 2
        val ring = FrameRing(center, outer, max(band, outer * (THICK[id] ?: WIDE)))
        if (ring.inner <= 0f) return
        when (id) {
            SPRING -> springFrame(ring, palette)
            SWIM_RING -> swimRingFrame(ring, palette)
            AUTUMN -> autumnFrame(ring, palette)
            SCARF -> scarfFrame(ring, palette)
            LIGHTS -> fairyLightsFrame(ring, palette)
            DOUGHNUT -> doughnutFrame(ring, palette)
            DOILY -> doilyFrame(ring, palette)
            LILY -> lilyFrame(ring, palette)
            RECORD -> recordFrame(ring, palette)
            CRAYONS -> crayonsFrame(ring, palette)
            PEPPERS -> peppersFrame(ring, palette)
            HONEYCOMB -> honeycombFrame(ring, palette)
        }
    }

    private const val WIDE = 0.18f
    private val THICK =
        mapOf(
            SWIM_RING to 0.28f,
            AUTUMN to 0.24f,
            SCARF to 0.24f,
            DOUGHNUT to 0.28f,
            RECORD to 0.28f,
            PEPPERS to 0.28f,
            HONEYCOMB to 0.24f,
        )
}
