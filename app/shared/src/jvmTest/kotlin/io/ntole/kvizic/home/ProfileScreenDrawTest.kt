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
import io.ntole.kvizic.core.region.ContentLanguages
import io.ntole.kvizic.cutTexts
import io.ntole.kvizic.descriptions
import io.ntole.kvizic.design.avatar.AvatarArt
import io.ntole.kvizic.design.avatar.CrownArt
import io.ntole.kvizic.design.avatar.FrameArt
import io.ntole.kvizic.design.component.Stage
import io.ntole.kvizic.everyText
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.language.stringsOf
import io.ntole.kvizic.renderSettled
import io.ntole.kvizic.room.TOPICS
import io.ntole.kvizic.tap
import io.ntole.kvizic.testThread
import io.ntole.kvizic.theme.GameTheme
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The profile drawn off screen in each language: the player's stats, and every avatar to pick by its animal's name. */
class ProfileScreenDrawTest {
    @Test
    fun `the profile shows the player's stats and names every avatar`() {
        Language.entries.forEach { language ->
            val words = stringsOf(language).game
            assertEquals(
                AvatarArt.DRAWN.size - AvatarArt.SHOP.size,
                words.avatarNames.size,
                "$language: an animal's name for each avatar",
            )
            val economy = stringsOf(language).economy
            assertEquals(
                AvatarArt.SHOP.size,
                economy.animalNames.size,
                "$language: a name for each animal the shop sells",
            )
            assertEquals(FrameArt.DRAWN.size, economy.tiers.size, "$language: a name for each frame")
            assertEquals(CrownArt.DRAWN.size, economy.tiers.size, "$language: a name for each crown")
            val scene = scene(language)
            try {
                write("profile-${language.name.lowercase()}") { scene.renderSettled() }
                val shown = scene.everyText()
                listOf(
                    words.games.of(12, language),
                    words.wins.of(3, language),
                    words.level.fill(7),
                    "40 / 130",
                    words.correctShare.fill(66),
                    words.soloBest.fill("${words.medium} 940 · ${words.hard} 410"),
                    words.bestTopic.fill(if (language == Language.ENGLISH) "Geography" else stringsTopic(language)),
                    words.pickAvatar,
                ).forEach { assertTrue(it in shown, "$language: \"$it\" is not in $shown") }
                words.avatarNames.forEach { assertTrue(it in scene.descriptions(), "$language: $it") }
                assertTrue(words.xpProgress.fill(40, 130) in scene.descriptions(), "$language: the level's bar is said")
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun `an avatar tapped is asked for by its id`() {
        val words = stringsOf(Language.DEFAULT).game
        val picked = mutableListOf<String>()
        val scene = scene(Language.DEFAULT, onPick = { picked += it })
        try {
            scene.tap(words.avatarNames[AvatarArt.DRAWN.indexOf(AvatarArt.FROG)])
        } finally {
            scene.close()
        }
        assertEquals(listOf(AvatarArt.FROG), picked)
    }

    @Test
    fun `a guest's card connects Play Games and says why it could not`() {
        Language.entries.forEach { language ->
            val strings = stringsOf(language)
            val words = strings.game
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

    @Test
    fun `the titles say what earns each and how far the player is, and one earned is put on`() {
        Language.entries.forEach { language ->
            val strings = stringsOf(language)
            val worn = mutableListOf<String?>()
            val scene = scene(language, state = HomeState(profile = TITLED), onWearTitle = { worn += it })
            try {
                write("profile-titles-${language.name.lowercase()}") { scene.renderSettled() }
                val shown = scene.everyText()
                listOf(strings.titles.heading, "7 / 25", strings.economy.wear, strings.economy.takeOff).forEach {
                    assertTrue(it in shown, "$language: \"$it\" is not in $shown")
                }
                assertTrue(strings.titles.progress.fill(7, 25) in scene.descriptions(), "$language: the bar is said")
                assertEquals(emptyList(), scene.cutTexts(), "$language")
                scene.tap(strings.economy.wear)
            } finally {
                scene.close()
            }
            assertEquals(listOf<String?>("title.star"), worn, "$language")
        }
    }

    /** The test's best topic as the server names it, the Serbian, in [language]'s script. */
    private fun stringsTopic(language: Language): String = if (language.isCyrillic) "Географија" else "Geografija"

    /**
     * With `KVIZIC_DESIGN_DIR` set, a still of the profile is written there as a PNG for the owner to see;
     * [image] is drawn only then, since a scene is drawn settled when it is made, and a still nobody keeps
     * costs a draw.
     */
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
        onPick: (String) -> Unit = {},
        state: HomeState = HomeState(profile = PROFILE),
        onPlayGames: () -> Unit = {},
        onWearTitle: (String?) -> Unit = {},
    ): ImageComposeScene =
        ImageComposeScene(width = 360, height = 1200, density = Density(1f), coroutineContext = testThread()) {
            GameTheme(language) {
                Stage(Modifier.fillMaxSize()) {
                    ProfileScreen(state, TOPICS, onPick, onPlayGames = onPlayGames, onWearTitle = onWearTitle)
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
                stats =
                    PlayerStats(
                        gamesPlayed = 12,
                        gamesWon = 3,
                        answersGiven = 120,
                        answersCorrect = 80,
                        bestTopicId = "GEOGRAPHY",
                        soloRuns = 4,
                        soloBests = mapOf(LobbyDifficulty.HARD to 410, LobbyDifficulty.MEDIUM to 940),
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
                titleId = "title.lucky",
                achievements =
                    listOf(
                        achievement("title.lucky", "Срећна рука", "Прва победа", 1, 1),
                        achievement("title.finger", "Брзи прст", "Најбржи тачан одговор 25 пута", 7, 25),
                        achievement("title.star", "Звезда", "10 победа", 10, 10),
                    ),
            )
    }
}
