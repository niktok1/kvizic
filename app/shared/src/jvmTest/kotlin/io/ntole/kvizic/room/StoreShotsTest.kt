package io.ntole.kvizic.room

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import io.ntole.kvizic.core.domain.lobby.AnswerResult
import io.ntole.kvizic.core.domain.lobby.AskedQuestion
import io.ntole.kvizic.core.domain.lobby.GamePhase
import io.ntole.kvizic.core.domain.lobby.LobbySettings
import io.ntole.kvizic.core.domain.lobby.LobbyVisibility
import io.ntole.kvizic.core.domain.lobby.QuestionKind
import io.ntole.kvizic.core.domain.lobby.Reveal
import io.ntole.kvizic.core.domain.player.Achievement
import io.ntole.kvizic.core.domain.player.AchievementGroup
import io.ntole.kvizic.core.domain.player.Mate
import io.ntole.kvizic.core.domain.player.NameSource
import io.ntole.kvizic.core.domain.player.PlayerLevel
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.player.Profile
import io.ntole.kvizic.core.domain.player.ShopItem
import io.ntole.kvizic.core.domain.player.ShopItemKind
import io.ntole.kvizic.core.domain.player.TopicShare
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.core.region.ContentLanguages
import io.ntole.kvizic.design.avatar.AvatarArt
import io.ntole.kvizic.design.avatar.CrownArt
import io.ntole.kvizic.design.avatar.FrameArt
import io.ntole.kvizic.design.component.Stage
import io.ntole.kvizic.home.HomeActions
import io.ntole.kvizic.home.HomeCounts
import io.ntole.kvizic.home.HomeScreen
import io.ntole.kvizic.home.HomeState
import io.ntole.kvizic.home.ProfileScreen
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.navigation.BackTopBar
import io.ntole.kvizic.renderSettled
import io.ntole.kvizic.shop.Balance
import io.ntole.kvizic.shop.ShopActions
import io.ntole.kvizic.shop.ShopScreen
import io.ntole.kvizic.shop.ShopState
import io.ntole.kvizic.testThread
import io.ntole.kvizic.theme.GameTheme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/**
 * The stores' phone screenshots, Google Play's 1080 by 1920 and the App Store's 6.9 inch iPhone's 1320 by 2868:
 * Home, the lobby, a question with the picks on its tiles, the reveal, the results, the shop and the profile,
 * drawn by the game itself from the screens' tests' room. With `KVIZIC_DESIGN_DIR` set, each is written there as
 * `store-shot-<n>-<name>.png` for Play and `app-store-shot-<n>-<name>.png` for the App Store, in this order, one
 * set per store listing language (the default's files keep their old names; the rest take the language's tag as
 * a suffix).
 */
class StoreShotsTest {
    @Test
    fun `the stores' screenshots are drawn at a phone's full resolution`() {
        SAMPLES.forEach(::drawShots)
    }

    private fun drawShots(sample: Sample) {
        val topics =
            listOf(
                TOPICS[0].copy(names = named("Geografija", "Geografija", "Географија")),
                TOPICS[1].copy(names = named("Povijest", "Zgodovina", "Историја")),
                TOPICS[2].copy(names = named("Hrana i piće", "Hrana in pijača", "Храна и пијалаци")),
            )
        val question = AskedQuestion(2, 10, sample.question, "GEOGRAPHY", sample.options.size, QuestionKind.CHOICE)
        val named = lobby(settings = LobbySettings(name = sample.roomName, visibility = LobbyVisibility.PUBLIC))
        val onResults = MEMBERS.map { if (it.playerId == YOU) it.copy(onResults = true) else it }
        val shots: List<Pair<String, @Composable () -> Unit>> =
            listOf(
                "home" to {
                    HomeScreen(
                        HomeState(profile = PROFILE),
                        HomeActions(),
                        counts = HomeCounts(online = 128, searching = 7, publicRooms = 12),
                    )
                },
                "lobby" to { room(inLobby(GamePhase.Waiting(null), lobby = named), topics) },
                "question" to {
                    room(
                        inLobby(
                            answeringWith(
                                question = question,
                                options = sample.options,
                                answered = setOf("sova", "bojan", YOU),
                                myPick = 0,
                                picks = mapOf("sova" to 0, "bojan" to 1),
                            ),
                        ),
                        topics,
                    )
                },
                "reveal" to {
                    room(inLobby(revealingWith(question, sample.options, sample.explanation)), topics)
                },
                "results" to { room(inLobby(GamePhase.Waiting(RESULTS), lobby = lobby(members = onResults)), topics) },
                "shop" to { ShopScreen(SHOP, ShopActions()) },
                "profile" to {
                    Column(Modifier.fillMaxSize()) {
                        BackTopBar(
                            onBack = {},
                            title = LocalStrings.current.game.profile,
                            actions = { Balance(WORN.coins) },
                        )
                        Box(Modifier.weight(1f)) { ProfileScreen(HomeState(profile = WORN), topics) }
                    }
                },
            )
        PHONES.forEach { phone ->
            shots.forEachIndexed { index, (name, content) ->
                val scene =
                    ImageComposeScene(
                        width = phone.width * SCALE,
                        height = phone.height * SCALE,
                        density = Density(SCALE.toFloat()),
                        coroutineContext = testThread(),
                    ) {
                        GameTheme(sample.language) { Stage(Modifier.fillMaxSize()) { content() } }
                    }
                try {
                    val image = scene.renderSettled()
                    assertEquals(
                        phone.width * SCALE to phone.height * SCALE,
                        image.width to image.height,
                        "$name/${sample.language}",
                    )
                    System.getenv("KVIZIC_DESIGN_DIR")?.takeIf { it.isNotBlank() }?.let(::File)?.let { directory ->
                        directory.mkdirs()
                        val suffix = if (sample.language == Language.DEFAULT) "" else "-${sample.language.tag}"
                        File(directory, "${phone.prefix}-${index + 1}-$name$suffix.png")
                            .writeBytes(checkNotNull(image.encodeToData()).bytes)
                    }
                } finally {
                    scene.close()
                }
            }
        }
    }

    private fun answeringWith(
        question: AskedQuestion,
        options: List<String>,
        answered: Set<String>,
        myPick: Int?,
        picks: Map<String, Int>,
    ) = GamePhase.Answering(
        "game-1",
        PLAYERS,
        question,
        options,
        deadline(11.seconds, 15.seconds),
        answered,
        myPick,
        picks,
        STANDINGS,
    )

    private fun revealingWith(
        question: AskedQuestion,
        options: List<String>,
        explanation: String,
    ) = GamePhase.Revealing(
        "game-1",
        PLAYERS,
        Reveal(
            index = 2,
            count = 10,
            questionId = "q1",
            text = question.text,
            options = options,
            correct = 0,
            results =
                listOf(
                    AnswerResult("nina", 0, 88, 2_100, 1),
                    AnswerResult(YOU, 1, -25, 1_800, null),
                    AnswerResult("bojan", 0, 76, 4_000, 2),
                    AnswerResult("sova", 2, -12, 6_000, null),
                    AnswerResult("roda", null, 0, null, null),
                ),
            standings = STANDINGS,
            explanation = explanation,
            last = false,
        ),
        deadline(4.seconds, 5.seconds),
    )

    @Composable
    private fun room(
        state: io.ntole.kvizic.core.domain.lobby.LobbySessionState.InLobby,
        topics: List<Topic>,
    ) = RoomScreen(state, topics, note = null, bursts = emptyMap(), actions = RoomActions())

    /** A sample room and question, translated for the screenshot, never real bank content. */
    private data class Sample(
        val language: Language,
        val roomName: String,
        val question: String,
        val options: List<String>,
        val explanation: String,
    )

    private class Phone(
        val prefix: String,
        val width: Int,
        val height: Int,
    )

    private companion object {
        const val SCALE = 3

        val PHONES = listOf(Phone("store-shot", 360, 640), Phone("app-store-shot", 440, 956))

        val PROFILE =
            Profile(
                playerId = YOU,
                displayName = "Марко",
                nameSource = NameSource.PLAY_GAMES,
                avatarId = "hedgehog",
                playGamesLinked = true,
                stats = PlayerStats(gamesPlayed = 12, gamesWon = 3),
                level = PlayerLevel(number = 7, xpIntoLevel = 40, xpForLevel = 130),
                coins = 640,
            )

        val SHOP =
            ShopState(
                items =
                    FrameArt.DRAWN.map { ShopItem(it, ShopItemKind.FRAME, 200) } +
                        CrownArt.DRAWN.map { ShopItem(it, ShopItemKind.CROWN, 150) } +
                        AvatarArt.SHOP.map { ShopItem(it, ShopItemKind.AVATAR, 400) },
                profile = PROFILE.copy(items = listOf(AvatarArt.SHOP[0])),
                tab = ShopItemKind.AVATAR,
                selected = AvatarArt.SHOP[5],
            )

        val WORN =
            PROFILE.copy(
                items = listOf(FrameArt.DRAWN[4], CrownArt.DRAWN[1], AvatarArt.SHOP[0]),
                frameId = FrameArt.DRAWN[4],
                crownId = CrownArt.DRAWN[1],
                titleId = "title.lucky",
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
                mates = listOf(Mate("Нина", "fox", games = 14), Mate("Бојан", "bear", games = 9)),
                achievementGroups =
                    listOf(
                        AchievementGroup("start", lines("Почетак", "Početak", "Začetek", "Почеток")),
                        AchievementGroup("moments", lines("Тренуци", "Trenuci", "Trenutki", "Моменти")),
                    ),
                achievements =
                    listOf(
                        Achievement(
                            "ach.first_game",
                            lines("Прва партија", "Prva partija", "Prva partija", "Прва партија"),
                            emptyMap(),
                            1,
                            1,
                            earned = true,
                            group = "start",
                            titled = false,
                            icon = "flag",
                        ),
                        Achievement(
                            "title.lucky",
                            lines("Срећна рука", "Sretna ruka", "Srečna roka", "Среќна рака"),
                            emptyMap(),
                            1,
                            1,
                            earned = true,
                            group = "start",
                            icon = "thumb_up",
                        ),
                        Achievement(
                            "ach.curious",
                            lines("Радозналица", "Radoznalica", "Radovedna glava", "Љубопитна глава"),
                            emptyMap(),
                            5,
                            8,
                            earned = false,
                            group = "start",
                            titled = false,
                            icon = "search",
                        ),
                        Achievement(
                            "ach.on_a_roll",
                            lines("На таласу", "Na valu", "Na valu", "На бранот"),
                            emptyMap(),
                            1,
                            1,
                            earned = true,
                            group = "moments",
                            titled = false,
                            icon = "flame",
                        ),
                    ),
            )

        /** A name the server gives by content language: Croatian (Bosnian too), Slovenian and Macedonian. */
        fun named(
            hr: String,
            sl: String,
            mk: String,
        ) = mapOf("hr" to hr, "bs" to hr, "sl" to sl, "mk" to mk)

        /** [named] with the Serbian. */
        fun lines(
            sr: String,
            hr: String,
            sl: String,
            mk: String,
        ) = named(hr, sl, mk) + (ContentLanguages.SERBIAN to sr)

        /** One sample per store listing language (store-listing.md): Serbian in either script and the others. */
        val SAMPLES =
            listOf(
                Sample(
                    language = Language.DEFAULT,
                    roomName = "Петак у осам",
                    question = "Која је најдужа река на свету?",
                    options = listOf("Нил", "Амазон", "Јангце", "Мисисипи"),
                    explanation = "Нил је дуг око 6.650 km.",
                ),
                Sample(
                    language = Language.SERBIAN_LATIN,
                    roomName = "Petak u osam",
                    question = "Koja je najduža reka na svetu?",
                    options = listOf("Nil", "Amazon", "Jangce", "Misisipi"),
                    explanation = "Nil je dug oko 6.650 km.",
                ),
                Sample(
                    language = Language.CROATIAN,
                    roomName = "Petak u osam",
                    question = "Koja je najduža rijeka na svijetu?",
                    options = listOf("Nil", "Amazona", "Jangce", "Mississippi"),
                    explanation = "Nil je dug oko 6650 km.",
                ),
                Sample(
                    language = Language.SLOVENIAN,
                    roomName = "Petek ob osmih",
                    question = "Katera je najdaljša reka na svetu?",
                    options = listOf("Nil", "Amazonka", "Jangce", "Mississippi"),
                    explanation = "Nil je dolg približno 6650 km.",
                ),
                Sample(
                    language = Language.MACEDONIAN,
                    roomName = "Петок во осум",
                    question = "Која е најдолгата река на светот?",
                    options = listOf("Нил", "Амазон", "Јангце", "Мисисипи"),
                    explanation = "Нил е долг околу 6.650 км.",
                ),
            )
    }
}
