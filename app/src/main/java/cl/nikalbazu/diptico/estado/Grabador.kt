package cl.nikalbazu.diptico.estado

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Grabar el juego (pantalla de arriba, con el sonido del juego si Android lo permite) a Películas › Origami.
 * [inicio] > 0 mientras graba; [guardando] mientras arma el video al terminar.
 */
object Grabador {
    private val _inicio = MutableStateFlow(0L)
    val inicio: StateFlow<Long> = _inicio
    private val _guardando = MutableStateFlow(false)
    val guardando: StateFlow<Boolean> = _guardando

    internal fun marcar(t: Long) { _inicio.value = t }
    internal fun guardando(si: Boolean) { _guardando.value = si }

    /** Empieza (pide el permiso de Android) o termina la grabación. [ctx] debe ser la pantalla desde donde se toca. */
    fun alternar(ctx: Context) {
        if (_guardando.value) { Diptico.avisar("Todavía estoy guardando el video anterior"); return }
        if (_inicio.value > 0L) {
            runCatching { ctx.startService(Intent(ctx, cl.nikalbazu.diptico.grabar.GrabadorServicio::class.java).setAction("detener")) }
                .onFailure { Fallas.anotar(it) }
            return
        }
        val s = Diptico.estado.value.sesion
        if (s != null && s.displayId != android.view.Display.DEFAULT_DISPLAY) {
            Diptico.avisar("Solo puedo grabar la pantalla de arriba"); return
        }
        runCatching { ctx.startActivity(Intent(ctx, cl.nikalbazu.diptico.grabar.PermisoGrabarActivity::class.java)) }
            .onFailure { Fallas.anotar(it); Diptico.avisar("No pude empezar a grabar") }
    }
}
