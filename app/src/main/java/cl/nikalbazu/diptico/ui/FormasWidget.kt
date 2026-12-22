package cl.nikalbazu.diptico.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import cl.nikalbazu.diptico.estado.FormasWidget
import cl.nikalbazu.diptico.estado.Widget
import kotlin.math.min

/**
 * Las geometrías de los widgets: las seis de Rissho, con las mismas proporciones que Rissho (`FormaPieza` en nikalbazu24/Rissho):
 * todas se calculan sobre el lado menor del widget, así se ven iguales en un widget chico o en uno grande.
 */
data class FormaWidget(val forma: String) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = Rect(0f, 0f, w, h)
        val md = min(w, h)
        return when (FormasWidget.normal(forma)) {
            "redonda" -> Outline.Generic(Path().apply { addOval(r) })
            "pildora" -> Outline.Rounded(RoundRect(r, CornerRadius(md / 2f)))
            "gota" -> Outline.Rounded(
                RoundRect(r, CornerRadius(0.62f * w, 0.48f * h), CornerRadius(0.38f * w, 0.58f * h), CornerRadius(0.54f * w, 0.42f * h), CornerRadius(0.46f * w, 0.52f * h)),
            )
            "hoja" -> Outline.Rounded(RoundRect(r, CornerRadius(md * 0.5f), CornerRadius(md * 0.1f), CornerRadius(md * 0.5f), CornerRadius(md * 0.1f)))
            // La D de Bisagra: tres esquinas rectas y una curva grande arriba a la derecha.
            "bisagra" -> Outline.Rounded(RoundRect(r, CornerRadius(md * 0.03f), CornerRadius(md * 0.5f), CornerRadius(md * 0.03f), CornerRadius(md * 0.03f)))
            "recta" -> Outline.Rounded(RoundRect(r, CornerRadius(md * 0.07f)))
            else -> Outline.Rounded(RoundRect(r, CornerRadius(md * 0.24f)))
        }
    }
}

/** La forma de un widget (o la Redondeada si no hay widget a mano). */
fun formaDe(w: Widget?): Shape = FormaWidget(w?.forma ?: FormasWidget.POR_DEFECTO)

/**
 * Anillo de foco o de selección dibujado POR DENTRO del widget, siguiendo su forma: no se sale del borde, así no
 * tapa a los widgets vecinos (pedido de Nicolás, 20 dic 2026).
 */
fun Modifier.anilloInterior(forma: Shape, grosor: Dp, color: Color): Modifier = drawWithContent {
    drawContent()
    val s = grosor.toPx()
    if (size.width <= s * 2 || size.height <= s * 2) return@drawWithContent
    translate(s / 2, s / 2) {
        drawOutline(forma.createOutline(Size(size.width - s, size.height - s), layoutDirection, this), color, style = Stroke(s))
    }
    val halo = s * 0.8f
    translate(s + halo / 2, s + halo / 2) {
        drawOutline(
            forma.createOutline(Size(size.width - 2 * s - halo, size.height - 2 * s - halo), layoutDirection, this),
            color.copy(alpha = 0.3f), style = Stroke(halo),
        )
    }
}

/** Cuánto correr el contenido hacia adentro en cada forma (horizontal, vertical), para que no lo corten sus curvas. */
fun margenForma(forma: String?, ancho: Dp, alto: Dp): Pair<Dp, Dp> {
    val md = if (ancho < alto) ancho else alto
    return when (FormasWidget.normal(forma)) {
        "redonda" -> ancho * 0.146f to alto * 0.146f
        "gota" -> ancho * 0.12f to alto * 0.12f
        "pildora" -> if (ancho >= alto) md * 0.16f to Dp(0f) else Dp(0f) to md * 0.16f
        "hoja" -> md * 0.07f to md * 0.07f
        else -> Dp(0f) to Dp(0f)
    }
}
