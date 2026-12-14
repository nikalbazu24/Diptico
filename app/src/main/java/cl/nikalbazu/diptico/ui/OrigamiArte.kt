package cl.nikalbazu.diptico.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * ORIGAMI Art Composer: arma el escenario de cada juego con lo que haya, en niveles.
 *   A · completo: arte + logo + personaje recortado (el personaje todavía no existe en la biblioteca: queda pendiente).
 *   B · enriquecido: arte de fondo (+ logo si hay).
 *   C · estándar: solo la portada (fondo con sus colores y la carátula apoyada).
 *   D · mínimo: nada de imágenes: un paisaje de papel con los colores de la consola y la grulla plegada.
 * Todo se dibuja en el equipo (sin internet ni IA), y lo caro se arma una vez por tamaño (drawWithCache).
 */

/** Los colores de un juego: ambiente (cambia con el juego). Lo estructural de Díptico no cambia. */
data class PaletaOrigami(
    val base: Color, val fondo: Color, val cielo1: Color, val cielo2: Color, val a: Color, val b: Color,
    val acento: Color, val mar1: Color, val mar2: Color, val nube: Color, val grulla: Color, val sombraTitulo: Color,
)

fun paletaDe(base: Color): PaletaOrigami {
    val vivo = if (base.luminance() < .12f) lerp(base, Color.White, .3f) else base
    return PaletaOrigami(
        base = vivo,
        fondo = lerp(vivo, Color(0xFF0D0F10), .82f),
        cielo1 = lerp(vivo, Color(0xFFF4EEDF), .45f),
        cielo2 = lerp(vivo, Color(0xFF0D0F10), .48f),
        a = vivo,
        b = lerp(vivo, Color.White, .4f),
        acento = lerp(lerp(vivo, Color(0xFFF3C94B), .55f), Color.White, .15f),
        mar1 = lerp(vivo, Color(0xFF0D0F10), .35f),
        mar2 = lerp(vivo, Color(0xFF0D0F10), .7f),
        nube = Color(0xFFEFE6D2),
        grulla = lerp(vivo, Color.White, .08f),
        sombraTitulo = lerp(vivo, Color(0xFF0D0F10), .55f),
    )
}

/**
 * El color propio de un juego sin imágenes: el de su consola mezclado con un tono que sale de su nombre, para que cada
 * juego tenga su ambiente (y no todos los de una consola iguales).
 */
fun colorJuego(j: Juego): Color {
    val c = Consolas.porId(j.consolaId)?.color ?: OrigamiColor.petroleo
    val h = ((j.clave.hashCode() and 0x7fffffff) % 360).toFloat()
    return lerp(c, Color.hsv(h, .5f, .62f), .6f)
}

/** La paleta del juego: el color más vivo de su arte o portada (muestra local), o su color propio. Se anima al cambiar. */
@Composable
fun paletaOrigami(j: Juego?): PaletaOrigami {
    val ctx = LocalContext.current
    val consola = j?.let { colorJuego(it) } ?: OrigamiColor.petroleo
    val leido by produceState(0L, j?.clave) {
        value = withContext(Dispatchers.IO) { j?.let { ColorUniverso.leer(ctx, it.arte ?: it.portada) } ?: 0L }
    }
    val base = if (leido != 0L) Color(leido.toInt()) else consola
    val animado by animateColorAsState(base, tween(duracionMovimiento(420)), label = "paleta-origami")
    return remember(animado) { paletaDe(animado) }
}

/** El nivel de composición que se puede armar con lo que tiene el juego. */
fun nivelOrigami(j: Juego): Char = when {
    j.arte != null -> 'B'
    j.portada != null && j.portada.scheme != "app" -> 'C'
    else -> 'D'
}

fun nombreNivel(n: Char) = when (n) { 'A' -> "COMPLETA"; 'B' -> "ENRIQUECIDA"; 'C' -> "ESTÁNDAR"; else -> "PROCEDURAL" }

private class NivelIsla(val cuerpo: Path, val tapa: Path, val oscuro: Boolean, val matas: List<Pair<Offset, Float>>)

private class Rng(seed: Int) {
    private var a = seed
    fun next(): Float {
        a += 0x6D2B79F5
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + ((t xor (t ushr 7)) * (61 or t))) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toFloat() / 4294967296f
    }
}

/** Una nube de papel: círculos y una base plana, con su sombra corrida. */
private fun nube(path: Path, x: Float, y: Float, s: Float, r: Rng) {
    val n = 3 + (r.next() * 3).toInt()
    for (i in 0 until n) {
        val cx = x + (i - (n - 1) / 2f) * s * .62f + (r.next() - .5f) * s * .2f
        val cy = y - (if (i % 2 == 1) s * .18f else 0f) - r.next() * s * .16f
        val rr = s * (.34f + r.next() * .2f)
        path.addOval(androidx.compose.ui.geometry.Rect(cx - rr, cy - rr, cx + rr, cy + rr))
    }
    val w = n * s * .62f
    path.addRoundRect(androidx.compose.ui.geometry.RoundRect(x - w / 2, y - 2, x + w / 2, y - 2 + s * .3f, CornerRadius(s * .15f)))
}

/**
 * Nivel D: el paisaje de papel. Cielo, cerros lejanos, mar con brillos, islas escalonadas y nubes recortadas, con los
 * colores del juego y una forma propia para cada juego (semilla = su clave).
 */
@Composable
fun PaisajeOrigami(p: PaletaOrigami, semilla: Int, modifier: Modifier = Modifier, nubes: Boolean = true) {
    Box(modifier.drawWithCache {
        val W = size.width; val H = size.height
        val r = Rng(semilla)
        val cresta = Path().apply {
            moveTo(0f, H * .53f)
            for (i in 0..18) lineTo(i / 18f * W, H * .53f - r.next() * H * .1f)
            lineTo(W, H); lineTo(0f, H); close()
        }
        val brillos = List(26) { Triple(r.next() * W, H * (.62f + r.next() * .33f), W * (.02f + r.next() * .07f)) to (.12f + r.next() * .18f) }
        val islas = ArrayList<NivelIsla>()
        listOf(Triple(.56f, .66f, .2f), Triple(.75f, .64f, .11f), Triple(.36f, .67f, .09f)).forEach { (cxF, baseF, wF) ->
            val niveles = 3 + (r.next() * 2).toInt()
            val w = W * wF; val h = H * (wF * 1.2f)
            for (k in 0 until niveles) {
                val ww = w * (1 - k * .22f); val hh = h / niveles
                val x0 = W * cxF - ww / 2 + (r.next() - .5f) * W * .012f
                val y0 = H * baseF - hh * (k + 1)
                val cuerpo = Path().apply { moveTo(x0, y0 + hh); lineTo(x0 + 8, y0 + 6); lineTo(x0 + ww - 10, y0); lineTo(x0 + ww, y0 + hh); close() }
                val tapa = Path().apply {
                    moveTo(x0 + 4, y0 + 8); quadraticBezierTo(x0 + ww / 2, y0 - 14, x0 + ww - 8, y0 + 2)
                    lineTo(x0 + ww - 12, y0 + 14); quadraticBezierTo(x0 + ww / 2, y0 + 2, x0 + 8, y0 + 18); close()
                }
                islas += NivelIsla(cuerpo, tapa, k % 2 == 1, List(6) { Offset(x0 + 10 + r.next() * (ww - 20), y0 + 4 + r.next() * 10) to (4f + r.next() * 7f) * (W / 1600f) })
            }
        }
        val sombraNubes = Path(); val cuerpoNubes = Path()
        if (nubes) {
            repeat(9) { val x = r.next() * W; val y = H * (.08f + r.next() * .42f); val s = W * (.045f + r.next() * .055f); nube(cuerpoNubes, x, y, s, Rng((x * 7).toInt())); nube(sombraNubes, x + 5, y + 9, s, Rng((x * 7).toInt())) }
            repeat(5) { val x = r.next() * W; val y = H * (.72f + r.next() * .22f); val s = W * (.05f + r.next() * .055f); nube(cuerpoNubes, x, y, s, Rng((y * 7).toInt())); nube(sombraNubes, x + 5, y + 9, s, Rng((y * 7).toInt())) }
        }
        val cielo = Brush.verticalGradient(0f to p.cielo1, .6f to p.cielo2)
        val brillo = Brush.radialGradient(listOf(p.acento.copy(alpha = .4f), Color.Transparent), Offset(W * .62f, H * .42f), W * .55f)
        onDrawBehind {
            drawRect(cielo)
            drawRect(brillo)
            drawPath(cresta, lerp(p.cielo2, Color.White, .25f), alpha = .55f)
            drawRect(p.mar1, Offset(0f, H * .6f), Size(W, H * .4f))
            drawRect(p.mar2, Offset(0f, H * .72f), Size(W, H * .28f), alpha = .7f)
            brillos.forEach { (t, a) -> drawLine(Color(0xFFD9F3E6), Offset(t.first, t.second), Offset(t.first + t.third, t.second), 2f, alpha = a) }
            islas.forEach { n ->
                drawPath(n.cuerpo, lerp(p.a, Color.Black, .38f))
                drawPath(n.tapa, if (n.oscuro) p.b else p.a)
                n.matas.forEach { (o, rr) -> drawCircle(lerp(p.a, Color.Black, .2f), rr, o) }
            }
            if (nubes) {
                drawPath(sombraNubes, Color.Black, alpha = .22f)
                drawPath(cuerpoNubes, p.nube)
            }
        }
    })
}

/** La figura de papel plegado (grulla): el «personaje» del nivel D. Las caras se iluminan distinto, con fibra de papel. */
@Composable
fun GrullaOrigami(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val k = minOf(size.width / 560f, size.height / 420f)
        val ox = (size.width - 560f * k) / 2f - 40f * k
        val oy = (size.height - 420f * k) / 2f
        fun P(vararg xy: Float) = Path().apply {
            moveTo(ox + xy[0] * k, oy + xy[1] * k)
            var i = 2
            while (i < xy.size) { lineTo(ox + xy[i] * k, oy + xy[i + 1] * k); i += 2 }
            close()
        }
        val L = lerp(color, Color.White, .32f); val D = lerp(color, Color.Black, .28f); val DD = lerp(color, Color.Black, .48f)
        val caras = listOf(
            P(300f, 250f, 110f, 40f, 232f, 292f) to L, P(300f, 250f, 110f, 40f, 262f, 276f) to D,
            P(300f, 250f, 498f, 24f, 372f, 296f) to color, P(300f, 250f, 498f, 24f, 342f, 272f) to DD,
            P(232f, 292f, 300f, 250f, 300f, 312f) to L, P(300f, 250f, 372f, 296f, 300f, 312f) to D,
            P(232f, 292f, 300f, 312f, 300f, 372f) to color, P(300f, 312f, 372f, 296f, 300f, 372f) to DD,
            P(366f, 302f, 392f, 292f, 528f, 128f) to L, P(366f, 302f, 528f, 128f, 380f, 312f) to D, P(528f, 128f, 566f, 150f, 522f, 140f) to color,
            P(240f, 304f, 212f, 296f, 72f, 170f) to color, P(240f, 304f, 72f, 170f, 230f, 314f) to D,
        )
        val sombra = Path().apply { caras.forEach { addPath(it.first, Offset(0f, 26f * k)) } }
        drawPath(sombra, Color.Black, alpha = .28f)
        val todo = Path()
        caras.forEach { (path, c) ->
            drawPath(path, c)
            drawPath(path, lerp(color, Color.Black, .55f), alpha = .35f, style = Stroke(1.2f * k * 2f))
            todo.addPath(path)
        }
        drawPath(todo, pincelPapel(), alpha = .35f, blendMode = BlendMode.Multiply)
    }
}

/**
 * El escenario completo de un juego (capas 1, 2 y 4 del documento): ambiente, paisaje o arte, y la figura.
 * Cambia con un fundido al elegir otro juego. [areaFigura]: dónde va la figura, en fracciones del escenario.
 */
@Composable
fun EscenaOrigami(j: Juego, p: PaletaOrigami, modifier: Modifier = Modifier, figuraX: Float = .5f, figuraAncho: Float = .4f) {
    Crossfade(j.clave to nivelOrigami(j), modifier, animationSpec = tween(duracionMovimiento(340)), label = "escena-origami") { (clave, nivel) ->
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(p.cielo2, p.fondo, Color(0xFF0D0F10)))))
            when (nivel) {
                'B' -> ArteJuego(j, preferirArte = true, maxLado = 1280, modifier = Modifier.fillMaxSize())
                'C' -> {
                    // La portada en muy chico, estirada: sale un fondo borroso con sus colores, sin costo de desenfoque.
                    val chica = rememberImagen(j.portada, 40)
                    if (chica != null) Image(chica, null, Modifier.fillMaxSize().graphicsLayer { alpha = .75f }, contentScale = ContentScale.Crop, filterQuality = FilterQuality.Low)
                    Box(Modifier.fillMaxSize().background(Color(0x66000000)))
                    FiguraFlotante(figuraX, figuraAncho * .62f) {
                        ArteJuego(j, preferirArte = false, maxLado = 720, modifier = Modifier.fillMaxSize()
                            .graphicsLayer { rotationZ = 4f; shadowElevation = 30f; shape = androidx.compose.foundation.shape.RoundedCornerShape(8f); clip = true })
                    }
                }
                else -> {
                    PaisajeOrigami(p, clave.hashCode(), Modifier.fillMaxSize())
                    FiguraFlotante(figuraX, figuraAncho) { GrullaOrigami(p.grulla, Modifier.fillMaxSize()) }
                }
            }
        }
    }
}

/** La figura del escenario, que flota despacio (si el movimiento está activado). */
@Composable
private fun BoxScope.FiguraFlotante(centroX: Float, ancho: Float, contenido: @Composable () -> Unit) {
    val mueve = LocalMovimiento.current
    val f = if (mueve) {
        val t = rememberInfiniteTransition(label = "flota")
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(3500), RepeatMode.Reverse), label = "f").value
    } else 0f
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.matchParentSize()) {
        val w = maxWidth * ancho
        val h = maxHeight * .86f
        Box(
            Modifier.size(w, h).offset(x = maxWidth * centroX - w / 2, y = maxHeight * .07f)
                .graphicsLayer { translationY = -f * 10f * density; rotationZ = -f * .8f },
        ) { contenido() }
    }
}

/** Marcas editoriales del escenario (capa 3): franjas naranjas, línea técnica con su mira y la trama de puntos. */
@Composable
fun MarcasEditoriales(modifier: Modifier = Modifier, conLinea: Boolean = true) {
    Box(modifier.drawWithCache {
        val W = size.width; val H = size.height
        val k = H / 704f
        val f1 = Path().apply { moveTo(W - 160 * k, 78 * k); lineTo(W - 90 * k, 78 * k); lineTo(W - 190 * k, 176 * k); lineTo(W - 260 * k, 176 * k); close() }
        val f2 = Path().apply { moveTo(W - 64 * k, 78 * k); lineTo(W, 78 * k); lineTo(W, 104 * k); lineTo(W - 96 * k, 176 * k); lineTo(W - 130 * k, 176 * k); close() }
        val f3 = Path().apply { moveTo(W, H - 92 * k); lineTo(W, H - 40 * k); lineTo(W - 100 * k, H); lineTo(W - 160 * k, H); close() }
        val f4 = Path().apply { moveTo(W, H - 144 * k); lineTo(W, H - 118 * k); lineTo(W - 60 * k, H - 94 * k); close() }
        val linea = Path().apply { moveTo(W - 220 * k, 196 * k); lineTo(W - 40 * k, 196 * k); lineTo(W - 40 * k, H - 64 * k); lineTo(W - 74 * k, H - 64 * k) }
        val puntos = List(60) { i -> Offset(W - 280 * k + (i % 12) * 12 * k, H - 86 * k + (i / 12) * 12 * k) to (1f + (i % 12) / 12f * 3.2f) * k }
        onDrawBehind {
            drawPath(f1, OrigamiColor.naranja)
            drawPath(f2, OrigamiColor.naranja, alpha = .92f)
            drawPath(f3, OrigamiColor.naranja)
            drawPath(f4, OrigamiColor.porcelana, alpha = .8f)
            if (conLinea) {
                drawPath(linea, Color(0xFFF4EEE4), alpha = .85f, style = Stroke(2f * k))
                drawCircle(Color(0xFFF4EEE4), 11 * k, Offset(W - 40 * k, 226 * k), alpha = .85f, style = Stroke(2f * k))
                drawLine(Color(0xFFF4EEE4), Offset(W - 52 * k, 226 * k), Offset(W - 28 * k, 226 * k), 2f * k, alpha = .85f)
                drawLine(Color(0xFFF4EEE4), Offset(W - 40 * k, 214 * k), Offset(W - 40 * k, 238 * k), 2f * k, alpha = .85f)
                for (i in 0 until 28) drawLine(Color(0xFFF4EEE4), Offset(W - 48 * k, (300 + i * 11) * k), Offset(W - 48 * k + (if (i % 5 == 0) 12 else 6) * k, (300 + i * 11) * k), 1.6f * k, alpha = .6f)
            }
            puntos.forEach { (o, r) -> drawCircle(OrigamiColor.porcelana, r, o, alpha = .5f) }
        }
    })
}

/** El fondo estructural de Díptico (grafito mineral, franjas diagonales y recortes naranjas). No cambia con el juego. */
@Composable
fun FondoOrigami(modifier: Modifier = Modifier, abajo: Boolean = false) {
    Box(modifier.drawWithCache {
        val W = size.width; val H = size.height
        val k = H / 1080f
        fun P(vararg xy: Float) = Path().apply { moveTo(xy[0] * k, xy[1] * k); var i = 2; while (i < xy.size) { lineTo(xy[i] * k, xy[i + 1] * k); i += 2 }; close() }
        val naranjas = if (abajo) listOf(P(0f, 760f, 150f, 680f, 190f, 706f, 40f, 1080f, 0f, 1080f)) else
            listOf(P(0f, 520f, 70f, 470f, 95f, 488f, 0f, 560f), P(0f, 860f, 170f, 760f, 215f, 790f, 60f, 1080f, 0f, 1080f))
        val claras = List(4) { i -> val x = (520f + i * 360f) * (W / k / 1920f); P(x, 1080f, x + 340f, 704f, x + 420f, 704f, x + 80f, 1080f) }
        val filo = P(600f * (W / k / 1920f), 1080f, 940f * (W / k / 1920f), 704f, 952f * (W / k / 1920f), 704f, 612f * (W / k / 1920f), 1080f)
        val mineral = Brush.radialGradient(listOf(Color(0xFF22252A), OrigamiColor.grafito, Color(0xFF141618)), Offset(W * .4f, H * .3f), W * .9f)
        onDrawBehind {
            drawRect(mineral)
            drawRect(pincelPapel(), alpha = .05f, blendMode = BlendMode.Multiply)
            claras.forEach { drawPath(it, OrigamiColor.crema, alpha = .06f) }
            drawPath(filo, OrigamiColor.crema, alpha = .16f)
            naranjas.forEach { drawPath(it, OrigamiColor.naranja, alpha = .92f) }
        }
    })
}

/** El grano del escenario (capa 6): fino y muy suave, encima de todo el arte. */
@Composable
fun GranoOrigami(modifier: Modifier = Modifier) {
    Box(modifier.drawWithCache { val b = pincelGrano(); onDrawBehind { drawRect(b, alpha = .07f, blendMode = BlendMode.Overlay) } })
}

/** Una carátula del carrusel: la portada (o el paisaje de papel si no hay) y el nombre abajo. */
@Composable
fun CaratulaOrigami(j: Juego, modifier: Modifier = Modifier) {
    val p = remember(j.clave) { paletaDe(colorJuego(j)) }
    Box(modifier) {
        if (j.portada != null || j.arte != null) ArteJuego(j, preferirArte = j.portada == null, maxLado = 420, modifier = Modifier.fillMaxSize())
        else {
            PaisajeOrigami(p, j.clave.hashCode(), Modifier.fillMaxSize())
            GrullaOrigami(p.grulla, Modifier.align(Alignment.TopEnd).fillMaxSize(.78f))
        }
    }
}

/** Para dibujar rápido un rectángulo de papel con sombra (accesos, bloques). */
fun DrawScope.hojaConPapel(color: Color, alphaPapel: Float = .5f) {
    drawRect(color)
    drawRect(pincelPapel(), alpha = alphaPapel, blendMode = BlendMode.Multiply)
}
