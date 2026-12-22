package cl.nikalbazu.diptico.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.estado.*

/*
 * Bisagra · tu perfil: tu foto con su marco a un lado y, al otro, el resumen, los logros de Díptico, los de RetroAchievements
 * y las recompensas. L1 y R1 cambian de sección; B vuelve al resumen y después cierra.
 */

private val CAMPOS = listOf(Color(0xFFFF5C4D), Color(0xFFFFD02E), Color(0xFF3D9BFF), Color(0xFFD964EE))

/** [e] ya trae el borrador si estás editando: así ves cómo queda antes de guardar. */
@Composable
internal fun PerfilBis(e: Estado, editando: Boolean) {
    val sec = if (editando) 0 else e.extra.perfilSec
    VentanaBis(e) { geo ->
        val esc = LocalEscala.current
        val b = LocalBis.current
        val w = anchoLienzo(); val h = altoLienzo()
        val campo by animateColorAsState(CAMPOS[sec], tween(duracionMovimiento(260)), label = "campo")
        val ancho = w >= 1500f
        Box(Modifier.fillMaxSize().background(campo))
        val hoja = if (ancho) minOf(w * .64f, 1230f) else w
        val pf = e.extra.perfil
        if (ancho) { val f = minOf(h * .52f, (w - hoja) * .82f); Box(Modifier.align(Alignment.CenterStart).offset(x = esc.d((w - hoja) / 2f - f / 2f))) { FotoPerfil(pf, f) } }
        val sube = if (ancho) h - 14f else h - 190f
        Box(Modifier.align(Alignment.BottomEnd).padding(bottom = esc.d(14)).size(esc.d(hoja), esc.d(sube)).clip(RoundedCornerShape(topStart = esc.d(if (ancho) 330 else 150))).background(b.fondo))
        if (!ancho) Box(Modifier.align(Alignment.TopEnd).padding(top = esc.d(20), end = esc.d(70))) { FotoPerfil(pf, 230f) }
        CapaDelanteBis(geo, true)
        Column(Modifier.align(Alignment.BottomEnd).padding(bottom = esc.d(14)).size(esc.d(hoja), esc.d(sube)).padding(start = esc.d(if (ancho) 110 else 70), end = esc.d(64), top = esc.d(44), bottom = esc.d(26)).testTag("perfil-bis")) {
            val sangria = Modifier.padding(start = esc.d(if (ancho) 150 else 60))
            when (sec) {
                0 -> ResumenBis(e, sangria)
                1 -> LogrosBis(e, sangria)
                2 -> RetroBis(e, sangria)
                else -> PremiosBis(e, sangria)
            }
            Row(Modifier.padding(top = esc.d(16)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(28))) {
                if (editando) { BotonBis("A", "Guardar") { Diptico.guardarEdicionPerfil() }; PistaBis("B", "Cancelar", 28f) { Diptico.cancelarEdicionPerfil() }; TX("Editando en la pantalla de abajo", 27f, color = b.tenue) }
                else {
                    PistaBis("L1", SECCIONES_PERFIL[(sec + 3) % 4], 27f) { Diptico.irSeccionPerfil(sec - 1) }
                    PistaBis("R1", SECCIONES_PERFIL[(sec + 1) % 4], 27f) { Diptico.irSeccionPerfil(sec + 1) }
                    if (sec == 0) { PistaBis("A", "Editar", 27f) { Diptico.editarPerfil() }; PistaBis("Y", "Tu año", 27f) { Diptico.abrirTuAno(e.extra.perfilEn) } }
                    PistaBis("B", if (sec == 0) "Cerrar" else "Resumen", 27f) { Diptico.atrasPerfil() }
                }
            }
        }
        FiloBis(sec / 4f, .25f, arriba = true)
    }
}

@Composable
private fun ColumnScope.ResumenBis(e: Estado, sangria: Modifier) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val pf = e.extra.perfil
    val r = remember(e.datos, e.juegos, pf, e.consolasConJuegos) { Diptico.resumenPerfil(e) }
    val desde = remember(pf.desde) { java.text.SimpleDateFormat("MMMM 'de' yyyy", java.util.Locale("es")).format(java.util.Date(pf.desde)) }
    TituloAjustado(e.nombre.ifBlank { pf.apodo.ifBlank { "Jugador" } }, 100f, 50f, 1, sangria.fillMaxWidth())
    tituloDe(pf.titulo).takeIf { it.isNotBlank() }?.let { TX(it, 36f, sangria, color = b.oro, peso = FontWeight.Bold, traducir = false) }
    TX((if (pf.apodo.isNotBlank()) "@${pf.apodo}, " else "") + "desde $desde", 28f, sangria, color = b.tenue, traducir = false)
    val fichas = listOfNotNull(
        if (pf.cumpleHoy()) "¡Hoy es tu cumpleaños!" else pf.edad()?.let { "$it años" },
        e.extra.discordUsuario.takeIf { it.isNotBlank() }?.let { "Discord: $it" },
        r.consola.takeIf { it.isNotBlank() }?.let { "Consola favorita: $it" },
    )
    if (fichas.isNotEmpty()) TX(fichas.joinToString("  ·  "), 27f, sangria.padding(top = esc.d(4)), traducir = false)
    Spacer(Modifier.weight(.5f))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(24))) {
        NumeroBis(if (pf.mostrarHoras) horasPerfil(r.segundos) else "Oculto", if (pf.mostrarHoras) (if (r.juegosJugados == 1) "jugadas, en un juego" else "jugadas, en ${r.juegosJugados} juegos distintos") else "horas jugadas", Modifier.weight(1f))
        NumeroBis(if (r.masJugado != null && pf.mostrarHoras) horasPerfil(r.masJugadoSeg) else "Tu favorito", r.masJugado?.let { "en ${it.titulo}, tu más jugado" } ?: "Aún nada", Modifier.weight(1f))
        NumeroBis(if (r.racha == 1) "1 día" else "${r.racha} días", if (r.racha > 0) "de racha" else "Juega hoy para empezar tu racha", Modifier.weight(1f))
    }
    Spacer(Modifier.weight(.5f))
    TX(if (r.favoritos.isEmpty()) "Marca juegos como favoritos y aparecen aquí." else "Tus favoritos", 27f, color = b.tenue)
    if (r.favoritos.isNotEmpty()) Row(Modifier.padding(top = esc.d(8)), horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
        r.favoritos.forEach { j -> Box(Modifier.size(esc.d(112), esc.d(146)).clip(formaD(24f, false)).background(b.sup)) { ArteJuego(j, preferirArte = false, maxLado = 240, modifier = Modifier.fillMaxSize()) } }
    }
    Spacer(Modifier.weight(.5f))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(6), esc.d(6), esc.d(60), esc.d(6))).background(b.oro).clickable { Diptico.irSeccionPerfil(1) }.padding(horizontal = esc.d(34), vertical = esc.d(20)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(26))) {
        IconoBis(IcoBis.COPA, 62f, b.enOro, b.oro)
        Column(Modifier.weight(1f)) {
            TituloBis("Logros y recompensas", 40f, color = b.enOro, traducir = true)
            TX("${r.logros} de ${r.logrosTotal} logros de Díptico" + (e.perfilRA?.let { " y ${it.puntos} puntos en RetroAchievements" } ?: ""), 27f, color = b.enOro)
        }
        TeclaBis("X", b.enOro)
    }
}

@Composable
private fun NumeroBis(valor: String, nombre: String, modifier: Modifier) {
    Column(modifier) { TituloAjustado(valor, 66f, 34f, 1, Modifier.fillMaxWidth(), color = LocalBis.current.acento); TX(nombre, 26f, lineas = 2, interlineado = 32f) }
}

private fun horasPerfil(seg: Long): String = when {
    seg >= 36_000 -> "${seg / 3600} h"
    seg >= 3600 -> "%.1f h".format(java.util.Locale("es"), seg / 3600.0)
    else -> "${seg / 60} min"
}

@Composable
private fun CabezaBis(titulo: String, numero: String, nombre: String, sangria: Modifier) {
    val esc = LocalEscala.current
    Row(sangria.fillMaxWidth().padding(bottom = esc.d(22)), verticalAlignment = Alignment.CenterVertically) {
        TituloAjustado(Idioma.t(titulo), 66f, 34f, 2, Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) { TituloBis(numero, 60f, color = LocalBis.current.acento); TX(nombre, 26f) }
    }
}

/** Una fila de la lista: medalla, título, dos líneas y lo que dice a la derecha. */
@Composable
private fun FilaPremio(on: Boolean, titulo: String, detalle: String, extra: String, derecha: String, abajo: String = "", apagada: Boolean = false, medalla: @Composable () -> Unit, accion: () -> Unit) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    Row(Modifier.fillMaxWidth().clip(formaD(34f, false)).background(if (on) b.sup else Color.Transparent).clickable(onClick = accion).padding(horizontal = esc.d(24), vertical = esc.d(14)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(24))) {
        Box(Modifier.size(esc.d(92)).clip(RoundedCornerShape(topEnd = esc.d(44), bottomEnd = esc.d(44))).background(if (apagada) b.sup else b.oro), contentAlignment = Alignment.Center) { medalla() }
        Column(Modifier.weight(1f)) {
            TX(titulo, 34f, peso = FontWeight.Bold, traducir = false)
            TX(detalle, 27f, color = b.tenue, lineas = 2, interlineado = 32f, traducir = false)
            if (extra.isNotEmpty()) TX(extra, 26f, color = b.oro, peso = FontWeight.Bold, lineas = 1, traducir = false)
        }
        Column(horizontalAlignment = Alignment.End) { TX(derecha, 31f, peso = FontWeight.ExtraBold); if (abajo.isNotEmpty()) TX(abajo, 24f, color = b.tenue, traducir = false) }
    }
}

@Composable
private fun ColumnScope.LogrosBis(e: Estado, sangria: Modifier) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val l = remember(e.datos, e.juegos) { Diptico.progresoLogrosDippo(e) }
    val hechos = remember(e.datos, e.juegos, e.extra.dippoCelebra) { Diptico.idsLogrosDippo() }
    CabezaBis("Logros de Díptico", "${hechos.size} de ${l.size}", "ganados", sangria)
    val lista = rememberLazyListState()
    LaunchedEffect(e.extra.perfilSel) { if (e.extra.perfilSel in l.indices) lista.mostrar(e.extra.perfilSel) }
    LazyColumn(state = lista, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(esc.d(4))) {
        itemsIndexed(l, key = { _, x -> x.first.id }) { i, (x, v) ->
            val si = x.id in hechos
            val premios = premiosDeLogro(x.id)
            FilaPremio(i == e.extra.perfilSel, Idioma.t(x.titulo), Idioma.t(x.descripcion), if (premios.isEmpty()) "" else (if (si) "Ganaste: " else "Regala: ") + premios.joinToString(", "),
                if (si) "Ganado" else "${v.coerceAtMost(x.meta)} de ${x.meta}", apagada = !si, medalla = { IconoDiptico(x.icono, if (si) b.enOro else b.texto, 46f, acento = if (si) b.enOro else b.texto) }) { Diptico.aceptarPerfil(i) }
        }
    }
}

@Composable
private fun ColumnScope.RetroBis(e: Estado, sangria: Modifier) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val ra = e.perfilRA
    LaunchedEffect(e.usuarioRA) { if (ra == null && e.usuarioRA.isNotBlank()) Diptico.cargarPerfilRA() }
    CabezaBis("RetroAchievements", ra?.let { "%,d".format(java.util.Locale("es"), it.puntos) } ?: "0", "puntos", sangria)
    if (ra == null || ra.recientes.isEmpty()) {
        TX(when { e.usuarioRA.isBlank() -> "Conecta tu cuenta y aquí verás los logros que ganas en tus juegos retro."; ra == null -> "Buscando tus logros…"; else -> "Todavía no hay logros recientes. ¡Juega algo y vuelve!" }, 34f, Modifier.padding(start = esc.d(24)), lineas = 3, interlineado = 44f)
        if (e.usuarioRA.isBlank()) Box(Modifier.padding(start = esc.d(24), top = esc.d(26))) { BotonBis("A", "Conectar mi cuenta") { Diptico.aceptarPerfil() } }
        Spacer(Modifier.weight(1f))
        return
    }
    val lista = rememberLazyListState()
    LaunchedEffect(e.extra.perfilSel) { if (e.extra.perfilSel in ra.recientes.indices) lista.mostrar(e.extra.perfilSel) }
    LazyColumn(state = lista, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(esc.d(4))) {
        itemsIndexed(ra.recientes) { i, (juego, x) ->
            FilaPremio(i == e.extra.perfilSel, x.titulo, "$juego\n${x.descripcion}", "", "${x.puntos} pts", x.ganado.take(10), medalla = {
                val img = rememberImagen(android.net.Uri.parse(x.imagen), 160)
                if (img != null) Image(img, null, Modifier.size(esc.d(78))) else IconoDiptico(Icono.TROFEO, b.enOro, 46f, acento = b.enOro)
            }) { Diptico.aceptarPerfil(i) }
        }
    }
}

@Composable
private fun ColumnScope.PremiosBis(e: Estado, sangria: Modifier) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val l = remember(e.extra.perfil, e.tema, e.datos) { Diptico.premiosDippo(e) }
    CabezaBis("Recompensas", "${l.count { it.color != 0L }} de ${l.size}", "para usar", sangria)
    val lista = rememberLazyListState()
    LaunchedEffect(e.extra.perfilSel) { if (e.extra.perfilSel in l.indices) lista.mostrar(e.extra.perfilSel) }
    LazyColumn(state = lista, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(esc.d(4))) {
        itemsIndexed(l, key = { _, x -> x.id }) { i, x ->
            val libre = x.color != 0L
            FilaPremio(i == e.extra.perfilSel, x.nombre, x.detalle.removePrefix("✓ Ganado · ").removePrefix("🔒 "), "", if (x.enUso) "En uso" else if (libre) "Usar" else "Bloqueada", apagada = !libre, medalla = {
                val t = x.tema
                when {
                    x.id.startsWith("marco:") -> FotoPerfil(e.extra.perfil, 78f, marco = x.id.removePrefix("marco:"))
                    t != null -> DPartida(56f, Color(t.acento), Color(t.acento2))
                    else -> IconoDiptico(Icono.TROFEO, if (libre) b.enOro else b.texto, 46f, acento = if (libre) b.enOro else b.texto)
                }
            }) { Diptico.aceptarPerfil(i) }
        }
    }
}
