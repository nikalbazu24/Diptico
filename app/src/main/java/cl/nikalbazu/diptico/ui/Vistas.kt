package cl.nikalbazu.diptico.ui

import cl.nikalbazu.diptico.estado.*

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.Animatable
import cl.nikalbazu.diptico.estado.Opcion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import cl.nikalbazu.diptico.audio.Avisos
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Icono
import cl.nikalbazu.diptico.estado.Teclas
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------- Cuadrícula y lista de juegos ----------

/** Una carátula dentro de una celda del mismo tamaño para todas (sin importar la forma de la caja). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Celda(j: Juego, elegido: Boolean, anchoCelda: Float, altoCelda: Float, conTitulo: Boolean = true, alElegir: () -> Unit) {
    TarjetaCaratula(j, elegido, anchoCelda, altoCelda, conTitulo, alElegir)
}

@Composable
internal fun VacioEstante(e: Estado) {
    val esc = LocalEscala.current
    Column(Modifier.fillMaxSize().padding(esc.d(20)), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Texto(
            when {
                e.escaneando -> "Buscando tus juegos…"
                e.busqueda.isNotBlank() -> "Nada con \"${e.busqueda}\""
                e.filtro != "todos" -> "No hay juegos en \"${Diptico.nombreFiltro(e.filtro)}\""
                else -> "Aquí aparecerán tus juegos"
            },
            17f,
        )
        if (e.filtro == "ocultos") Detalle("B · Salir de Ocultos", 14f)
        else if (e.busqueda.isNotBlank() || e.filtro != "todos") Detalle("X quita la búsqueda y los filtros", 14f)
    }
}

// ---------- Buscar ----------

/** Buscar por nombre, con filtros (L1/R1) y orden (L2/R2). Los resultados se eligen con la cruceta. */
@Composable
fun PanelBuscar(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Box(Modifier.fillMaxSize().background(p.fondo2).sinCerrar()) {
        Column(Modifier.fillMaxSize().padding(start = esc.d(14), end = esc.d(14), top = esc.d(12), bottom = esc.d(10))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).height(esc.d(46)).clip(RoundedCornerShape(50)).background(p.superficie)
                        .border(esc.d(2), Uva.copy(alpha = 0.5f), RoundedCornerShape(50)).padding(horizontal = esc.d(14)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconoDiptico(Icono.BUSCAR, p.tenue, 20f, acento = Uva)
                    Spacer(Modifier.width(esc.d(10)))
                    if (e.tecladoPropio) {
                        // Con el teclado de Díptico (más grande y con dictado): el de Android no aparece.
                        Box(Modifier.weight(1f).fillMaxHeight().clickable { Diptico.abrirTexto("buscar_juego", e.busqueda) }, contentAlignment = Alignment.CenterStart) {
                            if (e.busqueda.isEmpty()) Texto("Toca aquí o aprieta X para escribir", 16f, color = p.tenue, peso = FontWeight.Medium, lineas = 1)
                            else Texto(e.busqueda, 17f, peso = FontWeight.Medium, lineas = 1, traducir = false)
                        }
                    } else Box(Modifier.weight(1f)) {
                        BasicTextField(
                            value = e.busqueda,
                            onValueChange = { Diptico.cambiarBusqueda(it) },
                            singleLine = true,
                            textStyle = TextStyle(color = p.tinta, fontSize = esc.s(17), fontFamily = Fredoka, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(Uva),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { }),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { campo ->
                                if (e.busqueda.isEmpty()) Texto("Toca aquí y escribe un nombre", 16f, color = p.tenue, peso = FontWeight.Medium)
                                campo()
                            },
                        )
                    }
                    if (e.busqueda.isNotEmpty()) {
                        Box(Modifier.size(esc.d(28)).clip(CircleShape).clickable { Diptico.cambiarBusqueda("") }, contentAlignment = Alignment.Center) {
                            IconoDiptico(Icono.CERRAR, p.tenue, 14f)
                        }
                    }
                }
                Spacer(Modifier.width(esc.d(10)))
                Detalle("${e.visibles.size}", 15f, color = p.tinta)
            }
            Spacer(Modifier.height(esc.d(10)))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
                if (e.filtro == "ocultos") {
                    Box(Modifier.clip(RoundedCornerShape(50)).fondoBoton(Uva)
                        .clickable { Diptico.salirDeOcultos(cerrarBusqueda = true) }
                        .padding(horizontal = esc.d(12), vertical = esc.d(6))) {
                        Texto("Salir de Ocultos", 13f, color = SobreUva, lineas = 1)
                    }
                }
                Chips(Diptico.FILTROS, e.filtro, { Diptico.nombreFiltro(it) }, Modifier.weight(1f)) { Diptico.elegirFiltro(it) }
            }
            Spacer(Modifier.height(esc.d(6)))
            Chips(Diptico.ORDENES, e.orden, { Diptico.nombreOrden(it) }) { Diptico.elegirOrden(it) }
            Spacer(Modifier.height(esc.d(8)))
            val lista = e.visibles
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val anchoU = maxWidth.value / esc.factor
                val cols = ((anchoU - 8f) / 92f).toInt().coerceAtLeast(3)
                SideEffect { Teclas.columnasBuscar = cols }
                val estado = rememberLazyGridState()
                LaunchedEffect(e.indice) { if (lista.isNotEmpty()) estado.mostrar(e.indice) }
                if (lista.isEmpty()) VacioEstante(e)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols), state = estado, modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(esc.d(8)), verticalArrangement = Arrangement.spacedBy(esc.d(10)),
                ) {
                    itemsIndexed(lista, key = { _, j -> j.clave }) { i, j ->
                        Box(contentAlignment = Alignment.Center) {
                            Celda(j, i == e.indice, 80f, 92f) {
                                Diptico.actualizar { it.copy(indice = i) }
                                Diptico.aceptar()
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(esc.d(6)))
            Pistas("L1 R1" to "Mostrar", "L2 R2" to "Orden", "X" to (if (e.tecladoPropio) "Escribir" else "Limpiar"), "B" to if (e.filtro == "ocultos") "Salir de Ocultos" else "Cerrar")
        }
    }
}

@Composable
private fun Chips(opciones: List<String>, actual: String, nombre: (String) -> String, modifier: Modifier = Modifier, alElegir: (String) -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val fila = rememberLazyListState()
    LaunchedEffect(opciones, actual) { fila.mostrar(opciones.indexOf(actual)) }
    LazyRow(modifier = modifier, state = fila, horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
        items(opciones) { o ->
            val activo = o == actual
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(if (activo) Uva else p.superficie).clickable { alElegir(o) }
                    .padding(horizontal = esc.d(12), vertical = esc.d(6)),
            ) { Texto(nombre(o), 13f, color = if (activo) SobreUva else p.tinta, lineas = 1) }
        }
    }
}

// ---------- Ventana del juego (Y o mantener A) ----------

/**
 * Ventana de opciones del juego: «Mi paso» destacado, cuatro grupos con submenús y «Mover de lugar».
 * Jugar y Ficha ya no están aquí (viven en la vitrina). Con un grupo abierto se ve su lista; B vuelve a la ventana.
 */
@Composable
fun VentanaJuego(e: Estado) {
    if (bisagraActiva(e)) { OpcionesJuegoBis(e); return }
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val j = e.seleccionado ?: return
    val c = Consolas.porId(j.consolaId)
    val opciones = remember(e) { Diptico.opcionesRapido() }
    val grupoAbierto = e.extra.rapidoGrupo
    val sub = remember(e, grupoAbierto) { if (grupoAbierto >= 0) Diptico.opcionesGrupoRapido(grupoAbierto) else emptyList() }
    val tieneMover = opciones.lastOrNull()?.titulo == "Mover de lugar"
    val tienePaso = opciones.firstOrNull()?.titulo == "Mi paso"
    val grupos = opciones.filterIndexed { i, o -> !(i == 0 && tienePaso) && !(i == opciones.lastIndex && tieneMover) }
    val primerGrupo = if (tienePaso) 1 else 0
    Velo {
        val color = colorDe(j.clave)
        Column(
            Modifier.widthIn(max = esc.d(560)).fillMaxHeight(0.94f).anclaRecorrido("panel-juego")
                .superficieApp(lerpColor(p.superficie, color, .12f), RoundedCornerShape(esc.d(26)))
                .sinCerrar().padding(esc.d(14)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (c != null) CajaJuego(j, c, escala = 52f / cajaDe(c).alto)
                Spacer(Modifier.width(esc.d(12)))
                Column(Modifier.weight(1f)) {
                    Etiqueta(if (grupoAbierto >= 0) (grupos.getOrNull(grupoAbierto - 0)?.titulo ?: "") else c?.bonito ?: "", Coral, 11f)
                    Texto(j.titulo, 19f, lineas = 1)
                    val d = e.datos[j.clave]
                    Detalle(
                        listOfNotNull(
                            d?.tiempo?.takeIf { it > 0 }?.let { "${formatoTiempo(it)} jugadas" } ?: "Sin jugar",
                            if (d?.favorito == true) "♥ Favorito" else null,
                        ).joinToString(" · "),
                        12.5f, lineas = 1,
                    )
                }
            }
            Spacer(Modifier.height(esc.d(10)))
            if (grupoAbierto >= 0) {
                val lista = rememberLazyListState()
                LaunchedEffect(e.extra.rapidoSel) { lista.animateScrollToItem((e.extra.rapidoSel - 1).coerceAtLeast(0)) }
                LazyColumn(state = lista, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(5))) {
                    itemsIndexed(sub) { i, o -> TarjetaOpcion(o, i == e.extra.rapidoSel, alto = 46f) { Diptico.elegirSubRapido(i) } }
                }
                Box(Modifier.fillMaxWidth().height(esc.d(40)).padding(top = esc.d(4), start = esc.d(4), end = esc.d(4))) {
                    sub.getOrNull(e.extra.rapidoSel)?.ayuda?.takeIf { it.isNotBlank() }?.let { Detalle(it, 12f, lineas = 2) }
                }
                Pistas("A" to "Elegir", "Cruceta" to "Moverte", "B" to "Volver")
            } else {
                Column(Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
                    if (tienePaso) {
                        val o = opciones.first()
                        val act = e.indice == 0
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(esc.d(18)))
                                .then(if (act) Modifier.fondoBoton(Uva) else Modifier.background(p.fondo2.copy(alpha = 0.7f)))
                                .clickable { Diptico.elegirIndice(0) }.padding(horizontal = esc.d(14), vertical = esc.d(8)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            o.icono?.let { IconoDiptico(it, if (act) SobreUva else p.tinta, 26f, acento = if (act) SobreUva else Coral) }
                            Spacer(Modifier.width(esc.d(12)))
                            Column(Modifier.weight(1f)) {
                                Texto("Mi paso", 16f, color = if (act) SobreUva else p.tinta, lineas = 1)
                                Detalle(o.valor.ifBlank { "Anota dónde quedaste" }, 12.5f, lineas = 1)
                            }
                        }
                    }
                    // Los grupos, de a dos por fila.
                    grupos.chunked(2).forEachIndexed { f, par ->
                        Row(horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
                            par.forEachIndexed { k, o ->
                                val i = primerGrupo + f * 2 + k
                                Column(
                                    Modifier.weight(1f).height(esc.d(58)).clip(RoundedCornerShape(esc.d(16)))
                                        .then(if (e.indice == i) Modifier.fondoBoton(Uva) else Modifier.background(p.fondo2.copy(alpha = 0.7f)))
                                        .clickable { Diptico.elegirIndice(i) }.padding(esc.d(10)),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    val act = e.indice == i
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        o.icono?.let { IconoDiptico(it, if (act) SobreUva else p.tinta, 20f, acento = if (act) SobreUva else Coral) }
                                        Spacer(Modifier.width(esc.d(8)))
                                        Texto(o.titulo, 14f, color = if (act) SobreUva else p.tinta, lineas = 1)
                                    }
                                    Spacer(Modifier.height(esc.d(3)))
                                    Detalle(o.valor, 11.5f, lineas = 1)
                                }
                            }
                            if (par.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    if (tieneMover) TarjetaOpcion(opciones.last(), e.indice == opciones.lastIndex, alto = 40f) { Diptico.elegirIndice(opciones.lastIndex) }
                    Box(Modifier.fillMaxWidth().height(esc.d(32)).padding(horizontal = esc.d(4))) {
                        opciones.getOrNull(e.indice)?.ayuda?.takeIf { it.isNotBlank() }?.let { Detalle(it, 11.5f, lineas = 2) }
                    }
                }
                Spacer(Modifier.height(esc.d(6)))
                Pistas("A" to "Elegir", "Cruceta" to "Moverte", "B" to "Cerrar")
            }
        }
    }
    // El selector del emulador del juego usa la misma lista que Ajustes generales.
    // Se dibuja encima de la ventana rápida y recibe mando y toque sin filtrar al Home.
    if (e.desplegable >= 0) VentanaDesplegable(e)
}

private fun lerpColor(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t)

/**
 * La cortina de arriba, separada como en los teléfonos Samsung o Xiaomi: bajando por la izquierda, tus
 * notificaciones; por la derecha, los ajustes rápidos (Wi-Fi, Bluetooth, brillo, turbo, apps de la consola).
 * Arriba, dos pestañas para pasar de una a otra (L1/R1 o tocándolas). Baja con un rebote suave.
 */
@Composable
fun PanelCentro(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val avisos by Avisos.lista.collectAsState()
    val acciones = remember(e.centroVersion, e.turbo) { Diptico.opcionesCentro() }
    val esAvisos = e.cortina == "avisos"
    val animar = LocalMovimiento.current
    val bajar = remember { Animatable(if (animar) -.12f else 0f) }
    LaunchedEffect(animar) { bajar.animateTo(0f, tween(if (animar) 280 else 0)) }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { Diptico.cerrarPanel() }) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val alto = maxHeight
            Column(
                Modifier.fillMaxWidth().fillMaxHeight(0.94f)
                    .graphicsLayer { translationY = bajar.value * alto.toPx() }
                    .superficieApp(p.fondo2, RoundedCornerShape(bottomStart = esc.d(28), bottomEnd = esc.d(28)))
                    .sinCerrar()
                    .padding(start = esc.d(14), end = esc.d(14), top = esc.d(10), bottom = esc.d(8)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Texto(if (LocalBarraSistema.current) "Centro de control" else rememberHora(), 24f)
                    Spacer(Modifier.width(esc.d(10)))
                    Detalle(cl.nikalbazu.diptico.estado.Idioma.fecha("EEEEdMMMM"), 13.5f, lineas = 1, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(esc.d(8)))
                // Las dos cortinas: notificaciones a la izquierda, ajustes a la derecha (igual que de dónde se bajan).
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(p.superficie.copy(alpha = 0.6f)).padding(esc.d(4)),
                    horizontalArrangement = Arrangement.spacedBy(esc.d(4)),
                ) {
                    PestanaCortina(
                        "Notificaciones" + if (avisos.isNotEmpty()) " · ${avisos.size}" else "", Icono.CAMPANA, esAvisos, Modifier.weight(1f),
                    ) { Diptico.cambiarCortina("avisos") }
                    PestanaCortina("Ajustes rápidos", Icono.AJUSTES, !esAvisos, Modifier.weight(1f)) { Diptico.cambiarCortina("ajustes") }
                }
                Spacer(Modifier.height(esc.d(10)))
                androidx.compose.animation.AnimatedContent(
                    targetState = esAvisos,
                    transitionSpec = {
                        val d = if (targetState) -1 else 1
                        (fadeIn(tween(220)) + androidx.compose.animation.slideInHorizontally(tween(260)) { it / 6 * d }) togetherWith
                            (fadeOut(tween(160)) + androidx.compose.animation.slideOutHorizontally(tween(200)) { -it / 6 * d })
                    },
                    modifier = Modifier.weight(1f),
                    label = "cortina",
                ) { avisosAqui ->
                    if (avisosAqui) ListaAvisos(e, avisos) else GrillaAjustes(e, acciones)
                }
                Spacer(Modifier.height(esc.d(4)))
                // La manija de la cortina
                Box(Modifier.align(Alignment.CenterHorizontally).size(esc.d(46), esc.d(5)).clip(RoundedCornerShape(50)).background(p.tenue.copy(alpha = 0.5f)))
                Spacer(Modifier.height(esc.d(4)))
                if (esAvisos) Pistas("A" to "Abrir", "X" to "Descartar", "Y" to "Borrar todas", "R1" to "Ajustes", "B" to "Cerrar")
                else Pistas("A" to "Usar", "L1" to "Notificaciones", "B" to "Cerrar")
            }
        }
    }
}

/** Una de las dos pestañas de la cortina. */
@Composable
private fun PestanaCortina(texto: String, icono: Icono, activa: Boolean, modifier: Modifier, alPulsar: () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val fondo by animateColorAsState(if (activa) Uva else Color.Transparent, tween(220), label = "pestana")
    Row(
        modifier.clip(RoundedCornerShape(50)).background(fondo).clickable { alPulsar() }.padding(vertical = esc.d(8)),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        IconoDiptico(icono, if (activa) SobreUva else p.tinta, 16f, acento = if (activa) SobreUva else Coral)
        Spacer(Modifier.width(esc.d(6)))
        Texto(texto, 13f, color = if (activa) SobreUva else p.tinta, lineas = 1)
    }
}

/** Los ajustes rápidos en grilla: cada uno cae con su propio rebote, uno tras otro. */
@Composable
private fun GrillaAjustes(e: Estado, acciones: List<Opcion>) {
    val esc = LocalEscala.current
    val filas = acciones.chunked(Diptico.COLUMNAS_CENTRO)
    val estado = rememberLazyListState()
    LaunchedEffect(e.indice) { estado.animateScrollToItem((e.indice / Diptico.COLUMNAS_CENTRO - 1).coerceAtLeast(0)) }
    LazyColumn(state = estado, verticalArrangement = Arrangement.spacedBy(esc.d(6)), modifier = Modifier.fillMaxSize()) {
        itemsIndexed(filas) { f, fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
                for (c in 0 until Diptico.COLUMNAS_CENTRO) {
                    val i = f * Diptico.COLUMNAS_CENTRO + c
                    val o = fila.getOrNull(c)
                    if (o == null) { Spacer(Modifier.weight(1f)); continue }
                    val rebote = remember { Animatable(0f) }
                    LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(60L + i * 25L)
                        rebote.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 420f))
                    }
                    AccesoCentro(
                        o, i == e.indice,
                        Modifier.weight(1f).graphicsLayer {
                            val r = rebote.value
                            alpha = r.coerceIn(0f, 1f)
                            translationY = (1f - r) * -40f * density
                            scaleX = 0.8f + 0.2f * r; scaleY = 0.8f + 0.2f * r
                        },
                    ) { Diptico.elegirIndice(i) }
                }
            }
        }
    }
}

/** Tus notificaciones, a pantalla completa de la cortina. */
@Composable
private fun ListaAvisos(e: Estado, avisos: List<cl.nikalbazu.diptico.audio.Aviso>) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Etiqueta(if (avisos.isEmpty()) "Notificaciones" else "${avisos.size} notificaciones", p.tenue, 12f, Modifier.weight(1f))
            if (avisos.isNotEmpty()) {
                Box(Modifier.clip(RoundedCornerShape(50)).clickable { Avisos.descartarTodas() }.padding(horizontal = esc.d(8), vertical = esc.d(3))) {
                    Texto("Borrar todas", 12.5f, color = Coral)
                }
            }
        }
        Spacer(Modifier.height(esc.d(6)))
        if (!cl.nikalbazu.diptico.audio.Medios.tienePermiso(androidx.compose.ui.platform.LocalContext.current)) {
            Detalle("Para ver tus notificaciones aquí, activa el permiso en Menú › Android.", 14f)
            return
        }
        if (avisos.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconoDiptico(Icono.CAMPANA, p.tenue, 34f, acento = p.tenue)
                    Spacer(Modifier.height(esc.d(8)))
                    Detalle("Todo al día: no tienes notificaciones.", 14f)
                }
            }
            return
        }
        val lista = rememberLazyListState()
        LaunchedEffect(e.indice) { lista.animateScrollToItem((e.indice - 1).coerceAtLeast(0)) }
        LazyColumn(state = lista, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
            itemsIndexed(avisos, key = { _, a -> a.clave }) { k, a ->
                val activo = e.indice == k
                Row(
                    Modifier.fillMaxWidth().animateItem().clip(RoundedCornerShape(esc.d(16))).background(if (activo) Uva else p.superficie.copy(alpha = 0.7f))
                        .clickable { Diptico.abrirAviso(a) }.padding(esc.d(10)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (a.esDippo) Box(Modifier.size(esc.d(34)), contentAlignment = Alignment.Center) { cl.nikalbazu.diptico.bisa.AvatarBisa(esc.d(34).value) }
                    else IconoApp(a.paquete, 34f)
                    Spacer(Modifier.width(esc.d(10)))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Texto(a.app, 11.5f, color = if (activo) SobreUva.copy(alpha = 0.85f) else p.tenue, familia = Nunito, peso = FontWeight.ExtraBold, lineas = 1, modifier = Modifier.weight(1f))
                            Texto(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(a.tiempo)), 11.5f, color = if (activo) SobreUva.copy(alpha = 0.85f) else p.tenue)
                        }
                        if (a.titulo.isNotBlank()) Texto(a.titulo, 14.5f, color = if (activo) SobreUva else p.tinta, lineas = 1)
                        if (a.texto.isNotBlank()) Texto(a.texto, 13f, color = if (activo) SobreUva.copy(alpha = 0.85f) else p.tenue, familia = Nunito, peso = FontWeight.Bold, lineas = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccesoCentro(o: Opcion, activo: Boolean, modifier: Modifier, alPulsar: () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val escala by animateFloatAsState(if (activo) 1.06f else 1f, spring(stiffness = 700f), label = "acceso")
    // Encendido: el acceso se pinta del color verde-agua con un punto; apagado: se ve apagadito.
    val encendido = o.activa == true
    val verde = Color(0xFF2EC4A6)
    Box(modifier.height(esc.d(62)).graphicsLayer { scaleX = escala; scaleY = escala }) {
        Column(
            Modifier.fillMaxSize().clip(RoundedCornerShape(esc.d(18)))
                .then(
                    when {
                        activo -> Modifier.fondoBoton(Uva)
                        encendido -> Modifier.background(verde.copy(alpha = 0.26f)).border(esc.d(1.5f), verde.copy(alpha = 0.8f), RoundedCornerShape(esc.d(18)))
                        else -> Modifier.background(p.superficie.copy(alpha = 0.75f))
                    },
                )
                .clickable { alPulsar() },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            val apagado = o.activa == false
            if (o.paquete != null) IconoApp(o.paquete, 26f)
            else o.icono?.let { IconoDiptico(it, if (activo) SobreUva else if (encendido) verde else p.tinta.copy(alpha = if (apagado) 0.5f else 1f), 21f, acento = if (activo) SobreUva else if (encendido) verde else Coral) }
            Spacer(Modifier.height(esc.d(4)))
            Texto(o.titulo, 11f, color = if (activo) SobreUva else if (apagado) p.tenue else p.tinta, lineas = 1)
        }
        if (o.activa != null) Box(
            Modifier.align(Alignment.TopEnd).padding(esc.d(7)).size(esc.d(8)).clip(CircleShape)
                .background(if (encendido) verde else p.linea),
        )
    }
}

// ---------- Carpetas de juegos ----------

/** Todas tus carpetas de juegos: agregar, quitar y elegir la consola de cada una. */
@Composable
fun PanelCarpetas(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val lista = rememberLazyListState()
    LaunchedEffect(e.indice, e.consolaPara) { lista.mostrar(e.indice) }
    Box(Modifier.fillMaxSize().background(p.fondo2).sinCerrar()) {
        Column(Modifier.fillMaxSize().padding(start = esc.d(14), end = esc.d(14), top = esc.d(12), bottom = esc.d(10))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoDiptico(Icono.CARPETA, p.tinta, 22f, acento = Coral)
                Spacer(Modifier.width(esc.d(10)))
                Texto(
                    if (e.consolaPara >= 0) "¿De qué consola es?" else "Carpetas de juegos", 21f,
                    lineas = 1, modifier = Modifier.weight(1f),
                )
            }
            Detalle(
                if (e.consolaPara >= 0) e.carpetas.getOrNull(e.consolaPara)?.let { Diptico.nombreCarpeta(it) } ?: ""
                else "Agrega todas las que quieras: memoria interna, SD… A cambia la consola, Y la quita.",
                13.5f, lineas = 2,
            )
            Spacer(Modifier.height(esc.d(8)))
            LazyColumn(state = lista, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
                if (e.consolaPara >= 0) {
                    val opciones = listOf<Pair<String, cl.nikalbazu.diptico.data.Consola?>>("Reconocer sola (automático)" to null) + Diptico.consolasElegibles().map { it.bonito to it }
                    itemsIndexed(opciones) { i, (nombre, c) ->
                        val activo = i == e.indice
                        Row(
                            Modifier.fillMaxWidth().height(esc.d(48)).clip(RoundedCornerShape(esc.d(14))).background(if (activo) Uva else p.superficie.copy(alpha = 0.75f))
                                .clickable { Diptico.elegirIndice(i) }.padding(horizontal = esc.d(12)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconoConsola(c, 26f, p.superficie)
                            Spacer(Modifier.width(esc.d(10)))
                            Texto(nombre, 15f, color = if (activo) SobreUva else p.tinta, lineas = 1)
                        }
                    }
                } else {
                    itemsIndexed(e.carpetas) { i, carpeta ->
                        val activo = i == e.indice
                        val c = carpeta.consola?.let { Consolas.porId(it) }
                        Row(
                            Modifier.fillMaxWidth().height(esc.d(58)).clip(RoundedCornerShape(esc.d(16))).background(if (activo) Uva else p.superficie.copy(alpha = 0.75f))
                                .clickable { Diptico.elegirIndice(i) }.padding(horizontal = esc.d(12)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconoDiptico(Icono.CARPETA, if (activo) SobreUva else p.tinta, 24f, acento = if (activo) SobreUva else Coral)
                            Spacer(Modifier.width(esc.d(12)))
                            Column(Modifier.weight(1f)) {
                                Texto(Diptico.nombreCarpeta(carpeta), 15.5f, color = if (activo) SobreUva else p.tinta, lineas = 1)
                                Texto(c?.bonito ?: "Consola automática", 12.5f, color = if (activo) SobreUva.copy(alpha = 0.85f) else p.tenue, familia = Nunito, peso = FontWeight.Bold, lineas = 1)
                            }
                            Box(Modifier.size(esc.d(30)).clip(CircleShape).clickable { Diptico.actualizar { it.copy(indice = i) }; Diptico.quitarCarpeta() }, contentAlignment = Alignment.Center) {
                                IconoDiptico(Icono.BORRAR, if (activo) SobreUva else p.tenue, 18f)
                            }
                        }
                    }
                    item {
                        val activo = e.indice == e.carpetas.size
                        Row(
                            Modifier.fillMaxWidth().height(esc.d(52)).clip(RoundedCornerShape(esc.d(16)))
                                .background(if (activo) Uva else Color.Transparent)
                                .border(esc.d(2), if (activo) Uva else p.linea, RoundedCornerShape(esc.d(16)))
                                .clickable { Diptico.elegirIndice(e.carpetas.size) }.padding(horizontal = esc.d(12)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Texto("+", 22f, color = if (activo) SobreUva else Coral)
                            Spacer(Modifier.width(esc.d(12)))
                            Texto("Agregar carpeta", 15.5f, color = if (activo) SobreUva else p.tinta)
                        }
                    }
                }
            }
            Spacer(Modifier.height(esc.d(6)))
            Pistas("A" to if (e.consolaPara >= 0) "Elegir" else "Consola", "Y" to "Quitar", "B" to "Volver")
        }
    }
}

