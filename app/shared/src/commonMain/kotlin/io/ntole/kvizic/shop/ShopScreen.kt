package io.ntole.kvizic.shop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.analytics.tappedAt
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.ShopItem
import io.ntole.kvizic.core.domain.player.ShopItemKind
import io.ntole.kvizic.design.avatar.AvatarArt
import io.ntole.kvizic.design.avatar.CrownArt
import io.ntole.kvizic.design.avatar.FrameArt
import io.ntole.kvizic.design.component.Avatar
import io.ntole.kvizic.design.component.AvatarSize
import io.ntole.kvizic.design.component.ButtonKind
import io.ntole.kvizic.design.component.ButtonSize
import io.ntole.kvizic.design.component.Chip
import io.ntole.kvizic.design.component.CrownAlone
import io.ntole.kvizic.design.component.Ducat
import io.ntole.kvizic.design.component.Explainer
import io.ntole.kvizic.design.component.ExplainerBox
import io.ntole.kvizic.design.component.Explanation
import io.ntole.kvizic.design.component.FrameAlone
import io.ntole.kvizic.design.component.KvizicIcon
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.Panel
import io.ntole.kvizic.design.component.PanelKind
import io.ntole.kvizic.design.component.StageButton
import io.ntole.kvizic.design.component.explainedBy
import io.ntole.kvizic.design.component.rememberExplainer
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.cued
import io.ntole.kvizic.home.Notice
import io.ntole.kvizic.language.EconomyStrings
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.language.failureText
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.loading.LoadingSpinner
import io.ntole.kvizic.navigation.BackTopBar
import kotlin.math.max

/** What the shop's buttons do. */
@Immutable
class ShopActions(
    val selectTab: (ShopItemKind) -> Unit = {},
    val select: (String) -> Unit = {},
    val act: () -> Unit = {},
    val retry: () -> Unit = {},
    val dismissFailure: () -> Unit = {},
)

/** The shop's tabs, in their order: the locker's. */
private val TABS = listOf(ShopItemKind.AVATAR, ShopItemKind.FRAME, ShopItemKind.CROWN)

/**
 * The shop under its bar, with the way back ([onBack]) and the player's coins: a stage with the item picked alone on
 * a pedestal, its name under it and the player wearing it in a seat in its corner; the tabs as raised keys; all of
 * the open tab's items in a grid, each with its price, a check for one the player owns or nothing for the plain one
 * everybody has; and the one button that buys, puts on or takes off the item picked. Short of coins, the button
 * shows what the player has of the price. A tap on it, or on the coins, says how coins are earned, and how many the
 * item picked lacks. The stage takes the height the rest leaves.
 */
@Composable
fun ShopScreen(
    state: ShopState,
    actions: ShopActions,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val strings = LocalStrings.current
    val words = strings.economy
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val profile = state.profile
    val explainer = rememberExplainer()
    val plain = listOf(ShopState.PLAIN).filter { state.tab != ShopItemKind.AVATAR }
    val shown = plain + state.items.filter { it.kind == state.tab && it.isDrawn() }.map { it.id }
    val staged =
        state.selected ?: shown.firstOrNull { it == (profile?.worn(state.tab) ?: ShopState.PLAIN) }
            ?: shown.firstOrNull()
    val picked = if (state.selected == null) state.copy(selected = staged) else state
    val missing =
        (picked.action as? ShopAction.Buy)
            ?.takeIf { it.missing > 0 }
            ?.let { words.missing.fill(words.coins.of(it.missing, language)) }
    ExplainerBox(
        explainer,
        explanationOf = { key -> Explanation(words.howToEarn, missing).takeIf { key == COINS || missing != null } },
        modifier = modifier.fillMaxSize(),
        onBubbleTap = tapped("shop.explain", onClick = explainer::close),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            BackTopBar(
                onBack = onBack,
                title = words.shop,
                actions = {
                    profile?.let {
                        Balance(
                            it.coins,
                            Modifier.explainedBy(explainer, COINS),
                            onClick = tapped("shop.balance") { explainer.toggle(COINS) },
                            explanation = words.howToEarn,
                        )
                    }
                },
            )
            val failure = state.failure
            if (profile == null) {
                if (failure != null) {
                    StageButton(
                        strings.tryAgain,
                        onClick = tapped("shop.try_again", onClick = actions.retry),
                        modifier = Modifier.padding(space.xl),
                        kind = ButtonKind.QUIET,
                    )
                } else {
                    LoadingSpinner(name = strings.loading, modifier = Modifier.padding(space.xl))
                }
                return@Column
            }
            val pick = tappedAt("shop.item") { index -> actions.select(shown[index]) }
            Column(
                Modifier
                    .widthIn(max = space.contentWidth)
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = space.screen, vertical = space.md),
                verticalArrangement = Arrangement.spacedBy(space.md),
            ) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    StageOverRest(
                        room = maxHeight,
                        least = space.avatar.xl * STAGE_LEAST,
                        gap = space.md,
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    ) {
                        ShopStage(state, profile, staged)
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(space.md),
                        ) {
                            TabKeys {
                                TABS.forEach { kind ->
                                    StageButton(
                                        words.tabOf(kind),
                                        onClick = tapped("shop.tab") { actions.selectTab(kind) },
                                        modifier = Modifier.semantics { selected = kind == state.tab },
                                        kind = if (kind == state.tab) ButtonKind.PRIMARY else ButtonKind.DARK,
                                        size = ButtonSize.SMALL,
                                    )
                                }
                            }
                            if (failure != null) {
                                Notice(
                                    strings.failureText(failure.error, failure.retryAfter),
                                    onDismiss = tapped("shop.failure_ok", onClick = actions.dismissFailure),
                                )
                            }
                            ItemGrid(Modifier.fillMaxWidth()) {
                                shown.forEachIndexed { index, id ->
                                    ItemCard(id, state, profile, picked = id == staged, onClick = { pick(index) })
                                }
                            }
                        }
                    }
                }
                ActionButton(
                    picked,
                    profile.coins,
                    missing,
                    explainer,
                    onAct = {
                        if (state.selected == null && staged != null) actions.select(staged)
                        actions.act()
                    },
                )
            }
        }
    }
}

@Composable
private fun StageOverRest(
    room: Dp,
    least: Dp,
    gap: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val gapPx = gap.roundToPx()
        val rest = measurables[1].measure(Constraints(maxWidth = width))
        val height = max(least.roundToPx(), room.roundToPx() - rest.height - gapPx)
        val stage = measurables[0].measure(Constraints.fixed(width, height))
        layout(width, height + gapPx + rest.height) {
            stage.place(0, 0)
            rest.place(0, height + gapPx)
        }
    }
}

/**
 * The item [staged] alone on a pedestal, as large as the stage's height allows, its name under it, and the player
 * in its corner at a seat's size, wearing it with what they wear of the other kinds.
 */
@Composable
private fun ShopStage(
    state: ShopState,
    profile: Profile,
    staged: String?,
) {
    val words = LocalStrings.current.economy
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val tried = { kind: ShopItemKind, worn: String? ->
        if (state.tab == kind && staged != null) staged.ifEmpty { null } else worn
    }
    Panel(Modifier.fillMaxWidth(), kind = PanelKind.SCREEN, padding = space.md) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    val hero = min(maxHeight / (1 + PEDESTAL_HEIGHT), space.avatar.xl * HERO_MOST)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (staged != null) ItemAlone(state.tab, staged, hero)
                        Canvas(Modifier.size(hero * PEDESTAL_WIDTH, hero * PEDESTAL_HEIGHT)) {
                            drawOval(colors.raisedSide)
                        }
                    }
                }
                Spacer(Modifier.height(space.xs))
                KvizicText(
                    staged?.let { nameOf(it, state.tab) } ?: words.tabOf(state.tab),
                    style = type.bodyStrong,
                    color = colors.onRaised,
                    maxLines = 1,
                )
            }
            Avatar(
                tried(ShopItemKind.AVATAR, profile.avatarId) ?: profile.avatarId,
                seat = 0,
                modifier = Modifier.align(Alignment.BottomEnd),
                size = AvatarSize.MD,
                host = state.tab == ShopItemKind.CROWN,
                frame = tried(ShopItemKind.FRAME, profile.frameId),
                crown = tried(ShopItemKind.CROWN, profile.crownId),
            )
        }
    }
}

@Composable
private fun ItemAlone(
    kind: ShopItemKind,
    id: String,
    size: Dp,
) {
    val skin = KvizicTheme.skin
    val part = skin.parts.avatar
    when (kind) {
        ShopItemKind.CROWN -> {
            CrownAlone(id, Modifier.size(size))
        }

        ShopItemKind.AVATAR -> {
            val seat = skin.colors.seat(AvatarArt.SHOP.indexOf(id) + 1)
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                Spacer(Modifier.matchParentSize().drawBehind { with(part) { drawUnder(seat, false) } })
                Image(
                    painter = rememberVectorPainter(AvatarArt.of(id, skin.avatarPalette)),
                    contentDescription = null,
                    modifier = Modifier.size(size - part.artInset * 2).clip(skin.shapes.avatar),
                )
                Spacer(Modifier.matchParentSize().drawBehind { with(part) { drawOver(seat, false) } })
            }
        }

        else -> {
            FrameAlone(id, Modifier.size(size))
        }
    }
}

@Composable
private fun TabKeys(content: @Composable () -> Unit) {
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val least = type.answerMin.style.fontSize.value / type.buttonSmall.style.fontSize.value
    Layout(content) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = space.xs.roundToPx()
        val pad = space.button.paddingHorizontal.roundToPx() * 2
        val words = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) - pad }
        val room = width - gap * (measurables.size - 1) - pad * measurables.size
        val scale = (room.toFloat() / words.sum().coerceAtLeast(1)).coerceAtMost(1f)
        val keys =
            measurables.mapIndexed { i, key ->
                val alike = (words[i] * scale).toInt() + pad
                key.measure(if (scale < least) Constraints(maxWidth = width) else Constraints(alike, alike))
            }
        val rows = mutableListOf<MutableList<Placeable>>()
        keys.forEach { key ->
            val row = rows.lastOrNull()?.takeIf { row -> row.sumOf { it.width + gap } + key.width <= width }
            if (row != null) row += key else rows += mutableListOf(key)
        }
        val heights = rows.map { row -> row.maxOf { it.height } }
        layout(width, heights.sum() + gap * (rows.size - 1)) {
            var y = 0
            rows.forEachIndexed { index, row ->
                var x = (width - row.sumOf { it.width } - gap * (row.size - 1)) / 2
                row.forEach { key ->
                    key.place(x, y)
                    x += key.width + gap
                }
                y += heights[index] + gap
            }
        }
    }
}

@Composable
private fun ItemGrid(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val gap = KvizicTheme.space.sm
    Layout(content, modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val gapPx = gap.roundToPx()
        val cell = (width - gapPx * (COLUMNS - 1)) / COLUMNS
        val rows = (measurables.size + COLUMNS - 1) / COLUMNS
        val across = if (rows == 0) 1 else (measurables.size + rows - 1) / rows
        val tall = measurables.maxOfOrNull { it.maxIntrinsicHeight(cell) } ?: 0
        val cards = measurables.map { it.measure(Constraints.fixed(cell, tall)) }
        layout(width, rows * tall + (rows - 1).coerceAtLeast(0) * gapPx) {
            cards.chunked(across).forEachIndexed { row, line ->
                val start = (width - line.size * cell - (line.size - 1) * gapPx) / 2
                line.forEachIndexed { i, card -> card.place(start + i * (cell + gapPx), row * (tall + gapPx)) }
            }
        }
    }
}

/**
 * One item of the open tab, drawn alone, with its price, a check for one the player owns (lit for the one they
 * wear), or nothing for the plain one; its name and standing are said to a screen reader.
 */
@Composable
private fun ItemCard(
    id: String,
    state: ShopState,
    profile: Profile,
    picked: Boolean,
    onClick: () -> Unit,
) {
    val words = LocalStrings.current.economy
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val item = state.items.firstOrNull { it.id == id }
    val worn = if (item == null) profile.worn(state.tab) == null else profile.wears(item)
    val owned = item != null && item.id in profile.items
    val price = item?.takeUnless { owned }?.price
    val name = nameOf(id, state.tab)
    val standing =
        when {
            worn -> words.worn
            price == null -> words.owned
            else -> words.coins.of(price, language)
        }
    Panel(
        Modifier
            .semantics(mergeDescendants = true) {
                contentDescription = "$name, $standing"
                selected = picked
            }.clickable(role = Role.Button, onClick = cued(Cue.TAP_SOFT, onClick)),
        kind = if (picked) PanelKind.OWN else PanelKind.PLAIN,
        padding = space.sm,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space.xs),
        ) {
            ItemAlone(state.tab, id, space.avatar.md)
            when {
                worn || owned -> {
                    KvizicIcon(
                        KvizicIcons.Check,
                        contentDescription = null,
                        tint = if (worn) colors.primary else colors.onRaisedMuted,
                        size = space.icon.small,
                    )
                }

                price != null -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space.xxs),
                    ) {
                        Ducat(space.icon.small)
                        KvizicText(price.toString(), style = type.caption, color = colors.onRaised, maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * The shop's one button for the item [state] picks: its price, on or off; short of coins, what the player has of
 * the price, said as what they lack ([missing]), which opens or puts away [explainer]'s bubble.
 */
@Composable
private fun ActionButton(
    state: ShopState,
    coins: Int,
    missing: String?,
    explainer: Explainer,
    onAct: () -> Unit,
) {
    val words = LocalStrings.current.economy
    val space = KvizicTheme.space
    val action = state.action ?: return
    val buy = action as? ShopAction.Buy
    val (text, element) =
        when {
            buy != null && missing != null -> "$coins / ${buy.price}" to "shop.short"
            buy != null -> buy.price.toString() to "shop.buy"
            action == ShopAction.Wear -> words.wear to "shop.wear"
            else -> words.takeOff to "shop.take_off"
        }
    StageButton(
        text,
        onClick = tapped(element) { if (missing != null) explainer.toggle(SHORT) else onAct() },
        modifier =
            Modifier
                .fillMaxWidth()
                .explainedBy(explainer, SHORT)
                .semantics { missing?.let { contentDescription = it } },
        kind =
            when {
                missing != null -> ButtonKind.DARK
                action == ShopAction.TakeOff -> ButtonKind.SECONDARY
                else -> ButtonKind.PRIMARY
            },
        enabled = !state.busy,
        trailing = buy?.let { { Ducat(space.icon.medium) } },
    )
}

/**
 * A balance: a ducat and how many, said in words to a screen reader; [onClick] makes it the shop's door, or, with
 * the [explanation] a tap opens, said after the balance, a button that explains it.
 */
@Composable
fun Balance(
    coins: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    explanation: String? = null,
) {
    val words = LocalStrings.current.economy
    val said = words.coins.of(coins, LocalLanguage.current)
    val tap = onClick?.let { cued(Cue.TAP_SOFT, it) }
    Box(
        modifier.clearAndSetSemantics {
            contentDescription =
                when {
                    tap == null -> said
                    explanation != null -> "$said, $explanation"
                    else -> "${words.shop}, $said"
                }
            if (tap != null) {
                role = Role.Button
                onClick {
                    tap()
                    true
                }
            }
        },
    ) {
        CoinChip(coins.toString(), onClick = onClick)
    }
}

/**
 * A chip with a ducat before [text]: a balance, or the coins a game paid. With [onClick] it is the shop's door: as
 * tall as a small round button, to stand beside one, its ducat larger.
 */
@Composable
fun CoinChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val icons = KvizicTheme.space.icon
    val icon = if (onClick != null) icons.medium else icons.small
    Chip(
        text,
        modifier,
        leading = { Ducat(icon) },
        onClick = onClick,
        tall = onClick != null,
    )
}

/** Whether this build draws [this]: a frame, a crown or an animal it has a drawing for. */
private fun ShopItem.isDrawn(): Boolean =
    when (kind) {
        ShopItemKind.FRAME -> FrameArt.isDrawn(id)
        ShopItemKind.CROWN -> CrownArt.isDrawn(id)
        ShopItemKind.AVATAR -> AvatarArt.isDrawn(id)
        ShopItemKind.TITLE, ShopItemKind.OTHER -> false
    }

/** The name of the item [id] of [kind], the plain one's for [ShopState.PLAIN]. */
@Composable
internal fun nameOf(
    id: String,
    kind: ShopItemKind,
): String {
    val words = LocalStrings.current.economy
    val named = {
        drawn: List<String>,
        names: List<String>,
        plain: String,
        ->
        if (id.isEmpty()) plain else names.getOrNull(drawn.indexOf(id))
    }
    return when (kind) {
        ShopItemKind.AVATAR -> words.animalNames.getOrNull(AvatarArt.SHOP.indexOf(id))
        ShopItemKind.CROWN -> named(CrownArt.DRAWN, words.crownNames, words.plainCrown)
        else -> named(FrameArt.DRAWN, words.frameNames, words.plainFrame)
    } ?: id
}

/** A tab's name. */
private fun EconomyStrings.tabOf(kind: ShopItemKind): String =
    when (kind) {
        ShopItemKind.CROWN -> crowns
        ShopItemKind.AVATAR -> avatars
        else -> frames
    }

private const val COLUMNS = 4

private const val COINS = "coins"
private const val SHORT = "short"

private const val STAGE_LEAST = 2f
private const val HERO_MOST = 2f

/** The pedestal's size, in shares of the item's. */
private const val PEDESTAL_WIDTH = 1.4f
private const val PEDESTAL_HEIGHT = 0.18f
