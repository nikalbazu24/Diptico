package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import kotlinx.coroutines.delay

/** Un único propietario por pantalla: los paneles y sus transiciones quedan debajo. */
internal val LocalBarraSistema = staticCompositionLocalOf { false }
/** Colores de los íconos de la barra: cada uno con el suyo (batería, avisos, wifi, hora). */
internal data class ColoresBarra(val bateria: (Int, Boolean) -> Color, val avisos: Color, val wifi: Color, val hora: Color)

@Composable
internal fun coloresBarra(estilo: String): ColoresBarra {
    val p = LocalPaleta.current
    fun nivel(alto: Color, medio: Color, bajo: Color, carga: Color) = { n: Int, c: Boolean ->
        when { c -> carga; n in 0..15 -> bajo; n in 16..40 -> medio; else -> alto }
    }
    return when (estilo) {
        "tema" -> ColoresBarra({ n, c -> if (c) Sol else if (n in 0..15) Coral else p.tinta }, p.tenue, p.tenue, p.tinta)
        "pastel" -> ColoresBarra(nivel(Color(0xFF9EE6B8), Color(0xFFFFD99A), Color(0xFFFFA8A8), Color(0xFFB8F0FF)),
            Color(0xFFFFB3C7), Color(0xFFA9D4FF), p.tinta)
        "neon" -> ColoresBarra(nivel(Color(0xFF39FF88), Color(0xFFFFE53B), Color(0xFFFF3B6B), Color(0xFF3BF5FF)),
            Color(0xFFFF4FD8), Color(0xFF4FB8FF), Color(0xFFE9FFFE))
        else -> ColoresBarra(nivel(Color(0xFF4ADE80), Color(0xFFFBBF24), Color(0xFFF87171), Color(0xFF38BDF8)),
            Color(0xFFFF7A9C), Color(0xFF60A5FA), p.tinta)
    }
}

/** ¿Hay red, y es wifi? Se revisa cada 20 s (no pide permisos nuevos). */
private fun red(ctx: Context): Int {
    val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return 0
    val cap = runCatching { cm.getNetworkCapabilities(cm.activeNetwork) }.getOrNull() ?: return 0
    return when {
        cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> 2
        cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> 1
        else -> 0
    }
}
