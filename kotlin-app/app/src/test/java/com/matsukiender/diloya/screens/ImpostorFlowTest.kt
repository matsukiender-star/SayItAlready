package com.matsukiender.diloya.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.matsukiender.diloya.audio.Feedback
import com.matsukiender.diloya.data.DeckParser
import com.matsukiender.diloya.data.Store
import com.matsukiender.diloya.i18n.Lang
import com.matsukiender.diloya.ui.DiloTheme
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.impostor.ImpostorScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * El impostor con toques de verdad: cada jugador mantiene presionada la
 * tarjeta y luego puede seguir. En la rc3 el segundo jugador se quedaba en
 * «Primero mírala» porque la tarjeta recordaba el aviso del primero.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class ImpostorFlowTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun everyPlayerCanMoveOnAfterPeeking() {
        Lang.start(Lang.ES)
        val app = RuntimeEnvironment.getApplication()
        val store = Store(app)
        val deck = DeckParser.loadAll(app).first { it.id == "peliculas" }
        rule.setContent {
            CompositionLocalProvider(LocalMotion provides false) {
                DiloTheme {
                    ImpostorScreen(
                        listOf("Ana", "Beto", "Caro", "Dani"), listOf(deck), false, 1, true,
                        Feedback(app) { store.settings }, {}, {}, preview = "peek",
                    )
                }
            }
        }
        val card = "Mantén presionado para ver tu palabra"
        for (next in listOf("Beto", "Caro", "Dani")) {
            rule.onNodeWithText(card).performTouchInput { down(center); up() }
            rule.onNodeWithText("✓ Ya la vi, sigue $next").performClick()
            rule.onNodeWithText(next).assertExists()
        }
        rule.onNodeWithText(card).performTouchInput { down(center); up() }
        rule.onNodeWithText("✓ Ya la vi, a dar pistas").performClick()
        rule.onNodeWithText("🗣 Ronda de pistas").assertExists()
    }
}
