package cl.nikalbazu.diptico.ui

import androidx.compose.ui.draw.clipToBounds

import cl.nikalbazu.diptico.estado.*

import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.Opcion
import cl.nikalbazu.diptico.estado.Seccion

fun colorSeccion(s: Seccion): Color = when (s) {
    Seccion.ESENCIAL -> Color(0xFFFF6E8A)
    Seccion.PANTALLAS -> Color(0xFF6B4EFF)
    Seccion.INICIO -> Color(0xFF00ACC1)
    Seccion.ESTANTE -> Color(0xFFFF8A5B)
    Seccion.TEMAS -> Color(0xFFB388FF)
    Seccion.DECORACIONES -> Color(0xFFF4AB61)
    Seccion.APARIENCIA -> Color(0xFFFF5D8F)
    Seccion.MUSICA -> Color(0xFFFF7A59)
    Seccion.EMULADORES -> Color(0xFF3BA8FF)
    Seccion.PORTADAS -> Color(0xFFFFC93C)
    Seccion.LOGROS -> Color(0xFFE0A030)
    Seccion.ASISTENTE -> Color(0xFF7C4DFF)
    Seccion.IDIOMA -> Color(0xFF29B6F6)
    Seccion.BIBLIOTECA -> Color(0xFF2EC4A6)
    Seccion.CONSOLA -> Color(0xFF8BC34A)
    Seccion.SISTEMA -> Color(0xFF8E8AAE)
    Seccion.CONSOLAS -> Color(0xFFFF5D5D)
    Seccion.SOBREMESA -> Color(0xFF26A69A)
    Seccion.CONTROLES -> Color(0xFFFFA726)
    Seccion.RENDIMIENTO -> Color(0xFFFF5252)
    Seccion.MAS -> Color(0xFF9AA4B8)
    Seccion.G_ESTILO -> Color(0xFFFF5D8F)
    Seccion.G_WIDGETS -> Color(0xFF00ACC1)
    Seccion.G_TEMAS -> Color(0xFFB388FF)
    Seccion.G_BIBLIOTECA -> Color(0xFF2EC4A6)
    Seccion.G_JUEGOS -> Color(0xFF3BA8FF)
    Seccion.G_CONTROLES -> Color(0xFFFFA726)
    Seccion.G_SONIDO -> Color(0xFFFF7A59)
    Seccion.G_DIPPO -> Color(0xFFFF9A6B)
    Seccion.G_SISTEMA -> Color(0xFF8E8AAE)
    Seccion.G_CUENTAS -> Color(0xFF5865F2)
    Seccion.G_PERFIL, Seccion.PERFIL -> Color(0xFFFF7A59)
}

/** La lista de alternativas de una opción: se mueve con la cruceta, A elige y B vuelve sin cambiar nada. */
@Composable
internal fun VentanaDesplegable(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val o = Diptico.opcionDesplegada(e) ?: return
    val nombres = o.alternativas ?: return
    val color = colorSeccion(e.seccion)
    val lista = rememberLazyListState()
    LaunchedEffect(e.extra.desplegableSel) { lista.mostrar(e.extra.desplegableSel) }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null,
        ) { Diptico.cerrarDesplegable() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = esc.d(460)).fillMaxWidth(0.86f).heightIn(max = esc.d(520))
                .shadow(esc.d(18), RoundedCornerShape(esc.d(24))).clip(RoundedCornerShape(esc.d(24))).background(p.fondo2)
                .border(esc.d(1.5f), color.copy(alpha = 0.5f), RoundedCornerShape(esc.d(24)))
                .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}
                .padding(vertical = esc.d(14)),
        ) {
            Row(Modifier.padding(horizontal = esc.d(18)), verticalAlignment = Alignment.CenterVertically) {
                o.icono?.let { IconoDiptico(it, color, 20f, acento = color); Spacer(Modifier.width(esc.d(10))) }
                Texto(o.titulo, 18f, lineas = 1, modifier = Modifier.weight(1f))
            }
            Detalle(explicacion(o), 12f, lineas = 2, modifier = Modifier.padding(horizontal = esc.d(18), vertical = esc.d(6)))
            LazyColumn(
                state = lista, modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = esc.d(10), vertical = esc.d(6)),
                verticalArrangement = Arrangement.spacedBy(esc.d(4)),
            ) {
                itemsIndexed(nombres) { i, nombre ->
                    val marcada = i == e.extra.desplegableSel
                    val puesta = i == o.elegida
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = esc.d(48)).clip(RoundedCornerShape(esc.d(14)))
                            .background(if (marcada) color.copy(alpha = 0.22f) else Color.Transparent)
                            .then(if (marcada) Modifier.border(esc.d(1.5f), color, RoundedCornerShape(esc.d(14))) else Modifier)
                            .clickable { Diptico.elegirDesplegable(i) }
                            .padding(horizontal = esc.d(14)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        o.muestrasIconos?.getOrNull(i)?.let { estilo ->
                            // Una muestra del estilo: tres consolas dibujadas con él.
                            androidx.compose.runtime.CompositionLocalProvider(LocalIconos provides IconosCfg(if (estilo == "igual") e.estiloIconos else estilo, emptyMap(), e.iconosVersion)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(4))) {
                                    listOf("snes", "switch", "gba").forEach { id -> IconoConsola(cl.nikalbazu.diptico.data.Consolas.porId(id), 22f, LocalPaleta.current.fondo2) }
                                }
                            }
                            Spacer(Modifier.width(esc.d(12)))
                        }
                        Texto(nombre, 15f, lineas = 2, modifier = Modifier.weight(1f))
                        if (puesta) IconoDiptico(Icono.CHECK, color, 18f, acento = color)
                    }
                }
            }
            Pistas("↑ ↓" to "Moverte", "A" to "Elegir", "B" to "Volver", modifier = Modifier.padding(start = esc.d(18), top = esc.d(6)))
        }
    }
}

/** ¿Es una opción de Sí/No? Entonces se dibuja como interruptor. */
private fun esInterruptor(o: Opcion) = o.valor == "Sí" || o.valor == "No"

/** Un inicio en miniatura pintado con los colores del tema. */
@Composable
fun PreviaTema(t: cl.nikalbazu.diptico.estado.Tema, oscuro: Boolean, animar: Boolean = false) {
    val esc = LocalEscala.current
    val pal = remember(t, oscuro) { paletaDe(t, oscuro) }
    val a = Color(t.acento)
    val a2 = Color(t.acento2)
    val a3 = Color(t.acento3)
    val fuente = fuenteTema(t.fuente)
    Box(Modifier.fillMaxSize().clipToBounds().background(pal.fondo)) {
        androidx.compose.runtime.CompositionLocalProvider(LocalPaleta provides pal) { TramaTema(t) }
        if (t.decor != "nada") Decoracion(t, animada = animar)
        if (t.trama.isBlank()) Box(Modifier.align(Alignment.TopEnd).size(esc.d(160)).background(Brush.radialGradient(listOf(a.copy(alpha = 0.23f), Color.Transparent))))
        Column(Modifier.fillMaxSize().padding(esc.d(12)), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(esc.d(14)).clip(CircleShape).background(a))
                Spacer(Modifier.width(esc.d(6)))
                Texto(t.nombre, 13f, color = pal.tinta, lineas = 1, modifier = Modifier.weight(1f), familia = fuente)
                Texto("12:30", 11f, color = pal.tenue, familia = fuente)
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(esc.d(6)), verticalAlignment = Alignment.Bottom) {
                listOf(a, a2, a3, a.copy(alpha = 0.6f)).forEachIndexed { i, c ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight(if (i == 0) 1f else 0.82f)
                            .clip(formaTema(esc.d(8), 0, androidx.compose.foundation.shape.RoundedCornerShape(esc.d(8)), t.forma))
                            .background(Brush.verticalGradient(listOf(c, lerpColor(c, pal.fondo, 0.45f)))),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.clip(formaTema(null, 50, androidx.compose.foundation.shape.RoundedCornerShape(50), t.forma))
                        .background(if (t.acabado == "liso") Brush.linearGradient(listOf(a, a)) else Brush.linearGradient(listOf(a, a2)))
                        .padding(horizontal = esc.d(12), vertical = esc.d(5)),
                ) { Texto("▶ Jugar", 11.5f, color = if (a.luminance() > 0.55f) Tinta else Color.White, familia = fuente) }
                Spacer(Modifier.width(esc.d(8)))
                Box(Modifier.weight(1f).height(esc.d(8)).clip(RoundedCornerShape(50)).background(pal.superficie))
            }
        }
    }
}

private fun lerpColor(a: Color, b: Color, f: Float) = androidx.compose.ui.graphics.lerp(a, b, f)

/** Barras que bailan con la canción elegida. */
@Composable
fun PreviaMusica(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val pista = cl.nikalbazu.diptico.audio.Musica.pistas.firstOrNull { it.id == e.pista }
    val tr = androidx.compose.animation.core.rememberInfiniteTransition(label = "eq")
    val fases = (0 until 9).map { i ->
        tr.animateFloat(
            0.2f, 1f,
            androidx.compose.animation.core.infiniteRepeatable(tween(380 + i * 70), androidx.compose.animation.core.RepeatMode.Reverse),
            label = "eq$i",
        )
    }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Uva.copy(alpha = 0.25f), p.fondo2))).padding(esc.d(14))) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(5)), verticalAlignment = Alignment.Bottom) {
            fases.forEachIndexed { i, f ->
                Box(
                    Modifier.weight(1f).fillMaxHeight(if (e.musica) f.value else 0.12f).clip(RoundedCornerShape(esc.d(4)))
                        .background(if (i % 3 == 0) Coral else Uva),
                )
            }
        }
        Spacer(Modifier.height(esc.d(8)))
        Texto(if (e.pista == "mia") "Tu canción" else pista?.nombre ?: "Mezcla", 15f, lineas = 1)
        Detalle(if (!e.musica) "Música apagada" else pista?.estilo ?: "", 12f, lineas = 1)
    }
}
