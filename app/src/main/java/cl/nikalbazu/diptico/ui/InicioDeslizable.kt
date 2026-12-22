package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import cl.nikalbazu.diptico.audio.Sonidos
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import kotlin.math.abs
import kotlinx.coroutines.launch

/** Las dos páginas del inicio: 0 = tus widgets (donde abre Díptico), 1 = la portada con tu juego. */
private const val WIDGETS = 0
private const val PORTADA = 1

private fun paginaDe(inicio: String) = if (inicio == "widgets") WIDGETS else PORTADA
private fun nombreDe(pagina: Int) = if (pagina == WIDGETS) "widgets" else "heroe"

/**
 * La pantalla del inicio como una cinta sin fin: tus widgets → tu juego → tus widgets → … hacia los dos lados.
 *
 * Son solo dos páginas de verdad (cada una se arma una sola vez): la que no se ve espera al lado hacia donde
 * deslizas. Así se puede seguir deslizando para siempre sin armar copias, y volver a una página ya visitada
 * no la rehace de cero. El botón, el atajo y DIPPO mueven la cinta con la misma animación.
 */
@Composable
fun InicioDeslizable(e: Estado, modifier: Modifier = Modifier, portada: @Composable () -> Unit, widgets: @Composable () -> Unit) {
    val esc = LocalEscala.current
    // Desde un inicio intercambiado podemos deslizar hacia Widgets, pero la página real nunca se dibuja abajo.
    val widgetsAqui = e.unaPantalla || e.sesion != null || pantallaActual() == android.view.Display.DEFAULT_DISPLAY
    val alcance = rememberCoroutineScope()
    var actual by remember { mutableIntStateOf(paginaDe(e.inicio)) }
    // Corrimiento de la cinta en píxeles: negativo = la siguiente entra por la derecha.
    // Durante el arrastre se actualiza directo (sin lanzar corrutinas por píxel); al soltar anima con Animatable.
    val corrido = remember { Animatable(0f) }
    var desplazamiento by remember { mutableFloatStateOf(0f) }
    var arrastrando by remember { mutableStateOf(false) }
    var moviendo by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier.fillMaxSize().clipToBounds().testTag("inicio-deslizable")) {
        val ancho = with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
        // Con los efectos de movimiento apagados, el cambio es inmediato.
        val conMovimiento = LocalMovimiento.current

        // Termina un cambio: la otra página pasa a ser la actual y la cinta vuelve a cero sin saltos.
        suspend fun cambiar(haciaIzquierda: Boolean, desde: Float = corrido.value) {
            if (moviendo) return
            moviendo = true
            try {
                corrido.snapTo(desde)
                desplazamiento = 0f
                arrastrando = false
                val destino = if (haciaIzquierda) -ancho else ancho
                // El sonido acompaña al movimiento (antes sonaba recién al terminar de deslizar).
                Sonidos.deslizar()
                if (conMovimiento && (widgetsAqui || actual != PORTADA)) corrido.animateTo(destino, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f))
                actual = 1 - actual
                corrido.snapTo(0f)
                Diptico.fijarInicio(nombreDe(actual))
            } finally { moviendo = false }
        }

        // El botón, el atajo o DIPPO pidieron la otra página: la cinta avanza sola hacia la izquierda.
        LaunchedEffect(e.inicio) {
            // En el alcance de la pantalla (no en el de este efecto): si el inicio cambia de nuevo a mitad de camino,
            // la animación termina igual y la cinta nunca queda a medias.
            if (paginaDe(e.inicio) != actual && !moviendo) alcance.launch { cambiar(haciaIzquierda = true, desde = 0f) }
        }

        val arrastre = rememberDraggableState { d ->
            if (!moviendo) desplazamiento = (desplazamiento + d).coerceIn(-ancho, ancho)
        }
        // Red de seguridad: si algo de la página se quedó con el arrastre sin usarlo, un deslizamiento largo igual cambia.
        val respaldo = Modifier.pointerInput(e.editandoWidgets, ancho) {
            if (e.editandoWidgets) return@pointerInput
            val umbral = 110.dp.toPx()
            awaitEachGesture {
                val inicio = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var ultimo = inicio.position
                var usado = false
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Final)
                    val c = ev.changes.firstOrNull { it.id == inicio.id } ?: break
                    if (c.isConsumed) usado = true
                    if (c.pressed) { ultimo = c.position; continue }
                    if (usado) break
                    val dx = ultimo.x - inicio.position.x
                    val dy = abs(ultimo.y - inicio.position.y)
                    if (!moviendo && !arrastrando && corrido.value == 0f && abs(dx) > umbral && dy < abs(dx) / 2) {
                        alcance.launch { cambiar(haciaIzquierda = dx < 0, desde = 0f) }
                    }
                    break
                }
            }
        }

        Box(
            Modifier.fillMaxSize().clipToBounds().then(respaldo).draggable(
                arrastre, Orientation.Horizontal, enabled = !e.editandoWidgets,
                onDragStarted = { if (!moviendo) arrastrando = true },
                onDragStopped = { velocidad ->
                    val c = desplazamiento
                    // Basta con arrastrar un cuarto de la pantalla, o soltar con impulso, para pasar a la otra.
                    val pasa = abs(c) > ancho * 0.25f || (abs(velocidad) > 900f && c != 0f && velocidad * c > 0)
                    if (pasa) {
                        cambiar(haciaIzquierda = c < 0, desde = c)
                    } else {
                        moviendo = true
                        try {
                            corrido.snapTo(c)
                            desplazamiento = 0f
                            arrastrando = false
                            if (conMovimiento) corrido.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f))
                            else corrido.snapTo(0f)
                        } finally { moviendo = false }
                    }
                },
            ),
        ) {
            val offsetActual = if (arrastrando) desplazamiento else corrido.value
            val mostrandoOtra = arrastrando || moviendo || offsetActual != 0f
            for (pagina in listOf(WIDGETS, PORTADA)) {
                val esActual = pagina == actual
                if (!esActual && !mostrandoOtra) continue
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val c = if (arrastrando) desplazamiento else corrido.value
                        // Desplazamiento limpio 1:1 sin encoger ni cortar los bordes.
                        translationX = if (esActual) c else c + if (c <= 0f) ancho else -ancho
                    },
                ) {
                    if (pagina != WIDGETS) portada()
                    else if (widgetsAqui) widgets()
                    else Box(Modifier.fillMaxSize().background(LocalPaleta.current.fondo), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Texto("↑", 36f, traducir = false)
                            Texto("Widgets siempre arriba", 24f)
                        }
                    }
                }
            }
        }

        // Dos puntitos abajo: dónde estás (se tocan para cambiar).
        // En la barra única de Bisagra no hay lugar para ellos: ahí está el botón Widgets (y L2/R2, o deslizar).
        if (!e.editandoWidgets && !(actual == PORTADA && e.unaPantalla && bisagraActiva(e))) Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = esc.d(6)),
            horizontalArrangement = Arrangement.spacedBy(esc.d(6)), verticalAlignment = Alignment.CenterVertically,
        ) {
            for (k in listOf(WIDGETS, PORTADA)) {
                val activa = k == actual
                Box(
                    Modifier.size(if (activa) esc.d(18) else esc.d(6), esc.d(6)).clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = if (activa) 0.85f else 0.35f))
                        .clickable(onClickLabel = if (k == WIDGETS) "Ir a tus widgets" else "Ir a tu juego") {
                            if (k != actual) alcance.launch { cambiar(haciaIzquierda = true) }
                        },
                )
            }
        }
    }
}
