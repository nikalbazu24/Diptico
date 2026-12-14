package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cl.nikalbazu.diptico.estado.*

/**
 * Modo una pantalla (tele, Odin, teléfono) cuando hay algo abierto encima: el mismo diseño de siempre
 * (Tu espacio, las carpetas o la colección) queda de fondo, difuminado, y las ventanas se abren sobre él.
 */
@Composable
fun PantallaUnica(e: Estado) {
    // Volviste a Díptico con un juego abierto: «Partida en curso» a pantalla completa (lo de encima, como la ficha o DIPPO, se abre sobre ella).
    if (e.partidaEnPausa) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().difuminar(e)) { PartidaEnCurso(e) }
            Paneles(e, conAyuda = true)
        }
        return
    }
    if (e.panel == Panel.WIDGET && e.coleccionVisual != null) { ColeccionUniverso(e); return }
    Box(Modifier.fillMaxSize()) {
        val esc = LocalEscala.current
        when {
            // Editando widgets con el estudio abierto: los widgets a la izquierda y el estudio a la derecha.
            (e.inicio == "widgets" || e.editandoWidgets) && e.panel == Panel.ESTUDIO && !esc.angosta ->
                Lienzo(e.oscuro, Modifier.fillMaxWidth(0.5f).fillMaxHeight(), e.tamTexto) { PantallaInicio(e) }
            else -> Box(Modifier.fillMaxSize().difuminar(e)) {
                when {
                    // Origami: detrás de la ventana se ve el Inicio de Origami (desenfocado), no la colección de antes.
                    cl.nikalbazu.diptico.estado.origamiUI() && !e.editandoWidgets -> OrigamiUnica(e, deFondo = true)
                    e.inicio == "widgets" || e.editandoWidgets -> PantallaInicio(e)
                    e.enSistemas -> CarpetasUnicaCV(e)
                    else -> ColeccionUnica(e)
                }
            }
        }
        Paneles(e, conAyuda = true)
    }
}

/** Con una pantalla, el inicio y la biblioteca llevan su propia cabecera: la barra vieja de la hora no se dibuja encima. */
fun disenoUnicoNuevo(e: Estado): Boolean = e.configurado && (e.inicio != "widgets" || e.partidaEnPausa)
