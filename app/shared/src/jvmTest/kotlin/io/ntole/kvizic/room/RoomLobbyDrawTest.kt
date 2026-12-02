package io.ntole.kvizic.room

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import io.ntole.kvizic.core.domain.lobby.GamePhase
import io.ntole.kvizic.core.domain.lobby.LobbyDifficulty
import io.ntole.kvizic.core.domain.lobby.LobbyKind
import io.ntole.kvizic.core.domain.lobby.LobbySettings
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.cutTexts
import io.ntole.kvizic.descriptions
import io.ntole.kvizic.design.skin.Skins
import io.ntole.kvizic.everyNode
import io.ntole.kvizic.everyText
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.language.stringsOf
import io.ntole.kvizic.nodes
import io.ntole.kvizic.renderSettled
import io.ntole.kvizic.tap
import io.ntole.kvizic.texts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The lobby drawn off screen in every skin: waiting, for a member and for its host, a vote to put a player
 * out, the countdown, and a dropped connection.
 */
class RoomLobbyDrawTest : RoomStills() {
    @Test
    fun `the lobby shows its code in the bar, its seats, its settings and the reactions, and counts in no words`() {
        eachSkin { skin ->
            val words = stringsOf(Language.DEFAULT).game
            val copied = mutableListOf<String>()
            draw(skin, "lobby", inLobby(GamePhase.Waiting(null)), RoomActions(copyCode = { copied += it })) { scene ->
                val shown = scene.everyText()
                val said = scene.descriptions()
                val code = words.privateRoom + ", " + words.roomCode + ": 4 8 2 9 1 5"
                assertTrue(code in said, "${skin.id}: the code is not said as $code: $said")
                // The seats show who is in and how many more fit, the host's microphone and the player's own.
                listOf("5 / 8", words.players, words.freeSeat, words.host, words.you).forEach {
                    assertFalse(it in shown, "${skin.id}: \"$it\" is written in $shown")
                }
                assertEquals(3, said.count { it == words.freeSeatInvite }, "${skin.id}: $said")
                // A seat says its level first, then what else it shows: "Ниво 12, водитељ".
                listOf(words.host, words.you).forEach { word ->
                    assertTrue(said.any { word in it }, "${skin.id}: no seat says \"$word\": $said")
                }
                EMOTES.forEach { assertTrue(it.name(words) in said, "${skin.id}: ${it.id}") }
                // The code stands in the top bar, over the seats, never on them.
                val bar = scene.nodes().first { code in it.descriptions }
                val seat = scene.nodes().first { "Нина" in it.texts }.boundsInRoot
                assertTrue(bar.boundsInRoot.bottom <= seat.top, "${skin.id}: the code at $bar is on the seats at $seat")
                assertTrue(words.reactionNudge in shown, "${skin.id}: a member cannot nudge the host")
                assertFalse(words.start in shown, "${skin.id}: a member has no Start")
                // A long press copies the code.
                bar.config[androidx.compose.ui.semantics.SemanticsActions.OnLongClick].action?.invoke()
            }
            assertEquals(listOf("482915"), copied, skin.id)
        }
    }

    @Test
    fun `a seat wears its member's level and says it, and a member the server gave none wears none`() {
        eachSkin { skin ->
            val words = stringsOf(Language.DEFAULT).game
            draw(skin, "lobby-levels", inLobby(GamePhase.Waiting(null))) { scene ->
                val said = scene.descriptions()
                MEMBERS.forEach { member ->
                    val level = words.level.fill(member.level)
                    assertTrue(said.any { level in it }, "${skin.id}: no seat says \"$level\": $said")
                }
                val shown = scene.everyText()
                listOf(
                    "12",
                    "3",
                    "7",
                    "24",
                    "1",
                ).forEach { assertTrue(it in shown, "${skin.id}: no badge shows $it: $shown") }
            }
            val unknown = lobby(members = MEMBERS.map { it.copy(level = 0) })
            draw(skin, "lobby-no-levels", inLobby(GamePhase.Waiting(null), lobby = unknown)) { scene ->
                val said = scene.descriptions()
                assertFalse(said.any { "Ниво" in it }, "${skin.id}: a seat says a level it has none of: $said")
            }
        }
    }

    @Test
    fun `a seat's title stands small under the name and the longest in every language fits whole`() {
        val titles =
            listOf(
                "Енциклопедија",
                "Књишки мољац",
                "Knjiški moljac",
                "Enciklopedija",
                "Knjižni molj",
                "Книжен молец",
                "Encyclopedia",
                "Know-it-all",
            )
        val more =
            listOf(member("ana", "Ана", "cat", 5), member("ivan", "Иван", "wolf", 6), member("lea", "Леа", "deer", 7))
        val members = MEMBERS + more
        val titled = lobby(members = members.zip(titles) { member, title -> member.copy(title = title) })
        (listOf(Skins.Default to LARGE_FONT) + Skins.ALL.map { it to 1f }).forEach { (skin, font) ->
            val name = "lobby-titles" + if (font == 1f) "" else "-$font"
            draw(skin, name, inLobby(GamePhase.Waiting(null), lobby = titled), fontScale = font) { scene ->
                val cut = scene.cutTexts()
                titles.forEach { assertFalse(it in cut, "${skin.id} at $font: the title $it is cut") }
                val nodes = scene.everyNode()
                val nina = nodes.first { "Нина" in it.texts }.boundsInRoot
                val title = nodes.first { titles[0] in it.texts }.boundsInRoot
                assertTrue(title.top >= nina.bottom, "${skin.id}: the title at $title is not under the name at $nina")
                assertTrue(title.height < nina.height * 0.8f, "${skin.id}: the title is not small beside the name")
            }
        }
    }

    @Test
    fun `a public room's code is said as public`() {
        val words = stringsOf(Language.DEFAULT).game
        val state = inLobby(GamePhase.Waiting(null), lobby = lobby(kind = LobbyKind.PUBLIC))
        draw(Skins.Default, "lobby-public", state) { scene ->
            val code = words.publicRoom + ", " + words.roomCode + ": 4 8 2 9 1 5"
            assertTrue(code in scene.descriptions(), "${scene.descriptions()}")
        }
    }

    @Test
    fun `the host starts the game, and taps a member to choose what to do with them`() {
        eachSkin { skin ->
            val words = stringsOf(Language.DEFAULT).game
            var started = 0
            val kicked = mutableListOf<String>()
            val state = inLobby(GamePhase.Waiting(null), lobby = lobby(host = YOU))
            draw(skin, "lobby-host", state, RoomActions(start = { started++ }, kick = { kicked += it })) { scene ->
                assertTrue(words.start in scene.texts(), "${skin.id}: ${scene.texts()}")
                assertFalse(words.reactionNudge in scene.texts(), "${skin.id}: the host can nudge themselves")
                scene.tap(words.start)
                val nina = scene.nodes().first { "Нина" in it.texts }
                nina.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action?.invoke()
                scene.renderSettled()
                scene.tap(words.removePlayer)
            }
            assertEquals(1, started, skin.id)
            assertEquals(listOf("nina"), kicked, skin.id)
        }
    }

    @Test
    fun `a member votes a player out from their seat, sees the count there, and takes the vote back`() {
        eachSkin { skin ->
            val words = stringsOf(Language.DEFAULT).game
            val votes = mutableListOf<String?>()
            draw(
                skin,
                "lobby-vote",
                inLobby(GamePhase.Waiting(null)),
                RoomActions(voteKick = { votes += it }),
            ) { scene ->
                tapSeat(scene, "Бојан")
                assertFalse(words.withdrawVote in scene.texts(), "${skin.id}: no vote of his to take back")
                scene.tap(words.voteKick)
            }
            val voted =
                MEMBERS.map {
                    if (it.playerId ==
                        "bojan"
                    ) {
                        it.copy(kickVotes = 2, kickVotesNeeded = 3, kickVotedByYou = true)
                    } else {
                        it
                    }
                }
            val state = inLobby(GamePhase.Waiting(null), lobby = lobby(members = voted))
            draw(skin, "lobby-voted", state, RoomActions(voteKick = { votes += it })) { scene ->
                val said = words.kickVotes.fill(2, 3)
                assertTrue(said in scene.descriptions(), "${skin.id}: the seat does not say the votes")
                tapSeat(scene, "Бојан")
                assertTrue(said in scene.everyText(), "${skin.id}: the dialog does not say the votes")
                scene.tap(words.withdrawVote)
            }
            assertEquals(listOf("bojan", null), votes, skin.id)
        }
    }

    @Test
    fun `a room with a seat free invites from its button and its free seats, with the link that opens it`() {
        val words = stringsOf(Language.DEFAULT).game
        val shared = mutableListOf<String>()
        val actions = RoomActions(share = { shared += it })
        draw(Skins.Default, "lobby-invite", inLobby(GamePhase.Waiting(null)), actions) { scene ->
            val button = scene.nodes().first { words.invite in it.texts }
            button.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action?.invoke()
            val free = scene.nodes().first { words.freeSeatInvite in it.descriptions }
            free.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action?.invoke()
        }
        assertEquals(2, shared.size, "$shared")
        shared.forEach { assertTrue("https://kvizic.ntole.com/j/482915" in it && "482915" in it.substringAfter("\n")) }
    }

    @Test
    fun `a full room and the countdown invite nobody`() {
        val words = stringsOf(Language.DEFAULT).game
        val full = inLobby(GamePhase.Waiting(null), lobby = lobby(settings = LobbySettings(maxPlayers = 5)))
        val counting = inLobby(GamePhase.Countdown(deadline(3.seconds()), null))
        listOf("lobby-full" to full, "countdown-invite" to counting).forEach { (name, state) ->
            draw(Skins.Default, name, state) { scene ->
                assertFalse(words.invite in scene.everyText(), name)
                assertFalse(scene.descriptions().any { words.freeSeatInvite in it }, name)
            }
        }
    }

    @Test
    fun `nobody votes during the countdown, but the host still chooses`() {
        val words = stringsOf(Language.DEFAULT).game
        draw(Skins.Default, "countdown-member", inLobby(GamePhase.Countdown(deadline(3.seconds()), null))) { scene ->
            val seat = scene.nodes().first { "Бојан" in it.texts }
            assertFalse(androidx.compose.ui.semantics.SemanticsActions.OnClick in seat.config, "a seat to vote from")
            assertFalse(words.voteKick in scene.texts())
        }
    }

    @Test
    fun `a snack comes down over the lobby and says what changed and one that asks has the word that answers it`() {
        eachSkin { skin ->
            val words = stringsOf(Language.DEFAULT).game
            var stayed = 0
            val state = inLobby(GamePhase.Waiting(null), lobby = lobby(host = YOU))
            var calm = androidx.compose.ui.geometry.Rect.Zero
            draw(skin, "lobby-snack-none", state) { scene ->
                calm = scene.nodes().first { "Нина" in it.texts }.boundsInRoot
            }
            draw(skin, "lobby-snack-asks", state, RoomActions(stay = { stayed++ }), note = RoomNote.HostIdle) { scene ->
                val shown = scene.everyText()
                listOf(words.hostIdle, words.stillWaiting, words.start).forEach {
                    assertTrue(it in shown, "${skin.id}: \"$it\" is not in $shown")
                }
                // Over the room, moving nothing: the seats stand where they stand without it.
                val seat = scene.nodes().first { "Нина" in it.texts }.boundsInRoot
                assertEquals(calm, seat, "${skin.id}: the snack moved the seats")
                val snack = scene.nodes().first { words.stillWaiting in it.texts }.boundsInRoot
                assertTrue(snack.top >= 0f && snack.bottom <= HEIGHT, "${skin.id}: the snack's button is at $snack")
                scene.tap(words.stillWaiting)
            }
            assertEquals(1, stayed, skin.id)

            val before = LobbySettings(secondsPerQuestion = 15)
            val after = before.copy(questionCount = 15, secondsPerQuestion = 20)
            draw(
                skin,
                "lobby-snack-settings",
                inLobby(GamePhase.Waiting(null)),
                note = RoomNote.SettingsChanged(before, after),
            ) { scene ->
                val shown = scene.everyText()
                val changed = words.questionCount.of(15, Language.DEFAULT) + ", " + words.seconds.fill(20)
                assertTrue(words.settingsChanged.fill(changed) in shown, "${skin.id}: $shown")
            }
            draw(
                skin,
                "lobby-snack-host",
                inLobby(GamePhase.Waiting(null)),
                note = RoomNote.HostChanged("Нина", you = false),
            ) { scene ->
                assertTrue(words.hostChanged.fill("Нина") in scene.everyText(), "${skin.id}: ${scene.everyText()}")
            }
        }
    }

    @Test
    fun `the host's key opens the settings with the code kept in place, and a member's chip explains itself`() {
        val strings = stringsOf(Language.DEFAULT)
        val words = strings.game
        val names =
            "Географија,Историја,Музика,Филм и серије,Наука и технологија,Храна и пиће,Природа и животиње,Уметност"
                .split(",")
        val topics = names.mapIndexed { i, name -> Topic("T$i", name, name, 40) }
        val settings = LobbySettings(topics = topics.map { it.id })
        val seconds = words.seconds.fill(settings.secondsPerQuestion)
        val time = strings.roomSettings.timeSaid.fill(seconds)
        val summary = "Географија, Историја +6"
        val named = names.take(6).joinToString(", ") + " +2"
        val code = words.privateRoom + ", " + words.roomCode + ": 4 8 2 9 1 5"
        val host = lobby(host = YOU, settings = settings)
        listOf(Skins.Default to LARGE_FONT, *Skins.ALL.map { it to 1f }.toTypedArray()).forEach { (skin, font) ->
            val where = "${skin.id} at $font"
            val suffix = if (font == 1f) "" else "-1.3"
            val codeAt = mutableListOf<Float>()
            val waiting = inLobby(GamePhase.Waiting(null), lobby = host)
            draw(skin, "lobby-key$suffix", waiting, topics = topics, fontScale = font) {
                assertTrue(words.settings in it.descriptions(), "$where: no key")
                codeAt += it.centreOf(code)
                it.touch(seconds, release = false)
                write("room-${skin.id}-lobby-key-pressed$suffix", it.renderSettled())
            }
            val counting = inLobby(GamePhase.Countdown(deadline(3.seconds()), null), lobby = host)
            draw(skin, "lobby-key-countdown$suffix", counting, topics = topics, fontScale = font) {
                assertFalse(words.settings in it.descriptions(), "$where: a key in the countdown")
                codeAt += it.centreOf(code)
            }
            val member = inLobby(GamePhase.Waiting(null), lobby = lobby(settings = settings))
            draw(skin, "lobby-chips$suffix", member, topics = topics, fontScale = font) {
                codeAt += it.centreOf(code)
                it.touch(seconds)
                write("room-${skin.id}-lobby-bubble-time$suffix", it.renderSettled())
                assertTrue(time in it.everyText(), "$where: ${it.everyText()}")
                assertEquals(emptyList(), it.cutTexts().filterNot { cut -> MEMBERS.any { m -> m.name == cut } }, where)
                it.touch(summary)
                write("room-${skin.id}-lobby-bubble-topics$suffix", it.renderSettled())
                assertTrue(named in it.everyText() && time !in it.everyText(), "$where: ${it.everyText()}")
                assertEquals(emptyList(), it.cutTexts().filterNot { cut -> MEMBERS.any { m -> m.name == cut } }, where)
                it.touch(summary)
                it.renderSettled()
                assertFalse(named in it.everyText(), "$where: a second tap leaves the bubble open")
            }
            assertEquals(1, codeAt.distinct().size, "$where: the code moves: $codeAt")
        }
    }

    private fun ImageComposeScene.centreOf(description: String): Float =
        nodes()
            .first { description in it.descriptions }
            .boundsInRoot.center.x

    private fun ImageComposeScene.touch(
        text: String,
        release: Boolean = true,
    ) {
        val at = nodes().first { text in it.texts }.boundsInRoot.center
        sendPointerEvent(PointerEventType.Press, at, type = PointerType.Touch)
        if (release) sendPointerEvent(PointerEventType.Release, at, type = PointerType.Touch)
    }

    @Test
    fun `the lobby calls the room by its name over its seats and the longest name fits whole`() {
        eachSkin { skin ->
            val longest = "Ш".repeat(24)
            listOf("Петак увече", longest).forEach { name ->
                val state =
                    inLobby(GamePhase.Waiting(null), lobby = lobby(settings = LobbySettings(name = name)))
                draw(skin, "lobby-named-${name.length}", state) { scene ->
                    val title = scene.nodes().first { name in it.texts }.boundsInRoot
                    val seat = scene.nodes().first { "Нина" in it.texts }.boundsInRoot
                    assertTrue(title.bottom <= seat.top, "${skin.id}: the name at $title is on the seats at $seat")
                    assertTrue(title.left >= 0f && title.right <= WIDTH, "${skin.id}: the name is cut: $title")
                }
            }
        }
    }

    @Test
    fun `a solo run picks its level on the gauge and shows the best at it and the runs played`() {
        eachSkin { skin ->
            val strings = stringsOf(Language.DEFAULT)
            val words = strings.game
            val said = strings.roomSettings
            val stats =
                PlayerStats(
                    soloRuns = 14,
                    soloBests = mapOf(LobbyDifficulty.MEDIUM to 940),
                    soloAnswersGiven = 100,
                    soloAnswersCorrect = 68,
                )
            val alone = MEMBERS.filter { it.playerId == YOU }
            listOf(LobbyDifficulty.MEDIUM, LobbyDifficulty.HARD).forEach { level ->
                listOf(1f, LARGE_FONT).forEach { scale ->
                    val picked = mutableListOf<LobbyDifficulty>()
                    val solo =
                        inLobby(
                            GamePhase.Waiting(null),
                            lobby =
                                lobby(
                                    alone,
                                    host = YOU,
                                    kind = LobbyKind.SOLO,
                                    settings = LobbySettings(difficulty = level),
                                ),
                        )
                    val name = "solo-${level.name.lowercase()}-${(scale * 100).toInt()}"
                    draw(
                        skin,
                        name,
                        solo,
                        RoomActions(chooseDifficulty = {
                            picked += it
                        }),
                        fontScale = scale,
                        soloStats = stats,
                    ) { scene ->
                        val where = "${skin.id} $level $scale"
                        assertEquals(emptyList(), scene.cutTexts(), where)
                        val shown = scene.everyText()
                        assertTrue(words.games.of(14, Language.DEFAULT) in shown, "$where: $shown")
                        assertTrue(words.correctShare.fill(68) in shown, "$where: $shown")
                        val record = "${said.record}: 940" in scene.descriptions()
                        assertEquals(level == LobbyDifficulty.MEDIUM, record, "$where: the best shown at $level")
                        scene.tap("${words.difficulty}, ${said.less}")
                        val harder = scene.nodes().first { "${words.difficulty}, ${said.more}" in it.descriptions }
                        val off = harder.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled)
                        assertEquals(level == LobbyDifficulty.HARD, off, "$where: harder than hard")
                    }
                    assertEquals(listOf(LobbyDifficulty.entries[level.ordinal - 1]), picked, skin.id)
                }
            }
        }
    }

    @Test
    fun `the countdown takes the start's place`() {
        eachSkin { skin ->
            val words = stringsOf(Language.DEFAULT).game
            draw(
                skin,
                "countdown",
                inLobby(GamePhase.Countdown(deadline(3.seconds()), null), lobby = lobby(host = YOU)),
            ) { scene ->
                assertTrue(words.gameStarting in scene.everyText(), "${skin.id}: ${scene.everyText()}")
                assertFalse(words.start in scene.everyText(), skin.id)
            }
        }
    }

    @Test
    fun `a dropped connection says it is being made again`() {
        val words = stringsOf(Language.DEFAULT).game
        draw(Skins.Default, "reconnecting", inLobby(GamePhase.Waiting(null), reconnecting = true)) { scene ->
            assertTrue(words.reconnecting in scene.everyText(), "${scene.everyText()}")
        }
    }

    /** Taps the seat of the member named [name], as a finger would. */
    private fun tapSeat(
        scene: ImageComposeScene,
        name: String,
    ) {
        val seat = scene.nodes().first { name in it.texts }
        seat.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action?.invoke()
        scene.renderSettled()
    }
}
