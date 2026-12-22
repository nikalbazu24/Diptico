package cl.nikalbazu.diptico.estado

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.os.SystemClock
import android.view.Display
import cl.nikalbazu.diptico.audio.Aviso
import cl.nikalbazu.diptico.audio.Avisos
import cl.nikalbazu.diptico.audio.Medios
import cl.nikalbazu.diptico.audio.Musica
import cl.nikalbazu.diptico.audio.Sonidos
import cl.nikalbazu.diptico.audio.Vibracion
import cl.nikalbazu.diptico.data.Almacen
import cl.nikalbazu.diptico.data.Biblioteca
import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.DatosJuego
import cl.nikalbazu.diptico.data.Descargas
import cl.nikalbazu.diptico.data.FichaInfo
import cl.nikalbazu.diptico.data.Fichas
import cl.nikalbazu.diptico.data.CarpetaJuegos
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.data.MediosJuego
import cl.nikalbazu.diptico.emu.App
import cl.nikalbazu.diptico.emu.Lanzador
import cl.nikalbazu.diptico.emu.Pantallas
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Los datos de Díptico (enums, Opcion, Widget, EstadoExtra y Estado). Antes vivían al comienzo de Diptico.kt;
// se separaron en la 2.1 para que ese archivo no siga creciendo. Las acciones siguen en Diptico.kt y estado/Diptico*.kt.

enum class Panel { WIDGET, ENCUADRE, APPS, EDITAR_CONSOLA, NINGUNO, RAPIDO, PASO, MENU, CLAVE, PORTS, FICHA, TRABAJOS, BUSCAR, CENTRO, CARPETAS, ESTADISTICAS, IMAGENES, ASISTENTE, GALERIA, ESTUDIO }

/** Carpetas que Díptico puede pedir. */
enum class Carpeta { JUEGOS, MEDIA, MUSICA, PARTIDAS }

/** Pasos del tutorial guiado del primer arranque. */
enum class PasoTuto { BIENVENIDA, PANTALLAS, TEXTO, DISPOSICION, JUEGOS, CARPETA, EMULADORES, CUENTAS, PORTS, PORTADAS, MUSICA, APARIENCIA, CONTROLES, LISTO }

/** Íconos propios de Díptico (se dibujan en ui/Iconos.kt). */
enum class Icono {
    PANTALLAS, UNA, NEGRO, LIBRE, INTERCAMBIAR, TEXTO, TEMA, INTRO, MUSICA, VOLUMEN, SILENCIO, CARPETA, EMULADOR,
    PORTADA, DESCARGA, CLAVE, TITULO, BORRAR, BIBLIOTECA, BUSCAR, TUTORIAL, INFO, CERRAR, JUGAR, DADO, LAPIZ,
    CONTINUAR, MENU, CHECK, ARRIBA, ABAJO, ESTRELLA, APPS, RELOJ, PALETA, MOVIL, CHISPA, CORAZON, MUNDO, WEB,
    CAMPANA, VISTA, WIFI, BLUETOOTH, BRILLO, AJUSTES, FORMA, MANDO, BATERIA, TROFEO, ASISTENTE, IDIOMA, OCULTAR,
    COPIAR, PEGAR, BISA, EDITAR, MICROFONO, PERFIL,
}

/**
 * Secciones del menú, ordenadas por grupos: lo que más se cambia arriba, lo técnico abajo.
 * [grupo] es el título que aparece sobre la primera sección de cada grupo.
 */
enum class Seccion(val titulo: String, val icono: Icono, val ayuda: String, val grupo: String = "") {
    ESENCIAL("Lo esencial", Icono.ESTRELLA, "Lo que más se cambia, todo junto. Y para buscar cualquier ajuste por su nombre.", "Empieza aquí"),
    TEMAS("Temas", Icono.PALETA, "La tienda, los temas del calendario y tus mezclas.", "Cómo se ve"),
    DECORACIONES("Decoraciones", Icono.ESTRELLA, "Elige el adorno y la cantidad de elementos animados de cada tema."),
    APARIENCIA("Apariencia", Icono.TEMA, "Claro u oscuro, efecto de los botones, íconos de las consolas y la animación de entrada."),
    INICIO("Inicio", Icono.APPS, "La pantalla principal: el juego en grande o tu inicio con widgets, y la bienvenida al encender."),
    ESTANTE("Estante", Icono.VISTA, "Cómo se ven tus consolas y tus juegos: vistas, tamaño, filtros y orden."),
    MUSICA("Música", Icono.MUSICA, "La música de fondo y los sonidos. Se calla sola al abrir un juego o si pones Spotify o YouTube Music."),
    CONSOLAS("Tus consolas", Icono.MANDO, "Personaliza cada consola: nombre, color, ícono, imagen grande, logo, música y cajas.", "Tus juegos"),
    BIBLIOTECA("Biblioteca", Icono.BIBLIOTECA, "Tus carpetas de juegos, ports, juegos de Android y las imágenes que ya tengas de ES-DE."),
    PORTADAS("Portadas", Icono.PORTADA, "Descarga portadas, imágenes, logos y títulos de internet."),
    EMULADORES("Emuladores", Icono.EMULADOR, "Con qué emulador, o con qué núcleo de RetroArch, se abre cada consola."),
    LOGROS("Cuentas y conexiones", Icono.MUNDO, "Discord, RetroAchievements y las fuentes de portadas e imágenes: todo lo que se conecta a una cuenta."),
    ASISTENTE("DIPPO", Icono.BISA, "DIPPO, tu asistente con IA: conoce tus juegos, te ayuda cuando te atascas y cambia cosas de Díptico por ti.", "Asistente"),
    PANTALLAS("Pantallas", Icono.PANTALLAS, "Cuántas pantallas usa Díptico, qué va en cada una, el tamaño de la letra y la atenuación al jugar.", "Consola"),
    SOBREMESA("Sobremesa", Icono.VISTA, "Cuando conectas la consola a la tele: una sola pantalla, todo más grande, margen para que nada se corte y más."),
    RENDIMIENTO("Rendimiento", Icono.CHISPA, "Modo turbo al jugar: libera memoria cerrando apps de fondo, pone a Díptico en reposo y, si quieres, activa No molestar."),
    CONTROLES("Controles", Icono.MANDO, "Qué hace cada stick y los botones de atrás (L4 y R4 de la Odin 2 y otras): DIPPO, apps, música, un juego al azar…"),
    CONSOLA("Android", Icono.CAMPANA, "Díptico como inicio, notificaciones y accesos rápidos de Android."),
    IDIOMA("Idioma", Icono.IDIOMA, "El idioma de Díptico: español, inglés, portugués, chino o japonés."),
    SISTEMA("Acerca de", Icono.INFO, "Respaldo en Google Drive, actualizaciones, reportar un problema, el tutorial y la versión de Díptico."),
    // Ajustes nuevos (9 nov 2026): seis secciones claras, cada una junta varias de las de antes.
    G_PERFIL("Mi perfil", Icono.PERFIL, "Tu foto o personaje, tu nombre, tu color y tus datos: para que Díptico sea más tuyo.", "Ajustes"),
    G_ESTILO("Pantalla y estilo", Icono.TEMA, "Temas y decoraciones, claro u oscuro, íconos, animaciones y qué va en cada pantalla."),
    G_TEMAS("Temas y decoraciones", Icono.PALETA, "La tienda de temas, tus colores, las fechas especiales y los adornos animados."),
    G_WIDGETS("Inicio y widgets", Icono.APPS, "La pantalla de inicio, tus widgets y el dock de apps."),
    G_BIBLIOTECA("Biblioteca", Icono.BIBLIOTECA, "Cómo se ven tus juegos, tus consolas, tus carpetas y las portadas."),
    G_JUEGOS("Juegos y emuladores", Icono.EMULADOR, "Con qué se abre cada consola y el modo turbo al jugar."),
    G_CUENTAS("Cuentas y conexiones", Icono.MUNDO, "Discord, RetroAchievements, SteamGridDB, ScreenScraper y las demás fuentes: todo lo que se conecta, en un solo lugar."),
    G_CONTROLES("Controles y sonido", Icono.MANDO, "Qué hace cada botón y stick, la música de fondo, los sonidos y la vibración."),
    G_SONIDO("Sonido", Icono.MUSICA, "La música de fondo, los sonidos y la vibración."),
    G_DIPPO("DIPPO", Icono.BISA, "Tu compañero: dónde aparece, sus colores, su IA y cómo te ayuda mientras juegas."),
    G_SISTEMA("Sistema", Icono.INFO, "Respaldo, idioma, Android, la tele y la versión de Díptico."),
    /** Las opciones de tu perfil (dentro de «Mi perfil»). */
    PERFIL("Mi perfil", Icono.PERFIL, "Tu foto o personaje, tu nombre, tu color y tus datos."),
    /** Solo en el modo simple: la puerta a las secciones avanzadas (nada queda escondido). */
    MAS("Más ajustes", Icono.AJUSTES, "Las secciones avanzadas, a un toque. Y para volver al menú completo.", "Avanzado"),
}

/** Un juego abierto ahora mismo. */
data class Sesion(val clave: String, val inicio: Long, val displayId: Int, val dosPantallas: Boolean)

data class BibliotecaAntesDeOcultos(
    val filtro: String, val busqueda: String, val consola: String, val juego: String?,
    val enSistemas: Boolean, val inicio: String,
)

data class Opcion(
    val titulo: String,
    val valor: String = "",
    val icono: Icono? = null,
    val ayuda: String = "",
    val apagada: Boolean = false,
    /** Si es una app, su paquete (para mostrar su ícono). */
    val paquete: String? = null,
    /** Para opciones con valor: qué hace ← (la acción normal es →). */
    val menos: (() -> Unit)? = null,
    /** Para los accesos que se encienden y apagan (Wi-Fi, Bluetooth, turbo…): si está encendido ahora. null = no aplica. */
    val activa: Boolean? = null,
    val rango: RangoOpcion? = null,
    /** Subtítulo bajo el que se muestra en su sección. null = se deduce del título (forma antigua). */
    val grupo: String? = null,
    /** Si tiene varias alternativas: sus nombres. Al elegirla se abre un menú desplegable en vez de pasar de una en una. */
    val alternativas: List<String>? = null,
    /** La alternativa que está puesta ahora (índice en [alternativas]). */
    val elegida: Int = -1,
    /** Qué hacer al elegir la alternativa número n. */
    val elegir: ((Int) -> Unit)? = null,
    /** Si las alternativas son estilos de íconos: sus identificadores, para mostrar una muestra en cada fila. */
    val muestrasIconos: List<String>? = null,
    /** Ajustes condensados: las opciones que esta fila guarda y muestra en una ventana emergente. */
    val sub: List<Opcion>? = null,
    val accion: () -> Unit,
)

/** Algo que Díptico hace de fondo (buscar juegos, bajar portadas…). [avance] va de 0 a 1, o null si no se sabe. */
data class Trabajo(val id: String, val texto: String, val avance: Float? = null)

/** Una colección propia: una carpeta con los juegos que tú elijas (de cualquier consola). */
data class Coleccion(val nombre: String, val juegos: List<String>)

/** Un widget del inicio personalizado. [tam]: 0 oculto, 1 chico, 2 mediano, 3 ancho completo. */
/**
 * Un widget del inicio, en una grilla de [Widgets.COLUMNAS] x [Widgets.FILAS].
 * [x], [y]: celda de arriba a la izquierda; [an], [al]: cuántas celdas ocupa.
 */
data class Widget(
    val tipo: String, val x: Int, val y: Int, val an: Int, val al: Int, val visible: Boolean = true,
    /** Página del inicio donde está. */
    val pagina: Int = 0,
    /** Imagen o GIF propio (widgets de tipo "imagen-…"). */
    val uri: String? = null,
    /** Estilo: tarjeta, vidrio, solido, contorno o sinfondo. */
    val estilo: String = "tarjeta",
    /** Color propio del widget (0 = el del tema), qué tan opaco es su fondo y qué tan redondas sus esquinas. */
    val color: Long = 0L,
    val opacidad: Float = 1f,
    val radio: Int = 22,
    /** Diseño del contenido (por ejemplo reloj digital, analógico o mínimo) y tamaño de sus letras. */
    val variante: Int = 0,
    val escala: Float = 1f,
    /** Geometría del widget (las seis de Rissho, ver [FormasWidget]). */
    val forma: String = FormasWidget.POR_DEFECTO,
)

/**
 * Las seis geometrías de Rissho para los widgets. Los widgets guardados antes de la 3.2 no traen forma:
 * [desdeRadio] les da la más parecida a las esquinas que tenían (Rectas → Recta; el resto → Redondeada).
 */
object FormasWidget {
    const val POR_DEFECTO = "redondeada"
    val TODAS = listOf("redondeada", "redonda", "pildora", "gota", "hoja", "recta", "bisagra")
    val NOMBRES = listOf("Redondeada", "Redonda", "Píldora", "Gota", "Hoja", "Recta", "Bisagra")

    fun normal(f: String?): String = f?.lowercase()?.takeIf { it in TODAS } ?: POR_DEFECTO
    fun nombre(f: String?): String = NOMBRES[TODAS.indexOf(normal(f))]
    fun desdeRadio(radio: Int): String = if (radio <= 6) "recta" else POR_DEFECTO

    /** Los ocho colores de Rissho (Azul, Noche, Verde, Rojo, Amarillo, Morado, Rosado y Blanco). */
    val COLORES_RISSHO = listOf(0xFF2F6BFF, 0xFF1F2A44, 0xFF0F7F72, 0xFFD2381F, 0xFFF2B705, 0xFF5B3FD9, 0xFFD6336C, 0xFFFFFFFF)
}

/**
 * Una pregunta importante en una ventana (enviar un reporte, desinstalar un juego…).
 * [mantener]: para confirmar hay que mantener A apretado (lo que no se puede deshacer).
 */
data class Dialogo(
    val id: String,
    val titulo: String,
    val texto: String,
    val icono: Icono,
    val lineas: List<String> = emptyList(),
    val si: String = "Sí",
    val no: String = "No",
    val mantener: Boolean = false,
    val peligro: Boolean = false,
    /** Cuántas líneas del texto se ven (los informes largos piden más). */
    val lineasTexto: Int = 6,
    /** Un código QR para escanear con el teléfono (por ejemplo el control desde el teléfono). */
    val qr: String? = null,
)

/** Personalización de una consola o de la carpeta Todo. */
data class ConsolaPropia(
    val nombre: String? = null,
    val color: Long = 0L,
    val hero: String? = null,
    val logo: String? = null,
    val musica: String? = null,
    val portadaCarpeta: String? = null,
    /** Qué va detrás de la consola en el inicio: null = lo de Ajustes; "emblema", "juego:<clave>", "imagen" (el hero) o "consola". */
    val fondo: String? = null,
) {
    val vacia: Boolean get() = nombre.isNullOrBlank() && color == 0L && hero == null && logo == null && musica == null && portadaCarpeta == null && fondo == null
}

/** Forma de las cajas de una consola en el estante. */
/** Un botón extra del control: su tecla de Android y la acción que le toca. */
data class BotonExtra(val nombre: String, val tecla: Int, val accion: String, val conStart: Boolean = false) {
    companion object {
        /** L4 y R4 suelen llegar como BUTTON_C y BUTTON_Z; si los tuyos son otros, Díptico los aprende. */
        val PORDEFECTO = listOf(
            BotonExtra("L4", android.view.KeyEvent.KEYCODE_BUTTON_C, "bisa"),
            BotonExtra("R4", android.view.KeyEvent.KEYCODE_BUTTON_Z, "musica"),
        )
        val ACCIONES = listOf("nada", "bisa", "musica", "siguiente", "apps", "buscar", "azar", "widgets", "vista", "centro", "favorito", "ficha", "intercambiar", "menu")
        fun nombreAccion(a: String) = when (a) {
            "bisa" -> "Hablar con DIPPO"; "musica" -> "Pausar o seguir la música"; "siguiente" -> "Siguiente canción"; "apps" -> "Abrir las apps"
            "buscar" -> "Buscar un juego"; "azar" -> "Un juego al azar"; "widgets" -> "Widgets ↔ carátulas"; "vista" -> "Cambiar la vista"
            "centro" -> "Centro de control"; "favorito" -> "Favorito sí / no"; "ficha" -> "Ficha del juego"; "intercambiar" -> "Intercambiar pantallas"
            "menu" -> "Abrir el menú"; else -> "Nada"
        }
    }
}

/** Un juego de PC que Díptico abre con GameNative, GameHub Lite o el que elijas: su tienda y su número. */
data class JuegoPC(val titulo: String, val id: Int, val tienda: String = "STEAM")

data class FormaCfg(val forma: String = "original", val tam: Float = 1f, val imagen: String = "portada")

/** Cómo se encuadra una imagen dentro de su caja: hacia dónde se corre (-1 a 1) y cuánto se acerca. */
data class Encuadre(val x: Float = 0f, val y: Float = 0f, val zoom: Float = 1f)

object Widgets {
    /** Tamaño de la grilla (se puede cambiar en Menú › Inicio). */
    var COLUMNAS = 6
    var FILAS = 4

    /** Tamaños y formas posibles (ancho x alto en celdas): todos los que caben en la grilla. */
    val TAMANOS: List<Pair<Int, Int>>
        get() = (1..COLUMNAS).flatMap { an -> (1..FILAS).map { al -> an to al } }.sortedWith(compareBy({ it.first * it.second }, { it.first }))

    val ESTILOS = listOf("tarjeta", "vidrio", "solido", "contorno", "sinfondo")
    fun nombreEstilo(e: String) = when (e) { "vidrio" -> "Vidrio"; "solido" -> "Color"; "contorno" -> "Contorno"; "sinfondo" -> "Sin fondo"; else -> "Tarjeta" }

    fun nombreTamano(an: Int, al: Int) = "$an × $al · " + when (an to al) {
        2 to 1 -> "Chico"; 2 to 2 -> "Cuadrado"; 3 to 2 -> "Mediano"; 4 to 2 -> "Ancho"; 6 to 1 -> "Franja"
        2 to 3 -> "Alto"; 3 to 3 -> "Grande"; 4 to 3 -> "Muy grande"; 6 to 2 -> "Panorámico"; 3 to 1 -> "Barra"
        else -> when { an == al -> "Cuadrado"; an > al -> "Ancho"; else -> "Alto" }
    }

    val porDefecto = listOf(
        Widget("juego", 0, 0, 4, 2), Widget("reloj", 4, 0, 2, 2), Widget("musica", 0, 2, 3, 2),
        Widget("recientes", 3, 2, 3, 2), Widget("paso", 0, 0, 2, 2, false), Widget("fiesta", 0, 0, 2, 2, false),
        Widget("tiempo", 0, 0, 2, 1, false), Widget("bateria", 0, 0, 2, 1, false), Widget("consolas", 0, 0, 3, 2, false),
        Widget("favoritos", 0, 0, 3, 2, false), Widget("frase", 0, 0, 6, 1, false),
        Widget("estadisticas", 0, 0, 3, 2, false), Widget("sugerencia", 0, 0, 2, 2, false),
        Widget("accesos", 0, 0, 3, 1, false), Widget("notificaciones", 0, 0, 3, 2, false),
        Widget("logros", 0, 0, 3, 2, false), Widget("asistente", 0, 0, 3, 1, false),
        Widget("apps", 0, 0, 3, 1, false),
        Widget("temporizador", 0, 0, 2, 1, false), Widget("cronometro", 0, 0, 2, 1, false),
        Widget("buscar", 0, 0, 2, 1, false),
        Widget("proximaPartida", 0, 0, 3, 2, false),
        Widget("colaJuegos", 0, 0, 3, 2, false),
        Widget("tengo20", 0, 0, 3, 1, false),
        Widget("progreso", 0, 0, 3, 2, false),
        Widget("dippoPropone", 0, 0, 3, 2, false), Widget("teExtrana", 0, 0, 3, 2, false), Widget("tuSemana", 0, 0, 3, 2, false),
        Widget("seguir", 0, 0, 3, 2, false),
        Widget("equipo", 0, 0, 2, 2, false), Widget("recuerdo", 0, 0, 3, 2, false), Widget("radio", 0, 0, 3, 1, false),
    ) + WIDGETS_UTILES.map { (tipo, tam) -> Widget(tipo, 0, 0, tam.first, tam.second, false) }

    /** El inicio nuevo (9 nov 2026): seguir jugando, tu progreso, música y lo último que jugaste. */
    val inicioNuevo = listOf(
        Widget("proximaPartida", 0, 0, 3, 2), Widget("progreso", 3, 0, 3, 2),
        Widget("musica", 0, 2, 3, 2), Widget("recientes", 3, 2, 3, 2),
    )

    /** Para qué sirve cada widget (en el catálogo del estudio). */
    fun descripcion(tipo: String) = if (tipo.startsWith("atajo-")) "Un juego a un toque" else if (tipo.startsWith("coleccion-")) "Tu colección de juegos"
        else if (tipo.startsWith("video")) "Un video corto que se repite, sin sonido" else when (tipo) {
        "juego" -> "El juego elegido en grande, listo para jugar"; "reloj" -> "La hora y la fecha (digital, analógico o mínimo)"
        "musica" -> "Lo que suena en Spotify o YouTube Music, con botones"; "paso" -> "Lo que anotaste para seguir tu juego"
        "recientes" -> "Tus últimos juegos, a un toque"; "fiesta" -> "La fiesta del mundo de hoy o la próxima"
        "tiempo" -> "Cuántas horas llevas jugando"; "bateria" -> "La carga de la consola"; "consolas" -> "Cuántos juegos y consolas tienes"
        "favoritos" -> "Tus juegos favoritos"; "frase" -> "Una frase distinta cada día"; "estadisticas" -> "Tus horas por consola"
        "sugerencia" -> "Un juego al azar para descubrir"; "accesos" -> "Wi-Fi, Bluetooth, brillo y más"
        "notificaciones" -> "Lo último que llegó a tu consola"; "logros" -> "Tus logros de RetroAchievements"
        "asistente" -> "Un acceso directo para hablar con DIPPO"
        "apps" -> "Tus apps fijadas y el cajón con todas"
        "temporizador" -> "Cuenta atrás y aviso mientras juegas"
        "cronometro" -> "Mide una partida y pausa cuando quieras"
        "buscar" -> "Abre la búsqueda de juegos con un toque"
        "proximaPartida" -> "Recuerda qué jugaste, tu próximo paso y tu mapa"
        "colaJuegos" -> "Ordena los juegos que quieres empezar o terminar"
        "tengo20" -> "Sugiere juegos que sueles jugar en sesiones breves"
        "progreso" -> "Cuánto te queda en tu juego, tu racha de días y el próximo logro de DIPPO"
        "dippoPropone" -> "DIPPO te propone qué jugar según la hora y lo que venías jugando"
        "teExtrana" -> "Un juego que te gustaba y dejaste a medias, con tu último paso"
        "tuSemana" -> "Cuánto jugaste cada día de esta semana y tu mejor día"
        "seguir" -> "Tu último juego en grande, con dónde ibas: un toque y sigues"
        "equipo" -> "Batería, temperatura y espacio libre de tu consola"
        "recuerdo" -> "Lo que jugabas hace una semana, un mes o un año"
        "radio" -> "La música del tema: otra parte, pausa o silencio por una hora"
        in UTILES_DESCRIPCION -> UTILES_DESCRIPCION.getValue(tipo)
        else -> "Tu imagen o GIF animado"
    }

    fun icono(tipo: String): Icono = if (tipo.startsWith("atajo-")) Icono.JUGAR else if (tipo.startsWith("coleccion-")) Icono.CARPETA
        else if (tipo.startsWith("video")) Icono.JUGAR else when (tipo) {
        "juego" -> Icono.JUGAR; "reloj" -> Icono.RELOJ; "musica" -> Icono.MUSICA; "paso" -> Icono.LAPIZ; "recientes" -> Icono.CONTINUAR
        "fiesta" -> Icono.MUNDO; "tiempo" -> Icono.RELOJ; "bateria" -> Icono.BATERIA; "consolas" -> Icono.BIBLIOTECA
        "favoritos" -> Icono.CORAZON; "frase" -> Icono.CHISPA; "estadisticas" -> Icono.TROFEO; "sugerencia" -> Icono.DADO
        "accesos" -> Icono.AJUSTES; "notificaciones" -> Icono.CAMPANA; "logros" -> Icono.TROFEO; "asistente" -> Icono.BISA; "apps" -> Icono.APPS
        "temporizador", "cronometro" -> Icono.RELOJ
        "buscar" -> Icono.BUSCAR
        "proximaPartida" -> Icono.CONTINUAR
        "colaJuegos" -> Icono.BIBLIOTECA
        "tengo20" -> Icono.RELOJ
        "progreso" -> Icono.TROFEO
        "dippoPropone" -> Icono.BISA; "teExtrana" -> Icono.CORAZON; "tuSemana" -> Icono.RELOJ; "seguir" -> Icono.CONTINUAR
        "equipo" -> Icono.BATERIA; "recuerdo" -> Icono.PORTADA; "radio" -> Icono.MUSICA
        in UTILES_ICONO -> UTILES_ICONO.getValue(tipo)
        else -> Icono.PORTADA
    }

    /** Diseños posibles del contenido de cada widget. */
    fun variantes(tipo: String): List<String> = if (tipo.startsWith("imagen")) listOf("Ajustada", "Llenar")
        else if (tipo.startsWith("atajo-")) listOf("Portada", "Imagen grande", "Logo", "Logo sobre imagen") else when (tipo) {
        "reloj" -> listOf("Digital", "Analógico", "Mínimo")
        "juego" -> listOf("Con caja", "Arte de fondo")
        "bateria" -> listOf("Barra", "Anillo", "Número")
        "tiempo" -> listOf("Número", "Anillo", "Barra", "Barras")
        "recientes", "favoritos" -> listOf("Cajas", "Lista")
        else -> emptyList()
    }

    /** Formas listas para elegir (ancho x alto en celdas). */
    val FORMAS = listOf(
        "Chico" to (2 to 1), "Cuadrado" to (2 to 2), "Mediano" to (3 to 2), "Ancho" to (4 to 2),
        "Alto" to (2 to 3), "Grande" to (3 to 3), "Franja" to (6 to 1), "Panorámico" to (6 to 2),
    )

    fun nombre(tipo: String) = if (tipo.startsWith("atajo-")) "Acceso directo" else if (tipo.startsWith("coleccion-")) "Colección"
        else if (tipo.startsWith("video")) "Video corto" else when (tipo) {
        "juego" -> "Juego elegido"; "reloj" -> "Reloj y fecha"; "musica" -> "Música (Spotify, YouTube Music…)"
        "paso" -> "Tu próximo paso"; "recientes" -> "Jugados hace poco"; "fiesta" -> "Fiestas del mundo"
        "tiempo" -> "Tiempo jugado"; "bateria" -> "Batería"; "consolas" -> "Tu colección"
        "favoritos" -> "Favoritos"; "frase" -> "Saludo del día"; "estadisticas" -> "Estadísticas"
        "sugerencia" -> "¿Qué juego hoy?"; "accesos" -> "Accesos rápidos"; "notificaciones" -> "Notificaciones"
        "logros" -> "Logros (RetroAchievements)"; "asistente" -> "Asistente con IA"; "apps" -> "Apps"
        "temporizador" -> "Temporizador"; "cronometro" -> "Cronómetro"; "buscar" -> "Buscar juegos"
        "proximaPartida" -> "Mi próxima partida"; "colaJuegos" -> "Cola de juegos"; "tengo20" -> "Tengo 20 minutos"
        "progreso" -> "Tu progreso"
        "dippoPropone" -> "DIPPO te propone"; "teExtrana" -> "Te extraña"; "tuSemana" -> "Tu semana"; "seguir" -> "Sigue jugando"
        "equipo" -> "Tu equipo"; "recuerdo" -> "Un recuerdo"; "radio" -> "Radio del tema"
        in UTILES_NOMBRE -> UTILES_NOMBRE.getValue(tipo)
        else -> if (tipo.startsWith("imagen")) "Imagen o GIF" else tipo
    }
}

/** Descarga de portadas en curso. */
data class Descarga(val hechos: Int, val total: Int, val actual: String, val encontrados: Int)

/**
 * Lo que se agregó desde la v1.2. Va en su propia clase porque [Estado] ya llegó al máximo de datos que acepta Java;
 * se lee igual que antes (e.desplegable, e.vibracion…) gracias a las propiedades de abajo.
 */
data class EstadoExtra(
    /** Estilo de las barras de cada pantalla: "solida", "difusa" o "transparente". */
    val estiloBarraArriba: String = "solida",
    val estiloBarraAbajo: String = "solida",
    /** Accesos de la cortina elegidos, en orden (vacío = todos). */
    val accesosCentro: List<String> = emptyList(),
    /** Vibración al moverse y elegir: "apagada", "suave", "media" o "fuerte". */
    val vibracion: String = "apagada",
    /** Menú desplegable abierto sobre la opción número [desplegable] del menú (-1 = cerrado) y la alternativa marcada. */
    val desplegable: Int = -1,
    val desplegableSel: Int = 0,
    /** Animaciones: "apagadas", "suaves", "normales" o "intensas"; y su velocidad: "lenta", "normal" o "rapida". */
    val animaciones: String = "normales",
    val velocidadAnim: String = "normal",
    /** Dock de apps fijadas en la pantalla de abajo: si está, dónde, de qué tamaño, cuántas apps y si está desplegado. */
    val dock: Boolean = true,
    /** Barra de la hora: "flotante" (islas en las esquinas, sin espacio propio) o "completa" (la franja de siempre). */
    val formaBarra: String = "completa",
    /** Colores de los íconos de la barra: "vivos", "pastel", "neon" o "tema". */
    val coloresBarra: String = "vivos",
    /** DIPPO se queda siempre a la vista en el inicio (franja de abajo o esquina en una pantalla). */
    val dippoInicio: Boolean = true,
    /** DIPPO saluda con un globito al llegar al inicio. */
    val dippoSaludo: Boolean = true,
    /** DIPPO cuenta trucos y funciones escondidas de vez en cuando. */
    val dippoDatos: Boolean = true,
    /** Si la biblioteca muestra la carpeta «Todos los juegos» junto a las de cada consola. */
    val carpetaTodos: Boolean = false,
    /** La barra de abajo (lupa, apps y ajustes): fija, pero se puede apagar. */
    val franjaAbajo: Boolean = true,
    /** Editando el perfil: el borrador (null = solo mirando). Con dos pantallas va abajo y la tarjeta arriba. */
    val edicionPerfil: EdicionPerfil? = null,
    /** Consola asignada a cada port (`paquete -> consolaId`, respaldado con archivos `.dipticoport` internos). */
    val portsConsola: Map<String, String> = emptyMap(),
    /** Selector de consola abierto al elegir un port en Panel.PORTS (paquete elegido y fila marcada). */
    val portConsolaPkg: String? = null,
    val portConsolaSel: Int = 0,
    /** Carpetas donde los emuladores guardan las partidas (direcciones de Android); al terminar de jugar se respalda lo que cambió. */
    val carpetasPartidas: List<String> = emptyList(),
    /** Respaldar solo las partidas al terminar de jugar. */
    val respaldoPartidas: Boolean = true,
    /** Accesibilidad: letras secundarias y bordes más marcados. */
    val altoContraste: Boolean = false,
    /** Medidor de fluidez: cuadros por segundo en una esquina de cada pantalla. */
    val medidorFps: Boolean = false,
    /** Ajustes condensados: la fila «Más opciones…» abierta en ventana (índice; -1 = ninguna) y la opción marcada adentro. */
    val subOpcion: Int = -1,
    val subSel: Int = 0,
    /** Ventana del juego: el grupo abierto (índice en [Diptico.gruposJuego]; -1 = ninguno) y la opción marcada adentro. */
    val rapidoGrupo: Int = -1,
    val rapidoSel: Int = 0,
    /** Pantalla de la caja 3D del juego (clave del juego; "" = cerrada), y su búsqueda en marcha. */
    val cajaJuego: String = "",
    /** Estado de las tres fuentes de la caja: comunidad, ScreenScraper, TheGamesDB ("" espera, "buscando", "hallada", "no", "sin"), y la fila marcada. */
    val cajaFuentes: List<String> = listOf("", "", ""),
    val cajaSel: Int = 0,
    /** Se está escribiendo con el dedo: el foco del mando no se marca en el teclado (parecía una tecla pegada). */
    val tecladoDedo: Boolean = false,
    /** Copia de `Sonidos.notas` para que el menú se redibuje al cambiarla. */
    val notasJuegos: Boolean = true,
    /** Estudio de Cajas: pestaña (0 Caras, 1 Forma, 2 Acabado, 3 Variantes), cara elegida (0 frente, 1 lomo, 2 reverso,
     *  3 disco), vista de la caja (0 girando, 1 frente, 2 lomo, 3 reverso) y si la tapa está abierta. */
    val estudioTab: Int = 0,
    val estudioCara: Int = 0,
    val estudioVista: Int = 0,
    val estudioAbierta: Boolean = false,
    /** La caja de arriba girada mostrando el reverso (abajo pasa al carrete de imágenes) y la imagen elegida del carrete. */
    val cajaGirada: Boolean = false,
    /** En las carpetas, los colores de Díptico toman el color de la consola elegida (2.1). */
    val colorConsola: Boolean = false,
    /** Música completa descargada (todas las partes de cada canción, de día y de noche). */
    val musicaCompleta: Boolean = false,
    /** Avance de la descarga de la música completa (0 a 1) o -1 si no se está bajando. */
    val musicaBajando: Float = -1f,
    /** Control desde el teléfono encendido (dirección para abrir en el navegador del teléfono, o vacío). */
    val remotoUrl: String = "",
    val carreteSel: Int = 0,
    /** Cómo se ven los juegos dentro de una consola: "estante" (3D), "cuadricula" o "lista". */
    val vistaColeccion: String = "estante",
    /** Cómo se ven las carpetas: "icono", "diptico", "repisa" o "carpeta". */
    val vistaCarpetasCV: String = "grande",
    /** Qué juegos van junto al ícono de cada carpeta: "ultimos", "favoritos" o "elegidos"; y cuántos (1–3). */
    val juegosCarpeta: String = "ultimos",
    val cuantosCarpeta: Int = 4,
    /** Ícono de las carpetas: cuántas por fila (pellizcar con dos dedos). */
    val columnasIconoCV: Int = 4,
    /** Carpetas «Grandes»: cuántas por fila (0 = según el equipo); también se ajusta pellizcando. */
    val columnasGrandesCV: Int = 0,
    /** Ajustes propios de cada widget útil (tipo → clave → valor): liga y equipo, nombre del contador, ciudad… */
    val confWidgets: Map<String, Map<String, String>> = emptyMap(),
    /** Categoría elegida en la tienda de widgets (Colección viva). */
    val tiendaCat: Int = 0,
    /** Tu espacio: el widget elegido en la tienda (sin entrar al editor) y si la tienda está abierta al lado (una pantalla). */
    val espacioSel: Int = 0,
    val tiendaLado: Boolean = false,
    /** La Galería de widgets abierta (su propia pantalla) y el tamaño elegido para el que vas a agregar. */
    val galeria: Boolean = false,
    val galeriaTam: Int = 0,
    /** Tu espacio: cuántas pantallas de ancho y de alto mide cada página de widgets (1 a 3; se desliza para ver el resto). */
    val paginaAncho: Int = 1,
    val paginaAlto: Int = 1,
    /** Tu espacio abajo: la pestaña del modo edición (0 Mover, 1 Tamaño, 2 Páginas, 3 Fondo); −1 = sin editar. */
    val espacioEdita: Int = -1,
    /** Fondo de Tu espacio: −1 = como viene (arte del juego o tu imagen); 0.. = uno de [FONDOS_ESPACIO]. */
    val fondoEspacio: Int = -1,
    /** Las apps se abrieron desde el «+» del dock: elegir una la fija y vuelve. */
    val fijandoDock: Boolean = false,
    /** Consolas que muestran su logo en vez del nombre. */
    val logoConsolas: Set<String> = emptySet(),
    /** Pestaña de arriba en la pantalla de carpetas: 0 Consolas, 1 Colecciones. */
    val pestanaCarpetas: Int = 0,
    /** Tema que se está probando 30 s desde la tienda (null = ninguno) y la vista de la previa (0 Inicio … 4 Ficha). */
    val temaPrueba: String? = null,
    /** Hasta cuándo se calla la música de Díptico (widget «Radio del tema» › Silencio 1 h). 0 = no se calla. */
    val musicaCalla: Long = 0L,
    val previaTema: Int = 0,
    /** Carpetas en modo edición (tiemblan y se pueden mover) y la que está tomada para moverla con la cruceta. */
    val ordenandoCarpetas: Boolean = false,
    val carpetaTomada: String? = null,
    /** Cómo se ven las carpetas: "tarjeta", "consola", "abanico" o "logo" (ver ESTILOS_CARPETA). */
    val estiloCarpetas: String = "tarjeta",
    /** Mientras juegas: muestra la temperatura y DIPPO da consejos de calor, batería y descansos. */
    val termica: Boolean = true,
    /** Avisos de DIPPO (calor, batería, actualizaciones) también en la campana de notificaciones de arriba. */
    val dippoAvisos: Boolean = true,
    /** Tono de las carpetas: "vidrio" (transparentes y difuminadas), "auto" (según el tema), "oscuro" o "claro". */
    val carpetasTono: String = "vidrio",
    /** Qué va detrás de cada consola en el inicio (si la consola no dice otra cosa): "emblema" (su juego más jugado) o "consola". */
    val fondoConsolas: String = "emblema",
    /** Estilo de íconos solo para las carpetas de consolas ("igual" = el mismo que el resto). */
    val iconosCarpetas: String = "igual",
    /** Colores de DIPPO: "hora" (cálido de día, azulado de noche), "dia" o "noche". */
    val dippoColor: String = "hora",
    /** Cuando le hablas a DIPPO, te responde en voz alta. */
    val dippoVoz: Boolean = true,
    /** Teclado: la franja de arriba muestra las herramientas (cursor, copiar, pegar) en vez de las sugerencias. */
    val tecladoEdicion: Boolean = false,
    /** Teclado: mayúsculas fijas (dos toques a ⇧). */
    val mayusFija: Boolean = false,
    /** Cuánto dura cada juego según HowLongToBeat (por clave de juego). */
    val duraciones: Map<String, CuantoDura.Duracion> = emptyMap(),
    /** Reverso y lomo reales de cada caja (enlaces de ScreenScraper o TheGamesDB), por clave de juego. */
    val caras: Map<String, CarasGuardadas> = emptyMap(),
    /** Las cajas llevan arriba la franja con el logo (o el nombre) de su consola, como las cajas de verdad. */
    val bandaCaja: Boolean = true,
    /** Diseño Bisagra (en prueba) y cómo se tiñe con el juego: "auto", "si", "mezcla" o "no". */
    val bisagra: Boolean = false,
    val bisColor: String = "auto",
    /** Bisagra: qué sección del perfil se ve (0 resumen, 1 logros, 2 RetroAchievements, 3 recompensas), la fila marcada, y la opción marcada del menú de DIPPO (-1 = cerrado). */
    val perfilSec: Int = 0,
    val perfilSel: Int = 0,
    val menuDippo: Int = -1,
    /** Con la caja 3D arriba, el arte de fondo va con un leve desenfoque (así la caja destaca). */
    val fondoDifuminado: Boolean = true,
    /** Qué equipo es (dual/portatil/telefono/tablet/tele), detectado al abrir o elegido en «Tu equipo». */
    val equipoTipo: String = "dual",
    val equipoNombre: String = "",
    /** Con una sola pantalla: volviste a Díptico con un juego abierto (cuándo), y qué botón de «Partida en curso» está marcado. */
    val partidaPausa: Long = 0L,
    val partidaSel: Int = 0,
    /** La ventana de amigos de Discord está abierta en esta pantalla (id de la pantalla; -1 = cerrada). */
    val amigosEn: Int = -1,
    /** Cuándo DIPPO ganó un logro (para que celebre unos segundos) y cuál. */
    val dippoCelebra: Long = 0L,
    val dippoLogro: String = "",
    /** Pantalla de carga al abrir un juego: el color de la consola, la caja y un fundido a negro. */
    val cargaJuego: Boolean = true,
    /** El juego que se está abriendo con la pantalla de carga (null = ninguno). */
    val carga: CargaJuego? = null,
    /** La portada de arriba con el diseño nuevo: "cajas" (vitrina de cajas) o "arte" (el arte del juego en grande). */
    val portada: String = "cajas",
    /** Las apps del dock a la vista en la franja de abajo (se esconden con su botón para dejar la franja limpia). */
    val dockVisible: Boolean = true,
    /** Discord: el enlace del webhook de tu canal y cuándo avisar (al empezar y al terminar de jugar). */
    val discordWebhook: String = "",
    val discordEmpezar: Boolean = true,
    val discordTerminar: Boolean = true,
    /** Discord con tu cuenta: el Application ID de Díptico (si cambias el de fábrica), tu nombre y foto, y el inicio de sesión en curso. */
    val discordApp: String = "",
    val discordUsuario: String = "",
    val discordAvatar: String = "",
    val discordLogin: LoginDiscord? = null,
    /** Con el kit de Discord: tu perfil muestra «Jugando a…» con el juego que abres. */
    val discordPresencia: Boolean = true,
    /** Tu perfil, y si su tarjeta está abierta (id de la pantalla; -1 = cerrada) con el punto de donde crece (fracción del ancho y del alto). */
    val perfil: Perfil = Perfil(),
    val perfilEn: Int = -1,
    /** «Tu año» abierto en esta pantalla (-1 = cerrado). */
    val anioEn: Int = -1,
    /** Centro de Switch 2 y ports nativos: en qué pantalla está abierto (-1 = cerrado), su pestaña y la fila elegida. */
    val nativosEn: Int = -1,
    val nativosPestana: Int = 0,
    val nativosSel: Int = 0,
    /** Emuladores al día: lo que DIPPO revisó, si está revisando, qué se está bajando y cuánto va, y si revisa solo cada día. */
    val emus: List<EmuRevisado> = emptyList(),
    val emusRevisando: Boolean = false,
    val emusRevisado: Long = 0L,
    val emusDescarga: String? = null,
    val emusAvance: Float = 0f,
    val emusAuto: Boolean = true,
    val perfilOx: Float = 0.92f,
    val perfilOy: Float = 0.07f,
)

/** El inicio de sesión con Discord en curso: el código y el QR para el teléfono, o el error. */
data class LoginDiscord(
    val codigo: String = "",
    val url: String = "",
    val urlCompleta: String = "",
    val expira: Long = 0L,
    val error: String? = null,
) {
    val cargando get() = codigo.isBlank() && error == null
}

/** Un juego que se está abriendo: cuál, en qué pantalla y desde cuándo (para la animación de carga). */
data class CargaJuego(val clave: String, val displayId: Int, val inicio: Long)

/** Cuánto dura la pantalla de carga antes de abrir el juego (el fundido a negro termina justo ahí). */
const val CARGA_MS = 1700L

val Estado.estiloBarraArriba get() = extra.estiloBarraArriba
val Estado.estiloBarraAbajo get() = extra.estiloBarraAbajo
val Estado.accesosCentro get() = extra.accesosCentro
val Estado.vibracion get() = extra.vibracion
val Estado.desplegable get() = extra.desplegable
val Estado.desplegableSel get() = extra.desplegableSel

data class Estado(
    val navegacion: NavegacionEstado = NavegacionEstado(),
    val experiencia: Experiencia = Experiencia(),
    val perfilesVisuales: Map<String, Experiencia> = emptyMap(),
    val colorUniverso: Long = 0L,
    val coleccionVisual: String? = null,
    val fichaFijada: String? = null,
    val listo: Boolean = false,
    val configurado: Boolean = false,
    val tieneCarpeta: Boolean = false,
    val tieneMedia: Boolean = false,
    val escaneando: Boolean = false,
    val juegos: List<Juego> = emptyList(),
    val consolaSel: String = "todo",
    val juegoSel: String? = null,
    val oscuro: Boolean = true,
    val intercambiar: Boolean = false,
    val pantallaJuegos: String = "arriba",
    val modoPantallas: String = "una_negra",
    val modoElegido: Boolean = false,
    val dosDisponibles: Boolean = true,
    val sesion: Sesion? = null,
    val despierta: Boolean = false,
    val panel: Panel = Panel.NINGUNO,
    val indice: Int = 0,
    val seccion: Seccion = Seccion.PANTALLAS,
    val enOpciones: Boolean = false,
    val borrador: String = "",
    val pregunta: Boolean = false,
    val aviso: String? = null,
    val datos: Map<String, DatosJuego> = emptyMap(),
    val emuladores: Map<String, String> = emptyMap(),
    val intro: Boolean = true,
    val mostrarIntro: Boolean = true,
    val pasoTuto: PasoTuto = PasoTuto.BIENVENIDA,
    val tamTexto: Float = 1f,
    val musica: Boolean = true,
    val pista: String = "bisagra",
    val volumen: Float = 0.6f,
    val carpetaMusica: Uri? = null,
    val claveSgdb: String = "",
    val titulosBonitos: Boolean = true,
    val descarga: Descarga? = null,
    val aLaVista: Int = 0,
    val ports: List<String> = emptyList(),
    val apps: List<App> = emptyList(),
    val cargandoApps: Boolean = false,
    val android: List<String> = emptyList(),
    /** A qué estante se agregan las apps del panel: "ports" o "androidgames". */
    val appsDestino: String = "ports",
    /** Para qué es el cuadro de texto: "sgdb", "ia_clave_gemini", "titulo" o "notas". */
    val textoPara: String = "sgdb",
    val tema: String = Temas.PRINCIPAL,
    val temaFestivo: Boolean = false,
    val decoraciones: Boolean = true,
    val temasPropios: List<Tema> = emptyList(),
    val adornosPorTema: Map<String, String> = emptyMap(),
    val intensidadPorTema: Map<String, String> = emptyMap(),
    val decoracionAbierta: String? = null,
    /** Claves de otras IA en la nube: Gemini (Google) y ChatGPT (OpenAI). */
    val claveGemini: String = "",
    val claveOpenAI: String = "",
    /** Cuenta de RetroAchievements. */
    val usuarioRA: String = "",
    val claveRA: String = "",
    val perfilRA: cl.nikalbazu.diptico.data.PerfilRA? = null,
    val logrosFicha: cl.nikalbazu.diptico.data.LogrosJuego? = null,
    val cargandoLogros: Boolean = false,
    val errorLogros: String? = null,
    /** Conversación con el asistente. */
    val chat: List<MensajeChat> = emptyList(),
    val pensando: Boolean = false,
    /** DIPPO puede buscar guías en internet (cuesta un poco más de la clave). */
    val bisaWeb: Boolean = true,
    /** Motor de DIPPO: auto, local, gemini u openai. */
    val motorIA: String = "auto",
    val iaLocalLista: Boolean = false,
    /** DIPPO ofrece ayuda mientras juegas (aviso y burbuja). */
    val bisaEnJuego: Boolean = true,
    /** Burbuja flotante de DIPPO: abierta (ventanita) y con aviso. */
    val burbujaAbierta: Boolean = false,
    val burbujaAlerta: Boolean = false,
    /** La lupa está copiando la pantalla de arriba. */
    val lupaActiva: Boolean = false,
    /** Brillo de la pantalla atenuada mientras juegas (0.01 a 0.4; 1 = no atenuar). */
    val atenuacion: Float = 0.04f,
    /** Idioma de Díptico: es, en, pt, zh, ja. */
    val idioma: String = "es",
    /** Lo que se escribió para buscar un ajuste (en "Lo esencial"). */
    val buscarAjuste: String = "",
    /** Galería abierta: temas, musica o colores; y su pestaña. */
    val galeria: String = "temas",
    val galeriaPestana: Int = 0,
    /** Inicio con widgets: separación entre widgets y si se ve el saludo. */
    val huecoInicio: Int = 10,
    val saludoInicio: Boolean = true,
    val fiesta: Fiesta? = null,
    val ficha: FichaInfo? = null,
    val fichaDe: String? = null,
    val pestanaFicha: Int = 0,
    val cargandoFicha: Boolean = false,
    /** Fotos del juego para el carrusel de la ficha (arte propio, Wikipedia y libretro). */
    val fichaImagenes: List<cl.nikalbazu.diptico.data.ImagenWeb> = emptyList(),
    /** Opciones de internet para cambiar una imagen del juego. */
    val candidatos: List<cl.nikalbazu.diptico.data.ImagenWeb> = emptyList(),
    val candidatoPara: String = "portada",
    val buscandoCandidatos: Boolean = false,
    /** Pestaña de la tienda de imágenes y el nombre con que se buscó. */
    val fuenteImagen: String = "todas",
    val nombreImagen: String = "",
    val inicio: String = "heroe",
    /** Cómo abre Díptico: "igual", "caratulas", "widgets", "consolas" o "ultimo". */
    val arranque: String = "igual",
    /** Ventana con una pregunta importante (null = ninguna) y desde cuándo se mantiene A para confirmarla. */
    val dialogo: Dialogo? = null,
    /** La cortina de arriba: "avisos" (notificaciones, bajando por la izquierda) o "ajustes" (rápidos, por la derecha). */
    val cortina: String = "ajustes",
    /** Respaldo en Drive: dónde se guarda (vacío = sin elegir) y cuándo fue el último. */
    val respaldoNombre: String = "",
    val respaldoUltimo: Long = 0L,
    val dialogoMantener: Long = 0L,
    val widgets: List<Widget> = Widgets.porDefecto,
    val estiloIconos: String = "diptico",
    val iconosPropios: Map<String, String> = emptyMap(),
    val iconosVersion: Int = 0,
    val trabajos: List<Trabajo> = emptyList(),
    val relojGrande: Boolean = false,
    /** "estante", "cuadricula", "lista" o "carrusel". */
    val vista: String = "estante",
    /** Todas las apps de la consola (se cargan al abrir el cajón de apps), las fijadas y la pestaña elegida. */
    val appsTodas: List<App> = emptyList(),
    val appsFijadas: List<String> = emptyList(),
    val appsPestana: Int = 0,
    val cargandoTodas: Boolean = false,
    /** Dirección de la página de la consola para mandar una clave desde el teléfono (null = no está abierta). */
    val enlaceUrl: String? = null,
    /** Personalización de cada consola (id -> lo que se cambió) y la consola que se está editando. */
    val consolasPropias: Map<String, ConsolaPropia> = emptyMap(),
    val consolaEditando: String = "",
    /** Cómo se ven las consolas: "arriba" (pestañas), "lado" (columna), "rueda" (dial) o "sistemas" (carrusel y luego juegos). */
    val vistaConsolas: String = "arriba",
    val modoCarpeta: String = "ventana",
    val carpetasHorizontal: Boolean = false,
    val tamCarpetas: Float = 1f,
    /** En modo sistemas: true mientras se elige la consola (antes de entrar a sus juegos). */
    val enSistemas: Boolean = false,
    val tamJuegos: Float = 1f,
    /** "todos", "favoritos", "recientes", "mas" (más jugados) o "sinjugar". */
    val filtro: String = "todos",
    val antesDeOcultos: BibliotecaAntesDeOcultos? = null,
    /** "az", "recientes" o "tiempo". */
    val orden: String = "az",
    /** Tu orden de las consolas y, por consola ("todo" = todos), tu orden de los juegos. */
    val ordenConsolas: List<String> = emptyList(),
    val ordenPropio: Map<String, List<String>> = emptyMap(),
    /** Moviendo un juego de lugar con la cruceta. */
    val ordenando: Boolean = false,
    val busqueda: String = "",
    val formas: Map<String, FormaCfg> = emptyMap(),
    /** Encuadres propios de las imágenes ("clave|portada" o "clave|arte"). */
    val encuadres: Map<String, Encuadre> = emptyMap(),
    /** Encuadrando: qué imagen y cómo va quedando (se ve en vivo antes de guardar). */
    val encuadreDe: String = "",
    val encuadreBorrador: Encuadre = Encuadre(),
    /** Acercamiento lento en las portadas elegidas y en la imagen grande. */
    val zoomLento: Boolean = true,
    val paqueteSonidos: String = "tema",
    /** Juegos de PC agregados desde Díptico (Steam por su número) y lo último que se buscó en Steam. */
    val juegosPC: List<JuegoPC> = emptyList(),
    val resultadosSteam: List<JuegoPC> = emptyList(),
    /** Modo sobremesa (tele): "auto" (al conectar la tele), "si" o "no"; y la tele que se ve conectada. */
    val sobremesaModo: String = "auto",
    val teleConectada: String? = null,
    val sobremesaTam: Float = 1.2f,
    val sobremesaMargen: Int = 3,
    val sobremesaUna: Boolean = true,
    val sobremesaEfectos: Boolean = true,
    val sobremesaSonidos: Boolean = true,
    /** Botones extra (L4, R4…): qué tecla es cada uno y qué hace. Y si se está esperando que aprietes uno para aprenderlo. */
    val botonesExtra: List<BotonExtra> = BotonExtra.PORDEFECTO,
    val aprendiendoBoton: Int = -1,
    /** Navegar los widgets con la cruceta: cuál tiene el foco (-1 = ninguno, el control maneja el estante). */
    val widgetFoco: Int = -1,
    /** Cuándo se llegó a los widgets (para el recordatorio discreto de botones). */
    val avisoInicio: Long = 0L,
    /** Galería de cajas: para qué consola se está eligiendo la forma. */
    val galeriaConsola: String = "",
    /** Rendimiento al jugar: modo turbo, cerrar apps de fondo, no molestar y Díptico en reposo. */
    val turbo: Boolean = true,
    /** La barra flotante del inicio (arriba) está a la vista; se esconde sola salvo que [barraFija]. */
    val barra: Boolean = true,
    val barraFija: Boolean = true,
    /** Ajustes y estados nuevos agrupados aparte (Java no permite más de 255 datos en un solo constructor). */
    val extra: EstadoExtra = EstadoExtra(),
    /** Menú de ajustes simple: solo las secciones de siempre; las avanzadas viven en «Más ajustes». */
    val menuSimple: Boolean = true,
    val turboCerrarApps: Boolean = true,
    val turboNoMolestar: Boolean = false,
    val turboReposo: Boolean = true,
    val turboUltimo: String = "",
    /** Sticks: "dividido" (izquierdo juegos, derecho widgets), "invertido" o "clasico" (izquierdo = cruceta). */
    val sticks: String = "dividido",
    /** ¿En qué pantalla lo abro?: "juego" o "app:paquete" mientras se elige; la opción marcada y si se recuerda. */
    val donde: String? = null,
    val dondeSel: Int = 0,
    val dondeRecordar: Boolean = false,
    /** Tour de novedades de esta versión: la página que se ve (-1 = cerrado). */
    val novedades: Int = -1,
    /** true: el tour que se ve es el recorrido de la primera vez (no las novedades de la versión). */
    val recorrido: Boolean = false,
    /** Última versión cuyas novedades ya viste: el tour junta las de todas las versiones posteriores. */
    val novedadesDesde: String = "",
    /** Actualizaciones: la versión nueva encontrada, el avance de la descarga (-1 = sin descargar) y si se buscan solas. */
    val actualizacion: VersionNueva? = null,
    val descargaAct: Float = -1f,
    val actualizarSolo: Boolean = true,
    val buscandoAct: Boolean = false,
    /** Lo que DIPPO está haciendo mientras piensa ("Buscando en internet…"), para mostrarlo. */
    val pensandoQue: String = "",
    /** Cambia cuando un acceso del centro de control se enciende o apaga (para redibujarlo). */
    val centroVersion: Int = 0,
    /** Colecciones propias (id -> colección); se ven como widgets en el inicio. */
    val colecciones: Map<String, Coleccion> = emptyMap(),
    /** Cuentas y claves de más fuentes de imágenes (IGDB, ScreenScraper, RAWG, TheGamesDB). */
    val raspadores: cl.nikalbazu.diptico.data.Raspadores.Claves = cl.nikalbazu.diptico.data.Raspadores.Claves(),
    /** "¿Dónde quedaste?" al terminar de jugar: si se pregunta, la tarjeta abierta, la opción marcada y si se está grabando (desde cuándo). */
    val preguntarQuedaste: Boolean = true,
    val quedaste: Boolean = false,
    val quedastePregunta: Boolean = false,
    val quedasteSel: Int = 0,
    val grabando: Long = 0L,
    /** Mapas de los juegos (una imagen y dónde quedaste) y el que se está marcando. */
    val mapas: Map<String, MapaJuego> = emptyMap(),
    val marcandoMapa: String? = null,
    val pinX: Float = 0.5f,
    val pinY: Float = 0.5f,
    /** Para que la continuación sepa qué notas de voz existen sin leer el disco a cada rato. */
    val notasVoz: Set<String> = emptySet(),
    /** Qué imagen del juego se ve en grande en el inicio: "arte" (imagen grande) o "portada"; y la elegida por juego. */
    val imagenHeroe: String = "arte",
    val heroes: Map<String, String> = emptyMap(),
    /** En la consola "Todo": todas las cajas con la misma forma ("poster", "cuadrada") o cada consola la suya ("propia"). */
    val formaTodos: String = "poster",
    /** El widget abierto (su contenido) en Panel.WIDGET. */
    val widgetAbierto: Int = -1,
    /** Reloj: temporizador (cuándo termina y cuánto dura), cronómetro y cada cuánto recordar una pausa al jugar. */
    val temporizadorFin: Long = 0L,
    val temporizadorMin: Int = 10,
    val cronoInicio: Long = 0L,
    val cronoAcumulado: Long = 0L,
    val pausaCada: Int = 0,
    /** Sugerencias del widget "¿Qué juego hoy?" (cambian al pedir otras) y la frase extra elegida. */
    val sugeridas: List<String> = emptyList(),
    val fraseExtra: Int = 0,
    val editandoWidgets: Boolean = false,
    val widgetSel: Int = 0,
    /** Estudio de widgets: pestaña (0 widget, 1 agregar, 2 página) y si la cruceta está moviendo el widget. */
    val estudioPestana: Int = 0,
    val catalogoTemas: List<TemaComunidad> = emptyList(),
    val estudioMover: Boolean = false,
    /** En el editor de widgets: la cruceta elige widgets en el inicio ("grilla") o recorre el panel ("panel"). */
    val estudioZona: String = "grilla",
    /** Burbuja para agregar un widget: en qué celda se abrió (x, y) y cuál se está eligiendo. */
    val burbuja: Pair<Int, Int>? = null,
    val burbujaSel: Int = 0,
    val celdaCatalogo: Pair<Int, Int>? = null,
    /** Zoom de cada pantalla (1 = automático según su forma). */
    val zoomArriba: Float = 1f,
    val zoomAbajo: Float = 1f,
    val musicaTema: Boolean = true,
    val avisosEmergentes: Boolean = true,
    val carpetas: List<CarpetaJuegos> = emptyList(),
    /** En el panel de carpetas: índice de la carpeta a la que se le elige consola (-1 = ninguna). */
    val consolaPara: Int = -1,
    /** Pista que corresponde al tema en uso. */
    val pistaTema: String = "bisagra",
    /** Fondo de los botones: "liso", "degradado", "brillo" o "vidrio". */
    val efecto: String = "degradado",
    /** "auto", "alta", "equilibrada" o "ahorro". */
    val fluidez: String = "auto",
    /** Lo que eligió "auto" según la consola. */
    val fluidezDetectada: String = "alta",
    val sonidos: Boolean = true,
    /** Escribir con el teclado de Díptico, que aparece en la otra pantalla. */
    val tecladoPropio: Boolean = true,
    val teclaFila: Int = 2,
    /** Posición del cursor en el texto (-1 = al final) y el otro extremo de la selección (null = sin selección). */
    val cursor: Int = -1,
    val ancla: Int? = null,
    val teclaCol: Int = 0,
    val mayus: Boolean = true,
    val simbolos: Boolean = false,
    /** Minutos sin usar la consola antes del protector de pantalla (0 = nunca). */
    val protectorMin: Int = 5,
    val protector: Boolean = false,
    /** Grilla del inicio: columnas, filas y páginas. */
    val gridCols: Int = 6,
    val gridFilas: Int = 4,
    val paginas: Int = 1,
    val paginaInicio: Int = 0,
    /** Imagen o GIF de fondo del inicio. */
    val fondoInicio: String? = null,
    /** Bienvenida al encender: cuándo se mostró (0 = no está a la vista), y si es la versión breve. */
    val bienvenida: Long = 0L,
    val bienvenidaBreve: Boolean = false,
    /** Cuánto rato estuvo apagada la consola antes de esta bienvenida (milisegundos). */
    val ausencia: Long = 0L,
    /** Mensaje de continuación al encender en medio de un juego (0 = no está a la vista). */
    val continuacion: Long = 0L,
    /** "completa", "breve" o "no". */
    val bienvenidaModo: String = "no",
    /** Cómo te llama DIPPO (vacío = sin nombre). */
    val nombre: String = "",
    /** Díptico es la app de inicio de Android (el botón Inicio trae aquí). */
    val esInicio: Boolean = true,
) {
    val ordenApps get() = navegacion.ordenApps
    val appsMenu get() = navegacion.appsMenu
    val appsMenuIndice get() = navegacion.appsMenuIndice
    val appsMoviendo get() = navegacion.appsMoviendo
    val estanteAvanzado get() = navegacion.estanteAvanzado
    val clipRetoma get() = navegacion.clipRetoma
    val esperaRetoma get() = navegacion.esperaRetoma
    val retomaVideo get() = navegacion.retomaVideo
    val retomaVideoClave get() = navegacion.retomaVideoClave
    val retomaVideoFecha get() = navegacion.retomaVideoFecha
    val retomaApagadaEn get() = navegacion.retomaApagadaEn

    /** Conectada a la tele (o forzado en los ajustes): se usa el perfil de sobremesa. */
    val sobremesa: Boolean
        get() = configurado && (sobremesaModo == "si" || (sobremesaModo == "auto" && teleConectada != null))

    /** Todo Díptico vive en una sola pantalla (siempre durante el tutorial, y en la tele si así se eligió). */
    val unaPantalla: Boolean
        get() = !configurado || modoPantallas != "dos" || !dosDisponibles || (sobremesa && sobremesaUna)

    /** Cuando Widgets tiene el foco, nunca estamos «eligiendo consola»,
     * ni siquiera en Thor con dos pantallas. La biblioteca puede seguir montada
     * detrás, pero no recibe cruceta, L1/R1 ni el stick. */
    val eligiendoConsola: Boolean
        get() = enSistemas && vistaConsolas in Diptico.MODOS_ELEGIR && inicio != "widgets"

    /** En Colección viva la carpeta de la biblioteca no está visible bajo Widgets.
     * El modo clásico conserva su ventana y animación mientras se muestra el inicio. */
    val carpetaEnVentana: Boolean
        get() = vistaConsolas == "carpetas" && !enSistemas &&
            modoCarpeta != "completa" && sesion == null &&
inicio != "widgets"

    /** Fuera de una partida, texto arriba y entrada abajo, sin depender del rol intercambiado. */
    val textoSeparado: Boolean
        get() = !unaPantalla && sesion == null && (panel == Panel.PASO || panel == Panel.CLAVE)

    val textoSecreto: Boolean
        get() = panel == Panel.CLAVE && (textoPara == "sgdb" || textoPara == "discord_secreto" ||
            textoPara == "discord_webhook" || textoPara.startsWith("ia_clave") || textoPara == "ra_clave" ||
            (textoPara.startsWith("ras_") && textoPara != "ras_ssUsuario"))

    /** Tu espacio y las ventanas de widgets viven arriba físicamente, sin cambiar la preferencia de Inicio. */
    val widgetsFijosArriba: Boolean
        get() = !unaPantalla && sesion == null &&
            (inicio == "widgets" || editandoWidgets || panel == Panel.WIDGET || panel == Panel.ESTUDIO)

    /** Se está escribiendo con el teclado de Díptico. */
    val conTeclado: Boolean
        get() = tecladoPropio && (panel == Panel.PASO || panel == Panel.CLAVE)

    internal val biblioteca by lazy { IndiceBiblioteca.de(juegos) }
    val juegosPorConsola: Map<String, List<Juego>> get() = biblioteca.porConsola
    val juegosPorClave: Map<String, Juego> get() = biblioteca.porClave

    val consolasConJuegos: List<Consola> by lazy {
        val lista = Consolas.todas.filter { it.id in juegosPorConsola }
        val orden = ordenConsolas.withIndex().associate { (i, id) -> id to i }
        if (orden.isEmpty()) lista else lista.sortedBy { orden[it.id] ?: Int.MAX_VALUE }
    }

    /** Consolas que usan emulador (todas menos Ports). */
    val consolasEmu: List<Consola>
        get() = consolasConJuegos.filter { !it.sinEmulador }

    val pestanas: List<String> by lazy { (if (extra.carpetaTodos || consolasConJuegos.isEmpty()) listOf("todo") else emptyList()) + consolasConJuegos.map { it.id } }

    /** La selección y los paneles pueden cambiar sin volver a filtrar ni ordenar la biblioteca. */
    val visibles: List<Juego> by lazy { biblioteca.visibles(this) }

    val indiceSel: Int by lazy { visibles.indexOfFirst { it.clave == juegoSel }.coerceAtLeast(0) }
    val seleccionado: Juego? get() = visibles.getOrNull(indiceSel)
    val sinPortada: Int get() = biblioteca.sinPortada
}

/** Para buscar sin importar tildes ni mayúsculas. */
object Busqueda {
    internal val marcas = Regex("\\p{M}")

    fun normalizar(s: String): String =
        java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(marcas, "").lowercase()
}
