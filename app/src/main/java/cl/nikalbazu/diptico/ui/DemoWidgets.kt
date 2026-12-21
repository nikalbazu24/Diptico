package cl.nikalbazu.diptico.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import cl.nikalbazu.diptico.estado.FormasWidget
import kotlinx.coroutines.delay

/**
 * Demostración animada del tour de la 3.2: widgets de muestra (no son los tuyos) que pasan por las seis
 * geometrías de Rissho o por los estilos nuevos. El que está «enfocado» lleva el aro por dentro, como en el inicio.
 */
@Composable
fun DemoWidgets(tipo: String, ancho: Dp, alto: Dp) {
    val esc = LocalEscala.current
    val p = LocalPaleta.current
    var paso by remember { mutableIntStateOf(0) }
    LaunchedEffect(tipo) { while (true) { delay(1400); paso++ } }
    val colores = FormasWidget.COLORES_RISSHO.map { Color(it) }
    Column(Modifier.size(ancho, alto), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
        for (fila in 0 until 2) Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
            for (col in 0 until 3) {
                val i = fila * 3 + col
                val forma = if (tipo == "formas") FormasWidget.TODAS[(i + paso) % FormasWidget.TODAS.size] else FormasWidget.TODAS[i]
                val enfocado = paso % 6 == i
                val fondo = if (tipo == "formas") colores[i % colores.size] else p.superficie
                val tinta = if (fondo.luminanciaAprox() > 0.6f) Color(0xFF151A17) else Color.White
                val shape = FormaWidget(forma)
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(shape).background(fondo)
                        .then(if (enfocado) Modifier.anilloInterior(shape, esc.d(2.5f), if (tipo == "formas") Color.White else Uva) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    if (tipo == "formas") Texto(FormasWidget.NOMBRES[FormasWidget.TODAS.indexOf(forma)], 10.5f, color = tinta, lineas = 1)
                    else MuestraEstilo(i, paso, if (p.fondo.luminanciaAprox() < 0.4f) Color.White else p.tinta, Uva, p.linea)
                }
            }
        }
    }
}

/** Una muestra de los estilos nuevos: Número, Anillo, Barra y Barras de Tiempo jugado; batería en Número. */
@Composable
private fun MuestraEstilo(i: Int, paso: Int, tinta: Color, acento: Color, riel: Color) {
    val esc = LocalEscala.current
    val pct by animateFloatAsState(0.35f + 0.55f * ((paso + i) % 4) / 3f, tween(700), label = "demo")
    when (i) {
        0 -> Texto("34 h", 15f, color = tinta, lineas = 1, traducir = false)
        1 -> Canvas(Modifier.fillMaxHeight(0.7f).padding(esc.d(2)).size(esc.d(40))) {
            val g = size.minDimension * 0.14f
            val st = Stroke(g, cap = StrokeCap.Round)
            val o = Offset(g / 2, g / 2)
            val t = androidx.compose.ui.geometry.Size(size.minDimension - g, size.minDimension - g)
            drawArc(riel, 0f, 360f, false, o, t, style = st)
            drawArc(acento, -90f, 360f * pct, false, o, t, style = st)
        }
        2 -> Box(Modifier.fillMaxWidth(0.72f).size(esc.d(6), esc.d(7)).clip(RoundedCornerShape(50)).background(riel)) {
            Box(Modifier.fillMaxWidth(pct).fillMaxHeight().clip(RoundedCornerShape(50)).background(acento))
        }
        3 -> Row(Modifier.fillMaxWidth(0.72f).fillMaxHeight(0.55f), horizontalArrangement = Arrangement.spacedBy(esc.d(2)), verticalAlignment = Alignment.Bottom) {
            listOf(0.4f, 0.7f, 0.3f, 0.9f, 0.6f, 1f, 0.5f).forEachIndexed { k, v ->
                Box(Modifier.weight(1f).fillMaxHeight(if (k == (paso % 7)) v else v * 0.8f).clip(RoundedCornerShape(esc.d(2))).background(if (k == paso % 7) acento else riel))
            }
        }
        4 -> Texto("82%", 15f, color = tinta, lineas = 1, traducir = false)
        else -> Texto("21:58", 14f, color = tinta, lineas = 1, traducir = false)
    }
}

private fun Color.luminanciaAprox(): Float = 0.299f * red + 0.587f * green + 0.114f * blue
