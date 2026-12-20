package cl.nikalbazu.diptico

import androidx.test.core.app.ApplicationProvider
import cl.nikalbazu.diptico.estado.*
import cl.nikalbazu.diptico.ui.menuIntercambiado
import cl.nikalbazu.diptico.ui.ventanaEncima
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetsFisicosThorTest {
    private fun dual() = Estado(listo = true, configurado = true, intro = false,
        modoPantallas = "dos", dosDisponibles = true, intercambiar = true, inicio = "heroe")

    @Test fun widgetsArribaAunqueInicioEsteIntercambiado() {
        val e = dual()
        assertTrue(Diptico.intercambioEfectivo(e))
        val widgets = e.copy(inicio = "widgets")
        assertTrue(widgets.widgetsFijosArriba)
        assertFalse(Diptico.intercambioEfectivo(widgets))
        assertTrue(widgets.intercambiar)
        assertTrue(Diptico.intercambioEfectivo(widgets.copy(inicio = "heroe")))
    }

    @Test fun panelesYEdicionDeWidgetsTambienQuedanArriba() {
        val e = dual()
        assertFalse(Diptico.intercambioEfectivo(e.copy(editandoWidgets = true)))
        assertFalse(Diptico.intercambioEfectivo(e.copy(panel = Panel.ESTUDIO)))
        val abierto = e.copy(panel = Panel.WIDGET)
        assertFalse(Diptico.intercambioEfectivo(abierto))
        assertFalse(ventanaEncima(abierto))
        assertFalse(menuIntercambiado(e.copy(inicio = "widgets", panel = Panel.MENU)))
    }

    @Test fun unaPantallaYPartidaNoSonInterferidas() {
        val una = dual().copy(inicio = "widgets", modoPantallas = "una_negra")
        assertFalse(una.widgetsFijosArriba)
        val partida = dual().copy(inicio = "widgets", sesion = Sesion("juego", 1L, 1, false))
        assertFalse(partida.widgetsFijosArriba)
        assertTrue(Diptico.intercambioEfectivo(partida))
        assertFalse(Diptico.intercambioEfectivo(partida.copy(sesion = Sesion("juego", 1L, 0, false))))
    }

    @Test fun preferenciaSeConservaAlCambiarInicio() {
        Diptico.iniciar(ApplicationProvider.getApplicationContext())
        Diptico.fijarParaPrueba(dual().copy(inicio = "widgets", intercambiar = false))
        Diptico.intercambiar()
        assertTrue(Diptico.estado.value.intercambiar)
        assertFalse(Diptico.intercambioEfectivo(Diptico.estado.value))
        Diptico.fijarInicio("heroe")
        assertTrue(Diptico.estado.value.intercambiar)
        assertTrue(Diptico.intercambioEfectivo(Diptico.estado.value))
        Diptico.fijarInicio("widgets")
        assertFalse(Diptico.intercambioEfectivo(Diptico.estado.value))
    }
}
