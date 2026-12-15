package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import cl.nikalbazu.diptico.emu.App
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.Teclas

/**
 * El ícono original de una app, sin cambiarle nada, puesto sobre una tarjeta con la forma y los colores de Díptico
 * (esquinas del tema, o escalonadas en Mundo de bloques), para que combine con el resto de la interfaz.
 */
@Composable
fun IconoApp(paquete: String, tam: Float, modifier: Modifier = Modifier, desnudo: Boolean = false) {
    val esc = LocalEscala.current
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(esc.d(tam * 0.3f))
    val img = rememberImagen(android.net.Uri.parse("app://$paquete"), 144)
    // «desnudo»: solo el ícono de la app, sin casilla ni marco alrededor (para el dock).
    Box(
        (if (desnudo) modifier.size(esc.d(tam)) else modifier.size(esc.d(tam)).clip(forma)
            .background(Brush.linearGradient(listOf(androidx.compose.ui.graphics.lerp(p.superficie, Color.White, 0.06f), p.superficie)))
            .border(esc.d(1), Color.White.copy(alpha = 0.08f), forma)),
        contentAlignment = Alignment.Center,
    ) {
        if (img != null) Image(img, null, Modifier.fillMaxSize(if (desnudo) 1f else 0.8f))
        else IconoDiptico(Icono.APPS, p.tenue, tam * 0.5f)
    }
}

/** En la otra pantalla, con el cajón abierto: la app elegida en grande. */
@Composable
fun LecturaApps(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val a = remember(e.appsTodas, e.appsFijadas, e.appsPestana, e.ordenApps, e.indice) { Diptico.appsVisibles(e).getOrNull(e.indice) }
    Box(Modifier.fillMaxSize().background(p.fondo)) {
        Box(Modifier.align(Alignment.CenterEnd).size(esc.d(520)).background(Brush.radialGradient(listOf(Cielo.copy(alpha = 0.22f), Color.Transparent))))
        BarraSuperior(Modifier.align(Alignment.TopStart), trabajos = e.trabajos)
        if (a == null) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                IconoDiptico(Icono.APPS, p.tenue, 60f)
                Spacer(Modifier.height(esc.d(10)))
                Texto("Apps de la consola", 24f)
            }
            return@Box
        }
        Column(
            Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = esc.d(24), vertical = esc.d(30))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(esc.d(12)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                IconoApp(a.paquete, 58f)
                Column(Modifier.weight(1f)) {
                    Etiqueta(if (a.esJuego) "Juego de Android" else "App seleccionada", Coral, 11f)
                    Texto(a.nombre, 25f, lineas = 2, interlineado = 27f, traducir = false)
                }
            }
            Diptico.opcionesApp(e, a.paquete).chunked(3).forEach { fila ->
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(esc.d(8)),
                ) {
                    fila.forEach { opcion ->
                        val principal = opcion.icono == Icono.JUGAR
                        val forma = RoundedCornerShape(esc.d(14))
                        Row(
                            Modifier.clip(forma).then(if (principal) Modifier.fondoBoton(Cielo) else Modifier.background(p.superficie))
                                .clickable(onClick = opcion.accion).padding(horizontal = esc.d(12), vertical = esc.d(10)),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(esc.d(7)),
                        ) {
                            val tinta = if (principal) Color.White else p.tinta
                            opcion.icono?.let { IconoDiptico(it, tinta, 16f) }
                            Texto(opcion.titulo, 13f, color = tinta, lineas = 1)
                        }
                    }
                }
            }
            if (e.appsMoviendo != null) Detalle("Toca el nuevo lugar de la app en el cajón o usa la cruceta.", 12f)
        }
    }
}

/** Widget de apps: las fijadas a un toque, y un botón para el cajón completo. */
@Composable
fun WidgetApps(e: Estado, columnas: Int) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val fijadas = e.appsFijadas.take((columnas * 1.6f).toInt().coerceAtLeast(2))
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        fijadas.forEach { paq ->
            Box(Modifier.clip(RoundedCornerShape(esc.d(12))).clickable { Diptico.abrirPaquete(paq) }.padding(esc.d(3))) { IconoApp(paq, 38f) }
        }
        Column(
            Modifier.clip(RoundedCornerShape(esc.d(12))).clickable { Diptico.abrirApps() }.padding(esc.d(3)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(esc.d(38)).clip(RoundedCornerShape(esc.d(10))).background(p.fondo.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                IconoDiptico(Icono.APPS, p.tinta, 20f, acento = Cielo)
            }
            if (fijadas.isEmpty()) Texto("Todas las apps", 10.5f, color = p.tenue, lineas = 1)
        }
    }
}

