package cl.nikalbazu.diptico.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.estado.*

/*
 * Bisagra · las ventanas: Ajustes, Temas, Personalizar una consola y Opciones del juego. Cada sección es un lomo apoyado en
 * la bisagra y la elegida se abre como hoja. Por dentro usan las mismas opciones de siempre ([Opcion]): solo cambia cómo se ven.
 */

private val COLORES_LOMO = listOf(0xFFFF5C4D, 0xFFFF9F1C, 0xFFFFD02E, 0xFF2FD982, 0xFF18C8D0, 0xFF3D9BFF, 0xFF8F78FF, 0xFFD964EE, 0xFFFF6FAE).map { Color(it) }
internal fun colorLomo(i: Int) = COLORES_LOMO[i.mod(COLORES_LOMO.size)]
internal fun tintaDe(k: Color) = if (k.luminance() > .2f) TINTA_BIS else Color.White

/** Las piezas de siempre miden en unidades chicas (400 de alto): dentro de un lienzo de Bisagra se agrandan con esto. */
@Composable
internal fun EnGrande(veces: Float = 2.2f, contenido: @Composable () -> Unit) {
    val e = LocalEscala.current
    CompositionLocalProvider(LocalEscala provides Escala(e.factor * veces, 711f, e.texto), content = contenido)
}

/** Un lomo de una ventana: su nombre, su color y su ícono al pie. */
internal class LomoVentana(val id: String, val nombre: String, val color: Color, val icono: Icono? = null)

/**
 * La fila de lomos apoyados. El elegido ([sel]) se abre con [abierto] adentro. Si no caben todos, la fila se corre sola.
 * Devuelve por [alMedir] dónde quedó la hoja abierta (desde, hasta) para saber qué lado queda libre.
 */
@Composable
internal fun BoxScope.LomosVentana(
    lomos: List<LomoVentana>, sel: Int, geo: GeoBis, abiertoMin: Float, abiertoMax: Float, alto: Float, altoLomo: Float,
    elegir: (Int) -> Unit, abierto: @Composable ColumnScope.() -> Unit,
) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val w = anchoLienzo() - 2 * MARGEN
    val n = lomos.size
    if (n == 0) return
    val hueco = 12f
    val canto = if (n == 1) 100f else ((w - abiertoMin) / (n - 1) - hueco).coerceIn(58f, 100f)
    val an = (w - (n - 1) * (canto + hueco)).coerceIn(abiertoMin, abiertoMax).coerceAtMost(w)
    val caben = ((w - an) / (canto + hueco)).toInt().coerceIn(0, (n - 1).coerceAtLeast(0))
    val primero = (sel - 2).coerceIn(0, (n - caben - 1).coerceAtLeast(0))
    SideEffect { geo.quedan(lomos.drop(primero).take(caben + 1).map { "k" + it.id }) }
    for (i in (primero - 1).coerceAtLeast(0)..(primero + caben + 1).coerceAtMost(n - 1)) {
        val l = lomos[i]
        val on = i == sel
        val fuera = i < primero || i > primero + caben
        key(l.id) {
            val ms = tween<Float>(duracionMovimiento(200), easing = CurvaPosarse)
            val x by animateFloatAsState(MARGEN + (i - primero) * (canto + hueco) + if (i > sel) an - canto else 0f, ms, label = "vx")
            val aw by animateFloatAsState(if (on) an else canto, ms, label = "vw")
            val ah by animateFloatAsState(if (on) alto else altoLomo - 20f * (kotlin.math.abs(i - sel) - 1).coerceAtMost(4), ms, label = "vh")
            val r = if (on) 190f else 44f
            Box(Modifier.align(Alignment.BottomStart).padding(bottom = esc.d(14)).offset(x = esc.d(x)).size(esc.d(aw), esc.d(ah)).graphicsLayer { alpha = if (fuera) 0f else 1f }
                .clip(formaD(r, true)).background(if (on) b.fondo2 else l.color)
                .then(if (fuera) Modifier else Modifier.geoBis(geo, "k" + l.id, cuelga = false, radio = radioRealBis(r), elegido = on))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = !on && !fuera) { elegir(i) }.testTag("lomo-${l.id}")) {
                if (on) Column(Modifier.requiredWidth(esc.d(an)).fillMaxHeight().padding(start = esc.d(56), end = esc.d(44), top = esc.d(40), bottom = esc.d(24)), content = abierto)
                else {
                    val t = tintaDe(l.color)
                    CantoBis(l.nombre, "", canto, ah - if (l.icono != null) 70f else 0f, minOf(35f, canto * .44f), t)
                    l.icono?.let { Box(Modifier.align(Alignment.BottomCenter).padding(bottom = esc.d(26))) { IconoDiptico(it, t, minOf(42f, canto * .6f), acento = t) } }
                }
            }
        }
    }
}

/** Una opción: título, valor y su interruptor. La marcada se pinta entera con [k]. */
@Composable
internal fun FilaBis(o: Opcion, activa: Boolean, k: Color, tag: String? = null, corte: Int = 34, alPulsar: () -> Unit) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    if (o.rango != null) { EnGrande { ControlRango(o, k) }; return }
    val tinta = if (activa) tintaDe(k) else b.texto
    val interruptor = o.valor == "Sí" || o.valor == "No"
    val largo = !interruptor && o.titulo.length + o.valor.length > corte
    Row(Modifier.fillMaxWidth().heightIn(min = esc.d(78)).clip(RoundedCornerShape(esc.d(4), esc.d(4), esc.d(30), esc.d(4))).background(if (activa) k else Color.Transparent)
        .clickable { alPulsar() }.then(if (tag != null) Modifier.testTag(tag) else Modifier).graphicsLayer { alpha = if (o.apagada) (if (activa) .85f else .55f) else 1f }.padding(horizontal = esc.d(24), vertical = esc.d(10)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
        o.icono?.let { IconoDiptico(it, tinta, 34f, acento = if (activa) tinta else b.acento) }
        Column(Modifier.weight(1f)) {
            TX(o.titulo, 32f, color = tinta, peso = FontWeight.Bold, lineas = 2, interlineado = 36f)
            if (largo && o.valor.isNotEmpty()) TX(o.valor, 26f, color = if (activa) tinta else b.tenue, lineas = 2, interlineado = 31f)
        }
        when {
            interruptor -> InterruptorBis(o.valor == "Sí", tinta, if (activa) k else b.fondo2)
            !largo && o.valor.isNotEmpty() -> TX(o.valor + if (o.alternativas != null) "  ▾" else "", 28f, Modifier.widthIn(max = esc.d(420)), color = if (activa) tinta else b.tenue)
            o.sub != null || o.valor.isEmpty() -> TX("›", 38f, color = tinta, traducir = false)
        }
    }
}

/** El interruptor de Bisagra: media D que se llena al encender. */
@Composable
internal fun InterruptorBis(on: Boolean, tinta: Color, fondo: Color) {
    val esc = LocalEscala.current
    val x by animateFloatAsState(if (on) 38f else 0f, tween(duracionMovimiento(140)), label = "int")
    Box(Modifier.size(esc.d(84), esc.d(46)).clip(RoundedCornerShape(topEnd = esc.d(20), bottomEnd = esc.d(20))).background(if (on) tinta else tinta.copy(alpha = .32f)).padding(esc.d(5))) {
        Box(Modifier.offset(x = esc.d(x)).size(esc.d(36)).clip(RoundedCornerShape(topEnd = esc.d(16), bottomEnd = esc.d(16))).background(fondo))
    }
}

/** El fondo de todas las ventanas: el tema solo, sin el color del juego. */
@Composable
internal fun VentanaBis(e: Estado, color: Color? = null, contenido: @Composable BoxScope.(GeoBis) -> Unit) =
    MarcoBis(e, 1920f, color, arriba = true, fondo = {}) { geo ->
        contenido(geo)
    }

// ———————————————————————————— Ajustes ————————————————————————————

@Composable
internal fun AjustesBis(e: Estado, conAyuda: Boolean) {
    Box(Modifier.fillMaxSize().anclaRecorrido("ajustes").sinCerrar()) {
        VentanaBis(e) { geo ->
            val esc = LocalEscala.current
            val b = LocalBis.current
            val w = anchoLienzo(); val h = altoLienzo()
            val secciones = remember(e.menuSimple) { Diptico.seccionesMenu(e.menuSimple) }
            val s = e.seccion
            val sel = secciones.indexOf(s).takeIf { it >= 0 } ?: secciones.indexOf(Seccion.MAS).coerceAtLeast(0)
            val k = colorLomo(sel)
            val opciones = remember(s, Diptico.claveMenu(e)) { Diptico.opcionesSeccion(s) }
            val o = Diptico.opcionEnFoco(e)
            val ocultas = remember(s, Diptico.claveMenu(e)) { if (conAyuda) Diptico.ocultasEnEquipo(s) else emptyList() }
            LomosVentana(secciones.mapIndexed { i, x -> LomoVentana(x.name, x.titulo, colorLomo(i), x.icono) }, sel, geo, 560f, 940f, h - 150f, h * .6f, { Diptico.elegirSeccion(secciones[it]) }) {
                Row(Modifier.fillMaxWidth().padding(end = esc.d(110)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
                    TituloAjustado(Idioma.t(s.titulo), 62f, 36f, 1, Modifier.weight(1f), color = legibleBis(k, b.fondo2, 4.5f))
                    PistaBis("Y", e.buscarAjuste.ifBlank { "Buscar" }, 27f) { Diptico.abrirTexto("buscar_ajuste", e.buscarAjuste) }
                }
                Spacer(Modifier.height(esc.d(14)))
                val lista = rememberLazyListState()
                LaunchedEffect(e.indice, e.enOpciones, s) { if (!e.enOpciones || opciones.isEmpty()) lista.scrollToItem(0) else lista.mostrar(e.indice) }
                LazyColumn(state = lista, modifier = Modifier.weight(1f).fillMaxWidth().graphicsLayer { alpha = if (e.enOpciones) 1f else .8f }, verticalArrangement = Arrangement.spacedBy(esc.d(4))) {
                    itemsIndexed(opciones) { i, x ->
                        val g = Diptico.grupoOpcion(s, x)
                        Column {
                            if (g.isNotEmpty() && (i == 0 || Diptico.grupoOpcion(s, opciones[i - 1]) != g))
                                TX(g, 26f, Modifier.padding(start = esc.d(24), top = esc.d(if (i == 0) 0 else 16), bottom = esc.d(6)), color = legibleBis(k, b.fondo2, 4.5f), peso = FontWeight.Bold)
                            FilaBis(x, e.enOpciones && i == e.indice, k) { Diptico.elegirIndice(i) }
                        }
                    }
                    if (ocultas.isNotEmpty()) item {
                        TX(Diptico.etiquetaEquipo() + ". " + (if (ocultas.size == 1) "1 ajuste oculto" else "${ocultas.size} ajustes ocultos") + " porque tu equipo tiene una sola pantalla: " + ocultas.joinToString(", ") + ".", 24f,
                            Modifier.padding(horizontal = esc.d(24), vertical = esc.d(14)), color = b.tenue, lineas = 4, interlineado = 30f)
                    }
                }
                TX(o?.let { explicacion(it) } ?: s.ayuda, 26f, Modifier.fillMaxWidth().padding(start = esc.d(24), top = esc.d(10)).testTag("ajustes-explicacion"), lineas = 3, interlineado = 32f)
                Row(Modifier.padding(start = esc.d(24), top = esc.d(14)), horizontalArrangement = Arrangement.spacedBy(esc.d(30))) {
                    if (e.enOpciones) { PistaBis("A", "Usar", 27f, b.tenue) { Diptico.aceptar() }; PistaBis("◀ ▶", "Cambiar", 27f, b.tenue); PistaBis("B", "Secciones", 27f, b.tenue) { Diptico.atras() } }
                    else { PistaBis("A", "Entrar", 27f, b.tenue) { Diptico.columnaMenu(true) }; PistaBis("◀ ▶", "Sección", 27f, b.tenue); PistaBis("B", "Cerrar", 27f, b.tenue) { Diptico.cerrarPanel() } }
                }
            }
            // «Así se ve»: en el lado que los lomos cerrados dejan libre (con dos pantallas va en la de abajo).
            if (conAyuda) {
                val canto = ((w - 2 * MARGEN - 560f) / (secciones.size - 1).coerceAtLeast(1) - 12f).coerceIn(58f, 100f) + 12f
                val der = (secciones.size - 1 - sel) * canto
                val izq = sel * canto
                val an = maxOf(der, izq) - 40f
                val al = h * .4f - 60f - 126f
                if (an > 360f && al > 150f) Box(Modifier.align(if (der >= izq) Alignment.TopEnd else Alignment.TopStart).padding(top = esc.d(if (der >= izq) 40 else 132), start = esc.d(MARGEN), end = esc.d(MARGEN))
                    .size(esc.d(minOf(an, 620f)), esc.d(if (der >= izq) al + 86f else al)).clip(formaD(70f, false)).background(b.fondo2)) { EnGrande(1.9f) { PreviaAjuste(e, s, o, Modifier.fillMaxSize()) } }
            }
            CapaDelanteBis(geo, true)
            PestanaYoBis(e, geo, chica = true)
            FiloBis(sel / secciones.size.toFloat(), 1f / secciones.size, arriba = true)
        }
        val mov = ajusteMovimiento()
        androidx.compose.animation.AnimatedVisibility(e.extra.subOpcion >= 0 && e.enOpciones, enter = entradaFlotante(mov), exit = salidaFlotante(mov)) { VentanaSubOpciones(e) }
        androidx.compose.animation.AnimatedVisibility(e.extra.desplegable >= 0 && e.enOpciones, enter = entradaFlotante(mov), exit = salidaFlotante(mov)) { VentanaDesplegable(e) }
    }
}

// ———————————————————————————— personalizar una consola ————————————————————————————

private val ICONO_GRUPO = mapOf("Carpeta" to Icono.CARPETA, "Fondo" to Icono.PORTADA, "Imágenes" to Icono.PORTADA, "Cajas" to Icono.FORMA, "Juego y sonido" to Icono.MUSICA, "Restaurar" to Icono.CONTINUAR)

@Composable
internal fun PersonalizarBis(e: Estado, estrecho: Boolean) {
    val opciones = remember(e) { Diptico.opcionesEditarConsola(e) }
    val c = Consolas.porId(e.consolaEditando)
    val grupos = gruposPersonalizar(opciones)
    val actual = opciones.getOrNull(e.indice)
    val sel = grupos.indexOf(grupoPersonalizar(actual)).coerceAtLeast(0)
    val alternativas = if (e.desplegable >= 0) opciones.getOrNull(e.desplegable)?.alternativas else null
    Box(Modifier.fillMaxSize().testTag("consola-opciones-cv")) {
        VentanaBis(e, plenoBis(c?.color ?: Color(0xFF6A3FC4))) { geo ->
            val esc = LocalEscala.current
            val b = LocalBis.current
            val h = altoLienzo()
            val k = colorLomo(sel)
            LomosVentana(grupos.mapIndexed { i, g -> LomoVentana(g, g, colorLomo(i), ICONO_GRUPO[g]) }, sel, geo, if (estrecho) 520f else 700f, 1150f, h - if (estrecho) 176f else 250f, h * .56f,
                { if (alternativas == null) Diptico.seleccionarSeccionConsola(grupos[it]) }) {
                TituloAjustado(Idioma.t(if (alternativas != null) actual?.titulo.orEmpty() else grupos.getOrElse(sel) { "" }), 62f, 36f, 1, Modifier.fillMaxWidth(.8f), color = legibleBis(k, b.fondo2, 4.5f))
                Spacer(Modifier.height(esc.d(14)))
                val lista = rememberLazyListState()
                if (alternativas != null) {
                    LaunchedEffect(e.desplegableSel) { if (e.desplegableSel in alternativas.indices) lista.mostrar(e.desplegableSel) }
                    LazyColumn(state = lista, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(esc.d(4))) {
                        itemsIndexed(alternativas) { i, v -> FilaBis(Opcion(v, if (i == actual?.elegida) "✓" else " ") {}, i == e.desplegableSel, k) { Diptico.elegirDesplegable(i) } }
                    }
                } else {
                    val mias = opciones.withIndex().filter { grupoPersonalizar(it.value) == grupos.getOrNull(sel) }
                    LaunchedEffect(e.indice, sel) { mias.indexOfFirst { it.index == e.indice }.takeIf { it >= 0 }?.let { lista.mostrar(it) } }
                    LazyColumn(state = lista, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(esc.d(4))) {
                        itemsIndexed(mias) { _, (i, o) -> FilaBis(o, i == e.indice, k, corte = if (estrecho) 20 else 34) { if (!o.apagada) { if (i == e.indice) Diptico.aceptarPersonalizarConsola() else Diptico.seleccionarOpcionConsola(i) } } }
                    }
                }
                TX(actual?.ayuda?.ifBlank { "Aprieta A para cambiarlo." }.orEmpty(), 26f, Modifier.fillMaxWidth().padding(start = esc.d(24), top = esc.d(10)), lineas = 3, interlineado = 32f)
                Row(Modifier.padding(start = esc.d(24), top = esc.d(14)), horizontalArrangement = Arrangement.spacedBy(esc.d(30))) {
                    PistaBis("A", if (alternativas != null) "Elegir" else "Cambiar", 27f, b.tenue) { Diptico.aceptarPersonalizarConsola() }
                    if (alternativas == null && (actual?.menos != null || !actual?.alternativas.isNullOrEmpty())) { PistaBis("◀", "", 27f, b.tenue) { Diptico.ladoEditarConsola(-1) }; PistaBis("▶", "", 27f, b.tenue) { Diptico.ladoEditarConsola(1) } }
                    PistaBis("B", "Volver", 27f, b.tenue) { Diptico.cerrarPanel() }
                }
            }
            CapaDelanteBis(geo, true)
            if (!estrecho) PestanaYoBis(e, geo, chica = true)
            Column(Modifier.align(if (estrecho) Alignment.TopStart else Alignment.TopEnd).padding(start = esc.d(MARGEN), end = esc.d(MARGEN), top = esc.d(28)), horizontalAlignment = if (estrecho) Alignment.Start else Alignment.End) {
                TituloBis(e.consolasPropias[c?.id]?.nombre ?: c?.bonito ?: "Carpeta", if (estrecho) 56f else 70f)
                TX("Stick izquierdo: sección · Stick derecho: opción", 27f, Modifier.padding(top = esc.d(8)))
            }
            FiloBis(sel / grupos.size.coerceAtLeast(1).toFloat(), 1f / grupos.size.coerceAtLeast(1), arriba = true)
        }
    }
}

// ———————————————————————————— opciones del juego ————————————————————————————

/** Las opciones del juego salen desde la izquierda y, si hay ancho, dejan ver la caja. */
@Composable
internal fun OpcionesJuegoBis(e: Estado) {
    val j = e.seleccionado ?: return
    val c = Consolas.porId(j.consolaId)
    val opciones = remember(e) { Diptico.opcionesRapido() }
    val g = e.extra.rapidoGrupo
    val sub = remember(e, g) { if (g >= 0) Diptico.opcionesGrupoRapido(g) else emptyList() }
    val color = rememberColorJuego(j, c)
    val base = remember(Estilo.tema, e.oscuro) { evolucionaBis(Estilo.tema, e.oscuro) }
    val b = remember(base, color, e.extra.bisColor) { tinteBis(base, color, Estilo.tema.id, e.extra.bisColor) }
    Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { Diptico.cerrarPanel() }) {
        LienzoBoceto(1920f, 1080f) {
            CompositionLocalProvider(LocalBis provides b) {
                val esc = LocalEscala.current
                val w = anchoLienzo()
                val an = if (w < 1500f) w * .94f else 1240f
                val k = b.oro
                Column(Modifier.align(Alignment.TopStart).size(esc.d(an), esc.d(altoLienzo())).clip(formaD(240f, false)).background(b.fondo2).anclaRecorrido("panel-juego").sinCerrar()
                    .padding(start = esc.d(48), end = esc.d(48), top = esc.d(40), bottom = esc.d(36))) {
                    Column(Modifier.padding(start = esc.d(24), end = esc.d(24))) {
                        TX(if (g >= 0) opciones.getOrNull(g + if (opciones.firstOrNull()?.titulo == "Mi paso") 1 else 0)?.titulo.orEmpty() else c?.bonito.orEmpty(), 28f, color = b.oro, peso = FontWeight.Bold)
                        TituloAjustado(j.titulo, 60f, 34f, 1, Modifier.fillMaxWidth())
                        TX(listOfNotNull((e.datos[j.clave]?.tiempo ?: 0L).let { if (it > 0) "${formatoTiempo(it)} jugadas" else "Sin jugar" }, if (e.datos[j.clave]?.favorito == true) "♥ Favorito" else null).joinToString(" · "), 27f, color = b.tenue)
                    }
                    Spacer(Modifier.height(esc.d(18)))
                    val l = if (g >= 0) sub else opciones
                    val i = if (g >= 0) e.extra.rapidoSel else e.indice
                    val lista = rememberLazyListState()
                    LaunchedEffect(i, g) { if (i in l.indices) lista.mostrar(i) }
                    LazyColumn(state = lista, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
                        itemsIndexed(l) { n, o -> FilaBis(if (g < 0 && n == 0 && o.titulo == "Mi paso" && o.valor.isBlank()) o.copy(valor = "Anota dónde quedaste") else o, n == i, k) { if (g >= 0) Diptico.elegirSubRapido(n) else Diptico.elegirIndice(n) } }
                    }
                    TX(l.getOrNull(i)?.ayuda.orEmpty(), 26f, Modifier.fillMaxWidth(.8f).padding(start = esc.d(24), top = esc.d(10)), lineas = 2, interlineado = 32f)
                    Row(Modifier.padding(start = esc.d(24), top = esc.d(14)), horizontalArrangement = Arrangement.spacedBy(esc.d(30))) {
                        PistaBis("A", "Abrir", 28f); PistaBis("B", if (g >= 0) "Volver" else "Cerrar", 28f) { Diptico.cerrarPanel() }
                    }
                }
            }
        }
        if (e.desplegable >= 0) VentanaDesplegable(e)
    }
}

// ———————————————————————————— temas ————————————————————————————

@Composable
internal fun TemasBis(e: Estado, items: List<Diptico.ItemGaleria>, conPrevia: Boolean) {
    val pestanas = Diptico.pestanasGaleria(e.galeria)
    // En la fila de lomos la cruceta va de a uno.
    SideEffect { Teclas.columnasGaleria = 1 }
    Box(Modifier.fillMaxSize().sinCerrar()) {
        VentanaBis(e) { geo ->
            val esc = LocalEscala.current
            val b = LocalBis.current
            val w = anchoLienzo(); val h = altoLienzo()
            val it0 = items.getOrNull(e.indice)
            val estrecho = w < 1500f
            LomosVentana(items.mapIndexed { i, x -> LomoVentana(x.id + x.nombre, x.nombre + if (x.enUso) " ✓" else "", x.tema?.let { t -> Color(t.acento) } ?: x.color.takeIf { it != 0L }?.let { Color(it) } ?: colorLomo(i), if (x.detalle.startsWith("🔒")) Icono.CLAVE else null) },
                e.indice, geo, if (estrecho) 560f else 940f, if (estrecho) 620f else 940f, h - if (estrecho) 130f else 150f, h * .6f, { i -> Diptico.actualizar { it.copy(indice = i) } }) {
                if (it0 != null) {
                    val t = it0.tema
                    if (conPrevia) Box(Modifier.fillMaxWidth().weight(1f).padding(end = esc.d(if (estrecho) 0 else 60))) {
                        EnGrande(1.9f) { if (t != null) PreviaTemaVista(t, e.oscuro, e.extra.previaTema, animar = Estilo.efectosCompletos && animarUnRato(t.id + e.extra.previaTema)) else if (it0.id in WIDGETS_VIVOS) PreviaWidgetTienda(e, it0) }
                    } else if (t != null) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { DPartida(260f, Color(t.acento), Color(t.acento2)) }
                    } else Box(Modifier.weight(1f)) { if (it0.id in WIDGETS_VIVOS) EnGrande(2.2f) { PreviaWidgetTienda(e, it0) } }
                    Spacer(Modifier.height(esc.d(18)))
                    if (conPrevia && t != null) Row(horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                        VISTAS_PREVIA_TEMA.forEachIndexed { i, n ->
                            val on = i == e.extra.previaTema
                            Box(Modifier.clip(formaD(24f, false)).background(if (on) b.acento else b.sup).clickable { Diptico.fijarPreviaTema(i) }.padding(horizontal = esc.d(20), vertical = esc.d(8))) { TX(n, 25f, color = if (on) b.enAcento else b.texto, peso = FontWeight.Bold) }
                        }
                    }
                    TituloAjustado(it0.nombre, 64f, 36f, 1, Modifier.fillMaxWidth().padding(top = esc.d(12)))
                    if (it0.detalle.isNotBlank()) TX(it0.detalle, 28f, Modifier.padding(top = esc.d(6)), lineas = 3, interlineado = 35f)
                    if (t != null) TX("Efecto: " + efectoDicho(t), 27f, Modifier.padding(top = esc.d(8)), color = b.acento, lineas = 2, interlineado = 33f)
                    Row(Modifier.padding(top = esc.d(18)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(24))) {
                        BotonBis("A", if (it0.enUso) "En uso" else "Usar") { Diptico.aceptar() }
                        if (t != null) PistaBis("Y", if (e.extra.temaPrueba == t.id) "Quitar prueba" else "Probar 30 s", 27f) { Diptico.probarTema(t.id) }
                        if (!estrecho) PistaBis("X", "Personalizar", 27f) { Diptico.personalizarTemaElegido() }
                        PistaBis("B", "Volver", 27f) { Diptico.cerrarPanel() }
                    }
                }
            }
            CapaDelanteBis(geo, true)
            if (!estrecho) PestanaYoBis(e, geo, chica = true)
            // Los grupos de temas, con L1 y R1.
            val fila = rememberLazyListState()
            LaunchedEffect(e.galeriaPestana) { if (e.galeriaPestana in pestanas.indices) fila.animateScrollToItem(e.galeriaPestana) }
            Row(Modifier.align(Alignment.TopEnd).padding(top = esc.d(24), end = esc.d(MARGEN), start = esc.d(if (estrecho) MARGEN else 0f)).width(esc.d(if (estrecho) w - 2 * MARGEN else 1010f)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
                Box(Modifier.clickable { Diptico.cambiarPestanaGaleria(-1) }) { TeclaBis("L1") }
                LazyRow(Modifier.weight(1f), state = fila, horizontalArrangement = Arrangement.spacedBy(esc.d(4))) {
                    itemsIndexed(pestanas) { i, n ->
                        val on = i == e.galeriaPestana
                        Box(Modifier.height(esc.d(68)).clip(formaD(28f, false)).background(if (on) b.acento else Color.Transparent).clickable { Diptico.cambiarPestanaGaleria(i - e.galeriaPestana) }.padding(horizontal = esc.d(20)), contentAlignment = Alignment.Center) {
                            TX(n, 29f, color = if (on) b.enAcento else b.texto, peso = FontWeight.Bold)
                        }
                    }
                }
                Box(Modifier.clickable { Diptico.cambiarPestanaGaleria(1) }) { TeclaBis("R1") }
            }
            FiloBis(if (items.isEmpty()) 0f else e.indice / items.size.toFloat(), if (items.isEmpty()) 0f else (1f / items.size).coerceAtLeast(.02f), arriba = true)
        }
    }
}

/** Qué hace el tema en la pantalla, en palabras. */
private fun efectoDicho(t: Tema): String = when (efectoBis(t)) {
    "nieve" -> "se junta sobre las hojas y cuelga hielo de los lomos"
    "navidad" -> "luces en los bordes, esferas y un árbol en la bisagra"
    "anionuevo" -> "cuenta regresiva y fuegos artificiales"
    "lunar" -> "un dragón y faroles colgando"
    "marea" -> "el mar sube según tu batería"
    "lava" -> "hierve según el calor de la consola"
    "bosque" -> "enredaderas; luciérnagas de noche"
    "luna" -> "la luna de esta noche y estrellas colgando"
    "fogata" -> "crece con tu racha de días"
    "petalos" -> "pétalos que el viento barre al moverte"
    "burbujas" -> "burbujas, algas y peces"
    "lcd" -> "toda la pantalla en verdes de antes"
    "luces" -> "cada hoja es un tubo de neón"
    "murcielagos" -> "telarañas, arañas y calabazas"
    "volantines" -> "guirnaldas y volantines"
    else -> if (t.decor == "nada" || t.decor.isBlank()) "ninguno, cuida la batería" else "su decoración se mueve detrás de las hojas"
}

@Composable
internal fun DPartida(ancho: Float, a: Color, b: Color) {
    val esc = LocalEscala.current
    androidx.compose.foundation.Canvas(Modifier.size(esc.d(ancho), esc.d(ancho * .96f))) {
        val alto = size.height * .46f; val r = androidx.compose.ui.geometry.CornerRadius(alto)
        drawPath(androidx.compose.ui.graphics.Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, alto, topRightCornerRadius = r)) }, a)
        drawPath(androidx.compose.ui.graphics.Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, size.height - alto, size.width, size.height, bottomRightCornerRadius = r)) }, b)
    }
}

// ———————————————————————————— el menú de DIPPO ————————————————————————————

@Composable
internal fun MenuDippoBis(e: Estado, unica: Boolean) {
    val abierto = e.extra.menuDippo >= 0
    val mov = ajusteMovimiento()
    androidx.compose.animation.AnimatedVisibility(abierto, enter = entradaVentana(mov), exit = salidaVentana(mov)) {
        val opciones = remember(e.seleccionado?.clave, e.consolaSel, e.enSistemas, e.inicio, e.datos, e.tema) { Diptico.opcionesDippo(e) }
        val pie = Diptico.ajustesDippo(e)
        val sel = e.extra.menuDippo.coerceAtLeast(0)
        val c = if (e.enSistemas) Consolas.porId(e.consolaSel) else e.seleccionado?.let { Consolas.porId(it.consolaId) }
        val color = if (e.inicio == "widgets") null else if (e.enSistemas) plenoBis(c?.color ?: Color(0xFF6A3FC4)) else rememberColorJuego(e.seleccionado, c)
        val base = remember(Estilo.tema, e.oscuro) { evolucionaBis(Estilo.tema, e.oscuro) }
        val b = remember(base, color, e.extra.bisColor) { tinteBis(base, color, Estilo.tema.id, e.extra.bisColor) }
        val dicho = (opciones + pie).getOrNull(sel)?.ayuda.orEmpty()
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .42f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { Diptico.cerrarMenuDippo() }.testTag("menu-dippo")) {
            LienzoBoceto(if (unica) 1920f else 1240f, 1080f) {
                CompositionLocalProvider(LocalBis provides b) {
                    val esc = LocalEscala.current
                    val w = anchoLienzo(); val h = altoLienzo()
                    // Con ancho de sobra, DIPPO habla a la izquierda, en su propia hoja.
                    val aparte = w >= 1700f
                    if (aparte) Row(Modifier.align(Alignment.BottomStart).width(esc.d(w - 880f)).clip(formaD(170f, true)).background(b.fondo).padding(start = esc.d(56), end = esc.d(110), top = esc.d(44), bottom = esc.d(44)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(36))) {
                        cl.nikalbazu.diptico.bisa.AvatarBisa(210f * esc.factor, cara = CaraDippo.FELIZ)
                        Column { TX("DIPPO", 29f, color = b.acento, peso = FontWeight.Bold, traducir = false); TX(dicho, 42f, Modifier.padding(top = esc.d(10)), lineas = 5, interlineado = 52f) }
                    }
                    Column(Modifier.align(Alignment.BottomEnd).width(esc.d(if (aparte) 850f else w - 2 * MARGEN)).then(if (aparte) Modifier else Modifier.padding(end = esc.d(0))).heightIn(max = esc.d(h * .94f))
                        .clip(RoundedCornerShape(topStart = esc.d(150))).background(b.fondo2).sinCerrar().padding(start = esc.d(60), end = esc.d(40), top = esc.d(40), bottom = esc.d(30))) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(20)), modifier = Modifier.padding(start = esc.d(if (aparte) 24 else 60))) {
                            if (!aparte) cl.nikalbazu.diptico.bisa.AvatarBisa(120f * esc.factor, cara = CaraDippo.FELIZ)
                            Column {
                                TituloBis("¿En qué te ayudo?", 54f, traducir = true)
                                TX(if (aparte) (when (lugarDippo(e)) { "juego" -> e.seleccionado?.titulo; "consola" -> c?.bonito; "widgets" -> "Tus widgets"; else -> null }).orEmpty() else dicho, 28f, Modifier.padding(top = esc.d(4)), color = b.acento, lineas = if (aparte) 1 else 2, interlineado = 34f, traducir = !aparte)
                            }
                        }
                        Spacer(Modifier.height(esc.d(18)))
                        val lista = rememberLazyListState()
                        LaunchedEffect(sel) { if (sel in opciones.indices) lista.mostrar(sel) }
                        LazyColumn(state = lista, modifier = Modifier.weight(1f, fill = false).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(esc.d(2))) {
                            itemsIndexed(opciones) { i, o -> FilaBis(o, i == sel, b.acento, "dippo-$i") { Diptico.usarMenuDippo(i) } }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = esc.d(16)), horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                            pie.forEachIndexed { i, o ->
                                val on = sel == opciones.size + i
                                Column(Modifier.weight(if (i == 2) 1.7f else 1f).height(esc.d(98)).clip(formaD(28f, true)).background(if (on) b.acento else b.sup).clickable { Diptico.usarMenuDippo(opciones.size + i) }
                                    .padding(horizontal = esc.d(18), vertical = esc.d(12)), verticalArrangement = Arrangement.Center) {
                                    val t = if (on) b.enAcento else b.texto
                                    TX(o.titulo, 25f, color = t); if (o.valor.isNotEmpty()) TX(o.valor, 28f, color = t, peso = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
