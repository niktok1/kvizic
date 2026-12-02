package io.ntole.kvizic.design.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import io.ntole.kvizic.design.avatar.CrownArt
import io.ntole.kvizic.design.avatar.FrameArt
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.skin.KvizicTheme

/**
 * Frame [id] alone, as an [Avatar] wears it, round an empty disc in the colour of [seat], filling the box this element
 * is given: the plain ring everybody wears for null or an id this build does not draw ([FrameArt]). Under a frame the
 * disc is cut to the box's circle, so at any size none of it shows past the frame.
 */
@Composable
fun FrameAlone(
    id: String?,
    modifier: Modifier = Modifier,
    seat: Int = 0,
) {
    val skin = KvizicTheme.skin
    val part = skin.parts.avatar
    val disc = skin.colors.seat(seat)
    Spacer(
        modifier.drawBehind {
            if (id != null && FrameArt.isDrawn(id)) {
                clipPath(Path().apply { addOval(size.toRect()) }) { with(part) { drawUnder(disc, false) } }
                with(FrameArt) { drawFrame(id, part.artInset.toPx(), skin.avatarPalette) }
            } else {
                with(part) {
                    drawUnder(disc, false)
                    drawOver(disc, false)
                }
            }
        },
    )
}

/**
 * Crown [id] alone, as a host wears it over their [Avatar], filling the box this element is given: the plain crown
 * for null or an id this build does not draw ([CrownArt]).
 */
@Composable
fun CrownAlone(
    id: String?,
    modifier: Modifier = Modifier,
) {
    val skin = KvizicTheme.skin
    val plain = rememberVectorPainter(KvizicIcons.Crown)
    val tint = ColorFilter.tint(skin.parts.avatar.hostCrown)
    Spacer(
        modifier.drawBehind {
            if (id != null && CrownArt.isDrawn(id)) {
                with(CrownArt) { drawCrown(id, skin.avatarPalette) }
            } else {
                val side = size.minDimension
                translate((size.width - side) / 2, (size.height - side) / 2) {
                    with(plain) { draw(Size(side, side), colorFilter = tint) }
                }
            }
        },
    )
}
