package cl.nikalbazu.diptico.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*

/*
 * Inicio en una pantalla (idea A del boceto) y modo sala para la tele. Regla: nada encima de nada. Cada parte
 * tiene su franja y entre todas llenan la pantalla de borde a borde. Solo DIPPO flota, porque se mueve con el dedo.
 */

private val Chip = Color(0xFF171B34)

/** Frase de DIPPO cuando no está diciendo otra cosa: tu próximo paso o una invitación a seguir. */
private fun fraseDippo(e: Estado): String {
    val j = e.seleccionado ?: return "Elige un juego y te cuento algo de él."
    val paso = e.datos[j.clave]?.paso.orEmpty()
    return when {
        paso.isNotBlank() -> "Tu próximo paso en ${j.titulo}: $paso"
        (e.datos[j.clave]?.tiempo ?: 0L).toLong() > 0L -> "¿Seguimos con ${j.titulo}?"
        else -> "¿Probamos ${j.titulo}? Aprieta A y lo abro."
    }
}

