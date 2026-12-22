package cl.nikalbazu.diptico

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.nikalbazu.diptico.data.DatosJuego
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.abrirMenuDippo
import cl.nikalbazu.diptico.estado.abrirPerfil
import cl.nikalbazu.diptico.estado.opcionesDippo
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.EstadoExtra
import cl.nikalbazu.diptico.estado.Idioma
import cl.nikalbazu.diptico.estado.Panel
import cl.nikalbazu.diptico.estado.Seccion
import cl.nikalbazu.diptico.estado.Tema
import cl.nikalbazu.diptico.estado.Temas
import cl.nikalbazu.diptico.estado.opcionesTuto
import cl.nikalbazu.diptico.estado.pasoAnterior
import cl.nikalbazu.diptico.estado.pasosTuto
import cl.nikalbazu.diptico.estado.siguientePaso
import cl.nikalbazu.diptico.ui.Estilo
import cl.nikalbazu.diptico.ui.Lienzo
import cl.nikalbazu.diptico.ui.Raiz
import cl.nikalbazu.diptico.ui.Rol
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Fotos del diseño Bisagra (rama de prueba) con el tamaño de las dos pantallas de la Thor. Las portadas son inventadas. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = ARRIBA)
class CapturasBisagra {
    @get:Rule
    val regla = createComposeRule()

    private fun portada(id: String, a: Int, b: Int, ancho: Int, alto: Int): Uri {
        val f = File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "p_${id}_$ancho.png")
        val m = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
        val c = Canvas(m); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, alto.toFloat(), a, b, Shader.TileMode.CLAMP); c.drawRect(0f, 0f, ancho.toFloat(), alto.toFloat(), p); p.shader = null
        p.color = 0x55FFFFFF; c.drawCircle(ancho * .68f, alto * .3f, alto * .16f, p); p.color = 0x66000000
        c.drawPath(android.graphics.Path().apply { moveTo(0f, alto.toFloat()); lineTo(ancho * .3f, alto * .5f); lineTo(ancho * .55f, alto * .8f); lineTo(ancho * .8f, alto * .55f); lineTo(ancho.toFloat(), alto.toFloat()); close() }, p)
        f.outputStream().use { m.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(f)
    }

    private fun juego(id: String, consola: String, titulo: String, a: Long, b: Long, con: Boolean = true) =
        Juego("$consola/$id", consola, titulo, "$titulo.zip", Uri.parse("content://prueba/$consola/$id"), "primary:Juegos/$consola/$id",
            portada = if (con) portada(id, a.toInt(), b.toInt(), 300, 400) else null, arte = if (con) portada(id, a.toInt(), b.toInt(), 960, 540) else null)

    private fun base(): Estado {
        val juegos = listOf(
            juego("1", "snes", "Leyenda del Bosque", 0xFF1E9E5A, 0xFF0A3B4A), juego("7", "snes", "Torre de Cristal", 0xFF4A7BFF, 0xFF1A1440),
            juego("2", "gba", "Cohete Rojo Advance", 0xFFFF5A3C, 0xFF6A1020), juego("3", "psx", "Bahía Neón", 0xFFFF3EA5, 0xFF2B0A5A),
            juego("4", "nds", "Ruta Estelar DS", 0xFF20B8D8, 0xFF0A2A5A), juego("5", "ps2", "Caballero de Papel: la espada y el último invierno", 0xFFFFC23A, 0xFF8A3A10),
            juego("6", "n64", "Pixel Kart 64", 0xFFFFE04A, 0xFF2A8A3A), juego("8", "psp", "Isla Tormenta", 0xFF8A5CF6, 0xFF20103A),
            juego("9", "gba", "Sin Portada", 0, 0, con = false), juego("10", "snes", "Dunas", 0xFFE8A050, 0xFF6A3018),
            juego("11", "psx", "Marea Baja", 0xFF30C0B0, 0xFF083A4A), juego("12", "nds", "Domingo", 0xFFFF9AB0, 0xFF9A3060),
        )
        return Estado(
            listo = true, configurado = true, tieneCarpeta = true, juegos = juegos, juegoSel = "psx/3", modoPantallas = "dos", modoElegido = true, dosDisponibles = true,
            intro = false, mostrarIntro = true, datos = mapOf("psx/3" to DatosJuego(tiempo = 3 * 3600 + 25 * 60, paso = "Buscar la llave del templo del agua", ultimo = System.currentTimeMillis() - 7_200_000L)),
            extra = EstadoExtra(bisagra = true, vistaCarpetasCV = "lomos"),
        )
    }

    private fun foto(nombre: String, e0: Estado, rol: Rol, tema: String = "esmeralda", mi: Int = if (rol == Rol.INFERIOR) 1 else 0) {
        val e = e0.copy(tema = tema, colorUniverso = 0L, temaFestivo = false)
        Diptico.iniciar(ApplicationProvider.getApplicationContext())
        Diptico.fijarParaPrueba(e)
        Estilo.tema = todos().first { it.id == tema }
        Estilo.decoraciones = true; Estilo.efectosCompletos = true; Estilo.decorQuieta = true; Estilo.bisagra = true
        Idioma.fijar(ApplicationProvider.getApplicationContext(), "es")
        regla.mainClock.autoAdvance = false
        regla.setContent { Lienzo(e.oscuro, Modifier.fillMaxSize(), e.tamTexto) { Raiz(e, rol, mi) } }
        // Las portadas se leen fuera del hilo principal: se les da tiempo de verdad.
        repeat(12) { regla.mainClock.advanceTimeBy(160); Thread.sleep(60); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        regla.onRoot().captureRoboImage("capturas/bis_$nombre.png")
    }
    private fun todos(): List<Tema> = Temas.incluidos + Temas.fiestas.map { it.tema } + Temas.exclusivos.map { it.tema }
    private fun temaCon(decor: String) = todos().first { it.decor == decor }.id
    private fun arriba(n: String, tema: String) = foto("a_$n", base(), Rol.SUPERIOR, tema)
    private fun abajo(n: String, tema: String) = foto("b_$n", base(), Rol.INFERIOR, tema)
    private fun consolas() = base().copy(enSistemas = true, vistaConsolas = "carpetas", consolaSel = "psx")

    @Test fun a00() = arriba("esmeralda", "esmeralda")
    @Test fun a01() = foto("a_marfil", base().copy(oscuro = false), Rol.SUPERIOR, "marfil")
    @Test fun a02() = arriba("nieve", temaCon("nieve_viva"))
    @Test fun a03() = arriba("lava", temaCon("lava_viva"))
    @Test fun a04() = arriba("bosque", temaCon("bosque_vivo"))
    @Test fun a05() = arriba("luna", temaCon("luna_viva"))
    @Test fun a06() = arriba("marea", temaCon("marea_viva"))
    @Test fun a07() = arriba("sakura", temaCon("sakura_viva"))
    @Test fun a08() = arriba("portatil", temaCon("lcd_viva"))
    @Test fun a09() = arriba("fogata", temaCon("fogata"))
    @Test fun a10() = arriba("acuario", "acuario")
    @Test fun a11() = arriba("salon", "salon")
    @Test fun a12() = arriba("murcielagos", temaCon("murcielagos"))
    @Test fun a13() = arriba("patrias", temaCon("chupallas"))
    @Test fun a14() = arriba("navidad", "fiesta_navidad")
    @Test fun a15() = arriba("anionuevo", "fiesta_anionuevo")
    @Test fun a16() = arriba("lunar", "fiesta_lunar")
    @Test fun a17() = foto("a_girada", base().let { it.copy(extra = it.extra.copy(cajaGirada = true)) }, Rol.SUPERIOR)
    @Test fun a18() = foto("a_consolas", consolas(), Rol.SUPERIOR)
    @Test fun a19() = foto("a_largo", base().copy(juegoSel = "ps2/5"), Rol.SUPERIOR)
    @Test fun a20() = foto("a_ajustes", base().copy(panel = Panel.MENU, seccion = Seccion.G_ESTILO, enOpciones = true), Rol.SUPERIOR)
    @Test fun a21() = foto("a_widgets", base().copy(inicio = "widgets"), Rol.SUPERIOR)

    private fun config(p: cl.nikalbazu.diptico.estado.PasoTuto, una: Boolean = false) = base().copy(configurado = false, pasoTuto = p, nombre = "Nico", modoElegido = true, modoPantallas = if (una) "una_negra" else "dos")
    private fun intro(n: String, e: Estado, rol: Rol, ms: Float) {
        cl.nikalbazu.diptico.ui.Vivo.pruebaIntro = ms
        try { foto("i_${n}_${ms.toInt()}", e.copy(intro = true, nombre = "Nico"), rol) } finally { cl.nikalbazu.diptico.ui.Vivo.pruebaIntro = null }
    }
    private fun primera() = config(cl.nikalbazu.diptico.estado.PasoTuto.PANTALLAS)
    @Test fun c0a() = foto("c_0a", config(cl.nikalbazu.diptico.estado.PasoTuto.PANTALLAS), Rol.SUPERIOR)
    @Config(qualifiers = ABAJO) @Test fun c0b() = foto("c_0b", config(cl.nikalbazu.diptico.estado.PasoTuto.PANTALLAS), Rol.INFERIOR)
    @Test fun c0u() = foto("c_0u", config(cl.nikalbazu.diptico.estado.PasoTuto.PANTALLAS, una = true), Rol.UNICA)
    @Test fun c1a() = foto("c_1a", config(cl.nikalbazu.diptico.estado.PasoTuto.BIENVENIDA), Rol.SUPERIOR)
    @Config(qualifiers = ABAJO) @Test fun c1b() = foto("c_1b", config(cl.nikalbazu.diptico.estado.PasoTuto.BIENVENIDA), Rol.INFERIOR)
    @Test fun c1u() = foto("c_1u", config(cl.nikalbazu.diptico.estado.PasoTuto.BIENVENIDA, una = true), Rol.UNICA)
    @Test fun c2a() = foto("c_2a", config(cl.nikalbazu.diptico.estado.PasoTuto.CARPETA), Rol.SUPERIOR)
    @Config(qualifiers = ABAJO) @Test fun c2b() = foto("c_2b", config(cl.nikalbazu.diptico.estado.PasoTuto.CARPETA), Rol.INFERIOR)
    @Test fun c2u() = foto("c_2u", config(cl.nikalbazu.diptico.estado.PasoTuto.CARPETA, una = true), Rol.UNICA)
    @Test fun c3a() = foto("c_3a", config(cl.nikalbazu.diptico.estado.PasoTuto.EMULADORES), Rol.SUPERIOR)
    @Config(qualifiers = ABAJO) @Test fun c3b() = foto("c_3b", config(cl.nikalbazu.diptico.estado.PasoTuto.EMULADORES), Rol.INFERIOR)
    @Test fun c3u() = foto("c_3u", config(cl.nikalbazu.diptico.estado.PasoTuto.EMULADORES, una = true), Rol.UNICA)
    @Test fun c4a() = foto("c_4a", config(cl.nikalbazu.diptico.estado.PasoTuto.APARIENCIA), Rol.SUPERIOR)
    @Config(qualifiers = ABAJO) @Test fun c4b() = foto("c_4b", config(cl.nikalbazu.diptico.estado.PasoTuto.APARIENCIA), Rol.INFERIOR)
    @Test fun c4u() = foto("c_4u", config(cl.nikalbazu.diptico.estado.PasoTuto.APARIENCIA, una = true), Rol.UNICA)
    @Test fun c5a() = foto("c_5a", config(cl.nikalbazu.diptico.estado.PasoTuto.LISTO), Rol.SUPERIOR)
    @Config(qualifiers = ABAJO) @Test fun c5b() = foto("c_5b", config(cl.nikalbazu.diptico.estado.PasoTuto.LISTO), Rol.INFERIOR)
    @Test fun c5u() = foto("c_5u", config(cl.nikalbazu.diptico.estado.PasoTuto.LISTO, una = true), Rol.UNICA)
    @Test fun c6() = foto("c_2vacio", config(cl.nikalbazu.diptico.estado.PasoTuto.CARPETA).copy(tieneCarpeta = false, juegos = emptyList()), Rol.SUPERIOR)
    @Test fun c7() = foto("c_4nieve", config(cl.nikalbazu.diptico.estado.PasoTuto.APARIENCIA), Rol.SUPERIOR, temaCon("nieve_viva"))
    @Test fun i400a() = intro("a", primera(), Rol.SUPERIOR, 400f)
    @Config(qualifiers = ABAJO) @Test fun i400b() = intro("b", primera(), Rol.INFERIOR, 400f)
    @Test fun i1000a() = intro("a", primera(), Rol.SUPERIOR, 1000f)
    @Config(qualifiers = ABAJO) @Test fun i1000b() = intro("b", primera(), Rol.INFERIOR, 1000f)
    @Test fun i2600a() = intro("a", primera(), Rol.UNICA, 2600f)
    @Config(qualifiers = ABAJO) @Test fun i2600b() = intro("b", primera(), Rol.INFERIOR, 2600f)
    @Test fun i3500a() = intro("a", primera(), Rol.SUPERIOR, 3500f)
    @Config(qualifiers = ABAJO) @Test fun i3500b() = intro("b", primera(), Rol.INFERIOR, 3500f)
    @Test fun i4090a() = intro("a", primera(), Rol.SUPERIOR, 4090f)
    @Config(qualifiers = ABAJO) @Test fun i4090b() = intro("b", primera(), Rol.INFERIOR, 4090f)
    @Test fun j3500a() = intro("ja", base(), Rol.SUPERIOR, 3500f)
    @Config(qualifiers = ABAJO) @Test fun j3500b() = intro("jb", base(), Rol.INFERIOR, 3500f)
    @Test fun j4090a() = intro("ja", base(), Rol.SUPERIOR, 4090f)
    @Config(qualifiers = ABAJO) @Test fun j4090b() = intro("jb", base(), Rol.INFERIOR, 4090f)
    @Test fun j4400a() = intro("ja", base(), Rol.SUPERIOR, 4400f)
    @Config(qualifiers = ABAJO) @Test fun j4400b() = intro("jb", base(), Rol.INFERIOR, 4400f)
    @Config(qualifiers = ABAJO) @Test fun k1() = intro("kb", consolas(), Rol.INFERIOR, 4090f)
    @Test fun k2() = intro("u", config(cl.nikalbazu.diptico.estado.PasoTuto.BIENVENIDA, una = true), Rol.UNICA, 2600f)
    @Test fun k3() = intro("u", config(cl.nikalbazu.diptico.estado.PasoTuto.BIENVENIDA, una = true), Rol.UNICA, 3700f)
    @Test fun k4() = intro("w", base().copy(inicio = "widgets"), Rol.SUPERIOR, 3700f)
    @Config(qualifiers = ABAJO) @Test fun k5() = intro("wb", base().copy(inicio = "widgets"), Rol.INFERIOR, 2600f)
    /** Recorre la configuración entera con los botones: ningún paso se cae ni se salta. */
    @Test fun recorrerConfig() {
        foto("c_recorrida", primera(), Rol.SUPERIOR)
        val vistos = mutableListOf(Diptico.estado.value.pasoTuto)
        repeat(5) { regla.runOnUiThread { Diptico.siguientePaso() }; regla.mainClock.advanceTimeBy(600); vistos += Diptico.estado.value.pasoTuto }
        org.junit.Assert.assertEquals(Diptico.pasosTuto(), vistos)
        org.junit.Assert.assertEquals(2, Diptico.opcionesTuto().size)
        repeat(5) { regla.runOnUiThread { Diptico.pasoAnterior() }; regla.mainClock.advanceTimeBy(600) }
        org.junit.Assert.assertEquals(cl.nikalbazu.diptico.estado.PasoTuto.PANTALLAS, Diptico.estado.value.pasoTuto)
    }

    @Config(qualifiers = ABAJO) @Test fun b00() = abajo("esmeralda", "esmeralda")
    @Config(qualifiers = ABAJO) @Test fun b01() = foto("b_marfil", base().copy(oscuro = false), Rol.INFERIOR, "marfil")
    @Config(qualifiers = ABAJO) @Test fun b02() = abajo("nieve", temaCon("nieve_viva"))
    @Config(qualifiers = ABAJO) @Test fun b03() = abajo("lava", temaCon("lava_viva"))
    @Config(qualifiers = ABAJO) @Test fun b04() = abajo("bosque", temaCon("bosque_vivo"))
    @Config(qualifiers = ABAJO) @Test fun b05() = abajo("luna", temaCon("luna_viva"))
    @Config(qualifiers = ABAJO) @Test fun b06() = abajo("marea", temaCon("marea_viva"))
    @Config(qualifiers = ABAJO) @Test fun b07() = abajo("sakura", temaCon("sakura_viva"))
    @Config(qualifiers = ABAJO) @Test fun b08() = abajo("portatil", temaCon("lcd_viva"))
    @Config(qualifiers = ABAJO) @Test fun b10() = abajo("acuario", "acuario")
    @Config(qualifiers = ABAJO) @Test fun b11() = abajo("salon", "salon")
    @Config(qualifiers = ABAJO) @Test fun b12() = abajo("murcielagos", temaCon("murcielagos"))
    @Config(qualifiers = ABAJO) @Test fun b13() = abajo("patrias", temaCon("chupallas"))
    @Config(qualifiers = ABAJO) @Test fun b14() = abajo("navidad", "fiesta_navidad")
    @Config(qualifiers = ABAJO) @Test fun b15() = abajo("anionuevo", "fiesta_anionuevo")
    @Config(qualifiers = ABAJO) @Test fun b16() = abajo("lunar", "fiesta_lunar")
    @Config(qualifiers = ABAJO) @Test fun b17() = foto("b_girada", base().let { it.copy(extra = it.extra.copy(cajaGirada = true)) }, Rol.INFERIOR)
    @Config(qualifiers = ABAJO) @Test fun b18() = foto("b_consolas", consolas(), Rol.INFERIOR)
    @Config(qualifiers = ABAJO) @Test fun b19() = foto("b_consolas_grandes", consolas().let { it.copy(extra = it.extra.copy(vistaCarpetasCV = "grande")) }, Rol.INFERIOR)
    @Config(qualifiers = ABAJO) @Test fun b20() = foto("b_cuadricula", base().copy(vista = "cuadricula").let { it.copy(extra = it.extra.copy(vistaColeccion = "cuadricula")) }, Rol.INFERIOR)
    @Config(qualifiers = ABAJO) @Test fun b21() = foto("b_lista", base().copy(vista = "lista").let { it.copy(extra = it.extra.copy(vistaColeccion = "lista")) }, Rol.INFERIOR)
    @Config(qualifiers = ABAJO) @Test fun b22() = foto("b_ajustes", base().copy(panel = Panel.MENU, seccion = Seccion.G_ESTILO, enOpciones = true), Rol.INFERIOR)
    @Config(qualifiers = ABAJO) @Test fun b23() = foto("b_ultimo", base().copy(juegoSel = "nds/12"), Rol.INFERIOR)

    // ———————————————— una sola pantalla (Odin 2 Portal) ————————————————
    private fun una() = base().copy(modoPantallas = "una_negra", dosDisponibles = false)
    private fun consolasUna(vista: String = "lomos") = una().copy(enSistemas = true, vistaConsolas = "carpetas", consolaSel = "psx").let { it.copy(extra = it.extra.copy(vistaCarpetasCV = vista)) }
    private fun u(n: String, e: Estado = una(), tema: String = "esmeralda") = foto("u_$n", e, Rol.UNICA, tema)
    private fun x(e: Estado, f: (EstadoExtra) -> EstadoExtra) = e.copy(extra = f(e.extra))

    @Test fun u00() = u("juegos")
    @Test fun u01() = u("marfil", una().copy(oscuro = false), "marfil")
    @Test fun u02() = u("largo", una().copy(juegoSel = "ps2/5"))
    @Test fun u03() = u("sin_portada", una().copy(juegoSel = "gba/9"))
    @Test fun u04() = u("cuadricula", x(una().copy(vista = "cuadricula")) { it.copy(vistaColeccion = "cuadricula") })
    @Test fun u05() = u("lista", x(una().copy(vista = "lista")) { it.copy(vistaColeccion = "lista") })
    @Test fun u06() = u("ficha", x(una()) { it.copy(cajaGirada = true) })
    @Test fun u07() = u("letra_grande", una().copy(tamTexto = 1.3f, juegoSel = "ps2/5"))
    @Test fun u08() = u("vacia", una().copy(juegos = emptyList(), juegoSel = null))
    @Test fun u10() = u("consolas", consolasUna())
    @Test fun u11() = u("c_grande", consolasUna("grande"))
    @Test fun u12() = u("c_icono", consolasUna("icono"))
    @Test fun u13() = u("c_diptico", consolasUna("diptico"))
    @Test fun u14() = u("c_repisa", consolasUna("repisa"))
    @Test fun u15() = u("c_carpeta", consolasUna("carpeta"))
    @Test fun u20() = u("nieve", tema = temaCon("nieve_viva"))
    @Test fun u21() = u("navidad", tema = "fiesta_navidad")
    @Test fun u22() = u("marea", tema = temaCon("marea_viva"))
    @Test fun u23() = u("lunar", tema = "fiesta_lunar")
    @Test fun u24() = u("bosque", tema = temaCon("bosque_vivo"))
    @Test fun u25() = u("portatil", tema = temaCon("lcd_viva"))
    @Test fun u26() = u("salon", tema = "salon")
    @Test fun u27() = u("lava", tema = temaCon("lava_viva"))
    @Test fun u28() = u("fogata", tema = temaCon("fogata"))
    @Test fun u29() = u("anionuevo", tema = "fiesta_anionuevo")
    @Test fun u30() = u("perfil", x(una()) { it.copy(perfilEn = 0) })
    @Test fun u31() = u("logros", x(una()) { it.copy(perfilEn = 0, perfilSec = 1, perfilSel = 1) })
    @Test fun u32() = u("retro", x(una()) { it.copy(perfilEn = 0, perfilSec = 2) })
    @Test fun u33() = u("premios", x(una()) { it.copy(perfilEn = 0, perfilSec = 3, perfilSel = 2) })
    @Test fun u40() = u("ajustes", una().copy(panel = Panel.MENU, seccion = Seccion.G_ESTILO, enOpciones = true, indice = 1))
    @Test fun u41() = u("ajustes_final", una().copy(panel = Panel.MENU, seccion = Seccion.G_SISTEMA, enOpciones = false))
    @Test fun u42() = u("opciones", una().copy(panel = Panel.RAPIDO, indice = 1))
    @Test fun u43() = u("personalizar", consolasUna().copy(panel = Panel.EDITAR_CONSOLA, consolaEditando = "psx"))
    @Test fun u44() = u("temas", una().copy(panel = Panel.GALERIA, galeria = "temas", indice = 3))
    @Test fun u45() = u("teclado", una().copy(panel = Panel.CLAVE, textoPara = "buscar_juego", borrador = "leyenda", tecladoPropio = true))
    @Test fun u46() = u("dippo", x(una()) { it.copy(menuDippo = 2) })
    @Test fun u47() = u("dippo_consola", x(consolasUna()) { it.copy(menuDippo = 0) })
    @Test fun u48() = u("widgets", una().copy(inicio = "widgets"))
    @Test fun u50() = intro("us", una(), Rol.UNICA, 3500f)
    @Test fun u51() = intro("us", una(), Rol.UNICA, 4090f)
    @Test fun u52() = intro("uc", consolasUna(), Rol.UNICA, 3700f)
    @Test @Config(qualifiers = "w914dp-h411dp-land-420dpi") fun u60() = u("telefono")
    @Test @Config(qualifiers = "w914dp-h411dp-land-420dpi") fun u61() = u("telefono_ajustes", una().copy(panel = Panel.MENU, seccion = Seccion.G_ESTILO, enOpciones = true))
    @Test @Config(qualifiers = "w914dp-h411dp-land-420dpi") fun u62() = u("telefono_perfil", x(una()) { it.copy(perfilEn = 0) })
    // Las mismas ventanas, con las dos pantallas de la Thor.
    @Test fun t00() = foto("t_perfil", x(base()) { it.copy(perfilEn = 0) }, Rol.SUPERIOR)
    @Test fun t01() = foto("t_personalizar", consolas().copy(panel = Panel.EDITAR_CONSOLA, consolaEditando = "psx"), Rol.SUPERIOR)
    @Config(qualifiers = ABAJO) @Test fun t02() = foto("t_opciones", base().copy(panel = Panel.RAPIDO, indice = 1), Rol.INFERIOR)
    @Config(qualifiers = ABAJO) @Test fun t03() = foto("t_dippo", x(base()) { it.copy(menuDippo = 2) }, Rol.INFERIOR)
    @Config(qualifiers = ABAJO) @Test fun t04() = foto("t_temas", base().copy(panel = Panel.GALERIA, galeria = "temas", indice = 3), Rol.INFERIOR)

    private fun boton(code: Int, veces: Int = 1) = repeat(veces) {
        regla.runOnUiThread {
            val t = android.os.SystemClock.uptimeMillis()
            cl.nikalbazu.diptico.estado.Teclas.manejar(android.view.KeyEvent(t, t, android.view.KeyEvent.ACTION_DOWN, code, 0))
            cl.nikalbazu.diptico.estado.Teclas.manejar(android.view.KeyEvent(t, t, android.view.KeyEvent.ACTION_UP, code, 0))
        }
        regla.mainClock.advanceTimeBy(120)
    }

    /** Con el mando, en una pantalla: perfil por secciones, menú de DIPPO, ajustes por lomos y opciones del juego. */
    @Test fun recorrerConMando() {
        u("recorrida")
        val k = android.view.KeyEvent.KEYCODE_BUTTON_A
        fun ex() = Diptico.estado.value.extra
        regla.runOnUiThread { Diptico.abrirMenuDippo() }
        org.junit.Assert.assertEquals(0, ex().menuDippo)
        val n = Diptico.opcionesDippo(Diptico.estado.value).size
        boton(android.view.KeyEvent.KEYCODE_DPAD_DOWN, n)
        org.junit.Assert.assertEquals(n, ex().menuDippo)
        boton(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
        org.junit.Assert.assertEquals(n + 1, ex().menuDippo)
        val voz = ex().dippoVoz
        boton(k)
        org.junit.Assert.assertEquals(!voz, ex().dippoVoz)
        boton(android.view.KeyEvent.KEYCODE_BUTTON_B)
        org.junit.Assert.assertEquals(-1, ex().menuDippo)
        regla.runOnUiThread { Diptico.abrirPerfil(0) }
        boton(android.view.KeyEvent.KEYCODE_BUTTON_R1)
        boton(android.view.KeyEvent.KEYCODE_DPAD_DOWN, 3)
        org.junit.Assert.assertEquals(1, ex().perfilSec); org.junit.Assert.assertEquals(3, ex().perfilSel)
        boton(android.view.KeyEvent.KEYCODE_BUTTON_L1, 2)
        org.junit.Assert.assertEquals(3, ex().perfilSec)
        boton(android.view.KeyEvent.KEYCODE_BUTTON_B)
        org.junit.Assert.assertEquals(0, ex().perfilSec)
        boton(android.view.KeyEvent.KEYCODE_BUTTON_B)
        org.junit.Assert.assertEquals(-1, ex().perfilEn)
        boton(android.view.KeyEvent.KEYCODE_BUTTON_Y)
        org.junit.Assert.assertEquals(Panel.RAPIDO, Diptico.estado.value.panel)
        boton(android.view.KeyEvent.KEYCODE_DPAD_DOWN, 2)
        org.junit.Assert.assertEquals(2, Diptico.estado.value.indice)
        boton(android.view.KeyEvent.KEYCODE_BUTTON_B)
        boton(android.view.KeyEvent.KEYCODE_BUTTON_START)
        org.junit.Assert.assertEquals(Panel.MENU, Diptico.estado.value.panel)
        val s = Diptico.estado.value.seccion
        boton(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
        org.junit.Assert.assertNotEquals(s, Diptico.estado.value.seccion)
        boton(android.view.KeyEvent.KEYCODE_DPAD_DOWN)
        org.junit.Assert.assertTrue(Diptico.estado.value.enOpciones)
    }
}
