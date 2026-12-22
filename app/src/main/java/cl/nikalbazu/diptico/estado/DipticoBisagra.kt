package cl.nikalbazu.diptico.estado

import cl.nikalbazu.diptico.audio.Sonidos
import cl.nikalbazu.diptico.audio.Vibracion
import cl.nikalbazu.diptico.data.Consolas

/*
 * Bisagra: el menú que sale al mantener apretado a DIPPO y las secciones de tu perfil.
 * Todo usa funciones que Díptico ya tenía: aquí solo se eligen y se mueven.
 */

// ---------- Menú de DIPPO ----------

/** Lo abre mantener apretado a DIPPO con el dedo, o mantener L3 con el mando. */
fun Diptico.abrirMenuDippo() {
    val e = estado.value
    if (!e.configurado || !e.extra.bisagra || e.sesion != null || e.extra.menuDippo >= 0 || e.panel != Panel.NINGUNO) return
    Sonidos.abrir(); Vibracion.elegir()
    actualizar { it.copy(extra = it.extra.copy(menuDippo = 0)) }
}

fun Diptico.cerrarMenuDippo() {
    if (estado.value.extra.menuDippo >= 0) { Sonidos.atras(); actualizar { it.copy(extra = it.extra.copy(menuDippo = -1)) } }
}

/** Dónde estás: "widgets", "consola" o "juego". DIPPO ofrece cosas distintas en cada parte. */
fun lugarDippo(e: Estado): String = if (e.inicio == "widgets") "widgets" else if (e.enSistemas) "consola" else if (e.seleccionado != null) "juego" else "nada"

fun Diptico.opcionesDippo(e: Estado): List<Opcion> {
    fun pide(t: String) { cerrarMenuDippo(); abrirAsistente(); preguntar(t) }
    val l = mutableListOf(
        Opcion("Hablarle", "Con tu voz", Icono.MICROFONO, "Te escucho. Dime qué necesitas.") { cerrarMenuDippo(); hablarConBisa() },
        Opcion("Escribirle", "Abre el teclado", Icono.LAPIZ, "Escríbeme lo que quieras: trucos, qué jugar o cambiar algo de Díptico.") { cerrarMenuDippo(); abrirAsistente(); escribirAlAsistente() },
    )
    val j = e.seleccionado
    val c = Consolas.porId(e.consolaSel)
    when (lugarDippo(e)) {
        "juego" -> if (j != null) {
            val paso = e.datos[j.clave]?.paso.orEmpty()
            l += Opcion("Un truco", j.titulo, Icono.CHISPA, "Te doy una pista corta, y si no alcanza, vamos de a poco.") { pide("Dame un buen truco o consejo para ${j.titulo}.") }
            l += Opcion("¿De qué trata?", "Sin contarte el final", Icono.BIBLIOTECA, "Te cuento la historia sin arruinarte nada.") { pide("¿De qué trata ${j.titulo}? Cuéntame sin decirme el final.") }
            l += Opcion("Seguir donde quedé", paso.ifBlank { "Anota tu próximo paso" }, Icono.CONTINUAR,
                if (paso.isBlank()) "Anota tu próximo paso y te ayudo desde ahí." else "Ibas a esto: $paso. ¿Quieres una pista?") {
                if (paso.isBlank()) { cerrarMenuDippo(); abrirPaso() } else pide("En ${j.titulo} mi próximo paso es: $paso. Dame una pista corta para lograrlo.")
            }
        }
        "consola" -> if (c != null) {
            l += Opcion("Un juego para hoy", "De ${c.nombre}", Icono.DADO, "Elijo uno de esta consola por ti.") { pide("Recomiéndame un juego de mi colección de ${c.bonito} para hoy y dime por qué.") }
            l += Opcion("Cuéntame de esta consola", c.bonito, Icono.BIBLIOTECA, "Su historia y lo que la hizo especial.") { pide("Cuéntame en pocas palabras la historia de la consola ${c.bonito}.") }
            ultimoDeConsola(e, c.id)?.let { u -> l += Opcion("Lo último que jugué aquí", u.titulo, Icono.CONTINUAR, "Vuelves directo a ese juego.") { cerrarMenuDippo(); seguirCon(u) } }
        }
        "widgets" -> {
            l += Opcion("Ordenar mi página", "Mover y cambiar tamaños", Icono.EDITAR, "Entras a editar tus widgets.") { cerrarMenuDippo(); editarWidgets() }
            l += Opcion("Agregar un widget", "Abre la Galería", Icono.APPS, "Hay para jugar, organizarte y mirar tu colección.") { cerrarMenuDippo(); abrirGaleriaWidgets() }
        }
    }
    l += Opcion("¿Qué juego hoy?", "Tres ideas tuyas", Icono.MANDO, "Te doy tres ideas de tu propia biblioteca.") { pide("¿Qué juego de mi colección me recomiendas para hoy? Dame 3 opciones y por qué.") }
    l += Opcion("Cámbiame el tema", "Uno que te sorprenda", Icono.PALETA, "Te pongo otro tema. Si no te gusta, aprieta A y pruebo otro.") {
        val otros = todosLosTemas().filter { it.id != estado.value.tema }
        if (otros.isNotEmpty()) { val t = otros.random(); elegirTema(t.id); avisar("Te puse «${t.nombre}»") }
    }
    return l
}

/** Lo que se cambia ahí mismo, al pie del menú: saludo, voz, color y el resto de sus ajustes. */
fun Diptico.ajustesDippo(e: Estado): List<Opcion> = listOf(
    Opcion("Saludo", if (e.extra.dippoSaludo) "Sí" else "No", ayuda = "Si te saludo y te propongo ideas al llegar.") {
        val v = !estado.value.extra.dippoSaludo; almacen.guardarBool("dippoSaludo", v); actualizar { it.copy(extra = it.extra.copy(dippoSaludo = v)) }
    },
    Opcion("Voz", if (e.extra.dippoVoz) "Sí" else "No", ayuda = "Si te respondo en voz alta cuando me hablas.") {
        val v = !estado.value.extra.dippoVoz; almacen.guardarBool("dippoVoz", v); actualizar { it.copy(extra = it.extra.copy(dippoVoz = v)) }
    },
    Opcion("Color", when (e.extra.dippoColor) { "dia" -> "De día"; "noche" -> "De noche"; else -> "Según la hora" }, ayuda = "Mis colores de día, de noche o según la hora.") {
        val v = COLORES_DIPPO[(COLORES_DIPPO.indexOf(estado.value.extra.dippoColor) + 1).mod(COLORES_DIPPO.size)]
        almacen.guardarTexto("dippoColor", v); actualizar { it.copy(extra = it.extra.copy(dippoColor = v)) }
    },
    Opcion("Ajustes", "", Icono.AJUSTES, "Todo lo demás que puedes cambiar de mí.") { cerrarMenuDippo(); abrirMenu(Seccion.G_DIPPO) },
)

/** ↑ ↓ recorren las opciones; en la fila de abajo, ← → pasan entre saludo, voz, color y ajustes. */
fun Diptico.moverMenuDippo(dx: Int, dy: Int) {
    val e = estado.value
    val n = opcionesDippo(e).size
    val i = e.extra.menuDippo
    if (i < 0) return
    val pie = i >= n
    val s = when {
        dy > 0 -> if (pie) i else i + 1
        dy < 0 -> if (pie) n - 1 else (i - 1).coerceAtLeast(0)
        dx != 0 && pie -> (i + dx).coerceIn(n, n + 3)
        else -> i
    }
    if (s != i) { Sonidos.mover(); Vibracion.mover(); actualizar { it.copy(extra = it.extra.copy(menuDippo = s)) } }
}

fun Diptico.usarMenuDippo(i: Int = estado.value.extra.menuDippo) {
    val e = estado.value
    val l = opcionesDippo(e) + ajustesDippo(e)
    val o = l.getOrNull(i) ?: return
    if (e.extra.menuDippo >= 0 && e.extra.menuDippo != i) actualizar { it.copy(extra = it.extra.copy(menuDippo = i)) }
    Vibracion.elegir()
    o.accion()
}

// ---------- Tu perfil por secciones ----------

val SECCIONES_PERFIL = listOf("Resumen", "Logros de Díptico", "RetroAchievements", "Recompensas")

fun Diptico.irSeccionPerfil(s: Int) {
    val n = s.mod(SECCIONES_PERFIL.size)
    if (n == 2 && estado.value.perfilRA == null && estado.value.usuarioRA.isNotBlank()) cargarPerfilRA()
    Sonidos.pagina(); Vibracion.mover()
    actualizar { it.copy(extra = it.extra.copy(perfilSec = n, perfilSel = 0)) }
}

fun Diptico.filasPerfil(e: Estado): Int = when (e.extra.perfilSec) {
    1 -> LogrosDippo.LISTA.size
    2 -> e.perfilRA?.recientes?.size ?: 0
    3 -> premiosDippo(e).size
    else -> 0
}

fun Diptico.moverPerfil(d: Int) {
    val e = estado.value
    val n = filasPerfil(e)
    if (n == 0) return
    val s = (e.extra.perfilSel + d).coerceIn(0, n - 1)
    if (s != e.extra.perfilSel) { Sonidos.mover(); Vibracion.mover(); actualizar { it.copy(extra = it.extra.copy(perfilSel = s)) } }
}

/** A en el perfil: edita tus datos, lleva del logro a su premio, usa una recompensa o conecta RetroAchievements. */
fun Diptico.aceptarPerfil(i: Int = estado.value.extra.perfilSel) {
    val e = estado.value
    if (i != e.extra.perfilSel) actualizar { it.copy(extra = it.extra.copy(perfilSel = i)) }
    when (e.extra.perfilSec) {
        0 -> editarPerfil()
        1 -> {
            val l = progresoLogrosDippo(e).getOrNull(i)?.first ?: return
            val premios = premiosDeLogro(l.id)
            if (premios.isEmpty()) { avisar("Este logro suma a tu total"); return }
            val k = premiosDippo(e).indexOfFirst { it.nombre in premios }
            irSeccionPerfil(3)
            if (k >= 0) actualizar { it.copy(extra = it.extra.copy(perfilSel = k)) }
        }
        2 -> if (e.usuarioRA.isBlank()) { cerrarPerfil(); abrirMenu(Seccion.G_CUENTAS) }
        3 -> premiosDippo(e).getOrNull(i)?.accion?.invoke()
    }
}

/** B en el perfil: vuelve al resumen y, desde ahí, cierra. */
fun Diptico.atrasPerfil() { if (estado.value.extra.perfilSec > 0) irSeccionPerfil(0) else cerrarPerfil() }
