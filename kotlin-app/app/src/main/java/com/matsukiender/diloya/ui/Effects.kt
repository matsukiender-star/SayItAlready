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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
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

/**
 * Sombras ya desenfocadas, guardadas por tamaño. Se dibujan una vez en un
 * mapa de bits de solo opacidad, a menor resolución (la sombra es borrosa,
 * no se nota), con el desenfoque gaussiano de Android. Después pintarlas
 * es copiar una imagen: no cuesta nada aunque haya muchas tarjetas.
 */
private object ShadowCache {
    private class Key(val w: Int, val h: Int, val r: Int, val spread: Int, val sigma: Int) {
        override fun equals(other: Any?) = other is Key && other.w == w && other.h == h && other.r == r &&
            other.spread == spread && other.sigma == sigma
        override fun hashCode() = (((w * 31 + h) * 31 + r) * 31 + spread) * 31 + sigma
    }

    class Entry(val image: androidx.compose.ui.graphics.ImageBitmap, val pad: Float, val scale: Float)

    private val map = object : LinkedHashMap<Key, Entry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, Entry>?) = size > 48
    }

    @Synchronized
    fun get(w: Float, h: Float, radius: Float, spread: Float, sigma: Float): Entry? {
        val key = Key(w.toInt(), h.toInt(), radius.toInt(), spread.toInt(), sigma.toInt())
        map[key]?.let { return it }
        val scale = when {
            sigma > 24f -> 0.25f
            sigma > 8f -> 0.5f
            else -> 1f
        }
        val pad = 3f * sigma + abs(spread) + 2f
        val bw = ((w + 2 * pad) * scale).toInt().coerceAtLeast(1)
        val bh = ((h + 2 * pad) * scale).toInt().coerceAtLeast(1)
        if (bw > 2048 || bh > 2048) return null
        val bmp = android.graphics.Bitmap.createBitmap(bw, bh, android.graphics.Bitmap.Config.ALPHA_8)
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            // BlurMaskFilter: sigma = radio * 0.57735 + 0.5
            val blurR = ((sigma * scale - 0.5f) / 0.57735f).coerceAtLeast(0.5f)
            maskFilter = android.graphics.BlurMaskFilter(blurR, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        val left = (pad - spread) * scale
        val top = (pad - spread) * scale
        val rr = ((radius + spread).coerceAtLeast(0f)) * scale
        canvas.drawRoundRect(
            left, top, left + (w + 2 * spread) * scale, top + (h + 2 * spread) * scale, rr, rr, paint,
        )
        val entry = Entry(bmp.asImageBitmap(), pad, scale)
        map[key] = entry
        return entry
    }
}

/**
 * Dibuja una sombra como `box-shadow: 0 <y> <blur> <spread> <color>`.
 * Como en CSS, no se pinta debajo del elemento (importa en tarjetas translúcidas).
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
    if (color.alpha <= 0f || size.width <= 0f || size.height <= 0f) return
    val sigma = (blur / 2f).coerceAtLeast(0.5f)
    val r = radius.coerceAtMost(minOf(size.width, size.height) / 2f)
    val entry = ShadowCache.get(size.width, size.height, r, spread, sigma) ?: return
    val inner = Path().apply {
        addRoundRect(RoundRect(origin.x, origin.y, origin.x + size.width, origin.y + size.height, CornerRadius(r)))
    }
    clipPath(inner, ClipOp.Difference) {
        val img = entry.image
        drawImage(
            img,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(img.width, img.height),
            dstOffset = IntOffset((origin.x - entry.pad).roundToInt(), (origin.y - entry.pad + offsetY).roundToInt()),
            dstSize = IntSize((img.width / entry.scale).roundToInt(), (img.height / entry.scale).roundToInt()),
            alpha = color.alpha,
            colorFilter = ColorFilter.tint(color.copy(alpha = 1f)),
            filterQuality = FilterQuality.Low,
        )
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
