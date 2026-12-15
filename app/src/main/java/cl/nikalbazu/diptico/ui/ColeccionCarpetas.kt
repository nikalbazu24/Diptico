package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.togetherWith
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.semantics.contentDescription
import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/*
 * Colección viva · carpetas de consolas (bocetos 6a, 6b y 6c; docs/coleccion-viva.md).
 */

// ———————————————————————————— la consola ————————————————————————————

/**
 * Imágenes de las consolas: una foto de estudio de cada una (hecha en el computador a partir de los modelos 3D,
 * con fondo transparente) que va dentro de la app. Antes se dibujaban en 3D en vivo con Filament, pero ese motor
 * se caía en la Thor y usaba más de 1 GB de memoria; una imagen pesa ~25 KB y no se cae.
 * Se guardan las últimas en memoria para que cambiar de consola sea instantáneo.
 */
internal object ImagenesConsola {
    private val cache = android.util.LruCache<String, ImageBitmap>(6)
    private val fondos = android.util.LruCache<String, ImageBitmap>(6)
    fun limpiar() { cache.evictAll(); fondos.evictAll() }
    /** Qué consolas traen foto: se lee la carpeta de una vez (antes se leía en cada cambio de consola, en el hilo principal). */
    @Volatile private var conFoto: Set<String>? = null
    fun hay(ctx: android.content.Context, id: String): Boolean {
        val l = conFoto ?: runCatching { ctx.assets.list("consolas")?.toSet() }.getOrNull().orEmpty().also { conFoto = it }
        return "$id.webp" in l
    }
    fun enMemoria(id: String): ImageBitmap? = cache.get(id)
    fun fondoEnMemoria(id: String): ImageBitmap? = fondos.get(id)
    /** La imagen entera (solo en un hilo de fondo). */
    fun cargar(ctx: android.content.Context, id: String): ImageBitmap? = cache.get(id) ?: runCatching {
        ctx.assets.open("consolas/$id.webp").use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
    }.getOrNull()?.also { cache.put(id, it) }
    /** Una versión diminuta (≈40 px): estirada a pantalla completa se ve como un difuminado suave, sin costo. */
    fun fondo(ctx: android.content.Context, id: String): ImageBitmap? = fondos.get(id) ?: runCatching {
        val o = BitmapFactory.Options().apply { inSampleSize = 16 }
        ctx.assets.open("consolas/$id.webp").use { BitmapFactory.decodeStream(it, null, o) }?.asImageBitmap()
    }.getOrNull()?.also { fondos.put(id, it) }
}

/**
 * La consola: su imagen flotando suave, con sombra en el piso. Con el dedo se inclina hacia los lados y vuelve sola.
 * (Se sigue llamando Consola3D para no cambiar las pantallas que la usan.)
 */
@Composable
fun Consola3D(c: Consola, modifier: Modifier = Modifier) {
    val id = Modelos3D.idDe(c.id)
    val mover = LocalMovimiento.current
    val ola = if (mover) {
        val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "flota")
        t.animateFloat(-1f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(3200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse), label = "ola")
    } else remember { mutableStateOf(0f) }
    val giro = remember { Animatable(0f) }
    val giroX = remember { Animatable(0f) }
    // El stick derecho la inclina igual que el dedo; al soltarlo vuelve sola.
    val stickY by animateFloatAsState(GiroCaja.x * 30f, androidx.compose.animation.core.spring(0.7f, 180f), label = "stickY")
    val stickX by animateFloatAsState(-GiroCaja.y * 18f, androidx.compose.animation.core.spring(0.7f, 180f), label = "stickX")
    val alcance = rememberCoroutineScope()
    Box(modifier.testTag("consola-3d").pointerInput(Unit) {
        detectDragGestures(
            onDragEnd = {
                alcance.launch { giro.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = .45f, stiffness = 120f)) }
                alcance.launch { giroX.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = .45f, stiffness = 120f)) }
            },
        ) { cambio, d ->
            cambio.consume()
            alcance.launch { giro.snapTo((giro.value + d.x * 0.12f).coerceIn(-28f, 28f)) }
            alcance.launch { giroX.snapTo((giroX.value - d.y * 0.10f).coerceIn(-16f, 16f)) }
        }
    }, contentAlignment = Alignment.Center) {
        // Cada consola es su propio contenido: al cambiar de carpeta la de antes se va y la nueva entra.
        val t1 = duracionMovimiento(260); val t2 = duracionMovimiento(380); val t3 = duracionMovimiento(180)
        androidx.compose.animation.AnimatedContent(
            targetState = c, contentKey = { it.id },
            transitionSpec = {
                (androidx.compose.animation.fadeIn(tween(t1)) +
                    androidx.compose.animation.scaleIn(tween(t2, easing = CurvaPosarse), initialScale = 0.9f)) togetherWith
                    androidx.compose.animation.fadeOut(tween(t3))
            }, label = "consola-img", modifier = Modifier.fillMaxSize(),
        ) { k -> ImagenConsola(k, ola, { giro.value + stickY }, { giroX.value + stickX }) }
    }
}

@Composable
private fun ImagenConsola(c: Consola, ola: State<Float>, giroY: () -> Float, giroX: () -> Float) {
    val ctx = LocalContext.current
    val id = Modelos3D.idDe(c.id)
    val existe = remember(id) { ImagenesConsola.hay(ctx, id) }
    var img by remember(id) { mutableStateOf(ImagenesConsola.enMemoria(id)) }
    LaunchedEffect(id) {
        if (img == null && existe) img = withContext(Dispatchers.IO) { ImagenesConsola.cargar(ctx, id) }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val pintura = img
        if (pintura == null) {
            if (!existe) IconoConsola(c, 260f, c.color.copy(alpha = .22f))
        } else {
            // Sombra en el piso: un óvalo difuso que se achica cuando la consola sube.
            Canvas(Modifier.fillMaxSize()) {
                val k = 1f - ola.value * 0.06f
                val w = size.width * 0.62f * k
                val h = size.height * 0.07f * k
                val cy = size.height * 0.9f
                drawOval(Brush.radialGradient(listOf(Color.Black.copy(alpha = .45f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width / 2, cy), radius = w / 2),
                    topLeft = androidx.compose.ui.geometry.Offset(size.width / 2 - w / 2, cy - h / 2),
                    size = androidx.compose.ui.geometry.Size(w, h))
            }
            androidx.compose.foundation.Image(pintura, contentDescription = c.nombre,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                modifier = Modifier.fillMaxSize(0.86f).graphicsLayer {
                    translationY = ola.value * size.height * 0.025f - size.height * 0.03f
                    rotationY = giroY()
                    rotationX = giroX()
                    cameraDistance = 14f * density
                })
        }
    }
}

/** El fondo de la pantalla de la consola: su propia imagen, enorme y difuminada, teñida con su color. */
@Composable
fun FondoConsolaCV(e: Estado, c: Consola?, modifier: Modifier = Modifier, mostrarEtiqueta: Boolean = true) {
    val fondo = rememberFondo(e, c)
    if (fondo.imagen != null) { FondoJuegoEmblema(fondo, modifier, mostrarEtiqueta); return }
    val ctx = LocalContext.current
    val id = c?.let { Modelos3D.idDe(it.id) } ?: ""
    var img by remember(id) { mutableStateOf(ImagenesConsola.fondoEnMemoria(id)) }
    LaunchedEffect(id) {
        if (img == null && id.isNotEmpty() && ImagenesConsola.hay(ctx, id)) img = withContext(Dispatchers.IO) { ImagenesConsola.fondo(ctx, id) }
    }
    androidx.compose.animation.Crossfade(img, animationSpec = tween(duracionMovimiento(420)), label = "fondo", modifier = modifier) { pintura ->
        if (pintura != null) androidx.compose.foundation.Image(pintura, contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            filterQuality = androidx.compose.ui.graphics.FilterQuality.Low,
            alpha = .30f, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.25f; scaleY = 1.25f })
    }
}

/** El fondo de la consola, calculado solo cuando cambia algo que lo afecta (no en cada cuadro). */
@Composable
fun rememberFondo(e: Estado, c: Consola?): FondoConsola =
    remember(c?.id, e.consolasPropias[c?.id ?: ""], e.extra.fondoConsolas, e.juegosPorConsola[c?.id ?: ""], e.datos) { fondoDeConsola(e, c) }

/**
 * El juego emblema de fondo: su imagen grande apenas difuminada (que se note cuál es) y oscurecida hacia el lado del
 * texto, con su nombre en una píldora chica abajo a la derecha. Cambia con un fundido al pasar de consola.
 */
@Composable
private fun FondoJuegoEmblema(fondo: FondoConsola, modifier: Modifier, mostrarEtiqueta: Boolean = true) {
    val esc = LocalEscala.current
    val col = LocalColeccion.current
    androidx.compose.animation.Crossfade(fondo, animationSpec = tween(duracionMovimiento(480)), label = "emblema", modifier = modifier) { f ->
        Box(Modifier.fillMaxSize()) {
            val img = rememberImagen(f.imagen, 1280)
            if (img != null) androidx.compose.foundation.Image(img, contentDescription = f.juego,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop, alpha = .92f,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.04f; scaleY = 1.04f }
                    .then(if (android.os.Build.VERSION.SDK_INT >= 31) Modifier.blur(esc.d(3)) else Modifier))
            // Oscurece donde va el texto (izquierda y abajo) para que se lea, y deja el arte más limpio a la derecha.
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to col.fondo.copy(alpha = .82f), .45f to col.fondo.copy(alpha = .38f), 1f to Color.Transparent)))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.6f to Color.Transparent, 1f to col.fondo.copy(alpha = .6f))))
            if (mostrarEtiqueta && img != null && f.juego != null) Row(
                Modifier.align(Alignment.TopEnd).padding(end = esc.d(64), top = esc.d(120)).clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = .38f)).padding(horizontal = esc.d(18), vertical = esc.d(8)),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(10)),
            ) {
                TB(when (f.modo) { "historico" -> "EMBLEMA"; "emblema" -> "TU MÁS JUGADO"; else -> "DE FONDO" }, 15f, color = Color.White.copy(alpha = .7f), peso = FontWeight.ExtraBold, espaciado = 2f)
                TB(f.juego, 20f, color = Color.White, peso = FontWeight.ExtraBold, traducir = false)
            }
        }
    }
}

// ———————————————————————————— 6a · Thor arriba ————————————————————————————

/** El ícono de la carpeta: el propio (6d) o el degradado del color con la sigla. */
@Composable
private fun IconoCarpetaCV(e: Estado, c: Consola, modifier: Modifier, sigla: Float) {
    val propia = e.consolasPropias[c.id]?.portadaCarpeta
    // Con un ícono propio NO va el degradado del color de la consola detrás: el ícono reemplaza a la carpeta por completo.
    val fondo = if (propia != null) Modifier.background(Color(0xFF10121F)) else Modifier.background(Brush.linearGradient(listOf(c.color, Color(0xFF0D0F1C))))
    Box(modifier.then(fondo), contentAlignment = Alignment.Center) {
        if (propia != null) PortadaCarpetaRuta(propia, c.id, Modifier.fillMaxSize(), maxLado = 360)
        else IconoConsola(c, sigla, Color.Transparent)
    }
}
