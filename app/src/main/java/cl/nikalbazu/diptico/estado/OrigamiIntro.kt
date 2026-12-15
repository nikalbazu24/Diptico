package cl.nikalbazu.diptico.estado

import android.view.KeyEvent
import cl.nikalbazu.diptico.audio.Sonidos
import cl.nikalbazu.diptico.emu.Lanzador
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * La introducción de Origami (prototipo aprobado el 14 dic 2026): pocos pasos, en papel, para una y dos pantallas.
 * Cada paso hace algo de verdad: cambia el idioma, el modo de pantallas, pide la carpeta de juegos, revisa los
 * emuladores de tus consolas, ofrece los ports nativos que Origami conoce y cambia el color de acento en vivo.
 * Se muestra la primera vez que se abre Origami y cuando se pide desde el menú de DIPPO o del juego.
 */
data class IntroVista(
    val on: Boolean = false,
    val paso: Int = 0,
    val op: Int = 0,
    /** Respondió que sí quiere ver los ports. */
    val ports: Boolean = true,
    /** Paquetes de los ports elegidos para bajar al terminar. */
    val elegidos: Set<String> = emptySet(),
    /** 0..100 mientras cuenta la biblioteca (solo animación del conteo real). */
    val conteo: Int = 100,
)

object OrigamiIntro {
    private val _vista = MutableStateFlow(IntroVista())
    val vista: StateFlow<IntroVista> get() = _vista
    private fun cambiar(f: (IntroVista) -> IntroVista) { _vista.value = f(_vista.value) }
    fun reiniciar() { _vista.value = IntroVista() }

    val NOMBRE = mapOf(
        "hola" to "Hola", "idioma" to "Idioma", "pantallas" to "Pantallas", "biblioteca" to "Biblioteca",
        "emuladores" to "Emuladores", "ports" to "Ports", "estilo" to "Estilo", "controles" to "Controles", "listo" to "Listo",
    )

    /** Los pasos que tocan en este equipo: «Pantallas» solo si hay dos, «Ports» solo si dijiste que sí. */
    fun pasos(e: Estado = Diptico.estado.value, v: IntroVista = _vista.value): List<String> = buildList {
        add("hola"); add("idioma")
        if (e.dosDisponibles) add("pantallas")
        add("biblioteca"); add("emuladores")
        if (v.ports) add("ports")
        add("estilo"); add("controles"); add("listo")
    }

    fun pasoActual(): String = pasos().getOrElse(_vista.value.paso) { "listo" }

    /** Cuántas opciones se eligen con la cruceta en el paso (0 = solo «Continuar»). */
    fun nOps(e: Estado = Diptico.estado.value): Int = when (pasoActual()) {
        "idioma" -> Idioma.IDIOMAS.size
        "pantallas" -> 2
        "biblioteca" -> 2
        "emuladores" -> 2
        "ports" -> Nativos.PORTS.size + 1
        "estilo" -> OrigamiEstilo.ACENTOS.size
        else -> 0
    }

    fun abrir() {
        val e = Diptico.estado.value
        Origami.cerrarMenu()
        Origami.callar()
        cambiar { IntroVista(on = true, elegidos = emptySet(), ports = true) }
        irA(0)
        Sonidos.abrir()
        if (e.juegos.isEmpty()) cambiar { it.copy(conteo = 100) }
    }

    private fun opInicial(p: String, e: Estado): Int = when (p) {
        "idioma" -> Idioma.IDIOMAS.indexOfFirst { it.first == e.idioma }.coerceAtLeast(0)
        "pantallas" -> if (e.unaPantalla) 1 else 0
        "emuladores" -> if (_vista.value.ports) 0 else 1
        "biblioteca" -> if (e.juegos.isEmpty()) 1 else 0
        "estilo" -> OrigamiEstilo.ACENTOS.indexOfFirst { it.first == OrigamiEstilo.acento }.coerceAtLeast(0)
        else -> 0
    }

    fun irA(i: Int) {
        val e = Diptico.estado.value
        val l = pasos(e)
        val k = i.coerceIn(0, l.size - 1)
        cambiar { it.copy(paso = k, op = opInicial(l[k], e)) }
        if (l[k] == "biblioteca" && e.juegos.isNotEmpty()) contar()
    }

    /** El conteo de la biblioteca sube de 0 a tus números reales (animación corta). */
    private fun contar() {
        cambiar { it.copy(conteo = 0) }
        Diptico.scope.launch {
            for (n in 1..20) { delay(55); cambiar { it.copy(conteo = n * 5) } }
        }
    }

    /** Elegir con la cruceta (o tocar): algunas cosas se aplican en vivo (idioma, color). */
    fun elegir(i: Int) {
        val n = nOps()
        if (n == 0) return
        val k = i.coerceIn(0, n - 1)
        cambiar { it.copy(op = k) }
        when (pasoActual()) {
            "idioma" -> Idioma.IDIOMAS.getOrNull(k)?.let { if (it.first != Diptico.estado.value.idioma) Diptico.cambiarIdioma(it.first) }
            "estilo" -> OrigamiEstilo.ACENTOS.getOrNull(k)?.let { OrigamiEstilo.poner("acento", it.first) }
            "emuladores" -> cambiar { it.copy(ports = k == 0) }
        }
    }

    fun marcarPort(paquete: String) {
        cambiar { it.copy(elegidos = if (paquete in it.elegidos) it.elegidos - paquete else it.elegidos + paquete) }
        Sonidos.mover()
    }

    /** A / Continuar. */
    fun siguiente() {
        val e = Diptico.estado.value
        val v = _vista.value
        when (pasoActual()) {
            "pantallas" -> {
                val modo = if (v.op == 0) "dos" else "una_negra"
                if (e.modoPantallas != modo) Diptico.elegirModo(modo)
            }
            // Opción 1: elegir (otra) carpeta de juegos con el selector de Android; después se sigue con «Continuar».
            "biblioteca" -> if (v.op == 1) {
                Diptico.pedirCarpeta?.invoke(Carpeta.JUEGOS)
                cambiar { it.copy(op = 0) }
                return
            }
            "ports" -> if (v.op < Nativos.PORTS.size) { marcarPort(Nativos.PORTS[v.op].paquete); return }
            "listo" -> { terminar(); return }
        }
        Sonidos.aceptar()
        irA(v.paso + 1)
    }

    fun anterior() {
        val v = _vista.value
        if (v.paso == 0) { terminar(saltada = true); return }
        Sonidos.atras()
        irA(v.paso - 1)
    }

    /** Cierra la introducción; si eligió ports, se bajan uno por uno (Android pide confirmar cada uno). */
    fun terminar(saltada: Boolean = false) {
        val v = _vista.value
        cambiar { it.copy(on = false) }
        runCatching { Diptico.almacen.guardarTexto("origamiIntroVista3", "1") }.onFailure { Fallas.anotar(it) }
        Sonidos.aceptar()
        val ctx = Diptico.app
        val bajar = Nativos.PORTS.filter { it.paquete in v.elegidos && !Lanzador.instalado(ctx, it.paquete) }
        if (!saltada && bajar.isNotEmpty() && !OrigamiPrueba.activo) Diptico.scope.launch {
            for (p in bajar) { Diptico.instalarPort(p); delay(1500) }
        }
        Origami.saludar()
        Origami.decir(
            if (saltada) "Cuando quieras, la introducción está en mi menú: mantenme presionado."
            else if (bajar.isNotEmpty()) "¡Bienvenido a Origami! Estoy bajando ${bajar.size} ${if (bajar.size == 1) "port" else "ports"}: confirma cada uno cuando Android te pregunte."
            else "¡Bienvenido a Origami! Elige un juego y lo abrimos.",
            7000,
        )
    }

    private fun esA(code: Int) = code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
    private fun esB(code: Int) = code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_ESCAPE

    /** El mando en la introducción: cruceta elige, A sigue, B vuelve (en el primer paso, la salta). */
    fun tecla(ev: KeyEvent, e: Estado): Boolean {
        val code = ev.keyCode
        val abajo = ev.action == KeyEvent.ACTION_DOWN
        val arriba = ev.action == KeyEvent.ACTION_UP
        val v = _vista.value
        if (code == KeyEvent.KEYCODE_BUTTON_START || code == KeyEvent.KEYCODE_HOME || code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN) return false
        val n = nOps(e)
        val p = pasoActual()
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (abajo && n > 0) {
                    val d = when (code) { KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP -> -1; else -> 1 }
                    // Los ports van en dos columnas: arriba y abajo saltan una fila; la última fila es «Continuar».
                    val k = if (p == "ports") {
                        val total = Nativos.PORTS.size
                        when (code) {
                            KeyEvent.KEYCODE_DPAD_UP -> if (v.op >= total) total - 1 else (v.op - 2).coerceAtLeast(0)
                            KeyEvent.KEYCODE_DPAD_DOWN -> if (v.op + 2 >= total) total else v.op + 2
                            else -> (v.op + d).coerceIn(0, total)
                        }
                    } else (v.op + d).coerceIn(0, n - 1)
                    if (k != v.op) { Sonidos.mover(); if (p == "ports") cambiar { it.copy(op = k) } else elegir(k) }
                }
                return true
            }
        }
        if (esA(code)) { if (arriba) siguiente(); return true }
        if (esB(code)) { if (arriba) anterior(); return true }
        return true
    }
}
