package com.matsukiender.diloya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Deck

@Composable
fun deckBrush(deck: Deck): Brush =
    Brush.linearGradient(listOf(Color(deck.colorA), Color(deck.colorB)))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    decks: List<Deck>,
    effectsOn: Boolean,
    onEffectsChange: (Boolean) -> Unit,
    onPlay: (Deck, Int) -> Unit,
) {
    var category by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Deck?>(null) }
    var difficulty by remember { mutableIntStateOf(1) }
    val categories = remember(decks) { decks.map { it.category }.distinct() }
    val shown = decks.filter { category == null || it.category == category }

    Column(Modifier.fillMaxSize().background(Color(0xFF14101F)).padding(16.dp)) {
        Text("¡Dilo Ya!", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Text(
            "${decks.size} mazos, ${decks.sumOf { it.words.size }} palabras. Sin internet.",
            color = Color(0xFFB8B2CC), fontSize = 15.sp,
        )
        Row(
            Modifier.padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(category == null, { category = null }, label = { Text("Todos") })
            categories.forEach { c ->
                FilterChip(category == c, { category = c }, label = { Text(c) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Efectos visuales", color = Color.White, modifier = Modifier.weight(1f))
            Switch(effectsOn, onEffectsChange)
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(shown, key = { it.id }) { deck ->
                Box(
                    Modifier.clip(RoundedCornerShape(18.dp)).background(deckBrush(deck))
                        .clickable { selected = deck }.padding(16.dp)
                ) {
                    Column {
                        Text(deck.icon, fontSize = 34.sp)
                        Text(deck.name, color = Color.White, fontSize = 20.sp,
                            fontWeight = FontWeight.Bold)
                        Text("${deck.words.size} palabras", color = Color.White.copy(0.85f),
                            fontSize = 13.sp)
                    }
                }
            }
        }
        selected?.let { deck ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(deckBrush(deck)).padding(16.dp)
            ) {
                Text("${deck.icon} ${deck.name}", color = Color.White, fontSize = 24.sp,
                    fontWeight = FontWeight.Bold)
                Text(deck.description, color = Color.White.copy(0.9f), fontSize = 15.sp)
                Row(
                    Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Fácil", "Normal", "Difícil").forEachIndexed { i, label ->
                        FilterChip(difficulty == i, { difficulty = i },
                            label = { Text(label) })
                    }
                }
                Button(onClick = { onPlay(deck, difficulty) }, Modifier.fillMaxWidth()) {
                    Text("¡Jugar!", fontSize = 20.sp)
                }
            }
        }
    }
}
