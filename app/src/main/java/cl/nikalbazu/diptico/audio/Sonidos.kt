package cl.nikalbazu.diptico.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import kotlin.math.pow

/** Sonidos cortos al moverte, elegir, volver y abrir juegos. Se pueden apagar en Menú › Música. */
object Sonidos {
    private var pool: SoundPool? = null
    private var recursos: Context? = null
    private val cargados = HashSet<String>()
    private val tematicos = setOf("tuberias", "ruta_monstruos", "reliquias", "estacion_orbital", "sueno_estelar", "pista_turbo",
        "recortes", "acuario", "salon", "constelacion")
    val JUEGOS_DE_TEMA = setOf("bloques", "retro", "burbuja") + tematicos
    private val ids = HashMap<String, Int>()
    private var ultimoMover = 0L

    @Volatile
    var activo = true

    @Volatile
    var volumen = 0.6f

    /** Juego de sonidos del tema ("" = los normales, "bloques" = madera y pops). */
    @Volatile
    private var juego = ""

    @Volatile
    private var semitonos = 0

    /** Juego elegido en los ajustes: "tema" (el del tema), "clasico", "bloques", "retro" o "burbuja". */
    @Volatile
    var paquete = "tema"

    val PAQUETES = listOf("tema", "clasico", "bloques", "retro", "burbuja")

    private fun prefijo(): String = if (paquete == "tema" && cl.nikalbazu.diptico.estado.origamiUI()) "o_" else when (if (paquete == "tema") juego else paquete) {
        "bloques" -> "b_"; "retro" -> "r_"; "burbuja" -> "u_"; else -> if (paquete == "tema" && juego in tematicos) "${juego}_" else ""
    }

    fun iniciar(ctx: Context) {
        if (pool != null) return
        val p = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build()
        recursos = ctx.applicationContext
        pool = p
        val nombres = listOf("nota", "mover", "consola", "aceptar", "atras", "abrir", "jugar", "borde", "pagina", "deslizar", "tecla", "si", "no", "levantar", "soltar", "aviso", "encendido")
        for (prefijo in listOf("", "b_", "r_", "u_", "o_")) cargar(prefijo, nombres)
    }

    fun cambiarJuego(nombre: String, tono: Int) {
        juego = nombre
        semitonos = tono
        if (nombre in tematicos) cargar("${nombre}_", listOf("mover", "aceptar", "atras", "jugar"))
    }

    private fun cargar(prefijo: String, nombres: List<String>) {
        val app = recursos ?: return
        val sonido = pool ?: return
        if (!cargados.add(prefijo)) return
        for (nombre in nombres) {
            val clave = "$prefijo$nombre"
            val id = app.resources.getIdentifier("sfx_$clave", "raw", app.packageName)
            if (id != 0) ids[clave] = sonido.load(app, id, 1)
        }
    }

    private var flujoMover = 0

    private var ultimoSonido = 0L

    /**
     * Toca un sonido. Si otro sonido (que no sea el clic de moverse) sonó hace menos de 70 ms, este no suena:
     * así una acción que avisan dos partes (el mando y la pantalla) suena una sola vez. [siempre] lo salta
     * (para jugar, encender una consola y los avisos).
     */
    private fun tocar(nombre: String, tono: Float = 1f, siempre: Boolean = false): Int {
        if (!activo) return 0
        val ahora = SystemClock.uptimeMillis()
        if (!siempre && nombre != "mover" && ahora - ultimoSonido < 70L) return 0
        if (nombre != "mover") ultimoSonido = ahora
        val id = ids[prefijo() + nombre] ?: ids[nombre] ?: return 0
        val velocidad = if (paquete == "tema") tono * 2f.pow(semitonos / 12f) else tono
        return pool?.play(id, volumen, volumen, 1, 0, velocidad) ?: 0
    }

    fun mover() {
        // Si mantienes la cruceta no se amontonan.
        val ahora = SystemClock.uptimeMillis()
        if (ahora - ultimoMover < 45) return
        ultimoMover = ahora
        Vibracion.mover()
        flujoMover = tocar("mover", 0.96f + (ahora % 7) * 0.012f)
    }

    /** Al recorrer los juegos suena una nota en vez del clic: [notas] lo apaga. */
    @Volatile
    var notas = true

    /** Escala pentatónica (dos octavas, en semitonos desde la nota base): nunca suena desafinado ni triste. */
    private val ESCALA = intArrayOf(-12, -10, -8, -5, -3, 0, 2, 4, 7, 9, 12)

    /**
     * El tono del juego número [indice]: sube paso a paso por la escala y, al llegar arriba, baja (ida y vuelta).
     * Así cada juego tiene siempre su nota y recorrer la fila suena como una melodía.
     */
    fun gradoDe(indice: Int): Int {
        val n = ESCALA.size
        val vuelta = 2 * (n - 1)
        val k = ((indice % vuelta) + vuelta) % vuelta
        return ESCALA[if (k < n) k else vuelta - k]
    }

    /** La nota del juego elegido (la «cajita de luz» de Díptico). Reemplaza al clic de moverse que sonó recién. */
    fun notaJuego(indice: Int) {
        if (!activo || !notas) return
        val id = ids["nota"] ?: return
        val ahora = SystemClock.uptimeMillis()
        if (ahora - ultimoMover < 80 && flujoMover != 0) { pool?.stop(flujoMover); flujoMover = 0 }
        pool?.play(id, volumen * 0.9f, volumen * 0.9f, 1, 0, 2f.pow(gradoDe(indice) / 12f))
    }

    fun consola() { tocar("consola") }
    fun aceptar() { Vibracion.elegir(); tocar("aceptar") }
    fun atras() { tocar("atras") }
    fun abrir() { tocar("abrir") }
    fun jugar() { tocar("jugar", siempre = true) }
    /** Al entrar a una consola (Colección viva): un acorde corto y propio de Díptico, no el de la consola real. */
    fun encendido() { if (tocar("encendido", siempre = true) == 0) tocar("abrir", siempre = true) }
    /** Cada consola tiene su propio tono de encendido (el mismo acorde, afinado distinto según la consola: siempre suena igual para ella). */
    fun encendido(consolaId: String) {
        val tonos = floatArrayOf(0.75f, 0.84f, 0.89f, 1f, 1.12f, 1.19f, 1.26f, 1.33f, 1.5f)
        val t = tonos[Math.floorMod(consolaId.hashCode(), tonos.size)]
        if (tocar("encendido", t, siempre = true) == 0) tocar("abrir", siempre = true)
    }

    private var ultimoBorde = 0L

    /** Llegaste al final de una lista (no se repite mientras mantienes la cruceta). */
    fun borde() {
        val ahora = SystemClock.uptimeMillis()
        if (ahora - ultimoBorde < 260) return
        ultimoBorde = ahora
        // En vez del "tic" de moverse, que no llevó a ningún lado.
        if (ahora - ultimoMover < 80 && flujoMover != 0) pool?.stop(flujoMover)
        Vibracion.borde()
        tocar("borde")
    }
    fun pagina() { tocar("pagina") }
    fun deslizar() { ultimoDeslizar = SystemClock.uptimeMillis(); tocar("deslizar") }
    private var ultimoDeslizar = 0L

    /** Deslizar por un cambio de inicio que llega solo; si el gesto ya lo hizo sonar (hasta 0,7 s antes), no se repite. */
    fun deslizarSiFalta() { if (SystemClock.uptimeMillis() - ultimoDeslizar > 700L) deslizar() }
    fun tecla() {
        val ahora = SystemClock.uptimeMillis()
        tocar("tecla", 0.95f + (ahora % 5) * 0.025f)
        Unit
    }
    fun interruptor(encendido: Boolean) { Vibracion.elegir(); tocar(if (encendido) "si" else "no") }
    fun levantar() { tocar("levantar") }
    fun soltar() { tocar("soltar") }
    fun aviso() { tocar("aviso", siempre = true) }

    /** Para escuchar un juego al elegirlo en los ajustes. */
    fun muestra() { aceptar() }
}
