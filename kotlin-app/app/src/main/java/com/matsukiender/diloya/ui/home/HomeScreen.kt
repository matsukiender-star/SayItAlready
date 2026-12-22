package com.matsukiender.diloya.ui.home

import com.matsukiender.diloya.i18n.t
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.audio.Feedback
import com.matsukiender.diloya.data.Categories
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.Store
import com.matsukiender.diloya.ui.BlurredWhen
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.rise
import com.matsukiender.diloya.ui.update.UpdateBanner
import com.matsukiender.diloya.ui.update.UpdateController
import com.matsukiender.diloya.ui.update.UpdateDialog
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Qué abre el editor de mazos: uno nuevo, uno propio o uno recibido. */
sealed interface EditorRequest {
    data object Create : EditorRequest
    data class Edit(val deck: Deck) : EditorRequest
    data class Prefill(val deck: Deck) : EditorRequest
}

/**
 * <home-screen> de la 2.0.0: encabezado, «¡Sorpréndeme!», buscador,
 * categorías, rejilla de mazos y sus diálogos. El fondo animado lo pone
 * la actividad, así no se repinta al cambiar de pantalla.
 */
@Composable
fun HomeScreen(
    builtIn: List<Deck>,
    store: Store,
    feedback: Feedback,
    onPlay: (Deck, Int) -> Unit,
    /** Solo para las capturas de prueba: abre un diálogo al empezar. */
    preview: String? = null,
) {
    val safe = LocalSafeArea.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val updates = remember { UpdateController(context, store, scope, if (preview == "settings:update") "update-banner" else preview?.takeIf { it.startsWith("update") }) }
    // Solo en el inicio: nunca durante una partida, y como máximo una vez al día.
    LaunchedEffect(Unit) { if (preview == null) updates.autoCheck() }
    var customs by remember { mutableStateOf(store.customDecks) }
    var favorites by remember { mutableStateOf(store.favorites) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(Categories.ALL) }
    var sheetDeck by remember { mutableStateOf(preview?.takeIf { it.startsWith("sheet:") }?.let { id -> (builtIn + store.customDecks).firstOrNull { it.id == id.removePrefix("sheet:") } }) }
    var sheetOpen by remember { mutableStateOf(sheetDeck != null) }
    var settingsOpen by remember { mutableStateOf(preview?.startsWith("settings") == true) }
    var helpOpen by remember { mutableStateOf(preview?.startsWith("help") == true) }
    var editor by remember { mutableStateOf<EditorRequest?>(if (preview?.startsWith("editor") == true) EditorRequest.Create else null) }
    var editorOpen by remember { mutableStateOf(preview?.startsWith("editor") == true) }
    var rolls by remember { mutableIntStateOf(0) }
    // Cada «render» de la web: la lista se arma de nuevo y las tarjetas entran.
    var renderAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    fun render() { renderAt = System.currentTimeMillis() }

    val all = remember(builtIn, customs) { builtIn + customs }
    val sorted = remember(all, renderAt) { Categories.sort(all, store.favorites, store.history) }
    val shown = remember(sorted, renderAt) { Categories.filter(sorted, category, query, store.favorites) }
    val chips = Categories.visible(all, category, favorites)
    val showHelpCard = remember(renderAt) { !store.hasSeenHelp && query.isEmpty() }
    val showAddCard = category == Categories.ALL || category == Categories.MINE

    fun openDeck(deck: Deck) { sheetDeck = deck; sheetOpen = true }
    fun openEditor(req: EditorRequest) { editor = req; editorOpen = true }

    val anyOpen = sheetOpen || settingsOpen || helpOpen || editorOpen || updates.dialogOpen
    BlurredWhen(anyOpen, modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val gap = if (maxWidth <= 360.dp) 10.dp else 12.dp
            LazyVerticalGrid(
                columns = if (maxWidth <= 360.dp) GridCells.Fixed(2) else GridCells.Adaptive(150.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = safe.top + 18.dp, bottom = safe.bottom + 28.dp),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(gap),
                modifier = Modifier.fillMaxSize(),
            ) {
                full("header") {
                    HomeHeader(
                        onHelp = { helpOpen = true; store.markHelpSeen(); render() },
                        onSettings = { settingsOpen = true },
                        modifier = Modifier.padding(bottom = 16.dp - gap).rise(Unit),
                    )
                }
                full("hero") {
                    SurpriseHero(
                        rolls,
                        onClick = {
                            val pool = shown.filter { it.words.isNotEmpty() }.ifEmpty { all }
                            if (pool.isNotEmpty()) {
                                rolls++
                                feedback.tap()
                                val deck = pool.random()
                                scope.launch { delay(420); openDeck(deck) }
                            }
                        },
                        modifier = Modifier.padding(bottom = 16.dp - gap).rise(Unit, 80),
                    )
                }
                full("search") {
                    SearchBox(query, { query = it; render() }, Modifier.padding(bottom = 16.dp - gap).rise(Unit, 140))
                }
                full("chips") {
                    CategoryChips(
                        chips, category,
                        { category = it; render() },
                        Modifier.padding(bottom = 16.dp - gap).rise(Unit, 200),
                    )
                }
                if (updates.showBanner) {
                    full("update") {
                        UpdateBanner(updates.release?.version.orEmpty(), updates::open, Modifier.rise(updates.release?.version))
                    }
                }
                var i = 0
                if (showHelpCard) {
                    full("htp") {
                        HelpCard({ helpOpen = true; store.markHelpSeen(); render() }, Modifier.cardInAt(renderAt, 0))
                    }
                    i = 1
                }
                val first = i
                itemsIndexed(shown, key = { _, d -> d.id }) { index, deck ->
                    DeckCard(
                        deck = deck,
                        favorite = deck.id in favorites,
                        onOpen = { openDeck(deck) },
                        onToggleFavorite = {
                            feedback.tap()
                            store.toggleFavorite(deck.id)
                            favorites = store.favorites
                            if (category == Categories.FAVORITES) scope.launch { delay(350); render() }
                        },
                        onEdit = if (deck.custom) ({ openEditor(EditorRequest.Edit(deck)) }) else null,
                        modifier = Modifier.cardInAt(renderAt, (first + index) * 45),
                    )
                }
                if (showAddCard) {
                    item(key = "add") {
                        AddDeckCard(
                            { openEditor(EditorRequest.Create) },
                            Modifier.cardInAt(renderAt, (first + shown.size) * 45),
                        )
                    }
                }
                if (shown.isEmpty()) {
                    full("empty") {
                        Text(
                            t("No encontramos mazos con esa búsqueda 🤔", "No decks match that search 🤔"),
                            style = BodyStyle, color = DiloColors.TextMuted, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        )
                    }
                }
                full("footer") {
                    Text(
                        t("Hecho con 💜 · basado en Say It Already (MIT)", "Made with 💜 · based on Say It Already (MIT)"),
                        style = BodyStyle, color = DiloColors.TextDim, fontSize = 12.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp + 8.dp - gap),
                    )
                }
            }
        }
    }

    DeckSheet(
        deck = sheetDeck,
        visible = sheetOpen,
        settings = store.settings,
        onDismiss = { sheetOpen = false },
        onPlay = { deck, difficulty ->
            store.recordPlay(deck.id)
            onPlay(deck, difficulty)
        },
    )
    SettingsDialog(settingsOpen, store, updates, onDismiss = { settingsOpen = false })
    HelpDialog(helpOpen, onDismiss = { helpOpen = false }, initialPage = preview?.removePrefix("help:")?.toIntOrNull() ?: 0)
    DeckEditor(
        request = editor,
        visible = editorOpen,
        onDismiss = { editorOpen = false },
        onSave = { deck -> store.saveDeck(deck); customs = store.customDecks; render() },
        onDelete = { deck -> store.deleteDeck(deck.id); customs = store.customDecks; render() },
        startTab = if (preview == "editor:qr") "qr" else "editor",
    )
    UpdateDialog(updates)
}

private fun LazyGridScope.full(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}
