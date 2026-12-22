package com.matsukiender.diloya.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.matsukiender.diloya.audio.Feedback
import com.matsukiender.diloya.data.ControlMode
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.DeckCode
import com.matsukiender.diloya.data.DeckParser
import com.matsukiender.diloya.data.Word
import com.matsukiender.diloya.data.Store
import com.matsukiender.diloya.game.Answer
import com.matsukiender.diloya.game.PlayedWord
import com.matsukiender.diloya.ui.DiloTheme
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.MeshBackground
import com.matsukiender.diloya.ui.SafeArea
import com.matsukiender.diloya.ui.game.GameScreen
import com.matsukiender.diloya.ui.game.SummaryScreen
import com.matsukiender.diloya.ui.home.HomeScreen
import com.matsukiender.diloya.i18n.Lang
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas de cada pantalla al tamaño de un celular (412 x 915 dp) para
 * compararlas con la 2.0.0. Las animaciones van apagadas, así cada captura
 * muestra el estado final, igual que la web cuando ya terminó de animar.
 */
/** Un mazo propio de ejemplo para las capturas de compartir. */
private val SAMPLE = Deck(
    id = "chistes-de-la-prepa-1234", name = "Chistes de la prepa", description = "Solo los de 6°B entienden",
    icon = "🎒", category = "", colorA = 0xFF7C5CFFL, colorB = 0xFFFF3D7FL,
    words = listOf(
        "El profe de química", "La tiendita", "Lunes de honores", "El grupo de WhatsApp", "Examen sorpresa",
        "La cooperativa", "Educación física", "El recreo", "Torta de tamal", "La credencial",
        "Pase de lista", "El salón 12", "Mochila de rueditas", "Feria de ciencias", "Kermés",
        "El prefecto", "Uniforme de gala", "Escolta", "Tarea en equipo", "Graduación",
    ).mapIndexed { i, w -> Word(w, i % 3) },
    custom = true,
)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class HomeScreenshotTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @Composable
    private fun Frame(animated: Boolean = true, content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalMotion provides false, LocalSafeArea provides SafeArea(top = 24.dp, bottom = 48.dp)) {
            DiloTheme { MeshBackground(animated) { content() } }
        }
    }

    @After fun spanish() = Lang.start(Lang.ES)

    private fun home(
        name: String,
        preview: String? = null,
        checked: Boolean = false,
        lang: String = Lang.ES,
        mine: Boolean = false,
        received: Boolean = false,
    ) {
        Lang.start(lang)
        val decks = DeckParser.loadAll(app)
        val store = Store(app)
        if (checked) store.recordUpdateCheck(1L, null)
        if (mine) {
            store.saveDeck(SAMPLE)
            store.updateSettings { it.copy(sharerName = "Angel") }
        }
        val got = if (received) DeckCode.decode(DeckCode.link(DeckCode.encode(SAMPLE, "Octa"))) else null
        val feedback = Feedback(app) { store.settings }
        captureRoboImage("build/screens/$name.png") {
            Frame { HomeScreen(decks, store, feedback, { _, _ -> }, preview, previewReceived = got) }
        }
    }

    @Test fun home() = home("k-home")
    @Test fun sheet() = home("k-sheet", "sheet:peliculas")
    @Test fun settings() = home("k-settings", "settings", checked = true)
    @Test fun settingsUpdate() = home("k-settings-update", "settings:update")
    @Test fun help1() = home("k-help1", "help:0")
    @Test fun help2() = home("k-help2", "help:1")
    @Test fun help3() = home("k-help3", "help:2")
    @Test fun editor() = home("k-editor", "editor")
    // 3.2.0: compartir y recibir mazos.
    @Test fun editorShare() = home("k-editor-share", "editor:share", mine = true)
    @Test fun editorShareEn() = home("k-editor-share-en", "editor:share", mine = true, lang = Lang.EN)
    @Test fun homeMine() = home("k-home-mine", "mine", mine = true)
    @Test fun sheetMine() = home("k-sheet-mine", "sheet:${SAMPLE.id}", mine = true)
    @Test fun receive() = home("k-receive", "receive")
    @Test fun receiveError() = home("k-receive-error", "receive:error")
    @Test fun scanner() = home("k-scanner", "scanner")
    @Test fun importDeck() = home("k-import", received = true)
    @Test fun importDuplicate() = home("k-import-duplicate", mine = true, received = true)
    @Test fun importEn() = home("k-import-en", received = true, lang = Lang.EN)
    @Test fun updateBanner() = home("k-update-banner", "update-banner")
    @Test fun updateInfo() = home("k-update", "update")
    @Test fun updatePermission() = home("k-update-permission", "update:permission")
    @Test fun updateDownload() = home("k-update-download", "update:download")
    @Test fun updateBadHash() = home("k-update-badhash", "update:badhash")

    // 3.1.0: interfaz en inglés y el primer mazo con imágenes.
    @Test fun homeEn() = home("k-home-en", lang = Lang.EN)
    @Test fun settingsEn() = home("k-settings-en", "settings", checked = true, lang = Lang.EN)
    @Test fun help1En() = home("k-help1-en", "help:0", lang = Lang.EN)
    @Test fun sheetEn() = home("k-sheet-en", "sheet:banderas", lang = Lang.EN)
    @Test fun sheetFlags() = home("k-sheet-banderas", "sheet:banderas")

    @Test
    fun summary() {
        val decks = DeckParser.loadAll(app)
        val store = Store(app)
        val deck = decks.first { it.id == "anime" }
        val results = deck.words.take(9).mapIndexed { i, w ->
            PlayedWord(w.text, w.difficulty, if (i % 3 == 2) Answer.SKIPPED else Answer.CORRECT)
        }
        captureRoboImage("build/screens/k-summary.png") {
            Frame { SummaryScreen(deck, results, Feedback(app) { store.settings }, {}, {}) }
        }
        Lang.start(Lang.EN)
        captureRoboImage("build/screens/k-summary-en.png") {
            Frame { SummaryScreen(deck, results, Feedback(app) { store.settings }, {}, {}) }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w915dp-h412dp-land-xxhdpi")
class GameScreenshotTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @After fun spanish() = Lang.start(Lang.ES)

    private fun game(name: String, preview: String, mode: ControlMode = ControlMode.GYRO, deckId: String = "anime", lang: String = Lang.ES) {
        Lang.start(lang)
        val decks = DeckParser.loadAll(app)
        val store = Store(app)
        val deck = decks.first { it.id == deckId }
        captureRoboImage("build/screens/$name.png") {
            CompositionLocalProvider(LocalMotion provides false) {
                DiloTheme {
                    MeshBackground(false) {
                        GameScreen(deck, 2, mode, store.settings, Feedback(app) { store.settings }, {}, {}, preview)
                    }
                }
            }
        }
    }

    @Test fun countdown() = game("k-countdown", "countdown")
    @Test fun playing() = game("k-playing", "playing")
    @Test fun buttons() = game("k-buttons", "playing", ControlMode.TOUCH)
    @Test fun paused() = game("k-paused", "paused")
    @Test fun timesUp() = game("k-timesup", "timesup")
    @Test fun playingFlags() = game("k-playing-banderas", "playing", deckId = "banderas")
    @Test fun buttonsFlagsEn() = game("k-buttons-banderas-en", "playing", ControlMode.TOUCH, deckId = "banderas", lang = Lang.EN)
    @Test fun pausedEn() = game("k-paused-en", "paused", lang = Lang.EN)
}

/** Ajustes completos en una pantalla alta, para ver la sección de actualizaciones. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h1500dp-xxhdpi")
class TallScreenshotTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @After fun spanish() = Lang.start(Lang.ES)

    @Test fun settingsFull() = full("k-settings-full", Lang.ES)
    @Test fun settingsFullEn() = full("k-settings-full-en", Lang.EN)

    private fun full(name: String, lang: String) {
        Lang.start(lang)
        val decks = DeckParser.loadAll(app)
        val store = Store(app)
        captureRoboImage("build/screens/$name.png") {
            CompositionLocalProvider(LocalMotion provides false, LocalSafeArea provides SafeArea(top = 24.dp, bottom = 48.dp)) {
                DiloTheme { MeshBackground(true) { HomeScreen(decks, store, Feedback(app) { store.settings }, { _, _ -> }, "settings") } }
            }
        }
    }
}

/**
 * Letra grande de Android (130 %), como en el celular de Matsuki: ningún
 * botón, pestaña o píldora debe cortarse («Comparti», «Actualiza»).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class LargeFontScreenshotTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @After fun spanish() = Lang.start(Lang.ES)

    private fun big(name: String, preview: String?, lang: String = Lang.ES, mine: Boolean = false, received: Boolean = false) {
        Lang.start(lang)
        val decks = DeckParser.loadAll(app)
        val store = Store(app)
        store.recordUpdateCheck(1L, null)
        if (mine) store.saveDeck(SAMPLE)
        val got = if (received) DeckCode.decode(DeckCode.link(DeckCode.encode(SAMPLE, "Octa"))) else null
        captureRoboImage("build/screens/$name.png") {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(d.density, 1.3f),
                LocalMotion provides false,
                LocalSafeArea provides SafeArea(top = 24.dp, bottom = 48.dp),
            ) {
                DiloTheme {
                    MeshBackground(true) {
                        HomeScreen(decks, store, Feedback(app) { store.settings }, { _, _ -> }, preview, previewReceived = got)
                    }
                }
            }
        }
    }

    @Test fun editor() = big("k-big-editor", "editor")
    @Test fun editorEn() = big("k-big-editor-en", "editor", Lang.EN)
    @Test fun editorShare() = big("k-big-editor-share", "editor:share", mine = true)
    @Test fun settings() = big("k-big-settings", "settings")
    @Test fun settingsUpdate() = big("k-big-settings-update", "settings:update")
    @Test fun settingsUpdateEn() = big("k-big-settings-update-en", "settings:update", Lang.EN)
    @Test fun update() = big("k-big-update", "update")
    @Test fun receive() = big("k-big-receive", "receive")
    @Test fun importDuplicate() = big("k-big-import-duplicate", null, mine = true, received = true)
    @Test fun importDuplicateEn() = big("k-big-import-duplicate-en", null, Lang.EN, mine = true, received = true)
    @Test fun sheet() = big("k-big-sheet", "sheet:peliculas")
    @Test fun sheetMine() = big("k-big-sheet-mine", "sheet:${SAMPLE.id}", mine = true)
    @Test fun home() = big("k-big-home", "mine", mine = true)

    @Test
    fun summary() {
        val decks = DeckParser.loadAll(app)
        val store = Store(app)
        val deck = decks.first { it.id == "anime" }
        val results = deck.words.take(9).mapIndexed { i, w ->
            PlayedWord(w.text, w.difficulty, if (i % 3 == 2) Answer.SKIPPED else Answer.CORRECT)
        }
        captureRoboImage("build/screens/k-big-summary.png") {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, 1.3f), LocalMotion provides false) {
                DiloTheme { MeshBackground(true) { SummaryScreen(deck, results, Feedback(app) { store.settings }, {}, {}) } }
            }
        }
    }
}
