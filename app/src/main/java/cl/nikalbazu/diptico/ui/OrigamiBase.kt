package cl.nikalbazu.diptico.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.R
import cl.nikalbazu.diptico.estado.*

/*
 * ORIGAMI · sistema de diseño (colores, letras, papel y piezas chicas). Las medidas van en píxeles del boceto
 * (1920×1080 arriba o en una pantalla, 1240×1080 abajo), igual que en el prototipo aprobado.
 */

object OrigamiColor {
    /** El fondo estructural (Origami Studio › Fondo). Leerlo dentro de un dibujo lo vuelve a pintar al cambiarlo. */
    val grafito: Color get() = Color(cl.nikalbazu.diptico.estado.OrigamiEstilo.colorFondo)
    val carbon = Color(0xFF252729)
    val mineral = Color(0xFF111416)
    val porcelana = Color(0xFFF1E7D8)
    val papel = Color(0xFFD9C9B3)
    val piedra = Color(0xFFA39A8C)
    /** El acento (Origami Studio › Color de acento): marca la selección y las acciones. */
    val naranja: Color get() = Color(cl.nikalbazu.diptico.estado.OrigamiEstilo.colorAcento)
    val naranja2: Color get() = androidx.compose.ui.graphics.lerp(naranja, Color.White, .1f)
    val blanco = Color(0xFFF7F1E8)
    val petroleo = Color(0xFF153B37)
    val tinta = Color(0xFF221F1C)
    val crema = Color(0xFFE9DFCF)
    val tenue = Color(0xFFCFC6B8)
}

/** Space Grotesk (títulos y navegación), Manrope (textos) e IBM Plex Mono (datos). Las tres con licencia OFL. */
val LetraOrigami = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)
val LetraTextoOrigami = FontFamily(
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
)
val LetraMonoOrigami = FontFamily(
    Font(R.font.plex_mono_regular, FontWeight.Normal),
    Font(R.font.plex_mono_medium, FontWeight.Medium),
)

/** Origami Studio › Letras: «Clásica» usa Manrope derecha en títulos (más fácil de leer). */
fun letraClasica(): Boolean = cl.nikalbazu.diptico.estado.OrigamiEstilo.letra == "clasica"

/** Un texto de ORIGAMI. [fam]: "titulo" (Space Grotesk), "texto" (Manrope) o "mono" (Plex Mono). */
@Composable
fun OT(
    texto: String, px: Float, modifier: Modifier = Modifier, color: Color = OrigamiColor.blanco,
    peso: FontWeight = FontWeight.SemiBold, fam: String = "titulo", lineas: Int = 1,
    espaciado: Float? = null, interlineado: Float? = null, traducir: Boolean = true,
) = Texto(
    texto, px, modifier, color, peso,
    when (fam) { "mono" -> LetraMonoOrigami; "texto" -> LetraTextoOrigami; else -> if (letraClasica()) LetraTextoOrigami else LetraOrigami },
    lineas, interlineado = interlineado ?: px * 1.3f, espaciado = espaciado, traducir = traducir,
)

/** Texto en cursiva de Space Grotesk (el nombre de Díptico y los títulos de juego sin logo). */
@Composable
fun OTItalica(
    texto: String, px: Float, modifier: Modifier = Modifier, color: Color = OrigamiColor.blanco, peso: FontWeight = FontWeight.Bold,
    lineas: Int = 1, sombra: Color? = null, espaciado: Float = -0.02f, centrado: Boolean = false,
) {
    val esc = LocalEscala.current
    val d4 = with(androidx.compose.ui.platform.LocalDensity.current) { esc.d(4f).toPx() }
    val clasica = letraClasica()
    androidx.compose.material3.Text(
        cl.nikalbazu.diptico.estado.Idioma.marca(texto), modifier, color = color, fontSize = esc.s(px), fontFamily = if (clasica) LetraTextoOrigami else LetraOrigami,
        fontWeight = peso, fontStyle = if (clasica) FontStyle.Normal else FontStyle.Italic,
        letterSpacing = esc.s(px * espaciado), lineHeight = esc.s(px * 0.92f), maxLines = lineas,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        textAlign = if (centrado) androidx.compose.ui.text.style.TextAlign.Center else null,
        style = androidx.compose.ui.text.TextStyle(
            fontSynthesis = androidx.compose.ui.text.font.FontSynthesis.All,
            shadow = sombra?.let { androidx.compose.ui.graphics.Shadow(it, Offset(d4, d4), 1f) },
        ),
    )
}

/** El rótulo de sección: rayita naranja y letras espaciadas («CONTINUAR JUGANDO», «RECIENTES»). */
@Composable
fun RotuloOrigami(texto: String, modifier: Modifier = Modifier, px: Float = 19f, color: Color = Color(0xFFE9E0D2)) {
    val esc = LocalEscala.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
        Box(Modifier.size(esc.d(26), esc.d(5)).clip(CircleShape).background(OrigamiColor.naranja))
        OT(texto.uppercase(), px, color = color, peso = FontWeight.Medium, espaciado = px * 0.32f)
    }
}

// ———————————————————————————— papel y grano (se crean una sola vez) ————————————————————————————

object TexturaOrigami {
    /** Papel apenas envejecido con fibras: se usa en multiplicar sobre pestañas, hojas y figuras. */
    val papel: ImageBitmap by lazy { crearPapel(1f) }
    private val papelSuave: ImageBitmap by lazy { crearPapel(.5f) }
    private val papelIntenso: ImageBitmap by lazy { crearPapel(1.5f) }

    /** El papel según Origami Studio › Texturas. */
    fun papelAhora(): ImageBitmap = when (cl.nikalbazu.diptico.estado.OrigamiEstilo.textura) {
        "suaves" -> papelSuave; "intensas" -> papelIntenso; else -> papel
    }
    /** Grano fino para el escenario (en superposición, muy suave). */
    val grano: ImageBitmap by lazy { crearGrano() }

    private fun crearPapel(fuerza: Float): ImageBitmap {
        val n = 256
        val r = java.util.Random(7)
        val base = (255 - 55 * fuerza).toInt().coerceIn(150, 240)
        val px = IntArray(n * n) { val v = base + r.nextInt(256 - base); android.graphics.Color.rgb(v, (v - 4 * fuerza).toInt().coerceAtLeast(0), (v - 12 * fuerza).toInt().coerceAtLeast(0)) }
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        bmp.setPixels(px, 0, n, 0, 0, n, n)
        val c = android.graphics.Canvas(bmp)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE }
        repeat(160) {
            val al = (26 * fuerza).toInt().coerceIn(0, 255)
            p.color = if (r.nextBoolean()) android.graphics.Color.argb(al, 107, 90, 68) else android.graphics.Color.argb(al, 255, 255, 255)
            p.strokeWidth = 0.6f + r.nextFloat()
            val x = r.nextFloat() * n; val y = r.nextFloat() * n; val a = r.nextFloat() * Math.PI.toFloat()
            c.drawLine(x, y, x + kotlin.math.cos(a) * 30f, y + kotlin.math.sin(a) * 30f, p)
        }
        p.style = android.graphics.Paint.Style.FILL
        repeat(40) {
            val al = (15 * fuerza).toInt().coerceIn(0, 255)
            p.color = if (r.nextFloat() < .6f) android.graphics.Color.argb(al, 90, 70, 50) else android.graphics.Color.argb(al, 255, 255, 255)
            c.drawCircle(r.nextFloat() * n, r.nextFloat() * n, 4f + r.nextFloat() * 22f, p)
        }
        return bmp.asImageBitmap()
    }

    private fun crearGrano(): ImageBitmap {
        val n = 192
        val r = java.util.Random(11)
        val px = IntArray(n * n) { val v = r.nextInt(256); android.graphics.Color.rgb(v, v, v) }
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        bmp.setPixels(px, 0, n, 0, 0, n, n)
        return bmp.asImageBitmap()
    }
}

/** El papel como pincel que se repite (para pintar encima de una forma, en multiplicar). */
fun pincelPapel(): ShaderBrush = ShaderBrush(ImageShader(TexturaOrigami.papelAhora(), TileMode.Repeated, TileMode.Repeated))
fun pincelGrano(): ShaderBrush = ShaderBrush(ImageShader(TexturaOrigami.grano, TileMode.Repeated, TileMode.Repeated))

/** Una hoja con bordes apenas torcidos (menús, notas, accesos): [t] es cuánto se tuerce (fracción del lado). */
fun formaHoja(t: Float = 0.015f) = GenericShape { s, _ ->
    moveTo(0f, s.height * t * 1.4f)
    lineTo(s.width * (1f - t * 0.6f), 0f)
    lineTo(s.width, s.height * (1f - t * 1.4f))
    lineTo(s.width * t, s.height)
    close()
}

/** Un camino escrito como en SVG (los íconos del boceto), convertido una sola vez. */
private val cacheCaminos = HashMap<String, Path>()
fun camino(d: String): Path = cacheCaminos.getOrPut(d) { PathParser().parsePathString(d).toPath() }

/** Dibuja un ícono del boceto (cuadro de 36) en el tamaño del Canvas. */
private fun DrawScope.iconoSvg(color: Color, trazos: List<String>, rellenos: List<String> = emptyList(), punteado: List<String> = emptyList()) {
    val k = size.minDimension / 36f
    scale(k, k, Offset.Zero) {
        val st = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        trazos.forEach { drawPath(camino(it), color, style = st) }
        rellenos.forEach { drawPath(camino(it), color) }
        punteado.forEach { drawPath(camino(it), color, style = Stroke(2.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.5f, 3.4f)))) }
    }
}

private fun circulo(cx: Float, cy: Float, r: Float) = "M${cx - r} $cy a$r $r 0 1 0 ${2 * r} 0 a$r $r 0 1 0 ${-2 * r} 0z"
private fun cuadro(x: Float, y: Float, w: Float, h: Float, r: Float) =
    "M${x + r} $y h${w - 2 * r} a$r $r 0 0 1 $r $r v${h - 2 * r} a$r $r 0 0 1 ${-r} $r h${-(w - 2 * r)} a$r $r 0 0 1 ${-r} ${-r} v${-(h - 2 * r)} a$r $r 0 0 1 $r ${-r}z"

/** Los íconos de la navegación ORIGAMI Fold y de los accesos rápidos (líneas de 2,6 en un cuadro de 36). */
@Composable
fun IconoOrigami(id: String, tam: Float, color: Color = OrigamiColor.tinta, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    Canvas(modifier.size(esc.d(tam))) {
        when (id) {
            "inicio" -> iconoSvg(color, listOf("M5 17 18 6l13 11M9 14v15h7v-8h4v8h7V14"))
            "universos" -> iconoSvg(color,
                listOf("M11 11h14c4.5 0 7.5 4 8 10l.6 4c.4 3-3 4.6-5 2.4L25 24H11l-3.6 3.4c-2 2.2-5.4.6-5-2.4l.6-4c.5-6 3.5-10 8-10z", "M11 15v6M8 18h6"),
                listOf(circulo(24f, 16.5f, 1.7f), circulo(27.5f, 20f, 1.7f)))
            "archivo" -> iconoSvg(color, listOf(cuadro(5f, 5f, 11f, 11f, 2.5f), cuadro(20f, 5f, 11f, 11f, 2.5f), cuadro(5f, 20f, 11f, 11f, 2.5f), cuadro(20f, 20f, 11f, 11f, 2.5f)))
            "colecciones" -> iconoSvg(color, listOf("M18 5 4 12l14 7 14-7z", "M4 18l14 7 14-7M4 24l14 7 14-7"))
            "actividad" -> iconoSvg(color, listOf("M4 31h28M9 26v-6M15 26V12M21 26v-9M27 26V8"))
            "estudio" -> iconoSvg(color, listOf("M26 5l5 5-15 15-6 1 1-6z", "M22 9l5 5", "M5 31c3-1 4-3 4-5"))
            "sistema" -> iconoSvg(color, listOf(circulo(18f, 18f, 4.6f), "M18 4v4M18 28v4M4 18h4M28 18h4M8 8l2.8 2.8M25.2 25.2 28 28M8 28l2.8-2.8M25.2 10.8 28 8"),
                punteado = listOf(circulo(18f, 18f, 10f)))
            "favorito" -> iconoSvg(color, listOf("M18 4l4.3 8.9 9.7 1.3-7 6.8 1.7 9.6L18 26l-8.7 4.6 1.7-9.6-7-6.8 9.7-1.3z"))
            "favoritoLleno" -> iconoSvg(color, emptyList(), listOf("M18 4l4.3 8.9 9.7 1.3-7 6.8 1.7 9.6L18 26l-8.7 4.6 1.7-9.6-7-6.8 9.7-1.3z"))
            "ficha" -> iconoSvg(color, listOf(cuadro(6f, 4f, 24f, 28f, 3f), "M11 12h14M11 18h14M11 24h8"))
            "emulador" -> iconoSvg(color, listOf(cuadro(4f, 8f, 28f, 18f, 4f), "M12 30h12M18 26v4"), listOf("M14 13v8l7-4z"))
            "buscar" -> iconoSvg(color, listOf(circulo(15f, 15f, 9f), "M22 22l9 9"))
            "jugar" -> iconoSvg(color, emptyList(), listOf("M9 6v24l20-12z"))
            "bajar" -> iconoSvg(color, listOf("M8 13l10 10 10-10"))
            "subir" -> iconoSvg(color, listOf("M8 23l10-10 10 10"))
            "volver" -> iconoSvg(color, listOf("M22 8 12 18l10 10"))
            // Cualquier otro: un trazo SVG directo (36×36), como los íconos del prototipo.
            else -> if (id.startsWith("M")) iconoSvg(color, listOf(id))
        }
    }
}

/** Marca compartida de ORIGAMI y su nombre editorial. */
@Composable
fun MarcaOrigami(modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
        MarcaLogo(50f, color = Color(0xFFF1E7D8))
        OTItalica("Origami", 38f, peso = FontWeight.SemiBold)
    }
}

/** Batería y hora del dispositivo (datos reales), sin cajitas alrededor. */
@Composable
fun EstadoSistemaOrigami(modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val hora = rememberHora()
    val bateria = rememberBateria()
    val cargando = rememberCargando()
    // 3.0.5: más grande y sobre una pastilla oscura, para leerse sobre cualquier imagen.
    Row(modifier.height(esc.d(64)).clip(RoundedCornerShape(esc.d(32))).background(Color(0xA60D0F10)).padding(horizontal = esc.d(24)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(22))) {
        if (bateria in 0..100) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
                Canvas(Modifier.size(esc.d(58), esc.d(30))) {
                    val k = size.width / 46f
                    drawRoundRect(OrigamiColor.blanco, Offset(1.5f * k, 1.5f * k), Size(38f * k, 21f * k), CornerRadius(4f * k), style = Stroke(2.6f * k))
                    drawRoundRect(OrigamiColor.blanco, Offset(41.5f * k, 8f * k), Size(3.5f * k, 8f * k), CornerRadius(1.5f * k))
                    drawRoundRect(if (bateria <= 15 && !cargando) Color(0xFFFF6B6B) else OrigamiColor.blanco, Offset(5f * k, 5f * k),
                        Size((31f * bateria / 100f).coerceAtLeast(2f) * k, 14f * k), CornerRadius(2f * k))
                    if (cargando) scale(k, k, Offset.Zero) { drawPath(camino("M22 4 15 13h5l-2 7 8-10h-5z"), OrigamiColor.grafito) }
                }
                OT("$bateria%", 32f, peso = FontWeight.SemiBold, fam = "mono", traducir = false)
            }
            Box(Modifier.size(esc.d(6)).clip(CircleShape).background(OrigamiColor.blanco.copy(alpha = .4f)))
        }
        OT(hora, 32f, peso = FontWeight.SemiBold, fam = "mono", traducir = false)
    }
}

/** La guía de botones del mando: círculos claros con la letra y lo que hace. */
@Composable
fun GuiaOrigami(botones: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(30))) {
        botones.forEachIndexed { i, (b, txt) ->
            if (i == botones.size - 1 && botones.size > 2) Box(Modifier.size(esc.d(2), esc.d(26)).background(OrigamiColor.blanco.copy(alpha = .3f)))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(13))) {
                // L1 y R1 son gatillos: dos piezas anchas con forma de hombro, no un círculo apretado.
                if (b == "L1·R1") Row(horizontalArrangement = Arrangement.spacedBy(esc.d(5))) {
                    listOf("L1", "R1").forEach { h ->
                        Box(Modifier.size(esc.d(50), esc.d(38)).clip(RoundedCornerShape(esc.d(9), esc.d(9), esc.d(15), esc.d(15)))
                            .background(Color(0xFFEDE5D8)), contentAlignment = Alignment.Center) {
                            OT(h, 17f, color = Color(0xFF1E1F20), peso = FontWeight.Bold, traducir = false)
                        }
                    }
                } else Box(Modifier.size(esc.d(38)).clip(CircleShape).background(Color(0xFFEDE5D8)), contentAlignment = Alignment.Center) {
                    if (b == "≡") Canvas(Modifier.size(esc.d(18), esc.d(16))) {
                        val k = size.width / 18f
                        listOf(2f, 8f, 14f).forEach { y -> drawLine(Color(0xFF1E1F20), Offset(2f * k, y * k), Offset(16f * k, y * k), 2.6f * k, StrokeCap.Round) }
                    } else OT(b, 20f, color = Color(0xFF1E1F20), peso = FontWeight.Bold, traducir = false)
                }
                OT(txt, 22f, color = Color(0xFFF4EEE4), peso = FontWeight.Medium)
            }
        }
    }
}

// ———————————————————————————— DIPPO (identidad oficial: el pulpito de luz) ————————————————————————————

/**
 * DIPPO tal como es (ui/Dippo.kt), con respiración, parpadeo y saludo. Tocarlo saluda; mantenerlo abre su menú.
 * [cargando] dibuja el anillo naranja mientras se mantiene (con el dedo o con Y).
 */
@Composable
fun DippoOrigami(e: Estado, v: OrigamiVista, tam: Float, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val mueve = LocalMovimiento.current
    // Los colores salen de Estudio › Look de DIPPO (estado de Compose: cambian en vivo).
    val colores = coloresDippoAhora()
    var parpadeo by remember { mutableFloatStateOf(1f) }
    var presionado by remember { mutableFloatStateOf(0f) }
    val saludo = remember { Animatable(0f) }
    LaunchedEffect(mueve) {
        if (!mueve) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(2600L + (Math.random() * 2400).toLong())
            parpadeo = 0.15f; kotlinx.coroutines.delay(120); parpadeo = 1f
        }
    }
    LaunchedEffect(v.saludo) {
        if (v.saludo == 0 || !mueve) return@LaunchedEffect
        saludo.animateTo(1f, tween(320)); saludo.animateTo(1f, tween(260)); saludo.animateTo(0f, tween(380))
    }
    val respira = if (mueve) {
        val t = rememberInfiniteTransition(label = "dippo-respira")
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "y").value
    } else 0f
    val cara = when {
        v.menu == "dippo" || v.nota != null -> CaraDippo.FELIZ
        else -> CaraDippo.NORMAL
    }
    val anillo = v.cargandoDippo || presionado > 0f
    Box(
        modifier.size(esc.d(tam), esc.d(tam * .93f))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { presionado = 1f; tryAwaitRelease(); presionado = 0f },
                    onLongPress = { Origami.abrirMenu("dippo") },
                    onTap = { Origami.saludar(); Origami.decir("¡Hola! Mantenme presionado para ver lo que puedo hacer.", 3800) },
                )
            },
    ) {
        Canvas(Modifier.matchParentSize().graphicsLayer { translationY = -respira * 4f * esc.factor * density }) {
            val k = size.width / 26f
            translate(k * 1f, 0f) { dibujarDippo(k, colores, cara, parpadeo = parpadeo, saludo = saludo.value, ola = respira * 2f - 1f) }
            if (anillo) drawCircle(OrigamiColor.naranja, size.minDimension * .52f, center, style = Stroke(3f * esc.factor * density))
        }
    }
}

/** Lo que dice DIPPO: una nota oscura con borde de papel y tres chispas naranjas. */
@Composable
fun NotaOrigami(texto: String, modifier: Modifier = Modifier, maxAncho: Float = 360f) {
    val esc = LocalEscala.current
    val forma = androidx.compose.foundation.shape.RoundedCornerShape(esc.d(18))
    Box(modifier) {
        Box(
            Modifier.width(esc.d(maxAncho)).clip(forma).background(Color(0xB8111416))
                .border(esc.d(2), Color(0xD1F1E7D8), forma)
                .padding(start = esc.d(22), end = esc.d(24), top = esc.d(15), bottom = esc.d(16)),
        ) { OT(texto, 20f, color = Color(0xFFF2EBDF), fam = "texto", lineas = 3) }
        Canvas(Modifier.size(esc.d(34)).graphicsLayer { translationX = -14f * esc.factor * density; translationY = -34f * esc.factor * density }) {
            val k = size.width / 34f
            listOf(Offset(6f, 22f) to Offset(12f, 10f), Offset(14f, 26f) to Offset(22f, 14f), Offset(22f, 30f) to Offset(30f, 20f)).forEach { (a, b) ->
                drawLine(OrigamiColor.naranja, a * k, b * k, 4f * k, StrokeCap.Round)
            }
        }
    }
}

/** Un menú de papel (DIPPO o el juego): título, opciones y la elegida en naranja. Se usa con mando o con el dedo. */
@Composable
fun MenuPapelOrigami(titulo: String, sobre: String, opciones: List<OpcionOrigami>, elegida: Int, modifier: Modifier = Modifier, ancho: Float = 540f) {
    val esc = LocalEscala.current
    Column(
        modifier.width(esc.d(ancho)).graphicsLayer { shadowElevation = 26f * esc.factor * density; shape = formaHoja(); clip = true }
            .background(OrigamiColor.porcelana)
            .padding(top = esc.d(30), bottom = esc.d(22)),
    ) {
        OT(sobre.uppercase(), 14f, color = Color(0xFF8A7E70), fam = "mono", peso = FontWeight.Medium, espaciado = 3f, modifier = Modifier.padding(horizontal = esc.d(36)))
        OT(titulo, 30f, color = OrigamiColor.tinta, peso = FontWeight.Bold, lineas = 1, modifier = Modifier.padding(start = esc.d(36), end = esc.d(36), top = esc.d(6), bottom = esc.d(12)))
        // Listas largas (por ejemplo las fechas especiales): se ve una ventana de 9 alrededor de la elegida.
        val maxVisibles = 9
        val desde = (elegida - maxVisibles / 2).coerceIn(0, (opciones.size - maxVisibles).coerceAtLeast(0))
        val hasta = (desde + maxVisibles).coerceAtMost(opciones.size)
        if (desde > 0) OT("↑ ${desde} más", 15f, color = Color(0xFF8A7E70), fam = "mono", modifier = Modifier.padding(horizontal = esc.d(36), vertical = esc.d(4)))
        opciones.subList(desde, hasta).forEachIndexed { k, o ->
            val i = desde + k
            Row(
                Modifier.fillMaxWidth().background(if (i == elegida) OrigamiColor.naranja else Color.Transparent)
                    .clickable { Origami.cambiar { it.copy(menuIndice = i) }; o.accion() }
                    .padding(horizontal = esc.d(36), vertical = esc.d(14)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OT(o.titulo, 22f, color = if (i == elegida) Color(0xFF1A0F08) else OrigamiColor.tinta, peso = FontWeight.SemiBold, fam = "texto", modifier = Modifier.weight(1f))
                if (o.valor.isNotEmpty()) OT(o.valor, 17f, color = if (i == elegida) Color(0xFF2A160A) else Color(0xFF6D6357), fam = "mono", traducir = false)
            }
        }
        if (hasta < opciones.size) OT("↓ ${opciones.size - hasta} más", 15f, color = Color(0xFF8A7E70), fam = "mono", modifier = Modifier.padding(horizontal = esc.d(36), vertical = esc.d(4)))
    }
}
