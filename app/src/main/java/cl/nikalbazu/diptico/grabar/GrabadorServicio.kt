package cl.nikalbazu.diptico.grabar

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import cl.nikalbazu.diptico.R
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Fallas
import cl.nikalbazu.diptico.estado.Grabador
import cl.nikalbazu.diptico.lupa.LupaServicio
import java.io.File
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Graba la pantalla de arriba en un video (H.264, hasta 1920 px y 60 cuadros) con el sonido del juego (si Android y el
 * emulador lo permiten; si no, sin sonido). Al terminar une imagen y sonido y lo deja en Películas › Origami.
 */
class GrabadorServicio : Service() {
    companion object {
        private const val CANAL = "grabacion"
        private const val AVISO = 9301
        fun iniciar(ctx: Context, codigo: Int, datos: Intent) {
            val i = Intent(ctx, GrabadorServicio::class.java).setAction("empezar").putExtra("codigo", codigo).putExtra("datos", datos)
            try { ctx.startForegroundService(i) } catch (ex: Exception) { Fallas.anotar(ex); Diptico.avisar("No pude empezar a grabar") }
        }
    }

    private var proyeccion: MediaProjection? = null
    private var virtual: VirtualDisplay? = null
    private var video: MediaRecorder? = null
    private var audio: AudioJuego? = null
    private var titulo = "Juego"
    private var cerrando = false
    private val archVideo by lazy { File(cacheDir, "grabacion_video.mp4") }
    private val archAudio by lazy { File(cacheDir, "grabacion_audio.m4a") }
    private val archFinal by lazy { File(cacheDir, "grabacion_final.mp4") }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Android exige startForeground apenas arranca el servicio (antes de cualquier revisión).
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CANAL, "Grabación del juego", NotificationManager.IMPORTANCE_LOW))
        val parar = PendingIntent.getService(this, AVISO, Intent(this, GrabadorServicio::class.java).setAction("detener"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val aviso = Notification.Builder(this, CANAL).setSmallIcon(R.drawable.ic_notificacion_diptico)
            .setContentTitle("Origami · grabando tu juego").setContentText("Toca para detener y guardar el video.")
            .setContentIntent(parar).setOngoing(true).setUsesChronometer(true).setWhen(System.currentTimeMillis()).build()
        try { startForeground(AVISO, aviso, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION) }
        catch (ex: Exception) { Fallas.anotar(ex); stopSelf(); return START_NOT_STICKY }
        when (intent?.action) {
            "detener" -> detener()
            "empezar" -> if (Grabador.inicio.value == 0L) empezar(intent)
        }
        return START_NOT_STICKY
    }

    private fun empezar(intent: Intent) {
        val codigo = intent.getIntExtra("codigo", Activity.RESULT_CANCELED)
        @Suppress("DEPRECATION") val datos = intent.getParcelableExtra<Intent>("datos")
        if (codigo != Activity.RESULT_OK || datos == null) { stopSelf(); return }
        try {
            val e = Diptico.estado.value
            titulo = e.sesion?.let { s -> e.juegosPorClave[s.clave]?.titulo } ?: "Juego"
            val p = getSystemService(MediaProjectionManager::class.java).getMediaProjection(codigo, datos) ?: error("Sin captura")
            proyeccion = p
            p.registerCallback(object : MediaProjection.Callback() { override fun onStop() { detener() } }, Handler(Looper.getMainLooper()))
            val t = LupaServicio.tamanoArriba(this)
            val factor = minOf(1f, 1920f / maxOf(t.x, t.y).coerceAtLeast(1))
            val w = ((t.x * factor).toInt() / 2 * 2).coerceAtLeast(2)
            val h = ((t.y * factor).toInt() / 2 * 2).coerceAtLeast(2)
            archVideo.delete(); archAudio.delete(); archFinal.delete()
            val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else @Suppress("DEPRECATION") MediaRecorder()
            r.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            r.setVideoSize(w, h)
            r.setVideoFrameRate(60)
            r.setVideoEncodingBitRate(if (w * h > 1280 * 720) 16_000_000 else 10_000_000)
            r.setOutputFile(archVideo.absolutePath)
            r.prepare()
            video = r
            virtual = p.createVirtualDisplay("Origami-grabacion", w, h, resources.displayMetrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, r.surface, null, null)
            r.start()
            // El sonido del juego: necesita el permiso de audio y que el emulador deje capturarlo.
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                audio = runCatching { AudioJuego(p, archAudio).also { it.empezar() } }.onFailure { Fallas.anotar(it) }.getOrNull()
            }
            Grabador.marcar(System.currentTimeMillis())
            Diptico.avisar(if (audio != null) "Grabando el juego" else "Grabando el juego (sin sonido)")
        } catch (ex: Exception) {
            Fallas.anotar(ex)
            Diptico.avisar("No pude grabar la pantalla en este equipo")
            limpiar()
            stopSelf()
        }
    }

    private fun detener() {
        if (cerrando) return
        cerrando = true
        val habiaVideo = video != null
        val conVideo = runCatching { video?.stop(); true }.onFailure { Fallas.anotar(it) }.getOrDefault(false)
        val conAudio = runCatching { audio?.detener() ?: false }.onFailure { Fallas.anotar(it) }.getOrDefault(false)
        limpiar()
        Grabador.marcar(0L)
        if (!habiaVideo || !conVideo) {
            if (habiaVideo) Diptico.avisar("La grabación fue muy corta y no se guardó")
            stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return
        }
        Grabador.guardando(true)
        Diptico.avisar("Guardando el video…")
        Thread {
            val ok = runCatching {
                unir(archVideo, if (conAudio && archAudio.length() > 0) archAudio else null, archFinal)
                guardarEnPeliculas(archFinal)
            }.onFailure { Fallas.anotar(it) }.isSuccess
            archVideo.delete(); archAudio.delete(); archFinal.delete()
            Handler(Looper.getMainLooper()).post {
                Grabador.guardando(false)
                Diptico.avisar(if (ok) "Video guardado en Películas › Origami" else "No pude guardar el video")
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }.apply { name = "Origami-guardar-video" }.start()
    }

    private fun limpiar() {
        runCatching { video?.release() }; video = null
        runCatching { virtual?.release() }; virtual = null
        audio = null
        runCatching { proyeccion?.stop() }; proyeccion = null
    }

    override fun onDestroy() {
        if (!cerrando && Grabador.inicio.value > 0L) detener()
        super.onDestroy()
    }

    /** Junta la pista de imagen y la de sonido en un solo MP4. */
    private fun unir(v: File, a: File?, salida: File) {
        val mux = MediaMuxer(salida.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val fuentes = listOfNotNull(v, a).map { f ->
            val ex = MediaExtractor().apply { setDataSource(f.absolutePath) }
            val pista = (0 until ex.trackCount).firstOrNull { i ->
                val m = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                m.startsWith("video/") || m.startsWith("audio/")
            } ?: error("Sin pista en ${f.name}")
            ex.selectTrack(pista)
            ex to mux.addTrack(ex.getTrackFormat(pista))
        }
        mux.start()
        val buf = ByteBuffer.allocate(4 * 1024 * 1024)
        val info = MediaCodec.BufferInfo()
        for ((ex, destino) in fuentes) {
            while (true) {
                val n = ex.readSampleData(buf, 0)
                if (n < 0) break
                info.set(0, n, ex.sampleTime, if (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                mux.writeSampleData(destino, buf, info)
                ex.advance()
            }
            ex.release()
        }
        mux.stop(); mux.release()
    }

    private fun guardarEnPeliculas(f: File) {
        val limpio = titulo.replace(Regex("[^\\p{L}\\p{N} _-]"), "").trim().replace(' ', '_').take(40).ifBlank { "Juego" }
        val nombre = "Origami_${limpio}_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
        val valores = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, nombre)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Origami")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val cr = contentResolver
        val uri = cr.insert(MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), valores) ?: error("Sin lugar en Películas")
        cr.openOutputStream(uri)?.use { out -> f.inputStream().use { it.copyTo(out) } } ?: error("No se pudo escribir")
        cr.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
    }
}

/** El sonido del juego (lo que suena en la consola), codificado en AAC a un archivo aparte. */
private class AudioJuego(p: MediaProjection, private val salida: File) {
    private val tasa = 48_000
    private val bytesPorSeg = tasa * 4  // estéreo, 16 bits
    private val minimo = AudioRecord.getMinBufferSize(tasa, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
    @SuppressLint("MissingPermission")
    private val rec: AudioRecord = AudioRecord.Builder()
        .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(tasa).setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build())
        .setBufferSizeInBytes(minimo * 4)
        .setAudioPlaybackCaptureConfig(
            AudioPlaybackCaptureConfiguration.Builder(p)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build(),
        ).build()
    private val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
    private val mux = MediaMuxer(salida.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    private var pista = -1
    private var muxIniciado = false
    private var bytes = 0L
    @Volatile private var activo = false
    private var hilo: Thread? = null

    fun empezar() {
        check(rec.state == AudioRecord.STATE_INITIALIZED) { "Sin captura de audio" }
        val f = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, tasa, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, minimo * 4)
        }
        codec.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
        rec.startRecording()
        activo = true
        hilo = Thread {
            val buf = ByteArray(minimo)
            try {
                while (activo) {
                    val n = rec.read(buf, 0, buf.size)
                    if (n > 0) meter(buf, n, fin = false)
                    vaciar(false)
                }
                meter(buf, 0, fin = true)
                vaciar(true)
            } catch (ex: Exception) { Fallas.anotar(ex) }
        }.apply { name = "Origami-audio-juego"; start() }
    }

    private fun meter(buf: ByteArray, n: Int, fin: Boolean) {
        val i = codec.dequeueInputBuffer(10_000)
        if (i < 0) return
        val entrada = codec.getInputBuffer(i) ?: return
        entrada.clear()
        val cuanto = minOf(n, entrada.remaining())
        entrada.put(buf, 0, cuanto)
        val pts = bytes * 1_000_000L / bytesPorSeg
        bytes += cuanto
        codec.queueInputBuffer(i, 0, cuanto, pts, if (fin) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
    }

    private fun vaciar(hastaElFin: Boolean) {
        val info = MediaCodec.BufferInfo()
        var esperas = 0
        while (true) {
            val o = codec.dequeueOutputBuffer(info, if (hastaElFin) 10_000 else 0)
            when {
                o == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!hastaElFin || ++esperas > 200) return
                o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { pista = mux.addTrack(codec.outputFormat); mux.start(); muxIniciado = true }
                o >= 0 -> {
                    val salidaBuf = codec.getOutputBuffer(o)
                    if (salidaBuf != null && info.size > 0 && muxIniciado && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                        salidaBuf.position(info.offset); salidaBuf.limit(info.offset + info.size)
                        mux.writeSampleData(pista, salidaBuf, info)
                    }
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                }
            }
        }
    }

    /** Termina y cierra el archivo. Devuelve true si quedó sonido grabado. */
    fun detener(): Boolean {
        activo = false
        runCatching { rec.stop() }
        hilo?.join(3000)
        runCatching { rec.release() }
        runCatching { codec.stop(); codec.release() }
        val ok = muxIniciado
        runCatching { if (muxIniciado) mux.stop(); mux.release() }.onFailure { Fallas.anotar(it) }
        return ok && salida.length() > 0
    }
}
