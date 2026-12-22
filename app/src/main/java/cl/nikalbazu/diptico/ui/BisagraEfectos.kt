package cl.nikalbazu.diptico.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import cl.nikalbazu.diptico.R
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Tema
import cl.nikalbazu.diptico.estado.Termica
import cl.nikalbazu.diptico.estado.temaPorId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Los temas reinventados. Los demás siguen con su decoración de siempre, detrás de las hojas. */
internal val EFECTOS_NUEVOS = setOf("nieve", "lava", "bosque", "luna", "marea", "petalos", "lcd", "fogata", "burbujas", "luces", "murcielagos", "volantines", "navidad", "anionuevo", "lunar")

/** Qué efecto nuevo le toca a [t] (null = la decoración de siempre). Si la persona cambió el adorno, manda su elección. */
internal fun efectoBis(t: Tema): String? = when {
    t.id == "fiesta_navidad" && t.decor == "muerdago" -> "navidad"
    t.id == "fiesta_anionuevo" && t.decor == "fuegos" -> "anionuevo"
    t.id == "fiesta_lunar" && t.decor == "faroles" -> "lunar"
    else -> when (t.decor) {
        "nieve", "nieve_viva" -> "nieve"
        "lava_viva" -> "lava"
        "bosque_vivo" -> "bosque"
        "luna_viva" -> "luna"
        "marea_viva" -> "marea"
        "petalos", "sakura_viva" -> "petalos"
        "lcd_viva" -> "lcd"
        "fogata" -> "fogata"
        "burbujas", "acuario" -> "burbujas"
        "marquesina" -> "luces"
        "murcielagos" -> "murcielagos"
        "chupallas", "volantines" -> "volantines"
        else -> null
    }
}

/**
 * Dónde están las piezas de una pantalla. Cada hoja o lomo se anota sola con [geoBis]; el efecto arma los bordes solo
 * cuando algo se movió, no en cada cuadro.
 */
internal class GeoBis {
    private class Dato(val r: Rect, val cuelga: Boolean, val radio: Float, val elegido: Boolean, val base: Boolean)

    /** Píxeles reales por unidad del boceto. */
    var escala = 1f
    var raiz: LayoutCoordinates? = null
    private val datos = LinkedHashMap<String, Dato>()
    private var version by mutableIntStateOf(0)
    /** Hay dos lienzos (atrás y adelante) y con una pantalla miden distinto: se guarda uno por medida. */
    private val armadas = HashMap<String, GeoPintor>()

    fun anotar(id: String, co: LayoutCoordinates, cuelga: Boolean, radio: Float, elegido: Boolean, base: Boolean) {
        val r0 = raiz ?: return
        if (!r0.isAttached || !co.isAttached) return
        val r = r0.localBoundingBoxOf(co, clipBounds = false)
        val antes = datos[id]
        if (antes != null && antes.r == r && antes.elegido == elegido && antes.radio == radio) return
        datos[id] = Dato(r, cuelga, radio, elegido, base); armadas.clear(); version++
    }

    /** Solo siguen existiendo estos lomos (los que salieron de la vista dejan de tener efecto). */
    fun quedan(ids: List<String>) {
        val fuera = datos.keys.filter { (it[0] == 'l' || it[0] == 'k') && it !in ids }
        if (fuera.isEmpty()) return
        fuera.forEach(datos::remove); armadas.clear(); version++
    }

    /** Las piezas en las unidades del pintor ([u] píxeles por unidad). */
    fun paraPintar(u: Float, alto: Float, arriba: Boolean, union: Float?): GeoPintor {
        val clave = "$u/$alto/$union"
        armadas[clave]?.let { return it }
        if (armadas.size > 6) armadas.clear()
        val sobre = ArrayList<PiezaBis>(); val cuelgan = ArrayList<PiezaBis>()
        for ((id, d) in datos) {
            val p = pieza(id, d, u)
            if (p.w < 12 || p.h < 12) continue
            if (d.cuelga) cuelgan += p else sobre += p
        }
        val h = (alto / u).toDouble()
        val pb = datos.values.firstOrNull { it.base }?.let { (it.r.top / u).toDouble() } ?: h
        return GeoPintor(sobre, cuelgan, union?.let { it / 2.0 } ?: (h - 7), pb, if (arriba) 1e4 else pb - 62).also { armadas[clave] = it }
    }

    private fun pieza(id: String, d: Dato, u: Float): PiezaBis {
        val x = (d.r.left / u).toDouble(); val y = (d.r.top / u).toDouble(); val w = (d.r.width / u).toDouble(); val h = (d.r.height / u).toDouble()
        val rr = minOf((d.radio / 2f).toDouble(), w, h)
        val y0 = if (d.cuelga) y + h else y
        val s = if (d.cuelga) -1 else 1
        val xs = ArrayList<Double>(); val ys = ArrayList<Double>()
        xs += x; ys += y0
        var q = x + 14
        while (q < x + w - rr - 6) { xs += q; ys += y0; q += 14 }
        val recta = Estilo.tema.forma in setOf("bisel", "recorte", "pixel")
        if (rr > 4) for (j in 0..7) {
            val t = j / 7.0 * PI / 2 * .8
            if (recta) { xs += x + w - rr + rr * j / 7; ys += y0 + s * rr * j / 7 } else { xs += x + w - rr + sin(t) * rr; ys += y0 + s * (1 - cos(t)) * rr }
        } else { xs += x + w; ys += y0 }
        return PiezaBis(if (d.base) 'b' else id[0], x, y, w, h, xs.toDoubleArray(), ys.toDoubleArray(), d.elegido)
    }

    /** Leerlo al dibujar hace que el efecto quieto también se repinte cuando una pieza cambia de lugar. */
    fun observar() = version
}

internal fun Modifier.geoBis(geo: GeoBis, id: String, cuelga: Boolean, radio: Float, elegido: Boolean = false, base: Boolean = false): Modifier =
    this.onGloballyPositioned { geo.anotar(id, it, cuelga, radio, elegido, base) }

/** El viento que mueve nieve, pétalos y adornos cuando cambias de juego o de consola. */
@Composable
internal fun VientoBis(indice: Int) {
    val antes = remember { intArrayOf(indice) }
    LaunchedEffect(indice) {
        val d = indice - antes[0]
        antes[0] = indice
        if (d == 0) return@LaunchedEffect
        MundoBis.viento = if (d > 0) 1.0 else -1.0
        try { delay(260) } finally { MundoBis.viento = 0.0 }
    }
}

/** Lo que cambia lento (batería, calor, racha): una lectura cada 20 s, fuera del hilo principal. */
@Composable
internal fun LecturasBis(efecto: String?) {
    val ctx = LocalContext.current
    LaunchedEffect(efecto) {
        if (efecto == null) return@LaunchedEffect
        while (true) {
            withContext(Dispatchers.IO) {
                runCatching { Termica.leer(ctx) }.getOrNull()?.let { l ->
                    if (l.nivelBateria in 0..100) MundoBis.bateria = l.nivelBateria / 100.0
                    if (l.grados > 0f) MundoBis.grados = l.grados.toDouble()
                }
                if (efecto == "fogata") MundoBis.racha = Vivo.pruebaRacha ?: runCatching { Diptico.rachaDias() }.getOrDefault(0)
            }
            delay(20_000)
        }
    }
}

/** [union]: con una pantalla, a qué altura está la bisagra (en unidades del boceto). */
/** Una capa del efecto: el paisaje de atrás o lo que se posa y cuelga adelante. Repinta a 30 cuadros y solo el dibujo. */
@Composable
internal fun EfectoBis(efecto: String, geo: GeoBis, arriba: Boolean, adelante: Boolean, union: Float? = null) {
    val quieta = Estilo.decorQuieta || !Estilo.efectosCompletos || !LocalMovimiento.current
    var tiempo by remember { mutableDoubleStateOf(12.0) }
    LaunchedEffect(efecto, quieta) {
        if (quieta) return@LaunchedEffect
        var ultimo = 0L
        while (true) withFrameMillis { if (it - ultimo >= 32) { ultimo = it; tiempo = (SystemClock.uptimeMillis() % 7_200_000L) / 1000.0 } }
    }
    val ctx = LocalContext.current
    // «Universo» le cambia el acento al tema con cada juego: los adornos usan siempre los colores propios del tema.
    val tema = Estilo.tema.let { Diptico.temaPorId(Diptico.estado.value, it.id) ?: it }
    val lapiz = remember { Lapiz() }
    val pintor = remember(efecto, tema) {
        PintorBis(lapiz).apply {
            k0 = tema.acento.toInt() and 0xFFFFFF; k1 = tema.acento2.toInt() and 0xFFFFFF; k2 = tema.acento3.toInt() and 0xFFFFFF
            fase = Vivo.faseLuna().toDouble()
            if (efecto == "anionuevo") tipo = runCatching { ctx.resources.getFont(R.font.bis_anybody) }.getOrNull()
            val hoy = java.time.LocalDate.now(); anio = hoy.year + if (hoy.monthValue > 6) 1 else 0
        }
    }
    val estado = remember(efecto, quieta) { EstadoPintor(quieta) }
    val minuto = tiempoLento(efecto)
    Canvas(Modifier.fillMaxSize()) {
        geo.observar(); minuto.intValue
        val u = geo.escala * 2f
        if (u <= 0f) return@Canvas
        pintor.t = tiempo; pintor.ar = arriba; pintor.W = (size.width / u).toDouble(); pintor.H = (size.height / u).toDouble()
        pintor.G = geo.paraPintar(u, size.height, arriba, union)
        if (!quieta) estado.paso(tiempo)
        pintor.st = estado; pintor.hora = Vivo.horaAhora().toDouble()
        drawIntoCanvas { cv ->
            val c = cv.nativeCanvas
            c.save(); c.scale(u, u); lapiz.c = c; lapiz.ga = 1.0
            if (adelante) pintor.adelante(efecto) else pintor.atras(efecto)
            c.restore()
        }
    }
}

/** Año Nuevo: el último minuto se cuenta segundo a segundo. Los demás temas solo miran la hora de vez en cuando. */
@Composable
private fun tiempoLento(efecto: String): androidx.compose.runtime.MutableIntState {
    val n = remember { mutableIntStateOf(0) }
    LaunchedEffect(efecto) {
        while (true) {
            if (efecto == "anionuevo") {
                val a = java.time.LocalDateTime.now()
                val falta = java.time.Duration.between(a, java.time.LocalDateTime.of(a.year + 1, 1, 1, 0, 0)).toMillis() / 1000.0
                MundoBis.cuenta = if (falta <= 60) falta else 0.0
                n.intValue++
                delay(if (falta <= 62) 200 else 1000)
            } else { delay(60_000); n.intValue++ }
        }
    }
    return n
}

/** La capa de adelante, si el tema la tiene. */
@Composable
internal fun CapaDelanteBis(geo: GeoBis, arriba: Boolean, union: Float? = null) {
    val ef = efectoBis(Estilo.tema) ?: return
    if (Estilo.decoraciones) EfectoBis(ef, geo, arriba, adelante = true, union = union)
}
