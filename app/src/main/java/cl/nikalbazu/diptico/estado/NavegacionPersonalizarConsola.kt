package cl.nikalbazu.diptico.estado

import cl.nikalbazu.diptico.audio.Sonidos

/** La consola y sus opciones comparten una única selección, sin ejecutar acciones al navegar. */
internal fun grupoPersonalizar(o: Opcion?): String = o?.grupo ?: "Carpeta"
internal fun gruposPersonalizar(l: List<Opcion>): List<String> = l.map(::grupoPersonalizar).distinct()

internal fun indiceSeccionPersonalizar(l: List<Opcion>, actual: Int, delta: Int, envolver: Boolean): Int {
    val grupos = gruposPersonalizar(l)
    if (grupos.isEmpty()) return actual
    val a = grupos.indexOf(grupoPersonalizar(l.getOrNull(actual))).coerceAtLeast(0)
    val b = if (envolver) (a + delta).mod(grupos.size) else (a + delta).coerceIn(grupos.indices)
    if (a == b && actual in l.indices) return actual
    return l.indexOfFirst { grupoPersonalizar(it) == grupos[b] }.coerceAtLeast(0)
}

/** Arriba/abajo nunca sale de la categoría visible, ni siquiera en el último elemento. */
internal fun indiceOpcionPersonalizar(l: List<Opcion>, actual: Int, delta: Int): Int {
    if (l.isEmpty()) return actual
    val i = actual.coerceIn(l.indices)
    val indices = l.indices.filter { grupoPersonalizar(l[it]) == grupoPersonalizar(l[i]) }
    val pos = indices.indexOf(i)
    return indices[(pos + delta).coerceIn(indices.indices)]
}

fun Diptico.seleccionarOpcionConsola(i: Int) {
    val e = estado.value
    if (e.panel != Panel.EDITAR_CONSOLA || e.desplegable >= 0 || i !in opcionesEditarConsola(e).indices || i == e.indice) return
    actualizar { it.copy(indice = i) }
    Sonidos.mover()
}

fun Diptico.seleccionarSeccionConsola(grupo: String) {
    val e = estado.value
    if (e.panel != Panel.EDITAR_CONSOLA || e.desplegable >= 0) return
    val l = opcionesEditarConsola(e)
    if (grupo == grupoPersonalizar(l.getOrNull(e.indice))) return
    val i = l.indexOfFirst { grupoPersonalizar(it) == grupo }
    if (i >= 0) seleccionarOpcionConsola(i)
}

/** A confirma la fila seleccionada; una lista de alternativas se abre antes de elegir. */
internal fun Diptico.aceptarPersonalizarConsola() {
    val e = estado.value
    if (e.panel != Panel.EDITAR_CONSOLA) return
    if (e.desplegable >= 0) { elegirDesplegable(e.desplegableSel); return }
    val o = opcionesEditarConsola(e).getOrNull(e.indice) ?: return
    if (o.apagada) return
    if (!o.alternativas.isNullOrEmpty() && o.elegir != null) abrirDesplegable(e.indice, o.elegida)
    else {
        o.accion()
        // Las opciones de restaurar pueden quitar filas; conserva la opción o su categoría si sigue abierto.
        val despues = estado.value
        if (despues.panel == Panel.EDITAR_CONSOLA && despues.consolaEditando == e.consolaEditando) {
            val l = opcionesEditarConsola(despues)
            val i = l.indexOfFirst { it.titulo == o.titulo && grupoPersonalizar(it) == grupoPersonalizar(o) }
            val destino = if (i >= 0) i else l.indexOfFirst { grupoPersonalizar(it) == grupoPersonalizar(o) }.coerceAtLeast(0)
            if (destino != despues.indice) actualizar { it.copy(indice = destino) }
        }
    }
}
