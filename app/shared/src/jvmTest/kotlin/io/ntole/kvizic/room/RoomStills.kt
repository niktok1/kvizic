package io.ntole.kvizic.room

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import io.ntole.kvizic.core.domain.lobby.LobbySessionState
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.design.component.Stage
import io.ntole.kvizic.design.skin.Skin
import io.ntole.kvizic.design.skin.Skins
import io.ntole.kvizic.language.Language
import io.ntole.kvizic.passTime
import io.ntole.kvizic.renderSettled
import io.ntole.kvizic.testThread
import io.ntole.kvizic.theme.GameTheme
import org.jetbrains.skia.Image
import java.io.File
import kotlin.time.Duration.Companion.milliseconds

/**
 * The room drawn off screen, in a skin and a language, Serbian Cyrillic unless one is named, on a small phone,
 * at the font's own size or a phone's larger one; with `KVIZIC_DESIGN_DIR` set, each still is written there as
 * a PNG. One class a stage of the room (the lobby, a question, the reveal and the results): the test JVMs share
 * out classes, never the tests of one, so the stages draw side by side.
 */
abstract class RoomStills {
    protected fun eachSkin(check: (Skin) -> Unit) = Skins.ALL.forEach(check)

    protected fun draw(
        skin: Skin,
        name: String,
        state: LobbySessionState.InLobby,
        actions: RoomActions = RoomActions(),
        topics: List<Topic> = TOPICS,
        width: Int = WIDTH,
        note: RoomNote? = null,
        bursts: Map<String, Burst> = emptyMap(),
        millis: Long? = null,
        height: Int = HEIGHT,
        fontScale: Float = 1f,
        language: Language = Language.DEFAULT,
        soloStats: PlayerStats? = null,
        check: (ImageComposeScene) -> Unit,
    ) {
        val scene =
            ImageComposeScene(
                width = width,
                height = height,
                density = Density(1f, fontScale),
                coroutineContext = testThread(),
            ) {
                GameTheme(language, skin) {
                    Stage(Modifier.fillMaxSize()) {
                        RoomScreen(
                            state,
                            topics,
                            note = note,
                            bursts = bursts,
                            actions = actions,
                            soloStats = soloStats,
                        )
                    }
                }
            }
        try {
            val image =
                if (millis == null) {
                    scene.renderSettled()
                } else {
                    scene.passTime(millis)
                    scene.render(millis.milliseconds.inWholeNanoseconds)
                }
            write("room-${skin.id}-$name", image)
            check(scene)
        } finally {
            scene.close()
        }
    }

    /** Writes [image] as the still [name] of the room, when `KVIZIC_DESIGN_DIR` is set. */
    protected fun write(
        name: String,
        image: Image,
    ) {
        val directory = System.getenv("KVIZIC_DESIGN_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        directory.mkdirs()
        File(directory, "$name.png").writeBytes(checkNotNull(image.encodeToData()).bytes)
    }

    protected fun Int.seconds() = kotlin.time.Duration.parse("${this}s")

    protected companion object {
        const val WIDTH = 360
        const val HEIGHT = 640

        /** A phone's large font, 130%, a common setting. */
        const val LARGE_FONT = 1.3f
    }
}
