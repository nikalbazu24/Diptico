package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.Animatable
import cl.nikalbazu.diptico.estado.Opcion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import cl.nikalbazu.diptico.audio.Avisos
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.Teclas
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------- Cuadrícula y lista de juegos ----------

/**
 * Ventana de opciones del juego: «Mi paso» destacado, cuatro grupos con submenús y «Mover de lugar».
 * Jugar y Ficha ya no están aquí (viven en la vitrina). Con un grupo abierto se ve su lista; B vuelve a la ventana.
 */
@Composable
fun VentanaJuego(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val j = e.seleccionado ?: return
    val c = Consolas.porId(j.consolaId)
    val opciones = remember(e) { Diptico.opcionesRapido() }
    val grupoAbierto = e.extra.rapidoGrupo
    val sub = remember(e, grupoAbierto) { if (grupoAbierto >= 0) Diptico.opcionesGrupoRapido(grupoAbierto) else emptyList() }
    val tieneMover = opciones.lastOrNull()?.titulo == "Mover de lugar"
    val tienePaso = opciones.firstOrNull()?.titulo == "Mi paso"
    val grupos = opciones.filterIndexed { i, o -> !(i == 0 && tienePaso) && !(i == opciones.lastIndex && tieneMover) }
    val primerGrupo = if (tienePaso) 1 else 0
    Velo {
        val color = colorDe(j.clave)
        Column(
            Modifier.widthIn(max = esc.d(560)).fillMaxHeight(0.94f).anclaRecorrido("panel-juego")
                .superficieApp(lerpColor(p.superficie, color, .12f), RoundedCornerShape(esc.d(26)))
                .sinCerrar().padding(esc.d(14)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (c != null) CajaJuego(j, c, escala = 52f / cajaDe(c).alto)
                Spacer(Modifier.width(esc.d(12)))
                Column(Modifier.weight(1f)) {
                    Etiqueta(if (grupoAbierto >= 0) (grupos.getOrNull(grupoAbierto - 0)?.titulo ?: "") else c?.bonito ?: "", Coral, 11f)
                    Texto(j.titulo, 19f, lineas = 1)
                    val d = e.datos[j.clave]
                    Detalle(
                        listOfNotNull(
                            d?.tiempo?.takeIf { it > 0 }?.let { "${formatoTiempo(it)} jugadas" } ?: "Sin jugar",
                            if (d?.favorito == true) "♥ Favorito" else null,
                        ).joinToString(" · "),
                        12.5f, lineas = 1,
                    )
                }
            }
            Spacer(Modifier.height(esc.d(10)))
            if (grupoAbierto >= 0) {
                val lista = rememberLazyListState()
                LaunchedEffect(e.extra.rapidoSel) { lista.animateScrollToItem((e.extra.rapidoSel - 1).coerceAtLeast(0)) }
                LazyColumn(state = lista, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(5))) {
                    itemsIndexed(sub) { i, o -> TarjetaOpcion(o, i == e.extra.rapidoSel, alto = 46f) { Diptico.elegirSubRapido(i) } }
                }
                Box(Modifier.fillMaxWidth().height(esc.d(40)).padding(top = esc.d(4), start = esc.d(4), end = esc.d(4))) {
                    sub.getOrNull(e.extra.rapidoSel)?.ayuda?.takeIf { it.isNotBlank() }?.let { Detalle(it, 12f, lineas = 2) }
                }
                Pistas("A" to "Elegir", "Cruceta" to "Moverte", "B" to "Volver")
            } else {
                Column(Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
                    if (tienePaso) {
                        val o = opciones.first()
                        val act = e.indice == 0
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(18)))
                                .then(if (act) Modifier.fondoBoton(Uva) else Modifier.background(p.fondo2.copy(alpha = 0.7f)))
                                .clickable { Diptico.elegirIndice(0) }.padding(horizontal = esc.d(14), vertical = esc.d(8)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            o.icono?.let { IconoDiptico(it, if (act) SobreUva else p.tinta, 26f, acento = if (act) SobreUva else Coral) }
                            Spacer(Modifier.width(esc.d(12)))
                            Column(Modifier.weight(1f)) {
                                Texto("Mi paso", 16f, color = if (act) SobreUva else p.tinta, lineas = 1)
                                Detalle(o.valor.ifBlank { "Anota dónde quedaste" }, 12.5f, lineas = 1)
                            }
                        }
                    }
                    // Los grupos, de a dos por fila.
                    grupos.chunked(2).forEachIndexed { f, par ->
                        Row(horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
                            par.forEachIndexed { k, o ->
                                val i = primerGrupo + f * 2 + k
                                Column(
                                    Modifier.weight(1f).height(esc.d(58)).clip(RoundedCornerShape(esc.d(16)))
                                        .then(if (e.indice == i) Modifier.fondoBoton(Uva) else Modifier.background(p.fondo2.copy(alpha = 0.7f)))
                                        .clickable { Diptico.elegirIndice(i) }.padding(esc.d(10)),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    val act = e.indice == i
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        o.icono?.let { IconoDiptico(it, if (act) SobreUva else p.tinta, 20f, acento = if (act) SobreUva else Coral) }
                                        Spacer(Modifier.width(esc.d(8)))
                                        Texto(o.titulo, 14f, color = if (act) SobreUva else p.tinta, lineas = 1)
                                    }
                                    Spacer(Modifier.height(esc.d(3)))
                                    Detalle(o.valor, 11.5f, lineas = 1)
                                }
                            }
                            if (par.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    if (tieneMover) TarjetaOpcion(opciones.last(), e.indice == opciones.lastIndex, alto = 40f) { Diptico.elegirIndice(opciones.lastIndex) }
                    Box(Modifier.fillMaxWidth().height(esc.d(32)).padding(horizontal = esc.d(4))) {
                        opciones.getOrNull(e.indice)?.ayuda?.takeIf { it.isNotBlank() }?.let { Detalle(it, 11.5f, lineas = 2) }
                    }
                }
                Spacer(Modifier.height(esc.d(6)))
                Pistas("A" to "Elegir", "Cruceta" to "Moverte", "B" to "Cerrar")
            }
        }
    }
    // El selector del emulador del juego usa la misma lista que Ajustes generales.
    // Se dibuja encima de la ventana rápida y recibe mando y toque sin filtrar al Home.
    if (e.desplegable >= 0) VentanaDesplegable(e)
}

private fun lerpColor(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t)

/** Todas tus carpetas de juegos: agregar, quitar y elegir la consola de cada una. */
@Composable
fun PanelCarpetas(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val lista = rememberLazyListState()
    LaunchedEffect(e.indice, e.consolaPara) { lista.mostrar(e.indice) }
    Box(Modifier.fillMaxSize().background(p.fondo2).sinCerrar()) {
        Column(Modifier.fillMaxSize().padding(start = esc.d(14), end = esc.d(14), top = esc.d(12), bottom = esc.d(10))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoDiptico(Icono.CARPETA, p.tinta, 22f, acento = Coral)
                Spacer(Modifier.width(esc.d(10)))
                Texto(
                    if (e.consolaPara >= 0) "¿De qué consola es?" else "Carpetas de juegos", 21f,
                    lineas = 1, modifier = Modifier.weight(1f),
                )
            }
            Detalle(
                if (e.consolaPara >= 0) e.carpetas.getOrNull(e.consolaPara)?.let { Diptico.nombreCarpeta(it) } ?: ""
                else "Agrega todas las que quieras: memoria interna, SD… A cambia la consola, Y la quita.",
                13.5f, lineas = 2,
            )
            Spacer(Modifier.height(esc.d(8)))
            LazyColumn(state = lista, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
                if (e.consolaPara >= 0) {
                    val opciones = listOf<Pair<String, cl.nikalbazu.diptico.data.Consola?>>("Reconocer sola (automático)" to null) + Diptico.consolasElegibles().map { it.bonito to it }
                    itemsIndexed(opciones) { i, (nombre, c) ->
                        val activo = i == e.indice
                        Row(
                            Modifier.fillMaxWidth().height(esc.d(48)).clip(RoundedCornerShape(esc.d(14))).background(if (activo) Uva else p.superficie.copy(alpha = 0.75f))
                                .clickable { Diptico.elegirIndice(i) }.padding(horizontal = esc.d(12)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconoConsola(c, 26f, p.superficie)
                            Spacer(Modifier.width(esc.d(10)))
                            Texto(nombre, 15f, color = if (activo) SobreUva else p.tinta, lineas = 1)
                        }
                    }
                } else {
                    itemsIndexed(e.carpetas) { i, carpeta ->
                        val activo = i == e.indice
                        val c = carpeta.consola?.let { Consolas.porId(it) }
                        Row(
                            Modifier.fillMaxWidth().height(esc.d(58)).clip(RoundedCornerShape(esc.d(16))).background(if (activo) Uva else p.superficie.copy(alpha = 0.75f))
                                .clickable { Diptico.elegirIndice(i) }.padding(horizontal = esc.d(12)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconoDiptico(Icono.CARPETA, if (activo) SobreUva else p.tinta, 24f, acento = if (activo) SobreUva else Coral)
                            Spacer(Modifier.width(esc.d(12)))
                            Column(Modifier.weight(1f)) {
                                Texto(Diptico.nombreCarpeta(carpeta), 15.5f, color = if (activo) SobreUva else p.tinta, lineas = 1)
                                Texto(c?.bonito ?: "Consola automática", 12.5f, color = if (activo) SobreUva.copy(alpha = 0.85f) else p.tenue, familia = Nunito, peso = FontWeight.Bold, lineas = 1)
                            }
                            Box(Modifier.size(esc.d(30)).clip(CircleShape).clickable { Diptico.actualizar { it.copy(indice = i) }; Diptico.quitarCarpeta() }, contentAlignment = Alignment.Center) {
                                IconoDiptico(Icono.BORRAR, if (activo) SobreUva else p.tenue, 18f)
                            }
                        }
                    }
                    item {
                        val activo = e.indice == e.carpetas.size
                        Row(
                            Modifier.fillMaxWidth().height(esc.d(52)).clip(RoundedCornerShape(esc.d(16)))
                                .background(if (activo) Uva else Color.Transparent)
                                .border(esc.d(2), if (activo) Uva else p.linea, RoundedCornerShape(esc.d(16)))
                                .clickable { Diptico.elegirIndice(e.carpetas.size) }.padding(horizontal = esc.d(12)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Texto("+", 22f, color = if (activo) SobreUva else Coral)
                            Spacer(Modifier.width(esc.d(12)))
                            Texto("Agregar carpeta", 15.5f, color = if (activo) SobreUva else p.tinta)
                        }
                    }
                }
            }
            Spacer(Modifier.height(esc.d(6)))
            Pistas("A" to if (e.consolaPara >= 0) "Elegir" else "Consola", "Y" to "Quitar", "B" to "Volver")
        }
    }
}

