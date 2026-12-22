package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.estado.*

/**
 * Personalizar una consola con Colección viva (boceto 9a–9c): todas las opciones en una pantalla, ordenadas en
 * secciones (Carpeta, Imágenes, Cajas, Juego y sonido, Restaurar), y en la otra un panel vivo con la consola,
 * tu historia con ella y una vista previa de lo que estás cambiando.
 */

private val NOTAS_SECCION = mapOf(
    "Carpeta" to "cómo se ve en la biblioteca", "Fondo" to "lo que va detrás en el inicio", "Imágenes" to "su logo", "Cajas" to "forma de los estuches",
    "Juego y sonido" to "emulador y música", "Restaurar" to "dejarla como venía",
)

/** Las opciones en dos columnas de mando y una explicación, sin recortar nombres ni valores. */
@Composable
fun ConsolaOpcionesCV(e: Estado, angosto: Boolean = false) {
    if (bisagraActiva(e)) { PersonalizarBis(e, estrecho = angosto); return }
    val opciones = remember(e) { Diptico.opcionesEditarConsola(e) }
    val c = Consolas.porId(e.consolaEditando)
    val grupos = gruposPersonalizar(opciones)
    val actual = opciones.getOrNull(e.indice)
    val grupo = grupoPersonalizar(actual)
    val alternativas = if (e.desplegable >= 0) opciones.getOrNull(e.desplegable)?.alternativas else null
    LienzoBoceto(if (angosto) 1240f else 1920f, 1080f, Modifier.testTag("consola-opciones-cv"), fondo = LocalColeccion.current.fondo, zoom = if (angosto) 1f else ZOOM_ARRIBA) {
        val esc = LocalEscala.current
        val col = LocalColeccion.current
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf((c?.color ?: col.acento).copy(alpha = .30f), Color.Transparent))))
        Column(Modifier.fillMaxSize().padding(horizontal = esc.d(40), vertical = esc.d(28)), verticalArrangement = Arrangement.spacedBy(esc.d(18))) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
                if (c != null) Box(Modifier.size(esc.d(76)).clip(RoundedCornerShape(esc.d(24))).background(c.color.copy(alpha = .35f)), contentAlignment = Alignment.Center) {
                    IconoConsola(c, 50f, Color.Transparent)
                }
                Column(Modifier.weight(1f)) {
                    TB("PERSONALIZAR", 19f, color = col.sub, peso = FontWeight.ExtraBold, espaciado = 2f)
                    TB(c?.bonito ?: "Carpeta", 42f, titulo = true, lineas = Int.MAX_VALUE)
                }
                if (!angosto) HoraBateria(56f, 22f)
            }
            if (angosto) {
                val fila = rememberLazyListState()
                LaunchedEffect(grupo) {
                    val i = grupos.indexOf(grupo)
                    if (i >= 0) fila.scrollToItem(i)
                }
                androidx.compose.foundation.lazy.LazyRow(state = fila, horizontalArrangement = Arrangement.spacedBy(esc.d(9))) {
                    itemsIndexed(grupos) { _, g ->
                        val on = g == grupo
                        Box(Modifier.clip(CircleShape).background(if (on) col.elegido else col.vidrio)
                            .clickable(enabled = alternativas == null) { Diptico.seleccionarSeccionConsola(g) }
                            .padding(horizontal = esc.d(22), vertical = esc.d(12))) {
                            TB(g, 23f, color = if (on) col.enElegido else col.texto, lineas = Int.MAX_VALUE)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(esc.d(22))) {
                if (!angosto) {
                    Column(Modifier.weight(.24f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
                        EncabezadoMandoConsola("Stick izquierdo", "Sección")
                        val lista = rememberLazyListState()
                        LaunchedEffect(grupo) {
                            val i = grupos.indexOf(grupo)
                            if (i >= 0 && lista.layoutInfo.visibleItemsInfo.none { it.index == i && it.offset >= 0 && it.offset + it.size <= lista.layoutInfo.viewportEndOffset }) lista.scrollToItem(i)
                        }
                        LazyColumn(state = lista, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(9))) {
                            itemsIndexed(grupos) { _, g ->
                                val on = g == grupo
                                val forma = RoundedCornerShape(esc.d(24))
                                Row(Modifier.fillMaxWidth().heightIn(min = esc.d(82)).clip(forma)
                                    .background(if (on) col.elegido else col.vidrio).border(1.dp, col.borde, forma)
                                    .clickable(enabled = alternativas == null) { Diptico.seleccionarSeccionConsola(g) }
                                    .padding(horizontal = esc.d(20), vertical = esc.d(13)),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
                                    Box(Modifier.size(esc.d(12)).clip(CircleShape).background(if (on) col.enElegido else col.sub))
                                    Column(Modifier.weight(1f)) {
                                        TB(g, 28f, titulo = true, color = if (on) col.enElegido else col.texto, lineas = Int.MAX_VALUE)
                                        TB(NOTAS_SECCION[g].orEmpty(), 17f, color = if (on) col.enElegido else col.sub, lineas = Int.MAX_VALUE)
                                    }
                                }
                            }
                        }
                    }
                }
                Column(Modifier.weight(if (angosto) 1f else .48f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
                    EncabezadoMandoConsola("Stick derecho", "Opción")
                    Column(Modifier.weight(1f).fillMaxWidth().vidrio(30f).padding(esc.d(18)), verticalArrangement = Arrangement.spacedBy(esc.d(10))) {
                        val deGrupo = opciones.withIndex().filter { grupoPersonalizar(it.value) == grupo }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                            TB(if (alternativas != null) actual?.titulo.orEmpty() else grupo, 26f, titulo = true, lineas = Int.MAX_VALUE, modifier = Modifier.weight(1f))
                            val pos = if (alternativas != null) e.desplegableSel + 1 else deGrupo.indexOfFirst { it.index == e.indice } + 1
                            TB("$pos / ${alternativas?.size ?: deGrupo.size}", 20f, color = col.sub, traducir = false)
                        }
                        if (alternativas != null) {
                            val lista = rememberLazyListState()
                            LaunchedEffect(e.desplegableSel) {
                                if (e.desplegableSel in alternativas.indices) lista.scrollToItem(e.desplegableSel)
                            }
                            LazyColumn(state = lista, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
                                itemsIndexed(alternativas) { i, valor ->
                                    val on = i == e.desplegableSel
                                    val forma = RoundedCornerShape(esc.d(20))
                                    Row(Modifier.fillMaxWidth().heightIn(min = esc.d(72)).clip(forma)
                                        .background(if (on) col.elegido else col.vidrio)
                                        .clickable { Diptico.elegirDesplegable(i) }.padding(esc.d(16)),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        TB(valor, 26f, color = if (on) col.enElegido else col.texto, lineas = Int.MAX_VALUE, traducir = false, modifier = Modifier.weight(1f))
                                        if (i == actual?.elegida) TB("✓", 26f, color = if (on) col.enElegido else col.texto, traducir = false)
                                    }
                                }
                            }
                        } else {
                            val lista = rememberLazyListState()
                            LaunchedEffect(e.indice, grupo) {
                                val k = deGrupo.indexOfFirst { it.index == e.indice }
                                if (k >= 0 && lista.layoutInfo.visibleItemsInfo.none { it.index == k && it.offset >= 0 && it.offset + it.size <= lista.layoutInfo.viewportEndOffset }) lista.scrollToItem(k)
                            }
                            LazyColumn(state = lista, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
                                itemsIndexed(deGrupo) { _, (i, o) ->
                                    val on = i == e.indice
                                    val forma = RoundedCornerShape(esc.d(22))
                                    Row(Modifier.fillMaxWidth().heightIn(min = esc.d(82)).clip(forma)
                                        .background(if (on) col.texto.copy(alpha = .13f) else col.vidrio)
                                        .then(if (on) Modifier.border(3.dp, col.texto, forma) else Modifier)
                                        .clickable(enabled = !o.apagada) {
                                            if (on) Diptico.aceptarPersonalizarConsola() else Diptico.seleccionarOpcionConsola(i)
                                        }.padding(horizontal = esc.d(18), vertical = esc.d(12)),
                                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                                        o.icono?.let { IconoDiptico(it, col.texto, 30f, acento = col.acento) }
                                        // Separar título y valor libera todo el ancho, incluso para nombres de emuladores y juegos largos.
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(3))) {
                                            TB(o.titulo, 27f, peso = FontWeight.ExtraBold, lineas = Int.MAX_VALUE)
                                            if (o.valor.isNotBlank()) TB(o.valor, 22f, color = col.sub, lineas = Int.MAX_VALUE, traducir = false)
                                        }
                                        if (o.menos != null || !o.alternativas.isNullOrEmpty()) {
                                            TB("‹ ›", 24f, color = col.sub, traducir = false)
                                        } else TB("›", 28f, color = col.sub, traducir = false)
                                    }
                                }
                            }
                        }
                    }
                    if (angosto && actual != null) {
                        Column(Modifier.fillMaxWidth().weight(.34f).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = esc.d(8))) {
                            TB(actual.ayuda.ifBlank { "Aprieta A para cambiarlo." }, 21f, color = col.sub, lineas = Int.MAX_VALUE)
                        }
                    }
                }
                if (!angosto) {
                    Column(Modifier.weight(.28f).fillMaxHeight().vidrio(30f).padding(esc.d(22)), verticalArrangement = Arrangement.spacedBy(esc.d(15))) {
                        TB("QUÉ HACE", 19f, color = col.sub, peso = FontWeight.ExtraBold, espaciado = 2f)
                        val des = androidx.compose.foundation.rememberScrollState()
                        LaunchedEffect(e.indice) { des.scrollTo(0) }
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(des), verticalArrangement = Arrangement.spacedBy(esc.d(15))) {
                            TB(actual?.titulo.orEmpty(), 32f, titulo = true, lineas = Int.MAX_VALUE)
                            TB(actual?.ayuda?.ifBlank { "Aprieta A para cambiarlo." }.orEmpty(), 24f, color = col.texto, lineas = Int.MAX_VALUE, interlineado = 32f)
                            if (actual != null && (actual.menos != null || !actual.alternativas.isNullOrEmpty()) && alternativas == null) {
                                TB("Cambiar sin abrir", 21f, color = col.sub, lineas = Int.MAX_VALUE)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                                    listOf(-1, 1).forEach { d ->
                                        Box(Modifier.weight(1f).clip(RoundedCornerShape(esc.d(18))).background(col.vidrioFuerte)
                                            .clickable { Diptico.ladoEditarConsola(d) }.padding(esc.d(12)), contentAlignment = Alignment.Center) {
                                            TB(if (d < 0) "←" else "→", 28f, traducir = false)
                                        }
                                    }
                                }
                            }
                        }
                        if (actual != null && !actual.apagada) {
                            val accion = if (alternativas != null) "Elegir" else if (actual.menos != null) "Cambiar" else "Abrir"
                            BotonTecla("A", accion, { Diptico.aceptarPersonalizarConsola() }, Modifier.fillMaxWidth(), alto = 64f, principal = true, letra = 25f)
                        }
                        if (!e.unaPantalla) TB("Lo ves cambiar en vivo en la otra pantalla.", 20f, color = col.sub, lineas = Int.MAX_VALUE)
                    }
                }
            }
            if (alternativas != null) PistasFinas("↕" to "Opción", "A" to "Elegir", "B" to "Volver")
            else PistasFinas("L1 R1" to "Sección", "↕" to "Opción", "A" to "Abrir", "B" to "Volver")
        }
    }
}

@Composable
private fun EncabezadoMandoConsola(stick: String, titulo: String) {
    val esc = LocalEscala.current
    val col = LocalColeccion.current
    Row(Modifier.fillMaxWidth().padding(horizontal = esc.d(4)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
        Box(Modifier.size(esc.d(52)).clip(CircleShape).border(2.dp, col.texto, CircleShape), contentAlignment = Alignment.Center) {
            TB("↕", 28f, color = col.texto, traducir = false)
        }
        Column(Modifier.weight(1f)) {
            TB(stick, 24f, peso = FontWeight.ExtraBold, color = col.texto, lineas = Int.MAX_VALUE)
            TB(titulo, 18f, color = col.sub, lineas = Int.MAX_VALUE)
        }
    }
}

/** El panel vivo: la consola grande, tu historia con ella, cómo se verá lo que cambias, tu más jugado y un dato de DIPPO. */
@Composable
fun ConsolaVivaCV(e: Estado) {
    val c = Consolas.porId(e.consolaEditando)
    val opciones = remember(e) { Diptico.opcionesEditarConsola(e) }
    val grupo = opciones.getOrNull(e.indice)?.grupo ?: "Carpeta"
    LienzoBoceto(1240f, 1080f, Modifier.testTag("consola-viva-cv"), fondo = LocalColeccion.current.fondo, zoom = if (e.unaPantalla) 1f else ZOOM_ABAJO) {
        val esc = LocalEscala.current
        val col = LocalColeccion.current
        if (c == null) {
            Box(Modifier.fillMaxSize().padding(esc.d(48)), contentAlignment = Alignment.Center) { PortadaCarpeta(e, e.consolaEditando, Modifier.fillMaxSize().clip(RoundedCornerShape(esc.d(36)))) }
            return@LienzoBoceto
        }
        val juegos = e.juegosPorConsola[c.id].orEmpty()
        val seg = juegos.sumOf { e.datos[it.clave]?.tiempo ?: 0L }
        val terminados = juegos.count { e.datos[it.clave]?.avance == AvanceJuego.TERMINADO.name }
        val favorito = juegos.maxByOrNull { e.datos[it.clave]?.tiempo ?: 0L }?.takeIf { (e.datos[it.clave]?.tiempo ?: 0L) > 0L }
        val ficha = HistoriaConsolas.de(c.id)
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(c.color.copy(alpha = .5f), Color.Transparent))))
        Column(Modifier.fillMaxSize().padding(horizontal = esc.d(44), vertical = esc.d(30)), verticalArrangement = Arrangement.spacedBy(esc.d(18))) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                PildoraVidrio(58f, onClick = { Diptico.cerrarPanel() }) {
                    Box(Modifier.size(esc.d(40), esc.d(36)).clip(CircleShape).border(2.dp, col.texto, CircleShape), contentAlignment = Alignment.Center) { TB("B", 15f, peso = FontWeight.ExtraBold, traducir = false) }
                    TB("Carpetas", 21f, peso = FontWeight.ExtraBold)
                }
                Spacer(Modifier.weight(1f))
                TB("TU ${c.bonito.uppercase()}", 19f, color = col.sub, peso = FontWeight.ExtraBold, espaciado = 2.2f, traducir = false)
            }
            // Consola + datos
            Row(Modifier.fillMaxWidth().weight(1.05f), horizontalArrangement = Arrangement.spacedBy(esc.d(24))) {
                Box(Modifier.weight(1f).fillMaxHeight()) { Consola3D(c, Modifier.fillMaxSize()) }
                Column(Modifier.weight(0.95f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(esc.d(10), Alignment.CenterVertically)) {
                    TB(c.bonito, 48f, titulo = true, lineas = 2)
                    ficha?.let { TB("${it.marca.lowercase().replaceFirstChar { ch -> ch.uppercase() }} · ${it.anio}", 22f, color = col.sub, traducir = false) }
                    Row(horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
                        ChipCifra(if (seg >= 3600) "${seg / 3600} h" else "${seg / 60} min", "jugadas")
                        ChipCifra("${juegos.size}", "juegos")
                        ChipCifra("$terminados", "terminados")
                    }
                    if (!c.sinEmulador) Row(
                        Modifier.clip(CircleShape).background(Color(0x2E2EC4A6)).border(1.dp, Color(0x802EC4A6), CircleShape).clickable { Diptico.seleccionarOpcionConsola(opciones.indexOfFirst { it.titulo == "Emulador" }.coerceAtLeast(0)) }
                            .padding(horizontal = esc.d(20), vertical = esc.d(12)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(10)),
                    ) {
                        Box(Modifier.size(esc.d(12)).clip(CircleShape).background(Color(0xFF2EC4A6)))
                        TB("Emulador: ${Diptico.nombreEmulador(c)}", 20f, peso = FontWeight.ExtraBold, traducir = false)
                    }
                }
            }
            // Así se verá · tu más jugado · DIPPO
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(esc.d(24))) {
                AsiSeVera(e, c, grupo, favorito ?: juegos.firstOrNull(), Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(0.95f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(esc.d(16))) {
                    Row(
                        Modifier.fillMaxWidth().weight(1f).vidrio(32f).padding(esc.d(18)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(16)),
                    ) {
                        if (favorito != null) {
                            ArteJuego(favorito, preferirArte = false, maxLado = 256, modifier = Modifier.size(esc.d(84)).clip(RoundedCornerShape(esc.d(18))))
                            Column(Modifier.weight(1f)) {
                                TB("MÁS JUGADO", 14f, color = col.sub, peso = FontWeight.ExtraBold, espaciado = 1.5f)
                                TB(favorito.titulo, 25f, titulo = true, lineas = 2, traducir = false)
                                val t = e.datos[favorito.clave]?.tiempo ?: 0L
                                TB(if (t >= 3600) "${t / 3600} h" else "${t / 60} min", 18f, color = col.sub, traducir = false)
                            }
                            Box(Modifier.height(esc.d(56)).clip(CircleShape).background(col.elegido).clickable { Diptico.jugarDesdeWidget(favorito.clave) }.padding(horizontal = esc.d(20)), contentAlignment = Alignment.Center) {
                                TB("Jugar", 20f, color = col.enElegido, peso = FontWeight.ExtraBold)
                            }
                        } else TB("Todavía no juegas nada de esta consola. ¡Prueba uno al azar!", 21f, color = col.sub, lineas = 3)
                    }
                    Row(
                        Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(esc.d(32))).background(Coral.copy(alpha = .12f))
                            .border(1.dp, Coral.copy(alpha = .35f), RoundedCornerShape(esc.d(32))).padding(horizontal = esc.d(22), vertical = esc.d(16)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(16)),
                    ) {
                        cl.nikalbazu.diptico.bisa.AvatarBisa(64f * esc.factor)
                        TB(ficha?.historia ?: "Cada consola guarda su historia. ¡Esta es parte de la tuya!", 19f, lineas = 4, interlineado = 25f, modifier = Modifier.weight(1f))
                    }
                }
            }
            // Accesos de la consola (cada uno hace algo)
            Row(Modifier.fillMaxWidth().height(esc.d(84)), horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                AccesoConsola("Ver sus juegos", Modifier.weight(1f)) { Diptico.verJuegosConsola(c.id) }
                AccesoConsola("Uno al azar", Modifier.weight(1f)) { Diptico.azarDeConsola(c.id) }
                if (!e.unaPantalla) AccesoConsola("Intercambiar pantallas", Modifier.weight(1f)) { Diptico.intercambiar() }
            }
        }
    }
}

@Composable
private fun ChipCifra(cifra: String, texto: String) {
    val esc = LocalEscala.current
    val col = LocalColeccion.current
    Row(Modifier.vidrio(24f).padding(horizontal = esc.d(14), vertical = esc.d(9)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
        TB(cifra, 25f, titulo = true, traducir = false)
        TB(texto, 16f, color = col.sub)
    }
}

@Composable
private fun AccesoConsola(texto: String, modifier: Modifier, accion: () -> Unit) {
    val esc = LocalEscala.current
    Box(modifier.fillMaxHeight().vidrio(30f).clickable(onClick = accion), contentAlignment = Alignment.Center) { TB(texto, 21f, peso = FontWeight.ExtraBold) }
}

/** «Así se verá»: la carpeta, la caja o el fondo, según la sección que estás cambiando (se puede elegir a mano). */
@Composable
private fun AsiSeVera(e: Estado, c: Consola, grupo: String, juego: cl.nikalbazu.diptico.data.Juego?, modifier: Modifier) {
    val esc = LocalEscala.current
    val col = LocalColeccion.current
    val auto = when (grupo) { "Cajas" -> 1; "Fondo", "Imágenes", "Juego y sonido" -> 2; else -> 0 }
    var elegida by remember(grupo) { mutableIntStateOf(auto) }
    Column(modifier.vidrio(36f).padding(esc.d(22)), verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
        TB("ASÍ SE VERÁ", 17f, color = col.sub, peso = FontWeight.ExtraBold, espaciado = 2f)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
            listOf("Carpeta", "Caja", "Fondo").forEachIndexed { i, n ->
                val on = i == elegida
                Box(Modifier.height(esc.d(42)).clip(CircleShape).background(if (on) col.elegido else col.texto.copy(alpha = .08f)).clickable { elegida = i }.padding(horizontal = esc.d(16)), contentAlignment = Alignment.Center) {
                    TB(n, 17f, color = if (on) col.enElegido else col.texto, peso = FontWeight.ExtraBold)
                }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when (elegida) {
                0 -> PortadaCarpeta(e, c.id, Modifier.fillMaxHeight().aspectoCuadrado().clip(RoundedCornerShape(esc.d(30))).border(4.dp, col.texto, RoundedCornerShape(esc.d(30))))
                1 -> if (juego != null) CajaJuego(juego, c, Modifier.fillMaxHeight(0.92f), estuche = true) else TB("Sin juegos todavía", 19f, color = col.sub)
                else -> Box(Modifier.fillMaxHeight().aspectRatio(16f / 9f).clip(RoundedCornerShape(esc.d(26))).border(3.dp, col.texto.copy(alpha = .5f), RoundedCornerShape(esc.d(26)))) {
                    FondoConsolaCV(e, c, Modifier.fillMaxSize())
                    Column(Modifier.align(Alignment.CenterStart).padding(start = esc.d(24))) {
                        TB(c.nombre, 34f, titulo = true)
                        TB(nombreModoFondo(modoFondo(e, c.id)), 15f, color = col.sub, peso = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

private fun Modifier.aspectoCuadrado(): Modifier = this.aspectRatio(1f)
