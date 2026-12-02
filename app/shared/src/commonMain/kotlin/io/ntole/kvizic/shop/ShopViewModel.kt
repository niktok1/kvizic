package io.ntole.kvizic.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.ntole.kvizic.core.domain.analytics.Analytics
import io.ntole.kvizic.core.domain.analytics.AnalyticsEvent
import io.ntole.kvizic.core.domain.analytics.AnalyticsProperty
import io.ntole.kvizic.core.domain.error.KvizicException
import io.ntole.kvizic.core.domain.player.GetProfile
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.SetAvatar
import io.ntole.kvizic.core.domain.player.ShopItem
import io.ntole.kvizic.core.domain.player.ShopItemKind
import io.ntole.kvizic.core.domain.player.Shopping
import io.ntole.kvizic.home.HomeFailure
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the shop shows: the [items] it sells, the player's [profile] with their coins and what they own and wear,
 * the [tab] open, the item [selected] in it and tried on, whether its buy is [confirming] and is to put it on at
 * once ([wearNow]), the item just [bought], whether a read or a buy is in flight ([busy]), and why the last failed.
 */
data class ShopState(
    val items: List<ShopItem> = emptyList(),
    val profile: Profile? = null,
    val tab: ShopItemKind = ShopItemKind.AVATAR,
    val selected: String? = null,
    val confirming: Boolean = false,
    val wearNow: Boolean = true,
    val bought: Bought? = null,
    val busy: Boolean = false,
    val failure: HomeFailure? = null,
) {
    /** The item selected, among those sold. */
    val selectedItem: ShopItem? get() = items.firstOrNull { it.id == selected }

    /** What the shop's button does with the item selected: buys it, or nothing for one the player owns. */
    val action: ShopAction?
        get() {
            val profile = profile ?: return null
            val item = selectedItem?.takeIf { it.id !in profile.items } ?: return null
            return ShopAction.Buy(item.price, missing = (item.price - profile.coins).coerceAtLeast(0))
        }
}

/** What the shop's button does: buys for a price, of which the player lacks [Buy.missing]. */
sealed interface ShopAction {
    data class Buy(
        val price: Int,
        val missing: Int,
    ) : ShopAction
}

/** The item [id] just bought, and the player's coins [before] it. */
data class Bought(
    val id: String,
    val before: Int,
)

/** The id of what the player wears of [kind]: their avatar, frame, crown or title, none for the plain one. */
fun Profile.worn(kind: ShopItemKind): String? =
    when (kind) {
        ShopItemKind.AVATAR -> avatarId
        ShopItemKind.FRAME -> frameId
        ShopItemKind.CROWN -> crownId
        ShopItemKind.TITLE -> titleId
        ShopItemKind.OTHER -> null
    }

/**
 * The shop: what it sells and the player's profile, read each time it is shown ([shown]), a tab opened
 * ([selectTab]), an item in it tried on ([select]), its buy asked ([ask]) and done ([act]), one request at a time, and
 * put on at once unless the player said not to ([wearNow]). A failure is reported to [analytics] and shown until the
 * next try.
 */
class ShopViewModel(
    private val shopping: Shopping,
    private val getProfile: GetProfile,
    private val setAvatar: SetAvatar,
    private val analytics: Analytics,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ShopState())

    val state: StateFlow<ShopState> = mutableState.asStateFlow()

    /** The shop is shown: what it sells and the player's coins are read again. */
    fun shown() =
        run(READ) {
            val items = shopping.items()
            val profile = getProfile()
            mutableState.update { it.copy(items = items, profile = profile, bought = null) }
        }

    /** The tab of [kind] is opened, nothing in it tried on yet. */
    fun selectTab(kind: ShopItemKind) =
        mutableState.update { it.copy(tab = kind, selected = null, bought = null, failure = null) }

    /** The item [id] is tried on. */
    fun select(id: String) = mutableState.update { it.copy(selected = id, bought = null, failure = null) }

    /** The item selected is to be bought: the player is asked first, while they can pay for it. */
    fun ask() {
        val buy = mutableState.value.action as? ShopAction.Buy ?: return
        if (buy.missing == 0) mutableState.update { it.copy(confirming = true, failure = null) }
    }

    /** The buy asked is put away. */
    fun dismiss() = mutableState.update { it.copy(confirming = false, failure = null) }

    /** Whether the item bought is put on at once. */
    fun wearNow(on: Boolean) = mutableState.update { it.copy(wearNow = on) }

    /** Buys the item selected, then puts it on as the locker would, if the player said so. */
    fun act() {
        val state = mutableState.value
        val profile = state.profile ?: return
        if (state.action !is ShopAction.Buy) return
        val item = state.selectedItem ?: return
        run(BUY) {
            val owned = shopping.buy(item.id)
            analytics.track(
                AnalyticsEvent.ITEM_BOUGHT,
                mapOf(AnalyticsProperty.ITEM to item.id, AnalyticsProperty.PRICE to item.price),
            )
            mutableState.update {
                it.copy(profile = owned, confirming = false, bought = Bought(item.id, profile.coins))
            }
            if (state.wearNow && item.kind in WORN) {
                val worn = owned.wearing(item.kind, item.id)
                analytics.track(AnalyticsEvent.ITEM_EQUIPPED, mapOf(AnalyticsProperty.ITEM to item.id))
                mutableState.update { it.copy(profile = worn) }
            }
        }
    }

    /** The failure is taken down. */
    fun dismissFailure() = mutableState.update { it.copy(failure = null) }

    /** The profile with [id] worn as its [kind]. */
    private suspend fun Profile.wearing(
        kind: ShopItemKind,
        id: String,
    ): Profile =
        when (kind) {
            ShopItemKind.AVATAR -> setAvatar(id)
            ShopItemKind.FRAME -> shopping.wear(id, titleId, crownId)
            ShopItemKind.CROWN -> shopping.wear(frameId, titleId, id)
            ShopItemKind.TITLE, ShopItemKind.OTHER -> this
        }

    private fun run(
        action: String,
        block: suspend () -> Unit,
    ) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true, failure = null) }
        viewModelScope.launch {
            try {
                block()
            } catch (failure: KvizicException) {
                analytics.track(
                    AnalyticsEvent.ERROR_SHOWN,
                    mapOf(AnalyticsProperty.CODE to failure.error.name, AnalyticsProperty.ACTION to action),
                )
                mutableState.update { it.copy(failure = HomeFailure(failure.error, failure.retryAfter)) }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    private companion object {
        /** What failed, as analytics name it. */
        const val READ = "shop"
        const val BUY = "shop_item"

        val WORN = setOf(ShopItemKind.AVATAR, ShopItemKind.FRAME, ShopItemKind.CROWN)
    }
}
