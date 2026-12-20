package cl.nikalbazu.diptico.estado

import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.emu.App
import cl.nikalbazu.diptico.emu.Lanzador

/*
 * Elegir el emulador de una consola o de un juego desde una lista: los que Díptico conoce y, por si el tuyo no
 * aparece, cualquier app instalada (se le pasa el juego como «abrir archivo», como hacen ARMSX2, NetherSX2 y casi todos).
 */

internal data class EleccionEmu(val id: String?, val nombre: String)

/** Lista para elegir: los emuladores conocidos instalados + otras apps que parecen emuladores (sin llenar con todas las apps del equipo). */
private fun Diptico.eleccionesEmulador(c: Consola, tipo: String?, conConsola: Boolean, actualId: String? = null): List<EleccionEmu> {
    val conocidos = Lanzador.opciones(app, c, tipo).distinctBy { it.id }
    val paquetes = conocidos.mapNotNull { it.paquete }.toSet()
    val paqueteActual = actualId?.takeIf { it.startsWith("app:") }?.removePrefix("app:")
    val otras = appsInstaladasRapido()
        .filter { it.paquete !in paquetes && it.paquete != app.packageName && !Integraciones.esBiomeria(it.paquete) && (pareceEmulador(it.nombre, it.paquete) || it.paquete == paqueteActual) }
        .sortedBy { it.nombre.lowercase() }
    return buildList {
        if (conConsola) add(EleccionEmu(null, "El de la consola"))
        conocidos.forEach { add(EleccionEmu(it.id, it.nombre)) }
        otras.forEach { add(EleccionEmu("app:${it.paquete}", "Otra app: ${it.nombre}")) }
    }
}

/** Apps que parecen emuladores (para no contaminar el desplegable con apps del sistema o redes sociales). */
private fun pareceEmulador(nombre: String, paquete: String): Boolean {
    val t = (nombre + " " + paquete).lowercase()
    return listOf("emu", "sx2", "ps2", "psx", "retro", "dolphin", "citra", "azahar", "yuzu", "eden", "lemon", "ppsspp", "drastic", "melon", "duck", "mupen", "snes", "nes", "vita", "flycast", "redream", "aethersx", "nether", "arms", "lime", "sudachi", "citron", "winlator", "gamehub", "cemu", "novas", "banana", "peanuts", "pokedaisy", "gbaduo", "asterwake", "nxnative", "alpine", "naviaxp", "mkxp", "scumm", "ruffle", "j2me", "bachata")
        .any { it in t }
}

/** Opción de Ajustes › Juegos y emuladores para una consola, con menú desplegable limpio. */
internal fun Diptico.opcionEmuladorConsola(c: Consola): Opcion {
    val elegidoId = estado.value.emuladores[c.id]
    val lista = eleccionesEmulador(c, null, conConsola = false, actualId = elegidoId)
    val actual = Lanzador.elegida(app, c, elegidoId)
    val i = lista.indexOfFirst { it.id == actual?.id }.coerceAtLeast(0)
    return Opcion(
        c.bonito,
        actual?.nombre ?: "Falta: ${c.sugerido}",
        Icono.EMULADOR,
        "Con qué se abren los juegos de ${c.nombre}. Solo muestra emuladores compatibles instalados.",
    ) {}.conLista(lista.map { it.nombre }, i) { k ->
        val id = lista.getOrNull(k)?.id ?: return@conLista
        val m = estado.value.emuladores + (c.id to id)
        almacen.guardarEmuladores(m)
        actualizar { it.copy(emuladores = m) }
        avisar("${c.nombre} se abrirá con ${lista[k].nombre.removePrefix("Otra app: ")}")
    }
}

/** Opción del emulador de un solo juego (en sus opciones Y y en Ajustes). [cache] evita rearmar la lista para cada juego. */
internal fun Diptico.opcionEmuladorJuego(
    juego: Juego, c: Consola, titulo: String = "Emulador",
    cache: MutableMap<String, List<EleccionEmu>>? = null,
): Opcion {
    val propio = estado.value.datos[juego.clave]?.emulador
    val lista = if (propio?.startsWith("app:") == true) {
        eleccionesEmulador(c, juego.tipo, conConsola = true, actualId = propio)
    } else {
        cache?.getOrPut(c.id + "|" + juego.tipo) { eleccionesEmulador(c, juego.tipo, conConsola = true) }
            ?: eleccionesEmulador(c, juego.tipo, conConsola = true)
    }
    val i = lista.indexOfFirst { it.id == propio }.coerceAtLeast(0)
    val nombre = if (propio == null) "El de la consola" else
        (Lanzador.elegida(app, c, propio, juego.tipo)?.takeIf { it.id == propio }?.nombre ?: lista.getOrNull(i)?.nombre ?: "El de la consola")
    return Opcion(
        titulo, nombre, Icono.EMULADOR,
        "Elige el emulador solo de ${juego.titulo}. «El de la consola» vuelve al ajuste general.",
    ) {}.conLista(lista.map { it.nombre }, i) { k ->
        val id = lista.getOrNull(k)?.id
        cambiarDatos(juego.clave) { it.copy(emulador = id) }
        if (id == "Project Lemon" && c.id != "switch") {
            avisar("Project Lemon seleccionado. Solo puede ejecutar juegos compatibles de Nintendo Switch.")
        }
    }
}

const val TITULO_EMU_CONSOLAS = "Emulador de cada consola"
const val TITULO_EMU_JUEGOS = "Juegos con emulador propio"

/**
 * Editor simplificado de emuladores en Ajustes › Juegos y emuladores:
 * - «Emulador de cada consola»: solo tus consolas con ROMs reales (sin puertos nativos ni consolas vacías).
 * - «Juegos con emulador propio»: aparece solo si personalizaste el emulador de algún juego puntual (para cambiarlo en
 *   cualquier juego, basta pulsar Y sobre él en tu biblioteca).
 */
internal fun Diptico.opcionesEditorEmuladores(e: Estado): List<Opcion> {
    val conRoms = e.juegos.asSequence().filter { it.uri.scheme != "app" }.map { it.consolaId }.toSet()
    val consolas = Consolas.todas.filter { !it.sinEmulador && (it.id in conRoms || it.id in e.emuladores) }
        .ifEmpty { e.consolasEmu.filter { !it.sinEmulador } }
    val porConsola = consolas.map { opcionEmuladorConsola(it).copy(grupo = "Tus consolas") }
    val cache = HashMap<String, List<EleccionEmu>>()
    val conPropio = e.juegos.asSequence()
        .filter { it.uri.scheme != "app" && e.datos[it.clave]?.emulador != null }
        .mapNotNull { j -> Consolas.porId(j.consolaId)?.takeIf { !it.sinEmulador }?.let { j to it } }
        .sortedWith(compareBy({ it.second.nombre }, { it.first.titulo.lowercase() }))
        .map { (j, c) -> opcionEmuladorJuego(j, c, j.titulo, cache).copy(grupo = c.nombre) }
        .toList()
    return buildList {
        if (porConsola.isNotEmpty()) add(Opcion(
            TITULO_EMU_CONSOLAS, "${consolas.size} consolas ›", Icono.EMULADOR,
            "Elige con qué se abren tus consolas. Para cambiar el emulador de un juego puntual, pulsa Y sobre ese juego.",
            sub = porConsola,
        ) { abrirSubOpciones(TITULO_EMU_CONSOLAS) })
        if (conPropio.isNotEmpty()) add(Opcion(
            TITULO_EMU_JUEGOS, "${conPropio.size} juegos ›", Icono.MANDO,
            "Juegos que usan un emulador distinto al de su consola. Elige «El de la consola» para volver al general.",
            sub = conPropio,
        ) { abrirSubOpciones(TITULO_EMU_JUEGOS) })
    }
}
