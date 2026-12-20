package cl.nikalbazu.diptico.estado

import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Un tema de colores. Los colores van como números (0xFFRRGGBB) para no depender de la interfaz.
 * [base]: "auto" (sigue claro/oscuro), "oscuro", "claro" u "oled" (negro puro).
 * [decor]: decoración animada encima de la pantalla.
 */
data class Tema(
    val id: String,
    val nombre: String,
    val acento: Long,
    val acento2: Long,
    val acento3: Long,
    val base: String = "auto",
    val decor: String = "nada",
    val mensaje: String = "",
    val propio: Boolean = false,
    /** Color del fondo y de las letras (0 = el automático, según el color principal). */
    val fondo: Long = 0L,
    val tinta: Long = 0L,
    /** Estilo completo: "pixel" usa letra de píxeles; forma "pixel" hace las esquinas escalonadas; sonidos "bloques". */
    val fuente: String = "",
    val forma: String = "",
    val sonidos: String = "",
    val musica: String = "",
    val descripcion: String = "",
    val trama: String = "",
    val acabado: String = "",
    val pistaBase: String = "",
    val tonoSonidos: Int = 0,
    val intensidadDecoracion: Int = 2,
) {
    fun json(): JSONObject = JSONObject()
        .put("id", id).put("nombre", nombre).put("acento", acento).put("acento2", acento2).put("acento3", acento3)
        .put("base", base).put("decor", decor).put("mensaje", mensaje).put("propio", propio)
        .put("fondo", fondo).put("tinta", tinta).put("fuente", fuente).put("forma", forma).put("sonidos", sonidos).put("musica", musica).put("descripcion", descripcion)
        .put("trama", trama).put("acabado", acabado).put("pistaBase", pistaBase).put("tonoSonidos", tonoSonidos)
        .put("intensidadDecoracion", intensidadDecoracion)

    companion object {
        fun deJson(o: JSONObject) = Tema(
            o.getString("id"), o.getString("nombre"), o.getLong("acento"), o.getLong("acento2"), o.getLong("acento3"),
            o.optString("base", "auto"), o.optString("decor", "nada"), o.optString("mensaje", ""), o.optBoolean("propio", true),
            o.optLong("fondo", 0L), o.optLong("tinta", 0L),
            o.optString("fuente", ""), o.optString("forma", ""), o.optString("sonidos", ""), o.optString("musica", ""),
            o.optString("descripcion"), o.optString("trama"), o.optString("acabado"), o.optString("pistaBase"),
            o.optInt("tonoSonidos").coerceIn(-6, 6),
            o.optInt("intensidadDecoracion", 2).coerceIn(1, 3),
        )
    }
}

/** Una celebración del mundo, con su tema y las fechas en que se activa. */
data class Fiesta(val id: String, val nombre: String, val donde: String, val tema: Tema, val paises: Set<String> = emptySet())

object Temas {
    val FUENTES = setOf("", "pixel", "sans", "serif", "mono", "redonda", "suave", "mano", "arcade", "fina")
    val FORMAS = setOf("", "pixel", "cristal", "recta", "bisel", "capsula", "recorte", "burbuja", "neon", "estelar")
    val TRAMAS = setOf("cielo", "ondas", "puntos", "barrido", "diagonal", "lcd", "reticula", "papel", "rombos",
        "carton", "mar", "marquesina", "constelacion")
    val ACABADOS = setOf("liso", "degradado", "brillo", "vidrio")
    val DECORACIONES = listOf("nada", "nieve", "hojas", "murcielagos", "petalos", "confeti", "corazones",
        "estrellas", "faroles", "burbujas", "fuegos", "bloques", "muerdago", "campanas", "chupallas", "volantines",
        "monedas", "esferas", "reliquias", "orbitas", "destellos", "anillos", "cintas", "acuario", "marquesina", "constelacion",
        "nieve_viva", "lava_viva", "bosque_vivo", "luna_viva", "marea_viva", "sakura_viva", "lcd_viva", "cielo_vivo", "fogata")

    /** Decoraciones «vivas»: cambian con algo real del equipo o del día (batería, calor, hora, luna, racha, si estás quieto). */
    val DECORACIONES_VIVAS = setOf("nieve_viva", "lava_viva", "bosque_vivo", "luna_viva", "marea_viva", "sakura_viva", "lcd_viva", "cielo_vivo", "fogata")

    data class AdornosFestivos(val titulo: String, val temaId: String, val opciones: List<String>)

    val adornosFestivos = listOf(
        AdornosFestivos("Navidad", "fiesta_navidad", listOf("muerdago", "campanas", "nieve", "nada")),
        AdornosFestivos("Fiestas Patrias", "fiesta_fiestaspatrias", listOf("chupallas", "volantines", "confeti", "nada")),
    )
    fun intensidadNombre(nivel: Int) = when (nivel) {
        1 -> "Baja"
        3 -> "Alta"
        else -> "Media"
    }
    fun decoracionesPara(tema: Tema): List<String> {
        adornosFestivos.firstOrNull { it.temaId == tema.id }?.let { return it.opciones }
        if (tema.id == "mio") return DECORACIONES
        val alternativas = when (tema.decor) {
            "monedas" -> listOf("bloques", "confeti")
            "esferas" -> listOf("hojas", "destellos")
            "reliquias" -> listOf("hojas", "faroles")
            "orbitas" -> listOf("estrellas", "destellos")
            "destellos" -> listOf("estrellas", "burbujas")
            "anillos" -> listOf("destellos", "fuegos")
            "chupallas" -> listOf("volantines", "confeti")
            "hojas", "petalos" -> listOf("hojas", "petalos", "destellos")
            "estrellas", "nieve" -> listOf("estrellas", "destellos")
            "burbujas" -> listOf("destellos", "estrellas")
            "cintas" -> listOf("confeti", "hojas")
            "acuario" -> listOf("burbujas", "destellos")
            "marquesina" -> listOf("monedas", "destellos")
            "constelacion" -> listOf("estrellas", "destellos")
            "nieve_viva" -> listOf("nieve", "estrellas")
            "lava_viva", "fogata" -> listOf("fuegos", "destellos")
            "bosque_vivo" -> listOf("hojas", "destellos")
            "luna_viva", "cielo_vivo" -> listOf("estrellas", "destellos")
            "marea_viva" -> listOf("burbujas", "destellos")
            "sakura_viva" -> listOf("petalos", "destellos")
            "lcd_viva" -> listOf("bloques", "destellos")
            "fuegos", "confeti" -> listOf("confeti", "fuegos")
            "murcielagos" -> listOf("faroles", "estrellas")
            "bloques" -> listOf("monedas", "destellos")
            "faroles", "corazones" -> listOf("destellos", "petalos")
            else -> listOf("destellos")
        }
        return (listOf(tema.decor) + alternativas + "nada").distinct()
    }
    fun nombreDecor(d: String) = when (d) {
        "nieve" -> "Nieve"; "hojas" -> "Hojas"; "murcielagos" -> "Murciélagos"; "petalos" -> "Pétalos"
        "confeti" -> "Confeti"; "corazones" -> "Corazones"; "estrellas" -> "Estrellas"; "faroles" -> "Faroles"
        "burbujas" -> "Burbujas"; "fuegos" -> "Fuegos artificiales"; "bloques" -> "Bloques que caen"
        "muerdago" -> "Muérdago"; "campanas" -> "Campanas"; "chupallas" -> "Chupallas"; "volantines" -> "Volantines"
        "monedas" -> "Monedas"; "esferas" -> "Esferas"; "reliquias" -> "Reliquias"
        "orbitas" -> "Órbitas"; "destellos" -> "Destellos"; "anillos" -> "Anillos"
        "cintas" -> "Cintas y sellos"; "acuario" -> "Burbujas y luz de mar"; "marquesina" -> "Luces de marquesina"
        "constelacion" -> "Constelaciones"
        "nieve_viva" -> "Nieve que se junta"; "lava_viva" -> "Lava según el calor"; "bosque_vivo" -> "Bosque según la hora"
        "luna_viva" -> "La luna de hoy"; "marea_viva" -> "Marea según la batería"; "sakura_viva" -> "Pétalos que se juntan"
        "lcd_viva" -> "Pantalla según la batería"; "cielo_vivo" -> "Cielo según la hora"; "fogata" -> "Fogata según tu racha"
        else -> "Sin decoración"
    }

    /** Colores para armar temas propios. */
    val MUESTRAS = listOf(
        0xFF6B4EFF, 0xFFFF7A59, 0xFFFFC93C, 0xFF3BA8FF, 0xFFFF5D8F, 0xFF2EC4A6, 0xFFE63946, 0xFF8BC34A,
        0xFF00E5FF, 0xFFFF2E97, 0xFFB388FF, 0xFFF97316, 0xFF14B8A6, 0xFFFACC15, 0xFF94A3B8, 0xFFFFFFFF,
    )

    /**
     * Colección viva (16 nov 2026): el catálogo se rehízo entero para el diseño nuevo. Cada tema trae su fondo, sus letras, su forma,
     * su decoración (que va DETRÁS del contenido) y sus sonidos. Los de antes se quitaron; quedan las fechas especiales.
     */
    // Identidad 3.1: las ocho paletas son adicionales; los IDs y datos de todos los temas anteriores se conservan.
    const val PRINCIPAL = "esmeralda"
    const val CLARO = "marfil"
    data class Identidad(val tema: Tema, val fondo2: Long, val superficie: Long, val linea: Long = 0L)
    val identidades = listOf(
        Identidad(Tema("esmeralda", "Esmeralda", 0xFF69E6ABL, 0xFFF5C879L, 0xFFB7F5D5L, "oscuro", fondo = 0xFF101916L, tinta = 0xFFEAF5ECL, acabado = "liso",
            descripcion = "Identidad principal de Díptico: verde bosque, menta y detalles dorados."), 0xFF1B2C25L, 0xFF283F34L),
        Identidad(Tema("marfil", "Marfil vintage", 0xFF2D6353L, 0xFF964631L, 0xFF654D30L, "claro", fondo = 0xFFF5EFE3L, tinta = 0xFF282C27L, acabado = "liso",
            descripcion = "Identidad clara de Díptico: crema, verde profundo y terracota."), 0xFFE5DCCBL, 0xFFEDE5D6L, 0xFFC4B8A2L),
        Identidad(Tema("fuego_retro", "Fuego retro", 0xFFF28C62L, 0xFFF7E4C5L, 0xFFFFC28FL, "oscuro", fondo = 0xFF191513L, tinta = 0xFFF7E4C5L, acabado = "liso",
            descripcion = "Carbón cálido, terracota y crema."), 0xFF302521L, 0xFF49342BL),
        Identidad(Tema("obsidiana", "Obsidiana", 0xFFD9EF70L, 0xFFD3D6DBL, 0xFFEFF8ABL, "oscuro", fondo = 0xFF101011L, tinta = 0xFFF3F3F1L, acabado = "liso",
            descripcion = "Grafito y verde lima, con contraste nítido."), 0xFF212123L, 0xFF353539L),
        Identidad(Tema("sakura_nocturna", "Sakura nocturna", 0xFFF1A9B8L, 0xFFFFF0E8L, 0xFFF7D5DFL, "oscuro", fondo = 0xFF1B161AL, tinta = 0xFFFFF0E8L, acabado = "liso",
            descripcion = "Carbón cálido y rosa cerezo."), 0xFF30262DL, 0xFF50404AL),
        Identidad(Tema("ambar", "Ámbar", 0xFFFFCC66L, 0xFFFFF3D6L, 0xFFFFE2A0L, "oscuro", fondo = 0xFF151410L, tinta = 0xFFFFF3D6L, acabado = "liso",
            descripcion = "Negro cálido, dorado y crema, con espíritu arcade."), 0xFF28241CL, 0xFF443A28L),
        Identidad(Tema("bosque_antiguo", "Bosque antiguo", 0xFFD5DFAEL, 0xFFF2D6AEL, 0xFFE2EBC3L, "oscuro", fondo = 0xFF1B2117L, tinta = 0xFFF0F2DFL, acabado = "liso",
            descripcion = "Oliva, musgo y arena, para el pixel art."), 0xFF303B26L, 0xFF526143L),
        Identidad(Tema("eclipse_carmesi", "Eclipse carmesí", 0xFFFF8387L, 0xFFF5EEEEL, 0xFFFFD1C7L, "oscuro", fondo = 0xFF161416L, tinta = 0xFFF5EEEEL, acabado = "liso",
            descripcion = "Carbón, coral y marfil."), 0xFF2B2327L, 0xFF492B32L),
    )
    fun identidad(id: String): Identidad? = identidades.firstOrNull { it.tema.id == id }
    fun predeterminado(oscuro: Boolean = true) = if (oscuro) PRINCIPAL else CLARO
    fun esPrincipal(id: String) = id == PRINCIPAL || id == CLARO
    /** Una sola vez, la identidad vieja por defecto se renueva; los demás IDs y las elecciones posteriores se respetan. */
    fun recuperarIdentidad(guardado: String, oscuro: Boolean, migrado: Boolean): String =
        if (guardado.isBlank() || (!migrado && guardado == "diptico")) predeterminado(oscuro) else guardado

    val incluidos = identidades.map { it.tema } + listOf(
        Tema("diptico", "Colección", 0xFF6B8CFF, 0xFFFF9B54, 0xFFFFD36B, "oscuro", fondo = 0xFF07080F, tinta = 0xFFF4F3FA, acabado = "vidrio",
            descripcion = "El de Colección viva: negro azulado, vidrio oscuro y el arte de tus juegos como protagonista."),
        Tema("aurora", "Aurora", 0xFF5EEAD4, 0xFFA78BFA, 0xFF7DD3FC, "oscuro", "cielo_vivo", fondo = 0xFF061418, tinta = 0xFFEAFBF8,
            fuente = "redonda", forma = "capsula", sonidos = "constelacion", trama = "cielo", acabado = "vidrio",
            descripcion = "Luces del sur que se mueven despacio detrás de todo, verde agua y lila. Tranquilo para jugar de noche."),
        Tema("cartucho", "Cartucho", 0xFFE04848, 0xFF3B6BFF, 0xFFFFD23E, "oscuro", fondo = 0xFF14141C, tinta = 0xFFF5F5FA,
            fuente = "sans", forma = "bisel", sonidos = "retro", trama = "diagonal", acabado = "brillo",
            descripcion = "Plástico gris oscuro, bordes biselados y los colores de los botones de siempre. Suena a consola de los 90."),
        Tema("papel", "Papel", 0xFF3D5A80, 0xFFE07A5F, 0xFFF2CC8F, "claro", fondo = 0xFFF4EFE4, tinta = 0xFF2A2433,
            forma = "recta", trama = "papel", acabado = "liso",
            descripcion = "Para leer a plena luz: hoja crema, letra oscura y tarjetas blancas, como una libreta de juegos."),
        Tema("oled", "Negro puro", 0xFF8C9BFF, 0xFFFF7A59, 0xFFFFC93C, "oled", fondo = 0xFF000000, tinta = 0xFFFFFFFF, acabado = "liso",
            descripcion = "Negro de verdad para pantallas OLED: gasta menos batería y deja que brille solo el arte."),
        Tema("recortes", "Recortes", 0xFFC94A22, 0xFF2F6F8F, 0xFFE8B23A, "claro", "cintas",
            fondo = 0xFFD9BF95, tinta = 0xFF2A2016, fuente = "mano", forma = "recorte", sonidos = "recortes", trama = "carton", acabado = "liso",
            descripcion = "Cartón, cinta adhesiva y etiquetas: todo parece recortado a mano y suena a papel."),
        Tema("acuario", "Acuario de DIPPO", 0xFFFF9B54, 0xFF35C6D8, 0xFFFFD6A0, "oscuro", "acuario",
            fondo = 0xFF073245, tinta = 0xFFE9FBFF, fuente = "redonda", forma = "burbuja", sonidos = "acuario", trama = "mar", acabado = "vidrio",
            descripcion = "El mar de DIPPO: luz que baja desde arriba, burbujas detrás de tus juegos y tarjetas como gotas."),
        Tema("salon", "Salón Recreativo", 0xFF2BE9FF, 0xFFFF3EA5, 0xFFFFD23E, "oscuro", "marquesina",
            fondo = 0xFF120A24, tinta = 0xFFFDF6FF, fuente = "arcade", forma = "neon", sonidos = "salon", trama = "marquesina", acabado = "liso",
            descripcion = "Una máquina de salón: luces que corren, bordes de neón y sonidos de ficha."),
        Tema("constelacion", "Constelación", 0xFFFFD36B, 0xFF8FA2FF, 0xFFF4E6B0, "oscuro", "constelacion",
            fondo = 0xFF0C1030, tinta = 0xFFEEF0FF, fuente = "fina", forma = "estelar", sonidos = "constelacion", trama = "constelacion", acabado = "liso",
            descripcion = "Cielo de noche: estrellas que se unen con líneas de luz detrás de todo, letra fina y campanitas."),
        Tema("r_nieve", "Nieve", 0xFF38A3D8, 0xFF7DD3FC, 0xFFE0F2FE, "claro", "nieve_viva",
            pistaBase = "nieve", fondo = 0xFFE4F2FA, tinta = 0xFF0E2A3D, fuente = "redonda", forma = "cristal", sonidos = "constelacion", trama = "cielo", acabado = "vidrio",
            descripcion = "Cae nieve y se junta en los bordes mientras no tocas nada; al moverte se sacude."),
        Tema("r_lava", "Lava", 0xFFFF5A1F, 0xFFFFB347, 0xFFFFD36B, "oscuro", "lava_viva",
            pistaBase = "neon", fondo = 0xFF1A0705, tinta = 0xFFFFF3EA, fuente = "sans", forma = "bisel", trama = "ondas", acabado = "brillo",
            descripcion = "Sigue la temperatura real de tu consola: fresca son brasas tranquilas; caliente, la lava sube y brilla."),
        Tema("r_bosque", "Bosque", 0xFF9BE15D, 0xFFFFB020, 0xFF2EC4A6, "oscuro", "bosque_vivo",
            pistaBase = "bosque", fondo = 0xFF0E2A1F, tinta = 0xFFEFFBE6, fuente = "suave", forma = "capsula", sonidos = "bloques", trama = "puntos", acabado = "degradado",
            descripcion = "Cambia con la hora de verdad: hojas de día, naranjo al atardecer y luciérnagas de noche."),
        Tema("r_medianoche", "Luna", 0xFFB7A6FF, 0xFF3B82F6, 0xFF22D3EE, "oscuro", "luna_viva",
            pistaBase = "medianoche", fondo = 0xFF0B0A24, tinta = 0xFFEEEAFF, fuente = "fina", forma = "estelar", sonidos = "constelacion", trama = "cielo", acabado = "liso",
            descripcion = "La luna muestra la fase real de esta noche y cada tanto cruza una estrella fugaz."),
        Tema("r_oceano", "Marea", 0xFF38BDF8, 0xFF14B8A6, 0xFFA5F3FC, "oscuro", "marea_viva",
            pistaBase = "oceano", fondo = 0xFF0B3550, tinta = 0xFFEAFAFF, fuente = "redonda", forma = "burbuja", sonidos = "acuario", trama = "mar", acabado = "vidrio",
            descripcion = "La marea es tu batería: llena es marea alta, casi vacía aparece la arena."),
        Tema("r_sakura", "Sakura", 0xFFE0568A, 0xFFB388FF, 0xFFFFD6E0, "claro", "sakura_viva",
            pistaBase = "sakura", fondo = 0xFFFFF1F5, tinta = 0xFF3A1A26, fuente = "suave", forma = "capsula", sonidos = "burbuja", trama = "puntos", acabado = "degradado",
            descripcion = "Caen pétalos que se juntan abajo si te quedas quieto; al moverte, el viento los barre."),
        Tema("r_portatil", "Portátil", 0xFF8BAC0F, 0xFF306230, 0xFF9BBC0F, "gb", "lcd_viva",
            pistaBase = "portatil", fuente = "pixel", forma = "pixel", sonidos = "retro", trama = "lcd", acabado = "liso",
            descripcion = "La pantalla verde de las portátiles de antes, con su rejilla de puntos."),
        Tema("r_fogata", "Fogata", 0xFFFF6A1F, 0xFFFFB020, 0xFFFFE08A, "oscuro", "fogata",
            pistaBase = "bosque", fondo = 0xFF140C08, tinta = 0xFFFFF1E0, fuente = "mano", forma = "bisel", sonidos = "recortes", trama = "diagonal", acabado = "brillo",
            descripcion = "Una fogata al pie de la pantalla que crece con tu racha de días jugando."),
    )

    /** Ids de los temas de antes → el tema nuevo más parecido (para quien tenía uno elegido). */
    val MIGRAR = mapOf(
        "diptico_vidrio" to "diptico", "bloques" to "cartucho", "medianoche" to "r_medianoche", "atardecer" to "aurora", "sakura" to "r_sakura",
        "arcade" to "salon", "oceano" to "r_oceano", "bosque" to "r_bosque", "lava" to "r_lava", "portatil" to "r_portatil", "chile" to "cartucho",
        "cyber" to "salon", "menta" to "aurora", "lavanda" to "r_sakura", "dorado" to "constelacion", "hielo" to "r_nieve", "fuego" to "r_fogata",
        "monocromo" to "oled", "cereza" to "r_sakura", "desierto" to "r_fogata", "patagonia" to "r_nieve", "retro80" to "salon", "r_atardecer" to "aurora",
    )

    /**
     * Temas nuevos de la tienda: cada uno cambia el fondo, la forma de las tarjetas, cómo se marca lo elegido,
     * la letra de los títulos, la decoración y los sonidos. Diseños propios de Díptico.
     */
    val nuevos: List<Tema> = emptyList()

    /**
     * Temas remasterizados: los clásicos de siempre rehechos completos, cada uno con algo especial que sigue al equipo
     * o al día de verdad. El original queda en la pestaña «Clásicos».
     */
    val remasterizados: List<Tema> = emptyList()

    /** Los originales que tienen versión remasterizada (pestaña «Clásicos»). */
    val clasicos: List<Tema> = emptyList()

    /** El catálogo de la tienda (todos los temas de Colección viva). */
    val iniciales: List<Tema> get() = incluidos

    // ---------- Celebraciones del mundo ----------

    private fun f(id: String, nombre: String, donde: String, a: Long, b: Long, c: Long, decor: String, mensaje: String, base: String = "auto", paises: Set<String> = emptySet()) =
        Fiesta(id, nombre, donde, Tema("fiesta_$id", nombre, a, b, c, base, decor, mensaje), paises)

    // OJO: va antes de [fiestas], que lo usa al armarse (un objeto se inicializa en orden).
    /**
     * Cada fiesta es un tema completo, no solo colores: su trama de fondo, su acabado y la forma de sus botones.
     * (trama, acabado, forma, fondo). Las que no están aquí quedan con el estilo base.
     */
    private val ESTILO_FIESTA: Map<String, List<Any>> = mapOf(
        "anionuevo" to listOf("cielo", "brillo", "capsula", 0xFF0B1026L),
        "navidad" to listOf("rombos", "brillo", "capsula", 0xFF16130F),
        "fiestaspatrias" to listOf("diagonal", "degradado", "bisel", 0L),
        "halloween" to listOf("cielo", "degradado", "bisel", 0xFF140B1F),
        "muertos" to listOf("puntos", "brillo", "capsula", 0xFF1A0E1E),
        "lunar" to listOf("rombos", "brillo", "bisel", 0xFF1E0A0C),
        "diwali" to listOf("puntos", "brillo", "capsula", 0xFF1C1206),
        "janucá" to listOf("cielo", "vidrio", "capsula", 0xFF0B1226),
        "sanvalentin" to listOf("puntos", "degradado", "capsula", 0L),
        "carnaval" to listOf("diagonal", "brillo", "capsula", 0L),
        "holi" to listOf("barrido", "brillo", "capsula", 0L),
        "hanami" to listOf("ondas", "degradado", "capsula", 0L),
        "pascua" to listOf("puntos", "degradado", "capsula", 0L),
        "songkran" to listOf("ondas", "vidrio", "capsula", 0L),
        "tierra" to listOf("ondas", "degradado", "recta", 0L),
        "orgullo" to listOf("barrido", "brillo", "capsula", 0L),
        "andino" to listOf("rombos", "degradado", "bisel", 0xFF120F1C),
        "gamer" to listOf("reticula", "brillo", "pixel", 0xFF07101A),
        "friki" to listOf("lcd", "brillo", "pixel", 0xFF0D0A1F),
        "glorias" to listOf("ondas", "degradado", "recta", 0xFF07132B),
        "patrimonio" to listOf("papel", "liso", "recta", 0L),
        "libro" to listOf("papel", "liso", "recta", 0L),
        "profesor" to listOf("papel", "degradado", "recta", 0L),
        "tirana" to listOf("diagonal", "brillo", "bisel", 0xFF1C0A16),
        "musica" to listOf("ondas", "brillo", "capsula", 0xFF120E22),
        "oktoberfest" to listOf("rombos", "degradado", "bisel", 0L),
        "gracias" to listOf("papel", "degradado", "recta", 0L),
    )

    private fun conEstiloDeFiesta(fi: Fiesta): Fiesta {
        val est = ESTILO_FIESTA[fi.id] ?: return fi
        return fi.copy(tema = fi.tema.copy(trama = est[0] as String, acabado = est[1] as String, forma = est[2] as String, fondo = est[3] as Long))
    }

    val fiestas = listOf(
        f("anionuevo", "Año Nuevo", "Todo el mundo", 0xFFFFC93C, 0xFFFF5D8F, 0xFF3BA8FF, "fuegos", "¡Feliz año nuevo!", "oscuro"),
        f("reyes", "Día de Reyes", "España y Latinoamérica", 0xFFFFC93C, 0xFF8E6CF0, 0xFFFF7A59, "estrellas", "¡Feliz Día de Reyes!"),
        f("lunar", "Año Nuevo Lunar", "China, Corea, Vietnam y más", 0xFFE63946, 0xFFFFC93C, 0xFFFF7A59, "faroles", "¡Feliz Año Nuevo Lunar!", "oscuro"),
        f("sanvalentin", "San Valentín", "Todo el mundo", 0xFFFF5D8F, 0xFFE63946, 0xFFFFD6E0, "corazones", "¡Feliz día del amor y la amistad!"),
        f("carnaval", "Carnaval", "Brasil, Bolivia y el mundo", 0xFF2EC4A6, 0xFFFFC93C, 0xFF8E6CF0, "confeti", "¡Feliz Carnaval!"),
        f("holi", "Holi", "India y Nepal", 0xFFFF2E97, 0xFFFFE600, 0xFF00E5FF, "confeti", "¡Feliz Holi, fiesta de los colores!"),
        f("mujer", "Día de la Mujer", "Todo el mundo", 0xFF8E6CF0, 0xFFFF5D8F, 0xFFFFC93C, "petalos", "Día Internacional de la Mujer"),
        f("sanpatricio", "San Patricio", "Irlanda y el mundo", 0xFF16A34A, 0xFFFFC93C, 0xFF8BC34A, "hojas", "¡Feliz San Patricio!"),
        f("eid", "Eid al-Fitr", "Países musulmanes", 0xFF14B8A6, 0xFFFFC93C, 0xFF3BA8FF, "faroles", "¡Eid Mubarak!", "oscuro"),
        f("hanami", "Hanami", "Japón", 0xFFFF8FB1, 0xFFB388FF, 0xFFFFD6E0, "petalos", "Temporada de flores de cerezo"),
        f("pascua", "Pascua", "Todo el mundo", 0xFFB388FF, 0xFF8BC34A, 0xFFFFD6E0, "petalos", "¡Felices Pascuas!"),
        f("songkran", "Songkran", "Tailandia", 0xFF0EA5E9, 0xFF22D3EE, 0xFFFFC93C, "burbujas", "¡Feliz Songkran!"),
        f("tierra", "Día de la Tierra", "Todo el mundo", 0xFF2EC4A6, 0xFF3BA8FF, 0xFF8BC34A, "hojas", "Día de la Tierra"),
        f("orgullo", "Mes del Orgullo", "Todo el mundo", 0xFFFF2E97, 0xFF3BA8FF, 0xFFFFE600, "confeti", "Mes del Orgullo"),
        f("andino", "We Tripantu e Inti Raymi", "Chile, Perú y Bolivia", 0xFFFFB020, 0xFFE63946, 0xFF3BA8FF, "estrellas", "¡Feliz año nuevo de los pueblos originarios!", "oscuro"),
        f("gamer", "Día del Gamer", "Latinoamérica", 0xFF00E5FF, 0xFFFF2E97, 0xFFFFE600, "estrellas", "¡Feliz Día del Gamer!", "oscuro"),
        f("fiestaspatrias", "Fiestas Patrias", "Chile", 0xFFD52B1E, 0xFF0039A6, 0xFFFFFFFF, "chupallas", "¡Felices Fiestas Patrias!", paises = setOf("CL")),
        f("independencia", "Fiestas de Independencia", "México y Centroamérica", 0xFF006847, 0xFFCE1126, 0xFFFFFFFF, "confeti", "¡Viva la independencia!"),
        f("oktoberfest", "Oktoberfest", "Alemania", 0xFFF59E0B, 0xFF3BA8FF, 0xFFFFFFFF, "burbujas", "¡Prost!"),
        f("diwali", "Diwali", "India y el mundo", 0xFFF97316, 0xFFFFC93C, 0xFFE63946, "faroles", "¡Feliz Diwali, fiesta de las luces!", "oscuro"),
        f("halloween", "Halloween", "Todo el mundo", 0xFFFF7A1A, 0xFF7B2CBF, 0xFF8BC34A, "murcielagos", "¡Feliz Halloween!", "oscuro"),
        f("muertos", "Día de Muertos", "México y Latinoamérica", 0xFFFF9F1C, 0xFFFF5D8F, 0xFF8E6CF0, "petalos", "Día de Muertos", "oscuro"),
        f("gracias", "Acción de Gracias", "Estados Unidos y Canadá", 0xFFD97706, 0xFF92400E, 0xFFFFC93C, "hojas", "¡Feliz Día de Acción de Gracias!"),
        f("janucá", "Janucá", "Comunidades judías", 0xFF3B82F6, 0xFF94A3B8, 0xFFFFC93C, "estrellas", "¡Jag Janucá Sameaj!", "oscuro"),
        f("navidad", "Navidad", "Todo el mundo", 0xFFE63946, 0xFF2A9D8F, 0xFFFFC93C, "muerdago", "¡Feliz Navidad!", "oscuro"),
        // Calendario de Chile
        f("trabajador", "Día del Trabajador", "Chile y el mundo", 0xFFE63946, 0xFFFFC93C, 0xFF3BA8FF, "confeti", "¡Feliz Día del Trabajador!"),
        f("glorias", "Glorias Navales", "Chile", 0xFF0B3D91, 0xFFFFFFFF, 0xFFD52B1E, "burbujas", "21 de mayo · Glorias Navales", "oscuro", setOf("CL")),
        f("patrimonio", "Día del Patrimonio", "Chile", 0xFFB45309, 0xFF92400E, 0xFFFDE68A, "hojas", "¡Feliz Día del Patrimonio!", paises = setOf("CL")),
        f("sanpedro", "San Pedro y San Pablo", "Chile y Latinoamérica", 0xFF0EA5E9, 0xFF1E3A8A, 0xFFFFC93C, "burbujas", "¡Feliz San Pedro y San Pablo!"),
        f("tirana", "La Tirana", "Norte de Chile", 0xFFE11D48, 0xFFFFC93C, 0xFF7C3AED, "confeti", "¡Viva La Tirana!", "oscuro", setOf("CL")),
        f("nino", "Día del Niño", "Chile", 0xFF3BA8FF, 0xFFFFC93C, 0xFFFF5D8F, "burbujas", "¡Feliz Día del Niño!", paises = setOf("CL")),
        f("dosmundos", "Encuentro de Dos Mundos", "Chile y América", 0xFFB45309, 0xFF2EC4A6, 0xFFFFC93C, "hojas", "12 de octubre", paises = setOf("CL")),
        f("musica", "Día de la Música", "Chile y el mundo", 0xFF8E6CF0, 0xFFFF5D8F, 0xFFFFC93C, "estrellas", "¡Feliz Día de la Música!"),
        f("madre", "Día de la Madre", "Chile y Latinoamérica", 0xFFFF5D8F, 0xFFFFB4C8, 0xFFFFC93C, "petalos", "¡Feliz Día de la Mamá!", paises = setOf("CL")),
        f("padre", "Día del Padre", "Chile y Latinoamérica", 0xFF3B82F6, 0xFF14B8A6, 0xFFFFC93C, "estrellas", "¡Feliz Día del Papá!", paises = setOf("CL")),
        f("profesor", "Día del Profesor", "Chile", 0xFF2EC4A6, 0xFFFFB020, 0xFF3D5A80, "estrellas", "¡Feliz día a quienes enseñan!", paises = setOf("CL")),
        f("libro", "Día del Libro", "Todo el mundo", 0xFFB45309, 0xFF3D5A80, 0xFFF2CC8F, "hojas", "Día del Libro: ¿y si hoy lees un rato?"),
        f("friki", "Día del Orgullo Friki", "España y Latinoamérica", 0xFF7B61FF, 0xFF00E5FF, 0xFFFF2E97, "estrellas", "¡Feliz Día del Orgullo Friki!", "oscuro"),
    ).map { conEstiloDeFiesta(it) }

    /** Un tema que solo se usa ganando un logro difícil de DIPPO. */
    data class TemaExclusivo(val logro: String, val tema: Tema)

    /** Temas exclusivos: cada uno se gana con un logro difícil de DIPPO. Diseño propio, no se venden ni se importan. */
    val exclusivos = listOf(
        TemaExclusivo("racha14", Tema("x_aurora", "Aurora austral", 0xFF34D399, 0xFF8B5CF6, 0xFF22D3EE, "oscuro", "destellos",
            fondo = 0xFF06121C, trama = "cielo", acabado = "vidrio", forma = "capsula", descripcion = "Luces del sur que se mueven sobre la noche. Por jugar dos semanas seguidas.")),
        TemaExclusivo("racha30", Tema("x_eclipse", "Eclipse", 0xFFFFB020, 0xFFFF5D3A, 0xFFFDE68A, "oled", "orbitas",
            fondo = 0xFF000000, trama = "cielo", acabado = "brillo", forma = "capsula", descripcion = "Un anillo de fuego sobre negro puro. Por un mes entero sin faltar.")),
        TemaExclusivo("trescientas", Tema("x_turbo", "Turbo", 0xFFFF2E63, 0xFF08D9D6, 0xFFEAEAEA, "oscuro", "destellos",
            fondo = 0xFF0F0F1A, trama = "barrido", acabado = "brillo", forma = "bisel", descripcion = "Velocidad pura, con líneas que pasan rápido. Por 300 partidas.")),
        TemaExclusivo("doscientas_h", Tema("x_bosque_profundo", "Bosque profundo", 0xFF4ADE80, 0xFFA3E635, 0xFFFDE68A, "oscuro", "hojas",
            fondo = 0xFF07140D, trama = "ondas", acabado = "degradado", forma = "recta", descripcion = "Verde de bosque nativo con luciérnagas. Por 250 horas jugando.")),
        TemaExclusivo("quinientas_h", Tema("x_leyenda", "Leyenda", 0xFFFACC15, 0xFFF59E0B, 0xFFFFFFFF, "oled", "estrellas",
            fondo = 0xFF0A0804, tinta = 0xFFFFF4D6, trama = "rombos", acabado = "brillo", forma = "bisel", descripcion = "Oro sobre negro, para quien ya es leyenda. Por 500 horas jugando.")),
        TemaExclusivo("finales25", Tema("x_creditos", "Créditos finales", 0xFFE5E7EB, 0xFF94A3B8, 0xFFFF7A59, "oled", "estrellas",
            fondo = 0xFF050507, trama = "lcd", acabado = "liso", forma = "recta", descripcion = "Como la pantalla de créditos: sobria y elegante. Por terminar 25 juegos.")),
        TemaExclusivo("explorador50", Tema("x_cartografo", "Cartógrafo", 0xFFD97706, 0xFF0EA5E9, 0xFF65A30D, "claro", "nada",
            fondo = 0xFFF5ECD9, tinta = 0xFF3B2A17, trama = "papel", acabado = "liso", forma = "recta", descripcion = "Un mapa antiguo de todo lo que exploraste. Por jugar 50 juegos distintos.")),
        TemaExclusivo("consolas8", Tema("x_museo", "Museo de consolas", 0xFF6B4EFF, 0xFFFF7A59, 0xFF2EC4A6, "oscuro", "bloques",
            fondo = 0xFF14121C, trama = "reticula", acabado = "degradado", forma = "pixel", fuente = "pixel", descripcion = "Una vitrina de todas las épocas, con letra de píxeles. Por jugar en 8 consolas.")),
    )

    /** Domingo de Pascua (algoritmo de Gauss/Meeus). */
    private fun pascua(anio: Int): LocalDate {
        val a = anio % 19; val b = anio / 100; val c = anio % 100; val d = b / 4; val e = b % 4
        val f = (b + 8) / 25; val g = (b - f + 1) / 3; val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4; val k = c % 4; val l = (32 + 2 * e + 2 * i - h - k) % 7; val m = (a + 11 * h + 22 * l) / 451
        val mes = (h + l - 7 * m + 114) / 31; val dia = (h + l - 7 * m + 114) % 31 + 1
        return LocalDate.of(anio, mes, dia)
    }

    // Fiestas con calendario lunar (fechas aproximadas).
    private val LUNAR = mapOf(2025 to "01-29", 2026 to "02-17", 2027 to "02-06", 2028 to "01-26", 2029 to "02-13", 2030 to "02-03")
    private val HOLI = mapOf(2025 to "03-14", 2026 to "03-04", 2027 to "03-22", 2028 to "03-11", 2029 to "03-01", 2030 to "03-20")
    private val EID = mapOf(2025 to "03-30", 2026 to "03-20", 2027 to "03-10", 2028 to "02-27", 2029 to "02-14", 2030 to "02-04")
    private val DIWALI = mapOf(2025 to "10-20", 2026 to "11-08", 2027 to "10-29", 2028 to "10-17", 2029 to "11-05", 2030 to "10-26")
    private val JANUCA = mapOf(2025 to "12-14", 2026 to "12-04", 2027 to "12-24", 2028 to "12-12", 2029 to "12-01", 2030 to "12-20")

    private fun tabla(t: Map<Int, String>, anio: Int): LocalDate? = t[anio]?.let { LocalDate.parse("$anio-$it") }
    private fun d(anio: Int, mes: Int, dia: Int) = LocalDate.of(anio, mes, dia)

    /** Días en que se activa cada fiesta, para un año. */
    private fun rangos(anio: Int): List<Pair<String, ClosedRange<LocalDate>>> {
        val p = pascua(anio)
        val gracias = d(anio, 11, 1).with(TemporalAdjusters.dayOfWeekInMonth(4, DayOfWeek.THURSDAY))
        val lista = mutableListOf(
            "anionuevo" to (d(anio, 1, 1)..d(anio, 1, 2)),
            "anionuevo" to (d(anio, 12, 30)..d(anio, 12, 31)),
            "reyes" to (d(anio, 1, 5)..d(anio, 1, 6)),
            "sanvalentin" to (d(anio, 2, 10)..d(anio, 2, 14)),
            "carnaval" to (p.minusDays(51)..p.minusDays(46)),
            "mujer" to (d(anio, 3, 8)..d(anio, 3, 8)),
            "sanpatricio" to (d(anio, 3, 16)..d(anio, 3, 17)),
            "hanami" to (d(anio, 3, 25)..d(anio, 4, 8)),
            "pascua" to (p.minusDays(3)..p.plusDays(1)),
            "songkran" to (d(anio, 4, 13)..d(anio, 4, 15)),
            "tierra" to (d(anio, 4, 22)..d(anio, 4, 22)),
            "orgullo" to (d(anio, 6, 1)..d(anio, 6, 20)),
            "andino" to (d(anio, 6, 21)..d(anio, 6, 24)),
            "gamer" to (d(anio, 8, 29)..d(anio, 8, 29)),
            "fiestaspatrias" to (d(anio, 9, 14)..d(anio, 9, 20)),
            "independencia" to (d(anio, 9, 14)..d(anio, 9, 16)),
            "oktoberfest" to (d(anio, 9, 21)..d(anio, 10, 5)),
            "halloween" to (d(anio, 10, 24)..d(anio, 10, 31)),
            "muertos" to (d(anio, 11, 1)..d(anio, 11, 2)),
            "gracias" to (gracias.minusDays(1)..gracias.plusDays(1)),
            "navidad" to (d(anio, 12, 15)..d(anio, 12, 26)),
            "trabajador" to (d(anio, 5, 1)..d(anio, 5, 1)),
            "glorias" to (d(anio, 5, 21)..d(anio, 5, 21)),
            "sanpedro" to (d(anio, 6, 29)..d(anio, 6, 29)),
            "tirana" to (d(anio, 7, 14)..d(anio, 7, 16)),
            "dosmundos" to (d(anio, 10, 12)..d(anio, 10, 12)),
            "musica" to (d(anio, 11, 22)..d(anio, 11, 22)),
        )
        // Día del Patrimonio: último fin de semana de mayo. Día del Niño: segundo domingo de agosto.
        val finMayo = d(anio, 5, 31).with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        lista += "patrimonio" to (finMayo.minusDays(1)..finMayo)
        val nino = d(anio, 8, 1).with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.SUNDAY))
        lista += "nino" to (nino.minusDays(1)..nino)
        // Día de la Madre: segundo domingo de mayo. Día del Padre: tercer domingo de junio (Chile).
        val madre = d(anio, 5, 1).with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.SUNDAY))
        lista += "madre" to (madre.minusDays(1)..madre)
        val padre = d(anio, 6, 1).with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.SUNDAY))
        lista += "padre" to (padre.minusDays(1)..padre)
        lista += "profesor" to (d(anio, 10, 16)..d(anio, 10, 16))
        lista += "libro" to (d(anio, 4, 23)..d(anio, 4, 23))
        lista += "friki" to (d(anio, 5, 25)..d(anio, 5, 25))
        tabla(LUNAR, anio)?.let { lista += "lunar" to (it.minusDays(2)..it.plusDays(6)) }
        tabla(HOLI, anio)?.let { lista += "holi" to (it.minusDays(1)..it.plusDays(1)) }
        tabla(EID, anio)?.let { lista += "eid" to (it.minusDays(1)..it.plusDays(2)) }
        tabla(DIWALI, anio)?.let { lista += "diwali" to (it.minusDays(2)..it.plusDays(2)) }
        tabla(JANUCA, anio)?.let { lista += "janucá" to (it..it.plusDays(7)) }
        return lista
    }

    /** La celebración de hoy (si hay varias, prefiere la del país de la persona). */
    fun deHoy(hoy: LocalDate = LocalDate.now()): Fiesta? {
        val pais = Locale.getDefault().country
        val ids = (rangos(hoy.year) + rangos(hoy.year - 1).filter { it.second.endInclusive.year == hoy.year })
            .filter { hoy in it.second }.map { it.first }.distinct()
        val candidatas = ids.mapNotNull { id -> fiestas.firstOrNull { it.id == id } }
        return candidatas.firstOrNull { pais in it.paises } ?: candidatas.firstOrNull { it.paises.isEmpty() } ?: candidatas.firstOrNull()
    }

    /** La próxima celebración y cuándo empieza. */
    fun proxima(hoy: LocalDate = LocalDate.now()): Pair<Fiesta, LocalDate>? =
        (rangos(hoy.year) + rangos(hoy.year + 1))
            .filter { it.second.start.isAfter(hoy) }
            .minByOrNull { it.second.start }
            ?.let { (id, r) -> fiestas.firstOrNull { it.id == id }?.let { it to r.start } }

    /** Todas las fiestas con su próxima fecha (las de hoy primero, con su fecha de hoy), en orden. */
    fun calendario(hoy: LocalDate = LocalDate.now()): List<Pair<Fiesta, LocalDate>> {
        val hoyIds = (rangos(hoy.year) + rangos(hoy.year - 1)).filter { hoy in it.second }.map { it.first }.toSet()
        val proximas = (rangos(hoy.year) + rangos(hoy.year + 1)).filter { it.second.start.isAfter(hoy) }.sortedBy { it.second.start }
        val orden = hoyIds.map { it to hoy } + proximas.map { it.first to it.second.start }
        return orden.distinctBy { it.first }.mapNotNull { (id, d) -> fiestas.firstOrNull { it.id == id }?.let { it to d } }
    }

    /** Las próximas [n] celebraciones (sin repetir) y cuándo empiezan. */
    fun proximas(n: Int, hoy: LocalDate = LocalDate.now()): List<Pair<Fiesta, LocalDate>> =
        (rangos(hoy.year) + rangos(hoy.year + 1))
            .filter { it.second.start.isAfter(hoy) }
            .sortedBy { it.second.start }
            .distinctBy { it.first }
            .mapNotNull { (id, r) -> fiestas.firstOrNull { it.id == id }?.let { it to r.start } }
            .take(n)
}
