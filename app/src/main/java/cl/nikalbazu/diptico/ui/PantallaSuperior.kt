package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import cl.nikalbazu.diptico.estado.Icono
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Panel

/** Pantalla del juego: el juego elegido ocupa todo, con su información encima. Se adapta a pantalla ancha o angosta. */
@Composable
fun PantallaSuperior(e: Estado) {
    androidx.compose.runtime.SideEffect { cl.nikalbazu.diptico.estado.Fluidez.contar("PantallaSuperior") }
    if (e.panel == Panel.MENU) {
        // El menú siempre en la pantalla de arriba; la ayuda queda abajo.
        if (!menuIntercambiado(e)) Box(Modifier.fillMaxSize().background(LocalPaleta.current.fondo2)) { PanelMenu(e, conAyuda = false) }
        else AyudaMenu(e)
        return
    }
    if (e.panel == Panel.WIDGET && e.coleccionVisual != null) { ColeccionUniverso(e); return }
    if (e.panel == Panel.WIDGET) {
        // Lo que abre el widget aparece aquí arriba, junto al widget en grande; abajo sigue tu estante.
        if (!e.intercambiar) WidgetArriba(e) else LecturaWidget(e)
        return
    }
    if (e.panel == Panel.ENCUADRE) {
        VistaEncuadre(e)
        return
    }
    if (e.panel == Panel.IMAGENES && e.candidatoPara.startsWith("c_")) {
        // Personalizando consola/carpeta: todas las opciones y candidatos van arriba; abajo, la vista previa.
        PanelImagenes(e)
        return
    }
    if (e.panel == Panel.FICHA || e.panel == Panel.IMAGENES) {
        LecturaFicha(e)
        return
    }
    if (e.panel == Panel.APPS) {
        LecturaApps(e)
        return
    }
    if (e.panel == Panel.EDITAR_CONSOLA) {
        // Personalizar consola: todas las opciones arriba; abajo, la vista previa.
        if (coleccionVivaActiva(e)) ConsolaOpcionesCV(e) else PanelEditarConsola(e)
        return
    }
    if (e.panel == Panel.GALERIA) {
        if (e.galeria == "cajas") PanelGaleria(e, conPrevia = false) else VistaGaleria(e)
        return
    }
    if (e.panel == Panel.ASISTENTE) {
        LecturaAsistente(e)
        return
    }
    if (e.editandoWidgets) {
        PantallaInicio(e)
        return
    }
    // ORIGAMI: lo que no tiene vista propia muestra el Inicio de Origami, nunca la portada de antes.
    if (cl.nikalbazu.diptico.estado.origamiUI()) { OrigamiArriba(e, deFondo = true); return }
    // Portada ↔ widgets: dos páginas seguidas que se deslizan con el dedo (el botón y el atajo también las mueven).
    InicioDeslizable(
        e,
        // Cualquier toque en esta pantalla vuelve a sacar la barra flotante.
        Modifier.pointerInput(Unit) {
            awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); Diptico.mostrarBarra() }
        },
        // Sin juego abierto ni ficha fijada, la portada es la de Colección viva (la misma que sin ventanas encima).
        portada = {
            if (e.sesion == null && e.fichaFijada == null) { if (e.enSistemas) CarpetasArribaCV(e) else ColeccionArriba(e) }
            else Caratulas(e)
        },
        widgets = { PantallaInicio(e) },
    )
}

/** El inicio con el juego elegido en grande (carátulas). */
@Composable
private fun Caratulas(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val angosta = esc.angosta
    val margen = if (angosta) 22f else 32f
    Box(Modifier.fillMaxSize().background(p.fondo)) {
        val juego = e.seleccionado
        if (juego == null) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Logo(26f)
                Spacer(Modifier.height(esc.d(14)))
                Texto(if (e.escaneando) "Buscando tus juegos…" else "No encontré juegos en tu carpeta", 19f, color = p.tenue)
                if (!e.escaneando) {
                    Spacer(Modifier.height(esc.d(6)))
                    Detalle("Abre el menú con Start › Biblioteca para elegirla.", 15f)
                }
            }
            return@Box
        }
        Heroe(juego, if (angosta) 1f else 0.86f)
        Box(
            Modifier.fillMaxSize().background(
                if (angosta) Brush.verticalGradient(0f to p.fondo.copy(alpha = 0.35f), 0.45f to p.fondo.copy(alpha = 0.7f), 1f to p.fondo)
                else Brush.horizontalGradient(0f to p.fondo, 0.26f to p.fondo, 0.74f to Color.Transparent),
            ),
        )
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(esc.d(180))
                .background(Brush.verticalGradient(listOf(Color.Transparent, p.fondo))),
        )

        TramaTema()
        // Tu foto arriba, junto a la hora (como en la vitrina de cajas).
        BarraSuperior(Modifier.align(Alignment.TopStart), inicio = margen, trabajos = e.trabajos, perfil = e.sesion == null, extra = { if (e.sesion == null) BotonRecargarJuegos(e) })

        AnimatedContent(
            targetState = juego,
            transitionSpec = { (fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 10 }) togetherWith fadeOut(tween(180)) },
            label = "info",
            modifier = Modifier.padding(start = esc.d(margen), end = esc.d(margen), top = esc.d(58))
                .widthIn(max = esc.d(if (angosta) 460f else 400f)),
        ) { j -> InfoJuego(e, j, if (angosta) 32f else 38f) }

        if (e.sesion != null) {
            Etiqueta(
                "Jugando ahora", Coral, 13f,
                Modifier.align(Alignment.BottomEnd).padding(end = esc.d(margen), bottom = esc.d(34)),
            )
        }
    }
}

/** El arte del juego, a la derecha (o de fondo en pantallas angostas), con un cruce suave al cambiar. */
@Composable
fun Heroe(juego: Juego, ancho: Float) {
    // Un acercamiento lento y suave sobre el arte (se apaga en modo ahorro).
    val zoom = zoomLento(true, 1.06f, 14000)
    val (porJuego, todos) = LocalHeroes.current
    Crossfade(targetState = juego, animationSpec = tween(if (Estilo.efectosCompletos) 360 else 0), label = "arte", modifier = Modifier.fillMaxSize()) { j ->
        Box(Modifier.fillMaxSize()) {
            val tipo = porJuego[j.clave] ?: todos
            if (tipo == "portada" && j.portada != null) {
                // La portada entera (sin recortarla), sobre ella misma difuminada para llenar el espacio.
                Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(ancho)) {
                    if (Estilo.efectosCompletos) ArteJuego(
                        j, preferirArte = false, maxLado = 500,
                        modifier = Modifier.fillMaxSize().blur(36.dp).graphicsLayer { alpha = 0.55f; scaleX = 1.15f; scaleY = 1.15f },
                    )
                    ArteJuego(
                        j, preferirArte = false, maxLado = 1100,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = LocalEscala.current.d(40), top = LocalEscala.current.d(54), bottom = LocalEscala.current.d(30))
                            .fillMaxHeight().aspectRatio(0.72f).graphicsLayer { scaleX = zoom.value; scaleY = zoom.value }
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(LocalEscala.current.d(14))),
                    )
                }
            } else {
                ArteJuego(
                    j, preferirArte = true, maxLado = 1600,
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(ancho).graphicsLayer { scaleX = zoom.value; scaleY = zoom.value },
                )
            }
        }
    }
}

/** Qué imagen va en grande en el inicio: la elegida por juego y la de todos ("arte" o "portada"). */
val LocalHeroes = androidx.compose.runtime.staticCompositionLocalOf { emptyMap<String, String>() to "arte" }

@Composable
fun InfoJuego(e: Estado, j: Juego, tamTitulo: Float, conPaso: Boolean = true) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val c = Consolas.porId(j.consolaId)
    val datos = e.datos[j.clave]
    Column(verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
        if (c != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoConsola(c, 22f, p.fondo)
                Spacer(Modifier.width(esc.d(8)))
                Etiqueta(c.nombreLargo, p.tenue, 12.5f)
            }
        }
        val logo = rememberImagen(j.logo, 700)
        if (logo != null) {
            Image(
                logo, contentDescription = j.titulo, contentScale = ContentScale.Fit, alignment = Alignment.CenterStart,
                modifier = Modifier.heightIn(max = esc.d(tamTitulo * 3f)).widthIn(max = esc.d(380)),
            )
        } else {
            Texto(j.titulo, tamTitulo, lineas = 3, interlineado = tamTitulo * 1.06f, sombra = true)
        }
        Detalle(
            if ((datos?.tiempo ?: 0L) > 0) "${formatoTiempo(datos!!.tiempo)} jugadas" else "Aún sin jugar con Origami",
            14f,
        )
        LineaDuracion(e, j)
        // Datos rápidos del juego.
        val chips = buildList {
            if ((datos?.sesiones ?: 0) > 0) add("${datos!!.sesiones} partidas")
            if ((datos?.ultimo ?: 0L) > 1) add(haceCuanto(datos!!.ultimo))
            if (datos?.favorito == true) add("♥ Favorito")
            if ((datos?.notas ?: "").isNotBlank()) add("Tiene notas")
        }
        if (chips.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
            chips.forEach { c ->
                Box(Modifier.clip(RoundedCornerShape(50)).background(p.superficie.copy(alpha = 0.75f)).padding(horizontal = esc.d(9), vertical = esc.d(3))) {
                    Texto(c, 12f, color = p.tenue, familia = Nunito, lineas = 1)
                }
            }
        }
        if (conPaso && !datos?.paso.isNullOrBlank()) {
            Spacer(Modifier.height(esc.d(2)))
            Row {
                Box(Modifier.padding(top = esc.d(6)).size(esc.d(9)).clip(CircleShape).background(Coral))
                Spacer(Modifier.width(esc.d(9)))
                val paso = datos?.paso.orEmpty()
                Column(Modifier.clickable { Diptico.abrirPaso() }) {
                    Texto("Tu próximo paso", 14f, color = p.acentoTexto)
                    Texto(
                        paso.ifEmpty { "Aún no anotas dónde quedaste. Aprieta Y para hacerlo." },
                        17f, peso = FontWeight.SemiBold, lineas = 3, interlineado = 22f,
                        color = if (paso.isEmpty()) p.tenue else p.tinta,
                    )
                }
            }
        }
    }
}

/** "Hoy", "Ayer", "Hace 3 días"… */
fun haceCuanto(ms: Long): String {
    val dias = ((System.currentTimeMillis() - ms) / 86_400_000L).toInt()
    return when {
        dias <= 0 -> "Jugado hoy"
        dias == 1 -> "Jugado ayer"
        dias < 30 -> "Hace $dias días"
        else -> "Hace ${dias / 30} meses"
    }
}

/** Cuánto dura el juego según HowLongToBeat y cuánto te queda (lo busca solo si el juego se queda elegido un rato). */
@Composable
fun LineaDuracion(e: Estado, j: Juego) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    androidx.compose.runtime.LaunchedEffect(j.clave) {
        kotlinx.coroutines.delay(1500)
        Diptico.pedirDuracion(j.clave)
    }
    val d = e.extra.duraciones[j.clave]?.takeIf { it.tiene } ?: return
    val jugado = (e.datos[j.clave]?.tiempo ?: 0L).toLong()
    val texto = cl.nikalbazu.diptico.estado.CuantoDura.teQueda(d, jugado) ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconoDiptico(Icono.RELOJ, p.acentoTexto, 13f)
        Spacer(Modifier.width(esc.d(6)))
        Texto(if (jugado > 0 || d.principal <= 0f) texto else "Dura ~${cl.nikalbazu.diptico.estado.CuantoDura.horasBonitas(d.principal)} la historia", 13f, color = p.tinta, lineas = 1, traducir = false)
        Spacer(Modifier.width(esc.d(6)))
        Texto("HowLongToBeat", 10f, color = p.tenue, lineas = 1, traducir = false)
    }
}
