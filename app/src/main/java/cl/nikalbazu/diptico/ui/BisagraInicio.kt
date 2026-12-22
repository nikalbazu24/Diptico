package cl.nikalbazu.diptico.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*

/*
 * Bisagra · la biblioteca (arriba y abajo) y las consolas.
 * Las medidas son píxeles del boceto a tamaño real (1920×1080 arriba, 1240×1080 abajo): el lienzo las escala.
 */

/** El lienzo de Bisagra: colores teñidos, efecto del tema atrás y adelante, y las piezas encima. */
@Composable
internal fun MarcoBis(e: Estado, ancho: Float, color: Color?, arriba: Boolean, fondo: @Composable BoxScope.(GeoBis) -> Unit, conEfecto: Boolean = true, union: Float? = null, encima: @Composable BoxScope.(GeoBis) -> Unit) {
    // «Universo» le presta al tema el color del juego: aquí se parte de los colores propios del tema, y el juego
    // tiñe después según «Bisagra con el color del juego».
    val base = remember(Estilo.tema, e.oscuro) {
        val propio = Diptico.temaPorId(e, Estilo.tema.id)
        evolucionaBis(if (propio != null) Estilo.tema.copy(acento = propio.acento, acento2 = propio.acento2) else Estilo.tema, e.oscuro)
    }
    val meta = remember(base, color, e.extra.bisColor) { tinteBis(base, color, Estilo.tema.id, e.extra.bisColor) }
    val ms = duracionMovimiento(260)
    val f by animateColorAsState(meta.fondo, tween(ms), label = "bis-f")
    val f2 by animateColorAsState(meta.fondo2, tween(ms), label = "bis-f2")
    val s by animateColorAsState(meta.sup, tween(ms), label = "bis-s")
    val b = meta.copy(fondo = f, fondo2 = f2, sup = s)
    val geo = remember { GeoBis() }
    val efecto = remember(Estilo.tema) { efectoBis(Estilo.tema) }
    val con = conEfecto && Estilo.decoraciones && efecto != null
    LecturasBis(if (con) efecto else null)
    LienzoBoceto(ancho, 1080f) {
        CompositionLocalProvider(LocalBis provides b, LocalColeccion provides coleccionBis(b)) {
            val esc = LocalEscala.current
            geo.escala = with(LocalDensity.current) { esc.d(1f).toPx() }
            Box(Modifier.fillMaxSize().onGloballyPositioned { geo.raiz = it }.pantallaVerde(con && efecto == "lcd").background(b.fondo)) {
                if (union != null) {
                    // Una pantalla: el arte y el paisaje del tema viven sobre la bisagra; debajo cuelgan los lomos.
                    val paisaje = maxOf(union, altoLienzo() * UNION_UNA)
                    Box(Modifier.fillMaxWidth().height(esc.d(union)).clipToBounds()) {
                        Box(Modifier.wrapContentHeight(Alignment.Top, unbounded = true).fillMaxWidth().height(esc.d(altoLienzo())).filtroBis(if (con) efecto else null)) { fondo(geo) }
                        Box(Modifier.wrapContentHeight(Alignment.Top, unbounded = true).fillMaxWidth().height(esc.d(paisaje))) {
                            if (con) EfectoBis(efecto!!, geo, true, adelante = false, union = paisaje) else if (conEfecto) FondoTemaCV()
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize().filtroBis(if (con) efecto else null)) { fondo(geo) }
                    if (con) EfectoBis(efecto!!, geo, arriba, adelante = false) else if (conEfecto) FondoTemaCV()
                }
                encima(geo)
            }
        }
    }
}

/** Los mismos colores, para las piezas de siempre que se reutilizan (vistas de carpetas, carrete, dock). */
private fun coleccionBis(b: ColorBis) = ColoresColeccion(
    b.fondo, b.fondo2, b.barra, b.sup, b.texto.copy(alpha = .16f), b.texto, b.tenue, b.tenue, b.acento, b.enAcento, b.acento, 1f,
)

/** La línea de la bisagra: dónde vas (o cuánto llevas). */
@Composable
internal fun BoxScope.FiloBis(desde: Float, ancho: Float, arriba: Boolean, y: Float? = null) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val x by animateFloatAsState(desde.coerceIn(0f, 1f), tween(160), label = "filo-x")
    val w by animateFloatAsState(ancho.coerceIn(0f, 1f), tween(160), label = "filo-w")
    val propio = efectoBis(Estilo.tema) in EFECTOS_NUEVOS && Estilo.decoraciones
    androidx.compose.foundation.Canvas(Modifier.align(if (arriba && y == null) Alignment.BottomCenter else Alignment.TopCenter).offset(y = esc.d(y ?: 0f)).fillMaxWidth().height(esc.d(14))) {
        drawRect(b.sup)
        val x0 = size.width * x; val lw = size.width * w
        if (propio) drawRect(Brush.horizontalGradient(listOf(b.acento, b.oro), x0, x0 + lw.coerceAtLeast(1f)), androidx.compose.ui.geometry.Offset(x0, 0f), androidx.compose.ui.geometry.Size(lw, size.height))
        else ARCO_BIS.forEachIndexed { i, k -> drawRect(k, androidx.compose.ui.geometry.Offset(x0 + lw * i / 4f, 0f), androidx.compose.ui.geometry.Size(lw / 4f + 1f, size.height)) }
    }
}

/** La pestaña de arriba a la izquierda: tu foto, la hora, la fecha, la batería y tus logros. */
@Composable
internal fun BoxScope.PestanaYoBis(e: Estado, geo: GeoBis, chica: Boolean = false) {
    val z = if (chica) .78f else 1f
    val esc = LocalEscala.current
    val b = LocalBis.current
    val hora = rememberHora()
    val bateria = rememberBateria()
    val cargando = rememberCargando()
    val pantalla = pantallaActual()
    val fecha = remember(hora) {
        java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", java.util.Locale("es"))).replaceFirstChar { it.uppercase() }
    }
    Row(
        Modifier.align(Alignment.TopStart).height(esc.d(148 * z)).clip(formaD(120f * z, false)).background(b.hoja)
            .geoBis(geo, "yo", cuelga = true, radio = radioRealBis(120f * z)).padding(start = esc.d(48), end = esc.d(70)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(28 * z)),
    ) {
        Box(Modifier.anclaRecorrido("perfil")) { BotonPerfil(104f * z) }
        Column(Modifier.clickable { Diptico.alternarReloj() }.testTag("hora-bateria-cv")) {
            TituloBis(hora, 54f * z)
            TX(fecha, if (chica) 25f else 27f, color = b.tenue)
        }
        if (bateria in 0..100) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
            PilaDibujo(bateria, 34f, cargando)
            TX("$bateria %", 32f, peso = FontWeight.Bold, traducir = false)
        }
        Row(Modifier.height(esc.d(74)).clip(formaD(30f, false)).background(b.oro).clickable(onClickLabel = "Tus logros") { Diptico.abrirPerfil(pantalla, .2f, .07f); Diptico.irSeccionPerfil(1) }
            .padding(horizontal = esc.d(22)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
            IconoBis(IcoBis.COPA, 44f, b.enOro, b.oro)
            val n = remember(e.datos, e.juegos) { runCatching { Diptico.logrosDippoGanados() }.getOrDefault(0) }
            TX("$n", 34f, color = b.enOro, peso = FontWeight.ExtraBold, traducir = false)
        }
    }
}

/** Arriba a la derecha: lo que no tiene botón en el mando (tus widgets y volver a leer la carpeta). */
@Composable
internal fun BoxScope.HerramientasBis(e: Estado, conRecargar: Boolean) {
    val esc = LocalEscala.current
    Row(Modifier.align(Alignment.TopEnd).padding(end = esc.d(28), top = esc.d(18)), horizontalArrangement = Arrangement.spacedBy(esc.d(12)), verticalAlignment = Alignment.CenterVertically) {
        if (conRecargar) BotonRecargarJuegos(e, 58f)
        Box(Modifier.anclaRecorrido("widgets")) { BotonBarraBis(IcoBis.WIDGETS, "Widgets", 66f) { Diptico.fijarInicio("widgets") } }
    }
}

/**
 * La hoja que se apoya en la bisagra. El fondo va debajo del efecto del tema y la letra encima: la nieve se posa
 * en su borde, pero nunca tapa lo que se lee.
 */
@Composable
internal fun BoxScope.HojaBis(ancho: Float, radio: Float, geo: GeoBis, base: Float = 14f, chica: Boolean = false, efecto: @Composable () -> Unit, contenido: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val d = LocalDensity.current
    var alto by remember { mutableStateOf(0.dp) }
    Box(Modifier.align(Alignment.BottomStart).padding(bottom = esc.d(base)).size(esc.d(ancho), alto).clip(formaD(radio, true)).background(b.hoja)
        .geoBis(geo, "hoja", cuelga = false, radio = radioRealBis(radio)))
    efecto()
    Column(Modifier.align(Alignment.BottomStart).padding(bottom = esc.d(base)).width(esc.d(ancho)).onSizeChanged { alto = with(d) { it.height.toDp() } }
        .padding(start = esc.d(if (chica) MARGEN else 72f), end = esc.d(96), top = esc.d(if (chica) 32 else 48), bottom = esc.d(if (chica) 28 else 44)), content = contenido)
}

private val LENTO = FastOutSlowInEasing

/** La portada de arriba: Bisagra o el diseño de siempre, según el interruptor. */
@Composable
fun PortadaArriba(e: Estado) {
    if (bisagraActiva(e)) { if (e.enSistemas) BisagraConsolasArriba(e) else BisagraArriba(e) }
    else if (e.enSistemas) CarpetasArribaCV(e) else ColeccionArriba(e)
}

// ———————————————————————————— biblioteca, arriba ————————————————————————————

@Composable
fun BisagraArriba(e: Estado) {
    val j = e.seleccionado
    val c = j?.let { Consolas.porId(it.consolaId) }
    val color = rememberColorJuego(j, c)
    val girada = e.extra.cajaGirada && j != null
    VientoBis(e.indiceSel)
    MarcoBis(e, 1920f, color, arriba = true, fondo = {
        if (j != null) androidx.compose.animation.Crossfade(j.clave, animationSpec = tween(duracionMovimiento(320)), label = "arte") { clave ->
            val jj = e.visibles.firstOrNull { it.clave == clave } ?: j
            Box(Modifier.fillMaxSize().background(plenoBis(Consolas.porId(jj.consolaId)?.color ?: color))) {
                if (jj.arte != null || jj.portada != null) ArteJuego(jj, preferirArte = true, maxLado = 1280, modifier = Modifier.fillMaxSize())
            }
        }
    }) { geo ->
        val esc = LocalEscala.current
        val b = LocalBis.current
        val w = anchoLienzo(); val h = altoLienzo()
        val t by animateFloatAsState(if (girada) 1f else 0f, tween(duracionMovimiento(620), easing = LENTO), label = "girada")
        if (j != null) {
            // La caja, centrada en el costado derecho; al darse vuelta crece y se corre al centro.
            val lado = minOf(h * (.76f + .06f * t), w * .44f)
            val cx = w * (.795f - .015f * t); val cy = h * .5f
            Box(Modifier.offset(esc.d(cx - lado / 2f), esc.d(cy - lado / 2f)).size(esc.d(lado))) { CajaFlotanteCV(e, j, girada) }
        }
        PestanaYoBis(e, geo)
        val efecto: @Composable () -> Unit = { CapaDelanteBis(geo, true) }
        HojaBis(minOf(w * .59f, 1240f), 190f, geo, efecto = efecto) {
            if (j == null) {
                TituloBis("Aún no hay juegos aquí", 76f, traducir = true)
                TX("Elige tu carpeta de juegos en Ajustes › Biblioteca.", 32f, Modifier.padding(top = esc.d(16)), color = b.tenue)
                return@HojaBis
            }
            val d = e.datos[j.clave]
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(28)), verticalAlignment = Alignment.CenterVertically) {
                TX(c?.bonito ?: "", 31f, Modifier.clickable { Diptico.volverASistemas() }, color = b.oro, peso = FontWeight.Bold, traducir = false)
                if ((d?.ultimo ?: 0L) > 1) TX(haceCuanto(d!!.ultimo), 31f)
                avanceBis(e, j)?.let { TX("Vas en el $it %", 31f) }
                if (d?.favorito == true) TX("♥ Favorito", 31f)
            }
            Spacer(Modifier.height(esc.d(14)))
            val logo = rememberImagen(j.logo, 900)
            if (logo != null) Image(logo, j.titulo, contentScale = ContentScale.Fit, alignment = Alignment.CenterStart, modifier = Modifier.heightIn(max = esc.d(190)).fillMaxWidth(.82f))
            else TituloAjustado(j.titulo, 124f, 50f, 2, Modifier.fillMaxWidth())
            d?.paso?.takeIf { it.isNotBlank() && !girada }?.let {
                TX("Tu próximo paso: $it", 30f, Modifier.padding(top = esc.d(14)).clickable { Diptico.abrirPaso() }, color = b.tenue, traducir = false)
            }
            Row(Modifier.fillMaxWidth().padding(top = esc.d(30)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(34))) {
                if (girada) {
                    PistaBis("X", "Ver la ficha completa"); PistaBis("R3", "Volver a girar"); PistaBis("B", "Volver")
                } else {
                    BotonBis("A", if ((d?.tiempo ?: 0L) > 0) "Continuar" else "Jugar") { Diptico.jugar() }
                    PistaBis("X", "Ficha") { Diptico.girarCaja(true) }
                    PistaBis("Y", "Opciones") { Diptico.abrirRapido() }
                    Spacer(Modifier.weight(1f))
                    TX(if ((d?.tiempo ?: 0L) > 0) formatoTiempo(d!!.tiempo) else "Sin jugar", 30f, color = b.tenue)
                }
            }
        }
        HerramientasBis(e, conRecargar = true)
        FiloBis(0f, (j?.let { avanceBis(e, it) } ?: 0) / 100f, arriba = true)
    }
}

/** Cuánto llevas del juego (0–100), si se sabe cuánto dura. */
internal fun avanceBis(e: Estado, j: Juego): Int? {
    val d = e.extra.duraciones[j.clave]?.takeIf { it.tiene && it.principal > 0f } ?: return null
    val jugado = (e.datos[j.clave]?.tiempo ?: 0L) / 3600f
    return ((jugado / d.principal) * 100).toInt().coerceIn(0, 100).takeIf { it > 0 }
}

// ———————————————————————————— biblioteca, abajo ————————————————————————————

internal const val MARGEN = 56f

/** Alto que queda para los lomos entre la unión y la fila de consolas. */
internal fun altoLomos(alto: Float) = alto - ALTO_BARRA - 24f - 96f - 24f - 14f

/** Las medidas de una fila de lomos: cuáles se ven y dónde va cada uno. La introducción usa las mismas para llegar justo. */
internal class MedidasLomos(val abierto: Float, val canto: Float, val hueco: Float, val n: Int, val primero: Int, val sel: Int, val total: Int, private val alto: (Int) -> Float) {
    val visibles get() = primero..(primero + n).coerceAtMost(total - 1)
    fun lugar(i: Int) = LugarLomo((i - primero) * (canto + hueco) + if (i > sel) abierto - canto else 0f, if (i == sel) abierto else canto, alto(kotlin.math.abs(i - sel)), i == sel)
}
internal fun medidasJuegos(w: Float, altoMax: Float, sel: Int, total: Int): MedidasLomos {
    val h = minOf(altoMax, 760f)
    // La portada abierta es 3:4; el resto del ancho se reparte en partes iguales.
    val abierto = minOf(h * .75f, w * .5f)
    val n = ((w - abierto) / 112f).toInt().coerceIn(3, 14)
    return MedidasLomos(abierto, (w - abierto) / n - 12f, 12f, n, (sel - 2).coerceIn(0, (total - n - 1).coerceAtLeast(0)), sel, total) { d ->
        if (d == 0) abierto / .75f else h * .86f - 18f * (d - 1).coerceAtMost(4)
    }
}
internal fun medidasConsolas(w: Float, altoMax: Float, sel: Int, total: Int): MedidasLomos {
    val h = minOf(altoMax, 760f)
    val abierto = minOf(456f, w * .5f)
    val n = (total - 1).coerceIn(1, ((w - abierto) / 88f).toInt().coerceAtLeast(1))
    return MedidasLomos(abierto, ((w - abierto) / n - 12f).coerceAtMost(150f), 12f, n, (sel - n / 2).coerceIn(0, (total - n - 1).coerceAtLeast(0)), sel, total) { d ->
        if (d == 0) h * .96f else h * .77f - 20f * (d - 1).coerceAtMost(4)
    }
}

@Composable
fun BisagraAbajo(e: Estado) {
    val j = e.seleccionado
    val c = j?.let { Consolas.porId(it.consolaId) } ?: Consolas.porId(e.consolaSel)
    val color = rememberColorJuego(j, c)
    MarcoBis(e, 1240f, color, arriba = false, fondo = {
        if (j != null && (j.arte != null || j.portada != null)) ArteJuego(j, preferirArte = true, maxLado = 480, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(LocalBis.current.let { it.fondo.copy(alpha = if (it.oscuro) .84f else .88f) }))
    }) { geo ->
        val esc = LocalEscala.current
        val h = altoLienzo()
        val conCarrete = e.extra.cajaGirada && j != null
        if (conCarrete || e.extra.vistaColeccion in setOf("cuadricula", "lista")) androidx.compose.runtime.SideEffect { geo.quedan(emptyList()) }
        val altoLista = h - ALTO_BARRA - 24f - 96f - 24f - 14f
        Box(Modifier.offset(esc.d(MARGEN), esc.d(14)).size(esc.d(anchoLienzo() - 2 * MARGEN), esc.d(if (conCarrete) altoLista + 120f else altoLista)).anclaRecorrido("juegos")) {
            when {
                conCarrete -> CarreteCV(e, j!!, Modifier.fillMaxSize().padding(top = esc.d(24)))
                e.extra.vistaColeccion == "cuadricula" -> RejillaCV(e, columnas = 4, Modifier.fillMaxSize().testTag("cv-vista-cuadricula"))
                e.extra.vistaColeccion == "lista" -> ListaCV(e, Modifier.fillMaxSize().testTag("cv-vista-lista"))
                else -> LomosBis(e, geo, Modifier.fillMaxSize().testTag("cv-vista-estante"))
            }
        }
        CapaDelanteBis(geo, false)
        if (!conCarrete) RielBis(e, Modifier.align(Alignment.BottomStart).padding(bottom = esc.d(ALTO_BARRA + 24f), start = esc.d(MARGEN), end = esc.d(MARGEN)))
        BarraDippoBis(e, geo, fraseBis(e, j), conOpciones = true)
        FiloBis(if (e.visibles.isEmpty()) 0f else e.indiceSel / e.visibles.size.toFloat(), if (e.visibles.isEmpty()) 0f else (1f / e.visibles.size).coerceAtLeast(.02f), arriba = false)
    }
}

internal fun fraseBis(e: Estado, j: Juego?): String {
    if (j == null) return "Elige un juego y te cuento lo que sé."
    val d = e.datos[j.clave]
    val dur = e.extra.duraciones[j.clave]
    return when {
        !d?.paso.isNullOrBlank() -> d!!.paso
        dur?.tiene == true && (d?.tiempo ?: 0L) > 0 -> CuantoDura.teQueda(dur, d!!.tiempo) ?: "¿Seguimos donde quedaste?"
        (d?.tiempo ?: 0L) == 0L -> "Nunca lo has jugado conmigo. ¿Lo probamos?"
        else -> "¿Seguimos donde quedaste?"
    }
}

private const val ALTO_BARRA = 196f

/**
 * Los lomos: el elegido se abre y muestra su portada; los demás quedan de canto. Siempre caben justos en el ancho,
 * de margen a margen: nunca queda uno cortado en el borde.
 */
@Composable
internal fun LomosBis(e: Estado, geo: GeoBis, modifier: Modifier, una: Boolean = false) {
    val esc = LocalEscala.current
    val lista = e.visibles
    val sel = e.indiceSel
    var arrastre by remember { mutableFloatStateOf(0f) }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.clipToBounds().pointerInput(lista.size) {
        val umbral = 70.dp.toPx()
        detectHorizontalDragGestures(onDragEnd = { arrastre = 0f }) { ch, dx ->
            ch.consume(); arrastre += dx
            if (arrastre > umbral) { arrastre = 0f; Diptico.moverJuego(-1) }
            if (arrastre < -umbral) { arrastre = 0f; Diptico.moverJuego(1) }
        }
    }) {
        val w = maxWidth.value / esc.factor
        val m = if (una) medidasUna(w, maxHeight.value / esc.factor, sel, lista.size) else medidasJuegos(w, maxHeight.value / esc.factor, sel, lista.size)
        val abierto = m.abierto; val canto = m.canto; val n = m.n; val primero = m.primero
        val desde = (primero - 3).coerceAtLeast(0)
        val hasta = (primero + n + 3).coerceAtMost(lista.size - 1)
        androidx.compose.runtime.SideEffect { geo.quedan(lista.subList(primero, (primero + n + 1).coerceIn(primero, lista.size.coerceAtLeast(primero))).map { "l" + it.clave }); Teclas.columnasCuadricula = 1 }
        for (i in desde..hasta) {
            val j = lista[i]
            val d = i - sel
            val x = m.lugar(i).x
            val alto = m.lugar(i).alto
            key(j.clave) { LomoBis(j, d == 0, x, if (d == 0) abierto else canto, alto, canto, geo, i < primero || i > primero + n, una) }
        }
    }
}

@Composable
private fun LomoBis(j: Juego, elegido: Boolean, x: Float, ancho: Float, alto: Float, canto: Float, geo: GeoBis, fuera: Boolean, una: Boolean = false) {
    val esc = LocalEscala.current
    val c = Consolas.porId(j.consolaId)
    val color = rememberColorJuego(j, c)
    val ms = duracionMovimiento(170)
    val ax by animateFloatAsState(x, tween(ms, easing = LENTO), label = "lx")
    val aw by animateFloatAsState(ancho, tween(ms, easing = LENTO), label = "lw")
    val ah by animateFloatAsState(alto, tween(ms, easing = LENTO), label = "lh")
    val r = if (elegido) (if (una) 90f else 120f) else if (una) 30f else 40f
    Box(
        Modifier.offset(esc.d(ax), 0.dp).size(esc.d(aw), esc.d(ah)).graphicsLayer { alpha = if (fuera) 0f else 1f }
            .clip(formaD(r, false)).background(color)
            .then(if (fuera) Modifier else Modifier.geoBis(geo, "l" + j.clave, cuelga = true, radio = radioRealBis(r), elegido = elegido))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = !fuera) {
                if (elegido) Diptico.jugar() else Diptico.elegirJuego(j.clave)
            },
    ) {
        if (elegido) {
            if (j.portada != null || j.arte != null) ArteJuego(j, preferirArte = una, maxLado = 640, modifier = Modifier.fillMaxSize())
            else TituloAjustado(j.titulo, 60f, 30f, 5, Modifier.align(Alignment.BottomStart).padding(esc.d(36)), color = Color.White)
        } else CantoBis(j.titulo, c?.nombre ?: "", canto, alto, if (una) 27f else 35f, chico = una)
    }
}

/** El texto de canto: el nombre de arriba hacia abajo y la sigla al pie. */
@Composable
internal fun BoxScope.CantoBis(titulo: String, pie: String, ancho: Float, alto: Float, px: Float = 35f, color: Color = Color.White, chico: Boolean = false) {
    val esc = LocalEscala.current
    val largo = alto - if (chico) (if (pie.isEmpty()) 40f else 74f) else if (pie.isEmpty()) 60f else 112f
    Box(Modifier.align(Alignment.TopCenter).padding(top = esc.d(if (chico) 18 else 30)).size(esc.d(ancho), esc.d(largo)), contentAlignment = Alignment.Center) {
        Box(Modifier.requiredSize(esc.d(largo), esc.d(ancho)).graphicsLayer { rotationZ = 90f }.padding(horizontal = esc.d(2)), contentAlignment = Alignment.CenterStart) {
            TX(titulo, px, Modifier.fillMaxWidth(), color = color, peso = FontWeight.Bold, lineas = if (ancho > 78f && !(chico && largo < 150f)) 2 else 1, interlineado = px * 1.05f, traducir = false)
        }
    }
    if (pie.isNotEmpty()) TX(pie, if (chico) 21f else 23f, Modifier.align(Alignment.BottomCenter).padding(bottom = esc.d(if (chico) 14 else 20), start = esc.d(4), end = esc.d(4)), color = Color.White.copy(alpha = .88f), peso = FontWeight.Bold, traducir = false)
}

/** L1 · las consolas · R1. */
@Composable
internal fun RielBis(e: Estado, modifier: Modifier, chico: Boolean = false) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val ids = e.pestanas
    val sel = ids.indexOf(e.consolaSel)
    val lista = rememberLazyListState()
    LaunchedEffect(sel) { lista.animateScrollToItem((sel - 1).coerceAtLeast(0)) }
    Row(modifier.fillMaxWidth().height(esc.d(96)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
        Box(Modifier.clickable { Diptico.cambiarConsola(-1) }) { TeclaBis("L1") }
        LazyRow(Modifier.weight(1f), state = lista, horizontalArrangement = Arrangement.spacedBy(esc.d(6)), verticalAlignment = Alignment.CenterVertically) {
            itemsIndexed(ids, key = { _, id -> id }) { i, id ->
                val on = i == sel
                Box(Modifier.height(esc.d(76)).clip(formaD(32f, false)).background(if (on) b.acento else Color.Transparent).clickable { Diptico.elegirConsola(id) }
                    .padding(horizontal = esc.d(if (chico) 17 else 24)), contentAlignment = Alignment.Center) {
                    TX(Consolas.porId(id)?.nombre ?: "Todo", if (chico) 31f else 34f, color = if (on) b.enAcento else b.tenue, peso = FontWeight.Bold, traducir = false)
                }
            }
        }
        Box(Modifier.clickable { Diptico.cambiarConsola(1) }) { TeclaBis("R1") }
    }
}

/** La barra de DIPPO: él, lo que te dice (o tus apps fijadas) y los accesos. */
@Composable
internal fun BoxScope.BarraDippoBis(e: Estado, geo: GeoBis, frase: String, conOpciones: Boolean) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(esc.d(ALTO_BARRA)).background(b.barra)
        .geoBis(geo, "barra", cuelga = false, radio = 0f, base = true).padding(horizontal = esc.d(MARGEN)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(22))) {
        if (e.extra.dippoInicio) DippoBis(112f)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
            TX(frase, if (e.extra.dock) 29f else 31f, lineas = if (e.extra.dock) 2 else 3, interlineado = if (e.extra.dock) 34f else 38f, traducir = true)
            if (e.extra.dock) FilaDock(e, 62f, Modifier.anclaRecorrido("apps"), conCajon = false)
        }
        Row(Modifier.anclaRecorrido("barra-juegos"), horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
            Box(Modifier.anclaRecorrido("buscar")) { BotonBarraBis(IcoBis.BUSCAR, "Buscar en tu colección") { Diptico.abrirBuscar() } }
            BotonBarraBis(IcoBis.APPS, "Todas las apps") { Diptico.abrirApps() }
            if (conOpciones) BotonBarraBis(IcoBis.LAPIZ, "Opciones del juego") { Diptico.abrirRapido() }
            BotonBarraBis(IcoBis.AJUSTES, "Ajustes") { Diptico.abrirMenu() }
        }
    }
}

// ———————————————————————————— consolas ————————————————————————————

@Composable
fun BisagraConsolasArriba(e: Estado) {
    val c = Consolas.porId(e.consolaSel) ?: e.consolasConJuegos.firstOrNull()
    val color = plenoBis(c?.color ?: Color(0xFF6A3FC4))
    VientoBis(e.pestanas.indexOf(e.consolaSel))
    MarcoBis(e, 1920f, color, arriba = true, fondo = {
        val k by animateColorAsState(color, tween(duracionMovimiento(260)), label = "campo")
        val conArte = rememberFondo(e, c).imagen != null
        Box(Modifier.fillMaxSize().background(k)) {
            if (conArte) FondoConsolaCV(e, c, Modifier.fillMaxSize().graphicsLayer { alpha = .55f }, mostrarEtiqueta = false)
            HistoriaConsolas.de(c?.id ?: "")?.let { f ->
                Texto("${f.anio}", 560f, Modifier.align(Alignment.CenterEnd).requiredWidth(LocalEscala.current.d(anchoLienzo() * .56f)), color = LocalBis.current.acento.copy(alpha = .4f),
                    familia = AnybodyAngosta, lineas = 1, traducir = false, alinear = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }) { geo ->
        val esc = LocalEscala.current
        val b = LocalBis.current
        val w = anchoLienzo(); val h = altoLienzo()
        if (c != null) {
            val lado = minOf(h * .84f, w * .46f)
            Box(Modifier.offset(esc.d(w * .755f - lado / 2f), esc.d(h * .5f - lado / 2f)).size(esc.d(lado))) { Consola3D(c, Modifier.fillMaxSize()) }
        }
        PestanaYoBis(e, geo)
        HojaBis(minOf(w * .5f, 1040f), 190f, geo, efecto = { CapaDelanteBis(geo, true) }) {
            if (c == null) { TituloBis("Aún no hay consolas", 76f, traducir = true); return@HojaBis }
            val f = HistoriaConsolas.de(c.id)
            val juegos = e.juegosPorConsola[c.id].orEmpty()
            val horas = juegos.sumOf { e.datos[it.clave]?.tiempo ?: 0L }
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(28))) {
                if (f != null) { TX(f.marca.lowercase().replaceFirstChar { it.uppercase() }, 31f, color = b.oro, peso = FontWeight.Bold, traducir = false); TX("${f.anio}", 31f, traducir = false) }
                TX(cuantosJuegos(juegos.size), 31f)
                if (horas > 0) TX("${formatoTiempo(horas)} jugadas", 31f)
            }
            Spacer(Modifier.height(esc.d(12)))
            val logoUri = e.consolasPropias[c.id]?.logo?.let { android.net.Uri.parse(it) }
            val logo = if (c.id in e.extra.logoConsolas) rememberImagen(logoUri, 900) else null
            Box(Modifier.anclaRecorrido("consola").clickable(onClickLabel = "Cambiar entre nombre y logo") { Diptico.alternarLogoConsola(c.id) }) {
                if (logo != null) Image(logo, c.bonito, contentScale = ContentScale.Fit, alignment = Alignment.CenterStart, modifier = Modifier.heightIn(max = esc.d(170)).fillMaxWidth(.8f))
                else TituloAjustado(e.consolasPropias[c.id]?.nombre ?: c.bonito, 112f, 54f, 2, Modifier.fillMaxWidth())
            }
            if (f != null) TX(f.historia, 29f, Modifier.padding(top = esc.d(16)), color = b.tenue, lineas = 3, interlineado = 37f)
            Row(Modifier.padding(top = esc.d(28)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(34))) {
                Box(Modifier.anclaRecorrido("abrir-carpeta")) { BotonBis("A", "Entrar") { Diptico.entrarConsolaCV(c.id) } }
                PistaBis("X", "Personalizar") { Diptico.abrirEditarConsola(c.id) }
                val ultimo = ultimoDeConsola(e, c.id)
                if (ultimo != null) PistaBis("Y", "Seguir jugando") { Diptico.seguirCon(ultimo) }
                else PistaBis("Y", "Cambiar ícono") { Diptico.cambiarIconoCarpeta(c.id) }
            }
        }
        HerramientasBis(e, conRecargar = false)
        FiloBis(0f, 0f, arriba = true)
    }
}

@Composable
fun BisagraConsolasAbajo(e: Estado) {
    val c = Consolas.porId(e.consolaSel) ?: e.consolasConJuegos.firstOrNull()
    val color = plenoBis(c?.color ?: Color(0xFF6A3FC4))
    MarcoBis(e, 1240f, color, arriba = false, fondo = {}) { geo ->
        val esc = LocalEscala.current
        val b = LocalBis.current
        val h = altoLienzo()
        val altoLista = h - ALTO_BARRA - 24f - 96f - 24f - 14f
        val ids = e.pestanas.filter { it != "todo" }
        val sel = ids.indexOf(e.consolaSel).coerceAtLeast(0)
        val enLomos = e.extra.vistaCarpetasCV == "lomos" && !e.extra.ordenandoCarpetas && e.extra.pestanaCarpetas == 0
        if (!enLomos) androidx.compose.runtime.SideEffect { geo.quedan(emptyList()) }
        Box(Modifier.offset(esc.d(MARGEN), esc.d(14)).size(esc.d(anchoLienzo() - 2 * MARGEN), esc.d(altoLista)).clipToBounds()) {
            when {
                e.extra.pestanaCarpetas == 1 -> ColeccionesCV(e, Modifier.fillMaxSize().padding(top = esc.d(20)))
                enLomos -> LomosConsolaBis(e, ids, sel, geo, Modifier.fillMaxSize())
                else -> RejillaCarpetasCV(e, Modifier.fillMaxSize(), unaPantalla = false)
            }
        }
        CapaDelanteBis(geo, false)
        Row(Modifier.align(Alignment.BottomStart).padding(bottom = esc.d(ALTO_BARRA + 24f), start = esc.d(MARGEN), end = esc.d(MARGEN)).fillMaxWidth().height(esc.d(96)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
            listOf("Consolas", "Colecciones").forEachIndexed { i, n ->
                val on = e.extra.pestanaCarpetas == i
                Box(Modifier.height(esc.d(76)).clip(formaD(32f, false)).background(if (on) b.acento else Color.Transparent).clickable { Diptico.elegirPestanaCarpetas(i) }
                    .testTag("pestana-$n").padding(horizontal = esc.d(26)), contentAlignment = Alignment.Center) { TX(n, 34f, color = if (on) b.enAcento else b.tenue, peso = FontWeight.Bold) }
            }
            Spacer(Modifier.weight(1f))
            PistaBis("Select", "Vista: " + nombreVistaCarpetas(e.extra.vistaCarpetasCV), 32f, b.tenue) { Diptico.siguienteVistaCarpetas() }
        }
        BarraDippoBis(e, geo, c?.let { ultimoDeConsola(e, it.id)?.let { j -> "Lo último en ${c.nombre}: ${j.titulo}." } } ?: "Elige una consola y entra con A.", conOpciones = false)
        FiloBis(if (ids.isEmpty()) 0f else sel / ids.size.toFloat(), if (ids.isEmpty()) 0f else 1f / ids.size, arriba = false)
    }
}

/** Las consolas de canto: la elegida se abre con tres de sus juegos. */
@Composable
internal fun LomosConsolaBis(e: Estado, ids: List<String>, sel: Int, geo: GeoBis, modifier: Modifier, una: Boolean = false) {
    val esc = LocalEscala.current
    // En esta vista la cruceta solo va de lado: todas las consolas están en una fila.
    androidx.compose.runtime.SideEffect { Teclas.carrilesCarpetas = ids.size.coerceAtLeast(1) }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.anclaRecorrido("carpetas")) {
        val w = maxWidth.value / esc.factor
        val m = if (una) medidasUna(w, maxHeight.value / esc.factor, sel, ids.size, 150f) else medidasConsolas(w, maxHeight.value / esc.factor, sel, ids.size)
        val abierto = m.abierto; val canto = m.canto; val n = m.n; val primero = m.primero
        androidx.compose.runtime.SideEffect { geo.quedan(ids.drop(primero).take(n + 1).map { "k$it" }) }
        ids.forEachIndexed { i, id ->
            val c = Consolas.porId(id) ?: return@forEachIndexed
            if (i < primero - 2 || i > primero + n + 2) return@forEachIndexed
            val d = i - sel
            val on = d == 0
            val fuera = i < primero || i > primero + n
            key(id) {
                val ms = duracionMovimiento(170)
                val ax by animateFloatAsState(m.lugar(i).x, tween(ms, easing = LENTO), label = "kx")
                val aw by animateFloatAsState(if (on) abierto else canto, tween(ms, easing = LENTO), label = "kw")
                val alto = m.lugar(i).alto
                val ah by animateFloatAsState(alto, tween(ms, easing = LENTO), label = "kh")
                val r = if (on) (if (una) 90f else 120f) else if (una) 30f else 40f
                Box(Modifier.offset(esc.d(ax), 0.dp).size(esc.d(aw), esc.d(ah)).graphicsLayer { alpha = if (fuera) 0f else 1f }.clip(formaD(r, false)).background(plenoBis(c.color))
                    .then(if (fuera) Modifier else Modifier.geoBis(geo, "k$id", cuelga = true, radio = radioRealBis(r), elegido = on))
                    .clickable(enabled = !fuera) { if (on) Diptico.entrarConsolaCV(id) else Diptico.elegirConsola(id) }.testTag("carpeta-lomo-$id")) {
                    if (on && una) Column(Modifier.requiredWidth(esc.d(abierto)).fillMaxHeight().padding(start = esc.d(34), end = esc.d(34), top = esc.d(24), bottom = esc.d(26)), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
                        TituloAjustado(c.nombre, 56f, 34f, 1, Modifier.fillMaxWidth(), color = Color.White)
                        TX(cuantosJuegos(e.juegosPorConsola[id]?.size ?: 0), 27f, color = Color.White, peso = FontWeight.Bold)
                        Row(Modifier.weight(1f).padding(top = esc.d(8)), horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                            juegosJuntoAlIcono(e, id, e.extra.juegosCarpeta, 4).forEach { j ->
                                Box(Modifier.fillMaxHeight().width(esc.d(94))) { ArteJuego(j, preferirArte = false, maxLado = 240, modifier = Modifier.fillMaxSize().clipToBounds()) }
                            }
                        }
                    } else if (on) Column(Modifier.requiredWidth(esc.d(abierto)).fillMaxHeight().padding(esc.d(44)), verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
                        TituloAjustado(c.nombre, 80f, 40f, 1, Modifier.fillMaxWidth(), color = Color.White)
                        TX(cuantosJuegos(e.juegosPorConsola[id]?.size ?: 0), 30f, color = Color.White, peso = FontWeight.Bold)
                        Spacer(Modifier.height(esc.d(10)))
                        val js = juegosJuntoAlIcono(e, id, e.extra.juegosCarpeta, 3)
                        js.chunked(2).take(2).forEach { fila ->
                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
                                fila.forEach { j -> Box(Modifier.weight(1f).fillMaxHeight()) { ArteJuego(j, preferirArte = fila.size == 1, maxLado = 320, modifier = Modifier.fillMaxSize().clipToBounds()) } }
                            }
                        }
                        Spacer(Modifier.height(esc.d(30)))
                    } else CantoBis(c.bonito, "", canto, alto, if (una) 30f else 37f, chico = una)
                }
            }
        }
    }
}

// ———————————————————————————— teñir el arte según el tema ————————————————————————————

/** El arte de fondo entra en el ambiente del tema (más frío con nieve, más rojo con lava…). */
private fun Modifier.filtroBis(efecto: String?): Modifier {
    val m = efecto?.let { matrizBis(it) } ?: return this
    val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(m) }
    // En su propia capa: se recalcula solo cuando cambia el arte, no en cada cuadro del efecto.
    return this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawIntoCanvas { it.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), paint) }
        drawContent()
        drawIntoCanvas { it.restore() }
    }
}

private fun matrizBis(ef: String): ColorMatrix? {
    fun m(sat: Float, luz: Float, r: Float = 1f, g: Float = 1f, b: Float = 1f) = ColorMatrix().apply {
        setToSaturation(sat)
        val v = values
        for (i in 0..3) { v[i] *= luz * r; v[5 + i] *= luz * g; v[10 + i] *= luz * b }
    }
    return when (ef) {
        "nieve" -> m(.55f, 1.12f, .92f, 1.02f, 1.12f)
        "navidad" -> m(.7f, .72f, .85f, .95f, 1.2f)
        "luna" -> m(.5f, .58f, .85f, .85f, 1.35f)
        "fogata" -> m(.6f, .42f, 1.3f, .95f, .7f)
        "lava" -> m(.7f, .62f, 1.45f, .8f, .55f)
        "murcielagos" -> m(.7f, .5f, 1.1f, .8f, 1.35f)
        "luces" -> m(1.2f, .45f, 1.1f, .75f, 1.4f)
        "petalos" -> m(.7f, 1.05f, 1.12f, .96f, 1.04f)
        "burbujas" -> m(.7f, .72f, .7f, 1.1f, 1.15f)
        "marea" -> m(.85f, 1f, .88f, 1.03f, 1.12f)
        "anionuevo" -> m(.8f, .4f, .9f, .9f, 1.4f)
        "lunar" -> m(.5f, .55f, 1.5f, .7f, .6f)
        else -> null
    }
}

/** Portátil: toda la pantalla, con las portadas, pasa a los cuatro verdes de antes. */
@Composable
private fun Modifier.pantallaVerde(si: Boolean): Modifier {
    if (!si) return this
    if (android.os.Build.VERSION.SDK_INT >= 33) {
        // Si el equipo no acepta el filtro, se usa el teñido simple de abajo: nunca se cae por un tema.
        val efecto = remember { runCatching { VerdeBis.crear() }.getOrNull() }
        if (efecto != null) return this.graphicsLayer { renderEffect = efecto }
    }
    val paint = remember { Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(.26f, .43f, .08f, 0f, 12f, .3f, .5f, .09f, 0f, 34f, .1f, .16f, .03f, 0f, 14f, 0f, 0f, 0f, 1f, 0f))) } }
    return this.drawWithContent {
        drawIntoCanvas { it.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), paint) }
        drawContent()
        drawIntoCanvas { it.restore() }
    }
}

@androidx.annotation.RequiresApi(33)
private object VerdeBis {
    fun crear(): androidx.compose.ui.graphics.RenderEffect {
        val s = android.graphics.RuntimeShader(
            """
            uniform shader img;
            half4 main(float2 p) {
                half4 c = img.eval(p);
                half l = dot(c.rgb, half3(.34, .56, .1));
                half3 k = l < .15 ? half3(.06,.16,.07) : l < .30 ? half3(.1,.24,.1) : l < .45 ? half3(.19,.38,.16) : l < .6 ? half3(.4,.55,.12) : l < .74 ? half3(.55,.69,.1) : l < .88 ? half3(.69,.8,.16) : half3(.8,.9,.4);
                return half4(k * c.a, c.a);
            }
            """.trimIndent(),
        )
        return android.graphics.RenderEffect.createRuntimeShaderEffect(s, "img").asComposeRenderEffect()
    }
}
