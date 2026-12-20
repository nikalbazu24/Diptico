package cl.nikalbazu.diptico

import android.view.InputDevice
import android.view.MotionEvent
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import cl.nikalbazu.diptico.estado.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PersonalizarConsolaThorTest {
    private fun estado(modo: String = "dividido") = Estado(listo = true, configurado = true, intro = false,
        modoPantallas = "dos", dosDisponibles = true, panel = Panel.EDITAR_CONSOLA, consolaEditando = "snes",
        sticks = modo, indice = 0, novedades = -1, consolasPropias = mapOf("snes" to ConsolaPropia(nombre = "Mi consola", portadaCarpeta = "file:///prueba.png")))

    private fun iniciar(e: Estado) {
        Diptico.iniciar(ApplicationProvider.getApplicationContext())
        Diptico.fijarParaPrueba(e)
        Teclas.soltarTodo()
    }

    private fun evento(izq: Boolean, x: Float, y: Float) {
        val propiedades = arrayOf(MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_UNKNOWN })
        val puntos = arrayOf(MotionEvent.PointerCoords().apply {
            this.x = if (izq) x else 0f; this.y = if (izq) y else 0f
            setAxisValue(MotionEvent.AXIS_Z, if (izq) 0f else x)
            setAxisValue(MotionEvent.AXIS_RZ, if (izq) 0f else y)
        })
        val ev = MotionEvent.obtain(0L, 10L, MotionEvent.ACTION_MOVE, 1, propiedades, puntos,
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_JOYSTICK, 0)
        try { assertTrue(Teclas.movimiento(ev)) } finally { ev.recycle() }
    }

    private fun stick(izq: Boolean, x: Float, y: Float) {
        evento(izq, x, y)
        evento(izq, 0f, 0f)
    }

    private fun grupo() = grupoPersonalizar(Diptico.opcionesEditarConsola().getOrNull(Diptico.estado.value.indice))
    private fun titulo() = Diptico.opcionesEditarConsola().getOrNull(Diptico.estado.value.indice)?.titulo

    @Test fun sticksIndependientesAunquePreferenciaGlobalSeaInvertida() {
        for (modo in listOf("dividido", "invertido", "clasico")) {
            iniciar(estado(modo))
            evento(true, 0f, 0f)
            assertEquals("Carpeta", grupo())
            stick(true, 0f, 1f)
            assertEquals("Fondo", grupo())
            val indice = Diptico.estado.value.indice
            stick(false, 0f, 1f)
            assertEquals("Fondo", grupo())
            assertTrue(Diptico.estado.value.indice > indice)
            stick(true, 0f, 1f)
            assertEquals("Imágenes", grupo())
            val ultimo = Diptico.estado.value.indice
            stick(false, 0f, 1f)
            assertEquals(ultimo, Diptico.estado.value.indice)
            assertEquals("Imágenes", grupo())
            stick(true, 0f, -1f)
            assertEquals("Fondo", grupo())
        }
    }

    @Test fun seleccionarRestaurarNoEjecutaNiQuitaDatos() {
        iniciar(estado())
        val antes = Diptico.estado.value.consolasPropias
        Diptico.seleccionarSeccionConsola("Restaurar")
        assertEquals("Restaurar", grupo())
        assertEquals(Panel.EDITAR_CONSOLA, Diptico.estado.value.panel)
        assertEquals(antes, Diptico.estado.value.consolasPropias)
        stick(false, 0f, 1f)
        assertEquals("Volver a como venía", titulo())
        assertEquals(antes, Diptico.estado.value.consolasPropias)
        stick(true, -1f, 0f)
        assertEquals("Restaurar", grupo())
        assertEquals(antes, Diptico.estado.value.consolasPropias)
    }

    @Test fun cambiarCategoriaYSeleccionNoAbreTextoHastaConfirmar() {
        iniciar(estado())
        val i = Diptico.opcionesEditarConsola().indexOfFirst { it.titulo == "Nombre" }
        Diptico.seleccionarOpcionConsola(i)
        assertEquals(Panel.EDITAR_CONSOLA, Diptico.estado.value.panel)
        assertEquals("Nombre", titulo())
        Diptico.aceptarPersonalizarConsola()
        assertEquals(Panel.CLAVE, Diptico.estado.value.panel)
        assertEquals("Mi consola", Diptico.estado.value.borrador)
    }

    @Test fun limitesDeCadaGrupoYListaVacia() {
        val l = listOf(Opcion("a", grupo = "Carpeta") {}, Opcion("b", grupo = "Carpeta") {}, Opcion("c", grupo = "Fondo") {})
        assertEquals(1, indiceOpcionPersonalizar(l, 1, 1))
        assertEquals(2, indiceOpcionPersonalizar(l, 2, -1))
        assertEquals(2, indiceSeccionPersonalizar(l, 1, 1, false))
        assertEquals(2, indiceSeccionPersonalizar(l, 2, 1, false))
        assertEquals(0, indiceSeccionPersonalizar(l, 2, 1, true))
        assertEquals(0, indiceOpcionPersonalizar(emptyList(), 0, 1))
    }

    @Test fun crucetaYBumpersSiguenFuncionando() {
        iniciar(estado())
        Teclas.manejar(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_R1))
        Teclas.manejar(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_R1))
        assertEquals("Fondo", grupo())
        val indice = Diptico.estado.value.indice
        Teclas.manejar(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
        Teclas.manejar(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN))
        assertTrue(Diptico.estado.value.indice > indice)
        assertEquals("Fondo", grupo())
    }
}
