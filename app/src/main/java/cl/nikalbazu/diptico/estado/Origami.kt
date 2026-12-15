package cl.nikalbazu.diptico.estado

import android.os.SystemClock
import android.view.KeyEvent
import cl.nikalbazu.diptico.audio.Sonidos
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/*
 * ORIGAMI · la nueva generación visual de Díptico (rama experimental/origami, app «Díptico ORIGAMI»).
 * Boceto aprobado por Nicolás el 14 dic 2026 (artefacto «Díptico ORIGAMI · Prototipo del Home»).
 *
 * Es una capa de presentación sobre el estado de siempre: la biblioteca, la selección (e.juegoSel), el lanzador y los
 * paneles siguen siendo los de Diptico.kt. Aquí vive solo lo propio de ORIGAMI: dónde está el foco, qué pestaña está
 * activa, si está abierto «Tu espacio», los menús de papel y lo que dice DIPPO. Nada de esto se guarda en Estado
 * (que llegó al límite de datos de Java); la vista se observa aparte con [Origami.vista].
 */

/** Solo para pruebas: enciende ORIGAMI en la compilación oficial (así se prueba sin la otra app). */
object OrigamiPrueba { @Volatile var activo = false }

/** ¿La app se ve como Origami? (la versión publicada, o las pruebas de Origami). Las ventanas de siempre se visten de papel. */
fun origamiUI(): Boolean = true

/** Dónde está el foco y qué se ve en ORIGAMI. */
data class OrigamiVista(
    /** "nav" (pestañas), "hero" (Continuar y ···), "carrusel", "rapidas" (doble pantalla), "espacio" o "sec" (dentro de una pestaña). */
    val zona: String = "carrusel",
    /** Índice dentro de la zona: pestaña, botón, acceso rápido o bloque de Tu espacio. */
    val indice: Int = 0,
    /** Pestaña activa (0 Inicio, 1 Universos, 2 Colecciones, 3 Actividad, 4 Estudio, 5 Sistema). */
    val seccion: Int = 0,
    /** El segundo pliego del Inicio: estadísticas, colecciones y pendientes. */
    val espacio: Boolean = false,
    /** Menú de papel abierto: null, "dippo" (mantener a DIPPO) o "juego" (botón ···). */
    val menu: String? = null,
    val menuIndice: Int = 0,
    /** Lo que dice DIPPO ahora (null = nada). */
    val nota: String? = null,
    /** Cuenta los cambios de nota (para que la tarjeta se anime aunque el texto se repita). */
    val notaN: Int = 0,
    val dippoOculto: Boolean = false,
    /** Hasta cuándo DIPPO no habla solo (SystemClock.elapsedRealtime). */
    val calladoHasta: Long = 0L,
    /** Se está manteniendo a DIPPO (anillo de carga). */
    val cargandoDippo: Boolean = false,
    /** Saludo con el tentáculo (cambia para animarlo). */
    val saludo: Int = 0,
)

/** Una pestaña de la navegación ORIGAMI Fold. */
data class SeccionOrigami(val id: String, val nombre: String, val ayuda: String)

/** Una opción de un menú de papel. */
data class OpcionOrigami(val titulo: String, val valor: String = "", val icono: String = "", val accion: () -> Unit)

/** Un grupo del menú de DIPPO (una columna de su ventana). */
data class GrupoDippo(val nombre: String, val icono: String, val opciones: List<OpcionOrigami>)

/** ¿Se dibuja ORIGAMI? Solo en la app experimental, en el inicio de siempre y sin partida. */
fun origamiActivo(e: Estado, v: OrigamiVista = Origami.vista.value): Boolean =
    (cl.nikalbazu.diptico.BuildConfig.ORIGAMI || OrigamiPrueba.activo) && cl.nikalbazu.diptico.ui.coleccionVivaActiva(e) &&
        v.seccion !in Origami.SECCIONES_DE_SIEMPRE

/** ORIGAMI está encendido pero se muestra una pantalla de siempre (Universos o Archivo, por ahora). */
fun origamiEnPantallaDeSiempre(e: Estado, v: OrigamiVista = Origami.vista.value): Boolean =
    (cl.nikalbazu.diptico.BuildConfig.ORIGAMI || OrigamiPrueba.activo) && e.configurado && e.sesion == null &&
        v.seccion in Origami.SECCIONES_DE_SIEMPRE

object Origami {
    private val _vista = MutableStateFlow(OrigamiVista())
    val vista: StateFlow<OrigamiVista> get() = _vista

    fun cambiar(f: (OrigamiVista) -> OrigamiVista) { _vista.value = f(_vista.value) }

    /** Solo para pruebas: vuelve al comienzo. */
    fun reiniciar() { _vista.value = OrigamiVista(); yLargo = false; tNota?.cancel(); OrigamiSec.reiniciar(); OrigamiIntro.reiniciar() }

    val SECCIONES = listOf(
        SeccionOrigami("inicio", "Inicio", "El juego que sigues y tus recientes."),
        SeccionOrigami("universos", "Universos", "Tus consolas y, dentro de cada una, sus juegos."),
        SeccionOrigami("colecciones", "Colecciones", "Tus colecciones de juegos."),
        SeccionOrigami("actividad", "Actividad", "Tu tiempo de juego y tus estadísticas."),
        SeccionOrigami("estudio", "Estudio", "Colores, temas y cómo se ve Origami."),
        SeccionOrigami("sistema", "Sistema", "Todos los ajustes."),
    )

    /** Pestañas que muestran una pantalla de siempre. Desde la alfa 5 todas tienen su interfaz Origami. */
    val SECCIONES_DE_SIEMPRE = emptySet<Int>()

    // ———————————————————————————— datos ————————————————————————————

    private var cacheJuegos: List<Juego>? = null
    private var cacheDatos: Map<String, cl.nikalbazu.diptico.data.DatosJuego>? = null
    private var cacheRecientes: List<Juego> = emptyList()

    /**
     * Los juegos del carrusel: los últimos que jugaste (hasta 12) y, si son pocos, los siguientes de tu biblioteca.
     * El elegido siempre está (aunque DIPPO lo haya recomendado desde otra parte).
     */
    fun recientes(e: Estado): List<Juego> {
        val base = if (e.juegos === cacheJuegos && e.datos === cacheDatos) cacheRecientes else {
            val visibles = e.juegos.filter { e.datos[it.clave]?.oculto != true }
            val jugados = visibles.filter { (e.datos[it.clave]?.ultimo ?: 0L) > 0L }
                .sortedByDescending { e.datos[it.clave]?.ultimo ?: 0L }.take(12)
            val resto = if (jugados.size >= 8) emptyList() else visibles.filter { j -> jugados.none { it.clave == j.clave } }.take(12 - jugados.size)
            (jugados + resto).also { cacheJuegos = e.juegos; cacheDatos = e.datos; cacheRecientes = it }
        }
        val sel = e.juegoSel?.let { c -> e.juegosPorClave[c] }
        return if (sel == null || base.any { it.clave == sel.clave }) base else listOf(sel) + base
    }

    /** El juego destacado: el elegido o, si no hay, el primero del carrusel. */
    fun destacado(e: Estado): Juego? = e.juegoSel?.let { e.juegosPorClave[it] } ?: recientes(e).firstOrNull()

    private var cacheEmu: Pair<Map<String, String>, HashMap<String, String?>>? = null

    /** Con qué emulador se abre el juego (el de la consola), para mostrarlo; null en ports y apps. */
    fun emuladorDe(e: Estado, j: Juego): String? {
        val c = Consolas.porId(j.consolaId) ?: return null
        if (c.sinEmulador) return null
        val cache = cacheEmu?.takeIf { it.first === e.emuladores }?.second ?: HashMap<String, String?>().also { cacheEmu = e.emuladores to it }
        return cache.getOrPut(c.id) { runCatching { Diptico.nombreEmulador(c) }.getOrNull()?.takeIf { it != "Elegir al abrir" } }
    }

    /** ¿Ya lo jugaste? (para decir «Continuar» solo cuando hay con qué). */
    fun jugado(e: Estado, j: Juego): Boolean = (e.datos[j.clave]?.tiempo ?: 0L) > 0L

    /** Deja la biblioteca como la necesita ORIGAMI: todos los juegos, sin filtro ni búsqueda, y el juego elegido visible. */
    fun preparar(e: Estado) {
        val necesita = e.consolaSel != "todo" || e.filtro != "todos" || e.busqueda.isNotEmpty() || e.enSistemas || e.inicio == "widgets"
        if (necesita) Diptico.actualizar {
            it.copy(consolaSel = "todo", filtro = "todos", busqueda = "", enSistemas = false, inicio = if (it.inicio == "widgets") "heroe" else it.inicio)
        }
        val ahora = Diptico.estado.value
        if (ahora.juegoSel == null || ahora.juegosPorClave[ahora.juegoSel] == null) recientes(ahora).firstOrNull()?.let { Diptico.elegirJuego(it.clave) }
        OrigamiFechas.revisar()
        if (!cargado) {
            cargado = true
            OrigamiEstilo.cargar()
            // En la app Origami, el recorrido de la primera vez de la interfaz de siempre se cambia por la introducción.
            if (cl.nikalbazu.diptico.BuildConfig.ORIGAMI) {
                if (ahora.recorrido || ahora.novedades >= 0 || ahora.intro) Diptico.actualizar { it.copy(recorrido = false, novedades = -1, intro = false) }
                if (runCatching { Diptico.almacen.texto("origamiIntroVista3") != "1" }.getOrDefault(false)) OrigamiIntro.abrir()
            }
            val oculto = runCatching { Diptico.almacen.texto("origamiDippoOculto") == "1" }.getOrDefault(false)
            if (oculto) cambiar { it.copy(dippoOculto = true) }
        }
    }
    private var cargado = false

    // ———————————————————————————— acciones ————————————————————————————

    fun elegir(j: Juego) {
        val e = Diptico.estado.value
        if (e.juegoSel == j.clave) return
        Diptico.elegirJuego(j.clave)
        Sonidos.deslizar()
        reaccionarDippo()
    }

    /** Abre una pestaña. Todas son de Origami: nada abre las pantallas de siempre. */
    fun irASeccion(i: Int) {
        Sonidos.abrir()
        // Al cambiar de pestaña, la anterior vuelve a su primer nivel (con el foco donde quedó): nada queda pegado.
        if (i != _vista.value.seccion) OrigamiSec.alSalirDeSeccion()
        OrigamiSec.cerrarFicha()
        cambiar { it.copy(seccion = i, espacio = false, menu = null, nota = null) }
        OrigamiSec.alEntrar(i)
        preparar(Diptico.estado.value)
    }

    /** Desde Universos (pantalla de siempre mientras se rediseña), de vuelta al Inicio ORIGAMI. */
    fun volverAlInicio() {
        Sonidos.atras()
        cambiar { it.copy(seccion = 0, zona = "nav", indice = 0) }
        preparar(Diptico.estado.value)
    }

    fun abrirEspacio() {
        Sonidos.pagina()
        cambiar { it.copy(espacio = true, zona = "espacio", indice = 0, nota = null) }
    }

    fun cerrarEspacio(focoA: String = "carrusel") {
        Sonidos.pagina()
        cambiar { it.copy(espacio = false, zona = focoA, indice = 0) }
    }

    fun alternarEspacio() { if (_vista.value.espacio) cerrarEspacio() else abrirEspacio() }

    /** DIPPO elige un juego que nunca abriste y lo deja listo en el Inicio. */
    fun recomendar() {
        val e = Diptico.estado.value
        val opciones = e.juegos.filter { e.datos[it.clave]?.oculto != true && (e.datos[it.clave]?.tiempo ?: 0L) == 0L && it.clave != e.juegoSel }
            .ifEmpty { e.juegos.filter { e.datos[it.clave]?.oculto != true && it.clave != e.juegoSel } }
        val j = opciones.randomOrNull() ?: return
        cambiar { it.copy(espacio = false, menu = null, zona = "carrusel", seccion = 0) }
        Diptico.elegirJuego(j.clave)
        saludar()
        decir("Te propongo ${j.titulo}. " + if ((e.datos[j.clave]?.tiempo ?: 0L) == 0L) "Nunca lo has abierto y te puede gustar." else "Hace rato que no lo juegas.", 6500)
    }

    fun alternarFavorito() {
        val j = destacado(Diptico.estado.value) ?: return
        Diptico.alternarFavorito(j.clave)
    }

    // ———————————————————————————— DIPPO ————————————————————————————

    private var tNota: Job? = null
    private var tReaccion: Job? = null

    fun decir(texto: String, ms: Long = 6000) {
        if (_vista.value.dippoOculto) return
        cambiar { it.copy(nota = texto, notaN = it.notaN + 1) }
        tNota?.cancel()
        tNota = Diptico.scope.launch { delay(ms); cambiar { it.copy(nota = null) } }
    }

    fun callar() { tNota?.cancel(); cambiar { it.copy(nota = null) } }

    fun saludar() = cambiar { it.copy(saludo = it.saludo + 1) }

    /** DIPPO no habla solo: «Silencio por una hora» o, en Origami Studio, «En silencio». */
    private fun callado(): Boolean = OrigamiEstilo.dippoSilencio || SystemClock.elapsedRealtime() < _vista.value.calladoHasta

    /** Al detenerse en un juego un momento, DIPPO comenta algo solo si tiene algo útil que decir. */
    fun reaccionarDippo() {
        tReaccion?.cancel()
        if (_vista.value.nota != null) callar()
        if (callado() || _vista.value.dippoOculto) return
        tReaccion = Diptico.scope.launch {
            delay(1800)
            val e = Diptico.estado.value
            val v = _vista.value
            if (v.espacio || v.menu != null || !origamiActivo(e)) return@launch
            val j = destacado(e) ?: return@launch
            val d = e.datos[j.clave]
            val frase = when {
                d?.paso?.isNotBlank() == true -> "Tu próximo paso en ${j.titulo}: ${d.paso}"
                (d?.tiempo ?: 0L) > 0L && (d?.ultimo ?: 0L) > 0L -> "Esta la dejaste a medias. ¿Volvemos a ${j.titulo}?"
                else -> return@launch
            }
            decir(frase, 5200)
        }
    }

    /** El saludo del comienzo (una vez por sesión de la app). */
    fun saludoInicial(e: Estado) {
        if (saludado || _vista.value.dippoOculto) return
        saludado = true
        val ultimo = Diptico.ultimoJugado(e)
        saludar()
        // En una fecha especial, DIPPO saluda con su mensaje (¡Felices Fiestas Patrias!, ¡Feliz Navidad!…).
        val fiesta = OrigamiFechas.activa
        decir(when {
            fiesta != null && ultimo != null -> "${fiesta.tema.mensaje.ifBlank { "¡Hoy es ${fiesta.nombre}!" }} ¿Seguimos con ${ultimo.titulo}?"
            fiesta != null -> fiesta.tema.mensaje.ifBlank { "¡Hoy es ${fiesta.nombre}!" }
            ultimo != null -> "¡Qué bueno verte de nuevo! ¿Seguimos con ${ultimo.titulo}?"
            else -> "¡Hola! Elige un juego y lo abrimos."
        }, 7000)
    }
    private var saludado = false

    /**
     * Todo lo que DIPPO sabe hacer, en cuatro grupos (las cuatro columnas de su ventana).
     * El mando recorre la ventana como una grilla: arriba/abajo dentro del grupo, izquierda/derecha entre grupos.
     */
    fun gruposDippo(): List<GrupoDippo> {
        val e = Diptico.estado.value
        val j = destacado(e)
        return listOf(
            GrupoDippo("Descubrir", "M18 4l4 10 10 4-10 4-4 10-4-10-10-4 10-4z", listOf(
                OpcionOrigami("Recomiéndame un juego", icono = "M18 4l4 10 10 4-10 4-4 10-4-10-10-4 10-4z") { cerrarMenu(); recomendar() },
                OpcionOrigami("Mi actividad", icono = "M8 28V18M15 28V10M22 28V15M29 28V7") { cerrarMenu(); irASeccion(3); cambiar { it.copy(zona = "sec") } },
                OpcionOrigami("Tu año", icono = "M6 10h24v20H6zM6 16h24M12 6v7M24 6v7") { cerrarMenu(); Diptico.abrirTuAno() },
            )),
            GrupoDippo("Organizar", "M5 11h10l3 4h13v15H5z", listOf(
                OpcionOrigami("Ordenar mis colecciones", icono = "M5 11h10l3 4h13v15H5z") { cerrarMenu(); irASeccion(2); cambiar { it.copy(zona = "sec") } },
                OpcionOrigami("Buscar un juego", icono = "M15 24a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM22 22l9 9") { cerrarMenu(); Diptico.abrirBuscar() },
                OpcionOrigami("Juegos ocultos", icono = "M4 18s5-9 14-9 14 9 14 9-5 9-14 9S4 18 4 18zM8 30 28 6") { cerrarMenu(); Diptico.abrirJuegosOcultos() },
            )),
            GrupoDippo("Tu partida", "M8 30V8l10 6 10-6v22l-10-6z", listOf(
                OpcionOrigami("¿Dónde quedé?", "notas", "M8 30V8l10 6 10-6v22l-10-6z") { cerrarMenu(); Diptico.abrirQuedaste() },
                OpcionOrigami("Guía de botones", icono = "M8 12h20a5 5 0 0 1 5 5v4a5 5 0 0 1-5 5H8a5 5 0 0 1-5-5v-4a5 5 0 0 1 5-5zM10 16v6M7 19h6M24 17v.5M27 20v.5") { cerrarMenu(); Diptico.mostrarGuiaBotones() },
                OpcionOrigami("Ver la introducción", icono = "M9 6v24l20-12z") { cerrarMenu(); OrigamiIntro.abrir() },
            )),
            GrupoDippo("DIPPO", "M18 6a10 10 0 0 1 10 10v4H8v-4A10 10 0 0 1 18 6zM10 20l-3 9M15 20l-1 10M21 20l1 10M26 20l3 9", listOf(
                OpcionOrigami("Mi perfil", icono = "M18 16a6 6 0 1 0 0-12 6 6 0 0 0 0 12zM7 32a11 11 0 0 1 22 0") { abrirPerfil() },
                OpcionOrigami("Silencio por una hora", if (callado()) "sí" else "no", "M6 14h6l8-6v20l-8-6H6zM25 14l6 8M31 14l-6 8") {
                    val ahora = SystemClock.elapsedRealtime()
                    cambiar { it.copy(calladoHasta = if (callado()) 0L else ahora + 3_600_000L, nota = null) }
                },
                OpcionOrigami("Ocultar a DIPPO", icono = "M4 18s5-9 14-9 14 9 14 9-5 9-14 9S4 18 4 18zM8 30 28 6") {
                    cerrarMenu()
                    runCatching { Diptico.almacen.guardarTexto("origamiDippoOculto", "1") }
                    cambiar { it.copy(dippoOculto = true, nota = null) }
                },
                OpcionOrigami("Ajustes de DIPPO", "Sistema", "M18 23a5 5 0 1 0 0-10 5 5 0 0 0 0 10zM18 4v5M18 27v5M4 18h5M27 18h5M8 8l3.5 3.5M24.5 24.5 28 28M8 28l3.5-3.5M24.5 11.5 28 8") {
                    cerrarMenu(); OrigamiSec.abrirSistemaEn(Seccion.G_DIPPO); cambiar { it.copy(zona = "sec") }
                },
            )),
        )
    }

    fun opcionesDippo(): List<OpcionOrigami> = gruposDippo().flatMap { it.opciones }

    /** Las ventanas grandes (fondo desenfocado y columnas): la de DIPPO y la de tu perfil. */
    val VENTANAS = setOf("dippo", "perfil", "perfil_logros")

    /** Abre tu perfil: tu imagen, tus datos, tus logros y tus cuentas, todo en una ventana como la de DIPPO. */
    fun abrirPerfil() { Sonidos.abrir(); callar(); cambiar { it.copy(menu = "perfil", menuIndice = 0, cargandoDippo = false) } }

    private fun opcionDe(o: Opcion, icono: String, volver: String = "perfil"): OpcionOrigami = OpcionOrigami(o.titulo, o.valor, icono) {
        if (o.alternativas != null) { OrigamiSec.objetivoOpcion = o; OrigamiSec.volverMenu = volver; abrirMenu("alternativas") }
        else { cerrarMenu(); o.accion() }
    }

    /** Todo lo tuyo, en cuatro grupos: sale de las mismas opciones del perfil de siempre (nada inventado). */
    fun gruposPerfil(): List<GrupoDippo> {
        val e = Diptico.estado.value
        val ops = runCatching { Diptico.opcionesPerfil(e) }.getOrDefault(emptyList()).associateBy { it.titulo }
        fun op(t: String, ic: String) = ops[t]?.let { opcionDe(it, ic) }
        val ganados = runCatching { Diptico.logrosDippoGanados() }.getOrDefault(0)
        val imagen = listOfNotNull(
            op("Editar mi perfil", "M6 30l4-1 17-17-3-3L7 26zM21 9l3 3"),
            op("Mi foto", "M5 9h26v20H5zM5 24l8-7 6 5 4-3 8 6M24 14v.5"),
            op("Mi personaje", "M18 16a6 6 0 1 0 0-12 6 6 0 0 0 0 12zM7 32a11 11 0 0 1 22 0"),
            op("Marco de la foto", "M18 30a12 12 0 1 0 0-24 12 12 0 0 0 0 24zM18 24a6 6 0 1 0 0-12 6 6 0 0 0 0 12z"),
            op("Título", "M6 10h24M18 10v20M12 30h12"),
        )
        val datos = listOfNotNull(
            op("Tu nombre", "M6 28h24M9 22l9-16 9 16M12 17h12"),
            op("Apodo", "M24 18a6 6 0 1 1-2-4.5V20a3 3 0 0 0 6 0v-2a10 10 0 1 0-4 8"),
            op("Fecha de nacimiento", "M6 10h24v20H6zM6 16h24M12 6v7M24 6v7"),
            op("Mi color", "M18 31a13 13 0 1 1 13-13c0 4-3 5-6 5h-3a3 3 0 0 0-2 5c1 1 0 3-2 3zM11 15v.5M17 10v.5M24 13v.5"),
            op("Consola favorita", "M8 12h20a5 5 0 0 1 5 5v4a5 5 0 0 1-5 5H8a5 5 0 0 1-5-5v-4a5 5 0 0 1 5-5zM10 16v6M7 19h6M24 17v.5M27 20v.5"),
        )
        val logros = listOfNotNull(
            OpcionOrigami("Logros de DIPPO", "$ganados de ${LogrosDippo.LISTA.size}", "M10 6h16v8a8 8 0 0 1-16 0zM10 9H5a5 5 0 0 0 5 6M26 9h5a5 5 0 0 1-5 6M18 22v6M12 31h12") {
                Sonidos.abrir(); cambiar { it.copy(menu = "perfil_logros", menuIndice = 0) }
            },
            op("Tu año", "M6 10h24v20H6zM6 16h24M12 6v7M24 6v7"),
            OpcionOrigami("Mi actividad", icono = "M8 28V18M15 28V10M22 28V15M29 28V7") { cerrarMenu(); irASeccion(3); cambiar { it.copy(zona = "sec") } },
            op("Mostrar mis horas", "M18 31a13 13 0 1 0 0-26 13 13 0 0 0 0 26zM18 11v8l5 3"),
        )
        val cuenta = listOfNotNull(
            OpcionOrigami("Mi tarjeta", "abrir", "M5 8h26v20H5zM10 14h9M10 20h13M24 14h3") { cerrarMenu(); Diptico.abrirPerfil() },
            OpcionOrigami("Amigos", if (e.extra.discordAvatar.isNotBlank()) "Discord" else "", "M13 16a5 5 0 1 0 0-10 5 5 0 0 0 0 10zM4 30a9 9 0 0 1 18 0M25 16a4 4 0 1 0 0-8M27 21a7 7 0 0 1 6 9") {
                cerrarMenu(); Diptico.abrirAmigos(android.view.Display.DEFAULT_DISPLAY)
            },
            OpcionOrigami("Cuentas y conexiones", e.usuarioRA.ifBlank { "" }, "M14 22a6 6 0 0 1 0-8l4-4a6 6 0 0 1 8 8l-2 2M22 14a6 6 0 0 1 0 8l-4 4a6 6 0 0 1-8-8l2-2") {
                cerrarMenu(); OrigamiSec.abrirSistemaEn(Seccion.LOGROS); cambiar { it.copy(zona = "sec") }
            },
            OpcionOrigami("Respaldo", "Drive", "M10 26h17a6 6 0 0 0 0-12 9 9 0 0 0-17-2 7 7 0 0 0 0 14zM18 14v9M14 19l4 4 4-4") {
                cerrarMenu(); OrigamiSec.abrirSistemaEn(Seccion.SISTEMA); cambiar { it.copy(zona = "sec") }
            },
        )
        return listOf(GrupoDippo("Tu imagen", "M18 16a6 6 0 1 0 0-12 6 6 0 0 0 0 12zM7 32a11 11 0 0 1 22 0", imagen),
            GrupoDippo("Tus datos", "M7 4h22v28H7zM12 12h12M12 18h12M12 24h8", datos),
            GrupoDippo("Tus logros", "M10 6h16v8a8 8 0 0 1-16 0zM18 22v6M12 31h12", logros),
            GrupoDippo("Tu cuenta", "M14 22a6 6 0 0 1 0-8l4-4a6 6 0 0 1 8 8l-2 2", cuenta)).filter { it.opciones.isNotEmpty() }
    }

    fun gruposDe(m: String): List<GrupoDippo> = when (m) { "dippo" -> gruposDippo(); "perfil" -> gruposPerfil(); else -> emptyList() }

    /** Mover el foco en la ventana de DIPPO: [dx] cambia de grupo (misma fila o la última), [dy] baja o sube dentro del grupo. */
    fun moverDippo(dx: Int, dy: Int) = moverGrilla(_vista.value.menu ?: "dippo", dx, dy)

    fun moverGrilla(m: String, dx: Int, dy: Int) {
        if (m == "perfil_logros") {
            val n = LogrosDippo.LISTA.size
            val i = (_vista.value.menuIndice + dx + dy * 3).coerceIn(0, n - 1)
            if (i != _vista.value.menuIndice) { Sonidos.mover(); cambiar { it.copy(menuIndice = i) } }
            return
        }
        val g = gruposDe(m)
        if (g.isEmpty()) return
        var k = _vista.value.menuIndice
        var col = 0
        while (col < g.size - 1 && k >= g[col].opciones.size) { k -= g[col].opciones.size; col++ }
        var fila = k
        if (dx != 0) {
            val nc = (col + dx).coerceIn(0, g.size - 1)
            if (nc == col) return
            col = nc; fila = fila.coerceAtMost(g[col].opciones.size - 1)
        } else {
            val nf = (fila + dy).coerceIn(0, g[col].opciones.size - 1)
            if (nf == fila) return
            fila = nf
        }
        Sonidos.mover()
        val i = g.take(col).sumOf { it.opciones.size } + fila
        cambiar { it.copy(menuIndice = i) }
    }

    fun opcionesJuego(): List<OpcionOrigami> {
        val e = Diptico.estado.value
        val j = destacado(e) ?: return emptyList()
        val fav = e.datos[j.clave]?.favorito == true
        val l = mutableListOf(
            OpcionOrigami("Ver la ficha del juego") { cerrarMenu(); OrigamiSec.abrirFicha(j.clave) },
            OpcionOrigami("Favorito", if (fav) "sí" else "no") { Diptico.alternarFavorito(j.clave) },
            OpcionOrigami("Editar el juego", "nombre e imágenes") { cerrarMenu(); Diptico.abrirEditorJuego(j.clave) },
            OpcionOrigami("Agregar a una colección") { OrigamiSec.objetivo = j.clave; cambiar { it.copy(menu = "coleccion", menuIndice = 0) } },
            OpcionOrigami("Ver la introducción") { cerrarMenu(); OrigamiIntro.abrir() },
        )
        if (_vista.value.dippoOculto) l += OpcionOrigami("Mostrar a DIPPO") {
            runCatching { Diptico.almacen.guardarTexto("origamiDippoOculto", "0") }
            cambiar { it.copy(dippoOculto = false) }
            cerrarMenu()
        }
        return l
    }

    fun opciones(menu: String?): List<OpcionOrigami> = when (menu) {
        "dippo" -> opcionesDippo(); "juego" -> opcionesJuego(); "perfil" -> gruposPerfil().flatMap { it.opciones }
        "coleccion" -> OrigamiSec.opcionesColeccion(); "alternativas" -> OrigamiSec.opcionesAlternativas()
        else -> emptyList()
    }

    fun abrirMenu(cual: String) {
        if (cual == "dippo" && _vista.value.dippoOculto) return
        Sonidos.abrir()
        callar()
        cambiar { it.copy(menu = cual, menuIndice = 0, cargandoDippo = false) }
    }

    fun cerrarMenu() { if (_vista.value.menu != null) { Sonidos.atras(); cambiar { it.copy(menu = null) } } }

    private val DIRECCIONES = setOf(KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN)

    // ———————————————————————————— mando ————————————————————————————

    /** Accesos rápidos de la pantalla de abajo (doble pantalla). */
    val RAPIDAS = listOf("Favorito", "Ficha", "Emulador", "Buscar")

    fun usarRapida(i: Int) {
        val e = Diptico.estado.value
        val j = destacado(e) ?: return
        when (i) {
            0 -> Diptico.alternarFavorito(j.clave)
            1 -> OrigamiSec.abrirFicha(j.clave)
            2 -> Diptico.abrirEditorJuego(j.clave)
            3 -> Diptico.abrirBuscar()
        }
    }

    /** Los bloques de Tu espacio, en orden de lectura: actividad, colecciones, más jugado, biblioteca y pendientes. */
    fun usarBloque(i: Int, masJugado: String?) {
        when (i) {
            0 -> { irASeccion(3); cambiar { it.copy(zona = "sec") } }
            1 -> { irASeccion(2); cambiar { it.copy(zona = "sec") } }
            2 -> masJugado?.let { c ->
                cerrarEspacio()
                Diptico.elegirJuego(c)
                decir("Tu más jugado de estos días. ¿Le damos otro rato?", 4200)
            }
            3 -> OrigamiSec.abrirTodo()
            4 -> recomendar()
        }
    }

    private fun mover(e: Estado, dx: Int, dy: Int) {
        val v = _vista.value
        val doble = false  // desde la 3.0.2 Origami siempre se arma como una pantalla (la Thor arriba entera)
        val lista = recientes(e)
        val iSel = lista.indexOfFirst { it.clave == e.juegoSel }.coerceAtLeast(0)
        fun a(zona: String, i: Int = 0) = cambiar { it.copy(zona = zona, indice = i) }
        when (v.zona) {
            "nav" -> when {
                dy != 0 -> { val n = (v.indice + dy).coerceIn(0, SECCIONES.size - 1); if (n != v.indice) { Sonidos.mover(); a("nav", n) } }
                dx > 0 && v.seccion != 0 -> { Sonidos.mover(); a("sec") }
                dx > 0 -> a(if (v.espacio) "espacio" else "carrusel")
            }
            "carrusel" -> when {
                dx < 0 && iSel == 0 -> a("nav", v.seccion)
                dx != 0 -> lista.getOrNull(iSel + dx)?.let { elegir(it) } ?: Sonidos.borde()
                dy < 0 -> a("hero", 0)
                dy > 0 -> if (doble) a("rapidas", 0) else abrirEspacio()
            }
            "hero" -> when {
                dx < 0 -> if (v.indice == 0) a("nav", v.seccion) else a("hero", 0)
                dx > 0 -> a("hero", 1)
                dy > 0 -> a("carrusel")
            }
            "rapidas" -> when {
                dx < 0 -> if (v.indice == 0) a("nav", v.seccion) else a("rapidas", v.indice - 1)
                dx > 0 -> a("rapidas", (v.indice + 1).coerceAtMost(RAPIDAS.size - 1))
                dy < 0 -> a("carrusel")
                dy > 0 -> abrirEspacio()
            }
            "espacio" -> {
                val i = v.indice
                val fila1 = i < 3
                when {
                    dx < 0 -> if (i == 0 || i == 3) a("nav", v.seccion) else a("espacio", i - 1)
                    dx > 0 -> a("espacio", (i + 1).coerceAtMost(if (fila1) 2 else 4))
                    dy > 0 && fila1 -> a("espacio", if (i == 0) 3 else 4)
                    dy < 0 -> if (fila1) cerrarEspacio(if (doble) "rapidas" else "carrusel") else a("espacio", if (i == 3) 0 else 1)
                }
            }
        }
    }

    private fun aceptar(e: Estado, masJugado: String?) {
        val v = _vista.value
        when (v.zona) {
            "nav" -> { irASeccion(v.indice); cambiar { it.copy(zona = if (v.indice != 0) "sec" else if (it.espacio) "espacio" else "carrusel") } }
            "carrusel" -> Diptico.jugar()
            "hero" -> if (v.indice == 0) Diptico.jugar() else abrirMenu("juego")
            "rapidas" -> usarRapida(v.indice)
            "espacio" -> usarBloque(v.indice, masJugado)
        }
    }

    private fun atras() {
        val v = _vista.value
        when {
            // En las pestañas, B en la columna vuelve al Inicio.
            v.zona == "nav" && v.seccion != 0 -> { irASeccion(0); cambiar { it.copy(zona = "carrusel", indice = 0) } }
            v.espacio -> cerrarEspacio("carrusel")
            v.zona != "carrusel" -> { Sonidos.atras(); cambiar { it.copy(zona = "carrusel", indice = 0) } }
        }
    }

    /** El más jugado de los últimos 30 días (para el bloque de Tu espacio y el mando). */
    fun masJugado(e: Estado): Pair<Juego, Long>? =
        TuAno.porJuegoUltimosDias(30).entries.sortedByDescending { it.value }
            .firstNotNullOfOrNull { (c, s) -> e.juegosPorClave[c]?.let { it to s } }

    private var yLargo = false

    /** Teclas que, con la ficha abierta, siguen su camino de siempre (no se tragan). */
    private val TECLAS_SUELTAS = setOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_BUTTON_R2)

    private fun esA(code: Int) = code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
    private fun esB(code: Int) = code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_ESCAPE

    /**
     * El mando de ORIGAMI. true si la tecla ya se usó. Start, Home, el volumen, los gatillos y mantener Select siguen por
     * el camino de siempre (centro de control, intercambiar pantallas…).
     *
     * Cruceta: mueve el foco (pestañas ↔ juego destacado ↔ carrusel ↔ accesos ↔ Tu espacio). A: usa lo enfocado (en el
     * carrusel, juega). B: vuelve. X: ficha. Y: favorito; mantener Y: menú de DIPPO. Select: Tu espacio. L1/R1: saltan
     * de a cuatro juegos.
     */
    fun tecla(ev: KeyEvent, e: Estado): Boolean {
        val code = ev.keyCode
        val abajo = ev.action == KeyEvent.ACTION_DOWN
        val arriba = ev.action == KeyEvent.ACTION_UP
        val v = _vista.value
        if (abajo && ev.repeatCount == 0 && v.seccion == 0) preparar(e)
        // La introducción tapa todo: solo ella recibe el mando.
        if (OrigamiIntro.vista.value.on) return OrigamiIntro.tecla(ev, e)
        // Menú de papel abierto: solo él recibe el mando.
        v.menu?.let { m ->
            val ops = opciones(m)
            when {
                m == "perfil_logros" && esB(code) && arriba -> { Sonidos.atras(); cambiar { it.copy(menu = "perfil", menuIndice = 0) } }
                m == "perfil_logros" && esA(code) -> {}
                m in VENTANAS && abajo && code in DIRECCIONES -> when (code) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> moverDippo(-1, 0); KeyEvent.KEYCODE_DPAD_RIGHT -> moverDippo(1, 0)
                    KeyEvent.KEYCODE_DPAD_UP -> moverDippo(0, -1); else -> moverDippo(0, 1)
                }
                code == KeyEvent.KEYCODE_DPAD_UP && abajo -> { Sonidos.mover(); cambiar { it.copy(menuIndice = (it.menuIndice - 1).coerceAtLeast(0)) } }
                code == KeyEvent.KEYCODE_DPAD_DOWN && abajo -> { Sonidos.mover(); cambiar { it.copy(menuIndice = (it.menuIndice + 1).coerceAtMost(ops.size - 1)) } }
                esA(code) && arriba -> ops.getOrNull(v.menuIndice)?.let { Sonidos.aceptar(); it.accion() }
                esB(code) && arriba -> cerrarMenu()
                // Soltar la Y que abrió el menú no lo cierra; otra Y sí.
                code == KeyEvent.KEYCODE_BUTTON_Y && arriba -> { cambiar { it.copy(cargandoDippo = false) }; if (yLargo) yLargo = false else cerrarMenu() }
                code == KeyEvent.KEYCODE_BUTTON_START || code == KeyEvent.KEYCODE_HOME || code == KeyEvent.KEYCODE_BUTTON_MODE -> return false
            }
            return true
        }
        val sv = OrigamiSec.vista.value
        // Y corto (3.0.6): abre el editor del juego (sus opciones: nombre, imágenes, emulador…). Mantener Y: menú de DIPPO.
        if (code == KeyEvent.KEYCODE_BUTTON_Y) {
            if (abajo) {
                if (ev.repeatCount == 0) { yLargo = false; if (!v.dippoOculto) cambiar { it.copy(cargandoDippo = true) } }
                else if (!yLargo && ev.eventTime - ev.downTime > 480) { yLargo = true; abrirMenu("dippo") }
            }
            if (arriba) {
                cambiar { it.copy(cargandoDippo = false) }
                if (!yLargo) when {
                    sv.ficha != null -> Diptico.abrirEditorJuego(sv.ficha)
                    v.seccion != 0 && v.zona == "sec" -> OrigamiSec.juegoEnfocado(e)?.let { Diptico.abrirEditorJuego(it.clave) }
                    v.seccion == 0 -> destacado(e)?.let { Diptico.abrirEditorJuego(it.clave) }
                }
                yLargo = false
            }
            return true
        }
        if (code == KeyEvent.KEYCODE_BUTTON_START || code == KeyEvent.KEYCODE_HOME || code == KeyEvent.KEYCODE_BUTTON_MODE) return false
        // La ficha abierta recibe el resto del mando.
        if (sv.ficha != null) return OrigamiSec.teclaFicha(ev, e) || code !in TECLAS_SUELTAS
        if (v.seccion != 0 && v.zona == "sec") {
            when (code) {
                KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1 -> { if (abajo) OrigamiSec.lr(e, if (code == KeyEvent.KEYCODE_BUTTON_L1) -1 else 1); return true }
                KeyEvent.KEYCODE_BUTTON_X -> { if (arriba) OrigamiSec.x(e); return true }
                KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_THUMBR, KeyEvent.KEYCODE_BUTTON_THUMBL -> return true
            }
            if (OrigamiSec.tecla(ev, e)) return true
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> { if (abajo) mover(e, -1, 0); return true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { if (abajo) mover(e, 1, 0); return true }
            KeyEvent.KEYCODE_DPAD_UP -> { if (abajo) mover(e, 0, -1); return true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { if (abajo) mover(e, 0, 1); return true }
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1 -> {
                if (abajo && v.zona == "carrusel") {
                    val l = recientes(e)
                    val i = l.indexOfFirst { it.clave == e.juegoSel }.coerceAtLeast(0)
                    l.getOrNull((i + if (code == KeyEvent.KEYCODE_BUTTON_L1) -4 else 4).coerceIn(0, l.size - 1))?.let { elegir(it) }
                }
                return true
            }
            KeyEvent.KEYCODE_BUTTON_X -> { if (arriba) destacado(e)?.let { OrigamiSec.abrirFicha(it.clave) }; return true }
            KeyEvent.KEYCODE_BUTTON_SELECT -> { if (arriba && v.seccion == 0) alternarEspacio(); return true }
            KeyEvent.KEYCODE_BUTTON_THUMBR, KeyEvent.KEYCODE_BUTTON_THUMBL -> return true
        }
        // A en el carrusel o en «Continuar» sigue el camino de siempre: juega (y mantener A elige en qué pantalla).
        if (esA(code)) {
            if (v.seccion == 0 && (v.zona == "carrusel" || (v.zona == "hero" && v.indice == 0))) return false
            if (arriba) aceptar(e, masJugado(e)?.first?.clave)
            return true
        }
        if (esB(code)) { if (arriba) atras(); return true }
        return false
    }

    /** En Universos o Archivo (pantallas de siempre): B en la raíz vuelve al Inicio ORIGAMI. */
    fun teclaDeSiempre(ev: KeyEvent, e: Estado): Boolean {
        if (!esB(ev.keyCode) || _vista.value.seccion != 1) return false
        // En la lista de consolas, B vuelve al Inicio ORIGAMI; dentro de una consola, B vuelve a la lista de consolas.
        if (ev.action == KeyEvent.ACTION_UP) { if (e.enSistemas) volverAlInicio() else { Sonidos.atras(); Diptico.volverASistemas() } }
        return true
    }
}
