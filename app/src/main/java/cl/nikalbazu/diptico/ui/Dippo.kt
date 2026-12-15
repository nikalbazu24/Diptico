package cl.nikalbazu.diptico.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Las caras de DIPPO: sus ojos son luz dentro del visor. */
enum class CaraDippo { NORMAL, FELIZ, PENSANDO, CELEBRANDO, SORPRENDIDO, PREOCUPADO, DURMIENDO }

/** Los colores de DIPPO: el papel, sus brillos, la luz de fiesta, los ojos, la boca y el reverso de los pliegues. */
data class ColoresDippo(val cuerpo: Color, val brillo: Color, val luz: Color, val ojos: Color, val boca: Color, val reverso: Color = Color(0xFFE5393F))

val DippoDia = ColoresDippo(Color(0xFFFF9A6B), Color(0xFFFFD2A8), Color(0xFFFFE08A), Color(0xFF1B1A20), Color(0xFF1B1A20), Color(0xFFE5393F))
val DippoNoche = ColoresDippo(Color(0xFF7AA8FF), Color(0xFFCFE6FF), Color(0xFFCFE6FF), Color(0xFF0F1630), Color(0xFF0F1630), Color(0xFF2F4FA8))

/** Los colores de ahora según Estudio › Look de DIPPO ([pref] queda por compatibilidad con el ajuste de antes). */
fun coloresDippoAhora(@Suppress("UNUSED_PARAMETER") pref: String = "hora"): ColoresDippo {
    val (p, r, o) = cl.nikalbazu.diptico.estado.DippoEstilo.coloresAhora()
    val papel = Color(p)
    return ColoresDippo(papel, lerp(papel, Color.White, .3f), lerp(Color(r), Color.White, .45f), Color(o), Color(o), Color(r))
}

private fun mezclar(c: Color, k: Float): Color = if (k >= 0f) lerp(c, Color.White, k) else lerp(c, Color.Black, -k)

/**
 * DIPPO, el pulpito de PAPEL (3.0.5): cabeza facetada en cuatro caras con sus pliegues, un rombo del reverso en la punta,
 * cara dibujada en el papel y cinco tentáculos en acordeón que muestran el reverso de color. Se dibuja en la misma grilla
 * de 24×24 unidades de siempre ([k] = tamaño de una unidad), así sirve en todos los lugares donde aparece.
 * [saludo] (0..1) levanta el tentáculo derecho; [ola] (-1..1) mece los tentáculos.
 */
fun DrawScope.dibujarDippo(
    k: Float, col: ColoresDippo, cara: CaraDippo = CaraDippo.NORMAL,
    parpadeo: Float = 1f, mirar: Float = 0f, luces: Float = 1f, saludo: Float = 0f, ola: Float = 0f,
    accesorio: String = cl.nikalbazu.diptico.estado.DippoEstilo.accesorioAhora(),
    caraBase: String = cl.nikalbazu.diptico.estado.DippoEstilo.cara,
) {
    // El boceto aprobado mide 240 × 250: se lleva a la grilla de 24 unidades, centrado.
    val q = k * 0.092f
    val ox = k * 0.96f + mirar.coerceIn(-1f, 1f) * 0.2f * k
    fun p(x: Float, y: Float) = Offset(ox + x * q, y * q)
    fun poli(c: Color, vararg pts: Float, borde: Boolean = false) {
        val path = Path().apply { moveTo(p(pts[0], pts[1]).x, p(pts[0], pts[1]).y); var i = 2; while (i < pts.size) { lineTo(p(pts[i], pts[i + 1]).x, p(pts[i], pts[i + 1]).y); i += 2 }; close() }
        drawPath(path, c)
        if (borde) drawPath(path, c, style = Stroke(6f * q, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
    val papel = col.cuerpo
    val rev = col.reverso
    // Sombra en el suelo.
    drawOval(Color.Black.copy(alpha = .22f), p(50f, 232f), androidx.compose.ui.geometry.Size(140f * q, 14f * q))
    // Tentáculos en acordeón: tiras que alternan papel y reverso, cada vez más angostas.
    fun tentaculo(x0: Float, dx: Float, lado: Float, giro: Float) {
        val pivote = p(x0, 150f)
        rotate(giro, pivote) {
            var x = x0; var y = 150f; var w = 17f
            for (n in 0 until 6) {
                val nx = x + dx * (n + 1) * .55f + kotlin.math.sin(n * .9f) * lado * 2f
                val ny = y + 12f
                val nw = w * .8f
                poli(if (n % 2 == 1) rev else mezclar(papel, if (n % 4 == 0) 0f else -.08f), x - w / 2, y, x + w / 2, y, nx + nw / 2, ny, nx - nw / 2, ny)
                x = nx; y = ny; w = nw
            }
            val punta = p(x, y + 2f)
            drawCircle(rev, (w * .5f + 1f) * q, punta)
            if (luces > 0f && cara == CaraDippo.CELEBRANDO) drawCircle(col.luz.copy(alpha = .5f * luces), (w * .5f + 4f) * q, punta)
        }
    }
    val olas = listOf(1f, -1f, 1f, -1f)
    listOf(Triple(78f, -7.2f, -1f), Triple(100f, -3f, -1f), Triple(120f, 0f, 1f), Triple(140f, 3f, 1f)).forEachIndexed { i, (x, dx, lado) ->
        tentaculo(x, dx, lado, ola * 5f * olas[i])
    }
    tentaculo(160f, 9f, 1f, -35f * saludo - ola * 4f)
    // Cabeza facetada (cuatro caras de papel con la luz arriba a la izquierda).
    poli(mezclar(papel, .28f), 120f, 34f, 56f, 108f, 120f, 96f, borde = true)
    poli(mezclar(papel, -.16f), 120f, 34f, 184f, 108f, 120f, 96f, borde = true)
    poli(papel, 56f, 108f, 68f, 152f, 120f, 162f, 120f, 96f, borde = true)
    poli(mezclar(papel, -.28f), 184f, 108f, 172f, 152f, 120f, 162f, 120f, 96f, borde = true)
    drawLine(mezclar(papel, -.35f).copy(alpha = .5f), p(120f, 34f), p(120f, 162f), 1.5f * q)
    drawLine(Color.White.copy(alpha = .35f), p(120f, 34f), p(56f, 108f), 1.5f * q)
    drawLine(Color.White.copy(alpha = .35f), p(120f, 34f), p(184f, 108f), 1.5f * q)
    poli(rev, 120f, 34f, 108f, 50f, 120f, 58f, 132f, 50f)
    // La cara, en el papel.
    val o = col.ojos
    val y = 122f
    val trazo = Stroke(6f * q, cap = StrokeCap.Round)
    fun ojoAbierto(x: Float, alto: Float = 11f) {
        val a = alto * parpadeo.coerceIn(.12f, 1f)
        drawOval(o, p(x - 8f, y - a), androidx.compose.ui.geometry.Size(16f * q, 2f * a * q))
        if (parpadeo > .5f) drawCircle(if (o.luminance() > .6f) Color(0xFF1B1A20) else Color.White, 3f * q, p(x + 3f, y - 4f))
    }
    fun arco(x: Float, arriba: Boolean, c: Color = o) {
        drawPath(Path().apply { moveTo(p(x - 10f, y + 3f).x, p(x - 10f, y + 3f).y); quadraticBezierTo(p(x, if (arriba) y - 11f else y + 9f).x, p(x, if (arriba) y - 11f else y + 9f).y, p(x + 10f, y + 3f).x, p(x + 10f, y + 3f).y) }, c, style = trazo)
    }
    val efectiva = when {
        cara != CaraDippo.NORMAL -> cara.name
        caraBase == "feliz" -> "FELIZ"
        caraBase == "guino" -> "GUINO"
        caraBase == "sorpresa" -> "SORPRENDIDO"
        else -> "NORMAL"
    }
    when (efectiva) {
        "FELIZ" -> { arco(96f, true); arco(144f, true) }
        "CELEBRANDO" -> { arco(96f, true, col.luz); arco(144f, true, col.luz) }
        "GUINO" -> { ojoAbierto(96f); drawLine(o, p(134f, y), p(154f, y), 6f * q, StrokeCap.Round) }
        "SORPRENDIDO" -> listOf(96f, 144f).forEach { x ->
            drawCircle(o, 11f * q, p(x, y)); drawCircle(if (o.luminance() > .6f) Color(0xFF1B1A20) else Color.White, 3.5f * q, p(x + 4f, y - 4f))
        }
        "PENSANDO" -> { drawLine(o, p(86f, y), p(106f, y), 6f * q, StrokeCap.Round); ojoAbierto(144f) }
        "PREOCUPADO" -> listOf(96f to 1f, 144f to -1f).forEach { (x, sgn) ->
            ojoAbierto(x, 9f)
            drawLine(o, p(x - 10f * sgn, y - 20f), p(x + 6f * sgn, y - 15f), 4f * q, StrokeCap.Round)
        }
        "DURMIENDO" -> { arco(96f, false); arco(144f, false) }
        else -> { ojoAbierto(96f); ojoAbierto(144f) }
    }
    if (efectiva != "DURMIENDO") {
        val boca = if (efectiva == "PREOCUPADO") 136f else if (efectiva == "SORPRENDIDO") 150f else 147f
        drawPath(Path().apply { moveTo(p(112f, 141f).x, p(112f, 141f).y); quadraticBezierTo(p(120f, boca).x, p(120f, boca).y, p(128f, 141f).x, p(128f, 141f).y) },
            col.boca, style = Stroke(4f * q, cap = StrokeCap.Round))
    }
    drawCircle(Color(0xFFFF6F6F).copy(alpha = .45f), 7f * q, p(78f, 140f))
    drawCircle(Color(0xFFFF6F6F).copy(alpha = .45f), 7f * q, p(162f, 140f))
    // Accesorio.
    when (accesorio) {
        "bufanda" -> {
            poli(rev, 66f, 146f, 120f, 166f, 174f, 146f, 172f, 158f, 120f, 178f, 68f, 158f)
            poli(mezclar(rev, -.15f), 150f, 156f, 160f, 186f, 146f, 188f, 140f, 160f)
        }
        "gorro" -> {
            poli(Color(0xFFD7263D), 76f, 74f, 112f, 20f, 150f, 22f, 180f, 40f, 160f, 70f)
            drawRoundRect(Color.White, p(66f, 66f), androidx.compose.ui.geometry.Size(112f * q, 16f * q), androidx.compose.ui.geometry.CornerRadius(8f * q))
            drawCircle(Color.White, 11f * q, p(182f, 40f))
        }
        "fiesta" -> {
            poli(rev, 100f, 52f, 124f, -6f, 146f, 50f)
            drawLine(Color.White, p(106f, 38f), p(140f, 34f), 5f * q); drawLine(Color.White, p(112f, 22f), p(134f, 20f), 5f * q)
            drawCircle(Color(0xFFF3C94B), 7f * q, p(124f, -6f))
        }
        "lentes" -> {
            val l = Stroke(5f * q)
            drawCircle(Color(0xFF16181A), 17f * q, p(96f, 122f), style = l); drawCircle(Color(0xFF16181A), 17f * q, p(144f, 122f), style = l)
            drawLine(Color(0xFF16181A), p(113f, 120f), p(127f, 120f), 5f * q)
        }
        "audifonos" -> {
            drawArc(Color(0xFF16181A), 180f, 180f, false, p(54f, 30f), androidx.compose.ui.geometry.Size(132f * q, 176f * q), style = Stroke(9f * q))
            drawRoundRect(rev, p(44f, 104f), androidx.compose.ui.geometry.Size(22f * q, 38f * q), androidx.compose.ui.geometry.CornerRadius(9f * q))
            drawRoundRect(rev, p(174f, 104f), androidx.compose.ui.geometry.Size(22f * q, 38f * q), androidx.compose.ui.geometry.CornerRadius(9f * q))
        }
        "corona" -> poli(Color(0xFFF3C94B), 84f, 64f, 90f, 30f, 106f, 50f, 120f, 22f, 134f, 50f, 150f, 30f, 156f, 64f)
    }
}
