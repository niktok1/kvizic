package io.ntole.kvizic.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.analytics.tappedAt
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.ShopItemKind
import io.ntole.kvizic.design.avatar.AvatarArt
import io.ntole.kvizic.design.avatar.CrownArt
import io.ntole.kvizic.design.avatar.FrameArt
import io.ntole.kvizic.design.component.Avatar
import io.ntole.kvizic.design.component.AvatarSize
import io.ntole.kvizic.design.component.Chip
import io.ntole.kvizic.design.component.ChipTone
import io.ntole.kvizic.design.component.KvizicIcon
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.Panel
import io.ntole.kvizic.design.component.PanelKind
import io.ntole.kvizic.design.component.SettingBubble
import io.ntole.kvizic.design.component.StageIconButton
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.cued
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.language.avatarName
import io.ntole.kvizic.language.failureText
import io.ntole.kvizic.navigation.SystemBack
import io.ntole.kvizic.shop.nameOf
import io.ntole.kvizic.shop.worn

internal val SLOTS = listOf(ShopItemKind.AVATAR, ShopItemKind.FRAME, ShopItemKind.CROWN, ShopItemKind.TITLE)

@Composable
internal fun Slots(
    state: HomeState,
    profile: Profile,
    onOpen: (ShopItemKind) -> Unit,
) {
    val space = KvizicTheme.space
    val titled = profile.achievements.any { it.earned && it.titled }
    var explained by rememberSaveable { mutableStateOf(false) }
    val open =
        tappedAt("profile.slot") { index ->
            if (SLOTS[index] == ShopItemKind.TITLE && !titled) explained = !explained else onOpen(SLOTS[index])
        }
    Box(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(space.sm)) {
            SLOTS.forEachIndexed { index, kind ->
                val said = "${slotName(kind)}: ${wornName(kind, state, profile)}"
                val tap = cued(Cue.TAP_SOFT) { open(index) }
                Panel(
                    Modifier
                        .weight(if (kind == ShopItemKind.TITLE) TITLE_WIDE else 1f)
                        .clearAndSetSemantics {
                            contentDescription = said
                            role = Role.Button
                            onClick {
                                tap()
                                true
                            }
                        }.clickable(onClick = tap),
                    padding = space.xs,
                ) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(space.xxs),
                    ) {
                        Box(Modifier.height(space.avatar.md + space.md), contentAlignment = Alignment.Center) {
                            ItemArt(kind, state.wornOf(kind, profile), seat = 0, wornName(kind, state, profile))
                        }
                        KvizicText(
                            slotName(kind),
                            style = KvizicTheme.type.caption,
                            color = KvizicTheme.colors.onRaisedMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (explained) {
            SettingBubble(
                title = slotName(ShopItemKind.TITLE),
                text = LocalStrings.current.profile.titlesFrom,
                index = SLOTS.lastIndex,
                count = SLOTS.size,
                gap = space.sm,
                onClose = tapped("profile.slot") { explained = false },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ItemArt(
    kind: ShopItemKind,
    id: String?,
    seat: Int,
    name: String,
) {
    val skin = KvizicTheme.skin
    val part = skin.parts.avatar
    val across = skin.space.avatar.md
    when (kind) {
        ShopItemKind.AVATAR -> {
            Avatar(id.orEmpty(), seat = seat, size = AvatarSize.MD)
        }

        ShopItemKind.FRAME -> {
            Spacer(
                Modifier.size(across).drawBehind {
                    with(part) { drawUnder(skin.colors.seat(0), dimmed = true) }
                    if (id != null) {
                        with(FrameArt) { drawFrame(id, part.artInset.toPx(), skin.metals, skin.avatarPalette.ink) }
                    }
                },
            )
        }

        ShopItemKind.CROWN -> {
            if (id != null && CrownArt.isDrawn(id)) {
                Spacer(
                    Modifier.size(across).drawBehind {
                        with(CrownArt) { drawCrown(id, skin.metals, skin.avatarPalette.ink) }
                    },
                )
            } else {
                KvizicIcon(KvizicIcons.Crown, contentDescription = null, tint = part.hostCrown, size = across)
            }
        }

        else -> {
            val chip = KvizicTheme.type.chip
            Chip(
                name,
                tone = if (id != null) ChipTone.ACCENT else ChipTone.NEUTRAL,
                autoSize = TextAutoSize.StepBased(chip.style.fontSize * TITLE_LEAST, chip.style.fontSize),
            )
        }
    }
}

@Composable
internal fun BoxScope.LockerSheet(
    kind: ShopItemKind,
    state: HomeState,
    profile: Profile,
    onWear: (ShopItemKind, String?) -> Unit,
    onShop: () -> Unit,
    onClose: () -> Unit,
) {
    val strings = LocalStrings.current
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val colors = KvizicTheme.colors
    val options = optionsOf(kind, profile)
    val worn = state.wornOf(kind, profile)
    val pick = tappedAt("profile.item") { index -> onWear(kind, options[index]) }
    val close = tapped("profile.close", onClick = onClose)
    val closeSounding = cued(Cue.TAP_SOFT, close)
    SystemBack(enabled = true, onBack = onClose)
    BoxWithConstraints(Modifier.matchParentSize()) {
        Box(
            Modifier
                .matchParentSize()
                .background(colors.page.copy(alpha = SCRIM))
                .clearAndSetSemantics {}
                .clickable(interactionSource = null, indication = null, onClick = closeSounding),
        )
        Panel(
            Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = space.contentWidth)
                .fillMaxWidth()
                .heightIn(max = maxHeight * SHEET_SHARE)
                .pointerInput(Unit) {},
            padding = space.md,
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(space.md),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space.sm),
                ) {
                    KvizicText(slotName(kind), Modifier.weight(1f), style = KvizicTheme.type.label)
                    if (kind != ShopItemKind.TITLE) {
                        Chip(
                            strings.economy.shop,
                            icon = KvizicIcons.Store,
                            onClick = tapped("profile.shop", onClick = onShop),
                        )
                    }
                    StageIconButton(KvizicIcons.Cross, strings.reactions.close, onClick = close, small = true)
                }
                Column(
                    Modifier.fillMaxWidth().clearAndSetSemantics {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(space.xs),
                ) {
                    Avatar(
                        state.changingAvatar ?: profile.avatarId,
                        seat = 0,
                        modifier = Modifier.padding(top = space.lg),
                        size = AvatarSize.LG,
                        host = profile.crownId != null || kind == ShopItemKind.CROWN,
                        frame = profile.frameId,
                        crown = profile.crownId,
                    )
                    profile.achievements.firstOrNull { it.id == profile.titleId }?.let { worn ->
                        Chip(worn.titleIn(language), tone = ChipTone.ACCENT)
                    }
                }
                (if (kind == ShopItemKind.AVATAR) state.avatarFailure else state.wearFailure)?.let { failure ->
                    KvizicText(
                        strings.failureText(failure.error, failure.retryAfter),
                        style = KvizicTheme.type.caption,
                        color = colors.loss,
                    )
                }
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(space.sm),
                    verticalArrangement = Arrangement.spacedBy(space.sm),
                ) {
                    options.forEachIndexed { index, id ->
                        Option(kind, id, index, chosen = id == worn, state, profile, onClick = { pick(index) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Option(
    kind: ShopItemKind,
    id: String?,
    index: Int,
    chosen: Boolean,
    state: HomeState,
    profile: Profile,
    onClick: () -> Unit,
) {
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val name = optionName(kind, id, profile)
    Panel(
        Modifier
            .semantics(mergeDescendants = true) {
                contentDescription = name
                selected = chosen
            }.clickable(
                enabled = kind == ShopItemKind.AVATAR || !state.wearing,
                role = Role.Button,
                onClick = cued(Cue.TAP_SOFT, onClick),
            ),
        kind = if (chosen) PanelKind.OWN else PanelKind.PLAIN,
        padding = space.sm,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space.xxs),
        ) {
            ItemArt(kind, id, seat = index, name)
            if (kind == ShopItemKind.FRAME || kind == ShopItemKind.CROWN) {
                KvizicText(name, style = type.caption, maxLines = 1)
            }
        }
    }
}

private fun optionsOf(
    kind: ShopItemKind,
    profile: Profile,
): List<String?> =
    when (kind) {
        ShopItemKind.AVATAR -> AvatarArt.DRAWN.filter { it !in AvatarArt.SHOP || it in profile.items }
        ShopItemKind.FRAME -> listOf(null) + FrameArt.DRAWN.filter { it in profile.items }
        ShopItemKind.CROWN -> listOf(null) + CrownArt.DRAWN.filter { it in profile.items }
        else -> listOf(null) + profile.achievements.filter { it.earned && it.titled }.map { it.id }
    }

@Composable
private fun slotName(kind: ShopItemKind): String {
    val words = LocalStrings.current.profile
    return when (kind) {
        ShopItemKind.AVATAR -> words.avatar
        ShopItemKind.FRAME -> words.frame
        ShopItemKind.CROWN -> words.crown
        else -> words.title
    }
}

@Composable
private fun wornName(
    kind: ShopItemKind,
    state: HomeState,
    profile: Profile,
): String = optionName(kind, state.wornOf(kind, profile), profile)

private fun HomeState.wornOf(
    kind: ShopItemKind,
    profile: Profile,
): String? = if (kind == ShopItemKind.AVATAR) changingAvatar ?: profile.avatarId else profile.worn(kind)

@Composable
private fun optionName(
    kind: ShopItemKind,
    id: String?,
    profile: Profile,
): String {
    val strings = LocalStrings.current
    return when (kind) {
        ShopItemKind.AVATAR -> {
            strings.avatarName(id.orEmpty())
        }

        ShopItemKind.TITLE, ShopItemKind.OTHER -> {
            profile.achievements.firstOrNull { it.id == id }?.titleIn(LocalLanguage.current) ?: strings.profile.noTitle
        }

        else -> {
            nameOf(id.orEmpty(), kind)
        }
    }
}

private const val SCRIM = 0.6f
private const val SHEET_SHARE = 0.75f
private const val TITLE_LEAST = 0.6f
private const val TITLE_WIDE = 1.5f
