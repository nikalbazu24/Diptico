package cl.nikalbazu.diptico

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Fangames
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.emu.ErrorMotor
import cl.nikalbazu.diptico.emu.FallaMotor
import cl.nikalbazu.diptico.emu.Lanzador
import cl.nikalbazu.diptico.emu.MotoresFangames
import cl.nikalbazu.diptico.emu.NaviaXP
import cl.nikalbazu.diptico.estado.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * 3.2: widgets con las formas de Rissho (y su migración), plataforma Fangames y proveedor Navia XP.
 * Son pruebas simuladas (Robolectric): no reemplazan probar con Navia XP de verdad en la Thor.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FangamesNaviaWidgetsTest {
    private lateinit var ctx: Context

    @Before fun antes() {
        ctx = ApplicationProvider.getApplicationContext()
        Consolas.cargar(ctx)
        Lanzador.olvidar()
    }

    // ---------- Widgets ----------

    @Test fun widgetsViejosSinFormaSeMigranSinPerderNada() {
        val viejo = """[{"tipo":"reloj","x":1,"y":2,"an":2,"al":1,"visible":true,"pagina":1,"estilo":"vidrio","color":4281545523,"opacidad":0.8,"radio":22,"variante":1,"escala":1.25},
            {"tipo":"bateria","x":0,"y":0,"an":1,"al":1,"radio":6}]"""
        val l = Diptico.leerWidgets(viejo)
        val reloj = l.first { it.tipo == "reloj" }
        assertEquals("redondeada", reloj.forma)
        assertEquals(1, reloj.x); assertEquals(2, reloj.y); assertEquals(1, reloj.pagina)
        assertEquals("vidrio", reloj.estilo); assertEquals(4281545523L, reloj.color); assertEquals(1, reloj.variante)
        assertEquals("recta", l.first { it.tipo == "bateria" }.forma)
    }

    @Test fun laFormaSeGuardaYSeLeeIgual() {
        for (f in FormasWidget.TODAS) {
            val w = Widget("reloj", 0, 0, 2, 1, forma = f)
            assertEquals(f, Diptico.leerWidgets(Diptico.escribirWidgets(listOf(w))).first { it.tipo == "reloj" }.forma)
        }
        // Una forma desconocida (de una versión futura) no rompe: queda Redondeada.
        assertEquals("redondeada", Diptico.leerWidgets("""[{"tipo":"reloj","x":0,"y":0,"an":1,"al":1,"forma":"estrella"}]""").first().forma)
    }

    @Test fun lasFormasConSusNombres() {
        assertEquals(listOf("Redondeada", "Redonda", "Píldora", "Gota", "Hoja", "Recta", "Bisagra"), FormasWidget.NOMBRES)
        assertEquals(8, FormasWidget.COLORES_RISSHO.size)
        assertEquals(listOf("Número", "Anillo", "Barra", "Barras"), Widgets.variantes("tiempo"))
        assertEquals(listOf("Barra", "Anillo", "Número"), Widgets.variantes("bateria"))
    }

    // ---------- Fangames ----------

    @Test fun detectaCarpetasDeFangames() {
        assertTrue(Fangames.esJuego(listOf("Game.ini", "Game.exe")))
        assertTrue(Fangames.esJuego(listOf("Game.rgss3a")))
        assertTrue(Fangames.esJuego(listOf("mkxp.json")))
        assertFalse(Fangames.esJuego(listOf("desktop.ini", "fotos.png")))
    }

    @Test fun avisaFangamesRepetidos() {
        fun j(c: String, t: String) = Juego("rpgmaker/$c", Consolas.RPGMAKER, t, c, Uri.parse("content://x/$c"), c, esCarpeta = true)
        val g = Fangames.duplicados(listOf(j("a", "Pokémon Z v1.2"), j("b", "Pokemon Z"), j("c", "Leyenda del Bosque")))
        assertEquals(1, g.size)
        assertEquals(2, g.first().size)
        assertEquals("fangames", Consolas.porId(Consolas.RPGMAKER)?.nombre?.lowercase())
    }

    // ---------- Navia XP ----------

    @Test fun rutaRealComoLaGuardaNaviaXP() {
        val interna = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AFangames/document/primary%3AFangames%2FJuego")
        assertEquals("/storage/emulated/0/Fangames/Juego", MotoresFangames.rutaPara(interna, "primary:Fangames/Juego"))
        val sd = Uri.parse("content://com.android.externalstorage.documents/tree/1A2B-3C4D%3AJuegos/document/1A2B-3C4D%3AJuegos%2FX")
        assertEquals("/storage/1A2B-3C4D/Juegos/X", MotoresFangames.rutaPara(sd, "1A2B-3C4D:Juegos/X"))
        val descargas = Uri.parse("content://com.android.providers.downloads.documents/tree/msf%3A12/document/msf%3A13")
        assertNull(MotoresFangames.rutaPara(descargas, "msf:13"))
    }

    @Test fun ordenVerificadaDeNaviaXP() {
        val i = NaviaXP.orden("com.naviaxp", "/storage/emulated/0/Fangames/Juego")
        assertEquals(ComponentName("com.naviaxp", "com.hatkid.mkxpz.launcher.LauncherEntryActivity"), i.component)
        assertEquals("/storage/emulated/0/Fangames/Juego", i.getStringExtra("shortcutGamePath"))
        assertTrue(i.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertSame(NaviaXP, MotoresFangames.porRegla("NAVIA-XP"))
        assertTrue(Consolas.reglas["NAVIA-XP"]!!.any { it.startsWith("com.naviaxp/") })
    }

    @Test fun sinNaviaXPDiceQueInstalar() {
        val f = falla { MotoresFangames.preparar(ctx, NaviaXP, "Juego", Uri.parse("file:///storage/emulated/0/F/J"), "", null) }
        assertEquals(ErrorMotor.NO_INSTALADO, f.tipo)
        assertTrue(f.mensaje.contains("NaviaXP-Updates"))
    }

    @Test fun naviaXPSinSuPantallaEsVersionIncompatible() {
        instalarNavia(exportada = false)
        val f = falla { MotoresFangames.preparar(ctx, NaviaXP, "Juego", Uri.parse("file:///storage/emulated/0/F/J"), "", null) }
        assertEquals(ErrorMotor.VERSION_INCOMPATIBLE, f.tipo)
    }

    @Test fun naviaXPInstaladoArmaLaOrden() {
        instalarNavia(exportada = true)
        assertEquals(20L, MotoresFangames.instalado(ctx, NaviaXP)?.versionCode)
        val i = MotoresFangames.preparar(ctx, NaviaXP, "Juego", Uri.parse("file:///storage/emulated/0/F/J/"), "", null)
        assertEquals("/storage/emulated/0/F/J", i.getStringExtra(NaviaXP.EXTRA_RUTA))
    }

    @Test fun carpetaEnDescargasNoSePuedeAbrir() {
        instalarNavia(exportada = true)
        // Un documento que ya no existe se avisa como juego eliminado antes de mirar la ruta.
        val f = falla {
            MotoresFangames.preparar(ctx, NaviaXP, "Juego", Uri.parse("content://com.android.providers.downloads.documents/document/msf%3A13"), "msf:13", null)
        }
        assertTrue(f.tipo == ErrorMotor.JUEGO_ELIMINADO || f.tipo == ErrorMotor.RUTA_INACCESIBLE)
    }

    private fun instalarNavia(exportada: Boolean) {
        val app = ApplicationInfo().apply { packageName = "com.naviaxp"; name = "NaviaXP" }
        val pi = PackageInfo().apply {
            packageName = "com.naviaxp"; versionName = "0.2.5"; longVersionCode = 20; applicationInfo = app
        }
        val spm = shadowOf(ctx.packageManager)
        spm.installPackage(pi)
        spm.addOrUpdateActivity(ActivityInfo().apply {
            packageName = "com.naviaxp"; name = NaviaXP.pantalla; this.exported = exportada; applicationInfo = app
        })
    }

    private fun falla(bloque: () -> Unit): FallaMotor = try {
        bloque(); fail("Debía fallar"); throw IllegalStateException()
    } catch (f: FallaMotor) { f }
}
