package cl.nikalbazu.diptico.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.remember
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*

/*
 * Las ventanas de siempre, rehechas para Origami: se dibujan sobre la hoja de papel (HojaOrigami) con un lienzo propio
 * de 1750 × 950 (la hoja ocupa 91 % × 88 % de una pantalla de 1920 × 1080), así los tamaños son los mismos en la Thor
 * arriba y en una pantalla. La lógica (teclas, filtros, resultados) es la de siempre: solo cambia el dibujo.
 */

internal const val HOJA_ANCHO = 1750f
internal const val HOJA_ALTO = 950f

private val TintaSuave = Color(0xFF6D6357)
private val Linea = Color(0x26221F1C)
private val Superficie = Color(0xFFE6DAC8)

/** Cabecera de una ventana de papel: rótulo con la rayita naranja y el título grande en cursiva. */
@Composable
internal fun CabeceraHoja(rotulo: String, titulo: String, modifier: Modifier = Modifier, derecha: @Composable () -> Unit = {}) {
    val esc = LocalEscala.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            RotuloOrigami(rotulo, px = 19f, color = TintaSuave)
            OTItalica(titulo.uppercase(), 64f, color = OrigamiColor.tinta, modifier = Modifier.padding(top = esc.d(10)))
        }
        derecha()
    }
}

/** Una pastilla de papel para filtros y órdenes: la elegida va en naranja. */
@Composable
internal fun PastillaHoja(texto: String, activa: Boolean, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Box(
        Modifier.height(esc.d(62)).clip(RoundedCornerShape(esc.d(31)))
            .background(if (activa) OrigamiColor.naranja else Superficie)
            .clickable { alTocar() }.padding(horizontal = esc.d(26)),
        contentAlignment = Alignment.Center,
    ) { OT(texto, 26f, color = if (activa) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = if (activa) FontWeight.Bold else FontWeight.Medium) }
}

/** La guía de botones dibujada sobre el papel (círculos de tinta con la letra clara). */
@Composable
internal fun GuiaHoja(botones: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(30))) {
        botones.forEach { (b, txt) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
                Box(
                    Modifier.height(esc.d(40)).then(if (b.length <= 1) Modifier.width(esc.d(40)) else Modifier)
                        .clip(RoundedCornerShape(esc.d(20))).background(OrigamiColor.tinta).padding(horizontal = esc.d(if (b.length <= 1) 0 else 14)),
                    contentAlignment = Alignment.Center,
                ) { OT(b, 19f, color = OrigamiColor.porcelana, peso = FontWeight.Bold, traducir = false) }
                OT(txt, 23f, color = OrigamiColor.tinta, peso = FontWeight.Medium)
            }
        }
    }
}

// ———————————————————————————— Buscar ————————————————————————————

/** Buscar en tu biblioteca: campo grande, filtros y orden en pastillas, y los resultados como carátulas. */
@Composable
fun BuscarOrigami(e: Estado) {
    LienzoBoceto(HOJA_ANCHO, HOJA_ALTO, Modifier.sinCerrar()) {
        val esc = LocalEscala.current
        val lista = e.visibles
        Column(Modifier.fillMaxSize().padding(horizontal = esc.d(56), vertical = esc.d(44))) {
            CabeceraHoja("Buscar", "Tu biblioteca") {
                Column(horizontalAlignment = Alignment.End) {
                    OT("${lista.size}", 64f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false)
                    OT(if (lista.size == 1) "JUEGO" else "JUEGOS", 17f, color = TintaSuave, fam = "mono", espaciado = 3f)
                }
            }
            // El campo: con el teclado de Origami se abre al tocarlo (o con X).
            Row(
                Modifier.padding(top = esc.d(24)).fillMaxWidth().height(esc.d(84))
                    .graphicsLayer { shape = formaHoja(.004f); clip = true }
                    .background(Superficie).border(esc.d(3), OrigamiColor.naranja, formaHoja(.004f))
                    .clickable { Diptico.abrirTexto("buscar_juego", e.busqueda) }
                    .padding(horizontal = esc.d(28)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconoOrigami("buscar", 38f, OrigamiColor.tinta)
                Spacer(Modifier.width(esc.d(20)))
                Box(Modifier.weight(1f)) {
                    if (e.busqueda.isEmpty()) OT("Toca aquí o aprieta X para escribir un nombre", 30f, color = TintaSuave, peso = FontWeight.Medium, fam = "texto")
                    else OT(e.busqueda, 34f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold, traducir = false)
                }
                if (e.busqueda.isNotEmpty()) Box(
                    Modifier.size(esc.d(52)).clip(CircleShape).background(Color(0x1A221F1C)).clickable { Diptico.cambiarBusqueda("") },
                    contentAlignment = Alignment.Center,
                ) { OT("×", 34f, color = OrigamiColor.tinta, traducir = false) }
            }
            // Mostrar (L1 R1) y orden (L2 R2).
            FilaPastillas("MOSTRAR", Diptico.FILTROS, e.filtro, { Diptico.nombreFiltro(it) }, Modifier.padding(top = esc.d(22))) { Diptico.elegirFiltro(it) }
            FilaPastillas("ORDEN", Diptico.ORDENES, e.orden, { Diptico.nombreOrden(it) }, Modifier.padding(top = esc.d(12))) { Diptico.elegirOrden(it) }
            Box(Modifier.padding(top = esc.d(22)).fillMaxWidth().height(esc.d(2)).background(Linea))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = esc.d(20))) {
                val anchoU = maxWidth.value / esc.factor
                val cols = (anchoU / 236f).toInt().coerceAtLeast(3)
                SideEffect { Teclas.columnasBuscar = cols }
                val estado = rememberLazyGridState()
                LaunchedEffect(e.indice) { if (lista.isNotEmpty()) estado.mostrar(e.indice) }
                if (lista.isEmpty()) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    OTItalica("NADA POR AQUÍ", 44f, color = OrigamiColor.tinta)
                    OT(if (e.busqueda.isNotBlank()) "Ningún juego se llama así. Prueba con otra palabra." else "No hay juegos con este filtro.", 24f,
                        color = TintaSuave, fam = "texto", modifier = Modifier.padding(top = esc.d(10)))
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols), state = estado, modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(esc.d(22)), verticalArrangement = Arrangement.spacedBy(esc.d(22)),
                ) {
                    itemsIndexed(lista, key = { _, j -> j.clave }) { i, j ->
                        CeldaBuscarO(j, i == e.indice) {
                            Diptico.actualizar { it.copy(indice = i) }
                            Diptico.aceptar()
                        }
                    }
                }
            }
            GuiaHoja(
                listOf("L1 R1" to "Mostrar", "L2 R2" to "Orden", "X" to "Escribir", "B" to if (e.filtro == "ocultos") "Salir de Ocultos" else "Cerrar"),
                Modifier.padding(top = esc.d(18)).align(Alignment.End),
            )
        }
    }
}

@Composable
private fun FilaPastillas(rotulo: String, opciones: List<String>, actual: String, nombre: (String) -> String, modifier: Modifier, alElegir: (String) -> Unit) {
    val esc = LocalEscala.current
    val fila = rememberLazyListState()
    LaunchedEffect(opciones, actual) { fila.mostrar(opciones.indexOf(actual).coerceAtLeast(0)) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OT(rotulo, 16f, color = TintaSuave, fam = "mono", espaciado = 3f, modifier = Modifier.width(esc.d(150)))
        LazyRow(state = fila, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
            items(opciones) { o -> PastillaHoja(nombre(o), o == actual) { alElegir(o) } }
        }
    }
}

/** Un resultado: la carátula con su consola y el nombre debajo. La elegida sube y lleva borde naranja. */
@Composable
private fun CeldaBuscarO(j: Juego, elegida: Boolean, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Column(Modifier.clickable { alTocar() }) {
        Box(
            Modifier.fillMaxWidth().height(esc.d(280))
                .graphicsLayer { translationY = if (elegida) -6f * esc.factor * density else 0f; shadowElevation = (if (elegida) 18f else 6f) * esc.factor * density; shape = formaHoja(.02f); clip = true }
                .then(if (elegida) Modifier.border(esc.d(5), OrigamiColor.naranja, formaHoja(.02f)) else Modifier),
        ) {
            CaratulaOrigami(j, Modifier.fillMaxSize())
            Consolas.porId(j.consolaId)?.let { c ->
                Box(Modifier.align(Alignment.TopStart).padding(esc.d(10)).clip(RoundedCornerShape(esc.d(6))).background(Color(0xCC111416))
                    .padding(horizontal = esc.d(10), vertical = esc.d(4))) { OT(c.nombre, 15f, color = OrigamiColor.porcelana, fam = "mono", traducir = false) }
            }
        }
        OT(j.titulo, 21f, color = OrigamiColor.tinta, peso = if (elegida) FontWeight.Bold else FontWeight.SemiBold, lineas = 2, traducir = false,
            modifier = Modifier.padding(top = esc.d(10)))
    }
}

// ———————————————————————————— Mi paso ————————————————————————————

/**
 * «Tu próximo paso» / «¿Dónde quedaste?»: una hoja con el juego y lo que vas escribiendo. En la Thor el teclado está
 * en la pantalla de abajo (donde van los pulgares) y esta hoja arriba; en una pantalla, el teclado ya muestra el texto.
 */
@Composable
fun PasoOrigami(e: Estado) {
    val j = e.seleccionado
    Box(Modifier.fillMaxSize().background(Color(0x8C101113)).clickable(interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource(), indication = null) { Diptico.cerrarPanel() }) {
        LienzoBoceto(1920f, 1080f) {
            val esc = LocalEscala.current
            Column(
                Modifier.align(Alignment.Center).width(esc.d(1360))
                    .graphicsLayer { shadowElevation = 40f * esc.factor * density; shape = formaHoja(.008f); clip = true }
                    .background(OrigamiColor.porcelana).sinCerrar().padding(horizontal = esc.d(64), vertical = esc.d(52)),
            ) {
                CabeceraHoja("Mi paso", if (e.pregunta) "¿Dónde quedaste?" else "Tu próximo paso")
                if (j != null) OT(j.titulo + (Consolas.porId(j.consolaId)?.let { " · ${it.bonito}" } ?: ""), 24f, color = TintaSuave, fam = "mono",
                    traducir = false, modifier = Modifier.padding(top = esc.d(10)))
                TextoEscrito(
                    e.borrador, "Ej: me falta la llave del jefe del templo", 36f, 150f,
                    Modifier.padding(top = esc.d(30)).fillMaxWidth()
                        .graphicsLayer { shape = formaHoja(.004f); clip = true }.background(Superficie)
                        .border(esc.d(3), OrigamiColor.naranja, formaHoja(.004f)).padding(esc.d(26)),
                    cursor = e.cursor, seleccion = Diptico.seleccion(e),
                )
                OT(if (e.conTeclado) "Escribe con el teclado de abajo. Start guarda." else "Toca el texto para escribir.", 22f, color = TintaSuave, fam = "texto",
                    modifier = Modifier.padding(top = esc.d(14)))
                Row(Modifier.padding(top = esc.d(30)).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
                    BotonHoja("Cancelar", false, Modifier.weight(1f)) { Diptico.cerrarPanel() }
                    BotonHoja("Guardar", true, Modifier.weight(1.4f)) { Diptico.guardarPaso() }
                }
            }
        }
    }
}

/** Botón ancho de papel (el principal en naranja). */
@Composable
internal fun BotonHoja(texto: String, principal: Boolean, modifier: Modifier = Modifier, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Box(
        modifier.height(esc.d(76)).graphicsLayer { shape = formaHoja(.01f); clip = true }
            .background(if (principal) OrigamiColor.naranja else Superficie).clickable { alTocar() },
        contentAlignment = Alignment.Center,
    ) { OT(texto, 28f, color = if (principal) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold) }
}

// ———————————————————————————— Preguntas (confirmar, reportes, avisos con botones) ————————————————————————————

/** La ventana de pregunta de siempre, en papel: título grande, texto legible y los dos botones (B no, A sí). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialogoOrigami(e: Estado) {
    val d = e.dialogo ?: return
    val acento = if (d.peligro) Color(0xFFD64545) else OrigamiColor.naranja
    val avance = remember(d.id) { Animatable(0f) }
    LaunchedEffect(e.dialogoMantener) {
        if (e.dialogoMantener > 0L) avance.animateTo(1f, tween(Diptico.MANTENER_MS.toInt(), easing = LinearEasing))
        else avance.animateTo(0f, tween(180))
    }
    Box(Modifier.fillMaxSize().background(Color(0x99101113)).sinCerrar()) {
        LienzoBoceto(1920f, 1080f) {
            val esc = LocalEscala.current
            val alto = LocalAltoLienzo.current
            Column(
                Modifier.align(Alignment.Center).width(esc.d(1240)).heightIn(max = esc.d(alto - 90f))
                    .graphicsLayer { shadowElevation = 40f * esc.factor * density; shape = formaHoja(.008f); clip = true }
                    .background(OrigamiColor.porcelana).padding(horizontal = esc.d(60), vertical = esc.d(48)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(esc.d(84)).clip(CircleShape).background(OrigamiColor.tinta), contentAlignment = Alignment.Center) {
                        IconoDiptico(d.icono, acento, 42f, acento = acento)
                    }
                    Column(Modifier.padding(start = esc.d(28)).weight(1f)) {
                        RotuloOrigami(if (d.peligro) "Ojo" else "Origami", px = 17f, color = TintaSuave)
                        OT(d.titulo, 42f, color = OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 2, modifier = Modifier.padding(top = esc.d(6)))
                    }
                }
                Column(Modifier.padding(top = esc.d(26)).weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    OT(d.texto, 27f, color = Color(0xFF3A342E), fam = "texto", peso = FontWeight.Medium, lineas = d.lineasTexto + 2, interlineado = 38f)
                    d.qr?.let { qr ->
                        Row(Modifier.padding(top = esc.d(20)).fillMaxWidth().background(Superficie).padding(esc.d(20)), verticalAlignment = Alignment.CenterVertically) {
                            CodigoQR(qr, 160f)
                            OT(qr.removePrefix("http://"), 26f, color = OrigamiColor.tinta, fam = "mono", lineas = 2, traducir = false, modifier = Modifier.padding(start = esc.d(24)).weight(1f))
                        }
                    }
                    if (d.lineas.isNotEmpty()) Column(Modifier.padding(top = esc.d(20)).fillMaxWidth().background(Superficie).padding(esc.d(20)),
                        verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
                        d.lineas.take(7).forEach { OT("·  $it", 22f, color = OrigamiColor.tinta, fam = "texto", traducir = false) }
                        if (d.lineas.size > 7) OT("…y ${d.lineas.size - 7} más", 22f, color = TintaSuave, fam = "texto")
                    }
                }
                Row(Modifier.padding(top = esc.d(34)).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
                    Box(
                        Modifier.weight(1f).height(esc.d(80)).graphicsLayer { shape = formaHoja(.01f); clip = true }.background(Superficie)
                            .combinedClickable(onClick = { Diptico.responderDialogo(false) }),
                        contentAlignment = Alignment.Center,
                    ) { OT("B · ${d.no}", 28f, color = OrigamiColor.tinta, peso = FontWeight.Bold) }
                    Box(
                        Modifier.weight(1.4f).height(esc.d(80)).graphicsLayer { shape = formaHoja(.01f); clip = true }
                            .background(if (d.mantener) acento.copy(alpha = .35f) else acento)
                            .combinedClickable(onClick = { if (!d.mantener) Diptico.responderDialogo(true) }, onLongClick = { if (d.mantener) Diptico.responderDialogo(true) }),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (d.mantener) Box(Modifier.fillMaxHeight().fillMaxWidth(avance.value).background(acento))
                        OT(if (d.mantener) "Mantén A · ${d.si}" else "A · ${d.si}", 28f, color = Color(0xFF1A0F08), peso = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }
    }
}

/** El aviso corto de abajo («Guardado», «Agregado a favoritos»…), como una tira de papel con la rayita naranja. */
@Composable
fun AvisoOrigami(texto: String?, modifier: Modifier, abajo: Float) {
    val esc = LocalEscala.current
    AnimatedVisibility(texto != null, modifier.padding(bottom = esc.d(abajo)), enter = fadeIn() + slideInVertically { it }, exit = fadeOut() + slideOutVertically { it }) {
        Row(
            Modifier.padding(horizontal = esc.d(20))
                .graphicsLayer { shadowElevation = 12f * esc.factor * density; shape = formaHoja(.02f); clip = true }
                .background(OrigamiColor.porcelana).padding(horizontal = esc.d(16), vertical = esc.d(11)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(esc.d(4), esc.d(22)).background(OrigamiColor.naranja))
            Spacer(Modifier.width(esc.d(12)))
            OT(texto ?: "", 16f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold, fam = "texto", lineas = 3)
        }
    }
}
