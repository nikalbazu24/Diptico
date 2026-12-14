package cl.nikalbazu.diptico

import android.net.Uri
import android.view.KeyEvent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.nikalbazu.diptico.data.DatosJuego
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*
import cl.nikalbazu.diptico.ui.Estilo
import cl.nikalbazu.diptico.ui.Lienzo
import cl.nikalbazu.diptico.ui.Raiz
import cl.nikalbazu.diptico.ui.Rol
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * ORIGAMI (Díptico ORIGAMI): el mando de la capa nueva y las fotos de sus pantallas.
 * Las fotos quedan en app/capturas/origami_*.png y el CI de la rama experimental las publica junto al APK.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = ARRIBA)
class OrigamiTest {
    @get:Rule
    val regla = createComposeRule()

    private fun juego(id: String, consola: String, titulo: String) =
        Juego("$consola/$id", consola, titulo, "$titulo.zip", Uri.parse("content://prueba/$consola/$id"), "primary:Juegos/$consola/$id")

    private val juegos = listOf(
        juego("1", "gba", "Leyenda Esmeralda"),
        juego("2", "ps2", "Caballero de Papel II"),
        juego("3", "ps2", "Mareas de Cobre"),
        juego("4", "psp", "Isla Tormenta: Operación Selva"),
        juego("5", "gc", "El Gran Mar"),
        juego("6", "gba", "Castillo de Medianoche"),
        juego("7", "snes", "Torre de Cristal"),
    )

    private val ahora = System.currentTimeMillis()

    private fun base(): Estado = Estado(
        listo = true, configurado = true, tieneCarpeta = true, juegos = juegos, juegoSel = "gba/1", consolaSel = "todo",
        modoPantallas = "dos", modoElegido = true, dosDisponibles = true, intro = false, inicio = "heroe",
        datos = mapOf(
            "gba/1" to DatosJuego(tiempo = 9 * 3600 + 10 * 60, ultimo = ahora - 3_600_000L, sesiones = 6, favorito = true),
            "ps2/2" to DatosJuego(tiempo = 2 * 3600, ultimo = ahora - 86_400_000L),
            "ps2/3" to DatosJuego(tiempo = 40 * 60, ultimo = ahora - 2 * 86_400_000L),
            "psp/4" to DatosJuego(tiempo = 15 * 60, ultimo = ahora - 3 * 86_400_000L),
        ),
        colecciones = mapOf("c1" to Coleccion("Para terminar", listOf("ps2/2", "ps2/3", "psp/4")), "c2" to Coleccion("Con amigos", listOf("gc/5"))),
    )

    @Before fun antes() {
        OrigamiPrueba.activo = true
        Origami.reiniciar()
        val hoy = LocalDate.now()
        TuAno.pruebaFilas = listOf(95L, 40L, 130L, 60L, 185L, 240L, 122L).mapIndexed { i, m ->
            TuAno.Fila(hoy.minusDays((6 - i).toLong()).toString(), if (i % 2 == 0) "gba/1" else "ps2/2", m * 60L, 1)
        } + TuAno.Fila(hoy.minusDays(9).toString(), "ps2/3", 3 * 3600L, 2)
        Diptico.iniciar(ApplicationProvider.getApplicationContext())
        Diptico.fijarParaPrueba(base())
    }

    @After fun despues() { OrigamiPrueba.activo = false; TuAno.pruebaFilas = null; Origami.reiniciar() }

    private fun tecla(code: Int) {
        Teclas.manejar(KeyEvent(KeyEvent.ACTION_DOWN, code))
        Teclas.manejar(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private val e get() = Diptico.estado.value
    private val v get() = Origami.vista.value

    @Test fun marcaVisibleSinCambiarRutasNiIdentidadOficial() {
        assertEquals("Origami", Idioma.marca("Díptico ORIGAMI", origami = true))
        assertEquals("Acerca de Origami", Idioma.marca("Acerca de Díptico", origami = true))
        assertEquals("Use Origami in English.", Idioma.marca("Use Díptico in English.", origami = true))
        assertEquals("Descargas › Díptico", Idioma.marca("Descargas › Díptico", origami = true))
        assertEquals("Download/Díptico", Idioma.marca("Download/Díptico", origami = true))
        assertEquals("Díptico", Idioma.marca("Díptico", origami = false))
    }

    @Test fun estaActivoSoloSinPartida() {
        assertTrue(origamiActivo(e))
        assertFalse("Mientras juegas no se dibuja", origamiActivo(e.copy(sesion = Sesion("gba/1", 0L, 0, false))))
    }

    @Test fun losRecientesVanPrimeroYElElegidoSiempreEsta() {
        val l = Origami.recientes(e)
        assertEquals(listOf("gba/1", "ps2/2", "ps2/3", "psp/4"), l.take(4).map { it.clave })
        assertTrue(l.size >= 5)
        Diptico.fijarParaPrueba(base().copy(juegoSel = "snes/7"))
        assertTrue(Origami.recientes(e).any { it.clave == "snes/7" })
    }

    @Test fun crucetaRecorreElCarruselYLlegaALasPestanas() {
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals("ps2/2", e.juegoSel)
        tecla(KeyEvent.KEYCODE_DPAD_LEFT)
        assertEquals("gba/1", e.juegoSel)
        tecla(KeyEvent.KEYCODE_DPAD_LEFT)
        assertEquals("nav", v.zona)
        tecla(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals(1, v.indice)
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals("carrusel", v.zona)
        tecla(KeyEvent.KEYCODE_DPAD_UP)
        assertEquals("hero", v.zona)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertEquals("carrusel", v.zona)
    }

    @Test fun selectAbreYCierraTuEspacio() {
        tecla(KeyEvent.KEYCODE_BUTTON_SELECT)
        assertTrue(v.espacio)
        assertEquals("espacio", v.zona)
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals(1, v.indice)
        tecla(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals(4, v.indice)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertFalse(v.espacio)
    }

    @Test fun yCortoEsFavoritoYMantenerYAbreElMenuDeDippo() {
        Diptico.fijarParaPrueba(base().copy(juegoSel = "ps2/2"))
        tecla(KeyEvent.KEYCODE_BUTTON_Y)
        assertTrue(e.datos["ps2/2"]?.favorito == true)
        val t = android.os.SystemClock.uptimeMillis()
        Teclas.manejar(KeyEvent(t, t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_Y, 0))
        Teclas.manejar(KeyEvent(t, t + 600, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_Y, 5))
        Teclas.manejar(KeyEvent(t, t + 700, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_Y, 0))
        assertEquals("dippo", v.menu)
        tecla(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals(1, v.menuIndice)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertNull(v.menu)
    }

    @Test fun conUnaVentanaAbiertaElMandoNoLlegaAOrigami() {
        Diptico.fijarParaPrueba(base().copy(panel = Panel.MENU))
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals("gba/1", e.juegoSel)
    }

    @Test fun universosMuestraLaPantallaDeSiempreYBVuelve() {
        Origami.irASeccion(1)
        assertTrue(e.enSistemas)
        assertFalse(origamiActivo(e))
        assertTrue(origamiEnPantallaDeSiempre(e))
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertEquals(0, v.seccion)
        assertTrue(origamiActivo(Diptico.estado.value))
    }

    @Test fun dippoRecomiendaUnJuegoSinAbrir() {
        Origami.recomendar()
        val j = e.juegoSel
        assertNotNull(j)
        assertEquals(0L, e.datos[j]?.tiempo ?: 0L)
    }

    // ---------- fotos ----------

    private fun foto(nombre: String, rol: Rol, estado: Estado = base(), vista: OrigamiVista = OrigamiVista()) {
        Diptico.fijarParaPrueba(estado)
        Origami.cambiar { vista }
        Estilo.tema = Temas.incluidos[0]
        Idioma.fijar(ApplicationProvider.getApplicationContext(), "es")
        regla.mainClock.autoAdvance = false
        regla.setContent { Lienzo(estado.oscuro, Modifier.fillMaxSize(), estado.tamTexto) { Raiz(estado, rol, 0) } }
        regla.mainClock.advanceTimeBy(1800)
        regla.onRoot().captureRoboImage("capturas/$nombre.png")
    }

    private val una get() = base().copy(modoPantallas = "una_negra")

    @Test fun f1_una_pantalla() = foto("origami_1_una", Rol.UNICA, una,
        OrigamiVista(nota = "¡Qué bueno verte de nuevo! ¿Seguimos con Leyenda Esmeralda?"))

    @Test fun f2_thor_arriba() = foto("origami_2_arriba", Rol.SUPERIOR)

    @Config(qualifiers = ABAJO)
    @Test fun f3_thor_abajo() = foto("origami_3_abajo", Rol.INFERIOR, vista = OrigamiVista(zona = "rapidas", indice = 1))

    @Test fun f4_tu_espacio() = foto("origami_4_espacio", Rol.UNICA, una, OrigamiVista(espacio = true, zona = "espacio", indice = 1))

    @Test fun f5_menu_dippo() = foto("origami_5_menu_dippo", Rol.UNICA, una, OrigamiVista(menu = "dippo", menuIndice = 1))

    @Test fun f6_tu_espacio_arriba() = foto("origami_6_espacio_arriba", Rol.SUPERIOR, vista = OrigamiVista(espacio = true, zona = "espacio"))

    @Test fun f7_foco_en_pestanas() = foto("origami_7_pestanas", Rol.UNICA, una, OrigamiVista(zona = "nav", indice = 3))

    @Config(qualifiers = "w891dp-h411dp-land-420dpi")
    @Test fun f8_telefono() = foto("origami_8_telefono", Rol.UNICA, una)
}
