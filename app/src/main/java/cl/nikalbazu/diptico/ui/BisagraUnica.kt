package cl.nikalbazu.diptico.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*

/*
 * Bisagra · una sola pantalla (boceto «Bisagra en la Odin 2 Portal»). La unión pasa a ser una línea horizontal dentro de la
 * pantalla y se mueve según lo que haces: al medio con los lomos, arriba con la cuadrícula, la lista y las vistas de carpetas,
 * y abajo del todo con la ficha. Sirve para la Odin, los teléfonos, la tele y la Thor en «Una pantalla».
 */

/** Dónde queda la bisagra con los lomos (de 1080: 626) y cuando sube (236). */
internal const val UNION_UNA = .58f
private const val UNION_ALTA = 236f
private const val BARRA_UNA = 118f

internal fun hojaUna(w: Float) = minOf(w * .5625f, 1080f)
internal fun altoLomosUna(h: Float) = h - h * UNION_UNA - BARRA_UNA - 28f

/** Lomos bajitos: el elegido se abre apaisado y muestra su arte; siempre calzan de margen a margen. */
internal fun medidasUna(w: Float, altoMax: Float, sel: Int, total: Int, cantoMax: Float = 110f): MedidasLomos {
    val h = minOf(altoMax, 300f)
    val abierto = minOf(480f, w * .34f)
    val caben = ((w - abierto) / 94f).toInt().coerceAtLeast(1)
    val n = (total - 1).coerceIn(1, minOf(caben, 18))
    return MedidasLomos(abierto, ((w - abierto) / n - 10f).coerceAtMost(cantoMax), 10f, n, (sel - 3).coerceIn(0, (total - n - 1).coerceAtLeast(0)), sel, total) { d ->
        if (d == 0) h else h * .89f - 9f * (d - 1).coerceAtMost(4)
    }
}

/** DIPPO en la barra: un toque abre el chat; mantenerlo apretado, su menú. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DippoBis(tam: Float) {
    val esc = LocalEscala.current
    Box(Modifier.size(esc.d(tam)).anclaRecorrido("dippo").combinedClickable(
        interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Hablar con DIPPO",
        onLongClickLabel = "Abrir el menú de DIPPO", onLongClick = { Diptico.abrirMenuDippo() },
    ) { Diptico.abrirAsistente() }, contentAlignment = Alignment.Center) { cl.nikalbazu.diptico.bisa.AvatarBisa(tam * .93f * esc.factor) }
}

@Composable
fun BisagraUnica(e: Estado) { if (e.enSistemas) ConsolasUnaBis(e) else JuegosUnaBis(e) }

/** La altura de la bisagra, que viaja a su nuevo lugar. */
@Composable
private fun unionViva(meta: Float): Float {
    val u by animateFloatAsState(meta, tween(duracionMovimiento(300), easing = CurvaPosarse), label = "bisagra")
    return u
}

@Composable
private fun JuegosUnaBis(e: Estado) {
    val j = e.seleccionado
    val c = j?.let { Consolas.porId(it.consolaId) }
    val color = rememberColorJuego(j, c)
    val girada = e.extra.cajaGirada && j != null
    val enLomos = e.extra.vistaColeccion !in setOf("cuadricula", "lista")
    VientoBis(e.indiceSel)
    // La fracción se calcula sobre el alto real del lienzo, que cambia con el tamaño de la letra.
    AltoUna { h ->
        val union = unionViva(if (girada) h - 14f else if (enLomos) h * UNION_UNA else minOf(UNION_ALTA, h * .3f))
        MarcoBis(e, 1920f, color, arriba = true, union = union, fondo = {
            if (j != null) androidx.compose.animation.Crossfade(j.clave, animationSpec = tween(duracionMovimiento(380)), label = "arte") { clave ->
                val jj = e.visibles.firstOrNull { it.clave == clave } ?: j
                ArteJuego(jj, preferirArte = true, maxLado = 1280, modifier = Modifier.fillMaxSize())
            }
        }) { geo ->
            val esc = LocalEscala.current
            val b = LocalBis.current
            val w = anchoLienzo()
            if (girada || !enLomos) SideEffect { geo.quedan(emptyList()) }
            // La caja: a la derecha de la hoja, y grande cuando se abre la ficha.
            if (j != null && (enLomos || girada)) {
                val lado = if (girada) minOf(h * .86f, w * .4f) else minOf(union * .96f, w * .4f)
                val cy = if (girada) h * .53f else union * .5f
                Box(Modifier.offset(esc.d(w * .79f - lado / 2f), esc.d(cy - lado / 2f)).size(esc.d(lado))) { CajaFlotanteCV(e, j, girada) }
            }
            val lista: @Composable () -> Unit = {
                if (!girada) Box(Modifier.offset(esc.d(MARGEN), esc.d(union + 14f)).size(esc.d(w - 2 * MARGEN), esc.d((h - union - BARRA_UNA - 28f).coerceAtLeast(1f))).anclaRecorrido("juegos")) {
                    when (e.extra.vistaColeccion) {
                        "cuadricula" -> RejillaCV(e, (w / 235f).toInt().coerceIn(4, 11), Modifier.fillMaxSize().testTag("cv-vista-cuadricula"), aspecto = .75f)
                        "lista" -> EnGrande(1.25f) { ListaCV(e, Modifier.fillMaxSize().testTag("cv-vista-lista")) }
                        else -> LomosBis(e, geo, Modifier.fillMaxSize().testTag("cv-vista-estante"), una = true)
                    }
                }
                CapaDelanteBis(geo, true, union)
            }
            when {
                j == null -> HojaBis(hojaUna(w), 150f, geo, base = h - union, chica = true, efecto = lista) {
                    TituloBis("Aún no hay juegos aquí", 64f, traducir = true)
                    TX("Elige tu carpeta de juegos en Ajustes › Biblioteca.", 29f, Modifier.padding(top = esc.d(12)), color = b.tenue)
                }
                girada -> { lista(); FichaUnaBis(e, j, c, geo, union, w) }
                enLomos -> HojaBis(hojaUna(w), 150f, geo, base = h - union, chica = true, efecto = lista) { DatosJuegoUna(e, j, c, union) }
                else -> {
                    lista()
                    FranjaBis(geo, union, w) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(esc.d(26))) {
                            TX(c?.bonito ?: "", 28f, Modifier.clickable { Diptico.volverASistemas() }, color = b.oro, peso = FontWeight.Bold, traducir = false)
                            TX("${e.indiceSel + 1} de ${e.visibles.size}", 28f)
                            Spacer(Modifier.weight(1f))
                            TX(tiempoBis(e, j), 28f)
                        }
                        TituloAjustado(j.titulo, 74f, 32f, 1, Modifier.fillMaxWidth().padding(top = esc.d(6)))
                    }
                }
            }
            PestanaYoBis(e, geo, chica = true)
            if (enLomos || girada) HerramientasBis(e, conRecargar = true)
            BarraUnaBis(e, oculta = girada, frase = fraseBis(e, j)) { RielBis(e, Modifier.weight(1f), chico = true) }
            val n = e.visibles.size
            if (girada) FiloBis(0f, (avanceBis(e, j!!) ?: 0) / 100f, arriba = true, y = union)
            else FiloBis(if (n == 0) 0f else e.indiceSel / n.toFloat(), if (n == 0) 0f else (1f / n).coerceAtLeast(.02f), arriba = false, y = union)
        }
    }
}

/** El alto del lienzo de Bisagra (1080 o menos, si la letra es grande) antes de armarlo. */
@Composable
private fun AltoUna(contenido: @Composable (Float) -> Unit) {
    val texto = LocalEscala.current.texto.coerceIn(.85f, 1.3f)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val s = (minOf(maxHeight.value / 1080f, maxWidth.value / (1920f * .62f)) * texto).coerceAtLeast(.01f)
        contenido(maxHeight.value / s)
    }
}

private fun tiempoBis(e: Estado, j: Juego) = (e.datos[j.clave]?.tiempo ?: 0L).let { if (it > 0) formatoTiempo(it) else "Sin jugar" }

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.DatosJuegoUna(e: Estado, j: Juego, c: Consola?, union: Float) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val d = e.datos[j.clave]
    Row(horizontalArrangement = Arrangement.spacedBy(esc.d(26)), verticalAlignment = Alignment.CenterVertically) {
        TX(c?.bonito ?: "", 29f, Modifier.clickable { Diptico.volverASistemas() }, color = b.oro, peso = FontWeight.Bold, traducir = false)
        if ((d?.ultimo ?: 0L) > 1) TX(haceCuanto(d!!.ultimo), 29f)
        avanceBis(e, j)?.let { TX("Vas en el $it %", 29f) }
        if (d?.favorito == true) TX("♥ Favorito", 29f)
    }
    Spacer(Modifier.height(esc.d(10)))
    // El título usa lo que quede entre tu pestaña y los botones: nunca se monta sobre la hora.
    val paso = d?.paso?.takeIf { it.isNotBlank() }
    val queda = union - 116f - 24f - 32f - 40f - 10f - (if (paso != null) 46f else 0f) - 104f - 28f
    val lineas = if (queda >= 118f) 2 else 1
    val logo = rememberImagen(j.logo, 900)
    if (logo != null) Image(logo, j.titulo, contentScale = ContentScale.Fit, alignment = Alignment.CenterStart, modifier = Modifier.heightIn(max = esc.d(queda.coerceIn(70f, 170f))).fillMaxWidth(.82f))
    else TituloAjustado(j.titulo, 104f, 40f, lineas, Modifier.fillMaxWidth().heightIn(max = esc.d(queda.coerceAtLeast(60f))))
    paso?.let { TX("Tu próximo paso: $it", 28f, Modifier.padding(top = esc.d(10)).clickable { Diptico.abrirPaso() }, color = b.tenue, traducir = false) }
    Row(Modifier.fillMaxWidth().padding(top = esc.d(20)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(30))) {
        BotonBis("A", if ((d?.tiempo ?: 0L) > 0) "Continuar" else "Jugar") { Diptico.jugar() }
        PistaBis("X", "Ficha", 29f) { Diptico.girarCaja(true) }
        PistaBis("Y", "Opciones", 29f) { Diptico.abrirRapido() }
        Spacer(Modifier.weight(1f))
        TX(tiempoBis(e, j), 29f, color = b.tenue)
    }
}

/** Con la bisagra arriba queda una franja corta: qué estás mirando. */
@Composable
private fun BoxScope.FranjaBis(geo: GeoBis, union: Float, w: Float, contenido: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val ancho = minOf(w * .6f, 1160f)
    Column(Modifier.align(Alignment.TopEnd).offset(y = esc.d(union - 160f)).size(esc.d(ancho), esc.d(160)).clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = esc.d(120))).background(b.hoja)
        .padding(start = esc.d(104), end = esc.d(MARGEN), top = esc.d(20)), content = contenido)
}

/** La ficha con toda la pantalla: tus números, tu paso y las imágenes del juego. */
@Composable
private fun BoxScope.FichaUnaBis(e: Estado, j: Juego, c: Consola?, geo: GeoBis, union: Float, w: Float) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val d = e.datos[j.clave]
    val dur = e.extra.duraciones[j.clave]?.takeIf { it.tiene }
    val alto = union - 132f
    Column(Modifier.align(Alignment.TopStart).offset(y = esc.d(132)).size(esc.d(minOf(w * .59f, 1140f)), esc.d(alto.coerceAtLeast(1f))).clip(formaD(230f, true)).background(b.hoja)
        .geoBis(geo, "hoja", cuelga = false, radio = radioRealBis(230f)).padding(start = esc.d(64), end = esc.d(120), top = esc.d(36), bottom = esc.d(26)), verticalArrangement = Arrangement.spacedBy(esc.d(16))) {
        Row(horizontalArrangement = Arrangement.spacedBy(esc.d(26))) {
            TX(c?.bonito ?: "", 29f, color = b.oro, peso = FontWeight.Bold, traducir = false)
            if ((d?.ultimo ?: 0L) > 1) TX(haceCuanto(d!!.ultimo), 29f)
            if (d?.favorito == true) TX("♥ Favorito", 29f)
        }
        TituloAjustado(j.titulo, 88f, 42f, 2, Modifier.fillMaxWidth().heightIn(max = esc.d(120)))
        Row(horizontalArrangement = Arrangement.spacedBy(esc.d(44))) {
            DatoBis(if ((d?.tiempo ?: 0L) > 0) formatoTiempo(d!!.tiempo) else "0 h", "jugadas")
            avanceBis(e, j)?.let { DatoBis("$it %", "de la historia") }
            if (dur != null && dur.principal > 0f) DatoBis("~${CuantoDura.horasBonitas(dur.principal)}", "dura la historia")
            if ((d?.sesiones ?: 0) > 0) DatoBis("${d!!.sesiones}", if (d.sesiones == 1) "partida" else "partidas")
        }
        d?.paso?.takeIf { it.isNotBlank() }?.let {
            Box(Modifier.fillMaxWidth().clip(formaD(36f, false)).background(b.sup).clickable { Diptico.abrirPaso() }.padding(horizontal = esc.d(26), vertical = esc.d(14))) { TX("Tu próximo paso: $it", 28f, peso = FontWeight.Bold, traducir = false) }
        }
        CarreteCV(e, j, Modifier.weight(1f), compacto = true, pistas = false)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(26))) {
            BotonBis("A", if ((d?.tiempo ?: 0L) > 0) "Continuar" else "Jugar") { Diptico.jugar() }
            PistaBis("X", "Ficha completa", 28f) { Diptico.abrirFicha() }
            PistaBis("Y", "Editar caja", 28f) { Diptico.abrirCajaJuego(j.clave) }
            PistaBis("B", "Volver", 28f) { Diptico.girarCaja(false) }
        }
    }
}

@Composable
internal fun DatoBis(valor: String, nombre: String) {
    Column { TituloBis(valor, 54f, color = LocalBis.current.acento); TX(nombre, 26f) }
}

/** Una sola barra: DIPPO, lo que dice (o tus apps fijadas), las consolas y los accesos. */
@Composable
private fun BoxScope.BarraUnaBis(e: Estado, oculta: Boolean, frase: String, medio: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    val baja by animateFloatAsState(if (oculta) BARRA_UNA + 20f else 0f, tween(duracionMovimiento(260)), label = "barra")
    if (baja >= BARRA_UNA + 19f) return
    Row(Modifier.align(Alignment.BottomCenter).offset(y = esc.d(baja)).fillMaxWidth().height(esc.d(BARRA_UNA)).background(b.fondo2).padding(horizontal = esc.d(44)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
        if (e.extra.dippoInicio) DippoBis(92f)
        if (e.extra.dock && e.appsFijadas.isNotEmpty()) FilaDock(e, 62f, Modifier.anclaRecorrido("apps"), conCajon = false)
        else TX(frase, 26f, Modifier.width(esc.d(350)), lineas = 2, interlineado = 31f)
        medio()
        Row(Modifier.anclaRecorrido("barra-juegos"), horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
            Box(Modifier.anclaRecorrido("buscar")) { BotonBarraBis(IcoBis.BUSCAR, "Buscar en tu colección", 80f) { Diptico.abrirBuscar() } }
            BotonBarraBis(IcoBis.APPS, "Todas las apps", 80f) { Diptico.abrirApps() }
            BotonBarraBis(IcoBis.AJUSTES, "Ajustes", 80f) { Diptico.abrirMenu() }
        }
    }
}

// ———————————————————————————— consolas ————————————————————————————

@Composable
private fun ConsolasUnaBis(e: Estado) {
    val c = Consolas.porId(e.consolaSel) ?: e.consolasConJuegos.firstOrNull()
    val color = plenoBis(c?.color ?: Color(0xFF6A3FC4))
    val enLomos = e.extra.vistaCarpetasCV == "lomos" && !e.extra.ordenandoCarpetas && e.extra.pestanaCarpetas == 0
    VientoBis(e.pestanas.indexOf(e.consolaSel))
    AltoUna { h ->
        val union = unionViva(if (enLomos) h * UNION_UNA else minOf(UNION_ALTA, h * .3f))
        MarcoBis(e, 1920f, color, arriba = true, union = union, fondo = {
            val k by animateColorAsState(color, tween(duracionMovimiento(260)), label = "campo")
            val conArte = rememberFondo(e, c).imagen != null
            Box(Modifier.fillMaxSize().background(k)) {
                if (conArte) FondoConsolaCV(e, c, Modifier.fillMaxSize().graphicsLayer { alpha = .55f }, mostrarEtiqueta = false)
                if (enLomos) HistoriaConsolas.de(c?.id ?: "")?.let { f ->
                    Texto("${f.anio}", 430f, Modifier.align(Alignment.TopEnd).padding(top = LocalEscala.current.d(70)).requiredWidth(LocalEscala.current.d(anchoLienzo() * .46f)), color = LocalBis.current.acento.copy(alpha = .4f),
                        familia = AnybodyAngosta, lineas = 1, traducir = false, alinear = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }) { geo ->
            val esc = LocalEscala.current
            val b = LocalBis.current
            val w = anchoLienzo()
            val ids = e.pestanas.filter { it != "todo" }
            val sel = ids.indexOf(e.consolaSel).coerceAtLeast(0)
            if (!enLomos) SideEffect { geo.quedan(emptyList()) }
            if (c != null && enLomos) {
                val lado = minOf(union * .98f, w * .42f)
                Box(Modifier.offset(esc.d(w * .77f - lado / 2f), esc.d(union * .52f - lado / 2f)).size(esc.d(lado))) { Consola3D(c, Modifier.fillMaxSize()) }
            }
            val lista: @Composable () -> Unit = {
                Box(Modifier.offset(esc.d(MARGEN), esc.d(union + 14f)).size(esc.d(w - 2 * MARGEN), esc.d((h - union - BARRA_UNA - 28f).coerceAtLeast(1f))).clipToBounds()) {
                    when {
                        e.extra.pestanaCarpetas == 1 -> ColeccionesCV(e, Modifier.fillMaxSize().padding(top = esc.d(14)))
                        enLomos -> LomosConsolaBis(e, ids, sel, geo, Modifier.fillMaxSize(), una = true)
                        // Esas vistas se dibujaron para un lienzo con zoom: aquí se agrandan igual, para leerlas bien en 7 pulgadas.
                        else -> EnGrande(1.4f) { RejillaCarpetasCV(if (e.extra.columnasGrandesCV > 0) e else e.copy(extra = e.extra.copy(columnasGrandesCV = 6)), Modifier.fillMaxSize(), unaPantalla = true) }
                    }
                }
                CapaDelanteBis(geo, true, union)
            }
            val f = HistoriaConsolas.de(c?.id ?: "")
            val juegos = e.juegosPorConsola[c?.id].orEmpty()
            val horas = juegos.sumOf { e.datos[it.clave]?.tiempo ?: 0L }
            val datos: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                if (f != null) { TX(f.marca.lowercase().replaceFirstChar { it.uppercase() }, 29f, color = b.oro, peso = FontWeight.Bold, traducir = false); TX("${f.anio}", 29f, traducir = false) }
                TX(cuantosJuegos(juegos.size), 29f)
                if (horas > 0) TX("${formatoTiempo(horas)} jugadas", 29f)
            }
            val nombre: @Composable (Float, Int) -> Unit = { px, lineas ->
                val logoUri = c?.let { e.consolasPropias[it.id]?.logo }?.let { android.net.Uri.parse(it) }
                val logo = if (c != null && c.id in e.extra.logoConsolas) rememberImagen(logoUri, 900) else null
                if (c != null) Box(Modifier.anclaRecorrido("consola").clickable(onClickLabel = "Cambiar entre nombre y logo") { Diptico.alternarLogoConsola(c.id) }) {
                    if (logo != null) Image(logo, c.bonito, contentScale = ContentScale.Fit, alignment = Alignment.CenterStart, modifier = Modifier.heightIn(max = esc.d(px * 1.15f)).fillMaxWidth(.8f))
                    else TituloAjustado(e.consolasPropias[c.id]?.nombre ?: c.bonito, px, 40f, lineas, Modifier.fillMaxWidth().heightIn(max = esc.d(px * 1.3f)))
                }
            }
            when {
                c == null -> HojaBis(hojaUna(w), 150f, geo, base = h - union, chica = true, efecto = lista) { TituloBis("Aún no hay consolas", 64f, traducir = true) }
                enLomos -> HojaBis(hojaUna(w), 150f, geo, base = h - union, chica = true, efecto = lista) {
                    Row(horizontalArrangement = Arrangement.spacedBy(esc.d(26)), content = datos)
                    Spacer(Modifier.height(esc.d(8)))
                    nombre(if (h > 960f) 96f else 72f, 1)
                    if (f != null) TX(f.historia, 27f, Modifier.padding(top = esc.d(12)), color = b.tenue, lineas = if (h > 960f) 3 else 1, interlineado = 34f)
                    Row(Modifier.padding(top = esc.d(20)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(30))) {
                        Box(Modifier.anclaRecorrido("abrir-carpeta")) { BotonBis("A", "Entrar") { Diptico.entrarConsolaCV(c.id) } }
                        PistaBis("X", "Personalizar", 29f) { Diptico.abrirEditarConsola(c.id) }
                        val ultimo = ultimoDeConsola(e, c.id)
                        if (ultimo != null) PistaBis("Y", "Seguir jugando", 29f) { Diptico.seguirCon(ultimo) }
                        else PistaBis("Y", "Cambiar ícono", 29f) { Diptico.cambiarIconoCarpeta(c.id) }
                    }
                }
                else -> { lista(); FranjaBis(geo, union, w) { Row(horizontalArrangement = Arrangement.spacedBy(esc.d(26)), content = datos); nombre(70f, 1) } }
            }
            PestanaYoBis(e, geo, chica = true)
            if (enLomos) HerramientasBis(e, conRecargar = false)
            BarraUnaBis(e, oculta = false, frase = c?.let { ultimoDeConsola(e, it.id)?.let { j -> "Lo último en ${c.nombre}: ${j.titulo}." } } ?: "Elige una consola y entra con A.") {
                listOf("Consolas", "Colecciones").forEachIndexed { i, n ->
                    val on = e.extra.pestanaCarpetas == i
                    Box(Modifier.height(esc.d(70)).clip(formaD(28f, false)).background(if (on) b.acento else Color.Transparent).clickable { Diptico.elegirPestanaCarpetas(i) }
                        .testTag("pestana-$n").padding(horizontal = esc.d(20)), contentAlignment = Alignment.Center) { TX(n, 31f, color = if (on) b.enAcento else b.texto, peso = FontWeight.Bold) }
                }
                Spacer(Modifier.weight(1f))
                PistaBis("Select", "Vista: " + nombreVistaCarpetas(e.extra.vistaCarpetasCV), 29f) { Diptico.siguienteVistaCarpetas() }
            }
            FiloBis(if (ids.isEmpty()) 0f else sel / ids.size.toFloat(), if (ids.isEmpty()) 0f else 1f / ids.size, arriba = false, y = union)
        }
    }
}
