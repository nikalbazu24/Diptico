package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*

/*
 * Editor del juego (Origami 3.0.5), sobre la hoja de papel (1750 × 950, como las otras ventanas):
 *   Imágenes · a la izquierda los formatos (dónde se ve cada imagen, con su proporción real); al centro la imagen dentro
 *              de su marco, que se arrastra, se acerca con dos dedos y se gira, con los botones debajo; a la derecha,
 *              en vivo, cómo queda en los demás formatos.
 *   Datos    · nombre, emulador, música, favorito, buscar todo y volver a lo original.
 */

private val TintaEditor = Color(0xFF6D6357)
private val LineaEditor = Color(0x26221F1C)

@Composable
fun EditorJuegoOrigami(e: Estado) {
    val j = e.juegos.firstOrNull { it.clave == e.fichaDe } ?: return
    val v by EditorJuego.vista.collectAsState()
    val c = Consolas.porId(j.consolaId)
    Box(Modifier.fillMaxSize().testTag("origami-editor-juego")) {
        LienzoBoceto(HOJA_ANCHO, HOJA_ALTO, Modifier.sinCerrar()) {
            val esc = LocalEscala.current
            Column(Modifier.fillMaxSize().padding(start = esc.d(56), end = esc.d(56), top = esc.d(40), bottom = esc.d(32))) {
                CabeceraHoja("Editar juego${c?.let { " · ${it.bonito}" } ?: ""}", j.titulo) {
                    Row(horizontalArrangement = Arrangement.spacedBy(esc.d(10)), verticalAlignment = Alignment.CenterVertically) {
                        PestanaEditor("Imágenes", v.pestana == 0) { EditorJuego.cambiar { it.copy(pestana = 0) } }
                        PestanaEditor("Datos", v.pestana == 1) { EditorJuego.cambiar { it.copy(pestana = 1) }; Diptico.actualizar { it.copy(indice = 0) } }
                        Spacer(Modifier.width(esc.d(16)))
                        PastillaHoja("Listo", activa = true) { Diptico.cerrarPanel() }
                    }
                }
                Box(Modifier.padding(top = esc.d(18)).fillMaxWidth().height(esc.d(2)).background(LineaEditor))
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = esc.d(22))) {
                    if (v.pestana == 0) PestanaImagenes(j, v) else PestanaDatos(e, j)
                }
                GuiaHoja(guiaEditor(e, v), Modifier.align(Alignment.End).padding(top = esc.d(14)))
            }
        }
    }
}

private fun guiaEditor(e: Estado, v: VistaEditorJuego): List<Pair<String, String>> = when {
    v.pestana == 1 -> buildList {
        val conLista = Diptico.opcionesFicha().getOrNull(e.indice)?.alternativas?.isNotEmpty() == true
        add("A" to (if (conLista) "Siguiente" else "Cambiar")); if (conLista) add("◀ ▶" to "Elegir"); add("L1·R1" to "Imágenes"); add("B" to "Listo")
    }
    v.zona == "galeria" -> listOf("◀ ▶" to "Imagen", "A" to "Usar esta", "▲" to "Enmarcar", "▼" to "Ajustes", "B" to "Formatos")
    v.zona == "marco" -> listOf("✛" to "Mover", "X" to "Acercar", "Y" to "Alejar", "A" to "Listo", "B" to "Volver")
    v.zona == "acciones" -> listOf("◀ ▶" to "Elegir", "A" to "Usar", "B" to "Volver")
    v.zona == "fuente" -> listOf("A" to "Usar esta", "B" to "Volver")
    else -> listOf("▲ ▼" to "Formato", "A" to "Enmarcar", "L1·R1" to "Datos", "B" to "Listo")
}

@Composable
private fun PestanaEditor(texto: String, puesta: Boolean, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Box(Modifier.height(esc.d(56)).clip(CircleShape).background(if (puesta) OrigamiColor.tinta else Color.Transparent)
        .border(esc.d(2), if (puesta) OrigamiColor.tinta else LineaEditor, CircleShape).clickable(onClick = alTocar).padding(horizontal = esc.d(26)),
        contentAlignment = Alignment.Center) {
        OT(texto, 22f, color = if (puesta) OrigamiColor.porcelana else OrigamiColor.tinta, peso = FontWeight.Bold)
    }
}

// ———————————————————————————— Imágenes ————————————————————————————

@Composable
private fun PestanaImagenes(j: Juego, v: VistaEditorJuego) {
    val esc = LocalEscala.current
    val f = EditorJuego.formatoActual()
    val m = Marcos.de(j.clave, f.id)
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(esc.d(34))) {
        // Dónde se ve.
        Column(Modifier.width(esc.d(330)).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
            RotuloOrigami("1 · Dónde se ve", px = 16f, color = TintaEditor)
            Spacer(Modifier.height(esc.d(4)))
            Marcos.FORMATOS.forEachIndexed { i, x ->
                val el = i == v.fmt
                val foco = el && v.zona == "formatos"
                Row(Modifier.fillMaxWidth().height(esc.d(84)).graphicsLayer { shape = formaHoja(.012f); clip = true }
                    .background(if (foco) OrigamiColor.naranja else if (el) OrigamiColor.tinta else Color(0xFFE6DAC8))
                    .clickable { EditorJuego.proporcionImagen = 0f; EditorJuego.cambiar { it.copy(fmt = i, zona = "formatos") } }
                    .padding(horizontal = esc.d(18)), verticalAlignment = Alignment.CenterVertically) {
                    val tinta = if (foco) Color(0xFF1A0F08) else if (el) OrigamiColor.porcelana else OrigamiColor.tinta
                    // La forma del formato, en chico.
                    Box(Modifier.width(esc.d(48)), contentAlignment = Alignment.Center) {
                        val w = if (x.proporcion >= 1f) 46f else 46f * x.proporcion
                        Box(Modifier.size(esc.d(w), esc.d(w / x.proporcion)).border(esc.d(2.5f), tinta, RoundedCornerShape(esc.d(3))))
                    }
                    Column(Modifier.padding(start = esc.d(14)).weight(1f)) {
                        OT(x.nombre, 23f, color = tinta, peso = FontWeight.Bold, lineas = 1)
                        OT(x.donde, 14f, color = tinta.copy(alpha = .75f), fam = "texto", lineas = 1)
                    }
                    if (Marcos.de(j.clave, x.id) != null) Box(Modifier.size(esc.d(12)).clip(CircleShape).background(if (foco) Color(0xFF1A0F08) else OrigamiColor.naranja))
                }
            }
        }
        // El marco grande.
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.Bottom) {
                OT("3 · Enmárcala: ${f.nombre}", 23f, color = OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 1, modifier = Modifier.weight(1f))
                OT("Arrastra, pellizca o usa la cruceta", 15f, color = TintaEditor, fam = "mono", lineas = 1)
            }
            Box(Modifier.padding(top = esc.d(12)).fillMaxWidth().weight(1f).clip(RoundedCornerShape(esc.d(8))).drawBehind { cuadriculaPapel() },
                contentAlignment = Alignment.Center) {
                BoxWithConstraints(Modifier.fillMaxSize().padding(esc.d(22)), contentAlignment = Alignment.Center) {
                    val wMax = maxWidth; val hMax = maxHeight
                    val w = if (wMax / hMax > f.proporcion) hMax * f.proporcion else wMax
                    val foco = v.zona == "marco"
                    Box(Modifier.size(w, w / f.proporcion)
                        .graphicsLayer { shadowElevation = 18f * density }
                        .border(esc.d(if (foco) 5 else 3), if (foco) OrigamiColor.naranja else OrigamiColor.tinta)
                        .background(if (f.transparente) OrigamiColor.grafito else Color.Black)
                        .pointerInput(j.clave, f.id) {
                            detectTransformGestures { _, pan, zoom, giro ->
                                EditorJuego.cambiar { it.copy(zona = "marco") }
                                Marcos.cambiar(j.clave, f.id) { x ->
                                    x.copy(x = x.x + pan.x / size.width, y = x.y + pan.y / size.width, zoom = (x.zoom * zoom).coerceIn(.1f, 6f), giro = x.giro + giro)
                                }
                            }
                        }) {
                        ImagenMarco(j, f.id, Modifier.fillMaxSize(), maxLado = 1600)
                        AvisarProporcion(j, f)
                        // Tercios, para acomodar lo importante.
                        Box(Modifier.fillMaxSize().drawBehind {
                            val c = Color.White.copy(alpha = .28f)
                            for (k in 1..2) {
                                drawLine(c, Offset(size.width * k / 3f, 0f), Offset(size.width * k / 3f, size.height), 1.5f)
                                drawLine(c, Offset(0f, size.height * k / 3f), Offset(size.width, size.height * k / 3f), 1.5f)
                            }
                        })
                    }
                }
                if (v.zona == "fuente") ElegirFuente(j, v, Modifier.align(Alignment.Center))
            }
            GaleriaFuentes(j, f, v, Modifier.padding(top = esc.d(12)))
            AccionesMarco(j, v, m ?: Marco(), Modifier.padding(top = esc.d(10)))
        }
        // Así queda en los demás.
        Column(Modifier.width(esc.d(360)).fillMaxHeight()) {
            RotuloOrigami("Así queda en los demás", px = 16f, color = TintaEditor)
            Spacer(Modifier.height(esc.d(10)))
            val otros = Marcos.FORMATOS.filter { it.id != f.id }
            otros.chunked(2).forEach { fila ->
                Row(Modifier.padding(bottom = esc.d(12)), horizontalArrangement = Arrangement.spacedBy(esc.d(12)), verticalAlignment = Alignment.Bottom) {
                    fila.forEach { x ->
                        Column(Modifier.width(esc.d(174)).clickable { EditorJuego.proporcionImagen = 0f; EditorJuego.cambiar { it.copy(fmt = Marcos.FORMATOS.indexOf(x)) } }) {
                            val ancho = if (x.proporcion >= 1f) 174f else 96f
                            Box(Modifier.size(esc.d(ancho), esc.d(ancho / x.proporcion)).clip(RoundedCornerShape(esc.d(4)))
                                .background(if (x.transparente) OrigamiColor.grafito else Color.Black)) {
                                ImagenMarco(j, x.id, Modifier.fillMaxSize(), maxLado = 400)
                            }
                            OT(x.nombre, 14f, color = TintaEditor, fam = "mono", modifier = Modifier.padding(top = esc.d(4)))
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2 · Elige la imagen: lo que encontraron tus fuentes vinculadas (ScreenScraper, SteamGridDB, IGDB, Wikipedia…) para el
 * tipo de este formato, más «Tus archivos» al principio. Tocar una (o A) la pone en este formato.
 */
@Composable
private fun GaleriaFuentes(j: Juego, f: FormatoImagen, v: VistaEditorJuego, modifier: Modifier) {
    val esc = LocalEscala.current
    val tipo = EditorJuego.tipoBusqueda(f)
    LaunchedEffect(j.clave, tipo) { EditorJuego.buscarGaleria(j, tipo) }
    val g by EditorJuego.galeria.collectAsState()
    val foco = v.zona == "galeria"
    val st = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(v.foto, foco) { if (foco) st.animateScrollToItem((v.foto - 2).coerceAtLeast(0)) }
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RotuloOrigami("2 · Elige la imagen", px = 16f, color = if (foco) OrigamiColor.naranja else TintaEditor, modifier = Modifier.weight(1f))
            OT(when {
                g.bajando.isNotEmpty() -> "BAJANDO…"
                g.buscando -> "BUSCANDO EN TUS FUENTES…"
                g.imagenes.isEmpty() -> "SIN RESULTADOS · REVISA TUS FUENTES EN SISTEMA"
                else -> "${g.imagenes.size} DE TUS FUENTES"
            }, 13f, color = TintaEditor, fam = "mono", espaciado = 1.5f)
        }
        val alto = 112f
        val anchoMini = if (f.proporcion >= 1f) alto * minOf(f.proporcion, 2f) else alto * f.proporcion
        androidx.compose.foundation.lazy.LazyRow(Modifier.padding(top = esc.d(8)).fillMaxWidth().height(esc.d(alto + 30f)), state = st,
            horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
            item {
                val el = foco && v.foto == 0
                Column(Modifier.clickable { EditorJuego.cambiar { it.copy(zona = "galeria", foto = 0) }; Diptico.pedirImagenMarco(j.clave, f.id) }) {
                    Box(Modifier.size(esc.d(alto), esc.d(alto)).clip(RoundedCornerShape(esc.d(6))).background(if (el) OrigamiColor.naranja else OrigamiColor.tinta),
                        contentAlignment = Alignment.Center) {
                        OT("+", 46f, color = if (el) Color(0xFF1A0F08) else OrigamiColor.porcelana, peso = FontWeight.Bold)
                    }
                    OT("Tus archivos", 13f, color = TintaEditor, fam = "mono", lineas = 1, modifier = Modifier.padding(top = esc.d(4)))
                }
            }
            itemsIndexed(g.imagenes, key = { _, x -> x.url }) { i, img ->
                val el = foco && v.foto == i + 1
                Column(Modifier.width(esc.d(anchoMini)).clickable { EditorJuego.cambiar { it.copy(zona = "galeria", foto = i + 1) }; EditorJuego.usarDeGaleria(j, img) }) {
                    Box(Modifier.size(esc.d(anchoMini), esc.d(alto)).clip(RoundedCornerShape(esc.d(6)))
                        .background(if (f.transparente) OrigamiColor.grafito else Color(0xFFD8CCB9))
                        .border(esc.d(if (el) 5 else 0), OrigamiColor.naranja, RoundedCornerShape(esc.d(6)))) {
                        val mini = rememberImagen(android.net.Uri.parse(img.miniatura.ifBlank { img.url }), 320)
                        if (mini != null) androidx.compose.foundation.Image(mini, img.nombre, Modifier.fillMaxSize(),
                            contentScale = if (f.transparente) androidx.compose.ui.layout.ContentScale.Fit else androidx.compose.ui.layout.ContentScale.Crop)
                        if (g.bajando == img.url) Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) {
                            OT("…", 30f, color = Color.White)
                        }
                    }
                    OT(img.fuente, 13f, color = if (el) OrigamiColor.naranja else TintaEditor, fam = "mono", lineas = 1, traducir = false, modifier = Modifier.padding(top = esc.d(4)))
                }
            }
            if (g.buscando) item {
                Box(Modifier.size(esc.d(alto * 1.6f), esc.d(alto)).clip(RoundedCornerShape(esc.d(6))).background(Color(0xFFE3D6C3)), contentAlignment = Alignment.Center) {
                    OT("Buscando…", 18f, color = TintaEditor, fam = "texto")
                }
            }
        }
    }
}

/** La proporción de la imagen cargada (para «Que se vea entera»). */
@Composable
private fun AvisarProporcion(j: Juego, f: FormatoImagen) {
    val uri = Marcos.uri(j, f, Marcos.de(j.clave, f.id))
    val img = rememberImagen(uri, 1600)
    LaunchedEffect(img) { img?.let { EditorJuego.proporcionImagen = it.width.toFloat() / it.height.coerceAtLeast(1) } }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.cuadriculaPapel() {
    drawRect(Color(0xFFD8CCB9))
    val t = 26f
    var y = 0
    while (y * t < size.height) {
        var x = y % 2
        while (x * t < size.width) { drawRect(Color(0x0D000000), Offset(x * t, y * t), Size(t, t)); x += 2 }
        y++
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccionesMarco(j: Juego, v: VistaEditorJuego, m: Marco, modifier: Modifier) {
    val esc = LocalEscala.current
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(8)), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
        EditorJuego.ACCIONES.forEachIndexed { i, id ->
            val foco = v.zona == "acciones" && v.accion == i
            val principal = id == "imagen"
            Box(Modifier.height(esc.d(42)).clip(CircleShape)
                .background(if (foco) OrigamiColor.naranja else if (principal) OrigamiColor.tinta else Color.Transparent)
                .border(esc.d(2), if (foco) OrigamiColor.naranja else if (principal) OrigamiColor.tinta else LineaEditor, CircleShape)
                .clickable { EditorJuego.cambiar { it.copy(zona = "acciones", accion = i) }; EditorJuego.usarAccion(j.clave, id) }
                .padding(horizontal = esc.d(14)), contentAlignment = Alignment.Center) {
                OT(EditorJuego.nombreAccion(id, m), 15f, color = if (foco) Color(0xFF1A0F08) else if (principal) OrigamiColor.porcelana else OrigamiColor.tinta,
                    peso = FontWeight.SemiBold, lineas = 1)
            }
        }
    }
}

@Composable
private fun ElegirFuente(j: Juego, v: VistaEditorJuego, modifier: Modifier) {
    val esc = LocalEscala.current
    Column(modifier.width(esc.d(620)).graphicsLayer { shadowElevation = 30f * density; shape = formaHoja(.01f); clip = true }
        .background(OrigamiColor.porcelana).padding(esc.d(26)), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
        RotuloOrigami("¿Qué imagen va en ${EditorJuego.formatoActual().nombre}?", px = 16f, color = TintaEditor)
        Spacer(Modifier.height(esc.d(4)))
        EditorJuego.fuentes(j).forEachIndexed { i, (id, nombre) ->
            val foco = v.fuente == i
            Box(Modifier.fillMaxWidth().height(esc.d(62)).clip(RoundedCornerShape(esc.d(6)))
                .background(if (foco) OrigamiColor.naranja else Color(0xFFE6DAC8))
                .clickable { EditorJuego.elegirFuente(j, id) }.padding(horizontal = esc.d(20)), contentAlignment = Alignment.CenterStart) {
                OT(nombre, 21f, color = if (foco) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.SemiBold, lineas = 1)
            }
        }
        Box(Modifier.align(Alignment.End).clip(CircleShape).clickable { EditorJuego.cambiar { it.copy(zona = "acciones") } }.padding(esc.d(10))) {
            OT("B · Volver", 17f, color = TintaEditor, fam = "mono")
        }
    }
}

// ———————————————————————————— Datos ————————————————————————————

@Composable
private fun PestanaDatos(e: Estado, j: Juego) {
    val esc = LocalEscala.current
    val ops = Diptico.opcionesFicha()
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(esc.d(44))) {
        Column(Modifier.width(esc.d(560)).fillMaxHeight()) {
            RotuloOrigami("Así se ve", px = 16f, color = TintaEditor)
            Box(Modifier.padding(top = esc.d(14)).size(esc.d(560), esc.d(560 / (1920f / 704f)))
                .graphicsLayer { shadowElevation = 14f * density; shape = formaHoja(.012f); clip = true }) {
                EscenaOrigami(j, paletaOrigami(j), Modifier.fillMaxSize(), figuraX = .66f, figuraAncho = .4f, formato = "inicio")
                Box(Modifier.align(Alignment.BottomStart).padding(esc.d(18)).size(esc.d(280), esc.d(93))) {
                    if (j.logo != null || Marcos.de(j.clave, "logo") != null) ImagenMarco(j, "logo", Modifier.fillMaxSize(), maxLado = 600)
                    else OTItalica(j.titulo.uppercase(), 30f, lineas = 2, sombra = Color(0x88000000))
                }
            }
            Row(Modifier.padding(top = esc.d(18)), horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
                Box(Modifier.size(esc.d(150), esc.d(200)).clip(RoundedCornerShape(esc.d(6)))) { CaratulaOrigami(j, Modifier.fillMaxSize()) }
                Column(verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
                    val n = Marcos.cuantos(j.clave)
                    OT(if (n == 0) "Las imágenes están como venían." else "Enmarcaste $n ${if (n == 1) "formato" else "formatos"}.", 19f, color = TintaEditor, fam = "texto", lineas = 2)
                    OT("Las imágenes se cambian en la pestaña «Imágenes» (L1 · R1).", 17f, color = TintaEditor, fam = "texto", lineas = 3)
                }
            }
        }
        ListaEditor(e, ops, Modifier.weight(1f).fillMaxHeight())
    }
}

/** Las opciones por grupo; la elegida en naranja con su ayuda. */
@Composable
private fun ListaEditor(e: Estado, ops: List<Opcion>, modifier: Modifier) {
    val esc = LocalEscala.current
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
    }
}
