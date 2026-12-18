package com.matsukiender.diloya.screens

import com.github.takahirom.roborazzi.captureRoboImage
import com.matsukiender.diloya.data.DeckParser
import com.matsukiender.diloya.ui.AuroraBackground
import com.matsukiender.diloya.ui.DiloTheme
import com.matsukiender.diloya.ui.home.HomeScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Captura el inicio como se ve en un celular de 412 x 915 dp para
 * compararlo con la 2.0.0. Los efectos animados van apagados para que
 * la captura sea estable; el blur del fondo sí va prendido.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class HomeScreenshotTest {
    @Test
    fun home() {
        val decks = DeckParser.loadAll(RuntimeEnvironment.getApplication())
        captureRoboImage("build/screens/kotlin-home.png") {
            DiloTheme {
                AuroraBackground(animated = false, blurred = true) {
                    HomeScreen(
                        decks = decks,
                        favorites = emptySet(),
                        effectsOn = false,
                        entered = decks.map { it.id }.toMutableSet(),
                        onToggleFavorite = {},
                        onEffectsChange = {},
                        onPlay = { _, _ -> },
                    )
                }
            }
        }
    }
}
