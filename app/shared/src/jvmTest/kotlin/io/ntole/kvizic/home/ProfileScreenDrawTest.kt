package io.ntole.kvizic.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import io.ntole.kvizic.core.domain.error.CoreError
import io.ntole.kvizic.core.domain.lobby.LobbyDifficulty
import io.ntole.kvizic.core.domain.player.Achievement
import io.ntole.kvizic.core.domain.player.NameSource
import io.ntole.kvizic.core.domain.player.PlayerLevel
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.ShopItemKind
import io.ntole.kvizic.core.region.ContentLanguages
import io.ntole.kvizic.cutTexts
import io.ntole.kvizic.descriptions
import io.ntole.kvizic.design.avatar.AvatarArt
import io.ntole.kvizic.design.avatar.CrownArt
import io.ntole.kvizic.design.avatar.FrameArt
import io.ntole.kvizic.design.component.Stage
import io.ntole.kvizic.everyText
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.avatarName
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.language.stringsOf
import io.ntole.kvizic.renderSettled
import io.ntole.kvizic.room.TOPICS
import io.ntole.kvizic.tap
import io.ntole.kvizic.testThread
import io.ntole.kvizic.texts
import io.ntole.kvizic.theme.GameTheme
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The profile drawn off screen in each language, on a phone and at a large font: rooms and solo apart, the slots, the achievements. */
class ProfileScreenDrawTest {
    @Test
    fun `the profile shows rooms and solo apart, says each line, and cuts no word`() {
        Language.entries.forEach { language ->
            val strings = stringsOf(language)
            val game = strings.game
            val words = strings.profile
            assertEquals(AvatarArt.DRAWN.size - AvatarArt.SHOP.size, game.avatarNames.size, "$language: avatar names")
            assertEquals(AvatarArt.SHOP.size, strings.economy.animalNames.size, "$language: shop animal names")
            assertEquals(FrameArt.DRAWN.size, strings.economy.tiers.size, "$language: a name for each frame")
            assertEquals(CrownArt.DRAWN.size, strings.economy.tiers.size, "$language: a name for each crown")
            listOf(Density(1f), Density(1f, 1.3f)).forEach { density ->
                val where = "$language at ${density.fontScale}"
                val scene = scene(language, density = density)
                try {
                    write("profile-${language.name.lowercase()}-${density.fontScale}") { scene.renderSettled() }
                    val shown = scene.everyText()
                    val read = scene.texts()
                    listOf(words.rooms, words.solo, words.games, words.right, words.wins, words.podiums, words.best)
                        .forEach { assertFalse(it in read, "$where: \"$it\" is read apart from its line") }
                    listOf(words.locker, words.achievements, "40 / 130", "7 / 25").forEach {
                        assertTrue(it in shown, "$where: \"$it\" is not in $shown")
                    }
                    val said = scene.descriptions()
                    listOf(
                        "${words.games}: ${words.inRooms.fill("8")}, ${words.inSolo.fill("4")}",
                        "${words.right}: ${words.inRooms.fill("62%")}, ${words.inSolo.fill("75%")}",
                        "${words.wins}: ${words.inRooms.fill("3")}",
                        "${words.podiums}: ${words.inRooms.fill("5")}",
                        "${words.best}: ${words.inRooms.fill("1210")}",
                        game.soloBest.fill("${game.medium} 940, ${game.hard} 410"),
                        game.xpProgress.fill(40, 130),
                        game.bestTopic.fill(if (language == Language.ENGLISH) "Geography" else topic(language)),
                        "${words.frame}: ${strings.economy.tiers[3]}",
                    ).forEach { assertTrue(it in said, "$where: \"$it\" is not said in $said") }
                    assertEquals(emptyList(), scene.cutTexts(), where)
                } finally {
                    scene.close()
                }
            }
        }
    }

    @Test
    fun `a slot opens what the player has of it, and a pick is worn`() {
        val strings = stringsOf(Language.DEFAULT)
        val words = strings.profile
        val economy = strings.economy
        val worn = mutableListOf<Pair<ShopItemKind, String?>>()
        val scene = scene(Language.DEFAULT, onWear = { kind, id -> worn += kind to id })
        try {
            scene.tap("${words.frame}: ${economy.tiers[3]}")
            write("profile-frames") { scene.renderSettled() }
            assertTrue(economy.plainFrame in scene.everyText(), "the plain frame is offered")
            assertFalse(economy.tiers[0] in scene.everyText(), "a frame not bought is not offered")
            scene.tap(economy.plainFrame)
            scene.tap(strings.reactions.close)
            scene.tap("${words.animal}: ${strings.avatarName("hedgehog")}")
            strings.game.avatarNames.forEach { assertTrue(it in scene.descriptions(), "$it is offered") }
            assertTrue(strings.avatarName(AvatarArt.SHOP[0]) in scene.descriptions(), "an animal bought is offered")
            scene.tap(strings.avatarName(AvatarArt.FROG))
            scene.tap(strings.reactions.close)
            scene.tap("${words.title}: Срећна рука")
            scene.tap(words.noTitle)
        } finally {
            scene.close()
        }
        assertEquals(
            listOf(ShopItemKind.FRAME to null, ShopItemKind.AVATAR to AvatarArt.FROG, ShopItemKind.TITLE to null),
            worn,
        )
    }

    @Test
    fun `each achievement says what earns it and how far the player is`() {
        val strings = stringsOf(Language.DEFAULT)
        val scene = scene(Language.DEFAULT)
        try {
            val said = scene.descriptions()
            val star = "Звезда: 10 победа, ${strings.profile.earned}"
            assertTrue("Брзи прст: Најбржи тачан одговор 25 пута, ${strings.titles.progress.fill(7, 25)}" in said)
            assertTrue(star in said, "$star is not in $said")
            assertTrue("Најбржи тачан одговор 25 пута" in scene.everyText(), "the next title to earn is told")
            scene.tap(star)
            assertTrue("10 победа" in scene.everyText(), "the one tapped is told")
        } finally {
            scene.close()
        }
    }

    @Test
    fun `a guest's card connects Play Games and says why it could not`() {
        Language.entries.forEach { language ->
            val words = stringsOf(language).game
            var taps = 0
            val guest =
                HomeState(
                    profile = PROFILE,
                    playGamesAvailable = true,
                    playGamesFailure = HomeFailure(CoreError.PLAY_GAMES_NOT_SIGNED_IN),
                )
            val offered = scene(language, state = guest, onPlayGames = { taps++ })
            val linked = scene(language, state = guest.copy(profile = PROFILE.copy(playGamesLinked = true)))
            try {
                write("profile-guest-${language.name.lowercase()}") { offered.renderSettled() }
                listOf(words.guest, words.guestKeepsLevel, words.playGamesNotSignedIn).forEach {
                    assertTrue(it in offered.everyText(), "$language: \"$it\" is not shown")
                }
                assertFalse(words.guest in linked.everyText(), "$language: a linked player is offered it")
                offered.tap(words.connectPlayGames)
            } finally {
                offered.close()
                linked.close()
            }
            assertEquals(1, taps, "$language")
        }
    }

    private fun topic(language: Language): String = if (language.isCyrillic) "Географија" else "Geografija"

    private fun write(
        name: String,
        image: () -> Image,
    ) {
        val directory = System.getenv("KVIZIC_DESIGN_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        directory.mkdirs()
        File(directory, "$name.png").writeBytes(checkNotNull(image().encodeToData()).bytes)
    }

    private fun scene(
        language: Language,
        state: HomeState = HomeState(profile = TITLED),
        density: Density = Density(1f),
        onWear: (ShopItemKind, String?) -> Unit = { _, _ -> },
        onPlayGames: () -> Unit = {},
    ): ImageComposeScene =
        ImageComposeScene(width = 360, height = 1000, density = density, coroutineContext = testThread()) {
            GameTheme(language) {
                Stage(Modifier.fillMaxSize()) {
                    ProfileScreen(state, TOPICS, onWear = onWear, onPlayGames = onPlayGames)
                }
            }
        }.also { it.renderSettled() }

    private companion object {
        val PROFILE =
            Profile(
                playerId = "p1",
                displayName = "Брзи Јеж",
                nameSource = NameSource.GENERATED,
                avatarId = "hedgehog",
                playGamesLinked = false,
                level = PlayerLevel(number = 7, xpIntoLevel = 40, xpForLevel = 130),
                items = listOf(FrameArt.DRAWN[3], CrownArt.DRAWN[0], AvatarArt.SHOP[0]),
                stats =
                    PlayerStats(
                        gamesPlayed = 12,
                        gamesWon = 3,
                        answersGiven = 120,
                        answersCorrect = 80,
                        bestTopicId = "GEOGRAPHY",
                        soloRuns = 4,
                        soloBests = mapOf(LobbyDifficulty.HARD to 410, LobbyDifficulty.MEDIUM to 940),
                        soloAnswersGiven = 40,
                        soloAnswersCorrect = 30,
                        podiums = 5,
                        bestRoomScore = 1210,
                    ),
            )

        fun achievement(
            id: String,
            title: String,
            how: String,
            progress: Int,
            goal: Int,
        ) = Achievement(
            id,
            mapOf(ContentLanguages.SERBIAN to title),
            mapOf(ContentLanguages.SERBIAN to how),
            progress,
            goal,
            earned = progress >= goal,
        )

        val TITLED =
            PROFILE.copy(
                playGamesLinked = true,
                titleId = "title.lucky",
                frameId = FrameArt.DRAWN[3],
                achievements =
                    listOf(
                        achievement("title.lucky", "Срећна рука", "Прва победа", 1, 1),
                        achievement("title.finger", "Брзи прст", "Најбржи тачан одговор 25 пута", 7, 25),
                        achievement("title.star", "Звезда", "10 победа", 10, 10),
                    ),
            )
    }
}
