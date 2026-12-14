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
    val k by animateFloatAsState(if (v.menu == "dippo") 1f else 0f, tween(duracionMovimiento(240)), label = "desenfoque")
    return if (k <= 0.01f) this else this.blur(esc.d(24f * k))
}

/** Velo oscuro de la pantalla que no tiene la ventana (arriba en la Thor). */
@Composable
fun BoxScope.VeloDippo(v: OrigamiVista) {
    val k by animateFloatAsState(if (v.menu == "dippo") 1f else 0f, tween(duracionMovimiento(240)), label = "velo")
    if (k > 0.01f) Box(Modifier.matchParentSize().graphicsLayer { alpha = k }.background(Color(0x99101113)))
}

@Composable
fun BoxScope.VentanaDippo(e: Estado, v: OrigamiVista, doble: Boolean) {
    if (v.menu != "dippo") return
    val esc = LocalEscala.current
    val grupos = remember(v.menuIndice, v.calladoHasta, e.juegoSel) { Origami.gruposDippo() }
    val margen = if (doble) 40f else 56f
    val sep = if (doble) 16f else 24f
    val nada = remember { MutableInteractionSource() }
    // Velo: tocar fuera cierra.
    Box(Modifier.matchParentSize().background(Color(0x8C101113)).clickable(nada, null) { Origami.cerrarMenu() })
    Column(
        Modifier.align(Alignment.Center).offset(y = -esc.d(if (doble) 10 else 24)).width(esc.d(if (doble) 1160 else 1440))
            .graphicsLayer { shadowElevation = 40f * esc.factor * density; shape = formaHoja(0.008f); clip = true }
            .background(OrigamiColor.porcelana)
            .clickable(nada, null) {}
            .padding(horizontal = esc.d(margen), vertical = esc.d(if (doble) 36 else 48)),
    ) {
        // Cabecera: DIPPO, el saludo y en qué está.
        Row(Modifier.fillMaxWidth().height(esc.d(if (doble) 104 else 120)), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(esc.d(if (doble) 104 else 120)).clip(CircleShape).background(OrigamiColor.grafito), contentAlignment = Alignment.Center) {
                DippoOrigami(e, v, if (doble) 84f else 96f)
            }
            Column(Modifier.padding(start = esc.d(28)).weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(esc.d(28), esc.d(4)).background(OrigamiColor.naranja))
                    OT("MENÚ DE DIPPO", 14f, color = Color(0xFF8A7E70), fam = "mono", peso = FontWeight.Medium, espaciado = 3f,
                        modifier = Modifier.padding(start = esc.d(12)))
                }
                val nombre = e.extra.perfil.apodo.trim()
                OT(if (nombre.isEmpty()) "¿En qué te ayudo?" else "¿En qué te ayudo, $nombre?", if (doble) 34f else 40f,
                    color = OrigamiColor.tinta, peso = FontWeight.Bold, modifier = Modifier.padding(top = esc.d(8)))
                val j = Origami.destacado(e)
                OT(if (j != null) "Ahora: ${j.titulo}" else "Tu biblioteca está lista", 16f, color = Color(0xFF6D6357), fam = "mono",
                    traducir = false, modifier = Modifier.padding(top = esc.d(6)))
            }
        }
        Box(Modifier.padding(top = esc.d(if (doble) 24 else 32)).fillMaxWidth().height(esc.d(2)).background(Color(0x1F221F1C)))
        // Las cuatro columnas, iguales.
        var base = 0
        Row(Modifier.padding(top = esc.d(if (doble) 24 else 30)).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(sep))) {
            grupos.forEach { g ->
                val desde = base
                base += g.opciones.size
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
                    Row(Modifier.height(esc.d(30)), verticalAlignment = Alignment.CenterVertically) {
                        IconoOrigami(g.icono, 22f, color = OrigamiColor.naranja)
                        OT(g.nombre.uppercase(), 14f, color = Color(0xFF6D6357), fam = "mono", peso = FontWeight.Medium, espaciado = 2.5f,
                            modifier = Modifier.padding(start = esc.d(10)))
                    }
                    g.opciones.forEachIndexed { k, o -> TarjetaDippo(o, desde + k == v.menuIndice, desde + k, doble) }
                }
            }
        }
    }
    GuiaOrigami(listOf("A" to "Elegir", "B" to "Cerrar"),
        Modifier.align(Alignment.BottomEnd).offset(x = -esc.d(if (doble) 40 else 46), y = -esc.d(if (doble) 34 else 40)))
}

@Composable
private fun TarjetaDippo(o: OpcionOrigami, foco: Boolean, i: Int, doble: Boolean) {
    val esc = LocalEscala.current
    val sube by animateFloatAsState(if (foco) 1f else 0f, tween(duracionMovimiento(160)), label = "tarjeta-dippo")
    val tinta = if (foco) Color(0xFF1A0F08) else OrigamiColor.tinta
    Row(
        Modifier.fillMaxWidth().height(esc.d(92))
            .graphicsLayer { translationY = -4f * sube * esc.factor * density; shadowElevation = 10f * sube * esc.factor * density; shape = formaHoja(0.02f); clip = true }
            .background(if (foco) OrigamiColor.naranja else Color(0xFFE6DAC8))
            .clickable { Origami.cambiar { it.copy(menuIndice = i) }; o.accion() }
            .padding(horizontal = esc.d(if (doble) 14 else 18)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (o.icono.isNotEmpty()) IconoOrigami(o.icono, if (doble) 26f else 30f, color = tinta)
        Column(Modifier.padding(start = esc.d(if (doble) 12 else 14)).weight(1f)) {
            OT(o.titulo, if (doble) 18f else 20f, color = tinta, peso = FontWeight.SemiBold, fam = "texto", lineas = 2)
            if (o.valor.isNotEmpty()) OT(o.valor, 13f, color = if (foco) Color(0xFF2A160A) else Color(0xFF6D6357), fam = "mono",
                traducir = false, modifier = Modifier.padding(top = esc.d(3)))
        }
    }
}

/** Tu perfil, arriba a la derecha junto a la hora: foto o personaje y tu apodo. Tocarlo abre el perfil. */
@Composable
fun PerfilOrigami(e: Estado, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val nombre = e.extra.perfil.apodo.trim().ifEmpty { "Tu perfil" }
    Row(
        modifier.height(esc.d(48)).clip(androidx.compose.foundation.shape.RoundedCornerShape(esc.d(24)))
            .background(Color(0x1FF4EEE4)).clickable { Diptico.abrirPerfil() }.padding(start = esc.d(4), end = esc.d(18)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FotoPerfil(e.extra.perfil, 40f, anillo = false)
        OT(nombre, 22f, peso = FontWeight.SemiBold, fam = "texto", traducir = false, modifier = Modifier.padding(start = esc.d(12)))
    }
}
