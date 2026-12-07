package io.ntole.kvizic.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import io.ntole.kvizic.core.domain.error.CoreError
import io.ntole.kvizic.core.domain.player.Achievement
import io.ntole.kvizic.core.domain.player.AchievementGroup
import io.ntole.kvizic.core.domain.player.Mate
import io.ntole.kvizic.core.domain.player.NameSource
import io.ntole.kvizic.core.domain.player.PlayerLevel
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.ShopItemKind
import io.ntole.kvizic.core.domain.player.TopicShare
import io.ntole.kvizic.core.domain.playgames.GameService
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

/**
 * The profile drawn off screen in each language, on a phone and at a large font: the figures, the crew, the topics,
 * the slots, the achievements.
 */
class ProfileScreenDrawTest {
    @Test
    fun `the profile says each figure, and cuts no word`() {
        Language.entries.forEach { language ->
            val strings = stringsOf(language)
            val game = strings.game
            val words = strings.profile
            assertEquals(AvatarArt.DRAWN.size - AvatarArt.SHOP.size, game.avatarNames.size, "$language: avatar names")
            assertEquals(AvatarArt.SHOP.size, strings.economy.animalNames.size, "$language: shop animal names")
            assertEquals(FrameArt.DRAWN.size, strings.economy.frameNames.size, "$language: a name for each frame")
            assertEquals(CrownArt.DRAWN.size, strings.economy.crownNames.size, "$language: a name for each crown")
            listOf(Density(1f), Density(1f, 1.3f)).forEach { density ->
                val where = "$language at ${density.fontScale}"
                val scene = scene(language, density = density)
                try {
                    write("profile-${language.name.lowercase()}-${density.fontScale}") { scene.renderSettled() }
                    val shown = scene.everyText()
                    val read = scene.texts()
                    listOf(words.games, words.right, words.wins, words.podiums, words.best)
                        .forEach { assertFalse(it in read, "$where: \"$it\" is read apart from its figure") }
                    listOf(words.mates, words.topics, words.locker, words.achievements, "40 / 130", "3 / 4").forEach {
                        assertTrue(it in shown, "$where: \"$it\" is not in $shown")
                    }
                    val said = scene.descriptions()
                    listOf(
                        "${words.games}: 8",
                        "${words.right}: 62%",
                        "${words.wins}: 3",
                        "${words.podiums}: 5",
                        "${words.best}: 1210",
                        game.xpProgress.fill(40, 130),
                        "${words.frame}: ${strings.economy.frameNames[3]}",
                    ).forEach { assertTrue(it in said, "$where: \"$it\" is not said in $said") }
                    val crew = ", ${game.games.of(14, language)}"
                    assertTrue(said.any { it.endsWith(crew) }, "$where: \"$crew\" is not said in $said")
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
            scene.tap("${words.frame}: ${economy.frameNames[3]}")
            write("profile-frames") { scene.renderSettled() }
            assertTrue(economy.plainFrame in scene.everyText(), "the plain frame is offered")
            assertFalse(economy.frameNames[0] in scene.everyText(), "a frame not bought is not offered")
            scene.tap(economy.plainFrame)
            scene.tap(strings.reactions.close)
            scene.tap("${words.avatar}: ${strings.avatarName("hedgehog")}")
            strings.game.avatarNames.forEach { assertTrue(it in scene.descriptions(), "$it is offered") }
            assertTrue(strings.avatarName(AvatarArt.SHOP[0]) in scene.descriptions(), "an animal bought is offered")
            scene.tap(strings.avatarName(AvatarArt.FROG))
            scene.tap(strings.reactions.close)
            scene.tap("${words.title}: Срећна рука")
            assertFalse(BADGE.title.values.single() in scene.descriptions(), "a badge is not worn")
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
    fun `a tap on a figure, the crew, an achievement or an empty title slot says what it is`() {
        val strings = stringsOf(Language.DEFAULT)
        val words = strings.profile
        val scene = scene(Language.DEFAULT)
        try {
            val said = scene.descriptions()
            val progress = strings.titles.progress.fill(7, 25)
            val finger = "Брзи прст: Најбржи тачан одговор 25 пута, $progress"
            val star = "Звезда: 10 победа, ${words.earned}"
            listOf(finger, star, "Географија, 78%").forEach { assertTrue(it in said, "\"$it\" is not said in $said") }
            assertTrue("Почетак" in scene.everyText(), "achievements stand under their groups")
            scene.tap("${words.wins}: 3")
            assertTrue(scene.everyText().any { words.winsHow in it }, "a figure says what it counts")
            scene.tap(words.mates)
            write("profile-mates-bubble") { scene.renderSettled() }
            assertTrue(words.matesHow in scene.everyText(), "the crew's heading says who they are")
            scene.tap(finger)
            write("profile-achievement-bubble") { scene.renderSettled() }
            assertTrue("Најбржи тачан одговор 25 пута" in scene.everyText(), "an achievement says what earns it")
            assertTrue("7 / 25" in scene.everyText(), "the bar says how far the player is")
            assertFalse(progress in scene.everyText(), "the bar's count is the only line of how far")
            scene.tap(star)
            assertTrue("10 победа" in scene.everyText(), "an earned achievement says what earned it")
            assertFalse(words.earned in scene.everyText(), "an earned achievement's bubble says only its rule")
        } finally {
            scene.close()
        }
        val untitled =
            scene(Language.DEFAULT, HomeState(profile = TITLED.copy(titleId = null, achievements = listOf(BADGE))))
        try {
            untitled.tap("${words.title}: ${words.noTitle}")
            assertTrue(
                untitled.everyText().any { words.titlesFrom in it },
                "an empty title slot says where titles come from",
            )
        } finally {
            untitled.close()
        }
    }

    @Test
    fun `a guest's card connects Play Games or Game Center and says why it could not`() {
        Language.entries.forEach { language ->
            val words = stringsOf(language).game
            mapOf(
                GameService.PLAY_GAMES to listOf(words.guest, words.guestKeepsLevel, words.playGamesNotSignedIn),
                GameService.GAME_CENTER to
                    listOf(words.guest, words.guestKeepsLevelGameCenter, words.gameCenterNotSignedIn),
            ).forEach { (service, shown) ->
                var taps = 0
                val guest =
                    HomeState(
                        profile = PROFILE,
                        playGamesAvailable = true,
                        gameService = service,
                        playGamesFailure = HomeFailure(CoreError.PLAY_GAMES_NOT_SIGNED_IN),
                    )
                val offered = scene(language, state = guest, onPlayGames = { taps++ })
                val linked = scene(language, state = guest.copy(profile = PROFILE.copy(playGamesLinked = true)))
                try {
                    write(
                        "profile-guest-${service.name.lowercase()}-${language.name.lowercase()}",
                    ) { offered.renderSettled() }
                    shown.forEach { assertTrue(it in offered.everyText(), "$language $service: \"$it\" is not shown") }
                    assertFalse(words.guest in linked.everyText(), "$language $service: a linked player is offered it")
                    offered.tap(words.connectPlayGames)
                } finally {
                    offered.close()
                    linked.close()
                }
                assertEquals(1, taps, "$language $service")
            }
        }
    }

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
        ImageComposeScene(width = 360, height = 1800, density = density, coroutineContext = testThread()) {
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
                        soloAnswersGiven = 40,
                        soloAnswersCorrect = 30,
                        podiums = 5,
                        bestRoomScore = 1210,
                        bestTopics =
                            listOf(
                                TopicShare("GEOGRAPHY", 120, 94),
                                TopicShare("HISTORY", 80, 57),
                                TopicShare("FOOD", 40, 26),
                            ),
                    ),
            )

        fun achievement(
            id: String,
            title: String,
            how: String,
            progress: Int,
            goal: Int,
            group: String = "over_time",
            titled: Boolean = true,
        ) = Achievement(
            id,
            mapOf(ContentLanguages.SERBIAN to title),
            mapOf(ContentLanguages.SERBIAN to how),
            progress,
            goal,
            earned = progress >= goal,
            group = group,
            titled = titled,
        )

        val BADGE =
            achievement("ach.first_game", "Прва партија", "Одиграј прву игру до краја", 1, 1, "start", titled = false)

        val TITLED =
            PROFILE.copy(
                playGamesLinked = true,
                titleId = "title.lucky",
                frameId = FrameArt.DRAWN[3],
                achievements =
                    listOf(
                        BADGE,
                        achievement("title.lucky", "Срећна рука", "Прва победа", 1, 1, "start"),
                        achievement("title.finger", "Брзи прст", "Најбржи тачан одговор 25 пута", 7, 25),
                        achievement("title.star", "Звезда", "10 победа", 10, 10),
                    ),
                achievementGroups =
                    listOf(
                        AchievementGroup("start", mapOf(ContentLanguages.SERBIAN to "Почетак")),
                        AchievementGroup("over_time", mapOf(ContentLanguages.SERBIAN to "Временом")),
                    ),
                mates =
                    listOf(
                        Mate("Ана", "fox", games = 14),
                        Mate("Маркоманија1999", "bear", games = 9),
                        Mate("Стефан", "owl", games = 4),
                    ),
            )
    }
}
