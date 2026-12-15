package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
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
    // 3.0.6: va al lado del logo de Origami, en una sola cinta compacta.
    Row(
        modifier.height(esc.d(64)).widthIn(max = esc.d(640))
            .graphicsLayer { shadowElevation = 12f * esc.factor * density; shape = formaHoja(.02f); clip = true }
            .background(OrigamiColor.porcelana).padding(horizontal = esc.d(18)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(esc.d(2))) {
            colores.forEach { Box(Modifier.size(esc.d(8), esc.d(12)).background(it)) }
        }
        Column(Modifier.padding(start = esc.d(14))) {
            OT("HOY · ${f.nombre.uppercase()}", 12f, color = Color(0xFF6D6357), fam = "mono", espaciado = 2.2f, traducir = false)
            OTItalica(f.tema.mensaje.ifBlank { f.nombre }, 23f, color = OrigamiColor.tinta, lineas = 1)
        }
    }
}

/** Todo junto para el escenario del Inicio: las partículas propias de la fiesta y la cinta arriba a la derecha. */
@Composable
fun BoxScope.FiestaEnInicio(modifierCinta: Modifier) {
    val f = OrigamiFechas.activa ?: return
    val efecto = efectoDe(f)
    if (efecto == "confeti") PapelPicadoFiesta(f) else ParticulasFiesta(f, efecto)
    CintaFiesta(f, modifierCinta)
}

/**
 * El efecto propio de cada fecha (3.0.5): nieve en Navidad, fuegos artificiales en Año Nuevo, volantines en Fiestas
 * Patrias, murciélagos en Halloween, corazones en San Valentín, globos en el Día del Niño, faroles, burbujas, pétalos,
 * hojas o estrellas en las demás, y papel picado en las de confeti.
 */
fun efectoDe(f: Fiesta): String = when (f.id) {
    "navidad", "janucá" -> "nieve"
    "anionuevo", "independencia" -> "fuegos"
    "fiestaspatrias" -> "volantines"
    "halloween" -> "murcielagos"
    "sanvalentin" -> "corazones"
    "nino" -> "globos"
    else -> when (f.tema.decor) {
        "fuegos" -> "fuegos"
        "nieve", "muerdago" -> "nieve"
        "chupallas", "volantines" -> "volantines"
        "murcielagos" -> "murcielagos"
        "corazones" -> "corazones"
        "burbujas" -> "burbujas"
        "faroles" -> "faroles"
        "petalos" -> "petalos"
        "hojas" -> "hojas"
        "estrellas", "destellos" -> "estrellas"
        else -> "confeti"
    }
}

private class ParticulaO(val x: Float, val y: Float, val vel: Float, val tam: Float, val fase: Float, val giro: Float, val color: Int)

@Composable
fun BoxScope.ParticulasFiesta(f: Fiesta, efecto: String = efectoDe(f)) {
    val mov = LocalMovimiento.current
    val colores = remember(f.id) { OrigamiFechas.colores(f) }
    val cuantas = when (efecto) { "nieve" -> 38; "estrellas" -> 70; "fuegos" -> 5; "volantines" -> 6; "murcielagos" -> 9; "globos" -> 14; "faroles" -> 16; else -> 30 }
    val ps = remember(f.id, efecto) {
        val r = Random(f.id.hashCode() xor efecto.hashCode())
        List(cuantas) { k -> ParticulaO(r.nextFloat(), r.nextFloat(), .02f + r.nextFloat() * .05f, r.nextFloat(), r.nextFloat() * 6.28f, (r.nextFloat() - .5f) * 90f, k % 3) }
    }
    val formas = remember { FORMAS_FIESTA.mapValues { camino(it.value) } }
    val t by produceState(0L, mov) {
        if (!mov) return@produceState
        val inicio = withFrameMillis { it }
        while (true) withFrameMillis { value = it - inicio }
    }
    Canvas(Modifier.matchParentSize()) {
        val s = t / 1000f
        val u = size.height / 1080f
        val W = size.width; val H = size.height
        fun forma(nombre: String, cx: Float, cy: Float, lado: Float, rot: Float, c: Color) {
            val k = lado / 36f
            translate(cx - lado / 2, cy - lado / 2) { rotate(rot, Offset(lado / 2, lado / 2)) { scale(k, k, Offset.Zero) { drawPath(formas.getValue(nombre), c) } } }
        }
        when (efecto) {
            "nieve" -> ps.forEachIndexed { i, p ->
                // Nieve suave (3.0.6): pocos copos, chicos y lentos, para que no estorbe.
                val r = (1.6f + p.tam * 3.2f) * u
                val y = ((p.y + s * (p.vel * .35f + .012f)) % 1.08f - .04f) * H
                val x = (p.x + sin(s * .6f + p.fase) * .01f) * W
                drawCircle(Color.White.copy(alpha = .14f), r * 2f, Offset(x, y))
                drawCircle(Color.White.copy(alpha = .7f), r, Offset(x, y))
                if (i % 13 == 0) forma("muerdago", x, y, r * 7f, s * p.giro * .5f, colores[1].copy(alpha = .7f))
            }
            "petalos", "hojas" -> ps.forEach { p ->
                val y = ((p.y + s * p.vel) % 1.1f - .05f) * H
                val x = (p.x + sin(s * 1.1f + p.fase) * .03f) * W
                forma(if (efecto == "petalos") "petalo" else "hoja", x, y, (22f + p.tam * 26f) * u, p.fase * 57f + s * p.giro, colores[p.color].copy(alpha = .85f))
            }
            "corazones", "burbujas", "globos", "faroles" -> ps.forEach { p ->
                val vel = if (efecto == "faroles") p.vel * .5f else p.vel
                val y = (1.08f - (p.y + s * vel) % 1.2f) * H
                val x = (p.x + sin(s * .9f + p.fase) * .02f) * W
                val lado = (if (efecto == "globos") 50f else 26f) * u + p.tam * 26f * u
                val c = colores[p.color]
                when (efecto) {
                    "corazones" -> forma("corazon", x, y, lado, sin(s + p.fase) * 12f, c.copy(alpha = .9f))
                    "burbujas" -> {
                        drawCircle(Color.White.copy(alpha = .5f), lado / 2, Offset(x, y), style = Stroke(2.2f * u))
                        drawCircle(Color.White.copy(alpha = .65f), lado * .1f, Offset(x - lado * .18f, y - lado * .18f))
                    }
                    "globos" -> {
                        val cuerda = Path().apply { moveTo(x, y + lado * .6f); quadraticBezierTo(x + 10f * u * sin(s * 2 + p.fase), y + lado * 1.2f, x, y + lado * 1.8f) }
                        drawPath(cuerda, Color.White.copy(alpha = .55f), style = Stroke(1.6f * u))
                        drawOval(c, Offset(x - lado * .42f, y - lado * .55f), Size(lado * .84f, lado * 1.1f))
                        drawOval(Color.White.copy(alpha = .35f), Offset(x - lado * .26f, y - lado * .4f), Size(lado * .2f, lado * .3f))
                    }
                    else -> {
                        drawCircle(colores[2].copy(alpha = .22f + .1f * sin(s * 3 + p.fase)), lado * .9f, Offset(x, y))
                        forma("farol", x, y, lado, sin(s + p.fase) * 6f, c)
                    }
                }
            }
            "murcielagos" -> ps.forEachIndexed { i, p ->
                val x = ((p.x + s * (p.vel + .03f)) % 1.25f - .12f) * W
                val y = (p.y * .55f + .05f + sin(s * 2f + p.fase) * .03f) * H
                val lado = (34f + p.tam * 30f) * u
                val aleteo = .45f + .55f * kotlin.math.abs(sin(s * 9f + p.fase))
                translate(x, y) { scale(1f, aleteo, Offset.Zero) { forma("murcielago", 0f, 0f, lado, 0f, Color(0xFF15121D).copy(alpha = .92f)) } }
                if (i % 3 == 0) forma("hoja", (p.x * W + s * 30f * u) % W, ((p.y + s * .05f) % 1f) * H, 26f * u, s * 40f, colores[0].copy(alpha = .8f))
            }
            "volantines" -> ps.forEachIndexed { i, p ->
                val bx = (.12f + i * .15f + p.x * .05f) * W
                val by = (.14f + p.y * .32f) * H
                val x = bx + sin(s * .9f + p.fase) * 26f * u
                val y = by + cos(s * 1.2f + p.fase) * 14f * u
                val lado = (52f + p.tam * 30f) * u
                val hilo = Path().apply { moveTo(x, y + lado * .45f); quadraticBezierTo(x + 60f * u, y + H * .3f, bx - 40f * u, H) }
                drawPath(hilo, Color.White.copy(alpha = .45f), style = Stroke(1.4f * u))
                forma("volantin", x, y, lado, sin(s * 1.3f + p.fase) * 14f, colores[p.color])
                // La cola de papel.
                for (k in 1..4) drawCircle(colores[(p.color + k) % 3], 4f * u, Offset(x + sin(s * 3f + k) * 8f * u, y + lado * .5f + k * 12f * u))
            }
            "estrellas" -> {
                ps.forEach { p ->
                    val a = .3f + .7f * ((sin(s * (1.5f + p.tam * 2f) + p.fase) + 1f) / 2f)
                    val c = Offset(p.x * W, p.y * .7f * H)
                    val r = (2f + p.tam * 4f) * u
                    drawCircle(colores[p.color].copy(alpha = a * .3f), r * 3f, c)
                    drawCircle(Color.White.copy(alpha = a), r, c)
                }
                // Una estrella fugaz cada 5 segundos.
                val ciclo = floor(s / 5f); val l = s / 5f - ciclo
                if (l < .35f) {
                    val r = Random(ciclo.toInt())
                    val x0 = (.2f + r.nextFloat() * .6f) * W; val y0 = r.nextFloat() * .3f * H
                    val k = l / .35f
                    val cabeza = Offset(x0 + k * 420f * u, y0 + k * 160f * u)
                    drawLine(Color.White.copy(alpha = (1f - k) * .9f), Offset(cabeza.x - 120f * u, cabeza.y - 46f * u), cabeza, 3f * u, StrokeCap.Round)
                }
            }
            "fuegos" -> fuegos(s, u, colores)
        }
    }
}

/** Fuegos artificiales: cada cohete sube, revienta en chispas de colores que caen con la gravedad y se apagan. */
private fun DrawScope.fuegos(s: Float, u: Float, colores: List<Color>) {
    val periodo = 2.6f
    for (slot in 0 until 4) {
        val tt = s + slot * periodo / 4f
        val ciclo = floor(tt / periodo).toInt()
        val l = tt / periodo - ciclo
        val r = Random(ciclo * 31 + slot * 7)
        val cx = (.12f + r.nextFloat() * .76f) * size.width
        val cy = (.12f + r.nextFloat() * .32f) * size.height
        val c = colores[r.nextInt(3)]
        val c2 = listOf(Color(0xFFFFF3C4), colores[(colores.indexOf(c) + 1) % 3])[r.nextInt(2)]
        if (l < .22f) {
            // El cohete subiendo.
            val k = l / .22f
            val y = size.height - (size.height - cy) * k
            drawLine(c2.copy(alpha = .8f), Offset(cx, y + 40f * u), Offset(cx, y), 3f * u, StrokeCap.Round)
            continue
        }
        val k = (l - .22f) / .78f
        val n = 46
        val alcance = (150f + r.nextFloat() * 90f) * u
        for (i in 0 until n) {
            val ang = i / n.toFloat() * 2f * PI.toFloat() + r.nextFloat() * .05f
            val d = alcance * (1f - (1f - k) * (1f - k))
            val x = cx + cos(ang) * d
            val y = cy + sin(ang) * d + 120f * u * k * k
            val a = (1f - k).coerceIn(0f, 1f)
            drawCircle((if (i % 2 == 0) c else c2).copy(alpha = a), 3.2f * u * (1f - k * .5f), Offset(x, y))
            if (k < .5f) drawCircle(Color.White.copy(alpha = a * .5f), 1.6f * u, Offset(x, y))
        }
    }
}
