package cl.nikalbazu.diptico.ui

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.Marco
import cl.nikalbazu.diptico.estado.Marcos

/**
 * La imagen de un juego enmarcada en un formato (3.0.5): la imagen elegida, corrida, acercada, girada y con su brillo, sobre
 * lo que sobra (desenfocado, negro o papel). El logo va sin fondo y entero. Con zoom 1 la imagen llena el marco.
 */
@Composable
fun ImagenMarco(j: Juego, formato: String, modifier: Modifier = Modifier, maxLado: Int = 1280, marco: Marco? = Marcos.de(j.clave, formato)) {
    val f = Marcos.formato(formato)
    val m = marco ?: Marco()
    val uri = Marcos.uri(j, f, m)
    val img = rememberImagen(uri, maxLado)
    Box(modifier.clipToBounds()) {
        if (!f.transparente) when (m.relleno) {
            "negro" -> Box(Modifier.fillMaxSize().background(Color.Black))
            "papel" -> Box(Modifier.fillMaxSize().background(Color(0xFFE3D6C3)))
            else -> FondoDesenfocado(uri)
        }
        // Sin imagen (el juego todavía no tiene): su paisaje de papel con la grulla, o el nombre en el logo.
        if (uri == null) {
            if (f.transparente) Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                OTItalica(j.titulo.uppercase(), 34f, lineas = 2, centrado = true)
            } else {
                val p = paletaDe(colorJuego(j))
                PaisajeOrigami(p, j.clave.hashCode(), Modifier.fillMaxSize())
                GrullaOrigami(p.grulla, Modifier.fillMaxSize().graphicsLayer { scaleX = .6f; scaleY = .6f })
            }
        }
        if (img != null) Image(
            img, j.titulo,
            contentScale = if (f.transparente) ContentScale.Fit else ContentScale.Crop,
            filterQuality = FilterQuality.High,
            colorFilter = if (m.brillo != 1f) ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(m.brillo, m.brillo, m.brillo, 1f) }) else null,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = m.zoom * if (m.espejo) -1f else 1f
                scaleY = m.zoom
                rotationZ = m.giro
                translationX = m.x * size.width
                translationY = m.y * size.width
            },
        )
    }
}

/**
 * Fondo desenfocado de verdad (Android 12+): la imagen chica, suavizada y difuminada, nunca estirada a cuadritos.
 * En Android 10 y 11 se usa la imagen chica con filtro suave y un velo, que se ve parecido sin pixelarse.
 */
@Composable
fun FondoDesenfocado(uri: android.net.Uri?, modifier: Modifier = Modifier, oscurecer: Float = .35f) {
    val chica = rememberImagen(uri, if (Build.VERSION.SDK_INT >= 31) 320 else 96)
    Box(modifier.fillMaxSize().clipToBounds()) {
        if (chica != null) Image(
            chica, null, contentScale = ContentScale.Crop, filterQuality = FilterQuality.High,
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.15f; scaleY = 1.15f }
                .then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(28.dp) else Modifier),
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = oscurecer)))
    }
}
