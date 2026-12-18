package com.matsukiender.diloya.ui

import androidx.compose.animation.core.Easing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.matsukiender.diloya.R
import com.matsukiender.diloya.data.Deck
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Colores de css/tokens.css de la 2.0.0, tal cual. */
object DiloColors {
    val Bg = Color(0xFF0C0A1D)
    val Bg2 = Color(0xFF15112E)
    val Surface = Color.White.copy(alpha = 0.06f)
    val Surface2 = Color.White.copy(alpha = 0.10f)
    val SurfaceStrong = Color(24, 20, 52).copy(alpha = 0.92f)
    val Stroke = Color.White.copy(alpha = 0.12f)
    val Text = Color(0xFFF6F4FF)
    val TextMuted = Color(0xFFAAA4CF)
    val TextDim = Color(0xFF77719C)
    val Brand1 = Color(0xFFFF3D7F)
    val Brand2 = Color(0xFFFF9A3D)
    val Brand3 = Color(0xFF7C5CFF)
    val Success = Color(0xFF1FE0A0)
    val Skip = Color(0xFFFFB020)
    val Danger = Color(0xFFFF5470)
    val Gold = Color(0xFFFFD34D)
    val Scrim = Color(6, 4, 18)
}

/** Medidas de forma: --radius-sm, --radius, --radius-lg. */
object DiloShapes {
    val RadiusSm = 12.dp
    val Radius = 18.dp
    val RadiusLg = 28.dp
}

/**
 * cubic-bezier() de CSS. Resuelve la curva por bisección, así acepta
 * valores fuera de 0..1 (la curva con rebote) sin fallar cerca del final.
 */
class CssCubic(private val x1: Float, private val y1: Float, private val x2: Float, private val y2: Float) : Easing {
    private fun bez(t: Float, a: Float, b: Float): Float {
        val u = 1f - t
        return 3f * u * u * t * a + 3f * u * t * t * b + t * t * t
    }

    override fun transform(fraction: Float): Float {
        if (fraction <= 0f) return 0f
        if (fraction >= 1f) return 1f
        var lo = 0f
        var hi = 1f
        var t = fraction
        repeat(24) {
            val x = bez(t, x1, x2)
            if (x < fraction) lo = t else hi = t
            t = (lo + hi) / 2f
        }
        return bez(t, y1, y2)
    }
}

/** Curvas y tiempos de movimiento de la 2.0.0. */
object Motion {
    val EaseOut: Easing = CssCubic(0.22f, 1f, 0.36f, 1f)
    val EaseSpring: Easing = CssCubic(0.34f, 1.56f, 0.64f, 1f)
    val EaseInOut: Easing = CssCubic(0.65f, 0f, 0.35f, 1f)
    /** «ease» de CSS. */
    val Ease: Easing = CssCubic(0.25f, 0.1f, 0.25f, 1f)
    /** «ease-in-out» de CSS. */
    val CssEaseInOut: Easing = CssCubic(0.42f, 0f, 0.58f, 1f)
    const val FAST = 160
    const val DUR = 280
    const val SLOW = 520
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

/** Texto base de la página: Inter 16, color --text. */
val BodyStyle = TextStyle(fontFamily = Inter, color = DiloColors.Text)

@Composable
fun DiloTheme(content: @Composable () -> Unit) {
    val base = Typography()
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
            bodyLarge = base.bodyLarge.merge(BodyStyle),
            bodyMedium = base.bodyMedium.merge(BodyStyle),
            bodySmall = base.bodySmall.merge(BodyStyle),
            labelLarge = base.labelLarge.merge(BodyStyle),
        ),
        content = content,
    )
}

/**
 * linear-gradient(<ángulo>deg, ...) con la misma geometría que CSS:
 * la línea del degradado pasa por el centro y mide lo necesario para que
 * las esquinas queden en 0 % y 100 %.
 */
class CssLinearGradient(
    private val angleDeg: Float,
    private val colors: List<Color>,
    private val stops: List<Float>? = null,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val (start, end) = cssGradientLine(angleDeg, size)
        return LinearGradientShader(start, end, colors, stops)
    }

    override fun equals(other: Any?): Boolean =
        other is CssLinearGradient && other.angleDeg == angleDeg &&
            other.colors == colors && other.stops == stops

    override fun hashCode(): Int = (angleDeg.hashCode() * 31 + colors.hashCode()) * 31 + stops.hashCode()
}

fun cssGradientLine(angleDeg: Float, size: Size, origin: Offset = Offset.Zero): Pair<Offset, Offset> {
    val rad = Math.toRadians(angleDeg.toDouble())
    val dx = sin(rad).toFloat()
    val dy = -cos(rad).toFloat()
    val half = (abs(size.width * sin(rad)) + abs(size.height * cos(rad))).toFloat() / 2f
    val center = Offset(origin.x + size.width / 2f, origin.y + size.height / 2f)
    return Offset(center.x - dx * half, center.y - dy * half) to
        Offset(center.x + dx * half, center.y + dy * half)
}

object Gradients {
    /** --brand-gradient: linear-gradient(120deg, brand-1, brand-2). */
    val Brand: Brush = CssLinearGradient(120f, listOf(DiloColors.Brand1, DiloColors.Brand2))
    /** --brand-gradient-3: linear-gradient(120deg, brand-3, brand-1 55%, brand-2). */
    val Brand3: Brush = CssLinearGradient(
        120f, listOf(DiloColors.Brand3, DiloColors.Brand1, DiloColors.Brand2), listOf(0f, 0.55f, 1f),
    )
}

/** Fondo de un mazo: linear-gradient(135deg, color1, color2). */
fun deckBrush(deck: Deck): Brush =
    CssLinearGradient(135f, listOf(Color(deck.colorA), Color(deck.colorB)))
