package cl.nikalbazu.diptico

import cl.nikalbazu.diptico.audio.nivelMusica
import cl.nikalbazu.diptico.estado.*
import org.junit.Assert.*
import org.junit.Test

class EntradaThorTest {
    private fun dual() = Estado(configurado = true, modoPantallas = "dos", dosDisponibles = true,
        panel = Panel.CLAVE, textoPara = "consola_nombre")

    @Test fun textoDualIndependienteDeRoles() {
        val e = dual()
        assertTrue(e.textoSeparado)
        assertTrue(e.copy(intercambiar = true).textoSeparado)
        assertTrue(e.copy(tecladoPropio = false).textoSeparado)
        assertTrue(e.copy(panel = Panel.PASO).textoSeparado)
        assertFalse(e.copy(modoPantallas = "una_negra").textoSeparado)
        assertFalse(e.copy(dosDisponibles = false).textoSeparado)
        assertFalse(e.copy(configurado = false).textoSeparado)
        assertFalse(e.copy(panel = Panel.MENU).textoSeparado)
    }

    @Test fun textoNativoPreservaSeleccionYEmoji() {
        val texto = "Pokémon 🎮"
        val e = borradorNativo(dual(), texto, 7, texto.length)
        assertEquals(texto, e.borrador)
        assertEquals(7, e.ancla)
        assertEquals(-1, e.cursor)
        val inverso = borradorNativo(e, texto, 7, 1)
        assertEquals(7, inverso.ancla)
        assertEquals(1, inverso.cursor)
        val colapsado = borradorNativo(e, "Zelda", 3, 3)
        assertNull(colapsado.ancla)
        assertEquals(3, colapsado.cursor)
    }

    @Test fun limiteNoCortaEmojiNiSeleccion() {
        val e = borradorNativo(dual().copy(textoPara = "titulo"), "a".repeat(79) + "🎮", 90, 90)
        assertEquals(79, e.borrador.length)
        assertNull(e.ancla)
        assertEquals(-1, e.cursor)
    }

    @Test fun clavesSiempreSeOcultan() {
        for (campo in listOf("sgdb", "discord_webhook", "discord_secreto", "ia_clave_openai", "ra_clave", "ras_ssClave")) {
            assertTrue(campo, dual().copy(textoPara = campo).textoSecreto)
        }
        assertFalse(dual().textoSecreto)
    }

    @Test fun resultadosMientrasEditoConsultaSinAceptarRespuestaVieja() {
        val e = dual().copy(panel = Panel.IMAGENES, candidatoPara = "c_portada", nombreImagen = "Zelda", buscandoCandidatos = true)
        assertTrue(e.recibeBusquedaImagen("c_portada", "Zelda"))
        val editando = e.copy(panel = Panel.CLAVE, textoPara = "buscar_imagen", borrador = "Metroid")
        assertTrue(editando.recibeBusquedaImagen("c_portada", "Zelda"))
        assertFalse(editando.copy(nombreImagen = "Metroid").recibeBusquedaImagen("c_portada", "Zelda"))
        assertFalse(e.recibeBusquedaImagen("logo", "Zelda"))
        assertFalse(e.copy(panel = Panel.MENU).recibeBusquedaImagen("c_portada", "Zelda"))
    }

    @Test fun gananciaRespetaSilencioYLimite() {
        assertEquals(0f, nivelMusica(0f), 0f)
        assertTrue(nivelMusica(.35f) > .35f)
        assertTrue(nivelMusica(.6f) > .6f)
        assertEquals(1f, nivelMusica(.9f), .0001f)
        assertEquals(1f, nivelMusica(10f), 0f)
    }
}
