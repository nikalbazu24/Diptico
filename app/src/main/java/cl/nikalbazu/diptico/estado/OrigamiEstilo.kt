package cl.nikalbazu.diptico.estado

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Origami Studio: lo que se puede personalizar sin romper la identidad (acento, papel, fondo, letras y si DIPPO habla
 * solo). Son estados de Compose: al cambiarlos, todo lo que los usa se vuelve a dibujar. Se guardan en el almacén con
 * claves propias de Origami (no tocan los ajustes de la app oficial).
 */
object OrigamiEstilo {
    /** id, nombre y color (ARGB). El primero es el oficial. */
    val ACENTOS = listOf(
        Triple("naranja", "Bermellón", 0xFFFF5722L),
        Triple("coral", "Coral", 0xFFFF7F66L),
        Triple("mostaza", "Mostaza", 0xFFE0A526L),
        Triple("jade", "Jade", 0xFF2FA36BL),
        Triple("azul", "Azul", 0xFF3D7DD8L),
        Triple("magenta", "Magenta", 0xFFD8457EL),
    )
    private val FONDOS = mapOf("grafito" to 0xFF191B1DL, "mineral" to 0xFF111416L, "petroleo" to 0xFF14302DL)

    var acento by mutableStateOf("naranja"); private set
    var textura by mutableStateOf("normales"); private set
    var fondo by mutableStateOf("grafito"); private set
    var letra by mutableStateOf("origami"); private set
    var dippoSilencio by mutableStateOf(false); private set

    /** El acento: el de la fecha especial si hay una (Fiestas Patrias, Navidad…), o el elegido en Origami Studio. */
    val colorAcento: Long get() = OrigamiFechas.activa?.let { OrigamiFechas.acento(it) } ?: colorAcentoElegido
    val colorAcentoElegido: Long get() = ACENTOS.firstOrNull { it.first == acento }?.third ?: ACENTOS[0].third
    /** El fondo de siempre o, en una fecha especial, el de la fiesta (Navidad azul invierno, Halloween noche morada…). */
    val colorFondo: Long get() = OrigamiFechas.activa?.let { OrigamiFechas.fondo(it, FONDOS[fondo] ?: FONDOS.getValue("grafito")) }
        ?: FONDOS[fondo] ?: FONDOS.getValue("grafito")

    /** Cuánto se nota el papel (multiplica la textura). */
    val fuerzaPapel: Float get() = when (textura) { "suaves" -> .5f; "intensas" -> 1.5f; else -> 1f }

    private var cargado = false

    fun cargar() {
        if (cargado) return
        cargado = true
        OrigamiFechas.cargar()
        runCatching {
            val a = Diptico.almacen
            a.texto("origamiAcento").takeIf { v -> ACENTOS.any { it.first == v } }?.let { acento = it }
            a.texto("origamiTextura").takeIf { it in setOf("suaves", "normales", "intensas") }?.let { textura = it }
            a.texto("origamiFondo").takeIf { it in FONDOS }?.let { fondo = it }
            a.texto("origamiLetra").takeIf { it in setOf("origami", "clasica") }?.let { letra = it }
            dippoSilencio = a.texto("origamiDippoSilencio") == "1"
        }.onFailure { Fallas.anotar(it) }
    }

    fun poner(cat: String, valor: String) {
        when (cat) {
            "acento" -> acento = valor
            "textura" -> textura = valor
            "fondo" -> fondo = valor
            "letra" -> letra = valor
            else -> return
        }
        val clave = when (cat) { "acento" -> "origamiAcento"; "textura" -> "origamiTextura"; "fondo" -> "origamiFondo"; else -> "origamiLetra" }
        runCatching { Diptico.almacen.guardarTexto(clave, valor) }.onFailure { Fallas.anotar(it) }
    }

    fun ponerDippoSilencio(v: Boolean) {
        dippoSilencio = v
        runCatching { Diptico.almacen.guardarTexto("origamiDippoSilencio", if (v) "1" else "0") }.onFailure { Fallas.anotar(it) }
    }

    /** Vuelve al tema oficial tal como se aprobó. */
    fun restaurar() {
        poner("acento", "naranja"); poner("textura", "normales"); poner("fondo", "grafito"); poner("letra", "origami")
        ponerDippoSilencio(false)
    }

    /** Solo para pruebas. */
    internal fun reiniciar() { acento = "naranja"; textura = "normales"; fondo = "grafito"; letra = "origami"; dippoSilencio = false; cargado = false }
}
