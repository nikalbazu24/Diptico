package cl.nikalbazu.diptico

import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import cl.nikalbazu.diptico.estado.*
import cl.nikalbazu.diptico.ui.*
import cl.nikalbazu.diptico.data.Almacen
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IdentidadDipticoTest {
    @Test fun ochoPaletasSinEliminarTemasAnteriores() {
        val antiguos = setOf("diptico", "aurora", "cartucho", "papel", "oled", "recortes", "acuario", "salon", "constelacion", "r_nieve", "r_lava", "r_bosque", "r_medianoche", "r_oceano", "r_sakura", "r_portatil", "r_fogata")
        val ids = Temas.incluidos.map { it.id }
        assertEquals(antiguos.size + 8, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.containsAll(antiguos))
        assertEquals(Temas.PRINCIPAL, ids[0])
        assertEquals(Temas.CLARO, ids[1])
        assertEquals(Temas.PRINCIPAL, Estado().tema)
        val original = Temas.incluidos.first { it.id == "diptico" }
        assertEquals(0xFF6B8CFFL, original.acento)
        assertEquals(0xFF07080FL, original.fondo)
        assertEquals("Colección", original.nombre)
    }

    @Test fun migracionSoloLaIdentidadAnteriorUnaVez() {
        assertEquals("esmeralda", Temas.recuperarIdentidad("", true, false))
        assertEquals("marfil", Temas.recuperarIdentidad("", false, false))
        assertEquals("esmeralda", Temas.recuperarIdentidad("diptico", true, false))
        assertEquals("marfil", Temas.recuperarIdentidad("diptico", false, false))
        assertEquals("diptico", Temas.recuperarIdentidad("diptico", true, true))
        for (id in listOf("mio", "r_nieve", "com_0123456789abcdef01234567", "fiesta_navidad", "diptico_vidrio")) {
            assertEquals(id, Temas.recuperarIdentidad(id, true, false))
        }
    }

    @Test fun contrasteEnFondoYTarjetasDeCadaIdentidad() {
        for (i in Temas.identidades) {
            val t = i.tema
            for (oscuro in listOf(true, false)) {
                val p = paletaDe(t, oscuro)
                assertEquals(Color(t.fondo), p.fondo)
                assertEquals(Color(i.fondo2), p.fondo2)
                assertEquals(Color(i.superficie), p.superficie)
                for (f in listOf(p.fondo, p.fondo2, p.superficie)) {
                    for (letra in listOf(p.tinta, p.tenue, p.acentoTexto)) {
                        assertTrue("${t.id}: ${contrasteTexto(f, letra)}", contrasteTexto(f, letra) >= 4.5f)
                    }
                }
                val acento = Color(t.acento)
                assertTrue(contrasteTexto(acento, tintaLegibleSobre(acento, Color.White)) >= 4.5f)
            }
        }
    }

    @Test fun catalogoIncluyeTodasYElModoAlternaLaParejaPrincipal() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        Diptico.iniciar(ctx)
        // Robolectric puede conservar el objeto Diptico entre pruebas, pero cambiar el Context.
        // Igual que EditorWidgetsTest, se usa el almacén del contexto de esta prueba.
        val previo = Diptico.almacen
        val estadoPrevio = Diptico.estado.value
        val estiloPrevio = Estilo.tema
        Diptico.almacen = Almacen(ctx)
        try {
            Diptico.fijarParaPrueba(Estado(listo = true, configurado = true, intro = false, tema = Temas.PRINCIPAL, galeria = "temas", galeriaPestana = 0))
            val items = Diptico.itemsGaleria()
            assertTrue(items.map { it.id }.containsAll(Temas.identidades.map { it.tema.id }))
            Diptico.elegirTema(Temas.PRINCIPAL)
            Diptico.alternarTema()
            assertEquals(Temas.CLARO, Diptico.estado.value.tema)
            assertFalse(Diptico.estado.value.oscuro)
            assertEquals(Temas.CLARO, Almacen(ctx).texto("tema"))
            assertFalse(Almacen(ctx).oscuro)
            Diptico.alternarTema()
            assertEquals(Temas.PRINCIPAL, Diptico.estado.value.tema)
            assertTrue(Diptico.estado.value.oscuro)
            Diptico.elegirTema("diptico")
            assertEquals("diptico", Estilo.tema.id)
            assertEquals("diptico", Almacen(ctx).texto("tema"))
            assertTrue(Almacen(ctx).oscuro)
        } finally {
            Diptico.almacen = previo
            Diptico.fijarParaPrueba(estadoPrevio)
            Estilo.tema = estiloPrevio
        }
    }
}
