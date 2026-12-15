package cl.nikalbazu.diptico.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/*
 * «En partida»: la pantalla de abajo de la Thor mientras juegas arriba, en el lenguaje Origami
 * (boceto aprobado «Origami · Pantalla de abajo durante el juego», 14 dic 2026). Medidas en unidades del boceto (1240 × 1080):
 *  · cabecera y = 34; héroe 60,112 de 1120 × 290 (alto fijo: el logo nunca empuja lo de abajo);
 *  · dos hojas iguales 60,440 de 1120 × 250; nota de DIPPO 186,728 y música 836,728 (92 de alto);
 *  · DIPPO 30,860 (su lugar de siempre) y cuatro herramientas iguales 200,866 de 992 × 112.
 * Logo: proporción ≥ 2,2 → arriba (hasta 760 × 130) y el cronómetro debajo; cuadrado o alto → caja de 260 de alto
 * (hasta 300 de ancho) a la izquierda de los datos; sin logo → el título en letras.
 * Atenuada (reposo, 3.0.4): negra, con el logo del juego grande al centro (o su nombre si no tiene logo), la hora y el
 * tiempo de la partida en chico, y las cinco rápidas oscuras que siguen funcionando (Mi paso, Guías, Mapa, Grabar y Más).
 * Cualquier toque enciende la pantalla con su brillo normal y no se vuelve a atenuar mientras haya algo abierto.
 */

private val TINTA_REPOSO = Color(0xFF8C847A)

@Composable
fun EnJuegoOrigami(e: Estado) {
    val s = e.sesion ?: return
    val j = e.juegos.firstOrNull { it.clave == s.clave }
    val v by Origami.vista.collectAsState()
    var mas by remember(s.inicio) { mutableStateOf(false) }
    val despierta = e.despierta
    val ctx = LocalContext.current
    val grabacion = estadoGrabacion()
    // Con el cajón «Más» abierto la pantalla no se vuelve a atenuar.
    if (mas) DisposableEffect(Unit) {
        Diptico.despiertaPorUI++
        onDispose { Diptico.despiertaPorUI = (Diptico.despiertaPorUI - 1).coerceAtLeast(0) }
    }
    val rapidas = herramientasRapidas(s.clave, grabacion, grabar = { Grabador.alternar(ctx) }) { mas = true }
    LienzoBoceto(1240f, 1080f, Modifier.testTag("origami-en-juego"), fondo = OrigamiColor.grafito) {
        val esc = LocalEscala.current
        val k by animateFloatAsState(if (mas) 1f else 0f, tween(duracionMovimiento(240)), label = "mas")
        Box(Modifier.fillMaxSize().then(if (k > 0.01f) Modifier.blur(esc.d(18f * k)) else Modifier)
            .pointerInput(Unit) { detectTapGestures { Diptico.despertar() } }) {
            FondoOrigami(Modifier.fillMaxSize(), abajo = true)
            RotuloOrigami("En partida · el juego está arriba", Modifier.offset(esc.d(60), esc.d(40)))
            EstadoSistemaOrigami(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(44), y = esc.d(26)))
            if (grabacion.grabando || grabacion.guardando) MarcaGrabando(grabacion, oscura = false,
                Modifier.align(Alignment.TopCenter).offset(y = esc.d(30)))
            HeroeEnJuego(e, s, j, Modifier.offset(esc.d(60), esc.d(112)).size(esc.d(1120), esc.d(290)))
            Row(Modifier.offset(esc.d(60), esc.d(440)).size(esc.d(1120), esc.d(250)), horizontalArrangement = Arrangement.spacedBy(esc.d(32))) {
                HojaPaso(e, s.clave, Modifier.weight(1f).fillMaxSize())
                HojaLogros(e, j, Modifier.weight(1f).fillMaxSize())
            }
            val musica by cl.nikalbazu.diptico.audio.Medios.sonando.collectAsState()
            NotaEnJuego(consejoEnJuego(e, s, j), Modifier.offset(esc.d(186), esc.d(728)).width(esc.d(if (musica != null) 620 else 994)))
            if (musica != null) Box(Modifier.offset(esc.d(836), esc.d(728)).size(esc.d(344), esc.d(92))
                .graphicsLayer { shape = formaHoja(0.02f); clip = true }.background(OrigamiColor.carbon), contentAlignment = Alignment.Center) {
                MusicaEnJuego()
            }
            DippoOrigami(e, v, 130f, Modifier.offset(esc.d(30), esc.d(860)))
            Row(Modifier.offset(esc.d(200), esc.d(866)).size(esc.d(992), esc.d(112)), horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
                rapidas.forEachIndexed { i, h ->
                    TarjetaHerramienta(h, i == 0, oscura = false, Modifier.weight(1f).fillMaxSize())
                }
            }
        }
        if (mas) CajonMas(e, s) { mas = false }
        if (!despierta && !mas) ReposoEnJuego(e, s, j, rapidas, grabacion)
    }
}

/** Una herramienta de la fila de abajo: ícono, nombre y una línea corta. */
private data class Herramienta(val nombre: String, val sub: String, val icono: String, val activa: Boolean = false, val accion: () -> Unit)

/** Cómo va la grabación del juego, con el tiempo grabado ya escrito (se actualiza cada segundo solo mientras graba). */
private data class Grabacion(val grabando: Boolean, val guardando: Boolean, val tiempo: String)

@Composable
private fun estadoGrabacion(): Grabacion {
    val inicio by Grabador.inicio.collectAsState()
    val guardando by Grabador.guardando.collectAsState()
    val ahora by produceState(System.currentTimeMillis(), inicio) {
        while (inicio > 0L) { value = System.currentTimeMillis(); delay(1000) }
    }
    val seg = if (inicio > 0L) ((ahora - inicio) / 1000).coerceAtLeast(0) else 0
    return Grabacion(inicio > 0L, guardando, "${seg / 60}:${(seg % 60).toString().padStart(2, '0')}")
}

private const val ICONO_GRABAR = "M18 28a10 10 0 1 0 0-20 10 10 0 0 0 0 20zM18 22a4 4 0 1 0 0-8 4 4 0 0 0 0 8z"
private const val ICONO_DETENER = "M9 9h18v18H9z"

// La conversación con DIPPO todavía no aporta en Origami: las rápidas son Mi paso, Guías, Mapa, Grabar y Más.
private fun herramientasRapidas(clave: String, g: Grabacion, grabar: () -> Unit, abrirMas: () -> Unit) = listOf(
    Herramienta("Mi paso", "DÓNDE VAS", "M8 30V8l10 6 10-6v22l-10-6z") { Diptico.abrirPaso() },
    Herramienta("Guías", "DE ESTE JUEGO", "M6 8h10a4 4 0 0 1 4 4v18a3 3 0 0 0-3-3H6zM30 8H20M30 8v19H20") { Diptico.abrirFichaDe(clave, 2) },
    Herramienta("Mapa", "MARCA EL LUGAR", "M4 9l9-4 10 4 9-4v22l-9 4-10-4-9 4zM13 5v22M23 9v22") { Diptico.abrirMapa(clave) },
    when {
        g.guardando -> Herramienta("Guardando", "EL VIDEO…", ICONO_GRABAR, activa = true) { Diptico.avisar("Estoy guardando el video, ya casi") }
        g.grabando -> Herramienta("Detener", "GRABANDO ${g.tiempo}", ICONO_DETENER, activa = true) { grabar() }
        else -> Herramienta("Grabar", "VIDEO DEL JUEGO", ICONO_GRABAR) { grabar() }
    },
    Herramienta("Más", "HERRAMIENTAS", "M8 18h.5M18 18h.5M28 18h.5") { abrirMas() },
)

/** Punto rojo + «GRABANDO 1:23» (o «GUARDANDO VIDEO»). */
@Composable
private fun MarcaGrabando(g: Grabacion, oscura: Boolean, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val parpadeo by produceState(1f, g.grabando) {
        while (g.grabando) { value = 1f; delay(700); value = .25f; delay(500) }
        value = 1f
    }
    Row(modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(esc.d(30)))
        .background(if (oscura) Color(0xFF1A0E0C) else Color(0xFF2A1512)).padding(horizontal = esc.d(18), vertical = esc.d(8)),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(esc.d(14)).graphicsLayer { alpha = parpadeo }.clip(CircleShape).background(Color(0xFFE5483B)))
        OT(if (g.guardando) "GUARDANDO VIDEO" else "GRABANDO ${g.tiempo}", 15f, color = Color(0xFFF2B3A8), fam = "mono",
            espaciado = 2f, traducir = false, modifier = Modifier.padding(start = esc.d(10)))
    }
}

@Composable
private fun TarjetaHerramienta(h: Herramienta, principal: Boolean, oscura: Boolean, modifier: Modifier, alTocar: () -> Unit = h.accion) {
    val esc = LocalEscala.current
    val fondo = when { oscura && principal -> Color(0xFF3A1A0E); oscura -> Color(0xFF141516); principal -> OrigamiColor.naranja; else -> Color(0xFFE6DAC8) }
    val tinta = when { oscura && principal -> Color(0xFFFFB08F); oscura -> TINTA_REPOSO; principal -> Color(0xFF1A0F08); else -> OrigamiColor.tinta }
    Row(
        modifier.graphicsLayer { shape = formaHoja(0.02f); clip = true }.background(fondo).clickable(onClick = alTocar).padding(horizontal = esc.d(16)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconoOrigami(h.icono, 30f, color = tinta)
        Column(Modifier.padding(start = esc.d(12)).weight(1f)) {
            OT(h.nombre, 23f, color = tinta, peso = FontWeight.Bold, lineas = 1)
            OT(h.sub, 12f, color = tinta.copy(alpha = if (oscura) .6f else .75f), fam = "mono", traducir = false, lineas = 1, modifier = Modifier.padding(top = esc.d(2)))
        }
        if (h.activa) Box(Modifier.size(esc.d(10)).clip(CircleShape).background(if (principal) Color(0xFF1A0F08) else OrigamiColor.naranja))
    }
}

// ———————————————————————————— héroe: portada, logo y cronómetro ————————————————————————————

@Composable
private fun HeroeEnJuego(e: Estado, s: Sesion, j: Juego?, modifier: Modifier) {
    val esc = LocalEscala.current
    Box(modifier) {
        if (j != null) Box(Modifier.offset(esc.d(6), esc.d(8)).size(esc.d(206), esc.d(270))
            .graphicsLayer { rotationZ = -3f; shadowElevation = 18f * esc.factor * density; shape = formaHoja(0.02f); clip = true }) {
            CaratulaOrigami(j, Modifier.fillMaxSize())
        }
        val logo = rememberImagen(j?.logo, 800)
        val prop = logo?.let { it.width.toFloat() / it.height.coerceAtLeast(1) }
        val ancho = prop == null || prop >= 2.2f
        Box(Modifier.offset(esc.d(262)).fillMaxSize()) {
            if (logo != null && prop != null && !ancho) {
                // Logo cuadrado o alto: a la izquierda, y los datos a su lado.
                val w = minOf(300f, 260f * prop)
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Image(logo, j?.titulo, Modifier.size(esc.d(w), esc.d(w / prop)), contentScale = ContentScale.Fit)
                    Column(Modifier.padding(start = esc.d(40))) { DatosEnJuego(e, s, j, chico = true) }
                }
            } else Column {
                if (logo != null && prop != null) {
                    val w = minOf(760f, 130f * prop)
                    Image(logo, j?.titulo, Modifier.size(esc.d(w), esc.d(w / prop)), contentScale = ContentScale.Fit)
                } else OTItalica((j?.titulo ?: "En partida").uppercase(), if ((j?.titulo?.length ?: 0) > 20) 46f else 60f, lineas = 2, sombra = Color(0x66000000))
                Box(Modifier.padding(top = esc.d(14))) { DatosEnJuego(e, s, j, chico = false) }
            }
        }
    }
}

@Composable
private fun DatosEnJuego(e: Estado, s: Sesion, j: Juego?, chico: Boolean) {
    val esc = LocalEscala.current
    val c = j?.let { Consolas.porId(it.consolaId) }
    val d = e.datos[s.clave]
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (c != null) Box(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(esc.d(12))).background(OrigamiColor.porcelana)
                .padding(horizontal = esc.d(10), vertical = esc.d(4))) { OT(c.nombre.uppercase(), 14f, color = OrigamiColor.tinta, fam = "mono", peso = FontWeight.SemiBold, traducir = false) }
            OT(listOfNotNull(c?.bonito, j?.let { Origami.emuladorDe(e, it) }?.let { "se abre con $it" }).joinToString(" · "), 16f,
                color = Color(0xFFBFB5A7), fam = "mono", traducir = false, modifier = Modifier.padding(start = esc.d(10)))
        }
        Row(Modifier.padding(top = esc.d(if (chico) 22 else 26)), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(esc.d(if (chico) 26 else 44))) {
            Column {
                OT("ESTA PARTIDA", 14f, color = Color(0xFFBFB5A7), fam = "mono", espaciado = 3.4f)
                Cronometro(s.inicio, if (chico) 68f else 84f, Color(0xFFF7F1E8), conSegundos = true, Modifier.padding(top = esc.d(10)))
            }
            DatoEnJuego(formatoTiempo((d?.tiempo ?: 0L)).ifEmpty { "0 min" }, "EN TOTAL", chico)
            DatoEnJuego("${(d?.sesiones ?: 0) + 1}.ª", "SESIÓN", chico)
        }
    }
}

@Composable
private fun DatoEnJuego(valor: String, etiqueta: String, chico: Boolean) {
    Column {
        OT(valor, if (chico) 30f else 34f, peso = FontWeight.SemiBold, traducir = false)
        OT(etiqueta, 14f, color = Color(0xFF9D9387), fam = "mono", espaciado = 1.2f, modifier = Modifier.padding(top = LocalEscala.current.d(4)))
    }
}

/** El tiempo de esta partida: solo este texto se redibuja cada segundo (no toda la pantalla). */
@Composable
private fun Cronometro(inicio: Long, px: Float, color: Color, conSegundos: Boolean, modifier: Modifier = Modifier) {
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(inicio, conSegundos) {
        while (true) { ahora = System.currentTimeMillis(); delay(if (conSegundos) 1000L else 30_000L) }
    }
    val seg = ((ahora - inicio) / 1000).coerceAtLeast(0)
    fun dos(n: Long) = n.toString().padStart(2, '0')
    val t = if (conSegundos) "${dos(seg / 3600)}:${dos(seg / 60 % 60)}:${dos(seg % 60)}" else "${dos(seg / 3600)}:${dos(seg / 60 % 60)}"
    OT(t, px, modifier, color = color, fam = "mono", peso = FontWeight.Medium, espaciado = -2f, traducir = false)
}

// ———————————————————————————— hojas: tu paso y logros ————————————————————————————

@Composable
private fun HojaPaso(e: Estado, clave: String, modifier: Modifier) {
    val esc = LocalEscala.current
    val paso = e.datos[clave]?.paso.orEmpty()
    Box(modifier.graphicsLayer { shape = formaHoja(0.015f); clip = true }.background(OrigamiColor.porcelana)
        .clickable { Diptico.abrirPaso() }.padding(horizontal = esc.d(32), vertical = esc.d(28))) {
        Column {
            RotuloOrigami("Tu paso", px = 15f, color = Color(0xFF8A7E70))
            OT(paso.ifBlank { "Toca para anotar dónde vas. La próxima vez te lo recuerdo." }, 28f,
                color = if (paso.isBlank()) Color(0xFF8A7E70) else OrigamiColor.tinta, lineas = 3, interlineado = 34f, traducir = paso.isBlank(),
                modifier = Modifier.padding(top = esc.d(18)))
        }
        OT("TOCA PARA EDITAR", 14f, color = Color(0xFF7A6F62), fam = "mono", espaciado = 1f, modifier = Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun HojaLogros(e: Estado, j: Juego?, modifier: Modifier) {
    val esc = LocalEscala.current
    val conCuenta = e.usuarioRA.isNotBlank() && e.claveRA.isNotBlank()
    // Los logros de RetroAchievements de este juego (con cuenta conectada); se piden una vez por partida.
    val logros by produceState<cl.nikalbazu.diptico.data.LogrosJuego?>(null, j?.clave, conCuenta) {
        if (j == null || !conCuenta || OrigamiPrueba.activo || !cl.nikalbazu.diptico.data.Logros.tieneLogros(j.consolaId)) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val id = Diptico.idsRA.getOrPut(j.clave) {
                    cl.nikalbazu.diptico.data.Logros.buscarJuego(Diptico.app, j.consolaId, listOf(j.titulo), e.claveRA)
                } ?: return@runCatching null
                cl.nikalbazu.diptico.data.Logros.deJuego(id, e.usuarioRA, e.claveRA)
            }.onFailure { Fallas.anotar(it) }.getOrNull()
        }
    }
    val d = j?.let { e.datos[it.clave] }
    Box(modifier.graphicsLayer { shape = formaHoja(0.015f); clip = true }.background(OrigamiColor.carbon).padding(horizontal = esc.d(32), vertical = esc.d(28))) {
        val l = logros
        Column {
            RotuloOrigami(if (l != null) "Logros" else "Tu historial", px = 15f)
            if (l != null && l.total > 0) {
                Box(Modifier.padding(top = esc.d(22)).fillMaxWidth().height(esc.d(10)).background(Color(0x1FF4EEE4))) {
                    Box(Modifier.fillMaxWidth(l.ganados.toFloat() / l.total).height(esc.d(10)).background(OrigamiColor.naranja))
                }
                val ultimo = l.logros.filter { it.conseguido }.maxByOrNull { it.ganado }
                OT(ultimo?.titulo ?: "Todavía sin logros en este juego", 20f, peso = FontWeight.Bold, fam = "texto", traducir = ultimo == null,
                    modifier = Modifier.padding(top = esc.d(22)))
                OT("${l.ganados} DE ${l.total}${ultimo?.let { " · EL ÚLTIMO QUE GANASTE" } ?: ""}", 13f, color = Color(0xFF9D9387), fam = "mono", traducir = false,
                    modifier = Modifier.padding(top = esc.d(4)))
            } else {
                OT(formatoTiempo(d?.tiempo ?: 0L), 40f, peso = FontWeight.Bold, traducir = false, modifier = Modifier.padding(top = esc.d(20)))
                OT(if (conCuenta) "Este juego no tiene logros en RetroAchievements." else "Conecta RetroAchievements en tu perfil para ver tus logros aquí.",
                    16f, color = Color(0xFF9D9387), fam = "texto", lineas = 2, modifier = Modifier.padding(top = esc.d(8)))
            }
        }
        OT(if (l != null) "RETROACHIEVEMENTS" else "${d?.sesiones ?: 0} PARTIDAS ANTES", 14f, color = Color(0xFF9D9387), fam = "mono", espaciado = 1f,
            traducir = false, modifier = Modifier.align(Alignment.BottomStart))
    }
}

// ———————————————————————————— DIPPO ————————————————————————————

/** Lo que dice DIPPO según lo que pasa (mismas reglas que la pantalla de siempre). */
private fun consejoEnJuego(e: Estado, s: Sesion, j: Juego?): String {
    val min = ((System.currentTimeMillis() - s.inicio) / 60_000).toInt()
    val reintentos = runCatching { Asistente.reintentos(s.clave) }.getOrDefault(0)
    val paso = e.datos[s.clave]?.paso.orEmpty()
    return when {
        e.extra.dippoCelebra > 0L && System.currentTimeMillis() - e.extra.dippoCelebra < 10_000L && e.extra.dippoLogro.isNotBlank() -> "¡Toma! ${e.extra.dippoLogro}."
        reintentos >= 2 -> "Llevas $reintentos intentos seguidos. ¿Revisamos las guías del juego?"
        e.temporizadorFin > 0L -> "Te aviso para la pausa en ${((e.temporizadorFin - System.currentTimeMillis()).coerceAtLeast(0L) + 59_999) / 60_000} min."
        min >= 90 -> "Llevas ${min / 60} h ${min % 60} min. ¿Una pausa pronto? Estírate un poquito."
        paso.isBlank() -> "¿Anotamos dónde vas? Toca «Mi paso» y la próxima vez te lo recuerdo."
        else -> "¡Aquí estoy! Si te atascas en ${j?.titulo ?: "el juego"}, mira las Guías."
    }
}

@Composable
private fun NotaEnJuego(texto: String, modifier: Modifier) {
    val esc = LocalEscala.current
    Row(modifier.height(esc.d(92)).graphicsLayer { shape = formaHoja(0.02f); clip = true }.background(OrigamiColor.porcelana)) {
        Box(Modifier.width(esc.d(6)).fillMaxSize().background(OrigamiColor.naranja))
        Column(Modifier.padding(start = esc.d(22), end = esc.d(24)).fillMaxSize(), verticalArrangement = Arrangement.Center) {
            OT("DIPPO", 12f, color = Color(0xFF8A7E70), fam = "mono", espaciado = 2.6f, peso = FontWeight.Medium)
            OT(texto, 21f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold, fam = "texto", lineas = 2, modifier = Modifier.padding(top = esc.d(4)))
        }
    }
}

// ———————————————————————————— Más (cajón con fondo desenfocado) ————————————————————————————

@Composable
private fun BoxScope.CajonMas(e: Estado, s: Sesion, cerrar: () -> Unit) {
    val esc = LocalEscala.current
    val nada = remember { MutableInteractionSource() }
    val lista = buildList {
        add(Herramienta(if (e.cronoInicio > 0L) "Pausar cronómetro" else "Cronómetro", if (e.cronoInicio > 0L) "CORRE" else "PARA MEDIR UN TRAMO",
            "M18 32a12 12 0 1 0 0-24 12 12 0 0 0 0 24zM18 13v7l4 3M14 4h8", e.cronoInicio > 0L) { Diptico.alternarCrono() })
        add(Herramienta(if (e.temporizadorFin > 0L) "Quitar aviso" else "Aviso de pausa", "TE AVISO EN ${e.temporizadorMin} MIN",
            "M18 31a12 12 0 1 0 0-24 12 12 0 0 0 0 24zM18 12v7M18 24v.5", e.temporizadorFin > 0L) { Diptico.alternarTemporizador() })
        if (s.displayId == android.view.Display.DEFAULT_DISPLAY) add(Herramienta("Lupa", "AMPLÍA ARRIBA", "M15 25a10 10 0 1 0 0-20 10 10 0 0 0 0 20zM22 22l9 9M11 15h8M15 11v8") {
            cerrar(); Diptico.alternarLupaJuego(s.clave, true)
        })
        add(Herramienta("Ficha del juego", "DATOS Y CAPTURAS", "M7 4h22v28H7zM12 12h12M12 18h12M12 24h8") { cerrar(); Diptico.abrirFichaDe(s.clave, 0) })
        add(Herramienta("Editar juego", "NOMBRE E IMÁGENES", "M26 5l5 5-15 15-6 1 1-6z") { cerrar(); Diptico.abrirEditorJuego(s.clave) })
        add(Herramienta("Guía de botones", "TU MANDO", "M8 12h20a5 5 0 0 1 5 5v4a5 5 0 0 1-5 5H8a5 5 0 0 1-5-5v-4a5 5 0 0 1 5-5zM10 16v6M7 19h6M24 17v.5M27 20v.5") { cerrar(); Diptico.mostrarGuiaBotones() })
        add(Herramienta("Todas las apps", "SE ABREN AQUÍ", "M6 6h9v9H6zM21 6h9v9h-9zM6 21h9v9H6zM21 21h9v9h-9z") { cerrar(); Diptico.abrirApps() })
        add(Herramienta("Apagar esta pantalla", "AHORRA BATERÍA", "M18 4v12M10 9a12 12 0 1 0 16 0") { cerrar(); Diptico.atenuar() })
        add(Herramienta("Marcar como terminada", "TU COLECCIÓN", "M6 19l8 8L30 9") { cerrar(); Diptico.cerrarSesion(preguntar = true) })
    }
    Box(Modifier.matchParentSize().background(Color(0x73101113)).clickable(nada, null, onClick = cerrar))
    Column(
        Modifier.offset(esc.d(60), esc.d(150)).width(esc.d(1120))
            .graphicsLayer { shadowElevation = 40f * esc.factor * density; shape = formaHoja(0.008f); clip = true }
            .background(OrigamiColor.porcelana).clickable(nada, null) {}
            .padding(start = esc.d(44), end = esc.d(44), top = esc.d(40), bottom = esc.d(44)),
    ) {
        RotuloOrigami("Más herramientas", px = 15f, color = Color(0xFF8A7E70))
        OT("¿Qué necesitas?", 40f, color = OrigamiColor.tinta, peso = FontWeight.Bold, modifier = Modifier.padding(top = esc.d(8)))
        Column(Modifier.padding(top = esc.d(30)), verticalArrangement = Arrangement.spacedBy(esc.d(16))) {
            lista.chunked(3).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
                    fila.forEachIndexed { i, h -> TarjetaHerramienta(h, h.activa, oscura = false, Modifier.weight(1f).height(esc.d(112))) }
                    repeat(3 - fila.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
    GuiaOrigami(listOf("B" to "Cerrar"), Modifier.align(Alignment.BottomEnd).offset(x = -esc.d(44), y = -esc.d(40)))
}

// ———————————————————————————— reposo ————————————————————————————

@Composable
private fun BoxScope.ReposoEnJuego(e: Estado, s: Sesion, j: Juego?, rapidas: List<Herramienta>, g: Grabacion) {
    val esc = LocalEscala.current
    Box(Modifier.matchParentSize().background(Color.Black).pointerInput(Unit) { detectTapGestures { Diptico.despertar() } })
    // Arriba, en chico: la hora y, si está grabando, la marca roja.
    Row(Modifier.align(Alignment.TopCenter).padding(top = esc.d(44)), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(esc.d(24))) {
        Reloj(30f, Color(0xFF6E675E))
        if (g.grabando || g.guardando) MarcaGrabando(g, oscura = true)
    }
    // Al centro, el logo del juego (o su nombre si no tiene logo): lo que se ve de reojo mientras juegas.
    Column(Modifier.align(Alignment.TopCenter).padding(top = esc.d(150)).width(esc.d(1080)), horizontalAlignment = Alignment.CenterHorizontally) {
        val logo = rememberImagen(j?.logo, 900)
        Box(Modifier.size(esc.d(1000), esc.d(470)), contentAlignment = Alignment.Center) {
            if (logo != null) {
                val prop = logo.width.toFloat() / logo.height.coerceAtLeast(1)
                // Ancho: hasta 960 de ancho; cuadrado o alto: hasta 440 de alto.
                val w = minOf(960f, 440f * prop)
                Image(logo, j?.titulo, Modifier.size(esc.d(w), esc.d(w / prop)).graphicsLayer { alpha = .92f }, contentScale = ContentScale.Fit)
            } else {
                val t = (j?.titulo ?: "En partida").uppercase()
                OTItalica(t, when { t.length > 34 -> 58f; t.length > 18 -> 74f; else -> 96f }, color = Color(0xFFE9E1D5), lineas = 3, centrado = true)
            }
        }
        val c = j?.let { Consolas.porId(it.consolaId) }
        Row(Modifier.padding(top = esc.d(26)), verticalAlignment = Alignment.CenterVertically) {
            if (c != null) OT(c.nombre.uppercase(), 16f, color = Color(0xFF8C847A), fam = "mono", espaciado = 3f, traducir = false)
            if (c != null) Box(Modifier.padding(horizontal = esc.d(16)).size(esc.d(6)).clip(CircleShape).background(Color(0xFF4A453F)))
            OT("JUGANDO", 16f, color = Color(0xFF8C847A), fam = "mono", espaciado = 3f)
            Cronometro(s.inicio, 22f, Color(0xFFB5AC9F), conSegundos = false, Modifier.padding(start = esc.d(12)))
        }
    }
    OT("TOCA LA PANTALLA PARA ENCENDERLA", 13f, color = Color(0xFF3F3A34), fam = "mono", espaciado = 3f,
        modifier = Modifier.align(Alignment.TopCenter).padding(top = esc.d(818)))
    Row(Modifier.offset(esc.d(60), esc.d(866)).size(esc.d(1120), esc.d(112)), horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
        rapidas.forEachIndexed { i, h ->
            TarjetaHerramienta(h, i == 0, oscura = true, Modifier.weight(1f).fillMaxSize()) { Diptico.despertar(); h.accion() }
        }
    }
}

/** La hora del día (HH:mm, según el formato del equipo). Se redibuja solo al cambiar el minuto. */
@Composable
private fun Reloj(px: Float, color: Color, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val hora by produceState("") {
        val f = android.text.format.DateFormat.getTimeFormat(ctx)
        while (true) {
            value = f.format(java.util.Date())
            delay(60_000L - System.currentTimeMillis() % 60_000L + 50)
        }
    }
    OT(hora, px, modifier, color = color, fam = "mono", peso = FontWeight.Medium, traducir = false)
}
