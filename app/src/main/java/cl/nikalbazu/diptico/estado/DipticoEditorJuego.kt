package cl.nikalbazu.diptico.estado

import cl.nikalbazu.diptico.audio.Sonidos

/*
 * Editor del juego (Origami): nombre, portada, imagen grande, logo, encuadres, emulador, música, caja, favorito y volver
 * a lo original. Es la pestaña «Personalizar» de la ficha (Panel.FICHA, pestaña 3, opcionesFicha()) con su propio dibujo
 * (ui/OrigamiEditorJuego.kt). Así la tienda de imágenes, el encuadre y el teclado vuelven solos al editor al cerrarse.
 */

/** Abre el editor de un juego. En Origami la ficha de antes ya no se usa, así que se entra directo (sin pasar por abrirFicha). */
fun Diptico.abrirEditorJuego(clave: String) {
    val e = estado.value
    if (e.juegos.none { it.clave == clave }) return
    Sonidos.abrir()
    actualizar {
        it.copy(panel = Panel.FICHA, pestanaFicha = 3, indice = 0, fichaDe = clave,
            ficha = if (it.fichaDe == clave) it.ficha else null, fichaImagenes = if (it.fichaDe == clave) it.fichaImagenes else emptyList(),
            extra = it.extra.copy(editorJuego = true))
    }
}

/** A sobre una opción del editor: las que tienen alternativas pasan a la siguiente; el resto hace lo suyo. */
fun Diptico.usarOpcionEditor(i: Int) {
    val o = opcionesFicha().getOrNull(i) ?: return
    if (o.apagada) return
    val alt = o.alternativas
    val elegir = o.elegir
    if (!alt.isNullOrEmpty() && elegir != null) elegir((o.elegida + 1).mod(alt.size)) else o.accion()
}

/** ← → en el editor: cambia la alternativa de la opción elegida (el emulador, por ejemplo). */
fun Diptico.ladoEditorJuego(d: Int) {
    val e = estado.value
    val o = opcionesFicha().getOrNull(e.indice) ?: return
    val alt = o.alternativas
    val elegir = o.elegir
    if (alt.isNullOrEmpty() || elegir == null) return
    Sonidos.mover()
    elegir((o.elegida.coerceAtLeast(0) + d).mod(alt.size))
}
