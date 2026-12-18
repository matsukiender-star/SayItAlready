package com.matsukiender.diloya.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/** true si Android tiene las animaciones apagadas (como prefers-reduced-motion). */
@Composable
fun animationsDisabled(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(
            context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
        ) == 0f
    }
}

/** Márgenes seguros (env(safe-area-inset-*)) que pone la actividad. */
data class SafeArea(val top: Dp = 0.dp, val bottom: Dp = 0.dp, val left: Dp = 0.dp, val right: Dp = 0.dp)

val LocalSafeArea = compositionLocalOf { SafeArea() }

/** Animaciones encendidas (Android sin «quitar animaciones»). */
val LocalMotion = compositionLocalOf { true }

// ---- Sombras como box-shadow de CSS ----

private fun erfc(x: Float): Float {
    // Aproximación de Abramowitz y Stegun, error < 1.5e-7.
    val z = abs(x)
    val t = 1f / (1f + 0.5f * z)
    val r = t * exp(
        -z * z - 1.26551223f + t * (1.00002368f + t * (0.37409196f + t * (0.09678418f +
            t * (-0.18628806f + t * (0.27886807f + t * (-1.13520398f + t * (1.48851587f +
                t * (-0.82215223f + t * 0.17087277f)))))))),
    )
    return if (x >= 0f) r else 2f - r
}

/**
 * Dibuja una sombra como `box-shadow: 0 <y> <blur> <spread> <color>` con capas
 * de rectángulos redondeados: el mismo difuminado gaussiano, sin RenderEffect
 * y en cualquier versión de Android. Como en CSS, no se pinta debajo del
 * elemento (importa en tarjetas translúcidas).
 */
fun DrawScope.drawBoxShadow(
    color: Color,
    offsetY: Float,
    blur: Float,
    spread: Float,
    radius: Float,
    size: Size = this.size,
    origin: Offset = Offset.Zero,
) {
    if (color.alpha <= 0f) return
    val sigma = (blur / 2f).coerceAtLeast(0.5f)
    val steps = 12
    val reach = 2.4f * sigma
    val inner = Path().apply {
        addRoundRect(RoundRect(origin.x, origin.y, origin.x + size.width, origin.y + size.height, CornerRadius(radius)))
    }
    clipPath(inner, ClipOp.Difference) {
        var covered = 0f
        for (i in 0 until steps) {
            // De afuera hacia adentro.
            val e = reach - (2f * reach) * (i + 0.5f) / steps
            val next = reach - (2f * reach) * (i + 1f) / steps
            val target = color.alpha * 0.5f * erfc(next / (sigma * sqrt(2f)))
            val a = if (covered >= 1f) 0f else ((target - covered) / (1f - covered)).coerceIn(0f, 1f)
            covered = target
            if (a <= 0f) continue
            val grow = spread + e
            val left = origin.x - grow
            val top = origin.y - grow + offsetY
            val w = size.width + grow * 2f
            val h = size.height + grow * 2f
            if (w <= 0f || h <= 0f) continue
            val r = (radius + grow).coerceAtLeast(0f)
            drawRoundRect(color.copy(alpha = a), Offset(left, top), Size(w, h), CornerRadius(r))
        }
    }
}

/** Atajo en Modifier para una sombra con medidas en dp. */
fun Modifier.boxShadow(
    color: Color,
    offsetY: Dp,
    blur: Dp,
    spread: Dp = 0.dp,
    radius: Dp,
): Modifier = drawBehind {
    drawBoxShadow(color, offsetY.toPx(), blur.toPx(), spread.toPx(), radius.toPx())
}

/** --shadow: 0 10px 30px -8px rgb(0 0 0 / 0.55). */
fun Modifier.shadowMd(radius: Dp) = boxShadow(Color.Black.copy(alpha = 0.55f), 10.dp, 30.dp, (-8).dp, radius)

/** --shadow-lg: 0 24px 60px -12px rgb(0 0 0 / 0.7). */
fun Modifier.shadowLg(radius: Dp) = boxShadow(Color.Black.copy(alpha = 0.7f), 24.dp, 60.dp, (-12).dp, radius)

/** --glow: 0 10px 40px -6px rgb(255 61 127 / 0.55). */
fun Modifier.glow(radius: Dp) = boxShadow(DiloColors.Brand1.copy(alpha = 0.55f), 10.dp, 40.dp, (-6).dp, radius)

/** text-shadow / drop-shadow de CSS: el desenfoque de Android es más fuerte, se ajusta. */
@Composable
fun textShadow(color: Color, y: Dp, blur: Dp): Shadow {
    val d = LocalDensity.current
    return with(d) { Shadow(color, Offset(0f, y.toPx()), blur.toPx() * 0.6f) }
}

// ---- Toques ----

/**
 * Botón con la escala de `:active` de la 2.0.0: se encoge mientras se
 * presiona con la transición de --dur y la curva con rebote.
 */
fun Modifier.pressScale(
    scale: Float = 0.95f,
    durationMs: Int = Motion.DUR,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) scale else 1f, tween(durationMs, easing = Motion.EaseSpring), label = "press",
    )
    this.graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

// ---- Entradas (@keyframes rise / card-in) ----

/**
 * Anima una vez al aparecer: de [fromY] dp y [fromScale] a su lugar, con
 * opacidad de 0 a 1. Igual que `animation: <nombre> <ms> <curva> <retraso> both`.
 */
fun Modifier.enterOnce(
    key: Any?,
    durationMs: Int,
    easing: Easing,
    delayMs: Int = 0,
    fromY: Dp = 0.dp,
    fromX: Dp = 0.dp,
    fromScale: Float = 1f,
    fromAlpha: Float = 0f,
): Modifier = composed {
    val motion = LocalMotion.current
    val p = remember(key) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(key) {
        if (!motion) return@LaunchedEffect
        if (delayMs > 0) delay(delayMs.toLong())
        p.animateTo(1f, tween(durationMs, easing = easing))
    }
    this.graphicsLayer {
        val v = p.value
        alpha = (fromAlpha + (1f - fromAlpha) * v).coerceIn(0f, 1f)
        translationY = fromY.toPx() * (1f - v)
        translationX = fromX.toPx() * (1f - v)
        val sc = fromScale + (1f - fromScale) * v
        scaleX = sc
        scaleY = sc
    }
}

/** @keyframes rise: 14px hacia arriba y aparece, 520 ms ease-out. */
fun Modifier.rise(key: Any?, delayMs: Int = 0, durationMs: Int = Motion.SLOW): Modifier =
    enterOnce(key, durationMs, Motion.EaseOut, delayMs, fromY = 14.dp)

/** @keyframes card-in: 26px y 92 %, 560 ms con rebote. */
fun Modifier.cardIn(key: Any?, delayMs: Int = 0): Modifier =
    enterOnce(key, 560, Motion.EaseSpring, delayMs, fromY = 26.dp, fromScale = 0.92f)
