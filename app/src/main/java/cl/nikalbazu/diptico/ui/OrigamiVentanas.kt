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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.testTag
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

// ———————————————————————————— Abriendo un juego ————————————————————————————

/**
 * La pantalla de carga de Origami: el escenario de papel del juego entra, el título se escribe encima y una línea naranja
 * se pliega de izquierda a derecha. Al final todo se funde a negro (justo cuando se abre el emulador).
 */
@Composable
fun CargaOrigami(e: Estado, miPantalla: Int, unica: Boolean) {
    val carga = e.extra.carga ?: return
    val j = androidx.compose.runtime.remember(carga.clave) { e.juegosPorClave[carga.clave] } ?: return
    val principal = unica || miPantalla == carga.displayId
    val t = androidx.compose.runtime.remember(carga.inicio) { Animatable(0f) }
    LaunchedEffect(carga.inicio) {
        val ya = (System.currentTimeMillis() - carga.inicio).coerceIn(0L, CARGA_MS)
        t.snapTo(ya.toFloat() / CARGA_MS)
        t.animateTo(1f, tween((CARGA_MS - ya).toInt().coerceAtLeast(1), easing = LinearEasing))
    }
    fun tramo(v: Float, a: Float, b: Float) = ((v - a) / (b - a)).coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize().background(OrigamiColor.grafito).sinCerrar()) {
        val v = t.value
        LienzoBoceto(1920f, 1080f) {
            val esc = LocalEscala.current
            val alto = LocalAltoLienzo.current
            if (principal) {
                val p = paletaOrigami(j)
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = tramo(v, 0f, .2f); val s = 1.06f - .06f * tramo(v, 0f, .6f); scaleX = s; scaleY = s }) {
                    EscenaOrigami(j, p, Modifier.fillMaxSize(), figuraX = .66f, figuraAncho = .46f)
                    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.horizontalGradient(
                        0f to Color(0xE6111416), .55f to Color(0x66111416), 1f to Color.Transparent)))
                    GranoOrigami(Modifier.fillMaxSize())
                }
                Column(Modifier.offset(esc.d(150), esc.d(alto * .32f)).width(esc.d(980)).graphicsLayer {
                    alpha = tramo(v, .12f, .3f); translationX = (1f - tramo(v, .12f, .34f)) * -40f * esc.factor * density
                }) {
                    RotuloOrigami("Abriendo")
                    OTItalica(j.titulo.uppercase(), if (j.titulo.length > 22) 76f else 96f, lineas = 2, sombra = Color(0x66000000), modifier = Modifier.padding(top = esc.d(22)))
                    val c = Consolas.porId(j.consolaId)
                    OT(listOfNotNull(c?.bonito, Origami.emuladorDe(e, j)?.let { "con $it" }).joinToString(" · "), 28f, color = Color(0xFFD6CCBD), fam = "mono",
                        traducir = false, modifier = Modifier.padding(top = esc.d(22)))
                    // La línea que se pliega: cuatro tramos de papel que se van abriendo.
                    Row(Modifier.padding(top = esc.d(46)), horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
                        repeat(4) { k ->
                            val f = tramo(v, .2f + k * .14f, .34f + k * .14f)
                            Box(Modifier.size(esc.d(150), esc.d(10)).graphicsLayer { scaleX = f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, .5f) }
                                .background(if (k % 2 == 0) OrigamiColor.naranja else OrigamiColor.porcelana))
                        }
                    }
                }
                MarcaOrigami(Modifier.offset(esc.d(50), esc.d(28)))
            } else {
                // La otra pantalla: solo la marca, quieta, mientras se abre el juego.
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    MarcaOrigami()
                    OT(j.titulo, 30f, color = Color(0xFFD6CCBD), traducir = false, modifier = Modifier.padding(top = esc.d(24)))
                }
            }
        }
        // Fundido a negro al final.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = tramo(v, .82f, 1f) }.background(Color.Black))
    }
}

// ———————————————————————————— ¿Dónde quedaste? ————————————————————————————

/** Al terminar de jugar: cuatro hojas grandes para dejar anotado dónde quedaste (o pasar de largo). */
@Composable
fun QuedasteOrigami(e: Estado) {
    val j = e.seleccionado ?: return
    val d = e.datos[j.clave]
    val tieneVoz = j.clave in e.notasVoz
    val mapa = e.mapas[j.clave]
    val grab = e.grabando > 0L
    Box(Modifier.fillMaxSize().background(Color(0x99101113)).clickable(interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource(), indication = null) { Diptico.cerrarQuedaste() }) {
        LienzoBoceto(1400f, 1080f) {
            val esc = LocalEscala.current
            Column(
                Modifier.align(Alignment.Center).width(esc.d(1180))
                    .graphicsLayer { shadowElevation = 40f * esc.factor * density; shape = formaHoja(.008f); clip = true }
                    .background(OrigamiColor.porcelana).sinCerrar().padding(horizontal = esc.d(56), vertical = esc.d(48)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(esc.d(96), esc.d(124)).graphicsLayer { shape = formaHoja(.03f); clip = true }) { CaratulaOrigami(j, Modifier.fillMaxSize()) }
                    Column(Modifier.padding(start = esc.d(30)).weight(1f)) {
                        RotuloOrigami(if (e.quedastePregunta) "Terminaste de jugar" else "Tu próximo paso", px = 18f, color = TintaSuave)
                        OTItalica("¿DÓNDE QUEDASTE?", 60f, color = OrigamiColor.tinta, modifier = Modifier.padding(top = esc.d(8)))
                        OT(j.titulo, 24f, color = TintaSuave, fam = "mono", traducir = false, modifier = Modifier.padding(top = esc.d(6)))
                    }
                }
                if (!d?.paso.isNullOrBlank()) Row(Modifier.padding(top = esc.d(22)).fillMaxWidth().background(Superficie).padding(horizontal = esc.d(20), vertical = esc.d(14))) {
                    OT("Antes anotaste:", 22f, color = TintaSuave, fam = "texto")
                    OT(d?.paso.orEmpty(), 22f, color = OrigamiColor.tinta, peso = FontWeight.Bold, fam = "texto", traducir = false, modifier = Modifier.padding(start = esc.d(10)))
                }
                Row(Modifier.padding(top = esc.d(28)), horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
                    val formas = listOf(
                        Triple("M26 5l5 5-15 15-6 1 1-6z", "Escribir", "Una nota corta"),
                        Triple("M18 4a5 5 0 0 1 5 5v8a5 5 0 0 1-10 0V9a5 5 0 0 1 5-5zM9 16a9 9 0 0 0 18 0M18 25v6", if (grab) "Grabando" else "Nota de voz",
                            if (grab) "A para terminar" else if (tieneVoz) "Reemplaza la anterior" else "Hasta 1 minuto"),
                        Triple("M18 32s-10-9-10-17a10 10 0 0 1 20 0c0 8-10 17-10 17zM18 18a3 3 0 1 0 0-6 3 3 0 0 0 0 6z", "En el mapa", if (mapa != null) "Mover el pin" else "Elige la imagen"),
                        Triple("M8 18h20M20 10l8 8-8 8", "Pasar de largo", "Ahora no"),
                    )
                    formas.forEachIndexed { i, (ic, t, s) ->
                        val foco = e.quedasteSel == i
                        Column(
                            Modifier.weight(1f).height(esc.d(220))
                                .graphicsLayer { translationY = if (foco) -6f * esc.factor * density else 0f; shadowElevation = (if (foco) 14f else 4f) * esc.factor * density; shape = formaHoja(.02f); clip = true }
                                .background(if (foco) OrigamiColor.naranja else if (i == 1 && grab) Color(0xFFE5484D) else Superficie)
                                .clickable { Diptico.elegirQuedaste(i) }.padding(esc.d(24)),
                        ) {
                            IconoOrigami(ic, 50f, if (foco) Color(0xFF1A0F08) else OrigamiColor.tinta)
                            Spacer(Modifier.weight(1f))
                            OT(t, 30f, color = if (foco) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold)
                            OT(s, 19f, color = if (foco) Color(0xFF2A160A) else TintaSuave, fam = "mono", lineas = 2, modifier = Modifier.padding(top = esc.d(6)))
                        }
                    }
                }
                GuiaHoja(listOfNotNull("← →" to "Elegir", "A" to "Usar", if (tieneVoz) "Y" to "Escuchar" else null,
                    if (e.quedastePregunta) "X" to "No preguntar más" else null, "B" to "Cerrar"), Modifier.padding(top = esc.d(30)).align(Alignment.End))
            }
        }
    }
}

// ———————————————————————————— Tus apps ————————————————————————————

/** Las apps de la consola en una hoja: pestañas (Todas, Fijadas, Juegos) y una grilla de íconos grandes. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppsOrigami(e: Estado) {
    val apps = remember(e.appsTodas, e.appsFijadas, e.appsPestana, e.ordenApps) { Diptico.appsVisibles(e) }
    Box(Modifier.fillMaxSize()) {
        LienzoBoceto(HOJA_ANCHO, HOJA_ALTO, Modifier.sinCerrar()) {
            val esc = LocalEscala.current
            Column(Modifier.fillMaxSize().padding(horizontal = esc.d(56), vertical = esc.d(44))) {
                CabeceraHoja("Apps de la consola", "Tus apps") {
                    Column(horizontalAlignment = Alignment.End) {
                        OT(if (e.cargandoTodas) "…" else "${e.appsTodas.size}", 64f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false)
                        OT("${e.appsFijadas.size} FIJADAS", 17f, color = TintaSuave, fam = "mono", espaciado = 3f)
                    }
                }
                Row(Modifier.padding(top = esc.d(24)), horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
                    Diptico.PESTANAS_APPS.forEachIndexed { i, t -> PastillaHoja(t, i == e.appsPestana) { Diptico.elegirPestanaApps(i) } }
                }
                Box(Modifier.padding(top = esc.d(22)).fillMaxWidth().height(esc.d(2)).background(Linea))
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = esc.d(20))) {
                    val anchoU = maxWidth.value / esc.factor
                    val cols = (anchoU / 190f).toInt().coerceIn(4, 10)
                    SideEffect { Teclas.columnasApps = cols }
                    val grilla = rememberLazyGridState()
                    LaunchedEffect(e.indice, e.appsPestana) { if (apps.isNotEmpty()) grilla.mostrar(e.indice) }
                    if (apps.isEmpty()) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        OTItalica(if (e.cargandoTodas) "BUSCANDO TUS APPS" else "NADA POR AQUÍ", 44f, color = OrigamiColor.tinta)
                        OT(if (e.appsPestana == 1) "Fija tus apps favoritas con Y y aparecen aquí." else if (e.cargandoTodas) "Un momento…" else "No hay apps en esta pestaña.",
                            24f, color = TintaSuave, fam = "texto", modifier = Modifier.padding(top = esc.d(10)))
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(cols), state = grilla, modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(esc.d(14)), verticalArrangement = Arrangement.spacedBy(esc.d(14)),
                    ) {
                        itemsIndexed(apps, key = { _, a -> a.paquete }) { i, a ->
                            val elegida = i == e.indice
                            Column(
                                Modifier.graphicsLayer { shape = formaHoja(.02f); clip = true }
                                    .background(if (elegida) OrigamiColor.naranja else Color.Transparent)
                                    .combinedClickable(onLongClick = { Diptico.actualizar { it.copy(indice = i) }; Diptico.abrirOpcionesApp(a.paquete) }) { Diptico.tocarApp(i) }
                                    .padding(vertical = esc.d(16), horizontal = esc.d(8)),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box {
                                    IconoApp(a.paquete, 92f)
                                    if (a.paquete in e.appsFijadas) Box(Modifier.align(Alignment.TopEnd).size(esc.d(24)).clip(CircleShape).background(OrigamiColor.tinta)
                                        .border(esc.d(3), OrigamiColor.porcelana, CircleShape))
                                }
                                OT(a.nombre, 20f, color = if (elegida) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = if (elegida) FontWeight.Bold else FontWeight.SemiBold,
                                    lineas = 2, traducir = false, modifier = Modifier.padding(top = esc.d(10)))
                            }
                        }
                    }
                }
                if (e.appsMoviendo != null) OT("Moviendo app · toca su lugar · A o B para terminar", 22f, color = OrigamiColor.tinta, fam = "texto",
                    modifier = Modifier.padding(top = esc.d(16)).clickable { Diptico.cerrarOpcionesApp() })
                else GuiaHoja(listOf("A" to "Abrir", "X" to "Opciones", "Y" to "Fijar", "B" to "Cerrar"), Modifier.padding(top = esc.d(18)).align(Alignment.End))
            }
        }
        if (e.appsMenu != null) MenuApp(e)
    }
}

// ———————————————————————————— Retoma (prendiste la consola en medio de un juego) ————————————————————————————

/** En la pantalla libre: el escenario de papel del juego, cuánto llevas y tu próximo paso. Tocar vuelve al juego. */
@Composable
fun ContinuacionOrigami(e: Estado) {
    val s = e.sesion ?: return
    val j = e.juegos.firstOrNull { it.clave == s.clave } ?: return
    val minutos = ((System.currentTimeMillis() - s.inicio) / 60_000).coerceAtLeast(0)
    val paso = e.datos[s.clave]?.paso.orEmpty()
    Box(Modifier.fillMaxSize().background(OrigamiColor.grafito).clickable(interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource(), indication = null) {
        Diptico.actualizar { it.copy(continuacion = 0L) }
    }) {
        LienzoBoceto(1920f, 1080f) {
            val esc = LocalEscala.current
            EscenaOrigami(j, paletaOrigami(j), Modifier.fillMaxSize(), figuraX = .66f, figuraAncho = .44f)
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.horizontalGradient(0f to Color(0xF0111416), .6f to Color(0x80111416), 1f to Color.Transparent)))
            GranoOrigami(Modifier.fillMaxSize())
            Column(Modifier.align(Alignment.CenterStart).padding(start = esc.d(150)).widthIn(max = esc.d(1000))) {
                RotuloOrigami("Retoma donde lo dejaste")
                OTItalica(j.titulo.uppercase(), if (j.titulo.length > 22) 76f else 92f, lineas = 2, sombra = Color(0x66000000), modifier = Modifier.padding(top = esc.d(20)))
                OT(if (minutos > 0) "Llevas $minutos min en esta partida" else "Recién empezaste esta partida", 28f, color = Color(0xFFD6CCBD), fam = "mono",
                    traducir = false, modifier = Modifier.padding(top = esc.d(18)))
                if (paso.isNotBlank()) Row(
                    Modifier.padding(top = esc.d(30)).graphicsLayer { shape = formaHoja(.02f); clip = true }.background(OrigamiColor.porcelana)
                        .padding(horizontal = esc.d(26), vertical = esc.d(18)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(esc.d(6), esc.d(36)).background(OrigamiColor.naranja))
                    Column(Modifier.padding(start = esc.d(18))) {
                        OT("TU PRÓXIMO PASO", 16f, color = TintaSuave, fam = "mono", espaciado = 2.5f)
                        OT(paso, 30f, color = OrigamiColor.tinta, peso = FontWeight.Bold, fam = "texto", lineas = 2, traducir = false, modifier = Modifier.padding(top = esc.d(4)))
                    }
                }
                OT("Toca para seguir jugando", 24f, color = Color(0xFFBFB5A7), fam = "texto", modifier = Modifier.padding(top = esc.d(34)))
            }
            MarcaOrigami(Modifier.offset(esc.d(50), esc.d(28)))
        }
    }
}

// ———————————————————————————— ¿Dónde lo abro? (mantener A) ————————————————————————————

/** Elegir en qué pantalla se abre un juego o una app: tres hojas grandes (arriba, abajo y más opciones). */
@Composable
fun DondeOrigami(e: Estado) {
    val d = e.donde ?: return
    val esJuego = d == "juego"
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val nombre = if (esJuego) e.seleccionado?.titulo ?: "" else e.apps.firstOrNull { it.paquete == d.removePrefix("app:") }?.nombre
        ?: cl.nikalbazu.diptico.emu.Lanzador.nombreApp(ctx, d.removePrefix("app:")) ?: ""
    Box(Modifier.fillMaxSize().background(Color(0x99101113)).clickable(interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource(), indication = null) { Diptico.cerrarDonde() }) {
        LienzoBoceto(1400f, 1080f) {
            val esc = LocalEscala.current
            Column(
                Modifier.align(Alignment.Center).width(esc.d(1160))
                    .graphicsLayer { shadowElevation = 40f * esc.factor * density; shape = formaHoja(.008f); clip = true }
                    .background(OrigamiColor.porcelana).sinCerrar().padding(horizontal = esc.d(56), vertical = esc.d(48)),
            ) {
                CabeceraHoja("¿Dónde lo abro?", nombre.ifBlank { "Tu juego" })
                Row(Modifier.padding(top = esc.d(30)), horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
                    val hojas = listOf(
                        Triple("M5 6h26v16H5zM12 28h12", "Arriba", "La pantalla grande, la de siempre para jugar."),
                        Triple("M8 8h20v20H8zM14 32h8", "Abajo", "Para apps, guías o videos mientras arriba sigues con otra cosa."),
                        Triple(if (esJuego) "M6 10h24M6 18h24M6 26h24" else "M18 4l4.3 8.9 9.7 1.3-7 6.8 1.7 9.6L18 26l-8.7 4.6 1.7-9.6-7-6.8 9.7-1.3z",
                            if (esJuego) "Más opciones" else "Fijar", if (esJuego) "Ficha, favoritos, emulador e imágenes." else "Las fijadas aparecen primero."),
                    )
                    hojas.forEachIndexed { i, (ic, t, s) ->
                        val foco = e.dondeSel == i
                        Column(
                            Modifier.weight(1f).height(esc.d(250))
                                .graphicsLayer { translationY = if (foco) -6f * esc.factor * density else 0f; shadowElevation = (if (foco) 14f else 4f) * esc.factor * density; shape = formaHoja(.02f); clip = true }
                                .background(if (foco) OrigamiColor.naranja else Superficie).clickable { Diptico.confirmarDonde(i) }.padding(esc.d(26)),
                        ) {
                            IconoOrigami(ic, 54f, if (foco) Color(0xFF1A0F08) else OrigamiColor.tinta)
                            Spacer(Modifier.weight(1f))
                            OT(t, 32f, color = if (foco) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold)
                            OT(s, 19f, color = if (foco) Color(0xFF2A160A) else TintaSuave, fam = "texto", lineas = 2, modifier = Modifier.padding(top = esc.d(6)))
                        }
                    }
                }
                Row(Modifier.padding(top = esc.d(28)).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (esJuego) Row(Modifier.clickable { Diptico.alternarRecordarDonde() }, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(esc.d(36)).background(if (e.dondeRecordar) OrigamiColor.naranja else Color.Transparent)
                            .border(esc.d(3), if (e.dondeRecordar) OrigamiColor.naranja else TintaSuave), contentAlignment = Alignment.Center) {
                            if (e.dondeRecordar) OT("✓", 24f, color = Color(0xFF1A0F08), peso = FontWeight.Bold, traducir = false)
                        }
                        OT("Recordar para este juego", 24f, color = OrigamiColor.tinta, fam = "texto", modifier = Modifier.padding(start = esc.d(14)))
                    }
                    Spacer(Modifier.weight(1f))
                    GuiaHoja(listOfNotNull("← →" to "Elegir", "A" to "Abrir", if (esJuego) "Y" to "Recordar" else null, "B" to "Cancelar"))
                }
            }
        }
    }
}

// ———————————————————————————— Partida en curso (una pantalla) ————————————————————————————

/** Volviste a Origami con un juego abierto (consola de una pantalla): volver al juego, tu paso y las herramientas. */
@Composable
fun PartidaOrigami(e: Estado) {
    val s = e.sesion ?: return
    val juego = e.juegosPorClave[s.clave]
    val c = juego?.let { Consolas.porId(it.consolaId) }
    var ahora by androidx.compose.runtime.remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { ahora = System.currentTimeMillis(); kotlinx.coroutines.delay(30_000) } }
    val hasta = if (e.extra.partidaPausa > 0L) e.extra.partidaPausa else ahora
    val min = ((hasta - s.inicio) / 60_000).toInt().coerceAtLeast(0)
    val sel = e.extra.partidaSel
    val paso = e.datos[s.clave]?.paso.orEmpty()
    LienzoBoceto(1920f, 1080f, Modifier.testTag("partida-en-curso"), fondo = OrigamiColor.grafito) {
        val esc = LocalEscala.current
        FondoOrigami(Modifier.fillMaxSize())
        MarcaOrigami(Modifier.offset(esc.d(50), esc.d(28)))
        Row(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(46), y = esc.d(20)), verticalAlignment = Alignment.CenterVertically) { EstadoSistemaOrigami() }
        Row(Modifier.offset(esc.d(56), esc.d(120)).width(esc.d(1808)).height(esc.d(800)), horizontalArrangement = Arrangement.spacedBy(esc.d(30))) {
            // Volver al juego: el escenario de papel en grande.
            Box(
                Modifier.weight(1.15f).fillMaxHeight()
                    .graphicsLayer { shadowElevation = 20f * esc.factor * density; shape = formaHoja(.01f); clip = true }
                    .then(if (sel == 0) Modifier.border(esc.d(6), OrigamiColor.naranja, formaHoja(.01f)) else Modifier)
                    .clickable { Diptico.volverAlJuegoUnica() }.testTag("partida-volver"),
            ) {
                if (juego != null) EscenaOrigami(juego, paletaOrigami(juego), Modifier.fillMaxSize(), figuraX = .7f, figuraAncho = .5f)
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(.3f to Color.Transparent, 1f to Color(0xEE111416))))
                Column(Modifier.align(Alignment.BottomStart).padding(esc.d(44))) {
                    RotuloOrigami("Partida en curso")
                    OTItalica((juego?.titulo ?: "Tu juego").uppercase(), 64f, lineas = 2, sombra = Color(0x66000000), modifier = Modifier.padding(top = esc.d(14)))
                    OT(listOfNotNull(c?.bonito, if (min > 0) "$min min jugando" else "recién empiezas").joinToString(" · "), 24f, color = Color(0xFFD6CCBD), fam = "mono",
                        traducir = false, modifier = Modifier.padding(top = esc.d(10)))
                    Row(
                        Modifier.padding(top = esc.d(26)).height(esc.d(70)).graphicsLayer { shape = androidx.compose.foundation.shape.CircleShape; clip = true }
                            .background(OrigamiColor.porcelana).padding(horizontal = esc.d(40)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconoOrigami("jugar", 28f, OrigamiColor.naranja)
                        OT("Volver al juego", 30f, color = OrigamiColor.naranja, peso = FontWeight.Bold, modifier = Modifier.padding(start = esc.d(16)))
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(esc.d(20))) {
                // Tu paso, en una hoja.
                Column(
                    Modifier.fillMaxWidth().graphicsLayer { shape = formaHoja(.01f); clip = true }.background(OrigamiColor.porcelana).padding(esc.d(30)),
                ) {
                    OT("TU PRÓXIMO PASO", 17f, color = TintaSuave, fam = "mono", espaciado = 2.5f)
                    OT(paso.ifBlank { "Aún no anotas dónde vas. Usa «Mi paso» para dejarlo escrito." }, 28f, color = OrigamiColor.tinta,
                        peso = if (paso.isBlank()) FontWeight.Medium else FontWeight.Bold, fam = "texto", lineas = 3, traducir = paso.isBlank(), modifier = Modifier.padding(top = esc.d(8)))
                }
                HERRAMIENTAS_PARTIDA.chunked(2).forEachIndexed { f, fila ->
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
                        fila.forEachIndexed { k, t ->
                            val i = 1 + f * 2 + k
                            val foco = sel == i
                            Box(
                                Modifier.weight(1f).fillMaxHeight()
                                    .graphicsLayer { translationY = if (foco) -5f * esc.factor * density else 0f; shadowElevation = (if (foco) 14f else 4f) * esc.factor * density; shape = formaHoja(.02f); clip = true }
                                    .background(if (foco) OrigamiColor.naranja else Superficie).clickable { Diptico.usarPartidaUnica(i) }.padding(esc.d(26)),
                            ) {
                                val ic = when (t) { "Mi paso" -> "M26 5l5 5-15 15-6 1 1-6z"; "Mapa" -> "M18 32s-10-9-10-17a10 10 0 0 1 20 0c0 8-10 17-10 17zM18 18a3 3 0 1 0 0-6 3 3 0 0 0 0 6z"
                                    "Guías y trucos" -> "M6 6h10a4 4 0 0 1 4 4v20a3 3 0 0 0-3-3H6zM30 6H20a4 4 0 0 0-4 4v20a3 3 0 0 1 3-3h11z"; else -> "ficha" }
                                IconoOrigami(ic, 46f, if (foco) Color(0xFF1A0F08) else OrigamiColor.tinta, Modifier.align(Alignment.TopStart))
                                OT(t, 30f, color = if (foco) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart))
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.align(Alignment.BottomStart).padding(start = esc.d(56), end = esc.d(46), bottom = esc.d(40)).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.height(esc.d(60)).graphicsLayer { shape = androidx.compose.foundation.shape.CircleShape; clip = true }.border(esc.d(2), Color(0x66F1E7D8), androidx.compose.foundation.shape.CircleShape)
                    .clickable { Diptico.terminarPartidaUnica() }.padding(horizontal = esc.d(32)).testTag("partida-terminar"),
                contentAlignment = Alignment.Center,
            ) { OT("Terminar partida", 24f, peso = FontWeight.SemiBold) }
            Spacer(Modifier.weight(1f))
            GuiaOrigami(listOf("A" to "Usar", "B" to "Volver al juego"))
        }
    }
}
