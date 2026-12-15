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
        OrigamiEstilo.reiniciar()
        val hoy = LocalDate.now()
        TuAno.pruebaFilas = listOf(95L, 40L, 130L, 60L, 185L, 240L, 122L).mapIndexed { i, m ->
            TuAno.Fila(hoy.minusDays((6 - i).toLong()).toString(), if (i % 2 == 0) "gba/1" else "ps2/2", m * 60L, 1)
        } + TuAno.Fila(hoy.minusDays(9).toString(), "ps2/3", 3 * 3600L, 2)
        Diptico.iniciar(ApplicationProvider.getApplicationContext())
        // La introducción ya se vio (si no, se abriría sola con la primera tecla y taparía lo que se prueba).
        Diptico.almacen.guardarTexto("origamiIntroVista3", "1")
        Diptico.fijarParaPrueba(base())
    }

    @After fun despues() { OrigamiPrueba.activo = false; TuAno.pruebaFilas = null; Origami.reiniciar(); OrigamiEstilo.reiniciar() }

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

    @Test fun yCortoAbreElEditorYMantenerYAbreElMenuDeDippo() {
        Diptico.fijarParaPrueba(base().copy(juegoSel = "ps2/2"))
        tecla(KeyEvent.KEYCODE_BUTTON_Y)
        assertTrue(e.extra.editorJuego && e.panel == Panel.FICHA && e.fichaDe == "ps2/2")
        Diptico.cerrarPanel()
        val t = android.os.SystemClock.uptimeMillis()
        Teclas.manejar(KeyEvent(t, t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_Y, 0))
        Teclas.manejar(KeyEvent(t, t + 600, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_Y, 5))
        Teclas.manejar(KeyEvent(t, t + 700, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_Y, 0))
        assertEquals("dippo", v.menu)
        tecla(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals(1, v.menuIndice)
        // La ventana es una grilla: a la derecha pasa al grupo «Descubrir» en la misma fila.
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals(Origami.gruposDippo()[0].opciones.size + 1, v.menuIndice)
        assertEquals(4, Origami.gruposDippo().size)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertNull(v.menu)
    }

    @Test fun conUnaVentanaAbiertaElMandoNoLlegaAOrigami() {
        Diptico.fijarParaPrueba(base().copy(panel = Panel.MENU))
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals("gba/1", e.juegoSel)
    }

    @Test fun universosTienenSuPropiaInterfazYSusJuegosAdentro() {
        Origami.irASeccion(1)
        Origami.cambiar { it.copy(zona = "sec") }
        assertTrue("Universos ya no abre la pantalla de siempre", origamiActivo(e))
        assertFalse(origamiEnPantallaDeSiempre(e))
        val l = OrigamiSec.universos(e)
        assertEquals("todo", l.first().id)
        assertEquals(7, l.first().juegos.size)
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals(1, OrigamiSec.vista.value.u)
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertTrue("A entra al universo", OrigamiSec.vista.value.dentro)
        assertTrue(OrigamiSec.listaAdentro(e).isNotEmpty())
        tecla(KeyEvent.KEYCODE_BUTTON_R1)
        assertEquals("R1 cambia la vista", "galeria", OrigamiSec.vista.value.modo)
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertNotNull("A abre la ficha del juego", OrigamiSec.vista.value.ficha)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertNull(OrigamiSec.vista.value.ficha)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertFalse("B sale del universo", OrigamiSec.vista.value.dentro)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertEquals("nav", v.zona)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertEquals("B en las pestañas vuelve al Inicio", 0, v.seccion)
    }

    @Test fun losFiltrosDelUniversoSonReales() {
        val todos = OrigamiSec.universos(e).first().juegos
        assertEquals(listOf("gba/1"), OrigamiSec.filtrar(e, todos, "favoritos").map { it.clave })
        assertEquals(3, OrigamiSec.filtrar(e, todos, "sinjugar").size)
        assertEquals("gba/1", OrigamiSec.filtrar(e, todos, "recientes").first().clave)
    }

    @Test fun lasColeccionesSeAbrenAhiMismo() {
        Origami.irASeccion(2)
        Origami.cambiar { it.copy(zona = "sec") }
        val l = OrigamiSec.colecciones(e)
        assertEquals("Favoritos", l.first().nombre)
        assertNull("La última es «Nueva colección»", l.last().id)
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertTrue(OrigamiSec.vista.value.cDentro)
        val abierta = l[OrigamiSec.vista.value.c]
        assertEquals("Adentro están los juegos de la colección abierta", abierta.juegos.size, OrigamiSec.listaAdentro(e).size)
        assertTrue(OrigamiSec.listaAdentro(e).isNotEmpty())
        assertTrue("Sigue en Origami (no abre otra pantalla)", origamiActivo(e))
    }

    @Test fun laFichaTieneBotonesYAgregaAColecciones() {
        OrigamiSec.abrirFicha("snes/7")
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("coleccion", v.menu)
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertTrue(e.colecciones.values.any { "snes/7" in it.juegos })
    }

    @Test fun estudioCambiaElAcentoYVuelveAlOficial() {
        Origami.irASeccion(4)
        Origami.cambiar { it.copy(zona = "sec") }
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals(0, OrigamiSec.vista.value.estOpc)
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("coral", OrigamiEstilo.acento)
        OrigamiSec.aplicarCategoria("oficial", "restaurar")
        assertEquals("naranja", OrigamiEstilo.acento)
    }

    @Test fun sistemaUsaLosAjustesDeSiempre() {
        Origami.irASeccion(5)
        Origami.cambiar { it.copy(zona = "sec") }
        assertTrue(OrigamiSec.fichasSistema().size >= 8)
        assertTrue(OrigamiSec.ajustesSistema().isNotEmpty())
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals(0, OrigamiSec.vista.value.sisFila)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertEquals(-1, OrigamiSec.vista.value.sisFila)
    }

    @Test fun laIntroduccionPreguntaPorLosPorts() {
        OrigamiIntro.abrir()
        assertTrue(OrigamiIntro.vista.value.on)
        val pasos = OrigamiIntro.pasos()
        assertTrue("ports" in pasos)
        // Hasta Emuladores, y ahí «Ahora no» quita el paso de los ports.
        while (OrigamiIntro.pasoActual() != "emuladores") tecla(KeyEvent.KEYCODE_BUTTON_A)
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertFalse("ports" in OrigamiIntro.pasos())
        tecla(KeyEvent.KEYCODE_DPAD_LEFT)
        assertTrue("ports" in OrigamiIntro.pasos())
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("ports", OrigamiIntro.pasoActual())
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals(1, OrigamiIntro.vista.value.elegidos.size)
        // Abajo hasta «Continuar» y de ahí hasta el final.
        repeat(30) { tecla(KeyEvent.KEYCODE_DPAD_DOWN) }
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("estilo", OrigamiIntro.pasoActual())
        repeat(3) { tecla(KeyEvent.KEYCODE_BUTTON_A) }
        assertFalse("Al terminar se cierra", OrigamiIntro.vista.value.on)
    }

    @Test fun elPerfilAbreSuVentanaConLogros() {
        Origami.abrirPerfil()
        assertEquals("perfil", v.menu)
        val g = Origami.gruposPerfil()
        assertEquals(4, g.size)
        // «Logros de DIPPO» abre su rejilla y B vuelve al perfil.
        val i = g.takeWhile { it.nombre != "Tus logros" }.sumOf { it.opciones.size }
        Origami.cambiar { it.copy(menuIndice = i) }
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("perfil_logros", v.menu)
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals(1, v.menuIndice)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertEquals("perfil", v.menu)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertNull(v.menu)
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
        // Como MainActivity en la Thor: arriba va Origami entero (como una pantalla) y abajo la compañera.
        val thorArriba = rol == Rol.SUPERIOR && !estado.unaPantalla && estado.sesion == null
        regla.setContent {
            Lienzo(estado.oscuro, Modifier.fillMaxSize(), estado.tamTexto) {
                if (thorArriba) androidx.compose.runtime.CompositionLocalProvider(cl.nikalbazu.diptico.ui.LocalThorArriba provides true) {
                    Raiz(estado.copy(dosDisponibles = false), Rol.UNICA, 0)
                } else Raiz(estado, rol, 0)
            }
        }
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

    private fun fotoSec(nombre: String, rol: Rol, estado: Estado, seccion: Int, sec: OrigamiSecVista, zona: String = "sec") {
        OrigamiSec.cambiar { sec }
        foto(nombre, rol, estado, OrigamiVista(seccion = seccion, zona = zona))
    }

    @Test fun f8_universos() = fotoSec("origami_8_universos", Rol.UNICA, una, 1, OrigamiSecVista(u = 1))
    @Test fun f9_universo_dentro() = fotoSec("origami_9_universo_estante", Rol.UNICA, una, 1, OrigamiSecVista(u = 0, dentro = true, a = 2))
    @Test fun f10_galeria() = fotoSec("origami_10_universo_galeria", Rol.UNICA, una, 1, OrigamiSecVista(u = 0, dentro = true, modo = "galeria", a = 1))
    @Test fun f11_archivo() = fotoSec("origami_11_universo_archivo", Rol.UNICA, una, 1, OrigamiSecVista(u = 0, dentro = true, modo = "archivo", a = 1))
    @Test fun f12_cine() = fotoSec("origami_12_universo_cine", Rol.UNICA, una, 1, OrigamiSecVista(u = 0, dentro = true, modo = "cine", a = 0))
    @Test fun f13_colecciones() = fotoSec("origami_13_colecciones", Rol.UNICA, una, 2, OrigamiSecVista(c = 1))
    @Test fun f14_coleccion_dentro() = fotoSec("origami_14_coleccion_abierta", Rol.UNICA, una, 2, OrigamiSecVista(c = 1, cDentro = true))
    @Test fun f15_actividad() = fotoSec("origami_15_actividad", Rol.UNICA, una, 3, OrigamiSecVista(act = 0))
    @Test fun f16_estudio() = fotoSec("origami_16_estudio", Rol.UNICA, una, 4, OrigamiSecVista(est = 0, estOpc = 1))
    @Test fun f17_sistema() = fotoSec("origami_17_sistema", Rol.UNICA, una, 5, OrigamiSecVista(sis = 1, sisFila = 1))
    @Test fun f18_ficha() = fotoSec("origami_18_ficha", Rol.UNICA, una, 0, OrigamiSecVista(ficha = "gba/1", fz = "d", fi = 1), zona = "carrusel")
    @Test fun f19_thor_universos_arriba() = fotoSec("origami_19_thor_universos_arriba", Rol.SUPERIOR, base(), 1, OrigamiSecVista(u = 2))
    @Config(qualifiers = ABAJO)
    @Test fun f20_thor_universos_abajo() = fotoSec("origami_20_thor_universos_abajo", Rol.INFERIOR, base(), 1, OrigamiSecVista(u = 2))
    @Config(qualifiers = ABAJO)
    @Test fun f21_thor_biblioteca_abajo() = fotoSec("origami_21_thor_biblioteca_abajo", Rol.INFERIOR, base(), 1, OrigamiSecVista(u = 0, dentro = true, a = 1))
    @Test fun f22_thor_ficha_arriba() = fotoSec("origami_22_thor_ficha_arriba", Rol.SUPERIOR, base(), 0, OrigamiSecVista(ficha = "gba/1"), zona = "carrusel")
    @Config(qualifiers = ABAJO)
    @Test fun f23_thor_ficha_abajo() = fotoSec("origami_23_thor_ficha_abajo", Rol.INFERIOR, base(), 0, OrigamiSecVista(ficha = "gba/1"), zona = "carrusel")
    @Config(qualifiers = ABAJO)
    @Test fun f24_thor_sistema_abajo() = fotoSec("origami_24_thor_sistema_abajo", Rol.INFERIOR, base(), 5, OrigamiSecVista(sis = 0))
    @Test fun f25_thor_estudio_arriba() = fotoSec("origami_25_thor_estudio_arriba", Rol.SUPERIOR, base(), 4, OrigamiSecVista(est = 0))

    @Config(qualifiers = ABAJO)
    @Test fun f29_thor_menu_dippo_abajo() = foto("origami_29_thor_menu_dippo_abajo", Rol.INFERIOR, vista = OrigamiVista(menu = "dippo", menuIndice = 4))

    @Test fun f30_thor_menu_dippo_arriba() = foto("origami_30_thor_menu_dippo_arriba", Rol.SUPERIOR, vista = OrigamiVista(menu = "dippo"))

    @Test fun f31_perfil() = foto("origami_31_perfil", Rol.UNICA, una, OrigamiVista(menu = "perfil", menuIndice = 1))

    @Test fun f32_perfil_logros() = foto("origami_32_perfil_logros", Rol.UNICA, una, OrigamiVista(menu = "perfil_logros", menuIndice = 2))

    @Config(qualifiers = ABAJO)
    @Test fun f33_thor_perfil_abajo() = foto("origami_33_thor_perfil_abajo", Rol.INFERIOR, vista = OrigamiVista(menu = "perfil"))

    private fun enJuego(despierta: Boolean) = base().copy(sesion = Sesion("gba/1", System.currentTimeMillis() - 5_052_000L, 1, false), despierta = despierta,
        datos = base().datos + ("gba/1" to DatosJuego(tiempo = 9 * 3600 + 10 * 60, ultimo = ahora - 3_600_000L, sesiones = 6, favorito = true, paso = "Antes del sexto gimnasio: me falta la MO Surf.")))

    @Config(qualifiers = ABAJO)
    @Test fun f34_thor_en_partida() = foto("origami_34_thor_en_partida", Rol.INFERIOR, enJuego(true))

    @Config(qualifiers = ABAJO)
    @Test fun f35_thor_en_partida_reposo() = foto("origami_35_thor_en_partida_reposo", Rol.INFERIOR, enJuego(false))

    /** Atenuada y grabando: la marca roja con el tiempo grabado arriba, y «Detener» en las rápidas. */
    @Config(qualifiers = ABAJO)
    @Test fun f78_thor_reposo_grabando() {
        Grabador.marcar(System.currentTimeMillis() - 83_000L)
        try { foto("origami_78_thor_reposo_grabando", Rol.INFERIOR, enJuego(false)) } finally { Grabador.marcar(0L) }
    }

    // ——— editor del juego ———
    private fun editor(e: Estado) = e.copy(panel = Panel.FICHA, pestanaFicha = 3, fichaDe = "gba/1", indice = 1,
        extra = e.extra.copy(editorJuego = true))

    @Test fun f79_thor_editor_juego_arriba() = foto("origami_79_thor_editor_arriba", Rol.SUPERIOR, editor(base()))
    @Config(qualifiers = ABAJO)
    @Test fun f80_thor_editor_juego_abajo() = foto("origami_80_thor_editor_companera", Rol.INFERIOR, editor(base()))
    @Test fun f81_una_editor_juego() = foto("origami_81_una_editor", Rol.UNICA, editor(una).copy(indice = 6))

    @Test fun elBotonEditarDeLaFichaAbreElEditorDelJuego() {
        Diptico.fijarParaPrueba(base())
        OrigamiSec.abrirFicha("gba/1")
        OrigamiSec.usarBotonFicha(OrigamiSec.BOTONES_FICHA.indexOf("Editar"))
        val e = Diptico.estado.value
        assertEquals(Panel.FICHA, e.panel)
        assertTrue(e.extra.editorJuego)
        assertEquals("gba/1", e.fichaDe)
        val titulos = Diptico.opcionesFicha().map { it.titulo }
        assertTrue(titulos.containsAll(listOf("Nombre", "Música del juego", "Volver a lo original")))
        assertFalse(titulos.contains("Estudio de Cajas"))
        // ← → no cambian de pestaña en el editor.
        Diptico.cambiarPestanaFicha(1)
        assertEquals(3, Diptico.estado.value.pestanaFicha)
        OrigamiSec.cerrarFicha()
    }

    // ——— 3.0.5 ———
    @Test fun f82_editor_datos() {
        EditorJuego.cambiar { it.copy(pestana = 1) }
        try { foto("origami_82_editor_datos", Rol.UNICA, editor(una).copy(indice = 1)) } finally { EditorJuego.abrir() }
    }
    @Test fun f83_editor_marco_libre() {
        Marcos.poner("gba/1", "inicio", Marco(x = .12f, y = -.05f, zoom = 1.5f, giro = 8f, relleno = "papel"))
        EditorJuego.cambiar { it.copy(zona = "acciones", accion = 2) }
        try { foto("origami_83_editor_marco", Rol.UNICA, editor(una)) } finally { Marcos.quitarDe("gba/1"); EditorJuego.abrir() }
    }
    @Test fun f84_editor_fuente() {
        EditorJuego.cambiar { it.copy(fmt = 4, zona = "fuente", fuente = 1) }
        try { foto("origami_84_editor_fuente", Rol.UNICA, editor(una)) } finally { EditorJuego.abrir() }
    }
    @Config(qualifiers = ABAJO)
    @Test fun f85_compania_universo() = fotoSec("origami_85_compania_universo", Rol.INFERIOR, base(), 1, OrigamiSecVista(u = 0, dentro = true, a = 1, modo = "cine"))
    @Config(qualifiers = ABAJO)
    @Test fun f86_compania_sistema() = fotoSec("origami_86_compania_sistema", Rol.INFERIOR, base(), 5, OrigamiSecVista(sis = 1))
    @Config(qualifiers = ABAJO)
    @Test fun f87_compania_estudio() = fotoSec("origami_87_compania_estudio", Rol.INFERIOR, base(), 4, OrigamiSecVista(est = 2))
    @Config(qualifiers = ABAJO)
    @Test fun f88_compania_ficha() = fotoSec("origami_88_compania_ficha", Rol.INFERIOR, base(), 1, OrigamiSecVista(ficha = "gba/1"))
    @Test fun f89_look_dippo() = fotoSec("origami_89_look_dippo", Rol.UNICA, una, 4,
        OrigamiSecVista(est = OrigamiSec.CATEGORIAS.indexOf("look"), estOpc = 0, lookFila = 0))
    @Test fun f90_anio_nuevo_fuegos() {
        OrigamiFechas.fijarParaPrueba("anionuevo", null)
        try { foto("origami_90_anio_nuevo", Rol.UNICA, una) } finally { OrigamiFechas.fijarParaPrueba("auto", null) }
    }
    @Test fun f91_halloween_murcielagos() {
        OrigamiFechas.fijarParaPrueba("halloween", null)
        try { foto("origami_91_halloween", Rol.UNICA, una) } finally { OrigamiFechas.fijarParaPrueba("auto", null) }
    }
    @Test fun f92_cine_fondo_papel() {
        Marcos.ponerFondoCine("papel")
        try { fotoSec("origami_92_cine_papel", Rol.UNICA, una, 1, OrigamiSecVista(u = 0, dentro = true, modo = "cine", a = 1)) } finally { Marcos.ponerFondoCine("juego") }
    }

    // ——— 3.0.7: en la Thor, lo que está abajo no se repite arriba ———
    @Test fun f93_thor_universo_sin_repetir() = fotoSec("origami_93_thor_universo_arriba", Rol.SUPERIOR, base(), 1, OrigamiSecVista(u = 0, dentro = true, a = 1))
    @Test fun f94_thor_estudio_sin_riel() = fotoSec("origami_94_thor_estudio_arriba", Rol.SUPERIOR, base(), 4, OrigamiSecVista(est = 1))
    @Test fun f95_thor_ficha_sin_botones() = fotoSec("origami_95_thor_ficha_arriba", Rol.SUPERIOR, base(), 1, OrigamiSecVista(ficha = "gba/1"))
    @Config(qualifiers = ABAJO)
    @Test fun f96_compania_barra_enfocada() = fotoSec("origami_96_compania_barra", Rol.INFERIOR, base(), 1, OrigamiSecVista(u = 0, dentro = true, barra = 6))

    @Test fun alSalirDeUnaPestanaLaCarpetaNoQuedaPegada() {
        Diptico.fijarParaPrueba(base())
        Origami.irASeccion(1)
        OrigamiSec.entrarUniverso()
        OrigamiSec.cambiar { it.copy(a = 3) }
        Origami.irASeccion(0)
        Origami.irASeccion(1)
        assertFalse(OrigamiSec.vista.value.dentro)
        // Al volver a entrar, el foco está donde quedó.
        OrigamiSec.entrarUniverso()
        assertEquals(3, OrigamiSec.vista.value.a)
        OrigamiSec.alRaiz()
        assertFalse(OrigamiSec.vista.value.dentro)
    }

    @Test fun elEditorMueveYAcercaLaImagenConElMando() {
        Diptico.fijarParaPrueba(base())
        Diptico.abrirEditorJuego("gba/1")
        tecla(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("galeria", EditorJuego.vista.value.zona)
        tecla(KeyEvent.KEYCODE_DPAD_UP)
        assertEquals("marco", EditorJuego.vista.value.zona)
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        tecla(KeyEvent.KEYCODE_BUTTON_X)
        val m = Marcos.de("gba/1", "inicio")
        assertNotNull(m)
        assertTrue(m!!.x > 0f && m.zoom > 1f)
        Marcos.quitarDe("gba/1")
        EditorJuego.abrir()
        Diptico.cerrarPanel()
    }

    @Test fun conAlgoAbiertoLaPantallaDeAbajoNoSeVuelveAApagar() {
        val e = enJuego(true)
        assertFalse(Diptico.usandoAbajo(e))
        assertTrue(Diptico.usandoAbajo(e.copy(panel = Panel.PASO)))
        Diptico.despiertaPorUI = 1
        try { assertTrue(Diptico.usandoAbajo(e)) } finally { Diptico.despiertaPorUI = 0 }
    }

    @Test fun f36_thor_actividad_arriba() = fotoSec("origami_36_thor_actividad_arriba", Rol.SUPERIOR, base(), 3, OrigamiSecVista(act = 0))
    @Config(qualifiers = ABAJO)
    @Test fun f37_thor_actividad_abajo() = fotoSec("origami_37_thor_actividad_abajo", Rol.INFERIOR, base(), 3, OrigamiSecVista(act = 1))

    // ——— las ventanas de siempre, vestidas de papel (Origami) ———
    @Test fun f40_ventana_buscar() = foto("origami_40_ventana_buscar", Rol.UNICA, una.copy(panel = Panel.BUSCAR, busqueda = "le"))
    @Test fun f41_ventana_apps() = foto("origami_41_ventana_apps", Rol.UNICA, una.copy(panel = Panel.APPS))
    @Test fun f42_ventana_paso() = foto("origami_42_ventana_paso", Rol.UNICA, una.copy(panel = Panel.PASO))
    @Test fun f43_ventana_tu_ano() = foto("origami_43_ventana_tu_ano", Rol.UNICA, una.copy(extra = una.extra.copy(anioEn = 0)))
    @Test fun f44_ventana_guia() {
        Diptico.fijarParaPrueba(una)
        Diptico.mostrarGuiaBotones()
        foto("origami_44_ventana_guia", Rol.UNICA, Diptico.estado.value)
    }
    @Config(qualifiers = ABAJO)
    @Test fun f45_thor_ventana_buscar_abajo() = foto("origami_45_thor_ventana_buscar_abajo", Rol.INFERIOR, base().copy(panel = Panel.BUSCAR, busqueda = "le"))

    // ——— en la Thor, lo que tiene texto va arriba ———
    @Test fun f46_thor_ventana_buscar_arriba() = foto("origami_46_thor_ventana_buscar_arriba", Rol.SUPERIOR, base().copy(panel = Panel.BUSCAR, busqueda = "le"))
    @Test fun f47_thor_sistema_arriba() = fotoSec("origami_47_thor_sistema_arriba", Rol.SUPERIOR, base(), 5, OrigamiSecVista(sis = 0, sisFila = 1))
    @Test fun f48_thor_ventana_paso_arriba() = foto("origami_48_thor_ventana_paso_arriba", Rol.SUPERIOR, base().copy(panel = Panel.PASO))
    @Test fun f49_thor_perfil_arriba() = foto("origami_49_thor_perfil_arriba", Rol.SUPERIOR, vista = OrigamiVista(menu = "perfil", menuIndice = 1))
    @Test fun f50_thor_estadisticas_arriba() = foto("origami_50_thor_estadisticas_arriba", Rol.SUPERIOR, base().copy(panel = Panel.ESTADISTICAS))

    @Test fun f51_thor_dialogo_arriba() {
        Diptico.fijarParaPrueba(base())
        Diptico.mostrarGuiaBotones()
        foto("origami_51_thor_dialogo_arriba", Rol.SUPERIOR, Diptico.estado.value)
    }
    @Test fun f52_thor_tu_ano_arriba() = foto("origami_52_thor_tu_ano_arriba", Rol.SUPERIOR, base().copy(extra = base().extra.copy(anioEn = 0)))
    @Test fun f53_thor_apps_arriba() = foto("origami_53_thor_apps_arriba", Rol.SUPERIOR, base().copy(panel = Panel.APPS))
    @Config(qualifiers = ABAJO)
    @Test fun f54_thor_apps_abajo() = foto("origami_54_thor_apps_abajo", Rol.INFERIOR, base().copy(panel = Panel.APPS))
    @Config(qualifiers = ABAJO)
    @Test fun f55_thor_teclado_abajo() = foto("origami_55_thor_teclado_abajo", Rol.INFERIOR, base().copy(panel = Panel.PASO, borrador = "Volver al puente"))

    @Test fun f56_thor_quedaste_abajo_inicio() = foto("origami_56_quedaste", Rol.UNICA, una.copy(quedaste = true, quedastePregunta = true, quedasteSel = 1))

    @Test fun f58_fiestas_patrias_arriba() {
        OrigamiFechas.fijarParaPrueba("fiestaspatrias", null)
        try { foto("origami_58_fiestas_patrias_arriba", Rol.SUPERIOR) } finally { OrigamiFechas.fijarParaPrueba("auto", null) }
    }
    @Test fun f59_navidad_una() {
        OrigamiFechas.fijarParaPrueba("navidad", null)
        try { foto("origami_59_navidad_una", Rol.UNICA, una) } finally { OrigamiFechas.fijarParaPrueba("auto", null) }
    }
    @Test fun f60_estudio_fechas() {
        OrigamiFechas.fijarParaPrueba("halloween", null)
        try { fotoSec("origami_60_estudio_fechas", Rol.UNICA, una, 4, OrigamiSecVista(est = 1)) } finally { OrigamiFechas.fijarParaPrueba("auto", null) }
    }

    @Test fun f61_configuracion_inicial() = foto("origami_61_config", Rol.UNICA, una.copy(configurado = false))
    @Test fun f62_partida_en_curso_una() = foto("origami_62_partida_una", Rol.UNICA,
        una.copy(sesion = Sesion("gba/1", System.currentTimeMillis() - 1_800_000L, 0, false), extra = una.extra.copy(partidaPausa = System.currentTimeMillis(), partidaSel = 2)))
    @Config(qualifiers = ABAJO)
    @Test fun f63_thor_donde_abajo() = foto("origami_63_donde", Rol.INFERIOR, base().copy(donde = "juego", dondeSel = 1))

    @Test fun f64_thor_tarjeta_perfil() = foto("origami_64_tarjeta", Rol.SUPERIOR, base().copy(extra = base().extra.copy(perfilEn = 0)))
    @Test fun f65_thor_editar_perfil() {
        Diptico.fijarParaPrueba(base())
        Diptico.editarPerfil()
        foto("origami_65_editar_perfil", Rol.SUPERIOR, Diptico.estado.value)
    }
    @Config(qualifiers = ABAJO)
    @Test fun f66_thor_editar_perfil_abajo() {
        Diptico.fijarParaPrueba(base())
        Diptico.editarPerfil()
        foto("origami_66_editar_perfil_abajo", Rol.INFERIOR, Diptico.estado.value)
    }
    @Config(qualifiers = ABAJO)
    @Test fun f67_thor_galeria_personajes() = foto("origami_67_personajes", Rol.INFERIOR, base().copy(panel = Panel.GALERIA, galeria = "personajes"))
    @Test fun f70_reloj() = foto("origami_70_reloj", Rol.UNICA, una.copy(relojGrande = true))

    // ——— Thor 3.0.2: abajo la compañera ———
    @Config(qualifiers = ABAJO)
    @Test fun f71_compania_inicio() = foto("origami_71_compania_inicio", Rol.INFERIOR)
    @Config(qualifiers = ABAJO)
    @Test fun f72_compania_pregunta() {
        Diptico.fijarParaPrueba(base())
        Diptico.mostrarGuiaBotones()
        foto("origami_72_compania_pregunta", Rol.INFERIOR, Diptico.estado.value)
    }
    @Config(qualifiers = ABAJO)
    @Test fun f73_compania_ventana() = foto("origami_73_compania_ventana", Rol.INFERIOR, base().copy(panel = Panel.APPS))
    @Test fun f74_thor_arriba_sistema() = fotoSec("origami_74_thor_arriba_sistema", Rol.SUPERIOR, base(), 5, OrigamiSecVista(sis = 0, sisFila = 1))
    @Test fun f75_thor_arriba_actividad() = fotoSec("origami_75_thor_arriba_actividad", Rol.SUPERIOR, base(), 3, OrigamiSecVista(act = 0))
    @Test fun f76_thor_arriba_coleccion() = fotoSec("origami_76_thor_arriba_coleccion", Rol.SUPERIOR, base(), 2, OrigamiSecVista(c = 1, cDentro = true))
    @Test fun f77_thor_arriba_estudio() = fotoSec("origami_77_thor_arriba_estudio", Rol.SUPERIOR, base(), 4, OrigamiSecVista(est = 1))

    @Test fun f26_intro_una() {
        OrigamiIntro.abrir()
        while (OrigamiIntro.pasoActual() != "emuladores") OrigamiIntro.siguiente()
        foto("origami_26_intro_una", Rol.UNICA, una)
    }

    @Config(qualifiers = ABAJO)
    @Test fun f27_intro_thor_abajo() {
        OrigamiIntro.abrir()
        while (OrigamiIntro.pasoActual() != "ports") OrigamiIntro.siguiente()
        foto("origami_27_intro_abajo", Rol.INFERIOR)
    }

    @Test fun f28_intro_thor_arriba() {
        OrigamiIntro.abrir()
        foto("origami_28_intro_arriba", Rol.SUPERIOR)
    }
}

/** Las pantallas de la AYN Thor para las fotos (arriba 6", abajo 3,92"). */
const val ARRIBA = "w731dp-h411dp-land-420dpi"
const val ABAJO = "w472dp-h411dp-land-420dpi"
