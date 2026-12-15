package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*

/*
 * Editor del juego (Origami), sobre la hoja de papel (lienzo 1750 × 950, igual que las otras ventanas):
 *  · izquierda (600 de ancho): «Así se ve», la vista previa en vivo con la imagen grande + logo (o el nombre), la portada
 *    y el logo sobre grafito, para ver al tiro lo que cambias;
 *  · derecha: las opciones por grupo (Nombre e imágenes, Juego y emulador, La vitrina, Más). La elegida va en naranja
 *    con su ayuda debajo; las que tienen alternativas (el emulador) muestran ‹ › y cambian con ← →.
 * La lógica es opcionesFicha() pestaña 3: la tienda de imágenes, el encuadre y el teclado vuelven solos aquí.
 */

private val TintaEditor = Color(0xFF6D6357)
private val LineaEditor = Color(0x26221F1C)

@Composable
fun EditorJuegoOrigami(e: Estado) {
    val j = e.juegos.firstOrNull { it.clave == e.fichaDe } ?: return
    val ops = Diptico.opcionesFicha()
    val c = Consolas.porId(j.consolaId)
    Box(Modifier.fillMaxSize().testTag("origami-editor-juego")) {
        LienzoBoceto(HOJA_ANCHO, HOJA_ALTO, Modifier.sinCerrar()) {
            val esc = LocalEscala.current
            Column(Modifier.fillMaxSize().padding(start = esc.d(56), end = esc.d(56), top = esc.d(44), bottom = esc.d(36))) {
                CabeceraHoja("Editar juego${c?.let { " · ${it.bonito}" } ?: ""}", j.titulo) {
                    PastillaHoja("Listo", activa = true) { Diptico.cerrarPanel() }
                }
                Box(Modifier.padding(top = esc.d(22)).fillMaxWidth().height(esc.d(2)).background(LineaEditor))
                Row(Modifier.weight(1f).fillMaxWidth().padding(top = esc.d(26)), horizontalArrangement = Arrangement.spacedBy(esc.d(44))) {
                    VistaPreviaJuego(e, j, Modifier.width(esc.d(600)).fillMaxHeight())
                    ListaEditor(e, ops, Modifier.weight(1f).fillMaxHeight())
                }
                val conLista = ops.getOrNull(e.indice)?.alternativas?.isNotEmpty() == true
                GuiaHoja(buildList {
                    add("A" to (if (conLista) "Siguiente" else "Cambiar"))
                    if (conLista) add("◀ ▶" to "Elegir")
                    add("B" to "Listo")
                }, Modifier.align(Alignment.End).padding(top = esc.d(18)))
            }
        }
    }
}

/** «Así se ve»: la imagen grande con el logo encima (como en el Inicio), la portada y el logo solo. */
@Composable
private fun VistaPreviaJuego(e: Estado, j: Juego, modifier: Modifier) {
    val esc = LocalEscala.current
    val logo = rememberImagen(j.logo, 700)
    Column(modifier) {
        RotuloOrigami("Así se ve", px = 17f, color = TintaEditor)
        Box(Modifier.padding(top = esc.d(14)).size(esc.d(600), esc.d(338))
            .graphicsLayer { shadowElevation = 14f * esc.factor * density; shape = formaHoja(.012f); clip = true }
            .background(OrigamiColor.grafito)) {
            if (j.arte != null || j.portada != null) ArteJuego(j, preferirArte = false, maxLado = 900, imagen = "arte", modifier = Modifier.fillMaxSize())
            else CaratulaOrigami(j, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3101113)), startY = 120f)))
            Box(Modifier.align(Alignment.BottomStart).padding(esc.d(26))) {
                if (logo != null) {
                    val prop = logo.width.toFloat() / logo.height.coerceAtLeast(1)
                    val w = minOf(330f, 120f * prop)
                    Image(logo, j.titulo, Modifier.size(esc.d(w), esc.d(w / prop)), contentScale = ContentScale.Fit)
                } else OTItalica(j.titulo.uppercase(), if (j.titulo.length > 22) 34f else 44f, lineas = 2, sombra = Color(0x88000000),
                    modifier = Modifier.width(esc.d(540)))
            }
            if (j.arte == null) EtiquetaVistaPrevia("SIN IMAGEN GRANDE · SE USA LA PORTADA", Modifier.align(Alignment.TopStart).padding(esc.d(16)))
        }
        Row(Modifier.padding(top = esc.d(22)).fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(esc.d(22))) {
            Column(Modifier.width(esc.d(196)).fillMaxHeight()) {
                Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer { shadowElevation = 10f * esc.factor * density; shape = formaHoja(.02f); clip = true }) {
                    CaratulaOrigami(j, Modifier.fillMaxSize())
                }
                OT("PORTADA", 15f, color = TintaEditor, fam = "mono", espaciado = 2.4f, modifier = Modifier.padding(top = esc.d(10)))
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer { shape = formaHoja(.02f); clip = true }.background(OrigamiColor.grafito)
                    .padding(esc.d(20)), contentAlignment = Alignment.Center) {
                    if (logo != null) Image(logo, j.titulo, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OT("Sin logo", 24f, color = Color(0xFFBFB5A7), peso = FontWeight.Bold)
                        OT("Se muestra el nombre escrito", 17f, color = Color(0xFF8C847A), fam = "texto", modifier = Modifier.padding(top = esc.d(4)))
                    }
                }
                OT("LOGO", 15f, color = TintaEditor, fam = "mono", espaciado = 2.4f, modifier = Modifier.padding(top = esc.d(10)))
            }
        }
        val d = e.datos[j.clave]
        val propios = listOfNotNull(
            "nombre".takeIf { d?.titulo != null }, "portada".takeIf { d?.portada != null }, "imagen grande".takeIf { d?.arte != null },
            "logo".takeIf { d?.logo != null }, "música".takeIf { d?.musica != null }, "emulador".takeIf { d?.emulador != null },
        )
        OT(if (propios.isEmpty()) "Todo está como venía." else "Cambiaste: ${propios.joinToString(", ")}.", 18f, color = TintaEditor, fam = "texto",
            lineas = 2, modifier = Modifier.padding(top = esc.d(14)))
    }
}

@Composable
private fun EtiquetaVistaPrevia(texto: String, modifier: Modifier) {
    val esc = LocalEscala.current
    Box(modifier.clip(RoundedCornerShape(esc.d(14))).background(Color(0xB3101113)).padding(horizontal = esc.d(12), vertical = esc.d(5))) {
        OT(texto, 13f, color = Color(0xFFE9E1D5), fam = "mono", espaciado = 1.6f)
    }
}

/** Las opciones por grupo; la elegida en naranja con su ayuda. */
@Composable
private fun ListaEditor(e: Estado, ops: List<Opcion>, modifier: Modifier) {
    val esc = LocalEscala.current
    // Filas planas: un rótulo al empezar cada grupo y después sus opciones (con su número de opción).
    val filas = remember(ops.map { it.titulo to it.grupo }) {
        buildList {
            var grupo: String? = null
            ops.forEachIndexed { i, o ->
                if (o.grupo != grupo) { grupo = o.grupo; add(-1 to (o.grupo ?: "")) }
                add(i to "")
            }
        }
    }
    val st = rememberLazyListState()
    LaunchedEffect(e.indice) {
        val k = filas.indexOfFirst { it.first == e.indice }
        // Al comienzo se ve la lista desde arriba (con el rótulo del primer grupo).
        if (k in 0..2) st.animateScrollToItem(0) else if (k > 0) st.mostrar(if (filas[k - 1].first < 0) k - 1 else k)
    }
    LazyColumn(modifier, state = st, contentPadding = PaddingValues(bottom = esc.d(20)), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
        itemsIndexed(filas) { _, (i, grupo) ->
            if (i < 0) RotuloOrigami(grupo, px = 16f, color = TintaEditor, modifier = Modifier.padding(top = esc.d(14), bottom = esc.d(4)))
            else FilaEditor(ops[i], i == e.indice) { Diptico.actualizar { it.copy(indice = i) }; Diptico.usarOpcionEditor(i) }
        }
    }
}

@Composable
private fun FilaEditor(o: Opcion, elegida: Boolean, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    val tinta = if (elegida) Color(0xFF1A0F08) else OrigamiColor.tinta
    val conLista = o.alternativas?.isNotEmpty() == true
    Row(
        Modifier.fillMaxWidth().graphicsLayer { shape = formaHoja(.01f); clip = true }
            .background(if (elegida) OrigamiColor.naranja else Color(0xFFE6DAC8)).clickable { alTocar() }
            .padding(horizontal = esc.d(26), vertical = esc.d(if (elegida) 20 else 18)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(esc.d(54)).clip(CircleShape).background(if (elegida) Color(0x33000000) else Color(0x14221F1C)), contentAlignment = Alignment.Center) {
            o.icono?.let { IconoDiptico(it, tinta, 28f) }
        }
        Column(Modifier.padding(start = esc.d(20)).weight(1f)) {
            OT(o.titulo, 27f, color = tinta, peso = FontWeight.Bold, lineas = 1)
            if (elegida && o.ayuda.isNotBlank()) OT(o.ayuda, 18f, color = tinta.copy(alpha = .8f), fam = "texto", lineas = 2,
                modifier = Modifier.padding(top = esc.d(6)))
        }
        if (o.valor.isNotBlank()) Row(Modifier.padding(start = esc.d(20)), verticalAlignment = Alignment.CenterVertically) {
            if (conLista && elegida) OT("‹", 30f, color = tinta, traducir = false, modifier = Modifier.padding(end = esc.d(12)))
            Box(Modifier.clip(RoundedCornerShape(esc.d(20))).then(if (elegida) Modifier.background(Color(0x26000000)) else Modifier.border(esc.d(2), LineaEditor, RoundedCornerShape(esc.d(20))))
                .padding(horizontal = esc.d(16), vertical = esc.d(6))) {
                OT(o.valor, 19f, color = tinta, fam = "mono", peso = FontWeight.Medium, lineas = 1, traducir = false)
            }
            if (conLista && elegida) OT("›", 30f, color = tinta, traducir = false, modifier = Modifier.padding(start = esc.d(12)))
        }
        Spacer(Modifier.width(esc.d(4)))
    }
}
