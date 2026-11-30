package io.ntole.kvizic.room

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import io.ntole.kvizic.core.domain.lobby.LobbySettings
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.core.domain.topic.TopicGroup
import io.ntole.kvizic.cutTexts
import io.ntole.kvizic.descriptions
import io.ntole.kvizic.design.component.Stage
import io.ntole.kvizic.design.skin.Skins
import io.ntole.kvizic.everyText
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.language.stringsOf
import io.ntole.kvizic.nodes
import io.ntole.kvizic.renderSettled
import io.ntole.kvizic.shop.ShopAction
import io.ntole.kvizic.tap
import io.ntole.kvizic.testThread
import io.ntole.kvizic.texts
import io.ntole.kvizic.theme.GameTheme
import io.ntole.kvizic.type
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TopicPickerDrawTest {
    private val strings = stringsOf(Language.DEFAULT)
    private val words = strings.game

    @Test
    fun `the groups open to their topics, whose button picks all of the group or none`() {
        Skins.ALL.forEach { skin ->
            var picked by mutableStateOf(listOf<String>())
            val scene = scene(skin, { picked }) { picked = it }
            try {
                write("topics-${skin.id}", scene.renderSettled())
                val groups = scene.everyText()
                listOf("Знање", "Забава", words.otherTopics, words.allTopics).forEach {
                    assertTrue(it in groups, "${skin.id}: \"$it\" is not shown in $groups")
                }
                assertFalse("Географија" in groups, "${skin.id}: a group's topics show before it is opened")
                scene.tap("Знање")
                write("topics-${skin.id}-open", scene.renderSettled())
                assertTrue("Географија" in scene.everyText(), "${skin.id}: ${scene.everyText()}")
                scene.tap(words.wholeGroup)
                assertEquals(listOf("GEOGRAPHY", "HISTORY", "SCIENCE"), picked, skin.id)
                scene.tap(words.wholeGroup)
                assertEquals(emptyList(), picked, skin.id)
                scene.tap("Историја")
                assertEquals(listOf("HISTORY"), picked, skin.id)
                scene.tap(strings.back)
                assertFalse("Историја" in scene.everyText(), "${skin.id}: back left the group open")
                scene.tap(words.allTopics)
                assertEquals(emptyList(), picked, skin.id)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun `the groups and a group's topics stand whole at a large font`() {
        Skins.ALL.forEach { skin ->
            val scene = scene(skin, { listOf("HISTORY") }, scale = 1.3f) {}
            try {
                scene.renderSettled()
                assertEquals(emptyList(), scene.cutTexts(), skin.id)
                scene.tap("Знање")
                assertEquals(emptyList(), scene.cutTexts(), skin.id)
                scene.tap(strings.back)
                scene.tap(strings.packs.packs)
                assertEquals(emptyList(), scene.cutTexts(), skin.id)
                scene.tap("Пријатељи")
                assertEquals(emptyList(), scene.cutTexts(), skin.id)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun `a pack the player has not shows its price, and its card buys it and picks it`() {
        Skins.ALL.forEach { skin ->
            var picked by mutableStateOf(listOf<String>())
            var owned by mutableStateOf(emptySet<String>())
            var offered: String? = null
            val scene =
                ImageComposeScene(width = 360, height = 640, density = Density(1f), coroutineContext = testThread()) {
                    GameTheme(Language.DEFAULT, skin) {
                        Stage(Modifier.fillMaxSize()) {
                            TopicPicker(
                                picked,
                                PICKED_FROM,
                                GROUPS,
                                questionCount = 10,
                                onChange = { picked = it },
                                onDone = {},
                                packs =
                                    PackOffer(
                                        owned = owned,
                                        buy = ShopAction.Buy(price = 450, missing = 0),
                                        offer = { offered = it },
                                        confirm = { owned = owned + "PACK_FRIENDS" },
                                    ),
                            )
                        }
                    }
                }
            try {
                scene.renderSettled()
                scene.tap(strings.packs.packs)
                write("topics-${skin.id}-packs", scene.renderSettled())
                assertTrue("300 питања · 450 дуката" in scene.everyText(), "${skin.id}: ${scene.everyText()}")
                assertFalse(words.wholeGroup in scene.everyText(), "${skin.id}: packs are picked one by one")
                assertTrue(strings.packs.comingSoon in scene.everyText(), "${skin.id}: ${scene.everyText()}")
                scene.tap("Пријатељи")
                write("topics-${skin.id}-pack-card", scene.renderSettled())
                assertEquals("PACK_FRIENDS", offered, skin.id)
                assertTrue(scene.everyText().any { "десет сезона" in it }, "${skin.id}: ${scene.everyText()}")
                scene.tap("450")
                scene.renderSettled()
                assertEquals(listOf("PACK_FRIENDS"), picked, "${skin.id}: a pack bought is picked")
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun `a pack the room keeps from its last host is picked, and once left it locks again`() {
        Skins.ALL.forEach { skin ->
            var picked by mutableStateOf(listOf("PACK_FRIENDS"))
            val scene = scene(skin, { picked }) { picked = it }
            try {
                scene.renderSettled()
                scene.tap(strings.packs.packs)
                assertFalse("300 питања · 450 дуката" in scene.everyText(), "${skin.id}: ${scene.everyText()}")
                scene.tap("Пријатељи")
                assertEquals(emptyList(), picked, skin.id)
                assertTrue("300 питања · 450 дуката" in scene.everyText(), "${skin.id}: ${scene.everyText()}")
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun `the search finds a topic typed in Latin with no accents`() {
        Skins.ALL.forEach { skin ->
            val scene = scene(skin, { emptyList() }) {}
            try {
                scene.renderSettled()
                scene.tap(words.searchTopics)
                scene.type(0, "knjizev")
                val shown = scene.everyText()
                assertTrue("Језик и књижевност" in shown, "${skin.id}: $shown")
                assertFalse("Географија" in shown, "${skin.id}: a topic the search does not find is shown")
                scene.type(0, "zzz")
                assertTrue(words.noTopicFound in scene.everyText(), skin.id)
                scene.tap(strings.back)
                assertTrue("Знање" in scene.everyText(), "${skin.id}: back did not leave the search")
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun `the picker opened from the settings takes their place under one bar, and back closes it`() {
        Skins.ALL.forEach { skin ->
            var backs = 0
            val scene =
                ImageComposeScene(width = 360, height = 720, density = Density(1f), coroutineContext = testThread()) {
                    GameTheme(Language.DEFAULT, skin) {
                        Stage(Modifier.fillMaxSize()) {
                            SettingsScreen(
                                LobbySettings(),
                                PICKED_FROM,
                                onChange = {},
                                doneLabel = "OK",
                                onDone = {},
                                groups = GROUPS,
                                title = words.newRoom,
                                onBack = { backs++ },
                            )
                        }
                    }
                }
            try {
                scene.renderSettled()

                fun bars() = scene.nodes().count { strings.back in it.descriptions }
                assertEquals(1, bars(), "${skin.id}: the settings have no bar of their own")
                scene.tap(words.allTopics)
                assertEquals(1, bars(), "${skin.id}: the picker's bar stands under another")
                assertTrue(words.topics in scene.texts(), "${skin.id}: ${scene.texts()}")
                assertFalse(words.newRoom in scene.texts(), "${skin.id}: the settings' title over the picker")
                scene.tap(strings.back)
                assertTrue(words.newRoom in scene.texts(), "${skin.id}: back did not close the picker")
                assertEquals(0, backs, "${skin.id}: back from the picker left the settings")
                scene.tap(strings.back)
                assertEquals(1, backs, "${skin.id}")
            } finally {
                scene.close()
            }
        }
    }

    private fun scene(
        skin: io.ntole.kvizic.design.skin.Skin,
        picked: () -> List<String>,
        scale: Float = 1f,
        onChange: (List<String>) -> Unit,
    ): ImageComposeScene =
        ImageComposeScene(width = 360, height = 640, density = Density(1f, scale), coroutineContext = testThread()) {
            GameTheme(Language.DEFAULT, skin) {
                Stage(Modifier.fillMaxSize()) {
                    TopicPicker(picked(), PICKED_FROM, GROUPS, questionCount = 10, onChange = onChange, onDone = {})
                }
            }
        }

    private fun write(
        name: String,
        image: Image,
    ) {
        val directory = System.getenv("KVIZIC_DESIGN_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        directory.mkdirs()
        File(directory, "$name.png").writeBytes(checkNotNull(image.encodeToData()).bytes)
    }

    private companion object {
        val GROUPS =
            listOf(
                TopicGroup("KNOWLEDGE", "Знање", "Knowledge"),
                TopicGroup("ENTERTAINMENT", "Забава", "Entertainment"),
            )
        val PICKED_FROM =
            listOf(
                Topic("GEOGRAPHY", "Географија", "Geography", 40, groupId = "KNOWLEDGE"),
                Topic("HISTORY", "Историја", "History", 30, groupId = "KNOWLEDGE"),
                Topic("SCIENCE", "Наука и технологија", "Science", 4, groupId = "KNOWLEDGE"),
                Topic("MUSIC", "Музика", "Music", 25, groupId = "ENTERTAINMENT"),
                Topic("LANGUAGE", "Језик и књижевност", "Language", 12),
                Topic(
                    "PACK_FRIENDS",
                    "Пријатељи",
                    "Friends",
                    300,
                    price = 450,
                    descriptions =
                        mapOf(
                            "sr-Cyrl" to
                                "Рос, Рејчел, Моника, Чендлер, Џои и Фиби кроз свих десет сезона: ликови, везе, " +
                                "чувене сцене и реченице, гости и глумци.",
                        ),
                ),
            )
    }
}
