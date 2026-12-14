package cl.nikalbazu.diptico.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.emu.Lanzador
import cl.nikalbazu.diptico.estado.*

/*
 * Origami · la introducción. Una pantalla: el dibujo de cada paso a la izquierda y una hoja de papel a la derecha.
 * Thor: el dibujo arriba (CANVAS) y la hoja abajo (CONTROL). Mando: cruceta elige, A sigue, B vuelve.
 * El estado y lo que hace cada paso están en estado/OrigamiIntro.kt.
 */

@Composable
fun BoxScope.IntroOrigamiUnica(e: Estado) {
    val v by OrigamiIntro.vista.collectAsState()
    if (!v.on) return
    val esc = LocalEscala.current
    Box(Modifier.matchParentSize().background(OrigamiColor.grafito).pointerInput(Unit) { detectTapGestures { } })
    FondoOrigami(Modifier.matchParentSize())
    Box(Modifier.width(esc.d(1130)).height(esc.d(1080))) { DibujoPasoI(e, v, doble = false) }
    HojaIntroI(e, v, Modifier.offset(esc.d(1150), esc.d(90)).width(esc.d(720)).height(esc.d(900)))
}

@Composable
fun BoxScope.IntroOrigamiArriba(e: Estado) {
    val v by OrigamiIntro.vista.collectAsState()
    if (!v.on) return
    Box(Modifier.matchParentSize().background(OrigamiColor.grafito))
    FondoOrigami(Modifier.matchParentSize())
    DibujoPasoI(e, v, doble = true)
}

@Composable
fun BoxScope.IntroOrigamiAbajo(e: Estado) {
    val v by OrigamiIntro.vista.collectAsState()
    if (!v.on) return
    val esc = LocalEscala.current
    Box(Modifier.matchParentSize().background(OrigamiColor.grafito).pointerInput(Unit) { detectTapGestures { } })
    FondoOrigami(Modifier.matchParentSize(), abajo = true)
    HojaIntroI(e, v, Modifier.offset(esc.d(250), esc.d(50)).width(esc.d(940)).height(esc.d(980)))
}


// ———————————————————————————— la hoja ————————————————————————————

@Composable
private fun HojaIntroI(e: Estado, v: IntroVista, modifier: Modifier) {
    val esc = LocalEscala.current
    val pasos = OrigamiIntro.pasos(e, v)
    val p = pasos.getOrElse(v.paso) { "listo" }
    Box(
        modifier.rotate(.6f).graphicsLayer { shadowElevation = 30f * esc.factor * density; shape = formaHoja(.01f); clip = true }
            .drawWithCache { val pp = pincelPapel(); onDrawBehind { drawRect(Color(0xFFF1E7D8)); drawRect(pp, alpha = .55f, blendMode = BlendMode.Multiply) } },
    ) {
        Column(Modifier.fillMaxSize().padding(start = esc.d(56), end = esc.d(48), top = esc.d(52), bottom = esc.d(36))) {
            // Avance: una rayita por paso.
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(6))) {
                pasos.indices.forEach { i -> Box(Modifier.size(esc.d(if (i == v.paso) 44 else 22), esc.d(5)).clip(CircleShape).background(if (i <= v.paso) OrigamiColor.naranja else Color(0x33221F1C))) }
            }
            OT("PASO ${v.paso + 1} DE ${pasos.size} · ${OrigamiIntro.NOMBRE[p]?.uppercase()}", 14f, color = Color(0xFF6F6458), fam = "mono", espaciado = 3f,
                modifier = Modifier.padding(top = esc.d(18)))
            val dEntra = duracionMovimiento(220); val dSale = duracionMovimiento(120)
            AnimatedContent(p, transitionSpec = { fadeIn(tween(dEntra)) togetherWith fadeOut(tween(dSale)) }, label = "paso") { paso ->
                Column(Modifier.padding(top = esc.d(18))) { CuerpoPasoI(e, v, paso) }
            }
        }
        Row(Modifier.align(Alignment.BottomStart).padding(start = esc.d(56), bottom = esc.d(30)), horizontalArrangement = Arrangement.spacedBy(esc.d(26))) {
            PistaBotonI("A", if (p == "listo") "Entrar" else if (p == "ports" && v.op < cl.nikalbazu.diptico.estado.Nativos.PORTS.size) "Marcar" else "Seguir") { OrigamiIntro.siguiente() }
            PistaBotonI("B", if (v.paso == 0) "Saltar" else "Volver") { OrigamiIntro.anterior() }
        }
    }
}

@Composable
private fun PistaBotonI(b: String, texto: String, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Row(Modifier.clickable(onClick = alTocar), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
        Box(Modifier.size(esc.d(34)).clip(CircleShape).background(OrigamiColor.tinta), contentAlignment = Alignment.Center) { OT(b, 17f, color = OrigamiColor.porcelana, peso = FontWeight.Bold, traducir = false) }
        OT(texto, 19f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold)
    }
}

@Composable
private fun TituloI(t: String) = OT(t, 52f, color = OrigamiColor.tinta, peso = FontWeight.Bold, espaciado = -1f, lineas = 2)

@Composable
private fun TextoI(t: String) {
    val esc = LocalEscala.current
    OT(t, 20f, color = Color(0xFF4A433B), fam = "texto", peso = FontWeight.Medium, lineas = 5, interlineado = 28f, modifier = Modifier.padding(top = esc.d(12)))
}

/** Una opción de la hoja (fila). */
@Composable
private fun OpcionHojaI(texto: String, sub: String, elegida: Boolean, puesta: Boolean, alTocar: () -> Unit) {
    val esc = LocalEscala.current
    Row(
        Modifier.fillMaxWidth().height(esc.d(56)).clip(RoundedCornerShape(esc.d(8)))
            .background(if (elegida) OrigamiColor.naranja else Color(0x14221F1C)).clickable(onClick = alTocar).padding(horizontal = esc.d(18)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OT(texto, 21f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold, traducir = false, modifier = Modifier.weight(1f))
        if (sub.isNotEmpty()) OT(sub, 14f, color = if (elegida) Color(0xFF2A160A) else Color(0xFF6F6458), fam = "mono", traducir = false)
        if (puesta) OT("✓", 20f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false, modifier = Modifier.padding(start = esc.d(10)))
    }
}

@Composable
private fun ContinuarI(texto: String = "Continuar", enfocado: Boolean = false) {
    val esc = LocalEscala.current
    Box(
        Modifier.padding(top = esc.d(24)).height(esc.d(58)).clip(CircleShape).background(OrigamiColor.tinta)
            .then(if (enfocado) Modifier.border(esc.d(3), OrigamiColor.naranja, CircleShape) else Modifier)
            .clickable { OrigamiIntro.siguiente() }.padding(horizontal = esc.d(34)),
        contentAlignment = Alignment.Center,
    ) { OT(texto, 21f, color = OrigamiColor.porcelana, peso = FontWeight.Bold) }
}

@Composable
private fun CuerpoPasoI(e: Estado, v: IntroVista, p: String) {
    val esc = LocalEscala.current
    val ctx = LocalContext.current
    when (p) {
        "hola" -> {
            TituloI("Hola.")
            TextoI("Vamos a dejar Origami listo en unos minutos. Todo se puede cambiar después, en Estudio y Sistema.")
            ContinuarI("Comenzar")
        }
        "idioma" -> {
            TituloI("¿En qué idioma?")
            Column(Modifier.padding(top = esc.d(18)), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
                Idioma.IDIOMAS.forEachIndexed { i, (cod, nombre) ->
                    OpcionHojaI(nombre, cod.uppercase(), i == v.op, cod == e.idioma) { OrigamiIntro.elegir(i) }
                }
            }
            ContinuarI()
        }
        "pantallas" -> {
            TituloI("¿Una o dos pantallas?")
            TextoI("Con dos, arriba se ve el juego en grande y abajo controlas todo. Lo detecto solo; si me equivoco, elige aquí.")
            Column(Modifier.padding(top = esc.d(16)), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
                OpcionHojaI("Dos pantallas", "Thor", v.op == 0, !e.unaPantalla) { OrigamiIntro.elegir(0) }
                OpcionHojaI("Una pantalla", "", v.op == 1, e.unaPantalla) { OrigamiIntro.elegir(1) }
            }
            ContinuarI()
        }
        "biblioteca" -> {
            val n = e.juegos.count { e.datos[it.clave]?.oculto != true }
            TituloI(if (n == 0) "Tu biblioteca" else "Ya encontré tus juegos")
            TextoI(if (n == 0) "Elige la carpeta donde guardas tus juegos (la que tiene snes, ps2, gba…). Origami los ordena por consola."
            else "$n juegos en ${e.consolasConJuegos.size} universos. Si tienes otra carpeta, puedes sumarla.")
            Column(Modifier.padding(top = esc.d(16)), verticalArrangement = Arrangement.spacedBy(esc.d(8))) {
                OpcionHojaI("Continuar", "", v.op == 0, false) { OrigamiIntro.elegir(0); OrigamiIntro.siguiente() }
                OpcionHojaI(if (n == 0) "Elegir la carpeta de juegos" else "Elegir otra carpeta", "", v.op == 1, false) { OrigamiIntro.elegir(1); OrigamiIntro.siguiente() }
            }
        }
        "emuladores" -> {
            val l = e.consolasEmu
            val faltan = l.filter { !Diptico.emuladorListo(it) }
            TituloI("Emuladores")
            TextoI(if (l.isEmpty()) "Cuando tengas juegos, aquí reviso con qué se abre cada consola."
            else if (faltan.isEmpty()) "Todas tus consolas tienen con qué abrirse."
            else "Falta${if (faltan.size == 1) "" else "n"} ${faltan.size}: ${faltan.take(3).joinToString(", ") { it.nombre }}${if (faltan.size > 3) "…" else ""}. Los instalas desde Sistema › Juegos y emuladores.")
            OT("¿Sumamos también los ports? Son juegos que corren solos en Android, sin emulador.", 20f, color = OrigamiColor.tinta, fam = "texto",
                peso = FontWeight.SemiBold, lineas = 3, modifier = Modifier.padding(top = esc.d(22)))
            Row(Modifier.padding(top = esc.d(14)), horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                listOf("Sí, mostrarme cuáles", "Ahora no").forEachIndexed { i, t ->
                    Box(Modifier.weight(1f).height(esc.d(58)).clip(RoundedCornerShape(esc.d(8))).background(if (v.op == i) OrigamiColor.naranja else Color(0x14221F1C))
                        .clickable { OrigamiIntro.elegir(i) }, contentAlignment = Alignment.Center) {
                        OT(t, 19f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold)
                    }
                }
            }
            ContinuarI()
        }
        "ports" -> {
            val total = Nativos.PORTS.size
            TituloI("Ports")
            TextoI("Marca los que quieres. Al terminar los bajo uno por uno; cada uno usa tu copia del juego original.")
            val st = rememberLazyGridState()
            LaunchedEffect(v.op) { if (v.op < total) st.animateScrollToItem((v.op - 4).coerceAtLeast(0)) }
            LazyVerticalGrid(GridCells.Fixed(2), Modifier.padding(top = esc.d(12)).fillMaxWidth().height(esc.d(380)), state = st,
                horizontalArrangement = Arrangement.spacedBy(esc.d(8)), verticalArrangement = Arrangement.spacedBy(esc.d(6)), contentPadding = PaddingValues(bottom = esc.d(10))) {
                itemsIndexed(Nativos.PORTS) { i, port ->
                    val ya = Lanzador.instalado(ctx, port.paquete)
                    val marcado = port.paquete in v.elegidos
                    Row(Modifier.fillMaxWidth().height(esc.d(56)).clip(RoundedCornerShape(esc.d(8)))
                        .background(if (i == v.op) OrigamiColor.naranja else Color(0x14221F1C))
                        .clickable { if (!ya) OrigamiIntro.marcarPort(port.paquete) }.padding(horizontal = esc.d(12)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                        Box(Modifier.size(esc.d(22)).clip(RoundedCornerShape(esc.d(5))).background(if (marcado || ya) OrigamiColor.tinta else Color.Transparent)
                            .border(esc.d(2), OrigamiColor.tinta, RoundedCornerShape(esc.d(5))))
                        Column(Modifier.weight(1f)) {
                            OT(port.nombre, 16f, color = OrigamiColor.tinta, peso = FontWeight.SemiBold, traducir = false)
                            OT(if (ya) "instalado" else port.origen, 12f, color = if (ya) Color(0xFF2F8F5B) else Color(0xFF6F6458), fam = "mono", traducir = false)
                        }
                    }
                }
            }
            ContinuarI(if (v.elegidos.isEmpty()) "Continuar sin ports" else "Continuar · ${v.elegidos.size}", enfocado = v.op >= total)
        }
        "estilo" -> {
            TituloI("Tu color")
            TextoI("El acento marca lo elegido y las acciones. Cambia en vivo; después hay más en Estudio.")
            Row(Modifier.padding(top = esc.d(22)), horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                OrigamiEstilo.ACENTOS.forEachIndexed { i, (_, _, col) ->
                    Box(Modifier.size(esc.d(64)).then(if (i == v.op) Modifier.border(esc.d(3), OrigamiColor.tinta, CircleShape).padding(esc.d(6)) else Modifier)
                        .clip(CircleShape).background(Color(col)).clickable { OrigamiIntro.elegir(i) })
                }
            }
            OT(OrigamiEstilo.ACENTOS.getOrNull(v.op)?.second ?: "", 16f, color = Color(0xFF6F6458), fam = "mono", modifier = Modifier.padding(top = esc.d(12)))
            ContinuarI()
        }
        "controles" -> {
            TituloI("Tus botones")
            Column(Modifier.padding(top = esc.d(14)), verticalArrangement = Arrangement.spacedBy(esc.d(6))) {
                listOf(
                    "A" to "Jugar y elegir", "B" to "Volver", "X" to "Ficha del juego", "Y" to "Favorito · mantener: menú de DIPPO",
                    "L1 R1" to "Saltar juegos · cambiar de vista", "Select" to "Tu espacio", "Start" to "Centro de control",
                ).forEach { (b, t) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                        Box(Modifier.width(esc.d(84)).height(esc.d(36)).clip(CircleShape).background(OrigamiColor.tinta), contentAlignment = Alignment.Center) {
                            OT(b, 15f, color = OrigamiColor.porcelana, peso = FontWeight.Bold, traducir = false)
                        }
                        OT(t, 19f, color = OrigamiColor.tinta, fam = "texto", peso = FontWeight.SemiBold)
                    }
                }
            }
            TextoI("Cada botón hace una sola cosa. Todo se puede hacer también con el dedo.")
            ContinuarI()
        }
        else -> {
            val n = e.juegos.count { e.datos[it.clave]?.oculto != true }
            TituloI("Todo listo.")
            TextoI(listOfNotNull(
                if (e.unaPantalla) "Una pantalla" else "Dos pantallas",
                "$n juegos", "${e.consolasConJuegos.size} universos",
                v.elegidos.size.takeIf { it > 0 }?.let { "$it ${if (it == 1) "port" else "ports"} por bajar" },
                "color ${OrigamiEstilo.ACENTOS.firstOrNull { it.first == OrigamiEstilo.acento }?.second?.lowercase() ?: ""}",
            ).joinToString(" · "))
            ContinuarI("Entrar a Origami")
        }
    }
}

// ———————————————————————————— el dibujo de cada paso ————————————————————————————

@Composable
private fun BoxScope.DibujoPasoI(e: Estado, v: IntroVista, doble: Boolean) {
    val esc = LocalEscala.current
    val p = OrigamiIntro.pasos(e, v).getOrElse(v.paso) { "listo" }
    val dEntra = duracionMovimiento(320); val dSale = duracionMovimiento(160)
    AnimatedContent(p, Modifier.matchParentSize(), transitionSpec = { fadeIn(tween(dEntra)) togetherWith fadeOut(tween(dSale)) }, label = "dibujo") { paso ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (paso) {
                "hola" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MarcaLogo(170f, color = Color(0xFFF1E7D8))
                    OTItalica("Origami", 150f, sombra = Color(0x59000000), modifier = Modifier.padding(top = esc.d(30)))
                    OT("A new way to unfold your games.", 28f, color = OrigamiColor.naranja, fam = "texto", peso = FontWeight.SemiBold, traducir = false,
                        modifier = Modifier.padding(top = esc.d(18)))
                }
                "idioma" -> {
                    val saludo = when (e.idioma) { "en" -> "Hello"; "pt" -> "Olá"; "zh" -> "你好"; "ja" -> "こんにちは"; else -> "Hola" }
                    OTItalica(saludo, 200f, sombra = Color(0x59000000))
                }
                "pantallas" -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(esc.d(26))) {
                    val dos = v.op == 0
                    Box(Modifier.size(esc.d(560), esc.d(315)).clip(RoundedCornerShape(esc.d(18))).background(Color(0xFF2B2E32)).border(esc.d(6), OrigamiColor.porcelana, RoundedCornerShape(esc.d(18))))
                    if (dos) Box(Modifier.size(esc.d(380), esc.d(330)).clip(RoundedCornerShape(esc.d(18))).background(Color(0xFF2B2E32)).border(esc.d(6), OrigamiColor.naranja, RoundedCornerShape(esc.d(18))))
                }
                "biblioteca" -> {
                    val n = e.juegos.count { e.datos[it.clave]?.oculto != true }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OTItalica("${n * v.conteo / 100}", 190f, sombra = Color(0x59000000))
                        OT(if (n == 1) "juego" else "juegos", 40f, color = OrigamiColor.porcelana, peso = FontWeight.Bold)
                        OT("${e.consolasConJuegos.size * v.conteo / 100} universos", 26f, color = OrigamiColor.naranja, fam = "mono", traducir = false,
                            modifier = Modifier.padding(top = esc.d(14)))
                    }
                }
                "emuladores" -> Column(verticalArrangement = Arrangement.spacedBy(esc.d(16))) {
                    e.consolasEmu.take(8).chunked(4).forEach { fila ->
                        Row(horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
                            fila.forEach { c ->
                                val ok = Diptico.emuladorListo(c)
                                TarjetaPapel(200f, 150f, false) { _ ->
                                    Box(Modifier.fillMaxWidth().height(esc.d(44)).background(c.color))
                                    OT(c.nombre, 30f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false, modifier = Modifier.padding(start = esc.d(16), top = esc.d(54)))
                                    OT(if (ok) "✓ listo" else "↓ falta", 15f, color = if (ok) Color(0xFF2F8F5B) else OrigamiColor.naranja, fam = "mono", traducir = false,
                                        modifier = Modifier.align(Alignment.BottomStart).padding(start = esc.d(16), bottom = esc.d(12)))
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(esc.d(16))) {
                        TarjetaPapel(416f, 110f, v.ports, relleno = Color(0xFF2B2E32)) { sel ->
                            OT("PORTS", 30f, color = if (sel) OrigamiColor.tinta else OrigamiColor.porcelana, peso = FontWeight.Bold, traducir = false,
                                modifier = Modifier.padding(start = esc.d(18), top = esc.d(18)))
                            OT(if (v.ports) "Sí, también" else "Ahora no", 16f, color = if (sel) Color(0xFF2A160A) else Color(0xFFCFC6B8), fam = "mono",
                                modifier = Modifier.align(Alignment.BottomStart).padding(start = esc.d(18), bottom = esc.d(14)))
                        }
                    }
                }
                "ports" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OTItalica("${v.elegidos.size}", 200f, sombra = Color(0x59000000))
                    OT(if (v.elegidos.size == 1) "port en tu colección" else "ports en tu colección", 34f, color = OrigamiColor.porcelana, peso = FontWeight.Bold)
                    Nativos.PORTS.getOrNull(v.op)?.let { port ->
                        OT("${port.nombre} · ${port.original}", 24f, color = OrigamiColor.naranja, fam = "texto", peso = FontWeight.SemiBold, traducir = false,
                            modifier = Modifier.padding(top = esc.d(20)))
                    }
                }
                "estilo" -> Box(Modifier.size(esc.d(if (doble) 1100 else 900), esc.d(if (doble) 620 else 506)).rotate(-1.4f)
                    .graphicsLayer { shadowElevation = 26f * esc.factor * density; shape = RoundedCornerShape(esc.d(12)); clip = true }
                    .border(esc.d(8), OrigamiColor.porcelana, RoundedCornerShape(esc.d(12)))) { MiniInicioO(e) }
                "controles" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(esc.d(640), esc.d(300)).clip(RoundedCornerShape(esc.d(150))).background(Color(0xFF2B2E32)).border(esc.d(6), OrigamiColor.porcelana, RoundedCornerShape(esc.d(150)))) {
                        Row(Modifier.align(Alignment.CenterEnd).padding(end = esc.d(80)), horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                            listOf("Y", "X", "B", "A").forEach { b ->
                                Box(Modifier.size(esc.d(58)).clip(CircleShape).background(if (b == "A") OrigamiColor.naranja else OrigamiColor.porcelana), contentAlignment = Alignment.Center) {
                                    OT(b, 24f, color = OrigamiColor.tinta, peso = FontWeight.Bold, traducir = false)
                                }
                            }
                        }
                        Box(Modifier.align(Alignment.CenterStart).padding(start = esc.d(90)).size(esc.d(110)).clip(CircleShape).background(Color(0x33F1E7D8)))
                    }
                }
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GrullaOrigami(OrigamiColor.porcelana, Modifier.size(esc.d(520)))
                    OTItalica("¡Listo!", 110f, sombra = Color(0x59000000))
                }
            }
        }
    }
}
