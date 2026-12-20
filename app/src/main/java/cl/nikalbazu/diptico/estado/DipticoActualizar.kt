package cl.nikalbazu.diptico.estado

import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri

/** La página de GitHub con todas las versiones (para instalar a mano). */
private const val PAGINA_VERSIONES = "https://github.com/Nikalbazu24/diptico-frontend/releases"

/**
 * La Díptico instalada está firmada distinto a la versión nueva (una copia de prueba, o bajada de otro lado): Android
 * NUNCA deja instalar encima, así que se explica qué hacer en vez de intentar y fallar.
 */
internal fun Diptico.avisarFirmaDistinta() {
    actualizar { it.copy(descargaAct = -1f) }
    mostrarDialogo(
        Dialogo(
            "firma_distinta", "Esta copia no se puede actualizar sola",
            "La Díptico que tienes instalada está firmada distinto a la oficial (por ejemplo, una copia de prueba), y Android " +
                "no deja instalar la oficial encima. Haz un respaldo (Ajustes › Respaldo), desinstala Díptico e instala la versión " +
                "nueva desde la página de GitHub. Desde ahí se actualizará sola.",
            Icono.INFO, si = "Abrir la página", no = "Ahora no",
        ),
    ) {
        try {
            app.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PAGINA_VERSIONES)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (ex: Exception) {
            Fallas.anotar(ex)
            avisar("No pude abrir el navegador")
        }
    }
}

/** Android no instaló la actualización: se dice por qué en palabras simples y queda anotado para el reporte. */
internal fun Diptico.explicarInstalacionFallida(estadoAndroid: Int, motivo: String?) {
    Fallas.anotar(IllegalStateException("Actualización no instalada · estado $estadoAndroid · ${motivo.orEmpty()}"))
    val m = motivo.orEmpty()
    if (estadoAndroid == PackageInstaller.STATUS_FAILURE_CONFLICT || estadoAndroid == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ||
        m.contains("signature", true) || m.contains("UPDATE_INCOMPATIBLE", true)) {
        avisarFirmaDistinta()
        return
    }
    actualizar { it.copy(descargaAct = -1f) }
    avisar(when (estadoAndroid) {
        PackageInstaller.STATUS_FAILURE_ABORTED -> "Se canceló la instalación. Vuelve a elegir Descargar cuando quieras"
        PackageInstaller.STATUS_FAILURE_STORAGE -> "No hay espacio para instalar la actualización. Libera espacio y vuelve a intentarlo"
        PackageInstaller.STATUS_FAILURE_INVALID -> "La actualización bajó dañada. Vuelve a intentarlo"
        PackageInstaller.STATUS_FAILURE_BLOCKED -> "Android bloqueó la instalación. Revisa que Díptico pueda instalar apps"
        else -> "No se pudo instalar la actualización" + (m.takeIf { it.isNotBlank() }?.let { ": $it" } ?: "")
    })
}
