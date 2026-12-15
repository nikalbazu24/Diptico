# Memoria del proyecto Díptico (para Claude)

Léeme al empezar. Corta a propósito: el detalle de cada versión vieja está en [docs/historial-claude.md](docs/historial-claude.md)
(búscalo con grep, no lo leas entero). Reglas para todos los agentes en [AGENTS.md](AGENTS.md).

## Quién y cómo

- Dueño: Nicolás (Nikalbazu24), psicólogo escolar en Chile, no programa. Hablarle en español de Chile, cercano («hno»), sin jerga.
- Claude decide como programador experto; Nicolás da ideas y aprueba diseños. Diseño nuevo = boceto interactivo ANTES de programar.
- Al empezar cada encargo: decir en una línea qué modelo conviene (Opus diseño/errores difíciles/rendimiento/versiones grandes;
  Sonnet cambios acotados, textos, traducciones) y esperar si conviene cambiar.
- Cada versión: publicarla enseguida en Releases (main) con reporte de cambios detallado (agregado, corregido, cambiado,
  quitado y qué probar en la Thor). Reportes de fallas automáticos a su Drive (ya funciona, ver «Fallas»).
- Bitácora (Claude Docs): https://claude.ai/artifact/MQBZXqQ8q4CcddJK4j1hBy

## Repositorio, CI y publicación

- `Nikalbazu24/diptico-frontend` (público). Ramas `fix/**` compilan y prueban; `main` publica `v2.0.x-beta.<run>` firmada
  (solo APK de consolas, `Origami-v<n>.apk`). Las notas de la beta salen de `docs/novedades-beta.md`.
- El `ID` de `estado/Novedades.kt` debe cambiar en cada publicación (si no, el CI falla a propósito).
- Sin Android SDK ni Maven en la sesión: se compila SOLO en GitHub Actions (~4 min compilar+probar, ~10 con fotos).
  Errores: `gh run view <id> --log-failed | grep " e: "`.
- Fotos de pantallas (Roborazzi, `Capturas.kt`): solo se sacan con `[capturas]` en el mensaje del commit, en la rama
  `fix/revision-capturas` o a mano; quedan en el borrador `revision-capturas` (zip). Bajar con
  `gh api -H "Accept: application/octet-stream" repos/Nikalbazu24/diptico-frontend/releases/assets/<id>`.
- Ramas viejas: el proxy de la sesión no deja borrarlas; Nicolás usa el botón Actions › «Borrar ramas viejas»
  (`borrar-ramas.yml`, escribir BORRAR; deja solo `main`).
- Kit de Discord: no va en el repo (licencia); el CI lo baja del borrador privado `kit-discord`. Sin él compila igual.
- Commits terminan con las líneas `Co-Authored-By` / `Claude-Session` que indique el sistema.

## Cómo está armado (Kotlin + Compose, paquete `cl.nikalbazu.diptico`)

- UN SOLO DISEÑO: **Origami** (desde la 3.0.2, 15 dic 2026: `origamiUI()` siempre es true, también en pruebas; se borraron
  ~7.300 líneas de la interfaz vieja y sus pruebas: Capturas, Tour, Recorrido, EditorWidgets, WidgetsAdaptables, Revision153).
  Lo que queda de Colección viva son piezas (LienzoBoceto, colores `origamiColeccion()`). Herramienta de limpieza: grafo de
  declaraciones de ui/ alcanzables desde el manifiesto, estado/ y las pruebas (ver «Herramientas de la sesión»).
  - `ui/Raiz.kt` arma cada pantalla. Sin ventanas: `InicioDeslizable` (Tu espacio ↔ portada) arriba y en una pantalla;
    abajo `PantallaInferior` → `EspacioAbajoCV` / `CarpetasAbajoCV` / `ColeccionAbajo`; mientras juegas `EnJuego`.
  - Con una ventana abierta: arriba `PantallaSuperior` (paneles, y de fondo la misma portada CV), una pantalla `PantallaUnica`.
  - Piezas CV: `ColeccionBase.kt` (`LienzoBoceto`: 1 unidad = 1 px del boceto), `ColeccionInicio.kt`, `ColeccionCarpetas.kt`,
    `EspacioCV.kt`, `ConsolaCV.kt`, `MenuWidgetCV.kt`, `IconoCarpetaCV.kt`, `Caja3D.kt` (caja con perspectiva real).
- Estado: `estado/Diptico.kt` (objeto `Diptico`, `StateFlow<Estado>`). `Estado` llegó al límite de 255 datos de Java:
  lo nuevo va en `EstadoExtra` (`e.extra.x`). Las funciones nuevas van como extensiones `fun Diptico.x()` en archivos
  `estado/Diptico*.kt` (fuera de `estado` hay que importar `cl.nikalbazu.diptico.estado.*`). No hacer crecer `Diptico.kt`.
- Mando: `estado/Teclas.kt` (todo con mando y con dedo). **Sin combinaciones de botones** (pedido de Nicolás, 30 nov):
  cada botón hace una sola cosa; se permite mantener un botón solo (Start = centro de control, Select = intercambiar, B = saltar recorrido).
- Ajustes: «Lo esencial» primero (`seccionesMenu`) + `GRUPOS_AJUSTES` (8 secciones con submenús); toda `Opcion` lleva `ayuda`.
  No dejar opciones que no hagan nada.
- Almacén (`data/Almacen.kt`): ajustes en SharedPreferences; **biblioteca y medios en archivos** `filesDir/almacen/*.json`
  (se migran solos); claves de cuentas cifradas con Android Keystore (`data/Cifrado.kt`, prefijo `enc1:`).
- Respaldo: `estado/Respaldo.kt` (lo nuevo que se guarde debe entrar). Imágenes: `ui/Imagenes.kt` (caché propia, reducir siempre).
- 2.1: widget «seguir» (`ui/WidgetsVivos.kt`), control desde el teléfono (`estado/ControlRemoto.kt`, servidor local con
  código secreto), compartir colección (`estado/CompartirColeccion.kt`, MediaStore Descargas), música completa descargable
  (`audio/MusicaCompleta.kt`; las partes viven en `recursos/musica/` del repo y se bajan de raw.githubusercontent), colores
  de consola (`extra.colorConsola`), transiciones comunes (`ui/Transiciones.kt`). Los datos (`Estado`, `EstadoExtra`,
  enums, `Opcion`, `Widget`) viven en `estado/DipticoDatos.kt`.
- Sonidos: `audio/Sonidos.kt` (no repite un sonido a <70 ms, salvo jugar/encendido/aviso). Los cambios de estado que
  se ven suenan solos desde `estado/SonidosDeCambio.kt` (llamado en `Diptico.actualizar`): al agregar una ventana o
  vista nueva, sumarla ahí en vez de poner `Sonidos.x()` en cada botón.
- Errores atrapados: `Fallas.anotar(ex)` (queda en el próximo reporte; nunca `catch {}` vacío fuera de audio/retoma/lupa).
- Fallas: `estado/Fallas.kt` → Apps Script de Nicolás (`REPORTES_URL` en `app/build.gradle.kts`) → carpeta de Drive
  «Díptico · Reportes de fallas». Con API 30+ también arma informe de caídas nativas/ANR (`revisarSalidaAnterior`).
- Lanzador: `emu/Lanzador.kt` + `assets/sistemas.json` (reglas estilo ES-DE; editado a mano, ojo si se regenera).
  Integraciones: `estado/Integraciones.kt` (PokeDaisy, Peanuts Native, Biomeria), `estado/Nativos.kt` (Switch 2 y ports),
  `estado/EmuladoresAlDia.kt` (actualizador de emuladores).
- Fan games (consola `rpgmaker`, carpetas con Game.ini): **Navia XP** (`com.naviaxp`, de ziksanchez; Gahvoria se quitó en la 2.1).
  Se abre `LauncherEntryActivity` con VIEW + extra `shortcutGamePath` = ruta real de la carpeta; Navia XP solo abre juegos
  que ya están en SU biblioteca (compara la ruta exacta). Regla `NAVIA-XP` en `assets/sistemas.json`.
- DIPPO (asistente, pulpito de luz): `ui/Dippo.kt`, `bisa/` (paquete con el nombre viejo), IA local MediaPipe (`IALocal.kt`)
  o nube. Recorrido de la primera vez: `ui/RecorridoDippo.kt` + `estado/RecorridoVivo.kt` (17 pasos; se salta con «Saltar»
  o manteniendo B). Guía de botones: Ajustes › Controles (`Diptico.mostrarGuiaBotones`).
- Traducciones: `assets/idiomas/*.json` desde `herramientas/textos.py` + `herramientas/traducir/extrasNN.tsv`.
- Herramientas de la sesión (no van al repo): borrar código sin uso buscando declaraciones de nivel superior y miembros
  de `object` sin referencias (contar referencias SIN textos ni comentarios, pero CON las expresiones `${…}`; proteger
  `@JvmStatic`/`external`/nombres usados desde `app/src/main/cpp`).

## Equipos

- AYN Thor (dos pantallas, la principal de Nicolás), AYN Odin 2 Portal (una pantalla), teléfonos (APK `-movil`, siempre
  acostado) y Android TV (banner + LEANBACK). Solo arm64, Android 10+.

## Limpieza total (30 nov 2026, Opus, rama `fix/limpieza-total`)

- Un solo diseño, fuera Liquid Glass, vitrina vieja, editor «Lugar en la vitrina», inicios viejos de una pantalla y ~4.700
  líneas sin uso. Fuera de Ajustes todo lo que ya no tenía efecto. Start + R3 vuelve a abrir las apps en la colección.
- Hecho después: traducciones (2.1.1), música completa descargable (2.1) e IA local descargable (2.2, ver abajo).

## 2.2 · Fluidez y APK liviano (1 dic 2026, Opus, rama `fix/fluidez-2.2`)

- Medición pasiva: `BaseActivity.medirCuadros` (FrameMetrics) → `estado/Fluidez.kt` por pantalla y vista; se manda solo
  con Ajustes › Sistema › Enviar informe de fluidez (sin medidor). Pedirle a Nicolás ese informe ANTES de optimizar más.
- Celdas de listas como composables propios que reciben solo (juego, elegido): `CeldaRejillaCV`, `FilaListaCV`,
  `CeldaCarruselCV`, `PildoraConsolaCV`, `CeldaCarpetaCV` (con un `eCarpetas` recordado). Así al mover se redibujan dos.
- Motor de MediaPipe fuera del APK: `recursos/motor-ia/` (+ huella en BuildConfig), puente vacío
  `app/src/main/ia-puente/` que Gradle pone en su lugar tras `merge*NativeLibs`, y `estado/MotorIA.kt` lo baja y hace
  `System.load` antes de crear la IA. Si se sube `tasks-genai`, poner el motor nuevo en `recursos/motor-ia/`.

## Origami ES la app oficial (desde el 14 dic 2026, pedido de Nicolás: «súbelo a main, reemplaza todo»)

- `main` publica Origami: la compilación release tiene `BuildConfig.ORIGAMI = true` siempre; la debug (pruebas) sigue con
  la interfaz de siempre para que las pruebas viejas valgan (las de Origami usan `OrigamiPrueba.activo`).
- Mismo identificador `cl.nikalbazu.diptico` y misma firma: se instala ENCIMA de Díptico y conserva todo. Numeración: la
  primera en main fue **Origami 3.0.0** (etiqueta `v3.0.0`, más un puente `v2.0.1-beta.N` con el mismo APK para las copias
  2.x); luego `3.0.1-beta.N`. El actualizador acepta `2.0.N-beta.N` y `3.0.N-beta.N`. `BuildConfig.APARTE` = la app experimental aparte (`-Porigami=true`, id `.origami`, tags alfa).
- Sin APK de celular: main publica solo `Origami-v<n>.apk`. Notas en `docs/novedades-beta.md`.
- 3.0.7 (15 dic): en la Thor (`LocalThorArriba`) arriba no se repite lo que está abajo: sin barra de vistas/filtros ni
  «‹ Universos/Colecciones», sin botones de la ficha, y Estudio/Sistema sin riel (escenario centrado). El foco del mando en esas
  barras se marca abajo (`FichasCompa(enfocada)`, `RejillaToques(foco)`).
- 3.0.6 (15 dic): Y corto = editor del juego (mantener Y = menú DIPPO; mantener Start = perfil). Sin botón «Editar juego»
  arriba. Editor: pasos 1·2·3 y galería de tus fuentes (`EditorJuego.buscarGaleria/usarDeGaleria`, `Diptico.candidatosEditor`,
  zona "galeria"). Fiestas: `OrigamiFechas.fondo()` cambia `OrigamiEstilo.colorFondo` (Navidad azul); nieve suave; cinta al
  lado del logo.
- 3.0.5 (15 dic): formatos de imagen por juego (`estado/Marcos.kt`: Inicio, Cine, Galería, Ficha, Portada, Logo; cada
  uno con fuente y encuadre libre x/y sin límite, zoom 0,1–6, giro, brillo, espejo, relleno; guardado en prefs «marcos»;
  dibujo `ui/OrigamiMarcos.kt` `ImagenMarco`). Editor del juego con pestañas Imágenes/Datos (`EditorJuego` +
  `teclaEditorJuego` antes que los paneles). Cine a pantalla completa (`CinePleno`, Estudio › Fondo de Cine). Abajo según
  la sección (`CompaSeccion`, `CompaFicha`). DIPPO de papel (`ui/Dippo.kt` dibujarDippo nuevo + `estado/DippoEstilo.kt`,
  Estudio › Look de DIPPO). Partículas por fecha (`ParticulasFiesta`, `efectoDe`). Perfil en hoja (`EditorPerfil.kt`) y
  personajes de papel (mismos ids). Carpetas: `OrigamiSec.salirAdentro/alSalirDeSeccion/alRaiz` + `aPorU/aPorC`.
- 3.0.4 (15 dic): pantalla de abajo atenuada mientras juegas (`ReposoEnJuego`: logo grande o nombre, hora y tiempo en chico,
  5 rápidas: Mi paso, Guías, Mapa, Grabar, Más). `Diptico.despertar()` no vuelve a atenuar mientras `usandoAbajo(e)` (panel,
  diálogo, teclado, cajón Más vía `despiertaPorUI`). Grabar: `estado/Grabador.kt` + `grabar/` (MediaProjection + MediaRecorder,
  sonido del juego con AudioPlaybackCapture → AAC, unidos con MediaMuxer → Películas/Origami). Editor del juego:
  `Diptico.abrirEditorJuego(clave)` = Panel.FICHA pestaña 3 + `extra.editorJuego`, dibujo `ui/OrigamiEditorJuego.kt`
  (opcionesFicha() pestaña 3); botones grandes en la compañera. Ojo: `abrirFicha()` sin sesión manda a la ficha de papel.
- 3.0.3 (15 dic): en la Thor, ARRIBA va Origami ENTERO como una pantalla (MainActivity → `Raiz(e.copy(dosDisponibles = false),
  Rol.UNICA)` con `LocalThorArriba`) y ABAJO la compañera `ui/OrigamiCompania.kt` (lienzo 1240×1080 = proporción real: juego
  elegido + 6 atajos + teclado + cerrar/responder lo abierto). Sin juego no se intercambian pantallas. Pedido de Nicolás:
  «considera siempre las proporciones de las pantallas de la Thor» (arriba 16:9, abajo ~1,15:1).
- 3.0.2 (Origami completo, reemplazado en parte por 3.0.3): en la Thor lo que se lee va ARRIBA (Inicio con botones y recientes, `PANELES_SOLO_ARRIBA`:
  Buscar, Apps, Mi paso, Clave, Carpetas, Estadísticas, Ports, Estudio; preguntas; ventanas DIPPO/perfil) y abajo pestañas,
  atajos y TECLADO. Ventanas nativas en `ui/OrigamiVentanas.kt` (Buscar, Apps, Paso, Diálogo, Aviso, Carga, ¿Dónde
  quedaste?, Retoma, ¿Dónde lo abro?, Partida en curso). El menú de ajustes viejo no existe: `abrirMenu`/Panel.MENU → Sistema
  (`OrigamiSec.abrirEnSistema`, `sisOtra`); Sistema oculta lo que no aplica (`OrigamiSec.NO_ORIGAMI`). Fechas especiales:
  `estado/OrigamiFechas.kt` + `ui/OrigamiFechasUI.kt` (calendario de `Temas.kt`, Estudio › Fechas especiales). Sonidos de
  papel `res/raw/sfx_o_*.ogg` (prefijo "o_"). Fotos de Origami en el CI: `[origami]` en el mensaje del commit.

## Origami (historia: antes Díptico ORIGAMI; rama `experimental/origami`)

- Nueva generación visual aprobada por Nicolás: prototipo «Díptico ORIGAMI · Prototipo del Home»
  (https://claude.ai/artifact/S2JVHfwBmEGsMSrqnHZiqz). Pestañas de papel plegado (6: sin DIPPO —su menú se abre
  manteniéndolo o con Y mantenida— y sin Archivo —los juegos de cada consola van dentro de Universos—), escenario editorial con Art Composer, carrusel de recientes y «Tu espacio» como
  segundo pliego del Inicio. Thor: arriba CANVAS (escenario o Tu espacio), abajo CONTROL.
- Es OTRA app («Origami», `cl.nikalbazu.diptico.origami`): `-Porigami=true` o `DIPTICO_ORIGAMI=true` →
  `BuildConfig.ORIGAMI`. Nunca se fusiona sola con main. CI `origami.yml` (rama `experimental/origami`): pruebas con la
  compilación oficial, compila y deja UNA prerelease `origami-v3.1.0-alfa.N` con APK y `Fotos-ORIGAMI-*.zip`.
  Notas: `docs/origami/novedades.md`. El actualizador de ORIGAMI solo ve sus tags.
- Identidad aprobada: Origami, dos hojas facetadas con reverso naranja. Marca común en `MarcaLogo`, recursos Android y `docs/img/origami-icon.svg`. `Idioma.nombreApp` y `Idioma.marca` actualizan la presentación sin modificar los identificadores de compatibilidad.
- Código: `estado/Origami.kt` (foco, pestañas, Tu espacio, menús de papel, DIPPO y el mando `Origami.tecla`; el estado
  vive en `Origami.vista`, NO en Estado), `ui/OrigamiBase.kt` (colores, letras Space Grotesk/Manrope/IBM Plex Mono con
  licencias en `assets/licencias/fuentes-origami.txt`, papel, íconos, DIPPO, notas y menús), `ui/OrigamiArte.kt`
  (Art Composer: B arte, C portada, D paisaje de papel + grulla; A personaje recortado pendiente), `ui/OrigamiInicio.kt`
  (OrigamiUnica/Arriba/Abajo), `ui/OrigamiEspacio.kt`. Raiz elige ORIGAMI en «inicio» y «origamiAbajo».
  Pruebas y fotos: `OrigamiTest` (fotos `origami_*.png`).
- Fase 5 HECHA (alfa 5, 14 dic 2026): `estado/OrigamiSecciones.kt` (`OrigamiSec`, vista propia: Universos con 5 vistas,
  Colecciones, Actividad, Estudio, Sistema y ficha), `ui/OrigamiSecciones.kt`, `ui/OrigamiFicha.kt` (datos de origen con
  `data/Origen.kt` → Wikidata, caché en `filesDir/origen`), `estado/OrigamiEstilo.kt` (Origami Studio, claves `origami*`),
  introducción `estado/OrigamiIntro.kt` + `ui/OrigamiIntro.kt` (se ve una vez: `origamiIntroVista`). DIPPO fijo abajo a la
  izquierda en todo espacio. Sin APK de celular en ORIGAMI. Pendiente: nivel A del Art Composer.
- Nombres de marca: Origami Studio, Origami Dual, Origami Art Composer, Origami Fold; DIPPO es la mascota. `Idioma.marca`
  cambia «Díptico» a «Origami» solo en lo que se muestra (rutas y carpetas quedan igual).
