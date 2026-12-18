package com.matsukiender.diloya.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.matsukiender.diloya.R
import com.matsukiender.diloya.data.Deck

/** Colores de la 2.0.0 (css/tokens.css), los mismos en Kotlin. */
object DiloColors {
    val Bg = Color(0xFF0C0A1D)
    val Bg2 = Color(0xFF15112E)
    val Surface = Color.White.copy(alpha = 0.06f)
    val Surface2 = Color.White.copy(alpha = 0.10f)
    val SurfaceStrong = Color(0xEB181434)
    val Stroke = Color.White.copy(alpha = 0.12f)
    val Text = Color(0xFFF6F4FF)
    val TextMuted = Color(0xFFAAA4CF)
    val TextDim = Color(0xFF77719C)
    val Brand1 = Color(0xFFFF3D7F)
    val Brand2 = Color(0xFFFF9A3D)
    val Brand3 = Color(0xFF7C5CFF)
    val Success = Color(0xFF1FE0A0)
    val Skip = Color(0xFFFFB020)
    val Gold = Color(0xFFFFD34D)

    val BrandGradient = Brush.linearGradient(listOf(Brand1, Brand2))
    val BrandGradient3 = Brush.linearGradient(listOf(Brand3, Brand1, Brand2))
}

val Fredoka = FontFamily(
    Font(R.font.fredoka_semibold, FontWeight.SemiBold),
    Font(R.font.fredoka_bold, FontWeight.Bold),
)

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

@Composable
fun DiloTheme(content: @Composable () -> Unit) {
    val base = Typography()
    val body = TextStyle(fontFamily = Inter, color = DiloColors.Text)
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = DiloColors.Brand1,
            secondary = DiloColors.Brand2,
            tertiary = DiloColors.Brand3,
            background = DiloColors.Bg,
            surface = DiloColors.Bg2,
            onBackground = DiloColors.Text,
            onSurface = DiloColors.Text,
        ),
        typography = base.copy(
            bodyLarge = base.bodyLarge.merge(body),
            bodyMedium = base.bodyMedium.merge(body),
            bodySmall = base.bodySmall.merge(body),
            labelLarge = base.labelLarge.merge(body),
            titleLarge = base.titleLarge.merge(TextStyle(fontFamily = Fredoka)),
        ),
        content = content,
    )
}

fun deckBrush(deck: Deck): Brush =
    Brush.linearGradient(listOf(Color(deck.colorA), Color(deck.colorB)))

/**
 * Efecto «cristal» sin desenfoque: relleno blanco translúcido y borde fino.
 * Sobre el fondo oscuro se ve igual que el backdrop-filter de la 2.0.0
 * y no cuesta nada dibujarlo.
 */
fun Modifier.glass(shape: Shape = CircleShape, strong: Boolean = false): Modifier =
    this.background(if (strong) DiloColors.Surface2 else DiloColors.Surface, shape)
        .border(1.dp, DiloColors.Stroke, shape)

/** Toque con rebote: se encoge un poco al presionar, como los botones de la 2.0.0. */
fun Modifier.pressClick(pressedScale: Float = 0.94f, onClick: () -> Unit): Modifier =
    composed {
        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()
        val scale by animateFloatAsState(
            if (pressed) pressedScale else 1f,
            spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
            label = "press",
        )
        this.graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = source, indication = null, onClick = onClick)
    }
