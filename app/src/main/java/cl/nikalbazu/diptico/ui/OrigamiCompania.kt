package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.estado.*

/*
 * La Thor con Origami (desde la 3.0.2): la pantalla de arriba (6", 16:9) muestra Origami ENTERO, igual que una consola de
 * una pantalla. La de abajo (3,92", casi cuadrada: 1240 × 1080) es la COMPAÑERA: lo elegido en grande, atajos para el
 * pulgar, el teclado cuando escribes y botones grandes para responder o cerrar lo que esté abierto arriba.
 * Todo se dibuja en un lienzo de 1240 × 1080, la proporción real de esa pantalla.
 */

/** true en la pantalla de arriba de la Thor cuando muestra Origami entero (el teclado se va a la de abajo). */
val LocalThorArriba = staticCompositionLocalOf { false }

private const val ANCHO = 1240f
private const val ALTO = 1080f
private val Tenue = Color(0xFFBFB5A7)
private val TintaClara = Color(0xFFF4EEE4)

@Composable
fun CompaneraOrigami(e: Estado, miPantalla: Int) {
    val v by Origami.vista.collectAsState()
    val sv by OrigamiSec.vista.collectAsState()
    val intro by OrigamiIntro.vista.collectAsState()
    Box(Modifier.fillMaxSize().testTag("origami-compania")) {
        LienzoBoceto(ANCHO, ALTO, fondo = OrigamiColor.grafito) {
            val esc = LocalEscala.current
            val alto = LocalAltoLienzo.current
            FondoOrigami(Modifier.fillMaxSize(), abajo = true)
            MarcaOrigami(Modifier.offset(esc.d(48), esc.d(34)))
            Row(Modifier.align(Alignment.TopEnd).offset(x = -esc.d(44), y = esc.d(26)), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
                EstadoSistemaOrigami()
                PerfilOrigami(e)
            }
            when {
                e.conTeclado -> {}
                intro.on -> IntroCompania(Modifier.align(Alignment.Center))
                else -> Column(Modifier.offset(esc.d(48), esc.d(128)).width(esc.d(ANCHO - 96f)).height(esc.d(alto - 160f))) {
                    val abierto = loAbierto(e, v, sv)
                    if (abierto != null) TarjetaAbierto(e, abierto, Modifier.fillMaxWidth().weight(1f))
                    else TarjetaAhora(e, Modifier.fillMaxWidth().weight(1f))
                    Spacer(Modifier.height(esc.d(26)))
                    AtajosCompania(e, Modifier.fillMaxWidth())
                }
            }
        }
        // Escribiendo: el texto se ve arriba y el teclado va aquí, donde están los pulgares.
        if (e.conTeclado) TecladoDiptico(e)
        if (e.protector) Protector(e, Rol.INFERIOR)
        if (e.extra.carga != null) PantallaCarga(e, miPantalla, unica = false)
    }
}

/** Lo que está abierto arriba (para mostrarlo aquí con un botón grande de cerrar), o null si se está en el Inicio. */
private data class Abierto(val rotulo: String, val titulo: String, val texto: String, val cerrar: () -> Unit, val pregunta: Boolean = false)

private fun loAbierto(e: Estado, v: OrigamiVista, sv: OrigamiSecVista): Abierto? {
    val d = e.dialogo
    return when {
        d != null -> Abierto("Pregunta", d.titulo, "Responde aquí o con A y B.", { Diptico.responderDialogo(false) }, pregunta = true)
        e.quedaste -> Abierto("Terminaste de jugar", "¿Dónde quedaste?", "Elige arriba cómo anotarlo.", { Diptico.cerrarQuedaste() })
        e.donde != null -> Abierto("Abrir", "¿Dónde lo abro?", "Elige arriba la pantalla.", { Diptico.cerrarDonde() })
        e.panel == Panel.FICHA && e.extra.editorJuego -> Abierto("Editar juego", e.juegosPorClave[e.fichaDe]?.titulo ?: "Editar juego",
            "O toca aquí lo que quieras cambiar.", { Diptico.cerrarPanel() })
        e.panel != Panel.NINGUNO -> Abierto("Ventana abierta", nombrePanel(e.panel), "Muévete con el mando o toca arriba.", { Diptico.cerrarPanel() })
        v.menu != null -> Abierto("Menú abierto", when (v.menu) { "dippo" -> "Menú de DIPPO"; "perfil", "perfil_logros" -> "Tu perfil"; else -> "Opciones" },
            "Elige arriba con el mando.", { Origami.cerrarMenu() })
        sv.ficha != null -> Abierto("Ficha", e.juegosPorClave[sv.ficha]?.titulo ?: "Ficha del juego", "Lee los detalles arriba.", { OrigamiSec.cerrarFicha() })
        else -> null
    }
}

private fun nombrePanel(p: Panel): String = when (p) {
    Panel.BUSCAR -> "Buscar"
    Panel.APPS -> "Tus apps"
    Panel.PASO -> "Mi paso"
    Panel.CLAVE -> "Escribir"
    Panel.FICHA -> "Ficha del juego"
    Panel.CARPETAS -> "Carpetas"
    Panel.ESTADISTICAS -> "Estadísticas"
    Panel.IMAGENES -> "Imágenes"
    Panel.GALERIA -> "Galería"
    Panel.ESTUDIO -> "Estudio"
    Panel.PORTS -> "Ports"
    else -> "Una ventana"
}

/** El juego elegido en grande: carátula, nombre, cuánto llevas, tu paso y el botón de jugar. */
@Composable
private fun TarjetaAhora(e: Estado, modifier: Modifier) {
    val esc = LocalEscala.current
    val j = Origami.destacado(e)
    Row(
        modifier.graphicsLayer { shadowElevation = 18f * esc.factor * density; shape = formaHoja(.008f); clip = true }
            .drawWithCache { val pp = pincelPapel(); onDrawBehind { drawRect(OrigamiColor.porcelana); drawRect(pp, alpha = .45f, blendMode = BlendMode.Multiply) } }
            .padding(esc.d(34)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (j == null) {
            Column {
                RotuloOrigami("Tu biblioteca", px = 18f, color = Color(0xFF6D6357))
                OTItalica("AÚN NO HAY JUEGOS", 56f, color = OrigamiColor.tinta, modifier = Modifier.padding(top = esc.d(12)))
                OT("Agrega la carpeta de tus juegos en Sistema › Biblioteca.", 26f, color = Color(0xFF4A433B), fam = "texto", lineas = 2,
                    modifier = Modifier.padding(top = esc.d(10)))
            }
            return@Row
        }
        Box(Modifier.width(esc.d(250)).fillMaxHeight().graphicsLayer { shadowElevation = 10f * esc.factor * density; shape = formaHoja(.02f); clip = true }) {
            CaratulaOrigami(j, Modifier.fillMaxSize())
        }
        Column(Modifier.padding(start = esc.d(34)).weight(1f).fillMaxHeight()) {
            RotuloOrigami(if (Origami.jugado(e, j)) "Continuar jugando" else "Elegido", px = 18f, color = Color(0xFF6D6357))
            OT(j.titulo, if (j.titulo.length > 26) 42f else 50f, color = OrigamiColor.tinta, peso = FontWeight.Bold, espaciado = -.6f, lineas = 2,
                traducir = false, modifier = Modifier.padding(top = esc.d(10)))
            val c = Consolas.porId(j.consolaId)
            OT(listOfNotNull(c?.bonito, Origami.emuladorDe(e, j)).joinToString(" · "), 21f, color = Color(0xFF6D6357), fam = "mono", lineas = 1,
                traducir = false, modifier = Modifier.padding(top = esc.d(6)))
            val d = e.datos[j.clave]
            val seg = d?.tiempo ?: 0L  // segundos
            val horas = seg / 3600.0
            Row(Modifier.padding(top = esc.d(18)), horizontalArrangement = Arrangement.spacedBy(esc.d(40))) {
                DatoAhora(if (horas >= 1) "%.1f h".format(horas) else "${seg / 60} min", "jugado")
                DatoAhora(if (d?.favorito == true) "Sí" else "No", "favorito")
            }
            Spacer(Modifier.weight(1f))
            val paso = d?.paso.orEmpty()
            // Tu próximo paso (o la invitación a anotarlo).
            Column(Modifier.padding(bottom = esc.d(20)).fillMaxWidth().background(Color(0x14221F1C)).padding(horizontal = esc.d(20), vertical = esc.d(14))) {
                OT("TU PRÓXIMO PASO", 15f, color = Color(0xFF8A7E70), fam = "mono", espaciado = 2f)
                OT(paso.ifBlank { "Aún no anotas dónde vas: toca «Mi paso»." }, 24f, color = OrigamiColor.tinta,
                    peso = if (paso.isBlank()) FontWeight.Medium else FontWeight.SemiBold, fam = "texto", lineas = 2, traducir = paso.isBlank(),
                    modifier = Modifier.padding(top = esc.d(4)))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(18)), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.height(esc.d(84)).clip(CircleShape).background(OrigamiColor.naranja)
                        .clickable { if (e.juegoSel != j.clave) Diptico.elegirJuego(j.clave); Diptico.jugar() }.padding(horizontal = esc.d(40)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconoOrigami("jugar", 32f, Color(0xFF1A0F08))
                    OT(if (Origami.jugado(e, j)) "Continuar" else "Jugar", 32f, color = Color(0xFF1A0F08), peso = FontWeight.Bold,
                        modifier = Modifier.padding(start = esc.d(16)))
                }
                // El editor del juego (nombre, portada, logo, imágenes, emulador, música…) se abre arriba.
                Row(
                    Modifier.height(esc.d(84)).clip(CircleShape).border(esc.d(3), OrigamiColor.tinta, CircleShape)
                        .clickable { Diptico.abrirEditorJuego(j.clave) }.padding(horizontal = esc.d(34)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconoOrigami("M26 5l5 5-15 15-6 1 1-6z", 28f, OrigamiColor.tinta)
                    OT("Editar", 30f, color = OrigamiColor.tinta, peso = FontWeight.Bold, modifier = Modifier.padding(start = esc.d(12)))
                }
            }
        }
    }
}

@Composable
private fun DatoAhora(valor: String, etiqueta: String) {
    val esc = LocalEscala.current
    Column {
        OT(valor, 34f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false)
        OT(etiqueta.uppercase(), 15f, color = Color(0xFF8A7E70), fam = "mono", espaciado = 2f, modifier = Modifier.padding(top = esc.d(2)))
    }
}

/** Algo abierto arriba: qué es y botones grandes para cerrarlo (o responder, si es una pregunta). */
@Composable
private fun TarjetaAbierto(e: Estado, a: Abierto, modifier: Modifier) {
    val esc = LocalEscala.current
    Column(
        modifier.graphicsLayer { shadowElevation = 18f * esc.factor * density; shape = formaHoja(.008f); clip = true }
            .drawWithCache { val pp = pincelPapel(); onDrawBehind { drawRect(OrigamiColor.porcelana); drawRect(pp, alpha = .45f, blendMode = BlendMode.Multiply) } }
            .padding(esc.d(40)),
    ) {
        RotuloOrigami(a.rotulo, px = 18f, color = Color(0xFF6D6357))
        OTItalica(a.titulo.uppercase(), 58f, color = OrigamiColor.tinta, lineas = 2, modifier = Modifier.padding(top = esc.d(12)))
        OT("Está abierto en la pantalla de arriba. ${a.texto}", 25f, color = Color(0xFF4A433B), fam = "texto", lineas = 2,
            modifier = Modifier.padding(top = esc.d(12)))
        Spacer(Modifier.weight(1f))
        // Editando un juego: lo que más se cambia, a un toque desde abajo, y «Listo».
        if (e.panel == Panel.FICHA && e.extra.editorJuego) {
            val ops = Diptico.opcionesFicha()
            @Composable fun Rapido(t: String, m: Modifier) {
                val i = ops.indexOfFirst { it.titulo == t }
                BotonCompania(t, false, m) { if (i >= 0) { Diptico.actualizar { it.copy(indice = i) }; Diptico.usarOpcionEditor(i) } }
            }
            Column(verticalArrangement = Arrangement.spacedBy(esc.d(16))) {
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
                    Rapido("Nombre", Modifier.weight(1f)); Rapido("Portada", Modifier.weight(1f)); Rapido("Imagen grande", Modifier.weight(1.25f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
                    Rapido("Logo", Modifier.weight(1f))
                    BotonCompania("B · Listo", true, Modifier.weight(2.3f)) { a.cerrar() }
                }
            }
            return@Column
        }
        val d = e.dialogo
        Row(horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
            if (a.pregunta && d != null) {
                BotonCompania("B · ${d.no}", false, Modifier.weight(1f)) { Diptico.responderDialogo(false) }
                if (!d.mantener) BotonCompania("A · ${d.si}", true, Modifier.weight(1.3f)) { Diptico.responderDialogo(true) }
            } else BotonCompania("B · Cerrar", false, Modifier.weight(1f)) { a.cerrar() }
        }
    }
}

@Composable
private fun BotonCompania(texto: String, principal: Boolean, modifier: Modifier, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Box(
        modifier.height(esc.d(96)).graphicsLayer { shape = formaHoja(.012f); clip = true }
            .background(if (principal) OrigamiColor.naranja else Color(0xFFE6DAC8)).clickable { alTocar() },
        contentAlignment = Alignment.Center,
    ) { OT(texto, 32f, color = if (principal) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold) }
}

/** Seis atajos grandes para el pulgar, en dos filas de tres. */
@Composable
private fun AtajosCompania(e: Estado, modifier: Modifier) {
    val esc = LocalEscala.current
    val j = Origami.destacado(e)
    val fav = j?.let { e.datos[it.clave]?.favorito } == true
    val atajos = listOf(
        Triple("buscar", "Buscar") { Diptico.abrirBuscar() },
        Triple("M5 5h11v11H5zM20 5h11v11H20zM5 20h11v11H5zM20 20h11v11H20z", "Tus apps") { Diptico.abrirApps() },
        Triple("M26 5l5 5-15 15-6 1 1-6z", "Mi paso") { if (j != null) { if (e.juegoSel != j.clave) Diptico.elegirJuego(j.clave); Diptico.abrirPaso() } },
        Triple("ficha", "Ficha") { Origami.usarRapida(1) },
        Triple(if (fav) "favoritoLleno" else "favorito", if (fav) "Favorito" else "A favoritos") { Origami.usarRapida(0) },
        Triple("M18 5c6 0 10 4 10 10v6c0 2-1 3-2 4l1 6-4-3-2 3-3-4-3 4-2-3-4 3 1-6c-1-1-2-2-2-4v-6c0-6 4-10 10-10z", "DIPPO") { Origami.abrirMenu("dippo") },
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(esc.d(20))) {
        atajos.chunked(3).forEach { fila ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
                fila.forEach { (ic, nombre, accion) ->
                    Row(
                        Modifier.weight(1f).height(esc.d(132))
                            .graphicsLayer { shadowElevation = 8f * esc.factor * density; shape = formaHoja(.02f); clip = true }
                            .background(Color(0xFF2E3033)).clickable { accion() }.padding(horizontal = esc.d(28)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconoOrigami(ic, 46f, OrigamiColor.naranja)
                        OT(nombre, 30f, color = TintaClara, peso = FontWeight.SemiBold, lineas = 1, modifier = Modifier.padding(start = esc.d(20)))
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroCompania(modifier: Modifier) {
    val esc = LocalEscala.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        OTItalica("BIENVENIDO A ORIGAMI", 64f)
        OT("Sigue la introducción en la pantalla de arriba.", 28f, color = Tenue, fam = "texto", modifier = Modifier.padding(top = esc.d(18)))
        Row(Modifier.padding(top = esc.d(40)), horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
            BotonCompania("B · Volver", false, Modifier.width(esc.d(300))) { OrigamiIntro.anterior() }
            BotonCompania("A · Seguir", true, Modifier.width(esc.d(360))) { OrigamiIntro.siguiente() }
        }
    }
}
