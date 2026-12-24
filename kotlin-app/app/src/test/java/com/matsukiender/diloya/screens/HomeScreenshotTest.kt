package com.matsukiender.diloya.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.matsukiender.diloya.audio.Feedback
import com.matsukiender.diloya.data.ControlMode
import com.matsukiender.diloya.data.Characters
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.game.DuelPair
import com.matsukiender.diloya.game.DuelMatch
import com.matsukiender.diloya.game.ImpostorGame
import com.matsukiender.diloya.ui.impostor.ImpostorResult
import com.matsukiender.diloya.ui.impostor.ImpostorScreen
import com.matsukiender.diloya.ui.impostor.ImpostorSummaryScreen
import com.matsukiender.diloya.game.Side
import com.matsukiender.diloya.ui.duel.DuelResult
import com.matsukiender.diloya.ui.duel.DuelScreen
import com.matsukiender.diloya.ui.duel.DuelSummaryScreen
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
            Frame { HomeScreen(decks, store, feedback, { _, _ -> }, preview, previewReceived = got, themes = Characters.loadAll(app)) }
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

    // 3.3.0: modo de personajes.
    @Test fun duelSetup() = home("k-duel-setup", "duel")
    // Menú de modos (inicio) y la lista de mazos del modo clásico.
    @Test fun menuMine() = home("k-menu-mine", "menu", mine = true)
    @Test fun menuEn() = home("k-menu-en", "menu", lang = Lang.EN)
    @Test fun classic() = home("k-classic", "classic")
    @Test fun duelSetupEn() = home("k-duel-setup-en", "duel", lang = Lang.EN)
    // El impostor.
    @Test fun impostorSetup() = home("k-impostor-setup", "impostor")
    @Test fun impostorSetupEn() = home("k-impostor-setup-en", "impostor", lang = Lang.EN)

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
                        HomeScreen(decks, store, Feedback(app) { store.settings }, { _, _ -> }, preview, previewReceived = got, themes = Characters.loadAll(app))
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
    @Test fun duelSetup() = big("k-big-duel-setup", "duel")
    @Test fun impostorSetup() = big("k-big-impostor-setup", "impostor")
    @Test fun menu() = big("k-big-menu", "menu")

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

/**
 * Modo de personajes (3.3.0, replanteado): en vertical, porque el celular
 * pasa de mano en mano. Cada paso de la ronda y el resumen.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class DuelScreenshotTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @After fun spanish() = Lang.start(Lang.ES)

    private fun duel(name: String, preview: String, themeId: String? = "doctores", lang: String = Lang.ES, fontScale: Float = 1f) {
        Lang.start(lang)
        val store = Store(app)
        val all = Characters.loadAll(app)
        val themes = if (themeId == null) all else listOf(all.first { it.id == themeId })
        captureRoboImage("build/screens/$name.png") {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalMotion provides false,
                LocalDensity provides Density(d.density, fontScale),
                LocalSafeArea provides SafeArea(top = 24.dp, bottom = 48.dp),
            ) {
                DiloTheme {
                    MeshBackground(false) {
                        DuelScreen(themes, themeId == null, "Octa", "Angel", store.settings, Feedback(app) { store.settings }, {}, {}, preview)
                    }
                }
            }
        }
    }

    @Test fun intro() = duel("k-duel-intro", "intro")
    @Test fun introEn() = duel("k-duel-intro-en", "intro", lang = Lang.EN)
    @Test fun peek() = duel("k-duel-peek", "peek")
    @Test fun peekShown() = duel("k-duel-peek-shown", "peek:shown")
    @Test fun ask() = duel("k-duel-ask", "ask")
    @Test fun askAnime() = duel("k-duel-ask-anime", "ask", "anime")
    @Test fun askTimerEn() = duel("k-duel-ask-timer-en", "ask:timer", "villanos", Lang.EN)
    @Test fun miss() = duel("k-duel-miss", "miss")
    @Test fun judge() = duel("k-duel-judge", "judge")
    @Test fun reveal() = duel("k-duel-reveal", "reveal")
    @Test fun revealOut() = duel("k-duel-reveal-out", "reveal:out", "caricaturas")
    @Test fun surprise() = duel("k-duel-intro-sorpresa", "intro", null)
    @Test fun paused() = duel("k-duel-paused", "paused")
    @Test fun askBig() = duel("k-big-duel-ask", "ask", "superheroes", fontScale = 1.3f)
    @Test fun judgeBig() = duel("k-big-duel-judge", "judge", fontScale = 1.3f)

    @Test
    fun summary() {
        val store = Store(app)
        val themes = Characters.loadAll(app)
        val m = DuelMatch(themes, surprise = true, random = kotlin.random.Random(3))
        m.guess(Side.LEFT, true); m.next()
        m.guess(Side.LEFT, false); m.guess(Side.LEFT, false); m.next()
        m.timeUp(); m.next()
        m.guess(Side.RIGHT, false); m.guess(Side.LEFT, true)
        val result = DuelResult(m.results, m.leftWins, m.rightWins)
        captureRoboImage("build/screens/k-duel-summary.png") {
            CompositionLocalProvider(LocalMotion provides false, LocalSafeArea provides SafeArea(top = 24.dp, bottom = 48.dp)) {
                DiloTheme { MeshBackground(false) { DuelSummaryScreen(null, "Octa", "Angel", result, Feedback(app) { store.settings }, {}, {}) } }
            }
        }
        Lang.start(Lang.EN)
        captureRoboImage("build/screens/k-duel-summary-en.png") {
            CompositionLocalProvider(LocalMotion provides false, LocalSafeArea provides SafeArea(top = 24.dp, bottom = 48.dp)) {
                DiloTheme { MeshBackground(false) { DuelSummaryScreen(null, "Octa", "Angel", result, Feedback(app) { store.settings }, {}, {}) } }
            }
        }
    }
}

/** El impostor (3.3.0): en vertical, cada paso de la ronda y el resumen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class ImpostorScreenshotTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val players = listOf("Octa", "Angel", "Mau", "Vale", "Sofi")

    @After fun spanish() = Lang.start(Lang.ES)

    private fun shot(name: String, preview: String, deckId: String = "peliculas", lang: String = Lang.ES, hint: Boolean = true, fontScale: Float = 1f) {
        Lang.start(lang)
        val store = Store(app)
        val deck = DeckParser.loadAll(app).first { it.id == deckId }
        captureRoboImage("build/screens/$name.png") {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalMotion provides false,
                LocalDensity provides Density(d.density, fontScale),
                LocalSafeArea provides SafeArea(top = 24.dp, bottom = 48.dp),
            ) {
                DiloTheme {
                    MeshBackground(false) {
                        ImpostorScreen(players, listOf(deck), false, 1, hint, Feedback(app) { store.settings }, {}, {}, preview)
                    }
                }
            }
        }
    }

    @Test fun intro() = shot("k-impostor-intro", "intro")
    @Test fun peek() = shot("k-impostor-peek", "peek")
    @Test fun peekWord() = shot("k-impostor-peek-word", "peek:word")
    @Test fun peekImpostor() = shot("k-impostor-peek-impostor", "peek:impostor")
    @Test fun peekImpostorNoHint() = shot("k-impostor-peek-impostor-nohint", "peek:impostor", hint = false)
    @Test fun clues() = shot("k-impostor-clues", "clues")
    @Test fun vote() = shot("k-impostor-vote", "vote")
    @Test fun confirm() = shot("k-impostor-confirm", "confirm")
    @Test fun innocent() = shot("k-impostor-innocent", "innocent")
    @Test fun caught() = shot("k-impostor-caught", "caught")
    @Test fun reveal() = shot("k-impostor-reveal", "reveal")
    @Test fun revealStolen() = shot("k-impostor-reveal-stolen", "reveal:impostor", "comida")
    @Test fun revealEn() = shot("k-impostor-reveal-en", "reveal", lang = Lang.EN)
    @Test fun peekWordEn() = shot("k-impostor-peek-word-en", "peek:word", lang = Lang.EN)
    @Test fun cluesBig() = shot("k-big-impostor-clues", "clues", fontScale = 1.3f)
    @Test fun caughtBig() = shot("k-big-impostor-caught", "caught", fontScale = 1.3f)

    @Test
    fun summary() {
        val store = Store(app)
        val decks = DeckParser.loadAll(app)
        val g = ImpostorGame(players, decks, surprise = true, random = kotlin.random.Random(3))
        fun imp() = players.indices.first { g.current.isImpostor(it) }
        fun inn() = players.indices.first { !g.current.isImpostor(it) }
        g.eject(imp()); g.impostorGuess(false); g.next()
        g.eject(imp()); g.impostorGuess(true); g.next()
        g.eject(inn()); g.eject(imp()); g.impostorGuess(false)
        val result = ImpostorResult(players, players.indices.map(g::points), g.results)
        captureRoboImage("build/screens/k-impostor-summary.png") {
            CompositionLocalProvider(LocalMotion provides false, LocalSafeArea provides SafeArea(top = 24.dp, bottom = 48.dp)) {
                DiloTheme { MeshBackground(false) { ImpostorSummaryScreen(result, Feedback(app) { store.settings }, {}, {}) } }
            }
        }
    }
}
