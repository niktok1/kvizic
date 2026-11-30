package io.ntole.kvizic.design.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import io.ntole.kvizic.design.icon.KvizicIcons.circle
import io.ntole.kvizic.design.icon.KvizicIcons.icon
import io.ntole.kvizic.design.icon.KvizicIcons.outline

/**
 * A picture for each topic and topic group the server lists, by its id, drawn as [KvizicIcons] are: a few strokes
 * on a 24 by 24 grid, tinted by the skin. An id this build has no picture for shows [Unknown], so a topic added on
 * the server shows at once and gets its picture with a later release.
 */
object TopicIcons {
    /** The picture of the topic or group [id], or [Unknown]. */
    fun of(id: String): ImageVector =
        when (id) {
            "GEOGRAPHY" -> map
            "HISTORY" -> scroll
            "SCIENCE" -> flask
            "LANGUAGE" -> book
            "MUSIC" -> notes
            "FILM_TV" -> clapper
            "SPORT" -> medal
            "FOOD" -> cutlery
            "NATURE" -> leaf
            "ART" -> palette
            "MYTHOLOGY" -> trident
            "BODY" -> pulse
            "VEHICLES" -> car
            "GAMES" -> gamepad
            "COMICS" -> speech
            "TECH" -> signal
            "SPACE" -> rocket
            "MATH" -> sums
            "CAPITALS" -> parliament
            "LANDMARKS" -> tower
            "CUSTOMS" -> gift
            "CELEBRITIES" -> star
            "FOOTBALL" -> football
            "BASKETBALL" -> basketball
            "KNOWLEDGE" -> bulb
            "ENTERTAINMENT" -> popper
            "PACKS" -> cards
            "PACK_FRIENDS" -> mug
            else -> Unknown
        }

    /** A group's picture where its id is a topic's too, as Sport's is: a cup. */
    fun ofGroup(id: String): ImageVector = if (id == "SPORT") cup else of(id)

    /** A question mark in a ring: a topic this build has no picture for. */
    val Unknown: ImageVector by lazy {
        icon("Unknown") {
            outline {
                circle(x = 12f, y = 12f, radius = 9f)
                moveTo(9.5f, 9.5f)
                curveTo(9.5f, 7.2f, 14.5f, 7.2f, 14.5f, 9.8f)
                curveTo(14.5f, 11.8f, 12f, 11.8f, 12f, 14f)
            }
            dot(12f, 17f, 1.2f)
        }
    }

    private val map by lazy {
        icon("Map") {
            outline {
                moveTo(3f, 6f)
                lineTo(9f, 4f)
                lineTo(15f, 6f)
                lineTo(21f, 4f)
                lineTo(21f, 18f)
                lineTo(15f, 20f)
                lineTo(9f, 18f)
                lineTo(3f, 20f)
                close()
                moveTo(9f, 4f)
                verticalLineTo(18f)
                moveTo(15f, 6f)
                verticalLineTo(20f)
            }
        }
    }

    private val scroll by lazy {
        icon("Scroll") {
            outline {
                moveTo(7f, 4f)
                horizontalLineTo(18f)
                curveTo(19.7f, 4f, 19.7f, 8f, 18f, 8f)
                horizontalLineTo(17f)
                verticalLineTo(18f)
                curveTo(17f, 19.3f, 16f, 20f, 15f, 20f)
                horizontalLineTo(5f)
                curveTo(3.3f, 20f, 3.3f, 16f, 5f, 16f)
                horizontalLineTo(13f)
                verticalLineTo(18f)
                curveTo(13f, 19.3f, 14f, 20f, 15f, 20f)
                moveTo(7f, 4f)
                curveTo(5.3f, 4f, 5.3f, 8f, 7f, 8f)
                verticalLineTo(16f)
                moveTo(9.5f, 10f)
                horizontalLineTo(14.5f)
                moveTo(9.5f, 13f)
                horizontalLineTo(14.5f)
            }
        }
    }

    private val flask by lazy {
        icon("Flask") {
            outline {
                moveTo(9f, 3f)
                horizontalLineTo(15f)
                moveTo(10f, 3f)
                verticalLineTo(9f)
                lineTo(4.8f, 18.6f)
                curveTo(4.2f, 19.8f, 5f, 21f, 6.3f, 21f)
                horizontalLineTo(17.7f)
                curveTo(19f, 21f, 19.8f, 19.8f, 19.2f, 18.6f)
                lineTo(14f, 9f)
                verticalLineTo(3f)
                moveTo(7.5f, 15f)
                horizontalLineTo(16.5f)
            }
        }
    }

    private val book by lazy {
        icon("Book") {
            outline {
                moveTo(12f, 6.5f)
                curveTo(9.5f, 4.8f, 5.5f, 4.6f, 3f, 5.5f)
                verticalLineTo(19f)
                curveTo(5.5f, 18.1f, 9.5f, 18.3f, 12f, 20f)
                curveTo(14.5f, 18.3f, 18.5f, 18.1f, 21f, 19f)
                verticalLineTo(5.5f)
                curveTo(18.5f, 4.6f, 14.5f, 4.8f, 12f, 6.5f)
                close()
                moveTo(12f, 6.5f)
                verticalLineTo(20f)
            }
        }
    }

    private val notes by lazy {
        icon("Notes") {
            outline {
                moveTo(9f, 17f)
                verticalLineTo(6f)
                lineTo(19f, 4f)
                verticalLineTo(15f)
                moveTo(9f, 9.5f)
                lineTo(19f, 7.5f)
            }
            dot(6.8f, 17f, 2.4f)
            dot(16.8f, 15f, 2.4f)
        }
    }

    private val clapper by lazy {
        icon("Clapper") {
            outline {
                moveTo(4f, 10f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                curveTo(20f, 19.6f, 19.6f, 20f, 19f, 20f)
                horizontalLineTo(5f)
                curveTo(4.4f, 20f, 4f, 19.6f, 4f, 19f)
                close()
                moveTo(4f, 10f)
                lineTo(3.3f, 7f)
                lineTo(18.8f, 3.4f)
                lineTo(19.5f, 6.4f)
                moveTo(8f, 6.1f)
                lineTo(10.3f, 9f)
                moveTo(13f, 5f)
                lineTo(15.3f, 7.9f)
            }
        }
    }

    private val medal by lazy {
        icon("Medal") {
            outline {
                moveTo(8f, 3f)
                lineTo(10.5f, 9.6f)
                moveTo(16f, 3f)
                lineTo(13.5f, 9.6f)
                circle(x = 12f, y = 15f, radius = 5.5f)
            }
            dot(12f, 15f, 2f)
        }
    }

    private val cutlery by lazy {
        icon("Cutlery") {
            outline {
                moveTo(5f, 3f)
                verticalLineTo(8f)
                curveTo(5f, 10f, 6f, 11f, 7.5f, 11f)
                curveTo(9f, 11f, 10f, 10f, 10f, 8f)
                verticalLineTo(3f)
                moveTo(7.5f, 3f)
                verticalLineTo(21f)
                moveTo(17f, 21f)
                verticalLineTo(3f)
                curveTo(19.5f, 4.5f, 20f, 8f, 20f, 12f)
                horizontalLineTo(17f)
            }
        }
    }

    private val leaf by lazy {
        icon("Leaf") {
            outline {
                moveTo(5f, 19f)
                curveTo(5f, 9.5f, 11f, 4f, 20f, 4f)
                curveTo(20f, 13f, 14.5f, 19f, 5f, 19f)
                close()
                moveTo(4f, 20f)
                lineTo(14f, 10f)
            }
        }
    }

    private val palette by lazy {
        icon("Palette") {
            outline {
                moveTo(12f, 3f)
                curveTo(7f, 3f, 3f, 7f, 3f, 12f)
                curveTo(3f, 17f, 7f, 21f, 12f, 21f)
                curveTo(13.5f, 21f, 14.2f, 19.9f, 13.6f, 18.8f)
                curveTo(13f, 17.6f, 13.9f, 16.5f, 15.3f, 16.5f)
                horizontalLineTo(17f)
                curveTo(19.2f, 16.5f, 21f, 14.7f, 21f, 12f)
                curveTo(21f, 7f, 17f, 3f, 12f, 3f)
                close()
            }
            dot(7.8f, 11.5f, 1.4f)
            dot(10.5f, 7.5f, 1.4f)
            dot(15.3f, 7.8f, 1.4f)
        }
    }

    private val trident by lazy {
        icon("Trident") {
            outline {
                moveTo(12f, 3f)
                verticalLineTo(21f)
                moveTo(6.5f, 5.5f)
                verticalLineTo(9f)
                curveTo(6.5f, 11.5f, 8.5f, 13f, 12f, 13f)
                curveTo(15.5f, 13f, 17.5f, 11.5f, 17.5f, 9f)
                verticalLineTo(5.5f)
                moveTo(10f, 5.5f)
                lineTo(12f, 3f)
                lineTo(14f, 5.5f)
            }
        }
    }

    private val pulse by lazy {
        icon("Pulse") {
            outline {
                moveTo(12f, 20f)
                curveTo(5f, 15.5f, 3f, 12f, 3f, 8.5f)
                curveTo(3f, 5.9f, 5f, 4f, 7.5f, 4f)
                curveTo(9.4f, 4f, 11f, 5.2f, 12f, 6.8f)
                curveTo(13f, 5.2f, 14.6f, 4f, 16.5f, 4f)
                curveTo(19f, 4f, 21f, 5.9f, 21f, 8.5f)
                curveTo(21f, 12f, 19f, 15.5f, 12f, 20f)
                close()
                moveTo(6.5f, 11f)
                horizontalLineTo(9.5f)
                lineTo(11f, 8.5f)
                lineTo(13f, 13.5f)
                lineTo(14.5f, 11f)
                horizontalLineTo(17.5f)
            }
        }
    }

    private val car by lazy {
        icon("Car") {
            outline {
                moveTo(4.5f, 16.5f)
                horizontalLineTo(3f)
                verticalLineTo(12.5f)
                lineTo(5.5f, 8f)
                horizontalLineTo(15f)
                lineTo(18.5f, 12f)
                horizontalLineTo(20f)
                curveTo(20.6f, 12f, 21f, 12.4f, 21f, 13f)
                verticalLineTo(16.5f)
                horizontalLineTo(19.5f)
                moveTo(9.5f, 16.5f)
                horizontalLineTo(14.5f)
                moveTo(3f, 12.5f)
                horizontalLineTo(18.5f)
                circle(x = 7f, y = 17f, radius = 2.3f)
                circle(x = 17f, y = 17f, radius = 2.3f)
            }
        }
    }

    private val gamepad by lazy {
        icon("Gamepad") {
            outline {
                moveTo(7f, 8f)
                horizontalLineTo(17f)
                curveTo(19.8f, 8f, 21.5f, 10.5f, 21f, 13.5f)
                lineTo(20.3f, 17f)
                curveTo(20f, 18.8f, 17.8f, 19.4f, 16.6f, 18f)
                lineTo(14.8f, 16f)
                horizontalLineTo(9.2f)
                lineTo(7.4f, 18f)
                curveTo(6.2f, 19.4f, 4f, 18.8f, 3.7f, 17f)
                lineTo(3f, 13.5f)
                curveTo(2.5f, 10.5f, 4.2f, 8f, 7f, 8f)
                close()
                moveTo(8f, 10.8f)
                verticalLineTo(14.2f)
                moveTo(6.3f, 12.5f)
                horizontalLineTo(9.7f)
            }
            dot(15.5f, 11.5f, 1.1f)
            dot(17.5f, 13.5f, 1.1f)
        }
    }

    private val speech by lazy {
        icon("Speech") {
            outline {
                moveTo(4f, 4.5f)
                horizontalLineTo(20f)
                curveTo(20.6f, 4.5f, 21f, 4.9f, 21f, 5.5f)
                verticalLineTo(15f)
                curveTo(21f, 15.6f, 20.6f, 16f, 20f, 16f)
                horizontalLineTo(11f)
                lineTo(6.5f, 20f)
                verticalLineTo(16f)
                horizontalLineTo(4f)
                curveTo(3.4f, 16f, 3f, 15.6f, 3f, 15f)
                verticalLineTo(5.5f)
                curveTo(3f, 4.9f, 3.4f, 4.5f, 4f, 4.5f)
                close()
                moveTo(12f, 7.5f)
                verticalLineTo(10.5f)
            }
            dot(12f, 13.2f, 1.2f)
        }
    }

    private val signal by lazy {
        icon("Signal") {
            outline {
                moveTo(3.5f, 9.5f)
                curveTo(8.5f, 4.8f, 15.5f, 4.8f, 20.5f, 9.5f)
                moveTo(6.5f, 12.8f)
                curveTo(9.8f, 9.8f, 14.2f, 9.8f, 17.5f, 12.8f)
                moveTo(9.5f, 16f)
                curveTo(11f, 14.8f, 13f, 14.8f, 14.5f, 16f)
            }
            dot(12f, 19.2f, 1.5f)
        }
    }

    private val rocket by lazy {
        icon("Rocket") {
            outline {
                moveTo(12f, 3f)
                curveTo(15.5f, 5.5f, 16.5f, 9.5f, 15.5f, 15f)
                horizontalLineTo(8.5f)
                curveTo(7.5f, 9.5f, 8.5f, 5.5f, 12f, 3f)
                close()
                moveTo(8.5f, 12.5f)
                lineTo(6f, 15f)
                verticalLineTo(18f)
                lineTo(8.8f, 16.4f)
                moveTo(15.5f, 12.5f)
                lineTo(18f, 15f)
                verticalLineTo(18f)
                lineTo(15.2f, 16.4f)
                moveTo(10.5f, 18f)
                lineTo(12f, 21f)
                lineTo(13.5f, 18f)
                circle(x = 12f, y = 9f, radius = 1.6f)
            }
        }
    }

    private val sums by lazy {
        icon("Sums") {
            outline {
                moveTo(7f, 4f)
                verticalLineTo(10f)
                moveTo(4f, 7f)
                horizontalLineTo(10f)
                moveTo(14f, 7f)
                horizontalLineTo(20f)
                moveTo(4.5f, 14.5f)
                lineTo(9.5f, 19.5f)
                moveTo(9.5f, 14.5f)
                lineTo(4.5f, 19.5f)
                moveTo(14f, 15.5f)
                horizontalLineTo(20f)
                moveTo(14f, 18.5f)
                horizontalLineTo(20f)
            }
        }
    }

    private val parliament by lazy {
        icon("Parliament") {
            outline {
                moveTo(6.5f, 10.5f)
                curveTo(6.5f, 6.5f, 17.5f, 6.5f, 17.5f, 10.5f)
                moveTo(12f, 7.3f)
                verticalLineTo(3f)
                lineTo(15f, 4f)
                lineTo(12f, 5f)
                moveTo(4f, 10.5f)
                horizontalLineTo(20f)
                moveTo(6.5f, 10.5f)
                verticalLineTo(18f)
                moveTo(10f, 10.5f)
                verticalLineTo(18f)
                moveTo(14f, 10.5f)
                verticalLineTo(18f)
                moveTo(17.5f, 10.5f)
                verticalLineTo(18f)
                moveTo(3f, 20.5f)
                horizontalLineTo(21f)
            }
        }
    }

    private val tower by lazy {
        icon("Tower") {
            outline {
                moveTo(8.5f, 21f)
                lineTo(10.5f, 8f)
                horizontalLineTo(13.5f)
                lineTo(15.5f, 21f)
                moveTo(10.5f, 8f)
                lineTo(12f, 3f)
                lineTo(13.5f, 8f)
                moveTo(9.7f, 13.5f)
                horizontalLineTo(14.3f)
                moveTo(5.5f, 21f)
                horizontalLineTo(18.5f)
            }
        }
    }

    private val gift by lazy {
        icon("Gift") {
            outline {
                moveTo(5f, 11f)
                verticalLineTo(20f)
                horizontalLineTo(19f)
                verticalLineTo(11f)
                moveTo(3.5f, 7.5f)
                horizontalLineTo(20.5f)
                verticalLineTo(11f)
                horizontalLineTo(3.5f)
                close()
                moveTo(12f, 7.5f)
                verticalLineTo(20f)
                moveTo(12f, 7.5f)
                curveTo(10f, 3.5f, 6.5f, 4f, 8f, 7f)
                moveTo(12f, 7.5f)
                curveTo(14f, 3.5f, 17.5f, 4f, 16f, 7f)
            }
        }
    }

    private val star by lazy {
        icon("Star") {
            outline {
                moveTo(12f, 3f)
                lineTo(14.6f, 8.8f)
                lineTo(21f, 9.4f)
                lineTo(16.2f, 13.6f)
                lineTo(17.6f, 20f)
                lineTo(12f, 16.7f)
                lineTo(6.4f, 20f)
                lineTo(7.8f, 13.6f)
                lineTo(3f, 9.4f)
                lineTo(9.4f, 8.8f)
                close()
            }
        }
    }

    private val football by lazy {
        icon("Football") {
            outline {
                circle(x = 12f, y = 12f, radius = 9f)
                moveTo(8.7f, 10.9f)
                lineTo(3.4f, 9.2f)
                moveTo(15.3f, 10.9f)
                lineTo(20.6f, 9.2f)
                moveTo(12f, 8.5f)
                verticalLineTo(3f)
                moveTo(14f, 14.8f)
                lineTo(17.3f, 19.3f)
                moveTo(10f, 14.8f)
                lineTo(6.7f, 19.3f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 8.5f)
                lineTo(15.3f, 10.9f)
                lineTo(14f, 14.8f)
                horizontalLineTo(10f)
                lineTo(8.7f, 10.9f)
                close()
            }
        }
    }

    private val basketball by lazy {
        icon("Basketball") {
            outline {
                circle(x = 12f, y = 12f, radius = 9f)
                moveTo(3f, 12f)
                horizontalLineTo(21f)
                moveTo(12f, 3f)
                verticalLineTo(21f)
                moveTo(5.6f, 5.6f)
                curveTo(8.8f, 8.8f, 8.8f, 15.2f, 5.6f, 18.4f)
                moveTo(18.4f, 5.6f)
                curveTo(15.2f, 8.8f, 15.2f, 15.2f, 18.4f, 18.4f)
            }
        }
    }

    private val bulb by lazy {
        icon("Bulb") {
            outline {
                moveTo(9f, 17f)
                horizontalLineTo(15f)
                moveTo(10f, 20.5f)
                horizontalLineTo(14f)
                moveTo(9f, 17f)
                curveTo(9f, 14.5f, 6f, 13f, 6f, 9.5f)
                curveTo(6f, 6.2f, 8.7f, 3.5f, 12f, 3.5f)
                curveTo(15.3f, 3.5f, 18f, 6.2f, 18f, 9.5f)
                curveTo(18f, 13f, 15f, 14.5f, 15f, 17f)
            }
        }
    }

    private val popper by lazy {
        icon("Popper") {
            outline {
                moveTo(3.5f, 20.5f)
                lineTo(8f, 9f)
                lineTo(15f, 16f)
                close()
                moveTo(13f, 6.5f)
                lineTo(14.5f, 3.5f)
                moveTo(17.5f, 9.5f)
                lineTo(20.5f, 8f)
                moveTo(17f, 13.5f)
                lineTo(20.5f, 14.5f)
            }
            dot(17.5f, 5f, 1.1f)
            dot(11f, 4f, 1.1f)
        }
    }

    private val cup by lazy {
        icon("Cup") {
            outline {
                moveTo(7f, 4f)
                horizontalLineTo(17f)
                verticalLineTo(9f)
                curveTo(17f, 12f, 15f, 14f, 12f, 14f)
                curveTo(9f, 14f, 7f, 12f, 7f, 9f)
                close()
                moveTo(7f, 6f)
                horizontalLineTo(4.5f)
                curveTo(4.5f, 9f, 5.5f, 10.5f, 7.3f, 10.8f)
                moveTo(17f, 6f)
                horizontalLineTo(19.5f)
                curveTo(19.5f, 9f, 18.5f, 10.5f, 16.7f, 10.8f)
                moveTo(12f, 14f)
                verticalLineTo(18f)
                moveTo(8f, 20.5f)
                horizontalLineTo(16f)
                moveTo(9.5f, 18f)
                horizontalLineTo(14.5f)
            }
        }
    }

    private val cards by lazy {
        icon("Cards") {
            outline {
                moveTo(4f, 7.5f)
                lineTo(10.5f, 5.5f)
                lineTo(13.5f, 17f)
                lineTo(7f, 19f)
                close()
                moveTo(11f, 4f)
                horizontalLineTo(18f)
                verticalLineTo(16f)
                horizontalLineTo(15f)
                moveTo(11f, 4f)
                verticalLineTo(6f)
            }
        }
    }

    private val mug by lazy {
        icon("Mug") {
            outline {
                moveTo(5f, 9f)
                horizontalLineTo(16f)
                verticalLineTo(15f)
                curveTo(16f, 17.8f, 14f, 20f, 11f, 20f)
                horizontalLineTo(10f)
                curveTo(7f, 20f, 5f, 17.8f, 5f, 15f)
                close()
                moveTo(16f, 10.5f)
                horizontalLineTo(17.5f)
                curveTo(19.5f, 10.5f, 19.5f, 15f, 17.5f, 15f)
                horizontalLineTo(16f)
                moveTo(8.5f, 3.5f)
                curveTo(7.5f, 4.8f, 9.5f, 5.7f, 8.5f, 7f)
                moveTo(12.5f, 3.5f)
                curveTo(11.5f, 4.8f, 13.5f, 5.7f, 12.5f, 7f)
            }
        }
    }

    private fun ImageVector.Builder.dot(
        x: Float,
        y: Float,
        radius: Float,
    ) {
        path(fill = SolidColor(Color.Black)) { circle(x, y, radius) }
    }
}
