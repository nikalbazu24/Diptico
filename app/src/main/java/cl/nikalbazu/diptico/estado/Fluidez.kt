package cl.nikalbazu.diptico.estado

import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Informe de fluidez. Desde la 2.2 se mide solo y sin gastar: Android avisa cuánto tardó cada cuadro que dibujó de
 * verdad (FrameMetrics, lo mismo que usa Google para medir apps), y aquí se anota por pantalla y por lo que se estaba
 * viendo. No dibuja nada ni obliga a redibujar (el medidor visible de antes sí lo hacía y ensuciaba la medición).
 * No sale del equipo hasta que se manda con Ajustes › Sistema › Enviar informe de fluidez.
 */
object Fluidez {
    /** Cuánto tardaron los cuadros de una pantalla mirando una misma cosa. */
    private class Grupo {
        var cuadros = 0
        var lentos = 0
        var tirones = 0
        var peorMs = 0f
        var sumaMs = 0.0
        /** Cuadros de menos de 17, 25, 34, 50, 100, 250 y 700 ms, y de más. */
        val tramos = IntArray(LIMITES.size + 1)
    }

    private val LIMITES = floatArrayOf(17f, 25f, 34f, 50f, 100f, 250f, 700f)
    private const val MAX_GRUPOS = 80
    private const val MAX_TIRONES = 40

    private val grupos = HashMap<String, Grupo>()
    private val tirones = ArrayDeque<String>()
    private val contadores = ConcurrentHashMap<String, AtomicInteger>()
    private var desde = SystemClock.elapsedRealtime()
    private var totalCuadros = 0

    @Volatile private var contextoActual = ""
    @Volatile private var contextoHora = 0L

    /** El hilo donde Android entrega las mediciones (fuera del hilo de la interfaz). */
    val hilo: Handler by lazy { Handler(HandlerThread("diptico-fluidez").apply { start() }.looper) }

    /** Marca que la parte [nombre] de la interfaz se volvió a armar (se llama desde un SideEffect). */
    fun contar(nombre: String) {
        contadores.getOrPut(nombre) { AtomicInteger() }.incrementAndGet()
    }

    /** Qué se estaba viendo: panel, vistas, carpeta abierta, partida… (sin datos personales). */
    fun contexto(e: Estado): String = buildList {
        add(if (e.panel == Panel.NINGUNO) (if (e.enSistemas) "carpetas" else "juegos") else e.panel.name.lowercase())
        if (e.panel == Panel.MENU) add(e.seccion.name.lowercase())
        if (e.panel == Panel.NINGUNO && !e.enSistemas) add("vista=${e.extra.vistaColeccion}")
        if (e.panel == Panel.NINGUNO && e.enSistemas) add("carpetas=${e.extra.vistaCarpetasCV}")
        if (e.inicio == "widgets") add("widgets")
        if (e.extra.bisagra) add("bisagra")
        if (e.carpetaEnVentana) add("carpeta-abierta")
        if (e.extra.portada == "cajas") add("cajas3d")
        if (e.sesion != null) add("jugando")
        if (e.unaPantalla) add("una-pantalla")
    }.joinToString(" ")

    /**
     * Un cuadro que Android terminó de dibujar en [pantalla]: tardó [ms] y tenía [presupuestoMs] (16,7 ms a 60 Hz).
     * Lento = más del doble del presupuesto (se notó un salto); tirón = más de 70 ms (se nota mucho).
     */
    fun anotarCuadro(pantalla: String, ms: Float, presupuestoMs: Float) {
        val ahora = SystemClock.elapsedRealtime()
        if (ahora - contextoHora > 400) {
            contextoActual = try { contexto(Diptico.estado.value) } catch (_: Exception) { "?" }
            contextoHora = ahora
        }
        val ctx = contextoActual
        synchronized(this) {
            val clave = "$pantalla · $ctx"
            val g = grupos[clave] ?: if (grupos.size >= MAX_GRUPOS) grupos.getOrPut("$pantalla · (otros)") { Grupo() }
                else Grupo().also { grupos[clave] = it }
            g.cuadros++
            g.sumaMs += ms
            if (ms > g.peorMs) g.peorMs = ms
            if (ms > presupuestoMs * 2f) g.lentos++
            var t = 0
            while (t < LIMITES.size && ms >= LIMITES[t]) t++
            g.tramos[t]++
            totalCuadros++
            if (ms > 70f) {
                g.tirones++
                val hora = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                val partes = contadores.entries.filter { it.value.get() > 0 }.sortedByDescending { it.value.get() }
                    .take(3).joinToString { "${it.key}×${it.value.get()}" }
                tirones.addLast("$hora $pantalla ${ms.toInt()} ms · $ctx" + if (partes.isNotEmpty()) " · $partes" else "")
                while (tirones.size > MAX_TIRONES) tirones.removeFirst()
            }
        }
    }

    /** Cuántos cuadros se han medido desde que se abrió Díptico (o desde el último envío). */
    @Synchronized
    fun cuantas(): Int = totalCuadros

    /** El informe en texto, corto (el reporte admite unos 6.000 caracteres): lo más lento primero. */
    @Synchronized
    fun informe(equipo: String, medidorVisible: Boolean): String = buildString {
        val minutos = ((SystemClock.elapsedRealtime() - desde) / 60_000.0).coerceAtLeast(1.0 / 60)
        appendLine("INFORME DE FLUIDEZ (medición pasiva) · $equipo")
        appendLine("${"%.0f".format(Locale.US, minutos)} min · $totalCuadros cuadros · medidor visible: ${if (medidorVisible) "sí" else "no"}")
        if (totalCuadros == 0) { appendLine("Sin datos todavía."); return@buildString }
        appendLine()
        appendLine("Por pantalla y vista (cuadros · % lentos · tirones · promedio · peor · tramos <17/25/34/50/100/250/700/más ms):")
        grupos.entries.filter { it.value.cuadros >= 30 }
            .sortedByDescending { it.value.lentos.toFloat() / it.value.cuadros }
            .take(22)
            .forEach { (k, g) ->
                val pct = 100f * g.lentos / g.cuadros
                appendLine("- $k: ${g.cuadros} · ${"%.1f".format(Locale.US, pct)}% · ${g.tirones} · " +
                    "${"%.1f".format(Locale.US, g.sumaMs / g.cuadros)} ms · ${g.peorMs.toInt()} ms · ${g.tramos.joinToString("/")}")
            }
        appendLine()
        appendLine("Partes que más se rearman (veces por minuto):")
        contadores.entries.sortedByDescending { it.value.get() }.take(10).forEach { (k, v) ->
            appendLine("- $k: ${"%.1f".format(Locale.US, v.get() / minutos)}")
        }
        if (tirones.isNotEmpty()) {
            appendLine()
            appendLine("Últimos tirones (cuadros de más de 70 ms):")
            tirones.takeLast(25).forEach { appendLine(it) }
        }
    }

    @Synchronized
    fun borrar() {
        grupos.clear(); tirones.clear(); contadores.clear()
        totalCuadros = 0
        desde = SystemClock.elapsedRealtime()
    }
}
