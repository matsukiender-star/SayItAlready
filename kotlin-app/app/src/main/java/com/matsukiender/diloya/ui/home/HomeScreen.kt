package com.matsukiender.diloya.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Categories
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.ui.DiloColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * Inicio como la 2.0.0: encabezado, «¡Sorpréndeme!», buscador,
 * categorías y rejilla de mazos. El fondo lo pone la actividad,
 * así no se repinta ni parpadea al cambiar de pantalla.
 */
@Composable
fun HomeScreen(
    decks: List<Deck>,
    favorites: Set<String>,
    effectsOn: Boolean,
    entered: MutableSet<String>,
    onToggleFavorite: (String) -> Unit,
    onEffectsChange: (Boolean) -> Unit,
    onPlay: (Deck, Int) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(Categories.ALL) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val shown = remember(decks, category, query, favorites) {
        Categories.filter(decks, category, query, favorites)
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
    ) {
        full("header") { HomeHeader(effectsOn, { showHelp = true }, { showSettings = true }) }
        full("hero") {
            SurpriseHero(effectsOn) {
                val pool = shown.ifEmpty { decks }
                if (pool.isNotEmpty()) {
                    val pick = pool.random()
                    // Deja ver el dado girar antes de cambiar de pantalla.
                    scope.launch { delay(if (effectsOn) 450 else 0); onPlay(pick, 1) }
                }
            }
        }
        full("search") { SearchField(query) { query = it } }
        full("chips") { CategoryChips(Categories.list, category) { category = it } }
        itemsIndexed(shown, key = { _, d -> d.id }) { i, deck ->
            val enterDelay = remember(deck.id) {
                if (effectsOn && entered.add(deck.id)) min(i, 10) * 45 else -1
            }
            DeckCard(
                deck = deck,
                favorite = deck.id in favorites,
                enterDelayMs = enterDelay,
                onOpen = { openId = deck.id },
                onToggleFavorite = { onToggleFavorite(deck.id) },
            )
        }
        if (shown.isEmpty()) {
            full("empty") {
                Text(
                    if (category == Categories.FAVORITES && query.isBlank()) {
                        "Aún no tienes favoritos. Toca la ☆ de un mazo."
                    } else "No encontramos mazos con esa búsqueda 🤔",
                    color = DiloColors.TextMuted, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                )
            }
        }
        full("footer") {
            Text(
                "Hecho con 💜 · basado en Say It Already (MIT)",
                color = DiloColors.TextDim, fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }

    decks.firstOrNull { it.id == openId }?.let { deck ->
        DeckSheet(deck, onDismiss = { openId = null }) { difficulty ->
            openId = null
            onPlay(deck, difficulty)
        }
    }
    if (showSettings) SettingsDialog(effectsOn, onEffectsChange) { showSettings = false }
    if (showHelp) HelpDialog { showHelp = false }
}

private fun LazyGridScope.full(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}
