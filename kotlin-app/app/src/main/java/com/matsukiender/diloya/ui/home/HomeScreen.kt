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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.audio.Feedback
import com.matsukiender.diloya.data.Categories
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.DeckCode
import com.matsukiender.diloya.data.DeckValidation
import com.matsukiender.diloya.data.Store
import com.matsukiender.diloya.ui.duel.DuelSetupDialog
import com.matsukiender.diloya.game.ImpostorGame
import com.matsukiender.diloya.ui.impostor.ImpostorSetupDialog
import com.matsukiender.diloya.ui.impostor.impostorName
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
    /** Un mazo que llegó de fuera (QR con la cámara del sistema o un archivo .diloya). */
    incoming: String? = null,
    onIncomingHandled: () -> Unit = {},
    /** Solo para las capturas de prueba: el mazo que acaba de llegar. */
    previewReceived: DeckCode.Received? = null,
    /** Temas del modo de personajes y cómo empezar una partida. */
    themes: List<Deck> = emptyList(),
    /** Modo de personajes: el tema (null = Sorpresa) y los dos nombres. */
    onDuel: (Deck?, String, String) -> Unit = { _, _, _ -> },
    /** El impostor: los jugadores, el mazo (null = Sorpresa), cuántos impostores y si ven el tema. */
    onImpostor: (List<String>, Deck?, Int, Boolean) -> Unit = { _, _, _, _ -> },
    /** Menú de modos o lista de mazos; la actividad lo guarda para volver al mismo lugar tras jugar. */
    section: String? = null,
    onSection: (String) -> Unit = {},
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
    var category by rememberSaveable { mutableStateOf(if (preview == "mine") Categories.MINE else Categories.ALL) }
    var sheetDeck by remember { mutableStateOf(preview?.takeIf { it.startsWith("sheet:") }?.let { id -> (builtIn + store.customDecks).firstOrNull { it.id == id.removePrefix("sheet:") } }) }
    var sheetOpen by remember { mutableStateOf(sheetDeck != null) }
    var settingsOpen by remember { mutableStateOf(preview?.startsWith("settings") == true) }
    var helpOpen by remember { mutableStateOf(preview?.startsWith("help") == true) }
    var editor by remember {
        mutableStateOf<EditorRequest?>(
            when {
                preview == "editor:share" -> store.customDecks.firstOrNull()?.let { EditorRequest.Edit(it) } ?: EditorRequest.Create
                preview?.startsWith("editor") == true -> EditorRequest.Create
                else -> null
            },
        )
    }
    var editorOpen by remember { mutableStateOf(preview?.startsWith("editor") == true) }
    var editorTab by remember { mutableStateOf(if (preview == "editor:share") "share" else "editor") }
    var sharerName by remember { mutableStateOf(store.settings.sharerName) }
    // Recibir mazos: «Recibir mazo», el escáner y la llegada con su animación.
    var receiveOpen by remember { mutableStateOf(preview?.startsWith("receive") == true) }
    var receiveError by remember {
        mutableStateOf(if (preview == "receive:error") runCatching { DeckCode.decode("hola") }.exceptionOrNull()?.message else null)
    }
    var scannerOpen by remember { mutableStateOf(preview == "scanner") }
    var received by remember { mutableStateOf(previewReceived) }
    var importOpen by remember { mutableStateOf(previewReceived != null) }
    var duelOpen by remember { mutableStateOf(preview == "duel") }
    var impostorOpen by remember { mutableStateOf(preview == "impostor") }
    var impostorPlayers by remember {
        mutableStateOf(if (preview == "impostor") listOf("Octa", "Angel", "Mau", "Vale") else store.settings.impostorPlayers)
    }
    var impostorCount by remember { mutableStateOf(store.settings.impostorCount) }
    var impostorHint by remember { mutableStateOf(store.settings.impostorHint) }
    var localSection by remember {
        mutableStateOf(if (preview == null || preview == "menu" || preview == "duel" || preview == "impostor") HomeSection.MENU else HomeSection.CLASSIC)
    }
    val current = section ?: localSection
    var duelLeft by remember { mutableStateOf(store.settings.duelLeft) }
    var duelRight by remember { mutableStateOf(store.settings.duelRight) }
    var duelMinutes by remember { mutableStateOf(store.settings.duelMinutes) }
    var rolls by remember { mutableIntStateOf(0) }
    // Cada «render» de la web: la lista se arma de nuevo y las tarjetas entran.
    var renderAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    fun render() { renderAt = System.currentTimeMillis() }
    fun go(to: String) { localSection = to; onSection(to); render() }

    val all = remember(builtIn, customs) { builtIn + customs }
    val sorted = remember(all, renderAt) { Categories.sort(all, store.favorites, store.history) }
    val shown = remember(sorted, renderAt) { Categories.filter(sorted, category, query, store.favorites) }
    val chips = Categories.visible(all, category, favorites)
    val showHelpCard = remember(renderAt) { !store.hasSeenHelp && query.isEmpty() }
    val showAddCard = category == Categories.ALL || category == Categories.MINE

    fun openDeck(deck: Deck) { sheetDeck = deck; sheetOpen = true }
    fun openEditor(req: EditorRequest, tab: String = "editor") { editor = req; editorTab = tab; editorOpen = true }

    fun receive(text: String) {
        try {
            received = DeckCode.decode(text)
            receiveError = null
            receiveOpen = false
            scannerOpen = false
            importOpen = true
        } catch (e: DeckValidation.InvalidDeck) {
            receiveError = e.message
            scannerOpen = false
            receiveOpen = true
        }
    }
    fun receiveFailed(message: String) { receiveError = message; scannerOpen = false; receiveOpen = true }
    LaunchedEffect(incoming) {
        if (incoming != null) {
            sheetOpen = false; settingsOpen = false; helpOpen = false; editorOpen = false; duelOpen = false; impostorOpen = false
            receive(incoming)
            onIncomingHandled()
        }
    }

    // Atrás en la lista de mazos regresa al menú de modos (los diálogos abiertos van primero).
    androidx.activity.compose.BackHandler(current == HomeSection.CLASSIC) { go(HomeSection.MENU) }

    val anyOpen = sheetOpen || settingsOpen || helpOpen || editorOpen || updates.dialogOpen || receiveOpen || scannerOpen || importOpen || duelOpen || impostorOpen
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
                        modifier = Modifier.padding(bottom = 16.dp - gap).rise(current),
                        onBack = if (current == HomeSection.CLASSIC) ({ go(HomeSection.MENU) }) else null,
                    )
                }
                if (current == HomeSection.MENU) {
                    if (updates.showBanner) {
                        full("update") {
                            UpdateBanner(updates.release?.version.orEmpty(), updates::open, Modifier.rise(updates.release?.version))
                        }
                    }
                    if (showHelpCard) {
                        full("htp") { HelpCard({ helpOpen = true; store.markHelpSeen(); render() }, Modifier.rise(Unit, 40)) }
                    }
                    full("mode-classic") {
                        ModeCard(
                            "🃏", t("Modo clásico", "Classic mode"),
                            t("Teléfono en la frente: tus amigos te dan pistas", "Phone on your forehead: your friends give you clues"),
                            t("${builtIn.size} mazos", "${builtIn.size} decks"),
                            listOf(DiloColors.Brand3, DiloColors.Brand1, DiloColors.Brand2),
                            onClick = { category = Categories.ALL; query = ""; go(HomeSection.CLASSIC) },
                            modifier = Modifier.cardInAt(renderAt, 60),
                        )
                    }
                    if (themes.isNotEmpty()) {
                        full("mode-duel") {
                            ModeCard(
                                "🎭", t("Modo personajes", "Character mode"),
                                t("Dos jugadores: adivina el personaje del otro", "Two players: guess each other's character"),
                                t("${themes.size} temas", "${themes.size} themes"),
                                listOf(Color(0xFFFF3D7F), Color(0xFF7C5CFF), Color(0xFF29B6F6)),
                                onClick = { duelOpen = true },
                                modifier = Modifier.cardInAt(renderAt, 120),
                            )
                        }
                    }
                    full("mode-impostor") {
                        ModeCard(
                            "🕵️", t("El impostor", "The impostor"),
                            t("De 3 a 10: todos saben la palabra menos uno", "3 to 10 players: everyone knows the word but one"),
                            t("Para fiestas", "For parties"),
                            listOf(Color(0xFF7C5CFF), Color(0xFF8E1F4F), Color(0xFFFF5470)),
                            onClick = { impostorOpen = true },
                            modifier = Modifier.cardInAt(renderAt, 180),
                        )
                    }
                    full("mode-mine") {
                        ModeCard(
                            "🛠️", t("Mis mazos", "My decks"),
                            t("Crea, comparte o recibe mazos con tus chistes", "Make, share or get decks with your inside jokes"),
                            when (customs.size) {
                                0 -> t("Todavía no tienes", "None yet")
                                1 -> t("1 propio", "1 of your own")
                                else -> t("${customs.size} propios", "${customs.size} of your own")
                            },
                            listOf(Color(0xFF00BFA5), Color(0xFF1E88E5)),
                            onClick = { category = Categories.MINE; query = ""; go(HomeSection.CLASSIC) },
                            modifier = Modifier.cardInAt(renderAt, 240),
                        )
                    }
                } else {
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
                    item(key = "receive") {
                        ReceiveDeckCard(
                            { receiveError = null; receiveOpen = true },
                            Modifier.cardInAt(renderAt, (first + shown.size + 1) * 45),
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
        onShare = { deck -> sheetOpen = false; openEditor(EditorRequest.Edit(deck), "share") },
    )
    SettingsDialog(settingsOpen, store, updates, onDismiss = { settingsOpen = false })
    HelpDialog(helpOpen, onDismiss = { helpOpen = false }, initialPage = preview?.removePrefix("help:")?.toIntOrNull() ?: 0)
    DeckEditor(
        request = editor,
        visible = editorOpen,
        onDismiss = { editorOpen = false },
        onSave = { deck -> store.saveDeck(deck); customs = store.customDecks; render() },
        onDelete = { deck -> store.deleteDeck(deck.id); customs = store.customDecks; render() },
        sharerName = sharerName,
        onSharerName = { name -> sharerName = name; store.updateSettings { it.copy(sharerName = name.trim()) } },
        startTab = editorTab,
    )
    ReceiveDialog(
        visible = receiveOpen,
        error = receiveError,
        onDismiss = { receiveOpen = false; receiveError = null },
        onScan = { receiveError = null; receiveOpen = false; scannerOpen = true },
        onText = ::receive,
        onError = ::receiveFailed,
    )
    ScannerDialog(
        visible = scannerOpen,
        onDismiss = { scannerOpen = false; receiveOpen = true },
        onCode = ::receive,
        onCameraError = { receiveFailed(t("No se pudo abrir la cámara. Puedes abrir el archivo o pegar el código.", "Couldn't open the camera. You can open the file or paste the code.")) },
        camera = preview == null,
    )
    val incomingDeck = received
    ImportDialog(
        received = incomingDeck,
        visible = importOpen,
        existing = incomingDeck?.let { DeckCode.sameName(it.deck.name, customs) },
        onDismiss = { importOpen = false },
        onChoose = { choice ->
            val r = incomingDeck
            if (r != null) {
                val deck = when (choice) {
                    ImportChoice.Add -> r.deck
                    ImportChoice.Replace -> r.deck.copy(id = DeckCode.sameName(r.deck.name, customs)?.id ?: r.deck.id)
                    ImportChoice.Copy -> r.deck.copy(name = DeckCode.copyName(r.deck.name, customs.map { it.name }))
                }
                store.saveDeck(deck)
                customs = store.customDecks
                feedback.tap()
                category = Categories.MINE
                query = ""
                go(HomeSection.CLASSIC)
            }
            importOpen = false
        },
    )
    DuelSetupDialog(
        visible = duelOpen,
        themes = themes,
        leftName = duelLeft,
        rightName = duelRight,
        minutes = duelMinutes,
        onNames = { l, r -> duelLeft = l; duelRight = r },
        onMinutes = { duelMinutes = it },
        onDismiss = { duelOpen = false },
        onStart = { theme ->
            store.updateSettings { it.copy(duelLeft = duelLeft.trim(), duelRight = duelRight.trim(), duelMinutes = duelMinutes) }
            duelOpen = false
            onDuel(theme, duelLeft.trim(), duelRight.trim())
        },
    )
    ImpostorSetupDialog(
        visible = impostorOpen,
        decks = builtIn + customs.filter { it.words.size >= 5 } + themes,
        players = impostorPlayers,
        impostors = impostorCount,
        hint = impostorHint,
        onPlayers = { impostorPlayers = it },
        onImpostors = { impostorCount = it },
        onHint = { impostorHint = it },
        onDismiss = { impostorOpen = false },
        onStart = { deck ->
            val names = impostorPlayers.mapIndexed { i, n -> impostorName(n, i) }
            store.updateSettings {
                it.copy(impostorPlayers = impostorPlayers.map(String::trim), impostorCount = impostorCount, impostorHint = impostorHint)
            }
            impostorOpen = false
            onImpostor(names, deck, impostorCount.coerceAtMost(ImpostorGame.maxImpostors(names.size)), impostorHint)
        },
    )
    UpdateDialog(updates)
}

private fun LazyGridScope.full(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}
