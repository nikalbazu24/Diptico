package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.remember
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
                // Tu perfil y Editar juego: dos botones aparte, siempre a mano.
                BotonEditarOrigami(e)
                PerfilOrigami(e)
            }
            when {
                e.conTeclado -> {}
                intro.on -> IntroCompania(Modifier.align(Alignment.Center))
                else -> Column(Modifier.offset(esc.d(48), esc.d(128)).width(esc.d(ANCHO - 96f)).height(esc.d(alto - 160f))) {
                    // 3.0.5: abajo cambia según lo de arriba. El juego elegido solo va en el Inicio.
                    val abierto = loAbierto(e, v, sv)
                    when {
                        abierto != null -> TarjetaAbierto(e, abierto, Modifier.fillMaxWidth().weight(1f))
                        sv.ficha != null -> CompaFicha(e, sv, sv.ficha!!, Modifier.fillMaxWidth().weight(1f))
                        v.seccion == 0 -> {
                            TarjetaAhora(e, Modifier.fillMaxWidth().weight(1f))
                            Spacer(Modifier.height(esc.d(26)))
                            AtajosCompania(e, Modifier.fillMaxWidth())
                        }
                        else -> CompaSeccion(e, v, sv, Modifier.fillMaxWidth().weight(1f))
                    }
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
private data class Abierto(val rotulo: String, val titulo: String, val texto: String, val cerrar: () -> Unit, val pregunta: Boolean = false, val perfil: Boolean = false)

private fun loAbierto(e: Estado, v: OrigamiVista, sv: OrigamiSecVista): Abierto? {
    val d = e.dialogo
    return when {
        d != null -> Abierto("Pregunta", d.titulo, "Responde aquí o con A y B.", { Diptico.responderDialogo(false) }, pregunta = true)
        e.extra.edicionPerfil != null && e.panel == Panel.NINGUNO -> Abierto("Tu perfil", "Editando tu perfil", "Muévete con el mando; guarda o cancela aquí.",
            { Diptico.cancelarEdicionPerfil() }, perfil = true)
        e.quedaste -> Abierto("Terminaste de jugar", "¿Dónde quedaste?", "Elige arriba cómo anotarlo.", { Diptico.cerrarQuedaste() })
        e.donde != null -> Abierto("Abrir", "¿Dónde lo abro?", "Elige arriba la pantalla.", { Diptico.cerrarDonde() })
        e.panel == Panel.FICHA && e.extra.editorJuego -> Abierto("Editar juego · ${EditorJuego.formatoActual().nombre}", e.juegosPorClave[e.fichaDe]?.titulo ?: "Editar juego",
            "Desde aquí también lo enmarcas.", { Diptico.cerrarPanel() })
        e.panel != Panel.NINGUNO -> Abierto("Ventana abierta", nombrePanel(e.panel), "Muévete con el mando o toca arriba.", { Diptico.cerrarPanel() })
        v.menu != null -> Abierto("Menú abierto", when (v.menu) { "dippo" -> "Menú de DIPPO"; "perfil", "perfil_logros" -> "Tu perfil"; else -> "Opciones" },
            "Elige arriba con el mando.", { Origami.cerrarMenu() })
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
        // Editando un juego: un control a mano para enmarcar la imagen del formato elegido arriba, y «Listo».
        if (e.panel == Panel.FICHA && e.extra.editorJuego) {
            val clave = e.fichaDe ?: return@Column
            val f = EditorJuego.formatoActual()
            Column(verticalArrangement = Arrangement.spacedBy(esc.d(14))) {
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                    BotonCompania("Imagen…", false, Modifier.weight(1f), px = 28f) { EditorJuego.cambiar { it.copy(pestana = 0, zona = "fuente", fuente = 0) } }
                    BotonCompania("Llenar", false, Modifier.weight(1f), px = 28f) { EditorJuego.usarAccion(clave, "llenar") }
                    BotonCompania("Entera", false, Modifier.weight(1f), px = 28f) { EditorJuego.usarAccion(clave, "entera") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                    BotonCompania("Acercar +", false, Modifier.weight(1f), px = 28f) { EditorJuego.acercar(clave, 1.12f) }
                    BotonCompania("Alejar −", false, Modifier.weight(1f), px = 28f) { EditorJuego.acercar(clave, 1f / 1.12f) }
                    BotonCompania("Centrar", false, Modifier.weight(1f), px = 28f) { EditorJuego.usarAccion(clave, "centrar") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                    BotonCompania("‹ ${Marcos.FORMATOS.getOrNull(Marcos.FORMATOS.indexOf(f) - 1)?.nombre ?: "—"}", false, Modifier.weight(1f), px = 26f) {
                        EditorJuego.proporcionImagen = 0f; EditorJuego.cambiar { it.copy(pestana = 0, fmt = (it.fmt - 1).coerceAtLeast(0)) }
                    }
                    BotonCompania("B · Listo", true, Modifier.weight(1.3f)) { a.cerrar() }
                    BotonCompania("${Marcos.FORMATOS.getOrNull(Marcos.FORMATOS.indexOf(f) + 1)?.nombre ?: "—"} ›", false, Modifier.weight(1f), px = 26f) {
                        EditorJuego.proporcionImagen = 0f; EditorJuego.cambiar { it.copy(pestana = 0, fmt = (it.fmt + 1).coerceAtMost(Marcos.FORMATOS.size - 1)) }
                    }
                }
            }
            return@Column
        }
        val d = e.dialogo
        Row(horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
            if (a.perfil) {
                BotonCompania("B · Cancelar", false, Modifier.weight(1f)) { Diptico.usarEdicionPerfil(FilasEdicion.BOTONES, 1) }
                BotonCompania("Guardar", true, Modifier.weight(1.3f)) { Diptico.usarEdicionPerfil(FilasEdicion.BOTONES, 0) }
            } else if (a.pregunta && d != null) {
                BotonCompania("B · ${d.no}", false, Modifier.weight(1f)) { Diptico.responderDialogo(false) }
                if (!d.mantener) BotonCompania("A · ${d.si}", true, Modifier.weight(1.3f)) { Diptico.responderDialogo(true) }
            } else BotonCompania("B · Cerrar", false, Modifier.weight(1f)) { a.cerrar() }
        }
    }
}

@Composable
private fun BotonCompania(texto: String, principal: Boolean, modifier: Modifier, px: Float = 32f, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Box(
        modifier.height(esc.d(96)).graphicsLayer { shape = formaHoja(.012f); clip = true }
            .background(if (principal) OrigamiColor.naranja else Color(0xFFE6DAC8)).clickable { alTocar() },
        contentAlignment = Alignment.Center,
    ) { OT(texto, px, color = if (principal) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 1) }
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

// ———————————————————————————— según la sección (3.0.5) ————————————————————————————

/** Una hoja de papel para lo de abajo, con su rótulo y su título. */
@Composable
private fun HojaCompa(rotulo: String, titulo: String, modifier: Modifier, contenido: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val esc = LocalEscala.current
    Column(
        modifier.graphicsLayer { shadowElevation = 18f * esc.factor * density; shape = formaHoja(.008f); clip = true }
            .drawWithCache { val pp = pincelPapel(); onDrawBehind { drawRect(OrigamiColor.porcelana); drawRect(pp, alpha = .45f, blendMode = BlendMode.Multiply) } }
            .padding(esc.d(36)),
        verticalArrangement = Arrangement.spacedBy(esc.d(20)),
    ) {
        RotuloOrigami(rotulo, px = 18f, color = Color(0xFF6D6357))
        if (titulo.isNotEmpty()) OTItalica(titulo.uppercase(), if (titulo.length > 24) 44f else 56f, color = OrigamiColor.tinta, lineas = 2)
        contenido()
    }
}

/** Un atajo grande para el pulgar (oscuro; el principal en naranja). */
private data class Toque(val nombre: String, val sub: String = "", val principal: Boolean = false, val accion: () -> Unit)

@Composable
private fun RejillaToques(toques: List<Toque>, columnas: Int = 3, alto: Float = 118f, foco: Int = -1) {
    val esc = LocalEscala.current
    Column(verticalArrangement = Arrangement.spacedBy(esc.d(14))) {
        toques.chunked(columnas).forEach { fila ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                fila.forEach { t ->
                    val enf = toques.indexOf(t) == foco
                    Column(
                        Modifier.weight(1f).height(esc.d(alto)).graphicsLayer { shape = formaHoja(.02f); clip = true }
                            .background(if (t.principal) OrigamiColor.naranja else Color(0xFF2E3033))
                            .then(if (enf) Modifier.border(esc.d(5), OrigamiColor.porcelana, RoundedCornerShape(esc.d(6))) else Modifier)
                            .clickable { t.accion() }
                            .padding(horizontal = esc.d(22), vertical = esc.d(16)),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        OT(t.nombre, 27f, color = if (t.principal) Color(0xFF1A0F08) else TintaClara, peso = FontWeight.Bold, lineas = 1)
                        if (t.sub.isNotEmpty()) OT(t.sub.uppercase(), 14f, color = if (t.principal) Color(0xFF2A160A) else Color(0xFFA39A8C), fam = "mono",
                            lineas = 1, traducir = false)
                    }
                }
                repeat(columnas - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun FichasCompa(titulo: String, opciones: List<Pair<String, String>>, puesta: String, enfocada: String? = null, alTocar: (String) -> Unit) {
    val esc = LocalEscala.current
    Column(verticalArrangement = Arrangement.spacedBy(esc.d(10))) {
        OT(titulo.uppercase(), 15f, color = Color(0xFF6D6357), fam = "mono", espaciado = 2.4f)
        Row(horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
            opciones.forEach { (id, nombre) ->
                val on = id == puesta
                Box(Modifier.height(esc.d(60)).clip(CircleShape).background(if (on) OrigamiColor.tinta else Color(0xFFE3D6C3))
                    .then(if (id == enfocada) Modifier.border(esc.d(4), OrigamiColor.naranja, CircleShape) else Modifier)
                    .clickable { alTocar(id) }.padding(horizontal = esc.d(22)), contentAlignment = Alignment.Center) {
                    OT(nombre, 22f, color = if (on) OrigamiColor.porcelana else OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 1)
                }
            }
        }
    }
}

private fun irASec() = Origami.cambiar { it.copy(zona = "sec") }

/** Acciones del juego que se ve arriba (ficha, universo o colección). */
private fun toquesJuego(e: Estado, j: cl.nikalbazu.diptico.data.Juego, volver: Toque?): List<Toque> {
    val fav = e.datos[j.clave]?.favorito == true
    return listOfNotNull(
        Toque(if (Origami.jugado(e, j)) "Continuar" else "Jugar", j.titulo, principal = true) { OrigamiSec.jugar(j.clave) },
        Toque("Editar", "nombre e imágenes") { Diptico.abrirEditorJuego(j.clave) },
        Toque(if (fav) "Favorito ✓" else "Favorito", if (fav) "quitar" else "marcar") { Diptico.alternarFavorito(j.clave) },
        Toque("Colección", "agregar") { OrigamiSec.objetivo = j.clave; Origami.abrirMenu("coleccion") },
        Toque("Mi paso", "dónde vas") { if (e.juegoSel != j.clave) Diptico.elegirJuego(j.clave); Diptico.abrirPaso() },
        volver,
    )
}

@Composable
private fun CompaFicha(e: Estado, sv: OrigamiSecVista, clave: String, modifier: Modifier) {
    val j = e.juegosPorClave[clave] ?: return
    HojaCompa("Ficha abierta arriba", j.titulo, modifier) {
        Spacer(Modifier.weight(1f))
        // Botones de la ficha con el mando (Jugar, Favorito, Colección, Editar) → su toque aquí abajo.
        val foco = if (sv.fz == "b") when (sv.fi) { 0 -> 0; 1 -> 2; 2 -> 3; 3 -> 1; else -> -1 } else -1
        RejillaToques(toquesJuego(e, j, Toque("Cerrar", "B") { OrigamiSec.cerrarFicha() }), alto = 128f, foco = foco)
    }
}

@Composable
private fun CompaSeccion(e: Estado, v: OrigamiVista, sv: OrigamiSecVista, modifier: Modifier) {
    val esc = LocalEscala.current
    when (v.seccion) {
        1 -> {
            val u = OrigamiSec.universoActual(e)
            if (!sv.dentro) HojaCompa("Universo · ${u?.juegos?.size ?: 0} juegos", u?.nombre ?: "Universos", modifier) {
                OT("Elige un universo arriba o pásalos desde aquí.", 24f, color = Color(0xFF4A433B), fam = "texto", lineas = 2)
                Spacer(Modifier.weight(1f))
                RejillaToques(listOf(
                    Toque("‹ Anterior") { irASec(); OrigamiSec.lr(e, -1) },
                    Toque("Entrar", "${u?.juegos?.size ?: 0} juegos", principal = true) { irASec(); OrigamiSec.entrarUniverso() },
                    Toque("Siguiente ›") { irASec(); OrigamiSec.lr(e, 1) },
                    Toque("Toda tu biblioteca", "todo junto") { OrigamiSec.abrirTodo() },
                    Toque("Buscar", "un juego") { Diptico.abrirBuscar() },
                ), alto = 128f)
            } else {
                val j = OrigamiSec.listaAdentro(e).getOrNull(sv.a)  // también con el foco en la barra
                HojaCompa("${u?.sigla ?: ""} · ${OrigamiSec.listaAdentro(e).size} juegos", j?.titulo ?: "", modifier) {
                    // El foco del mando en la barra (arriba ya no se dibuja en la Thor) se ve aquí, con borde naranja.
                    val nm = OrigamiSec.MODOS.size
                    FichasCompa("Ver como", OrigamiSec.MODOS.map { it to OrigamiSec.NOMBRE_MODO.getValue(it) }, sv.modo,
                        OrigamiSec.MODOS.getOrNull(sv.barra)) { m -> irASec(); OrigamiSec.cambiar { it.copy(modo = m, barra = -1) } }
                    FichasCompa("Mostrar", OrigamiSec.FILTROS.map { it to OrigamiSec.NOMBRE_FILTRO.getValue(it) }, sv.filtro,
                        if (sv.barra >= nm) OrigamiSec.FILTROS.getOrNull(sv.barra - nm) else null) { f -> irASec(); OrigamiSec.cambiar { it.copy(filtro = f, a = 0, barra = -1) } }
                    Spacer(Modifier.weight(1f))
                    if (j != null) RejillaToques(toquesJuego(e, j, Toque("‹ Universos", "salir") { irASec(); OrigamiSec.salirAdentro() }), alto = 104f)
                }
            }
        }
        2 -> {
            val cols = OrigamiSec.colecciones(e)
            val c = cols.getOrNull(sv.c)
            if (!sv.cDentro) HojaCompa(if (c?.auto == true) "Colección automática" else "Tu colección", c?.nombre ?: "Colecciones", modifier) {
                if (c?.id != null) OT("${c.juegos.size} juegos · ${horasCompa(c.juegos.sumOf { e.datos[it.clave]?.tiempo ?: 0L })} jugadas", 26f, color = Color(0xFF4A433B), fam = "texto")
                Spacer(Modifier.weight(1f))
                RejillaToques(listOf(
                    Toque("‹ Anterior") { irASec(); OrigamiSec.lr(e, -1) },
                    Toque(if (c?.id == null) "Crear" else "Abrir", if (c?.id == null) "nueva colección" else "ver los ${c.juegos.size}", principal = true) { irASec(); OrigamiSec.abrirColeccion() },
                    Toque("Siguiente ›") { irASec(); OrigamiSec.lr(e, 1) },
                    Toque("Nueva colección", "teclado abajo") { Diptico.abrirTexto("coleccion_nueva") },
                ), alto = 128f)
            } else {
                val j = OrigamiSec.listaAdentro(e).getOrNull(sv.a)  // también con el foco en la barra
                HojaCompa("${c?.nombre ?: "Colección"} · ${c?.juegos?.size ?: 0} juegos", j?.titulo ?: "", modifier) {
                    Spacer(Modifier.weight(1f))
                    if (j != null) RejillaToques(toquesJuego(e, j, Toque("‹ Colecciones", "salir") { irASec(); OrigamiSec.salirAdentro() }), alto = 128f)
                    else RejillaToques(listOf(Toque("‹ Colecciones", "salir", principal = true) { irASec(); OrigamiSec.salirAdentro() }), alto = 128f)
                }
            }
        }
        3 -> HojaCompa("Tu actividad", "Lo que más juegas", modifier) {
            val top = OrigamiSec.masJugadoTotal(e).take(4)
            val max = top.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
            if (top.isEmpty()) OT("Todavía no hay horas anotadas. Juega algo y aquí aparece.", 24f, color = Color(0xFF4A433B), fam = "texto", lineas = 2)
            top.forEach { (j, s) ->
                Column(verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
                    Row {
                        OT(j.titulo, 24f, color = OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 1, traducir = false, modifier = Modifier.weight(1f))
                        OT(horasCompa(s), 20f, color = Color(0xFF6D6357), fam = "mono", traducir = false)
                    }
                    Box(Modifier.fillMaxWidth().height(esc.d(16)).clip(CircleShape).background(Color(0xFFE3D6C3))) {
                        Box(Modifier.fillMaxWidth(s.toFloat() / max).height(esc.d(16)).clip(CircleShape).background(OrigamiColor.naranja))
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            RejillaToques(listOf(Toque("Ver estadísticas", "todo tu historial", principal = true) { Diptico.abrirEstadisticas() }), columnas = 1, alto = 104f)
        }
        4 -> HojaCompa("Origami Studio", "Personaliza", modifier) {
            Spacer(Modifier.weight(1f))
            RejillaToques(OrigamiSec.CATEGORIAS.mapIndexed { i, cat ->
                val valor = OrigamiSec.opcionesCategoria(cat).firstOrNull { it.first == OrigamiSec.valorCategoria(e, cat) }?.second ?: ""
                Toque(OrigamiSec.nombreCategoria(cat), valor, principal = i == sv.est) {
                    irASec(); OrigamiSec.cambiar { it.copy(est = i, estOpc = -1) }
                }
            }, columnas = 3, alto = 112f)
        }
        else -> HojaCompa("La consola", "Sistema", modifier) {
            val bateria = rememberBateria()
            val libre = remember { runCatching { android.os.StatFs(android.os.Environment.getExternalStorageDirectory().path).availableBytes / (1024L * 1024 * 1024) }.getOrDefault(-1L) }
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(56))) {
                if (bateria in 0..100) DatoCompa("$bateria%", "batería")
                if (libre >= 0) DatoCompa("$libre GB", "libres")
                DatoCompa("${e.juegos.size}", "juegos")
            }
            Spacer(Modifier.weight(1f))
            val fichas = OrigamiSec.fichasSistema()
            RejillaToques(fichas.take(9).mapIndexed { i, s ->
                Toque(s.titulo, "", principal = i == sv.sis) { irASec(); OrigamiSec.cambiar { it.copy(sis = i, sisFila = 0, sisSub = -1, sisOtra = "") } }
            }, columnas = 3, alto = 100f)
        }
    }
}

@Composable
private fun DatoCompa(valor: String, etiqueta: String) {
    Column {
        OT(valor, 44f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false)
        OT(etiqueta, 18f, color = Color(0xFF6D6357), fam = "texto")
    }
}

private fun horasCompa(seg: Long): String = when {
    seg >= 3600 -> "${seg / 3600} h"
    seg >= 60 -> "${seg / 60} min"
    else -> "0 min"
}
