package cl.nikalbazu.diptico.estado

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import cl.nikalbazu.diptico.data.Almacen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Una versión más nueva de Díptico publicada en GitHub. */
data class VersionNueva(val numero: Int, val nombre: String, val url: String, val bytes: Long, val notas: String)

    private const val REPO = "Nikalbazu24/diptico-frontend"
/**
 * Actualizaciones desde la misma app: mira las versiones publicadas en GitHub, avisa cuando hay una nueva,
 * la descarga y le pide a Android que la instale encima (se conservan tus juegos y ajustes).
 */
object Actualizador {
    private const val CANAL = "actualizaciones"
    private const val AVISO = 4471
    private const val REVISION = 4472
    // Aceptar las betas firmadas 1.1 y las siguientes del canal 2.0.
    // La v2.0.0 se publica además como puente v1.1-beta.N para llegar a instalaciones antiguas.
    private val patronBeta = Regex("""(?:1[.]1|2[.]0[.]\d+|3[.]0[.]\d+)-beta[.](\d+)""")
    /** Díptico ORIGAMI (experimental) solo busca sus propias versiones: «origami-v3.1.0-alfa.N». La oficial no las ve. */
    private val patronOrigami = Regex("""origami-v3[.]1[.]0-alfa[.](\d+)""")

    /** Android reúne estas comprobaciones con otros trabajos cuando Díptico está cerrado. */
    fun programar(ctx: Context, activo: Boolean) {
        val scheduler = ctx.getSystemService(JobScheduler::class.java) ?: return
        if (!activo) {
            scheduler.cancel(REVISION)
            return
        }
        if (scheduler.getPendingJob(REVISION) != null) return
        val trabajo = JobInfo.Builder(REVISION, ComponentName(ctx, RevisionActualizaciones::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(JobInfo.getMinPeriodMillis())
            .build()
        scheduler.schedule(trabajo)
    }

    /** Número de esta versión (el mismo de "beta.N"). */
    fun numeroActual(ctx: Context): Int = try {
        val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        (if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()).toInt()
    } catch (_: Exception) { 0 }

    /** Busca en GitHub la versión más nueva. null si no hay una más nueva que esta (o no hay internet). */
    fun buscar(ctx: Context): VersionNueva? {
        val c = URL("https://api.github.com/repos/$REPO/releases?per_page=${if (cl.nikalbazu.diptico.BuildConfig.APARTE) 20 else 6}").openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "Diptico")
        val texto = try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
        val lista = JSONArray(texto)
        val actual = numeroActual(ctx)
        val movil = esMovil(ctx)
        var mejor: VersionNueva? = null
        for (k in 0 until lista.length()) {
            val r = lista.getJSONObject(k)
            if (r.optBoolean("draft")) continue
            val tag = r.optString("tag_name")
            val n = (if (cl.nikalbazu.diptico.BuildConfig.APARTE) patronOrigami.matchEntire(tag) else patronBeta.matchEntire(tag.removePrefix("v")))
                ?.groupValues?.get(1)?.toIntOrNull() ?: continue
            if (n <= actual || (mejor != null && n <= mejor.numero)) continue
            val assets = r.optJSONArray("assets") ?: continue
            for (a in 0 until assets.length()) {
                val o = assets.getJSONObject(a)
                val archivoApk = o.optString("name")
                // Cada versión baja su mismo tipo: la de consolas o la de teléfonos ("-movil").
                val url = o.optString("browser_download_url")
                if (o.optString("state") == "uploaded" && url.isNotBlank() &&
                    archivoApk.endsWith(".apk") && archivoApk.contains("-movil") == movil) {
                    mejor = VersionNueva(
                        n, tag.removePrefix("v"), url, o.optLong("size"),
                        r.optString("body").lineSequence().map { it.trim() }.filter { it.isNotBlank() }.take(4).joinToString("\n"),
                    )
                    break
                }
            }
        }
        return mejor
    }

    /** ¿Es la versión para teléfonos? (la que no trae el acceso a notificaciones). */
    fun esMovil(ctx: Context): Boolean = try {
        ctx.packageManager.getServiceInfo(android.content.ComponentName(ctx, "cl.nikalbazu.diptico.audio.OyenteMedios"), 0)
        false
    } catch (_: Exception) { true }

    private fun archivo(ctx: Context): File = File(ctx.cacheDir, "actualizacion").apply { mkdirs() }.let { File(it, "Diptico.apk") }

    /** Descarga el APK (con avance de 0 a 1). Devuelve el archivo. */
    fun descargar(ctx: Context, v: VersionNueva, avance: (Float) -> Unit): File = descargarA(v.url, archivo(ctx), v.bytes, avance)

    /** Descarga [direccion] en [destino] siguiendo redirecciones, con avance de 0 a 1 (también para los emuladores). */
    fun descargarA(direccion: String, destino: File, bytes: Long, avance: (Float) -> Unit): File {
        var url = URL(direccion)
        var c: HttpURLConnection
        // GitHub redirige a su servidor de archivos: se siguen las redirecciones a mano por si cambian de dominio.
        var saltos = 0
        while (true) {
            c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "Diptico")
            val codigo = c.responseCode
            if (codigo in 300..399 && saltos < 6) {
                val sig = c.getHeaderField("Location") ?: break
                c.disconnect()
                url = URL(url, sig)
                saltos++
                continue
            }
            break
        }
        try {
            val total = c.contentLengthLong.takeIf { it > 0 } ?: bytes
            c.inputStream.use { entrada ->
                destino.outputStream().use { salida ->
                    val buf = ByteArray(64 * 1024)
                    var leidos = 0L
                    var ultimoAviso = 0L
                    while (true) {
                        val n = entrada.read(buf)
                        if (n < 0) break
                        salida.write(buf, 0, n)
                        leidos += n
                        // El avance se avisa como mucho 5 veces por segundo: cada aviso redibuja la pantalla.
                        val ahora = android.os.SystemClock.uptimeMillis()
                        if (total > 0 && ahora - ultimoAviso >= 200L) { ultimoAviso = ahora; avance((leidos.toFloat() / total).coerceIn(0f, 1f)) }
                    }
                }
            }
        } finally { c.disconnect() }
        avance(1f)
        return destino
    }

    /** Copia de prueba (sin la firma oficial): sale de una rama de prueba y Android no deja actualizarla encima. */
    fun esCopiaDePrueba(): Boolean = cl.nikalbazu.diptico.BuildConfig.VERSION_NAME.startsWith("1.0-")

    /** Huellas SHA-256 del certificado que firmó Díptico instalada (o [apk], si se da). null si no se pudo leer. */
    fun huellas(ctx: Context, apk: File? = null): Set<String>? = try {
        val pm = ctx.packageManager
        val flag = android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
        val pi = if (apk == null) pm.getPackageInfo(ctx.packageName, flag) else pm.getPackageArchiveInfo(apk.absolutePath, flag)
        val si = pi?.signingInfo
        if (si == null) null else {
            val firmas = if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
            firmas.map { f -> java.security.MessageDigest.getInstance("SHA-256").digest(f.toByteArray()).joinToString("") { "%02x".format(it) } }.toSet()
        }
    } catch (ex: Exception) {
        Fallas.anotar(ex)
        null
    }

    /** ¿Android ya dejó que Díptico instale actualizaciones? */
    fun puedeInstalar(ctx: Context): Boolean = ctx.packageManager.canRequestPackageInstalls()

    fun pedirPermisoInstalar(ctx: Context) {
        try {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (ex: Exception) { cl.nikalbazu.diptico.estado.Fallas.anotar(ex) }
    }

    /** Le entrega el APK a Android para instalarlo encima. Android muestra su propia ventana para confirmar. */
    fun instalar(ctx: Context, apk: File) = instalarApk(ctx, apk, ctx.packageName)

    /** Instala [apk] como [paquete] (Díptico o un emulador). Si Díptico lo instaló antes, Android 12+ no vuelve a preguntar. */
    fun instalarApk(ctx: Context, apk: File, paquete: String) {
        val pi = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(paquete)
        if (Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        val id = pi.createSession(params)
        pi.openSession(id).use { s ->
            s.openWrite("diptico", 0, apk.length()).use { salida ->
                apk.inputStream().use { it.copyTo(salida) }
                s.fsync(salida)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pend = PendingIntent.getBroadcast(ctx, id, Intent(ctx, ReceptorInstalacion::class.java).putExtra("paquete", paquete), flags)
            s.commit(pend.intentSender)
        }
    }

    fun permiteAvisos(ctx: Context): Boolean {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return false
        return nm.areNotificationsEnabled() &&
            nm.getNotificationChannel(CANAL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** Comparte el aviso entre la revisión manual, al abrir y el trabajo en segundo plano. */
    @Synchronized
    fun avisarSiNueva(ctx: Context, v: VersionNueva): Boolean {
        val almacen = Almacen(ctx)
        if (!almacen.bool("actualizarSolo", true) || !permiteAvisos(ctx) ||
            almacen.texto("actAvisada") == v.nombre || v.numero <= numeroActual(ctx)) return false
        if (!notificar(ctx, v)) return false
        almacen.guardarTexto("actAvisada", v.nombre)
        return true
    }

    private fun notificar(ctx: Context, v: VersionNueva): Boolean {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return false
        nm.createNotificationChannel(NotificationChannel(CANAL, "Actualizaciones de ${Idioma.nombreApp}", NotificationManager.IMPORTANCE_DEFAULT))
        val abrir = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.putExtra("actualizar", true) ?: return false
        val pend = PendingIntent.getActivity(ctx, AVISO, abrir, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = android.app.Notification.Builder(ctx, CANAL)
            .setSmallIcon(cl.nikalbazu.diptico.R.drawable.ic_notificacion_diptico)
            .setContentTitle("${Idioma.nombreApp} ${v.nombre} ya está disponible")
            .setContentText("Tócala para descargarla e instalarla desde ${Idioma.nombreApp}.")
            .setContentIntent(pend)
            .setAutoCancel(true)
            .build()
        return try {
            nm.notify(AVISO, n)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}

/** Consulta GitHub sin iniciar la biblioteca ni cargar las pantallas de Díptico. */
class RevisionActualizaciones : JobService() {
    private var revision: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val ctx = applicationContext
        if (!Almacen(ctx).bool("actualizarSolo", true) || !Actualizador.permiteAvisos(ctx)) return false
        revision = CoroutineScope(Dispatchers.Main).launch {
            val version = withContext(Dispatchers.IO) { runCatching { Actualizador.buscar(ctx) }.getOrNull() }
            if (version != null) Actualizador.avisarSiNueva(ctx, version)
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        revision?.cancel()
        revision = null
        return true
    }
}

/** Respuesta de Android al instalar: si pide confirmación, se le muestra a la persona. */
class ReceptorInstalacion : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirmar = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else intent.getParcelableExtra(Intent.EXTRA_INTENT)
                confirmar?.let { try { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (ex: Exception) { cl.nikalbazu.diptico.estado.Fallas.anotar(ex) } }
            }
            PackageInstaller.STATUS_SUCCESS -> intent.getStringExtra("paquete")?.takeIf { it != ctx.packageName }?.let { runCatching { Diptico.emuladorInstalado(it) } }
            else -> {
                val paquete = intent.getStringExtra("paquete")
                val estado = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                val motivo = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                if (paquete != null && paquete != ctx.packageName) runCatching { Diptico.emuladorNoInstalado(paquete, estado, motivo) }
                else Diptico.explicarInstalacionFallida(estado, motivo)
            }
        }
    }
}

