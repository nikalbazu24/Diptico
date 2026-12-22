package cl.nikalbazu.diptico.ui

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.nikalbazu.diptico.R
import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Tema
import cl.nikalbazu.diptico.estado.Temas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Bisagra · el diseño nuevo (22 dic 2026, boceto «Díptico, tres rediseños»).
 * La regla: arriba todo se apoya en el borde de abajo, abajo todo cuelga del borde de arriba, y la unión de las dos
 * pantallas es la bisagra. Las piezas son «D»: rectas hacia la bisagra y curvas hacia el otro lado.
 * Está detrás de un interruptor (Ajustes › Pantalla y estilo › Diseño Bisagra): apagado, nada cambia.
 */

/** ¿Va el diseño Bisagra? */
fun bisagraActiva(e: Estado): Boolean = e.extra.bisagra && coleccionVivaActiva(e)

// ———————————————————————————— letra ————————————————————————————

private fun una(id: Int) = FontFamily(Font(id, FontWeight.Normal), Font(id, FontWeight.Bold), Font(id, FontWeight.ExtraBold))
internal val AnybodyBis = una(R.font.bis_anybody)
/** La misma, para las ventanas de siempre (se achica un poco: es más ancha que Fredoka). */
internal val AnybodyVentana = una(R.font.bis_anybody)
internal val AnybodyAngosta = una(R.font.bis_anybody_angosta)
internal val HankenBis = FontFamily(
    Font(R.font.bis_hanken_500, FontWeight.Medium), Font(R.font.bis_hanken_500, FontWeight.SemiBold),
    Font(R.font.bis_hanken_700, FontWeight.Bold), Font(R.font.bis_hanken_800, FontWeight.ExtraBold),
)
private val BungeeBis = una(R.font.bis_bungee)
private val LondrinaBis = una(R.font.bis_londrina)
private val PoiretBis = una(R.font.bis_poiret)
private val FrauncesBis = una(R.font.bis_fraunces)
private val PixelBis = una(R.font.bis_pixelify)
private val MonoBis = una(R.font.bis_mono)

/** La letra de los títulos: cada tema conserva la suya, en su versión de Bisagra. */
internal fun tituloBis(fuente: String): FontFamily = when (fuente) {
    "pixel" -> PixelBis
    "arcade" -> BungeeBis
    "mano" -> LondrinaBis
    "redonda", "suave" -> FredokaBase
    "fina" -> PoiretBis
    "serif" -> FrauncesBis
    "mono" -> MonoBis
    else -> AnybodyBis
}

// ———————————————————————————— color ————————————————————————————

/** Los colores con los que se pinta una pantalla de Bisagra. */
data class ColorBis(
    val fondo: Color, val fondo2: Color, val sup: Color, val acento: Color, val oro: Color, val texto: Color,
    val oscuro: Boolean,
) {
    val tenue = mezBis(texto, fondo, if (oscuro) .2f else .12f)
    val enAcento = if (acento.luminance() > .3f) Color(0xFF15110E) else Color.White
    val enOro = if (oro.luminance() > .3f) Color(0xFF15110E) else Color.White
    /** Las hojas dejan ver un poco el arte de atrás. */
    val hoja = fondo.copy(alpha = if (oscuro) .76f else .84f)
    val barra = fondo2.copy(alpha = if (oscuro) .8f else .87f)
}

/** Mezcla directa en sRGB (como el boceto): [p] = cuánto de [b]. */
internal fun mezBis(a: Color, b: Color, p: Float) = Color(a.red + (b.red - a.red) * p, a.green + (b.green - a.green) * p, a.blue + (b.blue - a.blue) * p)

private fun vivoBis(k: Color, f: Float): Color {
    val m = (k.red + k.green + k.blue) / 3f
    fun v(x: Float) = (m + (x - m) * f).coerceIn(0f, 1f)
    return Color(v(k.red), v(k.green), v(k.blue))
}

/** Acerca [k] al blanco o al negro hasta que se lea sobre [f] con contraste [n]. */
internal fun legibleBis(k: Color, f: Color, n: Float): Color {
    val hacia = if (f.luminance() < .25f) Color.White else Color.Black
    var c = k
    repeat(14) { if (contrasteTexto(c, f) >= n) return c; c = mezBis(c, hacia, .09f) }
    return c
}

/** Las versiones vivas de los ocho temas de identidad (elegidas a mano en el boceto). */
private val IDENTIDAD_VIVA: Map<String, LongArray> = mapOf(
    "esmeralda" to longArrayOf(0xFF06281F, 0xFF0A3B2D, 0xFF13604A, 0xFF2BF09A, 0xFFFFD23F, 0xFFF3FFF8),
    "marfil" to longArrayOf(0xFFFFF3DA, 0xFFFFE2AE, 0xFFFFCB73, 0xFF007A5A, 0xFFC93A1B, 0xFF231F1A),
    "fuego_retro" to longArrayOf(0xFF2B0F0A, 0xFF47180D, 0xFF7A2A12, 0xFFFF7A45, 0xFFFFC93C, 0xFFFFF1DC),
    "obsidiana" to longArrayOf(0xFF0B0B10, 0xFF1B1B27, 0xFF34344A, 0xFFD6FF3D, 0xFFA594FF, 0xFFF6F6FF),
    "sakura_nocturna" to longArrayOf(0xFF2A0C22, 0xFF451338, 0xFF6E2057, 0xFFFF7EB6, 0xFFFFD166, 0xFFFFF0F6),
    "ambar" to longArrayOf(0xFF241500, 0xFF3F2600, 0xFF6B4300, 0xFFFFB800, 0xFFFF8A6B, 0xFFFFF6DE),
    "bosque_antiguo" to longArrayOf(0xFF142608, 0xFF233F0E, 0xFF3D6618, 0xFFC6F135, 0xFFFF9E4A, 0xFFF6FFE3),
    "eclipse_carmesi" to longArrayOf(0xFF220610, 0xFF3D0A1C, 0xFF68142F, 0xFFFF6B85, 0xFFFFC15E, 0xFFFFF0F2),
)

/** Los temas de siempre evolucionan solos: mismos colores, más vivos y con la letra siempre legible. */
fun evolucionaBis(t: Tema, oscuroPersona: Boolean): ColorBis {
    // «Colores del juego» cambia el acento de los temas de identidad: por eso se busca por su nombre, no por sus colores.
    IDENTIDAD_VIVA[t.id]?.let { v -> return ColorBis(Color(v[0]), Color(v[1]), Color(v[2]), Color(v[3]), Color(v[4]), Color(v[5]), t.id != "marfil") }
    val gb = t.base == "gb"
    val fo = t.fondo.takeIf { it != 0L }?.let { Color(it) }
    val claro = !gb && (t.base == "claro" || (fo != null && fo.luminance() > .35f) || (t.base == "auto" && fo == null && !oscuroPersona))
    val a = Color(t.acento)
    var f = when {
        gb -> Color(0xFF1D3A12)
        fo != null -> fo
        claro -> mezBis(Color(0xFFFFFAF0), a, .12f)
        t.base == "oled" -> Color.Black
        else -> mezBis(Color(0xFF0A0A12), vivoBis(a, 1.2f), .2f)
    }
    if (!gb && f != Color.Black) f = vivoBis(mezBis(f, a, if (claro) .05f else .07f), 1.35f)
    val s1 = mezBis(f, a, if (claro) .2f else .17f)
    val s2 = mezBis(f, a, .36f)
    val ac = legibleBis(vivoBis(if (gb) Color(0xFFC4E04A) else a, 1.15f), s1, if (claro) 4f else 5f)
    val or = legibleBis(vivoBis(if (gb) Color(0xFFE6F5A8) else Color(t.acento2), 1.15f), s1, if (claro) 4f else 5f)
    val tx = legibleBis(t.tinta.takeIf { it != 0L }?.let { Color(it) } ?: if (claro) Color(0xFF1D1712) else Color.White, s2, 7f)
    return ColorBis(f, s1, s2, ac, or, tx, !claro)
}

/** La paleta de las ventanas de siempre, con los fondos y letras del tema evolucionado. */
internal fun paletaBis(p: Paleta, t: Tema, oscuro: Boolean): Paleta {
    val b = evolucionaBis(t, oscuro)
    return p.copy(fondo = b.fondo, fondo2 = b.fondo2, tinta = b.texto, tenue = b.tenue)
}

/** Un color de portada o de consola, llevado a un tono pleno sobre el que se lee letra blanca. */
fun plenoBis(k: Color): Color {
    val h = FloatArray(3)
    android.graphics.Color.RGBToHSV((k.red * 255).toInt(), (k.green * 255).toInt(), (k.blue * 255).toInt(), h)
    // Un amarillo oscurecido se ve verde oliva: se lleva a ámbar.
    if (h[1] > .12f && h[0] in 40f..72f) h[0] = 34f
    if (h[1] > .12f) h[1] = (h[1] * 1.7f).coerceIn(.62f, .92f)
    h[2] = h[2].coerceIn(.5f, .82f)
    var c = Color(android.graphics.Color.HSVToColor(h))
    repeat(12) { if (contrasteTexto(c, Color.White) >= 4.6f) return c; h[2] *= .93f; c = Color(android.graphics.Color.HSVToColor(h)) }
    return c
}

/** El acento que acompaña a ese color: siempre claro y de otro matiz, para que los botones salten. */
fun acentoParaBis(k: Color): Color {
    val h = FloatArray(3)
    android.graphics.Color.RGBToHSV((k.red * 255).toInt(), (k.green * 255).toInt(), (k.blue * 255).toInt(), h)
    if (h[1] < .12f) return Color(0xFFFFD23F)
    return Color(when (h[0]) {
        in 0f..18f, in 340f..360f -> 0xFFFFD92E
        in 18f..70f -> 0xFF7DF0F5
        in 70f..165f -> 0xFFFFD23F
        in 165f..200f -> 0xFFFFE066
        in 200f..235f -> 0xFF5FE3FF
        in 235f..290f -> 0xFFFFC44A
        else -> 0xFF5DE8F0
    })
}

/** Tiñe la pantalla con el color [k] del juego o de la consola. [modo]: "auto" (solo los temas de Díptico), "si", "mezcla" o "no". */
fun tinteBis(base: ColorBis, k: Color?, temaId: String, modo: String): ColorBis {
    if (k == null) return base
    val m = if (modo == "auto") (if (temaId in IDENTIDAD_VIVA) "si" else "no") else modo
    if (m == "no") return base
    if (m == "mezcla") {
        val f2 = mezBis(base.fondo2, k, if (base.oscuro) .48f else .26f)
        return base.copy(fondo = mezBis(base.fondo, k, if (base.oscuro) .34f else .14f), fondo2 = f2,
            sup = mezBis(base.sup, k, if (base.oscuro) .5f else .3f), oro = legibleBis(base.oro, f2, 4.5f), texto = legibleBis(base.texto, f2, 7f))
    }
    if (!base.oscuro) {
        val crema = Color(0xFFFFF4DC)
        return ColorBis(mezBis(crema, k, .15f), mezBis(crema, k, .32f), mezBis(crema, k, .46f), k, k, mezBis(Color(0xFF120C0A), k, .3f), false)
    }
    val noche = Color(0xFF070B12)
    val v = acentoParaBis(k)
    val sup = mezBis(Color.White, k, .92f)
    return ColorBis(mezBis(noche, k, .46f), mezBis(noche, k, .68f), sup, v, legibleBis(v, mezBis(noche, k, .68f), 4.5f), Color.White, true)
}

val LocalBis = staticCompositionLocalOf { ColorBis(Color(0xFF06281F), Color(0xFF0A3B2D), Color(0xFF13604A), Color(0xFF2BF09A), Color(0xFFFFD23F), Color(0xFFF3FFF8), true) }

/** El arcoíris de la bisagra. */
val ARCO_BIS = listOf(Color(0xFFFF5C4D), Color(0xFFFFD02E), Color(0xFF2FE08F), Color(0xFF8F78FF))

/** El color de un juego (de su portada) ya listo para usar; mientras se lee, el de su consola. */
@Composable
fun rememberColorJuego(j: Juego?, c: Consola?): Color {
    val ctx = LocalContext.current
    val respaldo = plenoBis(c?.color ?: Color(0xFF6A3FC4))
    if (j == null) return respaldo
    val uri = j.portada ?: j.arte
    val k by produceState(ColoresJuegoBis.enMemoria(uri) ?: respaldo, uri, respaldo) {
        value = ColoresJuegoBis.enMemoria(uri) ?: withContext(Dispatchers.IO) { ColoresJuegoBis.leer(ctx, uri) } ?: respaldo
    }
    return k
}

internal object ColoresJuegoBis {
    private val memoria = android.util.LruCache<String, Color>(900)
    fun enMemoria(uri: Uri?): Color? = uri?.let { memoria.get(it.toString()) }
    fun leer(ctx: Context, uri: Uri?): Color? {
        val v = ColorUniverso.leer(ctx, uri)
        if (v == 0L) return null
        return plenoBis(Color(v)).also { memoria.put(uri.toString(), it) }
    }
}

// ———————————————————————————— formas ————————————————————————————

/** La «D»: recta hacia la bisagra y curva al otro lado. [arriba]: la pieza se apoya abajo (curva arriba a la derecha). */
@Composable
fun formaD(radio: Float, arriba: Boolean): Shape {
    val esc = LocalEscala.current
    val r = esc.d(radio)
    return when (Estilo.tema.forma) {
        "bisel", "recorte" -> if (arriba) CutCornerShape(topEnd = r) else CutCornerShape(bottomEnd = r)
        "pixel" -> { val q = esc.d((radio * .3f).coerceIn(8f, 44f)); if (arriba) CutCornerShape(topEnd = q) else CutCornerShape(bottomEnd = q) }
        "recta" -> { val q = esc.d(radio * .25f); if (arriba) RoundedCornerShape(topEnd = q) else RoundedCornerShape(bottomEnd = q) }
        else -> if (arriba) RoundedCornerShape(topEnd = r) else RoundedCornerShape(bottomEnd = r)
    }
}

/** El radio que de verdad se dibuja (lo usan los efectos para posarse en el borde). */
fun radioRealBis(radio: Float): Float = when (Estilo.tema.forma) { "pixel" -> (radio * .3f).coerceIn(8f, 44f); "recta" -> radio * .25f; else -> radio }

// ———————————————————————————— texto y botones ————————————————————————————

@Composable
fun TX(texto: String, px: Float, modifier: Modifier = Modifier, color: Color = LocalBis.current.texto, peso: FontWeight = FontWeight.SemiBold,
    lineas: Int = 1, interlineado: Float? = null, traducir: Boolean = true) =
    Texto(texto, px, modifier, color, peso, HankenBis, lineas, interlineado, traducir = traducir)

@Composable
fun TituloBis(texto: String, px: Float, modifier: Modifier = Modifier, color: Color = LocalBis.current.texto, lineas: Int = 1, traducir: Boolean = false) =
    Texto(texto, px, modifier, color, FontWeight.ExtraBold, tituloBis(Estilo.tema.fuente), lineas, px * 1.02f, traducir = traducir)

/** Un título que se achica solo hasta entrar en su espacio. */
@Composable
fun TituloAjustado(texto: String, maximo: Float, minimo: Float, lineas: Int, modifier: Modifier = Modifier, color: Color = LocalBis.current.texto) {
    val esc = LocalEscala.current
    val familia = tituloBis(Estilo.tema.fuente)
    androidx.compose.foundation.text.BasicText(
        texto, modifier,
        style = androidx.compose.ui.text.TextStyle(color = color, fontFamily = familia, fontWeight = FontWeight.ExtraBold,
            lineHeight = androidx.compose.ui.unit.TextUnit(1.02f, androidx.compose.ui.unit.TextUnitType.Em)),
        maxLines = lineas, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(esc.s(minimo), esc.s(maximo), esc.s(3f)),
    )
}

/** La tecla dibujada: círculo para una letra, óvalo recto arriba para L1, Select… */
@Composable
fun TeclaBis(t: String, color: Color = LocalBis.current.texto, tam: Float = 44f) {
    val esc = LocalEscala.current
    val larga = t.length > 1
    val forma: Shape = if (larga) RoundedCornerShape(esc.d(10), esc.d(10), esc.d(22), esc.d(22)) else CircleShape
    Box(Modifier.then(if (larga) Modifier.height(esc.d(tam)) else Modifier.size(esc.d(tam))).border(esc.d(3), color, forma)
        .then(if (larga) Modifier.padding(horizontal = esc.d(13)) else Modifier), contentAlignment = Alignment.Center) {
        TX(t, tam * .56f, color = color, peso = FontWeight.Bold, traducir = false)
    }
}

@Composable
fun PistaBis(t: String, texto: String, px: Float = 30f, color: Color = LocalBis.current.texto, onClick: (() -> Unit)? = null) {
    val esc = LocalEscala.current
    Row(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
        TeclaBis(t, color); TX(texto, px, color = color, peso = FontWeight.Bold)
    }
}

/** El botón principal (A). */
@Composable
fun BotonBis(t: String, texto: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    Row(modifier.height(esc.d(82)).clip(RoundedCornerShape(esc.d(8), esc.d(8), esc.d(40), esc.d(8))).background(b.acento).clickable(onClick = onClick)
        .padding(start = esc.d(18), end = esc.d(40)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
        Box(Modifier.size(esc.d(50)).clip(CircleShape).background(b.enAcento), contentAlignment = Alignment.Center) { TX(t, 28f, color = b.acento, peso = FontWeight.ExtraBold, traducir = false) }
        TX(texto, 36f, color = b.enAcento, peso = FontWeight.ExtraBold)
    }
}

/** Los íconos de Bisagra: siluetas llenas con un corte a la mitad, como la «D partida». */
enum class IcoBis(val d: String) {
    BUSCAR("M10 2a8 8 0 1 0 4.9 14.3L20 21.5l2-2-5.2-5.1A8 8 0 0 0 10 2Z"),
    APPS("M3 3h8v8H3zM13 3h5a3 3 0 0 1 3 3v5h-8zM3 13h8v8H6a3 3 0 0 1-3-3zM13 13h8v8h-8z"),
    AJUSTES("M10 1h4l.7 3 1.900.8L19.200 3 22 5.800l-1.800 2.600.8 1.900 3 .7v3l-3 .7-.8 1.900 1.800 2.600-2.800 2.800-2.600-1.800-1.900.8-.7 3h-4l-.7-3-1.900-.8L4.800 22 2 19.200l1.800-2.600-.8-1.900-3-.7v-4l3-.7.8-1.900L2 4.800 4.800 2l2.600 1.800 1.900-.8z"),
    WIDGETS("M3 3h11v8H3zM16 3h5v8h-5zM3 13h5v8H3zM10 13h11v5a3 3 0 0 1-3 3h-8z"),
    LAPIZ("M15.6 2.6l5.8 5.8L9 20.8 2.4 22l.9-6.9z"),
    COPA("M6 2h12v3h4c0 5-2 7.5-5 8.2A6 6 0 0 1 14 15.5V18h4v4H6v-4h4v-2.500A6 6 0 0 1 7 13.200C4 12.500 2 10 2 5h4z"),
    GIRAR("M12 3a9 9 0 0 1 8.500 6H23l-4 5-4-5h2a5.600 5.600 0 1 0-.500 6.500l3 2A9 9 0 1 1 12 3Z"),
}

@Composable
fun IconoBis(i: IcoBis, tam: Float, color: Color, corte: Color) {
    val esc = LocalEscala.current
    val p = remember(i) { PathParser().parsePathString(i.d).toPath() }
    Canvas(Modifier.size(esc.d(tam))) {
        val k = size.width / 24f
        scale(k, k, Offset.Zero) {
            drawPath(p, color)
            drawLine(corte, Offset(0f, 12.4f), Offset(24f, 12.4f), 1.5f)
        }
    }
}

@Composable
fun BotonBarraBis(i: IcoBis, descripcion: String, tam: Float = 88f, onClick: () -> Unit) {
    val esc = LocalEscala.current
    val b = LocalBis.current
    Box(Modifier.size(esc.d(tam)).clip(formaD(tam * .34f, false)).background(b.sup).clickable(onClick = onClick)
        .semantics { contentDescription = descripcion }, contentAlignment = Alignment.Center) { IconoBis(i, tam * .57f, b.texto, b.sup) }
}
