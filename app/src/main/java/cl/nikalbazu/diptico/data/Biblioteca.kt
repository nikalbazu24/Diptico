package cl.nikalbazu.diptico.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import cl.nikalbazu.diptico.estado.Integraciones
import cl.nikalbazu.diptico.estado.Nativos
import java.io.IOException

/**
 * Busca juegos dentro de la carpeta elegida. Espera una carpeta por consola
 * (snes, n64, psx, gba, gc, nds, ps2, psp), igual que ES-DE.
 * Usa consultas directas al proveedor de documentos porque es mucho más rápido que DocumentFile.
 */
object Biblioteca {
    private val IMAGENES = setOf("png", "jpg", "jpeg", "webp")
    private val CARPETAS_PORTADAS = setOf("covers", "boxart", "box", "images", "imagenes", "portadas")
    private val CARPETAS_IGNORADAS = setOf(
        "media", "manuals", "manual", "manuales", "art", "artwork", "screenshots", "fanart", "videos",
        "wheels", "marquees", "logos", "miximages", "titlescreens", "3dboxes", "backcovers", "physicalmedia",
        "downloaded_media", "metadata", "saves", "save", "bios", "shaders", "cheats", "work", "temp", "tmp", "cache",
    )

    /** Carpetas auxiliares (trabajo temporal WORK-, metadatos de Boxshelf, manuales, portadas) que nunca son juegos. */
    internal fun esCarpetaIgnorada(nombre: String): Boolean {
        val n = nombre.trim().lowercase()
        if (n.isEmpty() || n.startsWith(".")) return true
        if (n in CARPETAS_PORTADAS || n in CARPETAS_IGNORADAS) return true
        if (n.startsWith("boxshelf")) return true
        if (n.startsWith("work-") || n.startsWith("work_") || n.endsWith("-work") || n.endsWith("_work")) return true
        return false
    }

    private data class Doc(val id: String, val nombre: String, val esCarpeta: Boolean)

    private fun listar(ctx: Context, arbol: Uri, docId: String): List<Doc> {
        val hijos = DocumentsContract.buildChildDocumentsUriUsingTree(arbol, docId)
        val salida = mutableListOf<Doc>()
        ctx.contentResolver.query(
            hijos,
            arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE),
            null, null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val nombre = c.getString(1) ?: continue
                val mime = c.getString(2) ?: ""
                salida += Doc(id, nombre, mime == Document.MIME_TYPE_DIR)
            }
        } ?: throw IOException("El proveedor no respondió al leer la carpeta")
        return salida
    }

    // Una carpeta de imágenes de ES-DE que perdió el permiso no impide leer los juegos.
    private fun listarMedios(ctx: Context, arbol: Uri, docId: String? = null): List<Doc> = try {
        listar(ctx, arbol, docId ?: DocumentsContract.getTreeDocumentId(arbol))
    } catch (_: SecurityException) {
        emptyList()
    } catch (_: IllegalArgumentException) {
        emptyList()
    } catch (_: IOException) {
        emptyList()
    }

    private fun nombreDe(ctx: Context, arbol: Uri, docId: String): String? {
        val uri = DocumentsContract.buildDocumentUriUsingTree(arbol, docId)
        return try {
            ctx.contentResolver.query(uri, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun juntarImagenes(arbol: Uri, docs: List<Doc>, destino: MutableMap<String, Uri>) {
        for (d in docs) {
            if (d.esCarpeta) continue
            val ext = d.nombre.substringAfterLast('.', "").lowercase()
            if (ext in IMAGENES) {
                destino.putIfAbsent(d.nombre.substringBeforeLast('.').lowercase(), DocumentsContract.buildDocumentUriUsingTree(arbol, d.id))
            }
        }
    }

    /** Nombre corto de una carpeta para mostrar: "ROMs/switch" o "SD · Juegos". */
    fun nombreCarpeta(uri: Uri): String = try {
        val id = DocumentsContract.getTreeDocumentId(uri)
        val vol = id.substringBefore(':')
        val ruta = id.substringAfter(':', "").ifEmpty { "(raíz)" }
        if (vol.equals("primary", true)) ruta else "SD · $ruta"
    } catch (e: Exception) {
        uri.lastPathSegment ?: "Carpeta"
    }

    /**
     * Lo que encontró (y lo que dejó fuera) un escaneo, para explicarlo en «Volver a buscar juegos».
     * Se llena solo si se pide; no cambia qué juegos se encuentran.
     */
    class Informe {
        /** Juegos encontrados por consola (antes de juntar versiones repetidas). */
        val porConsola = LinkedHashMap<String, Int>()
        /** Archivos que no se agregaron y por qué (máximo [MAX_OMITIDOS]). */
        val omitidos = ArrayList<Pair<String, String>>()
        var totalOmitidos = 0
        /** Carpetas de la raíz que no tienen nombre de consola. */
        val sinConsola = ArrayList<String>()
        /** Juegos que estaban en una subcarpeta (por ejemplo «ps2/God of War/God of War.iso»). */
        var enSubcarpetas = 0
        var juntados = 0
        /** Fangames que parecen repetidos (mismo título en dos carpetas): se avisan, no se borran. */
        val fangamesRepetidos = ArrayList<String>()

        fun omitir(archivo: String, motivo: String) {
            totalOmitidos++
            if (omitidos.size < MAX_OMITIDOS) omitidos += archivo to motivo
        }
        companion object { const val MAX_OMITIDOS = 40 }
    }

    /**
     * Consolas de disco (y Switch) donde mucha gente guarda cada juego en su propia carpeta:
     * ahí se mira un nivel más adentro («ps2/Juego (USA)/Juego.iso»).
     */
    private val JUEGO_EN_SUBCARPETA = setOf(
        "ps2", "psx", "psp", "gc", "wii", "dreamcast", "saturn", "segacd", "pcenginecd", "tg-cd", "3do", "pcfx",
        "switch", "switch2", "n3ds", "nds", "atarijaguarcd", "neogeocd",
    )

    fun escanear(ctx: Context, arbol: Uri, media: Uri?, consolaFija: String? = null, informe: Informe? = null): List<Juego> {
        val raizId = DocumentsContract.getTreeDocumentId(arbol)
        val fija = consolaFija?.let { Consolas.porId(it) }
        if (fija != null) return escanearConsolas(ctx, arbol, media, listOf(Doc(raizId, nombreDe(ctx, arbol, raizId) ?: fija.id, true) to fija), informe)
        val raiz = listar(ctx, arbol, raizId)

        // Carpetas de consola dentro de la carpeta elegida...
        val carpetasConsola = raiz.filter { it.esCarpeta }.mapNotNull { d -> Consolas.porCarpeta(d.nombre)?.let { d to it } }.toMutableList()
        // ...o la carpeta elegida ya es de una consola (por ejemplo, eligieron "psx" directamente).
        if (carpetasConsola.isEmpty()) {
            val nombreRaiz = nombreDe(ctx, arbol, raizId)
            val consola = nombreRaiz?.let { Consolas.porCarpeta(it) }
            if (consola != null) carpetasConsola += Doc(raizId, nombreRaiz, true) to consola
        }
        if (informe != null && carpetasConsola.none { it.first.id == raizId }) {
            raiz.filter { it.esCarpeta && !it.nombre.startsWith(".") && carpetasConsola.none { c -> c.first.id == it.id } }
                .forEach { informe.sinConsola += it.nombre }
        }

        return escanearConsolas(ctx, arbol, media, carpetasConsola, informe)
    }

    private fun escanearConsolas(ctx: Context, arbol: Uri, media: Uri?, carpetasConsola: List<Pair<Doc, Consola>>, informe: Informe? = null): List<Juego> {
        if (carpetasConsola.isEmpty()) return emptyList()
        val mediaRaiz = media?.let { listarMedios(ctx, it) }
        val juegos = mutableListOf<Juego>()

        for ((dir, consola) in carpetasConsola) {
            val hijos = listar(ctx, arbol, dir.id)
            val portadas = HashMap<String, Uri>()
            val artes = HashMap<String, Uri>()

            juntarImagenes(arbol, hijos, portadas)
            for (sub in hijos) {
                if (!sub.esCarpeta) continue
                val n = sub.nombre.lowercase()
                if (n in CARPETAS_PORTADAS) juntarImagenes(arbol, listar(ctx, arbol, sub.id), portadas)
                if (n == "media") {
                    listar(ctx, arbol, sub.id).firstOrNull { it.esCarpeta && it.nombre.equals("covers", true) }?.let {
                        juntarImagenes(arbol, listar(ctx, arbol, it.id), portadas)
                    }
                }
            }

            // Imágenes descargadas por ES-DE (downloaded_media/<consola>/covers, fanart o screenshots).
            if (media != null && mediaRaiz != null) {
                mediaRaiz.firstOrNull { it.esCarpeta && it.nombre.equals(dir.nombre, true) }?.let { sistema ->
                    val categorias = listarMedios(ctx, media, sistema.id)
                    categorias.firstOrNull { it.esCarpeta && it.nombre.equals("covers", true) }?.let {
                        juntarImagenes(media, listarMedios(ctx, media, it.id), portadas)
                    }
                    (categorias.firstOrNull { it.esCarpeta && it.nombre.equals("fanart", true) }
                        ?: categorias.firstOrNull { it.esCarpeta && it.nombre.equals("screenshots", true) })?.let {
                        juntarImagenes(media, listarMedios(ctx, media, it.id), artes)
                    }
                }
            }

            val antes = juegos.size
            juegos += juegosDe(ctx, arbol, hijos, consola, portadas, artes, informe, profundo = consola.id in JUEGO_EN_SUBCARPETA)
            informe?.porConsola?.merge(consola.id, juegos.size - antes, Int::plus)
        }
        val unicos = sinDuplicados(juegos)
        informe?.let { it.juntados += juegos.size - unicos.size }
        informe?.let { inf -> Fangames.duplicados(unicos).forEach { g -> inf.fangamesRepetidos += g.first().titulo } }
        return unicos.sortedWith(compareBy<Juego>({ Consolas.orden(it.consolaId) }, { it.titulo.lowercase() }))
    }

    /**
     * Los juegos de una carpeta de consola ([hijos]). Con [profundo], una subcarpeta que no es de imágenes y trae
     * archivos de la consola también cuenta (un nivel, sin bajar más), con su propio .cue/.m3u.
     */
    private fun juegosDe(
        ctx: Context, arbol: Uri, hijos: List<Doc>, consola: Consola, portadas: Map<String, Uri>, artes: Map<String, Uri>,
        informe: Informe?, profundo: Boolean, prefijo: String = "",
    ): List<Juego> {
        val juegos = ArrayList<Juego>()
        val indices = leerIndices(ctx, arbol, hijos)
        // Solo se ocultan pistas (.bin/.img) que nombra un índice que SÍ es un formato de esta consola: así un juego
        // de PS2 en .bin + .cue (y la PS2 no abre .cue) sigue apareciendo por su .bin, en vez de desaparecer entero.
        val extDe = hijos.associate { it.id to it.nombre.substringAfterLast('.', "").lowercase(java.util.Locale.ROOT) }
        val pistas = indices.filterKeys { extDe[it] in consola.extensiones }.values.flatten()
            .mapTo(HashSet()) { it.lowercase(java.util.Locale.ROOT) }
        val archivos = hijos.filterNot { it.esCarpeta }.groupBy { it.nombre.lowercase(java.util.Locale.ROOT) }

        for (f in hijos) {
            // Fan games de RPG Maker: la carpeta es un juego solo si trae Game.ini (o Game.exe / mkxp.json).
            if (f.esCarpeta && consola.id == Consolas.RPGMAKER) {
                if (esCarpetaIgnorada(f.nombre)) continue
                rpgMaker(ctx, arbol, f, consola, portadas, artes)?.let { juegos += it }
                continue
            }
            if (f.esCarpeta) {
                // Juegos en carpeta: PS3/Wii U/Xbox 360, o una carpeta con extensión ("Juego.ps3"), como en ES-DE.
                val n = f.nombre.lowercase()
                if (esCarpetaIgnorada(f.nombre)) continue
                val conExtension = n.substringAfterLast('.', "").let { it.isNotEmpty() && it in consola.extensiones }
                if (consola.carpetasSonJuegos || conExtension) {
                    juegos += Juego(
                        clave = consola.id + "/" + prefijo + f.nombre,
                        consolaId = consola.id,
                        titulo = limpiarTitulo(f.nombre),
                        archivo = f.nombre,
                        uri = DocumentsContract.buildDocumentUriUsingTree(arbol, f.id),
                        docId = f.id,
                        portada = portadas[n],
                        arte = artes[n],
                        esCarpeta = true,
                    )
                } else if (profundo && consola.id in CONSOLAS_PORT_NX && n in CARPETAS_ORGANIZADORAS_NX && prefijo.isEmpty()) {
                    // Subcarpeta organizadora dentro de switch 2 / switch (por ejemplo «switch 2/peanuts/» o «switch 2/banana/»).
                    val dentro = try { listar(ctx, arbol, f.id) } catch (_: Exception) { emptyList() }
                    val propios = HashMap(portadas).apply { juntarImagenes(arbol, dentro, this) }
                    val hallados = juegosDe(ctx, arbol, dentro, consola, propios, artes, informe, profundo = true, prefijo = f.nombre + "/")
                    if (hallados.isEmpty()) informe?.omitir(f.nombre + "/", "carpeta sin archivos de ${consola.bonito}")
                    informe?.let { it.enSubcarpetas += hallados.size }
                    juegos += hallados
                } else if (profundo) {
                    val dentro = try { listar(ctx, arbol, f.id) } catch (_: Exception) { emptyList() }
                    val propios = HashMap(portadas).apply { juntarImagenes(arbol, dentro, this) }
                    // La portada de la carpeta («ps2/covers/God of War (USA).png») también sirve para el juego de adentro.
                    portadas[n]?.let { p -> dentro.filterNot { it.esCarpeta }.forEach { propios.putIfAbsent(it.nombre.substringBeforeLast('.').lowercase(), p) } }
                    val hallados = juegosDe(ctx, arbol, dentro, consola, propios, artes, informe, profundo = false, prefijo = prefijo + f.nombre + "/")
                    if (hallados.isNotEmpty()) {
                        informe?.let { it.enSubcarpetas += hallados.size }
                        juegos += hallados
                    } else if (consola.id in CONSOLAS_PORT_NX) {
                        val port = portNativoNx(ctx, arbol, f, dentro, consola, prefijo, portadas, artes)
                        if (port != null) {
                            informe?.let { it.enSubcarpetas += 1 }
                            juegos += port
                        } else {
                            informe?.omitir(prefijo + f.nombre + "/", "carpeta sin archivos de ${consola.bonito}")
                        }
                    } else {
                        informe?.omitir(prefijo + f.nombre + "/", "carpeta sin archivos de ${consola.bonito}")
                    }
                } else informe?.omitir(prefijo + f.nombre + "/", "subcarpeta: en ${consola.bonito} los juegos van sueltos en la carpeta de la consola")
                continue
            }
            val ext = f.nombre.substringAfterLast('.', "").lowercase()
            if (f.nombre.startsWith(".") || f.nombre.trim().lowercase().startsWith("boxshelf")) continue
            if (ext !in consola.extensiones) {
                // Imágenes, partidas y archivos de texto no son juegos: no hace falta explicarlos.
                if (ext !in NO_SON_JUEGOS && informe != null) informe.omitir(prefijo + f.nombre,
                    if (ext.isEmpty()) "no tiene extensión" else "el formato .$ext no es de ${consola.bonito}")
                continue
            }
            // Solo se ocultan archivos que un índice de esta carpeta menciona por nombre.
            if (ext in setOf("bin", "img") && f.nombre.lowercase(java.util.Locale.ROOT) in pistas) continue
            val base = f.nombre.substringBeforeLast('.')
            val discos = if (ext == "m3u") indices[f.id].orEmpty().mapNotNull { nombre ->
                val doc = archivos[nombre.lowercase(java.util.Locale.ROOT)]?.singleOrNull() ?: return@mapNotNull null
                if (doc.id == f.id || doc.nombre.substringAfterLast('.').lowercase() !in consola.extensiones) return@mapNotNull null
                VarianteJuego(doc.nombre, DocumentsContract.buildDocumentUriUsingTree(arbol, doc.id), doc.id, false)
            } else emptyList()
            juegos += Juego(
                clave = consola.id + "/" + prefijo + f.nombre,
                consolaId = consola.id,
                titulo = limpiarTitulo(base),
                archivo = f.nombre,
                uri = DocumentsContract.buildDocumentUriUsingTree(arbol, f.id),
                docId = f.id,
                portada = portadas[base.lowercase()],
                arte = artes[base.lowercase()],
                variantes = discos,
            )
        }
        return juegos
    }

    /** Lo que suele haber junto a los juegos y no hace falta mencionar al explicar un escaneo. */
    private val NO_SON_JUEGOS = setOf(
        "png", "jpg", "jpeg", "webp", "gif", "bmp", "txt", "nfo", "xml", "json", "ini", "cfg", "dat", "sav", "srm", "state",
        "mcr", "mcd", "ps2", "db", "md", "pdf", "url", "sfv", "md5", "sha1", "log", "lnk", "ds_store", "cue", "gdi", "ccd", "sub",
    )

    private fun leerIndices(ctx: Context, arbol: Uri, hijos: List<Doc>): Map<String, List<String>> {
        val tienePistas = hijos.any { !it.esCarpeta && it.nombre.substringAfterLast('.', "").lowercase() in setOf("bin", "img") }
        val formatos = if (tienePistas) setOf("cue", "m3u", "gdi") else setOf("m3u")
        return buildMap {
            for (doc in hijos) {
                val ext = doc.nombre.substringAfterLast('.', "").lowercase(java.util.Locale.ROOT)
                if (doc.esCarpeta || ext !in formatos) continue
                val uri = DocumentsContract.buildDocumentUriUsingTree(arbol, doc.id)
                val texto = try { ctx.contentResolver.openInputStream(uri)?.use(IndicesJuego::leer) }
                catch (_: Exception) { null } ?: continue
                put(doc.id, IndicesJuego.referencias(texto, ext))
            }
        }
    }


    /**
     * Lo ya leído de cada fan game (título y pantalla de título), guardado entre arranques:
     * así buscar juegos no vuelve a abrir cada Game.ini y cada carpeta de imágenes.
     */
    private var cacheRpg: MutableMap<String, Pair<String?, String?>>? = null

    private fun cacheRpg(ctx: Context): MutableMap<String, Pair<String?, String?>> = cacheRpg ?: run {
        val m = HashMap<String, Pair<String?, String?>>()
        try {
            val f = java.io.File(ctx.filesDir, "rpgmaker.json")
            if (f.exists()) {
                val o = org.json.JSONObject(f.readText())
                for (k in o.keys()) o.getJSONArray(k).let { a -> m[k] = a.optString(0).ifEmpty { null } to a.optString(1).ifEmpty { null } }
            }
        } catch (ex: Exception) { cl.nikalbazu.diptico.estado.Fallas.anotar(ex) }
        m.also { cacheRpg = it }
    }

    private fun guardarCacheRpg(ctx: Context) {
        val m = cacheRpg ?: return
        try {
            val o = org.json.JSONObject()
            for ((k, v) in m) o.put(k, org.json.JSONArray().put(v.first ?: "").put(v.second ?: ""))
            java.io.File(ctx.filesDir, "rpgmaker.json").writeText(o.toString())
        } catch (ex: Exception) { cl.nikalbazu.diptico.estado.Fallas.anotar(ex) }
    }

    private val CONSOLAS_PORT_NX = setOf("switch2", "switch")
    private val CARPETAS_ORGANIZADORAS_NX = setOf("peanuts", "peanuts native", "peanuts-native", "banana", "banana native", "banana-native", "ports", "nativos")
    private val MARCADORES_PORT_NX = setOf("base", "exefs", "romfs", "android-pack", "pack.tsv", "manifest.json", "main.npdm", "control.nacp", "nxnative")

    /**
     * Detecta una carpeta de port nativo (Banana Native para Switch 2 o Peanuts Native para Switch 1) sin archivo .nup.
     * Busca el Title ID (0100… / 0400…) en el nombre de la carpeta, subcarpetas (*-work), pack.tsv o catálogo conocido.
     */
    private fun portNativoNx(
        ctx: Context, arbol: Uri, dir: Doc, dentro: List<Doc>, consola: Consola, prefijo: String,
        portadas: Map<String, Uri>, artes: Map<String, Uri>,
    ): Juego? {
        if (dentro.isEmpty()) return null
        val n = dir.nombre.lowercase()
        val tieneMarcador = dentro.any { d ->
            val dn = d.nombre.lowercase()
            dn in MARCADORES_PORT_NX || dn.endsWith("-work")
        }
        val codigoEnNombre = Integraciones.codigoDe(dir.nombre)
        val esOrganizada = prefijo.isNotEmpty()
        if (!tieneMarcador && codigoEnNombre == null && Nativos.juegoBanana(dir.nombre) == null && !esOrganizada) return null

        val codigo = codigoEnNombre
            ?: dentro.firstNotNullOfOrNull { Integraciones.codigoDe(it.nombre) }
            ?: leerCodigoPack(ctx, arbol, dentro)
            ?: Nativos.codigoDeTitulo(dir.nombre)
        val soloCodigo = codigoEnNombre != null && dir.nombre.trim().equals(codigoEnNombre, ignoreCase = true)
        val titulo = if (soloCodigo) (Nativos.nombreDeCodigo(codigo) ?: dir.nombre) else limpiarTitulo(dir.nombre)
        val portada = portadas[n] ?: dentro.firstOrNull { !it.esCarpeta && it.nombre.substringAfterLast('.', "").lowercase() in IMAGENES }
            ?.let { DocumentsContract.buildDocumentUriUsingTree(arbol, it.id) }
        return Juego(
            clave = consola.id + "/" + prefijo + dir.nombre,
            consolaId = consola.id,
            titulo = titulo,
            archivo = dir.nombre,
            uri = DocumentsContract.buildDocumentUriUsingTree(arbol, dir.id),
            docId = dir.id,
            portada = portada,
            arte = artes[n],
            esCarpeta = true,
            codigo = codigo,
        )
    }

    /** Busca un Title ID (0100… / 0400…) dentro de pack.tsv (en la raíz de la carpeta o en android-pack/). */
    private fun leerCodigoPack(ctx: Context, arbol: Uri, dentro: List<Doc>): String? {
        val pack = dentro.firstOrNull { !it.esCarpeta && it.nombre.equals("pack.tsv", true) }
            ?: dentro.firstOrNull { it.esCarpeta && (it.nombre.equals("android-pack", true) || it.nombre.lowercase().endsWith("-work")) }
                ?.let { sub ->
                    val hijos = runCatching { listar(ctx, arbol, sub.id) }.getOrNull().orEmpty()
                    hijos.firstOrNull { !it.esCarpeta && it.nombre.equals("pack.tsv", true) }
                        ?: hijos.firstOrNull { it.esCarpeta && it.nombre.equals("android-pack", true) }
                            ?.let { ap -> runCatching { listar(ctx, arbol, ap.id) }.getOrNull()?.firstOrNull { !it.esCarpeta && it.nombre.equals("pack.tsv", true) } }
                }
            ?: return null
        return try {
            val uri = DocumentsContract.buildDocumentUriUsingTree(arbol, pack.id)
            ctx.contentResolver.openInputStream(uri)?.use { s ->
                val buf = ByteArray(4096)
                val n = s.read(buf)
                if (n <= 0) null else Integraciones.codigoDe(String(buf, 0, n, Charsets.UTF_8))
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Un fan game de RPG Maker en su carpeta: el título sale del Game.ini y, si no hay imagen propia,
     * la pantalla de título del juego (Graphics/Titles) sirve de imagen grande.
     */
    private fun rpgMaker(ctx: Context, arbol: Uri, dir: Doc, consola: Consola, portadas: Map<String, Uri>, artes: Map<String, Uri>): Juego? {
        val n = dir.nombre.lowercase()
        val cache = cacheRpg(ctx)
        val guardado = cache[dir.id]
        val titulo: String?
        val pantallaTitulo: Uri?
        if (guardado != null) {
            // Ya se leyó antes: nada de abrir archivos (si se borró, Díptico lo nota al jugar o al desinstalar).
            titulo = guardado.first
            pantallaTitulo = guardado.second?.let { DocumentsContract.buildDocumentUriUsingTree(arbol, it) }
        } else {
            val dentro = try { listar(ctx, arbol, dir.id) } catch (e: Exception) { return null }
            if (!Fangames.esJuego(dentro.filterNot { it.esCarpeta }.map { it.nombre })) return null
            val ini = dentro.firstOrNull { !it.esCarpeta && it.nombre.equals("Game.ini", true) }
            titulo = ini?.let { tituloIni(ctx, DocumentsContract.buildDocumentUriUsingTree(arbol, it.id)) }
            val docTitulo = try {
                dentro.firstOrNull { it.esCarpeta && it.nombre.equals("Graphics", true) }
                    ?.let { g -> listar(ctx, arbol, g.id).firstOrNull { it.esCarpeta && it.nombre.equals("Titles", true) } }
                    ?.let { t -> listar(ctx, arbol, t.id).firstOrNull { !it.esCarpeta && it.nombre.substringAfterLast('.', "").lowercase() in IMAGENES } }
                    ?.id
            } catch (e: Exception) { null }
            pantallaTitulo = docTitulo?.let { DocumentsContract.buildDocumentUriUsingTree(arbol, it) }
            cache[dir.id] = titulo to docTitulo
            guardarCacheRpg(ctx)
        }
        return Juego(
            clave = consola.id + "/" + dir.nombre,
            consolaId = consola.id,
            titulo = titulo ?: limpiarTitulo(dir.nombre),
            archivo = dir.nombre,
            uri = DocumentsContract.buildDocumentUriUsingTree(arbol, dir.id),
            docId = dir.id,
            portada = portadas[n],
            arte = artes[n] ?: pantallaTitulo,
            esCarpeta = true,
        )
    }

    /** Lee "Title=" del Game.ini de un juego de RPG Maker. */
    private fun tituloIni(ctx: Context, uri: Uri): String? = try {
        ctx.contentResolver.openInputStream(uri)?.use { s ->
            val bytes = s.readBytes().let { if (it.size > 16_384) it.copyOf(16_384) else it }
            // Los Game.ini suelen venir en UTF-8; los antiguos, en Windows-1252.
            val texto = String(bytes, Charsets.UTF_8).let { if ('\uFFFD' in it) String(bytes, Charsets.ISO_8859_1) else it }
            texto.lineSequence().map { it.trim() }.firstOrNull { it.startsWith("Title=", true) }
                ?.substringAfter('=')?.trim()?.removePrefix("\uFEFF")?.takeIf { it.isNotEmpty() && it.length <= 80 }
        }
    } catch (e: Exception) { null }

    /** "Leyenda del Bosque (USA) [!]" -> "Leyenda del Bosque". */
    fun limpiarTitulo(base: String): String {
        var t = base
            .replace(Regex("\\s*[\\(\\[\\{][^\\)\\]\\}]*[\\)\\]\\}]"), " ") // (USA) [!] {v1.2}
            .replace('_', ' ')
            .replace(Regex("(?<=[a-z])(?=[A-Z][a-z])"), " ") // SuperMarioOdyssey -> Super Mario Odyssey
            .replace(Regex("\\b[0-9A-F]{16}\\b"), " ") // códigos de juego de Switch
            .replace(Regex("\\b[A-Z]{4}[0-9]{5}\\b"), " ") // códigos de PlayStation (BLUS30443)
            .replace(Regex("(?i)\\bv?\\d+(\\.\\d+){1,3}\\b"), " ") // versiones 1.0.2
            .replace(Regex("(?i)\\b(nsp|xci|nsz|usa|eur|jpn|pal|ntsc|multi\\d*|update|dlc|rev ?\\d)\\b"), " ")
        if (!t.contains(' ') && t.count { it == '.' } >= 2) t = t.replace('.', ' ')
        t = t.replace(Regex("\\s*-\\s*$"), "").replace(Regex("\\s{2,}"), " ").trim()
        return t.ifEmpty { base }
    }

    /** Formatos preferidos cuando hay varios archivos del mismo juego (menos es mejor). */
    private val NUMERO_DISCO = Regex("""[\(\[ ](Disc|Disk|CD|Disco) ?(\d+)""", RegexOption.IGNORE_CASE)
    private val PREFERENCIA = listOf("m3u", "chd", "rvz", "cue", "iso", "xci", "nsp", "nsz", "cso", "pbp", "zip", "7z")

    /**
     * Si el mismo juego está dos veces (por ejemplo .cue y .chd, o versión USA y Europa), deja uno solo:
     * el de mejor formato y, si empatan, el de región USA o mundial.
     */
    fun sinDuplicados(juegos: List<Juego>): List<Juego> {
        fun region(a: String): Int = when {
            a.contains("(USA", true) || a.contains("(World", true) -> 0
            a.contains("(Europe", true) || a.contains("(Spain", true) -> 1
            a.contains("(Japan", true) -> 3
            else -> 2
        }
        fun formato(j: Juego): Int = if (j.esCarpeta) 0 else PREFERENCIA.indexOf(j.tipo).let { if (it < 0) PREFERENCIA.size else it }
        fun disco(a: String) = NUMERO_DISCO.find(a)?.groupValues?.get(2).orEmpty()
        return juegos.groupBy { j ->
            j.consolaId + "|" + Descargas.normalizar(j.titulo).ifEmpty { j.archivo } + "|" + disco(j.archivo)
        }.values.map { grupo ->
            val preferido = grupo.minWith(compareBy<Juego>({ formato(it) }, { region(it.archivo) }, { it.archivo.length }))
            val variantes = grupo.flatMap { j -> listOf(VarianteJuego(j.archivo, j.uri, j.docId, j.esCarpeta)) + j.variantes }
                .distinctBy { it.uri }.filterNot { it.uri == preferido.uri }
            preferido.copy(variantes = variantes)
        }
    }
}
