package cl.nikalbazu.diptico

import android.view.InputDevice
import android.view.MotionEvent
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import cl.nikalbazu.diptico.estado.*
import cl.nikalbazu.diptico.ui.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RefinamientoThorTest {
    private fun iniciar(e: Estado) {
        Diptico.iniciar(ApplicationProvider.getApplicationContext())
        Diptico.fijarParaPrueba(e)
    }

    private fun estadoWidgets() = Estado(listo = true, configurado = true, intro = false, inicio = "widgets",
        paginas = 1, widgets = listOf(Widget("reloj", 0, 0, 1, 1)), dosDisponibles = true, modoPantallas = "dos")

    @Test fun salirPorPildoraGuardaYCierraLosDosEditores() {
        iniciar(estadoWidgets())
        Diptico.editarEspacio()
        Diptico.crucetaEspacio(1, 0)
        val distribucion = Diptico.estado.value.widgets
        Diptico.fijarInicio("heroe")
        val e = Diptico.estado.value
        assertEquals("heroe", e.inicio)
        assertEquals(-1, e.extra.espacioEdita)
        assertFalse(e.editandoWidgets)
        assertEquals(Panel.NINGUNO, e.panel)
        assertEquals(distribucion, e.widgets)
        Diptico.fijarInicio("widgets")
        assertFalse(Diptico.estado.value.editandoWidgets)
        assertEquals(-1, Diptico.estado.value.extra.espacioEdita)
        Diptico.editarWidgets()
        Diptico.alternarInicio()
        assertEquals(Panel.NINGUNO, Diptico.estado.value.panel)
        assertFalse(Diptico.estado.value.editandoWidgets)
    }

    @Test fun gatilloAlSalirDeLaUltimaPaginaNoDejaEditorNiGaleria() {
        iniciar(estadoWidgets().copy(editandoWidgets = true, estudioMover = true,
            extra = EstadoExtra(espacioEdita = 1, galeria = true, tiendaLado = true)))
        Diptico.pasoEspacio(1)
        val e = Diptico.estado.value
        assertEquals("heroe", e.inicio)
        assertFalse(e.editandoWidgets)
        assertFalse(e.estudioMover)
        assertFalse(e.extra.galeria)
        assertFalse(e.extra.tiendaLado)
        assertEquals(-1, e.extra.espacioEdita)
    }

    private fun stick(izquierdo: Boolean, x: Float, y: Float) {
        val propiedades = arrayOf(MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_UNKNOWN })
        val puntos = arrayOf(MotionEvent.PointerCoords().apply {
            this.x = if (izquierdo) x else 0f
            this.y = if (izquierdo) y else 0f
            setAxisValue(MotionEvent.AXIS_Z, if (izquierdo) 0f else x)
            setAxisValue(MotionEvent.AXIS_RZ, if (izquierdo) 0f else y)
        })
        val ev = MotionEvent.obtain(0L, 10L, MotionEvent.ACTION_MOVE, 1, propiedades, puntos,
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_JOYSTICK, 0)
        try { assertTrue(Teclas.movimiento(ev)) } finally { ev.recycle() }
    }

    @Test fun ambosSticksMuevenYEligenEnPrimeraConfiguracion() {
        for (modo in listOf("dividido", "invertido", "clasico")) {
            iniciar(Estado(listo = true, configurado = false, intro = false, pasoTuto = PasoTuto.BIENVENIDA,
                inicio = "widgets", sticks = modo, indice = 0, novedades = -1))
            stick(true, 0f, 0f)
            stick(true, 0f, 1f)
            assertEquals(1, Diptico.estado.value.indice)
            stick(true, 0f, 0f)
            val antes = Diptico.estado.value.extra.perfil.personaje
            stick(false, 1f, 0f)
            stick(false, 0f, 0f)
            assertNotEquals(antes, Diptico.estado.value.extra.perfil.personaje)
            assertEquals(PasoTuto.BIENVENIDA, Diptico.estado.value.pasoTuto)
            stick(false, 0f, 1f)
            stick(false, 0f, 0f)
            assertEquals(2, Diptico.estado.value.indice)
        }
    }

    @Test fun nieveYTemasIncluidosTienenTextoLegible() {
        for (tema in Temas.incluidos) for (oscuro in listOf(true, false)) {
            val p = paletaDe(tema, oscuro)
            assertTrue(tema.id, contrasteTexto(p.fondo, p.tinta) >= 4.5f)
            assertTrue(tema.id, contrasteTexto(p.fondo, p.tenue) >= 4.5f)
            assertTrue(tema.id, contrasteTexto(p.fondo, p.acentoTexto) >= 4.5f)
            val acento = Color(tema.acento)
            assertTrue(tema.id, contrasteTexto(acento, tintaLegibleSobre(acento, Color.White)) >= 4.5f)
        }
    }

    @Test fun spritesCubrenPersonajesEIconosSinCambiarIds() {
        PERSONAJES.forEach { (id, _) ->
            val sprite = PersonajesPixel.de(id)
            assertNotNull(id, sprite)
            assertTrue(id, sprite!!.filas.size <= 16 && sprite.filas.all { it.length == 16 && it.all { p -> p in ".KMDLAW" } })
        }
        Icono.values().filterNot { it in setOf(Icono.INTRO, Icono.BISA) }.forEach {
            val filas = IconosPixel.de(it)
            assertNotNull(it.name, filas)
            assertTrue(it.name, filas!!.all { f -> f.length <= 12 && f.all { p -> p in ".#+" } })
        }
    }

    @Test fun ajustesNoAnidanSubmenusYBiomeriaNoApareceEnConexiones() {
        iniciar(estadoWidgets().copy(panel = Panel.MENU))
        for (seccion in Diptico.seccionesMenu()) {
            val opciones = Diptico.opcionesSeccion(seccion)
            assertTrue(seccion.titulo, opciones.all { o -> o.sub.orEmpty().none { it.sub != null } })
            assertTrue(seccion.titulo, opciones.none { it.titulo.contains("Biomeria", ignoreCase = true) ||
                it.sub.orEmpty().any { sub -> sub.titulo.contains("Biomeria", ignoreCase = true) } })
        }
        val esenciales = Diptico.opcionesSeccion(Seccion.ESENCIAL)
        assertTrue(esenciales.size <= 3)
    }
}
