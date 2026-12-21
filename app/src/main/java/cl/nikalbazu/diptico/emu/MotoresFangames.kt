package cl.nikalbazu.diptico.emu

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import cl.nikalbazu.diptico.data.Consolas

/**
 * Motores de fangames (RPG Maker, Pokémon Essentials y los que vengan). Cada motor dice cómo se detecta, cómo se abre
 * un juego y qué puede fallar; el resto de Díptico (biblioteca, selector de emuladores, Lanzador) no sabe nada de
 * ningún motor en particular. Para sumar otro (JoiPlay, Kirin…) basta con otro objeto en [MotoresFangames.TODOS]
 * con datos VERIFICADOS en su APK oficial: no se inventan paquetes, pantallas ni datos.
 */
interface MotorFangames {
    /** Identificador estable (se guarda como emulador elegido del juego). */
    val id: String
    val nombre: String
    /** Regla de `assets/sistemas.json` que lo representa en el selector de emuladores. */
    val regla: String
    /** Paquetes Android oficiales, en orden de preferencia. */
    val paquetes: List<String>
    /** Pantalla que recibe la orden de abrir un juego. */
    val pantalla: String
    /** Consolas de Díptico que abre (por ahora solo «Fangames», id `rpgmaker`). */
    val plataformas: Set<String>
    /** Lo que necesita para leer los juegos (se muestra en la ayuda). */
    val almacenamiento: String
    val capacidades: Set<CapacidadMotor>
    /** Versión con la que se verificó la forma de abrir juegos (versionCode y nombre). */
    val versionVerificada: Pair<Long, String>
    val descarga: String

    /** La orden para abrir [ruta] (ruta real de la carpeta del juego, como la guarda el motor). */
    fun orden(paquete: String, ruta: String): Intent
}

enum class CapacidadMotor {
    /** Abre un juego elegido sin pasar por su biblioteca. */
    LANZAMIENTO_DIRECTO,
    /** Solo abre juegos que ya están en SU biblioteca (hay que agregarlos ahí una vez). */
    NECESITA_IMPORTAR,
    /** Lee los juegos con rutas reales (necesita «acceso a todos los archivos»), no con permisos de Díptico. */
    RUTA_REAL,
}

/** Lo que puede salir mal antes de abrir un fangame, con un mensaje que se entiende y qué hacer. */
enum class ErrorMotor { NO_INSTALADO, VERSION_INCOMPATIBLE, JUEGO_NO_IMPORTADO, RUTA_INACCESIBLE, PERMISOS_REVOCADOS, JUEGO_ELIMINADO, INTENT_NO_DISPONIBLE, FALLO_LANZAMIENTO }

data class FallaMotor(val tipo: ErrorMotor, val mensaje: String) : Exception(mensaje)

/** Un motor instalado en el equipo. */
data class MotorInstalado(val motor: MotorFangames, val paquete: String, val versionCode: Long, val version: String)

/**
 * Navia XP (ziksanchez, github.com/ziksanchez/NaviaXP-Updates). Verificado el 20 dic 2026 sobre el APK oficial
 * 0.2.5 (versionCode 20, certificado SHA-256 4564a43a…29f7, el mismo que publica su README), con AAPT/androguard y JADX:
 * - Paquete `com.naviaxp`. La única pantalla abierta a otras apps es `com.hatkid.mkxpz.launcher.LauncherEntryActivity`
 *   (filtro MAIN/LAUNCHER; sin esquemas URI ni enlaces profundos).
 * - Esa pantalla pasa a su biblioteca los datos `shortcutGamePath` (y `shortcutGameId`), los mismos de sus accesos
 *   directos (`GameShortcuts`). La biblioteca abre el juego cuyo `path` es IGUAL a esa ruta (File.getPath() de la carpeta
 *   que el usuario agregó, p. ej. /storage/emulated/0/Fangames/Juego); si no lo tiene, muestra «el juego ya no está».
 * - No hay forma pública de agregar juegos desde otra app: su `LauncherBridge` solo conversa con el proveedor de
 *   `com.fangamelauncher.app` (otra app concreta) y los accesos directos fijados solo los puede leer el launcher
 *   predeterminado del sistema. Por eso cada juego se agrega una vez en Navia XP.
 * - Pide READ_EXTERNAL_STORAGE y MANAGE_EXTERNAL_STORAGE: lee rutas reales, no permisos de Díptico.
 */
object NaviaXP : MotorFangames {
    override val id = "naviaxp"
    override val nombre = "Navia XP"
    override val regla = "NAVIA-XP"
    override val paquetes = listOf("com.naviaxp")
    override val pantalla = "com.hatkid.mkxpz.launcher.LauncherEntryActivity"
    override val plataformas = setOf(Consolas.RPGMAKER)
    override val almacenamiento = "Acceso a todos los archivos, con el juego en la memoria interna o en la tarjeta SD."
    override val capacidades = setOf(CapacidadMotor.LANZAMIENTO_DIRECTO, CapacidadMotor.NECESITA_IMPORTAR, CapacidadMotor.RUTA_REAL)
    override val versionVerificada = 20L to "0.2.5"
    override val descarga = "github.com/ziksanchez/NaviaXP-Updates"

    const val EXTRA_RUTA = "shortcutGamePath"

    override fun orden(paquete: String, ruta: String): Intent = Intent(Intent.ACTION_MAIN)
        .setComponent(ComponentName(paquete, pantalla))
        .putExtra(EXTRA_RUTA, ruta)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

object MotoresFangames {
    val TODOS: List<MotorFangames> = listOf(NaviaXP)

    fun porRegla(regla: String?): MotorFangames? = TODOS.firstOrNull { it.regla == regla }
    fun porId(id: String?): MotorFangames? = TODOS.firstOrNull { it.id == id }
    fun para(consola: String): List<MotorFangames> = TODOS.filter { consola in it.plataformas }

    fun instalado(ctx: Context, m: MotorFangames): MotorInstalado? {
        for (p in m.paquetes) {
            val info = try {
                if (Build.VERSION.SDK_INT >= 33) ctx.packageManager.getPackageInfo(p, PackageManager.PackageInfoFlags.of(0))
                else @Suppress("DEPRECATION") ctx.packageManager.getPackageInfo(p, 0)
            } catch (_: PackageManager.NameNotFoundException) { continue }
            val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
            return MotorInstalado(m, p, code, info.versionName ?: code.toString())
        }
        return null
    }

    fun detectados(ctx: Context, consola: String): List<MotorInstalado> = para(consola).mapNotNull { instalado(ctx, it) }

    /**
     * La ruta real que el motor espera para [carpeta] (documento SAF de la carpeta del juego), o null si no se puede:
     * solo la memoria interna y la SD tienen ruta real (Descargas, la nube o un USB por MTP no).
     */
    fun rutaPara(carpeta: Uri, docId: String): String? {
        if (carpeta.scheme == "file") return carpeta.path?.trimEnd('/')
        if (carpeta.authority != "com.android.externalstorage.documents" && !docId.startsWith("raw:")) return null
        return Lanzador.rutaReal(docId)?.trimEnd('/')?.takeIf { it.isNotEmpty() }
    }

    /**
     * Revisa todo antes de abrir y devuelve la orden lista, o lanza [FallaMotor] con el problema y su solución.
     * [arbol]: la carpeta autorizada donde vive el juego (se guarda por si un motor la necesita).
     */
    fun preparar(ctx: Context, m: MotorFangames, titulo: String, carpeta: Uri, docId: String, arbol: Uri?): Intent {
        val inst = instalado(ctx, m) ?: throw FallaMotor(
            ErrorMotor.NO_INSTALADO,
            "Para abrir $titulo necesitas ${m.nombre}. Descárgalo desde ${m.descarga} (o en Ajustes › Emuladores al día) y vuelve a intentarlo.",
        )
        val existe = try {
            ctx.packageManager.getActivityInfo(ComponentName(inst.paquete, m.pantalla), 0).exported
        } catch (_: PackageManager.NameNotFoundException) { false }
        if (!existe) throw FallaMotor(
            ErrorMotor.VERSION_INCOMPATIBLE,
            "Tu ${m.nombre} (${inst.version}) no tiene la pantalla que Díptico usa para abrir juegos. Actualízalo a la ${m.versionVerificada.second} o más nueva.",
        )
        // Sin permiso sobre la carpeta (Android lo quitó), la consulta del documento falla con SecurityException.
        if (carpeta.scheme != "file") {
            val sigue = try {
                ctx.contentResolver.query(carpeta, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID), null, null, null)?.use { it.moveToFirst() } ?: false
            } catch (_: SecurityException) {
                throw FallaMotor(ErrorMotor.PERMISOS_REVOCADOS, "Díptico ya no tiene permiso para leer $titulo. Vuelve a elegir su carpeta en Ajustes › Biblioteca.")
            } catch (_: Exception) { false }
            if (!sigue) throw FallaMotor(ErrorMotor.JUEGO_ELIMINADO, "No encuentro la carpeta de $titulo: puede que la hayas movido o borrado. Actualiza la biblioteca para quitarlo o vuelve a copiarlo.")
        }
        val ruta = rutaPara(carpeta, docId) ?: throw FallaMotor(
            ErrorMotor.RUTA_INACCESIBLE,
            "${m.nombre} solo abre juegos guardados en la memoria interna o en la tarjeta SD. Mueve $titulo a una de ellas y actualiza la biblioteca.",
        )
        return m.orden(inst.paquete, ruta)
    }

    /** Explica un fallo de Android al abrir. */
    fun alFallar(m: MotorFangames, titulo: String, e: Exception): FallaMotor = when (e) {
        is ActivityNotFoundException -> FallaMotor(ErrorMotor.INTENT_NO_DISPONIBLE, "${m.nombre} no aceptó la orden de abrir $titulo. Actualízalo y vuelve a intentarlo.")
        is SecurityException -> FallaMotor(ErrorMotor.INTENT_NO_DISPONIBLE, "Android no dejó que Díptico abriera ${m.nombre}. Revisa que no esté desactivado en los ajustes del equipo.")
        else -> FallaMotor(ErrorMotor.FALLO_LANZAMIENTO, "No pude abrir $titulo con ${m.nombre}: ${e.message ?: "error desconocido"}.")
    }

    /** Lo que conviene saber de un motor que solo abre juegos de su biblioteca (se muestra en la ficha y la ayuda). */
    fun avisoImportar(m: MotorFangames): String? = if (CapacidadMotor.NECESITA_IMPORTAR in m.capacidades)
        "${m.nombre} solo abre juegos que ya están en su biblioteca. La primera vez, abre ${m.nombre}, toca «Agregar juego» y elige la carpeta del juego (la que tiene Game.ini). Desde ahí Díptico lo abre directo. Si ${m.nombre} dice que el juego ya no está, falta ese paso."
    else null
}
