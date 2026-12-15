@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.zIndex
import androidx.compose.animation.togetherWith
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.VistaPartida
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.Panel
import kotlinx.coroutines.delay

/** Pantalla del estante: consolas, juegos y barra de acciones. Se adapta a pantalla angosta o ancha. */
@Composable
fun PantallaInferior(e: Estado, miDisplay: Int) {
    androidx.compose.runtime.SideEffect { cl.nikalbazu.diptico.estado.Fluidez.contar("PantallaInferior") }
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Box(Modifier.fillMaxSize().background(p.fondo2)) {
        val s = e.sesion
        // Con la lupa no se difumina nada encima (la copia de la pantalla de arriba se veía rara con el desenfoque).
        val conLupa = s != null && e.lupaActiva && e.datos[s.clave]?.lupa == true && s.displayId == android.view.Display.DEFAULT_DISPLAY && !s.dosPantallas
        Box(Modifier.fillMaxSize().then(if (conLupa) Modifier else Modifier.difuminar(e))) {
            when {
                s != null && s.displayId != miDisplay && !s.dosPantallas -> EnJuego(e)
                cl.nikalbazu.diptico.estado.origamiUI() && s == null && !e.editandoWidgets -> OrigamiAbajo(e, deFondo = true)
                // Un solo diseño (Colección viva): Tu espacio, las carpetas o la colección de la consola elegida.
                e.inicio == "widgets" -> EspacioAbajoCV(e)
                e.enSistemas -> CarpetasAbajoCV(e)
                else -> ColeccionAbajo(e)
            }
        }
        // En Origami con dos pantallas, estas ventanas (con mucho texto) se abren en la de arriba: aquí quedan los atajos.
        if (!(cl.nikalbazu.diptico.estado.origamiUI() && !e.unaPantalla && e.sesion == null && e.panel in PANELES_SOLO_ARRIBA)) Paneles(e, conAyuda = false)
    }
}

/** Las ventanas que en Origami (dos pantallas) viven solo arriba, sobre una hoja de papel. */
val PANELES_SOLO_ARRIBA = setOf(Panel.BUSCAR, Panel.APPS, Panel.PASO, Panel.CLAVE, Panel.CARPETAS, Panel.ESTADISTICAS, Panel.PORTS, Panel.ESTUDIO)

/** Esa ventana dibujada en la pantalla de arriba: el Inicio de Origami desenfocado detrás y la hoja encima. */
@Composable
fun PanelArribaOrigami(e: Estado) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().blur(18.dp)) { OrigamiArriba(e, deFondo = true) }
        // Las de escribir son hojas flotantes (el teclado queda abajo, en la pantalla de los pulgares).
        if (e.panel == Panel.PASO) { PasoOrigami(e); return@Box }
        if (e.panel == Panel.CLAVE) { PanelClave(e); return@Box }
        HojaOrigami(true) {
            when (e.panel) {
                Panel.BUSCAR -> BuscarOrigami(e)
                Panel.APPS -> AppsOrigami(e)
                Panel.CARPETAS -> PanelCarpetas(e)
                Panel.ESTADISTICAS -> PanelEstadisticas(e)
                Panel.PORTS -> PanelPorts(e)
                Panel.ESTUDIO -> PanelEstudio(e)
                else -> Box(Modifier.fillMaxSize())
            }
        }
    }
}

/** Menús, próximo paso, clave y avisos: se dibujan encima de todo. */
@Composable
fun BoxScope.Paneles(e: Estado, conAyuda: Boolean) {
    val animar = LocalMovimiento.current
    // Moviendo un juego de lugar: un cartel arriba con lo que hace cada botón.
    androidx.compose.animation.AnimatedVisibility(
        e.ordenando && e.panel == Panel.NINGUNO, Modifier.align(Alignment.TopCenter).padding(top = LocalEscala.current.d(10)).zIndex(5f),
        enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it },
    ) {
        val esc = LocalEscala.current
        Row(
            Modifier.clip(RoundedCornerShape(50)).fondoBoton(Coral).padding(horizontal = esc.d(14), vertical = esc.d(7)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconoDiptico(Icono.VISTA, Color.White, 16f)
            Spacer(Modifier.width(esc.d(8)))
            Texto("Moviendo ${e.seleccionado?.titulo ?: ""}", 13.5f, color = Color.White, lineas = 1, modifier = Modifier.widthIn(max = esc.d(220)))
            Spacer(Modifier.width(esc.d(10)))
            Texto("✥ correr · A listo", 12f, color = Color.White.copy(alpha = 0.85f), lineas = 1)
        }
    }
    // Cada panel entra y sale con su animación: los de pantalla completa suben, los flotantes crecen.
    val mov = if (animar) ajusteMovimiento() else AjusteMovimiento(0f)
    AnimatedContent(
        targetState = e.panel,
        transitionSpec = {
            // Los paneles completos suben y se posan; los flotantes crecen con un leve rebote (según Animaciones y Velocidad).
            val completo = targetState in setOf(Panel.MENU, Panel.ESTUDIO, Panel.ENCUADRE, Panel.APPS, Panel.EDITAR_CONSOLA, Panel.FICHA, Panel.PORTS, Panel.BUSCAR, Panel.CARPETAS, Panel.ESTADISTICAS, Panel.IMAGENES, Panel.ASISTENTE, Panel.GALERIA)
            val entra = if (completo) entradaVentana(mov) else entradaFlotante(mov)
            val sale = if (initialState == Panel.NINGUNO) salidaVentana(mov) else salidaFlotante(mov)
            (entra togetherWith sale).using(SizeTransform(clip = false))
        },
        label = "panel",
        modifier = Modifier.fillMaxSize(),
    ) { panel ->
        HojaOrigami(panel in HOJAS_ORIGAMI && cl.nikalbazu.diptico.estado.origamiUI()) {
        when (panel) {
            // Con dos pantallas, el menú va arriba (la pantalla grande) y aquí la ayuda con su vista previa.
            // Con las pantallas cambiadas, el menú ocupa esta pantalla entera sobre su propio fondo (sin el inicio asomándose detrás).
            Panel.MENU -> if (!conAyuda && !menuIntercambiado(e)) AyudaMenu(e)
                else if (menuIntercambiado(e) && !conAyuda) Box(Modifier.fillMaxSize().background(LocalPaleta.current.fondo2)) { PanelMenu(e, conAyuda = false) }
                else PanelMenu(e, conAyuda)
            Panel.RAPIDO -> VentanaJuego(e)
            Panel.BUSCAR -> if (cl.nikalbazu.diptico.estado.origamiUI()) BuscarOrigami(e) else PanelBuscar(e)
            Panel.CENTRO -> Box(Modifier.fillMaxSize())
            Panel.CARPETAS -> PanelCarpetas(e)
            // En Origami con una pantalla, el teclado ya muestra el texto: la hoja solo se ve sin teclado.
            Panel.PASO -> if (!cl.nikalbazu.diptico.estado.origamiUI()) PanelPaso(e) else if (!e.conTeclado) PasoOrigami(e)
            Panel.CLAVE -> PanelClave(e)
            Panel.PORTS -> PanelPorts(e)
            Panel.FICHA -> PanelFicha(e)
            Panel.ESTADISTICAS -> PanelEstadisticas(e)
            Panel.IMAGENES -> when {
                !conAyuda && e.candidatoPara == "c_portada" && coleccionVivaActiva(e) -> PreviaIconoCarpetaCV(e)
                !conAyuda && e.candidatoPara.startsWith("c_") -> VistaCandidato(e)
                else -> PanelImagenes(e)
            }
            Panel.ENCUADRE -> PanelEncuadre(e)
            // Con dos pantallas, el widget abierto se muestra arriba (donde están los widgets).
            Panel.WIDGET -> if (!conAyuda && !e.intercambiar) Box(Modifier.fillMaxSize()) else PanelWidget(e)
            Panel.GALERIA -> if (!conAyuda && e.galeria == "cajas") VistaGaleria(e) else PanelGaleria(e, conPrevia = conAyuda)
            Panel.ESTUDIO -> PanelEstudio(e)
            Panel.EDITAR_CONSOLA -> when {
                !coleccionVivaActiva(e) -> if (conAyuda) PanelEditarConsola(e) else PreviaConsolaEditada(e)
                e.unaPantalla -> Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1.05f).fillMaxHeight()) { ConsolaOpcionesCV(e, angosto = true) }
                    Box(Modifier.weight(0.95f).fillMaxHeight()) { ConsolaVivaCV(e) }
                }
                else -> ConsolaVivaCV(e)
            }
            Panel.APPS -> if (cl.nikalbazu.diptico.estado.origamiUI()) AppsOrigami(e) else PanelApps(e)
            Panel.ASISTENTE -> if (e.sesion == null) PanelAsistente(e) else Box(Modifier.fillMaxSize())
            Panel.TRABAJOS, Panel.NINGUNO -> Box(Modifier.fillMaxSize())
        }
        }
    }
    Aviso(e.aviso, Modifier.align(Alignment.BottomCenter), abajo = if (e.panel == Panel.NINGUNO) 70f else 16f)
}

/** Las ventanas que en Origami van sobre una hoja de papel (el resto ya son flotantes). */
private val HOJAS_ORIGAMI = setOf(Panel.MENU, Panel.APPS, Panel.FICHA, Panel.PORTS, Panel.BUSCAR, Panel.CARPETAS, Panel.ESTADISTICAS,
    Panel.IMAGENES, Panel.GALERIA, Panel.ESTUDIO, Panel.EDITAR_CONSOLA)

/**
 * Origami: la ventana va sobre una hoja de papel centrada (91 % × 88 % de la pantalla) con su sombra, y el Inicio
 * desenfocado alrededor. Sin Origami, la ventana ocupa la pantalla como siempre.
 */
@Composable
private fun HojaOrigami(activa: Boolean, contenido: @Composable () -> Unit) {
    if (!activa) { contenido(); return }
    val esc = LocalEscala.current
    Box(Modifier.fillMaxSize().background(Color(0x59101113)), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth(0.91f).fillMaxHeight(0.88f)
                .graphicsLayer { shadowElevation = 40f * esc.factor * density; shape = formaHoja(0.008f); clip = true }
                .background(PaletaOrigamiPapel.fondo),
        ) { contenido() }
    }
}

/** Con cualquier ventana encima (opciones, galerías, ficha, búsqueda, textos…), lo de atrás se difumina. */
fun Modifier.difuminar(e: Estado): Modifier =
    if (Estilo.efectosCompletos && ventanaEncima(e)) this.blur(18.dp) else this

/** Hay una ventana abierta sobre el estante (no cuentan el centro de control ni lo que se dibuja en la otra pantalla). */
fun ventanaEncima(e: Estado): Boolean = when (e.panel) {
    Panel.NINGUNO, Panel.CENTRO -> false
    Panel.ASISTENTE -> e.sesion == null
    Panel.WIDGET -> e.intercambiar
    else -> true
} || e.extra.amigosEn >= 0 || e.extra.perfilEn >= 0 || e.extra.anioEn >= 0 || e.extra.nativosEn >= 0 || e.extra.cajaJuego.isNotEmpty()

/** Cronómetro aislado de la sesión: recompone solo esta pastilla cada segundo, no toda la pantalla auxiliar. */
@Composable
private fun CronometroSesion(inicio: Long, color: Color) {
    val esc = LocalEscala.current
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(inicio) {
        while (true) {
            ahora = System.currentTimeMillis()
            delay(1000)
        }
    }
    val seg = ((ahora - inicio) / 1000).coerceAtLeast(0)
    val reloj = if (seg >= 3600) "${seg / 3600}:${((seg % 3600) / 60).toString().padStart(2, '0')}:${(seg % 60).toString().padStart(2, '0')}"
    else "${seg / 60}:${(seg % 60).toString().padStart(2, '0')}"
    Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f)).padding(horizontal = esc.d(10), vertical = esc.d(4))) {
        Texto("⏱ $reloj", 13f, color = color, traducir = false)
    }
}

/**
 * Compañero de partida (rediseño 9 nov 2026): mientras juegas en la otra pantalla, aquí queda lo justo, agrupado.
 * Arriba una línea fina (juego, tiempo de sesión, hora); luego DIPPO con un consejo según lo que pasa, tu partida
 * (próximo paso y cuánto te queda) y la música si suena; abajo tu dock y cuatro botones grandes. Lo demás vive en «Más».
 * No hay botón «Terminé»: la partida se cierra sola cuando sales del juego y vuelves a Díptico en esa pantalla.
 * A los 5 segundos se atenúa sola (Ajustes › Pantallas); tocarla la despierta.
 */
@Composable
private fun EnJuego(e: Estado) {
    val esc = LocalEscala.current
    val s = e.sesion ?: return
    // Lupa: el juego está arriba y aquí se ve ampliada una parte de esa pantalla.
    if (e.lupaActiva && e.datos[s.clave]?.lupa == true && s.displayId == android.view.Display.DEFAULT_DISPLAY && !s.dosPantallas) {
        cl.nikalbazu.diptico.lupa.PanelLupa(e, s.clave)
        return
    }
    // Origami: la pantalla «En partida» con su propio diseño (logo que se ajusta, hojas, DIPPO y rápidas en reposo).
    if (cl.nikalbazu.diptico.BuildConfig.ORIGAMI || OrigamiPrueba.activo) {
        EnJuegoOrigami(e)
        return
    }
    val juego = e.juegos.firstOrNull { it.clave == s.clave }
    val c = juego?.let { Consolas.porId(it.consolaId) }
    // Minutos de sesión (actualiza cada 30 s; el cronómetro 1 s vive en su propio composable para no recomponer toda la pantalla).
    var ahoraMin by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(s.inicio) {
        while (true) {
            ahoraMin = System.currentTimeMillis()
            delay(30_000)
        }
    }
    // Un logro de DIPPO recién ganado: se celebra unos segundos y despierta la pantalla para que lo veas.
    val logroNuevo = e.extra.dippoLogro.takeIf { e.extra.dippoCelebra > 0L && System.currentTimeMillis() - e.extra.dippoCelebra in 0..10_000L && it.isNotBlank() }
    LaunchedEffect(e.extra.dippoCelebra) {
        if (e.extra.dippoCelebra > 0L && System.currentTimeMillis() - e.extra.dippoCelebra < 10_000L) Diptico.despertar()
    }
    val seg = ((ahoraMin - s.inicio) / 1000).coerceAtLeast(0)
    val color = if (e.experiencia.universo && e.colorUniverso != 0L) Color(e.colorUniverso) else juego?.let { colorDe(it.clave) } ?: Uva
    val tenue = Color(0xFFB9B5D6)
    var mas by remember(s.inicio) { mutableStateOf(false) }

    Box(
        Modifier.fillMaxSize().background(Color(0xFF07060C)).pointerInput(Unit) {
            detectTapGestures { Diptico.despertar() }
        },
    ) {
        // Un brillo quieto del color del juego (sin animación: no gasta batería mientras juegas).
        Box(
            Modifier.align(Alignment.TopStart).size(esc.d(460))
                .background(Brush.radialGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent))),
        )
        Column(Modifier.fillMaxSize().padding(horizontal = esc.d(16), vertical = esc.d(12))) {
            // 1 · Una línea fina: qué juegas, cuánto llevas y la hora (sin temperatura).
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (c != null) { IconoConsola(c, 18f, Color(0xFF07060C)); Spacer(Modifier.width(esc.d(8))) }
                Texto(juego?.titulo ?: "En partida", 14f, color = Color.White, lineas = 1, traducir = false, modifier = Modifier.weight(1f))
                CronometroSesion(s.inicio, tenue)
                if (!LocalBarraSistema.current) {
                    Spacer(Modifier.width(esc.d(10)))
                    val bat = rememberBateria()
                    Texto(rememberHora() + if (bat >= 0) " · $bat%" else "", 13f, color = tenue, traducir = false)
                }
            }
            Spacer(Modifier.height(esc.d(10)))
            if (mas) MasHerramientas(e, s, Modifier.weight(1f)) { mas = false }
            else Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
                // 2 · El logo del juego manda, como en Cocoon: grande y flotando suave en el espacio que queda.
                LogoEnPartida(juego, color, e.despierta && e.experiencia.movimiento, Modifier.weight(1f).fillMaxWidth())
                // 3 · DIPPO: un consejo según lo que pasa, y la pista a un toque.
                ConsejoDippo(e, s, juego, (seg / 60).toInt(), null, (seg / 40).toInt(), logroNuevo)
                // 4 · Tu partida, compacta: el próximo paso en una línea y una barrita fina de cuánto te queda.
                TuPartida(e, s.clave)
                // 5 · La música, solo si suena algo.
                MusicaEnJuego()
                // 6 · Tus apps: se abren aquí y el juego sigue arriba.
                if (e.extra.dock && e.appsFijadas.isNotEmpty()) FilaDock(e, 34f, Modifier.align(Alignment.CenterHorizontally))
            }
            Spacer(Modifier.height(esc.d(8)))
            // 6 · Cuatro botones grandes (sin «Terminé»: la partida se cierra sola al salir del juego).
            if (!mas) Row(horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
                AccionCompa(Icono.BISA, "Pista", Modifier.weight(1f), Coral.copy(alpha = 0.22f)) { pedirPista(s.clave) }
                AccionCompa(Icono.LAPIZ, "Mi paso", Modifier.weight(1f)) { Diptico.abrirPaso() }
                AccionCompa(Icono.TUTORIAL, "Guías", Modifier.weight(1f)) { Diptico.abrirFichaDe(s.clave, 2) }
                AccionCompa(Icono.MENU, "Más", Modifier.weight(1f)) { mas = true }
            }
        }
    }
}

/** El logo del juego (o su nombre en grande) flotando despacio, con un brillo del color de la consola detrás. */
@Composable
private fun LogoEnPartida(juego: cl.nikalbazu.diptico.data.Juego?, color: Color, moverse: Boolean, modifier: Modifier) {
    val esc = LocalEscala.current
    // Flota solo con la pantalla despierta (sin escuchar todo el estado: así no se redibuja con cada cambio).
    val anima = moverse && Estilo.efectosCompletos
    // Se guarda el estado y se lee solo al dibujar: flota sin recomponer la pantalla cada cuadro mientras juegas.
    val flotar: androidx.compose.runtime.State<Float> = if (anima) {
        val t = rememberInfiniteTransition(label = "logo")
        t.animateFloat(-1f, 1f, infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "flotar")
    } else remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.size(esc.d(340)).background(Brush.radialGradient(listOf(color.copy(alpha = 0.32f), Color.Transparent))))
        val logo = rememberImagen(juego?.logo, 800)
        Box(Modifier.graphicsLayer { translationY = flotar.value * 5f * density }) {
            if (logo != null) Image(
                logo, contentDescription = juego?.titulo, contentScale = ContentScale.Fit,
                modifier = Modifier.heightIn(max = esc.d(170)).widthIn(max = esc.d(420)).padding(esc.d(6)),
            ) else Texto(juego?.titulo ?: "Jugando", 32f, color = Color.White, lineas = 2, interlineado = 36f, alinear = TextAlign.Center, traducir = false,
                modifier = Modifier.padding(horizontal = esc.d(20)))
        }
    }
}

/** Le pide a DIPPO una pista sin spoilers para el juego en curso. */
private fun pedirPista(clave: String) {
    Diptico.prepararAyuda()
    Diptico.ejecutarAccion(cl.nikalbazu.diptico.estado.AccionChat("bisa_pista", clave, ""))
}

/** DIPPO con un consejo que cambia según lo que pasa (reintentos, mucho rato, sin nota…). */
@Composable
internal fun ConsejoDippo(
    e: Estado, s: cl.nikalbazu.diptico.estado.Sesion, juego: cl.nikalbazu.diptico.data.Juego?, min: Int,
    termica: cl.nikalbazu.diptico.estado.Termica.Lectura?, turno: Int, logro: String? = null,
) {
    val esc = LocalEscala.current
    val reintentos = remember(s.clave, min) { cl.nikalbazu.diptico.estado.Asistente.reintentos(s.clave) }
    val paso = e.datos[s.clave]?.paso.orEmpty()
    // Lo físico manda: calor y batería baja van antes que cualquier otro consejo.
    // Lo físico manda; si no hay nada urgente y la partida recién empieza, DIPPO previene si este juego suele calentarla.
    val T = cl.nikalbazu.diptico.estado.Termica
    val exigente = T.exigente(juego?.consolaId)
    val fisico = if (!e.extra.termica) null
    else T.consejoUrgente(termica, exigente) ?: if (min < 3) remember(s.clave) { T.consejoAlEmpezar(s.clave, juego?.consolaId) } else null
    val (texto, cara) = when {
        fisico != null -> fisico.texto to when (fisico.animo) {
            cl.nikalbazu.diptico.estado.Termica.Animo.PREOCUPADO -> CaraDippo.PREOCUPADO
            cl.nikalbazu.diptico.estado.Termica.Animo.PENSANDO -> CaraDippo.PENSANDO
            cl.nikalbazu.diptico.estado.Termica.Animo.CONTENTO -> CaraDippo.FELIZ
        }
        reintentos >= 2 -> "Llevas $reintentos intentos seguidos. ¿Te tiro una pista sin spoilers?" to CaraDippo.PREOCUPADO
        e.temporizadorFin > 0L -> "Te aviso para la pausa en ${((e.temporizadorFin - System.currentTimeMillis()).coerceAtLeast(0L) + 59_999) / 60_000} min." to null
        min >= 90 -> "Llevas ${min / 60} h ${min % 60} min. ¿Una pausa pronto? Estírate un poquito." to CaraDippo.PENSANDO
        paso.isBlank() -> "¿Anotamos dónde vas? Toca «Mi paso» y la próxima vez te lo recuerdo." to null
        // Sin nada urgente, DIPPO va turnando: el de siempre y, si la temperatura está activa, un consejo de cuidado cada ~40 s.
        e.extra.termica && turno % 2 == 1 -> cl.nikalbazu.diptico.estado.Termica.consejoDeTurno(turno / 2) to CaraDippo.FELIZ
        else -> "¡Aquí estoy! Si te atascas en ${juego?.titulo ?: "el juego"}, toca Pista." to CaraDippo.FELIZ
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(18))).background(Color.White.copy(alpha = 0.06f))
            .clickable { Diptico.prepararAyuda() }.padding(esc.d(10)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cl.nikalbazu.diptico.bisa.AvatarBisa(esc.d(52).value, cara = if (logro != null) CaraDippo.CELEBRANDO else cara)
        Spacer(Modifier.width(esc.d(10)))
        if (logro != null) Column(Modifier.weight(1f)) {
            Detalle("¡Logro de DIPPO desbloqueado!", 13f, color = Sol, lineas = 1)
            Texto("🏆 $logro", 17f, color = Color.White, peso = FontWeight.Black, lineas = 2, traducir = false)
        } else Detalle(texto, 14f, color = Color.White, lineas = 3, modifier = Modifier.weight(1f))
    }
}

/** Tu próximo paso (se toca para cambiarlo) y cuánto te queda según HowLongToBeat, en poco espacio. */
@Composable
internal fun TuPartida(e: Estado, clave: String) {
    val esc = LocalEscala.current
    val paso = e.datos[clave]?.paso.orEmpty()
    val d = e.extra.duraciones[clave]?.takeIf { it.tiene }
    val jugado = e.datos[clave]?.tiempo ?: 0L
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(14))).background(Color.White.copy(alpha = 0.06f))
            .clickable { Diptico.abrirPaso() }.padding(horizontal = esc.d(12), vertical = esc.d(8)),
        verticalArrangement = Arrangement.spacedBy(esc.d(5)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoDiptico(Icono.LAPIZ, Color(0xFFC9B8FF), 12f)
            Spacer(Modifier.width(esc.d(8)))
            Texto(paso.ifBlank { "Toca para anotar dónde vas" }, 13.5f, color = if (paso.isBlank()) Color(0xFF8E89A8) else Color.White,
                lineas = 1, modifier = Modifier.weight(1f))
            if (d != null && d.principal > 0f) cl.nikalbazu.diptico.estado.CuantoDura.teQueda(d, jugado)?.let {
                Spacer(Modifier.width(esc.d(8)))
                Detalle(it, 11f, color = Color(0xFFB9B5D6), lineas = 1)
            }
        }
        if (d != null && d.principal > 0f) {
            val avance = (jugado / 3600f / d.principal).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(esc.d(3)).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(avance).fillMaxHeight().clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Coral, Sol))))
            }
        }
    }
}

/** «Más»: las herramientas que antes estaban repartidas en pestañas, juntas en una grilla. */
@Composable
private fun MasHerramientas(e: Estado, s: cl.nikalbazu.diptico.estado.Sesion, modifier: Modifier, cerrar: () -> Unit) {
    val esc = LocalEscala.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Texto("Más herramientas", 17f, color = Color.White, modifier = Modifier.weight(1f))
            Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.1f)).clickable(onClick = cerrar)
                .padding(horizontal = esc.d(12), vertical = esc.d(6))) { Texto("Volver", 13f, color = Color.White) }
        }
        val herramientas = buildList<Triple<Icono, String, () -> Unit>> {
            if (s.displayId == android.view.Display.DEFAULT_DISPLAY) add(Triple(Icono.BUSCAR, "Lupa", { Diptico.alternarLupaJuego(s.clave, true) }))
            add(Triple(Icono.MUNDO, "Mapa", { Diptico.abrirMapa(s.clave) }))
            add(Triple(Icono.RELOJ, if (e.temporizadorFin > 0L) "Quitar aviso" else "Aviso en ${e.temporizadorMin} min", { Diptico.alternarTemporizador() }))
            add(Triple(Icono.RELOJ, if (e.cronoInicio > 0L) "Pausar cronómetro" else "Cronómetro", { Diptico.alternarCrono() }))
            add(Triple(Icono.INFO, "Ficha del juego", { Diptico.abrirFichaDe(s.clave, 0) }))
            add(Triple(Icono.BISA, "Hablar con DIPPO", { Diptico.prepararAyuda() }))
            add(Triple(Icono.APPS, "Todas las apps", { Diptico.abrirApps() }))
            add(Triple(Icono.NEGRO, "Apagar esta pantalla", { Diptico.atenuar() }))
        }
        herramientas.chunked(2).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
                fila.forEach { (icono, texto, accion) -> AccionCompa(icono, texto, Modifier.weight(1f)) { cerrar(); accion() } }
                if (fila.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.weight(1f))
        // Por si la consola no se dio cuenta (por ejemplo, abriste otra app encima del juego).
        Detalle("¿Ya no estás jugando? Origami lo nota solo al volver al inicio en esa pantalla.", 11.5f, color = Color(0xFF8E89A8), lineas = 2)
        Box(Modifier.clip(RoundedCornerShape(50)).border(esc.d(1), Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
            .clickable { cerrar(); Diptico.cerrarSesion(preguntar = true) }.padding(horizontal = esc.d(12), vertical = esc.d(6))) {
            Texto("Marcar como terminada", 12f, color = Color(0xFFB9B5D6))
        }
    }
}

/** Controles de la música que suena mientras juegas: portada, canción y anterior / pausa / siguiente. */
@Composable
internal fun MusicaEnJuego() {
    val esc = LocalEscala.current
    val m by cl.nikalbazu.diptico.audio.Medios.sonando.collectAsState()
    val musica = m ?: return
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(16))).background(Color.White.copy(alpha = 0.07f))
            .border(esc.d(1), Color.White.copy(alpha = 0.08f), RoundedCornerShape(esc.d(16))).padding(esc.d(8)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(esc.d(40)).clip(RoundedCornerShape(esc.d(10))).background(Uva.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
            val img = musica.portada
            if (img != null) Image(img.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else IconoDiptico(Icono.MUSICA, Color.White, 20f, acento = Coral)
        }
        Spacer(Modifier.width(esc.d(10)))
        Column(Modifier.weight(1f)) {
            Texto(musica.titulo.ifBlank { musica.app }, 14f, color = Color.White, lineas = 1, traducir = false)
            Detalle(listOf(musica.artista, musica.app).filter { it.isNotBlank() }.joinToString(" · "), 11.5f, color = Color(0xFFB9B5D6), lineas = 1)
        }
        val boton = Modifier.size(esc.d(36)).clip(CircleShape)
        Box(boton.background(Color.White.copy(alpha = 0.1f)).clickable { cl.nikalbazu.diptico.audio.Medios.anterior() }, contentAlignment = Alignment.Center) {
            IconoDiptico(Icono.CONTINUAR, Color.White, 16f, modifier = Modifier.graphicsLayer { scaleX = -1f })
        }
        Spacer(Modifier.width(esc.d(6)))
        Box(boton.size(esc.d(42)).fondoBoton(Uva).clickable { cl.nikalbazu.diptico.audio.Medios.alternar() }, contentAlignment = Alignment.Center) {
            if (musica.reproduciendo) Row(horizontalArrangement = Arrangement.spacedBy(esc.d(4))) {
                Box(Modifier.size(esc.d(4), esc.d(14)).clip(RoundedCornerShape(50)).background(SobreUva))
                Box(Modifier.size(esc.d(4), esc.d(14)).clip(RoundedCornerShape(50)).background(SobreUva))
            } else IconoDiptico(Icono.JUGAR, SobreUva, 18f)
        }
        Spacer(Modifier.width(esc.d(6)))
        Box(boton.background(Color.White.copy(alpha = 0.1f)).clickable { cl.nikalbazu.diptico.audio.Medios.siguiente() }, contentAlignment = Alignment.Center) {
            IconoDiptico(Icono.CONTINUAR, Color.White, 16f)
        }
    }
    Spacer(Modifier.height(esc.d(8)))
}

@Composable
private fun BotonRedondo(texto: String, accion: () -> Unit) {
    val esc = LocalEscala.current
    Box(
        Modifier.size(esc.d(32)).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { accion() },
        contentAlignment = Alignment.Center,
    ) { Texto(texto, 16f, color = Color.White, traducir = false) }
}

@Composable
private fun AccionCompa(icono: Icono, texto: String, modifier: Modifier, fondo: Color = Color.White.copy(alpha = 0.08f), accion: () -> Unit) {
    val esc = LocalEscala.current
    Column(
        modifier.height(esc.d(62)).clip(RoundedCornerShape(esc.d(16))).background(fondo).clickable { accion() }.padding(esc.d(4)),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        IconoDiptico(icono, Color.White, 20f, acento = Coral)
        Spacer(Modifier.height(esc.d(4)))
        Texto(texto, 11.5f, color = Color.White, lineas = 1)
    }
}

/** Ancho de los paneles flotantes: cabe en la pantalla, con margen. */
@Composable
private fun anchoPanel(max: Float): Float = minOf(max, LocalEscala.current.ancho - 28f)

/** Un cuadro de texto grande, para escribir con el teclado de la pantalla. */
@Composable
private fun CampoTexto(valor: String, ejemplo: String, alListo: () -> Unit, numerico: Boolean = false, alto: Float = 60f) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val est = Diptico.estado.collectAsState().value
    if (est.conTeclado) {
        // Se escribe con el teclado de Díptico, en la otra pantalla.
        Column(verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
            TextoEscrito(
                valor, ejemplo, 17f, alto - 24f,
                Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(16))).background(p.fondo)
                    .border(esc.d(2), Uva.copy(alpha = 0.6f), RoundedCornerShape(esc.d(16))).padding(esc.d(12)),
                cursor = est.cursor, seleccion = Diptico.seleccion(est), oculto = numerico,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoDiptico(Icono.INTERCAMBIAR, Coral, 15f)
                Spacer(Modifier.width(esc.d(6)))
                Detalle("El teclado está en la otra pantalla", 12.5f, lineas = 1)
            }
        }
        return
    }
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(150)
        try { foco.requestFocus() } catch (ex: Exception) { cl.nikalbazu.diptico.estado.Fallas.anotar(ex) }
    }
    BasicTextField(
        value = valor,
        onValueChange = { Diptico.cambiarBorrador(it) },
        textStyle = TextStyle(color = p.tinta, fontSize = esc.s(17), fontFamily = Fredoka, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(Uva),
        singleLine = numerico,
        keyboardOptions = KeyboardOptions(
            capitalization = if (numerico) KeyboardCapitalization.None else KeyboardCapitalization.Sentences,
            keyboardType = if (numerico) KeyboardType.Password else KeyboardType.Text,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { alListo() }),
        modifier = Modifier.fillMaxWidth().focusRequester(foco)
            .clip(RoundedCornerShape(esc.d(16))).background(p.fondo)
            .border(esc.d(2), p.linea, RoundedCornerShape(esc.d(16)))
            .padding(esc.d(12)).heightIn(min = esc.d(alto - 24f)),
        decorationBox = { campo ->
            Box {
                if (valor.isEmpty()) Texto(ejemplo, 17f, color = p.tenue, peso = FontWeight.Medium)
                campo()
            }
        },
    )
}

@Composable
private fun PanelPaso(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Velo {
        Column(
            Modifier.width(esc.d(anchoPanel(520f))).clip(RoundedCornerShape(esc.d(24))).background(p.superficie).sinCerrar()
                .padding(esc.d(18)),
            verticalArrangement = Arrangement.spacedBy(esc.d(10)),
        ) {
            Texto(if (e.pregunta) "¿Dónde quedaste?" else "Tu próximo paso", 21f)
            Detalle(e.seleccionado?.titulo ?: "", 13.5f, lineas = 1)
            CampoTexto(e.borrador, "Ej: me falta la llave del jefe del templo", { Diptico.guardarPaso() }, alto = 76f)
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                BotonGrande("B · Cancelar", p.fondo2, p.tinta, Modifier.weight(1f)) { Diptico.cerrarPanel() }
                BotonGrande("Guardar", Uva, Color.White, Modifier.weight(1.4f)) { Diptico.guardarPaso() }
            }
        }
    }
}

/** Marcar qué apps instaladas son ports: aparecen en su propio estante. */
@Composable
private fun PanelPorts(e: Estado) {
    val esAndroid = e.appsDestino == Consolas.ANDROID
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val lista = rememberLazyListState()
    LaunchedEffect(e.indice) { if (e.apps.isNotEmpty()) lista.mostrar(e.indice) }
    Box(Modifier.fillMaxSize().background(p.fondo2).sinCerrar()) {
        Column(Modifier.fillMaxSize().padding(start = esc.d(16), end = esc.d(16), top = esc.d(12), bottom = esc.d(10))) {
            Row(Modifier.fillMaxWidth().height(esc.d(40)), verticalAlignment = Alignment.CenterVertically) {
                IconoConsola(Consolas.porId(e.appsDestino), 28f, p.fondo2)
                Spacer(Modifier.width(esc.d(10)))
                Column(Modifier.weight(1f)) {
                    Texto(if (esAndroid) "Juegos de Android" else "Tus ports", 21f, lineas = 1)
                }
                Detalle("${(if (esAndroid) e.android else e.ports).size} elegidos", 14f, lineas = 1)
            }
            Detalle(
                if (esAndroid) "Arriba están los que Android reconoce como juego. Marca los que quieras en tu estante."
                else "Marca los juegos hechos para Android. Puedes agregar cualquier app.",
                13.5f, lineas = 2,
            )
            Spacer(Modifier.height(esc.d(8)))
            if (e.cargandoApps) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Girador(22f)
                    Spacer(Modifier.width(esc.d(10)))
                    Texto("Buscando tus apps…", 16f)
                }
            }
            LazyColumn(state = lista, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
                itemsIndexed(e.apps, key = { _, a -> a.paquete }) { i, a ->
                    val activa = i == e.indice
                    val marcada = a.paquete in (if (e.appsDestino == Consolas.ANDROID) e.android else e.ports)
                    val consolaPort = if (!esAndroid && marcada) {
                        val cid = e.extra.portsConsola[a.paquete] ?: Consolas.PORTS
                        Consolas.porId(cid)?.nombre ?: cid.uppercase()
                    } else null
                    Row(
                        Modifier.fillMaxWidth().height(esc.d(54)).clip(RoundedCornerShape(esc.d(18)))
                            .background(if (activa) Uva else p.superficie.copy(alpha = 0.75f))
                            .clickable { Diptico.elegirIndice(i) }
                            .padding(start = esc.d(10), end = esc.d(12)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconoApp(a.paquete, 36f)
                        Spacer(Modifier.width(esc.d(12)))
                        Texto(a.nombre, 16f, color = if (activa) Color.White else p.tinta, lineas = 1, modifier = Modifier.weight(1f))
                        if (consolaPort != null) {
                            Box(
                                Modifier.padding(end = esc.d(8)).clip(RoundedCornerShape(50))
                                    .background(if (activa) Color.White.copy(alpha = 0.22f) else Color(0xFF2EC4A6).copy(alpha = 0.2f))
                                    .padding(horizontal = esc.d(10), vertical = esc.d(4)),
                            ) {
                                Texto(consolaPort, 12f, color = if (activa) Color.White else Color(0xFF2EC4A6), lineas = 1, traducir = false)
                            }
                        }
                        Box(
                            Modifier.size(esc.d(28)).clip(CircleShape)
                                .background(if (marcada) (if (activa) Color.White else Color(0xFF2EC4A6)) else Color.Transparent)
                                .border(esc.d(2), if (activa) Color.White else p.tenue, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (marcada) IconoDiptico(Icono.CHECK, if (activa) Uva else Color.White, 18f)
                        }
                    }
                }
            }
            Spacer(Modifier.height(esc.d(6)))
            Pistas("A" to if (esAndroid) "Marcar" else "Elegir consola", "B" to "Listo")
        }
        val pkgSel = e.extra.portConsolaPkg
        if (pkgSel != null && !esAndroid) {
            val nombrePort = e.apps.firstOrNull { it.paquete == pkgSel }?.nombre ?: pkgSel
            val opciones = remember(pkgSel, nombrePort, e.ports, e.extra.portsConsola) {
                PortsConsola.opcionesConsola(pkgSel, nombrePort, pkgSel in e.ports, e.extra.portsConsola[pkgSel])
            }
            val listaConsolas = rememberLazyListState()
            LaunchedEffect(e.extra.portConsolaSel) { if (opciones.isNotEmpty()) listaConsolas.mostrar(e.extra.portConsolaSel) }
            Box(Modifier.fillMaxSize().background(p.fondo2).padding(start = esc.d(16), end = esc.d(16), top = esc.d(12), bottom = esc.d(10))) {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().height(esc.d(42)), verticalAlignment = Alignment.CenterVertically) {
                        IconoApp(pkgSel, 32f)
                        Spacer(Modifier.width(esc.d(10)))
                        Column(Modifier.weight(1f)) {
                            Texto("¿A qué consola corresponde?", 19f, lineas = 1)
                            Detalle(nombrePort, 13f, lineas = 1)
                        }
                    }
                    Detalle("Si no tienes carpeta de esa consola, Origami la crea en el almacenamiento interno con su propio identificador.", 12.5f, lineas = 2)
                    Spacer(Modifier.height(esc.d(8)))
                    LazyColumn(state = listaConsolas, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
                        itemsIndexed(opciones, key = { _, o -> o.id }) { i, o ->
                            val on = i == e.extra.portConsolaSel
                            val esQuitar = o.id == PortsConsola.ACCION_QUITAR
                            Row(
                                Modifier.fillMaxWidth().height(esc.d(56)).clip(RoundedCornerShape(esc.d(16)))
                                    .background(if (on) (if (esQuitar) Coral else Uva) else p.superficie.copy(alpha = 0.78f))
                                    .clickable { Diptico.confirmarConsolaPort(i) }
                                    .padding(horizontal = esc.d(12)),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (esQuitar) IconoDiptico(Icono.BORRAR, if (on) Color.White else Coral, 22f)
                                else IconoConsola(Consolas.porId(o.id), 28f, p.fondo2)
                                Spacer(Modifier.width(esc.d(12)))
                                Column(Modifier.weight(1f)) {
                                    Texto(o.titulo, 15.5f, color = if (on) Color.White else p.tinta, lineas = 1)
                                    Detalle(o.detalle, 12f, color = if (on) Color.White.copy(alpha = 0.85f) else p.tenue, lineas = 1)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(esc.d(6)))
                    Pistas("A" to "Elegir", "B" to "Volver")
                }
            }
        }
    }
}

/** Pegar o escribir la clave de SteamGridDB. */
@Composable
internal fun PanelClave(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Velo {
        Column(
            Modifier.width(esc.d(anchoPanel(540f))).clip(RoundedCornerShape(esc.d(24))).background(p.superficie).sinCerrar()
                .padding(esc.d(18)),
            verticalArrangement = Arrangement.spacedBy(esc.d(10)),
        ) {
            val (icono, titulo, ayuda, ejemplo) = when (e.textoPara) {
                "nombre" -> listOf(Icono.TEXTO, "¿Cómo te llamas?", "DIPPO te saluda por tu nombre cuando prendes la consola.", "Ej: Nico")
                "perfil_apodo" -> listOf(Icono.PERFIL, "Tu apodo", "Cómo te dicen tus amigos. Se ve como @apodo, sin espacios.", "Ej: nikalbazu")
                "perfil_nacimiento" -> listOf(Icono.RELOJ, "Tu fecha de nacimiento", "Día, mes y año, así: 12/03/1990. Déjala vacía para quitarla.", "dd/mm/aaaa")
                "ia_clave_gemini" -> listOf(Icono.CLAVE, "Clave de Gemini (gratis)", "Entra a aistudio.google.com/apikey con tu cuenta de Google, toca \"Create API key\" y pégala aquí. Solo se guarda en tu consola.", "Pega tu clave")
                "ia_clave_openai" -> listOf(Icono.CLAVE, "Clave de ChatGPT", "Entra a platform.openai.com/api-keys, crea una clave y pégala aquí. Usa el saldo de tu cuenta de OpenAI. Solo se guarda en tu consola.", "Pega tu clave")
                "ra_usuario" -> listOf(Icono.TROFEO, "Usuario de RetroAchievements", "Tu nombre de usuario en retroachievements.org (no tu correo).", "Ej: Nikalbazu")
                "ra_clave" -> listOf(Icono.CLAVE, "Clave de RetroAchievements", "En retroachievements.org entra a Settings y copia tu \"Web API Key\". Solo se guarda en tu consola.", "Pega tu Web API Key")
                "buscar_imagen" -> listOf(Icono.BUSCAR, "Buscar con otro nombre", "Escribe el nombre del juego como se conoce en inglés o su nombre completo.", "Ej: The Legend of Zelda")
                "pc_steam" -> listOf(Icono.BUSCAR, "Agregar un juego de Steam", "Escribe su nombre como aparece en Steam. Lo abrirá GameNative o GameHub Lite.", "Ej: Hollow Knight")
                "reporte_fallas" -> listOf(Icono.INFO, "Reportar un problema", "Cuéntanos qué pasó. El reporte incluye la versión, el modelo y el diagnóstico técnico. Se comparte al confirmar.", "Ej: la pantalla inferior se quedó en negro")
                "bisa_paso" -> listOf(Icono.LAPIZ, "Mi próximo paso", "DIPPO lo recuerda para este juego.", "Ej: volver al puente")
                "asistente" -> listOf(Icono.ASISTENTE, "Pregúntale al asistente", "Lo que quieras: qué jugar, cómo pasar una parte, trucos, o que cambie algo de Origami.", "Ej: ¿qué juego corto me recomiendas?")
                "tema_enlace" -> listOf(Icono.WEB, "Importar un tema por enlace", "Pega el enlace HTTPS al JSON que quieras instalar.", "https://…/temas.json")
                "titulo" -> listOf(Icono.TITULO, "Título del juego", "Así se verá el nombre en todo Origami.", "Escribe el título")
                "buscar_juego" -> listOf(Icono.BUSCAR, "Buscar un juego", "Escribe parte del nombre; también puedes dictarlo con la tecla Voz.", "Ej: zelda")
                "coleccion_nueva" -> listOf(Icono.CARPETA, "Nombre de la colección", "Por ejemplo \"Para jugar con mi hijo\" o \"RPG pendientes\". Aparecerá como widget en tu inicio.", "Ej: RPG pendientes")
                "consola_nombre" -> listOf(Icono.TEXTO, "Nombre de la consola", "Así se verá en las pestañas y en todo Origami.", "Ej: Mi Super Nintendo")
                "ras_igdbId", "ras_igdbSecreto" -> listOf(Icono.CLAVE, Diptico.tituloRaspador(e.textoPara)!!, "Gratis: entra a dev.twitch.tv › Your Console › Register Your Application (categoría «Application Integration», URL http://localhost). Copia el Client ID y toca New Secret para el secreto.", "Pégalo aquí")
                "ras_ssUsuario", "ras_ssClave" -> listOf(Icono.CLAVE, Diptico.tituloRaspador(e.textoPara)!!, "Tu cuenta gratis de screenscraper.fr. Con cuenta hay más búsquedas por día y más rápidas.", if (e.textoPara == "ras_ssUsuario") "Ej: Nikalbazu" else "Tu contraseña")
                "ras_ssDevId", "ras_ssDevClave" -> listOf(Icono.CLAVE, Diptico.tituloRaspador(e.textoPara)!!, "ScreenScraper pide credenciales de desarrollador para apps como Origami. Se piden gratis en su foro, sección «API». Te llegan un devid y un devpassword.", "Pégalo aquí")
                "ras_rawg" -> listOf(Icono.CLAVE, "Clave de RAWG", "Gratis: crea una cuenta en rawg.io, entra a rawg.io/apidocs, toca «Get API Key» y copia la clave.", "Pega tu clave")
                "ras_tgdb" -> listOf(Icono.CLAVE, "Clave de TheGamesDB", "Gratis: se pide en el foro de thegamesdb.net (sección «API Key Requests»). Te llega una clave pública.", "Pega tu clave")
                "discord_app" -> listOf(Icono.MUNDO, "Application ID de Discord", "Solo si usas tu propia app de Discord: el número largo de «General Information» en discord.com/developers. Origami ya trae el suyo.", "Ej: 1569677228269117580")
                "discord_secreto" -> listOf(Icono.CLAVE, "Clave secreta de Discord", "En discord.com/developers › tu app Origami › OAuth2 › Client Secret: toca Reset Secret, cópiala y pégala aquí. Solo se guarda en tu consola.", "Pega el Client Secret")
                "discord_webhook" -> listOf(Icono.MUNDO, "Canal de Discord", "En tu servidor: Editar canal › Integraciones › Webhooks › Nuevo webhook › Copiar URL, y pégala aquí.", "https://discord.com/api/webhooks/…")
                "notas" -> listOf(Icono.LAPIZ, "Mis trucos y notas", "Claves, trucos, coleccionables, lo que quieras recordar de este juego.", "Ej: el código del cofre es 4-2-1")
                else -> listOf(Icono.CLAVE, "Clave de SteamGridDB", "Es gratis: entra a steamgriddb.com, inicia sesión, ve a Preferencias › API y copia tu clave aquí.", "Pega tu clave")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoDiptico(icono as Icono, p.tinta, 24f, acento = Coral)
                Spacer(Modifier.width(esc.d(10)))
                Texto(titulo as String, 20f, lineas = 1)
            }
            Detalle(ayuda as String, 14f)
            // Enlace directo a la página de la clave, y un QR por si prefieres sacarla desde el teléfono.
            Diptico.urlClave(e.textoPara)?.let { url ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(16))).background(p.fondo2).padding(esc.d(10)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Box(
                            Modifier.clip(RoundedCornerShape(50)).fondoBoton(Coral).clickable { Diptico.abrirPaginaClave(e.textoPara) }
                                .padding(horizontal = esc.d(14), vertical = esc.d(8)),
                        ) { Texto("Sacar mi clave (abre la página)", 13.5f, color = Color.White, lineas = 1) }
                        Spacer(Modifier.height(esc.d(6)))
                        if (e.enlaceUrl != null) {
                            Detalle("O escanea el código con tu teléfono (misma Wi-Fi): ahí sacas la clave, la pegas, y llega sola aquí.", 12f, lineas = 3)
                        } else {
                            Detalle("O escanea el código con tu teléfono.", 12f, lineas = 1)
                            Detalle(url.removePrefix("https://"), 11f, lineas = 1)
                        }
                    }
                    Spacer(Modifier.width(esc.d(10)))
                    CodigoQR(e.enlaceUrl ?: url, 72f)
                }
            }
            val esClave = e.textoPara == "sgdb" || e.textoPara == "discord_secreto" || e.textoPara.startsWith("ia_clave") || e.textoPara == "ra_clave" || (e.textoPara.startsWith("ras_") && e.textoPara != "ras_ssUsuario")
            CampoTexto(e.borrador, ejemplo as String, { Diptico.guardarClave() }, numerico = esClave, alto = if (e.textoPara == "notas" || e.textoPara == "reporte_fallas") 130f else 60f)
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                BotonGrande("B · Cancelar", p.fondo2, p.tinta, Modifier.weight(1f)) { Diptico.cerrarPanel() }
                val quitar = esClave && e.borrador.isBlank() && (when (e.textoPara) { "sgdb" -> e.claveSgdb; "ra_clave" -> e.claveRA; "ia_clave_gemini" -> e.claveGemini; "ia_clave_openai" -> e.claveOpenAI; else -> if (e.textoPara.startsWith("ras_")) Diptico.almacen.texto(e.textoPara) else "" }).isNotBlank()
                BotonGrande(
                    when { quitar -> "Quitar clave"; e.textoPara == "tema_enlace" -> "Leer tema"; e.textoPara == "asistente" -> "Preguntar"; e.textoPara == "reporte_fallas" -> "Continuar"; else -> "Guardar" },
                    Uva, SobreUva, Modifier.weight(1.4f),
                ) { Diptico.guardarClave() }
            }
        }
    }
}

