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
    // El menú de ajustes de antes ya no existe: si algo lo pide (por ejemplo al buscar un ajuste), se abre Sistema.
    if (rol != Rol.INFERIOR) androidx.compose.runtime.LaunchedEffect(e.panel == Panel.MENU, e.seccion) {
        if (e.panel == Panel.MENU) cl.nikalbazu.diptico.estado.OrigamiSec.abrirEnSistema(e.seccion)
    }
    // Origami dibuja su propia hora y batería: la barra de sistema de antes no se usa.
    val barra = false
    val esc = LocalEscala.current
    // Thor con Origami: la pantalla de abajo es la compañera (lo elegido, atajos, teclado), sin ventanas propias.
    val compania = rol == Rol.INFERIOR && origami && !e.unaPantalla && e.sesion == null && e.configurado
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
        // Desenfoque detrás de lo que se abre encima: el centro de control, la bienvenida, el reloj grande o la continuación.
        val encima = e.extra.perfilEn == miPantalla || editorAqui(e, rol, miPantalla) || e.extra.anioEn == miPantalla || nativosAqui(e, rol) || e.extra.amigosEn == miPantalla || e.extra.discordLogin != null || e.dialogo != null || e.donde != null || e.quedaste || e.marcandoMapa != null || e.relojGrande || (e.continuacion > 0L && e.sesion?.let { miPantalla != it.displayId } == true)
        val desenfoque by animateDpAsState(if (encima && Estilo.efectosCompletos) 18.dp else 0.dp, tween(300), label = "desenfoque")
        if (compania) CompaneraOrigami(e, miPantalla) else Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().desenfoqueAnimado { desenfoque }) {
                    // Con algo abierto encima, lo de atrás queda quieto: así el desenfoque no se recalcula en cada cuadro.
                    val moverAtras = LocalMovimiento.current && !encima
                    CompositionLocalProvider(LocalMovimiento provides moverAtras) {
                    // Qué se ve en esta pantalla. Al cambiar (abrir o cerrar una ventana), lo nuevo entra con un
                    // fundido corto y parejo para todas, que respeta Ajustes › Animaciones (antes aparecía de golpe).
                    val vista = when {
                        !e.configurado -> "config"
                        rol == Rol.UNICA && origami && e.panel == Panel.NINGUNO -> "inicio"
                        rol == Rol.UNICA -> "unica"
                        rol == Rol.SUPERIOR && origami && e.panel == Panel.NINGUNO && e.fichaFijada == null -> "inicio"
                        // ORIGAMI: las ventanas con mucho texto se abren en la pantalla de arriba.
                        rol == Rol.SUPERIOR && origami && !e.unaPantalla && e.sesion == null && e.panel in PANELES_SOLO_ARRIBA -> "origamiArribaVentana"
                        rol == Rol.SUPERIOR && e.fichaFijada != null && e.panel == Panel.NINGUNO && e.sesion == null -> "ficha"
                        rol == Rol.SUPERIOR -> "superior"
                        // ORIGAMI: la pantalla de abajo (CONTROL) mientras no haya nada abierto encima.
                        rol == Rol.INFERIOR && origami && e.panel == Panel.NINGUNO -> "origamiAbajo"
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
                        "inicio" -> if (rol == Rol.UNICA) OrigamiUnica(e) else OrigamiArriba(e)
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
                // Mientras juegas: DIPPO se abre en la pantalla libre (la que no tiene el juego).
                val s = e.sesion
                val companeraLibre = s != null && !e.unaPantalla && !s.dosPantallas && miPantalla != s.displayId
                if (companeraLibre && rol == Rol.SUPERIOR && e.panel == Panel.CLAVE &&
                    e.textoPara in setOf("asistente", "bisa_paso")) PanelClave(e)
                AnimatedVisibility(
                    visible = e.relojGrande && rol != Rol.INFERIOR,
                    enter = fadeIn(tween(250)) + scaleIn(tween(320), initialScale = 0.9f),
                    exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 1.05f),
                ) { RelojGrande(e) }
                // Teclado de Díptico: en la pantalla contraria a la del texto.
                AnimatedVisibility(
                    visible = e.conTeclado && !LocalThorArriba.current && if (s != null && e.textoPara in setOf("asistente", "bisa_paso") && e.panel == Panel.CLAVE)
                        companeraLibre
                    // Origami con dos pantallas: el texto se lee arriba y el teclado va abajo, donde están los pulgares.
                    else if (origami && !e.unaPantalla && s == null) rol == Rol.INFERIOR
                    else (rol == Rol.SUPERIOR || rol == Rol.UNICA),
                    enter = fadeIn(tween(200)) + androidx.compose.animation.slideInVertically(tween(300)) { it / 3 },
                    exit = fadeOut(tween(160)),
                ) { TecladoDiptico(e) }
                if (e.protector && !(rol == Rol.INFERIOR && e.unaPantalla)) Protector(e, rol)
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
                if (dondeDialogo && e.dialogo != null) VentanaDialogo(e)
            }
            // Abriendo un juego: la pantalla de carga tapa todo (también la barra) en las dos pantallas.
            if (e.extra.carga != null && !(rol == Rol.INFERIOR && e.unaPantalla)) PantallaCarga(e, miPantalla, rol == Rol.UNICA)
            // La ventana de amigos de Discord, desde el costado de la pantalla donde se abrió.
            PanelAmigos(e, miPantalla)
            // Tu perfil: una tarjeta que crece desde tu foto, sobre el fondo difuminado.
            PanelPerfil(e, miPantalla, rol)
            // Editando tu perfil: abajo (con dos pantallas), con la tarjeta arriba mostrando cómo queda.
            EditorPerfilPantalla(e, rol, miPantalla)
            // Tu año: el resumen de lo que jugaste, encima del perfil.
            PanelTuAno(e, miPantalla)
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
