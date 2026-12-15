package cl.nikalbazu.diptico.estado

import android.view.KeyEvent
import cl.nikalbazu.diptico.audio.Sonidos
import cl.nikalbazu.diptico.data.Juego
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Editor del juego (Origami 3.0.5). Es Panel.FICHA con `extra.editorJuego` (la tienda de imágenes, el teclado y el
 * selector de archivos vuelven solos aquí) y tiene dos pestañas:
 *   · Imágenes: los formatos (Inicio, Cine, Galería, Ficha, Portada, Logo). Cada uno con su imagen y su encuadre libre
 *     (Marcos): mover sin límites, acercar, girar, brillo, espejo y lo que sobra. Se ve en vivo en todos los formatos.
 *   · Datos: nombre, emulador, música, favorito, buscar todo y volver a lo original (opcionesFicha() pestaña 3).
 * Dibujo: ui/OrigamiEditorJuego.kt. El mando entra por [teclaEditorJuego] antes que el de los paneles.
 */

/**
 * [zona] en Imágenes: "formatos" (la lista), "galeria" (las imágenes de tus fuentes), "marco" (mover y acercar la imagen),
 * "acciones" (los botones) o "fuente". [foto] es la imagen elegida en la galería (0 = tus archivos).
 */
data class VistaEditorJuego(val pestana: Int = 0, val fmt: Int = 0, val zona: String = "formatos", val accion: Int = 0, val fuente: Int = 0, val foto: Int = 1)

/** Las imágenes encontradas en tus fuentes (ScreenScraper, SteamGridDB, IGDB, Wikipedia…) para un juego y un tipo. */
data class GaleriaEditor(val clave: String = "", val tipo: String = "", val imagenes: List<cl.nikalbazu.diptico.data.ImagenWeb> = emptyList(),
    val buscando: Boolean = false, val bajando: String = "")

object EditorJuego {
    private val _vista = MutableStateFlow(VistaEditorJuego())
    val vista: StateFlow<VistaEditorJuego> get() = _vista
    fun cambiar(f: (VistaEditorJuego) -> VistaEditorJuego) { _vista.value = f(_vista.value) }

    /** Ancho/alto de la imagen que se está enmarcando (la pantalla lo avisa al cargarla); sirve para «Que se vea entera». */
    @Volatile var proporcionImagen = 0f

    val ACCIONES = listOf("imagen", "llenar", "entera", "centrar", "girarIzq", "girarDer", "espejo", "brilloMenos", "brilloMas", "relleno", "original")

    fun nombreAccion(id: String, m: Marco): String = when (id) {
        "imagen" -> "Cambiar imagen"
        "llenar" -> "Llenar"
        "entera" -> "Que se vea entera"
        "centrar" -> "Centrar"
        "girarIzq" -> "Girar ↺"
        "girarDer" -> "Girar ↻"
        "espejo" -> if (m.espejo) "Espejo ✓" else "Espejo"
        "brilloMenos" -> "Brillo −"
        "brilloMas" -> "Brillo +"
        "relleno" -> "Lo que sobra: " + (Marcos.RELLENOS.firstOrNull { it.first == m.relleno }?.second ?: "Desenfocado")
        else -> "Como venía"
    }

    fun formatoActual() = Marcos.FORMATOS[_vista.value.fmt.coerceIn(0, Marcos.FORMATOS.size - 1)]

    /** De dónde puede salir la imagen de un formato: las del juego, la tienda o una tuya. */
    fun fuentes(j: Juego): List<Pair<String, String>> = buildList {
        add("arte" to "Imagen grande del juego")
        add("portada" to "Portada del juego")
        if (j.logo != null) add("logo" to "Logo del juego")
        add("tienda" to "Buscar otra en la tienda de imágenes…")
        add("tuya" to "Una imagen tuya (de tus archivos)…")
    }

    fun abrir() { _vista.value = VistaEditorJuego(); proporcionImagen = 0f }

    private val _galeria = MutableStateFlow(GaleriaEditor())
    val galeria: StateFlow<GaleriaEditor> get() = _galeria
    private var busqueda: Job? = null
    private val cache = HashMap<String, List<cl.nikalbazu.diptico.data.ImagenWeb>>()

    /** Qué tipo de imagen se busca para un formato: la grande para Inicio, Cine, Galería y Ficha; si no, portada o logo. */
    fun tipoBusqueda(f: FormatoImagen) = f.base

    /** Busca en tus fuentes vinculadas las imágenes del tipo del formato (una vez por juego y tipo; queda guardado). */
    fun buscarGaleria(j: Juego, tipo: String) {
        val g = _galeria.value
        if (g.clave == j.clave && g.tipo == tipo && (g.buscando || g.imagenes.isNotEmpty())) return
        cache["${j.clave}|$tipo"]?.let { _galeria.value = GaleriaEditor(j.clave, tipo, it); return }
        busqueda?.cancel()
        _galeria.value = GaleriaEditor(j.clave, tipo, buscando = true)
        busqueda = Diptico.scope.launch {
            val l = withContext(Dispatchers.IO) { runCatching { Diptico.candidatosEditor(j, tipo) }.onFailure { Fallas.anotar(it) }.getOrDefault(emptyList()) }
                .filter { it.url.startsWith("http") }.distinctBy { it.url }.take(30)
            cache["${j.clave}|$tipo"] = l
            if (_galeria.value.clave == j.clave && _galeria.value.tipo == tipo) _galeria.value = GaleriaEditor(j.clave, tipo, l)
        }
    }

    /**
     * Usa una imagen de la galería en el formato elegido: la baja, la pone en ese formato (con el encuadre de cero) y, si
     * el juego no tenía una imagen de ese tipo, también queda como la del juego (así se ve en todas partes).
     */
    fun usarDeGaleria(j: Juego, img: cl.nikalbazu.diptico.data.ImagenWeb) {
        val f = formatoActual()
        val tipo = tipoBusqueda(f)
        if (_galeria.value.bajando.isNotEmpty()) return
        _galeria.value = _galeria.value.copy(bajando = img.url)
        Diptico.avisar("Bajando la imagen…")
        Diptico.scope.launch {
            val archivo = withContext(Dispatchers.IO) { runCatching { cl.nikalbazu.diptico.data.Descargas.bajarElegida(Diptico.app, j, tipo, img.url) }.getOrNull() }
            _galeria.value = _galeria.value.copy(bajando = "")
            if (archivo == null) { Diptico.avisar("No pude bajar esa imagen. Prueba otra."); return@launch }
            val u = android.net.Uri.fromFile(archivo).toString()
            Marcos.cambiar(j.clave, f.id) { it.copy(fuente = u, x = 0f, y = 0f, zoom = 1f, giro = 0f) }
            val sinBase = when (tipo) { "arte" -> j.arte == null; "logo" -> j.logo == null; else -> j.portada == null }
            if (sinBase) Diptico.cambiarDatos(j.clave) { when (tipo) { "arte" -> it.copy(arte = u); "logo" -> it.copy(logo = u); else -> it.copy(portada = u) } }
            Sonidos.aceptar()
            Diptico.avisar("Listo: ${img.fuente.ifBlank { "imagen" }} en ${f.nombre}. Ahora puedes enmarcarla")
        }
    }

    fun usarAccion(clave: String, id: String) {
        val f = formatoActual()
        when (id) {
            "imagen" -> { Sonidos.abrir(); cambiar { it.copy(zona = "fuente", fuente = 0) }; return }
            "llenar" -> Marcos.cambiar(clave, f.id) { it.copy(zoom = 1f, x = 0f, y = 0f) }
            "entera" -> {
                val pi = proporcionImagen
                val z = if (pi > 0f) minOf(f.proporcion / pi, pi / f.proporcion) else .7f
                Marcos.cambiar(clave, f.id) { it.copy(zoom = z.coerceIn(.1f, 1f), x = 0f, y = 0f) }
            }
            "centrar" -> Marcos.cambiar(clave, f.id) { it.copy(x = 0f, y = 0f) }
            "girarIzq" -> Marcos.cambiar(clave, f.id) { it.copy(giro = ((it.giro - 15f + 540f) % 360f) - 180f) }
            "girarDer" -> Marcos.cambiar(clave, f.id) { it.copy(giro = ((it.giro + 15f + 540f) % 360f) - 180f) }
            "espejo" -> Marcos.cambiar(clave, f.id) { it.copy(espejo = !it.espejo) }
            "brilloMenos" -> Marcos.cambiar(clave, f.id) { it.copy(brillo = (it.brillo - .1f).coerceIn(.3f, 1.8f)) }
            "brilloMas" -> Marcos.cambiar(clave, f.id) { it.copy(brillo = (it.brillo + .1f).coerceIn(.3f, 1.8f)) }
            "relleno" -> Marcos.cambiar(clave, f.id) { m ->
                val l = Marcos.RELLENOS.map { it.first }
                m.copy(relleno = l[(l.indexOf(m.relleno) + 1).mod(l.size)])
            }
            "original" -> { Marcos.poner(clave, f.id, null); Diptico.avisar("${f.nombre}: como venía") }
        }
        Sonidos.aceptar()
    }

    fun elegirFuente(j: Juego, id: String) {
        val f = formatoActual()
        cambiar { it.copy(zona = "galeria") }
        when (id) {
            "tienda" -> Diptico.buscarCandidatos(f.base)
            "tuya" -> Diptico.pedirImagen("marco:${j.clave}|${f.id}")
            else -> { Sonidos.aceptar(); Marcos.cambiar(j.clave, f.id) { it.copy(fuente = if (id == f.base) "" else id, x = 0f, y = 0f, zoom = 1f, giro = 0f) } }
        }
    }

    /** Mueve la imagen en fracciones del ancho del marco (sin límites). */
    fun mover(clave: String, dx: Float, dy: Float) = Marcos.cambiar(clave, formatoActual().id) { it.copy(x = it.x + dx, y = it.y + dy) }

    fun acercar(clave: String, factor: Float) = Marcos.cambiar(clave, formatoActual().id) { it.copy(zoom = (it.zoom * factor).coerceIn(.1f, 6f)) }

    fun girar(clave: String, grados: Float) = Marcos.cambiar(clave, formatoActual().id) { it.copy(giro = it.giro + grados) }
}

/** Abre el editor de un juego. En Origami la ficha de antes ya no se usa, así que se entra directo (sin pasar por abrirFicha). */
fun Diptico.abrirEditorJuego(clave: String) {
    val e = estado.value
    if (e.juegos.none { it.clave == clave }) return
    Sonidos.abrir()
    EditorJuego.abrir()
    actualizar {
        it.copy(panel = Panel.FICHA, pestanaFicha = 3, indice = 0, fichaDe = clave,
            ficha = if (it.fichaDe == clave) it.ficha else null, fichaImagenes = if (it.fichaDe == clave) it.fichaImagenes else emptyList(),
            extra = it.extra.copy(editorJuego = true))
    }
}

/** A sobre una opción de Datos: las que tienen alternativas pasan a la siguiente; el resto hace lo suyo. */
fun Diptico.usarOpcionEditor(i: Int) {
    val o = opcionesFicha().getOrNull(i) ?: return
    if (o.apagada) return
    val alt = o.alternativas
    val elegir = o.elegir
    if (!alt.isNullOrEmpty() && elegir != null) elegir((o.elegida + 1).mod(alt.size)) else o.accion()
}

/** ← → en Datos: cambia la alternativa de la opción elegida (el emulador, por ejemplo). */
fun Diptico.ladoEditorJuego(d: Int) {
    val e = estado.value
    val o = opcionesFicha().getOrNull(e.indice) ?: return
    val alt = o.alternativas
    val elegir = o.elegir
    if (alt.isNullOrEmpty() || elegir == null) return
    Sonidos.mover()
    elegir((o.elegida.coerceAtLeast(0) + d).mod(alt.size))
}

/**
 * El mando en el editor. L1/R1 cambian de pestaña. En Imágenes: ↑↓ eligen el formato y → (o A) entra a la imagen;
 * ahí la cruceta la mueve, X la acerca, Y la aleja y A baja a los botones. B siempre vuelve un paso (y al final cierra).
 */
fun Diptico.teclaEditorJuego(ev: KeyEvent): Boolean {
    val e = estado.value
    val j = e.juegos.firstOrNull { it.clave == e.fichaDe } ?: return false
    val code = ev.keyCode
    val abajo = ev.action == KeyEvent.ACTION_DOWN
    val arriba = ev.action == KeyEvent.ACTION_UP
    val esA = code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
    val esB = code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_ESCAPE
    val dx = when (code) { KeyEvent.KEYCODE_DPAD_LEFT -> -1; KeyEvent.KEYCODE_DPAD_RIGHT -> 1; else -> 0 }
    val dy = when (code) { KeyEvent.KEYCODE_DPAD_UP -> -1; KeyEvent.KEYCODE_DPAD_DOWN -> 1; else -> 0 }
    val v = EditorJuego.vista.value
    if (code == KeyEvent.KEYCODE_BUTTON_L1 || code == KeyEvent.KEYCODE_BUTTON_R1) {
        if (abajo && ev.repeatCount == 0) {
            Sonidos.pagina()
            EditorJuego.cambiar { it.copy(pestana = 1 - it.pestana, zona = "formatos") }
            actualizar { it.copy(indice = 0) }
        }
        return true
    }
    if (v.pestana == 1) {
        val n = opcionesFicha().size
        when {
            dy != 0 -> { if (abajo) { val k = (e.indice + dy).coerceIn(0, (n - 1).coerceAtLeast(0)); if (k != e.indice) { Sonidos.mover(); actualizar { it.copy(indice = k) } } else Sonidos.borde() } }
            dx != 0 -> { if (abajo && ev.repeatCount == 0) ladoEditorJuego(dx) }
            esA -> { if (arriba) usarOpcionEditor(e.indice) }
            esB -> { if (arriba) cerrarPanel() }
            else -> return false
        }
        return true
    }
    when (v.zona) {
        "formatos" -> when {
            dy != 0 -> if (abajo) {
                val k = (v.fmt + dy).coerceIn(0, Marcos.FORMATOS.size - 1)
                if (k != v.fmt) { Sonidos.mover(); EditorJuego.proporcionImagen = 0f; EditorJuego.cambiar { it.copy(fmt = k) } } else Sonidos.borde()
            }
            dx > 0 || esA -> if ((esA && arriba) || (dx > 0 && abajo)) { Sonidos.abrir(); EditorJuego.cambiar { it.copy(zona = "galeria") } }
            esB -> if (arriba) cerrarPanel()
            else -> return false
        }
        "galeria" -> {
            val g = EditorJuego.galeria.value
            val n = 1 + g.imagenes.size
            when {
                dx != 0 -> if (abajo) {
                    val k = (v.foto + dx).coerceIn(0, n - 1)
                    if (k != v.foto) { Sonidos.mover(); EditorJuego.cambiar { it.copy(foto = k) } } else if (dx < 0) { Sonidos.mover(); EditorJuego.cambiar { it.copy(zona = "formatos") } } else Sonidos.borde()
                }
                dy < 0 -> if (abajo) { Sonidos.mover(); EditorJuego.cambiar { it.copy(zona = "marco") } }
                dy > 0 -> if (abajo) { Sonidos.mover(); EditorJuego.cambiar { it.copy(zona = "acciones") } }
                esA -> if (arriba) {
                    if (v.foto == 0) pedirImagen("marco:${j.clave}|${EditorJuego.formatoActual().id}")
                    else g.imagenes.getOrNull(v.foto - 1)?.let { EditorJuego.usarDeGaleria(j, it) }
                }
                esB -> if (arriba) { Sonidos.atras(); EditorJuego.cambiar { it.copy(zona = "formatos") } }
                else -> return false
            }
        }
        "marco" -> when {
            dx != 0 || dy != 0 -> if (abajo) {
                // Más rápido mientras se mantiene apretada.
                val paso = .012f * (1f + minOf(ev.repeatCount, 24) * .2f)
                EditorJuego.mover(j.clave, dx * paso, dy * paso)
            }
            code == KeyEvent.KEYCODE_BUTTON_X -> if (abajo) EditorJuego.acercar(j.clave, 1.06f)
            code == KeyEvent.KEYCODE_BUTTON_Y -> if (abajo) EditorJuego.acercar(j.clave, 1f / 1.06f)
            esA -> if (arriba) { Sonidos.mover(); EditorJuego.cambiar { it.copy(zona = "galeria") } }
            esB -> if (arriba) { Sonidos.atras(); EditorJuego.cambiar { it.copy(zona = "galeria") } }
            else -> return false
        }
        "acciones" -> when {
            dx != 0 -> if (abajo) {
                val k = (v.accion + dx).coerceIn(0, EditorJuego.ACCIONES.size - 1)
                if (k != v.accion) { Sonidos.mover(); EditorJuego.cambiar { it.copy(accion = k) } } else Sonidos.borde()
            }
            dy < 0 -> if (abajo) { Sonidos.mover(); EditorJuego.cambiar { it.copy(zona = "galeria") } }
            dy > 0 -> if (abajo) Sonidos.borde()
            esA -> if (arriba) EditorJuego.usarAccion(j.clave, EditorJuego.ACCIONES[v.accion])
            esB -> if (arriba) { Sonidos.atras(); EditorJuego.cambiar { it.copy(zona = "galeria") } }
            else -> return false
        }
        "fuente" -> {
            val l = EditorJuego.fuentes(j)
            when {
                dy != 0 -> if (abajo) { Sonidos.mover(); EditorJuego.cambiar { it.copy(fuente = (it.fuente + dy).coerceIn(0, l.size - 1)) } }
                esA -> if (arriba) l.getOrNull(v.fuente)?.let { EditorJuego.elegirFuente(j, it.first) }
                esB -> if (arriba) { Sonidos.atras(); EditorJuego.cambiar { it.copy(zona = "galeria") } }
                dx != 0 -> Unit
                else -> return false
            }
        }
    }
    return true
}


/** Las imágenes de un juego desde las fuentes que tienes vinculadas (las mismas de la tienda de imágenes). */
internal fun Diptico.candidatosEditor(j: Juego, tipo: String): List<cl.nikalbazu.diptico.data.ImagenWeb> {
    val e = estado.value
    val crudo = todosCrudos().firstOrNull { it.clave == j.clave } ?: return emptyList()
    val c = cl.nikalbazu.diptico.data.Consolas.porId(crudo.consolaId) ?: return emptyList()
    val wiki = runCatching { e.ficha ?: cl.nikalbazu.diptico.data.Fichas.buscar(app, j.titulo, c.bonito) }.getOrNull()
    return cl.nikalbazu.diptico.data.Descargas.candidatos(app, crudo, c, tipo, j.titulo, e.claveSgdb, wiki, e.raspadores)
}

/** Una imagen tuya para un formato del juego (la elige el selector de archivos de Android). */
fun Diptico.pedirImagenMarco(clave: String, formato: String) = pedirImagen("marco:$clave|$formato")
