package cl.nikalbazu.diptico.estado

import cl.nikalbazu.diptico.audio.MusicaCompleta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** La opción de Ajustes › Música para bajar (o borrar) la música completa. */
internal fun Diptico.opcionMusicaCompleta(e: Estado): Opcion {
    val x = e.extra
    val valor = when {
        x.musicaBajando >= 0f -> "Bajando ${(x.musicaBajando * 100).toInt()} %"
        x.musicaCompleta -> "Descargada ✓"
        else -> "Descargar (${MusicaCompleta.MEGAS} MB)"
    }
    return Opcion(
        "Música completa", valor, Icono.DESCARGA,
        "Díptico trae una parte de cada canción. Con la música completa, cada canción cambia de partes y tiene versión de noche, para que no canse. Se baja una vez (${MusicaCompleta.MEGAS} MB, mejor con Wi-Fi). Si ya está, aquí se borra para liberar espacio.",
    ) { if (estado.value.extra.musicaCompleta) borrarMusicaCompleta() else descargarMusicaCompleta() }
}

fun Diptico.descargarMusicaCompleta() {
    if (estado.value.extra.musicaBajando >= 0f) return
    actualizar { it.copy(extra = it.extra.copy(musicaBajando = 0f)) }
    trabajo("musica-completa", "Bajando la música completa", 0f)
    scope.launch {
        var ultimo = -1
        val error = withContext(Dispatchers.IO) {
            MusicaCompleta.descargar(app) { a ->
                val pct = (a * 100).toInt()
                if (pct != ultimo) {
                    ultimo = pct
                    trabajo("musica-completa", "Bajando la música completa", a)
                    if (pct % 5 == 0) actualizar { it.copy(extra = it.extra.copy(musicaBajando = a)) }
                }
            }
        }
        terminarTrabajo("musica-completa")
        val lista = withContext(Dispatchers.IO) { MusicaCompleta.lista(app) }
        actualizar { it.copy(extra = it.extra.copy(musicaBajando = -1f, musicaCompleta = lista)) }
        if (error != null) avisar(error) else avisar("Listo: la música completa quedó en tu equipo")
    }
}

internal fun Diptico.borrarMusicaCompleta() {
    mostrarDialogo(Dialogo("musica_completa", "¿Borrar la música completa?", "Se liberan unos ${MusicaCompleta.MEGAS} MB. La música sigue sonando con la parte que trae Díptico, y la puedes volver a bajar cuando quieras.", Icono.MUSICA)) {
        MusicaCompleta.borrar(app)
        actualizar { it.copy(extra = it.extra.copy(musicaCompleta = false)) }
        avisar("Música completa borrada")
    }
}
