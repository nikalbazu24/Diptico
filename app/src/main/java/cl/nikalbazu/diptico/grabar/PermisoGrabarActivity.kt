package cl.nikalbazu.diptico.grabar

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Fallas

/** No se ve: pide el permiso de audio (para el sonido del juego) y el de captura de pantalla, y arranca la grabación. */
class PermisoGrabarActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Diptico.iniciar(this)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 52)
        } else pedirCaptura()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Sin el permiso igual se graba, solo que sin sonido.
        pedirCaptura()
    }

    private fun pedirCaptura() {
        val mpm = getSystemService(MediaProjectionManager::class.java)
        val pedido = if (Build.VERSION.SDK_INT >= 34) mpm.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        else mpm.createScreenCaptureIntent()
        try {
            @Suppress("DEPRECATION") startActivityForResult(pedido, 53)
        } catch (ex: Exception) {
            Fallas.anotar(ex); Diptico.avisar("Este equipo no deja grabar la pantalla"); finish()
        }
    }

    @Deprecated("API de Activity")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && data != null) GrabadorServicio.iniciar(this, resultCode, data)
        else Diptico.avisar("Grabación cancelada")
        finish()
    }
}
