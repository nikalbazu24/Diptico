package cl.nikalbazu.diptico.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.FichaInfo
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.data.Origen
import cl.nikalbazu.diptico.data.OrigenJuego
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Origami · la ficha del juego (prototipo aprobado): arriba el juego en grande con sus botones; abajo una franja
 * horizontal de tarjetas con muchos datos, agrupados en Tu partida, El juego (de origen), Técnico, Logros y Capturas.
 * Todo sale de datos reales: tu historial, Wikipedia y Wikidata, RetroAchievements (si lo conectaste) y el archivo.
 * Lo que no se encuentra no aparece: nunca se inventa un dato. En la Thor: arriba el juego y los datos, abajo los botones.
 */

/** Un dato de la franja. [imagen] = una captura (se dibuja como foto). [clara] = tarjeta de papel (tu próximo paso). */
data class DatoFicha(val etiqueta: String, val valor: String, val sub: String = "", val clara: Boolean = false, val imagen: String? = null)
data class GrupoFicha(val nombre: String, val datos: List<DatoFicha>)

private data class Fuentes(val ficha: FichaInfo?, val origen: OrigenJuego?, val tamano: Long, val logros: cl.nikalbazu.diptico.data.LogrosJuego?, val listo: Boolean)

/** Junta los datos de la ficha (lo de internet se busca una vez y queda guardado en la consola). */
@Composable
private fun datosFicha(e: Estado, j: Juego): List<GrupoFicha> {
    val ctx = LocalContext.current
    val c = Consolas.porId(j.consolaId)
    val f by produceState(Fuentes(null, null, -1L, null, false), j.clave) {
        // Primero lo que ya está guardado (al instante) y después lo de internet.
        val guardada = withContext(Dispatchers.IO) { runCatching { cl.nikalbazu.diptico.data.Fichas.guardada(ctx, j.titulo, c?.bonito ?: "") }.getOrNull() }
        val idioma = Idioma.actual
        val origen0 = guardada?.let { g -> withContext(Dispatchers.IO) { runCatching { Origen.guardado(ctx, g.enlace, idioma) }.getOrNull() } }
        val tam = withContext(Dispatchers.IO) { tamanoArchivo(ctx, j.uri) }
        value = Fuentes(guardada, origen0, tam, null, false)
        // En las pruebas no se sale a internet.
        if (OrigamiPrueba.activo) { value = Fuentes(guardada, origen0, tam, null, true); return@produceState }
        val ficha = guardada ?: withContext(Dispatchers.IO) { runCatching { cl.nikalbazu.diptico.data.Fichas.buscar(ctx, j.titulo, c?.bonito ?: "") }.getOrNull() }
        val origen = origen0 ?: ficha?.let { g -> withContext(Dispatchers.IO) { runCatching { Origen.buscar(ctx, g.enlace, idioma) }.getOrNull() } }
        value = Fuentes(ficha, origen, tam, null, false)
        val logros = if (e.usuarioRA.isNotBlank() && e.claveRA.isNotBlank() && cl.nikalbazu.diptico.data.Logros.tieneLogros(j.consolaId)) withContext(Dispatchers.IO) {
            runCatching {
                val id = Diptico.idsRA.getOrPut(j.clave) { cl.nikalbazu.diptico.data.Logros.buscarJuego(ctx, j.consolaId, listOf(j.titulo), e.claveRA) }
                id?.let { cl.nikalbazu.diptico.data.Logros.deJuego(it, e.usuarioRA, e.claveRA) }
            }.getOrNull()
        } else null
        value = Fuentes(ficha, origen, tam, logros, true)
    }
    val d = e.datos[j.clave]
    return remember(f, d, e.colecciones, j.clave) {
        val g = mutableListOf<GrupoFicha>()
        val enCols = e.colecciones.values.count { j.clave in it.juegos }
        g += GrupoFicha("Tu partida", listOfNotNull(
            DatoFicha("Tiempo jugado", if ((d?.tiempo ?: 0L) > 0L) formatoTiempo(d!!.tiempo) else "—", if ((d?.tiempo ?: 0L) > 0L) "en total" else "aún no lo abres"),
            DatoFicha("Última vez", textoCuando(d?.ultimo ?: 0L), ""),
            DatoFicha("Sesiones", "${d?.sesiones ?: 0}", "veces que lo abriste"),
            DatoFicha("Tu próximo paso", d?.paso?.takeIf { it.isNotBlank() } ?: "Sin anotar", if (d?.paso.isNullOrBlank()) "anótalo desde DIPPO" else "", clara = true),
            DatoFicha("Favorito", if (d?.favorito == true) "Sí" else "No", "Y para cambiarlo"),
            DatoFicha("Colecciones", "$enCols", if (enCols == 0) "en ninguna" else "tuyas"),
        ))
        val o = f.origen
        val origen = mutableListOf<DatoFicha>()
        if (o != null) {
            if (o.desarrollo.isNotEmpty()) origen += DatoFicha("Desarrollo", o.desarrollo.first(), o.desarrollo.drop(1).joinToString(", "))
            if (o.distribucion.isNotEmpty()) origen += DatoFicha("Distribución", o.distribucion.first(), o.distribucion.drop(1).joinToString(", "))
            if (o.lanzamiento.isNotEmpty()) origen += DatoFicha("Lanzamiento", o.lanzamiento, "primer estreno")
            if (o.generos.isNotEmpty()) origen += DatoFicha("Género", o.generos.first(), o.generos.drop(1).take(2).joinToString(", "))
            if (o.modos.isNotEmpty()) origen += DatoFicha("Modos", o.modos.first(), o.modos.drop(1).joinToString(", "))
            if (o.saga.isNotEmpty()) origen += DatoFicha("Saga", o.saga.first(), "")
            if (o.direccion.isNotEmpty()) origen += DatoFicha("Dirección", o.direccion.first(), o.direccion.drop(1).joinToString(", "))
            if (o.musica.isNotEmpty()) origen += DatoFicha("Música", o.musica.first(), o.musica.drop(1).joinToString(", "))
            if (o.motor.isNotEmpty()) origen += DatoFicha("Motor", o.motor.first(), "")
            if (o.clasificacion.isNotEmpty()) origen += DatoFicha("Clasificación", o.clasificacion.joinToString(" · "), "por edad")
            if (o.plataformas > 1) origen += DatoFicha("Plataformas", "${o.plataformas}", "consolas donde salió")
        }
        if (origen.isEmpty()) origen += DatoFicha("Origen", if (f.listo || f.ficha != null) "Sin datos" else "Buscando…",
            if (f.ficha == null && f.listo) "no está en Wikipedia" else "Wikipedia y Wikidata")
        g += GrupoFicha("El juego", origen)
        val tecnico = mutableListOf<DatoFicha>()
        tecnico += DatoFicha("Universo", c?.nombre ?: j.consolaId, c?.bonito ?: "")
        tecnico += DatoFicha("Se abre con", if (c?.sinEmulador == true) "Solo" else Origami.emuladorDe(e, j) ?: "Elegir al abrir", if (c?.sinEmulador == true) "es una app" else "emulador")
        val ext = j.uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast('.', "")?.lowercase().orEmpty()
        if (ext.isNotEmpty() && ext.length <= 5) tecnico += DatoFicha("Archivo", ".$ext", "formato")
        if (f.tamano > 0) tecnico += DatoFicha("Tamaño", formatoBytes(f.tamano), "en tu carpeta")
        tecnico += DatoFicha("Pantallas", if (c?.dosPantallas == true) "Usa las dos" else "Una", if (c?.dosPantallas == true) "como en la consola" else "la otra queda libre")
        g += GrupoFicha("Técnico", tecnico)
        val lg = f.logros
        when {
            lg != null && lg.total > 0 -> g += GrupoFicha("Logros", listOf(
                DatoFicha("Ganados", "${lg.ganados} / ${lg.total}", "RetroAchievements"),
                DatoFicha("Puntos", "${lg.puntosGanados} / ${lg.puntos}", "de este juego"),
            ))
            e.usuarioRA.isBlank() -> g += GrupoFicha("Logros", listOf(DatoFicha("RetroAchievements", "Sin cuenta", "Sistema › Cuentas")))
        }
        val caps = (d?.capturas.orEmpty().map { it to "Tu captura" } + f.ficha?.imagenes.orEmpty().map { it.miniatura to it.fuente }).take(8)
        if (caps.isNotEmpty()) g += GrupoFicha("Capturas", caps.map { (u, fuente) -> DatoFicha(fuente, "", "", imagen = u) })
        g
    }
}

private fun textoCuando(ms: Long): String {
    if (ms <= 0L) return "nunca"
    val dias = ((System.currentTimeMillis() - ms) / 86_400_000L).toInt()
    return when { dias <= 0 -> "hoy"; dias == 1 -> "ayer"; dias < 7 -> "hace $dias días"; dias < 31 -> "hace ${dias / 7} sem."; else -> "hace ${dias / 30} meses" }
}

private fun formatoBytes(b: Long): String = when {
    b >= 1L shl 30 -> String.format(java.util.Locale.ROOT, "%.1f GB", b / (1024.0 * 1024 * 1024))
    b >= 1L shl 20 -> "${b / (1024 * 1024)} MB"
    else -> "${(b / 1024).coerceAtLeast(1)} KB"
}

/** El tamaño del archivo del juego (0 si no se puede saber). */
private fun tamanoArchivo(ctx: android.content.Context, uri: Uri): Long = runCatching {
    when (uri.scheme) {
        "file" -> java.io.File(uri.path ?: return 0L).length()
        "content" -> ctx.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cur ->
            if (cur.moveToFirst() && !cur.isNull(0)) cur.getLong(0) else 0L
        } ?: 0L
        else -> 0L
    }
}.getOrDefault(0L)

private val formaFichaUna = GenericShape { s, _ ->
    val k = s.height / 1080f
    moveTo(338f * k, 0f); lineTo(s.width, 0f); lineTo(s.width, s.height); lineTo(300f * k, s.height); close()
}

// ———————————————————————————— armados ————————————————————————————

/** Una pantalla: la ficha tapa el escenario (las pestañas siguen a la vista). */
@Composable
fun BoxScope.FichaUnica(e: Estado) {
    val sv by OrigamiSec.vista.collectAsState()
    val j = sv.ficha?.let { e.juegosPorClave[it] } ?: return
    val esc = LocalEscala.current
    val grupos = datosFicha(e, j)
    LaunchedEffect(grupos) { OrigamiSec.nDatos = grupos.sumOf { it.datos.size } }
    Box(Modifier.matchParentSize().clip(formaFichaUna).background(OrigamiColor.grafito)) {
        HeroFicha(e, j, Modifier.fillMaxWidth().height(esc.d(640)), doble = false)
        // En la Thor los botones (Jugar, Favorito, Colección, Editar) están abajo: arriba no se repiten.
        HeroTexto(e, j, sv, Modifier.offset(esc.d(372), esc.d(64)).width(esc.d(900)), conBotones = !LocalThorArriba.current)
        FranjaDatos(grupos, sv, Modifier.offset(esc.d(330), esc.d(672)).fillMaxWidth().height(esc.d(300)))
    }
}

/** Thor arriba: el juego en grande y la franja de datos. */
@Composable
fun BoxScope.FichaArriba(e: Estado) {
    val sv by OrigamiSec.vista.collectAsState()
    val j = sv.ficha?.let { e.juegosPorClave[it] } ?: return
    val esc = LocalEscala.current
    val grupos = datosFicha(e, j)
    LaunchedEffect(grupos) { OrigamiSec.nDatos = grupos.sumOf { it.datos.size } }
    Box(Modifier.matchParentSize().background(OrigamiColor.grafito)) {
        HeroFicha(e, j, Modifier.fillMaxWidth().height(esc.d(660)), doble = true)
        HeroTexto(e, j, sv, Modifier.offset(esc.d(150), esc.d(150)).width(esc.d(980)), conBotones = false)
        FranjaDatos(grupos, sv, Modifier.offset(esc.d(130), esc.d(700)).fillMaxWidth().height(esc.d(320)))
    }
}

/** Thor abajo: el título, los botones y atajos a cada grupo de datos (los datos se ven arriba). */
@Composable
fun BoxScope.FichaAbajo(e: Estado) {
    val sv by OrigamiSec.vista.collectAsState()
    val j = sv.ficha?.let { e.juegosPorClave[it] } ?: return
    val esc = LocalEscala.current
    val grupos = datosFicha(e, j)
    Column(Modifier.offset(esc.d(370), esc.d(46)).width(esc.d(820))) {
        RotuloOrigami("Ficha · ${Consolas.porId(j.consolaId)?.nombre ?: ""}", px = 16f)
        OT(j.titulo, 44f, peso = FontWeight.Bold, lineas = 2, traducir = false, modifier = Modifier.padding(top = esc.d(14)))
        BotonesFicha(e, j, sv, Modifier.padding(top = esc.d(28)))
        OT("SUS DATOS, EN LA PANTALLA DE ARRIBA", 14f, color = Color(0xFFBDB3A5), fam = "mono", espaciado = 3f, modifier = Modifier.padding(top = esc.d(44)))
        var inicio = 0
        val inicios = grupos.map { val k = inicio; inicio += it.datos.size; k }
        val grupoActual = if (sv.fz == "d") inicios.indexOfLast { it <= sv.fi } else -1
        Column(Modifier.padding(top = esc.d(16)), verticalArrangement = Arrangement.spacedBy(esc.d(14))) {
            grupos.chunked(3).forEachIndexed { f, fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                    fila.forEachIndexed { k, gr ->
                        val i = f * 3 + k
                        val el = i == grupoActual
                        Column(Modifier.width(esc.d(262)).clip(formaHoja(.02f)).background(if (el) OrigamiColor.naranja else Color(0xFF25272A))
                            .clickable { OrigamiSec.cambiar { it.copy(fz = "d", fi = inicios[i]) } }.padding(esc.d(18))) {
                            OT(gr.nombre, 22f, color = if (el) Color(0xFF1A0F08) else OrigamiColor.blanco, peso = FontWeight.Bold)
                            OT("${gr.datos.size} ${if (gr.datos.size == 1) "dato" else "datos"}", 14f, color = if (el) Color(0xFF2A160A) else Color(0xFFA39A8C), fam = "mono", traducir = false)
                        }
                    }
                }
            }
        }
        OT("↓ baja a los datos · ← → los recorre · L1/R1 otro juego · B vuelve", 17f, color = Color(0xFFA39A8C), fam = "texto", lineas = 2,
            modifier = Modifier.padding(top = esc.d(30)))
    }
}

// ———————————————————————————— piezas ————————————————————————————

/** El fondo de la ficha: el arte del juego (o su paisaje de papel) con velos para leer encima, y la portada inclinada. */
@Composable
private fun BoxScope.HeroFicha(e: Estado, j: Juego, modifier: Modifier, doble: Boolean) {
    val esc = LocalEscala.current
    val p = paletaOrigami(j)
    Box(modifier) {
        EscenaOrigami(j, p, Modifier.fillMaxSize(), figuraX = .6f, figuraAncho = .4f, formato = "ficha")
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to Color(0xF0111416), .38f to Color(0xC8111416), .7f to Color(0x33111416), 1f to Color.Transparent)))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Transparent, .7f to Color.Transparent, 1f to OrigamiColor.grafito)))
        GranoOrigami(Modifier.matchParentSize())
        val img = rememberImagen(j.portada?.takeIf { it.scheme != "app" }, 640)
        if (img != null) Image(img, j.titulo, Modifier.align(Alignment.TopEnd).offset(x = -esc.d(if (doble) 220 else 150), y = esc.d(if (doble) 130 else 80))
            .rotate(3f).width(esc.d(320)).height(esc.d(420)).graphicsLayer { shadowElevation = 30f * esc.factor * density }
            .border(esc.d(8), OrigamiColor.porcelana), contentScale = ContentScale.Crop)
    }
}

@Composable
private fun HeroTexto(e: Estado, j: Juego, sv: OrigamiSecVista, modifier: Modifier, conBotones: Boolean) {
    val esc = LocalEscala.current
    val ctx = LocalContext.current
    val c = Consolas.porId(j.consolaId)
    val p = paletaOrigami(j)
    val resumen by produceState("", j.clave) {
        value = withContext(Dispatchers.IO) { runCatching { cl.nikalbazu.diptico.data.Fichas.guardada(ctx, j.titulo, c?.bonito ?: "")?.resumen }.getOrNull().orEmpty() }
    }
    Column(modifier) {
        RotuloOrigami("Ficha del juego")
        OTItalica(j.titulo.uppercase(), when { j.titulo.length <= 10 -> 100f; j.titulo.length <= 18 -> 78f; else -> 60f }, lineas = 2, sombra = p.sombraTitulo,
            modifier = Modifier.padding(top = esc.d(22)))
        Row(Modifier.padding(top = esc.d(18)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
            c?.let { Box(Modifier.clip(CircleShape).background(Color(0xFFE9DFCF)).padding(horizontal = esc.d(12), vertical = esc.d(3))) { OT(it.nombre, 16f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false) } }
            OT(c?.bonito ?: "", 19f, color = Color(0xFFD6CCBD), fam = "texto", peso = FontWeight.Medium, traducir = false)
        }
        val r = resumen.split(Regex("(?<=[.!?])\\s+")).take(2).joinToString(" ").take(220)
        if (r.isNotBlank()) OT(r, 19f, color = Color(0xFFEDE5D8), fam = "mono", peso = FontWeight.Normal, lineas = 3, interlineado = 27f, traducir = false,
            modifier = Modifier.padding(top = esc.d(18)).widthIn(max = esc.d(820)))
        if (conBotones) BotonesFicha(e, j, sv, Modifier.padding(top = esc.d(26)))
    }
}

@Composable
private fun BotonesFicha(e: Estado, j: Juego, sv: OrigamiSecVista, modifier: Modifier) {
    val esc = LocalEscala.current
    val fav = e.datos[j.clave]?.favorito == true
    val textos = listOf(if (Origami.jugado(e, j)) "Continuar" else "Jugar", if (fav) "★ Favorito" else "☆ Favorito", "+ Colección", "✎ Editar")
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
        textos.forEachIndexed { i, t ->
            val enf = sv.fz == "b" && sv.fi == i
            val principal = i == 0
            Row(
                Modifier.height(esc.d(56)).clip(CircleShape)
                    .background(if (principal) OrigamiColor.porcelana else Color(0x59111416))
                    .border(esc.d(if (enf) 3 else 2), if (enf) OrigamiColor.naranja else if (principal) OrigamiColor.porcelana else Color(0xCCF1E7D8), CircleShape)
                    .clickable { OrigamiSec.cambiar { it.copy(fz = "b", fi = i) }; OrigamiSec.usarBotonFicha(i) }
                    .padding(horizontal = esc.d(26)),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(10)),
            ) {
                if (principal) IconoOrigami("jugar", 20f, OrigamiColor.naranja)
                OT(t, 20f, color = if (principal) OrigamiColor.naranja else OrigamiColor.blanco, peso = FontWeight.Bold)
            }
        }
    }
}

/** La franja horizontal: el nombre del grupo sobre su primera tarjeta, y el foco siempre a la vista. */
@Composable
private fun FranjaDatos(grupos: List<GrupoFicha>, sv: OrigamiSecVista, modifier: Modifier) {
    val esc = LocalEscala.current
    val planos = remember(grupos) { grupos.flatMapIndexed { g, gr -> gr.datos.mapIndexed { k, d -> Triple(if (k == 0) gr.nombre else null, d, g) } } }
    val st = rememberLazyListState()
    LaunchedEffect(sv.fi, sv.fz) { if (sv.fz == "d") st.animateScrollToItem((sv.fi - 2).coerceAtLeast(0)) }
    Box(modifier) {
        LazyRow(Modifier.fillMaxSize(), state = st, contentPadding = PaddingValues(start = esc.d(40), end = esc.d(120), top = esc.d(4)),
            horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
            itemsIndexed(planos) { i, (titulo, d, g) ->
                Column(Modifier.padding(start = esc.d(if (titulo != null && i > 0) 26 else 0))) {
                    Box(Modifier.height(esc.d(40))) { if (titulo != null) RotuloOrigami(titulo, px = 15f) }
                    TarjetaDato(d, sv.fz == "d" && sv.fi == i) { OrigamiSec.cambiar { it.copy(fz = "d", fi = i) } }
                }
            }
        }
        OT("Datos: tu historial · Wikipedia y Wikidata · RetroAchievements", 13f, color = Color(0x99F1E7D8), fam = "mono",
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = esc.d(60), bottom = esc.d(4)))
    }
}

@Composable
private fun TarjetaDato(d: DatoFicha, elegida: Boolean, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    val sube by animateFloatAsState(if (elegida) 1f else 0f, tween(duracionMovimiento(200)), label = "dato")
    val acento = OrigamiColor.naranja
    val ancho = if (d.imagen != null) 300f else 232f
    Box(
        Modifier.size(esc.d(ancho), esc.d(170))
            .graphicsLayer { translationY = -sube * 12f * esc.factor * density; shadowElevation = 10f * esc.factor * density; shape = RoundedCornerShape(esc.d(4)); clip = true }
            .background(if (d.clara) OrigamiColor.porcelana else if (elegida) Color(0xFF2F3236) else Color(0xFF232528))
            .drawWithCache {
                val e34 = 34f * esc.factor * density
                val esquina = Path().apply { moveTo(size.width - e34, 0f); lineTo(size.width, 0f); lineTo(size.width, e34); close() }
                onDrawWithContent { drawContent(); if (elegida) drawPath(esquina, acento) }
            }
            .clickable(onClick = alTocar),
    ) {
        if (d.imagen != null) {
            val img = rememberImagen(Uri.parse(d.imagen), 480)
            if (img != null) Image(img, d.etiqueta, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color(0xB3111416)).padding(horizontal = esc.d(14), vertical = esc.d(6))) {
                OT(d.etiqueta, 13f, color = Color(0xFFE9E0D2), fam = "mono", traducir = d.etiqueta == "Tu captura")
            }
            if (elegida) Box(Modifier.fillMaxSize().border(esc.d(3), acento, RoundedCornerShape(esc.d(4))))
        } else Column(Modifier.padding(esc.d(18))) {
            OT(d.etiqueta.uppercase(), 12f, color = if (d.clara) Color(0xFF6F6458) else Color(0xFFA39A8C), fam = "mono", espaciado = 2.2f)
            OT(d.valor, if (d.valor.length > 14) 22f else 30f, color = if (d.clara) OrigamiColor.tinta else OrigamiColor.blanco, peso = FontWeight.Bold, lineas = 2,
                traducir = false, modifier = Modifier.padding(top = esc.d(10)))
            if (d.sub.isNotBlank()) OT(d.sub, 13f, color = if (d.clara) Color(0xFF6F6458) else Color(0xFFA39A8C), fam = "texto", lineas = 2,
                modifier = Modifier.padding(top = esc.d(6)))
        }
    }
}
