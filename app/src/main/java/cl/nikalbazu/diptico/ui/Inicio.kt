@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.blur
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.audio.Medios
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.Panel
import cl.nikalbazu.diptico.estado.Temas
import cl.nikalbazu.diptico.estado.Widget
import cl.nikalbazu.diptico.estado.Widgets

/** Saludo según la hora del día. */
private fun saludo(): String {
    val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when (h) {
        in 5..11 -> "Buenos días"
        in 12..19 -> "Buenas tardes"
        else -> "Buenas noches"
    }
}

/** Mientras se recorren las carpetas, la vitrina cambia sin mover la selección real de la biblioteca. */
@Composable
private fun juegoDelWidget(e: Estado): Juego? {
    // Qué juego muestra (se elige en su menú de edición › Qué muestra).
    when (e.conf("juego", "cual", "elegido")) {
        "ultimo" -> return e.datos.entries.filter { it.value.ultimo > 0 }.maxByOrNull { it.value.ultimo }?.let { e.juegosPorClave[it.key] } ?: e.seleccionado
        "favorito" -> return e.juegos.filter { e.datos[it.clave]?.favorito == true }.let { f ->
            f.getOrNull(((System.currentTimeMillis() / 3_600_000L) % f.size.coerceAtLeast(1)).toInt()) } ?: e.seleccionado
    }
    if (!e.eligiendoConsola || e.vistaConsolas !in Diptico.VISTAS_CARPETAS ||
        e.editandoWidgets || e.panel != Panel.NINGUNO || e.sesion != null) return e.seleccionado
    val juegos = e.visibles
    if (juegos.size < 2) return juegos.firstOrNull()
    var indice by remember(e.consolaSel, juegos) { mutableStateOf(e.indiceSel) }
    LaunchedEffect(e.consolaSel, juegos) {
        while (true) {
            kotlinx.coroutines.delay(6000)
            indice = (indice + 1) % juegos.size
        }
    }
    return juegos[indice]
}

/** Mantener presionado un widget abre SU menú de edición (no el editor en general). */
@Composable
internal fun alMantenerWidget(): () -> Unit {
    val w = LocalWidget.current
    return { Diptico.editarEsteWidget(w?.tipo) }
}

/** El contenido de cada widget según su tipo y su tamaño (1×1, angosto, una fila o grande). */
@Composable
internal fun ContenidoWidget(e: Estado, w: cl.nikalbazu.diptico.estado.Widget, an: Int, al: Int) {
    when {
        w.tipo.startsWith("atajo-") -> WidgetAtajo(e, w.tipo.removePrefix("atajo-"), al)
        w.tipo.startsWith("coleccion-") -> WidgetColeccion(e, w.tipo.removePrefix("coleccion-"), an, al)
        w.tipo.startsWith("imagen") -> WidgetImagen(w)
        w.tipo.startsWith("video") -> WidgetVideo(w, e.sesion == null)
        w.tipo in TIPOS_UTILES -> WidgetUtil(e, w.tipo, an, al)
        w.tipo in planWidgets -> WidgetPlanPartida(e, w.tipo, an, al)
        an == 1 && w.tipo !in herramientasWidgets -> WidgetMini(e, w.tipo, al)
        else -> WidgetVista(e, w.tipo, an, al)
    }
}

/** El widget que se está dibujando (su estilo, color, fondo y esquinas). */
private val planWidgets = setOf("proximaPartida", "colaJuegos", "tengo20")
private val herramientasWidgets = setOf("temporizador", "cronometro", "buscar")

internal val LocalWidget = androidx.compose.runtime.compositionLocalOf<cl.nikalbazu.diptico.estado.Widget?> { null }

@Composable
internal fun Tarjeta(modifier: Modifier = Modifier, alPulsar: (() -> Unit)? = null, contenido: @Composable () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val w = LocalWidget.current
    val forma = RoundedCornerShape(esc.d((w?.radio ?: 22).toFloat()))
    val estilo = w?.estilo ?: "tarjeta"
    val op = w?.opacidad ?: 1f
    val propio = w?.color?.takeIf { it != 0L }?.let { Color(it) }
    val base = propio ?: p.superficie
    val acento = propio ?: Uva
    val fondo = when (estilo) {
        "vidrio" -> Modifier.background(Brush.linearGradient(listOf((propio ?: Color.White).copy(alpha = 0.16f * op), (propio ?: Color.White).copy(alpha = 0.05f * op))))
            .border(esc.d(1.2f), Color.White.copy(alpha = 0.22f), forma)
        "solido" -> Modifier.background(Brush.linearGradient(listOf(acento.copy(alpha = 0.9f * op), acento.copy(alpha = 0.65f * op))))
        "contorno" -> Modifier.border(esc.d(2), acento.copy(alpha = 0.8f), forma)
        "sinfondo" -> Modifier
        // Colección viva: el vidrio del tema, con su borde fino (el mismo de todo el diseño nuevo).
        else -> if (Estilo.decorEnFondo) {
            val oscura = p.fondo.luminance() < 0.3f
            val vidrio = propio ?: if (oscura) androidx.compose.ui.graphics.lerp(p.fondo, p.tinta, 0.07f) else Color.White
            Modifier.background(vidrio.copy(alpha = (if (oscura) 0.66f else 0.78f) * op)).border(esc.d(1), p.tinta.copy(alpha = 0.12f), forma)
        } else Modifier.background(Brush.verticalGradient(listOf(base.copy(alpha = 0.9f * op), base.copy(alpha = 0.7f * op))))
            .border(esc.d(1), Color.White.copy(alpha = 0.06f), forma)
    }
    Box(
        // Primero se recorta a la forma redondeada y después se pinta: así el fondo no queda cuadrado bajo el borde redondo.
        modifier.fillMaxSize().clip(forma).then(fondo)
            .combinedClickable(onClick = { if (alPulsar != null) alPulsar() else w?.let { Diptico.abrirWidgetTipo(it.tipo) } }, onLongClick = alMantenerWidget())
            .padding(esc.d(12)),
    ) {
        contenido()
    }
}

@Composable
private fun WidgetVista(e: Estado, tipo: String, an: Int, al: Int) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    // tam: 1 angosto, 2 mediano, 3 ancho. compacto: una sola fila de alto.
    val tam = when { an >= 4 -> 3; an >= 3 -> 2; else -> 1 }
    val compacto = al == 1
    if (tipo == "progreso") {
        WidgetProgreso(e, an, al)
        return
    }
    if (tipo in WIDGETS_VIVOS) {
        WidgetVivo(e, tipo, an, al)
        return
    }
    if (tipo in planWidgets) {
        WidgetPlanPartida(e, tipo, an, al)
        return
    }
    if (tipo in herramientasWidgets) {
        WidgetHerramienta(e, tipo, an)
        return
    }
    if (compacto && tipo !in setOf("reloj", "musica", "bateria", "frase", "accesos", "notificaciones", "estadisticas", "apps")) {
        WidgetCompacto(e, tipo)
        return
    }
    val variante = LocalWidget.current?.variante ?: 0
    when (tipo) {
        "juego" -> {
            val j = juegoDelWidget(e)
            if ((variante == 1 || an <= 2) && j != null) {
                // Arte de fondo (también en los widgets angostos, donde la caja y el título no caben lado a lado): la imagen del juego llena el widget y el título va encima.
                val forma = RoundedCornerShape(esc.d((LocalWidget.current?.radio ?: 22).toFloat()))
                Box(
                    Modifier.fillMaxSize().clip(forma).background(p.superficie)
                        .combinedClickable(onClick = { Diptico.jugarJuegoMostrado(j.clave) }, onLongClick = alMantenerWidget()),
                ) {
                    ArteJuego(j, preferirArte = true, maxLado = 700, modifier = Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))))
                    Column(Modifier.align(Alignment.BottomStart).padding(esc.d(14))) {
                        if (e.ver("juego", "consola")) Etiqueta(Consolas.porId(j.consolaId)?.nombre ?: "", Sol, 11f)
                        Texto(j.titulo, if (tam >= 2) 22f else 17f, color = Color.White, lineas = 2, sombra = true)
                        if (e.ver("juego", "boton")) {
                            Spacer(Modifier.height(esc.d(6)))
                            Box(Modifier.clip(RoundedCornerShape(50)).fondoBoton(Uva).padding(horizontal = esc.d(14), vertical = esc.d(6))) {
                                Texto("A · ¡Jugar!", 14f, color = SobreUva)
                            }
                        }
                    }
                }
                return
            }
            Tarjeta(alPulsar = { Diptico.jugarJuegoMostrado(j?.clave) }) {
                if (j == null) {
                    Detalle("Elige un juego en el estante", 15f)
                } else {
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        val c = Consolas.porId(j.consolaId)
                        if (c != null) {
                            val base = cajaDe(c)
                            CajaJuego(j, c, escala = minOf((al * 64f) / base.alto, 1.1f))
                        }
                        Spacer(Modifier.width(esc.d(14)))
                        Column(Modifier.weight(1f)) {
                            if (e.ver("juego", "consola")) Etiqueta(c?.nombre ?: "", Coral, 11f)
                            Texto(j.titulo, if (tam >= 2) 22f else 17f, lineas = 2, interlineado = if (tam >= 2) 25f else 20f)
                            if (e.ver("juego", "boton")) {
                                Spacer(Modifier.height(esc.d(8)))
                                Box(Modifier.clip(RoundedCornerShape(50)).background(Uva).padding(horizontal = esc.d(14), vertical = esc.d(6))) {
                                    Texto("A · ¡Jugar!", 14f, color = SobreUva)
                                }
                            }
                        }
                    }
                }
            }
        }
        "reloj" -> Tarjeta {
            // Si hay temporizador o cronómetro andando, se ven en el reloj.
            if (e.temporizadorFin > 0L || e.cronoInicio > 0L) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    Texto(rememberHora(), if (compacto) 22f else 34f, lineas = 1)
                    Spacer(Modifier.height(esc.d(4)))
                    if (e.temporizadorFin > 0L) FilaCuenta(Icono.RELOJ, "Temporizador", cuentaRegresiva(e.temporizadorFin), Coral)
                    if (e.cronoInicio > 0L && !compacto) FilaCuenta(Icono.JUGAR, "Cronómetro", cronometro(e), Uva)
                }
                return@Tarjeta
            }
            if (variante == 1 && !compacto) {
                // Analógico: esfera con manecillas y la fecha al lado (o abajo si es angosto).
                val ahora = rememberHora()
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    RelojAnalogico(ahora, Modifier.fillMaxHeight().aspectRatio(1f))
                    if (an >= 3) {
                        Spacer(Modifier.width(esc.d(14)))
                        Column {
                            Texto(ahora, 24f, lineas = 1)
                            Detalle(cl.nikalbazu.diptico.estado.Idioma.fecha("EEEEdMMMM").replaceFirstChar { it.uppercase() }, 13f, lineas = 2)
                        }
                    }
                }
                return@Tarjeta
            }
            if (variante == 2) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Texto(rememberHora(), if (compacto) 34f else if (al >= 3) 84f else 62f, peso = FontWeight.Medium, lineas = 1)
                }
                return@Tarjeta
            }
            if (compacto) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Texto(rememberHora(), 30f, lineas = 1)
                    Spacer(Modifier.width(esc.d(10)))
                    Detalle(cl.nikalbazu.diptico.estado.Idioma.fecha("EEEdMMM"), 13f, lineas = 1)
                }
                return@Tarjeta
            }
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Texto(rememberHora(), if (al >= 3) 72f else if (tam >= 2) 58f else 44f, interlineado = if (al >= 3) 74f else if (tam >= 2) 60f else 46f, lineas = 1)
                if (e.conf("reloj", "fecha", "si") == "si") Detalle(cl.nikalbazu.diptico.estado.Idioma.fecha("EEEEdMMMM").replaceFirstChar { it.uppercase() }, 14f, lineas = 2)
            }
        }
        "bateria" -> Tarjeta {
            val b = rememberBateria()
            if (variante == 1 && !compacto) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val color = if (b in 0..19) Coral else Uva
                    val linea = p.linea
                    androidx.compose.foundation.Canvas(Modifier.fillMaxHeight(0.92f).aspectRatio(1f)) {
                        val g = size.minDimension * 0.1f
                        val st = androidx.compose.ui.graphics.drawscope.Stroke(g, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        val o = androidx.compose.ui.geometry.Offset(g / 2, g / 2)
                        val t = androidx.compose.ui.geometry.Size(size.width - g, size.height - g)
                        drawArc(linea, 0f, 360f, false, o, t, style = st)
                        drawArc(color, -90f, 360f * b.coerceIn(0, 100) / 100f, false, o, t, style = st)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Texto(if (b >= 0) "$b%" else "—", 22f, lineas = 1)
                        Detalle("Batería", 11f, lineas = 1)
                    }
                }
                return@Tarjeta
            }
            if (compacto) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    IconoDiptico(Icono.BATERIA, if (b in 0..19) Coral else p.tinta, 20f, acento = Coral)
                    Spacer(Modifier.width(esc.d(8)))
                    Texto(if (b >= 0) "$b%" else "—", 20f, lineas = 1, traducir = false)
                    Spacer(Modifier.width(esc.d(10)))
                    Box(Modifier.weight(1f).height(esc.d(9)).clip(RoundedCornerShape(50)).background(p.linea)) {
                        Box(Modifier.fillMaxWidth((b.coerceIn(0, 100)) / 100f).fillMaxHeight().clip(RoundedCornerShape(50)).background(if (b in 0..19) Coral else Uva))
                    }
                }
                return@Tarjeta
            }
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Texto(if (b >= 0) "$b%" else "—", 40f)
                Spacer(Modifier.height(esc.d(8)))
                Box(Modifier.fillMaxWidth().height(esc.d(10)).clip(RoundedCornerShape(50)).background(p.linea)) {
                    Box(Modifier.fillMaxWidth((b.coerceIn(0, 100)) / 100f).fillMaxHeight().clip(RoundedCornerShape(50)).background(if (b in 0..19) Coral else Uva))
                }
                Spacer(Modifier.height(esc.d(6)))
                Detalle("Batería", 13f)
            }
        }
        "musica" -> WidgetMusica(tam, compacto)
        "favoritos" -> Tarjeta {
            val deConsola = e.conf("favoritos", "consola")
            val favs = e.juegos.filter { e.datos[it.clave]?.favorito == true && (deConsola.isEmpty() || it.consolaId == deConsola) }
                .take(e.conf("favoritos", "cuantos").toIntOrNull() ?: if (variante == 1) al * 2 else if (tam >= 3) 6 else if (tam == 2) 4 else 2)
            Column {
                Etiqueta("Favoritos", Coral, 11f)
                Spacer(Modifier.height(esc.d(8)))
                if (favs.isEmpty()) Detalle("Marca favoritos con Y sobre un juego", 14f)
                if (variante == 1) { ListaJuegosWidget(favs); return@Column }
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                    for (j in favs) {
                        val c = Consolas.porId(j.consolaId) ?: continue
                        val base = cajaDe(c)
                        Box(Modifier.clickable { Diptico.elegirConsola("todo"); Diptico.elegirJuego(j.clave) }) {
                            CajaJuego(j, c, escala = minOf((al * 52f) / base.alto, 0.8f))
                        }
                    }
                }
            }
        }
        "frase" -> Tarjeta {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                IconoDiptico(Icono.CHISPA, Sol, 22f, acento = Coral)
                Spacer(Modifier.width(esc.d(10)))
                Texto(fraseDelDia(e), 16f, lineas = if (compacto) 1 else 3)
            }
        }
        "paso" -> Tarjeta(alPulsar = { Diptico.abrirQuedaste() }) {
            val paso = e.seleccionado?.let { e.datos[it.clave]?.paso }.orEmpty()
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoDiptico(Icono.LAPIZ, Coral, 18f)
                    Spacer(Modifier.width(esc.d(8)))
                    Texto("Tu próximo paso", 14f, color = p.acentoTexto)
                }
                Spacer(Modifier.height(esc.d(8)))
                Texto(paso.ifEmpty { "Aprieta Y para anotar dónde quedaste" }, 16f, lineas = 4, color = if (paso.isEmpty()) p.tenue else p.tinta, peso = FontWeight.SemiBold)
            }
        }
        "estadisticas" -> Tarjeta(alPulsar = { Diptico.abrirWidgetTipo("estadisticas") }) {
            val total = e.datos.values.sumOf { it.tiempo }
            if (compacto) {
                // Una fila: el total y la consola más jugada con su barra.
                val top = e.datos.entries.filter { it.value.tiempo > 0 }.groupBy { it.key.substringBefore('/') }
                    .mapValues { (_, v) -> v.sumOf { it.value.tiempo } }.maxByOrNull { it.value }
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    IconoDiptico(Icono.RELOJ, Uva, 20f, acento = Coral)
                    Spacer(Modifier.width(esc.d(8)))
                    Column(Modifier.weight(1f)) {
                        Etiqueta("Estadísticas", p.tenue, 10.5f)
                        Texto(formatoTiempo(total), 15f, lineas = 1)
                    }
                    if (top != null && tam >= 2) {
                        Spacer(Modifier.width(esc.d(8)))
                        Detalle(Consolas.porId(top.key)?.nombre ?: top.key, 12f, lineas = 1)
                    }
                }
                return@Tarjeta
            }
            val porConsola = e.datos.entries.filter { it.value.tiempo > 0 }
                .groupBy { it.key.substringBefore('/') }.mapValues { (_, v) -> v.sumOf { it.value.tiempo } }
                .entries.sortedByDescending { it.value }.take(if (tam >= 2) 4 else 2)
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoDiptico(Icono.RELOJ, Uva, 18f, acento = Coral)
                    Spacer(Modifier.width(esc.d(6)))
                    Etiqueta("Estadísticas", p.tenue, 11f, Modifier.weight(1f))
                    Texto(formatoTiempo(total), 15f, lineas = 1)
                }
                Spacer(Modifier.height(esc.d(8)))
                val maximo = porConsola.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1
                if (porConsola.isEmpty()) Detalle("Juega un rato y aquí verás tus horas por consola.", 13f)
                for ((c, t) in porConsola) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = esc.d(2))) {
                        Texto(Consolas.porId(c)?.nombre ?: c, 12f, modifier = Modifier.width(esc.d(54)), lineas = 1)
                        Box(Modifier.weight(1f).height(esc.d(9)).clip(RoundedCornerShape(50)).background(p.linea)) {
                            Box(Modifier.fillMaxWidth(t / maximo.toFloat()).fillMaxSize().clip(RoundedCornerShape(50)).background(Uva))
                        }
                    }
                }
            }
        }
        "sugerencia" -> {
            val j = remember(e.juegos.size) { e.juegos.filter { (e.datos[it.clave]?.tiempo ?: 0L) == 0L }.ifEmpty { e.juegos }.randomOrNull() }
            Tarjeta(alPulsar = { j?.let { Diptico.elegirConsola("todo"); Diptico.elegirJuego(it.clave) } }) {
                Column {
                    Etiqueta("¿Qué juego hoy?", Coral, 11f)
                    Spacer(Modifier.height(esc.d(6)))
                    if (j == null) Detalle("Agrega juegos para recibir sugerencias.", 13f)
                    else Row(verticalAlignment = Alignment.CenterVertically) {
                        Consolas.porId(j.consolaId)?.let { CajaJuego(j, it, escala = 0.6f) }
                        Spacer(Modifier.width(esc.d(8)))
                        Texto(j.titulo, 15f, lineas = 3)
                    }
                }
            }
        }
        "logros" -> Tarjeta(alPulsar = { Diptico.abrirWidgetTipo("logros") }) {
            val ra = e.perfilRA
            LaunchedEffect(e.usuarioRA) { if (ra == null) Diptico.cargarPerfilRA() }
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoDiptico(Icono.TROFEO, Sol, 18f, acento = Coral)
                    Spacer(Modifier.width(esc.d(8)))
                    Etiqueta("Logros", p.tenue, 11f, Modifier.weight(1f))
                    if (ra != null) Texto("${ra.puntos} pts", 15f, color = Sol)
                }
                Spacer(Modifier.height(esc.d(6)))
                when {
                    e.usuarioRA.isBlank() -> Detalle("Toca para conectar RetroAchievements", 13.5f, lineas = 2)
                    ra == null -> Detalle("Cargando tu perfil…", 13.5f)
                    ra.recientes.isEmpty() -> Detalle("Todavía no ganas logros este mes. ¡A jugar!", 13.5f, lineas = 2)
                    else -> ra.recientes.take(if (al >= 3) 4 else if (compacto) 1 else 2).forEach { (juego, l) ->
                        Row(Modifier.padding(vertical = esc.d(2)), verticalAlignment = Alignment.CenterVertically) {
                            val img = rememberImagen(android.net.Uri.parse(l.imagen), 96)
                            Box(Modifier.size(esc.d(28)).clip(RoundedCornerShape(esc.d(7))).background(p.fondo)) {
                                if (img != null) Image(img, null, Modifier.fillMaxSize())
                            }
                            Spacer(Modifier.width(esc.d(8)))
                            Column(Modifier.weight(1f)) {
                                Texto(l.titulo, 13f, lineas = 1)
                                if (!compacto) Detalle(juego, 11f, lineas = 1)
                            }
                        }
                    }
                }
            }
        }
        "asistente" -> WidgetBisa(e, compacto, al, an)
        "apps" -> Tarjeta { WidgetApps(e, an) }
        "accesos" -> Tarjeta {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // Solo los accesos que caben enteros (nunca uno cortado), y botones que caben en el alto.
                val anchoU = maxWidth.value / esc.factor
                val altoU = maxHeight.value / esc.factor
                val boton = minOf(40f, altoU - (if (al >= 2) 22f else 4f)).coerceAtLeast(24f)
                val cabe = ((anchoU + 6f) / (maxOf(boton, if (al >= 2) 56f else boton) + 6f)).toInt().coerceIn(1, 6)
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Diptico.opcionesCentro().take(cabe).forEach { o ->
                        Column(Modifier.clip(RoundedCornerShape(esc.d(12))).clickable { o.accion() }.padding(esc.d(2)), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(esc.d(boton)).clip(CircleShape).background(p.fondo.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                                o.icono?.let { IconoDiptico(it, p.tinta, boton * 0.55f, acento = Coral) }
                            }
                            // Con una sola fila de alto no caben los nombres.
                            if (al >= 2) Texto(o.titulo, 10.5f, color = p.tenue, lineas = 1, modifier = Modifier.widthIn(max = esc.d(60)))
                        }
                    }
                }
            }
        }
        "notificaciones" -> {
            val avisos by cl.nikalbazu.diptico.audio.Avisos.lista.collectAsState()
            Tarjeta(alPulsar = { Diptico.abrirCentro() }) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconoDiptico(Icono.CAMPANA, p.tinta, 18f, acento = Coral)
                        Spacer(Modifier.width(esc.d(6)))
                        Etiqueta("Notificaciones", p.tenue, 11f, Modifier.weight(1f))
                        if (avisos.isNotEmpty()) Texto("${avisos.size}", 14f, color = Coral)
                    }
                    Spacer(Modifier.height(esc.d(6)))
                    if (avisos.isEmpty()) Detalle("Todo tranquilo.", 13f)
                    avisos.take(if (al >= 3) 4 else 2).forEach { a ->
                        Texto("${a.app}: ${a.titulo.ifBlank { a.texto }}", 12.5f, lineas = 1, modifier = Modifier.padding(vertical = esc.d(2)))
                    }
                }
            }
        }
        "tiempo" -> Tarjeta(alPulsar = { Diptico.abrirWidgetTipo("tiempo") }) {
            val total = e.datos.values.sumOf { it.tiempo }
            val top = e.datos.maxByOrNull { it.value.tiempo }?.takeIf { it.value.tiempo > 0 }
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Etiqueta("Tiempo jugado", p.tenue, 11f)
                Texto(if (total > 0) formatoTiempo(total) else "0 min", 28f, lineas = 1)
                top?.let { (clave, d) ->
                    val t = e.juegosPorClave[clave]?.titulo ?: return@let
                    Detalle("Más jugado: $t (${formatoTiempo(d.tiempo)})", 13f, lineas = 2)
                }
            }
        }
        "recientes" -> Tarjeta {
            val limite = e.conf("recientes", "cuantos").toIntOrNull() ?: if (variante == 1) al * 2 else if (tam >= 3) 5 else if (tam == 2) 3 else 2
            val deConsola = e.conf("recientes", "consola")
            val recientes = remember(e.datos, e.juegos, limite, deConsola) {
                e.datos.entries.asSequence().filter { it.value.ultimo > 0 }.sortedByDescending { it.value.ultimo }
                    .mapNotNull { (k, _) -> e.juegosPorClave[k] }.filter { deConsola.isEmpty() || it.consolaId == deConsola }.take(limite).toList()
            }
            Column {
                if (e.ver("recientes", "titulo")) {
                    Etiqueta("Jugados hace poco", p.tenue, 11f)
                    Spacer(Modifier.height(esc.d(8)))
                }
                if (recientes.isEmpty()) Detalle("Todavía no juegas nada con Origami", 14f)
                if (variante == 1) { ListaJuegosWidget(recientes); return@Column }
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                    for (j in recientes) {
                        val c = Consolas.porId(j.consolaId) ?: continue
                        val base = cajaDe(c)
                        Box(Modifier.clickable { Diptico.elegirConsola("todo"); Diptico.elegirJuego(j.clave) }) {
                            CajaJuego(j, c, escala = minOf((al * 52f) / base.alto, 0.8f))
                        }
                    }
                }
            }
        }
        "fiesta" -> Tarjeta {
            val hoy = e.fiesta
            val prox = Temas.proxima()
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                IconoDiptico(Icono.MUNDO, Sol, 26f, acento = Coral)
                Spacer(Modifier.height(esc.d(6)))
                if (hoy != null) {
                    Texto(hoy.nombre, 18f, lineas = 2)
                    Detalle(hoy.tema.mensaje.ifBlank { hoy.donde }, 13f, lineas = 2)
                } else if (prox != null) {
                    Etiqueta("Próxima fiesta", p.tenue, 11f)
                    Texto(prox.first.nombre, 18f, lineas = 2)
                    Detalle("${prox.second.dayOfMonth}/${prox.second.monthValue} · ${prox.first.donde}", 13f, lineas = 2)
                }
            }
        }
        "consolas" -> Tarjeta {
            Column {
                Etiqueta("Tu colección", p.tenue, 11f)
                Texto("${e.juegos.size} juegos", 26f)
                Detalle("en ${e.consolasConJuegos.size} consolas", 13f)
                Spacer(Modifier.height(esc.d(6)))
                if (e.conf("consolas", "iconos", "si") == "si") Row(horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
                    e.consolasConJuegos.take(if (tam >= 2) 8 else 4).forEach { IconoConsola(it, 24f, p.superficie) }
                }
            }
        }
    }
}

/** Juegos en filas (diseño "Lista" de recientes y favoritos). */
@Composable
private fun ListaJuegosWidget(juegos: List<cl.nikalbazu.diptico.data.Juego>) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Column(verticalArrangement = Arrangement.spacedBy(esc.d(5))) {
        for (j in juegos) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(10))).background(p.fondo.copy(alpha = 0.35f))
                    .clickable { Diptico.elegirConsola("todo"); Diptico.elegirJuego(j.clave) }.padding(horizontal = esc.d(8), vertical = esc.d(5)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Consolas.porId(j.consolaId)?.let { IconoConsola(it, 18f, p.superficie) }
                Spacer(Modifier.width(esc.d(8)))
                Texto(j.titulo, 13f, lineas = 1, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Reloj de manecillas para el widget de reloj (diseño "Analógico"). [hora] como "HH:mm". */
@Composable
private fun RelojAnalogico(hora: String, modifier: Modifier) {
    val p = LocalPaleta.current
    val h = hora.substringBefore(':').toIntOrNull() ?: 0
    val m = hora.substringAfter(':').take(2).toIntOrNull() ?: 0
    val tinta = p.tinta
    val linea = p.linea
    val acento = Coral
    val uva = Uva
    androidx.compose.foundation.Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = center
        drawCircle(uva.copy(alpha = 0.12f), r, c)
        drawCircle(linea, r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.04f))
        for (k in 0 until 12) {
            val a = Math.toRadians(k * 30.0 - 90)
            val largo = if (k % 3 == 0) 0.16f else 0.08f
            val ini = androidx.compose.ui.geometry.Offset(c.x + (r * (0.9f - largo) * kotlin.math.cos(a)).toFloat(), c.y + (r * (0.9f - largo) * kotlin.math.sin(a)).toFloat())
            val fin = androidx.compose.ui.geometry.Offset(c.x + (r * 0.9f * kotlin.math.cos(a)).toFloat(), c.y + (r * 0.9f * kotlin.math.sin(a)).toFloat())
            drawLine(tinta.copy(alpha = if (k % 3 == 0) 0.9f else 0.4f), ini, fin, r * (if (k % 3 == 0) 0.045f else 0.03f), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        fun mano(angulo: Double, largo: Float, grosor: Float, color: Color) {
            val a = Math.toRadians(angulo - 90)
            drawLine(color, c, androidx.compose.ui.geometry.Offset(c.x + (r * largo * kotlin.math.cos(a)).toFloat(), c.y + (r * largo * kotlin.math.sin(a)).toFloat()), r * grosor, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        mano((h % 12) * 30.0 + m * 0.5, 0.5f, 0.08f, tinta)
        mano(m * 6.0, 0.74f, 0.055f, acento)
        drawCircle(acento, r * 0.07f, c)
    }
}

/** Lo que suena en Spotify, YouTube Music u otra app, con botones para controlarlo. */
@Composable
private fun WidgetMusica(tam: Int, compacto: Boolean = false) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val ctx = LocalContext.current
    val permiso by Medios.permiso.collectAsState()
    val s by Medios.sonando.collectAsState()
    if (!permiso) {
        Tarjeta(alPulsar = { Medios.pedirPermiso(ctx) }) {
            if (compacto) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    IconoDiptico(Icono.MUSICA, Uva, 22f, acento = Coral)
                    Spacer(Modifier.width(esc.d(10)))
                    Column(Modifier.weight(1f)) {
                        Texto("Widget de música", 14.5f, lineas = 1)
                        Detalle("Toca para dar permiso", 11.5f, lineas = 1)
                    }
                }
                return@Tarjeta
            }
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                IconoDiptico(Icono.MUSICA, Uva, 26f, acento = Coral)
                Spacer(Modifier.height(esc.d(6)))
                Texto("Widget de música", 17f)
                Detalle("Toca para dar permiso y ver lo que suena en Spotify o YouTube Music.", 13f, lineas = 3)
            }
        }
        return
    }
    Tarjeta {
        val musica = s
        if (compacto) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                IconoDiptico(Icono.MUSICA, Coral, 20f, acento = Uva)
                Spacer(Modifier.width(esc.d(8)))
                Texto(musica?.titulo ?: "Nada sonando", 14.5f, lineas = 1, modifier = Modifier.weight(1f))
                BotonCirculo(if (musica?.reproduciendo == true) Icono.MENU else Icono.JUGAR, grande = true, pausa = musica?.reproduciendo == true) { Medios.alternar() }
                Spacer(Modifier.width(esc.d(6)))
                BotonCirculo(Icono.CONTINUAR) { Medios.siguiente() }
            }
            return@Tarjeta
        }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(esc.d(if (tam >= 2) 96f else 56f)).clip(RoundedCornerShape(esc.d(14))).background(Uva.copy(alpha = 0.25f))
                    .clickable { musica?.paquete?.let { Diptico.abrirPaquete(it) } },
                contentAlignment = Alignment.Center,
            ) {
                val img = musica?.portada
                if (img != null) Image(img.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else IconoDiptico(Icono.MUSICA, p.tinta, 28f, acento = Coral)
            }
            Spacer(Modifier.width(esc.d(12)))
            Column(Modifier.weight(1f)) {
                Etiqueta(musica?.app ?: "Música", Coral, 11f)
                Texto(musica?.titulo ?: "Nada sonando", 16f, lineas = 2)
                if (!musica?.artista.isNullOrBlank()) Detalle(musica!!.artista, 13f, lineas = 1)
                Spacer(Modifier.height(esc.d(6)))
                if (musica == null) {
                    // Nada sonando: accesos a Spotify y YouTube Music.
                    val apps = remember { Diptico.appsMusica().ifEmpty { listOf(cl.nikalbazu.diptico.emu.App("com.spotify.music", "Spotify"), cl.nikalbazu.diptico.emu.App("com.google.android.apps.youtube.music", "YT Music")) } }
                    Row(horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
                        for (a in apps) {
                            Box(
                                Modifier.clip(RoundedCornerShape(50)).fondoBoton(if (a.paquete.contains("spotify")) Color(0xFF1DB954) else Color(0xFFFF0033))
                                    .clickable { Diptico.abrirPaquete(a.paquete) }.padding(horizontal = esc.d(10), vertical = esc.d(5)),
                            ) { Texto(a.nombre, 12.5f, color = Color.White, lineas = 1) }
                        }
                    }
                    return@Column
                }
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(8)), verticalAlignment = Alignment.CenterVertically) {
                    BotonCirculo(Icono.CONTINUAR, invertido = true) { Medios.anterior() }
                    BotonCirculo(if (musica?.reproduciendo == true) Icono.MENU else Icono.JUGAR, grande = true, pausa = musica?.reproduciendo == true) { Medios.alternar() }
                    BotonCirculo(Icono.CONTINUAR) { Medios.siguiente() }
                }
            }
        }
    }
}

@Composable
private fun BotonCirculo(icono: Icono, grande: Boolean = false, invertido: Boolean = false, pausa: Boolean = false, accion: () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val tam = if (grande) 38f else 30f
    Box(
        Modifier.size(esc.d(tam)).clip(CircleShape).background(if (grande) Uva else p.fondo).clickable { accion() },
        contentAlignment = Alignment.Center,
    ) {
        if (pausa) {
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(4))) {
                Box(Modifier.size(esc.d(4), esc.d(14)).clip(RoundedCornerShape(50)).background(SobreUva))
                Box(Modifier.size(esc.d(4), esc.d(14)).clip(RoundedCornerShape(50)).background(SobreUva))
            }
        } else {
            IconoDiptico(
                icono, if (grande) SobreUva else p.tinta, tam * 0.5f,
                modifier = Modifier.graphicsLayer { if (invertido) scaleX = -1f },
            )
        }
    }
}

@Composable
private fun WidgetPlanPartida(e: Estado, tipo: String, an: Int, al: Int) {
    val esc = LocalEscala.current
    val p = LocalPaleta.current
    val juegos = remember(e.juegos, e.datos, tipo) {
        when (tipo) {
            "proximaPartida" -> listOfNotNull(Diptico.ultimoJugado(e))
            "colaJuegos" -> cl.nikalbazu.diptico.estado.PlanPartida.cola(e)
            else -> cl.nikalbazu.diptico.estado.PlanPartida.breves(e)
        }
    }
    val primero = juegos.firstOrNull()
    Tarjeta(alPulsar = { Diptico.abrirWidgetTipo(tipo) }) {
        if (an == 1) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                IconoDiptico(Widgets.icono(tipo), Coral, 22f)
            }
        } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Etiqueta(Widgets.nombre(tipo), p.acentoTexto, 11f)
            Texto(primero?.titulo ?: when (tipo) {
                "proximaPartida" -> "Aún no tienes una sesión"
                "colaJuegos" -> "Agrega un juego pendiente"
                else -> "Aún faltan sesiones"
            }, if (al >= 2) 18f else 13f, lineas = 1)
            if (al >= 2 && primero != null) {
                Spacer(Modifier.height(esc.d(4)))
                val paso = e.datos[primero.clave]?.paso.orEmpty()
                val mapa = e.mapas[primero.clave]
                if (tipo == "proximaPartida") {
                    if (e.ver(tipo, "paso")) Detalle(paso.ifBlank { "Anota dónde quedaste" }, 12f, lineas = 2)
                    if (mapa != null && e.ver(tipo, "mapa")) Detalle("Mapa guardado", 11f, lineas = 1)
                } else Detalle(juegos.drop(1).take(2).joinToString(" · ") { it.titulo }
                    .ifBlank { if (tipo == "tengo20") "Según tus sesiones anteriores" else "Un juego en la cola" }, 12f, lineas = 2)
            }
        }
    }
}

@Composable
private fun WidgetHerramienta(e: Estado, tipo: String, an: Int) {
    val esc = LocalEscala.current
    val p = LocalPaleta.current
    val activo = when (tipo) {
        "temporizador" -> e.temporizadorFin > 0L
        "cronometro" -> e.cronoInicio > 0L
        else -> false
    }
    val valor = when (tipo) {
        "temporizador" -> if (activo) cuentaRegresiva(e.temporizadorFin) else "${e.temporizadorMin} min"
        "cronometro" -> cronometro(e)
        else -> ""
    }
    Tarjeta(alPulsar = { Diptico.abrirWidgetTipo(tipo) }) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            if (an >= 2 || valor.isEmpty()) {
                IconoDiptico(Widgets.icono(tipo), if (activo) Coral else p.tinta, 18f)
                if (an >= 2) Spacer(Modifier.width(esc.d(8)))
            }
            if (valor.isNotEmpty() || an >= 2) Column(Modifier.weight(1f)) {
                if (an >= 2) Detalle(Widgets.nombre(tipo), 12f, lineas = 1)
                if (valor.isNotEmpty()) Texto(valor, if (an == 1) 12f else 19f, lineas = 1)
            }
        }
    }
}

/** Una fila corta para widgets de una sola fila de alto. */
@Composable
private fun WidgetCompacto(e: Estado, tipo: String) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val j = if (tipo == "juego") juegoDelWidget(e) else e.seleccionado
    val (icono, titulo, valor) = when (tipo) {
        "juego" -> Triple(Icono.JUGAR, j?.titulo ?: "Elige un juego", "A · ¡Jugar!")
        "paso" -> Triple(Icono.LAPIZ, "Tu próximo paso", j?.let { e.datos[it.clave]?.paso }.orEmpty().ifEmpty { "Sin anotar" })
        "tiempo" -> Triple(Icono.RELOJ, "Tiempo jugado", formatoTiempo(e.datos.values.sumOf { it.tiempo }))
        "recientes" -> Triple(Icono.CONTINUAR, "Último jugado", e.datos.entries.filter { it.value.ultimo > 0 }.maxByOrNull { it.value.ultimo }?.let { (k, _) -> e.juegosPorClave[k]?.titulo } ?: "Nada aún")
        "fiesta" -> Triple(Icono.MUNDO, e.fiesta?.nombre ?: (Temas.proxima()?.first?.nombre ?: "Fiestas"), e.fiesta?.donde ?: "Próxima fiesta")
        "consolas" -> Triple(Icono.BIBLIOTECA, "${e.juegos.size} juegos", "${e.consolasConJuegos.size} consolas")
        "favoritos" -> Triple(Icono.CORAZON, "Favoritos", "${e.datos.values.count { it.favorito }} juegos")
        else -> Triple(Icono.ESTRELLA, Widgets.nombre(tipo), "")
    }
    Tarjeta(alPulsar = { if (tipo == "juego") Diptico.jugarJuegoMostrado(j?.clave) else if (tipo == "paso") Diptico.abrirPaso() }) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(esc.d(34)).clip(CircleShape).background(Uva.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                IconoDiptico(icono, p.tinta, 18f, acento = Coral)
            }
            Spacer(Modifier.width(esc.d(10)))
            Column(Modifier.weight(1f)) {
                Texto(titulo, 15f, lineas = 1)
                if (valor.isNotEmpty()) Texto(valor, 12.5f, color = p.tenue, familia = Nunito, peso = FontWeight.Bold, lineas = 1)
            }
        }
    }
}

/** Una frase distinta cada día para el widget de saludo. */
internal fun fraseDelDia(e: Estado): String {
    val frases = listOf(
        "Hoy es un buen día para terminar ese juego pendiente.",
        "Un nivel más y paras. (Seguro que no.)",
        "Los clásicos nunca pasan de moda.",
        "Guarda la partida antes del jefe final.",
        "¿Y si hoy pruebas un juego que nunca has jugado?",
        "La mejor consola es la que tienes a mano.",
        "Recuerda tomar agua entre partidas.",
        "Perder también es parte del juego: se aprende y se vuelve a intentar.",
        "Jugar con alguien más duplica la diversión.",
        "Pausa, respira, sigue. Así se gana.",
        "Ese juego que dejaste a medias te está esperando.",
        "Hoy cuenta cada pequeño avance.",
        "Mira a lo lejos un momento: tus ojos te lo agradecen.",
        "No hay apuro: el mejor ritmo es el tuyo.",
    )
    if (e.fraseExtra == 0) e.fiesta?.tema?.mensaje?.takeIf { it.isNotBlank() }?.let { return it }
    return frases[(java.time.LocalDate.now().dayOfYear + e.fraseExtra) % frases.size]
}

/** Un widget con tu propia imagen o GIF animado. */
@Composable
internal fun WidgetImagen(w: cl.nikalbazu.diptico.estado.Widget) {
    val esc = LocalEscala.current
    // Sin fondo (siempre, salvo que elijas "Color", "Vidrio" o "Contorno" en el estudio): los PNG y GIF con transparencia
    // flotan sobre el inicio, sin tarjeta detrás. La imagen se ajusta entera al tamaño del widget.
    val forma = RoundedCornerShape(esc.d(w.radio.toFloat()))
    val conFondo = w.estilo == "solido" || w.estilo == "vidrio" || w.estilo == "contorno"
    val propio = w.color.takeIf { it != 0L }?.let { Color(it) } ?: Uva
    Box(
        Modifier.fillMaxSize()
            .then(if (conFondo || w.variante == 1) Modifier.clip(forma) else Modifier)
            .then(
                when (w.estilo) {
                    "solido" -> Modifier.background(propio.copy(alpha = 0.8f * w.opacidad))
                    "vidrio" -> Modifier.background(Color.White.copy(alpha = 0.14f * w.opacidad)).border(esc.d(1.2f), Color.White.copy(alpha = 0.22f), forma)
                    "contorno" -> Modifier.border(esc.d(2), propio.copy(alpha = 0.8f), forma)
                    else -> Modifier
                },
            )
            .combinedClickable(onClick = { Diptico.abrirWidgetTipo(w.tipo) }, onLongClick = alMantenerWidget()),
    ) {
        if (w.uri == null) {
            Column(Modifier.fillMaxSize().clip(forma).background(LocalPaleta.current.superficie.copy(alpha = 0.6f)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                IconoDiptico(Icono.PORTADA, LocalPaleta.current.tenue, 22f, acento = Coral)
                Detalle("Toca para elegir", 11f, lineas = 1)
            }
        }
        w.uri?.let { ImagenAnimada(android.net.Uri.parse(it), Modifier.fillMaxSize(), recortar = w.variante == 1) }
    }
}

/**
 * Un video corto como widget: se repite en silencio, decodificado por hardware en una TextureView
 * (no recarga la interfaz) y se pausa solo mientras juegas o cuando no se ve.
 */
@Composable
internal fun WidgetVideo(w: cl.nikalbazu.diptico.estado.Widget, activo: Boolean) {
    val esc = LocalEscala.current
    val uri = w.uri ?: return
    val forma = RoundedCornerShape(esc.d(w.radio.toFloat()))
    val reproductor = remember(uri) { android.media.MediaPlayer() }
    var listo by remember(uri) { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(uri) {
        onDispose { try { reproductor.release() } catch (ex: Exception) { cl.nikalbazu.diptico.estado.Fallas.anotar(ex) } }
    }
    LaunchedEffect(activo, listo) {
        if (!listo) return@LaunchedEffect
        try { if (activo) reproductor.start() else reproductor.pause() } catch (ex: Exception) { cl.nikalbazu.diptico.estado.Fallas.anotar(ex) }
    }
    Box(Modifier.fillMaxSize().clip(forma).combinedClickable(onClick = { Diptico.abrirWidgetTipo(w.tipo) }, onLongClick = alMantenerWidget())) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { c ->
                android.view.TextureView(c).apply {
                    isOpaque = false
                    surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, ancho: Int, alto: Int) {
                            try {
                                reproductor.reset()
                                reproductor.setDataSource(c, android.net.Uri.parse(uri))
                                reproductor.setSurface(android.view.Surface(st))
                                reproductor.isLooping = true
                                reproductor.setVolume(0f, 0f)
                                reproductor.setOnPreparedListener { mp ->
                                    // Recorta al centro para llenar el widget sin deformarse.
                                    val vw = mp.videoWidth.toFloat(); val vh = mp.videoHeight.toFloat()
                                    if (vw > 0 && vh > 0 && width > 0 && height > 0) {
                                        val k = maxOf(width / vw, height / vh)
                                        val m = android.graphics.Matrix()
                                        m.setScale(vw * k / width, vh * k / height, width / 2f, height / 2f)
                                        setTransform(m)
                                    }
                                    listo = true
                                    if (activo) mp.start()
                                }
                                reproductor.prepareAsync()
                            } catch (ex: Exception) { cl.nikalbazu.diptico.estado.Fallas.anotar(ex) }
                        }
                        override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, ancho: Int, alto: Int) {}
                        override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean { try { reproductor.pause() } catch (ex: Exception) { cl.nikalbazu.diptico.estado.Fallas.anotar(ex) }; return true }
                        override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) {}
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Widgets de una columna de ancho (1×1, 1×2…): solo lo esencial, grande y al centro. */
@Composable
private fun WidgetMini(e: Estado, tipo: String, al: Int) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val j = if (tipo == "juego") juegoDelWidget(e) else null
    val m by cl.nikalbazu.diptico.audio.Medios.sonando.collectAsState()
    val avisos by cl.nikalbazu.diptico.audio.Avisos.lista.collectAsState()
    val bateria = rememberBateria()
    val (icono, valor) = when (tipo) {
        "reloj" -> null to rememberHora()
        "bateria" -> Icono.BATERIA to (if (bateria >= 0) "$bateria%" else "—")
        "tiempo", "estadisticas" -> Icono.RELOJ to "${e.datos.values.sumOf { it.tiempo } / 3600} h"
        "consolas" -> Icono.BIBLIOTECA to "${e.juegos.size}"
        "favoritos" -> Icono.CORAZON to "${e.datos.values.count { it.favorito }}"
        "notificaciones" -> Icono.CAMPANA to "${avisos.size}"
        "logros" -> Icono.TROFEO to (e.perfilRA?.puntos?.let { "$it" } ?: "—")
        "musica" -> Icono.MUSICA to (if (m?.reproduciendo == true) "▶" else "")
        else -> Widgets.icono(tipo) to ""
    }
    // Juego, recientes y sugerencia: la portada llena el widget.
    val portada = when (tipo) {
        "juego" -> j
        "recientes" -> e.datos.entries.filter { it.value.ultimo > 0 }.maxByOrNull { it.value.ultimo }?.let { (k, _) -> e.juegosPorClave[k] }
        "favoritos" -> e.juegos.firstOrNull { e.datos[it.clave]?.favorito == true }
        else -> null
    }
    if (portada != null) {
        val forma = RoundedCornerShape(esc.d((LocalWidget.current?.radio ?: 22).toFloat()))
        Box(Modifier.fillMaxSize().clip(forma).combinedClickable(onClick = { if (tipo == "juego") Diptico.jugarJuegoMostrado(portada.clave) else Diptico.abrirWidgetTipo(tipo) }, onLongClick = alMantenerWidget())) {
            ArteJuego(portada, preferirArte = false, maxLado = 360, modifier = Modifier.fillMaxSize())
            if (tipo != "juego") Box(Modifier.align(Alignment.TopEnd).padding(esc.d(5)).size(esc.d(22)).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                IconoDiptico(Widgets.icono(tipo), Color.White, 12f)
            }
        }
        return
    }
    if (tipo == "asistente") {
        Tarjeta {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { cl.nikalbazu.diptico.bisa.AvatarBisa(esc.d(minOf(56f, 30f * al)).value) }
        }
        return
    }
    Tarjeta(alPulsar = { if (tipo == "musica") cl.nikalbazu.diptico.audio.Medios.alternar() else Diptico.abrirWidgetTipo(tipo) }) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (icono != null) IconoDiptico(icono, p.tinta, if (valor.isEmpty()) 24f else if (al >= 2) 18f else 14f, acento = Coral)
            if (valor.isNotEmpty()) {
                if (icono != null && al >= 2) Spacer(Modifier.height(esc.d(2)))
                Texto(valor, if (tipo == "reloj") (if (al >= 2) 26f else 18f) else if (al >= 2) 18f else 15f, lineas = 1, traducir = false, interlineado = if (al >= 2) null else 17f)
            }
        }
    }
}

// ---------- Widgets con vida ----------

/** "mm:ss" (o "h:mm:ss") que falta para [fin]. */
@Composable
private fun cuentaRegresiva(fin: Long): String {
    var ahora by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(fin) { while (true) { ahora = System.currentTimeMillis(); kotlinx.coroutines.delay(500) } }
    return formatoReloj(((fin - ahora).coerceAtLeast(0) + 999) / 1000)
}

@Composable
private fun cronometro(e: Estado): String {
    var ahora by remember(e.cronoInicio) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(e.cronoInicio) {
        while (e.cronoInicio > 0L) {
            ahora = System.currentTimeMillis()
            kotlinx.coroutines.delay(500)
        }
    }
    val ms = e.cronoAcumulado + if (e.cronoInicio > 0L) (ahora - e.cronoInicio) else 0L
    return formatoReloj(ms / 1000)
}

private fun formatoReloj(seg: Long): String =
    if (seg >= 3600) "${seg / 3600}:${((seg % 3600) / 60).toString().padStart(2, '0')}:${(seg % 60).toString().padStart(2, '0')}"
    else "${seg / 60}:${(seg % 60).toString().padStart(2, '0')}"

@Composable
private fun FilaCuenta(icono: Icono, titulo: String, valor: String, color: Color) {
    val esc = LocalEscala.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = esc.d(2))) {
        IconoDiptico(icono, color, 14f)
        Spacer(Modifier.width(esc.d(6)))
        Detalle(titulo, 12f, lineas = 1, modifier = Modifier.weight(1f))
        Texto(valor, 15f, color = color, lineas = 1, traducir = false)
    }
}

/** DIPPO con identidad propia: su morado de siempre, su cara, una burbuja que cambia y accesos directos. */
@Composable
private fun WidgetBisa(e: Estado, compacto: Boolean, al: Int, an: Int = 4) {
    val esc = LocalEscala.current
    val w = LocalWidget.current
    val forma = RoundedCornerShape(esc.d((w?.radio ?: 22).toFloat()))
    val j = e.seleccionado
    val frases = remember(j?.clave, e.chat.size) {
        buildList {
            add(saludo() + ". ¿En qué te ayudo?")
            cl.nikalbazu.diptico.estado.CentroBisa.ideaInicio(e)?.let { add(it.first) }
            if (j != null) add("¿Quieres un truco para ${j.titulo}?")
            j?.let { e.datos[it.clave]?.paso }?.takeIf { it.isNotBlank() }?.let { add("Quedaste en: $it") }
            add("¿No sabes qué jugar? Te recomiendo uno.")
            add("Puedo cambiarte el tema, la música o el inicio.")
            add("Mientras juegas, toca mi burbuja si te trabas.")
        }
    }
    var k by remember { mutableStateOf(0) }
    LaunchedEffect(frases) { while (true) { kotlinx.coroutines.delay(7000); k++ } }
    Box(
        Modifier.fillMaxSize().clip(forma)
            .background(Brush.linearGradient(listOf(Color(0xFF34295A), Color(0xFF17132A))))
            .border(esc.d(1.5f), Uva.copy(alpha = 0.55f), forma)
            .combinedClickable(onClick = { Diptico.abrirWidgetTipo("asistente") }, onLongClick = alMantenerWidget()),
    ) {
        // Un brillo que respira detrás de DIPPO.
        Box(Modifier.align(Alignment.CenterStart).size(esc.d(140)).background(Brush.radialGradient(listOf(Uva.copy(alpha = 0.35f), Color.Transparent))))
        Row(Modifier.fillMaxSize().padding(esc.d(10)), verticalAlignment = Alignment.CenterVertically) {
            cl.nikalbazu.diptico.bisa.AvatarBisa(esc.d(if (compacto) 40f else if (al >= 2) 64f else 48f).value)
            Spacer(Modifier.width(esc.d(10)))
            Column(Modifier.weight(1f)) {
                if (!compacto) Etiqueta("DIPPO", Coral, 10.5f)
                androidx.compose.animation.AnimatedContent(
                    targetState = frases[k.mod(frases.size)],
                    transitionSpec = { (fadeIn(tween(400)) + androidx.compose.animation.slideInVertically(tween(400)) { it / 3 }) togetherWith fadeOut(tween(250)) },
                    label = "burbuja",
                ) { f ->
                    Box(
                        Modifier.clip(RoundedCornerShape(esc.d(4), esc.d(14), esc.d(14), esc.d(14))).background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = esc.d(10), vertical = esc.d(5)),
                    ) { Texto(f, 13f, color = Color.White, lineas = if (compacto) 1 else 2) }
                }
                if (!compacto && al >= 2) {
                    Spacer(Modifier.height(esc.d(7)))
                    Row(horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
                        ChipBisa("Hablar") { Diptico.hablarConBisa() }
                        // Los accesos que caben: uno en los angostos, dos en los medianos y tres en los anchos.
                        if (j != null && an >= 4) ChipBisa("Un truco") { Diptico.abrirAsistente(); Diptico.preguntar("Dame un buen truco o consejo para ${j.titulo}.") }
                        if (an >= 3) ChipBisa("¿Qué juego?") { Diptico.abrirAsistente(); Diptico.preguntar("¿Qué juego de mi colección me recomiendas para hoy? Dame 3 opciones y por qué.") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipBisa(t: String, accion: () -> Unit) {
    val esc = LocalEscala.current
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(Uva.copy(alpha = 0.85f)).clickable { accion() }
            .padding(horizontal = esc.d(10), vertical = esc.d(4)),
    ) { Texto(t, 11.5f, color = SobreUva, lineas = 1) }
}

/** Acceso directo a un juego: su portada llena el widget, con el título abajo. Un toque y a jugar. */
@Composable
private fun WidgetAtajo(e: Estado, clave: String, al: Int) {
    val esc = LocalEscala.current
    val j = e.juegosPorClave[clave]
    val forma = RoundedCornerShape(esc.d((LocalWidget.current?.radio ?: 22).toFloat()))
    Box(
        Modifier.fillMaxSize().clip(forma).background(LocalPaleta.current.superficie)
            .combinedClickable(onClick = { Diptico.abrirWidgetTipo("atajo-$clave") }, onLongClick = alMantenerWidget()),
    ) {
        if (j == null) {
            Detalle("Juego no encontrado", 11f, modifier = Modifier.align(Alignment.Center).padding(esc.d(6)))
            return@Box
        }
        // Qué muestra (Diseño en los ajustes del widget): portada, imagen grande, logo o logo sobre la imagen grande.
        val variante = LocalWidget.current?.variante ?: 0
        when (variante) {
            1 -> ArteJuego(j, preferirArte = true, maxLado = 640, modifier = Modifier.fillMaxSize())
            2 -> ArteJuego(j, preferirArte = false, maxLado = 400, modifier = Modifier.fillMaxSize(), imagen = "logo")
            3 -> {
                ArteJuego(j, preferirArte = true, maxLado = 640, modifier = Modifier.fillMaxSize())
                val logo = cl.nikalbazu.diptico.ui.rememberImagen(j.logo, 400)
                if (logo != null) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
                    androidx.compose.foundation.Image(
                        logo, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        modifier = Modifier.align(Alignment.Center).fillMaxSize(0.72f),
                    )
                }
            }
            else -> ArteJuego(j, preferirArte = false, maxLado = 400, modifier = Modifier.fillMaxSize())
        }
        // El nombre solo hace falta cuando no se ve el logo.
        val conLogo = (variante == 2 || variante == 3) && j.logo != null
        if (!conLogo) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))))
            Column(Modifier.align(Alignment.BottomStart).padding(esc.d(8))) {
                Texto(j.titulo, if (al >= 2) 13f else 11f, color = Color.White, lineas = 2, sombra = true, interlineado = if (al >= 2) 15f else 12.5f)
            }
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(esc.d(6)).size(esc.d(24)).clip(CircleShape).background(Uva),
            contentAlignment = Alignment.Center,
        ) { IconoDiptico(Icono.JUGAR, SobreUva, 11f) }
    }
}

/** Una colección: su nombre y las portadas de sus juegos en mosaico (como una carpeta abierta). */
@Composable
private fun WidgetColeccion(e: Estado, id: String, an: Int, al: Int) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val c = e.colecciones[id]
    Tarjeta(alPulsar = { Diptico.abrirColeccionVisual(id) }) {
        if (c == null) { Detalle("Colección borrada", 12f); return@Tarjeta }
        val juegos = c.juegos.mapNotNull { k -> e.juegosPorClave[k] }
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoDiptico(Icono.CARPETA, Coral, 16f)
                Spacer(Modifier.width(esc.d(6)))
                Texto(c.nombre, 14f, lineas = 1, traducir = false, modifier = Modifier.weight(1f))
                Detalle("${juegos.size}", 12f, lineas = 1)
            }
            if (al >= 2 || an >= 3) {
                Spacer(Modifier.height(esc.d(6)))
                if (juegos.isEmpty()) Detalle("Vacía: agrega juegos desde la ventana de cada juego (Y).", 11.5f, lineas = 3)
                else BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    // Tantas portadas como quepan, del mismo alto.
                    val altoU = maxHeight.value / esc.factor
                    val anchoU = maxWidth.value / esc.factor
                    val ancho = altoU * 0.72f
                    val caben = ((anchoU + 6f) / (ancho + 6f)).toInt().coerceAtLeast(1)
                    Row(horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
                        juegos.take(caben).forEach { j ->
                            Box(
                                Modifier.size(esc.d(ancho), esc.d(altoU)).clip(RoundedCornerShape(esc.d(8)))
                                    .clickable { Diptico.elegirConsola("todo"); Diptico.elegirJuego(j.clave) },
                            ) { ArteJuego(j, preferirArte = false, maxLado = 240, modifier = Modifier.fillMaxSize()) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tu progreso: cuánto te queda en el último juego (HowLongToBeat), tu racha de días y el logro de DIPPO más cerca.
 * Junta en un solo lugar lo que antes estaba repartido.
 */
@Composable
private fun WidgetProgreso(e: Estado, an: Int, al: Int) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val j = Diptico.ultimoJugado(e) ?: e.seleccionado
    LaunchedEffect(j?.clave) { j?.let { Diptico.pedirDuracion(it.clave) } }
    val racha = remember(e.datos) { Diptico.rachaDias() }
    val logro = remember(e.datos, e.extra.dippoCelebra) { Diptico.proximoLogroDippo(e) }
    Tarjeta(alPulsar = { Diptico.abrirGaleria("logros_dippo") }) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Etiqueta("Tu progreso", Coral, 10.5f)
                Spacer(Modifier.weight(1f))
                if (racha > 0) Texto("🔥 $racha ${if (racha == 1) "día" else "días"}", 12f, color = p.tinta, lineas = 1, traducir = false)
            }
            if (j != null) {
                val d = e.extra.duraciones[j.clave]?.takeIf { it.tiene }
                val jugado = e.datos[j.clave]?.tiempo ?: 0L
                Texto(j.titulo, if (al >= 2) 16f else 13f, lineas = 1, traducir = false)
                if (d != null && d.principal > 0f) {
                    val avance = (jugado / 3600f / d.principal).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().height(esc.d(6)).clip(RoundedCornerShape(50)).background(p.tinta.copy(alpha = 0.12f))) {
                        Box(Modifier.fillMaxWidth(avance).fillMaxHeight().clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(Coral, Sol))))
                    }
                    cl.nikalbazu.diptico.estado.CuantoDura.teQueda(d, jugado)?.let { Detalle(it, 11.5f, lineas = 1) }
                } else Detalle(if (jugado > 0) "${formatoTiempo(jugado)} jugadas" else "Aún sin jugar", 11.5f, lineas = 1)
            }
            if (al >= 2 && logro != null) {
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    cl.nikalbazu.diptico.bisa.AvatarBisa(esc.d(26).value)
                    Spacer(Modifier.width(esc.d(8)))
                    Column(Modifier.weight(1f)) {
                        Texto(logro.first, 12.5f, lineas = 1)
                        Detalle("${logro.second} de ${logro.third}", 11f, lineas = 1)
                    }
                }
            }
        }
    }
}
