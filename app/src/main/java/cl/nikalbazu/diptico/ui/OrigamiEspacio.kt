package cl.nikalbazu.diptico.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate

/*
 * ORIGAMI · «Tu espacio»: el segundo pliego del Inicio (pedido de Nicolás: no todo es llegar y jugar).
 * Actividad de la semana, colecciones, el más jugado del mes, la biblioteca por consola y los que nunca abriste.
 * Todo sale de datos reales (historial de partidas de Tu año, tiempo jugado y colecciones); sin datos, lo dice.
 */

private class DatosEspacio(
    val dias: List<Pair<LocalDate, Long>>,
    val anterior: Long,
    val mas: Pair<Juego, Long>?,
    val colecciones: List<Triple<String, Int, List<Juego>>>,
    val consolas: List<Pair<String, Int>>,
    val total: Int,
    val nConsolas: Int,
    val sinJugar: Int,
)

private fun calcular(e: Estado): DatosEspacio {
    val catorce = TuAno.ultimosDias(14)
    val dias = catorce.takeLast(7)
    val anterior = catorce.take(7).sumOf { it.second }
    val visibles = e.juegos.filter { e.datos[it.clave]?.oculto != true }
    val favoritos = visibles.filter { e.datos[it.clave]?.favorito == true }
    val propias = e.colecciones.values.map { c -> Triple(c.nombre, c.juegos.size, c.juegos.mapNotNull { e.juegosPorClave[it] }.take(3)) }
    val colecciones = ((if (favoritos.isNotEmpty()) listOf(Triple("Favoritos", favoritos.size, favoritos.take(3))) else emptyList()) + propias).take(4)
    val porConsola = visibles.groupBy { it.consolaId }.map { (id, l) -> (Consolas.porId(id)?.nombre ?: id) to l.size }.sortedByDescending { it.second }
    val consolas = if (porConsola.size <= 6) porConsola else porConsola.take(5) + ("Otras" to porConsola.drop(5).sumOf { it.second })
    return DatosEspacio(dias, anterior, Origami.masJugado(e), colecciones, consolas, visibles.size, porConsola.size,
        visibles.count { (e.datos[it.clave]?.tiempo ?: 0L) == 0L })
}

private fun horasMin(s: Long): String {
    val h = s / 3600; val m = (s % 3600) / 60
    return when { h > 0 && m > 0 -> "$h h $m min"; h > 0 -> "$h h"; else -> "$m min" }
}

private fun letraDia(d: LocalDate) = when (d.dayOfWeek) {
    DayOfWeek.MONDAY -> "L"; DayOfWeek.TUESDAY -> "M"; DayOfWeek.WEDNESDAY -> "M"; DayOfWeek.THURSDAY -> "J"
    DayOfWeek.FRIDAY -> "V"; DayOfWeek.SATURDAY -> "S"; else -> "D"
}

private val formaCarbon = GenericShape { s, _ ->
    moveTo(0f, s.height * .012f); lineTo(s.width * .994f, 0f); lineTo(s.width, s.height * .986f); lineTo(s.width * .006f, s.height); close()
}
private val formaCarpeta = GenericShape { s, _ ->
    moveTo(0f, 4f); lineTo(s.width * .64f, 0f); lineTo(s.width * .68f, 10f); lineTo(s.width, 8f); lineTo(s.width * .994f, s.height); lineTo(s.width * .004f, s.height * .97f); close()
}

@Composable
fun EspacioOrigami(e: Estado, v: OrigamiVista, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val d by produceState<DatosEspacio?>(null, e.datos, e.juegos, e.colecciones) { value = withContext(Dispatchers.IO) { runCatching { calcular(e) }.getOrNull() } }
    Box(modifier.size(esc.d(1540), esc.d(860))) {
        Column {
            RotuloOrigami("Tu espacio")
            // Mismo título que las otras pestañas (Universos, Colecciones…): cursiva en mayúsculas con su sombra.
            OTItalica("TU SEMANA EN ORIGAMI", 56f, sombra = Color(0x66000000), modifier = Modifier.padding(top = esc.d(10)))
        }
        val datos = d ?: return@Box
        val foco = { i: Int -> v.espacio && v.zona == "espacio" && v.indice == i }
        // 0 · Actividad
        Bloque(0, foco(0), Modifier.offset(esc.d(0), esc.d(150)).size(esc.d(560), esc.d(400)), fondo = OrigamiColor.carbon, forma = formaCarbon) {
            val total = datos.dias.sumOf { it.second }
            val max = datos.dias.maxOf { it.second }.coerceAtLeast(1L)
            Column(Modifier.padding(horizontal = esc.d(38), vertical = esc.d(34))) {
                Etiqueta("Actividad")
                OT(horasMin(total), 78f, peso = FontWeight.Bold, espaciado = -2f, traducir = false, modifier = Modifier.padding(top = esc.d(14)))
                val diff = total - datos.anterior
                OT(when {
                    total == 0L -> "todavía no juegas esta semana"
                    datos.anterior == 0L -> "jugadas esta semana"
                    diff >= 0 -> "jugadas esta semana · ${horasMin(diff)} más que la anterior"
                    else -> "jugadas esta semana · ${horasMin(-diff)} menos que la anterior"
                }, 19f, color = OrigamiColor.tenue, fam = "texto", peso = FontWeight.Medium, lineas = 2, modifier = Modifier.padding(top = esc.d(8)))
                Row(Modifier.padding(top = esc.d(30)).fillMaxWidth().height(esc.d(150)), horizontalArrangement = Arrangement.spacedBy(esc.d(16)), verticalAlignment = Alignment.Bottom) {
                    datos.dias.forEachIndexed { i, (dia, s) ->
                        val hoy = i == datos.dias.size - 1
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height(esc.d(6f + s.toFloat() / max * 112f)).clip(formaBarra)
                                .background(if (hoy) OrigamiColor.naranja else OrigamiColor.crema))
                            OT(letraDia(dia), 14f, color = if (hoy) OrigamiColor.naranja else OrigamiColor.piedra, fam = "mono", traducir = false,
                                modifier = Modifier.padding(top = esc.d(10)))
                        }
                    }
                }
            }
        }
        // 1 · Colecciones
        Bloque(1, foco(1), Modifier.offset(esc.d(600), esc.d(140)).size(esc.d(530), esc.d(420))) {
            Etiqueta("Colecciones", Modifier.padding(start = esc.d(4), top = esc.d(12)))
            if (datos.colecciones.isEmpty()) OT("Aún no tienes colecciones. Agrega juegos a una desde el botón ··· o la ficha.", 21f,
                color = OrigamiColor.tenue, fam = "texto", lineas = 3, modifier = Modifier.offset(esc.d(4), esc.d(60)).width(esc.d(480)))
            val colores = listOf(OrigamiColor.porcelana to OrigamiColor.tinta, OrigamiColor.naranja to Color(0xFF1A0F08),
                OrigamiColor.petroleo to OrigamiColor.porcelana, OrigamiColor.papel to OrigamiColor.tinta)
            datos.colecciones.forEachIndexed { k, (nombre, n, juegos) ->
                val (fondo, tinta) = colores[k % colores.size]
                Row(
                    Modifier.offset(y = esc.d(44f + k * 90f)).size(esc.d(520), esc.d(100))
                        .graphicsLayer { shadowElevation = 8f * esc.factor * density; shape = formaCarpeta; clip = true }
                        .drawWithCache { onDrawBehind { drawRect(fondo); drawRect(pincelPapel(), alpha = .5f, blendMode = BlendMode.Multiply) } }
                        .padding(horizontal = esc.d(26)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        OT(nombre, 25f, color = tinta, peso = FontWeight.SemiBold, traducir = false)
                        OT("$n JUEGOS", 13f, color = tinta.copy(alpha = .7f), fam = "mono", espaciado = 1.6f, traducir = false, modifier = Modifier.padding(top = esc.d(4)))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(esc.d(6))) { juegos.forEach { Miniatura(it) } }
                }
            }
        }
        // 2 · Más jugado del mes
        Bloque(2, foco(2), Modifier.offset(esc.d(1170), esc.d(130)).size(esc.d(370), esc.d(440))) {
            Etiqueta("Más jugado del mes", Modifier.padding(start = esc.d(4), top = esc.d(12)))
            val mas = datos.mas
            if (mas == null) OT("Cuando juegues, aquí aparece tu favorito del mes.", 21f, color = OrigamiColor.tenue, fam = "texto", lineas = 3,
                modifier = Modifier.offset(esc.d(4), esc.d(60)).width(esc.d(340)))
            else {
                Box(Modifier.offset(esc.d(20), esc.d(56)).size(esc.d(300), esc.d(230))
                    .graphicsLayer { rotationZ = 3f; shadowElevation = 24f * esc.factor * density; shape = RoundedCornerShape(8f * esc.factor * density); clip = true }
                    .background(OrigamiColor.porcelana).padding(esc.d(6))) {
                    CaratulaOrigami(mas.first, Modifier.fillMaxSize().clip(RoundedCornerShape(esc.d(5))))
                }
                Column(Modifier.offset(esc.d(4), esc.d(322))) {
                    OT(mas.first.titulo, 32f, peso = FontWeight.Bold, lineas = 2, interlineado = 34f, traducir = false)
                    OT("${horasMin(mas.second)} · últimos 30 días", 17f, color = OrigamiColor.tenue, fam = "mono", traducir = false, modifier = Modifier.padding(top = esc.d(8)))
                }
            }
        }
        // 3 · Biblioteca
        Bloque(3, foco(3), Modifier.offset(esc.d(0), esc.d(600)).size(esc.d(880), esc.d(260)), fondo = OrigamiColor.carbon, forma = formaCarbon) {
            Column(Modifier.padding(horizontal = esc.d(38), vertical = esc.d(30))) {
                Etiqueta("Tu biblioteca")
                Row(Modifier.padding(top = esc.d(12)), verticalAlignment = Alignment.Bottom) {
                    OT("${datos.total} juegos ", 44f, peso = FontWeight.Bold, espaciado = -1f, traducir = false)
                    OT("en ${datos.nConsolas} consolas", 44f, color = OrigamiColor.piedra, peso = FontWeight.Medium, espaciado = -1f, traducir = false)
                }
                val max = datos.consolas.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                Column(Modifier.padding(top = esc.d(22)), verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
                    datos.consolas.chunked(2).forEachIndexed { fila, par ->
                        Row(horizontalArrangement = Arrangement.spacedBy(esc.d(40))) {
                            par.forEachIndexed { col, (nombre, n) ->
                                Row(Modifier.width(esc.d(382)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                                    OT(nombre, 15f, color = OrigamiColor.tenue, fam = "mono", traducir = false, modifier = Modifier.width(esc.d(110)))
                                    Box(Modifier.weight(1f).height(esc.d(14))) {
                                        Box(Modifier.fillMaxHeight().fillMaxWidth(n.toFloat() / max).clip(formaBarraH)
                                            .background(if (fila == 0 && col == 0) OrigamiColor.naranja else OrigamiColor.crema))
                                    }
                                    OT("$n", 15f, color = OrigamiColor.tenue, fam = "mono", traducir = false, modifier = Modifier.width(esc.d(46)))
                                }
                            }
                        }
                    }
                }
            }
        }
        // 4 · Pendientes
        Bloque(4, foco(4), Modifier.offset(esc.d(920), esc.d(610)).size(esc.d(620), esc.d(240)), fondo = OrigamiColor.porcelana, forma = formaHoja(.02f), papel = true) {
            Column(Modifier.padding(horizontal = esc.d(38), vertical = esc.d(30))) {
                Etiqueta("Pendientes", color = Color(0xFF7B6F62))
                OT(if (datos.sinJugar == 1) "1 juego que nunca\nhas abierto" else "${datos.sinJugar} juegos que nunca\nhas abierto", 40f, color = OrigamiColor.tinta,
                    peso = FontWeight.Bold, lineas = 2, interlineado = 42f, espaciado = -.8f, traducir = false, modifier = Modifier.padding(top = esc.d(12)))
                if (datos.sinJugar > 0) Box(Modifier.padding(top = esc.d(22)).height(esc.d(54)).clip(CircleShape).background(OrigamiColor.naranja)
                    .clickable { Origami.recomendar() }.padding(horizontal = esc.d(30)), contentAlignment = Alignment.Center) {
                    OT("Que DIPPO elija uno", 22f, color = Color(0xFF1A0F08), peso = FontWeight.Bold)
                }
            }
        }
    }
}

private val formaBarra = GenericShape { s, _ -> moveTo(0f, minOf(6f, s.height)); lineTo(s.width, 0f); lineTo(s.width, s.height); lineTo(0f, s.height); close() }
private val formaBarraH = GenericShape { s, _ -> moveTo(0f, 2f); lineTo(s.width, 0f); lineTo(s.width * .99f, s.height); lineTo(0f, s.height); close() }

@Composable
private fun Etiqueta(texto: String, modifier: Modifier = Modifier, color: Color = Color(0xFFBDB3A5)) =
    OT(texto.uppercase(), 15f, modifier, color = color, fam = "mono", peso = FontWeight.Medium, espaciado = 3.6f)

/** Un bloque de Tu espacio: se levanta con el foco y marca su esquina en naranja. */
@Composable
private fun Bloque(
    i: Int, foco: Boolean, modifier: Modifier, fondo: Color? = null, forma: androidx.compose.ui.graphics.Shape? = null, papel: Boolean = false,
    contenido: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val esc = LocalEscala.current
    val sube by animateFloatAsState(if (foco) 1f else 0f, tween(duracionMovimiento(220)), label = "bloque")
    Box(
        modifier.graphicsLayer { translationY = -sube * 8f * esc.factor * density }
            .clickable {
                Origami.cambiar { it.copy(zona = "espacio", indice = i) }
                Origami.usarBloque(i, Origami.masJugado(Diptico.estado.value)?.first?.clave)
            },
    ) {
        if (fondo != null) Box(Modifier.matchParentSize()
            .graphicsLayer { shadowElevation = 16f * esc.factor * density; shape = forma ?: formaCarbon; clip = true }
            .drawWithCache { onDrawBehind { drawRect(fondo); if (papel) drawRect(pincelPapel(), alpha = .5f, blendMode = BlendMode.Multiply) } })
        contenido()
        if (foco) Box(Modifier.align(Alignment.TopEnd).size(esc.d(38)).drawWithCache {
            val t = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height); close() }
            onDrawBehind { drawPath(t, OrigamiColor.naranja) }
        })
    }
}

/** Una carátula chiquita (colecciones). Sin portada, el color de su consola. */
@Composable
private fun Miniatura(j: Juego) {
    val esc = LocalEscala.current
    val img = rememberImagen(j.portada, 96)
    Box(Modifier.size(esc.d(42)).clip(RoundedCornerShape(esc.d(5))).background(Consolas.porId(j.consolaId)?.color ?: OrigamiColor.petroleo)) {
        if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}
