package cl.nikalbazu.diptico.estado

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.emu.Lanzador
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Switch 2 y ports nativos: lo que Díptico sabe de NovaS (emulador de Switch 2, derivado de Eden), de Banana Native
 * (convierte juegos de Switch 2 en ports nativos de Android) y de los ports nativos conocidos (recomps y decomps).
 * El «Centro de Switch 2 y ports» (ui/CentroNativos.kt) muestra todo esto con lo que tienes instalado.
 */

/** Un port nativo de Android: el juego que porta, de qué consola viene, su paquete y dónde conseguirlo. */
data class PortNativo(val nombre: String, val original: String, val origen: String, val paquete: String, val enlace: String)

/** Una fila del centro: lo que se ve y qué hace A. */
data class EntradaNativa(
    val id: String,
    val titulo: String,
    val detalle: String,
    val grupo: String,
    /** Paquete de la app (para su ícono y saber si está instalada). */
    val paquete: String? = null,
    val instalada: Boolean = false,
    /** Lo que dice el botón A. */
    val accion: String = "",
    /** Explicación larga para la otra pantalla. */
    val ayuda: String = "",
    val consejos: List<String> = emptyList(),
    /** Verde: listo para jugar o en uso. */
    val lista: Boolean = false,
)

object Nativos {
    const val NOVAS = "io.github.nova5emu.novas"
    const val BANANA = "dev.bananative.android"
    /** Los nombres de las órdenes en sistemas.json (son también lo que se guarda como emulador elegido). */
    const val ORDEN_NOVAS = "NovaS (Standalone)"
    const val ORDEN_BANANA = "Banana Native (Port nativo)"
    const val WEB_NOVAS = "https://github.com/nova5emu/novas/releases"

    /** Los juegos de Switch 2 que Banana Native ya convierte completos (código del juego → nombre). */
    val JUEGOS_BANANA = listOf(
        "0400C3F00006E000" to "Mario Kart World",
        "040074A01BF12000" to "Donkey Kong Bananza",
        "0400380020056000" to "Splatoon Raiders",
        "0400A3A01EE4C000" to "Pokémon Pokopia",
        "0400486024DEC000" to "The Legend of Zelda: Ocarina of Time",
    )

    /** Ports nativos conocidos (recomps, decomps y ports de PC). Necesitan tu copia del juego original. */
    val PORTS = listOf(
        PortNativo("Ship of Harkinian", "Zelda: Ocarina of Time", "Nintendo 64", "com.waterdish.shipwright", "https://github.com/Waterdish/Shipwright-Android"),
        PortNativo("2 Ship 2 Harkinian", "Zelda: Majora's Mask", "Nintendo 64", "org.linkzenic.twoship", "https://github.com/linkzenic/2ship2harkinian-Android"),
        PortNativo("Ghostship", "Super Mario 64", "Nintendo 64", "com.izzy2lost.ghostship", "https://github.com/izzy2lost/Ghostship"),
        PortNativo("Starship", "Star Fox 64", "Nintendo 64", "com.izzy2lost.starship", "https://github.com/izzy2lost/Starship"),
        PortNativo("SpaghettiKart", "Mario Kart 64", "Nintendo 64", "com.izzy2lost.spaghettikart", "https://github.com/izzy2lost/SpaghettiKart"),
        PortNativo("BattleShip", "Super Smash Bros.", "Nintendo 64", "com.jrickey.battleship", "https://github.com/JRickey/BattleShip"),
        PortNativo("Perfect Dark", "Perfect Dark", "Nintendo 64", "com.izzy2lost.perfectdark", "https://github.com/izzy2lost/perfect_dark"),
        PortNativo("Banjo Recomp", "Banjo-Kazooie", "Nintendo 64", "com.aure.banjorecomp", "https://github.com/AurelioB/BanjoRecomp-Android"),
        PortNativo("Goemon 64 Recomp", "Mystical Ninja Starring Goemon", "Nintendo 64", "com.ogdanimal.goemon64", "https://github.com/ogdanimal/Goemon64Recomp-Android"),
        PortNativo("Harvest Moon 64 Recomp", "Harvest Moon 64", "Nintendo 64", "com.igawa6.harvestmoon64", "https://github.com/igawa6/HarvestMoon64Recomp"),
        PortNativo("Castlevania LoD Recomp", "Castlevania: Legacy of Darkness", "Nintendo 64", "com.sergiomanzur.cvlodrecomp", "https://github.com/sergiomanzur/cvlod_recomp"),
        PortNativo("Dusklight", "Zelda: Twilight Princess", "GameCube", "com.twilitrealm.dusklight", "https://github.com/TwilitRealm/dusklight"),
        PortNativo("Dusklight DS", "Zelda: Twilight Princess (dos pantallas)", "GameCube", "com.igawa6.dusklight", "https://github.com/igawa6/dusklight"),
        PortNativo("KartPad", "Mario Kart Wii", "Wii", "com.chrissotraidis.kartpad", "https://github.com/chrissotraidis/kartpad"),
        PortNativo("Zelda 3", "Zelda: A Link to the Past", "Super Nintendo", "com.samyost1.zelda3android", "https://github.com/samyost1/zelda3-android"),
        PortNativo("Super Metroid", "Super Metroid", "Super Nintendo", "com.raekwon1603.supermetroid", "https://github.com/Raekwon1603/super_metroid-android"),
        PortNativo("The Minish Cap", "Zelda: The Minish Cap", "Game Boy Advance", "com.samyost1.tmcandroid", "https://github.com/samyost1/tmc-android"),
        PortNativo("Gen 1 Recomp", "Pokémon Rojo y Azul", "Game Boy", "com.bryanthaboi.pokemonredblue", "https://github.com/bryanthaboi/pokemon-gen1-recomp-project"),
        PortNativo("Gen 2 Recomped", "Pokémon Oro y Plata", "Game Boy Color", "com.underdecoded.gen2recomped", "https://github.com/UNDERdecoded/Gen2Recomped"),
        PortNativo("Crash Bandicoot", "Crash Bandicoot", "PlayStation", "com.matteo842.crashbandicoot", "https://github.com/Matteo842/CrashBandicoot-Launcher"),
        PortNativo("CTR Native", "Crash Team Racing", "PlayStation", "com.simon358.ctrnative", "https://github.com/Simon358/ctr-native-android"),
        PortNativo("Symphony Recomp", "Castlevania: Symphony of the Night", "PlayStation", "com.sergiomanzur.sotnrecomp", "https://github.com/sergiomanzur/SymphonyRecomp"),
        PortNativo("Silent Hill", "Silent Hill", "PlayStation", "com.slickamogus.silenthill", "https://github.com/SlickAmogus/silent-hill-decomp"),
        PortNativo("GoldenEye Recomp", "GoldenEye 007 (XBLA)", "Xbox 360", "com.jeffory.goldeneyerecomp", "https://github.com/jeffory/GoldenEye-Recomp"),
        PortNativo("Unleashed Recomp", "Sonic Unleashed", "Xbox 360", "com.sansnope.unleashedrecomp", "https://github.com/SansNope/UnleashedRecomp-Android"),
        PortNativo("Skate 3 Mobile", "Skate 3", "Xbox 360", "com.buku313.skate3mobile", "https://github.com/Buku313/Skate3-Mobile"),
        PortNativo("Hit and Run", "The Simpsons: Hit & Run", "PC", "com.carlox33.hitandrun", "https://github.com/Carlox33/The-Simpsons-Hit-and-Run-Android"),
        PortNativo("DevilutionX", "Diablo", "PC", "org.diasurgical.devilutionx", "https://github.com/diasurgical/DevilutionX"),
        PortNativo("OpenMW", "Morrowind", "PC", "com.xyzz.openmw", "https://github.com/xyzz/openmw-android"),
        PortNativo("OpenMW DS", "Morrowind (dos pantallas)", "PC", "com.joshdaniels.openmwds", "https://github.com/Josh-Daniels/OpenMW-DS"),
    )

    val paquetesPorts: List<String> = PORTS.map { it.paquete }

    private fun normal(s: String) = Busqueda.normalizar(s).replace(Regex("[^a-z0-9]"), "")

    /** El juego de Banana Native que es [titulo], si lo es (por nombre: los archivos .nup no traen su código a la vista). */
    fun juegoBanana(titulo: String): String? = entradaBanana(titulo)?.second

    /** El código (Title ID «0400…») de un juego conocido de Banana Native a partir de su nombre. */
    fun codigoDeTitulo(titulo: String): String? = entradaBanana(titulo)?.first

    /** El nombre bonito de un código conocido de Banana Native («0400C3F00006E000» → «Mario Kart World»). */
    fun nombreDeCodigo(codigo: String?): String? = codigo?.let { c -> JUEGOS_BANANA.firstOrNull { it.first.equals(c, true) }?.second }

    private fun entradaBanana(titulo: String): Pair<String, String>? {
        val t = normal(titulo)
        if (t.isEmpty()) return null
        return JUEGOS_BANANA.firstOrNull { (id, nombre) ->
            val n = normal(nombre)
            t.contains(n) || n.contains(t) && t.length >= 8 || t.contains(id.lowercase()) ||
                // «Pokopia» y «Bananza» se reconocen solos aunque el archivo tenga otro nombre largo.
                (nombre.contains("Pokopia") && "pokopia" in t) || (nombre.contains("Bananza") && "bananza" in t)
        }
    }

    /**
     * El emulador que conviene para [juego] si nadie eligió uno a mano: los ports nativos de Switch 2 (en carpeta o .nup)
     * van con Banana Native si está instalada.
     */
    fun recomendado(ctx: Context, juego: Juego): String? {
        if (juego.consolaId != "switch2") return null
        if (!Lanzador.instalado(ctx, BANANA)) return null
        val cod = Integraciones.codigoEfectivo(juego)
        val esSwitch2Port = when {
            juego.esCarpeta -> cod?.startsWith("04") == true ||
                (cod == null && !Integraciones.enSubcarpetaPeanuts(juego) && (juegoBanana(juego.titulo) != null || Integraciones.enSubcarpetaBanana(juego)))
            juego.tipo == "nup" -> cod?.startsWith("04") == true || (cod == null && juegoBanana(juego.titulo) != null)
            else -> juegoBanana(juego.titulo) != null
        }
        return if (esSwitch2Port) ORDEN_BANANA else null
    }

    /** Lo que importa del equipo para Switch 2. */
    data class Equipo(val android: Int, val ramGb: Float, val adreno: Boolean, val chip: String) {
        val androidOk get() = android >= 33
        val ramOk get() = ramGb >= 11.5f
        val listo get() = androidOk && ramOk && adreno
    }

    fun equipo(ctx: Context): Equipo {
        val mem = ActivityManager.MemoryInfo()
        try { ctx.getSystemService(ActivityManager::class.java)?.getMemoryInfo(mem) } catch (ex: Exception) { cl.nikalbazu.diptico.estado.Fallas.anotar(ex) }
        val chip = if (Build.VERSION.SDK_INT >= 31) "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}".trim() else Build.HARDWARE
        val qualcomm = listOf(chip, Build.HARDWARE, Build.BOARD).any { s ->
            val x = s.lowercase()
            "qcom" in x || "qti" in x || "qualcomm" in x || x.startsWith("sm") || "kalama" in x || "pineapple" in x || "sun" == x
        }
        return Equipo(Build.VERSION.SDK_INT, mem.totalMem / 1_073_741_824f, qualcomm, chip.ifBlank { Build.HARDWARE })
    }
}

// ---------- El centro (estado y acciones) ----------

/** Pestañas del centro: 0 Switch 2, 1 Ports nativos, 2 Emuladores al día. */
const val PESTANAS_NATIVOS = 3

fun Diptico.abrirNativos(pantalla: Int = android.view.Display.DEFAULT_DISPLAY, pestana: Int = 0) {
    Lanzador.olvidar()
    actualizar { it.copy(panel = Panel.NINGUNO, extra = it.extra.copy(nativosEn = pantalla, nativosPestana = pestana.coerceIn(0, PESTANAS_NATIVOS - 1), nativosSel = 0, perfilEn = -1, amigosEn = -1, anioEn = -1)) }
    if (pestana == 2 && estado.value.extra.emusRevisado == 0L) revisarEmuladores()
}

fun Diptico.cerrarNativos() {
    if (estado.value.extra.nativosEn >= 0) actualizar { it.copy(extra = it.extra.copy(nativosEn = -1)) }
}

fun Diptico.pestanaNativos(delta: Int) {
    val x = estado.value.extra
    val n = (x.nativosPestana + delta).mod(PESTANAS_NATIVOS)
    actualizar { it.copy(extra = it.extra.copy(nativosPestana = n, nativosSel = 0)) }
    if (n == 2 && x.emusRevisado == 0L) revisarEmuladores()
    cl.nikalbazu.diptico.audio.Sonidos.mover()
}

fun Diptico.moverNativos(delta: Int) {
    val total = entradasNativos(estado.value).size
    if (total == 0) return
    val x = estado.value.extra
    val n = (x.nativosSel + delta).coerceIn(0, total - 1)
    if (n == x.nativosSel) { cl.nikalbazu.diptico.audio.Sonidos.borde(); return }
    actualizar { it.copy(extra = it.extra.copy(nativosSel = n)) }
    cl.nikalbazu.diptico.audio.Sonidos.mover()
}

fun Diptico.elegirNativo(i: Int) {
    if (estado.value.extra.nativosSel == i) usarNativo(i) else actualizar { it.copy(extra = it.extra.copy(nativosSel = i)) }
}

/** Tus juegos de Switch 2 en la biblioteca. */
internal fun juegosSwitch2(e: Estado): List<Juego> = e.juegosPorConsola["switch2"].orEmpty()

/** Las filas de la pestaña abierta. */
fun Diptico.entradasNativos(e: Estado): List<EntradaNativa> {
    val ctx = app
    if (e.extra.nativosPestana == 2) return entradasEmuladores(e)
    return if (e.extra.nativosPestana == 0) {
        val eq = Nativos.equipo(ctx)
        val novas = Lanzador.instalado(ctx, Nativos.NOVAS)
        val banana = Lanzador.instalado(ctx, Nativos.BANANA)
        val elegido = e.emuladores["switch2"]
        val propios = juegosSwitch2(e)
        val lista = mutableListOf<EntradaNativa>()
        lista += EntradaNativa(
            "info-switch2", "¿Cómo funciona esto?", "Dos formas de jugar Switch 2: emularlo o como port nativo", "Empieza aquí",
            lista = true,
            ayuda = "Hay dos caminos. NovaS EMULA la Switch 2: abre casi cualquier juego (.nup, .nsp, .xci), pero exige más a la consola. " +
                "Banana Native NO emula: convierte unos pocos juegos (los de la lista de abajo) en apps nativas de Android, y por eso corren mucho más fluido. " +
                "Díptico elige solo: si el juego está en la lista de Banana y la tienes, usa Banana; si no, NovaS.",
            consejos = listOf(
                "1. Instala NovaS (A sobre su fila te lleva a su página).",
                "2. Banana Native no tiene página pública ni tienda: se consigue de quien lo comparte, y no descarga juegos ni ports.",
                "3. Tus juegos van en tu carpeta de Switch 2; tú pones los archivos (Díptico no descarga juegos).",
                "4. En la pestaña «Ports nativos» están los ports de otras consolas: esos sí se instalan desde aquí.",
            ),
        )
        lista += EntradaNativa(
            "equipo", "Tu consola", detalle2(eq) + if (eq.listo) " · lista para Switch 2" else " · puede costarle", "Tu equipo",
            lista = eq.listo,
            ayuda = "Para Switch 2 hace falta Android 13 o más, 12 GB de RAM (mejor 16) y gráficos Adreno (Snapdragon). Las portátiles recientes con Snapdragon suelen cumplir.",
            consejos = listOf(
                (if (eq.androidOk) "✓" else "✗") + " Android ${androidNombre(eq.android)}",
                (if (eq.ramOk) "✓" else "✗") + " Memoria: %.0f GB".format(eq.ramGb),
                (if (eq.adreno) "✓" else "✗") + " Gráficos: ${eq.chip.ifBlank { "desconocido" }}",
            ),
        )
        lista += EntradaNativa(
            "novas", "NovaS (beta)", when {
                !novas -> "No está instalado · A: conseguirlo"
                elegido == Nativos.ORDEN_NOVAS || elegido == null -> "Instalado · emulador de tus juegos de Switch 2"
                else -> "Instalado · A: usarlo para Switch 2"
            }, "Emulador", Nativos.NOVAS, novas,
            accion = if (!novas) "Conseguir" else if (elegido == Nativos.ORDEN_NOVAS) "Abrir NovaS" else "Usar para Switch 2",
            lista = novas,
            ayuda = "Emulador de Switch 2 (y Switch 1), hecho sobre Eden. Abre juegos .nup, .nsp y .xci. Los .nup ya vienen descifrados: no piden llaves ni firmware.",
            consejos = listOf(
                "Usa el driver Turnip que trae NovaS: el de fábrica cerraba algunos juegos.",
                "Pon tus juegos de Switch 2 en una carpeta propia y elígela en Díptico como carpeta de Switch 2.",
                "Es una beta: guarda seguido dentro del juego.",
            ),
        )
        lista += EntradaNativa(
            "banana", "Banana Native", when {
                !banana -> "No está instalado · A: conseguirlo"
                else -> "Instalado · ports nativos de ${Nativos.JUEGOS_BANANA.size} juegos de Switch 2"
            }, "Ports de Switch 2", Nativos.BANANA, banana,
            accion = if (!banana) "Conseguir" else "Abrir Banana Native", lista = banana,
            ayuda = "No emula: convierte cada juego en un programa nativo de Android, así corre mucho más fluido. Díptico lo usa solo para los juegos que soporta, y los demás siguen con NovaS.",
            consejos = listOf(
                "Dale «Acceso a todos los archivos» en Ajustes de Android › Apps › Banana Native.",
                "El juego tiene que ser un archivo .nup (con el nombre en minúsculas: .nup).",
                "La primera vez prepara los sombreados: déjalo terminar, después carga rápido.",
            ),
        )
        lista += entradaMotorNativo("asterwake", "Asterwake", Integraciones.ASTERWAKE,
            "Juegos de Switch 2 y Switch como app nativa",
            "No emula: corre el código del juego directo en el procesador y traduce sus gráficos a Vulkan. Cada juego se prepara una vez " +
                "(«Prepare»: arma su paquete y sus sombreados) y después se juega como una app. Está hecho y probado en la AYN Thor; " +
                "en la pantalla de abajo puede mostrar cuadros por segundo, temperatura o el compañero del juego.",
            listOf(
                "Dale «Acceso a todos los archivos»: Asterwake lo pide en su pantalla de inicio.",
                "Abre archivos .nup (en minúsculas), en la memoria interna o la SD. Si el juego no está preparado, se abre su pantalla para hacerlo.",
                "Prepara el juego con el equipo cargando: la primera vez toma su rato.",
                "Se baja de github.com/Link-248/asterwake (APK solo para ARM64).",
            ))
        lista += entradaMotorNativo("alpine", "Alpine", Integraciones.ALPINE,
            "Motor nativo afinado para la AYN Thor",
            "El mismo motor nativo que Asterwake, afinado para la AYN Thor (Snapdragon 8 Gen 2) con su propio driver Turnip. " +
                "Cada juego se prepara una vez y después se juega como una app. Díptico lo usa para tus .nup si no tienes Asterwake.",
            listOf(
                "Nunca lo desinstales para actualizar: perderías tus partidas y el paquete preparado. Las versiones nuevas se instalan encima.",
                "Deja activado «RAM saver» en los ajustes del juego y cierra otras apps antes de jugar.",
                "Abre archivos .nup en la memoria interna o la SD; si falta preparar el juego, se abre su pantalla para hacerlo.",
                "Se baja de github.com/AlpineBuilds/alpine-releases (versiones de prueba).",
            ))
        for ((id, nombre) in Nativos.JUEGOS_BANANA) {
            val tuyo = propios.firstOrNull { Nativos.juegoBanana(it.titulo) == nombre }
            lista += EntradaNativa(
                "banana:$id", nombre, when {
                    tuyo != null && banana -> "En tu biblioteca · A: jugar como port nativo"
                    tuyo != null -> "En tu biblioteca · instala Banana Native para el port nativo"
                    else -> "No está en tu biblioteca"
                }, "Juegos con port nativo", Nativos.BANANA, banana && tuyo != null,
                accion = if (tuyo != null) "Jugar" else "", lista = banana && tuyo != null,
                ayuda = "Código del juego: $id. Banana Native lo convierte completo.",
            )
        }
        lista
    } else {
        listOf(EntradaNativa(
            "info-ports", "¿Qué es un port?", "Juegos rehechos para Android: se instalan desde aquí", "Empieza aquí", lista = true,
            ayuda = "Un port es un juego clásico rehecho para correr directo en Android, sin emulador: se ve mejor (pantalla ancha, más cuadros) y va más fluido. " +
                "Son proyectos de fans: la app es gratis, pero cada port te pide UNA VEZ el archivo de tu juego original (tu copia), porque no traen el juego dentro.",
            consejos = listOf(
                "1. Elige un port y aprieta A: Díptico baja su última versión de GitHub y Android te pide confirmar la instalación.",
                "2. Ábrelo una vez: te dice qué archivo pide (por ejemplo tu copia de Zelda Ocarina of Time) y lo prepara.",
                "3. Listo: aparece solo en tu carpeta Ports, con su ficha y tu tiempo jugado.",
                "Si Android pide permiso para instalar apps, dáselo a Díptico (solo la primera vez).",
            ),
        ), entradaPeanuts(e)) + Nativos.PORTS.map { p ->
            val si = Lanzador.instalado(ctx, p.paquete)
            EntradaNativa(
                "port:${p.paquete}", p.nombre, "${p.original} · " + (if (si) "instalado · A: jugar" else "A: instalar"),
                p.origen, p.paquete, si, accion = if (si) "Jugar" else "Instalar", lista = si,
                ayuda = "Port nativo de ${p.original} (${p.origen}). No es un emulador: el juego corre como app de Android. " +
                    "Necesita tu copia del juego original (la app te dice qué archivo pide la primera vez). Con A, Díptico lo baja de GitHub y lo instala; después aparece solo en tu carpeta Ports.",
                consejos = listOf("Se baja de ${p.enlace.removePrefix("https://")}"),
            )
        }.sortedBy { !it.instalada } // Los instalados primero; el resto en el orden del catálogo (los más conocidos arriba).
    }
}

/** Tus .nup de Switch 1 (los que se abren con Peanuts Native). */
internal fun juegosPeanuts(e: Estado): List<Juego> =
    (e.juegosPorConsola["switch"].orEmpty() + e.juegosPorConsola["switch2"].orEmpty()).filter { Integraciones.paraPeanuts(it) }

/** Una fila para un motor nativo de .nup (Asterwake, Alpine): instalarlo desde GitHub o abrirlo. */
private fun Diptico.entradaMotorNativo(id: String, nombre: String, paquete: String, queEs: String, ayuda: String, consejos: List<String>): EntradaNativa {
    val si = Lanzador.instalado(app, paquete)
    return EntradaNativa(
        id, nombre, if (si) "Instalado · abre tus .nup de Switch y Switch 2" else "$queEs · A: instalar",
        "Motores nativos", paquete, si, accion = if (si) "Abrir $nombre" else "Instalar", lista = si,
        ayuda = ayuda, consejos = consejos,
    )
}

/** La fila de Peanuts Native en «Ports nativos»: convierte juegos de Switch 1 en apps nativas. */
private fun Diptico.entradaPeanuts(e: Estado): EntradaNativa {
    val si = Lanzador.instalado(app, Integraciones.PEANUTS)
    val tuyos = juegosPeanuts(e).size
    return EntradaNativa(
        "peanuts", "Peanuts Native", when {
            !si -> "Juegos de Switch 1 como app nativa · A: instalar"
            tuyos > 0 -> "Instalado · $tuyos ${if (tuyos == 1) "juego .nup" else "juegos .nup"} de Switch 1 en tu biblioteca"
            else -> "Instalado · pon tus .nup de Switch 1 en tu carpeta de Switch"
        }, "Switch 1 nativo", Integraciones.PEANUTS, si,
        accion = if (si) "Abrir Peanuts Native" else "Instalar", lista = si,
        ayuda = "No emula: convierte juegos de Switch 1 (archivos .nup) en programas nativos de Android, como Banana Native con los de Switch 2. " +
            "Díptico abre tus .nup de Switch con Peanuts si la tienes; si al juego le falta prepararse, Peanuts abre su propia pantalla para hacerlo.",
        consejos = listOf(
            "Dale «Acceso a todos los archivos»: Peanuts lo pide al abrirla la primera vez.",
            "El archivo tiene que terminar en «.nup» con minúsculas y estar en la memoria interna o la SD (no en Descargas ni la nube).",
            "Solo convierte los juegos de su lista; para los demás, usa NovaS u otro emulador.",
            "Se baja de ${Integraciones.WEB_PEANUTS.removePrefix("https://")} (APK solo para ARM64).",
        ),
    )
}

private fun androidNombre(api: Int) = when {
    api >= 36 -> "16"
    api == 35 -> "15"
    api == 34 -> "14"
    api == 33 -> "13"
    api >= 31 -> "12"
    else -> "11 o menos"
}

private fun detalle2(eq: Nativos.Equipo) = "Android ${androidNombre(eq.android)} · %.0f GB · ${if (eq.adreno) "Adreno" else "otra GPU"}".format(eq.ramGb)

/** A sobre una fila: jugar, abrir, usar o conseguir. */
fun Diptico.usarNativo(i: Int = estado.value.extra.nativosSel) {
    val e = estado.value
    val f = entradasNativos(e).getOrNull(i) ?: return
    when {
        f.id == "dippo-emus" || f.id.startsWith("emu:") -> usarEntradaEmulador(f.id)
        f.id == "equipo" || f.id.startsWith("info-") -> avisar(f.ayuda.substringBefore(". ") + ".")
        f.id == "novas" -> when {
            !f.instalada -> abrirWeb(Nativos.WEB_NOVAS)
            e.emuladores["switch2"] == Nativos.ORDEN_NOVAS -> abrirPaqueteAqui(Nativos.NOVAS, e.extra.nativosEn)
            else -> { elegirEmuladorConsola("switch2", Nativos.ORDEN_NOVAS); avisar("Tus juegos de Switch 2 se abren con NovaS") }
        }
        f.id == "banana" -> if (!f.instalada) avisar("Pide el APK de Banana Native a quien te lo compartió: aún no tiene página pública")
            else abrirPaqueteAqui(Nativos.BANANA, e.extra.nativosEn)
        f.id.startsWith("banana:") -> {
            val nombre = f.titulo
            val juego = juegosSwitch2(e).firstOrNull { Nativos.juegoBanana(it.titulo) == nombre }
            if (juego == null) { avisar("$nombre no está en tu biblioteca. Pon su .nup en tu carpeta de Switch 2."); return }
            cerrarNativos()
            actualizar { it.copy(consolaSel = "switch2", juegoSel = juego.clave, enSistemas = false) }
            jugar()
        }
        f.id == "peanuts" -> if (f.instalada) abrirPaqueteAqui(Integraciones.PEANUTS, e.extra.nativosEn)
            else instalarDesdeGitHub("Peanuts Native", Integraciones.PEANUTS, Integraciones.WEB_PEANUTS)
        f.id == "asterwake" || f.id == "alpine" -> {
            val (nombre, paquete, web) = if (f.id == "asterwake") Triple("Asterwake", Integraciones.ASTERWAKE, "https://github.com/Link-248/asterwake/releases")
                else Triple("Alpine", Integraciones.ALPINE, "https://github.com/AlpineBuilds/alpine-releases/releases")
            if (f.instalada) abrirPaqueteAqui(paquete, e.extra.nativosEn) else instalarDesdeGitHub(nombre, paquete, web)
        }
        f.id.startsWith("port:") -> {
            val p = Nativos.PORTS.firstOrNull { it.paquete == f.paquete } ?: return
            if (f.instalada) abrirPaqueteAqui(p.paquete, e.extra.nativosEn) else instalarPort(p)
        }
    }
}

/** Fija el emulador de una consola (lo mismo que elegirlo en Ajustes › Emuladores). */
fun Diptico.elegirEmuladorConsola(consolaId: String, orden: String) {
    val m = estado.value.emuladores + (consolaId to orden)
    almacen.guardarEmuladores(m)
    actualizar { it.copy(emuladores = m) }
}

/** Baja la última versión de un port desde su página de GitHub y la instala (si no publica APK, abre su página). */
fun Diptico.instalarPort(p: PortNativo) = instalarDesdeGitHub(p.nombre, p.paquete, p.enlace)

/** Baja la última versión de una app de «Emuladores al día» que aún no tienes y la instala (si no publica APK, abre [web]). */
fun Diptico.instalarDesdeGitHub(nombre: String, paquete: String, web: String) {
    val f = EmuladoresAlDia.fuenteDe(paquete)
    if (f == null || f.repo.isBlank()) { abrirWeb(web); return }
    avisar("Buscando la última versión de $nombre…")
    scope.launch {
        val r = withContext(Dispatchers.IO) { runCatching { EmuladoresAlDia.buscarPublicacion(f, paquete) }.getOrNull() }
        if (r == null) {
            avisar("$nombre no publica su APK en GitHub: te abro su página")
            abrirWeb(web)
            return@launch
        }
        val (pub, url, bytes) = r
        val nuevo = EmuRevisado(nombre, paquete, "", 0L, ultima = pub.etiqueta, url = url, bytes = bytes, notas = pub.notas, nueva = true, pagina = web)
        actualizar { it.copy(extra = it.extra.copy(emus = it.extra.emus.filterNot { e -> e.paquete == paquete } + nuevo)) }
        actualizarEmulador(paquete)
    }
}
