package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.Opcion
import cl.nikalbazu.diptico.estado.Panel
import cl.nikalbazu.diptico.estado.Seccion

/*
 * Vistas previas de los ajustes: para cada opción del menú, la otra pantalla muestra en miniatura y en vivo
 * la parte de Díptico que cambia (la pantalla de arriba, la de abajo, las dos, un tema, una canción, la IA…).
 */

/**
 * Dibuja [contenido] como si fuera una pantalla completa de [anchoU] x [altoU] y lo achica para que quepa.
 * No se puede tocar: es solo para mirar.
 */
@Composable
fun MiniPantalla(anchoU: Float, altoU: Float, modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    val esc = LocalEscala.current
    val dens = LocalDensity.current
    val p = LocalPaleta.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val wPx = with(dens) { esc.d(anchoU).roundToPx() }.coerceAtLeast(1)
        val hPx = with(dens) { esc.d(altoU).roundToPx() }.coerceAtLeast(1)
        val escala = minOf(constraints.maxWidth / wPx.toFloat(), constraints.maxHeight / hPx.toFloat())
        Box(
            Modifier.layout { medible, _ ->
                val pl = medible.measure(Constraints.fixed(wPx, hPx))
                layout((wPx * escala).toInt(), (hPx * escala).toInt()) {
                    pl.placeWithLayer(0, 0) { scaleX = escala; scaleY = escala; transformOrigin = TransformOrigin(0f, 0f) }
                }
            }.clip(RoundedCornerShape(esc.d(10))).border(esc.d(1.5f), p.linea, RoundedCornerShape(esc.d(10))),
        ) {
            CompositionLocalProvider(LocalEscala provides Escala(esc.factor, anchoU, esc.texto)) {
                Box(Modifier.fillMaxSize().background(p.fondo)) {
                    contenido()
                    // Capa que se traga los toques: la vista previa no se puede usar.
                    Box(Modifier.fillMaxSize().sinCerrar())
                }
            }
        }
    }
}

/** El estado "limpio" para dibujar pantallas de muestra (sin el menú abierto encima, para no dibujarse a sí mismo). */
private fun limpio(e: Estado) = e.copy(
    panel = Panel.NINGUNO, enOpciones = false, editandoWidgets = false, bienvenida = 0L, continuacion = 0L,
    relojGrande = false, protector = false, aviso = null, intro = false,
)
