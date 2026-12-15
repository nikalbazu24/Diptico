package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.Idioma

/** Aparece en cascada: cada parte entra un poquito después de la anterior. */
@Composable
private fun rememberEntrada(): Animatable<Float, *> {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) }
    return a
}

private fun Modifier.entra(t: Float, desde: Float): Modifier = this.graphicsLayer {
    val k = ((t - desde) / 0.35f).coerceIn(0f, 1f)
    alpha = k
    translationY = (1f - k) * 26f * density
}

@Composable
private fun Chip(icono: Icono, texto: String) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(p.superficie.copy(alpha = 0.8f)).padding(horizontal = esc.d(11), vertical = esc.d(6)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconoDiptico(icono, p.tinta, 15f, acento = Coral)
        Spacer(Modifier.width(esc.d(6)))
        Texto(texto, 12.5f, lineas = 1, familia = Nunito)
    }
}

/**
 * Continuación: encendiste la consola en medio de un juego. En la pantalla libre aparece un recordatorio grande
 * de qué jugabas, cuánto llevas y tu próximo paso (encima del juego va un cartel chico).
 */
@Composable
fun Continuacion(e: Estado) {
    ContinuacionOrigami(e)
}

