package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.gestures.detectDragGestures
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.key
import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/*
 * Colección viva · inicio dentro de una consola (bocetos 1, 2, 2b, 3 y 3b; docs/coleccion-viva.md).
 * Todas las medidas son píxeles del boceto: el lienzo las escala a cada pantalla.
 */

/** ¿Va el diseño nuevo en esta pantalla? Solo en el inicio de siempre (sin partida ni paneles que lo reemplacen). */
fun coleccionVivaActiva(e: Estado): Boolean = e.configurado && e.sesion == null && e.inicio != "widgets_viejo"

/** El stick derecho mueve la caja o la consola: en la vitrina de cajas y en el inicio de Colección viva (sin ventanas encima). */
fun stickDerechoGira(e: Estado): Boolean = (coleccionVivaActiva(e) && e.panel == Panel.NINGUNO &&
    e.inicio != "widgets" && !e.editandoWidgets && e.extra.carga == null)

// ———————————————————————————— datos que comparten las pantallas ————————————————————————————

private fun avance(e: Estado, j: Juego): Int? {
    val d = e.extra.duraciones[j.clave]?.takeIf { it.tiene && it.principal > 0f } ?: return null
    val jugado = (e.datos[j.clave]?.tiempo ?: 0L) / 3600f
    return ((jugado / d.principal) * 100).toInt().coerceIn(0, 100).takeIf { it > 0 }
}

@Composable
internal fun TeclaHombro(t: String, onClick: () -> Unit) {
    val esc = LocalEscala.current
    val col = LocalColeccion.current
    Box(Modifier.clip(RoundedCornerShape(esc.d(10))).border(2.dp, col.tenue.copy(alpha = .6f), RoundedCornerShape(esc.d(10))).clickable(onClick = onClick)
        .padding(horizontal = esc.d(10), vertical = esc.d(6))) { TB(t, 20f, color = col.tenue, peso = FontWeight.ExtraBold, traducir = false) }
}

/**
 * El stick derecho mientras se ve la caja o la consola: la gira (lo escribe [cl.nikalbazu.diptico.estado.Teclas]).
 * [x] y [y] van de -1 a 1.
 */
object GiroCaja {
    var x by androidx.compose.runtime.mutableFloatStateOf(0f)
    var y by androidx.compose.runtime.mutableFloatStateOf(0f)
    /** Un pedido de vuelta completa (botón «Girar»): cuántas medias vueltas faltan dar. */
    var vueltas by androidx.compose.runtime.mutableFloatStateOf(0f)
}
