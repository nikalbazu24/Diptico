package cl.nikalbazu.diptico.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.zIndex
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * ORIGAMI · el Inicio (fase 4). Tres armados del mismo diseño aprobado:
 *   OrigamiUnica  · una pantalla (1920×1080): pestañas, escenario, recientes, DIPPO y «Tu espacio» como segundo pliego.
 *   OrigamiArriba · Thor arriba, CANVAS: el escenario a pantalla completa (o «Tu espacio» cuando está abierto).
 *   OrigamiAbajo  · Thor abajo, CONTROL: pestañas, juego elegido, recientes, accesos, DIPPO y la guía.
 * Todo sale del estado de siempre; el foco y los menús de papel están en estado/Origami.kt.
 */

private val ANCHOS_PESTANA = listOf(304f, 292f, 282f, 274f, 268f, 272f)

// ———————————————————————————— armados ————————————————————————————

@Composable
fun OrigamiUnica(e: Estado, deFondo: Boolean = false) {
    androidx.compose.runtime.SideEffect { Fluidez.contar("Origami una") }
    val v by Origami.vista.collectAsState()
    val j = Origami.destacado(e)
    val p = paletaOrigami(j)
    // De fondo (detrás de una ventana) no se toca el estado: así no se borra, por ejemplo, lo que escribes al buscar.
    if (!deFondo) LaunchedEffect(Unit) { Origami.preparar(Diptico.estado.value); Origami.saludoInicial(Diptico.estado.value) }
    val prog by animateFloatAsState(if (v.espacio) 1f else 0f, tween(duracionMovimiento(440)), label = "pliego")
    LienzoBoceto(1920f, 1080f, Modifier.testTag("origami-una"), fondo = OrigamiColor.grafito) {
        val esc = LocalEscala.current
        val alto = LocalAltoLienzo.current
        val sv by OrigamiSec.vista.collectAsState()
        Box(Modifier.fillMaxSize().desenfoqueDippo(v)) {
        FondoOrigami(Modifier.fillMaxSize())
        val enSeccion = v.seccion != 0
        // Las pestañas por dentro (Universos, Colecciones, Actividad, Estudio y Sistema).
        if (enSeccion) SeccionUnica(e, v)
        // Primer pliego: jugar.
        if (!enSeccion && prog < 1f) Box(Modifier.fillMaxSize().graphicsLayer { translationY = -prog * 760f * esc.factor * density; alpha = 1f - prog }) {
            Box(Modifier.fillMaxWidth().height(esc.d(704)).clip(formaEscenaUna())) {
                if (j != null) EscenaOrigami(j, p, Modifier.fillMaxSize(), figuraX = .68f, figuraAncho = .4f)
                VeloEscena(una = true)
                GranoOrigami(Modifier.fillMaxSize())
            }
            MarcasEditoriales(Modifier.fillMaxWidth().height(esc.d(704)))
            Puntos(Modifier.offset(esc.d(322), esc.d(300)))
            if (j != null) {
                InfoJuego(e, j, p, v, conBotones = true, Modifier.offset(esc.d(372), esc.d(118)).width(esc.d(600)))
                EtiquetaVertical(e, j, Modifier.align(Alignment.TopEnd).offset(x = -esc.d(70), y = esc.d(206)))
                OT("COMPOSICIÓN ${nivelOrigami(j)} · ${nombreNivel(nivelOrigami(j))}", 13f, color = Color(0x8CF4EEE4), fam = "mono", espaciado = 2.5f,
                    traducir = false, modifier = Modifier.align(Alignment.TopEnd).offset(x = -esc.d(360), y = esc.d(676)))
            } else SinJuegos(Modifier.offset(esc.d(372), esc.d(220)))
            RotuloOrigami("Recientes", Modifier.offset(esc.d(324), esc.d(658)))
            CarruselOrigami(e, v, ancho = 262f, alto = 214f, antes = 3, modifier = Modifier.offset(esc.d(326), esc.d(672)).fillMaxWidth().height(esc.d(272)))
        }
        // Segundo pliego: Tu espacio.
        if (!enSeccion && prog > 0f) Box(Modifier.offset(esc.d(330), esc.d(84)).fillMaxSize().graphicsLayer { translationY = (1f - prog) * 160f * esc.factor * density; alpha = prog }) {
            EspacioOrigami(e, v, Modifier.offset(esc.d(26), esc.d(12)))
        }
        if (!enSeccion && sv.ficha == null && !v.espacio) FiestaEnInicio(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(170), y = esc.d(92)))
        // La ficha del juego tapa el escenario; las pestañas siguen a la vista.
        if (sv.ficha != null) FichaUnica(e)
        MarcaOrigami(Modifier.offset(esc.d(50), esc.d(28)))
        Row(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(46), y = esc.d(20)), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(esc.d(24))) {
            EstadoSistemaOrigami()
            PerfilOrigami(e)
        }
        FoldOrigami(v, paso = 118f, Modifier.offset(y = esc.d(122)))
        // DIPPO vive siempre en el mismo lugar: la esquina de abajo, bajo las pestañas (en todas las pestañas y en la ficha).
        if (!v.dippoOculto) {
            DippoOrigami(e, v, 150f, Modifier.offset(esc.d(DIPPO_UNA.x), esc.d(alto - DIPPO_UNA.y)))
            NotaDippo(v, Modifier.offset(esc.d(DIPPO_UNA.x + 172f), esc.d(alto - DIPPO_UNA.y + 30f)))
        }
        if (!enSeccion && sv.ficha == null) Lengueta(e, v, Modifier.offset(esc.d(880), esc.d(alto - 68f)))
        if (v.menu !in Origami.VENTANAS) GuiaOrigami(if (sv.ficha != null || (enSeccion && v.zona == "sec")) OrigamiSec.guia(e) else guia(e, v),
            Modifier.align(Alignment.BottomEnd).offset(x = -esc.d(46), y = -esc.d(40)))
        }
        VentanaDippo(e, v, doble = false)
        MenusOrigami(v, dippoEn = Offset(DIPPO_UNA.x + 180f, alto - 130f), juegoDerecha = true)
        IntroOrigamiUnica(e)
    }
}

/** El lugar fijo de DIPPO: x desde la izquierda e y desde abajo (una pantalla y Thor abajo). */
private val DIPPO_UNA = Offset(44f, 178f)
private val DIPPO_ABAJO = Offset(30f, 220f)

@Composable
fun OrigamiArriba(e: Estado, deFondo: Boolean = false) {
    androidx.compose.runtime.SideEffect { Fluidez.contar("Origami arriba") }
    val v by Origami.vista.collectAsState()
    val j = Origami.destacado(e)
    val p = paletaOrigami(j)
    if (!deFondo) LaunchedEffect(Unit) { Origami.preparar(Diptico.estado.value) }
    val prog by animateFloatAsState(if (v.espacio) 1f else 0f, tween(duracionMovimiento(440)), label = "pliego-arriba")
    LienzoBoceto(1920f, 1080f, Modifier.testTag("origami-arriba"), fondo = OrigamiColor.grafito) {
        val esc = LocalEscala.current
        val alto = LocalAltoLienzo.current
        val sv by OrigamiSec.vista.collectAsState()
        val enSeccion = v.seccion != 0
        Box(Modifier.fillMaxSize().desenfoqueDippo(v)) {
        if (sv.ficha != null) FichaArriba(e)
        else if (enSeccion) SeccionArriba(e, v)
        else if (prog < 1f) Box(Modifier.fillMaxSize().graphicsLayer { translationY = -prog * 900f * esc.factor * density; alpha = 1f - prog }) {
            if (j != null) EscenaOrigami(j, p, Modifier.fillMaxSize(), figuraX = .64f, figuraAncho = .5f)
            VeloEscena(una = false)
            GranoOrigami(Modifier.fillMaxSize())
            MarcasEditoriales(Modifier.fillMaxSize())
            Puntos(Modifier.offset(esc.d(100), esc.d(430)))
            if (j != null) {
                // Arriba va todo lo que se lee: el juego con sus botones y los recientes. Abajo quedan las pestañas y los atajos.
                InfoJuego(e, j, p, v, conBotones = true, Modifier.offset(esc.d(150), esc.d(120)).width(esc.d(760)))
                EtiquetaVertical(e, j, Modifier.align(Alignment.TopEnd).offset(x = -esc.d(70), y = esc.d(180)))
                OT("COMPOSICIÓN ${nivelOrigami(j)} · ${nombreNivel(nivelOrigami(j))}", 13f, color = Color(0x8CF4EEE4), fam = "mono", espaciado = 2.5f,
                    traducir = false, modifier = Modifier.align(Alignment.BottomEnd).offset(x = -esc.d(300), y = -esc.d(14)))
                RotuloOrigami("Recientes", Modifier.offset(esc.d(148), esc.d(alto - 372f)))
                CarruselOrigami(e, v, ancho = 262f, alto = 214f, antes = 3, modifier = Modifier.offset(esc.d(150), esc.d(alto - 356f)).fillMaxWidth().height(esc.d(272)))
            } else SinJuegos(Modifier.offset(esc.d(150), esc.d(300)))
        }
        if (!enSeccion && sv.ficha == null && prog > 0f) Box(Modifier.fillMaxSize().graphicsLayer { translationY = (1f - prog) * 160f * esc.factor * density; alpha = prog }) {
            FondoOrigami(Modifier.fillMaxSize())
            EspacioOrigami(e, v, Modifier.offset(esc.d(190), esc.d(120)))
        }
        // Fechas especiales (Fiestas Patrias, Navidad…): papel picado y la cinta con el saludo.
        if (!enSeccion && sv.ficha == null) FiestaEnInicio(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(170), y = esc.d(96)))
        MarcaOrigami(Modifier.offset(esc.d(50), esc.d(28)))
        Row(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(46), y = esc.d(20)), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(esc.d(24))) {
            EstadoSistemaOrigami()
            PerfilOrigami(e)
        }
        }
        VeloDippo(v)
        // Las ventanas de DIPPO y del perfil se abren en la pantalla grande.
        VentanaDippo(e, v, doble = false)
        IntroOrigamiArriba(e)
    }
}

@Composable
fun OrigamiAbajo(e: Estado, deFondo: Boolean = false) {
    androidx.compose.runtime.SideEffect { Fluidez.contar("Origami abajo") }
    val v by Origami.vista.collectAsState()
    val j = Origami.destacado(e)
    if (!deFondo) LaunchedEffect(Unit) { Origami.preparar(Diptico.estado.value); Origami.saludoInicial(Diptico.estado.value) }
    LienzoBoceto(1240f, 1080f, Modifier.testTag("origami-abajo"), fondo = OrigamiColor.grafito) {
        val esc = LocalEscala.current
        val alto = LocalAltoLienzo.current
        val sv by OrigamiSec.vista.collectAsState()
        Box(Modifier.fillMaxSize().desenfoqueDippo(v)) {
        FondoOrigami(Modifier.fillMaxSize(), abajo = true)
        MarcasAbajo(Modifier.fillMaxSize())
        val enSeccion = v.seccion != 0
        if (sv.ficha != null) FichaAbajo(e)
        else if (enSeccion) SeccionAbajo(e, v)
        else if (j != null) {
            Column(Modifier.offset(esc.d(370), esc.d(60)).widthIn(max = esc.d(820))) {
                RotuloOrigami(if (Origami.jugado(e, j)) "Continuar jugando" else "De tu biblioteca", px = 16f)
                OT(j.titulo, 40f, peso = FontWeight.Bold, espaciado = -0.7f, lineas = 2, traducir = false, modifier = Modifier.padding(top = esc.d(14)))
                val c = Consolas.porId(j.consolaId)
                OT(listOfNotNull(c?.nombre, c?.bonito, Origami.emuladorDe(e, j)?.let { "se abre con $it" }).joinToString(" · "), 18f,
                    color = Color(0xFFBFB5A7), fam = "mono", traducir = false, modifier = Modifier.padding(top = esc.d(8)))
            }
        } else SinJuegos(Modifier.offset(esc.d(370), esc.d(60)))
        if (!enSeccion && sv.ficha == null) {
            RotuloOrigami("Atajos", Modifier.offset(esc.d(366), esc.d(250)))
            Rapidas(e, v, Modifier.offset(esc.d(370), esc.d(290)))
        }
        FoldOrigami(v, paso = 122f, Modifier.offset(y = esc.d(40)))
        if (!v.dippoOculto) {
            DippoOrigami(e, v, 130f, Modifier.offset(esc.d(DIPPO_ABAJO.x), esc.d(alto - DIPPO_ABAJO.y)))
            NotaDippo(v, Modifier.offset(esc.d(DIPPO_ABAJO.x + 156f), esc.d(alto - DIPPO_ABAJO.y + 20f)), maxAncho = 400f)
        }
        if (!enSeccion && sv.ficha == null) Lengueta(e, v, Modifier.offset(esc.d(370), esc.d(alto - 68f)))
        // Abajo la guía va sin «Sistema» (ya está en las pestañas) para no chocar con la lengüeta de Tu espacio.
        if (v.menu !in Origami.VENTANAS) GuiaOrigami((if (sv.ficha != null || (enSeccion && v.zona == "sec")) OrigamiSec.guia(e) else guia(e, v)).filter { it.first != "≡" },
            Modifier.align(Alignment.BottomEnd).offset(x = -esc.d(40), y = -esc.d(34)))
        }
        // La ventana de DIPPO o del perfil está arriba: aquí solo se atenúa y se deja la guía de botones.
        VeloDippo(v)
        if (v.menu in Origami.VENTANAS) GuiaOrigami(guia(e, v), Modifier.align(Alignment.BottomEnd).offset(x = -esc.d(40), y = -esc.d(34)))
        MenusOrigami(v, dippoEn = Offset(DIPPO_ABAJO.x + 170f, alto - 240f), juegoDerecha = false)
        IntroOrigamiAbajo(e)
    }
}

/** En Universos o Archivo (pantallas de siempre, mientras se rediseñan): una lengüeta para volver al Inicio ORIGAMI. */
@Composable
fun OrigamiVolver() {
    LienzoBoceto(1920f, 1080f) {
        val esc = LocalEscala.current
        Row(
            Modifier.align(Alignment.BottomStart).offset(x = esc.d(40), y = -esc.d(0))
                .clip(formaHoja(.03f)).background(OrigamiColor.porcelana).clickable { Origami.volverAlInicio() }
                .padding(horizontal = esc.d(24), vertical = esc.d(14)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12)),
        ) {
            IconoOrigami("volver", 26f)
            OT("Inicio Origami", 21f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false)
            OT("B", 16f, color = Color(0xFF6F6458), fam = "mono", traducir = false)
        }
    }
}

// ———————————————————————————— escenario ————————————————————————————

/** El recorte diagonal del escenario en una pantalla (deja respirar la navegación). */
@Composable
private fun formaEscenaUna() = remember {
    GenericShape { s, _ ->
        val k = s.height / 704f
        moveTo(338f * k, 0f); lineTo(s.width, 0f); lineTo(s.width, s.height); lineTo(276f * k, s.height); close()
    }
}

/** Velos para que el texto se lea sobre el arte, y la franja diagonal oscura. */
@Composable
private fun BoxScope.VeloEscena(una: Boolean) {
    Box(Modifier.matchParentSize().drawWithCache {
        val W = size.width; val H = size.height
        val k = if (una) H / 704f else H / 1080f
        val horizontal = if (una) Brush.horizontalGradient(
            0f to Color(0xEB111416), 330f * k / W to Color(0xDB111416), 760f * k / W to Color(0x8C111416), 1050f * k / W to Color(0x00111416),
        ) else Brush.horizontalGradient(
            0f to Color(0xE6111416), 560f * k / W to Color(0xBD111416), 940f * k / W to Color(0x40111416), 1150f * k / W to Color(0x00111416),
        )
        val vertical = Brush.verticalGradient(0f to Color.Transparent, (if (una) .76f else .78f) to Color.Transparent, 1f to Color(0xF0111416))
        val banda = Path().apply {
            if (una) { moveTo(338f * k, 0f); lineTo(700f * k, 0f); lineTo(560f * k, H); lineTo(276f * k, H) }
            else { moveTo(0f, 0f); lineTo(860f * k, 0f); lineTo(640f * k, H); lineTo(0f, H) }
            close()
        }
        val filo = Path().apply {
            if (una) { moveTo(700f * k, 0f); lineTo(716f * k, 0f); lineTo(576f * k, H); lineTo(560f * k, H) }
            else { moveTo(860f * k, 0f); lineTo(876f * k, 0f); lineTo(656f * k, H); lineTo(640f * k, H) }
            close()
        }
        val tope = Brush.verticalGradient(0f to Color(0xBF111416), (96f * k / H) to Color.Transparent)
        onDrawBehind {
            drawRect(horizontal); drawRect(vertical); drawRect(tope)
            drawPath(banda, Color(0xFF111416), alpha = if (una) .5f else .4f, blendMode = BlendMode.Multiply)
            drawPath(filo, Color.Black, alpha = .22f)
        }
    })
}

/** La columna de puntitos a la izquierda del título (detalle editorial). */
@Composable
private fun Puntos(modifier: Modifier) {
    val esc = LocalEscala.current
    Canvas(modifier.size(esc.d(6), esc.d(250))) {
        val r = size.width * .27f
        var y = r * 3
        while (y < size.height) { drawCircle(Color(0xCCF1E7D8), r, Offset(size.width / 2, y)); y += size.height / 10f }
    }
}

/** El título del juego en dos partes: la serie (antes de «:» o « - ») y el nombre. */
private fun partesTitulo(t: String): Pair<String, String> {
    for (sep in listOf(": ", " - ", " – ")) {
        val i = t.indexOf(sep)
        if (i in 1 until t.length - sep.length) return t.substring(0, i).trim() to t.substring(i + sep.length).trim()
    }
    return "" to t
}

private fun tamNombre(n: String): Float = when {
    n.length <= 4 -> 150f
    n.length <= 9 -> 104f
    n.length <= 13 -> 86f
    n.length <= 18 -> 70f
    else -> 58f
}

/** El bloque de información (capa 5): rótulo, logo o título, consola, descripción y acciones. */
@Composable
private fun InfoJuego(e: Estado, j: Juego, p: PaletaOrigami, v: OrigamiVista, conBotones: Boolean, modifier: Modifier) {
    val esc = LocalEscala.current
    val ctx = LocalContext.current
    val c = Consolas.porId(j.consolaId)
    val resumen by produceState("", j.clave) {
        value = withContext(Dispatchers.IO) {
            runCatching { cl.nikalbazu.diptico.data.Fichas.guardada(ctx, j.titulo, c?.bonito ?: "")?.resumen }.getOrNull().orEmpty()
        }
    }
    val entra = duracionMovimiento(260); val retraso = duracionMovimiento(60); val desliza = duracionMovimiento(300); val sale = duracionMovimiento(140)
    AnimatedContent(j, modifier, transitionSpec = {
        (fadeIn(tween(entra, delayMillis = retraso)) + slideInHorizontally(tween(desliza)) { it / 30 }) togetherWith fadeOut(tween(sale))
    }, label = "info-origami", contentKey = { it.clave }) { j ->
        Column {
            RotuloOrigami(if (Origami.jugado(e, j)) "Continuar jugando" else "De tu biblioteca")
            val logo = if (j.logo != null && j.arte != null) rememberImagen(j.logo, 640) else null
            Box(Modifier.padding(top = esc.d(30)).heightIn(min = esc.d(192)).fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
                if (logo != null) Image(logo, j.titulo, Modifier.widthIn(max = esc.d(560)).heightIn(max = esc.d(210)), contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomStart)
                else {
                    val (serie, nombre) = partesTitulo(j.titulo)
                    Column {
                        if (serie.isNotEmpty()) OT(serie.uppercase(), 22f, color = p.acento, fam = "mono", peso = FontWeight.Medium, espaciado = 9f,
                            traducir = false, modifier = Modifier.padding(start = esc.d(4), bottom = esc.d(8)))
                        OTItalica(nombre.uppercase(), tamNombre(nombre), lineas = 2, sombra = p.sombraTitulo)
                    }
                }
            }
            Row(Modifier.padding(top = esc.d(24)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
                c?.let {
                    Box(Modifier.clip(CircleShape).background(Color(0xFFE9DFCF)).padding(horizontal = esc.d(13), vertical = esc.d(3))) {
                        OT(it.nombre, 17f, color = Color(0xFF1B1C1D), peso = FontWeight.Bold, traducir = false)
                    }
                }
                val t = e.datos[j.clave]?.tiempo ?: 0L
                OT(listOfNotNull(c?.bonito, if (t > 0) "${formatoTiempo(t)} jugadas" else null).joinToString(" — "), 20f,
                    color = Color(0xFFD6CCBD), fam = "texto", peso = FontWeight.Medium, traducir = false)
            }
            val texto = descripcion(e, j, resumen)
            if (texto.isNotEmpty()) OT(texto, 21f, color = Color(0xFFEDE5D8), fam = "mono", peso = FontWeight.Normal, lineas = 3, traducir = false,
                interlineado = 28f, modifier = Modifier.padding(top = esc.d(22)).widthIn(max = esc.d(520)))
            if (conBotones) BotonesJuego(e, j, v, Modifier.padding(top = esc.d(32)))
        }
    }
}

/** Una o dos frases de la ficha guardada; si no hay, tu próximo paso; si tampoco, nada (sin inventar). */
private fun descripcion(e: Estado, j: Juego, resumen: String): String {
    val r = resumen.split(Regex("(?<=[.!?])\\s+")).take(2).joinToString(" ").take(170)
    if (r.isNotBlank()) return r
    val paso = e.datos[j.clave]?.paso.orEmpty()
    return if (paso.isNotBlank()) "Tu próximo paso: $paso" else ""
}

/** «Continuar» (o «Jugar») en porcelana con letra naranja, y el botón ··· de opciones. */
@Composable
private fun BotonesJuego(e: Estado, j: Juego, v: OrigamiVista, modifier: Modifier) {
    val esc = LocalEscala.current
    val enfJugar = v.zona == "hero" && v.indice == 0
    val enfMas = v.zona == "hero" && v.indice == 1
    val subeJ by animateFloatAsState(if (enfJugar) 1f else 0f, tween(160), label = "jugar")
    val subeM by animateFloatAsState(if (enfMas) 1f else 0f, tween(160), label = "mas")
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(esc.d(26)), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.graphicsLayer { translationY = -subeJ * 3f * esc.factor * density; shadowElevation = (8f + subeJ * 6f) * esc.factor * density; shape = CircleShape; clip = true }
                .then(if (enfJugar) Modifier.border(esc.d(3), OrigamiColor.naranja, CircleShape) else Modifier)
                .background(OrigamiColor.porcelana)
                .clickable { Origami.cambiar { it.copy(zona = "hero", indice = 0) }; Diptico.jugar() }
                .height(esc.d(60)).padding(start = esc.d(38), end = esc.d(58)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(18)),
        ) {
            IconoOrigami("jugar", 24f, OrigamiColor.naranja)
            OT(if (Origami.jugado(e, j)) "Continuar" else "Jugar", 27f, color = OrigamiColor.naranja, peso = FontWeight.Bold)
        }
        Box(
            Modifier.graphicsLayer { translationY = -subeM * 3f * esc.factor * density }
                .size(esc.d(68), esc.d(60)).clip(CircleShape).background(Color(0x59111416))
                .border(esc.d(2), if (enfMas) OrigamiColor.naranja else Color(0xD9F1E7D8), CircleShape)
                .clickable { Origami.cambiar { it.copy(zona = "hero", indice = 1) }; Origami.abrirMenu("juego") },
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(5))) { repeat(3) { Box(Modifier.size(esc.d(7)).clip(CircleShape).background(OrigamiColor.blanco)) } }
        }
    }
}

/** El nombre de la consola en vertical y el número del juego en tu biblioteca. */
@Composable
private fun EtiquetaVertical(e: Estado, j: Juego, modifier: Modifier) {
    val esc = LocalEscala.current
    val c = Consolas.porId(j.consolaId)
    val nombre = (c?.nombre ?: j.consolaId).uppercase()
    val i = e.visibles.indexOfFirst { it.clave == j.clave }
    Column(modifier, horizontalAlignment = Alignment.End) {
        Box(Modifier.layout { m, _ ->
            val p = m.measure(Constraints())
            layout(p.height, p.width) { p.placeWithLayer(-(p.width - p.height) / 2, (p.width - p.height) / 2) { rotationZ = 90f } }
        }) { OT(nombre, if (nombre.length > 6) 56f else 74f, color = Color(0xFFF4EEE4), peso = FontWeight.Bold, espaciado = 4f, traducir = false) }
        if (i >= 0) OT("Nº ${(i + 1).toString().padStart(3, '0')} / ${e.visibles.size.toString().padStart(3, '0')}", 19f,
            color = Color(0xFFF4EEE4), peso = FontWeight.Medium, traducir = false, modifier = Modifier.padding(top = esc.d(22)))
    }
}

/** En la Thor (arriba): rayitas con el juego elegido entre tus recientes. */
@Composable
private fun IndiceRecientes(e: Estado, j: Juego, modifier: Modifier) {
    val esc = LocalEscala.current
    val l = Origami.recientes(e)
    val i = l.indexOfFirst { it.clave == j.clave }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
        l.take(8).forEachIndexed { k, _ ->
            Box(Modifier.size(esc.d(if (k == i) 64 else 34), esc.d(5)).clip(CircleShape)
                .background(if (k == i) OrigamiColor.naranja else Color(0x59F1E7D8)))
        }
        OT("RECIENTES · ${i + 1} DE ${l.size}", 16f, color = Color(0xFFD9CFC1), fam = "mono", espaciado = 2.6f, traducir = false,
            modifier = Modifier.padding(start = esc.d(14)))
    }
}

@Composable
private fun SinJuegos(modifier: Modifier) {
    val esc = LocalEscala.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(esc.d(18))) {
        RotuloOrigami("Tu biblioteca")
        OTItalica("AÚN NO HAY JUEGOS", 86f, lineas = 2)
        OT("Elige tu carpeta de juegos en Sistema › Biblioteca.", 24f, color = Color(0xFFD6CCBD), fam = "texto", lineas = 2)
    }
}

// ———————————————————————————— navegación ORIGAMI Fold ————————————————————————————

@Composable
private fun FoldOrigami(v: OrigamiVista, paso: Float, modifier: Modifier) {
    val esc = LocalEscala.current
    Box(modifier.width(esc.d(360)).height(esc.d(paso * 6 + 110))) {
        Origami.SECCIONES.forEachIndexed { i, s ->
            PestanaOrigami(i, s, ANCHOS_PESTANA[i], activa = v.seccion == i, enfocada = v.zona == "nav" && v.indice == i,
                modifier = Modifier.offset(y = esc.d(i * paso)).zIndex(20f - i))
        }
    }
}

/** Una pestaña de papel plegado: forma un poco irregular, fibra, pliegue a la derecha y sombra de contacto. */
@Composable
private fun PestanaOrigami(i: Int, s: SeccionOrigami, ancho: Float, activa: Boolean, enfocada: Boolean, modifier: Modifier) {
    val esc = LocalEscala.current
    val desp by animateFloatAsState(if (activa) 20f else if (enfocada) 10f else 0f, tween(duracionMovimiento(220)), label = "pestana")
    val naranja by animateFloatAsState(if (activa) 1f else 0f, tween(duracionMovimiento(200)), label = "pestana-color")
    Box(
        modifier.size(esc.d(ancho + 30), esc.d(110))
            .graphicsLayer { translationX = desp * esc.factor * density }
            .drawWithCache {
                val u = size.height / 110f
                val r = RngPestana(40 + i * 17)
                fun j() = (r.next() - .5f) * 7f
                val h = 96f; val w = ancho
                val y0 = j(); val y1 = j() - 2; val yb = h + j(); val ybr = h - 2 + j(); val fx = w - 26
                val ym = h / 2 + j()
                fun P(f: Path.() -> Unit) = Path().apply(f)
                // El papel nace más allá del borde izquierdo: al correrse (activa o enfocada) nunca deja un hueco.
                val cuerpo = P {
                    moveTo(-90f * u, (y0 + 4) * u); lineTo(fx * u, (y1 + 4) * u)
                    quadraticBezierTo((w + 2) * u, (y1 + 8) * u, w * u, (ym + 4) * u)
                    quadraticBezierTo((w + 3) * u, (ybr + 2) * u, (fx - 4) * u, (ybr + 4) * u)
                    lineTo(-90f * u, (yb + 4) * u); close()
                }
                val pliegue = P {
                    moveTo((fx - 30) * u, (y1 + 5) * u); lineTo(fx * u, (y1 + 4) * u)
                    quadraticBezierTo((w + 2) * u, (y1 + 8) * u, w * u, (ym + 4) * u)
                    quadraticBezierTo((w + 3) * u, (ybr + 2) * u, (fx - 4) * u, (ybr + 4) * u)
                    lineTo((fx - 36) * u, (ybr + 5) * u); close()
                }
                val porcelana = Brush.verticalGradient(listOf(Color(0xFFF3EADC), Color(0xFFE3D6C3)))
                val grNaranja = Brush.linearGradient(listOf(Color(0xFFFF6B35), Color(0xFFFF5722), Color(0xFFF24A16)), Offset.Zero, Offset(size.width, size.height))
                val luz = Brush.radialGradient(listOf(Color(0x47FFFFFF), Color(0x00FFFFFF)), Offset(size.width * .35f, size.height * .25f), size.width * .8f)
                val grPliegue = Brush.horizontalGradient(0f to Color(0x00000000), .6f to Color(0x1A000000), 1f to Color(0x47000000),
                    startX = (fx - 36) * u, endX = w * u)
                onDrawBehind {
                    // Sombra de contacto (dos pasadas suaves, sin desenfoque costoso).
                    translate(0f, 7f * u * (1f + naranja * .6f)) { drawPath(cuerpo, Color.Black, alpha = .22f + naranja * .1f) }
                    translate(0f, 2.5f * u) { drawPath(cuerpo, Color.Black, alpha = .3f) }
                    drawPath(cuerpo, porcelana)
                    if (naranja > 0f) {
                        drawPath(cuerpo, grNaranja, alpha = naranja)
                        drawPath(cuerpo, luz, alpha = naranja)
                    }
                    drawPath(cuerpo, pincelPapel(), alpha = .5f - naranja * .18f, blendMode = BlendMode.Multiply)
                    drawPath(pliegue, grPliegue)
                    drawLine(Color.White, Offset(14f * u, (y0 + 9) * u), Offset((fx - 12) * u, (y1 + 8) * u), 1.4f * u, alpha = .5f)
                }
            }
            .clickable { Origami.cambiar { it.copy(zona = "nav", indice = i) }; Origami.irASeccion(i) },
    ) {
        if (enfocada) Box(Modifier.offset(esc.d(4), esc.d(34)).size(esc.d(6), esc.d(36)).clip(CircleShape)
            .background(if (activa) Color(0xB32A1408) else OrigamiColor.naranja))
        Row(Modifier.offset(x = esc.d(46)).height(esc.d(104)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(24))) {
            IconoOrigami(s.id, 36f, OrigamiColor.tinta)
            OT(s.nombre, 27f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold)
        }
    }
}

private class RngPestana(seed: Int) {
    private var a = seed
    fun next(): Float {
        a += 0x6D2B79F5
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + ((t xor (t ushr 7)) * (61 or t))) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toFloat() / 4294967296f
    }
}

// ———————————————————————————— recientes ————————————————————————————

@Composable
private fun CarruselOrigami(e: Estado, v: OrigamiVista, ancho: Float, alto: Float, antes: Int, modifier: Modifier) {
    val esc = LocalEscala.current
    val lista = Origami.recientes(e)
    val iSel = lista.indexOfFirst { it.clave == e.juegoSel }.coerceAtLeast(0)
    val estado = rememberLazyListState()
    val mueve = LocalMovimiento.current
    LaunchedEffect(iSel, lista.size) {
        val destino = (iSel - antes).coerceAtLeast(0)
        if (mueve) estado.animateScrollToItem(destino) else estado.scrollToItem(destino)
    }
    val conFoco = v.zona == "carrusel" && !v.espacio
    LazyRow(
        modifier, state = estado, contentPadding = PaddingValues(start = esc.d(24), end = esc.d(80), top = esc.d(28), bottom = esc.d(18)),
        horizontalArrangement = Arrangement.spacedBy(esc.d(9)), userScrollEnabled = true,
    ) {
        itemsIndexed(lista, key = { _, j -> j.clave }) { i, j ->
            CartaOrigami(j, i == iSel, conFoco, ancho, alto) {
                if (i == iSel) Diptico.jugar() else { Origami.cambiar { it.copy(zona = "carrusel") }; Origami.elegir(j) }
            }
        }
    }
}

@Composable
private fun CartaOrigami(j: Juego, elegida: Boolean, conFoco: Boolean, ancho: Float, alto: Float, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    val sube by animateFloatAsState(if (elegida) 1f else 0f, tween(duracionMovimiento(240)), label = "carta")
    val forma = RoundedCornerShape(esc.d(7))
    Box(
        Modifier.size(esc.d(ancho), esc.d(alto))
            .graphicsLayer {
                translationY = -sube * 7f * esc.factor * density; scaleX = 1f + sube * .045f; scaleY = 1f + sube * .045f
                shadowElevation = (8f + sube * 14f) * esc.factor * density; shape = forma; clip = true
            }
            .clickable(onClick = alTocar),
    ) {
        CaratulaOrigami(j, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, .3f to Color.Transparent, .54f to Color(0x330A0A0C), 1f to Color(0xD10A0A0C))))
        if (!elegida) Box(Modifier.fillMaxSize().background(Color(0x24000000)))
        Column(Modifier.align(Alignment.BottomStart).padding(start = esc.d(16), end = esc.d(12), bottom = esc.d(13))) {
            Consolas.porId(j.consolaId)?.let { OT(it.nombre.uppercase(), 11f, color = Color(0xFFF3C94B), fam = "mono", peso = FontWeight.Medium, espaciado = 3.3f, traducir = false) }
            OT(j.titulo, 21f, peso = if (elegida) FontWeight.Bold else FontWeight.SemiBold, lineas = 2, interlineado = 23f, traducir = false,
                modifier = Modifier.padding(top = esc.d(4)))
        }
        if (elegida) Box(Modifier.fillMaxSize().border(esc.d(3), OrigamiColor.naranja.copy(alpha = if (conFoco) 1f else .55f), forma))
    }
}

// ———————————————————————————— accesos, lengüeta y DIPPO ————————————————————————————

@Composable
private fun Rapidas(e: Estado, v: OrigamiVista, modifier: Modifier) {
    val esc = LocalEscala.current
    val j = Origami.destacado(e) ?: return
    val fav = e.datos[j.clave]?.favorito == true
    val emu = Origami.emuladorDe(e, j) ?: "el de la consola"
    val datos = listOf(
        Triple(if (fav) "favoritoLleno" else "favorito", "Favorito", if (fav) "en favoritos" else "agregar"),
        Triple("ficha", "Ficha", "detalles del juego"),
        Triple("emulador", "Emulador", emu),
        Triple("buscar", "Buscar", "en tu biblioteca"),
    )
    // Dos por fila y grandes: en la pantalla de abajo son los atajos que se tocan con el pulgar.
    Column(modifier, verticalArrangement = Arrangement.spacedBy(esc.d(22))) {
        datos.chunked(2).forEachIndexed { fila, par ->
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(22))) {
                par.forEachIndexed { k, (ic, n, val_) ->
                    val i = fila * 2 + k
                    val foco = v.zona == "rapidas" && v.indice == i
                    val sube by animateFloatAsState(if (foco) 1f else 0f, tween(200), label = "rapida")
                    Column(
                        Modifier.graphicsLayer { translationY = -sube * 6f * esc.factor * density; shadowElevation = 10f * esc.factor * density; shape = formaHoja(.03f); clip = true }
                            .size(esc.d(398), esc.d(200))
                            .drawWithCache { onDrawBehind { drawRect(if (foco) OrigamiColor.naranja else OrigamiColor.porcelana); drawRect(pincelPapel(), alpha = .5f, blendMode = BlendMode.Multiply) } }
                            .clickable { Origami.cambiar { it.copy(zona = "rapidas", indice = i) }; Origami.usarRapida(i) }
                            .padding(start = esc.d(30), top = esc.d(30), end = esc.d(22)),
                    ) {
                        IconoOrigami(ic, 48f, OrigamiColor.tinta)
                        OT(n, 32f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold, modifier = Modifier.padding(top = esc.d(16)))
                        OT(val_, 18f, color = if (foco) Color(0xFF2A160A) else Color(0xFF6F6458), fam = "mono", lineas = 1, traducir = false, modifier = Modifier.padding(top = esc.d(6)))
                    }
                }
            }
        }
    }
}

/** La lengüeta de papel que asoma abajo: lleva a «Tu espacio» y de vuelta a jugar. */
@Composable
private fun Lengueta(e: Estado, v: OrigamiVista, modifier: Modifier) {
    val esc = LocalEscala.current
    val horas by produceState(0L, e.datos) { value = withContext(Dispatchers.IO) { runCatching { TuAno.ultimosDias(7).sumOf { it.second } / 3600 }.getOrDefault(0L) } }
    val j = Origami.destacado(e)
    Row(
        modifier.height(esc.d(80)).graphicsLayer { shadowElevation = 10f * esc.factor * density; shape = formaLengueta; clip = true }
            .background(OrigamiColor.porcelana).clickable { Origami.alternarEspacio() }
            .padding(start = esc.d(22), end = esc.d(30), top = esc.d(14)),
        verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(esc.d(14)),
    ) {
        IconoOrigami(if (v.espacio) "subir" else "bajar", 24f, OrigamiColor.tinta)
        Column {
            OT(if (v.espacio) "Volver a jugar" else "Tu espacio", 21f, color = OrigamiColor.tinta, peso = FontWeight.Bold)
            OT(if (v.espacio) (j?.titulo ?: "") else "$horas h esta semana · ${e.colecciones.size} colecciones", 14f,
                color = Color(0xFF6F6458), fam = "mono", traducir = false, modifier = Modifier.padding(top = esc.d(3)))
        }
    }
}

private val formaLengueta = GenericShape { s, _ ->
    moveTo(s.width * .02f, 0f); lineTo(s.width * .98f, s.height * .05f); lineTo(s.width, s.height); lineTo(0f, s.height); close()
}

@Composable
private fun NotaDippo(v: OrigamiVista, modifier: Modifier, maxAncho: Float = 340f) {
    AnimatedVisibility(v.nota != null, modifier, enter = fadeIn(tween(260)) + slideInHorizontally(tween(300)) { -it / 20 }, exit = fadeOut(tween(220))) {
        NotaOrigami(v.nota.orEmpty(), maxAncho = maxAncho)
    }
}

@Composable
private fun BoxScope.MenusOrigami(v: OrigamiVista, dippoEn: Offset, juegoDerecha: Boolean) {
    val m = v.menu ?: return
    if (m in Origami.VENTANAS) return
    val esc = LocalEscala.current
    Box(Modifier.matchParentSize().background(Color(0x8C0A0B0C)).clickable { Origami.cerrarMenu() })
    val ops = Origami.opciones(m)
    if (m == "coleccion" || m == "alternativas") {
        val t = if (m == "coleccion") "Agregar a una colección" else (OrigamiSec.objetivoOpcion?.titulo ?: "Elige")
        MenuPapelOrigami(t, if (m == "coleccion") "Colecciones" else "Sistema", ops, v.menuIndice, Modifier.align(Alignment.Center), ancho = 600f)
    } else if (m == "dippo") MenuPapelOrigami("¿En qué te ayudo?", "Menú de DIPPO", ops, v.menuIndice,
        Modifier.align(Alignment.TopStart).offset(esc.d(dippoEn.x), esc.d(dippoEn.y - 70f * ops.size - 120f)), ancho = 520f)
    else {
        val j = Origami.destacado(Diptico.estado.value)
        val titulo = j?.titulo ?: "Opciones"
        val sobre = "Opciones · " + (j?.let { Consolas.porId(it.consolaId)?.nombre } ?: "")
        if (juegoDerecha) MenuPapelOrigami(titulo, sobre, ops, v.menuIndice, Modifier.align(Alignment.TopEnd).offset(x = -esc.d(120), y = esc.d(180)), ancho = 600f)
        else MenuPapelOrigami(titulo, sobre, ops, v.menuIndice, Modifier.offset(esc.d(370), esc.d(300)), ancho = 600f)
    }
}

/** Marcas editoriales de la pantalla de abajo (recortes en la esquina). */
@Composable
private fun MarcasAbajo(modifier: Modifier) {
    Box(modifier.drawWithCache {
        val W = size.width; val k = size.height / 1080f
        val a = Path().apply { moveTo(W - 130 * k, 0f); lineTo(W, 0f); lineTo(W, 20 * k); lineTo(W - 90 * k, 90 * k); lineTo(W - 150 * k, 90 * k); close() }
        val b = Path().apply { moveTo(W - 200 * k, 0f); lineTo(W - 170 * k, 0f); lineTo(W - 220 * k, 40 * k); lineTo(W - 250 * k, 40 * k); close() }
        onDrawBehind { drawPath(a, OrigamiColor.naranja); drawPath(b, OrigamiColor.porcelana, alpha = .7f) }
    })
}

/** Lo que dice la guía de botones según dónde esté el foco. */
private fun guia(e: Estado, v: OrigamiVista): List<Pair<String, String>> = when {
    v.menu != null -> listOf("A" to "Elegir", "B" to "Cerrar")
    v.zona == "nav" -> listOf("A" to "Abrir", "B" to "Volver", "≡" to "Sistema")
    v.zona == "hero" -> listOf("A" to if (v.indice == 0) (if (Origami.destacado(e)?.let { Origami.jugado(e, it) } == true) "Continuar" else "Jugar") else "Opciones",
        "B" to "Atrás", "≡" to "Sistema")
    v.zona == "rapidas" -> listOf("A" to Origami.RAPIDAS[v.indice.coerceIn(0, 3)], "B" to "Atrás", "≡" to "Sistema")
    v.espacio -> listOf("A" to "Abrir", "B" to "Jugar", "Y" to "DIPPO", "≡" to "Sistema")
    else -> listOf("A" to "Jugar", "B" to "Atrás", "Y" to "DIPPO", "≡" to "Sistema")
}
