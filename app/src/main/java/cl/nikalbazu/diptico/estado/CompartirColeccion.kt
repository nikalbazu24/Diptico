package cl.nikalbazu.diptico.estado

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * «Compartir tu colección» (2.1): una página bonita (un solo archivo .html, se abre en cualquier teléfono o PC) con
 * tus consolas, tus juegos, las horas y tus favoritos. Queda en Descargas › Díptico y se comparte por WhatsApp,
 * correo o lo que quieras. No lleva rutas ni datos de tus carpetas: solo nombres y números.
 */
object CompartirColeccion {
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun horas(seg: Long): String = when {
        seg <= 0L -> ""
        seg < 3600L -> "${seg / 60} min"
        else -> "${seg / 3600} h"
    }

    /** La página entera. Pura (sin Android), para poder probarla. */
    fun html(juegos: List<Juego>, datos: Map<String, cl.nikalbazu.diptico.data.DatosJuego>, fecha: String): String {
        val visibles = juegos.filter { datos[it.clave]?.oculto != true }
        val porConsola = visibles.groupBy { it.consolaId }.entries
            .sortedByDescending { (_, l) -> l.size }
        val totalSeg = visibles.sumOf { datos[it.clave]?.tiempo ?: 0L }
        val favoritos = visibles.count { datos[it.clave]?.favorito == true }
        val top = visibles.filter { (datos[it.clave]?.tiempo ?: 0L) > 0L }.sortedByDescending { datos[it.clave]?.tiempo ?: 0L }.take(5)
        return buildString {
            append("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
            append("<title>Mi colección · ${Idioma.nombreApp}</title><style>")
            append("body{margin:0;font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;background:#0d0b16;color:#f2f0fa}")
            append("header{padding:32px 20px 20px;background:linear-gradient(135deg,#6b4eff,#ff7a59)}h1{margin:0;font-size:28px}")
            append(".sub{opacity:.85;margin-top:6px}.cifras{display:flex;gap:12px;flex-wrap:wrap;margin-top:18px}")
            append(".cifra{background:rgba(0,0,0,.22);border-radius:14px;padding:10px 14px}.cifra b{display:block;font-size:22px}")
            append("main{padding:16px 20px 40px;max-width:900px;margin:auto}h2{font-size:18px;margin:26px 0 10px;display:flex;align-items:center;gap:8px}")
            append(".punto{width:12px;height:12px;border-radius:50%;display:inline-block}.n{opacity:.6;font-weight:400;font-size:14px}")
            append("ul{list-style:none;padding:0;margin:0;display:grid;grid-template-columns:repeat(auto-fill,minmax(230px,1fr));gap:8px}")
            append("li{background:#1a1726;border-radius:12px;padding:10px 12px;display:flex;justify-content:space-between;gap:8px}")
            append("li span:last-child{opacity:.6;white-space:nowrap}.fav{color:#ffd166}footer{text-align:center;opacity:.5;padding:20px;font-size:13px}")
            append("</style></head><body><header><h1>Mi colección</h1><div class=\"sub\">Hecha con ${Idioma.nombreApp} · ").append(esc(fecha)).append("</div><div class=\"cifras\">")
            append("<div class=\"cifra\"><b>").append(visibles.size).append("</b>juegos</div>")
            append("<div class=\"cifra\"><b>").append(porConsola.size).append("</b>consolas</div>")
            if (totalSeg > 0) append("<div class=\"cifra\"><b>").append(horas(totalSeg)).append("</b>jugadas</div>")
            if (favoritos > 0) append("<div class=\"cifra\"><b>").append(favoritos).append("</b>favoritos</div>")
            append("</div></header><main>")
            if (top.isNotEmpty()) {
                append("<h2>Los más jugados</h2><ul>")
                for (j in top) append("<li><span>").append(esc(datos[j.clave]?.titulo ?: j.titulo)).append("</span><span>").append(horas(datos[j.clave]?.tiempo ?: 0L)).append("</span></li>")
                append("</ul>")
            }
            for ((id, l) in porConsola) {
                val c = try { Consolas.porId(id) } catch (_: Exception) { null }
                val color = c?.let { String.format("#%06X", it.color.toArgb() and 0xFFFFFF) } ?: "#6b4eff"
                append("<h2><span class=\"punto\" style=\"background:").append(color).append("\"></span>").append(esc(c?.bonito ?: id))
                append(" <span class=\"n\">").append(l.size).append("</span></h2><ul>")
                for (j in l.sortedBy { (datos[it.clave]?.titulo ?: it.titulo).lowercase() }) {
                    val d = datos[j.clave]
                    append("<li><span>")
                    if (d?.favorito == true) append("<span class=\"fav\">★</span> ")
                    append(esc(d?.titulo ?: j.titulo)).append("</span><span>").append(horas(d?.tiempo ?: 0L)).append("</span></li>")
                }
                append("</ul>")
            }
            append("</main><footer>${Idioma.nombreApp} · frontend para consolas Android</footer></body></html>")
        }
    }

    /** Guarda la página en Descargas › Díptico (sin pedir permisos, Android 10+) y devuelve su dirección. */
    fun guardar(ctx: Context, html: String): Uri? {
        val r = ctx.contentResolver
        val valores = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, "mi-coleccion-diptico.html")
            put(MediaStore.Downloads.MIME_TYPE, "text/html")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + Idioma.nombreApp)
        }
        val uri = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores) ?: return null
        r.openOutputStream(uri)?.use { it.write(html.toByteArray()) } ?: return null
        return uri
    }
}

fun Diptico.compartirColeccion() {
    val e = estado.value
    if (e.juegos.isEmpty()) { avisar("Primero agrega juegos a tu colección"); return }
    scope.launch {
        val fecha = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.forLanguageTag(Idioma.actual)).format(java.util.Date())
        val uri = withContext(Dispatchers.IO) {
            try { CompartirColeccion.guardar(app, CompartirColeccion.html(e.juegos, e.datos, fecha)) } catch (ex: Exception) { Fallas.anotar(ex); null }
        }
        if (uri == null) { avisar("No pude armar la página de tu colección"); return@launch }
        avisar("Tu colección quedó en Descargas › ${Idioma.nombreApp}")
        try {
            val enviar = Intent(Intent.ACTION_SEND).setType("text/html").putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            app.startActivity(Intent.createChooser(enviar, "Compartir tu colección").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (ex: Exception) { Fallas.anotar(ex) }
    }
}
