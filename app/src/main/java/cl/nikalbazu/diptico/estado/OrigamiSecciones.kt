package cl.nikalbazu.diptico.estado

import android.view.KeyEvent
import cl.nikalbazu.diptico.audio.Sonidos
import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * Origami · las pestañas por dentro (fase 5, prototipo aprobado por Nicolás el 14 dic 2026):
 *   Universos   · tus consolas en exposición; al entrar, sus juegos en cinco vistas (estante, galería, archivo, mosaico, cine).
 *   Colecciones · carpetas (automáticas y tuyas) que se abren ahí mismo, con las carátulas pegadas en una hoja.
 *   Actividad   · tu historial real (TuAno y los datos de cada juego).
 *   Estudio     · Origami Studio: acento, papel, fondo, letras, efectos, animaciones y DIPPO.
 *   Sistema     · los ajustes de siempre (las mismas opciones del menú), como fichas de un archivador.
 *   Ficha       · el juego con sus datos propios y de origen, en una franja horizontal.
 * Igual que Origami.kt: nada de esto vive en Estado; la vista se observa aparte con [OrigamiSec.vista].
 */

data class OrigamiSecVista(
    // Universos
    val u: Int = 0,
    val dentro: Boolean = false,
    val modo: String = "estante",
    val filtro: String = "todos",
    /** -1 = el foco está en los juegos; 0..8 = en la barra (5 vistas + 4 filtros). */
    val barra: Int = -1,
    /** El juego enfocado dentro de un universo o una colección. */
    val a: Int = 0,
    // Colecciones
    val c: Int = 0,
    val cDentro: Boolean = false,
    // Actividad
    val act: Int = 0,
    // Estudio
    val est: Int = 0,
    /** En «Look de DIPPO»: la fila elegida (estilo, papel, reverso, ojos, cara, accesorio, cambia solo). */
    val lookFila: Int = 0,
    /** -1 = eligiendo categoría; 0.. = eligiendo una opción de la categoría. */
    val estOpc: Int = -1,
    // Sistema
    val sis: Int = 0,
    /** -1 = en las fichas; 0.. = en la lista de ajustes. */
    val sisFila: Int = -1,
    /** Fila abierta con su submenú (-1 = ninguna) y la fila enfocada dentro. */
    val sisSub: Int = -1,
    val subFila: Int = 0,
    /** Una sección de ajustes que no es ficha (Idioma, Música…), abierta desde una opción: su nombre de [Seccion]. */
    val sisOtra: String = "",
    // Ficha
    val ficha: String? = null,
    /** "b" botones o "d" datos. */
    val fz: String = "b",
    val fi: Int = 0,
    /** Dónde quedó el foco en cada universo y colección (id → juego), para volver justo ahí. */
    val aPorU: Map<String, Int> = emptyMap(),
    val aPorC: Map<String, Int> = emptyMap(),
)

/** Un universo (una consola con juegos, o «Todo»). */
data class UniversoOrigami(val id: String, val sigla: String, val nombre: String, val consola: Consola?, val juegos: List<Juego>)

/** Una carpeta de Colecciones. [id] null = la tarjeta «Nueva colección». */
data class ColeccionOrigami(val id: String?, val nombre: String, val auto: Boolean, val juegos: List<Juego>)

object OrigamiSec {
    private val _vista = MutableStateFlow(OrigamiSecVista())
    val vista: StateFlow<OrigamiSecVista> get() = _vista
    fun cambiar(f: (OrigamiSecVista) -> OrigamiSecVista) { _vista.value = f(_vista.value) }
    fun reiniciar() { _vista.value = OrigamiSecVista(); nDatos = 0; objetivo = null }

    val MODOS = listOf("estante", "galeria", "archivo", "mosaico", "cine")
    val NOMBRE_MODO = mapOf("estante" to "Estante", "galeria" to "Galería", "archivo" to "Archivo", "mosaico" to "Mosaico", "cine" to "Cine")
    val FILTROS = listOf("todos", "favoritos", "sinjugar", "recientes")
    val NOMBRE_FILTRO = mapOf("todos" to "Todos", "favoritos" to "Favoritos", "sinjugar" to "Sin jugar", "recientes" to "Recientes")

    /** Cuántos juegos hay por fila en cada vista (la pantalla dibuja exactamente estas columnas). */
    fun columnas(modo: String, doble: Boolean): Int = when (modo) {
        "estante" -> if (doble) 6 else 7
        "galeria" -> if (doble) 2 else 3
        "mosaico" -> if (doble) 4 else 6
        else -> 1
    }

    // ———————————————————————————— datos ————————————————————————————

    private var cacheU: Triple<List<Juego>, Map<String, cl.nikalbazu.diptico.data.DatosJuego>, List<UniversoOrigami>>? = null

    fun universos(e: Estado): List<UniversoOrigami> {
        cacheU?.let { if (it.first === e.juegos && it.second === e.datos) return it.third }
        val vis = e.juegos.filter { e.datos[it.clave]?.oculto != true }
        val todos = UniversoOrigami("todo", "TODO", "Toda tu biblioteca", null, vis)
        val porConsola = vis.groupBy { it.consolaId }
        val l = listOf(todos) + e.consolasConJuegos.mapNotNull { c -> porConsola[c.id]?.let { UniversoOrigami(c.id, c.nombre, c.bonito, c, it) } }
        cacheU = Triple(e.juegos, e.datos, l)
        return l
    }

    private var cacheBase: List<Juego>? = null
    private var cacheDatosL: Any? = null
    private var cacheFiltro = ""
    private var cacheL: List<Juego> = emptyList()

    /** Los juegos de un universo o una colección, con el filtro elegido (se recalcula solo si algo cambió). */
    fun filtrar(e: Estado, base: List<Juego>, filtro: String): List<Juego> {
        if (base === cacheBase && e.datos === cacheDatosL && filtro == cacheFiltro) return cacheL
        val l = when (filtro) {
            "favoritos" -> base.filter { e.datos[it.clave]?.favorito == true }
            "sinjugar" -> base.filter { (e.datos[it.clave]?.tiempo ?: 0L) == 0L }
            "recientes" -> base.filter { (e.datos[it.clave]?.ultimo ?: 0L) > 0L }.sortedByDescending { e.datos[it.clave]?.ultimo ?: 0L }
            else -> base
        }.let { if (filtro == "recientes") it else it.sortedBy { j -> j.titulo.lowercase() } }
        cacheBase = base; cacheDatosL = e.datos; cacheFiltro = filtro; cacheL = l
        return l
    }

    fun universoActual(e: Estado): UniversoOrigami? = universos(e).getOrNull(_vista.value.u)

    /** Lo que se ve dentro: los juegos del universo o de la colección abierta. */
    fun listaAdentro(e: Estado): List<Juego> {
        val v = _vista.value
        val s = Origami.vista.value.seccion
        return when {
            s == 1 && v.dentro -> universoActual(e)?.let { filtrar(e, it.juegos, v.filtro) } ?: emptyList()
            s == 2 && v.cDentro -> colecciones(e).getOrNull(v.c)?.juegos ?: emptyList()
            else -> emptyList()
        }
    }

    private var cacheC: Triple<Any, Any, List<ColeccionOrigami>>? = null

    /** Favoritos (automática), tus colecciones, las dos automáticas de siempre y, al final, «Nueva colección». */
    fun colecciones(e: Estado): List<ColeccionOrigami> {
        cacheC?.let { if (it.first === e.colecciones && it.second === e.datos && cacheCJuegos === e.juegos) return it.third }
        val vis = e.juegos.filter { e.datos[it.clave]?.oculto != true }
        val porClave = e.juegosPorClave
        val l = mutableListOf<ColeccionOrigami>()
        l += ColeccionOrigami("auto:favoritos", "Favoritos", true, vis.filter { e.datos[it.clave]?.favorito == true })
        e.colecciones.entries.sortedBy { it.value.nombre.lowercase() }.forEach { (id, c) ->
            l += ColeccionOrigami(id, c.nombre, false, c.juegos.mapNotNull { porClave[it] })
        }
        val mas = vis.filter { (e.datos[it.clave]?.tiempo ?: 0L) > 0L }.sortedByDescending { e.datos[it.clave]?.tiempo ?: 0L }.take(12)
        if (mas.isNotEmpty()) l += ColeccionOrigami("auto:masjugados", "Más jugados", true, mas)
        val sin = vis.filter { (e.datos[it.clave]?.tiempo ?: 0L) == 0L }.sortedBy { it.titulo.lowercase() }
        if (sin.isNotEmpty()) l += ColeccionOrigami("auto:sinabrir", "Sin abrir", true, sin)
        l += ColeccionOrigami(null, "Nueva colección", false, emptyList())
        cacheC = Triple(e.colecciones, e.datos, l); cacheCJuegos = e.juegos
        return l
    }
    private var cacheCJuegos: Any? = null

    /** Las categorías de Origami Studio. */
    val CATEGORIAS = listOf("acento", "fechas", "textura", "fondo", "cine", "letra", "efectos", "animaciones", "dippo", "look", "oficial")

    fun opcionesCategoria(cat: String): List<Pair<String, String>> = when (cat) {
        "acento" -> OrigamiEstilo.ACENTOS.map { it.first to it.second }
        "fechas" -> listOf("auto" to "Solas en su día", "no" to "Apagadas", "elegir" to (OrigamiFechas.activa?.takeIf { OrigamiFechas.modo !in setOf("auto", "no") }?.nombre ?: "Elegir una…"))
        "textura" -> listOf("suaves" to "Suaves", "normales" to "Normales", "intensas" to "Intensas")
        "fondo" -> listOf("grafito" to "Grafito", "mineral" to "Mineral", "petroleo" to "Petróleo")
        "cine" -> listOf("juego" to "Imagen del juego", "papel" to "Paisaje de papel", "desenfoque" to "Portada desenfocada", "tuya" to "Una imagen tuya…")
        "letra" -> listOf("origami" to "Origami", "clasica" to "Clásica")
        "efectos" -> listOf("auto" to "Automática", "alta" to "Alta", "equilibrada" to "Equilibrada", "ahorro" to "Ahorro")
        "animaciones" -> listOf("apagadas" to "Apagadas", "suaves" to "Suaves", "normales" to "Normales", "intensas" to "Intensas")
        "dippo" -> listOf("visible" to "Visible", "silencio" to "En silencio", "oculto" to "Oculto")
        "look" -> DippoEstilo.ESTILOS.map { it.nombre to it.nombre } + ("Personalizado" to "Personalizado")
        else -> listOf("restaurar" to "Volver al tema oficial")
    }

    fun nombreCategoria(cat: String) = when (cat) {
        "acento" -> "Color de acento"; "fechas" -> "Fechas especiales"; "textura" -> "Texturas"; "fondo" -> "Fondo"; "cine" -> "Fondo de Cine"; "letra" -> "Letras"
        "efectos" -> "Efectos"; "animaciones" -> "Animaciones"; "dippo" -> "DIPPO"; "look" -> "Look de DIPPO"; else -> "Tema oficial"
    }

    /** El valor elegido ahora en cada categoría (de los ajustes reales). */
    fun valorCategoria(e: Estado, cat: String): String = when (cat) {
        "acento" -> OrigamiEstilo.acento
        "fechas" -> OrigamiFechas.modo.takeIf { it == "auto" || it == "no" } ?: "elegir"
        "textura" -> OrigamiEstilo.textura
        "fondo" -> OrigamiEstilo.fondo
        "cine" -> Marcos.fondoCine
        "look" -> DippoEstilo.nombreEstilo()
        "letra" -> OrigamiEstilo.letra
        "efectos" -> e.fluidez
        "animaciones" -> e.extra.animaciones
        "dippo" -> Origami.vista.value.let { if (it.dippoOculto) "oculto" else if (OrigamiEstilo.dippoSilencio) "silencio" else "visible" }
        else -> ""
    }

    fun aplicarCategoria(cat: String, valor: String) {
        when (cat) {
            "acento", "textura", "fondo", "letra" -> OrigamiEstilo.poner(cat, valor)
            // Una imagen tuya de fondo para Cine: se elige en tus archivos y queda para todos los juegos.
            "cine" -> if (valor == "tuya") Diptico.pedirImagen("fondoCine") else Marcos.ponerFondoCine(valor)
            "fechas" -> if (valor != "elegir") OrigamiFechas.poner(valor) else {
                // Todas las fechas del calendario, de la más cercana a la más lejana: se usa la que elijas.
                val cal = runCatching { Temas.calendario() }.getOrDefault(emptyList())
                objetivoOpcion = Opcion(
                    "Elige una fecha especial", alternativas = cal.map { (f, d) -> "${f.nombre} · ${d.dayOfMonth}/${d.monthValue}" },
                    elegida = cal.indexOfFirst { it.first.id == OrigamiFechas.modo },
                    elegir = { i -> cal.getOrNull(i)?.let { OrigamiFechas.poner(it.first.id); Diptico.avisar(it.first.tema.mensaje.ifBlank { it.first.nombre }) } },
                ) {}
                volverMenu = null
                Origami.abrirMenu("alternativas")
            }
            "look" -> DippoEstilo.poner("estilo", valor)
            "efectos" -> {
                Diptico.almacen.guardarTexto("fluidez", valor)
                Diptico.actualizar { it.copy(fluidez = valor) }
                Diptico.aplicarFluidez()
            }
            "animaciones" -> {
                Diptico.almacen.guardarTexto("animaciones", valor)
                Diptico.actualizar { it.copy(extra = it.extra.copy(animaciones = valor)) }
            }
            "dippo" -> {
                OrigamiEstilo.ponerDippoSilencio(valor == "silencio")
                val oculto = valor == "oculto"
                runCatching { Diptico.almacen.guardarTexto("origamiDippoOculto", if (oculto) "1" else "0") }
                Origami.cambiar { it.copy(dippoOculto = oculto, nota = null) }
            }
            "oficial" -> {
                OrigamiEstilo.restaurar()
                Origami.cambiar { it.copy(dippoOculto = false) }
                runCatching { Diptico.almacen.guardarTexto("origamiDippoOculto", "0") }
            }
        }
        Sonidos.aceptar()
    }

    // ———————————————————————————— Look de DIPPO ————————————————————————————

    val FILAS_LOOK = listOf("estilo" to "Estilo", "papel" to "Papel", "reverso" to "Reverso de los pliegues", "ojos" to "Ojos",
        "cara" to "Cara", "accesorio" to "Accesorio", "auto" to "Cambia solo")

    fun opcionesLook(fila: String): List<Pair<String, String>> = when (fila) {
        "estilo" -> DippoEstilo.ESTILOS.map { it.nombre to it.nombre }
        "papel" -> DippoEstilo.PAPELES.map { it.toString() to "" }
        "reverso" -> DippoEstilo.REVERSOS.map { it.toString() to "" }
        "ojos" -> DippoEstilo.OJOS.map { it.toString() to "" }
        "cara" -> DippoEstilo.CARAS
        "accesorio" -> DippoEstilo.ACCESORIOS
        else -> DippoEstilo.AUTOS
    }

    fun valorLook(fila: String): String = when (fila) {
        "estilo" -> DippoEstilo.nombreEstilo()
        "papel" -> DippoEstilo.papel.toString()
        "reverso" -> DippoEstilo.reverso.toString()
        "ojos" -> DippoEstilo.ojos.toString()
        "cara" -> DippoEstilo.cara
        "accesorio" -> DippoEstilo.accesorio
        else -> DippoEstilo.auto
    }

    private fun indiceLook(fila: Int): Int {
        val f = FILAS_LOOK[fila].first
        return opcionesLook(f).indexOfFirst { it.first == valorLook(f) }.coerceAtLeast(0)
    }

    /** Toca o elige una opción del look: se aplica al tiro (DIPPO cambia en vivo). */
    fun usarLook(fila: Int, i: Int) {
        val f = FILAS_LOOK.getOrNull(fila)?.first ?: return
        val id = opcionesLook(f).getOrNull(i)?.first ?: return
        DippoEstilo.poner(f, id)
        cambiar { it.copy(lookFila = fila, estOpc = i) }
        Origami.saludar()
    }

    // ———————————————————————————— Sistema ————————————————————————————

    fun fichasSistema(): List<Seccion> = Diptico.seccionesMenu().filter { limpiarOrigami(Diptico.opcionesSeccion(it)).isNotEmpty() }

    fun ajustesSistema(): List<Opcion> {
        val otra = _vista.value.sisOtra.takeIf { it.isNotEmpty() }?.let { runCatching { Seccion.valueOf(it) }.getOrNull() }
        if (otra != null) return limpiarOrigami(Diptico.opcionesSeccion(otra))
        return fichasSistema().getOrNull(_vista.value.sis)?.let { limpiarOrigami(Diptico.opcionesSeccion(it)) } ?: emptyList()
    }

    /** Abre una sección de ajustes dentro de Sistema (en Origami no se abre el menú de antes). */
    fun abrirEnSistema(sec: Seccion?) {
        if (Diptico.estado.value.panel == Panel.MENU) Diptico.actualizar { it.copy(panel = Panel.NINGUNO) }
        if (Origami.vista.value.seccion != 5) Origami.irASeccion(5)
        Origami.cambiar { it.copy(zona = "sec", espacio = false, menu = null) }
        if (sec == null) return
        val i = fichasSistema().indexOf(sec)
        if (i >= 0) cambiar { it.copy(sis = i, sisFila = 0, sisSub = -1, sisOtra = "") }
        else cambiar { it.copy(sisOtra = sec.name, sisFila = 0, sisSub = -1, subFila = 0) }
    }

    /**
     * Ajustes que en Origami no hacen nada (eran del diseño de antes: temas, cajas, grilla, widgets, dock, recorrido,
     * conversación con DIPPO, centro de control…). Se ocultan en Sistema; sus datos guardados no se tocan.
     */
    private val NO_ORIGAMI = setOf(
        "Acomodar el inicio", "Intercambiar pantallas", "Agregar widgets", "Estudio de widgets", "Hablar con DIPPO", "Conversar con DIPPO", "Hablar", "Borrar la conversación",
        "Responder con voz", "Tienda de temas", "Temas de la comunidad", "Temas de fiestas", "Tema", "Cámbiame el tema", "Mezclar mi tema", "Mezcla",
        "Mi tema · fondo", "Configurar por tema", "Música según el tema", "Animar decoraciones", "Modo de efectos", "Modo", "Mis colores", "Color",
        "Alto contraste", "Tamaño de letra", "Escala de la interfaz", "Fondo", "Fondo del inicio", "Estilo del inicio", "Columnas de la grilla",
        "Filas de la grilla", "Tamaño de los juegos", "Tamaño de las cajas", "Forma de las cajas", "Imagen de las cajas", "Cajas en «Todos»",
        "Carpeta «Todos los juegos»", "Detrás de cada consola", "Usar el inicio nuevo", "Volver a mi distribución anterior", "Estante arriba, juego abajo",
        "Juego arriba, estante abajo", "Elegir las apps del dock", "Dock de apps", "Editar accesos", "Agregar un acceso personalizado",
        "Accesos de la cortina", "Ajustes rápidos", "Recorrido por Origami", "Repetir el tutorial", "Ver las novedades de esta versión",
        "Animación de entrada", "Bienvenida al encender", "Páginas", "Colores de la consola", "Colores del juego · Universo", "Imagen en el inicio",
        "Imagen grande (hero)", "Imagen del ícono de carpeta", "Restaurar portada de carpeta", "Acceso directo en el inicio", "Menú simple",
        "Burbuja flotante", "Logo de la consola en las cajas", "Lugar en la lista", "Estudio de Cajas", "DIPPO en el inicio", "Saludo e ideas al llegar",
        "Juego de sonidos", "Imagen en todas las cajas", "Galería de artes",
    )

    /** Quita de una lista (y de sus submenús) lo que no aplica en Origami; un submenú que queda vacío también sale. */
    fun limpiarOrigami(l: List<Opcion>): List<Opcion> {
        if (!origamiUI()) return l
        return l.filter { it.titulo !in NO_ORIGAMI && !it.titulo.startsWith("Cajas de ") }.mapNotNull { o ->
            val sub = o.sub ?: return@mapNotNull o
            val s = limpiarOrigami(sub)
            when {
                s.isEmpty() -> null
                o.titulo.startsWith("Más opciones") -> o.copy(sub = s, valor = "${s.size} ›")
                else -> o.copy(sub = s)
            }
        }
    }

    /** Lo que se ve en la lista: las opciones de la ficha o, con un submenú abierto, las de ese submenú. */
    fun filasVisibles(): List<Opcion> {
        val v = _vista.value
        val l = ajustesSistema()
        return if (v.sisSub >= 0) l.getOrNull(v.sisSub)?.sub ?: emptyList() else l
    }

    private fun usarOpcion(o: Opcion, i: Int) {
        val v = _vista.value
        when {
            o.sub != null && v.sisSub < 0 -> { Sonidos.abrir(); cambiar { it.copy(sisSub = i, subFila = 0) } }
            o.alternativas != null -> { objetivoOpcion = o; volverMenu = null; Origami.abrirMenu("alternativas") }
            else -> { Sonidos.aceptar(); o.accion() }
        }
    }

    /** La opción con lista de alternativas que se está eligiendo en el menú de papel. */
    internal var objetivoOpcion: Opcion? = null
    /** Si el menú de alternativas se abrió desde una ventana (tu perfil), a cuál volver al elegir. */
    internal var volverMenu: String? = null

    fun opcionesAlternativas(): List<OpcionOrigami> {
        val o = objetivoOpcion ?: return emptyList()
        val alt = o.alternativas ?: return emptyList()
        return alt.mapIndexed { i, t -> OpcionOrigami(t, if (i == o.elegida) "✓" else "") {
            o.elegir?.invoke(i)
            val v = volverMenu; volverMenu = null
            if (v != null) Origami.cambiar { it.copy(menu = v, menuIndice = 0) } else Origami.cerrarMenu()
        } }
    }

    fun abrirSistemaEn(s: Seccion) {
        val i = fichasSistema().indexOf(s).coerceAtLeast(0)
        cambiar { it.copy(sis = i, sisFila = -1, sisSub = -1, sisOtra = "") }
        Origami.irASeccion(5)
    }

    // ———————————————————————————— ficha ————————————————————————————

    /** Cuántas tarjetas de datos tiene la ficha abierta (la pantalla las cuenta al armarlas). */
    @Volatile var nDatos = 0

    /** El juego al que apunta el menú «Agregar a una colección». */
    internal var objetivo: String? = null

    fun abrirFicha(clave: String) {
        Sonidos.abrir()
        Origami.callar()
        nDatos = 0
        cambiar { it.copy(ficha = clave, fz = "b", fi = 0) }
    }

    fun cerrarFicha() { if (_vista.value.ficha != null) { Sonidos.atras(); cambiar { it.copy(ficha = null) } } }

    val BOTONES_FICHA = listOf("Jugar", "Favorito", "Colección", "Editar")

    fun usarBotonFicha(i: Int) {
        val c = _vista.value.ficha ?: return
        when (i) {
            0 -> jugar(c)
            1 -> Diptico.alternarFavorito(c)
            2 -> { objetivo = c; Origami.abrirMenu("coleccion") }
            // El editor se abre encima de la ficha: al cerrarlo, la ficha sigue ahí.
            3 -> Diptico.abrirEditorJuego(c)
        }
    }

    /** Juega cualquier juego de la biblioteca: deja la biblioteca como la quiere Origami y lo elige. */
    fun jugar(clave: String) {
        Origami.preparar(Diptico.estado.value)
        Diptico.elegirJuego(clave)
        if (_vista.value.ficha != null) cambiar { it.copy(ficha = null) }
        Diptico.jugar()
    }

    fun opcionesColeccion(): List<OpcionOrigami> {
        val e = Diptico.estado.value
        val c = objetivo ?: return emptyList()
        val l = e.colecciones.entries.sortedBy { it.value.nombre.lowercase() }.map { (id, col) ->
            OpcionOrigami(col.nombre, if (c in col.juegos) "✓" else "") { Diptico.alternarEnColeccion(id, c) }
        }
        return l + OpcionOrigami("Nueva colección…") { Origami.cerrarMenu(); Diptico.abrirTexto("coleccion_nueva") }
    }

    // ———————————————————————————— acciones de cada pestaña ————————————————————————————

    /**
     * Sale de un universo o colección abierta guardando dónde quedó el foco (así, al volver a entrar, aparece ahí).
     * La usan B, el botón «‹ Volver» y el cambio de pestaña: nada se queda «pegado» adentro.
     */
    fun salirAdentro(): Boolean {
        val v = _vista.value
        val e = Diptico.estado.value
        return when {
            v.dentro -> {
                val id = universos(e).getOrNull(v.u)?.id
                cambiar { it.copy(dentro = false, barra = -1, aPorU = if (id != null) it.aPorU + (id to it.a) else it.aPorU) }; true
            }
            v.cDentro -> {
                val id = colecciones(e).getOrNull(v.c)?.id
                cambiar { it.copy(cDentro = false, aPorC = if (id != null) it.aPorC + (id to it.a) else it.aPorC) }; true
            }
            else -> false
        }
    }

    /** Al dejar una pestaña por otra: todo vuelve a su primer nivel (con el foco en lo último elegido). */
    fun alSalirDeSeccion() {
        salirAdentro()
        cambiar { it.copy(barra = -1, estOpc = -1, sisFila = -1, sisSub = -1, sisOtra = "", ficha = null) }
    }

    /** Tocar la pestaña en la que ya estás: vuelve al primer nivel de esa pestaña (como B hasta el fondo). */
    fun alRaiz() {
        var n = 0
        while (n++ < 6 && atras()) Unit
    }

    fun alEntrar(i: Int) {
        cambiar { it.copy(barra = -1, sisFila = -1, sisSub = -1, estOpc = -1) }
        if (i == 1 && _vista.value.u >= universos(Diptico.estado.value).size) cambiar { it.copy(u = 0, dentro = false) }
    }

    /** Desde Tu espacio: toda tu biblioteca, adentro. */
    fun abrirTodo() {
        Origami.irASeccion(1)
        cambiar { it.copy(u = 0, dentro = true, a = it.aPorU["todo"] ?: 0, barra = -1) }
        Origami.cambiar { it.copy(zona = "sec") }
    }

    fun entrarUniverso() {
        Sonidos.abrir()
        val id = universos(Diptico.estado.value).getOrNull(_vista.value.u)?.id
        cambiar { it.copy(dentro = true, a = it.aPorU[id] ?: 0, barra = -1) }
    }

    fun abrirColeccion() {
        val e = Diptico.estado.value
        val col = colecciones(e).getOrNull(_vista.value.c) ?: return
        if (col.id == null) { Diptico.abrirTexto("coleccion_nueva"); return }
        Sonidos.abrir()
        cambiar { it.copy(cDentro = true, a = (it.aPorC[col.id] ?: 0).coerceIn(0, (col.juegos.size - 1).coerceAtLeast(0))) }
    }

    private fun usarActividad(i: Int) {
        val e = Diptico.estado.value
        when (i) {
            0, 1 -> Diptico.abrirEstadisticas()
            2 -> masJugadoTotal(e).firstOrNull()?.let { abrirFicha(it.first.clave) }
            3 -> masPorUniverso(e).firstOrNull()?.let { (c, _) ->
                universos(e).indexOfFirst { it.id == c.id }.takeIf { it >= 0 }?.let { k -> cambiar { it.copy(u = k, dentro = false) }; Origami.irASeccion(1); Origami.cambiar { it.copy(zona = "sec") } }
            }
            4 -> TuAno.ultimas(1).firstOrNull()?.let { f -> e.juegosPorClave[f.clave]?.let { abrirFicha(it.clave) } }
        }
    }

    fun masJugadoTotal(e: Estado): List<Pair<Juego, Long>> =
        e.juegos.mapNotNull { j -> (e.datos[j.clave]?.tiempo ?: 0L).takeIf { it > 0L }?.let { j to it } }.sortedByDescending { it.second }.take(5)

    fun masPorUniverso(e: Estado): List<Pair<Consola, Long>> =
        e.juegos.groupBy { it.consolaId }.mapNotNull { (id, l) ->
            val c = Consolas.porId(id) ?: return@mapNotNull null
            val s = l.sumOf { e.datos[it.clave]?.tiempo ?: 0L }
            if (s > 0L) c to s else null
        }.sortedByDescending { it.second }.take(5)

    // ———————————————————————————— mando ————————————————————————————

    private fun esA(code: Int) = code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
    private fun esB(code: Int) = code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_ESCAPE

    private fun alNav() { Sonidos.mover(); Origami.cambiar { it.copy(zona = "nav", indice = it.seccion) } }

    /** El juego enfocado ahora (para X, Y y A). */
    fun juegoEnfocado(e: Estado): Juego? {
        val v = _vista.value
        if (v.barra >= 0) return null
        return listaAdentro(e).getOrNull(v.a)
    }

    /** Y corto en una pestaña: favorito del juego enfocado. */
    fun yCorto(e: Estado) { juegoEnfocado(e)?.let { Diptico.alternarFavorito(it.clave) } }

    /** X: la ficha del juego enfocado. */
    fun x(e: Estado) { juegoEnfocado(e)?.let { abrirFicha(it.clave) } }

    /** L1/R1: en un universo cambian la vista; en las demás, la ficha o categoría anterior/siguiente. */
    fun lr(e: Estado, d: Int) {
        val v = _vista.value
        when (Origami.vista.value.seccion) {
            1 -> if (v.dentro) {
                val n = MODOS[(MODOS.indexOf(v.modo) + d).mod(MODOS.size)]
                Sonidos.pagina(); cambiar { it.copy(modo = n, barra = -1) }
            } else moverEn(1, d, universos(e).size)
            2 -> if (!v.cDentro) moverEn(2, d, colecciones(e).size)
            4 -> if (v.estOpc < 0) moverEn(4, d, CATEGORIAS.size)
            5 -> if (v.sisFila < 0) moverEn(5, d, fichasSistema().size)
        }
    }

    private fun moverEn(s: Int, d: Int, n: Int) {
        val v = _vista.value
        val i = when (s) { 1 -> v.u; 2 -> v.c; 4 -> v.est; else -> v.sis }
        val k = (i + d).coerceIn(0, (n - 1).coerceAtLeast(0))
        if (k == i) { Sonidos.borde(); return }
        Sonidos.mover()
        cambiar { when (s) { 1 -> it.copy(u = k); 2 -> it.copy(c = k); 4 -> it.copy(est = k); else -> it.copy(sis = k, sisFila = -1, sisSub = -1, sisOtra = "") } }
    }

    /** Mueve el foco en una lista de juegos con [cols] columnas. Devuelve false si se sale por arriba o por la izquierda. */
    private fun moverLista(n: Int, cols: Int, dx: Int, dy: Int): String {
        val v = _vista.value
        val a = v.a
        return when {
            n == 0 -> if (dx < 0) "izq" else if (dy < 0) "arriba" else "nada"
            dx < 0 && a % cols == 0 -> "izq"
            dy < 0 && a < cols -> "arriba"
            else -> {
                val k = (a + dx + dy * cols).coerceIn(0, n - 1)
                if (k != a) { Sonidos.mover(); cambiar { it.copy(a = k) } } else Sonidos.borde()
                "ok"
            }
        }
    }

    private fun mover(e: Estado, dx: Int, dy: Int) {
        val v = _vista.value
        val s = Origami.vista.value.seccion
        val doble = false  // Origami siempre como una pantalla
        when (s) {
            1 -> if (!v.dentro) {
                val n = universos(e).size
                when {
                    dx < 0 && (if (doble) v.u % 4 == 0 else v.u == 0) -> alNav()
                    dx != 0 -> moverEn(1, dx, n)
                    doble && dy != 0 -> moverEn(1, dy * 4, n)
                }
            } else if (v.barra >= 0) when {
                dx < 0 && v.barra == 0 -> alNav()
                dx != 0 -> cambiar { it.copy(barra = (it.barra + dx).coerceIn(0, MODOS.size + FILTROS.size - 1)) }.also { Sonidos.mover() }
                dy > 0 -> { Sonidos.mover(); cambiar { it.copy(barra = -1) } }
            } else {
                val cols = columnas(v.modo, doble)
                when (moverLista(listaAdentro(e).size, cols, dx, dy)) {
                    "izq" -> alNav()
                    "arriba" -> { Sonidos.mover(); cambiar { it.copy(barra = MODOS.indexOf(v.modo).coerceAtLeast(0)) } }
                }
            }
            2 -> if (!v.cDentro) {
                val n = colecciones(e).size
                when {
                    dx < 0 && (if (doble) v.c % 4 == 0 else v.c == 0) -> alNav()
                    dx != 0 -> moverEn(2, dx, n)
                    doble && dy != 0 -> moverEn(2, dy * 4, n)
                }
            } else when (moverLista(listaAdentro(e).size, if (doble) 5 else 6, dx, dy)) { "izq" -> alNav() }
            3 -> {
                // Bloques: 0 mes · 1 calendario · 2 más jugados (fila de arriba); 3 por universo · 4 últimas (abajo).
                val i = v.act
                val k = when {
                    dx < 0 -> when (i) { 0, 3 -> { alNav(); return }; 4 -> 3; else -> i - 1 }
                    dx > 0 -> when (i) { 0 -> 1; 1 -> 2; 3 -> 4; else -> i }
                    dy > 0 -> when (i) { 0 -> 3; 1, 2 -> 4; else -> i }
                    dy < 0 -> when (i) { 3 -> 0; 4 -> 1; else -> i }
                    else -> i
                }
                if (k != i) { Sonidos.mover(); cambiar { it.copy(act = k) } }
            }
            4 -> if (CATEGORIAS[v.est] == "look" && v.estOpc >= 0) {
                val n = opcionesLook(FILAS_LOOK[v.lookFila].first).size
                when {
                    dy != 0 -> {
                        val k = (v.lookFila + dy).coerceIn(0, FILAS_LOOK.size - 1)
                        if (k != v.lookFila) { Sonidos.mover(); cambiar { it.copy(lookFila = k, estOpc = indiceLook(k)) } } else Sonidos.borde()
                    }
                    dx != 0 -> {
                        val k = (v.estOpc + dx).coerceIn(0, n - 1)
                        if (k != v.estOpc) { Sonidos.mover(); usarLook(v.lookFila, k) } else Sonidos.borde()
                    }
                }
            } else if (v.estOpc >= 0) {
                val n = opcionesCategoria(CATEGORIAS[v.est]).size
                when {
                    dx != 0 -> { Sonidos.mover(); cambiar { it.copy(estOpc = (it.estOpc + dx).coerceIn(0, n - 1)) } }
                    dy != 0 -> { Sonidos.atras(); cambiar { it.copy(estOpc = -1) } }
                }
            } else when {
                dx < 0 && (if (doble) v.est % 4 == 0 else v.est == 0) -> alNav()
                dx != 0 -> moverEn(4, dx, CATEGORIAS.size)
                doble && dy != 0 -> moverEn(4, dy * 4, CATEGORIAS.size)
            }
            5 -> if (v.sisFila >= 0) {
                val filas = filasVisibles()
                val o = filas.getOrNull(if (v.sisSub >= 0) v.subFila else v.sisFila)
                when {
                    dy != 0 -> {
                        if (v.sisSub >= 0) cambiar { it.copy(subFila = (it.subFila + dy).coerceIn(0, (filas.size - 1).coerceAtLeast(0))) }
                        else if (dy < 0 && v.sisFila == 0) { cambiar { it.copy(sisFila = -1) } }
                        else cambiar { it.copy(sisFila = (it.sisFila + dy).coerceIn(0, (filas.size - 1).coerceAtLeast(0))) }
                        Sonidos.mover()
                    }
                    // En un ajuste con rango, izquierda y derecha lo bajan y lo suben.
                    o?.menos != null && dx < 0 -> o.menos.invoke()
                    o?.menos != null && dx > 0 -> o.accion()
                    dx < 0 -> alNav()
                }
            } else when {
                dx < 0 && (if (doble) v.sis % 4 == 0 else v.sis == 0) -> alNav()
                dx != 0 -> moverEn(5, dx, fichasSistema().size)
                doble && dy != 0 -> moverEn(5, dy * 4, fichasSistema().size)
                dy < 0 && !doble -> { Sonidos.mover(); cambiar { it.copy(sisFila = 0, sisSub = -1) } }
            }
        }
    }

    private fun aceptar(e: Estado) {
        val v = _vista.value
        when (Origami.vista.value.seccion) {
            1 -> when {
                !v.dentro -> entrarUniverso()
                v.barra >= 0 -> {
                    Sonidos.aceptar()
                    if (v.barra < MODOS.size) cambiar { it.copy(modo = MODOS[v.barra]) }
                    else cambiar { it.copy(filtro = FILTROS[v.barra - MODOS.size], a = 0) }
                }
                else -> juegoEnfocado(e)?.let { abrirFicha(it.clave) }
            }
            2 -> if (!v.cDentro) abrirColeccion() else juegoEnfocado(e)?.let { abrirFicha(it.clave) }
            3 -> usarActividad(v.act)
            4 -> {
                val cat = CATEGORIAS[v.est]
                val ops = opcionesCategoria(cat)
                if (cat == "look") {
                    if (v.estOpc < 0) { Sonidos.abrir(); cambiar { it.copy(lookFila = 0, estOpc = indiceLook(0)) } }
                    else { Sonidos.aceptar(); Origami.saludar() }
                    return
                }
                if (v.estOpc < 0) {
                    if (cat == "oficial") { aplicarCategoria(cat, "restaurar"); return }
                    Sonidos.abrir()
                    cambiar { it.copy(estOpc = ops.indexOfFirst { o -> o.first == valorCategoria(e, cat) }.coerceAtLeast(0)) }
                } else ops.getOrNull(v.estOpc)?.let { aplicarCategoria(cat, it.first) }
            }
            5 -> if (v.sisFila < 0) { Sonidos.abrir(); cambiar { it.copy(sisFila = 0, sisSub = -1) } }
            else {
                val i = if (v.sisSub >= 0) v.subFila else v.sisFila
                filasVisibles().getOrNull(i)?.let { usarOpcion(it, i) }
            }
        }
    }

    /** B dentro de una pestaña. false = ya está en la raíz (Origami decide: vuelve a las pestañas). */
    internal fun atras(): Boolean {
        val v = _vista.value
        val s = Origami.vista.value.seccion
        return when {
            s == 1 && v.barra >= 0 -> { Sonidos.atras(); cambiar { it.copy(barra = -1) }; true }
            s == 1 && v.dentro -> { Sonidos.atras(); salirAdentro() }
            s == 2 && v.cDentro -> { Sonidos.atras(); salirAdentro() }
            s == 4 && v.estOpc >= 0 -> { Sonidos.atras(); cambiar { it.copy(estOpc = -1) }; true }
            s == 5 && v.sisSub >= 0 -> { Sonidos.atras(); cambiar { it.copy(sisFila = it.sisSub, sisSub = -1) }; true }
            s == 5 && v.sisOtra.isNotEmpty() -> { Sonidos.atras(); cambiar { it.copy(sisOtra = "", sisFila = -1) }; true }
            s == 5 && v.sisFila >= 0 -> { Sonidos.atras(); cambiar { it.copy(sisFila = -1) }; true }
            else -> false
        }
    }

    /** El mando dentro de una pestaña (zona "sec"). true si la tecla ya se usó. */
    fun tecla(ev: KeyEvent, e: Estado): Boolean {
        val code = ev.keyCode
        val abajo = ev.action == KeyEvent.ACTION_DOWN
        val arriba = ev.action == KeyEvent.ACTION_UP
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> { if (abajo) mover(e, -1, 0); return true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { if (abajo) mover(e, 1, 0); return true }
            KeyEvent.KEYCODE_DPAD_UP -> { if (abajo) mover(e, 0, -1); return true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { if (abajo) mover(e, 0, 1); return true }
        }
        if (esA(code)) { if (arriba) aceptar(e); return true }
        if (esB(code)) {
            if (arriba && !atras()) { Sonidos.atras(); Origami.cambiar { it.copy(zona = "nav", indice = it.seccion) } }
            return true
        }
        return false
    }

    /** El mando en la ficha abierta. */
    fun teclaFicha(ev: KeyEvent, e: Estado): Boolean {
        val code = ev.keyCode
        val abajo = ev.action == KeyEvent.ACTION_DOWN
        val arriba = ev.action == KeyEvent.ACTION_UP
        val v = _vista.value
        val c = v.ficha ?: return false
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (abajo) {
                    val d = if (code == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1
                    val n = if (v.fz == "b") BOTONES_FICHA.size else nDatos
                    val k = (v.fi + d).coerceIn(0, (n - 1).coerceAtLeast(0))
                    if (k != v.fi) { Sonidos.mover(); cambiar { it.copy(fi = k) } } else Sonidos.borde()
                }
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (abajo) {
                    val z = if (code == KeyEvent.KEYCODE_DPAD_DOWN) "d" else "b"
                    if (z != v.fz && (z == "b" || nDatos > 0)) { Sonidos.mover(); cambiar { it.copy(fz = z, fi = 0) } }
                }
                return true
            }
            KeyEvent.KEYCODE_BUTTON_X -> { if (arriba) cerrarFicha(); return true }
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1 -> {
                // La ficha del juego anterior o siguiente de la lista desde donde se abrió.
                if (abajo) {
                    val l = listaAdentro(e).ifEmpty { Origami.recientes(e) }
                    val i = l.indexOfFirst { it.clave == c }
                    if (i >= 0) l.getOrNull(i + if (code == KeyEvent.KEYCODE_BUTTON_L1) -1 else 1)?.let { j ->
                        Sonidos.pagina(); nDatos = 0; cambiar { it.copy(ficha = j.clave, fi = 0, a = l.indexOf(j).takeIf { k -> k >= 0 } ?: it.a) }
                    } ?: Sonidos.borde()
                }
                return true
            }
        }
        if (esA(code)) {
            if (arriba) { if (v.fz == "b") usarBotonFicha(v.fi) else Sonidos.borde() }
            return true
        }
        if (esB(code)) { if (arriba) cerrarFicha(); return true }
        return false
    }

    /** Lo que dice la guía de botones en las pestañas. */
    fun guia(e: Estado): List<Pair<String, String>> {
        val v = _vista.value
        if (v.ficha != null) return listOf("A" to (if (v.fz == "b") BOTONES_FICHA[v.fi.coerceIn(0, 3)] else "—"), "B" to "Cerrar", "L1·R1" to "Otro juego", "Y" to "Favorito")
        return when (Origami.vista.value.seccion) {
            1 -> when {
                !v.dentro -> listOf("A" to "Entrar", "B" to "Volver", "L1·R1" to "Universo", "≡" to "Sistema")
                v.barra >= 0 -> listOf("A" to "Elegir", "B" to "Volver", "≡" to "Sistema")
                else -> listOf("A" to "Ficha", "B" to "Volver", "L1·R1" to "Vista", "Y" to "Favorito", "≡" to "Sistema")
            }
            2 -> if (v.cDentro) listOf("A" to "Ficha", "B" to "Volver", "Y" to "Favorito", "≡" to "Sistema") else listOf("A" to "Abrir", "B" to "Volver", "≡" to "Sistema")
            3 -> listOf("A" to "Ver más", "B" to "Volver", "≡" to "Sistema")
            4 -> if (v.estOpc >= 0) listOf("A" to "Aplicar", "B" to "Volver") else listOf("A" to "Cambiar", "B" to "Volver", "≡" to "Sistema")
            5 -> if (v.sisFila >= 0) listOf("A" to "Usar", "B" to "Volver", "≡" to "Sistema") else listOf("A" to "Abrir", "B" to "Volver", "≡" to "Sistema")
            else -> listOf("A" to "Seleccionar", "B" to "Atrás", "≡" to "Sistema")
        }
    }
}
