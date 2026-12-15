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
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val s = e.sesion ?: return
    val j = e.juegos.firstOrNull { it.clave == s.clave } ?: return
    val c = Consolas.porId(j.consolaId)
    val t = rememberEntrada().value
    val minutos = ((System.currentTimeMillis() - s.inicio) / 60_000).coerceAtLeast(0)
    val paso = e.datos[s.clave]?.paso.orEmpty()
    Box(Modifier.fillMaxSize().background(p.fondo).clickable(interactionSource = null, indication = null) {
        Diptico.actualizar { it.copy(continuacion = 0L) }
    }) {
        val clip = e.retomaVideo.takeIf { e.retomaVideoClave == s.clave && e.retomaVideoFecha >= e.retomaApagadaEn && it.isNotBlank() }
        if (clip != null) cl.nikalbazu.diptico.retoma.VideoRetoma(clip,
            Modifier.fillMaxSize().blur(10.dp).graphicsLayer { alpha = .5f * t }, alFallar = { Diptico.actualizar { it.copy(navegacion = it.navegacion.copy(retomaVideo = "")) } })
        else ArteJuego(j, preferirArte = true, maxLado = 700, modifier = Modifier.fillMaxSize().blur(18.dp).graphicsLayer { alpha = 0.3f * t })
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, p.fondo))))
        Column(
            Modifier.align(Alignment.Center).padding(esc.d(24)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Etiqueta("Retoma donde lo dejaste", Coral, 12f, Modifier.entra(t, 0f))
            Spacer(Modifier.height(esc.d(10)))
            if (clip == null && c != null) Box(Modifier.entra(t, 0.08f)) { CajaJuego(j, c, escala = minOf(120f / cajaDe(c).alto, 1f)) }
            Spacer(Modifier.height(esc.d(12)))
            Texto(j.titulo, 26f, lineas = 2, alinear = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.entra(t, 0.16f))
            Detalle(if (minutos > 0) "Llevas $minutos min en esta partida" else "Recién empezaste esta partida", 13.5f, lineas = 1, modifier = Modifier.entra(t, 0.22f))
            if (paso.isNotBlank()) {
                Spacer(Modifier.height(esc.d(12)))
                Row(
                    Modifier.entra(t, 0.3f).clip(RoundedCornerShape(esc.d(16))).background(p.superficie).padding(horizontal = esc.d(14), vertical = esc.d(10)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconoDiptico(Icono.LAPIZ, Coral, 16f)
                    Spacer(Modifier.width(esc.d(8)))
                    Texto(paso, 14f, lineas = 2)
                }
            }
            Spacer(Modifier.height(esc.d(12)))
            Detalle(if (clip != null) "Tus últimos segundos · sin sonido · toca para seguir" else "Toca para seguir jugando", 12f, lineas = 1)
            if (e.clipRetoma && e.datos[s.clave]?.lupa != true) {
                Spacer(Modifier.height(esc.d(8)))
                Box(Modifier.clip(RoundedCornerShape(50)).fondoBoton(Uva).clickable { Diptico.actualizar { it.copy(continuacion = 0L) }; Diptico.pedirPermisoRetoma(false) }.padding(horizontal = esc.d(14), vertical = esc.d(8))) { Texto("Preparar el próximo clip", 12f, color = SobreUva) }
            }
            if (s.clave in e.notasVoz || e.mapas.containsKey(s.clave)) {
                Spacer(Modifier.height(esc.d(12)))
                Box(Modifier.entra(t, 0.36f)) { RecuerdosJuego(e, s.clave, 96f) }
            }
        }
    }
}

