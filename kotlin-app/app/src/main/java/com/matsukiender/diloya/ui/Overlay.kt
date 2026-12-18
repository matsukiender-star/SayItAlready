package com.matsukiender.diloya.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Contenido de una pantalla que se desenfoca detrás de un diálogo abierto,
 * como el backdrop-filter: blur(10px) de css/shared/dialog.css.
 * Solo se ve en Android 12 o más; antes, el fondo oscuro basta.
 */
@Composable
fun BlurredWhen(open: Boolean, radius: Dp = 10.dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val state = remember { MutableTransitionState(open) }
    state.targetState = open
    val t = rememberTransition(state, "blurBehind")
    val r by t.animateDp({ tween(Motion.DUR, easing = Motion.EaseOut) }, label = "r") { if (it) radius else 0.dp }
    Box(if (r > 0.dp) modifier.blur(r) else modifier, content = content)
}

enum class DialogStyle { Center, Sheet }

/**
 * .backdrop + .dialog (o .sheet) de la 2.0.0, dibujado sobre la pantalla.
 * El fondo oscurece en 280 ms; el panel entra con rebote (centro) o sube
 * desde abajo (hoja). Atrás y tocar fuera cierran, como dismiss().
 */
@Composable
fun DialogLayer(
    visible: Boolean,
    onDismiss: () -> Unit,
    style: DialogStyle = DialogStyle.Center,
    scrimAlpha: Float = 0.6f,
    panel: @Composable ColumnScope.() -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    if (!state.currentState && !state.targetState && state.isIdle) return
    val t = rememberTransition(state, "dialog")
    val backdrop by t.animateFloat({ tween(Motion.DUR, easing = Motion.EaseOut) }, label = "bd") { if (it) 1f else 0f }
    val move by t.animateFloat(
        { tween(Motion.SLOW, easing = if (style == DialogStyle.Sheet) Motion.EaseOut else Motion.EaseSpring) },
        label = "move",
    ) { if (it) 1f else 0f }
    val alpha by t.animateFloat({ tween(Motion.DUR) }, label = "alpha") { if (it) 1f else 0f }
    BackHandler(visible) { onDismiss() }
    val safe = LocalSafeArea.current

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxH = maxHeight
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { this.alpha = backdrop }
                .background(DiloColors.Scrim.copy(alpha = scrimAlpha))
                .clickable(remember { MutableInteractionSource() }, null, enabled = visible) { onDismiss() },
        )
        if (style == DialogStyle.Center) {
            val shape = RoundedCornerShape(DiloShapes.RadiusLg)
            Box(
                Modifier.align(Alignment.Center)
                    .padding(top = 16.dp + safe.top, bottom = 16.dp + safe.bottom, start = 16.dp, end = 16.dp)
                    .widthIn(max = 460.dp).fillMaxWidth()
                    .graphicsLayer {
                        this.alpha = alpha
                        translationY = 24.dp.toPx() * (1f - move)
                        val s = 0.96f + 0.04f * move
                        scaleX = s; scaleY = s
                    }
                    .shadowLg(DiloShapes.RadiusLg)
                    .clip(shape)
                    .background(DiloColors.SurfaceStrong)
                    .border(1.dp, DiloColors.Stroke, shape)
                    // Bloquea los toques para que no cierren el diálogo.
                    .clickable(remember { MutableInteractionSource() }, null) {},
            ) {
                Column(
                    Modifier.heightIn(max = maxH - 32.dp - safe.top - safe.bottom)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
                    content = panel,
                )
            }
        } else {
            val shape = RoundedCornerShape(topStart = DiloShapes.RadiusLg, topEnd = DiloShapes.RadiusLg)
            val h = maxH
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .widthIn(max = 480.dp).fillMaxWidth()
                    .graphicsLayer { translationY = (1f - move) * size.height }
                    .shadowLg(DiloShapes.RadiusLg)
                    .clip(shape)
                    .background(DiloColors.SurfaceStrong)
                    .topBorder(shape)
                    .clickable(remember { MutableInteractionSource() }, null) {},
            ) {
                Column(
                    Modifier.heightIn(max = h * 0.92f).verticalScroll(rememberScrollState()),
                    content = panel,
                )
            }
        }
    }
}

/** Borde de 1px sin la línea de abajo (border-bottom: none de .sheet). */
private fun Modifier.topBorder(shape: RoundedCornerShape): Modifier =
    this.border(1.dp, DiloColors.Stroke, shape)
