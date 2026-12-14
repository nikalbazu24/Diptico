package cl.nikalbazu.diptico.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * Los datos de origen de un juego (quién lo hizo, cuándo salió, de qué saga es…), para la ficha de Origami.
 * Salen de Wikidata, a partir del mismo artículo de Wikipedia que ya usa la ficha (Fichas): sin claves ni cuentas.
 * Se guardan en la consola (filesDir/origen) y no se vuelven a pedir. Si algo no está en Wikidata, no se muestra:
 * nunca se inventa un dato.
 */
data class OrigenJuego(
    val desarrollo: List<String> = emptyList(),
    val distribucion: List<String> = emptyList(),
    /** Año (o fecha) del primer lanzamiento. */
    val lanzamiento: String = "",
    val generos: List<String> = emptyList(),
    val modos: List<String> = emptyList(),
    val saga: List<String> = emptyList(),
    val clasificacion: List<String> = emptyList(),
    val direccion: List<String> = emptyList(),
    val musica: List<String> = emptyList(),
    val motor: List<String> = emptyList(),
    val plataformas: Int = 0,
    val wikidata: String = "",
) {
    val vacio: Boolean get() = desarrollo.isEmpty() && distribucion.isEmpty() && lanzamiento.isEmpty() && generos.isEmpty()
}

object Origen {
    private const val VERSION = "v1"

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)

    private fun archivo(ctx: Context, enlace: String, idioma: String) =
        File(File(ctx.filesDir, "origen").apply { mkdirs() }, hash("$VERSION|$idioma|$enlace") + ".json")

    /** Lo ya guardado (sin internet). */
    fun guardado(ctx: Context, enlace: String, idioma: String): OrigenJuego? {
        val f = archivo(ctx, enlace, idioma)
        return if (f.exists()) runCatching { leer(JSONObject(f.readText())) }.getOrNull() else null
    }

    /**
     * Busca los datos de origen del artículo [enlace] (https://xx.wikipedia.org/wiki/Título). Las etiquetas salen en
     * [idioma] (o en inglés si no hay). Llamar fuera del hilo principal.
     */
    fun buscar(ctx: Context, enlace: String, idioma: String): OrigenJuego? {
        guardado(ctx, enlace, idioma)?.let { return it }
        val m = Regex("""https?://([a-z\-]+)\.wikipedia\.org/wiki/(.+)""").find(enlace) ?: return null
        val wiki = m.groupValues[1]
        val pagina = URLDecoder.decode(m.groupValues[2], "UTF-8").substringBefore('#')
        // 1) El elemento de Wikidata del artículo.
        val props = Fichas.texto(
            "https://$wiki.wikipedia.org/w/api.php?action=query&prop=pageprops&ppprop=wikibase_item&redirects=1&format=json&titles=" +
                URLEncoder.encode(pagina, "UTF-8"),
        ) ?: return null
        val paginas = runCatching { JSONObject(props).getJSONObject("query").getJSONObject("pages") }.getOrNull() ?: return null
        val q = paginas.keys().asSequence().mapNotNull { paginas.getJSONObject(it).optJSONObject("pageprops")?.optString("wikibase_item") }
            .firstOrNull { it.startsWith("Q") } ?: return null
        // 2) Sus afirmaciones.
        val ent = Fichas.texto("https://www.wikidata.org/w/api.php?action=wbgetentities&props=claims&format=json&ids=$q") ?: return null
        val claims = runCatching { JSONObject(ent).getJSONObject("entities").getJSONObject(q).getJSONObject("claims") }.getOrNull() ?: return null
        fun ids(p: String): List<String> = claims.optJSONArray(p)?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.optJSONObject("value")?.optString("id")?.takeIf { it.startsWith("Q") }
            }.distinct()
        } ?: emptyList()
        fun fecha(p: String): String = claims.optJSONArray(p)?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.optJSONObject("value")?.optString("time")
                    ?.let { Regex("""[+-](\d{4})""").find(it)?.groupValues?.get(1) }
            }.minOrNull()
        } ?: ""
        val campos = mapOf(
            "P178" to ids("P178"), "P123" to ids("P123"), "P136" to ids("P136"), "P404" to ids("P404"), "P179" to ids("P179"),
            "P908" to ids("P908"), "P852" to ids("P852"), "P57" to ids("P57"), "P86" to ids("P86"), "P408" to ids("P408"),
        )
        // 3) Los nombres de todo en una o dos consultas (de a 50).
        val todos = campos.values.flatten().distinct()
        val nombres = HashMap<String, String>()
        val idiomas = listOf(idioma, "en", "es").distinct().joinToString("|")
        todos.chunked(50).forEach { lote ->
            val t = Fichas.texto("https://www.wikidata.org/w/api.php?action=wbgetentities&props=labels&format=json&languages=$idiomas&ids=" + lote.joinToString("|")) ?: return@forEach
            val ents = runCatching { JSONObject(t).getJSONObject("entities") }.getOrNull() ?: return@forEach
            lote.forEach { id ->
                val labels = ents.optJSONObject(id)?.optJSONObject("labels") ?: return@forEach
                val txt = listOf(idioma, "en", "es").firstNotNullOfOrNull { labels.optJSONObject(it)?.optString("value")?.takeIf { s -> s.isNotBlank() } }
                if (txt != null) nombres[id] = txt
            }
        }
        fun n(p: String, max: Int = 3) = campos.getValue(p).mapNotNull { nombres[it] }.take(max)
        val o = OrigenJuego(
            desarrollo = n("P178"), distribucion = n("P123"), lanzamiento = fecha("P577"),
            generos = n("P136").map { it.replaceFirstChar { c -> c.uppercase() } }, modos = n("P404").map { it.replaceFirstChar { c -> c.uppercase() } },
            saga = n("P179", 1), clasificacion = n("P908", 1) + n("P852", 1), direccion = n("P57", 2), musica = n("P86", 2), motor = n("P408", 1),
            plataformas = claims.optJSONArray("P400")?.length() ?: 0, wikidata = q,
        )
        runCatching { archivo(ctx, enlace, idioma).writeText(escribir(o).toString()) }
        return o
    }

    private fun arr(l: List<String>) = JSONArray().apply { l.forEach { put(it) } }
    private fun lista(o: JSONObject, k: String) = o.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()

    private fun escribir(o: OrigenJuego) = JSONObject()
        .put("desarrollo", arr(o.desarrollo)).put("distribucion", arr(o.distribucion)).put("lanzamiento", o.lanzamiento)
        .put("generos", arr(o.generos)).put("modos", arr(o.modos)).put("saga", arr(o.saga)).put("clasificacion", arr(o.clasificacion))
        .put("direccion", arr(o.direccion)).put("musica", arr(o.musica)).put("motor", arr(o.motor)).put("plataformas", o.plataformas)
        .put("wikidata", o.wikidata)

    private fun leer(j: JSONObject) = OrigenJuego(
        desarrollo = lista(j, "desarrollo"), distribucion = lista(j, "distribucion"), lanzamiento = j.optString("lanzamiento"),
        generos = lista(j, "generos"), modos = lista(j, "modos"), saga = lista(j, "saga"), clasificacion = lista(j, "clasificacion"),
        direccion = lista(j, "direccion"), musica = lista(j, "musica"), motor = lista(j, "motor"), plataformas = j.optInt("plataformas"),
        wikidata = j.optString("wikidata"),
    )
}
