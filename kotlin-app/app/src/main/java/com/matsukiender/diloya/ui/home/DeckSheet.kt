package com.matsukiender.diloya.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.glass
import com.matsukiender.diloya.ui.pressClick
import kotlinx.coroutines.launch

private val levels = listOf("Fácil" to "😌", "Normal" to "🙂", "Difícil" to "🔥")

/** Detalle del mazo que sube desde abajo, con dificultad y «¡Jugar!». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckSheet(deck: Deck, onDismiss: () -> Unit, onPlay: (Int) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var difficulty by remember { mutableIntStateOf(1) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = DiloColors.SurfaceStrong,
        scrimColor = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding()
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(22.dp))
                    .background(deckBrush(deck)),
                contentAlignment = Alignment.Center,
            ) { Text(deck.icon, fontSize = 64.sp) }
            Spacer(Modifier.height(14.dp))
            Text(deck.name, fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 26.sp,
                color = DiloColors.Text, textAlign = TextAlign.Center)
            if (deck.description.isNotBlank()) {
                Text(deck.description, color = DiloColors.TextMuted, fontSize = 15.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }
            Text("${deck.words.size} palabras", color = DiloColors.TextDim, fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(16.dp))
            Text("Dificultad", color = DiloColors.TextMuted, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth())
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                levels.forEachIndexed { i, (label, emoji) ->
                    val active = i == difficulty
                    val shape = RoundedCornerShape(16.dp)
                    Column(
                        Modifier.weight(1f)
                            .then(if (active) Modifier.background(DiloColors.BrandGradient, shape) else Modifier.glass(shape))
                            .pressClick { difficulty = i }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(emoji, fontSize = 20.sp)
                        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            val shape = RoundedCornerShape(50)
            Box(
                Modifier.fillMaxWidth().height(58.dp)
                    .shadow(14.dp, shape, ambientColor = DiloColors.Brand1, spotColor = DiloColors.Brand1)
                    .clip(shape).background(DiloColors.BrandGradient)
                    .pressClick(0.96f) {
                        // Se cierra la hoja primero y luego cambia de pantalla: sin cortes.
                        scope.launch { state.hide() }.invokeOnCompletion { onPlay(difficulty) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("¡Jugar!", fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Color.White)
            }
        }
    }
}
