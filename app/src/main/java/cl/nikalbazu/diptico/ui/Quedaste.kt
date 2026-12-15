package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.MapaJuego
import cl.nikalbazu.diptico.estado.Notas

/** «¿Dónde quedaste?»: el panel de nota usa el mismo movimiento sutil de toda la app. */
@Composable
fun TarjetaQuedaste(e: Estado) {
    QuedasteOrigami(e)
}

@Composable
fun MarcarMapa(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val clave = e.marcandoMapa ?: return
    val m = e.mapas[clave] ?: return
    val titulo = e.juegos.firstOrNull { it.clave == clave }?.titulo ?: ""
    Box(Modifier.fillMaxSize().background(Color(0xF00B0A12)).sinCerrar()) {
        Column(Modifier.fillMaxSize().padding(esc.d(14))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoDiptico(Icono.MUNDO, Color(0xFF2EC4A6), 20f)
                Spacer(Modifier.width(esc.d(8)))
                Column(Modifier.weight(1f)) {
                    Texto("Marca dónde quedaste", 18f, color = Color.White, lineas = 1)
                    Detalle(titulo, 12f, color = Color.White.copy(alpha = 0.6f), lineas = 1)
                }
            }
            Spacer(Modifier.height(esc.d(8)))
            MapaConPin(m.copy(x = e.pinX, y = e.pinY), Modifier.weight(1f).fillMaxWidth(), editable = true, maxLado = 1600)
            Spacer(Modifier.height(esc.d(8)))
            Pistas("✥" to "Mover", "A" to "Guardar", "Y" to "Otra imagen", "X" to "Quitar", "B" to "Cancelar")
        }
    }
}

@Composable
fun MapaConPin(m: MapaJuego, modifier: Modifier, editable: Boolean = false, maxLado: Int = 600, animar: Boolean = true) {
    val esc = LocalEscala.current
    val img = rememberImagen(android.net.Uri.parse(m.uri), maxLado)
    val movimiento = LocalMovimiento.current && Estilo.efectosCompletos && animar
    val anillo = if (movimiento) {
        val pulso = rememberInfiniteTransition(label = "pin")
        pulso.animateFloat(0f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "anillo").value
    } else 0.3f
    BoxWithConstraints(modifier.clip(RoundedCornerShape(esc.d(14))).background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
        if (img == null) {
            if (movimiento) Girador(22f) else Detalle("Mapa sin acceso", 13f, lineas = 1)
            return@BoxWithConstraints
        }
        val ancho = maxWidth.value
        val alto = maxHeight.value
        val r = img.width.toFloat() / img.height.coerceAtLeast(1)
        val (iw, ih) = if (ancho / alto > r) (alto * r) to alto else ancho to (ancho / r)
        Box(
            Modifier.size(androidx.compose.ui.unit.Dp(iw), androidx.compose.ui.unit.Dp(ih))
                .then(if (editable) Modifier.pointerInput(iw, ih) {
                    detectTapGestures { o -> Diptico.ponerPin(o.x / size.width, o.y / size.height) }
                } else Modifier),
        ) {
            Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            val tam = if (editable) 34f else 18f
            Canvas(Modifier.fillMaxSize()) {
                val c = androidx.compose.ui.geometry.Offset(size.width * m.x, size.height * m.y)
                val u = esc.d(1f).toPx()
                drawCircle(Color(0xFFFF5D8F).copy(alpha = 0.5f * (1f - anillo)), radius = tam * u * (0.4f + anillo), center = c, style = Stroke(2.5f * u))
            }
            Box(
                Modifier.offset(androidx.compose.ui.unit.Dp(iw * m.x - tam / 2 * esc.factor), androidx.compose.ui.unit.Dp(ih * m.y - tam / 2 * esc.factor))
                    .size(esc.d(tam)).clip(CircleShape).background(Color.White).padding(esc.d(tam * 0.14f)).clip(CircleShape).background(Coral),
                contentAlignment = Alignment.Center,
            ) { if (editable) IconoDiptico(Icono.JUGAR, Color.White, tam * 0.4f) }
        }
    }
}

@Composable
fun RecuerdosJuego(e: Estado, clave: String, mapaAlto: Float = 90f) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val voz = clave in e.notasVoz
    val mapa = e.mapas[clave]
    if (!voz && mapa == null) return
    val sonando by Notas.sonando.collectAsState()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
        if (voz) {
            val activa = sonando == clave
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(if (activa) Coral else p.superficie).clickable { Diptico.escucharNota(clave) }
                    .padding(horizontal = esc.d(12), vertical = esc.d(7)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconoDiptico(if (activa) Icono.CERRAR else Icono.JUGAR, if (activa) Color.White else Coral, 14f)
                Spacer(Modifier.width(esc.d(6)))
                Texto(if (activa) "Escuchando…" else "Tu nota de voz", 12.5f, color = if (activa) Color.White else p.tinta, lineas = 1)
            }
        }
        if (mapa != null) {
            MapaConPin(mapa, Modifier.size(esc.d(mapaAlto * 1.5f), esc.d(mapaAlto)).clickable { Diptico.abrirMapa(clave) })
        }
    }
}
