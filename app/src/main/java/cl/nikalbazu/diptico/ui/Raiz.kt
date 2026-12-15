package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import cl.nikalbazu.diptico.estado.Panel
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import cl.nikalbazu.diptico.estado.Estado

/**
 * Lo que muestra una pantalla: el tutorial si falta configurar, o el inicio que le toca.
 * Encima van el reloj grande y la animación de entrada.
 */
/** El número de la pantalla que está dibujando [Raiz] (−1 fuera de ella). */
val LocalPantallaId = androidx.compose.runtime.compositionLocalOf { -1 }

/** La pantalla donde está este composable: la de [Raiz], o la de su ventana si no hay. */
@Composable
fun pantallaActual(): Int {
    val id = LocalPantallaId.current
    return if (id >= 0) id else androidx.compose.ui.platform.LocalView.current.display?.displayId ?: 0
}

@Composable
fun Raiz(e: Estado, rol: Rol, miPantalla: Int, rolIntro: Rol = rol) {
    androidx.compose.runtime.SideEffect { cl.nikalbazu.diptico.estado.Fluidez.contar("Raiz ${rol}") }
    val cv = coleccionVivaActiva(e)
    // ORIGAMI (app experimental): su foco y pestañas viven aparte del Estado; se observan aquí para redibujar al cambiar.
    val ov by cl.nikalbazu.diptico.estado.Origami.vista.collectAsState()
    val origami = origamiActivo(e, ov)
    androidx.compose.runtime.SideEffect { if (Estilo.decorEnFondo != cv) Estilo.decorEnFondo = cv }
    val barra = e.configurado && rol != Rol.INFERIOR && !coleccionVivaActiva(e) && !nuevoDisenoDosPantallas(e) && !(rol == Rol.UNICA && disenoUnicoNuevo(e))
    val esc = LocalEscala.current
    CompositionLocalProvider(
        LocalPantallaId provides miPantalla,
        LocalBarraSistema provides barra,
        LocalIconos provides IconosCfg(e.estiloIconos, e.iconosPropios, e.iconosVersion),
        LocalFormas provides remember(e.formas, e.formaTodos, e.consolaSel) { cl.nikalbazu.diptico.estado.Diptico.formasVisibles(e) },
        LocalHeroes provides (e.heroes to e.imagenHeroe),
        LocalEncuadres provides cl.nikalbazu.diptico.estado.Diptico.encuadresVisibles(e),
        LocalZoomLento provides (e.zoomLento && e.experiencia.movimiento && e.sesion == null),
        LocalTamJuegos provides e.tamJuegos,
        LocalMovimiento provides (e.experiencia.movimiento && e.extra.animaciones != "apagadas" && Estilo.efectosCompletos && android.animation.ValueAnimator.areAnimatorsEnabled()),
        LocalAjusteMovimiento provides AjusteMovimiento(
            intensidad = when (e.extra.animaciones) { "apagadas" -> 0f; "suaves" -> 0.6f; "intensas" -> 1.5f; else -> 1f },
            duracion = when (e.extra.velocidadAnim) { "lenta" -> 1.45f; "rapida" -> 0.65f; else -> 1f },
        ),
    ) {
        // El centro de control vive siempre en la pantalla de arriba (la principal), aunque se intercambien.
        val arribaFisica = miPantalla == android.view.Display.DEFAULT_DISPLAY &&
            (rol == Rol.UNICA || rol == (if (cl.nikalbazu.diptico.estado.Diptico.intercambioEfectivo(e)) Rol.INFERIOR else Rol.SUPERIOR))
        val centroAqui = e.panel == Panel.CENTRO && arribaFisica
        val tienda = e.panel == Panel.GALERIA && e.galeria == "tienda_temas"
        // Desenfoque detrás de lo que se abre encima: el centro de control, la bienvenida, el reloj grande o la continuación.
        val encima = centroAqui || e.extra.perfilEn == miPantalla || editorAqui(e, rol, miPantalla) || e.extra.anioEn == miPantalla || nativosAqui(e, rol) || e.extra.amigosEn == miPantalla || e.extra.discordLogin != null || e.dialogo != null || e.donde != null || e.quedaste || e.marcandoMapa != null || (e.novedades >= 0 && !e.intro && !e.recorrido) || (e.bienvenida > 0L && !e.intro) || e.relojGrande || (e.continuacion > 0L && e.sesion?.let { miPantalla != it.displayId } == true)
        val desenfoque by animateDpAsState(if (encima && Estilo.efectosCompletos) 18.dp else 0.dp, tween(300), label = "desenfoque")
        // Deslizar hacia abajo desde el borde de arriba: por la izquierda, notificaciones; por la derecha, ajustes rápidos.
        val libre by androidx.compose.runtime.rememberUpdatedState(e.configurado && e.panel == Panel.NINGUNO && e.dialogo == null && !e.intro && !cl.nikalbazu.diptico.estado.origamiUI())
        Box(Modifier.fillMaxSize().cortinaDesdeArriba { libre }) {
            Box(Modifier.fillMaxSize().padding(top = esc.d(if (barra && barraOcupaEspacio(e, miPantalla == android.view.Display.DEFAULT_DISPLAY)) ALTO_BARRA_SISTEMA else 0f))) {
                if (Estilo.tema.forma == "cristal" && Estilo.efectosCompletos && e.sesion == null &&
                    (e.panel in setOf(Panel.MENU, Panel.APPS, Panel.GALERIA, Panel.ESTUDIO) || (rol == Rol.INFERIOR && e.inicio != "widgets"))) {
                    e.seleccionado?.takeIf { (it.arte ?: it.portada)?.scheme?.let { s -> s != "app" } == true }?.let { juego ->
                        ArteJuego(juego, preferirArte = true, maxLado = 320,
                            modifier = Modifier.fillMaxSize().blur(24.dp).graphicsLayer { alpha = 0.24f })
                    }
                }
                Box(Modifier.fillMaxSize().desenfoqueAnimado { desenfoque }) {
                    // Con algo abierto encima, lo de atrás queda quieto: así el desenfoque no se recalcula en cada cuadro.
                    val moverAtras = LocalMovimiento.current && !encima
                    CompositionLocalProvider(LocalMovimiento provides moverAtras) {
                    // Qué se ve en esta pantalla. Al cambiar (abrir o cerrar una ventana), lo nuevo entra con un
                    // fundido corto y parejo para todas, que respeta Ajustes › Animaciones (antes aparecía de golpe).
                    val vista = when {
                        !e.configurado -> "config"
                        tienda && (arribaFisica || rol == Rol.UNICA) -> "tienda"
                        tienda -> "tiendaControles"
                        rol == Rol.UNICA && coleccionVivaActiva(e) && e.panel == Panel.NINGUNO && !e.editandoWidgets -> "inicio"
                        rol == Rol.UNICA -> "unica"
                        rol == Rol.SUPERIOR && coleccionVivaActiva(e) && e.panel == Panel.NINGUNO && e.fichaFijada == null && !e.editandoWidgets -> "inicio"
                        // ORIGAMI: las ventanas con mucho texto se abren en la pantalla de arriba.
                        rol == Rol.SUPERIOR && origami && !e.unaPantalla && e.sesion == null && e.panel in PANELES_SOLO_ARRIBA -> "origamiArribaVentana"
                        rol == Rol.SUPERIOR && e.fichaFijada != null && e.panel == Panel.NINGUNO && e.sesion == null -> "ficha"
                        rol == Rol.SUPERIOR -> "superior"
                        // ORIGAMI: la pantalla de abajo (CONTROL) mientras no haya nada abierto encima.
                        rol == Rol.INFERIOR && origami && e.panel == Panel.NINGUNO && !e.editandoWidgets -> "origamiAbajo"
                        else -> "inferior"
                    }
                    val entra = duracionMovimiento(Transiciones.VISTA_MS)
                    androidx.compose.animation.AnimatedContent(
                        targetState = vista,
                        transitionSpec = { Transiciones.vista(entra) },
                        label = "vista",
                    ) { v ->
                    when (v) {
                        "config" -> ConfigPantalla(e, rol)
                        "tienda" -> PanelGaleria(e, conPrevia = rol == Rol.UNICA)
                        "tiendaControles" -> ControlesTiendaTemas(e)
                        // Colección viva: la portada y los widgets son dos páginas que se deslizan con el dedo.
                        "inicio" -> if (origami) { if (rol == Rol.UNICA) OrigamiUnica(e) else OrigamiArriba(e) }
                        else if (rol == Rol.UNICA) InicioDeslizable(
                            e, portada = { if (e.enSistemas) CarpetasUnicaCV(e) else ColeccionUnica(e) }, widgets = { PantallaInicio(e) },
                        ) else InicioDeslizable(
                            e, portada = { if (e.enSistemas) CarpetasArribaCV(e) else ColeccionArriba(e) }, widgets = { PantallaInicio(e) },
                        )
                        "unica" -> PantallaUnica(e)
                        "ficha" -> PantallaSuperior(e.copy(juegoSel = e.fichaFijada, consolaSel = "todo"))
                        "superior" -> PantallaSuperior(e)
                        "origamiAbajo" -> OrigamiAbajo(e)
                        "origamiArribaVentana" -> PanelArribaOrigami(e)
                        else -> PantallaInferior(e, miPantalla)
                    }
                    }
                    }
                }
                // ORIGAMI en Universos o Archivo (pantallas de siempre mientras se rediseñan): la lengüeta para volver.
                if (origamiEnPantallaDeSiempre(e, ov) && e.panel == Panel.NINGUNO && (rol == Rol.UNICA || rol == Rol.INFERIOR)) OrigamiVolver()
                AnimatedVisibility(visible = centroAqui, enter = fadeIn(tween(160)), exit = fadeOut(tween(200))) { PanelCentro(e) }
                // Mientras juegas: DIPPO se abre en la pantalla libre (la que no tiene el juego).
                val s = e.sesion
                val companeraLibre = s != null && !e.unaPantalla && !s.dosPantallas && miPantalla != s.displayId
                if (companeraLibre && e.panel == Panel.ASISTENTE) PanelAsistente(e)
                if (companeraLibre && rol == Rol.SUPERIOR && e.panel == Panel.CLAVE &&
                    e.textoPara in setOf("asistente", "bisa_paso")) PanelClave(e)
                AnimatedVisibility(
                    visible = e.relojGrande && rol != Rol.INFERIOR,
                    enter = fadeIn(tween(250)) + scaleIn(tween(320), initialScale = 0.9f),
                    exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 1.05f),
                ) { RelojGrande(e) }
                // Teclado de Díptico: en la pantalla contraria a la del texto.
                AnimatedVisibility(
                    visible = e.conTeclado && if (s != null && e.textoPara in setOf("asistente", "bisa_paso") && e.panel == Panel.CLAVE)
                        companeraLibre
                    // Origami con dos pantallas: el texto se lee arriba y el teclado va abajo, donde están los pulgares.
                    else if (origami && !e.unaPantalla && s == null) rol == Rol.INFERIOR
                    else (rol == Rol.SUPERIOR || rol == Rol.UNICA),
                    enter = fadeIn(tween(200)) + androidx.compose.animation.slideInVertically(tween(300)) { it / 3 },
                    exit = fadeOut(tween(160)),
                ) { TecladoDiptico(e) }
                if (e.protector && !(rol == Rol.INFERIOR && e.unaPantalla)) Protector(e, rol)
                // Bienvenida al encender (y el recordatorio si estabas jugando), encima de todo menos la animación de entrada.
                AnimatedVisibility(
                    visible = e.bienvenida > 0L && !e.intro && !origami && !(rol == Rol.INFERIOR && e.unaPantalla),
                    enter = fadeIn(tween(380)), exit = fadeOut(tween(420)),
                ) { Bienvenida(e, rol) }
                // ¿En qué pantalla lo abro?: la ventana va donde está el estante (abajo); arriba, un marco si se abrirá ahí.
                if (e.donde != null) {
                    val fisicaArriba = miPantalla == android.view.Display.DEFAULT_DISPLAY
                    if (rol != Rol.UNICA) MarcoDonde(if (fisicaArriba) e.dondeSel == 0 else e.dondeSel == 1)
                    if (rol == Rol.UNICA || rol == Rol.INFERIOR) VentanaDonde(e)
                }
                // ¿Dónde quedaste? y el mapa: en la pantalla del estante (la de abajo, o la única).
                val delEstante = rol == Rol.UNICA || rol == Rol.INFERIOR
                if (delEstante && e.quedaste && e.marcandoMapa == null) TarjetaQuedaste(e)
                if (delEstante && e.marcandoMapa != null) MarcarMapa(e)
                val sc = e.sesion
                AnimatedVisibility(
                    visible = e.continuacion > 0L && sc != null && !sc.dosPantallas && miPantalla != sc.displayId && e.datos[sc.clave]?.lupa != true,
                    enter = fadeIn(tween(300)) + scaleIn(tween(360), initialScale = 0.94f), exit = fadeOut(tween(400)),
                ) { Continuacion(e) }
                // Ventana de pregunta (reporte de fallas, desinstalar…): en la pantalla del estante, encima de todo.
                // Origami con dos pantallas: las preguntas (texto) van en la de arriba.
                val dondeDialogo = if (origami && !e.unaPantalla && e.sesion == null) rol == Rol.SUPERIOR else delEstante
                if ((if (tienda) !arribaFisica || rol == Rol.UNICA else dondeDialogo) && e.dialogo != null) VentanaDialogo(e)
                // En modo una pantalla, la de abajo no muestra la animación.
                val sinIntro = rol == Rol.INFERIOR && rolIntro == Rol.INFERIOR && e.unaPantalla
                // Origami tiene su propia introducción (OrigamiIntro): la animación de entrada vieja ya no se muestra.
                if (e.intro && !sinIntro && !origamiUI()) Intro(rolIntro)
            }
            if (barra && !(e.relojGrande && rol != Rol.INFERIOR)) BarraSistema(e, Modifier.align(Alignment.TopCenter),
                estilo = if (miPantalla == android.view.Display.DEFAULT_DISPLAY) e.extra.estiloBarraArriba else e.extra.estiloBarraAbajo)
            // Abriendo un juego: la pantalla de carga tapa todo (también la barra) en las dos pantallas.
            if (e.extra.carga != null && !(rol == Rol.INFERIOR && e.unaPantalla)) PantallaCarga(e, miPantalla, rol == Rol.UNICA)
            // La ventana de amigos de Discord, desde el costado de la pantalla donde se abrió.
            BurbujaDippoCapa(miPantalla, oculta = origami || e.panel != Panel.NINGUNO || encima || ventanaEncima(e) || e.extra.carga != null || e.carpetaEnVentana, tapado = e.carpetaEnVentana)
            PanelAmigos(e, miPantalla)
            // Tu perfil: una tarjeta que crece desde tu foto, sobre el fondo difuminado.
            PanelPerfil(e, miPantalla, rol)
            // Editando tu perfil: abajo (con dos pantallas), con la tarjeta arriba mostrando cómo queda.
            EditorPerfilPantalla(e, rol, miPantalla)
            // Tu año: el resumen de lo que jugaste, encima del perfil.
            PanelTuAno(e, miPantalla)
            // Tour de novedades y recorrido de DIPPO: siempre por encima de Perfil / Tu año para que nada tape el paso 16.
            AnimatedVisibility(
                visible = e.novedades >= 0 && !e.intro,
                enter = fadeIn(tween(300)) + scaleIn(tween(360), initialScale = 0.95f), exit = fadeOut(tween(260)),
            ) { if (e.recorrido) RecorridoDippo(e, rol) else if (rol == Rol.INFERIOR) NovedadesCompania(e) else TourNovedades(e) }
            // Centro de Switch 2 y ports nativos: abajo la lista, arriba el detalle.
            CentroNativos(e, rol)
            // La caja 3D de un juego: dónde se busca y cómo crearla con DIPPO.
            PantallaCaja(e, rol)
            // Iniciando sesión con Discord: el QR va encima de todo (en las dos pantallas, para encontrarlo donde mires).
            if (e.extra.discordLogin != null && !(rol == Rol.INFERIOR && e.unaPantalla)) PanelDiscord(e)
            // Al encender o desbloquear la consola (o volver de un juego), la pantalla se abre desde el centro.
            CortinaDespertar(e.aLaVista > 0 && e.configurado)
            // Medidor de fluidez (Ajustes › Fluidez): encima de todo, en cada pantalla.
            MedidorFps(e.extra.medidorFps && !(rol == Rol.INFERIOR && e.unaPantalla), if (rol == Rol.SUPERIOR) "arriba" else if (rol == Rol.INFERIOR) "abajo" else "única")
        }
    }
}

/**
 * Gestos de los bordes (sin quitarle los toques a lo de abajo): hacia abajo desde el borde de arriba, por la
 * izquierda las notificaciones y por la derecha los ajustes rápidos; hacia arriba desde el borde de abajo, la
 * barra flotante del inicio.
 */
private fun Modifier.cortinaDesdeArriba(puede: () -> Boolean): Modifier = this.then(
    Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val inicio = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!puede()) return@awaitEachGesture
            val borde = 44.dp.toPx()
            val arriba = inicio.position.y <= borde
            // Desde el borde de abajo, hacia arriba: vuelve la barra flotante del inicio.
            val abajo = inicio.position.y >= size.height - borde
            if (!arriba && !abajo) return@awaitEachGesture
            val izquierda = inicio.position.x < size.width / 2f
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val c = ev.changes.firstOrNull { it.id == inicio.id } ?: break
                if (!c.pressed) break
                val dy = c.position.y - inicio.position.y
                if (arriba && dy > 56.dp.toPx()) {
                    c.consume()
                    cl.nikalbazu.diptico.estado.Diptico.abrirCentro(if (izquierda) "avisos" else "ajustes")
                    break
                }
                if (abajo && dy < -56.dp.toPx()) {
                    c.consume()
                    cl.nikalbazu.diptico.estado.Diptico.mostrarBarra()
                    break
                }
            }
        }
    },
)

/**
 * La animación al despertar: una cortina oscura que se abre en círculo desde el centro con un brillo suave, como una
 * consola que se enciende. Dura medio segundo y se apaga con «Animaciones: apagadas».
 */
@Composable
private fun CortinaDespertar(visible: Boolean) {
    val mov = ajusteMovimiento()
    val apertura = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(visible) {
        if (!visible || !mov.activo) { apertura.snapTo(1f); return@LaunchedEffect }
        apertura.snapTo(0f)
        apertura.animateTo(1f, androidx.compose.animation.core.tween(mov.ms(620), easing = CurvaPosarse))
    }
    if (apertura.value >= 1f) return
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        val a = apertura.value
        val radio = size.maxDimension * (0.05f + 0.85f * a)
        drawRect(
            androidx.compose.ui.graphics.Brush.radialGradient(
                0f to androidx.compose.ui.graphics.Color.Transparent,
                0.7f to androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f * (1f - a)),
                1f to androidx.compose.ui.graphics.Color.Black,
                center = center, radius = radio.coerceAtLeast(1f),
            ),
            alpha = ((1f - a) * 1.4f).coerceIn(0f, 1f),
        )
    }
}
