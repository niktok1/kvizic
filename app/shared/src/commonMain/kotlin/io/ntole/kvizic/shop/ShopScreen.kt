package io.ntole.kvizic.shop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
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
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.Panel
import io.ntole.kvizic.design.component.PanelKind
import io.ntole.kvizic.design.component.Snack
import io.ntole.kvizic.design.component.StageButton
import io.ntole.kvizic.design.component.StageDialog
import io.ntole.kvizic.design.component.Toggle
import io.ntole.kvizic.design.component.drawDucat
import io.ntole.kvizic.design.component.explainedBy
import io.ntole.kvizic.design.component.rememberExplainer
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.skin.SkinMotion
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.LocalCues
import io.ntole.kvizic.design.sound.cued
import io.ntole.kvizic.home.Notice
import io.ntole.kvizic.language.EconomyStrings
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.language.failureText
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.loading.LoadingSpinner
import io.ntole.kvizic.navigation.BackTopBar
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** What the shop's buttons do. */
@Immutable
class ShopActions(
    val selectTab: (ShopItemKind) -> Unit = {},
    val select: (String) -> Unit = {},
    val ask: () -> Unit = {},
    val act: () -> Unit = {},
    val dismiss: () -> Unit = {},
    val wearNow: (Boolean) -> Unit = {},
    val retry: () -> Unit = {},
    val dismissFailure: () -> Unit = {},
)

/** The shop's tabs, in their order: the locker's. */
private val TABS = listOf(ShopItemKind.AVATAR, ShopItemKind.FRAME, ShopItemKind.CROWN)

/**
 * The shop under its bar, with the way back ([onBack]) and the player's coins: a stage with the item picked alone on
 * a pedestal, its name under it and the player wearing it in a seat in its corner; the tabs as raised keys; all of
 * the open tab's items the player has not bought, in a grid that scrolls, each with its price; and the one button
 * that buys the item picked, asking first. Short of coins, the button looks off and its tap, or one on the coins,
 * says how coins are earned, and how many the item picked lacks. A buy flies the coins from the balance to the item,
 * the balance counting down, then says the item is theirs and where it is worn, the item kept on the stage until
 * another is picked, with a way to the locker ([onLocker]) where the button stood; a tab the player has all of says
 * so on the stage, with the same way. The stage stays put as the tab or the button changes.
 */
@Composable
fun ShopScreen(
    state: ShopState,
    actions: ShopActions,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onLocker: () -> Unit = {},
) {
    val strings = LocalStrings.current
    val words = strings.economy
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val profile = state.profile
    val explainer = rememberExplainer()
    val owns = profile?.items.orEmpty()
    val shown = state.items.filter { it.kind == state.tab && it.isDrawn() && it.id !in owns }
    val staged =
        state.selected?.takeIf { id -> id == state.bought?.id || shown.any { it.id == id } }
            ?: shown.firstOrNull()?.id
    val picked = state.copy(selected = staged)
    val missing =
        (picked.action as? ShopAction.Buy)
            ?.takeIf { it.missing > 0 }
            ?.let { words.missing.fill(words.coins.of(it.missing, language)) }
    val path = remember { FlightPath() }
    val flight = rememberFlight(state.bought)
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
                        val bought = state.bought?.takeIf { flight.flying }
                        Balance(
                            bought?.before ?: it.coins,
                            Modifier
                                .explainedBy(explainer, COINS)
                                .onGloballyPositioned { at -> path.from = at.boundsInRoot().center },
                            onClick = tapped("shop.balance") { explainer.toggle(COINS) },
                            explanation = words.howToEarn,
                            counted =
                                bought?.let { from ->
                                    { (from.before - (from.before - it.coins) * flight.progress()).roundToInt() }
                                },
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
            val pick = tappedAt("shop.item") { index -> actions.select(shown[index].id) }
            StageOverGrid(
                most = space.avatar.xl * STAGE_MOST,
                gap = space.md,
                modifier =
                    Modifier
                        .widthIn(max = space.contentWidth)
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = space.screen, vertical = space.md),
            ) {
                ShopStage(state, profile, staged, path)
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
                Column(
                    Modifier.verticalScroll(key(state.tab) { rememberScrollState() }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(space.md),
                ) {
                    if (failure != null) {
                        Notice(
                            strings.failureText(failure.error, failure.retryAfter),
                            onDismiss = tapped("shop.failure_ok", onClick = actions.dismissFailure),
                        )
                    }
                    ItemGrid(Modifier.fillMaxWidth()) {
                        shown.forEachIndexed { index, item ->
                            ItemCard(item, picked = item.id == staged, onClick = { pick(index) })
                        }
                    }
                }
                ActionButton(
                    picked,
                    missing,
                    explainer,
                    onBuy = {
                        if (state.selected != staged && staged != null) actions.select(staged)
                        actions.ask()
                    },
                    onLocker = onLocker,
                )
            }
        }
        if (profile != null) {
            CoinFlight(flight, path, Modifier.matchParentSize())
            if (state.bought != null && flight.landed) {
                Snack(
                    words.bought,
                    Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(0, path.top - path.origin.y.roundToInt()) }
                        .widthIn(max = space.contentWidth)
                        .padding(horizontal = space.screen),
                    icon = KvizicIcons.Check,
                )
            }
            picked.selectedItem?.takeIf { state.confirming }?.let { BuyDialog(state, it, actions) }
        }
    }
}

/**
 * The stage over the tabs and the grid, and the key at the foot: the stage takes a share of the height the tabs and
 * the key leave, at most [most], and the grid the rest, scrolling, so nothing moves as the key or the tab changes.
 */
@Composable
private fun StageOverGrid(
    most: Dp,
    gap: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        val (stage, tabs, grid, key) = measurables
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gapPx = gap.roundToPx()
        val keys = tabs.measure(Constraints(maxWidth = width))
        val button = key.measure(Constraints(maxWidth = width))
        val room = (height - keys.height - button.height - gapPx * 3).coerceAtLeast(0)
        val tall = (room * STAGE_SHARE).toInt().coerceAtMost(most.roundToPx())
        val staged = stage.measure(Constraints.fixed(width, tall))
        val items = grid.measure(Constraints.fixed(width, room - tall))
        layout(width, height) {
            staged.place(0, 0)
            keys.place(0, tall + gapPx)
            items.place(0, tall + keys.height + gapPx * 2)
            button.place(0, height - button.height)
        }
    }
}

/**
 * The item [staged] alone on a pedestal, as large as the stage's height allows, its name under it, and the player
 * in its corner at a seat's size, wearing it with what they wear of the other kinds; with none, a tab the player has
 * all of, the pedestal bare and a line that says so.
 */
@Composable
private fun ShopStage(
    state: ShopState,
    profile: Profile,
    staged: String?,
    path: FlightPath,
) {
    val words = LocalStrings.current.economy
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val tried = { kind: ShopItemKind, worn: String? ->
        if (state.tab == kind && staged != null) staged else worn
    }
    Panel(
        Modifier.fillMaxWidth().onGloballyPositioned { path.top = it.positionInRoot().y.roundToInt() },
        kind = PanelKind.SCREEN,
        padding = space.md,
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    val hero = min(maxHeight / (1 + PEDESTAL_HEIGHT), space.avatar.xl * HERO_MOST)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (staged != null) {
                            Box(Modifier.onGloballyPositioned { path.to = it.boundsInRoot().center }) {
                                ItemAlone(state.tab, staged, hero)
                            }
                        }
                        Canvas(Modifier.size(hero * PEDESTAL_WIDTH, hero * PEDESTAL_HEIGHT)) {
                            drawOval(colors.raisedSide)
                        }
                    }
                }
                Spacer(Modifier.height(space.xs))
                KvizicText(
                    staged?.let { nameOf(it, state.tab) } ?: words.soldOut,
                    style = type.bodyStrong,
                    color = colors.onRaised,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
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
        val start = (width - cell * COLUMNS - gapPx * (COLUMNS - 1)) / 2
        val rows = (measurables.size + COLUMNS - 1) / COLUMNS
        val tall = measurables.maxOfOrNull { it.maxIntrinsicHeight(cell) } ?: 0
        val cards = measurables.map { it.measure(Constraints.fixed(cell, tall)) }
        layout(width, rows * tall + (rows - 1).coerceAtLeast(0) * gapPx) {
            cards.forEachIndexed { i, card ->
                card.place(start + i % COLUMNS * (cell + gapPx), i / COLUMNS * (tall + gapPx))
            }
        }
    }
}

/** One [item] of the open tab on sale, drawn alone, with its price; its name and price are said to a screen reader. */
@Composable
private fun ItemCard(
    item: ShopItem,
    picked: Boolean,
    onClick: () -> Unit,
) {
    val words = LocalStrings.current.economy
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val name = nameOf(item.id, item.kind)
    val price = words.coins.of(item.price, language)
    Panel(
        Modifier
            .semantics(mergeDescendants = true) {
                contentDescription = "$name, $price"
                selected = picked
            }.clickable(role = Role.Button, onClick = cued(Cue.TAP_SOFT, onClick)),
        kind = if (picked) PanelKind.OWN else PanelKind.PLAIN,
        padding = space.sm,
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space.xs),
        ) {
            ItemAlone(item.kind, item.id, space.avatar.md)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space.xxs),
            ) {
                Ducat(space.icon.small)
                KvizicText(item.price.toString(), style = type.caption, color = colors.onRaised, maxLines = 1)
            }
        }
    }
}

/**
 * The shop's one button for the item [state] picks: Купи and its price, which asks before it buys ([onBuy]); short
 * of coins, the same on a button that looks off, said as what they lack ([missing]), which opens or puts away
 * [explainer]'s bubble. With nothing to buy, an item just bought or a tab the player has all of, the way to the
 * locker ([onLocker]) in its place.
 */
@Composable
private fun ActionButton(
    state: ShopState,
    missing: String?,
    explainer: Explainer,
    onBuy: () -> Unit,
    onLocker: () -> Unit,
) {
    val words = LocalStrings.current.economy
    val space = KvizicTheme.space
    val buy = state.action as? ShopAction.Buy
    if (buy == null) {
        StageButton(
            words.toLocker,
            onClick = tapped("shop.locker", onClick = onLocker),
            modifier = Modifier.fillMaxWidth(),
            kind = ButtonKind.QUIET,
        )
        return
    }
    StageButton(
        "${words.buy} · ${buy.price}",
        onClick =
            tapped(if (missing != null) "shop.short" else "shop.buy") {
                if (missing != null) explainer.toggle(SHORT) else onBuy()
            },
        modifier =
            Modifier
                .fillMaxWidth()
                .explainedBy(explainer, SHORT)
                .semantics { missing?.let { contentDescription = it } },
        enabled = !state.busy,
        trailing = { Ducat(space.icon.medium) },
        unlit = missing != null,
    )
}

@Composable
private fun BuyDialog(
    state: ShopState,
    item: ShopItem,
    actions: ShopActions,
) {
    val strings = LocalStrings.current
    val words = strings.economy
    val space = KvizicTheme.space
    val failure = state.failure
    val wearNow = tapped("shop.wear_now") { actions.wearNow(!state.wearNow) }
    StageDialog(
        onDismiss = actions.dismiss,
        title = words.buying,
        text = failure?.let { strings.failureText(it.error, it.retryAfter) },
        body = {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(space.sm),
            ) {
                ItemAlone(item.kind, item.id, space.avatar.xl * DIALOG_ITEM)
                KvizicText(nameOf(item.id, item.kind), style = KvizicTheme.type.bodyStrong, maxLines = 1)
                Toggle(
                    checked = state.wearNow,
                    onCheckedChange = { wearNow() },
                    label = words.wearNow,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        StageButton(
            words.cancel,
            onClick = tapped("shop.cancel", onClick = actions.dismiss),
            kind = ButtonKind.SECONDARY,
            size = ButtonSize.SMALL,
        )
        StageButton(
            "${words.buy} · ${item.price}",
            onClick = tapped("shop.confirm", onClick = actions.act),
            size = ButtonSize.SMALL,
            enabled = !state.busy,
            trailing = { Ducat(space.icon.medium) },
        )
    }
}

private class FlightPath {
    var from by mutableStateOf(Offset.Unspecified)
    var to by mutableStateOf(Offset.Unspecified)
    var origin by mutableStateOf(Offset.Zero)
    var top by mutableStateOf(0)
}

private class Flight(
    val progress: () -> Float,
    val flying: Boolean,
    val landed: Boolean,
)

@Composable
private fun rememberFlight(bought: Bought?): Flight {
    val motion = KvizicTheme.skin.motion
    val cues = LocalCues.current
    val key = bought?.let { "${it.id}:${it.before}" }
    var flown by rememberSaveable { mutableStateOf<String?>(null) }
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        if (key == null || key == flown) return@LaunchedEffect
        progress.animateTo(1f, tween(flightMillis(motion), easing = LinearEasing))
        cues.play(Cue.BONUS)
        flown = key
    }
    return Flight(
        progress = { progress.value },
        flying = key != null && key != flown,
        landed =
            key != null && key == flown,
    )
}

private fun flightMillis(motion: SkinMotion): Int = motion.stage * FLIGHT_STAGES + motion.tileStagger * (FLYING - 1)

@Composable
private fun CoinFlight(
    flight: Flight,
    path: FlightPath,
    modifier: Modifier = Modifier,
) {
    val skin = KvizicTheme.skin
    val gold = skin.ducat
    val motion = skin.motion
    val coin = skin.space.icon.medium
    Spacer(
        modifier
            .onGloballyPositioned { path.origin = it.positionInRoot() }
            .drawBehind {
                if (!flight.flying || !path.from.isSpecified || !path.to.isSpecified) return@drawBehind
                val total = flightMillis(motion)
                val elapsed = flight.progress() * total
                val one = (motion.stage * FLIGHT_STAGES).toFloat()
                val from = path.from - path.origin
                val to = path.to - path.origin
                val radius = coin.toPx() / 2
                repeat(FLYING) { i ->
                    val t = (elapsed - i * motion.tileStagger) / one
                    if (t <= 0f || t >= 1f) return@repeat
                    val e = FastOutSlowInEasing.transform(t)
                    val spread = (i - (FLYING - 1) / 2f) * radius * SPREAD
                    val bend = Offset(to.x + spread, from.y - radius * RISE)
                    val at = from * (1 - e) * (1 - e) + bend * 2f * e * (1 - e) + to * e * e
                    val r = radius * (1 + GROW * sin(PI.toFloat() * e)) * (1 - SHRINK * e * e)
                    inset(at.x - r, at.y - r, size.width - at.x - r, size.height - at.y - r) { drawDucat(gold) }
                }
            },
    )
}

/**
 * A balance: a ducat and how many, said in words to a screen reader; [onClick] makes it the shop's door, or, with
 * the [explanation] a tap opens, said after the balance, a button that explains it. While [counted], the number drawn
 * is what it gives, in the draw alone, [coins] still laying it out.
 */
@Composable
fun Balance(
    coins: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    explanation: String? = null,
    counted: (() -> Int)? = null,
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
        CoinChip(coins.toString(), onClick = onClick, textInDraw = counted?.let { { it().toString() } })
    }
}

/**
 * A chip with a ducat before [text]: a balance, or the coins a game paid. With [onClick] it is the shop's door: as
 * tall as a small round button, to stand beside one, its ducat larger. A [textInDraw] is drawn in [text]'s place.
 */
@Composable
fun CoinChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    textInDraw: (() -> String)? = null,
) {
    val icons = KvizicTheme.space.icon
    val icon = if (onClick != null) icons.medium else icons.small
    Chip(
        text,
        modifier,
        leading = { Ducat(icon) },
        onClick = onClick,
        tall = onClick != null,
        textInDraw = textInDraw,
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

/** The name of the item [id] of [kind], the plain one's for an empty [id]. */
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

private const val HERO_MOST = 2f
private const val DIALOG_ITEM = 1.5f

private const val FLYING = 6
private const val FLIGHT_STAGES = 2
private const val SPREAD = 1.2f
private const val RISE = 3f
private const val GROW = 0.5f
private const val SHRINK = 0.6f

/** The stage's share of the height the tabs and the key leave it and the grid, and its most, in large avatars. */
private const val STAGE_SHARE = 0.5f
private const val STAGE_MOST = 3f

/** The pedestal's size, in shares of the item's. */
private const val PEDESTAL_WIDTH = 1.4f
private const val PEDESTAL_HEIGHT = 0.18f
