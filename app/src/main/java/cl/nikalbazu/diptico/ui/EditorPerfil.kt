package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.EdicionPerfil
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.FilasEdicion
import cl.nikalbazu.diptico.estado.INICIAL
import cl.nikalbazu.diptico.estado.PERSONAJES
import cl.nikalbazu.diptico.estado.Panel
import cl.nikalbazu.diptico.estado.Perfil
import cl.nikalbazu.diptico.estado.SocialDiscord

private val Claro = Color(0xFFF4EEE4)
private val Suave = Color(0xFFBFB5A7)
private val Casilla = Color.White.copy(alpha = 0.06f)
private val TintaEd = Color(0xFF14101A)

/** El fondo propio de cada personaje en la cuadrícula (como en el boceto). */
private val FONDO_PERSONAJE = mapOf(
    "gato" to 0xFFE64FA0, "robot" to 0xFF4B63D6, "bicho" to 0xFF23A874, "dragon" to 0xFFD9582F,
    "fantasma" to 0xFF7C4FC4, "caballero" to 0xFF5A6A8A, "zorro" to 0xFFC98A12, "pixel" to 0xFF178C87,
)

/** Dónde se dibuja el editor: abajo si hay dos pantallas; si no, en la pantalla del perfil. */
internal fun editorAqui(e: Estado, rol: Rol, miPantalla: Int, thorArriba: Boolean = false): Boolean {
    if (e.extra.edicionPerfil == null || e.panel != Panel.NINGUNO) return false
    // Origami en la Thor (3.0.5): el editor va arriba, donde está Origami entero; abajo la compañera trae Guardar y Cancelar.
    if (origamiUI() && !e.unaPantalla && e.sesion == null) return rol == Rol.UNICA && thorArriba
    if (rol == Rol.INFERIOR && e.unaPantalla) return false
    return if (Diptico.edicionDividida(e)) rol == Rol.INFERIOR else rol == Rol.UNICA || e.extra.perfilEn == miPantalla
}

/**
 * Editar perfil (boceto «Abajo · Editar perfil», acomodado en horizontal): a la izquierda tu foto y los personajes;
 * a la derecha tus datos, el color y la privacidad. Arriba se ve la tarjeta tal como va quedando.
 * Nada se guarda hasta A · Guardar (o Start); B cancela.
 */
@Composable
fun EditorPerfilPantalla(e: Estado, rol: Rol, miPantalla: Int) {
    val visible = editorAqui(e, rol, miPantalla, LocalThorArriba.current)
    // Para que la salida se anime con lo último que se vio.
    val ultimo = remember { mutableStateOf<EdicionPerfil?>(null) }
    e.extra.edicionPerfil?.let { ultimo.value = it }
    val animar = LocalMovimiento.current
    AnimatedVisibility(
        visible = visible,
        enter = if (animar) fadeIn(tween(220)) + slideInVertically(tween(300)) { it / 6 } else fadeIn(tween(0)),
        exit = if (animar) fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 8 } else fadeOut(tween(0)),
    ) {
        val ed = ultimo.value ?: return@AnimatedVisibility
        Editor(e, ed)
    }
}

/**
 * Editar perfil en Origami (3.0.5): una hoja de papel como las demás ventanas. A la izquierda tu foto y los personajes
 * de papel; a la derecha tus datos, el color, el borde y la privacidad. Nada se guarda hasta Guardar (A en el botón o Start).
 */
@Composable
private fun Editor(e: Estado, ed: EdicionPerfil) {
    val acento = Color(ed.perfil.color)
    val conDiscord = e.extra.discordAvatar.isNotBlank()
    Box(Modifier.fillMaxSize().background(Color(0xB30D0F10)).clickable(remember { MutableInteractionSource() }, indication = null) {}.testTag("editor-perfil")) {
      HojaOrigami(true) {
        LienzoBoceto(HOJA_ANCHO, HOJA_ALTO, Modifier.sinCerrar()) {
            val esc = LocalEscala.current
            Column(Modifier.fillMaxSize().padding(start = esc.d(56), end = esc.d(56), top = esc.d(40), bottom = esc.d(32))) {
                val enBotones = ed.fila == FilasEdicion.BOTONES
                CabeceraHoja("Tu perfil", "Editar perfil") {
                    Row(horizontalArrangement = Arrangement.spacedBy(esc.d(12)), verticalAlignment = Alignment.CenterVertically) {
                        BotonPerfilO("Cancelar", principal = false, enfocado = enBotones && ed.col == 1) { Diptico.usarEdicionPerfil(FilasEdicion.BOTONES, 1) }
                        BotonPerfilO("Guardar", principal = true, enfocado = enBotones && ed.col == 0) { Diptico.usarEdicionPerfil(FilasEdicion.BOTONES, 0) }
                    }
                }
                Box(Modifier.padding(top = esc.d(18)).fillMaxWidth().height(esc.d(2)).background(Color(0x26221F1C)))
                Row(Modifier.weight(1f).fillMaxWidth().padding(top = esc.d(24)), horizontalArrangement = Arrangement.spacedBy(esc.d(44))) {
                    Column(Modifier.width(esc.d(660)), verticalArrangement = Arrangement.spacedBy(esc.d(18))) {
                        TarjetaFoto(ed, acento, conDiscord)
                        RotuloOrigami("Personajes de papel", px = 16f, color = Color(0xFF6D6357))
                        Personajes(ed, acento)
                    }
                    Derecha(e, ed, acento, Modifier.weight(1f))
                }
                GuiaHoja(listOf("A" to "Cambiar", "◀ ▶" to "Elegir", "Start" to "Guardar", "B" to "Cancelar"), Modifier.align(Alignment.End).padding(top = esc.d(12)))
            }
        }
      }
    }
}

@Composable
private fun BotonPerfilO(texto: String, principal: Boolean, enfocado: Boolean, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Box(Modifier.height(esc.d(60)).clip(CircleShape).background(if (principal || enfocado) OrigamiColor.naranja else Color.Transparent)
        .border(esc.d(if (enfocado) 4 else 2), if (enfocado) OrigamiColor.tinta else if (principal) OrigamiColor.naranja else Color(0x40221F1C), CircleShape)
        .clickable(onClick = alTocar).padding(horizontal = esc.d(30)), contentAlignment = Alignment.Center) {
        OT(texto, 22f, color = if (principal || enfocado) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold)
    }
}

private val TintaP = Color(0xFF6D6357)
private val CasillaP = Color(0xFFE6DAC8)

/** La foto grande con el borde de tu color, y de dónde sale: un personaje, Discord, la galería o tu inicial. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TarjetaFoto(ed: EdicionPerfil, acento: Color, conDiscord: Boolean) {
    val esc = LocalEscala.current
    val p = ed.perfil
    val actual = when {
        p.fotoDiscord && conDiscord -> "discord"
        p.foto.isNotBlank() -> "galeria"
        p.personaje == INICIAL -> INICIAL
        else -> "personaje"
    }
    Row(
        Modifier.fillMaxWidth().graphicsLayer { shape = formaHoja(.012f); clip = true }.background(CasillaP).padding(esc.d(22)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(22)),
    ) {
        FotoPerfil(p, 150f)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(10))) {
            OT(ed.nombre.ifBlank { "Sin nombre" }, 30f, color = OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 1, traducir = false)
            OT("FOTO", 14f, color = TintaP, fam = "mono", espaciado = 2.4f)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(esc.d(8)), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
                FilasEdicion.fuentes(conDiscord).forEachIndexed { i, f ->
                    val elegida = f == actual
                    val texto = when (f) { "personaje" -> "Un personaje"; "discord" -> "La de Discord"; "galeria" -> "De la galería"; else -> "Mi inicial" }
                    PildoraO(texto, elegida, ed.fila == FilasEdicion.FOTO && ed.col == i, acento) { Diptico.usarEdicionPerfil(FilasEdicion.FOTO, i) }
                }
            }
        }
    }
}

/** Los 8 personajes de papel en dos filas de 4: el elegido con aro de tu color. */
@Composable
private fun Personajes(ed: EdicionPerfil, acento: Color) {
    val esc = LocalEscala.current
    val p = ed.perfil
    val usandoPersonaje = p.foto.isBlank() && !p.fotoDiscord
    Column(verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
        for (fila in 0 until 2) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
            for (c in 0 until 4) {
                val (id, nombre) = PERSONAJES[fila * 4 + c]
                val elegido = usandoPersonaje && p.personaje == id
                val enfocado = ed.fila == FilasEdicion.PERSONAJES_1 + fila && ed.col == c
                Column(
                    Modifier.weight(1f).graphicsLayer { shape = formaHoja(.02f); clip = true }
                        .background(if (enfocado) OrigamiColor.naranja else if (elegido) OrigamiColor.tinta else CasillaP)
                        .clickable { Diptico.usarEdicionPerfil(FilasEdicion.PERSONAJES_1 + fila, c) }
                        .padding(vertical = esc.d(12)).testTag("personaje-$id"),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(esc.d(6)),
                ) {
                    Box(if (elegido) Modifier.border(esc.d(4), acento, CircleShape).padding(esc.d(4)) else Modifier.padding(esc.d(4))) {
                        FotoPerfil(Perfil(color = FONDO_PERSONAJE[id] ?: p.color), 96f, anillo = false, personaje = id)
                    }
                    OT(nombre, 19f, color = if (enfocado) Color(0xFF1A0F08) else if (elegido) OrigamiColor.porcelana else OrigamiColor.tinta,
                        peso = FontWeight.Bold, lineas = 1, traducir = false)
                }
            }
        }
    }
}

@Composable
private fun Derecha(e: Estado, ed: EdicionPerfil, acento: Color, modifier: Modifier) {
    val esc = LocalEscala.current
    val p = ed.perfil
    val kit = SocialDiscord.disponible
    val lista = rememberLazyListState()
    val indice = when (ed.fila) {
        FilasEdicion.NOMBRE -> 1; FilasEdicion.APODO -> 2; FilasEdicion.FECHA -> 3; FilasEdicion.CONSOLA -> 4
        FilasEdicion.COLOR -> 5; FilasEdicion.MARCO -> 6
        FilasEdicion.PRESENCIA -> 8; FilasEdicion.SALUDO -> if (kit) 9 else 8; FilasEdicion.HORAS -> if (kit) 10 else 9
        else -> -1
    }
    LaunchedEffect(indice) { if (indice >= 0) lista.animateScrollToItem((indice - 1).coerceAtLeast(0)) }
    val consola = remember(p.consolaFav, e.consolasConJuegos) {
        if (p.consolaFav.isBlank()) "La más jugada" else e.consolasConJuegos.firstOrNull { it.id == p.consolaFav }?.bonito ?: p.consolaFav
    }
    LazyColumn(modifier, state = lista, verticalArrangement = Arrangement.spacedBy(esc.d(10))) {
        item { RotuloOrigami("Tus datos", px = 16f, color = TintaP) }
        item { FilaDato("Nombre", "Cómo te saluda DIPPO", ed.nombre.ifBlank { "Sin nombre" }, ed.fila == FilasEdicion.NOMBRE, traducirValor = ed.nombre.isBlank()) { Diptico.usarEdicionPerfil(FilasEdicion.NOMBRE) } }
        item { FilaDato("Apodo", "Lo ven tus amigos", if (p.apodo.isBlank()) "Sin apodo" else "@${p.apodo}", ed.fila == FilasEdicion.APODO, traducirValor = p.apodo.isBlank()) { Diptico.usarEdicionPerfil(FilasEdicion.APODO) } }
        item {
            val f = p.nacimiento.split("-").takeIf { it.size == 3 }?.reversed()?.joinToString(" / ") ?: "Sin fecha"
            FilaDato("Fecha de nacimiento", "Para saber tu edad (Discord la pide). No se muestra a nadie.", f, ed.fila == FilasEdicion.FECHA, traducirValor = p.nacimiento.isBlank()) { Diptico.usarEdicionPerfil(FilasEdicion.FECHA) }
        }
        item { FilaDato("Consola favorita", "Sale en tu tarjeta · ◀ ▶ para cambiarla", "‹ $consola ›", ed.fila == FilasEdicion.CONSOLA, traducirValor = p.consolaFav.isBlank()) { Diptico.usarEdicionPerfil(FilasEdicion.CONSOLA) } }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(esc.d(10))) {
                RotuloOrigami("Color de tu perfil", px = 16f, color = TintaP, modifier = Modifier.padding(top = esc.d(8)))
                Row(
                    Modifier.fillMaxWidth().graphicsLayer { shape = formaHoja(.01f); clip = true }
                        .background(if (ed.fila == FilasEdicion.COLOR) OrigamiColor.tinta else CasillaP).padding(horizontal = esc.d(18), vertical = esc.d(14)),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Perfil.COLORES.forEachIndexed { i, (nombre, c) ->
                        val col = Color(c)
                        val elegido = p.color == c
                        val enfocado = ed.fila == FilasEdicion.COLOR && ed.col == i
                        Box(
                            Modifier.size(esc.d(50))
                                .then(if (enfocado) Modifier.border(esc.d(3), OrigamiColor.naranja, CircleShape).padding(esc.d(5)) else Modifier)
                                .clip(CircleShape).background(col)
                                .then(if (elegido) Modifier.border(esc.d(4), Color.White, CircleShape) else Modifier)
                                .clickable { Diptico.usarEdicionPerfil(FilasEdicion.COLOR, i) }.testTag("color-$nombre"),
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(esc.d(10))) {
                RotuloOrigami("Borde de tu foto", px = 16f, color = TintaP, modifier = Modifier.padding(top = esc.d(8)))
                val enMarco = ed.fila == FilasEdicion.MARCO
                val scroll = androidx.compose.foundation.rememberScrollState()
                Row(
                    Modifier.fillMaxWidth().graphicsLayer { shape = formaHoja(.01f); clip = true }.background(if (enMarco) OrigamiColor.tinta else CasillaP)
                        .horizontalScroll(scroll).padding(horizontal = esc.d(18), vertical = esc.d(14)),
                    horizontalArrangement = Arrangement.spacedBy(esc.d(18)),
                ) {
                    MARCOS.forEachIndexed { i, m ->
                        val libre = Diptico.marcoDesbloqueado(m)
                        val elegido = p.marco == m.id
                        val enfocado = enMarco && ed.col == i
                        Box(
                            Modifier.size(esc.d(84)).graphicsLayer { alpha = if (libre) 1f else 0.38f }
                                .then(if (enfocado) Modifier.border(esc.d(3), OrigamiColor.naranja, CircleShape) else Modifier)
                                .then(if (elegido) Modifier.border(esc.d(3), Color.White, CircleShape) else Modifier)
                                .clickable { Diptico.usarEdicionPerfil(FilasEdicion.MARCO, i) }.testTag("marco-${m.id}"),
                            contentAlignment = Alignment.Center,
                        ) { FotoPerfil(p, 64f, marco = m.id) }
                    }
                }
                val mirado = MARCOS.getOrNull(if (enMarco) ed.col else MARCOS.indexOfFirst { it.id == p.marco }.coerceAtLeast(0)) ?: MARCOS.first()
                val libreMirado = Diptico.marcoDesbloqueado(mirado)
                OT(mirado.nombre + (if (libreMirado) "" else " · bloqueado"), 20f, color = OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 1)
                OT(if (libreMirado) mirado.detalle else "Se gana con un logro de DIPPO. ${mirado.detalle}", 16f, color = TintaP, fam = "texto", lineas = 2)
            }
        }
        item { RotuloOrigami("Privacidad", px = 16f, color = TintaP, modifier = Modifier.padding(top = esc.d(8))) }
        if (kit) item { Interruptor("Mostrar «Jugando a…» en Discord", ed.presencia, ed.fila == FilasEdicion.PRESENCIA) { Diptico.usarEdicionPerfil(FilasEdicion.PRESENCIA) } }
        item { Interruptor("DIPPO me saluda al llegar", ed.saludo, ed.fila == FilasEdicion.SALUDO) { Diptico.usarEdicionPerfil(FilasEdicion.SALUDO) } }
        item { Interruptor("Mostrar mis horas en la tarjeta", p.mostrarHoras, ed.fila == FilasEdicion.HORAS) { Diptico.usarEdicionPerfil(FilasEdicion.HORAS) } }
        item { Spacer(Modifier.height(esc.d(10))) }
    }
}

@Composable
private fun FilaDato(titulo: String, ayuda: String, valor: String, enfocada: Boolean, traducirValor: Boolean = false, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    val tinta = if (enfocada) Color(0xFF1A0F08) else OrigamiColor.tinta
    Row(
        Modifier.fillMaxWidth().graphicsLayer { shape = formaHoja(.01f); clip = true }.background(if (enfocada) OrigamiColor.naranja else CasillaP)
            .clickable(onClick = alTocar).padding(horizontal = esc.d(24), vertical = esc.d(16)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(18)),
    ) {
        Column(Modifier.weight(1f)) {
            OT(titulo, 25f, color = tinta, peso = FontWeight.Bold, lineas = 1)
            OT(ayuda, 16f, color = tinta.copy(alpha = .75f), fam = "texto", lineas = 2)
        }
        OT(valor, 21f, color = tinta, fam = "mono", peso = FontWeight.Medium, lineas = 1, traducir = traducirValor, modifier = Modifier.widthIn(max = esc.d(360)))
    }
}

@Composable
private fun Interruptor(titulo: String, encendido: Boolean, enfocada: Boolean, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    val tinta = if (enfocada) Color(0xFF1A0F08) else OrigamiColor.tinta
    Row(
        Modifier.fillMaxWidth().graphicsLayer { shape = formaHoja(.01f); clip = true }.background(if (enfocada) OrigamiColor.naranja else CasillaP)
            .clickable(onClick = alTocar).padding(horizontal = esc.d(24), vertical = esc.d(18)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(18)),
    ) {
        OT(titulo, 23f, color = tinta, peso = FontWeight.Bold, lineas = 2, modifier = Modifier.weight(1f))
        Box(Modifier.width(esc.d(74)).height(esc.d(42)).clip(CircleShape).background(if (encendido) OrigamiColor.tinta else Color(0x33221F1C))) {
            Box(Modifier.padding(esc.d(5)).size(esc.d(32)).align(if (encendido) Alignment.CenterEnd else Alignment.CenterStart)
                .clip(CircleShape).background(if (encendido) OrigamiColor.naranja else Color.White))
        }
    }
}

/** Un botón en forma de píldora; elegido con el mando, en naranja. */
@Composable
private fun PildoraO(texto: String, puesta: Boolean, enfocada: Boolean, acento: Color, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Box(
        Modifier.height(esc.d(50)).clip(CircleShape)
            .background(if (enfocada) OrigamiColor.naranja else if (puesta) OrigamiColor.tinta else Color.Transparent)
            .border(esc.d(2), if (enfocada) OrigamiColor.naranja else if (puesta) acento else Color(0x40221F1C), CircleShape)
            .clickable(onClick = alTocar).padding(horizontal = esc.d(18)),
        contentAlignment = Alignment.Center,
    ) { OT(texto, 18f, color = if (enfocada) Color(0xFF1A0F08) else if (puesta) OrigamiColor.porcelana else OrigamiColor.tinta, peso = FontWeight.SemiBold, lineas = 1) }
}
