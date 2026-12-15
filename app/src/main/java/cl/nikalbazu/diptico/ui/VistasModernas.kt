@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*

@Composable
internal fun PortadaCarpeta(
    e: Estado, id: String, modifier: Modifier, maxLado: Int = 512,
    memoriaGrafica: Boolean = true,
) = PortadaCarpetaRuta(e.consolasPropias[id]?.portadaCarpeta, id, modifier, maxLado, memoriaGrafica, carpetasOscuras(e.extra.carpetasTono), e.extra.carpetasTono == "vidrio")

/** La portada de una carpeta a partir de su ruta (sin Estado: se salta si nada cambió). */
@Composable
internal fun PortadaCarpetaRuta(ruta: String?, id: String, modifier: Modifier, maxLado: Int = 512, memoriaGrafica: Boolean = true, oscuro: Boolean = false, vidrio: Boolean = false, escala: ContentScale = ContentScale.Crop) {
    if (ruta == null) {
        ArteCarpeta(Consolas.porId(id), modifier, oscuro, vidrio)
        return
    }
    val portada = key(ruta) { rememberImagen(android.net.Uri.parse(ruta), maxLado, memoriaGrafica) }
    if (portada == null) ArteCarpeta(Consolas.porId(id), modifier, oscuro, vidrio)
    else Image(portada, contentDescription = null, modifier = modifier, contentScale = escala, filterQuality = androidx.compose.ui.graphics.FilterQuality.High)
}

