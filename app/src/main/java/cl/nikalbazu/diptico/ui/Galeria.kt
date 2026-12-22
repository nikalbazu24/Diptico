package cl.nikalbazu.diptico.ui

import androidx.compose.ui.unit.dp
import cl.nikalbazu.diptico.data.Banda
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.FormaCaja

import cl.nikalbazu.diptico.estado.*

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed as itemsFila
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.Teclas

/** Galería de temas, canciones o colores: pestañas arriba (L1/R1) y todo a la vista para elegir. */
@Composable
fun PanelGaleria(e: Estado, conPrevia: Boolean = false) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val items = remember(e) { Diptico.itemsGaleria(e) }
    if (bisagraActiva(e) && e.galeria == "temas") { TemasBis(e, items, conPrevia); return }
    val pestanas = Diptico.pestanasGaleria(e.galeria)
    val seleccion = items.getOrNull(e.indice)?.takeIf { conPrevia && it.tema != null }
    val vistaLateral = seleccion != null && !esc.angosta
    val (titulo, icono) = when (e.galeria) {
        "capturas_juego", "captura_acciones" -> "Capturas del juego" to Icono.PORTADA
        "variantes_juego" -> "Versión del juego" to Icono.FORMA
        "copias_srm" -> "Copias de RetroArch" to Icono.COPIAR
        "vistas_juegos" -> "Cómo ver tus juegos" to Icono.VISTA
        "logros_dippo" -> "Logros de DIPPO" to Icono.TROFEO
        "personajes" -> "Elige tu personaje" to Icono.PERFIL
        "marcos" -> "Marco de tu foto" to Icono.ESTRELLA
        "titulos" -> "Tu título" to Icono.TROFEO
        "artes" -> "Galería de artes" to Icono.PORTADA
        "vistas_consolas" -> "Cómo ver tus consolas" to Icono.MANDO
        "filtros" -> "Mostrar juegos" to Icono.BUSCAR
        "accesos_cortina" -> "Accesos de la cortina" to Icono.EDITAR
        "orden" -> "Orden de los juegos" to Icono.MENU
        "temas" -> "Temas" to Icono.PALETA
        "importar_temas" -> "Temas del archivo" to Icono.DESCARGA
        "mezclar_tema" -> "Mezclar mi tema" to Icono.PALETA
        "tienda_temas" -> "Tienda de temas" to Icono.PALETA
        "decoraciones" -> "Decoraciones por tema" to Icono.ESTRELLA
        "colores" -> "Mis colores" to Icono.PALETA
        "ia" -> "IA de DIPPO" to Icono.CHISPA
        "cajas" -> "Forma de las cajas" to Icono.FORMA
        "colecciones" -> "Colecciones" to Icono.CARPETA
        else -> "Música" to Icono.MUSICA
    }
    Box(Modifier.fillMaxSize().background(p.fondo2).sinCerrar()) {
        Column(Modifier.fillMaxSize().padding(start = esc.d(14), end = esc.d(14), top = esc.d(12), bottom = esc.d(10))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoDiptico(icono, p.tinta, 22f, acento = Coral)
                Spacer(Modifier.width(esc.d(10)))
                Texto(titulo, 20f, lineas = 1, modifier = Modifier.weight(1f))
                if (e.galeria == "tienda_temas") {
                    // Todo lo de traer temas vive en la tienda: desde un archivo, desde un enlace o aportando uno.
                    AccionTienda("Importar archivo") { Diptico.importarTemaArchivo() }
                    Spacer(Modifier.width(esc.d(8)))
                    AccionTienda("Importar enlace") { Diptico.abrirTexto("tema_enlace") }
                    Spacer(Modifier.width(esc.d(8)))
                    AccionTienda("Aportar un tema") { Diptico.abrirAportesTemas() }
                    Spacer(Modifier.width(esc.d(8)))
                }
                Box(
                    Modifier.size(esc.d(34)).clip(CircleShape).background(p.superficie).clickable { Diptico.cerrarPanel() },
                    contentAlignment = Alignment.Center,
                ) { IconoDiptico(Icono.CERRAR, p.tinta, 16f) }
            }
            if (pestanas.size > 1) {
                Spacer(Modifier.height(esc.d(8)))
                val filaPestanas = rememberLazyListState()
                LaunchedEffect(e.galeriaPestana, pestanas.size) {
                    if (e.galeriaPestana in pestanas.indices) filaPestanas.mostrar(e.galeriaPestana)
                }
                LazyRow(state = filaPestanas, horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
                    itemsFila(pestanas) { i, t ->
                        val activa = i == e.galeriaPestana
                        Box(
                            Modifier.clip(RoundedCornerShape(50)).then(if (activa) Modifier.fondoBoton(Uva) else Modifier.background(p.superficie))
                                .clickable { Diptico.cambiarPestanaGaleria(i - e.galeriaPestana) }
                                .padding(horizontal = esc.d(12), vertical = esc.d(6)),
                        ) { Texto(t, 13f, color = if (activa) SobreUva else p.tinta, lineas = 1) }
                    }
                }
            }
            if (e.galeria == "tienda_temas") {
                Spacer(Modifier.height(esc.d(6)))
                Detalle("Explora e instala temas sin conexión.", 12f, lineas = 2)
            }
            if (e.galeria == "mezclar_tema") {
                Spacer(Modifier.height(esc.d(6)))
                Detalle("Elige un tema para tomar el elemento de esta pestaña. Tus otras elecciones se conservan.", 12f, lineas = 2)
            }
            if (e.galeria == "colores") {
                Spacer(Modifier.height(esc.d(6)))
                Detalle("Lo que elijas se aplica al tiro a toda la interfaz (queda guardado como \"Mi tema\").", 12f, lineas = 2)
            }
            if (e.galeria == "ia") {
                Spacer(Modifier.height(esc.d(6)))
                Detalle("Cada persona usa su propia IA: nadie gasta los créditos de otro al compartir Díptico.", 12f, lineas = 2)
            }
            Spacer(Modifier.height(esc.d(10)))
            val cols = when (e.galeria) {
                "colores" -> if (esc.angosta) 8 else 12
                "temas", "importar_temas", "mezclar_tema", "tienda_temas" -> if (esc.angosta) 2 else 3
                "cajas" -> if (esc.angosta) 3 else 4
                "artes" -> if (esc.angosta) 3 else 4
                "personajes", "marcos" -> if (esc.angosta) 3 else 4
                else -> 1
            }
            SideEffect { Teclas.columnasGaleria = cols }
            val grilla = rememberLazyGridState()
            LaunchedEffect(e.indice, e.galeriaPestana) { if (items.isNotEmpty()) grilla.mostrar(e.indice) }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols), state = grilla, modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(esc.d(if (e.galeria == "colores") 6f else 8f)),
                    verticalArrangement = Arrangement.spacedBy(esc.d(if (e.galeria == "colores") 6f else 8f)),
                    contentPadding = PaddingValues(esc.d(3)),
                ) {
                    itemsIndexed(items, key = { _, it -> it.id + it.nombre }) { i, it ->
                        val activo = i == e.indice
                        when (e.galeria) {
                            "vistas_juegos", "vistas_consolas", "filtros", "orden", "variantes_juego" -> FilaCancion(it, activo, Icono.VISTA, "En uso ✓") { Diptico.elegirIndice(i) }
                            "capturas_juego" -> {
                                val uri = Diptico.imagenCaptura(e, it.id)
                                if (uri == null) FilaCancion(it, activo, Icono.PORTADA) { Diptico.elegirIndice(i) }
                                else MiniCaptura(it.nombre, uri, activo) { Diptico.elegirIndice(i) }
                            }
                            "copias_srm" -> FilaCancion(it, activo, Icono.COPIAR) { Diptico.elegirIndice(i) }
                            "personajes" -> TarjetaPersonaje(e, it, activo) { Diptico.elegirIndice(i) }
                            "marcos" -> TarjetaMarco(e, it, activo) { Diptico.elegirIndice(i) }
                            "artes" -> MiniArte(e, it, activo, e.galeriaPestana == 0) { Diptico.elegirIndice(i) }
                            "captura_acciones" -> FilaCancion(it, activo, Icono.PORTADA) { Diptico.elegirIndice(i) }
                            "colores" -> MuestraColor(it, activo) { Diptico.elegirIndice(i) }
                            // En «temas» (sobre todo los exclusivos, aún bloqueados) el elegido se mueve como un gif: así ves la recompensa.
                            "temas", "importar_temas", "mezclar_tema", "tienda_temas" -> TarjetaTema(it, activo, e.oscuro, animar = activo && e.galeria == "temas" && Estilo.efectosCompletos) {
                                if (conPrevia && it.tema != null && !activo) Diptico.actualizar { estado -> estado.copy(indice = i) }
                                else Diptico.elegirIndice(i)
                            }
                            "decoraciones" -> {
                                if (it.id.startsWith("decor-tema:")) {
                                    FilaCancion(it, activo, if (it.enUso) Icono.ARRIBA else Icono.ABAJO, "") { Diptico.elegirIndice(i) }
                                } else Box(Modifier.padding(start = esc.d(14))) {
                                    FilaCancion(it, activo, if (it.id.startsWith("decor-intensidad:")) Icono.BRILLO else Icono.ESTRELLA,
                                        "Elegido ✓") { Diptico.elegirIndice(i) }
                                }
                            }
                            "ia" -> FilaIA(it, activo) { Diptico.elegirIndice(i) }
                            "cajas" -> TarjetaCaja(e, it, activo) { Diptico.elegirIndice(i) }
                            "colecciones" -> FilaCancion(it, activo, Icono.CARPETA, "Aquí ✓") { Diptico.elegirIndice(i) }
                            "logros_dippo" -> FilaCancion(it, activo, if (it.enUso) Icono.TROFEO else Icono.ESTRELLA, "Ganado 🏆") { Diptico.elegirIndice(i) }
                            "accesos_cortina" -> FilaCancion(it, activo, if (it.enUso) Icono.CHECK else Icono.CERRAR, "Visible") { Diptico.elegirIndice(i) }
                            else -> FilaCancion(it, activo) { Diptico.elegirIndice(i) }
                        }
                    }
                }
                if (vistaLateral && seleccion != null) {
                    VistaPreviaGaleria(e, seleccion, Modifier.fillMaxWidth(.36f).fillMaxHeight())
                }
            }
            if (!vistaLateral && seleccion != null) {
                VistaPreviaGaleria(e, seleccion, Modifier.fillMaxWidth(), compacta = true)
            }
            Spacer(Modifier.height(esc.d(6)))
            Pistas(
                *(when {
                    e.galeria == "ia" -> arrayOf("A" to "Elegir", "Y" to "Sacar la clave", "B" to "Volver")
                    e.galeria == "temas" -> arrayOf("A" to "Usar", "Y" to "Probar 30 s", "X" to "Personalizar", "L1 R1" to "Pestaña", "B" to "Volver")
                    pestanas.size > 1 -> arrayOf("A" to "Elegir", "L1 R1" to "Pestaña", "B" to "Volver")
                    else -> arrayOf("A" to "Elegir", "B" to "Volver")
                }),
            )
        }
    }
}

/** En una pantalla, la vista previa y la acción están junto a la galería. */
@Composable
private fun VistaPreviaGaleria(e: Estado, item: Diptico.ItemGaleria, modifier: Modifier, compacta: Boolean = false) {
    if (e.galeria == "temas" && item.id in WIDGETS_VIVOS) {
        Box(modifier.padding(LocalEscala.current.d(8))) { PreviaWidgetTienda(e, item) }
        return
    }
    val tema = item.tema ?: return
    val esc = LocalEscala.current
    val p = LocalPaleta.current
    val instalando = e.galeria == "tienda_temas" && e.trabajos.any { it.id == "instalar_tema" }
    val accion = when {
        e.galeria != "tienda_temas" -> "Elegir"
        instalando -> "Instalando…"
        item.enUso -> "Usar tema"
        else -> "Instalar"
    }
    val animar = (e.galeria == "decoraciones" || e.galeria == "temas") && Estilo.efectosCompletos
    if (compacta) {
        Row(modifier.padding(top = esc.d(8)), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
            Box(Modifier.width(esc.d(96)).aspectRatio(1.6f).clip(RoundedCornerShape(esc.d(9)))) {
                PreviaTema(tema, e.oscuro, animar = animar)
            }
            Texto(item.nombre, 13f, lineas = 2, modifier = Modifier.weight(1f))
            AccionTienda(accion, principal = true, habilitada = !instalando) { Diptico.aceptar() }
        }
    } else if (e.galeria == "temas") {
        Box(modifier.clip(RoundedCornerShape(esc.d(16))).background(p.superficie).padding(esc.d(10))) {
            VistaTiendaTema(e, item, compacta = true)
        }
    } else {
        Column(modifier.clip(RoundedCornerShape(esc.d(16))).background(p.superficie).padding(esc.d(12)),
            verticalArrangement = Arrangement.spacedBy(esc.d(7))) {
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(esc.d(12)))) {
                PreviaTema(tema, e.oscuro, animar = animar)
            }
            Texto(item.nombre, 16f, lineas = 1)
            if (item.detalle.isNotBlank()) Detalle(item.detalle, 12f, lineas = 3)
            AccionTienda(accion, principal = true, habilitada = !instalando) { Diptico.aceptar() }
        }
    }
}

/** En la pantalla táctil se puede recorrer e instalar desde la vista previa. */
@Composable
internal fun ControlesTiendaTemas(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val entrada = Diptico.temaEnTienda(e)
    val instalado = entrada != null && e.temasPropios.any { it.id == entrada.tema.id }
    val instalando = e.trabajos.any { it.id == "instalar_tema" }
    Column(
        Modifier.fillMaxSize().background(p.fondo2).padding(esc.d(15)),
        verticalArrangement = Arrangement.spacedBy(esc.d(8)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AccionTienda("‹") { Diptico.cambiarPestanaGaleria(-1) }
            Texto(Diptico.pestanasGaleria("tienda_temas")[e.galeriaPestana], 15f,
                modifier = Modifier.weight(1f).padding(horizontal = esc.d(8)), lineas = 1)
            AccionTienda("›") { Diptico.cambiarPestanaGaleria(1) }
            Spacer(Modifier.width(esc.d(8)))
            AccionTienda("Volver") { Diptico.cerrarPanel() }
        }
        if (entrada != null) {
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(esc.d(16)))) {
                PreviaTema(entrada.tema, e.oscuro)
            }
            Texto(entrada.tema.nombre, 18f, lineas = 1)
            Detalle(entrada.tema.descripcion, 12f, lineas = 3)
            if (entrada.tituloPista.isNotBlank()) Detalle("♫ " + entrada.tituloPista, 11f, lineas = 1)
        } else Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(7))) {
            AccionTienda("←") { Diptico.moverIndice(-1) }
            AccionTienda("→") { Diptico.moverIndice(1) }
            Spacer(Modifier.weight(1f))
            if (entrada != null) {
                AccionTienda(if (instalando) "Instalando…" else if (instalado) "Usar tema" else "Instalar",
                    principal = true, habilitada = !instalando) { Diptico.aceptar() }
            }
        }
    }
}

@Composable
private fun AccionTienda(
    etiqueta: String,
    principal: Boolean = false,
    habilitada: Boolean = true,
    accion: () -> Unit,
) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Box(
        Modifier.clip(RoundedCornerShape(esc.d(10)))
            .background(if (principal && habilitada) Uva else p.superficie)
            .clickable(enabled = habilitada, onClick = accion)
            .padding(horizontal = esc.d(10), vertical = esc.d(7)),
        contentAlignment = Alignment.Center,
    ) { Texto(etiqueta, 12f, color = if (principal && habilitada) SobreUva else p.tinta, lineas = 1) }
}

@Composable
private fun TarjetaTema(it: Diptico.ItemGaleria, activo: Boolean, oscuro: Boolean, animar: Boolean = false, alPulsar: () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Column(
        Modifier.clip(RoundedCornerShape(esc.d(16))).background(p.superficie)
            .border(esc.d(if (activo) 3f else if (it.enUso) 2f else 0f), if (activo) Uva else if (it.enUso) Sol else Color.Transparent, RoundedCornerShape(esc.d(16)))
            .clickable { alPulsar() }.padding(esc.d(6)),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(esc.d(12)))) {
            val t = it.tema
            if (t != null) PreviaTema(t, oscuro, animar = animar && animarUnRato(t.id))
            else if (it.id in WIDGETS_VIVOS) {
                // Los widgets de la tienda: su ícono sobre un color propio de cada uno.
                val (c1, c2) = when (it.id) {
                    "dippoPropone" -> Color(0xFFFF9B54) to Color(0xFFFF5D8F); "teExtrana" -> Color(0xFFC08BFF) to Color(0xFF6B4EFF)
                    "tuSemana" -> Color(0xFF5FE0B1) to Color(0xFF2E8FC4); "equipo" -> Color(0xFF7AD7FF) to Color(0xFF3B6BD8)
                    "recuerdo" -> Color(0xFF9AA8FF) to Color(0xFF5A3FA8); "seguir" -> Color(0xFFFFD166) to Color(0xFFFF7A59); else -> Color(0xFFFFB48F) to Color(0xFFE0603A)
                }
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(c1, c2))), contentAlignment = Alignment.Center) {
                    IconoDiptico(cl.nikalbazu.diptico.estado.Widgets.icono(it.id), Color.White, 40f)
                }
            }
            else Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Uva, Coral))), contentAlignment = Alignment.Center) {
                IconoDiptico(Icono.CHISPA, Color.White, 30f)
            }
        }
        Spacer(Modifier.height(esc.d(5)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Texto(it.nombre, 13f, lineas = 1, modifier = Modifier.weight(1f))
            if (it.enUso) Texto("✓", 13f, color = Sol, traducir = false)
        }
        if (it.detalle.isNotBlank()) Detalle(it.detalle, 11f, lineas = 4)
    }
}

@Composable
private fun MuestraColor(it: Diptico.ItemGaleria, activo: Boolean, alPulsar: () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val c = if (it.color == 0L) null else Color(it.color)
    Box(
        Modifier.aspectRatio(1f).clip(RoundedCornerShape(esc.d(10)))
            .background(c ?: p.superficie)
            .border(esc.d(if (activo) 3f else 1f), if (activo) Uva else p.linea, RoundedCornerShape(esc.d(10)))
            .clickable { alPulsar() },
        contentAlignment = Alignment.Center,
    ) {
        if (c == null) Texto("Auto", 10f, lineas = 1)
        if (it.enUso) Texto("✓", 15f, color = if ((c ?: p.superficie).luminance() > 0.5f) Tinta else Color.White, traducir = false)
    }
}

/** Una IA para DIPPO: su sello de color, nombre y en qué estado está. */
@Composable
private fun FilaIA(it: Diptico.ItemGaleria, activo: Boolean, alPulsar: () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val (sello, letra) = selloIA(it.id)
    Row(
        Modifier.fillMaxWidth().height(esc.d(60)).clip(RoundedCornerShape(esc.d(16)))
            .then(if (activo) Modifier.fondoBoton(Uva) else Modifier.background(p.superficie))
            .border(esc.d(if (it.enUso && !activo) 2f else 0f), if (it.enUso && !activo) Sol else Color.Transparent, RoundedCornerShape(esc.d(16)))
            .clickable { alPulsar() }.padding(horizontal = esc.d(12)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(esc.d(38)).clip(RoundedCornerShape(esc.d(11))).background(sello), contentAlignment = Alignment.Center) {
            if (it.id == "local") cl.nikalbazu.diptico.bisa.AvatarBisa(esc.d(30).value)
            else Texto(letra, 17f, color = Color.White, lineas = 1, traducir = false)
        }
        Spacer(Modifier.width(esc.d(12)))
        Column(Modifier.weight(1f)) {
            Texto(it.nombre, 15.5f, color = if (activo) SobreUva else p.tinta, lineas = 1)
            Detalle(it.detalle, 11.5f, color = if (activo) SobreUva.copy(alpha = 0.85f) else p.tenue, lineas = 1)
        }
        if (Diptico.urlClave(it.id) != null) {
            Box(
                Modifier.padding(end = esc.d(6)).clip(RoundedCornerShape(50)).background(if (activo) SobreUva.copy(alpha = 0.2f) else p.fondo)
                    .clickable { Diptico.abrirPaginaClave(it.id) }.padding(horizontal = esc.d(9), vertical = esc.d(4)),
            ) { Texto("Sacar clave ↗", 11f, color = if (activo) SobreUva else p.tinta, lineas = 1) }
        }
        if (it.enUso) Box(Modifier.clip(RoundedCornerShape(50)).background(Sol.copy(alpha = 0.25f)).padding(horizontal = esc.d(8), vertical = esc.d(3))) {
            Texto("En uso", 11f, color = if (activo) SobreUva else p.tinta, lineas = 1)
        }
    }
}

/** Color y letra de cada IA (sin logos de marcas: solo un sello simple). */
fun selloIA(id: String): Pair<Color, String> = when (id) {
    "gemini" -> Color(0xFF4F7DF3) to "G"
    "openai" -> Color(0xFF10A37F) to "C"
    "local" -> Color(0xFF2A2440) to ""
    else -> Uva to "✦"
}

@Composable
private fun FilaCancion(it: Diptico.ItemGaleria, activo: Boolean, icono: Icono = Icono.MUSICA, marca: String = "Sonando", alPulsar: () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Row(
        Modifier.fillMaxWidth().height(esc.d(56)).clip(RoundedCornerShape(esc.d(16)))
            .then(if (activo) Modifier.fondoBoton(Uva) else Modifier.background(p.superficie))
            .clickable { alPulsar() }.padding(horizontal = esc.d(12)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(esc.d(34)).clip(CircleShape).background(if (activo) SobreUva.copy(alpha = 0.2f) else Uva.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            IconoDiptico(icono, if (activo) SobreUva else p.tinta, 18f, acento = if (activo) SobreUva else Coral)
        }
        Spacer(Modifier.width(esc.d(10)))
        Column(Modifier.weight(1f)) {
            Texto(it.nombre, 15f, color = if (activo) SobreUva else p.tinta, lineas = 1)
            if (it.detalle.isNotBlank()) Detalle(it.detalle, 12f, color = if (activo) SobreUva.copy(alpha = 0.8f) else p.tenue, lineas = 1)
        }
        if (it.enUso) Box(Modifier.clip(RoundedCornerShape(50)).background(Sol.copy(alpha = 0.25f)).padding(horizontal = esc.d(8), vertical = esc.d(3))) {
            Texto(marca, 11f, color = if (activo) SobreUva else p.tinta, lineas = 1)
        }
    }
}

@Composable
private fun MiniArte(e: Estado, it: Diptico.ItemGaleria, activo: Boolean, arte: Boolean, alPulsar: () -> Unit) {
    val esc = LocalEscala.current
    val j = remember(it.id, e.juegos) { e.juegos.firstOrNull { g -> g.clave == it.id } }
    val forma = RoundedCornerShape(esc.d(12))
    Box(Modifier.fillMaxWidth().aspectRatio(if (arte) 1.6f else 0.75f).clip(forma)
        .then(if (activo) Modifier.border(esc.d(3), Uva, forma) else Modifier)
        .clickable(onClick = alPulsar)) {
        if (j != null) ArteJuego(j, preferirArte = arte, maxLado = 320, modifier = Modifier.fillMaxSize(), imagen = if (arte) "arte" else "portada")
    }
}

/** Un marco para elegir: la foto con el aro en movimiento; si falta ganarlo, se ve apagado con un candado. */
@Composable
private fun TarjetaMarco(e: Estado, it: Diptico.ItemGaleria, activo: Boolean, alPulsar: () -> Unit) {
    val esc = LocalEscala.current
    val p = LocalPaleta.current
    val bloqueado = it.detalle.startsWith("🔒")
    val forma = RoundedCornerShape(esc.d(18))
    Column(
        Modifier.fillMaxWidth().clip(forma)
            .background(if (activo) Uva.copy(alpha = .22f) else p.superficie)
            .then(if (activo) Modifier.border(esc.d(3), Uva, forma) else Modifier)
            .clickable(onClick = alPulsar).padding(esc.d(8)),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(esc.d(4)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            FotoPerfil(e.extra.perfil, 76f, marco = it.id, modifier = Modifier.graphicsLayer { alpha = if (bloqueado) 0.35f else 1f })
            if (bloqueado) Texto("🔒", 22f, lineas = 1, traducir = false)
        }
        Texto(it.nombre, 13f, lineas = 1, traducir = false)
        if (it.enUso) Texto("Tu marco ✓", 11f, color = Sol, lineas = 1)
    }
}

/** Un personaje para elegir: su cara sobre el color de tu perfil; el elegido lleva el borde de luz. */
@Composable
private fun TarjetaPersonaje(e: Estado, it: Diptico.ItemGaleria, activo: Boolean, alPulsar: () -> Unit) {
    val esc = LocalEscala.current
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(esc.d(18))
    Column(
        Modifier.fillMaxWidth().clip(forma)
            .background(if (activo) Uva.copy(alpha = .22f) else p.superficie)
            .then(if (activo) Modifier.border(esc.d(3), Uva, forma) else Modifier)
            .clickable(onClick = alPulsar).padding(esc.d(8)),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(esc.d(4)),
    ) {
        FotoPerfil(e.extra.perfil, 76f, anillo = it.enUso, personaje = it.id)
        Texto(it.nombre, 13f, lineas = 1, traducir = false)
        if (it.enUso) Texto("Tu personaje ✓", 11f, color = Sol, lineas = 1)
    }
}

@Composable
private fun MiniCaptura(nombre: String, uri: android.net.Uri, activo: Boolean, alPulsar: () -> Unit) {
    val esc = LocalEscala.current
    val p = LocalPaleta.current
    val imagen = rememberImagen(uri, 192)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(14)))
        .background(if (activo) Uva.copy(alpha = .25f) else p.superficie)
        .clickable(onClick = alPulsar).padding(esc.d(8)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
        Box(Modifier.size(esc.d(74), esc.d(46)).clip(RoundedCornerShape(esc.d(8))).background(p.fondo),
            contentAlignment = Alignment.Center) {
            if (imagen != null) androidx.compose.foundation.Image(imagen, null, Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit)
            else IconoDiptico(Icono.PORTADA, p.tenue, 18f)
        }
        Texto(nombre, 14f, lineas = 1)
    }
}

/** En la otra pantalla: cómo queda el tema elegido, en grande (o lo que suena). */
@Composable
fun VistaGaleria(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val it = remember(e) { Diptico.itemsGaleria(e).getOrNull(e.indice) }
    Box(Modifier.fillMaxSize().background(p.fondo).padding(esc.d(30)), contentAlignment = Alignment.Center) {
        when {
            e.galeria == "artes" -> {
                val j = it?.let { item -> e.juegos.firstOrNull { g -> g.clave == item.id } }
                if (j == null) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconoDiptico(Icono.PORTADA, p.tenue, 40f)
                    Spacer(Modifier.height(esc.d(10)))
                    Texto(if (e.galeriaPestana == 0) "Esta carpeta aún no tiene artes" else "Esta carpeta aún no tiene portadas", 22f, lineas = 2)
                    Detalle("Descárgalos en Menú › Portadas.", 14f, lineas = 2)
                } else androidx.compose.animation.Crossfade(j, animationSpec = androidx.compose.animation.core.tween(duracionMovimiento(380)), label = "arte") { g ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(esc.d(22)))) {
                        ArteJuego(g, preferirArte = e.galeriaPestana == 0, maxLado = 1280, modifier = Modifier.fillMaxSize(), imagen = if (e.galeriaPestana == 0) "arte" else "portada")
                        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth()
                            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.7f))))
                            .padding(esc.d(18))) {
                            Column {
                                Texto(g.titulo, 24f, color = androidx.compose.ui.graphics.Color.White, lineas = 2, traducir = false)
                                Detalle(cl.nikalbazu.diptico.data.Consolas.porId(g.consolaId)?.nombre ?: "", 13f, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f), lineas = 1)
                            }
                        }
                    }
                }
            }
            e.galeria in setOf("capturas_juego", "captura_acciones") -> {
                val uri = it?.let { item -> Diptico.imagenCaptura(e, item.id) }
                val imagen = rememberImagen(uri, 1000)
                if (imagen != null) androidx.compose.foundation.Image(imagen, "Captura del juego", Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                else Texto("Elige una captura guardada", 24f, lineas = 2)
            }
            e.galeria in setOf("vistas_juegos", "vistas_consolas") && it != null -> Column(Modifier.fillMaxSize()) {
                Texto(it.nombre, 23f, lineas = 1); Detalle(it.detalle, 12f, lineas = 2); Spacer(Modifier.height(esc.d(12)))
                MiniPantalla(472f, 411f, Modifier.weight(1f).fillMaxWidth()) {
                    val ev = e.copy(panel = cl.nikalbazu.diptico.estado.Panel.NINGUNO, vista = if (e.galeria == "vistas_juegos") it.id else e.vista, vistaConsolas = if (e.galeria == "vistas_consolas") it.id else e.vistaConsolas, enSistemas = e.galeria == "vistas_consolas" && it.id in Diptico.MODOS_ELEGIR)
                    PantallaInferior(ev, 1)
                }
            }
            e.galeria in setOf("filtros", "orden", "variantes_juego", "copias_srm") && it != null -> Column { Texto(it.nombre, 28f); Detalle(it.detalle, 16f) }
            e.galeria == "temas" && it != null && it.id in WIDGETS_VIVOS -> PreviaWidgetTienda(e, it)
            e.galeria == "temas" && it?.tema != null -> VistaTiendaTema(e, it)
            e.galeria in setOf("temas", "importar_temas", "mezclar_tema", "tienda_temas", "decoraciones") && it?.tema != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth(0.8f).aspectRatio(1.6f).clip(RoundedCornerShape(esc.d(26)))) { PreviaTema(it.tema, e.oscuro) }
                Spacer(Modifier.height(esc.d(12)))
                Texto(it.nombre, 26f, lineas = 1)
                if (it.detalle.isNotBlank()) Detalle(it.detalle, 14f, lineas = 4)
            }
            e.galeria == "ia" && it != null -> ExplicaIA(it.id)
            e.galeria == "logros_dippo" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // DIPPO celebra el logro elegido si ya lo ganaste; si no, te anima.
                cl.nikalbazu.diptico.bisa.AvatarBisa(150f, cara = if (it?.enUso == true) CaraDippo.CELEBRANDO else CaraDippo.FELIZ)
                Spacer(Modifier.height(esc.d(14)))
                Texto("${Diptico.logrosDippoGanados()} de ${cl.nikalbazu.diptico.estado.LogrosDippo.LISTA.size} logros", 24f, lineas = 1, traducir = false)
                if (it != null) {
                    Spacer(Modifier.height(esc.d(6)))
                    Texto(it.nombre, 20f, color = if (it.enUso) Sol else p.tinta, lineas = 1)
                    Detalle(it.detalle.removePrefix("✓ "), 14f, lineas = 2)
                }
            }
            e.galeria == "personajes" && it != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FotoPerfil(e.extra.perfil, 190f, personaje = it.id)
                Spacer(Modifier.height(esc.d(14)))
                Texto(it.nombre, 26f, lineas = 1)
                Detalle(if (it.enUso) "Es tu personaje ✓" else "A para elegirlo", 14f, lineas = 1)
            }
            e.galeria == "titulos" && it != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FotoPerfil(e.extra.perfil, 130f)
                Spacer(Modifier.height(esc.d(12)))
                Texto(e.nombre.ifBlank { "Tu nombre" }, 22f, lineas = 1, traducir = e.nombre.isBlank())
                Texto(if (it.id == "ninguno") "Sin título" else "★ ${it.nombre}", 16f, color = Sol, lineas = 1, traducir = false)
                Detalle(if (it.detalle.startsWith("🔒")) it.detalle else if (it.enUso) "Es tu título ✓" else "A para elegirlo", 13f, lineas = 3)
            }
            e.galeria == "marcos" && it != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FotoPerfil(e.extra.perfil, 170f, marco = it.id)
                Spacer(Modifier.height(esc.d(14)))
                Texto(it.nombre, 24f, lineas = 1, traducir = false)
                Detalle(if (it.enUso) "Es tu marco ✓" else it.detalle, 13f, lineas = 3)
            }
            e.galeria == "cajas" && it != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val c = Consolas.porId(e.galeriaConsola)
                val forma = remember(it.id, c) {
                    val f = c?.caja ?: FormaCaja(100f, 120f, 8f, Banda.NINGUNA)
                    val prop = when (it.id) { "alta" -> 0.72f; "cuadrada" -> 1f; "ancha" -> 1.38f; else -> f.ancho / f.alto }
                    val alto = 210f
                    FormaCaja((alto * prop).coerceIn(120f, 260f), alto, f.radio, f.banda)
                }
                Box(
                    Modifier.size(esc.d(forma.ancho), esc.d(forma.alto))
                        .clip(RoundedCornerShape(esc.d(forma.radio)))
                        .background(Brush.linearGradient(listOf(c?.color ?: Uva, Color(0xFF141526))))
                        .border(2.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(esc.d(forma.radio))),
                    contentAlignment = Alignment.Center,
                ) {
                    if (c != null) IconoConsola(c, 58f, Color.Transparent)
                }
                Spacer(Modifier.height(esc.d(14)))
                Texto(it.nombre, 24f, lineas = 1)
                Detalle(if (it.enUso) "Forma actual ✓" else "A arriba para aplicar esta forma", 14f, lineas = 1)
            }
            e.galeria == "colores" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth(0.8f).aspectRatio(1.6f).clip(RoundedCornerShape(esc.d(26)))) { PreviaTema(cl.nikalbazu.diptico.ui.Estilo.tema, e.oscuro) }
                Spacer(Modifier.height(esc.d(12)))
                Texto("Así se ve tu interfaz", 22f, lineas = 1)
                Detalle(Diptico.pestanasGaleria("colores").getOrNull(e.galeriaPestana) ?: "", 15f, lineas = 1)
            }
            else -> Box(Modifier.fillMaxWidth(0.7f).aspectRatio(1.6f).clip(RoundedCornerShape(esc.d(26)))) { PreviaMusica(e) }
        }
    }
}


/** En la otra pantalla: qué es cada IA, lo bueno, lo no tan bueno y cómo conseguirla. */
@Composable
fun ExplicaIA(id: String) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val (sello, letra) = selloIA(id)
    val (titulo, bueno, malo, como) = when (id) {
        "local" -> listOf(
            "En tu consola", "Gratis para siempre, sin internet y privada: nada sale de tu consola.",
            "Es más simple que las de la nube, no busca guías en internet y ocupa 1,6 GB.",
            "Elígela y se baja sola. Puedes seguir usando Díptico mientras baja.",
        )
        "gemini" -> listOf(
            "Gemini · Google", "Muy lista, rápida y con un nivel gratis: basta tu cuenta de Google. Puede buscar en internet.",
            "El nivel gratis tiene un límite de preguntas por día. Necesita internet.",
            "Entra a aistudio.google.com/apikey con tu cuenta de Google, toca \"Create API key\", cópiala y pégala aquí.",
        )
        "openai" -> listOf(
            "ChatGPT · OpenAI", "Muy lista y conocida. Puede buscar en internet.",
            "Se paga por uso con saldo en tu cuenta de OpenAI (la suscripción ChatGPT Plus no sirve para esto).",
            "Entra a platform.openai.com/api-keys, crea una clave, agrega saldo en Billing y pégala aquí.",
        )
        else -> listOf(
            "Automático", "Díptico elige solo: primero la IA de tu consola y, si no está, la primera IA de la nube con clave.",
            "Si no tienes ninguna lista, DIPPO te pedirá elegir una.",
            "Ideal si compartes Díptico: cada persona usa lo que tenga.",
        )
    }
    Column(Modifier.fillMaxWidth(0.86f), verticalArrangement = Arrangement.spacedBy(esc.d(12))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(esc.d(60)).clip(RoundedCornerShape(esc.d(16))).background(sello), contentAlignment = Alignment.Center) {
                if (id == "local") cl.nikalbazu.diptico.bisa.AvatarBisa(esc.d(48).value)
                else Texto(letra, 28f, color = Color.White, lineas = 1, traducir = false)
            }
            Spacer(Modifier.width(esc.d(16)))
            Texto(titulo, 28f, lineas = 1)
        }
        @Composable
        fun Fila(icono: Icono, color: Color, etiqueta: String, texto: String) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(16))).background(p.superficie).padding(esc.d(14)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(esc.d(36)).clip(CircleShape).background(color.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                    IconoDiptico(icono, color, 18f, acento = color)
                }
                Spacer(Modifier.width(esc.d(12)))
                Column(Modifier.weight(1f)) {
                    Etiqueta(etiqueta, color, 11f)
                    Detalle(texto, 14f, color = p.tinta, lineas = 3)
                }
            }
        }
        Fila(Icono.CHECK, Color(0xFF2EC4A6), "Lo bueno", bueno)
        Fila(Icono.INFO, Coral, "A tener en cuenta", malo)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Fila(Icono.CLAVE, Sol, "Cómo tenerla", como) }
            Diptico.urlClave(id)?.let { url ->
                Spacer(Modifier.width(esc.d(12)))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CodigoQR(url, 70f)
                    Spacer(Modifier.height(esc.d(4)))
                    Detalle("Escanéalo", 11f, lineas = 1)
                }
            }
        }
    }
}


/** Una forma de caja dibujada con la portada de un juego de esa consola, centrada en la forma. */
@Composable
private fun TarjetaCaja(e: Estado, it: Diptico.ItemGaleria, activo: Boolean, alPulsar: () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val cid = e.galeriaConsola
    val c = cl.nikalbazu.diptico.data.Consolas.porId(cid)
    val j = e.juegos.firstOrNull { j -> j.consolaId == cid && (e.seleccionado?.consolaId != cid || j.clave == e.seleccionado?.clave) } ?: e.seleccionado
    Column(
        Modifier.clip(RoundedCornerShape(esc.d(16))).background(p.superficie)
            .border(esc.d(if (activo) 3f else if (it.enUso) 2f else 0f), if (activo) Uva else if (it.enUso) Sol else Color.Transparent, RoundedCornerShape(esc.d(16)))
            .clickable { alPulsar() }.padding(esc.d(8)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(esc.d(118)), contentAlignment = Alignment.Center) {
            if (c != null && j != null) {
                val formas = e.formas + (cid to ((e.formas[cid] ?: cl.nikalbazu.diptico.estado.FormaCfg()).copy(forma = it.id, tam = 1f)))
                androidx.compose.runtime.CompositionLocalProvider(LocalFormas provides formas) {
                    val base = cajaDe(c)
                    CajaJuego(j, c, escala = minOf(110f / base.alto, 120f / base.ancho))
                }
            }
        }
        Spacer(Modifier.height(esc.d(6)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Texto(it.nombre, 12.5f, lineas = 1)
            if (it.enUso) { Spacer(Modifier.width(esc.d(4))); Texto("✓", 12.5f, color = Sol, traducir = false) }
        }
    }
}



/** La vista previa de un widget de la tienda: el widget de verdad, con tus datos, en su tamaño. */
@Composable
internal fun PreviaWidgetTienda(e: Estado, item: Diptico.ItemGaleria) {
    val esc = LocalEscala.current
    val w = e.widgets.firstOrNull { it.tipo == item.id } ?: cl.nikalbazu.diptico.estado.Widget(item.id, 0, 0, 3, 2)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
        Texto(item.nombre, 22f, lineas = 1)
        Detalle(item.detalle, 13f, lineas = 2)
        Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = esc.d(6)), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxHeight(if (w.al >= 2) 0.9f else 0.45f).aspectRatio(w.an.toFloat() / w.al.coerceAtLeast(1) * 1.15f, matchHeightConstraintsFirst = true)) {
                androidx.compose.runtime.CompositionLocalProvider(LocalWidget provides w) { ContenidoWidget(e, w, w.an, w.al) }
            }
        }
        Detalle("A: ${if (item.enUso) "quitar de tu inicio" else "poner en tu inicio"} · Para moverlo o cambiar su tamaño, mantén presionado en el inicio", 11.5f, lineas = 2)
    }
}
