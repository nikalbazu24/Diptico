package cl.nikalbazu.diptico.estado

import android.content.Context
import android.net.Uri
import android.util.Log
import cl.nikalbazu.diptico.data.DatosJuego
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.emu.Lanzador
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Apps amigas de Díptico: se muestran en la biblioteca, se abren como lanzador y comparten lo que saben.
 *
 * - PokeDaisy (com.pokedaisy.app, lidor30/pokedaisy): juegos de Game Boy, Color, Advance y DS con compañero en la otra
 *   pantalla. Entrada para lanzadores: `com.pokedaisy.app/.LaunchActivity` con VIEW + la ROM. Va primero en los juegos de
 *   Pokémon si está instalada.
 * - Peanuts Native (dev.nxnative.android.peanuts, igawa6/peanuts-native): juegos de Switch 1 convertidos a apps nativas
 *   (archivos .nup). Entrada fija `dev.peanuts.launch.LaunchActivity` (alias exportado sin filtros de `FrontendLaunch`;
 *   también existe `<paquete>.Launch`) con el extra `game` = ruta absoluta del .nup, que su documentación llama la forma
 *   más confiable (peanuts/docs/LAUNCHERS.md y android/FRONTENDS.md, versión 0.1.8). Peanuts lee los juegos por ruta: pide
 *   «Acceso a todos los archivos» y el nombre tiene que terminar en «.nup» en minúsculas. Si al juego le falta algo (armar
 *   el paquete, sombreados, llaves), Peanuts abre su propia pantalla con ese juego en vez de fallar callado.
 * - Biomeria Launcher (com.biomeria.launcher, Nikalbazu24/Biomeria-Launcher; antes Prissma, com.prissma.launcher, que se
 *   sigue reconociendo): Minecraft Java, Bedrock y Rust. Comparte sus instancias por
 *   `content://com.biomeria.launcher.provider/instances` (nombre, motor, versión, loader, horas y enlace
 *   `biomeria://launch?instance_id=…`; la versión antigua usaba `prissma://`). Díptico las muestra como juegos de la carpeta «Minecraft», las abre con ese enlace
 *   (con `source_frontend` para que Biomeria sepa volver) y usa las horas de Biomeria si son más que las suyas.
 */
object Integraciones {
    const val POKEDAISY = "com.pokedaisy.app"
    const val PEANUTS = "dev.nxnative.android.peanuts"
    const val PEANUTS_ALT = "dev.nxnative.android"
    /** Asterwake (Link-248/asterwake) y Alpine (AlpineBuilds/alpine-releases): el mismo motor nxnative, afinados para la Thor. */
    const val ASTERWAKE = "dev.asterwake.android"
    const val ALPINE = "dev.nxnative.android.thormesh"
    /** GBADuo (khumam/gba-duo) y la edición en español de Nicolás (nikalbazu24/gba-duo-ES): GB, GBC y GBA a dos pantallas. */
    const val GBADUO = "com.khumam.gbaduo"
    const val GBADUO_ES = "com.nikalbazu24.gbaduo.es"
    const val BIOMERIA = "com.biomeria.launcher"
    /** Nombre anterior de Biomeria (Prissma): quien todavía la tenga instalada sigue funcionando. */
    const val BIOMERIA_ANTIGUA = "com.prissma.launcher"

    /** Nombres de las órdenes en sistemas.json (son también lo que se guarda como emulador elegido). */
    const val ORDEN_POKEDAISY = "PokeDaisy (Standalone)"
    const val ORDEN_PEANUTS = "Peanuts Native (Port nativo)"
    const val ORDEN_ASTERWAKE = "Asterwake (Port nativo)"
    const val ORDEN_ALPINE = "Alpine (Port nativo)"
    const val REGLA_ASTERWAKE = "ASTERWAKE"
    const val REGLA_ALPINE = "ALPINE"
    /** Nombre de la regla de sistemas.json (la de Banana Native es BANANA-NATIVE: las dos son el mismo motor nxnative). */
    const val REGLA_PEANUTS = "PEANUTS-NATIVE"
    const val WEB_PEANUTS = "https://github.com/igawa6/peanuts-native/releases"

    const val CONSOLA_BIOMERIA = "biomeria"
    const val EXT_BIOMERIA = "biomeria"
    private fun catalogoBiomeria(paquete: String): Uri = Uri.parse("content://$paquete.provider/instances")

    /** El paquete de Biomeria que hay instalado (la nueva primero, si no la antigua), o null. */
    fun paqueteBiomeria(ctx: Context): String? = listOf(BIOMERIA, BIOMERIA_ANTIGUA).firstOrNull { Lanzador.instalado(ctx, it) }

    fun esBiomeria(paquete: String?): Boolean = paquete == BIOMERIA || paquete == BIOMERIA_ANTIGUA

    private fun esquemaBiomeria(paquete: String): String = if (paquete == BIOMERIA_ANTIGUA) "prissma" else "biomeria"

    private val ESQUEMAS_BIOMERIA = listOf("biomeria://", "mchub://", "prissma://")

    /** Consolas que abre PokeDaisy. */
    private val CONSOLAS_POKEDAISY = setOf("gb", "gbc", "gba", "nds")

    /** Una instancia de Minecraft que Biomeria comparte. */
    data class Instancia(
        val id: String,
        val titulo: String,
        /** "java", "bedrock" o "rust". */
        val motor: String,
        val version: String,
        val loader: String,
        val segundos: Long,
        val enlace: String,
    ) {
        val clave: String get() = "$CONSOLA_BIOMERIA/$id"

        /** «Java 1.21.1 · Fabric» */
        val detalle: String
            get() = listOf(
                when (motor) { "java" -> "Java"; "bedrock" -> "Bedrock"; "rust" -> "Rust"; else -> motor.replaceFirstChar { it.uppercase() } } +
                    (if (version.isNotBlank()) " $version" else ""),
                loader.takeIf { it.isNotBlank() && !it.equals("vanilla", true) }?.replaceFirstChar { it.uppercase() },
            ).filterNotNull().joinToString(" · ")
    }

    /** Lo último que Biomeria contó (se refresca en segundo plano). */
    @Volatile var instancias: List<Instancia> = emptyList()
        internal set

    /**
     * Por qué la última lectura del catálogo de Biomeria falló (null si salió bien). Sirve para el informe de fallas y
     * para explicarle a la persona que Biomeria no le da permiso a Díptico.
     */
    @Volatile var motivoBiomeria: String? = null
        internal set

    /** Las instancias de Biomeria, o null si no está instalada o no responde. */
    fun leerBiomeria(ctx: Context): List<Instancia>? {
        val paquete = paqueteBiomeria(ctx) ?: return null
        return try {
            ctx.contentResolver.query(catalogoBiomeria(paquete), null, null, null, null)?.use { c ->
                fun col(n: String) = c.getColumnIndex(n)
                val iId = col("instance_id"); val iTit = col("title"); val iMot = col("engine"); val iVer = col("mc_version")
                val iLoa = col("loader"); val iSeg = col("playtime_seconds"); val iEnl = col("deep_link")
                if (iId < 0) return@use emptyList<Instancia>()
                buildList {
                    while (c.moveToNext()) {
                        val id = c.getString(iId)?.takeIf { it.isNotBlank() } ?: continue
                        add(
                            Instancia(
                                id = id,
                                titulo = (if (iTit >= 0) c.getString(iTit) else null)?.takeIf { it.isNotBlank() } ?: "Minecraft",
                                motor = if (iMot >= 0) c.getString(iMot).orEmpty() else "",
                                version = if (iVer >= 0) c.getString(iVer).orEmpty() else "",
                                loader = if (iLoa >= 0) c.getString(iLoa).orEmpty() else "",
                                segundos = if (iSeg >= 0) c.getLong(iSeg).coerceAtLeast(0) else 0L,
                                enlace = (if (iEnl >= 0) c.getString(iEnl) else null)?.takeIf { l -> ESQUEMAS_BIOMERIA.any { l.startsWith(it) } }
                                    ?: "${esquemaBiomeria(paquete)}://launch?instance_id=${Uri.encode(id)}",
                            ),
                        )
                    }
                }
            }.let { leidas ->
                motivoBiomeria = if (leidas == null) "Biomeria no comparte su catálogo (versión antigua)" else null
                leidas ?: emptyList()
            }
        } catch (se: SecurityException) {
            // Biomeria no le dio permiso a Díptico para leer sus instancias: se anota para saberlo, y queda solo el acceso a la app.
            Log.w("Diptico", "Biomeria rechazó el catálogo de instancias", se)
            motivoBiomeria = "Biomeria no dio permiso para leer sus instancias: ${se.message ?: "sin detalle"}"
            emptyList()
        } catch (ex: Exception) {
            // Versiones de Biomeria sin catálogo o que se cerraron: se muestra solo el acceso a la app.
            Log.w("Diptico", "No pude leer el catálogo de Biomeria", ex)
            motivoBiomeria = "No pude leer el catálogo de Biomeria: ${ex.javaClass.simpleName}"
            emptyList()
        }
    }

    /** Enlace con el que Biomeria abre la instancia y sabe que vino desde Díptico (para volver al terminar). */
    fun enlaceDesdeDiptico(ctx: Context, enlace: String): String {
        val u = Uri.parse(enlace)
        // Si el enlace ya trae source_frontend (Biomeria lo puso, o venía de antes), se reemplaza: nunca va dos veces.
        val nombres = try { u.queryParameterNames } catch (_: UnsupportedOperationException) { return enlace }
        if (u.getQueryParameter("source_frontend") == ctx.packageName && u.getQueryParameters("source_frontend").size == 1) return enlace
        val b = u.buildUpon().clearQuery()
        for (n in nombres) if (n != "source_frontend") for (v in u.getQueryParameters(n)) b.appendQueryParameter(n, v)
        return b.appendQueryParameter("source_frontend", ctx.packageName).build().toString()
    }

    /**
     * Los juegos de la carpeta «Minecraft»: una instancia = un juego. Cada uno es un archivo chico en filesDir/biomeria con
     * el enlace adentro (lo lee la orden `%DATA%=%INJECT%=%ROM%` de sistemas.json). Si Biomeria está instalada pero no
     * comparte instancias todavía, queda un solo juego que abre la app.
     */
    fun juegosBiomeria(ctx: Context): List<Juego> {
        val paquete = paqueteBiomeria(ctx) ?: return emptyList()
        val dir = java.io.File(ctx.filesDir, "biomeria").apply { mkdirs() }
        val lista = instancias.ifEmpty { listOf(Instancia("app", "Biomeria Launcher", "", "", "", 0L, "${esquemaBiomeria(paquete)}://launch")) }
        val usados = HashSet<String>()
        val juegos = lista.mapNotNull { i ->
            try {
                val seguro = i.id.replace(Regex("[^A-Za-z0-9_-]"), "_").take(60)
                val nombre = "$seguro.$EXT_BIOMERIA"
                usados += nombre
                val f = java.io.File(dir, nombre)
                val enlace = enlaceDesdeDiptico(ctx, i.enlace)
                if (!f.exists() || f.readText().trim() != enlace) f.writeText(enlace)
                Juego(i.clave, CONSOLA_BIOMERIA, i.titulo, nombre, Uri.fromFile(f), "", null)
            } catch (_: Exception) { null }
        }
        dir.listFiles()?.filter { it.name !in usados }?.forEach { it.delete() }
        return juegos
    }

    /**
     * El emulador que conviene si nadie eligió uno a mano: los juegos de Pokémon de GB/GBC/GBA/DS con PokeDaisy y los
     * .nup de Switch con Peanuts Native, si están instalados.
     */
    fun peanutsInstalada(ctx: Context): Boolean = Lanzador.instalado(ctx, PEANUTS) || Lanzador.instalado(ctx, PEANUTS_ALT)

    fun recomendado(ctx: Context, juego: Juego): String? = when {
        juego.consolaId in CONSOLAS_POKEDAISY && esPokemon(juego.titulo) && Lanzador.instalado(ctx, POKEDAISY) -> ORDEN_POKEDAISY
        paraPeanuts(juego) && peanutsInstalada(ctx) -> ORDEN_PEANUTS
        // Un .nup de Switch o Switch 2 sin Peanuts (o que no es para Peanuts): Asterwake y, si no está, Alpine.
        juego.tipo == "nup" && juego.consolaId in setOf("switch", "switch2") && Lanzador.instalado(ctx, ASTERWAKE) -> ORDEN_ASTERWAKE
        juego.tipo == "nup" && juego.consolaId in setOf("switch", "switch2") && Lanzador.instalado(ctx, ALPINE) -> ORDEN_ALPINE
        else -> null
    }

    /**
     * ¿Este juego es para Peanuts Native (ports nativos de Switch 1)?
     * Acepta tanto archivos .nup como carpetas de port (sin .nup) dentro de Switch o Switch 2:
     * los códigos de Switch 1 empiezan con «01» (los de Switch 2 empiezan con «04» y van con Banana Native).
     */
    fun paraPeanuts(juego: Juego): Boolean {
        if (juego.tipo != "nup" && !juego.esCarpeta) return false
        val cod = codigoEfectivo(juego)
        return when (juego.consolaId) {
            "switch" -> true
            "switch2" -> when {
                cod?.startsWith("01") == true -> true
                cod?.startsWith("04") == true -> false
                enSubcarpetaPeanuts(juego) -> true
                juego.esCarpeta -> !enSubcarpetaBanana(juego) && Nativos.juegoBanana(juego.titulo) == null
                else -> false
            }
            else -> false
        }
    }

    /** ¿La carpeta donde vive [juego] se llama «peanuts» (o similar)? */
    fun enSubcarpetaPeanuts(juego: Juego): Boolean = "peanuts" in juego.clave.substringBeforeLast('/', "").lowercase()

    /** ¿La carpeta donde vive [juego] se llama «banana» (o similar)? */
    fun enSubcarpetaBanana(juego: Juego): Boolean = "banana" in juego.clave.substringBeforeLast('/', "").lowercase()

    /** El código (Title ID) conocido de [juego]: guardado al escanear, en su nombre/ruta o del catálogo de Banana Native. */
    fun codigoEfectivo(juego: Juego): String? =
        juego.codigo ?: codigoDe(juego.archivo) ?: codigoDe(juego.clave) ?: Nativos.codigoDeTitulo(juego.titulo)

    /** El código del juego (16 cifras hexadecimales, «0100…» o «0400…») si el nombre del archivo lo trae, en mayúsculas. */
    fun codigoDe(nombre: String): String? =
        Regex("(?<![0-9A-Fa-f])(0[14]00[0-9A-Fa-f]{12})(?![0-9A-Fa-f])").find(nombre)?.groupValues?.get(1)?.uppercase()

    fun esPokemon(titulo: String): Boolean =
        Busqueda.normalizar(titulo).replace(Regex("[^a-z]"), "").contains("pokemon")
}

/** Pide a Biomeria sus instancias (en segundo plano) y, si cambiaron, actualiza la biblioteca y las horas jugadas. */
fun Diptico.refrescarBiomeria() {
    scope.launch {
        val leidas = withContext(Dispatchers.IO) { Integraciones.leerBiomeria(app) } ?: emptyList()
        if (leidas == Integraciones.instancias && estado.value.juegos.any { it.consolaId == Integraciones.CONSOLA_BIOMERIA } == (Integraciones.paqueteBiomeria(app) != null)) return@launch
        Integraciones.instancias = leidas
        // Horas compartidas: si Biomeria contó más tiempo (jugaste sin pasar por Díptico), Díptico usa ese.
        val datos = estado.value.datos.toMutableMap()
        var cambio = false
        for (i in leidas) {
            val d = datos[i.clave] ?: DatosJuego()
            if (i.segundos > d.tiempo) { datos[i.clave] = d.copy(tiempo = i.segundos); cambio = true }
        }
        if (cambio) {
            almacen.guardarDatos(datos)
            actualizar { it.copy(datos = datos) }
        }
        publicarJuegos()
    }
}

/** Opciones de Biomeria en Ajustes › Cuentas y conexiones (vinculación con Díptico, no un emulador). */
internal fun Diptico.opcionesBiomeria(): List<Opcion> {
    val paquete = Integraciones.paqueteBiomeria(app)
    val n = Integraciones.instancias.size
    val motivo = Integraciones.motivoBiomeria
    val g = "Biomeria"
    if (paquete == null) {
        return listOf(
            Opcion(
                "Instalar Biomeria Launcher", "GitHub", Icono.DESCARGA,
                "Biomeria vincula tus instancias de Minecraft (Java, Bedrock y Rust) con Díptico y comparte tus horas jugadas.",
                grupo = g,
            ) { abrirWeb("https://github.com/Nikalbazu24/Biomeria-Launcher/releases") },
        )
    }
    return buildList {
        if (motivo != null) {
            add(
                Opcion(
                    "Estado de la vinculación", "Falta permiso", Icono.INFO,
                    "$motivo. Abre Biomeria y habilita compartir instancias con lanzadores para verlas directo en Díptico.",
                    grupo = g,
                ) {
                    refrescarBiomeria()
                    avisar("Volviendo a revisar Biomeria…")
                },
            )
        }
        add(
            Opcion(
                "Sincronizar instancias de Minecraft",
                if (n > 0) "$n instancias" else "Sin instancias",
                Icono.INTERCAMBIAR,
                "Lee tus instancias de Minecraft desde Biomeria para mostrarlas como juegos en Díptico y sincronizar sus horas.",
                grupo = g,
            ) {
                refrescarBiomeria()
                avisar("Sincronizando instancias de Biomeria…")
            },
        )
        add(
            Opcion(
                "Abrir Biomeria Launcher", "Abrir", Icono.APPS,
                "Abre Biomeria Launcher para crear instancias nuevas o ajustar el permiso de vinculación con Díptico.",
                grupo = g,
            ) {
                Lanzador.lanzarApp(app, paquete, "Biomeria Launcher", null)?.let { avisar(it) }
            },
        )
    }
}

/** Vinculación de Banana Native (Switch 2) y Peanuts Native (Switch 1) en Ajustes › Cuentas y conexiones. */
internal fun Diptico.opcionesNativosVinculacion(): List<Opcion> = buildList {
    val bananaOk = Lanzador.instalado(app, Nativos.BANANA)
    val peanutsOk = Integraciones.peanutsInstalada(app)
    val puertosSwitch2 = estado.value.juegos.count { it.consolaId == "switch2" && (it.esCarpeta || it.tipo == "nup") }

    add(
        Opcion(
            "Banana Native (Switch 2)",
            if (bananaOk) "Vinculado ✓" else "Sin instalar",
            Icono.MANDO,
            "Abre tus ports nativos de Switch 2 (carpetas dentro de switch 2) directo al juego, saltándose el menú de Banana Native. Detectados en switch 2: $puertosSwitch2.",
            grupo = "Banana Native",
        ) {
            if (bananaOk) Lanzador.lanzarApp(app, Nativos.BANANA, "Banana Native", null)?.let { avisar(it) }
            else abrirNativos(pestana = 0)
        },
    )
    add(
        Opcion(
            "Peanuts Native (Switch 1)",
            if (peanutsOk) "Vinculado ✓" else "Sin instalar",
            Icono.MANDO,
            "Abre tus ports nativos de Switch 1 (carpetas o .nup dentro de switch 2 o switch) directo al juego, saltándose el menú de Peanuts Native.",
            grupo = "Peanuts Native",
        ) {
            if (peanutsOk) Lanzador.lanzarApp(app, Integraciones.PEANUTS, "Peanuts Native", null)?.let { avisar(it) }
            else abrirWeb(Integraciones.WEB_PEANUTS)
        },
    )
}
