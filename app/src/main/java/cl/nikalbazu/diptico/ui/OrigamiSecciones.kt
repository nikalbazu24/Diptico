package cl.nikalbazu.diptico.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.animation.Crossfade
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.data.Medio
import cl.nikalbazu.diptico.audio.Sonidos
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/*
 * Origami · las pestañas por dentro (fase 5). Cada pestaña tiene dos partes, como en el prototipo aprobado:
 *   el ESCENARIO (lo grande: la exposición del universo, la hoja de la colección, Studio con su vista previa, los ajustes)
 *   y el RIEL (las tarjetas de papel para elegir: universos, carpetas, categorías, fichas de Sistema).
 * En una pantalla el escenario va arriba y el riel abajo; en la Thor, el escenario arriba (CANVAS) y el riel abajo (CONTROL).
 * Dentro de un universo o una colección, y en Actividad, el escenario usa toda la pantalla («pleno»).
 * El estado (foco, vistas, filtros) vive en estado/OrigamiSecciones.kt.
 */

/** ¿La pestaña usa toda la pantalla (sin riel)? */
fun seccionPlena(seccion: Int, sv: OrigamiSecVista): Boolean =
    (seccion == 1 && sv.dentro) || (seccion == 2 && sv.cDentro) || seccion == 3 ||
        (seccion == 4 && OrigamiSec.CATEGORIAS.getOrNull(sv.est) == "look" && sv.estOpc >= 0)

/** El recorte del escenario pleno en una pantalla (deja ver las pestañas). */
private val formaPlena = GenericShape { s, _ ->
    val k = s.height / 1080f
    moveTo(338f * k, 0f); lineTo(s.width, 0f); lineTo(s.width, s.height); lineTo(300f * k, s.height); close()
}

private val formaEscenaRiel = GenericShape { s, _ ->
    val k = s.height / 704f
    moveTo(338f * k, 0f); lineTo(s.width, 0f); lineTo(s.width, s.height); lineTo(276f * k, s.height); close()
}

// ———————————————————————————— armados ————————————————————————————

/** Una pantalla: escenario (arriba o pleno) y riel abajo. Las pestañas, la marca, DIPPO y la guía las pone OrigamiUnica. */
@Composable
fun BoxScope.SeccionUnica(e: Estado, v: OrigamiVista) {
    val sv by OrigamiSec.vista.collectAsState()
    val esc = LocalEscala.current
    // Thor (3.0.7): en Estudio y Sistema la lista de categorías o fichas ya está en la pantalla de abajo; arriba no se repite.
    val sinRiel = LocalThorArriba.current && (v.seccion == 4 || v.seccion == 5) && !seccionPlena(v.seccion, sv)
    if (sinRiel) {
        Box(Modifier.fillMaxWidth().height(esc.d(1080)).clip(formaPlena)) {
            FondoSeccion(v.seccion)
            Box(Modifier.offset(y = esc.d(150)).fillMaxWidth().height(esc.d(704))) { EscenarioSeccion(e, v, sv, doble = false) }
        }
        return
    }
    val pleno = seccionPlena(v.seccion, sv)
    Box(Modifier.fillMaxWidth().height(esc.d(if (pleno) 1080 else 704)).clip(if (pleno) formaPlena else formaEscenaRiel)) {
        FondoSeccion(v.seccion)
        EscenarioSeccion(e, v, sv, doble = false)
    }
    if (!pleno) Box(Modifier.offset(esc.d(326), esc.d(634)).width(esc.d(1594)).height(esc.d(330))) {
        RielSeccion(e, v, sv, doble = false)
    }
}

/** Thor arriba (CANVAS): el escenario a pantalla completa. */
@Composable
fun BoxScope.SeccionArriba(e: Estado, v: OrigamiVista) {
    val sv by OrigamiSec.vista.collectAsState()
    FondoSeccion(v.seccion)
    EscenarioSeccion(e, v, sv, doble = true)
}

/** Thor abajo (CONTROL): el riel (o, dentro de un universo o una colección, los juegos). */
@Composable
fun BoxScope.SeccionAbajo(e: Estado, v: OrigamiVista) {
    val sv by OrigamiSec.vista.collectAsState()
    val esc = LocalEscala.current
    Box(Modifier.offset(esc.d(330), esc.d(36)).width(esc.d(880)).height(esc.d(900))) {
        RielSeccion(e, v, sv, doble = true)
    }
}

@Composable
private fun BoxScope.FondoSeccion(seccion: Int) {
    Box(Modifier.matchParentSize().drawWithCache {
        val base = OrigamiColor.grafito
        val g = Brush.radialGradient(listOf(lerp(base, Color.White, .08f), lerp(base, Color.Black, .25f)), Offset(size.width * .68f, size.height * .38f), size.width * .8f)
        onDrawBehind { drawRect(g); drawRect(pincelGrano(), alpha = .06f, blendMode = BlendMode.Overlay) }
    })
}

@Composable
private fun BoxScope.EscenarioSeccion(e: Estado, v: OrigamiVista, sv: OrigamiSecVista, doble: Boolean) {
    when (v.seccion) {
        1 -> if (sv.dentro) { if (doble) CineArriba(e, sv) else BibliotecaPlena(e, v, sv) } else ExposicionUniverso(e, sv, doble)
        2 -> if (sv.cDentro) { if (doble) PortadaColeccion(e, sv, doble = true) else MesaColeccion(e, v, sv, doble = false) } else PortadaColeccion(e, sv, doble)
        3 -> ActividadOrigami(e, v, sv, doble)
        4 -> EstudioEscenario(e, v, sv, doble)
        5 -> SistemaEscenario(e, v, sv, doble)
    }
}

@Composable
private fun BoxScope.RielSeccion(e: Estado, v: OrigamiVista, sv: OrigamiSecVista, doble: Boolean) {
    val foco = v.zona == "sec"
    when (v.seccion) {
        1 -> if (sv.dentro) { if (doble) BibliotecaAbajo(e, v, sv) } else RielUniversos(e, sv, foco, doble)
        2 -> if (sv.cDentro) { if (doble) MesaColeccion(e, v, sv, doble = true) } else RielColecciones(e, sv, foco, doble)
        3 -> if (doble) RielActividad(e, sv, foco)
        4 -> RielEstudio(e, sv, foco, doble)
        5 -> RielSistema(e, sv, foco, doble)
    }
}

// ———————————————————————————— piezas comunes ————————————————————————————

/** El rótulo de una zona con su contador («TUS UNIVERSOS · 3 DE 12»). */
@Composable
private fun KickerO(texto: String, modifier: Modifier = Modifier, px: Float = 17f) = RotuloOrigami(texto, modifier, px = px)

/**
 * Una tarjeta de papel recortada con su forma (la textura queda adentro: sin cuadrados asomando). Sube al elegirla.
 * [relleno]: el color del papel; elegida = acento.
 */
@Composable
fun TarjetaPapel(
    ancho: Float, alto: Float, elegida: Boolean, modifier: Modifier = Modifier, forma: Shape = formaHoja(.025f),
    relleno: Color = OrigamiColor.porcelana, conFoco: Boolean = true, alTocar: (() -> Unit)? = null,
    contenido: @Composable BoxScope.(Boolean) -> Unit,
) {
    val esc = LocalEscala.current
    val sube by animateFloatAsState(if (elegida) 1f else 0f, tween(duracionMovimiento(200)), label = "tarjeta")
    val acento = OrigamiColor.naranja
    val fondo = if (elegida && conFoco) acento else relleno
    Box(
        modifier.size(esc.d(ancho), esc.d(alto))
            .graphicsLayer {
                translationY = -sube * 10f * esc.factor * density
                shadowElevation = (8f + sube * 8f) * esc.factor * density; shape = forma; clip = true
            }
            .drawWithCache { val p = pincelPapel(); onDrawBehind { drawRect(fondo); drawRect(p, alpha = if (elegida && conFoco) .32f else .5f, blendMode = BlendMode.Multiply) } }
            .then(if (alTocar != null) Modifier.clickable(onClick = alTocar) else Modifier),
    ) { contenido(elegida && conFoco) }
}

/** Una carátula con la proporción de la caja de su consola. */
@Composable
private fun CajaO(j: Juego, ancho: Float, modifier: Modifier = Modifier, elegida: Boolean = false) {
    val esc = LocalEscala.current
    val c = Consolas.porId(j.consolaId)
    val prop = c?.caja?.let { (it.alto / it.ancho).coerceIn(.9f, 1.6f) } ?: 1.4f
    val forma = RoundedCornerShape(esc.d(5))
    Box(modifier.size(esc.d(ancho), esc.d(ancho * prop)).graphicsLayer { shadowElevation = 10f * esc.factor * density; shape = forma; clip = true }) {
        CaratulaOrigami(j, Modifier.fillMaxSize())
        if (elegida) Box(Modifier.fillMaxSize().border(esc.d(3), OrigamiColor.naranja, forma))
    }
}

private fun nombreMedioO(m: Medio?): String = when (m) {
    Medio.CD, Medio.DVD, Medio.BLURAY, Medio.MINIDISCO -> "Discos"
    Medio.UMD -> "UMD"
    Medio.TARJETA -> "Tarjetas"
    Medio.APP, Medio.MOVIL -> "Apps"
    Medio.ARCADE -> "Arcade"
    Medio.DISQUETE -> "Disquetes"
    Medio.TODOS, null -> "Todos tus universos"
    else -> "Cartuchos"
}

@Composable
private fun DatoO(valor: String, etiqueta: String) {
    Column {
        OT(valor, 52f, peso = FontWeight.Bold, traducir = false)
        OT(etiqueta, 22f, color = Color(0xFFBDB3A5), fam = "texto", peso = FontWeight.Medium)
    }
}

/** Botón de papel del escenario (Entrar, Ver más…). Solo con el dedo: con el mando se usa A sobre la tarjeta del riel. */
@Composable
private fun BotonPapelO(texto: String, principal: Boolean, modifier: Modifier = Modifier, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Row(
        modifier.clip(CircleShape).background(if (principal) OrigamiColor.porcelana else Color(0x33111416))
            .then(if (principal) Modifier else Modifier.border(esc.d(2), Color(0xCCF1E7D8), CircleShape))
            .clickable(onClick = alTocar).height(esc.d(52)).padding(horizontal = esc.d(30)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12)),
    ) {
        if (principal) IconoOrigami("jugar", 20f, OrigamiColor.naranja)
        OT(texto, 21f, color = if (principal) OrigamiColor.naranja else OrigamiColor.blanco, peso = FontWeight.Bold)
    }
}

private fun horasO(seg: Long): String = when {
    seg <= 0L -> "0 h"
    seg < 3600L -> "${seg / 60} min"
    else -> "${seg / 3600} h"
}

private fun cuandoO(ms: Long): String {
    if (ms <= 0L) return "nunca"
    val dias = ((System.currentTimeMillis() - ms) / 86_400_000L).toInt()
    return when { dias <= 0 -> "hoy"; dias == 1 -> "ayer"; dias < 7 -> "hace $dias días"; dias < 31 -> "hace ${dias / 7} sem."; else -> "hace ${dias / 30} meses" }
}

// ———————————————————————————— 1 · UNIVERSOS ————————————————————————————

@Composable
private fun BoxScope.ExposicionUniverso(e: Estado, sv: OrigamiSecVista, doble: Boolean) {
    val esc = LocalEscala.current
    val l = OrigamiSec.universos(e)
    val u = l.getOrNull(sv.u) ?: return
    val c = u.consola
    val seg = u.juegos.sumOf { e.datos[it.clave]?.tiempo ?: 0L }
    val ultimo = u.juegos.maxOfOrNull { e.datos[it.clave]?.ultimo ?: 0L } ?: 0L
    val color = c?.color ?: OrigamiColor.naranja
    // Un halo del color de la consola detrás de la exposición.
    Box(Modifier.matchParentSize().drawWithCache {
        val g = Brush.radialGradient(listOf(color.copy(alpha = .34f), Color.Transparent), Offset(size.width * .7f, size.height * (if (doble) .5f else .45f)), size.height * .62f)
        onDrawBehind { drawRect(g) }
    })
    val x = if (doble) 150f else 372f
    val y = if (doble) 200f else 104f
    Column(Modifier.offset(esc.d(x), esc.d(y)).widthIn(max = esc.d(if (doble) 820 else 640))) {
        KickerO("Universo · ${sv.u + 1} de ${l.size}")
        OT(nombreMedioO(c?.medio).uppercase(), 18f, color = Color(0xFFD9CFC1), fam = "mono", espaciado = 6f, traducir = false, modifier = Modifier.padding(top = esc.d(24)))
        OTItalica(u.nombre.uppercase(), if (u.nombre.length > 16) 62f else 80f, lineas = 2, sombra = Color(0x66000000), modifier = Modifier.padding(top = esc.d(6)))
        Row(Modifier.padding(top = esc.d(16)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
            Box(Modifier.clip(CircleShape).background(Color(0xFFE9DFCF)).padding(horizontal = esc.d(12), vertical = esc.d(3))) {
                OT(u.sigla, 16f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false)
            }
            val emu = c?.let { if (it.sinEmulador) "Se abren solos" else runCatching { Diptico.nombreEmulador(it) }.getOrNull()?.let { n -> "Se abre con $n" } }
            OT(emu ?: "Todos tus universos juntos", 19f, color = Color(0xFFD6CCBD), fam = "texto", peso = FontWeight.Medium, traducir = false)
        }
        Row(Modifier.padding(top = esc.d(26)), horizontalArrangement = Arrangement.spacedBy(esc.d(40))) {
            DatoO("${u.juegos.size}", "juegos")
            DatoO(horasO(seg), "jugadas")
            DatoO(cuandoO(ultimo), "última vez")
        }
        Row(Modifier.padding(top = esc.d(30)), horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
            BotonPapelO("Entrar", true) { OrigamiSec.entrarUniverso(); Origami.cambiar { it.copy(zona = "sec") } }
        }
    }
    // Tres carátulas abiertas en abanico (las más jugadas del universo).
    val muestra = remember(u.id, e.datos) { u.juegos.sortedByDescending { e.datos[it.clave]?.tiempo ?: 0L }.take(3) }
    Box(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(if (doble) 260 else 230), y = esc.d(if (doble) 240 else 110)).size(esc.d(520), esc.d(440))) {
        muestra.forEachIndexed { i, j ->
            val ang = listOf(-9f, 0f, 9f)[i.coerceAtMost(2)]
            Box(Modifier.offset(esc.d(40 + i * 130), esc.d(if (i == 1) 0 else 40)).rotate(ang).zIndex(if (i == 1) 2f else 1f)) {
                CajaO(j, 220f)
            }
        }
        if (muestra.isEmpty()) GrullaOrigami(color, Modifier.fillMaxSize(.8f).align(Alignment.Center))
    }
}

@Composable
private fun BoxScope.RielUniversos(e: Estado, sv: OrigamiSecVista, foco: Boolean, doble: Boolean) {
    val esc = LocalEscala.current
    val l = OrigamiSec.universos(e)
    KickerO("Tus universos", Modifier.offset(esc.d(0), esc.d(0)))
    RielTarjetas(l.size, sv.u, doble, foco, ancho = 208f, alto = if (doble) 176f else 196f) { i, elegida ->
        val u = l[i]
        TarjetaPapel(208f, if (doble) 176f else 196f, elegida, conFoco = foco, alTocar = {
            if (sv.u == i) { OrigamiSec.entrarUniverso(); Origami.cambiar { it.copy(zona = "sec") } }
            else { OrigamiSec.cambiar { it.copy(u = i) }; Origami.cambiar { it.copy(zona = "sec") } }
        }) { sel ->
            Box(Modifier.fillMaxWidth().height(esc.d(58)).background(u.consola?.color ?: Color(0xFF9C8B6E)))
            Column(Modifier.padding(start = esc.d(18), top = esc.d(if (doble) 62 else 70), end = esc.d(12))) {
                OT(u.sigla, if (u.sigla.length > 5) 30f else 38f, color = if (sel) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false)
                OT(u.nombre, 15f, color = if (sel) Color(0xFF2A160A) else Color(0xFF4A433B), fam = "texto", lineas = 1, traducir = false)
            }
            OT("${u.juegos.size} JUEGOS", 13f, color = if (sel) Color(0xFF2A160A) else Color(0xFF6F6458), fam = "mono", traducir = false,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = esc.d(18), bottom = esc.d(12)))
        }
    }
}

/**
 * Las tarjetas del riel: en una pantalla, una fila que se desliza; en la Thor, una rejilla de cuatro columnas.
 * El foco siempre queda a la vista (con margen arriba para que la tarjeta elegida suba sin cortarse).
 */
@Composable
private fun BoxScope.RielTarjetas(n: Int, sel: Int, doble: Boolean, foco: Boolean, ancho: Float, alto: Float, tarjeta: @Composable (Int, Boolean) -> Unit) {
    val esc = LocalEscala.current
    if (!doble) {
        val st = rememberLazyListState()
        LaunchedEffect(sel) { st.animateScrollToItem((sel - 2).coerceAtLeast(0)) }
        LazyRow(
            Modifier.offset(y = esc.d(26)).fillMaxWidth().height(esc.d(alto + 46)), state = st,
            contentPadding = PaddingValues(start = esc.d(4), end = esc.d(80), top = esc.d(20), bottom = esc.d(14)),
            horizontalArrangement = Arrangement.spacedBy(esc.d(16)),
        ) { items(n) { i -> tarjeta(i, i == sel) } }
    } else {
        val st = rememberLazyGridState()
        LaunchedEffect(sel) { st.animateScrollToItem((sel - 4).coerceAtLeast(0)) }
        LazyVerticalGrid(
            GridCells.Fixed(4), Modifier.offset(y = esc.d(30)).fillMaxWidth().height(esc.d(800)), state = st,
            contentPadding = PaddingValues(top = esc.d(16), bottom = esc.d(40), end = esc.d(6)),
            horizontalArrangement = Arrangement.spacedBy(esc.d(14)), verticalArrangement = Arrangement.spacedBy(esc.d(22)),
        ) { items(n) { i -> tarjeta(i, i == sel) } }
    }
}

// —— dentro de un universo ——

@Composable
private fun BoxScope.CabeceraBiblioteca(e: Estado, v: OrigamiVista, sv: OrigamiSecVista, modifier: Modifier, conTitulo: Boolean) {
    val esc = LocalEscala.current
    val u = OrigamiSec.universoActual(e) ?: return
    val lista = OrigamiSec.listaAdentro(e)
    Column(modifier) {
        if (conTitulo) {
            KickerO("${u.sigla} · ${lista.size} ${if (lista.size == 1) "juego" else "juegos"}")
            OTItalica(u.nombre.uppercase(), 56f, sombra = Color(0x66000000), modifier = Modifier.padding(top = esc.d(10)))
        }
        // Thor (3.0.7): las vistas, los filtros y «‹ Universos» están en la pantalla de abajo; arriba no se repiten.
        if (LocalThorArriba.current) {
            OT("VISTA ${OrigamiSec.NOMBRE_MODO.getValue(sv.modo).uppercase()} · ${OrigamiSec.NOMBRE_FILTRO.getValue(sv.filtro).uppercase()} · SE CAMBIA ABAJO",
                14f, color = Color(0xFFBDB3A5), fam = "mono", espaciado = 2.4f, modifier = Modifier.padding(top = esc.d(if (conTitulo) 16 else 0)))
            return@Column
        }
        Row(Modifier.padding(top = esc.d(if (conTitulo) 16 else 0)), horizontalArrangement = Arrangement.spacedBy(esc.d(8)), verticalAlignment = Alignment.CenterVertically) {
            // Para salir con el dedo (B también sale): vuelve a la lista de universos, con este enfocado.
            ChipO("‹  Universos", puesto = true, enfocado = false) { Sonidos.atras(); OrigamiSec.salirAdentro(); Origami.cambiar { it.copy(zona = "sec") } }
            Box(Modifier.padding(horizontal = esc.d(10)).size(esc.d(2), esc.d(28)).background(Color(0x4DF1E7D8)))
            OrigamiSec.MODOS.forEachIndexed { i, m -> ChipO(OrigamiSec.NOMBRE_MODO.getValue(m), sv.modo == m, sv.barra == i && v.zona == "sec") {
                OrigamiSec.cambiar { it.copy(modo = m, a = 0, barra = -1) }; Origami.cambiar { it.copy(zona = "sec") } } }
            Box(Modifier.padding(horizontal = esc.d(10)).size(esc.d(2), esc.d(28)).background(Color(0x4DF1E7D8)))
            OrigamiSec.FILTROS.forEachIndexed { i, f -> ChipO(OrigamiSec.NOMBRE_FILTRO.getValue(f), sv.filtro == f, sv.barra == OrigamiSec.MODOS.size + i && v.zona == "sec") {
                OrigamiSec.cambiar { it.copy(filtro = f, a = 0, barra = -1) }; Origami.cambiar { it.copy(zona = "sec") } } }
        }
    }
}

@Composable
private fun ChipO(texto: String, puesto: Boolean, enfocado: Boolean, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Box(
        Modifier.height(esc.d(44)).clip(CircleShape)
            .background(if (puesto) OrigamiColor.porcelana else Color.Transparent)
            .border(esc.d(if (enfocado) 3 else 2), if (enfocado) OrigamiColor.naranja else if (puesto) OrigamiColor.porcelana else Color(0x59F1E7D8), CircleShape)
            .clickable(onClick = alTocar).padding(horizontal = esc.d(18)),
        contentAlignment = Alignment.Center,
    ) { OT(texto, 17f, color = if (puesto) OrigamiColor.tinta else OrigamiColor.blanco, peso = FontWeight.SemiBold) }
}

/** Una pantalla: cabecera arriba y los juegos en la vista elegida, a pantalla completa. */
@Composable
private fun BoxScope.BibliotecaPlena(e: Estado, v: OrigamiVista, sv: OrigamiSecVista) {
    val esc = LocalEscala.current
    if (sv.modo == "cine") { CinePleno(e, v, sv); return }
    CabeceraBiblioteca(e, v, sv, Modifier.offset(esc.d(372), esc.d(96)), conTitulo = true)
    Box(Modifier.offset(esc.d(352), esc.d(300)).width(esc.d(1540)).height(esc.d(680))) {
        VistaJuegos(e, v, sv, doble = false)
    }
}

/** Thor abajo: cabecera compacta y los juegos. */
@Composable
private fun BoxScope.BibliotecaAbajo(e: Estado, v: OrigamiVista, sv: OrigamiSecVista) {
    val esc = LocalEscala.current
    val u = OrigamiSec.universoActual(e) ?: return
    KickerO("${u.sigla} · ${OrigamiSec.listaAdentro(e).size} juegos")
    CabeceraBiblioteca(e, v, sv, Modifier.offset(y = esc.d(36)), conTitulo = false)
    Box(Modifier.offset(y = esc.d(100)).fillMaxWidth().height(esc.d(800))) { VistaJuegos(e, v, sv, doble = true) }
}

/** Los juegos en una de las cinco vistas. Tocar uno lo elige; tocarlo de nuevo abre su ficha. */
@Composable
private fun BoxScope.VistaJuegos(e: Estado, v: OrigamiVista, sv: OrigamiSecVista, doble: Boolean) {
    val esc = LocalEscala.current
    val lista = OrigamiSec.listaAdentro(e)
    val foco = v.zona == "sec" && sv.barra < 0
    val cols = OrigamiSec.columnas(sv.modo, doble)
    fun tocar(i: Int) {
        Origami.cambiar { it.copy(zona = "sec") }
        if (sv.a == i && sv.barra < 0) OrigamiSec.abrirFicha(lista[i].clave) else OrigamiSec.cambiar { it.copy(a = i, barra = -1) }
    }
    if (lista.isEmpty()) {
        Column(Modifier.padding(top = esc.d(40))) {
            OT("Nada por aquí", 34f, peso = FontWeight.Bold)
            OT(if (sv.filtro == "todos") "Este universo no tiene juegos." else "Ningún juego cumple el filtro «${OrigamiSec.NOMBRE_FILTRO[sv.filtro]}».", 20f,
                color = Color(0xFFBDB3A5), fam = "texto", modifier = Modifier.padding(top = esc.d(10)))
        }
        return
    }
    val desvanecer = Modifier.graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }.drawWithCache {
        val g = Brush.verticalGradient(0f to Color.Transparent, .04f to Color.Black, .94f to Color.Black, 1f to Color.Transparent)
        onDrawWithContent { drawContent(); drawRect(g, blendMode = BlendMode.DstIn) }
    }
    when (sv.modo) {
        "estante" -> {
            val filas = lista.chunked(cols)
            val st = rememberLazyListState()
            LaunchedEffect(sv.a, cols) { st.animateScrollToItem((sv.a / cols - 1).coerceAtLeast(0)) }
            LazyColumn(Modifier.fillMaxSize().then(desvanecer), state = st, contentPadding = PaddingValues(top = esc.d(24), bottom = esc.d(60))) {
                itemsIndexed(filas) { f, fila ->
                    Box(Modifier.fillMaxWidth().height(esc.d(if (doble) 250 else 300))) {
                        // La repisa de papel.
                        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(esc.d(22)).graphicsLayer { shadowElevation = 6f * esc.factor * density }
                            .drawWithCache { val p = pincelPapel(); onDrawBehind { drawRect(Color(0xFFD9C9B3)); drawRect(p, alpha = .5f, blendMode = BlendMode.Multiply) } })
                        Row(Modifier.align(Alignment.BottomStart).padding(start = esc.d(18), bottom = esc.d(22)), horizontalArrangement = Arrangement.spacedBy(esc.d(if (doble) 14 else 22)), verticalAlignment = Alignment.Bottom) {
                            fila.forEachIndexed { k, j ->
                                val i = f * cols + k
                                val el = i == sv.a && foco
                                val sube by animateFloatAsState(if (el) 1f else 0f, tween(duracionMovimiento(180)), label = "libro")
                                Box(Modifier.graphicsLayer { translationY = -sube * 14f * esc.factor * density; rotationZ = -sube * 1.5f }.clickable { tocar(i) }) {
                                    CajaO(j, if (doble) 120f else 170f, elegida = el)
                                }
                            }
                        }
                    }
                }
            }
        }
        "galeria" -> {
            val st = rememberLazyGridState()
            LaunchedEffect(sv.a) { st.animateScrollToItem((sv.a - cols).coerceAtLeast(0)) }
            LazyVerticalGrid(GridCells.Fixed(cols), Modifier.fillMaxSize().then(desvanecer), state = st,
                contentPadding = PaddingValues(top = esc.d(24), bottom = esc.d(60), end = esc.d(10)),
                horizontalArrangement = Arrangement.spacedBy(esc.d(22)), verticalArrangement = Arrangement.spacedBy(esc.d(26))) {
                itemsIndexed(lista, key = { _, j -> j.clave }) { i, j ->
                    val el = i == sv.a && foco
                    val forma = RoundedCornerShape(esc.d(8))
                    Box(Modifier.fillMaxWidth().height(esc.d(if (doble) 240 else 280))
                        .graphicsLayer { translationY = if (el) -6f * esc.factor * density else 0f; shadowElevation = 12f * esc.factor * density; shape = forma; clip = true }
                        .clickable { tocar(i) }) {
                        if (Marcos.de(j.clave, "galeria") != null) ImagenMarco(j, "galeria", Modifier.fillMaxSize(), maxLado = 640)
                        else if (j.arte != null || j.portada != null) ArteJuego(j, preferirArte = true, maxLado = 640, modifier = Modifier.fillMaxSize())
                        else PaisajeOrigami(paletaDe(colorJuego(j)), j.clave.hashCode(), Modifier.fillMaxSize())
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, .5f to Color.Transparent, 1f to Color(0xE60A0A0C))))
                        Column(Modifier.align(Alignment.BottomStart).padding(esc.d(18))) {
                            OT(Consolas.porId(j.consolaId)?.nombre?.uppercase() ?: "", 12f, color = Color(0xFFF3C94B), fam = "mono", espaciado = 3f, traducir = false)
                            OT(j.titulo, 24f, peso = FontWeight.Bold, lineas = 2, traducir = false)
                        }
                        if (el) Box(Modifier.fillMaxSize().border(esc.d(3), OrigamiColor.naranja, forma))
                    }
                }
            }
        }
        "archivo" -> {
            val st = rememberLazyListState()
            LaunchedEffect(sv.a) { st.animateScrollToItem((sv.a - 3).coerceAtLeast(0)) }
            LazyColumn(Modifier.fillMaxSize().then(desvanecer), state = st, contentPadding = PaddingValues(top = esc.d(20), bottom = esc.d(60)),
                verticalArrangement = Arrangement.spacedBy(esc.d(4))) {
                itemsIndexed(lista, key = { _, j -> j.clave }) { i, j ->
                    val el = i == sv.a && foco
                    val d = e.datos[j.clave]
                    Row(Modifier.fillMaxWidth().height(esc.d(76)).clip(RoundedCornerShape(esc.d(6)))
                        .background(if (el) OrigamiColor.naranja else Color(0x8C111416)).clickable { tocar(i) }.padding(horizontal = esc.d(16)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
                        Box(Modifier.size(esc.d(46), esc.d(60)).clip(RoundedCornerShape(esc.d(4)))) { CaratulaOrigami(j, Modifier.fillMaxSize()) }
                        Column(Modifier.weight(1f)) {
                            OT(j.titulo, 22f, color = if (el) Color(0xFF1A0F08) else OrigamiColor.blanco, peso = FontWeight.Bold, traducir = false)
                            OT(Consolas.porId(j.consolaId)?.bonito ?: "", 15f, color = if (el) Color(0xFF2A160A) else Color(0xFFA39A8C), fam = "texto", traducir = false)
                        }
                        if (d?.favorito == true) IconoOrigami("favoritoLleno", 22f, if (el) Color(0xFF1A0F08) else OrigamiColor.naranja)
                        OT(horasO(d?.tiempo ?: 0L), 16f, color = if (el) Color(0xFF2A160A) else Color(0xFFE9E0D2), fam = "mono", traducir = false, modifier = Modifier.width(esc.d(110)))
                        OT(cuandoO(d?.ultimo ?: 0L), 16f, color = if (el) Color(0xFF2A160A) else Color(0xFFA39A8C), fam = "mono", traducir = false, modifier = Modifier.width(esc.d(170)))
                    }
                }
            }
        }
        "mosaico" -> {
            val st = rememberLazyGridState()
            LaunchedEffect(sv.a) { st.animateScrollToItem((sv.a - cols).coerceAtLeast(0)) }
            LazyVerticalGrid(GridCells.Fixed(cols), Modifier.fillMaxSize().then(desvanecer), state = st,
                contentPadding = PaddingValues(top = esc.d(20), bottom = esc.d(60), end = esc.d(10)),
                horizontalArrangement = Arrangement.spacedBy(esc.d(12)), verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
                itemsIndexed(lista, key = { _, j -> j.clave }) { i, j ->
                    val el = i == sv.a && foco
                    val forma = RoundedCornerShape(esc.d(5))
                    Box(Modifier.fillMaxWidth().height(esc.d(if (doble) 260 else 300)).graphicsLayer { shape = forma; clip = true; shadowElevation = 8f * esc.factor * density }
                        .clickable { tocar(i) }) {
                        CaratulaOrigami(j, Modifier.fillMaxSize())
                        if (el) Box(Modifier.fillMaxSize().border(esc.d(4), OrigamiColor.naranja, forma))
                    }
                }
            }
        }
        else -> { // cine
            val st = rememberLazyListState()
            LaunchedEffect(sv.a) { st.animateScrollToItem((sv.a - 4).coerceAtLeast(0)) }
            Row(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.width(esc.d(if (doble) 880 else 520)).fillMaxHeight().then(desvanecer), state = st,
                    contentPadding = PaddingValues(top = esc.d(16), bottom = esc.d(60)), verticalArrangement = Arrangement.spacedBy(esc.d(2))) {
                    itemsIndexed(lista, key = { _, j -> j.clave }) { i, j ->
                        val el = i == sv.a && foco
                        Row(Modifier.fillMaxWidth().height(esc.d(58)).clip(RoundedCornerShape(esc.d(6))).background(if (el) OrigamiColor.porcelana else Color.Transparent)
                            .clickable { tocar(i) }.padding(horizontal = esc.d(16)), verticalAlignment = Alignment.CenterVertically) {
                            OT((i + 1).toString().padStart(2, '0'), 15f, color = if (el) OrigamiColor.naranja else Color(0xFF8B8378), fam = "mono", traducir = false, modifier = Modifier.width(esc.d(50)))
                            OT(j.titulo, 21f, color = if (el) OrigamiColor.tinta else OrigamiColor.blanco, peso = if (el) FontWeight.Bold else FontWeight.Medium, traducir = false)
                        }
                    }
                }
                if (!doble) lista.getOrNull(sv.a)?.let { j ->
                    Box(Modifier.padding(start = esc.d(40), top = esc.d(10)).width(esc.d(960)).height(esc.d(560)).graphicsLayer { shadowElevation = 20f * esc.factor * density; shape = RoundedCornerShape(esc.d(10)); clip = true }) {
                        EscenaOrigami(j, paletaDe(colorJuego(j)), Modifier.fillMaxSize(), figuraX = .66f, figuraAncho = .44f)
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, .55f to Color.Transparent, 1f to Color(0xE60A0A0C))))
                        Column(Modifier.align(Alignment.BottomStart).padding(esc.d(28))) {
                            OT(Consolas.porId(j.consolaId)?.bonito ?: "", 16f, color = Color(0xFFF3C94B), fam = "mono", traducir = false)
                            OTItalica(j.titulo.uppercase(), 48f, lineas = 2, sombra = Color(0x88000000))
                        }
                    }
                }
            }
        }
    }
}

/** Thor arriba, dentro de un universo: el juego enfocado en grande. */
@Composable
private fun BoxScope.CineArriba(e: Estado, sv: OrigamiSecVista) {
    val esc = LocalEscala.current
    val j = OrigamiSec.listaAdentro(e).getOrNull(sv.a) ?: return
    val p = paletaOrigami(j)
    FondoCine(j, p)
    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to Color(0xE6111416), .45f to Color(0x99111416), .75f to Color.Transparent)))
    val d = e.datos[j.clave]
    Column(Modifier.offset(esc.d(150), esc.d(220)).widthIn(max = esc.d(860))) {
        KickerO(OrigamiSec.universoActual(e)?.nombre ?: "Universo")
        OTItalica(j.titulo.uppercase(), if (j.titulo.length > 22) 70f else 92f, lineas = 3, sombra = p.sombraTitulo, modifier = Modifier.padding(top = esc.d(24)))
        Row(Modifier.padding(top = esc.d(30)), horizontalArrangement = Arrangement.spacedBy(esc.d(44))) {
            DatoO(horasO(d?.tiempo ?: 0L), "jugadas")
            DatoO(cuandoO(d?.ultimo ?: 0L), "última vez")
            DatoO(if (d?.favorito == true) "Sí" else "No", "favorito")
        }
        OT("A: FICHA · X: FICHA · Y: FAVORITO", 15f, color = Color(0xFFA39A8C), fam = "mono", espaciado = 2f, traducir = false, modifier = Modifier.padding(top = esc.d(30)))
    }
}

/**
 * El fondo de la vista Cine (3.0.5): a pantalla completa y a 1920 px (ya no pixelado). Según Estudio › Fondo de Cine:
 * la imagen del juego con su encuadre de Cine, el paisaje de papel, la portada desenfocada o una imagen tuya.
 */
@Composable
private fun BoxScope.FondoCine(j: Juego, p: PaletaOrigami) {
    when (Marcos.fondoCine) {
        "papel" -> {
            PaisajeOrigami(p, j.clave.hashCode(), Modifier.matchParentSize())
            Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(.42f).fillMaxHeight(.8f)) { GrullaOrigami(p.grulla, Modifier.fillMaxSize()) }
        }
        "desenfoque" -> Box(Modifier.matchParentSize()) { FondoDesenfocado(j.portada ?: j.arte, oscurecer = .25f) }
        "tuya" -> {
            val img = rememberImagen(Marcos.fondoCineUri.takeIf { it.isNotBlank() }?.let(android.net.Uri::parse), 1920)
            if (img != null) Image(img, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop, filterQuality = FilterQuality.High)
            else EscenaOrigami(j, p, Modifier.matchParentSize(), figuraX = .66f, figuraAncho = .46f, formato = "cine")
        }
        else -> EscenaOrigami(j, p, Modifier.matchParentSize(), figuraX = .66f, figuraAncho = .46f, formato = "cine")
    }
}

/** La vista Cine en una pantalla: el juego enfocado de fondo a pantalla completa, la lista a la izquierda y su nombre abajo. */
@Composable
private fun BoxScope.CinePleno(e: Estado, v: OrigamiVista, sv: OrigamiSecVista) {
    val esc = LocalEscala.current
    val lista = OrigamiSec.listaAdentro(e)
    val j = lista.getOrNull(sv.a)
    val foco = v.zona == "sec" && sv.barra < 0
    if (j != null) {
        val p = paletaOrigami(j)
        Crossfade(j.clave, Modifier.matchParentSize(), animationSpec = tween(duracionMovimiento(380)), label = "fondo-cine") { _ ->
            Box(Modifier.fillMaxSize()) { FondoCine(j, p) }
        }
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to Color(0xF2111416), .36f to Color(0xB3111416), .62f to Color(0x33111416), 1f to Color.Transparent)))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color(0x99111416), .22f to Color.Transparent, .6f to Color.Transparent, 1f to Color(0xE60A0A0C))))
    }
    CabeceraBiblioteca(e, v, sv, Modifier.offset(esc.d(372), esc.d(70)), conTitulo = true)
    if (lista.isEmpty()) return
    val st = rememberLazyListState()
    LaunchedEffect(sv.a) { st.animateScrollToItem((sv.a - 4).coerceAtLeast(0)) }
    LazyColumn(Modifier.offset(esc.d(352), esc.d(300)).width(esc.d(560)).height(esc.d(700)), state = st,
        contentPadding = PaddingValues(top = esc.d(10), bottom = esc.d(60)), verticalArrangement = Arrangement.spacedBy(esc.d(2))) {
        itemsIndexed(lista, key = { _, x -> x.clave }) { i, x ->
            val el = i == sv.a && foco
            val puesto = i == sv.a
            Row(Modifier.fillMaxWidth().height(esc.d(60)).clip(RoundedCornerShape(esc.d(6)))
                .background(if (el) OrigamiColor.porcelana else if (puesto) Color(0x33F1E7D8) else Color.Transparent)
                .clickable {
                    Origami.cambiar { it.copy(zona = "sec") }
                    if (sv.a == i && sv.barra < 0) OrigamiSec.abrirFicha(x.clave) else OrigamiSec.cambiar { it.copy(a = i, barra = -1) }
                }.padding(horizontal = esc.d(18)), verticalAlignment = Alignment.CenterVertically) {
                OT((i + 1).toString().padStart(2, '0'), 15f, color = if (el) OrigamiColor.naranja else Color(0xFF8B8378), fam = "mono", traducir = false, modifier = Modifier.width(esc.d(50)))
                OT(x.titulo, 22f, color = if (el) OrigamiColor.tinta else OrigamiColor.blanco, peso = if (puesto) FontWeight.Bold else FontWeight.Medium, traducir = false, lineas = 1)
            }
        }
    }
    if (j == null) return
    val d = e.datos[j.clave]
    val logoMarco = Marcos.de(j.clave, "logo")
    val logo = if (logoMarco == null) rememberImagen(j.logo, 900) else null
    Column(Modifier.align(Alignment.BottomEnd).padding(end = esc.d(90), bottom = esc.d(96)).width(esc.d(860)), horizontalAlignment = Alignment.End) {
        OT(Consolas.porId(j.consolaId)?.bonito?.uppercase() ?: "", 17f, color = Color(0xFFF3C94B), fam = "mono", espaciado = 3f, traducir = false)
        Box(Modifier.padding(top = esc.d(16)), contentAlignment = Alignment.BottomEnd) {
            when {
                logoMarco != null -> ImagenMarco(j, "logo", Modifier.size(esc.d(600), esc.d(200)), maxLado = 900)
                logo != null -> Image(logo, j.titulo, Modifier.widthIn(max = esc.d(620)).heightIn(max = esc.d(220)), contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomEnd, filterQuality = FilterQuality.High)
                else -> OTItalica(j.titulo.uppercase(), if (j.titulo.length > 22) 64f else 86f, lineas = 2, sombra = Color(0x99000000), centrado = false)
            }
        }
        Row(Modifier.padding(top = esc.d(22)), horizontalArrangement = Arrangement.spacedBy(esc.d(40))) {
            DatoO(horasO(d?.tiempo ?: 0L), "jugadas")
            DatoO(cuandoO(d?.ultimo ?: 0L), "última vez")
        }
        OT("A · FICHA   Y · FAVORITO   ✎ EDITAR › CINE", 14f, color = Color(0xFFCFC5B6), fam = "mono", espaciado = 2f, traducir = false, modifier = Modifier.padding(top = esc.d(20)))
    }
}

// ———————————————————————————— 2 · COLECCIONES ————————————————————————————

private val COLORES_CARPETA = listOf(Color(0xFFE9DFCF), Color(0xFF153B37), Color(0xFFE2C79A), Color(0xFF6B3A2E), Color(0xFF2F3B52), Color(0xFFD9C9B3))

@Composable
private fun BoxScope.PortadaColeccion(e: Estado, sv: OrigamiSecVista, doble: Boolean) {
    val esc = LocalEscala.current
    val l = OrigamiSec.colecciones(e)
    val c = l.getOrNull(sv.c) ?: return
    val x = if (doble) 150f else 372f
    val y = if (doble) 200f else 104f
    Column(Modifier.offset(esc.d(x), esc.d(y)).widthIn(max = esc.d(700))) {
        KickerO(if (c.id == null) "Nueva" else if (c.auto) "Colección automática" else "Tu colección")
        OTItalica(c.nombre.uppercase(), if (c.nombre.length > 14) 64f else 84f, lineas = 2, sombra = Color(0x66000000), modifier = Modifier.padding(top = esc.d(24)))
        if (c.id == null) OT("Ponle un nombre y agrega juegos desde su ficha (Colección) o desde el menú ··· del Inicio.", 21f, color = Color(0xFFD6CCBD),
            fam = "texto", lineas = 3, modifier = Modifier.padding(top = esc.d(20)))
        else {
            val seg = c.juegos.sumOf { e.datos[it.clave]?.tiempo ?: 0L }
            Row(Modifier.padding(top = esc.d(26)), horizontalArrangement = Arrangement.spacedBy(esc.d(40))) {
                DatoO("${c.juegos.size}", if (c.juegos.size == 1) "juego" else "juegos")
                DatoO(horasO(seg), "jugadas")
                DatoO("${c.juegos.map { it.consolaId }.distinct().size}", "universos")
            }
        }
        Row(Modifier.padding(top = esc.d(30))) {
            BotonPapelO(if (c.id == null) "Crear" else "Abrir", true) { OrigamiSec.abrirColeccion(); Origami.cambiar { it.copy(zona = "sec") } }
        }
    }
    // Las carátulas pegadas con cinta, un poco desordenadas.
    Box(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(if (doble) 220 else 190), y = esc.d(if (doble) 220 else 90)).size(esc.d(640), esc.d(480))) {
        c.juegos.take(5).forEachIndexed { i, j ->
            val (dx, dy, ang) = listOf(Triple(0f, 40f, -6f), Triple(170f, 0f, 3f), Triple(340f, 50f, -2f), Triple(90f, 200f, 4f), Triple(280f, 230f, -5f))[i]
            Box(Modifier.offset(esc.d(dx), esc.d(dy)).rotate(ang)) { PegadaO(j, 180f) }
        }
    }
}

/** Una carátula pegada con un trozo de cinta. */
@Composable
private fun PegadaO(j: Juego, ancho: Float, elegida: Boolean = false) {
    val esc = LocalEscala.current
    Box {
        CajaO(j, ancho, elegida = elegida)
        Box(Modifier.align(Alignment.TopCenter).offset(y = -esc.d(10)).size(esc.d(ancho * .46f), esc.d(26)).rotate(-4f).background(Color(0xB3EADFC6)))
    }
}

@Composable
private fun BoxScope.RielColecciones(e: Estado, sv: OrigamiSecVista, foco: Boolean, doble: Boolean) {
    val esc = LocalEscala.current
    val l = OrigamiSec.colecciones(e)
    KickerO("Tus colecciones")
    RielTarjetas(l.size, sv.c, doble, foco, ancho = 230f, alto = 196f) { i, elegida ->
        val c = l[i]
        val col = COLORES_CARPETA[i % COLORES_CARPETA.size]
        val oscuro = col.red + col.green + col.blue < 1.2f
        CarpetaO(c, col, oscuro, elegida && foco, Modifier.clickable {
            Origami.cambiar { it.copy(zona = "sec") }
            if (sv.c == i) OrigamiSec.abrirColeccion() else OrigamiSec.cambiar { it.copy(c = i) }
        })
    }
}

/** Una carpeta de papel con su lengüeta (la textura recortada con su forma). */
@Composable
private fun CarpetaO(c: ColeccionOrigami, col: Color, oscuro: Boolean, elegida: Boolean, modifier: Modifier) {
    val esc = LocalEscala.current
    val sube by animateFloatAsState(if (elegida) 1f else 0f, tween(duracionMovimiento(200)), label = "carpeta")
    val color = if (elegida) OrigamiColor.naranja else col
    val texto = if (elegida || !oscuro) OrigamiColor.tinta else OrigamiColor.blanco
    val forma = remember {
        GenericShape { s, _ ->
            val t = s.height * .13f
            moveTo(0f, s.height); lineTo(0f, t * .9f); lineTo(s.width * .03f, 0f); lineTo(s.width * .42f, 0f); lineTo(s.width * .46f, t)
            lineTo(s.width, t * 1.06f); lineTo(s.width * .99f, s.height); close()
        }
    }
    Box(
        modifier.size(esc.d(230), esc.d(196))
            .graphicsLayer { translationY = -sube * 12f * esc.factor * density; shadowElevation = 10f * esc.factor * density; shape = forma; clip = true }
            .drawWithCache { val p = pincelPapel(); onDrawBehind { drawRect(color); drawRect(p, alpha = .42f, blendMode = BlendMode.Multiply) } },
    ) {
        Column(Modifier.padding(start = esc.d(18), top = esc.d(40), end = esc.d(14))) {
            if (c.auto) OT("AUTOMÁTICA", 11f, color = texto.copy(alpha = .7f), fam = "mono", espaciado = 2.4f)
            OT(if (c.id == null) "+ ${c.nombre}" else c.nombre, 22f, color = texto, peso = FontWeight.Bold, lineas = 2, traducir = c.auto || c.id == null)
        }
        if (c.id != null) OT("${c.juegos.size} JUEGOS", 12f, color = texto.copy(alpha = .75f), fam = "mono", traducir = false,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = esc.d(18), bottom = esc.d(14)))
        Row(Modifier.align(Alignment.BottomEnd).padding(end = esc.d(12), bottom = esc.d(10)), horizontalArrangement = Arrangement.spacedBy(esc.d(5))) {
            c.juegos.take(3).forEach { j -> Box(Modifier.size(esc.d(32)).clip(RoundedCornerShape(esc.d(5)))) { CaratulaOrigami(j, Modifier.fillMaxSize()) } }
        }
    }
}

/** La colección abierta: una hoja de papel con las carátulas pegadas. */
@Composable
private fun BoxScope.MesaColeccion(e: Estado, v: OrigamiVista, sv: OrigamiSecVista, doble: Boolean) {
    val esc = LocalEscala.current
    val c = OrigamiSec.colecciones(e).getOrNull(sv.c) ?: return
    val lista = c.juegos
    val cols = 5
    val foco = v.zona == "sec"
    val x = if (doble) 0f else 372f
    val y = if (doble) 0f else 70f
    if (!doble) {
        // En la Thor, «‹ Colecciones» está abajo: arriba no se repite.
        if (!LocalThorArriba.current) Box(Modifier.offset(esc.d(1690), esc.d(y + 40))) {
            ChipO("‹  Colecciones", puesto = true, enfocado = false) { Sonidos.atras(); OrigamiSec.salirAdentro(); Origami.cambiar { it.copy(zona = "sec") } }
        }
        KickerO("Colección · ${lista.size} juegos", Modifier.offset(esc.d(x), esc.d(y)))
        OTItalica(c.nombre.uppercase(), 56f, sombra = Color(0x66000000), modifier = Modifier.offset(esc.d(x), esc.d(y + 34)))
    } else KickerO("${c.nombre} · ${lista.size} juegos")
    val hoja = Modifier.offset(esc.d(if (doble) 0 else 352), esc.d(if (doble) 40 else 200)).width(esc.d(if (doble) 880 else 1500)).height(esc.d(if (doble) 860 else 770))
    Box(hoja.rotate(if (doble) 0f else -.6f).graphicsLayer { shadowElevation = 18f * esc.factor * density; shape = formaHoja(.008f); clip = true }
        .drawWithCache { val p = pincelPapel(); onDrawBehind { drawRect(Color(0xFFEFE5D4)); drawRect(p, alpha = .55f, blendMode = BlendMode.Multiply) } }) {
        if (lista.isEmpty()) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            OT("Esta colección está vacía", 30f, color = OrigamiColor.tinta, peso = FontWeight.Bold)
            OT("Agrega juegos desde su ficha: botón Colección.", 19f, color = Color(0xFF6F6458), fam = "texto", modifier = Modifier.padding(top = esc.d(8)))
        } else {
            val st = rememberLazyGridState()
            LaunchedEffect(sv.a) { st.animateScrollToItem((sv.a - cols).coerceAtLeast(0)) }
            LazyVerticalGrid(GridCells.Fixed(cols), Modifier.fillMaxSize(), state = st,
                contentPadding = PaddingValues(start = esc.d(34), end = esc.d(34), top = esc.d(44), bottom = esc.d(60)),
                horizontalArrangement = Arrangement.spacedBy(esc.d(26)), verticalArrangement = Arrangement.spacedBy(esc.d(40))) {
                itemsIndexed(lista, key = { _, j -> j.clave }) { i, j ->
                    val el = i == sv.a && foco
                    val ang = ((j.clave.hashCode() % 7) - 3) * .8f
                    Box(Modifier.rotate(ang).graphicsLayer { translationY = if (el) -8f * esc.factor * density else 0f }.clickable {
                        Origami.cambiar { it.copy(zona = "sec") }
                        if (sv.a == i) OrigamiSec.abrirFicha(j.clave) else OrigamiSec.cambiar { it.copy(a = i) }
                    }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PegadaO(j, if (doble) 130f else 230f, elegida = el)
                            OT(j.titulo, if (doble) 15f else 21f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold, lineas = 1, traducir = false, modifier = Modifier.padding(top = esc.d(10)).widthIn(max = esc.d(if (doble) 140 else 250)))
                        }
                    }
                }
            }
        }
    }
}

// ———————————————————————————— 3 · ACTIVIDAD ————————————————————————————

@Composable
private fun BoxScope.ActividadOrigami(e: Estado, v: OrigamiVista, sv: OrigamiSecVista, doble: Boolean) {
    val esc = LocalEscala.current
    val foco = v.zona == "sec"
    data class Act(val mes: Triple<Long, Int, Int>, val antes: Long, val racha: Int, val dias: List<Pair<LocalDate, Long>>, val ultimas: List<TuAno.Fila>)
    val a by produceState<Act?>(null, e.datos) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val hoy = LocalDate.now()
                val mes = hoy.toString().take(7)
                val antes = hoy.minusMonths(1).toString().take(7)
                Act(TuAno.resumenMes(mes), TuAno.resumenMes(antes).first, TuAno.racha(hoy), TuAno.ultimosDias(84, hoy), TuAno.ultimas(6))
            }.getOrNull()
        }
    }
    val x0 = if (doble) 150f else 372f
    val y0 = if (doble) 120f else 60f
    KickerO("Actividad", Modifier.offset(esc.d(x0), esc.d(y0)))
    val anchoTotal = if (doble) 1640f else 1500f
    val col1 = anchoTotal * .36f
    val col2 = anchoTotal * .34f
    val col3 = anchoTotal - col1 - col2 - 48f
    val fila1 = y0 + 50f
    val altoF1 = if (doble) 430f else 470f
    val fila2 = fila1 + altoF1 + 26f
    val altoF2 = if (doble) 380f else 420f
    // 0 · Este mes
    BloqueO(0, sv.act, foco, x0, fila1, col1, altoF1) {
        val m = a?.mes
        OT("ESTE MES", 19f, color = Color(0xFFBDB3A5), fam = "mono", espaciado = 3f)
        OT(if (m == null) "—" else formatoTiempo(m.first).ifEmpty { "0 min" }, 64f, peso = FontWeight.Bold, espaciado = -1.5f, traducir = false, modifier = Modifier.padding(top = esc.d(12)))
        val dif = (m?.first ?: 0L) - (a?.antes ?: 0L)
        OT(if (a == null) "" else if (dif >= 0) "${horasO(dif)} más que el mes pasado" else "${horasO(-dif)} menos que el mes pasado", 18f,
            color = Color(0xFFD6CCBD), fam = "texto", traducir = false)
        Row(Modifier.padding(top = esc.d(30)), horizontalArrangement = Arrangement.spacedBy(esc.d(36))) {
            DatoO("${a?.racha ?: 0}", "días seguidos")
            DatoO("${m?.third ?: 0}", "días con partida")
            DatoO("${m?.second ?: 0}", "partidas")
        }
        OT("A: TU AÑO Y MÁS ESTADÍSTICAS", 18f, color = Color(0xFF8B8378), fam = "mono", espaciado = 2f, modifier = Modifier.padding(top = esc.d(30)))
    }
    // 1 · Calendario de 12 semanas
    BloqueO(1, sv.act, foco, x0 + col1 + 24f, fila1, col2, altoF1) {
        OT("12 SEMANAS", 19f, color = Color(0xFFBDB3A5), fam = "mono", espaciado = 3f)
        val dias = a?.dias.orEmpty()
        val max = (dias.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)
        val acento = OrigamiColor.naranja
        Canvas(Modifier.padding(top = esc.d(20)).fillMaxWidth().height(esc.d(altoF1 - 120f))) {
            if (dias.isEmpty()) return@Canvas
            val semanas = 12
            val gap = size.width * .012f
            val lado = ((size.width - gap * (semanas - 1)) / semanas).coerceAtMost((size.height - gap * 6) / 7)
            dias.forEachIndexed { i, (_, s) ->
                val c = i / 7; val r = i % 7
                val t = s.toFloat() / max
                val col = if (s == 0L) Color(0x1FF1E7D8) else lerp(Color(0xFF5A3A2A), acento, t.coerceIn(.15f, 1f))
                drawRoundRect(col, Offset(c * (lado + gap), r * (lado + gap)), Size(lado, lado), androidx.compose.ui.geometry.CornerRadius(lado * .18f))
            }
        }
    }
    // 2 · Más jugados (de siempre)
    BloqueO(2, sv.act, foco, x0 + col1 + col2 + 48f, fila1, col3, altoF1) {
        OT("MÁS JUGADOS", 19f, color = Color(0xFFBDB3A5), fam = "mono", espaciado = 3f)
        val top = remember(e.datos) { OrigamiSec.masJugadoTotal(e) }
        val max = (top.firstOrNull()?.second ?: 1L).coerceAtLeast(1L)
        Column(Modifier.padding(top = esc.d(16)), verticalArrangement = Arrangement.spacedBy(esc.d(10))) {
            if (top.isEmpty()) OT("Aún no juegas desde Origami.", 24f, color = Color(0xFFD6CCBD), fam = "texto")
            top.forEach { (j, s) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
                    Box(Modifier.size(esc.d(54), esc.d(72)).clip(RoundedCornerShape(esc.d(4)))) { CaratulaOrigami(j, Modifier.fillMaxSize()) }
                    Column(Modifier.weight(1f)) {
                        OT(j.titulo, 24f, peso = FontWeight.SemiBold, lineas = 1, traducir = false)
                        Box(Modifier.padding(top = esc.d(6)).fillMaxWidth(s.toFloat() / max).height(esc.d(8)).clip(CircleShape).background(OrigamiColor.naranja))
                    }
                    OT(horasO(s), 20f, color = Color(0xFFD6CCBD), fam = "mono", traducir = false)
                }
            }
        }
    }
    // 3 · Por universo
    BloqueO(3, sv.act, foco, x0, fila2, col1 + col2 / 2, altoF2) {
        OT("POR UNIVERSO", 19f, color = Color(0xFFBDB3A5), fam = "mono", espaciado = 3f)
        val l = remember(e.datos) { OrigamiSec.masPorUniverso(e) }
        val max = (l.firstOrNull()?.second ?: 1L).coerceAtLeast(1L)
        Column(Modifier.padding(top = esc.d(18)), verticalArrangement = Arrangement.spacedBy(esc.d(16))) {
            if (l.isEmpty()) OT("Sin datos todavía.", 24f, color = Color(0xFFD6CCBD), fam = "texto")
            l.forEach { (c, s) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                    OT(c.nombre, 24f, peso = FontWeight.Bold, lineas = 1, traducir = false, modifier = Modifier.width(esc.d(150)))
                    Box(Modifier.weight(1f).height(esc.d(20))) {
                        Box(Modifier.fillMaxWidth(s.toFloat() / max).fillMaxHeight().clip(CircleShape).background(c.color))
                    }
                    OT(horasO(s), 21f, color = Color(0xFFD6CCBD), fam = "mono", traducir = false, modifier = Modifier.width(esc.d(120)))
                }
            }
        }
    }
    // 4 · Últimas partidas
    BloqueO(4, sv.act, foco, x0 + col1 + col2 / 2 + 24f, fila2, anchoTotal - col1 - col2 / 2 - 24f, altoF2) {
        OT("ÚLTIMAS PARTIDAS", 19f, color = Color(0xFFBDB3A5), fam = "mono", espaciado = 3f)
        Column(Modifier.padding(top = esc.d(14)), verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
            val l = a?.ultimas.orEmpty()
            if (l.isEmpty()) OT("Cuando juegues, aquí queda cada partida.", 24f, color = Color(0xFFD6CCBD), fam = "texto")
            l.forEach { f ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
                    OT(diaCortoO(f.fecha), 20f, color = OrigamiColor.naranja, fam = "mono", traducir = false, modifier = Modifier.width(esc.d(140)))
                    OT(e.juegosPorClave[f.clave]?.titulo ?: "Juego que ya no está", 24f, peso = FontWeight.SemiBold, lineas = 1, traducir = false, modifier = Modifier.weight(1f))
                    OT(horasO(f.segundos), 21f, color = Color(0xFFD6CCBD), fam = "mono", traducir = false)
                }
            }
        }
    }
}

private fun diaCortoO(fecha: String): String {
    val d = runCatching { LocalDate.parse(fecha) }.getOrNull() ?: return fecha
    val hoy = LocalDate.now()
    return when (d) {
        hoy -> "Hoy"
        hoy.minusDays(1) -> "Ayer"
        else -> "${d.dayOfMonth} ${TuAno.nombreMes(d.monthValue).take(3).lowercase()}"
    }
}

@Composable
private fun BloqueO(i: Int, sel: Int, foco: Boolean, x: Float, y: Float, ancho: Float, alto: Float, contenido: @Composable () -> Unit) {
    val esc = LocalEscala.current
    val el = i == sel && foco
    val sube by animateFloatAsState(if (el) 1f else 0f, tween(duracionMovimiento(200)), label = "bloque")
    val acento = OrigamiColor.naranja
    Box(
        Modifier.offset(esc.d(x), esc.d(y)).size(esc.d(ancho), esc.d(alto))
            .graphicsLayer { translationY = -sube * 6f * esc.factor * density; shadowElevation = 12f * esc.factor * density; shape = RoundedCornerShape(esc.d(4)); clip = true }
            .background(Color(0xFF232528))
            .drawWithCache {
                val esquina = Path().apply { moveTo(size.width - 34f * esc.factor * density, 0f); lineTo(size.width, 0f); lineTo(size.width, 34f * esc.factor * density); close() }
                onDrawWithContent { drawContent(); if (el) drawPath(esquina, acento) }
            }
            .clickable { Origami.cambiar { it.copy(zona = "sec") }; OrigamiSec.cambiar { it.copy(act = i) } }
            .padding(esc.d(28)),
    ) { Column { contenido() } }
}

/**
 * Thor abajo en Actividad (880 × 900 desde 330,36): las cinco tarjetas en UNA fila pareja (5 × 164, separadas 14) y,
 * debajo, tres widgets iguales (3 × 282, separados 17: Hoy, Racha y Tu próximo logro) y tu semana en barras (880 × 250).
 */
@Composable
private fun BoxScope.RielActividad(e: Estado, sv: OrigamiSecVista, foco: Boolean) {
    val esc = LocalEscala.current
    val nombres = listOf("Este mes", "12 semanas", "Más jugados", "Por universo", "Últimas partidas")
    data class Abajo(val semana: List<Pair<LocalDate, Long>>, val racha: Int, val ultima: TuAno.Fila?, val logro: Triple<String, Int, Int>?)
    val d by produceState<Abajo?>(null, e.datos) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val hoy = LocalDate.now()
                Abajo(TuAno.ultimosDias(7, hoy), TuAno.racha(hoy), TuAno.ultimas(1).firstOrNull(), runCatching { Diptico.proximoLogroDippo(e) }.getOrNull())
            }.getOrNull()
        }
    }
    KickerO("Actividad")
    Row(Modifier.offset(y = esc.d(56)).fillMaxWidth().height(esc.d(150)), horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
        nombres.forEachIndexed { i, n ->
            val el = i == sv.act
            Box(Modifier.weight(1f).fillMaxHeight()) {
                TarjetaPapel(164f, 150f, el, conFoco = foco, alTocar = { Origami.cambiar { it.copy(zona = "sec") }; OrigamiSec.cambiar { it.copy(act = i) } }) { sel ->
                    IconoOrigami("actividad", 28f, OrigamiColor.tinta, Modifier.padding(start = esc.d(16), top = esc.d(18)))
                    OT(n, 19f, color = if (sel) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 2,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = esc.d(16), bottom = esc.d(14), end = esc.d(8)))
                }
            }
        }
    }
    val hoySeg = d?.semana?.lastOrNull()?.second ?: 0L
    Row(Modifier.offset(y = esc.d(236)).fillMaxWidth().height(esc.d(250)), horizontalArrangement = Arrangement.spacedBy(esc.d(17))) {
        WidgetActO("Hoy", Modifier.weight(1f)) {
            OT(if (hoySeg > 0) horasO(hoySeg) else "0 min", 46f, peso = FontWeight.Bold, espaciado = -1f, traducir = false)
            val u = d?.ultima
            val j = u?.let { e.juegosPorClave[it.clave] }
            OT(if (j != null) "Lo último: ${j.titulo}" else "Todavía no juegas hoy", 16f, color = Color(0xFFD6CCBD), fam = "texto", lineas = 2,
                traducir = j == null, modifier = Modifier.padding(top = esc.d(10)))
        }
        WidgetActO("Racha", Modifier.weight(1f)) {
            val r = d?.racha ?: 0
            OT("$r ${if (r == 1) "día" else "días"}", 46f, peso = FontWeight.Bold, espaciado = -1f, traducir = false)
            Row(Modifier.padding(top = esc.d(16)), horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
                d?.semana.orEmpty().forEach { (_, seg) ->
                    Box(Modifier.size(esc.d(22)).clip(CircleShape).background(if (seg > 0) OrigamiColor.naranja else Color(0x26F4EEE4)))
                }
            }
            OT("LOS ÚLTIMOS 7 DÍAS", 12f, color = Color(0xFF8B8378), fam = "mono", espaciado = 2f, modifier = Modifier.padding(top = esc.d(10)))
        }
        WidgetActO("Tu próximo logro", Modifier.weight(1f)) {
            val l = d?.logro
            if (l == null) OT("¡Los tienes todos!", 26f, peso = FontWeight.Bold, lineas = 2)
            else {
                OT(l.first, 24f, peso = FontWeight.Bold, lineas = 2, interlineado = 28f, traducir = false)
                Box(Modifier.padding(top = esc.d(16)).fillMaxWidth().height(esc.d(10)).background(Color(0x26F4EEE4))) {
                    Box(Modifier.fillMaxWidth((l.second.toFloat() / l.third.coerceAtLeast(1)).coerceIn(0f, 1f)).height(esc.d(10)).background(OrigamiColor.naranja))
                }
                OT("${l.second} DE ${l.third}", 12f, color = Color(0xFF8B8378), fam = "mono", espaciado = 2f, traducir = false, modifier = Modifier.padding(top = esc.d(8)))
            }
        }
    }
    // Tu semana: siete barras iguales con su día; hoy en naranja.
    WidgetActO("Tu semana", Modifier.offset(y = esc.d(510)).fillMaxWidth().height(esc.d(250))) {
        val semana = d?.semana.orEmpty()
        val max = (semana.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)
        Row(Modifier.fillMaxWidth().height(esc.d(150)), horizontalArrangement = Arrangement.spacedBy(esc.d(18)), verticalAlignment = Alignment.Bottom) {
            semana.forEachIndexed { i, (dia, seg) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(esc.d((110f * seg / max).coerceAtLeast(4f)))
                        .background(if (i == semana.size - 1) OrigamiColor.naranja else Color(0xFFE6DAC8)))
                    OT(dia.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale("es")).take(2).uppercase(), 13f,
                        color = Color(0xFF8B8378), fam = "mono", traducir = false, modifier = Modifier.padding(top = esc.d(10)))
                }
            }
        }
    }
}

@Composable
private fun WidgetActO(titulo: String, modifier: Modifier, contenido: @Composable () -> Unit) {
    val esc = LocalEscala.current
    Column(modifier.fillMaxHeight().graphicsLayer { shape = RoundedCornerShape(esc.d(4)); clip = true }.background(Color(0xFF232528)).padding(esc.d(24))) {
        OT(titulo.uppercase(), 13f, color = Color(0xFFBDB3A5), fam = "mono", espaciado = 2.6f)
        Column(Modifier.padding(top = esc.d(16))) { contenido() }
    }
}

// ———————————————————————————— 4 · ESTUDIO (Origami Studio) ————————————————————————————

private val ICONOS_ESTUDIO = mapOf(
    "acento" to "M18 5a13 13 0 1 0 0 26c2 0 3-1.5 3-3s-1-2-1-3.5 1.4-2.5 3-2.5h3a5 5 0 0 0 5-5C31 10 25 5 18 5z",
    "fechas" to "M6 9h24v22H6zM6 15h24M12 5v7M24 5v7M18 18l1.6 3.4 3.7.5-2.7 2.6.7 3.7-3.3-1.8-3.3 1.8.7-3.7-2.7-2.6 3.7-.5z",
    "textura" to "M5 5h26v26H5zM5 14h26M5 23h26M14 5v26M23 5v26",
    "fondo" to "M5 7h26v22H5zM5 22l8-8 6 6 4-4 8 8",
    "cine" to "M4 8h28v20H4zM4 13h28M9 8l-2 5M16 8l-2 5M23 8l-2 5M30 8l-2 5",
    "look" to "M18 4 6 16l12 4 12-4zM6 16l12 16 12-16M10 22l-3 8M26 22l3 8",
    "letra" to "M8 30 18 6l10 24M12 21h12",
    "efectos" to "M18 4v6M18 26v6M4 18h6M26 18h6M8 8l4 4M24 24l4 4M8 28l4-4M24 12l4-4",
    "animaciones" to "M4 22c4-10 8-10 12 0s8 10 12 0 8-10 12 0",
    "dippo" to "M9 14a9 9 0 0 1 18 0v6H9zM9 20c0 6 2 10 2 10M15 20v10M21 20v10M27 20c0 6-2 10-2 10",
    "oficial" to "M8 18a10 10 0 1 0 3-7M8 6v6h6",
)

@Composable
private fun BoxScope.EstudioEscenario(e: Estado, v: OrigamiVista, sv: OrigamiSecVista, doble: Boolean) {
    val esc = LocalEscala.current
    val cat = OrigamiSec.CATEGORIAS[sv.est]
    if (cat == "look") { LookDippo(v, sv); return }
    val ops = OrigamiSec.opcionesCategoria(cat)
    val actual = OrigamiSec.valorCategoria(e, cat)
    val x = if (doble) 150f else 372f
    val y = if (doble) 200f else 96f
    Column(Modifier.offset(esc.d(x), esc.d(y)).widthIn(max = esc.d(if (doble) 780 else 600))) {
        KickerO("Origami Studio")
        OTItalica(OrigamiSec.nombreCategoria(cat).uppercase(), 66f, lineas = 2, sombra = Color(0x66000000), modifier = Modifier.padding(top = esc.d(26)))
        OT(when (cat) {
            "acento" -> "El naranja de Origami marca la selección y las acciones. Elige otro si quieres: todo cambia junto."
            "fechas" -> "Más de 40 fechas del mundo y de Chile: Fiestas Patrias, Navidad, Halloween, Año Nuevo Lunar y más. Ese día cambian los colores, cae papel picado y DIPPO te saluda." +
                (OrigamiFechas.activa?.let { " Ahora: ${it.nombre}." } ?: runCatching { Temas.proxima() }.getOrNull()?.let { " La próxima: ${it.first.nombre} (${it.second.dayOfMonth}/${it.second.monthValue})." } ?: "")
            "textura" -> "Cuánto papel se nota en pestañas, hojas y tarjetas."
            "fondo" -> "El color del fondo estructural de Origami."
            "cine" -> "Qué se ve detrás de la vista Cine en tus universos: la imagen de cada juego (con su encuadre de Cine del editor), un paisaje de papel, la portada desenfocada o una imagen tuya para todos."
            "letra" -> "Origami usa Space Grotesk en los títulos. «Clásica» los cambia por una letra derecha, más fácil de leer."
            "efectos" -> "Más o menos efectos según tu consola y tu batería. La identidad no cambia."
            "animaciones" -> "Cómo se mueven las pestañas, las tarjetas y las ventanas. Apagadas: todo aparece al instante."
            "dippo" -> "Cómo te acompaña DIPPO: visible y conversador, en silencio (no habla solo) u oculto."
            else -> "Vuelve al tema oficial de Origami tal como se aprobó: acento bermellón, papel normal, fondo grafito y letras Origami."
        }, 20f, color = Color(0xFFD6CCBD), fam = "texto", lineas = 4, interlineado = 28f, modifier = Modifier.padding(top = esc.d(18)))
        OT(if (sv.estOpc >= 0) "← → ELIGE · A APLICA · B VUELVE" else "A PARA CAMBIARLO", 14f, color = Color(0xFF8B8378), fam = "mono", espaciado = 2f,
            modifier = Modifier.padding(top = esc.d(18)))
        // Las opciones van debajo del texto (nunca encima).
        Row(Modifier.padding(top = esc.d(22)), horizontalArrangement = Arrangement.spacedBy(esc.d(14)), verticalAlignment = Alignment.CenterVertically) {
            ops.forEachIndexed { i, (id, nombre) ->
                val enf = sv.estOpc == i && v.zona == "sec"
                val puesto = id == actual
                val tocar = { Origami.cambiar { it.copy(zona = "sec") }; OrigamiSec.cambiar { it.copy(estOpc = i) }; OrigamiSec.aplicarCategoria(cat, id) }
                if (cat == "acento") {
                    val col = Color(OrigamiEstilo.ACENTOS[i].third)
                    Box(Modifier.size(esc.d(60)).then(if (enf) Modifier.border(esc.d(3), OrigamiColor.blanco, CircleShape).padding(esc.d(6)) else Modifier)
                        .clip(CircleShape).background(col).then(if (puesto) Modifier.border(esc.d(4), OrigamiColor.porcelana, CircleShape) else Modifier)
                        .clickable { tocar() })
                } else Box(
                    Modifier.height(esc.d(50)).clip(CircleShape).background(if (puesto) OrigamiColor.porcelana else Color.Transparent)
                        .border(esc.d(if (enf) 3 else 2), if (enf) OrigamiColor.naranja else if (puesto) OrigamiColor.porcelana else Color(0x59F1E7D8), CircleShape)
                        .clickable { tocar() }.padding(horizontal = esc.d(20)),
                    contentAlignment = Alignment.Center,
                ) { OT(nombre, 18f, color = if (puesto) OrigamiColor.tinta else OrigamiColor.blanco, peso = FontWeight.SemiBold) }
            }
        }
    }
    // La vista previa: un Inicio en miniatura que cambia en vivo con lo elegido.
    Box(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(if (doble) 140 else 110), y = esc.d(if (doble) 220 else 100))
        .size(esc.d(if (doble) 900 else 800), esc.d(if (doble) 506 else 450)).rotate(-1.4f)
        .graphicsLayer { shadowElevation = 26f * esc.factor * density; shape = RoundedCornerShape(esc.d(12)); clip = true }
        .border(esc.d(8), OrigamiColor.porcelana, RoundedCornerShape(esc.d(12)))) {
        MiniInicioO(e)
    }
}

/**
 * Look de DIPPO (3.0.5): a la izquierda las filas (estilo, papel, reverso, ojos, cara, accesorio y si cambia solo) y a la
 * derecha DIPPO en grande, que cambia en vivo. Sin editar, un resumen con DIPPO más chico.
 */
@Composable
private fun BoxScope.LookDippo(v: OrigamiVista, sv: OrigamiSecVista) {
    val esc = LocalEscala.current
    val editando = sv.estOpc >= 0
    // DIPPO en grande, sobre una hoja.
    Box(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(if (editando) 90 else 130), y = esc.d(if (editando) 150 else 90))
        .size(esc.d(if (editando) 520 else 440), esc.d(if (editando) 640 else 480)).rotate(1.2f)
        .graphicsLayer { shadowElevation = 26f * esc.factor * density; shape = formaHoja(.01f); clip = true }
        .background(Brush.radialGradient(listOf(Color(0xFF3A3530), Color(0xFF141618))))) {
        val mueve = LocalMovimiento.current
        val respira = if (mueve) rememberInfiniteTransition(label = "look").animateFloat(0f, 1f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "r").value else 0f
        val colores = coloresDippoAhora()
        Canvas(Modifier.align(Alignment.Center).size(esc.d(if (editando) 440 else 340), esc.d(if (editando) 420 else 320)).graphicsLayer { translationY = -respira * 10f }) {
            dibujarDippo(size.width / 26f, colores, CaraDippo.NORMAL, saludo = 0f, ola = respira * 2f - 1f)
        }
        OT(DippoEstilo.nombreEstilo().uppercase(), 16f, color = Color(0xFFCFC5B6), fam = "mono", espaciado = 3f, traducir = false,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = esc.d(26)))
    }
    Column(Modifier.offset(esc.d(372), esc.d(if (editando) 70 else 96)).width(esc.d(if (editando) 900 else 760))) {
        KickerO("Origami Studio")
        OTItalica("LOOK DE DIPPO", if (editando) 54f else 66f, sombra = Color(0x66000000), modifier = Modifier.padding(top = esc.d(16)))
        if (!editando) {
            OT("DIPPO ahora es un pulpito de papel plegado. Elige sus colores (papel, reverso de los pliegues y ojos), su cara, un accesorio y si cambia solo de noche o en las fechas especiales.",
                20f, color = Color(0xFFD6CCBD), fam = "texto", lineas = 4, interlineado = 28f, modifier = Modifier.padding(top = esc.d(18)))
            OT("A PARA CAMBIARLO", 14f, color = Color(0xFF8B8378), fam = "mono", espaciado = 2f, modifier = Modifier.padding(top = esc.d(18)))
            return@Column
        }
        OT("▲ ▼ FILA · ◀ ▶ ELIGE (SE VE AL TIRO) · B LISTO", 14f, color = Color(0xFF8B8378), fam = "mono", espaciado = 2f, modifier = Modifier.padding(top = esc.d(12)))
        OrigamiSec.FILAS_LOOK.forEachIndexed { fila, (id, nombre) ->
            val enFila = sv.lookFila == fila && v.zona == "sec"
            val ops = OrigamiSec.opcionesLook(id)
            val actual = OrigamiSec.valorLook(id)
            OT(nombre.uppercase(), 14f, color = if (enFila) OrigamiColor.naranja else Color(0xFFA39A8C), fam = "mono", espaciado = 2.4f,
                modifier = Modifier.padding(top = esc.d(18), bottom = esc.d(8)))
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(10)), verticalAlignment = Alignment.CenterVertically) {
                ops.forEachIndexed { i, (op, texto) ->
                    val enf = enFila && sv.estOpc == i
                    val puesto = op == actual
                    val tocar = { Origami.cambiar { it.copy(zona = "sec") }; OrigamiSec.usarLook(fila, i) }
                    if (texto.isEmpty()) {
                        Box(Modifier.size(esc.d(54)).then(if (enf) Modifier.border(esc.d(3), OrigamiColor.naranja, CircleShape).padding(esc.d(5)) else Modifier)
                            .clip(CircleShape).background(Color(op.toLong()))
                            .then(if (puesto) Modifier.border(esc.d(4), OrigamiColor.porcelana, CircleShape) else Modifier)
                            .clickable { tocar() })
                    } else Box(
                        Modifier.height(esc.d(50)).clip(CircleShape).background(if (puesto) OrigamiColor.porcelana else Color.Transparent)
                            .border(esc.d(if (enf) 3 else 2), if (enf) OrigamiColor.naranja else if (puesto) OrigamiColor.porcelana else Color(0x59F1E7D8), CircleShape)
                            .clickable { tocar() }.padding(horizontal = esc.d(14)),
                        contentAlignment = Alignment.Center,
                    ) { OT(texto, 16f, color = if (puesto) OrigamiColor.tinta else OrigamiColor.blanco, peso = FontWeight.SemiBold, lineas = 1) }
                }
            }
        }
    }
}

/** Un Inicio en miniatura (el juego destacado, pestañas, botón y recientes) con el acento, fondo y papel de ahora. */
@Composable
internal fun BoxScope.MiniInicioO(e: Estado) {
    val j = Origami.destacado(e)
    val acento = OrigamiColor.naranja
    val fondo = OrigamiColor.grafito
    Box(Modifier.matchParentSize().background(fondo))
    if (j != null) Box(Modifier.matchParentSize().clip(remember { GenericShape { s, _ -> moveTo(s.width * .2f, 0f); lineTo(s.width, 0f); lineTo(s.width, s.height * .66f); lineTo(s.width * .16f, s.height * .66f); close() } })) {
        EscenaOrigami(j, paletaDe(colorJuego(j)), Modifier.fillMaxSize(), figuraX = .7f, figuraAncho = .4f)
    }
    Canvas(Modifier.matchParentSize()) {
        val W = size.width; val H = size.height
        val p = pincelPapel()
        for (i in 0 until 6) {
            val y = H * (.12f + i * .1f)
            val w = W * (if (i == 0) .2f else .17f)
            drawRect(if (i == 0) acento else Color(0xFFF1E7D8), Offset(0f, y), Size(w, H * .075f))
            drawRect(p, Offset(0f, y), Size(w, H * .075f), alpha = .5f, blendMode = BlendMode.Multiply)
        }
        drawRoundRect(Color(0xFFF1E7D8), Offset(W * .25f, H * .5f), Size(W * .15f, H * .06f), androidx.compose.ui.geometry.CornerRadius(H * .03f))
        drawCircle(acento, H * .014f, Offset(W * .27f, H * .53f))
        for (i in 0 until 6) drawRect(Color(0x66F1E7D8), Offset(W * (.25f + i * .125f), H * .72f), Size(W * .11f, H * .2f))
        drawRect(acento, Offset(W * .25f, H * .72f), Size(W * .11f, H * .2f), style = androidx.compose.ui.graphics.drawscope.Stroke(H * .008f))
    }
    j?.let { OTItalica(it.titulo.uppercase(), 34f, lineas = 1, modifier = Modifier.offset(x = LocalEscala.current.d(190), y = LocalEscala.current.d(150))) }
}

@Composable
private fun BoxScope.RielEstudio(e: Estado, sv: OrigamiSecVista, foco: Boolean, doble: Boolean) {
    val esc = LocalEscala.current
    KickerO("Personaliza Origami")
    RielTarjetas(OrigamiSec.CATEGORIAS.size, sv.est, doble, foco && sv.estOpc < 0, 186f, 156f) { i, el ->
        val cat = OrigamiSec.CATEGORIAS[i]
        val valor = OrigamiSec.opcionesCategoria(cat).firstOrNull { it.first == OrigamiSec.valorCategoria(e, cat) }?.second ?: ""
        TarjetaPapel(186f, 156f, el, conFoco = foco && sv.estOpc < 0, alTocar = {
            Origami.cambiar { it.copy(zona = "sec") }
            OrigamiSec.cambiar { it.copy(est = i, estOpc = -1) }
        }) { sel ->
            IconoOrigami(ICONOS_ESTUDIO.getValue(cat), 30f, OrigamiColor.tinta, Modifier.padding(start = esc.d(18), top = esc.d(18)))
            OT(OrigamiSec.nombreCategoria(cat), 20f, color = if (sel) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 2,
                modifier = Modifier.padding(start = esc.d(18), top = esc.d(64), end = esc.d(10)))
            OT(valor, 13f, color = if (sel) Color(0xFF2A160A) else Color(0xFF6F6458), fam = "mono",
                modifier = Modifier.align(Alignment.BottomStart).padding(start = esc.d(18), bottom = esc.d(12)))
        }
    }
}

// ———————————————————————————— 5 · SISTEMA ————————————————————————————

@Composable
private fun BoxScope.SistemaEscenario(e: Estado, v: OrigamiVista, sv: OrigamiSecVista, doble: Boolean) {
    val esc = LocalEscala.current
    val fichas = OrigamiSec.fichasSistema()
    val s = fichas.getOrNull(sv.sis) ?: return
    val todas = OrigamiSec.ajustesSistema()
    val sub = if (sv.sisSub >= 0) todas.getOrNull(sv.sisSub) else null
    val filas = sub?.sub ?: todas
    val enf = if (sv.sisSub >= 0) sv.subFila else sv.sisFila
    val x = if (doble) 150f else 372f
    val y = if (doble) 120f else 70f
    Column(Modifier.offset(esc.d(x), esc.d(y)).width(esc.d(if (doble) 1560 else 1480))) {
        KickerO(if (sv.sisOtra.isNotEmpty()) "Sistema · B para volver" else "Sistema · ${sv.sis + 1} de ${fichas.size}" + (sub?.let { " · ${it.titulo}" } ?: ""), px = if (doble) 22f else 17f)
        val otra = sv.sisOtra.takeIf { it.isNotEmpty() }?.let { runCatching { Seccion.valueOf(it) }.getOrNull() }
        OTItalica((sub?.titulo ?: otra?.titulo ?: s.titulo).uppercase(), if (doble) 80f else 58f, sombra = Color(0x66000000), modifier = Modifier.padding(top = esc.d(14)))
        OT(sub?.ayuda?.ifBlank { null } ?: otra?.ayuda ?: s.ayuda, if (doble) 26f else 21f, color = Color(0xFFBDB3A5), fam = "texto", lineas = if (doble) 2 else 1, modifier = Modifier.padding(top = esc.d(8)))
        val st = rememberLazyListState()
        LaunchedEffect(enf) { if (enf >= 0) st.animateScrollToItem((enf - 2).coerceAtLeast(0)) }
        LazyColumn(Modifier.padding(top = esc.d(16)).fillMaxWidth().height(esc.d(if (doble) 640 else 400)).clipToBounds(), state = st,
            verticalArrangement = Arrangement.spacedBy(esc.d(8)), contentPadding = PaddingValues(bottom = esc.d(20))) {
            itemsIndexed(filas) { i, o -> FilaAjusteO(o, i == enf && v.zona == "sec", i, grande = true) }
        }
    }
}

/** Una fila de ajuste: título, ayuda corta y su valor (interruptor, valor o ›). */
@Composable
private fun FilaAjusteO(o: Opcion, enfocada: Boolean, i: Int, grande: Boolean = false) {
    val esc = LocalEscala.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = esc.d(if (grande) 92 else 64)).clip(RoundedCornerShape(esc.d(8)))
            .background(Color(0x8C111416)).border(esc.d(if (enfocada) 3 else 1), if (enfocada) OrigamiColor.naranja else Color(0x1AF1E7D8), RoundedCornerShape(esc.d(8)))
            .clickable {
                Origami.cambiar { it.copy(zona = "sec") }
                val sv = OrigamiSec.vista.value
                if (sv.sisSub >= 0) OrigamiSec.cambiar { it.copy(subFila = i) } else OrigamiSec.cambiar { it.copy(sisFila = i) }
                when {
                    o.sub != null && sv.sisSub < 0 -> OrigamiSec.cambiar { it.copy(sisSub = i, subFila = 0) }
                    o.alternativas != null -> { OrigamiSec.objetivoOpcion = o; Origami.abrirMenu("alternativas") }
                    else -> o.accion()
                }
            }
            .padding(horizontal = esc.d(20), vertical = esc.d(10)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(16)),
    ) {
        Column(Modifier.weight(1f)) {
            OT(o.titulo, if (grande) 32f else 21f, peso = FontWeight.SemiBold, lineas = 1)
            if (o.ayuda.isNotBlank()) OT(o.ayuda, if (grande) 21f else 14f, color = Color(0xFFA39A8C), fam = "texto", peso = FontWeight.Medium, lineas = 1)
        }
        when {
            o.activa != null -> Box(Modifier.size(esc.d(if (grande) 72 else 52), esc.d(if (grande) 38 else 28)).clip(CircleShape).background(if (o.activa) OrigamiColor.naranja else Color(0x4DF1E7D8))) {
                Box(Modifier.align(if (o.activa) Alignment.CenterEnd else Alignment.CenterStart).padding(esc.d(3)).size(esc.d(if (grande) 32 else 22)).clip(CircleShape).background(OrigamiColor.porcelana))
            }
            o.sub != null -> OT("›", if (grande) 38f else 26f, color = Color(0xFFE9E0D2), traducir = false)
            o.valor.isNotBlank() -> OT(o.valor, if (grande) 23f else 15f, color = Color(0xFFE9E0D2), fam = "mono", lineas = 1, modifier = Modifier.widthIn(max = esc.d(if (grande) 440 else 300)))
        }
    }
}


@Composable
private fun BoxScope.RielSistema(e: Estado, sv: OrigamiSecVista, foco: Boolean, doble: Boolean) {
    val esc = LocalEscala.current
    val fichas = OrigamiSec.fichasSistema()
    KickerO("Ajustes")
    RielTarjetas(fichas.size, sv.sis, doble, foco && sv.sisFila < 0, 204f, 176f) { i, el ->
        val s = fichas[i]
        TarjetaPapel(204f, 176f, el, forma = RoundedCornerShape(esc.d(4)), conFoco = foco && sv.sisFila < 0, alTocar = {
            Origami.cambiar { it.copy(zona = "sec") }
            if (sv.sis == i) OrigamiSec.cambiar { it.copy(sisFila = 0, sisSub = -1) } else OrigamiSec.cambiar { it.copy(sis = i, sisFila = -1, sisSub = -1) }
        }) { sel ->
            // La ficha del archivador: agujero arriba y renglones.
            Box(Modifier.align(Alignment.TopCenter).padding(top = esc.d(14)).size(esc.d(18)).clip(CircleShape).background(OrigamiColor.grafito))
            IconoDiptico(s.icono, OrigamiColor.tinta, 28f, Modifier.padding(start = esc.d(18), top = esc.d(46)))
            OT(s.titulo, 20f, color = if (sel) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 2,
                modifier = Modifier.padding(start = esc.d(18), top = esc.d(86), end = esc.d(10)))
        }
    }
}
