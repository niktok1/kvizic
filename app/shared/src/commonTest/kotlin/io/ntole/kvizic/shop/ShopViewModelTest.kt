package io.ntole.kvizic.shop

import io.ntole.kvizic.analytics.RecordingAnalytics
import io.ntole.kvizic.analytics.RecordingAnalytics.Recorded
import io.ntole.kvizic.core.domain.analytics.AnalyticsEvent
import io.ntole.kvizic.core.domain.analytics.AnalyticsProperty
import io.ntole.kvizic.core.domain.error.GameError
import io.ntole.kvizic.core.domain.error.KvizicException
import io.ntole.kvizic.core.domain.player.GetProfile
import io.ntole.kvizic.core.domain.player.NameSource
import io.ntole.kvizic.core.domain.player.PlayerRepository
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.SetAvatar
import io.ntole.kvizic.core.domain.player.ShopItem
import io.ntole.kvizic.core.domain.player.ShopItemKind
import io.ntole.kvizic.core.domain.player.Shopping
import io.ntole.kvizic.core.domain.session.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ShopViewModelTest {
    private val main = StandardTestDispatcher()
    private val players = FakeShop()
    private val analytics = RecordingAnalytics()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(main)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the button buys what the player lacks and nothing they own`() {
        val profile =
            PROFILE.copy(
                items = listOf("frame.spring", "crown.beanie", "eagle"),
                frameId = "frame.spring",
                avatarId = "eagle",
            )
        val cases =
            listOf(
                Triple(ShopItemKind.FRAME, "frame.scarf", ShopAction.Buy(250, missing = 130)),
                Triple(ShopItemKind.FRAME, "frame.spring", null),
                Triple(ShopItemKind.CROWN, "crown.beanie", null),
                Triple(ShopItemKind.AVATAR, "eagle", null),
            )
        cases.forEach { (tab, id, expected) ->
            assertEquals(expected, ShopState(ITEMS, profile, tab, selected = id).action, "$tab $id")
        }
    }

    @Test
    fun `an item is bought and put on at once and a refusal is shown`() =
        runTest(main) {
            val shop =
                ShopViewModel(
                    Shopping(players, players),
                    GetProfile(players, players),
                    SetAvatar(players, players),
                    analytics,
                )
            shop.shown()
            testScheduler.advanceUntilIdle()
            assertEquals(ShopItemKind.AVATAR, shop.state.value.tab)
            shop.selectTab(ShopItemKind.FRAME)
            shop.select("frame.spring")

            shop.ask()
            assertEquals(true, shop.state.value.confirming)
            shop.act()
            testScheduler.advanceUntilIdle()
            assertEquals(
                listOf("frame.spring") to "frame.spring",
                shop.state.value.profile
                    ?.let { it.items to it.frameId },
            )
            assertEquals(
                20,
                shop.state.value.profile
                    ?.coins,
            )
            assertEquals(
                listOf(
                    Recorded(
                        AnalyticsEvent.ITEM_BOUGHT,
                        mapOf(
                            AnalyticsProperty.ITEM to "frame.spring",
                            AnalyticsProperty.PRICE to 100,
                        ),
                    ),
                    Recorded(AnalyticsEvent.ITEM_EQUIPPED, mapOf(AnalyticsProperty.ITEM to "frame.spring")),
                ),
                analytics.recorded,
            )

            players.refuse = KvizicException(GameError.NOT_ENOUGH_COINS)
            shop.selectTab(ShopItemKind.CROWN)
            shop.select("crown.beanie")
            shop.act()
            testScheduler.advanceUntilIdle()
            assertEquals(
                GameError.NOT_ENOUGH_COINS,
                shop.state.value.failure
                    ?.error,
            )
        }

    @Test
    fun `a buy puts nothing on with the switch off and never a pack`() =
        runTest(main) {
            val shop =
                ShopViewModel(
                    Shopping(players, players),
                    GetProfile(players, players),
                    SetAvatar(players, players),
                    analytics,
                )
            shop.shown()
            testScheduler.advanceUntilIdle()
            shop.selectTab(ShopItemKind.CROWN)
            shop.select("crown.beanie")
            shop.wearNow(false)
            shop.ask()
            shop.act()
            testScheduler.advanceUntilIdle()
            shop.wearNow(true)
            shop.select(PACK)
            shop.ask()
            shop.act()
            testScheduler.advanceUntilIdle()

            val state = shop.state.value
            assertEquals(listOf("crown.beanie", PACK) to null, state.profile?.let { it.items to it.crownId })
            assertEquals(Bought(PACK, before = 40), state.bought)
            assertEquals(false, state.confirming)
            assertEquals(
                listOf(AnalyticsEvent.ITEM_BOUGHT, AnalyticsEvent.ITEM_BOUGHT),
                analytics.recorded.map { it.name },
            )
        }

    @Test
    fun `a shop that cannot be read offers Try again`() =
        runTest(main) {
            players.readFails = KvizicException(GameError.ITEM_NOT_FOUND)
            val shop =
                ShopViewModel(
                    Shopping(players, players),
                    GetProfile(players, players),
                    SetAvatar(players, players),
                    analytics,
                )

            shop.shown()
            testScheduler.advanceUntilIdle()

            assertEquals(
                GameError.ITEM_NOT_FOUND,
                shop.state.value.failure
                    ?.error,
            )
            assertEquals(null, shop.state.value.profile)
        }

    private class FakeShop :
        PlayerRepository,
        SessionRepository {
        var profile = PROFILE
        var refuse: KvizicException? = null
        var readFails: KvizicException? = null

        override suspend fun ensure(): String = profile.playerId

        override suspend fun profile(): Profile = profile

        override suspend fun setAvatar(avatarId: String): Profile =
            profile.copy(avatarId = avatarId).also {
                profile =
                    it
            }

        override suspend fun shop(): List<ShopItem> = readFails?.let { throw it } ?: ITEMS

        override suspend fun buy(itemId: String): Profile {
            refuse?.let { throw it }
            val price = ITEMS.first { it.id == itemId }.price
            return profile.copy(coins = profile.coins - price, items = profile.items + itemId).also { profile = it }
        }

        override suspend fun wear(
            frameId: String?,
            titleId: String?,
            crownId: String?,
        ): Profile = profile.copy(frameId = frameId, titleId = titleId, crownId = crownId).also { profile = it }
    }

    private companion object {
        const val PACK = "PACK_FRIENDS"

        val ITEMS =
            listOf(
                ShopItem("frame.spring", ShopItemKind.FRAME, 100),
                ShopItem("frame.scarf", ShopItemKind.FRAME, 250),
                ShopItem("crown.beanie", ShopItemKind.CROWN, 80),
                ShopItem("eagle", ShopItemKind.AVATAR, 300),
                ShopItem(PACK, ShopItemKind.OTHER, 30),
            )

        val PROFILE =
            Profile(
                playerId = "p1",
                displayName = "Брзи Јеж",
                nameSource = NameSource.GENERATED,
                avatarId = "hedgehog",
                playGamesLinked = false,
                stats = PlayerStats(),
                coins = 120,
            )
    }
}
