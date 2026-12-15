package cl.nikalbazu.diptico.estado

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/**
 * Las fechas especiales de Díptico (Fiestas Patrias, Navidad, Halloween, Año Nuevo Lunar… más de 40), vestidas de papel
 * para Origami. El día que toca, el acento toma el color de la fiesta, cae papel picado con su forma (chupallas,
 * muérdago, murciélagos, corazones…) y aparece su cinta con el saludo. Se usa el mismo calendario (estado/Temas.kt).
 *
 * [modo]: "auto" (se pone sola en su fecha, como siempre), "no" (apagadas) o el id de una fiesta para usarla cuando quieras.
 */
object OrigamiFechas {
    var modo by mutableStateOf("auto"); private set
    /** La fiesta de hoy según el calendario (se revisa al volver al Inicio). */
    var hoy by mutableStateOf<Fiesta?>(null); private set
    private var cargado = false
    private var revisado = ""

    fun cargar() {
        if (cargado) return
        cargado = true
        runCatching { Diptico.almacen.texto("origamiFiesta").takeIf { it.isNotBlank() }?.let { modo = it } }.onFailure { Fallas.anotar(it) }
    }

    /** Revisa el calendario una vez por día. */
    fun revisar(fecha: java.time.LocalDate = java.time.LocalDate.now()) {
        val k = fecha.toString()
        if (k == revisado) return
        revisado = k
        hoy = runCatching { Temas.deHoy(fecha) }.getOrNull()
    }

    fun poner(valor: String) {
        modo = valor
        runCatching { Diptico.almacen.guardarTexto("origamiFiesta", valor) }.onFailure { Fallas.anotar(it) }
    }

    /** La fiesta que se ve ahora (null = ninguna). */
    val activa: Fiesta? get() = when (modo) {
        "no" -> null
        "auto" -> hoy
        else -> Temas.fiestas.firstOrNull { it.id == modo } ?: hoy
    }

    /**
     * El fondo de Origami en la fiesta (3.0.6): cambia la estética entera, no solo el acento. Las grandes tienen el suyo
     * (Navidad: azul invierno; Año Nuevo: noche; Fiestas Patrias: azul; Halloween: morado noche…); las demás tiñen
     * el fondo de siempre con su color, sin perder lo oscuro para que todo se siga leyendo.
     */
    fun fondo(f: Fiesta, base: Long): Long = when (f.id) {
        "navidad" -> 0xFF132A47
        "anionuevo" -> 0xFF0F1633
        "fiestaspatrias", "independencia" -> 0xFF15234A
        "halloween" -> 0xFF22142E
        "sanvalentin" -> 0xFF2E1622
        "nino" -> 0xFF113232
        "muertos" -> 0xFF2A1630
        "lunar", "diwali" -> 0xFF2E1414
        else -> lerp(Color(base), Color(f.tema.acento), .16f).toArgb().toLong() and 0xFFFFFFFFL
    }

    /** Los tres colores de la fiesta. */
    fun colores(f: Fiesta): List<Color> = listOf(Color(f.tema.acento), Color(f.tema.acento2), Color(f.tema.acento3))

    /**
     * El acento de la fiesta, legible con letra oscura encima (los botones de Origami escriben en tinta sobre el acento).
     * De sus tres colores se toma el primero que no sea ni muy oscuro ni casi blanco; si ninguno sirve, se aclara el primero.
     */
    fun acento(f: Fiesta): Long {
        val c = colores(f).firstOrNull { it.luminance() in .12f..0.85f } ?: lerp(colores(f)[0], Color.White, .3f)
        return c.toArgb().toLong() and 0xFFFFFFFFL
    }

    /** Solo para pruebas. */
    internal fun fijarParaPrueba(modo: String, hoy: Fiesta?) { this.modo = modo; this.hoy = hoy; revisado = "prueba"; cargado = true }
}
