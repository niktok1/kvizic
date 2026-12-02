package io.ntole.kvizic.design.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import io.ntole.kvizic.design.avatar.wear.CROWN_GRID
import io.ntole.kvizic.design.avatar.wear.beanieCrown
import io.ntole.kvizic.design.avatar.wear.cardsCrown
import io.ntole.kvizic.design.avatar.wear.chefHatCrown
import io.ntole.kvizic.design.avatar.wear.daisiesCrown
import io.ntole.kvizic.design.avatar.wear.dzezvaCrown
import io.ntole.kvizic.design.avatar.wear.honeyJarCrown
import io.ntole.kvizic.design.avatar.wear.nestCrown
import io.ntole.kvizic.design.avatar.wear.paperHatCrown
import io.ntole.kvizic.design.avatar.wear.partyHatCrown
import io.ntole.kvizic.design.avatar.wear.strawHatCrown
import io.ntole.kvizic.design.avatar.wear.toadstoolCrown
import io.ntole.kvizic.design.skin.AvatarPalette

/**
 * The crowns a host may wear on their head in place of the plain one everybody hosts in, by id: everyday things
 * friends know, a daisy chain to a jar of honey, each its own silhouette and none worth more than another, drawn by
 * hand on a 24 by 24 grid in the skin's [AvatarPalette], each in a few flat colours edged in its ink. Every one sits
 * on the head, so the host is still the one with something on theirs. Any other id, a newer server's, draws nothing
 * here, so the plain crown shows.
 */
object CrownArt {
    const val DAISIES: String = "crown.daisies"
    const val STRAW_HAT: String = "crown.hat"
    const val TOADSTOOL: String = "crown.mushroom"
    const val BEANIE: String = "crown.beanie"
    const val PARTY_HAT: String = "crown.party"
    const val DZEZVA: String = "crown.dzezva"
    const val CARDS: String = "crown.cards"
    const val NEST: String = "crown.nest"
    const val PAPER_HAT: String = "crown.paper"
    const val CHEF_HAT: String = "crown.chef"
    const val HONEY_JAR: String = "crown.honey"

    /** The crowns this build draws, in the shop's order. */
    val DRAWN: List<String> =
        listOf(DAISIES, STRAW_HAT, TOADSTOOL, BEANIE, PARTY_HAT, DZEZVA, CARDS, NEST, PAPER_HAT, CHEF_HAT, HONEY_JAR)

    /** Whether [id] has a drawing of its own here. */
    fun isDrawn(id: String): Boolean = id in DRAWN

    /** Crown [id] over this scope, the box the plain crown stands in above a host's head, in [palette]. */
    fun DrawScope.drawCrown(
        id: String,
        palette: AvatarPalette,
    ) {
        if (!isDrawn(id)) return
        val unit = size.minDimension / CROWN_GRID
        withTransform({
            translate((size.width - size.minDimension) / 2, (size.height - size.minDimension) / 2)
            scale(unit, unit, pivot = Offset.Zero)
        }) {
            when (id) {
                DAISIES -> daisiesCrown(palette)
                STRAW_HAT -> strawHatCrown(palette)
                TOADSTOOL -> toadstoolCrown(palette)
                BEANIE -> beanieCrown(palette)
                PARTY_HAT -> partyHatCrown(palette)
                DZEZVA -> dzezvaCrown(palette)
                CARDS -> cardsCrown(palette)
                NEST -> nestCrown(palette)
                PAPER_HAT -> paperHatCrown(palette)
                CHEF_HAT -> chefHatCrown(palette)
                HONEY_JAR -> honeyJarCrown(palette)
            }
        }
    }
}
