package cl.nikalbazu.diptico.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.estado.*
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Bisagra · la introducción (boceto «Inicio de Bisagra»). Una línea de luz se enciende en la unión de las dos pantallas y todo
 * se vuelve marfil; la «D partida» se arma con una mitad en cada una y DIPPO saluda. Después el logo se vuelve la app: la mitad de
 * arriba se estira hasta ser la hoja y la de abajo se corta en lomos (los pasos la primera vez, tus juegos o consolas después).
 * Si lo que sigue no tiene lomos (tus widgets, la cuadrícula, una sola pantalla), la D vuelve a la unión y deja ver la app.
 * Va encima de la pantalla de verdad, que ya está lista atrás: al final solo se funde. Las dos pantallas comparten el reloj.
 */

private const val DURA = 4650f
private val MARFIL = Color(0xFFF5F5F2)
private val NEGRO = Color(0xFF0B0B0C)
private val GRIS = Color(0xFF4A4A4D)
private val CORAL = Color(0xFFFF5A36)
/** Media D: 900 de ancho y 396 de alto, como el ícono. */
private const val D_ANCHO = 900f
private const val D_ALTO = 396f

private fun tr(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun sal(x: Float) = 1f - (1f - x).pow(3)
private fun reb(x: Float) = 1f + 2.4f * (x - 1f).pow(3) + 1.4f * (x - 1f).pow(2)
private fun ida(x: Float) = if (x < .5f) 4f * x * x * x else 1f - (2f - 2f * x).pow(3) / 2f
private fun mix(a: Float, b: Float, p: Float) = a + (b - a) * p

/** En qué se convierte la mitad de abajo: el color y el lugar de cada lomo. */
private class LlegadaLomos(val lomos: List<Pair<Color, LugarLomo>>, val union: Float = 0f)

/** Con una pantalla la D también se vuelve la app: la mitad de arriba es la hoja y la de abajo, tus lomos. La primera vez, no: tus pasos van al costado. */
private fun llegadaUna(e: Estado, ancho: Float, alto: Float): LlegadaLomos? {
    if (!e.configurado || !bisagraActiva(e) || e.inicio == "widgets" || e.partidaEnPausa) return null
    fun lugares(m: MedidasLomos, color: (Int) -> Color) = LlegadaLomos(m.visibles.map { i -> color(i) to m.lugar(i).let { LugarLomo(it.x + MARGEN, it.ancho, it.alto, it.elegido) } }, alto * UNION_UNA)
    if (e.enSistemas) {
        if (e.extra.vistaCarpetasCV != "lomos" || e.extra.pestanaCarpetas != 0) return null
        val ids = e.pestanas.filter { it != "todo" }
        if (ids.size < 2) return null
        return lugares(medidasUna(ancho - 2 * MARGEN, altoLomosUna(alto), ids.indexOf(e.consolaSel).coerceAtLeast(0), ids.size, 150f)) { plenoBis(Consolas.porId(ids[it])?.color ?: GRIS) }
    }
    val l = e.visibles
    if (l.size < 2 || e.extra.vistaColeccion in setOf("cuadricula", "lista") || e.extra.cajaGirada) return null
    return lugares(medidasUna(ancho - 2 * MARGEN, altoLomosUna(alto), e.indiceSel, l.size)) { i -> ColoresJuegoBis.enMemoria(l[i].portada ?: l[i].arte) ?: plenoBis(Consolas.porId(l[i].consolaId)?.color ?: GRIS) }
}

private fun llegada(e: Estado, ancho: Float, alto: Float): LlegadaLomos? {
    if (!e.configurado) {
        val p = Diptico.pasosTuto(e); val sel = p.indexOf(e.pasoTuto).coerceAtLeast(0)
        return LlegadaLomos(p.mapIndexed { i, x -> LOMOS_PASO[colorPaso(x)] to lugarPaso(i, sel, p.size, ancho, alto) })
    }
    if (!bisagraActiva(e) || e.inicio == "widgets") return null
    if (e.enSistemas) {
        if (e.extra.vistaCarpetasCV != "lomos" || e.extra.pestanaCarpetas != 0) return null
        val ids = e.pestanas.filter { it != "todo" }
        if (ids.size < 2) return null
        val m = medidasConsolas(ancho - 2 * MARGEN, altoLomos(alto), ids.indexOf(e.consolaSel).coerceAtLeast(0), ids.size)
        return LlegadaLomos(m.visibles.map { i -> plenoBis(Consolas.porId(ids[i])?.color ?: GRIS) to m.lugar(i).let { LugarLomo(it.x + MARGEN, it.ancho, it.alto, it.elegido) } })
    }
    val l = e.visibles
    if (l.size < 2 || e.extra.vistaColeccion in setOf("cuadricula", "lista") || e.extra.cajaGirada) return null
    val m = medidasJuegos(ancho - 2 * MARGEN, altoLomos(alto), e.indiceSel, l.size)
    return LlegadaLomos(m.visibles.map { i ->
        val j = l[i]
        (ColoresJuegoBis.enMemoria(j.portada ?: j.arte) ?: plenoBis(Consolas.porId(j.consolaId)?.color ?: GRIS)) to m.lugar(i).let { LugarLomo(it.x + MARGEN, it.ancho, it.alto, it.elegido) }
    })
}

@Composable
fun IntroBisagra(e: Estado, rol: Rol) {
    val inicio = remember { Diptico.inicioIntro() }
    val reloj = remember { mutableFloatStateOf(Vivo.pruebaIntro ?: 0f) }
    LaunchedEffect(inicio) {
        if (Vivo.pruebaIntro != null) return@LaunchedEffect
        while (true) {
            withFrameMillis { }
            reloj.floatValue = (SystemClock.uptimeMillis() - inicio).toFloat().coerceAtLeast(0f)
            if (reloj.floatValue >= DURA) break
        }
        Diptico.terminarIntro()
    }
    val b = remember(Estilo.tema, e.oscuro) { evolucionaBis(Estilo.tema, e.oscuro) }
    // Se pregunta dos veces adónde se llega: al partir y justo antes de cambiar, cuando ya se leyeron las portadas.
    val yaCasi by remember { derivedStateOf { reloj.floatValue > 2950f } }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = 1f - sal(tr(reloj.floatValue, 4100f, DURA)) }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { Diptico.terminarIntro() },
    ) {
        LienzoBoceto(if (rol == Rol.INFERIOR) 1240f else 1920f, 1080f) {
            val esc = LocalEscala.current
            val w = anchoLienzo(); val h = altoLienzo()
            val unica = rol == Rol.UNICA
            // Las dos pantallas llegan a la misma conclusión: se pregunta siempre por la de abajo.
            val fin = remember(yaCasi, e.pasoTuto, e.configurado, e.dosDisponibles, w, h) { if (unica) llegadaUna(e, w, h) else llegada(e, if (rol == Rol.INFERIOR) w else 1240f, h) }
            val hojaAncho = if (unica) hojaUna(w) else if (e.configurado) minOf(w * if (e.enSistemas) .5f else .59f, if (e.enSistemas) 1040f else 1240f) else minOf(w * .5f, 900f)
            val hojaAlto = if (unica) h * UNION_UNA * .66f else if (e.configurado) 440f else 420f
            val campo = if (e.configurado) b.fondo2 else campoPaso(e.pasoTuto, b.oscuro)
            // La unión: abajo en la pantalla de arriba, arriba en la de abajo y al medio si hay una sola.
            val uy = when (rol) { Rol.SUPERIOR -> h; Rol.INFERIOR -> 0f; else -> h * .5f }
            // Con una pantalla la unión parte al medio y viaja hasta donde queda la bisagra de tus lomos.
            fun uyDe(t: Float) = if (unica && fin != null) mix(uy, fin.union + 7f, ida(tr(t, 3050f, 4050f))) else uy
            val esD = if (unica) .62f else 1f
            val dx = if (unica) w / 2f - 650f else w / 2f - D_ANCHO / 2f
            fun vuelve(t: Float) = if (fin == null) ida(tr(t, 3450f, 4100f)) else 0f
            // Las mitades se guardan en la unión antes de que se cierre el marfil.
            fun guarda(t: Float) = if (fin == null) ida(tr(t, 3000f, 3500f)) else 0f
            fun cambia(t: Float) = if (fin != null) ida(tr(t, 3050f, 4050f)) else 0f
            Canvas(Modifier.fillMaxSize()) {
                val t = reloj.floatValue; val u = esc.d(1f).toPx()
                if (t < 1200f) drawRect(Color(0xFF050506))
                val luz = sal(tr(t, 430f, 1050f)) * (1f - vuelve(t))
                val r = hypot(w / 2f, maxOf(uy, h - uy)) * 1.03f
                if (luz > 0f) drawCircle(mezBis(MARFIL, if (rol == Rol.INFERIOR) b.fondo else campo, cambia(t)), r * luz * u, Offset(w / 2f * u, uy * u))
            }
            if (rol != Rol.INFERIOR) {
                // DIPPO se asoma por detrás de la D.
                Box(Modifier.offset(esc.d(if (unica) dx + 330f else w / 2f + 250f), esc.d(if (unica) uy - 420f else h - 575f)).graphicsLayer {
                    val t = reloj.floatValue
                    val d = reb(tr(t, 1750f, 2250f)) * (1f - ida(tr(t, 2900f, 3300f)))
                    alpha = if (t < 1750f || t > 3300f) 0f else 1f
                    translationY = (1f - d) * 330f * esc.d(1f).toPx(); rotationZ = sin(t / 140f) * 5f * tr(t, 2000f, 2300f)
                }) { cl.nikalbazu.diptico.bisa.AvatarBisa((if (unica) 190f else 260f) * esc.factor, cara = CaraDippo.FELIZ) }
            }
            Canvas(Modifier.fillMaxSize()) {
                val t = reloj.floatValue; val u = esc.d(1f).toPx()
                val d = reb(tr(t, 850f, 1500f)) * (1f - guarda(t)); val m = cambia(t)
                val linea = 14f; val uy = uyDe(t)
                if (t >= 850f && d > 0f) {
                    if (rol != Rol.INFERIOR) {
                        val an = mix(D_ANCHO * esD, hojaAncho, m); val al = mix(D_ALTO * esD, hojaAlto, m); val x = mix(dx, 0f, m)
                        val base = uy - if (unica) linea / 2 else linea
                        val y = base - al + (1f - d) * (al + 60f)
                        // Lo que aún no sale de la unión no se ve.
                        drawContext.canvas.save(); drawContext.canvas.clipRect(0f, 0f, size.width, base * u)
                        drawPath(Path().apply { addRoundRect(RoundRect(x * u, y * u, (x + an) * u, (y + al) * u, topRightCornerRadius = CornerRadius(mix(432f * esD, 190f, m) * u, mix(388f * esD, 190f, m) * u))) }, mezBis(NEGRO, b.fondo, m))
                        drawContext.canvas.restore()
                    }
                    if (unica && fin == null) {
                        val y = uy + linea / 2; val al = D_ALTO * esD
                        drawContext.canvas.save(); drawContext.canvas.clipRect(0f, y * u, size.width, size.height)
                        drawPath(Path().apply { val y1 = y - (1f - d) * (al + 60f); addRoundRect(RoundRect(dx * u, y1 * u, (dx + D_ANCHO * esD) * u, (y1 + al) * u, bottomRightCornerRadius = CornerRadius(432f * esD * u, 388f * esD * u))) }, GRIS)
                        drawContext.canvas.restore()
                    }
                    if (rol == Rol.INFERIOR || unica && fin != null) {
                        val techo = if (unica) uy + linea / 2 else linea
                        val dAncho = D_ANCHO * esD; val dAlto = D_ALTO * esD
                        drawContext.canvas.save(); drawContext.canvas.clipRect(0f, techo * u, size.width, size.height)
                        val l = fin?.lomos ?: listOf(GRIS to LugarLomo(0f, 0f, 0f, true)); val n = l.size
                        val sube = -(1f - d) * (dAlto + 60f)
                        l.forEachIndexed { i, (k, g) ->
                            val mi = if (fin == null) 0f else ida(tr(t, 3000f + i * 60f, 3750f + i * 60f))
                            val x = mix(dx + i * dAncho / n, g.x, mi); val an = mix(dAncho / n + 1.5f, g.ancho, mi); val rr = if (g.elegido) (if (unica) 90f else 120f) else if (unica) 30f else 40f
                            val p = Path(); p.moveTo(x * u, (techo + sube) * u); p.lineTo((x + an) * u, (techo + sube) * u)
                            for (q in 18 downTo 0) {
                                val s = 1f - (1f - q / 18f).pow(2)
                                val dU = (i + s) / n
                                val corte = dAlto * if (dU <= .52f) 1f else 1f - .98f * (1f - sqrt(maxOf(0f, 1f - ((dU - .52f) / .48f).pow(2))))
                                val falta = s * g.ancho - (g.ancho - rr)
                                val largo = g.alto - if (falta > 0f) rr - sqrt(maxOf(0f, rr * rr - falta * falta)) else 0f
                                p.lineTo((x + s * an) * u, (techo + sube + mix(corte, largo, mi)) * u)
                            }
                            p.close(); drawPath(p, mezBis(GRIS, k, mi))
                        }
                        drawContext.canvas.restore()
                    }
                }
                // La línea de la unión: primero la luz, después el filo.
                val crece = sal(tr(t, 60f, 520f)) * (1f - vuelve(t)); val brillo = 1f - sal(tr(t, 430f, 1050f))
                val y = when (rol) { Rol.SUPERIOR -> h - linea; Rol.INFERIOR -> 0f; else -> uy - linea / 2 }
                // Con una pantalla, la línea se acorta al ancho de la D para no cruzar el nombre.
                val corta = if (unica) sal(tr(t, 1050f, 1350f)) else 0f
                val xl = mix(mix(w / 2 - w / 2 * crece, dx, corta), 0f, m); val wl = mix(mix(w * crece, D_ANCHO * esD * (1f - guarda(t)), corta), w, m)
                if (crece > 0f) {
                    if (brillo > 0f) for (q in 1..4) drawRoundRect(CORAL.copy(alpha = .14f * brillo), Offset((w / 2 - w / 2 * crece - q * 10) * u, (y - q * 14) * u), Size((w * crece + q * 20) * u, (linea + q * 28) * u), CornerRadius(q * 16 * u))
                    drawRect(mezBis(CORAL, b.sup, m), Offset(xl * u, y * u), Size(wl * u, linea * u))
                }
            }
            if (rol != Rol.INFERIOR) {
                Box(Modifier.align(if (unica) Alignment.CenterStart else Alignment.TopCenter).then(if (unica) Modifier.offset(x = esc.d(dx + D_ANCHO * esD + 60f)) else Modifier.offset(y = esc.d(h * .3f)))
                    .graphicsLayer { val t = reloj.floatValue; val s = sal(tr(t, 1350f, 1850f)); alpha = s * (1f - tr(t, 2950f, 3300f)); translationY = (1f - s) * 120f * esc.d(1f).toPx() }) {
                    Texto("Díptico", if (unica) 170f else 200f, color = NEGRO, peso = FontWeight.ExtraBold, familia = AnybodyBis, lineas = 1, traducir = false)
                }
                val saludo = if (e.configurado && e.nombre.isNotBlank()) "¡Hola, ${e.nombre}!" else "¡Hola! Soy DIPPO."
                Box(Modifier.offset(esc.d(if (unica) dx + 540f else w / 2f + 530f), esc.d(if (unica) uy - 400f else h - 510f)).graphicsLayer {
                    val t = reloj.floatValue; val g = sal(tr(t, 2100f, 2400f)) * (1f - tr(t, 2850f, 3050f)); alpha = g; scaleX = .7f + .3f * g; scaleY = scaleX; transformOrigin = TransformOrigin(0f, .5f)
                }.clip(RoundedCornerShape(topStart = esc.d(0), topEnd = esc.d(44), bottomEnd = esc.d(44), bottomStart = esc.d(0))).background(NEGRO).padding(horizontal = esc.d(34), vertical = esc.d(22))) {
                    TX(saludo, 36f, color = MARFIL, peso = FontWeight.Bold)
                }
            }
            if (rol != Rol.SUPERIOR) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = esc.d(56)).graphicsLayer { val t = reloj.floatValue; alpha = tr(t, 1100f, 1500f) * (1f - tr(t, 2800f, 3050f)) }) {
                TX("Cualquier botón para saltar", 27f, color = GRIS)
            }
        }
    }
}
