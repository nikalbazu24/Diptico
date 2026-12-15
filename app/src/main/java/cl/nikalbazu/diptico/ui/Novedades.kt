package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.Novedades

/**
 * ¿En qué pantalla lo abro?: la consola dibujada con sus dos pantallas; la elegida se ilumina.
 * Abajo, "Más opciones" (la ventana del juego, o fijar la app) y "Recordar para este juego".
 */
@Composable
fun VentanaDonde(e: Estado) {
    DondeOrigami(e)
}

@Composable
private fun PantallaMini(elegida: Boolean, ancho: Float, alto: Float, texto: String, alPulsar: () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val brillo by androidx.compose.animation.core.animateFloatAsState(if (elegida) 1f else 0f, spring(dampingRatio = 0.6f), label = "brillo")
    Box(
        Modifier.size(esc.d(ancho * (0.92f + 0.08f * brillo)), esc.d(alto * (0.92f + 0.08f * brillo))).clip(RoundedCornerShape(esc.d(12)))
            .background(Color(0xFF15131F)).border(esc.d(2f + 1.5f * brillo), if (elegida) Uva else p.linea, RoundedCornerShape(esc.d(12)))
            .clickable { alPulsar() }.padding(esc.d(5)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape(esc.d(8)))
                .background(Brush.linearGradient(listOf(Uva.copy(alpha = 0.25f + 0.55f * brillo), Coral.copy(alpha = 0.15f + 0.45f * brillo)))),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (elegida) IconoDiptico(Icono.JUGAR, Color.White, 18f)
                Texto(texto, 12f, color = Color.White.copy(alpha = 0.6f + 0.4f * brillo), lineas = 1, alinear = TextAlign.Center)
            }
        }
    }
}

/** En la pantalla de arriba, mientras se elige: un marco que dice "aquí" si es la elegida. */
@Composable
fun MarcoDonde(aqui: Boolean) {
    val esc = LocalEscala.current
    val a by androidx.compose.animation.core.animateFloatAsState(if (aqui) 1f else 0f, tween(220), label = "marco")
    if (a <= 0.01f) return
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = a }.padding(esc.d(6)).border(esc.d(4), Uva, RoundedCornerShape(esc.d(18)))) {
        Box(Modifier.align(Alignment.TopCenter).padding(top = esc.d(10)).clip(RoundedCornerShape(50)).background(Uva).padding(horizontal = esc.d(14), vertical = esc.d(5))) {
            Texto("Se abrirá aquí", 13f, color = SobreUva, lineas = 1)
        }
    }
}

