package cl.nikalbazu.diptico.estado

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cl.nikalbazu.diptico.data.Juego
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Cómo se ve la imagen de un juego en un formato (3.0.5): qué imagen se usa y cómo se enmarca.
 * [x] e [y] corren la imagen en fracciones del ANCHO del marco, sin límites (puede salirse entera); [zoom] 1 = llena el
 * marco (0,1 a 6); [giro] en grados; [brillo] 1 = igual; [relleno] es lo que se ve donde la imagen no alcanza.
 * [fuente]: "" = la de siempre del formato; "arte", "portada" o "logo" = otra del juego; si no, la dirección de una imagen tuya.
 */
data class Marco(
    val fuente: String = "", val x: Float = 0f, val y: Float = 0f, val zoom: Float = 1f, val giro: Float = 0f,
    val brillo: Float = 1f, val espejo: Boolean = false, val relleno: String = "desenfoque",
)

/** Un lugar donde se ve una imagen del juego, con su proporción real en pantalla. */
data class FormatoImagen(
    val id: String, val nombre: String, val donde: String, val proporcion: Float, val base: String, val transparente: Boolean = false,
)

object Marcos {
    /** Los formatos, con la proporción con que Origami los dibuja (Inicio 1920×704, Ficha 1920×640…). */
    val FORMATOS = listOf(
        FormatoImagen("inicio", "Inicio", "El fondo grande del Inicio", 1920f / 704f, "arte"),
        FormatoImagen("cine", "Cine", "El fondo de la vista Cine", 16f / 9f, "arte"),
        FormatoImagen("galeria", "Galería", "La tarjeta ancha de la Galería", 16f / 9f, "arte"),
        FormatoImagen("ficha", "Ficha", "La cabecera de la ficha", 3f, "arte"),
        FormatoImagen("portada", "Portada", "Estante, mosaico, recientes y abajo", 3f / 4f, "portada"),
        FormatoImagen("logo", "Logo", "Sobre la imagen y abajo mientras juegas", 3f, "logo", transparente = true),
    )
    val RELLENOS = listOf("desenfoque" to "Desenfocado", "negro" to "Negro", "papel" to "Papel")

    fun formato(id: String) = FORMATOS.firstOrNull { it.id == id } ?: FORMATOS[0]

    /** "clave|formato" → marco. Es estado de Compose: solo se redibuja lo que usa ese marco. */
    private val mapa = mutableStateMapOf<String, Marco>()
    private var cargado = false
    private var guardarJob: Job? = null

    /** Fondo de la vista Cine para todos los juegos: "juego" (su imagen de Cine), "papel", "desenfoque" o "tuya". */
    var fondoCine by mutableStateOf("juego"); private set
    var fondoCineUri by mutableStateOf(""); private set

    fun cargar() {
        if (cargado) return
        cargado = true
        runCatching {
            val o = org.json.JSONObject(Diptico.almacen.texto("marcos", "{}"))
            o.keys().forEach { k -> leer(o.getJSONObject(k))?.let { mapa[k] = it } }
            fondoCine = Diptico.almacen.texto("origamiFondoCine", "juego")
            fondoCineUri = Diptico.almacen.texto("origamiFondoCineUri", "")
        }.onFailure { Fallas.anotar(it) }
    }

    private fun leer(o: org.json.JSONObject): Marco? = runCatching {
        Marco(
            o.optString("f"), o.optDouble("x", 0.0).toFloat(), o.optDouble("y", 0.0).toFloat(), o.optDouble("z", 1.0).toFloat(),
            o.optDouble("g", 0.0).toFloat(), o.optDouble("b", 1.0).toFloat(), o.optBoolean("e"), o.optString("r", "desenfoque"),
        )
    }.getOrNull()

    private fun guardarYa() {
        val o = org.json.JSONObject()
        mapa.forEach { (k, m) ->
            o.put(k, org.json.JSONObject().apply {
                if (m.fuente.isNotEmpty()) put("f", m.fuente)
                put("x", m.x.toDouble()); put("y", m.y.toDouble()); put("z", m.zoom.toDouble())
                if (m.giro != 0f) put("g", m.giro.toDouble())
                if (m.brillo != 1f) put("b", m.brillo.toDouble())
                if (m.espejo) put("e", true)
                if (m.relleno != "desenfoque") put("r", m.relleno)
            })
        }
        Diptico.almacen.guardarTexto("marcos", o.toString())
    }

    /** Guarda un rato después del último cambio (al arrastrar llegan muchos seguidos). */
    private fun guardarLuego() {
        guardarJob?.cancel()
        guardarJob = Diptico.scope.launch {
            delay(700)
            runCatching { guardarYa() }.onFailure { Fallas.anotar(it) }
        }
    }

    fun de(clave: String, formato: String): Marco? { cargar(); return mapa["$clave|$formato"] }

    fun poner(clave: String, formato: String, m: Marco?) {
        cargar()
        val k = "$clave|$formato"
        if (m == null || m == Marco()) mapa.remove(k) else mapa[k] = m
        guardarLuego()
    }

    fun cambiar(clave: String, formato: String, f: (Marco) -> Marco) = poner(clave, formato, f(de(clave, formato) ?: Marco()))

    /** Quita todos los marcos de un juego («Volver a lo original»). */
    fun quitarDe(clave: String) {
        cargar()
        mapa.keys.filter { it.startsWith("$clave|") }.forEach { mapa.remove(it) }
        guardarLuego()
    }

    /** Cuántos formatos tienen algo propio en este juego. */
    fun cuantos(clave: String): Int { cargar(); return mapa.keys.count { it.startsWith("$clave|") } }

    /** La imagen que se usa en un formato: la elegida o la de siempre (con la de respaldo si el juego no la tiene). */
    fun uri(j: Juego, f: FormatoImagen, m: Marco?): Uri? {
        val fuente = m?.fuente.orEmpty().ifEmpty { f.base }
        return when (fuente) {
            "arte" -> j.arte ?: j.portada
            "portada" -> j.portada ?: j.arte
            "logo" -> j.logo
            else -> runCatching { Uri.parse(fuente) }.getOrNull()
        }
    }

    fun nombreFuente(m: Marco?, f: FormatoImagen): String = when (m?.fuente.orEmpty().ifEmpty { f.base }) {
        "arte" -> "Imagen grande"; "portada" -> "Portada"; "logo" -> "Logo"; else -> "Una imagen tuya"
    }

    fun ponerFondoCine(v: String, uri: String = fondoCineUri) {
        fondoCine = v; fondoCineUri = uri
        runCatching {
            Diptico.almacen.guardarTexto("origamiFondoCine", v)
            Diptico.almacen.guardarTexto("origamiFondoCineUri", uri)
        }.onFailure { Fallas.anotar(it) }
    }
}
