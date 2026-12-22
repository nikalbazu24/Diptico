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
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.EstadoExtra
import cl.nikalbazu.diptico.estado.Idioma
import cl.nikalbazu.diptico.estado.Panel
import cl.nikalbazu.diptico.estado.Seccion
import cl.nikalbazu.diptico.estado.Tema
import cl.nikalbazu.diptico.estado.Temas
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

    private fun config(p: cl.nikalbazu.diptico.estado.PasoTuto) = base().copy(configurado = false, pasoTuto = p, modoElegido = false, modoPantallas = "una_negra")
    @Test fun c00() = foto("c_intro", base().copy(intro = true), Rol.SUPERIOR)
    @Test fun c01() = foto("c_bienvenida", config(cl.nikalbazu.diptico.estado.PasoTuto.BIENVENIDA), Rol.UNICA)
    @Test fun c02() = foto("c_carpeta", config(cl.nikalbazu.diptico.estado.PasoTuto.CARPETA).copy(tieneCarpeta = false, juegos = emptyList()), Rol.UNICA)
    @Test fun c03() = foto("c_emuladores", config(cl.nikalbazu.diptico.estado.PasoTuto.EMULADORES), Rol.UNICA)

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
}
