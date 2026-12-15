package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import cl.nikalbazu.diptico.data.Consolas
import kotlin.math.pow

/*
 * Intro de Colección viva (boceto 13a, unos 4 segundos):
 *  1. una línea de luz se enciende en la bisagra, como una consola que se abre;
 *  2. las dos pantallas se prenden y abajo entran tus consolas desde los lados;
 *  3. arriba caen las cajas y el logo se arma con sus dos mitades (un díptico);
 *  4. DIPPO se asoma detrás del logo y saluda;
 *  5. todo se funde hacia tu colección. Cualquier botón o toque la salta.
 * Las dos pantallas comparten el mismo reloj, así que van sincronizadas.
 */

private val Noche = Color(0xFF030308)
private fun tramo(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun suave(x: Float) = 1f - (1f - x).pow(3)
private fun rebote(x: Float): Float {
    val c1 = 1.70158f; val c3 = c1 + 1f
    return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
}

/** El cielo que se prende: un violeta que sale desde la bisagra. */
@Composable
private fun BoxScope.Cielo(t: Float, desdeAbajo: Boolean) {
    val a = suave(tramo(t, 0.08f, 0.30f))
    val c = listOf(Color(0xFF3A2A8A), Color(0xFF120D2E), Noche)
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = a }.background(Brush.verticalGradient(if (desdeAbajo) c.reversed() else c)))
}
