package cl.nikalbazu.diptico.estado

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Cómo se ve DIPPO, el pulpito de papel (3.0.5): colores del papel, del reverso de los pliegues y de los ojos, su cara de
 * siempre, un accesorio y si cambia solo (de noche se pone azul; en las fechas especiales se viste). Se elige en
 * Estudio › Look de DIPPO y se guarda en el almacén (entra en el respaldo).
 */
object DippoEstilo {
    data class Estilo(val nombre: String, val papel: Long, val reverso: Long, val ojos: Long)

    val ESTILOS = listOf(
        Estilo("Clásico", 0xFFFF9A6B, 0xFFE5393F, 0xFF1B1A20),
        Estilo("Noche", 0xFF7AA8FF, 0xFF2F4FA8, 0xFF0F1630),
        Estilo("Menta", 0xFF7EE0B8, 0xFF1D6B57, 0xFF123A30),
        Estilo("Sakura", 0xFFFFB3C7, 0xFFD94F7A, 0xFF3A1422),
        Estilo("Grafito", 0xFFCFC5B6, 0xFF3A3D42, 0xFF16181A),
        Estilo("Sol", 0xFFF3C94B, 0xFFE07A1F, 0xFF3A2408),
        Estilo("Uva", 0xFFB69CFF, 0xFF5B3FC4, 0xFF1C1238),
    )
    val PAPELES = listOf(0xFFFF9A6B, 0xFFF3C94B, 0xFF7EE0B8, 0xFF7AA8FF, 0xFFB69CFF, 0xFFFFB3C7, 0xFFCFC5B6, 0xFFEFE6D8, 0xFF6FD3E8, 0xFFFF6F6F)
    val REVERSOS = listOf(0xFFE5393F, 0xFFE07A1F, 0xFF1D6B57, 0xFF2F4FA8, 0xFF5B3FC4, 0xFFD94F7A, 0xFF3A3D42, 0xFF16181A, 0xFF0E7C86, 0xFFF3C94B)
    val OJOS = listOf(0xFF1B1A20, 0xFF0F1630, 0xFF123A30, 0xFF3A1422, 0xFF3A2408, 0xFFFFFFFF)
    val CARAS = listOf("feliz" to "Feliz", "atento" to "Atento", "guino" to "Guiño", "sorpresa" to "Sorpresa")
    val ACCESORIOS = listOf("nada" to "Ninguno", "bufanda" to "Bufanda", "gorro" to "Gorro navideño", "fiesta" to "Gorro de fiesta",
        "lentes" to "Lentes", "audifonos" to "Audífonos", "corona" to "Corona")
    val AUTOS = listOf("no" to "Siempre así", "hora" to "De noche, azul", "fecha" to "Se viste en las fechas")

    var papel by mutableStateOf(0xFFFF9A6B); private set
    var reverso by mutableStateOf(0xFFE5393F); private set
    var ojos by mutableStateOf(0xFF1B1A20); private set
    var cara by mutableStateOf("feliz"); private set
    var accesorio by mutableStateOf("nada"); private set
    var auto by mutableStateOf("hora"); private set
    private var cargado = false

    fun cargar() {
        if (cargado) return
        cargado = true
        runCatching {
            val a = Diptico.almacen
            papel = a.texto("dippoPapel", "").toLongOrNull() ?: papel
            reverso = a.texto("dippoReverso", "").toLongOrNull() ?: reverso
            ojos = a.texto("dippoOjos", "").toLongOrNull() ?: ojos
            cara = a.texto("dippoCara", cara)
            accesorio = a.texto("dippoAccesorio", accesorio)
            // Si antes se eligió «siempre de día» o «siempre de noche», se respeta.
            auto = a.texto("dippoAuto", "").ifEmpty { when (a.texto("dippoColor", "hora")) { "dia" -> "no"; "noche" -> "no"; else -> "hora" } }
            if (a.texto("dippoAuto", "").isEmpty() && a.texto("dippoColor", "hora") == "noche") ESTILOS[1].let { papel = it.papel; reverso = it.reverso; ojos = it.ojos }
        }.onFailure { Fallas.anotar(it) }
    }

    private fun guardar() = runCatching {
        val a = Diptico.almacen
        a.guardarTexto("dippoPapel", papel.toString()); a.guardarTexto("dippoReverso", reverso.toString()); a.guardarTexto("dippoOjos", ojos.toString())
        a.guardarTexto("dippoCara", cara); a.guardarTexto("dippoAccesorio", accesorio); a.guardarTexto("dippoAuto", auto)
    }.onFailure { Fallas.anotar(it) }

    /** El nombre del estilo listo que coincide con los colores de ahora, o «Personalizado». */
    fun nombreEstilo(): String = ESTILOS.firstOrNull { it.papel == papel && it.reverso == reverso && it.ojos == ojos }?.nombre ?: "Personalizado"

    fun poner(fila: String, id: String) {
        cargar()
        when (fila) {
            "estilo" -> ESTILOS.firstOrNull { it.nombre == id }?.let { papel = it.papel; reverso = it.reverso; ojos = it.ojos }
            "papel" -> id.toLongOrNull()?.let { papel = it }
            "reverso" -> id.toLongOrNull()?.let { reverso = it }
            "ojos" -> id.toLongOrNull()?.let { ojos = it }
            "cara" -> cara = id
            "accesorio" -> accesorio = id
            "auto" -> auto = id
        }
        guardar()
    }

    /** Los colores que tocan ahora (de noche, si cambia solo, toma el estilo Noche). */
    fun coloresAhora(): Triple<Long, Long, Long> {
        cargar()
        if (auto == "hora") {
            val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            if (h >= 20 || h < 7) ESTILOS[1].let { return Triple(it.papel, it.reverso, it.ojos) }
        }
        return Triple(papel, reverso, ojos)
    }

    /** El accesorio que se ve ahora: el elegido o, si se viste en las fechas, el de la fiesta de hoy. */
    fun accesorioAhora(): String {
        cargar()
        if (auto == "fecha") when (OrigamiFechas.activa?.id) {
            "navidad" -> return "gorro"
            "anionuevo", "carnaval", "nino", "gamer" -> return "fiesta"
            "fiestaspatrias", "independencia" -> return "bufanda"
            "musica" -> return "audifonos"
            "reyes" -> return "corona"
        }
        return accesorio
    }
}
