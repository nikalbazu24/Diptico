package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.estado.Fiesta
import cl.nikalbazu.diptico.estado.OrigamiFechas
import kotlin.math.sin
import kotlin.random.Random

/*
 * Las fechas especiales en Origami: papel picado que cae con la forma de cada fiesta y una cinta de papel con su saludo.
 * Las formas se dibujan en un cuadro de 36 (como los íconos de Origami) y se rellenan con los tres colores de la fiesta.
 */

private val FORMAS_FIESTA = mapOf(
    "estrella" to "M18 3l4.3 9 9.7 1.3-7 6.8 1.7 9.6L18 25.1l-8.7 4.6 1.7-9.6-7-6.8 9.7-1.3z",
    "corazon" to "M18 31S5 23 5 14a7 7 0 0 1 13-4 7 7 0 0 1 13 4c0 9-13 17-13 17z",
    "hoja" to "M6 30C6 14 16 6 30 6c0 14-8 24-24 24z",
    "petalo" to "M18 4c6 6 6 20 0 28-6-8-6-22 0-28z",
    "murcielago" to "M2 14c4 0 6 3 7 6 1-3 3-4 5-4l2-4 2 3 2-3 2 4c2 0 4 1 5 4 1-3 3-6 7-6-3 3-3 9-6 12-2-2-5-2-7 0l-3 3-3-3c-2-2-5-2-7 0-3-3-3-9-6-12z",
    "muerdago" to "M4 18c4-2 6-6 6-10 3 2 6 2 8 0 0 4 2 8 6 10-4 2-6 6-6 10-3-2-6-2-8 0 0-4-2-8-6-10z",
    "farol" to "M14 4h8v3h3c2 6 2 16 0 22h-3v3h-8v-3h-3c-2-6-2-16 0-22h3z",
    "burbuja" to "M18 4a14 14 0 1 0 0 28 14 14 0 0 0 0-28z",
    "chupalla" to "M3 24c0-3 7-5 15-5s15 2 15 5-7 4-15 4-15-1-15-4zM11 21c0-8 3-13 7-13s7 5 7 13z",
    "volantin" to "M18 3 30 15 18 33 6 15z",
    "confeti" to "M8 12h20v10H8z",
    "triangulo" to "M18 6 31 29H5z",
)

/** Qué formas caen en cada decoración del calendario de Díptico. */
private fun formasDe(decor: String): List<String> = when (decor) {
    "chupallas", "volantines" -> listOf("chupalla", "volantin", "volantin", "confeti")
    "muerdago" -> listOf("muerdago", "estrella", "confeti")
    "murcielagos" -> listOf("murcielago", "murcielago", "hoja")
    "corazones" -> listOf("corazon", "corazon", "confeti")
    "hojas" -> listOf("hoja", "hoja", "triangulo")
    "petalos" -> listOf("petalo", "petalo", "confeti")
    "faroles" -> listOf("farol", "estrella", "confeti")
    "burbujas" -> listOf("burbuja", "burbuja", "confeti")
    "estrellas", "destellos" -> listOf("estrella", "estrella", "triangulo")
    else -> listOf("confeti", "triangulo", "volantin")
}

private class Pieza(val forma: String, val x: Float, val y: Float, val vel: Float, val tam: Float, val giro: Float, val rot: Float, val fase: Float, val color: Int)

/** Papel picado de la fiesta cayendo despacio sobre el escenario. Con las animaciones apagadas queda quieto. */
@Composable
fun BoxScope.PapelPicadoFiesta(f: Fiesta, cantidad: Int = 24) {
    val mov = LocalMovimiento.current
    val colores = remember(f.id) { OrigamiFechas.colores(f) }
    val piezas = remember(f.id, cantidad) {
        val r = Random(f.id.hashCode())
        val formas = formasDe(f.tema.decor)
        List(cantidad) { k ->
            Pieza(formas[k % formas.size], r.nextFloat(), r.nextFloat(), .025f + r.nextFloat() * .035f, 20f + r.nextFloat() * 26f,
                (r.nextFloat() - .5f) * 50f, r.nextFloat() * 360f, r.nextFloat() * 6.28f, k % 3)
        }
    }
    val t by produceState(0L, mov) {
        if (!mov) return@produceState
        val inicio = withFrameMillis { it }
        while (true) withFrameMillis { value = it - inicio }
    }
    Canvas(Modifier.matchParentSize()) {
        val s = t / 1000f
        val unidad = size.height / 1080f
        piezas.forEach { p ->
            val y = ((p.y + s * p.vel) % 1.12f - .06f) * size.height
            val x = (p.x + sin(s * .7f + p.fase) * .015f) * size.width
            val lado = p.tam * unidad * 1.5f
            val k = lado / 36f
            val c = colores[p.color]
            translate(x - lado / 2, y - lado / 2) {
                rotate(p.rot + s * p.giro, Offset(lado / 2, lado / 2)) {
                    scale(k, k, Offset.Zero) {
                        drawPath(camino(FORMAS_FIESTA.getValue(p.forma)), c.copy(alpha = .9f))
                    }
                }
            }
        }
    }
}

/** La cinta de papel de la fiesta: sus tres colores, el nombre y el saludo. */
@Composable
fun CintaFiesta(f: Fiesta, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val colores = remember(f.id) { OrigamiFechas.colores(f) }
    Row(
        modifier.widthIn(max = esc.d(620))
            .graphicsLayer { shadowElevation = 14f * esc.factor * density; shape = formaHoja(.02f); clip = true }
            .background(OrigamiColor.porcelana).padding(horizontal = esc.d(22), vertical = esc.d(14)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(esc.d(3))) {
            colores.forEach { Box(Modifier.size(esc.d(10), esc.d(14)).background(it)) }
        }
        Column(Modifier.padding(start = esc.d(18))) {
            OT("HOY · ${f.nombre.uppercase()}", 15f, color = Color(0xFF6D6357), fam = "mono", espaciado = 2.5f, traducir = false)
            OTItalica(f.tema.mensaje.ifBlank { f.nombre }, 30f, color = OrigamiColor.tinta, lineas = 2, modifier = Modifier.padding(top = esc.d(4)))
        }
    }
}

/** Todo junto para el escenario del Inicio: el papel picado y la cinta arriba a la derecha. */
@Composable
fun BoxScope.FiestaEnInicio(modifierCinta: Modifier) {
    val f = OrigamiFechas.activa ?: return
    PapelPicadoFiesta(f)
    CintaFiesta(f, modifierCinta)
}
