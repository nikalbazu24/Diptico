package cl.nikalbazu.diptico.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.nikalbazu.diptico.estado.*

/*
 * Bisagra · la configuración de la primera vez (boceto «Inicio de Bisagra», 22 dic 2026).
 * Los pasos son lomos que cuelgan de la unión: el que toca se abre con sus opciones y los hechos quedan con un visto.
 * Abajo se elige (con la cruceta o con el dedo) y arriba se ve cómo va quedando Díptico. Con una pantalla, los lomos van a la derecha.
 */

internal val TINTA_BIS = Color(0xFF15110E)
/** El color de cada lomo y su campo de arriba, en el orden de los pasos completos. */
internal val LOMOS_PASO = listOf(Color(0xFFFF5C4D), Color(0xFFFFD02E), Color(0xFF2FD982), Color(0xFF3D9BFF), Color(0xFFD964EE), Color(0xFFFF9F1C))
private val CAMPOS_PASO = listOf(Color(0xFFA3281C), Color(0xFFA85A00), Color(0xFF0F7350), Color(0xFF1F4DB3), Color(0xFF7F2A9C), Color(0xFFB0430D))

/** Sin segunda pantalla no existe «Tus pantallas»: los demás pasos conservan su color. */
internal fun colorPaso(p: PasoTuto): Int = when (p) {
    PasoTuto.PANTALLAS -> 0; PasoTuto.BIENVENIDA -> 1; PasoTuto.CARPETA -> 2; PasoTuto.EMULADORES -> 3; PasoTuto.APARIENCIA -> 4; else -> 5
}
internal fun campoPaso(p: PasoTuto, oscuro: Boolean): Color = colorPaso(p).let { if (oscuro) CAMPOS_PASO[it] else mezBis(Color.White, LOMOS_PASO[it], .55f) }

/** Dónde va cada lomo: x, ancho y alto. La introducción usa la misma cuenta para llegar justo a su lugar. */
internal class LugarLomo(val x: Float, val ancho: Float, val alto: Float, val elegido: Boolean)

private const val MARGEN_PASOS = 56f
internal fun lugarPaso(i: Int, sel: Int, n: Int, ancho: Float, alto: Float): LugarLomo {
    val margen = MARGEN_PASOS
    val canto = 84f; val hueco = 12f
    val abierto = ancho - 2 * margen - (n - 1) * (canto + hueco)
    val d = kotlin.math.abs(i - sel)
    val libre = alto - 196f - 14f
    return LugarLomo(margen + i * (canto + hueco) + if (i > sel) abierto - canto else 0f, if (d == 0) abierto else canto,
        if (d == 0) libre - 28f else libre * .8f - 26f * (d - 1).coerceAtMost(4), d == 0)
}

/** La pantalla de abajo: los pasos y la barra de DIPPO. */
@Composable
fun ConfigBisagraAbajo(e: Estado) {
    MarcoBis(e, 1240f, null, arriba = false, fondo = {}, conEfecto = false) { _ ->
        val n = Diptico.pasosTuto(e)
        PanelPasos(e, anchoLienzo(), altoLienzo())
        FiloBis(n.indexOf(e.pasoTuto).coerceAtLeast(0) / n.size.toFloat(), 1f / n.size, arriba = false)
    }
}

/** La pantalla de arriba (o la única, con los lomos a la derecha). */
@Composable
fun ConfigBisagraArriba(e: Estado, unica: Boolean) {
    val estilo = e.pasoTuto == PasoTuto.APARIENCIA
    val muestra = remember(e.juegos) { e.juegos.firstOrNull { it.arte != null } ?: e.juegos.firstOrNull { it.portada != null } }
    MarcoBis(e, 1920f, null, arriba = true, conEfecto = estilo, fondo = {
        val campo by animateColorAsState(campoPaso(e.pasoTuto, LocalBis.current.oscuro), tween(duracionMovimiento(280)), label = "campo-paso")
        Box(Modifier.fillMaxSize().background(campo))
        if (estilo && muestra != null) ArteJuego(muestra, preferirArte = true, maxLado = 1280, modifier = Modifier.fillMaxSize())
    }) { geo ->
        val esc = LocalEscala.current
        val b = LocalBis.current
        val w = anchoLienzo(); val h = altoLienzo()
        val panel = if (unica) minOf(1100f, w * .6f) else 0f
        val libre = w - panel
        val lado = if (unica) minOf(libre * .86f, h * .58f) else minOf(1000f, w * .52f, h * .94f)
        val x = if (unica) (libre - lado) / 2f else w - lado - 20f
        val entra by animateFloatAsState(1f, tween(duracionMovimiento(300)), label = "nada")
        androidx.compose.animation.AnimatedContent(
            e.pasoTuto, Modifier.offset(esc.d(x), esc.d(if (unica) 16f else 30f)).size(esc.d(lado), esc.d(if (unica) lado else h - 44f)),
            transitionSpec = {
                val ms = if (entra >= 0f) 300 else 0
                (androidx.compose.animation.slideInVertically(tween(ms, easing = FastOutSlowInEasing)) { it / 8 } + androidx.compose.animation.fadeIn(tween(ms)))
                    .let { ent -> androidx.compose.animation.ContentTransform(ent, androidx.compose.animation.fadeOut(tween(120))) }
            }, label = "escena",
        ) { p -> Box(Modifier.fillMaxSize()) { Escena(e, p, lado, muestra, unica) } }
        HojaBis(if (unica) libre - 24f else minOf(w * .5f, 900f), if (unica) 120f else 190f, geo, efecto = { if (estilo) CapaDelanteBis(geo, true) }) {
            val pasos = Diptico.pasosTuto(e)
            TX("Paso ${pasos.indexOf(e.pasoTuto) + 1} de ${pasos.size}", 31f, color = b.oro, peso = FontWeight.Bold)
            TituloAjustado(Idioma.t(tituloVivo(e)), if (unica) 76f else 88f, 40f, 2, Modifier.fillMaxWidth().padding(vertical = esc.d(12)))
            TX(subtituloPaso(e), if (unica) 28f else 32f, color = b.texto, lineas = 3, interlineado = if (unica) 35f else 40f)
            if (!unica && !(e.pasoTuto == PasoTuto.CARPETA && e.juegos.isNotEmpty())) TX(dichoDe(e).nota, 27f, Modifier.padding(top = esc.d(10)), color = b.tenue, lineas = 3, interlineado = 34f)
        }
        val pasos = Diptico.pasosTuto(e)
        if (unica) Box(Modifier.align(Alignment.TopEnd).size(esc.d(panel), esc.d(h))) { PanelPasos(e, panel, h) }
        FiloBis(pasos.indexOf(e.pasoTuto).coerceAtLeast(0) / pasos.size.toFloat(), 1f / pasos.size, arriba = !unica)
    }
}

private fun tituloVivo(e: Estado): String = when (e.pasoTuto) {
    PasoTuto.BIENVENIDA -> if (e.nombre.isNotBlank()) "Hola, ${e.nombre}" else "Tú"
    PasoTuto.CARPETA -> if (e.tieneCarpeta && e.juegos.isNotEmpty() && !e.escaneando) "¡Aquí están!" else "Tus juegos"
    PasoTuto.EMULADORES -> e.consolasEmu.let { l -> if (l.isEmpty()) "Para jugar" else "${l.count { Diptico.emuladorListo(it) }} de ${l.size} listas" }
    PasoTuto.APARIENCIA -> TEMAS_INICIALES.firstOrNull { it.id == e.tema }?.nombre ?: "Tu estilo"
    else -> tituloPaso(e.pasoTuto)
}

// ———————————————————————————— los lomos ————————————————————————————

@Composable
private fun BoxScope.PanelPasos(e: Estado, ancho: Float, alto: Float) {
    val esc = LocalEscala.current
    val pasos = Diptico.pasosTuto(e)
    val sel = pasos.indexOf(e.pasoTuto).coerceAtLeast(0)
    pasos.forEachIndexed { i, p ->
        key(p) {
            val l = lugarPaso(i, sel, pasos.size, ancho, alto)
            val ms = duracionMovimiento(240)
            val x by animateFloatAsState(l.x, tween(ms, easing = FastOutSlowInEasing), label = "px")
            val w by animateFloatAsState(l.ancho, tween(ms, easing = FastOutSlowInEasing), label = "pw")
            val h by animateFloatAsState(l.alto, tween(ms, easing = FastOutSlowInEasing), label = "ph")
            Box(
                Modifier.offset(esc.d(x), esc.d(14)).size(esc.d(w), esc.d(h)).clip(formaD(if (l.elegido) 120f else 40f, false)).background(LOMOS_PASO[colorPaso(p)])
                    // Los hechos se tocan para volver; el siguiente, para avanzar.
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = !l.elegido) {
                        if (i < sel) Diptico.irAPaso(p) else Diptico.siguientePaso()
                    }.testTag("config-lomo-$i"),
            ) {
                if (l.elegido) Box(Modifier.requiredWidth(esc.d(l.ancho)).fillMaxHeight()) { OpcionesPaso(e, p) }
                else {
                    CantoBis(Idioma.t(nombrePasoTuto(p)), "", l.ancho, l.alto, 36f, TINTA_BIS)
                    if (i < sel) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = esc.d(22)).size(esc.d(42)).clip(CircleShape).background(TINTA_BIS), contentAlignment = Alignment.Center) {
                        TX("✓", 25f, color = Color.White, peso = FontWeight.ExtraBold, traducir = false)
                    }
                }
            }
        }
    }
    BarraConfig(e, pasos, sel)
}

@Composable
private fun OpcionesPaso(e: Estado, p: PasoTuto) {
    val esc = LocalEscala.current
    val opciones = Diptico.opcionesTuto()
    val lista = rememberLazyListState()
    LaunchedEffect(e.indice, p) { if (opciones.isNotEmpty() && e.indice < opciones.size) lista.animateScrollToItem((e.indice - 1).coerceAtLeast(0)) }
    Column(Modifier.fillMaxSize().padding(start = esc.d(40), end = esc.d(40), top = esc.d(34), bottom = esc.d(26)), verticalArrangement = Arrangement.spacedBy(esc.d(16))) {
        TituloAjustado(Idioma.t(tituloPaso(p)), 62f, 34f, 1, Modifier.fillMaxWidth(), color = TINTA_BIS)
        LazyColumn(Modifier.fillMaxWidth().weight(1f).testTag("config-opciones"), lista, verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
            if (opciones.isEmpty() && e.escaneando) item { TX("Buscando tus juegos…", 34f, Modifier.padding(vertical = esc.d(20)), color = TINTA_BIS, peso = FontWeight.Bold) }
            itemsIndexed(opciones) { i, o -> FilaPaso(e, p, o, i, i == e.indice) }
            // Lo que encontró, consola por consola.
            if (p == PasoTuto.CARPETA && !e.escaneando) itemsIndexed(e.consolasConJuegos.chunked(2)) { _, par ->
                Row(Modifier.fillMaxWidth().padding(horizontal = esc.d(6)), horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
                    par.forEach { c ->
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
                            TituloBis("${e.juegosPorConsola[c.id]?.size ?: 0}", 42f, color = TINTA_BIS)
                            TX(c.bonito, 27f, color = TINTA_BIS, lineas = 2, interlineado = 32f, traducir = false)
                        }
                    }
                    if (par.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FilaPaso(e: Estado, p: PasoTuto, o: Opcion, i: Int, foco: Boolean) {
    val esc = LocalEscala.current
    val fondo = if (foco) TINTA_BIS else TINTA_BIS.copy(alpha = .13f)
    val letra = if (foco) Color.White else TINTA_BIS
    val marcada: Boolean? = when {
        p == PasoTuto.PANTALLAS -> e.modoPantallas == listOf("dos", "una_negra", "una_libre").getOrNull(i)
        else -> o.activa
    }
    Column(
        Modifier.fillMaxWidth().heightIn(min = esc.d(98)).graphicsLayer { alpha = if (o.apagada) .5f else 1f }.clip(RoundedCornerShape(topStart = esc.d(4), topEnd = esc.d(4), bottomEnd = esc.d(34), bottomStart = esc.d(4)))
            .background(fondo).clickable { Diptico.tocarConfig(i) }.padding(horizontal = esc.d(24), vertical = esc.d(14)),
        verticalArrangement = Arrangement.spacedBy(esc.d(10), Alignment.CenterVertically),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
            if (marcada != null) Box(Modifier.size(esc.d(40)).border(esc.d(4), letra, CircleShape), contentAlignment = Alignment.Center) {
                TX(if (marcada) "✓" else if (p == PasoTuto.EMULADORES) "!" else "", 23f, color = letra, peso = FontWeight.ExtraBold, traducir = false)
            }
            Column(Modifier.weight(1f)) {
                TX(o.titulo, 32f, color = letra, peso = FontWeight.Bold, lineas = 2, interlineado = 37f)
                if (o.valor.isNotBlank()) TX(o.valor, 26f, color = letra.copy(alpha = .88f), lineas = 2, interlineado = 31f)
            }
            if (o.menos != null) {
                Flecha("◀", letra) { Diptico.enfocarConfig(i); o.menos.invoke() }
                Flecha("▶", letra) { Diptico.enfocarConfig(i); o.accion() }
            }
        }
        when (o.titulo) {
            "Tu personaje" -> TiraElegible(PERSONAJES.map { it.first } + INICIAL, e.extra.perfil.personaje) { id, on ->
                Box(Modifier.size(esc.d(88)).border(esc.d(if (on) 5 else 0), if (on) letra else Color.Transparent, CircleShape).padding(esc.d(8)).clip(CircleShape)
                    .clickable { Diptico.enfocarConfig(i); Diptico.cambiarPerfil { it.copy(personaje = id, foto = "", fotoDiscord = false) } }) {
                    FotoPerfil(e.extra.perfil.copy(foto = "", fotoDiscord = false), 72f, anillo = false, personaje = id)
                }
            }
            "Tu color" -> TiraElegible(Perfil.COLORES.map { it.second }, e.extra.perfil.color) { c, on ->
                Box(Modifier.size(esc.d(66)).border(esc.d(if (on) 5 else 0), if (on) letra else Color.Transparent, CircleShape).padding(esc.d(8)).clip(CircleShape).background(Color(c))
                    .clickable { Diptico.enfocarConfig(i); Diptico.cambiarPerfil { it.copy(color = c) } })
            }
            "Tema" -> TiraElegible(TEMAS_INICIALES, TEMAS_INICIALES.firstOrNull { it.id == e.tema }) { t, on ->
                val m = remember(t, e.oscuro) { evolucionaBis(t, e.oscuro) }
                Column(Modifier.size(esc.d(72)).border(esc.d(if (on) 5 else 0), if (on) letra else Color.Transparent, formaD(26f, false)).padding(esc.d(8)).clip(formaD(20f, false))
                    .clickable { Diptico.enfocarConfig(i); Diptico.elegirTema(t.id) }) {
                    Box(Modifier.fillMaxWidth().weight(1f).background(m.acento)); Box(Modifier.fillMaxWidth().weight(1f).background(m.fondo))
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun Flecha(t: String, color: Color, onClick: () -> Unit) {
    val esc = LocalEscala.current
    Box(Modifier.size(esc.d(56)).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { TX(t, 32f, color = color, traducir = false) }
}

/** DIPPO y lo que toca hacer; Atrás y Siguiente siempre en el mismo lugar. */
@Composable
private fun BoxScope.BarraConfig(e: Estado, pasos: List<PasoTuto>, sel: Int) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val d = dichoDe(e)
    val enSiguiente = e.indice >= Diptico.opcionesTuto().size
    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(esc.d(196)).background(b.fondo2).padding(horizontal = esc.d(MARGEN_PASOS)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(22))) {
        cl.nikalbazu.diptico.bisa.AvatarBisa(108f * esc.factor, cara = d.cara)
        val conNombre = e.pasoTuto == PasoTuto.BIENVENIDA && e.nombre.isNotBlank()
        TX(if (conNombre) "¡Mucho gusto, ${e.nombre}! ¿Con qué cara te presento?" else d.texto, 28f, Modifier.weight(1f), lineas = 4, interlineado = 34f, traducir = true)
        if (sel > 0) Box(Modifier.size(esc.d(72)).clip(CircleShape).clickable { Diptico.pasoAnterior() }, contentAlignment = Alignment.Center) { TeclaBis("B", tam = 50f) }
        Row(Modifier.height(esc.d(88)).clip(RoundedCornerShape(topStart = esc.d(8), topEnd = esc.d(8), bottomEnd = esc.d(40), bottomStart = esc.d(8))).background(if (enSiguiente) b.texto else b.acento)
            .clickable { Diptico.siguientePaso() }.testTag("config-siguiente").padding(start = esc.d(20), end = esc.d(32)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
            val t = if (enSiguiente) b.fondo else b.enAcento
            TeclaBis(if (enSiguiente) "A" else "Start", t)
            TX(when { sel == pasos.lastIndex -> "Entrar"; e.pasoTuto == PasoTuto.CARPETA && e.juegos.isEmpty() -> "Después"; else -> "Siguiente" }, 33f, color = t, peso = FontWeight.ExtraBold)
        }
    }
}

// ———————————————————————————— lo que se ve arriba ————————————————————————————

@Composable
private fun BoxScope.Escena(e: Estado, p: PasoTuto, lado: Float, muestra: cl.nikalbazu.diptico.data.Juego?, unica: Boolean) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    when (p) {
        PasoTuto.PANTALLAS -> Canvas(Modifier.align(Alignment.TopCenter).size(esc.d(lado * .86f), esc.d(lado * .95f))) { consolaDibujada(e.modoPantallas) }
        PasoTuto.BIENVENIDA -> {
            val c = Color(e.extra.perfil.color)
            Canvas(Modifier.align(Alignment.Center).size(esc.d(lado * .84f))) { dPartida(c.copy(alpha = .38f), c.copy(alpha = .38f)) }
            Box(Modifier.align(Alignment.Center)) { FotoPerfil(e.extra.perfil, lado * .6f, anillo = false) }
        }
        PasoTuto.CARPETA -> if (e.tieneCarpeta && e.juegos.isNotEmpty() && !e.escaneando) {
            Column(Modifier.align(Alignment.TopEnd).padding(end = esc.d(lado * .05f), top = esc.d(lado * .04f)), horizontalAlignment = Alignment.End) {
                TituloBis("${e.juegos.size}", lado * .24f)
                TX("juegos en ${e.consolasConJuegos.size} consolas", lado * .042f, peso = FontWeight.Bold)
            }
            val l = remember(e.juegos) { e.juegos.sortedByDescending { it.portada != null }.take(4) }
            Row(Modifier.align(Alignment.BottomEnd).padding(end = esc.d(lado * .03f)), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                l.forEachIndexed { i, j -> key(j.clave) {
                    val cae = remember { androidx.compose.animation.core.Animatable(1f) }
                    val ms = duracionMovimiento(420)
                    LaunchedEffect(Unit) { if (ms == 0) cae.snapTo(0f) else { kotlinx.coroutines.delay(i * 90L); cae.animateTo(0f, androidx.compose.animation.core.spring(.68f, 260f)) } }
                    val c = cl.nikalbazu.diptico.data.Consolas.porId(j.consolaId)
                    Box(Modifier.size(esc.d(lado * .2f), esc.d(lado * .27f)).graphicsLayer { translationY = -cae.value * 900f * density; rotationZ = cae.value * 9f }
                        .clip(formaD(34f, true)).background(plenoBis(c?.color ?: LOMOS_PASO[3]))) {
                        if (j.portada != null) ArteJuego(j, preferirArte = false, maxLado = 320, modifier = Modifier.fillMaxSize())
                        else TituloAjustado(j.titulo, 32f, 18f, 5, Modifier.align(Alignment.BottomStart).padding(esc.d(16)), color = Color.White)
                    }
                } }
            }
        } else {
            Canvas(Modifier.align(Alignment.Center).size(esc.d(lado * .74f), esc.d(lado * .6f))) { carpeta(b.oro) }
            Box(Modifier.align(Alignment.Center).padding(top = esc.d(lado * .24f))) {
                TX(if (e.escaneando) "Leyendo carpetas…" else "snes, ps2, gba, psx…", lado * .046f, color = b.enOro, peso = FontWeight.ExtraBold, traducir = e.escaneando)
            }
        }
        PasoTuto.EMULADORES -> {
            val l = e.consolasEmu
            val c = l.getOrNull(e.indice.coerceAtMost((l.size - 1).coerceAtLeast(0)))
            if (c == null) Canvas(Modifier.align(Alignment.Center).size(esc.d(lado * .7f))) { dPartida(b.acento, b.oro) }
            else {
                HistoriaConsolas.de(c.id)?.let { f ->
                    Texto("${f.anio}", lado * .5f, Modifier.align(Alignment.TopCenter), color = Color.White.copy(alpha = .22f), familia = AnybodyAngosta, lineas = 1, traducir = false)
                }
                Box(Modifier.align(Alignment.Center).padding(top = esc.d(lado * .1f)).size(esc.d(lado * .84f))) { Consola3D(c, Modifier.fillMaxSize()) }
                if (!unica) Row(Modifier.align(Alignment.BottomEnd).padding(end = esc.d(40), bottom = esc.d(40)), horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                    l.take(16).forEach { x -> Box(Modifier.size(esc.d(if (x.id == c.id) 70f else 34f), esc.d(34)).clip(formaD(16f, false)).background(if (Diptico.emuladorListo(x)) LOMOS_PASO[2] else LOMOS_PASO[1])) }
                }
            }
        }
        PasoTuto.APARIENCIA -> Box(Modifier.align(Alignment.Center).size(esc.d(lado * .6f), esc.d(lado * .8f)).clip(formaD(120f, false)).background(b.fondo2), contentAlignment = Alignment.Center) {
            if (muestra != null) ArteJuego(muestra, preferirArte = false, maxLado = 640, modifier = Modifier.fillMaxSize())
            else Canvas(Modifier.size(esc.d(lado * .4f))) { dPartida(b.acento, b.oro) }
        }
        else -> {
            val listas = e.consolasEmu.count { Diptico.emuladorListo(it) }
            Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = esc.d(lado * .05f), end = esc.d(lado * .05f), start = esc.d(lado * .05f)), verticalArrangement = Arrangement.spacedBy(esc.d(18))) {
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
                    Dato(lado, e.nombre.ifBlank { "Tu perfil" }) { FotoPerfil(e.extra.perfil, lado * .13f, anillo = false) }
                    Dato(lado, "juegos") { TituloBis("${e.juegos.size}", lado * .1f) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
                    Dato(lado, "consolas listas") { TituloBis("$listas/${e.consolasEmu.size}", lado * .1f) }
                    Dato(lado, "tu tema") { TituloAjustado(TEMAS_INICIALES.firstOrNull { it.id == e.tema }?.nombre ?: Estilo.tema.nombre, lado * .06f, 20f, 2) }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Dato(lado: Float, nombre: String, cifra: @Composable () -> Unit) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    Column(Modifier.weight(1f).height(esc.d(lado * .26f)).clip(formaD(70f, false)).background(b.hoja).padding(horizontal = esc.d(lado * .035f), vertical = esc.d(lado * .025f)), verticalArrangement = Arrangement.SpaceBetween) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { cifra() }
        TX(nombre, lado * .032f, color = b.tenue, peso = FontWeight.Bold)
    }
}

// ———————————————————————————— dibujos ————————————————————————————

/** La «D partida» del ícono, llenando el cuadrado. */
internal fun DrawScope.dPartida(arriba: Color, abajo: Color) {
    val k = size.minDimension / 100f
    val p = Path()
    p.addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, 100 * k, 44 * k, topRightCornerRadius = CornerRadius(48 * k, 43 * k))); drawPath(p, arriba)
    p.reset(); p.addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 56 * k, 100 * k, 100 * k, bottomRightCornerRadius = CornerRadius(48 * k, 43 * k))); drawPath(p, abajo)
}

private fun DrawScope.pieza(k: Color, x: Float, y: Float, w: Float, h: Float, r: Float, cuelga: Boolean) {
    val c = CornerRadius(r, r); val p = Path()
    p.addRoundRect(if (cuelga) androidx.compose.ui.geometry.RoundRect(x, y, x + w, y + h, bottomRightCornerRadius = c) else androidx.compose.ui.geometry.RoundRect(x, y, x + w, y + h, topRightCornerRadius = c))
    drawPath(p, k)
}

private fun DrawScope.carpeta(oro: Color) {
    val k = size.width / 100f
    val p = Path().apply { moveTo(0f, 0f); lineTo(32 * k, 0f); lineTo(41 * k, 11 * k); lineTo(82 * k, 11 * k); quadraticTo(100 * k, 12 * k, 100 * k, 29 * k); lineTo(100 * k, 37 * k); lineTo(0f, 37 * k); close() }
    drawPath(p, TINTA_BIS.copy(alpha = .5f)); pieza(oro, 0f, 41 * k, 100 * k, 38 * k, 24 * k, true)
}

/** La consola de dos pantallas según el modo elegido. */
private fun DrawScope.consolaDibujada(modo: String) {
    val k = size.width / 760f
    val cuerpo = Color(0xFF101214)
    fun caja(x: Float, y: Float, w: Float, h: Float, c: Color, r: Float = 0f) = drawRoundRect(c, Offset(x * k, y * k), Size(w * k, h * k), CornerRadius(r * k))
    caja(0f, 0f, 760f, 424f, cuerpo, 44f); caja(0f, 434f, 760f, 392f, cuerpo, 44f)
    // Arriba: un atardecer con su hoja.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF13604A), Color(0xFF7FB98A)), 22 * k, 400 * k), Offset(22 * k, 22 * k), Size(716 * k, 380 * k))
    drawCircle(Color(0xFFFFF0B8), 58 * k, Offset(520 * k, 160 * k))
    drawPath(Path().apply { moveTo(22 * k, 402 * k); lineTo(22 * k, 330 * k); lineTo(210 * k, 210 * k); lineTo(380 * k, 320 * k); lineTo(560 * k, 230 * k); lineTo(738 * k, 330 * k); lineTo(738 * k, 402 * k); close() }, Color(0xFF0A3B2D))
    pieza(Color(0xE606281F), 22 * k, 244 * k, 390 * k, 158 * k, 70 * k, false)
    // Abajo: los lomos, en negro u otra app.
    when (modo) {
        "una_negra" -> caja(150f, 450f, 460f, 354f, Color.Black)
        "una_libre" -> { caja(150f, 450f, 460f, 354f, Color(0xFFE9EBF0)); listOf(330f, 250f, 370f).forEachIndexed { i, w -> caja(180f, 490f + i * 64, w, 36f, Color(0xFFC3C8D4), 18f) } }
        else -> { caja(150f, 450f, 460f, 354f, Color(0xFF0A3B2D)); for (i in 0..4) pieza(LOMOS_PASO[i], (172 + i * 48 + if (i > 1) 160 else 0) * k, 450 * k, (if (i == 1) 200 else 40) * k, (if (i == 1) 270 else 212 - i * 8) * k, (if (i == 1) 50 else 16) * k, true) }
    }
}
