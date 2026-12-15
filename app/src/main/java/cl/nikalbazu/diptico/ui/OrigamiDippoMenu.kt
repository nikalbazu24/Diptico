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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.estado.*

/*
 * La ventana de DIPPO: se abre manteniendo presionado a DIPPO (o Y). Todo lo de atrás queda desenfocado y la hoja
 * muestra todo lo que DIPPO sabe hacer en cuatro columnas medidas iguales (Conversar, Descubrir, Organizar y DIPPO).
 * Medidas (unidades del boceto): una pantalla 1440 de ancho, márgenes 56, columnas separadas 24, tarjetas de 92 de alto
 * separadas 12. En la Thor la ventana va en la pantalla de abajo (1240): 1160 de ancho, márgenes 40, columnas a 16.
 */

/** Desenfoca lo que está detrás mientras la ventana de DIPPO está abierta (Android 12+; antes solo se oscurece). */
@Composable
fun Modifier.desenfoqueDippo(v: OrigamiVista): Modifier {
    val esc = LocalEscala.current
    val k by animateFloatAsState(if (v.menu in Origami.VENTANAS) 1f else 0f, tween(duracionMovimiento(240)), label = "desenfoque")
    return if (k <= 0.01f) this else this.blur(esc.d(24f * k))
}

/** Velo oscuro de la pantalla que no tiene la ventana (arriba en la Thor). */
@Composable
fun BoxScope.VeloDippo(v: OrigamiVista) {
    val k by animateFloatAsState(if (v.menu in Origami.VENTANAS) 1f else 0f, tween(duracionMovimiento(240)), label = "velo")
    if (k > 0.01f) Box(Modifier.matchParentSize().graphicsLayer { alpha = k }.background(Color(0x99101113)))
}

@Composable
fun BoxScope.VentanaDippo(e: Estado, v: OrigamiVista, doble: Boolean) {
    val m = v.menu ?: return
    if (m !in Origami.VENTANAS) return
    val esc = LocalEscala.current
    val margen = if (doble) 40f else 56f
    val nada = remember { MutableInteractionSource() }
    // Velo: tocar fuera cierra (o vuelve, desde los logros).
    Box(Modifier.matchParentSize().background(Color(0x8C101113)).clickable(nada, null) {
        if (m == "perfil_logros") Origami.cambiar { it.copy(menu = "perfil", menuIndice = 0) } else Origami.cerrarMenu()
    })
    Column(
        Modifier.align(Alignment.Center).offset(y = -esc.d(if (doble) 10 else 20)).width(esc.d(if (doble) 1160 else 1780))
            .graphicsLayer { shadowElevation = 40f * esc.factor * density; shape = formaHoja(0.008f); clip = true }
            .background(OrigamiColor.porcelana)
            .clickable(nada, null) {}
            .padding(horizontal = esc.d(margen), vertical = esc.d(if (doble) 36 else 40)),
    ) {
        if (m == "dippo") CabeceraDippo(e, v, doble) else CabeceraPerfil(e, doble, m == "perfil_logros")
        Box(Modifier.padding(top = esc.d(if (doble) 24 else 32)).fillMaxWidth().height(esc.d(2)).background(Color(0x1F221F1C)))
        if (m == "perfil_logros") RejillaLogros(e, v.menuIndice, doble)
        else ColumnasVentana(Origami.gruposDe(m), v.menuIndice, doble)
    }
    GuiaOrigami(if (m == "perfil_logros") listOf("B" to "Volver") else listOf("A" to "Elegir", "B" to "Cerrar"),
        Modifier.align(Alignment.BottomEnd).offset(x = -esc.d(if (doble) 40 else 46), y = -esc.d(if (doble) 34 else 40)))
}

@Composable
private fun CabeceraComun(doble: Boolean, kicker: String, titulo: String, sub: String, cara: @Composable () -> Unit, extra: @Composable () -> Unit = {}) {
    val esc = LocalEscala.current
    Row(Modifier.fillMaxWidth().height(esc.d(if (doble) 104 else 136)), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(esc.d(if (doble) 104 else 136)).clip(CircleShape).background(OrigamiColor.grafito), contentAlignment = Alignment.Center) { cara() }
        Column(Modifier.padding(start = esc.d(28)).weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(esc.d(28), esc.d(4)).background(OrigamiColor.naranja))
                OT(kicker, if (doble) 14f else 18f, color = Color(0xFF8A7E70), fam = "mono", peso = FontWeight.Medium, espaciado = 3f, modifier = Modifier.padding(start = esc.d(12)))
            }
            OT(titulo, if (doble) 34f else 52f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false, modifier = Modifier.padding(top = esc.d(8)))
            OT(sub, if (doble) 16f else 21f, color = Color(0xFF6D6357), fam = "mono", traducir = false, modifier = Modifier.padding(top = esc.d(6)))
        }
        extra()
    }
}

@Composable
private fun CabeceraDippo(e: Estado, v: OrigamiVista, doble: Boolean) {
    val nombre = e.extra.perfil.apodo.trim()
    val j = Origami.destacado(e)
    CabeceraComun(doble, "MENÚ DE DIPPO", if (nombre.isEmpty()) "¿En qué te ayudo?" else "¿En qué te ayudo, $nombre?",
        if (j != null) "Ahora: ${j.titulo}" else "Tu biblioteca está lista", { DippoOrigami(e, v, if (doble) 84f else 110f) })
}

@Composable
private fun CabeceraPerfil(e: Estado, doble: Boolean, logros: Boolean) {
    val esc = LocalEscala.current
    val pf = e.extra.perfil
    val r = remember(e.datos) { runCatching { Diptico.resumenPerfil(e) }.getOrNull() }
    val nombre = e.nombre.trim().ifEmpty { pf.apodo.trim() }.ifEmpty { "Tu perfil" }
    val sub = listOfNotNull(pf.apodo.trim().takeIf { it.isNotEmpty() }?.let { "@$it" }, tituloDe(pf.titulo).takeIf { it.isNotEmpty() },
        r?.consola?.takeIf { it.isNotEmpty() }).joinToString(" · ").ifEmpty { "Tu imagen, tus datos, tus logros y tus cuentas" }
    CabeceraComun(doble, if (logros) "TU PERFIL · LOGROS DE DIPPO" else "TU PERFIL", nombre, sub, { FotoPerfil(pf, if (doble) 92f else 120f, anillo = false) }) {
        if (r != null) Row(horizontalArrangement = Arrangement.spacedBy(esc.d(if (doble) 22 else 34))) {
            DatoPerfil(if (pf.mostrarHoras) "${r.segundos / 3600} h" else "—", "JUGADAS")
            DatoPerfil("${r.juegosJugados}", "JUEGOS")
            if (!doble) DatoPerfil("${r.racha}", "DÍAS SEGUIDOS")
            DatoPerfil("${r.logros}/${r.logrosTotal}", "LOGROS")
        }
    }
}

@Composable
private fun DatoPerfil(valor: String, etiqueta: String) {
    Column {
        OT(valor, 42f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false)
        OT(etiqueta, 16f, color = Color(0xFF8A7E70), fam = "mono", espaciado = 1.6f, modifier = Modifier.padding(top = LocalEscala.current.d(2)))
    }
}

@Composable
private fun ColumnasVentana(grupos: List<GrupoDippo>, elegido: Int, doble: Boolean) {
    val esc = LocalEscala.current
    var base = 0
    Row(Modifier.padding(top = esc.d(if (doble) 24 else 30)).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(if (doble) 16 else 24))) {
        grupos.forEach { g ->
            val desde = base
            base += g.opciones.size
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(if (doble) 12 else 14))) {
                Row(Modifier.height(esc.d(if (doble) 30 else 38)), verticalAlignment = Alignment.CenterVertically) {
                    IconoOrigami(g.icono, if (doble) 22f else 28f, color = OrigamiColor.naranja)
                    OT(g.nombre.uppercase(), if (doble) 14f else 19f, color = Color(0xFF6D6357), fam = "mono", peso = FontWeight.Medium, espaciado = 2.5f,
                        modifier = Modifier.padding(start = esc.d(10)))
                }
                g.opciones.forEachIndexed { k, o -> TarjetaDippo(o, desde + k == elegido, desde + k, doble) }
            }
        }
    }
}

/** Los logros de DIPPO: tres columnas iguales, con su avance real y los ganados en naranja. */
@Composable
private fun RejillaLogros(e: Estado, elegido: Int, doble: Boolean) {
    val esc = LocalEscala.current
    val lista = remember(e.datos) { runCatching { Diptico.progresoLogrosDippo(e) }.getOrDefault(emptyList()) }
    val hechos = remember(e.datos) { runCatching { Diptico.idsLogrosDippo() }.getOrDefault(emptySet()) }
    val filasVisibles = if (doble) 5 else 4
    val primeraFila = ((elegido / 3) - filasVisibles + 1).coerceAtLeast(0)
    Column(Modifier.padding(top = esc.d(if (doble) 24 else 30)), verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
        lista.chunked(3).drop(primeraFila).take(filasVisibles).forEachIndexed { f, fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(if (doble) 16 else 24))) {
                fila.forEachIndexed { c, (l, valor) ->
                    val i = (primeraFila + f) * 3 + c
                    val ganado = l.id in hechos
                    val foco = i == elegido
                    Column(
                        Modifier.weight(1f).height(esc.d(if (doble) 92 else 124))
                            .graphicsLayer { shape = formaHoja(0.02f); clip = true }
                            .background(if (foco) OrigamiColor.naranja else if (ganado) Color(0xFFF4C9B4) else Color(0xFFE6DAC8))
                            .clickable { Origami.cambiar { it.copy(menuIndice = i) } }
                            .padding(horizontal = esc.d(18), vertical = esc.d(12)),
                    ) {
                        OT(l.titulo, if (doble) 17f else 26f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold, fam = "texto", lineas = 1)
                        OT(if (foco) l.descripcion else if (ganado) "Ganado" else "$valor de ${l.meta}", if (doble) 13f else 18f, color = Color(0xFF5E554A), fam = "mono",
                            lineas = 1, modifier = Modifier.padding(top = esc.d(4)))
                        Box(Modifier.padding(top = esc.d(10)).fillMaxWidth().height(esc.d(6)).background(Color(0x26221F1C))) {
                            Box(Modifier.fillMaxWidth((valor.toFloat() / l.meta).coerceIn(0f, 1f)).height(esc.d(6))
                                .background(if (foco) Color(0xFF1A0F08) else OrigamiColor.naranja))
                        }
                    }
                }
                repeat(3 - fila.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun TarjetaDippo(o: OpcionOrigami, foco: Boolean, i: Int, doble: Boolean) {
    val esc = LocalEscala.current
    val sube by animateFloatAsState(if (foco) 1f else 0f, tween(duracionMovimiento(160)), label = "tarjeta-dippo")
    val tinta = if (foco) Color(0xFF1A0F08) else OrigamiColor.tinta
    Row(
        Modifier.fillMaxWidth().height(esc.d(if (doble) 92 else 108))
            .graphicsLayer { translationY = -4f * sube * esc.factor * density; shadowElevation = 10f * sube * esc.factor * density; shape = formaHoja(0.02f); clip = true }
            .background(if (foco) OrigamiColor.naranja else Color(0xFFE6DAC8))
            .clickable { Origami.cambiar { it.copy(menuIndice = i) }; o.accion() }
            .padding(horizontal = esc.d(if (doble) 14 else 22)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (o.icono.isNotEmpty()) IconoOrigami(o.icono, if (doble) 26f else 38f, color = tinta)
        Column(Modifier.padding(start = esc.d(if (doble) 12 else 14)).weight(1f)) {
            OT(o.titulo, if (doble) 18f else 27f, color = tinta, peso = FontWeight.SemiBold, fam = "texto", lineas = 2)
            if (o.valor.isNotEmpty()) OT(o.valor, if (doble) 13f else 18f, color = if (foco) Color(0xFF2A160A) else Color(0xFF6D6357), fam = "mono",
                traducir = false, modifier = Modifier.padding(top = esc.d(3)))
        }
    }
}

/** Tu perfil, arriba a la derecha junto a la hora: foto o personaje y tu apodo. Tocarlo abre el perfil. */
@Composable
fun BotonEditarOrigami(e: Estado, modifier: Modifier = Modifier) {
    // 3.0.5: acceso directo a editar el juego (nombre, imágenes, formatos, emulador…), aparte del perfil.
    val esc = LocalEscala.current
    val j = juegoParaEditar(e) ?: return
    Row(
        modifier.height(esc.d(64)).clip(androidx.compose.foundation.shape.RoundedCornerShape(esc.d(32)))
            .background(Color(0xA60D0F10)).clickable { Diptico.abrirEditorJuego(j.clave) }.padding(start = esc.d(20), end = esc.d(24)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconoOrigami("M26 5l5 5-15 15-6 1 1-6z", 30f, OrigamiColor.naranja)
        OT("Editar juego", 28f, peso = FontWeight.SemiBold, fam = "texto", modifier = Modifier.padding(start = esc.d(12)))
    }
}

/** El juego que se edita con el botón: el de la ficha abierta, el enfocado en un universo o colección, o el destacado. */
fun juegoParaEditar(e: Estado): cl.nikalbazu.diptico.data.Juego? {
    val sv = OrigamiSec.vista.value
    return sv.ficha?.let { e.juegosPorClave[it] } ?: OrigamiSec.juegoEnfocado(e) ?: Origami.destacado(e)
}

@Composable
fun PerfilOrigami(e: Estado, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val nombre = e.extra.perfil.apodo.trim().ifEmpty { "Tu perfil" }
    Row(
        modifier.height(esc.d(64)).clip(androidx.compose.foundation.shape.RoundedCornerShape(esc.d(32)))
            .background(Color(0xA60D0F10)).clickable { Origami.abrirPerfil() }.padding(start = esc.d(6), end = esc.d(24)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FotoPerfil(e.extra.perfil, 54f, anillo = false)
        OT(nombre, 28f, peso = FontWeight.SemiBold, fam = "texto", traducir = false, modifier = Modifier.padding(start = esc.d(14)))
    }
}
