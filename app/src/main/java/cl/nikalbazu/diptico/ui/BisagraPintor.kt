package cl.nikalbazu.diptico.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * Bisagra · los temas reinventados (nieve, lava, bosque, luna, marea, sakura, portátil, fogata, acuario, salón, murciélagos,
 * volantines, Navidad, Año Nuevo y Año Nuevo Chino). No son partículas detrás del arte: cada uno conoce dónde están las
 * hojas, los lomos y la barra ([GeoPintor]) y se posa, cuelga o crece en sus bordes. «atras» dibuja el paisaje y «adelante»
 * lo que toca las piezas. Todo es dibujo propio, sin imágenes. Coordenadas: el lienzo a la mitad (960×540 arriba).
 */

/** Una pieza de la pantalla: su borde libre como puntos seguidos. */
internal class PiezaBis(val clase: Char, val x: Double, val y: Double, val w: Double, val h: Double, val px: DoubleArray, val py: DoubleArray, val elegido: Boolean) {
    val base get() = clase == 'b'
    val n get() = px.size
}

/** Dónde está cada cosa. [arriba]: bordes de arriba (se posan); [abajo]: bordes de abajo (cuelgan). */
internal class GeoPintor(val sobre: List<PiezaBis>, val cuelgan: List<PiezaBis>, val hb: Double, val pb: Double, val tope: Double)

/** Lo que la consola sabe de verdad. */
internal object MundoBis {
    @Volatile var bateria = .8
    @Volatile var grados = 36.0
    @Volatile var racha = 3
    /** Segundos para el Año Nuevo si falta un minuto o menos; 0 si no. */
    @Volatile var cuenta = 0.0
    var viento = 0.0
}

/** Memoria mínima de cada lienzo: viento suave, cuánto se juntó, cuánto creció y lo que cae al moverte. */
internal class EstadoPintor(quieto: Boolean) {
    var v = 0.0; var q = if (quieto) 1.0 else .35; var g = if (quieto) 1.0 else 0.0; var caer = 0.0; var d = 1.0; private var t = -1.0
    fun paso(ahora: Double) {
        if (t < 0) t = ahora
        val dt = (ahora - t).coerceIn(0.0, .1); t = ahora
        val vi = MundoBis.viento
        v += (vi - v) * min(1.0, dt * 7)
        if (vi != 0.0) { if (q > .5 && caer <= 0) { caer = 1.0; d = vi }; q = max(.3, q - dt * 2.4) } else q = min(1.0, q + dt * .16)
        caer = max(0.0, caer - dt * 1.1); g = min(1.0, g + dt * .22)
    }
}

private const val TAU = 6.283185
private val AZAR = DoubleArray(4096) { val v = sin(it * 127.1 + 11.7) * 43758.5453; v - floor(v) }
private fun az(i: Int) = AZAR[i and 4095]
/** Opaco. */
private val Int.o get() = this or (0xFF shl 24)
private fun al(k: Int, a: Double) = (k and 0xFFFFFF) or ((a.coerceIn(0.0, 1.0) * 255).toInt() shl 24)

/** Un lápiz mínimo sobre el Canvas de Android: un solo trazo reutilizado, sin crear objetos en cada cuadro. */
internal class Lapiz {
    lateinit var c: Canvas
    private val p = Path()
    private val r = RectF()
    private val relleno = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trazo = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val luz = Paint(Paint.FILTER_BITMAP_FLAG)
    private val letra = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val degradados = HashMap<Long, Shader>()
    private var vacio = true
    /** Transparencia general. */
    var ga = 1.0
    var redondo = false
        set(v) { field = v; trazo.strokeCap = if (v) Paint.Cap.ROUND else Paint.Cap.BUTT; trazo.strokeJoin = if (v) Paint.Join.ROUND else Paint.Join.MITER }

    private fun conGa(k: Int) = if (ga >= 1.0) k else (k and 0xFFFFFF) or (((k ushr 24) * ga.coerceIn(0.0, 1.0)).toInt() shl 24)
    fun mezcla(m: PorterDuff.Mode?) { val x = m?.let { MODOS[it] }; relleno.xfermode = x; trazo.xfermode = x; luz.xfermode = x }

    fun nuevo() { p.rewind(); vacio = true }
    fun m(x: Double, y: Double) { p.moveTo(x.toFloat(), y.toFloat()); vacio = false }
    fun l(x: Double, y: Double) { if (vacio) m(x, y) else p.lineTo(x.toFloat(), y.toFloat()) }
    fun q(a: Double, b: Double, x: Double, y: Double) { if (vacio) m(a, b); p.quadTo(a.toFloat(), b.toFloat(), x.toFloat(), y.toFloat()) }
    fun b(a: Double, b: Double, d: Double, e: Double, x: Double, y: Double) = p.cubicTo(a.toFloat(), b.toFloat(), d.toFloat(), e.toFloat(), x.toFloat(), y.toFloat())
    /** Arco desde el ángulo [a0] girando [giro] (radianes, positivo = reloj). */
    fun arco(x: Double, y: Double, rx: Double, ry: Double, a0: Double, giro: Double) {
        r.set((x - rx).toFloat(), (y - ry).toFloat(), (x + rx).toFloat(), (y + ry).toFloat())
        p.arcTo(r, Math.toDegrees(a0).toFloat(), Math.toDegrees(giro).toFloat(), vacio); vacio = false
    }
    fun cierra() = p.close()
    fun llena(k: Int) { relleno.shader = null; relleno.color = conGa(k); c.drawPath(p, relleno) }
    fun llena(s: Shader) { relleno.color = AColor.BLACK; relleno.alpha = (ga * 255).toInt(); relleno.shader = s; c.drawPath(p, relleno); relleno.shader = null }
    fun raya(k: Int, w: Double) { trazo.shader = null; trazo.color = conGa(k); trazo.strokeWidth = w.toFloat(); c.drawPath(p, trazo) }
    fun raya(s: Shader, w: Double) { trazo.color = AColor.BLACK; trazo.alpha = (ga * 255).toInt(); trazo.shader = s; trazo.strokeWidth = w.toFloat(); c.drawPath(p, trazo); trazo.shader = null }
    fun punteada(k: Int, w: Double, a: Double, b: Double) { trazo.pathEffect = DashPathEffect(floatArrayOf(a.toFloat(), b.toFloat()), 0f); raya(k, w); trazo.pathEffect = null }
    fun linea(x: Double, y: Double, u: Double, v: Double, k: Int, w: Double) { trazo.shader = null; trazo.color = conGa(k); trazo.strokeWidth = w.toFloat(); c.drawLine(x.toFloat(), y.toFloat(), u.toFloat(), v.toFloat(), trazo) }
    fun punto(x: Double, y: Double, rr: Double, k: Int) { if (rr <= 0) return; relleno.color = conGa(k); c.drawCircle(x.toFloat(), y.toFloat(), rr.toFloat(), relleno) }
    fun aro(x: Double, y: Double, rr: Double, k: Int, w: Double) { trazo.shader = null; trazo.color = conGa(k); trazo.strokeWidth = w.toFloat(); c.drawCircle(x.toFloat(), y.toFloat(), rr.toFloat(), trazo) }
    fun ovalo(x: Double, y: Double, rx: Double, ry: Double, k: Int) { r.set((x - rx).toFloat(), (y - ry).toFloat(), (x + rx).toFloat(), (y + ry).toFloat()); relleno.color = conGa(k); c.drawOval(r, relleno) }
    fun aroOvalo(x: Double, y: Double, rx: Double, ry: Double, k: Int, w: Double) { r.set((x - rx).toFloat(), (y - ry).toFloat(), (x + rx).toFloat(), (y + ry).toFloat()); trazo.shader = null; trazo.color = conGa(k); trazo.strokeWidth = w.toFloat(); c.drawOval(r, trazo) }
    fun caja(x: Double, y: Double, w: Double, h: Double, k: Int) { relleno.color = conGa(k); c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), relleno) }
    fun caja(x: Double, y: Double, w: Double, h: Double, s: Shader) { relleno.color = AColor.BLACK; relleno.alpha = (ga * 255).toInt(); relleno.shader = s; c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), relleno); relleno.shader = null }
    /** Un resplandor redondo que se apaga hacia afuera (una sola textura para todos). */
    fun halo(x: Double, y: Double, rr: Double, k: Int, a: Double = 1.0) {
        if (a <= .01) return
        luz.color = conGa(al(k, a)); r.set((x - rr).toFloat(), (y - rr).toFloat(), (x + rr).toFloat(), (y + rr).toFloat()); c.drawBitmap(BRILLO, null, r, luz)
    }
    /** Degradado recto entre dos puntos; se guarda para no crearlo de nuevo en cada cuadro. */
    fun deg(x0: Double, y0: Double, x1: Double, y1: Double, vararg s: Any): Shader {
        val n = s.size / 2
        val ks = IntArray(n) { s[it * 2 + 1] as Int }
        var h = 17L
        for (v in doubleArrayOf(x0, y0, x1, y1)) h = h * 1000003L + Math.round(v * 2)
        for (v in ks) h = h * 1000003L + v
        if (degradados.size > 400) degradados.clear()
        return degradados.getOrPut(h) { LinearGradient(x0.toFloat(), y0.toFloat(), x1.toFloat(), y1.toFloat(), ks, FloatArray(n) { (s[it * 2] as Double).toFloat() }, Shader.TileMode.CLAMP) }
    }
    inline fun en(x: Double, y: Double, giro: Double = 0.0, sx: Double = 1.0, sy: Double = 1.0, f: () -> Unit) {
        c.save(); c.translate(x.toFloat(), y.toFloat()); if (giro != 0.0) c.rotate(Math.toDegrees(giro).toFloat()); if (sx != 1.0 || sy != 1.0) c.scale(sx.toFloat(), sy.toFloat()); f(); c.restore()
    }
    fun recortaCirculo(x: Double, y: Double, rr: Double) { val q = Path(); q.addCircle(x.toFloat(), y.toFloat(), rr.toFloat(), Path.Direction.CW); c.clipPath(q) }
    fun texto(s: String, px: Double, tipo: Typeface?, borde: Int, k: Shader) {
        letra.typeface = tipo; letra.textSize = px.toFloat(); val y = -(letra.ascent() + letra.descent()) / 2f
        letra.style = Paint.Style.STROKE; letra.strokeJoin = Paint.Join.ROUND; letra.strokeWidth = 9f; letra.shader = null; letra.color = borde; c.drawText(s, 0f, y, letra)
        letra.style = Paint.Style.FILL; letra.color = AColor.BLACK; letra.shader = k; c.drawText(s, 0f, y, letra)
    }

    private companion object {
        val MODOS = mapOf(PorterDuff.Mode.ADD to PorterDuffXfermode(PorterDuff.Mode.ADD), PorterDuff.Mode.SCREEN to PorterDuffXfermode(PorterDuff.Mode.SCREEN))
        val BRILLO: Bitmap by lazy {
            val n = 64
            val px = IntArray(n * n) { i ->
                val dx = (i % n + .5) / n * 2 - 1; val dy = (i / n + .5) / n * 2 - 1
                ((255 * (1 - min(1.0, Math.hypot(dx, dy)))).toInt() shl 24) or 0xFFFFFF
            }
            Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).extractAlpha()
        }
    }
}

private val SUMA = PorterDuff.Mode.ADD
private val PANTALLA = PorterDuff.Mode.SCREEN

/** Ramas de escarcha y del cerezo: se calculan una vez. Cada tramo: x, y, x2, y2, nivel. */
private val ESCARCHA: List<DoubleArray> = ArrayList<DoubleArray>().also { o ->
    fun rama(x: Double, y: Double, a: Double, l: Double, n: Int, s: Int, ab: Double) {
        if (n < 0 || l < 2) return
        val u = x + cos(a) * l; val v = y + sin(a) * l
        o += doubleArrayOf(x, y, u, v, n.toDouble())
        rama(u, v, a + (az(s) - .5) * .35, l * .84, n - 1, s + 1, ab)
        if (n > 0) { rama(u, v, a + ab, l * .55, n - 2, s + 31, ab); rama(u, v, a - ab, l * .55, n - 2, s + 57, ab) }
    }
    for (i in 0 until 9) rama(0.0, 0.0, .05 + i * .185, 17 + az(i) * 13, 6, i * 100, .95)
}
private val CEREZO: List<DoubleArray> = ArrayList<DoubleArray>().also { o ->
    fun r(x: Double, y: Double, a: Double, l: Double, n: Int, s: Int) {
        if (n < 0) return
        val u = x + cos(a) * l; val v = y + sin(a) * l
        o += doubleArrayOf(x, y, u, v, n.toDouble())
        r(u, v, a + (az(s) - .5) * .5, l * .8, n - 1, s * 2 + 1)
        if (az(s + 7) > .25) r(u, v, a + (if (az(s + 3) > .5) .65 else -.6), l * .68, n - 1, s * 2 + 2)
    }
    r(0.0, 0.0, 2.75, 64.0, 5, 3)
}

private val LUZ = intArrayOf(0xff4d5e, 0xffd23f, 0x36d27c, 0x4db8ff, 0xff8ae0)
private val FIESTA = intArrayOf(0xffc93c, 0xff5d8f, 0x3ba8ff, 0x7dffb0, 0xc08bff)
private val SAKURA = intArrayOf(0xff8fbd, 0xffc2da, 0xffffff, 0xe0568a)

internal class PintorBis(private val c: Lapiz) {
    var W = 960.0; var H = 540.0; var t = 0.0; var ar = true
    lateinit var G: GeoPintor
    lateinit var st: EstadoPintor
    var hora = 12.0; var fase = 0.0; var anio = 2027
    var k0 = 0; var k1 = 0; var k2 = 0
    var tipo: Typeface? = null

    fun atras(ef: String) = when (ef) {
        "nieve" -> nieveA(); "lava" -> lavaA(); "bosque" -> bosqueA(); "luna" -> lunaA(); "marea" -> mareaA(); "petalos" -> petalosA()
        "fogata" -> fogataA(); "burbujas" -> burbujasA(); "luces" -> lucesA(); "murcielagos" -> murcielagosA(); "volantines" -> volantinesA()
        "navidad" -> navidadA(); "anionuevo" -> anionuevoA(); "lunar" -> lunarA(); else -> Unit
    }
    fun adelante(ef: String) = when (ef) {
        "nieve" -> nieveD(true); "lava" -> lavaD(); "bosque" -> bosqueD(); "luna" -> lunaD(); "marea" -> mareaD(); "petalos" -> petalosD()
        "lcd" -> lcdD(); "fogata" -> fogataD(); "burbujas" -> burbujasD(); "luces" -> lucesD(); "murcielagos" -> murcielagosD()
        "volantines" -> volantinesD(); "navidad" -> navidadD(); "anionuevo" -> anionuevoD(); "lunar" -> lunarD(); else -> Unit
    }

    // ——— piezas que se repiten ———
    private val noche get() = hora < 6.5 || hora >= 20.5
    private inline fun caen(n: Int, v: Double, f: (Int, Double, Double) -> Unit) {
        for (i in 0 until n) { val u = (t * v * (.6 + az(i)) + az(i + 50)) % 1; f(i, ((az(i + 90) * W * 1.2 + sin(t * .8 + i) * 14) % W + W) % W, u * (H + 30) - 15) }
    }
    private fun borde(e: PiezaBis, dy: Double = 0.0) { for (i in 0 until e.n) c.l(e.px[i], e.py[i] + dy) }
    private inline fun cuelga(e: PiezaBis, n: Int, f: (Double, Double, Int) -> Unit) { for (i in 0 until n) { val j = floor((i + .5) / n * e.n).toInt().coerceIn(0, e.n - 1); f(e.px[j], e.py[j], i) } }
    private fun yEn(e: PiezaBis, x: Double): Double? { for (j in 1 until e.n) if (x <= e.px[j]) { val d = e.px[j] - e.px[j - 1]; val u = if (d == 0.0) 0.0 else (x - e.px[j - 1]) / d; return e.py[j - 1] + u * (e.py[j] - e.py[j - 1]) }; return null }
    private fun env(x: Double) = (x % W + W) % W

    private fun hojita(x: Double, y: Double, r: Double, a: Double, k: Int) {
        val s = sin(a); val o = cos(a); c.nuevo(); c.m(x, y)
        val ax = r * .8; val ay = r * .7; val bx = r * 1.7
        c.q(x + ax * o + ay * s, y + ax * s - ay * o, x + bx * o, y + bx * s); c.q(x + ax * o - ay * s, y + ax * s + ay * o, x, y); c.llena(k)
    }
    private fun flor(x: Double, y: Double, r: Double, k: Int, a: Double = 0.0) {
        for (i in 0 until 5) { val g = a + i * TAU / 5; c.punto(x + cos(g) * r * .6, y + sin(g) * r * .6, r * .5, k) }
        c.punto(x, y, r * .24, 0xffd75e.o)
    }
    private fun estrella(x: Double, y: Double, r: Double, k: Int) { c.nuevo(); for (i in 0 until 10) { val a = i * PI / 5 - PI / 2; val q = if (i % 2 == 1) r * .45 else r; c.l(x + cos(a) * q, y + sin(a) * q) }; c.cierra(); c.llena(k) }
    private fun pez(x: Double, y: Double, r: Double, d: Double, k: Int, kk: Int, tt: Double) {
        val q = sin(tt * 9) * r * .3; c.nuevo(); c.m(x - d * r * .8, y); c.l(x - d * r * 1.7, y - r * .6 + q); c.l(x - d * r * 1.5, y + q); c.l(x - d * r * 1.7, y + r * .6 + q); c.llena(kk)
        c.ovalo(x, y, r * 1.1, r * .62, k); c.ovalo(x - d * r * .1, y, r * .17, r * .56, kk); c.punto(x + d * r * .6, y - r * .12, r * .17, -1); c.punto(x + d * r * .65, y - r * .12, r * .09, 0x10151f.o)
    }
    private val kx = DoubleArray(9)
    private fun alga(x: Double, y: Double, h: Double, k: Int, i: Int, s: Double = 1.0) {
        for (j in 0..8) kx[j] = x + sin(t * 1.1 + j * .55 + i) * j * 1.9
        c.nuevo(); for (j in 0..8) c.l(kx[j] - 4.5 * (1 - j / 8.0), y - s * h * j / 8); for (j in 8 downTo 0) c.l(kx[j] + 4.5 * (1 - j / 8.0), y - s * h * j / 8); c.llena(k)
        if (h > 38) for (j in 1 until 8 step 2) hojita(kx[j], y - s * h * j / 8, min(9.0, h * .14) * (1.15 - j / 10.0), (if (j % 4 == 1) -.6 else PI + .6) + if (s < 0) (if (j % 4 == 1) 1.1 else -1.1) else 0.0, k)
    }
    private fun ola(y: Double, a: Double, tt: Double, l: Double, yb: Double) { c.nuevo(); c.m(0.0, yb); var x = 0.0; while (x <= W + 8) { c.l(x, y + sin(x / l + tt) * a + sin(x / l * 2.3 - tt * .7) * a * .4); x += 8 }; c.l(W + 8, yb); c.cierra() }
    private fun cresta(y: Double, a: Double, l: Double, tt: Double) {
        c.nuevo(); c.m(0.0, y + 400); var x = -l + ((tt % l) + l) % l - l
        while (x < W + l) { c.l(x, y); c.q(x + l * .5, y + a * 1.7, x + l * .86, y - a * .25); c.q(x + l * .97, y - a * .75, x + l, y); x += l }
        c.l(W + l, y + 400); c.cierra()
    }
    private fun llama(x: Double, y: Double, w: Double, h: Double, tt: Double, s: Double, k: Int) {
        c.nuevo(); c.m(x - w, y); val n = 7
        for (i in 0..n) { val u = i / n.toDouble(); val e = sin(u * PI); val p = if (i % 2 == 1) 1.0 else .55; val yy = y - h * e * p * (.82 + .25 * sin(tt * 7 + i * 2.1 + s)); val xx = x - w + u * 2 * w + sin(tt * 4 + i + s) * w * .07; if (i > 0) c.q(x - w + (u - .5 / n) * 2 * w, y - h * e * p * .35, xx, yy) else c.l(xx, yy) }
        c.l(x + w, y); c.q(x, y + h * .12, x - w, y); c.llena(k)
    }
    private fun nube(x: Double, y: Double, r: Double, k: Int) {
        // Una sola silueta: si no, los círculos semitransparentes se notan unos sobre otros.
        c.nuevo(); c.m(x - 2.6 * r, y + .9 * r); c.q(x - 2.7 * r, y + .1 * r, x - 1.8 * r, y + .1 * r); c.q(x - 1.5 * r, y - .6 * r, x - .9 * r, y - .4 * r); c.q(x - .3 * r, y - 1.4 * r, x + .7 * r, y - .6 * r)
        c.q(x + 1.6 * r, y - .8 * r, x + 1.8 * r, y); c.q(x + 2.8 * r, y + .1 * r, x + 2.6 * r, y + .9 * r); c.cierra(); c.llena(k)
    }
    private fun lunaLlena(x: Double, y: Double, r: Double) {
        c.halo(x, y, r * 3.2, 0xcfc8ff, .42); c.punto(x, y, r, 0xfff3cf.o)
        for (q in CRATERES) c.punto(x + q[0] * r, y + q[1] * r, q[2] * r, 0xe6d3a4.o)
        val f = ((fase % 1) + 1) % 1; val e = cos(f * TAU); val s = if (e < 0) -PI else PI
        c.nuevo(); if (f < .5) { c.arco(x, y, r + 1, r + 1, PI / 2, PI); c.arco(x, y, abs(e) * r + .01, r + 1, -PI / 2, s) } else { c.arco(x, y, r + 1, r + 1, -PI / 2, PI); c.arco(x, y, abs(e) * r + .01, r + 1, PI / 2, s) }
        c.llena(al(0x14123e, .93))
    }
    private fun murcielago(x: Double, y: Double, z: Double, q: Double, k: Int) = c.en(x, y) {
        val a = sin(q) * z * .7; c.nuevo(); c.m(0.0, -z * .2); c.q(z, -z - a, z * 2.2, -a); c.q(z * 1.4, 0.0, z, z * .5); c.q(z * .4, 0.0, 0.0, z * .6)
        c.q(-z * .4, 0.0, -z, z * .5); c.q(-z * 1.4, 0.0, -z * 2.2, -a); c.q(-z, -z - a, 0.0, -z * .2); c.llena(k)
    }
    private fun rayo(x: Double, a: Double, b: Double, d: Double, e: Double, yb: Double, k: Int, op: Double) { c.nuevo(); c.m(x + a, 0.0); c.l(x + b, 0.0); c.l(x + d, yb); c.l(x + e, yb); c.llena(c.deg(0.0, 0.0, 0.0, yb, 0.0, al(k, op), 1.0, al(k, 0.0))) }
    private fun velo(a: Int, b: Int) = c.caja(0.0, 0.0, W, H, c.deg(0.0, 0.0, 0.0, H, 0.0, a, 1.0, b))
    private fun gaviota(x: Double, y: Double, a: Double) { c.nuevo(); c.m(x - 11, y - a); c.q(x - 4, y - 5, x, y); c.q(x + 4, y - 5, x + 11, y - a); c.raya(-1, 2.4) }
    private fun velero(x: Double, y: Double, giro: Double, z: Double) = c.en(x, y, giro, z, z) {
        c.nuevo(); c.m(4.0, -78.0); c.l(14.0, -78.0); c.q(38.0, -74.0, 42.0, -50.0); c.l(4.0, -50.0); c.llena(-1)
        c.nuevo(); c.m(4.0, -45.0); c.l(42.0, -45.0); c.q(38.0, -20.0, 14.0, -17.0); c.l(4.0, -17.0); c.llena(0xff6b4a.o); c.caja(-3.0, -80.0, 5.0, 72.0, 0x5a2b18.o)
        c.nuevo(); c.m(-34.0, -10.0); c.l(38.0, -10.0); c.q(26.0, 14.0, 8.0, 14.0); c.l(-14.0, 14.0); c.q(-28.0, 8.0, -34.0, -10.0); c.llena(0x8a4227.o)
    }

    // ——— Nieve ———
    private fun nieveA() { velo(al(0xcfeaff, if (ar) .33 else .13), al(0xffffff, if (ar) .4 else .06)); caen(if (ar) 110 else 60, .13) { i, x, y -> c.punto(env(x + st.v * 30), y, 1.2 + az(i + 9) * 2.4, al(0xffffff, .55 + az(i) * .45)) } }
    private fun nieveD(monito: Boolean) {
        val q = st.q; c.redondo = true
        G.cuelgan.forEachIndexed { n, e ->
            c.nuevo(); borde(e); for (i in e.n - 1 downTo 0) c.l(e.px[i], e.py[i] - 3 - q * 4 * az(i + n * 9)); c.llena(-1)
            var x = e.x + 6; var i = 0
            while (x < e.x + e.w - 5) {
                yEn(e, x)?.let { y -> val l = (6 + az(i * 3 + n) * (if (e.w > 150) 30 else 24)) * q; val w = 2.4 + az(i + n) * 2.6
                    c.nuevo(); c.m(x - w, y - 1); c.q(x - w * .4, y + l * .5, x, y + l); c.q(x + w * .4, y + l * .5, x + w, y - 1); c.llena(if (i % 2 == 0) 0xf4fbff.o else al(0xbfe6fb, .95)) }
                x += 9 + az(i + n) * 9; i++
            }
        }
        G.sobre.forEachIndexed { n, e ->
            val m = e.n
            fun h(i: Int) = -(q * (if (e.w < 90) 7 else 11) * (.55 + .45 * sin(e.px[i] * .055 + n) + .35 * sin(e.px[i] * .13 + n * 2)) + 3) * min(1.0, min((i + .6) / 2, (m - i - .4) / 2.2))
            c.nuevo(); borde(e, 5.0); for (i in m - 1 downTo 0) c.l(e.px[i], e.py[i] + h(i)); c.llena(0xa9d4ef.o)
            c.nuevo(); for (i in 0 until m) c.l(e.px[i], e.py[i] + 1.5 + sin(e.px[i] * .2) * 1.6); for (i in m - 1 downTo 0) c.l(e.px[i], e.py[i] + h(i)); c.llena(-1)
        }
        if (st.caer > 0) (G.sobre + G.cuelgan).forEachIndexed { n, e -> for (i in 0 until (e.w / 14).toInt()) { val u = 1 - st.caer; c.punto(e.x + az(i + n * 7) * e.w + st.v * 60 * u * az(i), e.py[0] + u * u * 150 * (.5 + az(i + 4)), 2 + az(i) * 4.5, al(0xffffff, st.caer)) } }
        if (ar) {
            fun suelo(b: Double, k: Int, y: (Double) -> Double) { c.nuevo(); c.m(0.0, G.hb + 6); var x = 0.0; while (x <= W + 10) { c.l(x, G.hb - y(x)); x += 10 }; c.l(W + 10, G.hb + 6); c.llena(k) }
            suelo(5.0, 0xd3eafa.o) { x -> 5 + q * 13 + sin(x * .012) * 6 + sin(x * .031 + 2) * 4 }
            suelo(0.0, -1) { x -> q * 11 + sin(x * .017 + 1) * 5 }
            if (monito && q > .35) { val z = min(1.0, (q - .35) * 2); c.en(W * .622, G.hb - 6, 0.0, z, z) {
                c.punto(2.0, -21.0, 25.0, 0xcfe6f7.o); c.punto(2.0, -58.0, 18.0, 0xcfe6f7.o); c.punto(0.0, -22.0, 24.0, -1); c.punto(0.0, -59.0, 17.0, -1); c.caja(-15.0, -47.0, 30.0, 7.0, k0.o); c.caja(6.0, -46.0, 8.0, 20.0, k0.o)
                val n = 0x23344a.o; c.punto(-5.0, -62.0, 2.1, n); c.punto(6.0, -62.0, 2.1, n); c.punto(1.0, -27.0, 2.0, n); c.punto(1.0, -17.0, 2.0, n)
                c.nuevo(); c.m(1.0, -58.0); c.l(17.0, -55.0); c.l(1.0, -53.0); c.llena(0xff8a2b.o); c.linea(-20.0, -30.0, -39.0, -44 + sin(t * 3) * 4, 0x6b4a34.o, 3.0); c.linea(20.0, -30.0, 38.0, -40.0, 0x6b4a34.o, 3.0) } }
        }
        val z = .5 + q * .75
        fun esquina(x: Double, y: Double, a: Double, b: Double) = c.en(x, y, 0.0, a * z, b * z) { for (r in ESCARCHA) c.linea(r[0], r[1], r[2], r[3], al(0xffffff, .16 + q * .36), .8 + r[4] * .28) }
        if (ar) { esquina(W, 0.0, -1.0, 1.0); esquina(W, G.hb, -1.0, -1.0) } else { esquina(0.0, H, 1.0, -1.0); esquina(W, H, -1.0, -1.0) }
        for (i in 0 until if (ar) 11 else 6) { val u = (t * .17 * (.7 + az(i)) + az(i + 40)) % 1; c.halo(env(az(i + 2) * W + sin(t + i) * 40 + st.v * 150), u * (H + 60) - 30, 9 + az(i) * 13, 0xffffff, .6) }
        c.redondo = false
    }

    // ——— Lava: sube con el calor de verdad ———
    private val calor get() = ((MundoBis.grados - 30) / 18).coerceIn(0.0, 1.0)
    private fun lavaA() {
        val q = calor
        if (ar) {
            val y = G.hb - 20 - q * 95; c.caja(0.0, 0.0, W, G.hb, c.deg(0.0, G.hb, 0.0, y - 190, 0.0, al(0xff6a1f, .87), .5, al(0xc2210e, .47), 1.0, al(0xc2210e, 0.0)))
            for (j in 0..2) { ola(y + intArrayOf(0, 12, 25)[j] * (.6 + q), intArrayOf(13, 9, 7)[j] * (.6 + q * .7), t * (.6 + j * .25) * (if (j % 2 == 1) -1 else 1), 70.0 - j * 12, G.hb + 8); c.llena(intArrayOf(0xff3d0a, 0xff8a1f, 0xffd257)[j].o) }
            for (i in 0 until 9) { val x = (az(i) * W + t * 7 * (1 + az(i + 4))) % (W + 140) - 70; val yy = y + 30 + az(i + 3) * 30 + sin(t + i) * 3; val w = 34 + az(i + 8) * 46; c.nuevo(); for (j in 0 until 8) { val a = j / 8.0 * TAU; val r = .75 + az(i * 9 + j) * .4; c.l(x + cos(a) * w * r, yy + sin(a) * w * .27 * r) }; c.cierra(); c.llena(0x2a0d08.o); c.caja(x - w * .5, yy - w * .12, w * .7, 3.0, 0x5a1c0e.o) }
        }
        c.mezcla(SUMA)
        for (i in 0 until if (ar) 44 else 20) { val u = (t * (.1 + q * .12) * (.6 + az(i)) + az(i + 20)) % 1; val x = az(i + 5) * W + sin(t * 1.5 + i) * 22 + st.v * 40 * u; val y = if (ar) G.hb - u * H * 1.05 else 16 + u * H * .8; val r = 1.2 + az(i + 2) * 2.6; c.halo(x, y, r * 4.5, 0xff7a1f, .55 * (1 - u)); c.punto(x, y, r, al(0xffe08a, 1 - u)) }
        c.mezcla(null)
    }
    private fun lavaD() {
        val q = calor; val pu = .65 + .35 * sin(t * 1.8); val lx = DoubleArray(8); val ly = DoubleArray(8)
        G.sobre.forEachIndexed { n, e -> if (!e.base) {
            c.c.save(); c.c.clipRect(e.x.toFloat(), e.y.toFloat(), (e.x + e.w).toFloat(), (e.y + e.h).toFloat())
            val nn = if (e.w > 200) 7 else 2
            for (i in 0 until nn) {
                val j0 = floor(e.n * (.3 + .7 * (i + .5) / nn)).toInt().coerceIn(0, e.n - 1); var x = e.px[j0]; var y = e.py[j0]; var a = 1.9 + az(i + n * 5) * .9; lx[0] = x; ly[0] = y; val m = if (q > .5) 6 else 4
                for (j in 0 until m) { val l = 9 + az(i * 7 + j + n) * 13; a += (az(i * 3 + j * 5 + n) - .5) * 1.5; x += cos(a) * l; y += sin(a) * l; lx[j + 1] = x; ly[j + 1] = y }
                c.nuevo(); for (j in 0..m) c.l(lx[j], ly[j])
                c.raya(al(0xff4a12, .3 * pu), 8 * (.7 + q * .6)); c.raya(al(0xff8a1f, .9 * pu), 3.4 * (.7 + q * .6)); c.raya(al(0xfff0a0, pu), 1.3 * (.7 + q * .6))
            }
            c.c.restore(); c.nuevo(); borde(e); c.raya(al(0xff4a12, .28 * (.6 + .4 * pu)), 9.0); c.raya(al(0xffb347, .95 * (.6 + .4 * pu)), 3.0)
        } }
        G.cuelgan.forEachIndexed { n, e ->
            c.nuevo(); borde(e); for (i in e.n - 1 downTo 0) c.l(e.px[i], e.py[i] - 4); c.llena(0xff7a1f.o)
            cuelga(e, max(2, Math.round(e.w / 22).toInt())) { x, y, i ->
                val u = (t * (.16 + q * .3) * (.6 + az(i + n * 3)) + az(i * 5 + n)) % 1; val l = min(1.0, u * 1.7) * (12 + az(i + n) * 26) * (.5 + q); val w = 3 + az(i + n * 2) * 2.5
                c.nuevo(); c.m(x - w * 1.6, y - 2); c.q(x - w * .6, y + l * .3, x - w * .8, y + l); c.arco(x, y + l, w * .8, w * .8, PI, -PI); c.q(x + w * .6, y + l * .3, x + w * 1.6, y - 2); c.llena(0xff7a1f.o); c.punto(x, y + l, w * .62, 0xffd257.o)
                if (u > .6) { val v = (u - .6) / .4; c.ovalo(x, y + l + v * v * 200, w * .7, w * 1.2, 0xffd257.o) }
            }
        }
        if (!ar) { val y = G.pb; c.caja(0.0, y - 90, W, 90.0, c.deg(0.0, y - 90, 0.0, y, 0.0, al(0xff5a1f, 0.0), 1.0, al(0xff5a1f, .53))); ola(y - 10 - q * 6, 3.0, t * .8, 42.0, y + 3); c.llena(0xff3d0a.o); ola(y - 5 - q * 6, 3.0, -t, 42.0, y + 3); c.llena(0xffb347.o) }
    }

    // ——— Bosque: enredaderas que crecen, flores y luciérnagas según la hora ———
    private fun bosqueA() {
        val no = noche; val ta = !no && (hora >= 18 || hora < 8)
        c.caja(0.0, 0.0, W, H, if (no) al(0x041420, .6) else if (ta) al(0xff7a1f, .25) else al(0xd8ff8a, .11))
        if (!no && ar) { c.mezcla(PANTALLA); for (i in 0 until 5) { val x = W * (.12 + i * .17) + sin(t * .2 + i) * 16; rayo(x, 0.0, 34.0 + i * 5, -90.0 + i * 9, -190.0, H, if (ta) 0xffb35a else 0xfff6b0, .65) }; c.mezcla(null) }
        if (no) for (i in 0 until if (ar) 30 else 18) { val x = env(az(i) * W + sin(t * .35 + i * 2) * 60); val y = az(i + 7) * H * .94 + cos(t * .4 + i) * 34; val a = max(0.0, sin(t * 1.4 + i * 1.9)); c.halo(x, y, 17.0, 0xd7ff5e, a * .75); c.punto(x, y, 2.3, al(0xfbffd0, a)) }
        else caen(if (ar) 22 else 12, .07) { i, x, y -> hojita(x + st.v * 60, y, 6 + az(i) * 4, t * (1 + az(i)) + i, intArrayOf(k0, k1, 0xe8741f, 0xc9e265)[i % 4].o) }
    }
    private fun bosqueD() {
        val g = st.g; val no = noche; val v = if (no) intArrayOf(0x1f8a4a, 0x35b765, 0x7bd83f) else intArrayOf(0x3fae3a, 0x7ed03f, 0xc9e265)
        G.cuelgan.forEachIndexed { n, e -> cuelga(e, max(1, (e.w / 34).toInt())) { x0, y0, i ->
            val l = min(34 + az(i + n * 4) * 78, G.tope - y0) * g
            fun xx(s: Double) = x0 + sin(t * 1.1 + s * .03 + i + n) * s * .1 + st.v * s * .35
            c.nuevo(); c.m(x0, y0 - 3); var s = 8.0; while (s < l) { c.l(xx(s), y0 + s); s += 9 }; c.raya(0x2c6b34.o, 2.0)
            s = 5.0; var j = 0; while (s < l) { hojita(xx(s), y0 + s, 6.5 - s / l * 2, if (j % 2 == 1) .5 else 2.6, v[(i + j) % 3].o); s += 9; j++ }
        } }
        G.sobre.forEachIndexed { n, e ->
            val m = ceil(e.n * g).toInt().coerceAtMost(e.n); c.nuevo(); for (i in 0 until m) c.l(e.px[i], e.py[i] + sin(i * .9) * 2); c.raya(0x2c6b34.o, 3.0)
            for (i in 0 until m) { val b = sin(t * 1.6 + i) * .12; for (j in 0..1) hojita(e.px[i] + j * 6, e.py[i] + sin(i * .9) * 2, (7 + az(i + n) * 6) * (if (e.w < 90) .7 else 1.0), (if (j == 1) .5 - 1.3 else -2.1) + b + az(i * 3) * 1.1, v[(i + j + n) % 3].o); if (i % 7 == 4 && !e.base) flor(e.px[i], e.py[i] - 7, 6.0, if (no) 0xb9f0ff.o else -1, i.toDouble()) }
        }
        if (ar) {
            for (i in 0 until (W / 6).toInt()) { val x = i * 6 + az(i) * 4; val h = (9 + az(i + 2) * 21) * (.4 + .6 * g); val d = sin(t * 1.4 + x * .02) * 4 + st.v * 9; c.nuevo(); c.m(x - 2.4, G.hb + 4); c.q(x, G.hb - h * .5, x + d, G.hb - h); c.q(x + 2, G.hb - h * .4, x + 2.6, G.hb + 4); c.llena(v[i % 3].o) }
            for (i in 0..2) { val z = doubleArrayOf(20.0, 13.0, 17.0)[i]; val x = W * doubleArrayOf(.615, .645, .95)[i]; val y = G.hb - 2; if (no) c.halo(x, y - z * 1.5, z * 3.2, 0x5ef0ff, .5); c.caja(x - z * .22, y - z * 1.3, z * .44, z * 1.3, 0xf3ead6.o); c.nuevo(); c.arco(x, y - z * 1.2, z, z * .8, PI, PI); c.cierra(); c.llena(if (no) 0x39c7e8.o else 0xe2432e.o); c.punto(x - z * .4, y - z * 1.5, z * .14, -1); c.punto(x + z * .2, y - z * 1.7, z * .12, -1); c.punto(x + z * .55, y - z * 1.36, z * .1, -1) }
        }
        if (no) for (i in 0 until 8) { val x = env(az(i + 60) * W + sin(t * .5 + i) * 90); val y = H * (.2 + az(i + 61) * .6) + cos(t * .6 + i) * 40; val a = max(0.0, sin(t * 1.7 + i * 2.3)); c.halo(x, y, 28.0, 0xe2ff6e, a * .8); c.punto(x, y, 3.0, al(0xffffe0, a)) }
    }

    // ——— Luna: su fase de verdad y móviles de estrellas ———
    private fun lunaA() {
        c.caja(0.0, 0.0, W, H, c.deg(0.0, 0.0, 0.0, H, 0.0, al(0x0a0838, if (ar) .87 else .33), .7, al(0x2a1f7a, if (ar) .53 else .27), 1.0, al(0x5a3fb0, .27)))
        for (i in 0 until if (ar) 90 else 26) c.punto(az(i + 3) * W, az(i + 6) * H * (if (ar) .7 else 1.0), .7 + az(i) * 1.5, al(0xffffff, .25 + .75 * abs(sin(t * (.5 + az(i)) + i))))
        if (ar) {
            lunaLlena(W * .56, H * .27, 74.0); val u = (t % 7) / .9
            if (u < 1) { val x = W * (.98 - u * .5); val y = H * (.04 + u * .3); c.nuevo(); c.m(x, y); c.l(x + 120, y - 43); c.raya(al(0xffffff, 1 - u * .7), 2.5) }
            for (i in 0..2) nube((az(i) * W + t * (5 + i * 4)) % (W + 260) - 130, H * (.3 + i * .17), 20.0 + i * 9, intArrayOf(al(0x6a5bd4, .27), al(0x8a7bf0, .23), al(0x4a3fae, .4))[i])
        } else { c.mezcla(PANTALLA); for (j in 0 until 26) { val w = (90 - j * 1.6) * (.55 + .45 * sin(t * 1.3 + j * 1.7)); c.ovalo(W * .62 + sin(t + j) * 9, 20 + j * H * .75 / 26, max(8.0, w), 3.2, al(0xffeeb8, .34 * (1 - j / 30.0))) }; c.mezcla(null) }
    }
    private fun lunaD() {
        G.cuelgan.forEachIndexed { n, e -> cuelga(e, max(1, Math.round(e.w / 36).toInt())) { x0, y0, i ->
            val l = max(8.0, min(22 + az(i * 3 + n * 5) * (if (e.w > 150 && !ar) 95 else 70), G.tope - y0 - 18)); val a = sin(t * .9 + i + n * 1.7) * .09 - st.v * .35; val x = x0 + sin(a) * l; val y = y0 + cos(a) * l
            c.linea(x0, y0 - 2, x, y, al(0xd9d2ff, .6), 1.3); val z = 5 + az(i + n) * 6; c.halo(x, y, z * 3, 0xffe9a0, .4)
            if ((i + n) % 3 == 1) { c.nuevo(); c.arco(x, y + z, z, z, .6, TAU - 1.2); c.arco(x + z * .55, y + z, z * .78, z * .78, TAU - .95, -(TAU - 1.9)); c.cierra(); c.llena(0xffe9a0.o) } else estrella(x, y + z * .6, z, 0xffe9a0.o)
        } }
        G.sobre.forEachIndexed { n, e -> if (!e.base) {
            c.nuevo(); borde(e); c.raya(c.deg(e.x, 0.0, e.x + e.w, 0.0, 0.0, al(0xb7a6ff, 0.0), .5, 0xe6dcff.o, 1.0, 0xffe9a0.o), 2.4)
            val j = floor(((t * .12 + n * .3) % 1) * (e.n - 1)).toInt(); c.halo(e.px[j], e.py[j], 22.0, 0xfff3c0, .9); estrella(e.px[j], e.py[j], 7.0, -1)
        } }
        if (ar) for (i in 0 until 5) nube((az(i + 8) * W + t * (9 + i * 3)) % (W + 340) - 170, G.hb - 6, 30 + az(i) * 16, if (i % 2 == 1) al(0x8f80f0, .33) else al(0xcfc6ff, .27))
        else for (i in 0 until 4) nube((az(i + 8) * W + t * 8) % (W + 260) - 130, G.pb - 6, 17.0, al(0xa99cff, .2))
    }

    // ——— Marea: el mar detrás de las hojas; tu batería es la marea ———
    private fun mareaA() {
        val b = MundoBis.bateria
        if (!ar) {
            c.caja(0.0, 0.0, W, H, c.deg(0.0, 0.0, 0.0, H, 0.0, al(0x0c78a8, .87), .5, al(0x064a78, .93), 1.0, 0x032646.o))
            c.mezcla(PANTALLA); for (i in 0 until 5) rayo(W * (.08 + i * .22) + sin(t * .25 + i) * 26, -18.0, 22.0, 120.0, -30.0, H * .85, 0x9af2ff, .33); c.mezcla(null)
            val z = sin(t * 1.6) * 9; val s = al(0x02223c, .6)
            c.en((t * 15) % (W + 520) - 260, H * .62 + sin(t * .5) * 10, sin(t * .5) * .05) {
                c.nuevo(); c.m(150.0, 4.0); c.q(140.0, -42.0, 40.0, -44.0); c.q(-70.0, -40.0, -138.0, -6.0); c.q(-168.0, -34.0, -190.0, -30 + z); c.q(-176.0, -6.0, -160.0, 2.0); c.q(-180.0, 14.0, -184.0, 30 + z); c.q(-158.0, 24.0, -138.0, 8.0); c.q(-40.0, 44.0, 60.0, 40.0); c.q(136.0, 36.0, 150.0, 4.0); c.llena(s)
                c.nuevo(); c.m(48.0, 38.0); c.q(20.0, 66 + sin(t * 1.2) * 6, -8.0, 62.0); c.q(14.0, 46.0, 16.0, 41.0); c.llena(s); c.punto(112.0, -6.0, 2.6, 0xbfeaff.o)
            }
            val x = W + 60 - (t * 34) % (W + 240); val y = H * .55 + sin(t * .8) * 16
            for (i in 0 until 15) pez(x + az(i) * 120 - 20, y + (az(i + 20) - .5) * 54 + sin(t * 3 + i) * 3, 5 + az(i + 5) * 2, -1.0, 0xffd27a.o, 0xfff2c9.o, t + i)
            for (i in 0 until 14) { val u = (t * .08 * (.6 + az(i)) + az(i + 30)) % 1; c.aro(az(i + 9) * W + sin(t * 2 + i) * 6, H * .8 * (1 - u), 1.5 + az(i) * 3.5, al(0xdff9ff, .6), 1.4) }
            return
        }
        c.caja(0.0, 0.0, W, H, c.deg(0.0, 0.0, 0.0, H * .7, 0.0, al(0xbdf3ff, .33), 1.0, al(0xffe2b8, .33))); nube((t * 6) % (W + 200) - 100, H * .24, 20.0, al(0xffffff, .6))
        for (i in 0 until 4) gaviota((t * 20 + i * 190) % (W + 80) - 40, H * (.2 + .05 * i) + sin(t + i) * 9, sin(t * 5 + i) * 6)
        val y0 = G.hb - 34 - b * 150; val p = (G.hb - y0) / 5
        for (j in 0 until 5) {
            val y = y0 + j * p + sin(t * .9 + j) * 3; cresta(y, 7 + j * 2.6, 52.0 + j * 20, (if (j % 2 == 1) -1 else 1) * t * (9 + j * 5) + j * 31 + st.v * 26)
            c.llena(intArrayOf(0x7fdcec, 0x42bfdc, 0x1c9ac6, 0x0f77ab, 0x0a5688)[j].o); c.raya(al(0xffffff, .87), 2 + j * .5)
            if (j == 1) velero(W * .625 + sin(t * .3) * 8, y + p * .55, sin(t * 1.1) * .09 + st.v * .16, 1.15)
        }
    }
    private fun mareaD() {
        val b = MundoBis.bateria
        if (ar) {
            if (b < .3) { ola(G.hb - 30 * (1 - b), 4.0, 0.0, 130.0, G.hb + 6); c.llena(0xf0d49a.o); for (i in 0 until 5) estrella(W * (.62 + i * .085), G.hb - 15, 6.0, intArrayOf(0xff7a59, 0xffffff, 0xffb3a0)[i % 3].o) }
            else { c.c.save(); c.c.clipRect(0f, 0f, W.toFloat(), (G.hb + 7).toFloat()); cresta(G.hb - 9, 6.0, 64.0, t * 22 + st.v * 40); c.llena(0xe9fbff.o); c.c.restore()
                G.sobre.firstOrNull { !it.base }?.let { h -> val x0 = h.x + h.w; val u = (t * .45) % 1; for (i in 0 until 16) { val a = -.2 - az(i) * 1.2; val v = 60 + az(i + 4) * 70; c.punto(x0 + cos(a) * v * u * .8, G.hb - 14 + sin(a) * v * u * 1.6 + u * u * 95, (1.6 + az(i + 9) * 3) * (1 - u * .4), al(0xffffff, (1 - u) * .95)) } } }
        } else {
            arena(); for (e in G.cuelgan) { c.nuevo(); borde(e); c.raya(al(0xbff3ff, .8), 2.0) }
        }
    }
    private fun arena() { ola(G.pb - 7, 2.6, 1.0, 60.0, G.pb + 2); c.llena(0xf0d49a.o); for (i in 0..2) estrella(W * doubleArrayOf(.1, .5, .9)[i], G.pb - 9, 7.0, intArrayOf(0xff7a59, 0xffd23f, 0xff9fc0)[i].o) }

    // ——— Sakura ———
    private fun petalosA() {
        velo(al(0xffd6e8, .33), al(0xffb3d0, .2))
        if (!ar) { for (j in 0 until 5) { val w = t * .22 + j / 5.0; val u = w % 1; c.aroOvalo(W * (.2 + .62 * az(floor(w).toInt() + j * 7)), H * (.62 + .12 * az(j)), u * 90 + .1, u * 26 + .1, al(0xc23c78, (1 - u) * .5), 2.0) }; for (i in 0 until 16) hojita(env(az(i) * W + t * 7 + st.v * 90), H * (.55 + .24 * az(i + 3)) + sin(t + i) * 3, 6.0, az(i) * 6 + sin(t * .4 + i) * .5, SAKURA[if (i % 3 == 2) 3 else i % 3].o) }
        caen(if (ar) 46 else 14, .09) { i, x, y -> hojita(env(x + st.v * 170 * (.5 + az(i))), y, 4.5 + az(i) * 4.5, t * (1 + az(i)) + i, SAKURA[i % 4].o) }
    }
    private fun petalosD() {
        val q = st.q; c.redondo = true
        if (ar) c.en(W + 6, -4.0, sin(t * .7) * .012 + st.v * .02) { for (r in CEREZO) c.linea(r[0], r[1], r[2], r[3], 0x5a2c33.o, 1.5 + r[4] * 2); CEREZO.forEachIndexed { i, r -> if (r[4] < 4) { flor(r[2], r[3], 8 + az(i) * 7, SAKURA[i % 3].o, i.toDouble()); if (i % 2 == 1) flor((r[0] + r[2]) / 2, (r[1] + r[3]) / 2 + 3, 6 + az(i + 2) * 5, SAKURA[(i + 1) % 3].o, i * 2.0) } } }
        G.cuelgan.forEachIndexed { n, e -> if (e.clase != 'y') cuelga(e, max(1, Math.round(e.w / 60).toInt())) { x, y, i ->
            val l = max(10.0, min(26 + az(i + n * 3) * 52, G.tope - y - 6)); val b = sin(t * .9 + n + i) * 5 + st.v * 18; c.nuevo(); c.m(x, y - 2); c.q(x + 4, y + l * .5, x + b, y + l); c.raya(0x5a2c33.o, 2.6)
            for (j in 1..3) flor(x + b * (j / 3.0).pow(2) + (if (j % 2 == 1) 5 else -5), y + l * j / 3, 5.5 + az(i + j + n) * 4, SAKURA[(i + j + n) % 3].o, j.toDouble())
        } }
        G.sobre.forEachIndexed { n, e -> for (i in 0 until e.n) for (j in 0 until (4 * q + .5).toInt()) hojita(e.px[i] + az(i * 5 + j + n) * 15 - 7, e.py[i] - az(i * 3 + j) * 8 * q + 1, 4.6 + az(i + j) * 2.6, az(i * 7 + j) * TAU, SAKURA[(i + j) % 4].o) }
        if (ar) for (i in 0 until (150 * q).toInt()) hojita(az(i) * W, G.hb - az(i + 300) * 13 * q, 6.0, az(i + 9) * TAU, SAKURA[i % 4].o)
        if (st.caer > 0) G.sobre.forEachIndexed { n, e -> for (i in 0 until (e.w / 9).toInt()) { val u = 1 - st.caer; hojita(e.x + az(i + n) * e.w + st.d * u * 320 * (.4 + az(i + 3)), e.py[0] - sin(u * 3) * 70 * az(i + 5) + u * 40, 6.0, u * 9 + i, al(SAKURA[i % 4], st.caer)) } }
        for (i in 0 until 5) { val u = (t * .12 + az(i)) % 1; hojita(env(az(i + 4) * W - u * 190 + st.v * 140), u * (H + 40) - 20, 14.0, t * 1.4 + i, al(SAKURA[i % 2], .75)) }
        c.redondo = false
    }

    // ——— Portátil: la rejilla; el verde lo pone el lienzo entero ———
    private fun lcdD() {
        val k = al(0, .16); var x = 0.0; while (x < W) { c.caja(x, 0.0, 1.0, H, k); x += 4 }; var y = 0.0; while (y < H) { c.caja(0.0, y, W, 1.0, k); y += 4 }
        if (MundoBis.bateria < .5) c.caja(0.0, 0.0, W, H, al(0xffffff, (.5 - MundoBis.bateria) * .7))
    }

    // ——— Fogata: crece con tu racha ———
    private val rachaF get() = min(1.0, MundoBis.racha / 14.0)
    private fun fogataA() {
        val f = .85 + .1 * sin(t * 7) + .07 * sin(t * 13 + 1); val r = rachaF; val x = W * .62; c.caja(0.0, 0.0, W, H, al(0x050201, .47)); c.mezcla(SUMA)
        c.halo(x, if (ar) G.hb - 30 else 0.0, (230 + r * 250) * f, 0xff7a1f, .75); c.halo(x, if (ar) G.hb - 30 else 0.0, (110 + r * 120) * f, 0xffc04a, .6); c.mezcla(null)
        if (ar) for (i in 0 until 40) c.punto(az(i) * W, az(i + 4) * H * .45, 1.1, al(0xffffff, .3 + .5 * abs(sin(t + i))))
    }
    private fun fogataD() {
        val r = rachaF; val x = W * .62; val f = .8 + .2 * sin(t * 7)
        for (e in G.sobre) if (!(e.base && ar)) { c.ga = f; c.nuevo(); borde(e); c.raya(if (ar) c.deg(e.x, 0.0, e.x + e.w, 0.0, 0.0, al(0xff9a3a, 0.0), .6, al(0xff9a3a, .4), 1.0, 0xffc76e.o) else c.deg(0.0, 0.0, W, 0.0, .2, al(0xff9a3a, 0.0), .6, 0xffc76e.o, .95, al(0xff9a3a, 0.0)), 4.0); c.ga = 1.0 }
        if (!ar) for (e in G.cuelgan) { val d = max(0.0, 1 - abs(e.x + e.w / 2 - x) / (W * .55)); c.nuevo(); borde(e, -1.5); c.raya(al(0xffb04a, d * f), 4.0) }
        if (ar) {
            val y = G.hb - 4; val h = 30 + r * 125; val w = 30 + r * 26
            if (MundoBis.racha > 0) { llama(x, y - 12, w * 1.35, h * 1.15, t, 0.0, 0xe8390f.o); llama(x, y - 12, w, h * .9, t * 1.2, 2.0, 0xff8a1f.o); llama(x + 2, y - 12, w * .62, h * .6, t * 1.4, 4.0, 0xffd257.o); llama(x, y - 12, w * .3, h * .34, t * 1.6, 1.0, 0xfff6cf.o) } else c.halo(x, y - 10, 60.0, 0xff5a1f, .5 + .3 * sin(t * 2))
            for (i in 0..2) { val a = doubleArrayOf(-1.0, 1.0, 0.0)[i]; c.en(x + a * 17, y - 9 - (if (i == 2) 5 else 0), doubleArrayOf(.2, -.2, .04)[i]) { c.caja(-46.0, -8.0, 92.0, 16.0, 0x4a2414.o); c.caja(-32.0, -5.0, 54.0, 3.0, 0x7a4527.o); c.ovalo(if (a < 0) -44.0 else 44.0, 0.0, 5.0, 8.0, 0xd99a5b.o) } }
            for (i in 0 until 9) c.ovalo(x - 72 + i * 18, y + 3, 13.0, 9.0, if (i % 2 == 1) 0x5b5450.o else 0x79706a.o)
        }
        c.mezcla(SUMA); for (i in 0 until if (ar) min(60, 10 + MundoBis.racha * 3) else 14) { val u = (t * .24 * (.6 + az(i)) + az(i + 11)) % 1; val xx = x + (az(i + 3) - .5) * 70 + sin(t * 2 + i) * 24 * u + st.v * 110 * u; val y = if (ar) G.hb - 40 - u * H * .8 else 14 + u * H * .6; c.halo(xx, y, 8.0, 0xff8a2b, .7 * (1 - u)); c.punto(xx, y, 1.7 + az(i), al(0xffe6a0, 1 - u)) }; c.mezcla(null)
    }

    // ——— Acuario de DIPPO ———
    private fun burbujasA() {
        val pk = intArrayOf(0xff9b54, 0xffe066, 0xff6f91, 0x7df0f5); val pp = intArrayOf(0xffffff, 0xff5c4d, 0xffd6a0, 0x1f57e8)
        velo(if (ar) al(0x35d3e5, .33) else al(0x0b6a86, .75), if (ar) al(0x04395a, .8) else al(0x04283d, .92))
        c.mezcla(PANTALLA); for (i in 0 until 7) rayo(W * i / 6 + sin(t * .3 + i) * 26, -6.0, 20.0, 110.0, -20.0, if (ar) H else H * .8, 0xa8f5ff, .4); c.mezcla(null)
        for (i in 0 until if (ar) 9 else 7) { val d = if (i % 2 == 1) 1.0 else -1.0; val q = (t * (18 + i * 5) + i * 160) % (W + 120); pez(if (d > 0) q - 60 else W + 60 - q, H * (.26 + .45 * az(i + 1)) + sin(t * 1.3 + i) * 11, (if (ar) 12 else 9) + az(i) * (if (ar) 13 else 9), d, pk[i % 4].o, pp[i % 4].o, t + i) }
        if (!ar) { for (i in 0 until 20) { val u = (t * .09 * (.6 + az(i)) + az(i + 30)) % 1; c.aro(az(i + 9) * W + sin(t * 2 + i) * 7, H * .82 * (1 - u), 2 + az(i) * 5, al(0xdff9ff, .67), 1.6) }; return }
        // Un pulpito de luz pasea entre los peces.
        c.en((t * 26) % (W + 260) - 130, H * .36 + sin(t * 1.6) * 26, .28 + sin(t * 1.6) * .12) {
            c.halo(0.0, 0.0, 90.0, 0xbfe9ff, .5); c.redondo = true
            for (j in -2..2) { c.nuevo(); c.m(j * 8.0, 14.0); c.q(j * 13.0 + sin(t * 4 + j) * 6, 34.0, j * 11.0 - sin(t * 4 + j) * 7, 48.0); c.raya(0x9fd8ff.o, 8.0) }
            c.redondo = false; c.ovalo(0.0, -4.0, 30.0, 28.0, 0xd6f0ff.o); c.ovalo(-10.0, -2.0, 4.2, 6.0, 0x15233a.o); c.ovalo(10.0, -2.0, 4.2, 6.0, 0x15233a.o); c.punto(-9.0, -4.5, 1.6, -1); c.punto(11.0, -4.5, 1.6, -1)
        }
    }
    private fun burbujasD() {
        G.cuelgan.forEachIndexed { n, e -> cuelga(e, max(1, (e.w / 46).toInt())) { x, y, i -> alga(x, y - 3, min(14 + az(i + n) * 22, G.tope - y), intArrayOf(0x1cb58a, 0x5fe0a8, 0x0d8a78)[(i + n) % 3].o, i + n, -1.0) } }
        if (ar) { for (i in 0 until 26) alga(W * (i + .5) / 26 + az(i) * 20, G.hb + 4, 22 + az(i + 3) * 52, intArrayOf(0x1cb58a, 0x5fe0a8, 0xff7a9c, 0xffb347)[i % 4].o, i); ola(G.hb - 7, 3.0, 0.0, 80.0, G.hb + 8); c.llena(0xffdf9e.o); c.nuevo(); var x = 0.0; while (x <= W + 8) { c.l(x, 5 + sin(x / 40 + t * 1.5) * 3); x += 8 }; c.raya(al(0xffffff, .67), 3.0) }
        else { for (i in 0 until 16) alga(W * (i + .5) / 16 + az(i) * 18, G.pb + 3, 9 + az(i + 4) * 13, intArrayOf(0x1c9c77, 0x46c98f, 0xff7a9c)[i % 3].o, i); arena() }
        G.sobre.forEachIndexed { n, e -> if (!e.base) for (i in 0 until e.n step 3) { val r = 3 + az(i + n) * 6; burbuja(e.px[i], e.py[i] - r * .3, r) } }
        for (i in 0 until if (ar) 9 else 5) { val u = (t * .08 * (.6 + az(i)) + az(i + 30)) % 1; burbuja(az(i + 5) * W + sin(t + i) * 22 + st.v * 60, H * (1.08 - u * 1.2), 11 + az(i) * 20) }
    }
    private fun burbuja(x: Double, y: Double, r: Double) { c.punto(x, y, r, al(0xc8f8ff, .16)); c.aro(x, y, r, al(0xeaffff, .67), 1.8); c.punto(x - r * .38, y - r * .42, r * .18, al(0xffffff, .85)) }

    // ——— Salón: neón en los bordes ———
    private fun lucesA() {
        c.caja(0.0, 0.0, W, H, al(0x12042c, .8)); val y0 = if (ar) H * .5 else 0.0
        if (ar) { val x = W * .62; val r = 120.0; c.nuevo(); c.arco(x, y0, r, r, PI, PI); c.cierra(); c.llena(c.deg(0.0, y0 - r, 0.0, y0, 0.0, 0xffd23e.o, 1.0, 0xff3ea5.o)); for (i in 0 until 6) { val yy = 8 + i * 17.0; val m = kotlin.math.sqrt(max(0.0, r * r - (yy - 8 + i) * (yy - 8 + i))) + 1; c.caja(x - m, y0 - yy, m * 2, 8.0 - i, 0x1a0a38.o) } }
        val h = (if (ar) H else H * .8) - y0
        for (i in 0 until 12) { val u = ((i + (t * .8) % 1) / 12).pow(2.2); val y = y0 + u * h; c.linea(0.0, y, W, y, al(0xff3ea5, if (ar) u * .9 + .1 else (1 - u) * .6), 2.0) }
        for (i in -14..14) c.linea(W / 2 + i * (if (ar) 16 else 80) - st.v * 20, y0, W / 2 + i * (if (ar) 100 else 20) - st.v * 20, y0 + h, al(0x2be9ff, .65), 2.0)
    }
    private fun lucesD() {
        c.redondo = true
        fun neon(k: Int, n: Int) { val a = if (sin(t * 1.7 + n * 3) > .985) .55 else 1.0; c.raya(al(k, .16 * a), 15.0); c.raya(al(k, .3 * a), 8.0); c.raya(al(k, a), 3.4); c.raya(al(0xffffff, .85 * a), 1.3) }
        G.sobre.forEachIndexed { n, e -> c.nuevo(); borde(e); if (!e.base) c.l(e.x + e.w, min(e.y + e.h, G.hb)); neon(if (e.base || n % 2 == 1) 0xff3ea5 else 0x2be9ff, n) }
        G.cuelgan.forEachIndexed { n, e -> c.nuevo(); c.m(e.x, e.y); borde(e); neon(if (e.elegido) 0xffd23e else intArrayOf(0xff3ea5, 0x2be9ff, 0xa65cff)[n % 3], n + 5) }
        val y = if (ar) G.hb - 5 else 14.0
        for (i in 0 until (W / 26).toInt() + 1) { val on = Math.floorMod(i - floor(t * 5).toInt(), 4) == 0; val z = intArrayOf(0xffd23e, 0xff3ea5, 0x2be9ff)[i % 3]; if (on) c.halo(i * 26.0 + 13, y, 17.0, z, .8); c.punto(i * 26.0 + 13, y, if (on) 5.5 else 3.5, al(z, if (on) 1.0 else .45)) }
        c.redondo = false
    }

    // ——— Noche de murciélagos ———
    private fun murcielagosA() {
        c.caja(0.0, 0.0, W, H, al(0x1a0730, .67)); if (ar) { c.halo(W * .55, H * .27, 220.0, 0xff9f3a, .5); c.punto(W * .55, H * .27, 64.0, 0xffc46b.o); c.punto(W * .53, H * .25, 13.0, 0xeda64e.o); c.punto(W * .575, H * .31, 9.0, 0xeda64e.o) }
        for (i in 0 until if (ar) 11 else 5) { val x = (t * (38 + i * 7) * (if (i % 2 == 1) 1 else -1) + i * 230) % (W + 120); murcielago((x + W + 120) % (W + 120) - 60, H * (.12 + .5 * az(i)) + sin(t * 2 + i) * 16, 9 + az(i) * 10, t * 9 + i, 0x0b0314.o) }
        for (i in 0 until 4) nube((az(i) * W + t * (9 + i * 3)) % (W + 320) - 160, if (ar) G.hb - 26 else H * .72, 34.0, al(0xb79bd5, .2))
    }
    private fun murcielagosD() {
        fun tela(x: Double, y: Double, a: Double, b: Double, r: Double) = c.en(x, y, 0.0, a, b) {
            for (i in 0..5) { val g = i / 5.0 * PI / 2; c.linea(0.0, 0.0, cos(g) * r, sin(g) * r, al(0xefe6ff, .73), 1.4) }
            for (j in 1 until 6) { val q = r * j / 6; c.nuevo(); c.m(q, 0.0); for (i in 1..5) { val g = i / 5.0 * PI / 2; c.q(cos(g - .157) * q * .86, sin(g - .157) * q * .86, cos(g) * q, sin(g) * q) }; c.raya(al(0xefe6ff, .73), 1.4) }
        }
        if (ar) tela(W, 0.0, -1.0, 1.0, 150.0) else { tela(W, G.pb, -1.0, -1.0, 95.0); tela(0.0, G.pb, 1.0, -1.0, 70.0) }
        G.cuelgan.forEachIndexed { n, e -> if (ar || n % 2 == 0) {
            val j = floor(e.n * .45).toInt(); val x0 = e.px[j]; val y0 = e.py[j]; val l = max(6.0, min(40 + 34 * sin(t * .8 + n * 2) + (if (ar) 0 else 20), G.tope - y0 - 24)); val x = x0 + sin(t + n) * 4 + st.v * 16; val y = y0 + l; val k = 0x0b0314.o
            c.linea(x0, y0 - 2, x, y, al(0xefe6ff, .8), 1.3); for (i in 0 until 4) for (s in intArrayOf(-1, 1)) { c.nuevo(); c.m(x, y + 7); c.q(x + s * 13, y - 3 + i * 5, x + s * (15 + i), y + 8 + i * 5 + sin(t * 8 + i) * 1.5); c.raya(k, 2.0) }
            c.punto(x, y + 8, 8.0, k); c.punto(x, y + 17, 5.0, k); c.punto(x - 2, y + 18, 1.3, 0xff9f3a.o); c.punto(x + 2, y + 18, 1.3, 0xff9f3a.o)
        } }
        if (ar) for (i in 0..2) {
            val z = doubleArrayOf(30.0, 20.0, 24.0)[i]; val x = W * doubleArrayOf(.63, .68, .955)[i]; val y = G.hb - z * .75; val f = .75 + .25 * sin(t * 6 + i * 2); c.halo(x, y, z * 2.8, 0xff8a1f, .5 * f)
            for (j in 0..2) for (s in intArrayOf(-1, 1)) c.ovalo(x + s * z * (.62 - j * .31), y, z * .48, z * .76, intArrayOf(0xd9540d, 0xff7a1f, 0xff962e)[j].o)
            c.caja(x - z * .1, y - z * 1.05, z * .2, z * .36, 0x3f6b23.o); val k = al(0xffe98a, f)
            for (s in intArrayOf(-1, 1)) { c.nuevo(); c.m(x + s * z * .18, y - z * .08); c.l(x + s * z * .52, y - z * .08); c.l(x + s * z * .38, y - z * .42); c.llena(k) }
            c.nuevo(); c.m(x - z * .55, y + z * .14); for (j in 0..6) c.l(x - z * .55 + j * z * .183, y + z * (if (j % 2 == 1) .3 else .16)); c.q(x, y + z * .72, x - z * .55, y + z * .14); c.llena(k)
        }
    }

    // ——— Volantines y guirnaldas ———
    private fun volantinesA() {
        if (!ar) return
        val q = intArrayOf(k0, k1, k2, 0xffffff)
        for (i in 0 until 6) {
            val x = W * (.36 + .12 * i) + sin(t * .7 + i * 2) * 24 + st.v * 40; val y = H * (.16 + .38 * az(i + 2)) + cos(t * .9 + i) * 15; val z = 24 + az(i) * 15
            c.nuevo(); c.m(x, y); c.q(x - 50, y + 140, W * .4 + i * 40, G.hb); c.raya(al(0xffffff, .6), 1.3)
            c.en(x, y, .35 * sin(t + i) + .3) {
                fun tri(j: Int, a: Double, b: Double, d: Double, e: Double) { c.nuevo(); c.m(0.0, 0.0); c.l(a * z, b * z); c.l(d * z, e * z); c.llena(q[(i + j) % 4].o) }
                tri(0, 0.0, -1.0, 1.0, 0.0); tri(1, 1.0, 0.0, 0.0, 1.25); tri(2, 0.0, 1.25, -1.0, 0.0); tri(3, -1.0, 0.0, 0.0, -1.0)
                c.nuevo(); c.m(0.0, z * 1.25); c.b(z * sin(t * 3), z * 2, -z * sin(t * 3), z * 2.7, z * .3, z * 3.4); c.raya(q[i % 4].o, 3.0)
            }
        }
    }
    private fun volantinesD() {
        val q = intArrayOf(k0, 0xffffff, k1, k2)
        fun guirnalda(x0: Double, y0: Double, x1: Double, y1: Double, b: Double, n: Int, z: Double) {
            fun y(u: Double) = y0 + (y1 - y0) * u + sin(u * PI) * (b + sin(t * 1.3 + x0) * 3)
            c.nuevo(); for (i in 0..20) c.l(x0 + (x1 - x0) * i / 20, y(i / 20.0)); c.raya(0xf3e6cf.o, 2.0)
            for (i in 0 until n) { val u = (i + .5) / n; val x = x0 + (x1 - x0) * u; val s = sin(t * 2.6 + i) * z * .16 + st.v * z * .6; c.nuevo(); c.m(x - z * .5, y(u)); c.l(x + z * .5, y(u)); c.l(x + s, y(u) + z * 1.25); c.llena(q[i % 4].o) }
        }
        if (ar) { val x = G.cuelgan.firstOrNull()?.let { it.x + it.w - 20 } ?: 0.0; guirnalda(x, -4.0, W * .8, -6.0, 40.0, 8, 21.0); guirnalda(W * .78, -6.0, W + 10, -4.0, 34.0, 6, 21.0); G.sobre.firstOrNull { !it.base }?.let { e -> guirnalda(e.x - 4, e.y - 2, e.x + e.w * .82, e.y - 2, 9.0, 18, 13.0) } }
        else if (G.cuelgan.isNotEmpty()) guirnalda(-4.0, G.tope - 34, W + 4, G.tope - 34, 12.0, 22, 15.0)
    }

    // ——— Navidad ———
    private fun foquito(x: Double, y: Double, i: Int, z: Double) { val k = LUZ[i % 5]; val on = sin(t * 2.4 + i * 1.9) > -.2; c.halo(x, y + z, z * 4.4, k, if (on) .6 else .32); c.caja(x - z * .4, y - 1, z * .8, z * .6, 0x1c5a3a.o); c.ovalo(x, y + z * 1.2, z * .72, z * 1.1, al(k, if (on) 1.0 else .65)); c.punto(x - z * .2, y + z * .8, z * .2, al(0xffffff, .73)) }
    private fun navidadA() {
        velo(al(0x06183f, .8), al(0x0e3a5a, .33))
        if (ar) {
            for (i in 0 until 60) c.punto(az(i + 3) * W, az(i + 6) * H * .5, .8 + az(i) * 1.4, al(0xffffff, .3 + .7 * abs(sin(t * (.5 + az(i)) + i))))
            val x = W * .6; val y = H * .13; val r = 30 * (1 + .08 * sin(t * 2)); c.halo(x, y, 80.0, 0xffe9a0, .7); c.nuevo(); for (i in 0 until 16) { val a = i * TAU / 16 - PI / 2; val q = if (i % 2 == 1) r * .16 else if (i % 4 != 0) r * .45 else r; c.l(x + cos(a) * q, y + sin(a) * q) }; c.cierra(); c.llena(0xfff6cf.o)
        }
        caen(if (ar) 90 else 44, .09) { i, x, y -> c.punto(env(x + st.v * 30), y, 1.2 + az(i + 9) * 2.2, al(0xffffff, .5 + az(i) * .5)) }
    }
    private fun navidadD() {
        nieveD(false); var n = 0
        fun tira(e: PiezaBis, s: Double, z: Double) { c.nuevo(); for (i in 0 until e.n) c.l(e.px[i], e.py[i] + 5 + abs(sin(i * .52)) * s); c.raya(0x1c5a3a.o, 2.4); for (i in 0 until e.n step 2) foquito(e.px[i], e.py[i] + 5 + abs(sin(i * .52)) * s, n++, z) }
        for (e in G.sobre) if (!e.base) tira(e, 7.0, 4.4)
        G.cuelgan.forEachIndexed { m, e -> if (e.clase == 'y') tira(e, 8.0, 4.6) else cuelga(e, max(1, Math.round(e.w / 62).toInt())) { x0, y0, i ->
            val l = max(8.0, min(24 + az(i + m * 3) * 46, G.tope - y0 - 24)); val a = sin(t * 1.1 + i + m * 1.3) * .1 - st.v * .4; val x = x0 + sin(a) * l; val y = y0 + cos(a) * l; c.linea(x0, y0 - 2, x, y, 0xffe9a0.o, 1.6)
            when ((i + m) % 4) {
                2 -> { c.halo(x, y + 9, 24.0, 0xffd23f, .5); estrella(x, y + 10, 12.0, 0xffd23f.o) }
                3 -> c.en(x + 4, y) { c.redondo = true; c.nuevo(); c.m(0.0, 24.0); c.l(0.0, 10.0); c.arco(-9.0, 10.0, 9.0, 9.0, 0.0, -PI); c.raya(-1, 8.0); c.redondo = false; c.punteada(0xe63946.o, 8.0, 6.0, 8.0) }
                else -> esfera(x, y + 11, 11.0, if ((i + m) % 4 == 0) 0xe63946 else 0x2a9d8f, i + m)
            }
        } }
        if (ar) {
            val x = W * .64; val y = G.hb - 8; c.halo(x, y - 60, 120.0, 0xffd98a, .35); c.caja(x - 7, y - 16, 14.0, 18.0, 0x6b3f22.o)
            for (j in 0..2) {
                val w = doubleArrayOf(46.0, 37.0, 27.0)[j]; val u = doubleArrayOf(0.0, 34.0, 64.0)[j]; val h = doubleArrayOf(46.0, 42.0, 36.0)[j]
                c.nuevo(); c.m(x - w, y - 12 - u); c.q(x - w * .35, y - 20 - u, x, y - 14 - u - h); c.q(x + w * .35, y - 20 - u, x + w, y - 12 - u); c.q(x, y - 2 - u, x - w, y - 12 - u); c.llena(intArrayOf(0x0f6b45, 0x148354, 0x1a9a63)[j].o)
                c.nuevo(); c.m(x - w, y - 12 - u); c.q(x - w * .5, y - 18 - u, x - w * .55, y - 23 - u); c.q(x - w * .75, y - 17 - u, x - w, y - 12 - u); c.llena(al(0xffffff, .87)); for (i in 0 until 4 - j) foquito(x - w * .6 + (i + .5) * w * 1.2 / (4 - j), y - 22 - u + sin(i * 3.0) * 3, i + j * 2, 3.0)
            }
            c.halo(x, y - 124, 34.0, 0xffe9a0, .8); estrella(x, y - 124, 13.0, 0xffd23f.o)
            fun regalo(a: Double, w: Double, h: Double, q: Int, z: Int) { c.caja(x + a, y - h + 4, w, h, q.o); c.caja(x + a + w / 2 - 3, y - h + 4, 6.0, h, z.o); c.caja(x + a, y - h * .62 + 4, w, 5.0, z.o); c.ovalo(x + a + w / 2 - 6, y - h, 7.0, 4.0, z.o); c.ovalo(x + a + w / 2 + 6, y - h, 7.0, 4.0, z.o) }
            regalo(-62.0, 30.0, 24.0, 0xe63946, 0xffd23f); regalo(44.0, 34.0, 28.0, 0x2a7de1, 0xffffff); regalo(78.0, 22.0, 19.0, 0xffd23f, 0xe63946)
        }
    }
    private fun esfera(x: Double, y: Double, r: Double, k: Int, i: Int) {
        c.caja(x - r * .22, y - r * 1.25, r * .44, r * .35, 0xe9c46a.o); c.punto(x, y, r, k.o); c.halo(x - r * .3, y - r * .35, r * .8, 0xffffff, .75); c.nuevo()
        if (i % 2 == 1) for (j in 0..6) c.l(x - r * .92 + j * r * .307, y + (if (j % 2 == 1) -.1 else .3) * r) else { c.m(x - r, y); c.l(x + r, y) }; c.raya(al(0xffffff, .67), r * .18)
    }

    // ——— Año Nuevo ———
    private fun ciudad(y: Double, s: Int, a: Double) {
        var i = 0; var x = 0.0
        while (x < W) {
            val w = 20 + az(i) * 34; val h = (26 + az(i + 40).pow(2) * 96) * a; c.caja(x, if (s > 0) y - h else y, w + 1, h, if (i % 3 != 0) 0x0a1030.o else 0x121a48.o); if (i % 7 == 2) c.caja(x + w / 2 - 1.5, if (s > 0) y - h - 18 else y + h, 3.0, 18.0, 0x0a1030.o)
            for (j in 0 until (h / 9 - 1).toInt()) for (q in 0 until (w / 8 - 1).toInt()) if (az(i * 31 + j * 7 + q) > .52) c.caja(x + 4 + q * 8, if (s > 0) y - h + 5 + j * 9 else y + 5 + j * 9, 3.4, 4.0, al(0xffd98a, if (az(i + j * 3 + q * 5 + floor(t * .3 + i).toInt()) > .12) 1.0 else .2))
            x += w + 1; i++
        }
    }
    private fun fuego(x: Double, y: Double, r0: Double, u: Double, k: Int, n: Int, i: Int) {
        val e = 1 - (1 - u).pow(3); val a = max(0.0, 1 - u * u)
        for (ani in 0..1) for (j in 0 until n) { val g = j / n.toDouble() * TAU + i + ani * .13; val r = r0 * e * (if (ani == 1) .58 else 1.0) * (.9 + az(j + i * 7) * .2); val u2 = x + cos(g) * r; val v2 = y + sin(g) * r + u * u * 34; c.linea(x + cos(g) * r * .72, y + sin(g) * r * .72 + u * u * 24, u2, v2, al(if (ani == 1) 0xffffff else k, a * .85), 2.6 - ani); c.punto(u2, v2, 2.3, al(0xfff6cf, a * (.4 + .6 * az(j + floor(u * 10).toInt())))) }
        c.halo(x, y, r0 * 1.1, k, .38 * a)
    }
    private fun anionuevoA() {
        velo(al(0x060a26, .93), al(0x1c1f6a, .53)); val m = MundoBis.cuenta > 0
        if (ar) {
            c.redondo = true; c.mezcla(SUMA)
            for (i in 0 until if (m) 2 else 6) { val q = t / (2.1 + az(i) * .9) + az(i + 9); val n = floor(q).toInt(); val u = q - n; val x = W * (.1 + .86 * az(n * 13 + i)); val y = H * (.1 + .42 * az(n * 7 + i + 3)); val k = FIESTA[(n + i) % 5]; if (u < .24) { val v = u / .24; val yy = G.hb - (G.hb - y) * v; c.linea(x, yy + 30, x + sin(v * 9) * 2, yy, al(k, .9), 2.6) } else fuego(x, y, (74 + az(n + i) * 62) * (if (m) .55 else 1.0), (u - .24) / .76, k, 20, n + i) }
            c.mezcla(null); c.redondo = false; ciudad(G.hb + 2, 1, 1.0)
            val z = if (m) 150.0 else 96.0; val b = 1 + .035 * sin(t * 3)
            c.en(W * .5, H * .3, 0.0, b, b) { c.halo(0.0, 0.0, 170.0, 0xffc93c, .3); c.texto(if (m) "${ceil(MundoBis.cuenta).toInt()}" else "$anio", z, tipo, 0x1a1440.o, c.deg(0.0, -z * .4, 0.0, z * .4, 0.0, 0xfff3c0.o, .5, 0xffc93c.o, 1.0, 0xff8a3c.o)); for (i in 0 until 9) { val a = abs(sin(t * 2 + i * 1.7)); brillo((az(i) - .5) * z * 2.4, (az(i + 5) - .5) * z * .8, 7 * a, al(0xffffff, a)) } }
        } else {
            c.ga = .8; ciudad(0.0, -1, 2.6); c.ga = 1.0; var y = 8.0; while (y < H) { c.caja(0.0, y + sin(t * 1.4 + y) * 2, W, 5.0, al(0x0a123a, .8)); y += 11 }
            c.mezcla(SUMA); for (i in 0 until 4) { val q = t / 2.4 + i * .27; val n = floor(q).toInt(); c.halo(W * az(n * 5 + i), H * (.45 + .3 * az(n + i)), 110.0, FIESTA[(n + i) % 5], .4 * (1 - (q - n))) }; c.mezcla(null)
        }
    }
    private fun brillo(x: Double, y: Double, r: Double, k: Int) { c.nuevo(); c.m(x, y - r); c.q(x, y, x + r, y); c.q(x, y, x, y + r); c.q(x, y, x - r, y); c.q(x, y, x, y - r); c.llena(k) }
    private fun papelito(x: Double, y: Double, w: Double, h: Double, a: Double, sy: Double, k: Int) = c.en(x, y, a, 1.0, sy) { c.caja(-w / 2, -h / 2, w, h, k.o) }
    private fun anionuevoD() {
        val q = st.q
        G.sobre.forEachIndexed { n, e -> if (!(e.base && ar)) { c.nuevo(); borde(e); c.raya(0xffc93c.o, 3.0); for (i in 0 until e.n) { val a = abs(sin(t * 2.6 + i * 1.3 + n)); brillo(e.px[i], e.py[i], 6.5 * a, al(0xfff6cf, a)) }; for (i in 0 until (e.w / 9 * q).toInt()) papelito(e.x + az(i + n * 5) * (e.w - (if (e.w > 200) 90 else 12)), e.py[0] - 2 - az(i + 3) * 3, 7.0, 3.6, az(i) * 6, 1.0, FIESTA[i % 5]) } }
        c.redondo = true
        G.cuelgan.forEachIndexed { m, e -> cuelga(e, max(1, Math.round(e.w / (if (ar) 34 else 40)).toInt())) { x, y, i ->
            val l = max(10.0, min(if (ar) 14 + az(i + m * 3) * 26 else 30 + az(i + m * 3) * 70, G.tope - y)); val ii = i + m * 2; c.nuevo(); var s = 0.0
            while (s <= l) { c.l(x + sin(s * .17 + ii) * 7 * (1 - .35 * s / l) + sin(t * 1.1 + ii) * s * .09 - st.v * s * .4, y - 3 + s); s += 3 }
            c.raya(FIESTA[(i + m) % 5].o, 5.0); c.raya(al(0xffffff, .33), 1.6)
        } }
        c.redondo = false
        if (ar) for (i in 0 until (110 * q).toInt()) papelito(az(i) * W, G.hb - az(i + 300) * 9 * q, 8.0, 4.0, az(i + 9) * 6, 1.0, FIESTA[i % 5])
        if (MundoBis.cuenta <= 0) caen(if (ar) 40 else 18, .12) { i, x, y -> papelito(env(x + st.v * 120), y, 8.0, 6.0, t * 2 + i, cos(t * 4 + i), FIESTA[i % 5]) }
    }

    // ——— Año Nuevo Chino ———
    private fun nubeC(x: Double, y: Double, r: Double, k: Int) {
        fun rulo(a: Double, b: Double, z: Double) { c.nuevo(); for (j in 0..22) { val g = j / 22.0 * TAU * 1.45 + PI * .75; val q = r * z * (1 - j / 22.0 * .78); c.l(x + a * r + cos(g) * q, y + b * r + sin(g) * q) }; c.raya(k, r * .17) }
        rulo(-1.1, .1, .62); rulo(0.0, -.35, .85); rulo(1.15, .05, .66); c.linea(x - r * 2.1, y + r * .72, x + r * 2.2, y + r * .72, k, r * .17)
    }
    private fun olasRojas(y: Double, r: Double) {
        for (f in 1 downTo 0) for (i in -1..(W / (r * 2)).toInt() + 1) { val x = i * r * 2 + (if (f == 1) r else 0.0); val yy = y - f * r * .55
            fun media(q: Double, k: Int) { c.nuevo(); c.arco(x, yy, r * q, r * q, PI, PI); c.cierra(); c.llena(k.o) }
            media(1.0, 0xa3121f); media(.78, 0xffc93c); media(.62, 0xc81e2b); media(.36, 0xffc93c); media(.2, 0xa3121f) }
    }
    private fun dragon() {
        val nn = 34; val x0 = (t * 62 + 520) % (W + 760) - 60; val v = st.v; c.redondo = true
        fun ax(i: Int) = x0 - i * 15.0
        fun ay(i: Int) = ax(i).let { H * .36 + sin(it * .0125 + t * .9) * 58 + sin(it * .03) * 10 - v * 10 }
        for (i in nn downTo 1) {
            val r = 19 * (if (i < 4) .86 else 1.0) * min(1.0, (nn - i + 3) / 15.0)
            c.en(ax(i), ay(i), atan2(ay(i - 1) - ay(i), 15.0)) {
                c.nuevo(); c.m(-r * .5, -r * .8); c.l(-r * .7, -r * 1.65); c.l(r * .6, -r * .8); c.llena(0xffc93c.o)
                if (i == 9 || i == 21) { c.nuevo(); c.m(0.0, r * .7); c.q(-10.0, r * 1.7, 6 + sin(t * 4 + i) * 5, r * 2); c.raya(0xe0352b.o, 7.0); for (j in -1..1) c.linea(6.0, r * 2, 13.0 + j * 2, r * 2 + 5 + j * 4, 0xffc93c.o, 2.4) }
                c.punto(0.0, 0.0, r, if (i % 2 == 1) 0xe0352b.o else 0xc81e2b.o); c.ovalo(0.0, r * .62, r * .85, r * .32, 0xffdf8a.o); c.nuevo(); c.arco(-r * .25, -r * .1, r * .55, r * .55, -1.1, 2.2); c.raya(0xffc93c.o, 1.8)
            }
        }
        c.en(ax(0) + 6, ay(0), atan2(ay(0) - ay(1), 15.0) * .7) {
            c.nuevo(); c.m(-6.0, -20.0); c.q(-10.0, -38.0, -34.0, -46.0); c.raya(0xffc93c.o, 5.0); c.nuevo(); c.m(4.0, -20.0); c.q(0.0, -42.0, -16.0, -50.0); c.raya(0xffc93c.o, 5.0)
            for (j in 0 until 7) c.en(-10.0, 0.0, 2.1 + j * .34 + sin(t * 4 + j) * .08) { c.nuevo(); c.m(0.0, -7.0); c.q(24.0, -4.0, 38.0, 0.0); c.q(24.0, 5.0, 0.0, 7.0); c.llena(0xffc93c.o) }
            c.nuevo(); c.m(-18.0, -22.0); c.q(14.0, -28.0, 24.0, -12.0); c.q(48.0, -14.0, 50.0, 0.0); c.q(48.0, 6.0, 24.0, 6.0); c.l(-10.0, 14.0); c.q(-30.0, 0.0, -18.0, -22.0); c.llena(0xe0352b.o)
            val m = 5 + sin(t * 3) * 4; c.nuevo(); c.m(-6.0, 10.0); c.l(34.0, 8 + m); c.q(30.0, 18 + m, 8.0, 20 + m * .6); c.q(-12.0, 20.0, -6.0, 10.0); c.llena(0xa80f1f.o)
            for (q in 14..38 step 8) { c.nuevo(); c.m(q.toDouble(), 5.0); c.l(q + 3.0, 12.0); c.l(q + 6.0, 5.0); c.llena(-1) }
            c.punto(8.0, -12.0, 8.0, -1); c.punto(10.0, -12.0, 4.0, 0x120a10.o); c.punto(44.0, -7.0, 3.0, 0xffc93c.o)
            for (s in intArrayOf(-1, 1)) { c.nuevo(); c.m(42.0, 2.0); c.b(60.0, s * 10.0, 56 + sin(t * 3) * 8, s * 30.0, 34.0, s * 34 + sin(t * 2.4 + s) * 6); c.raya(0xffdf8a.o, 2.6) }
        }
        val px = ax(0) + 92; val py = ay(0) - 10 + sin(t * 3) * 8; c.halo(px, py, 40.0, 0xffe08a, .8); c.punto(px, py, 10.0, 0xfff3c0.o); c.redondo = false
    }
    private fun lunarA() {
        velo(al(0x3a0410, .87), al(0x8c101c, .67))
        if (ar) { c.halo(W * .56, H * .3, 230.0, 0xffc93c, .4); c.punto(W * .56, H * .3, 70.0, 0xffdf8a.o); c.redondo = true; for (i in 0 until 4) nubeC((az(i) * W + t * (6 + i * 2)) % (W + 240) - 120, H * (.16 + .17 * i), 19.0 + i * 3, al(0xffc93c, .75)); c.redondo = false; dragon(); return }
        for (j in 0 until 4) { val q = t * .2 + j / 4.0; val u = q % 1; c.aroOvalo(W * az(floor(q).toInt() * 3 + j), H * (.5 + .3 * az(j)), u * 80 + .1, u * 24 + .1, al(0xffc93c, (1 - u) * .5), 1.8) }
        for (i in 0 until 4) { val d = if (i % 2 == 1) 1.0 else -1.0; val q = (t * (13 + i * 4) + i * 190) % (W + 140); c.en(if (d > 0) q - 70 else W + 70 - q, H * (.55 + .075 * i) + sin(t + i) * 8, 0.0, d, 1.0) {
            val s = sin(t * 4 + i) * 5; c.nuevo(); c.m(-20.0, 0.0); c.q(-36.0, -12 + s, -48.0, -10 + s); c.q(-40.0, s, -48.0, 10 + s); c.q(-36.0, 10 + s, -20.0, 0.0); c.llena(0xffe3d0.o); c.ovalo(0.0, s * .2, 26.0, 9.0, 0xfff4ea.o)
            val k = if (i % 2 == 1) 0xff5a2b.o else 0xe0352b.o; c.ovalo(8.0, -1.0, 10.0, 6.0, k); c.ovalo(-11.0, 2.0, 6.0, 5.0, k); c.punto(20.0, -3.0, 1.6, 0x120a10.o) } }
    }
    private fun farol(x: Double, y: Double, r: Double, i: Int) = c.en(x, y, sin(t * 1.1 + i * 1.7) * .09 - st.v * .4) {
        c.halo(0.0, r * 1.1, r * 3, 0xff5a2b, .5 * (.85 + .15 * sin(t * 3 + i))); val o = 0xffc93c.o; c.caja(-r * .45, -r * .12, r * .9, r * .24, o); c.caja(-r * .45, r * 2, r * .9, r * .24, o)
        c.ovalo(0.0, r * 1.05, r * 1.2, r * .98, 0xd4202a.o); c.halo(0.0, r * 1.05, r * 1.05, 0xffb04a, .95); c.aroOvalo(0.0, r * 1.05, r * .42, r * .98, al(0xffd77a, .6), 1.3); c.aroOvalo(0.0, r * 1.05, r * .96, r * .98, al(0xffd77a, .6), 1.3)
        for (j in -2..2) { c.nuevo(); c.m(j * r * .13, r * 2.2); c.q(j * r * .2 + sin(t * 2 + i) * 2, r * 2.7, j * r * .17, r * 3.2); c.raya(o, 1.6) }
    }
    private fun lunarD() {
        for (e in G.sobre) { if (e.base) { olasRojas(e.py[0] + 1, 10.0); continue }; c.nuevo(); borde(e); c.raya(0xffc93c.o, 5.0); c.nuevo(); borde(e, -7.0); c.raya(0xffc93c.o, 1.8); for (i in 1 until e.n step 3) c.en(e.px[i], e.py[i] - 7, .785) { c.caja(-5.4, -5.4, 10.8, 10.8, 0xffc93c.o); c.caja(-3.6, -3.6, 7.2, 7.2, 0xe0352b.o) } }
        G.cuelgan.forEachIndexed { m, e -> cuelga(e, max(1, Math.round(e.w / (if (ar) 66 else 70)).toInt())) { x, y, i -> val s = max(4.0, min(8 + az(i * 3 + m) * 34, G.tope - y - 44)); val r = min(13.0, (G.tope - y - s) / 3.4); if (r >= 5) { c.linea(x, y - 2, x, y + s, 0xffc93c.o, 1.8); farol(x, y + s, r, i + m * 2) } } }
        if (ar) { olasRojas(G.hb + 4, 16.0); caen(16, .07) { i, x, y -> hojita(x, y, 6.0, t + i, if (i % 2 == 1) 0xffc93c.o else 0xff9fb0.o) } }
    }

    private companion object { val CRATERES = arrayOf(doubleArrayOf(-.35, -.3, .24), doubleArrayOf(.3, .1, .3), doubleArrayOf(-.2, .45, .17), doubleArrayOf(.45, -.45, .14), doubleArrayOf(-.62, .12, .12), doubleArrayOf(.1, -.62, .1)) }
}
