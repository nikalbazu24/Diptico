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

- Repo `nikalbazu24/Origami` → Nicolás lo renombra a `Diptico` (el actualizador usa `Diptico-frontend`, que redirige). Ramas: `main`
  y `feat/fangames-naviaxp-widgets`. `main` publica sola `diptico-v3.2.0-beta.<run>` firmada (APK consolas + `-movil`); el
  actualizador SOLO acepta etiquetas `diptico-v…`. La rama de trabajo deja su APK en el borrador privado `candidata-3.2`.
  Notas de la beta: primer bloque de `docs/novedades-beta.md`. Limpieza: Actions › «Limpiar Origami» (escribir BORRAR).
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

- UN SOLO DISEÑO: **Colección viva** (desde el 30 nov 2026 no hay interruptor ni diseño viejo).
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
- Ícono (21 dic 2026): «D partida» con corte redondeado, negro/marfil/coral (`#0B0B0C`, `#4A4A4D`, `#FF5A36` sobre `icono_fondo` `#F5F5F2`). Vectores `ic_launcher_foreground`, `ic_launcher_monocromo` (Android 13) e `ic_splash` (pantalla de carga, colores claros); el banner de TV usa el foreground. Boceto: artefacto «Díptico · Bocetos de ícono (ronda 2)».
- 3.2 (20 dic 2026): widgets con 6 formas de Rissho (`ui/FormasWidget.kt`, `Widget.forma`, migración desde `radio`), aro de foco
  por dentro, demo en el tour (`ui/DemoWidgets.kt`); motores de fangames en `emu/MotoresFangames.kt`; lista en `docs/emuladores-compatibles.md`.
- Fangames (consola `rpgmaker`, carpetas con Game.ini): **Navia XP** (`com.naviaxp`, de ziksanchez; Gahvoria se quitó en la 2.1).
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

## Rediseño Bisagra (22 dic 2026, Opus, rama `diseno/bisagra`, app de prueba aparte; no fusionar ni publicar sin permiso)

- Interruptor: `e.extra.bisagra` (`bisagraActiva(e)`); apagado, todo sigue como en 3.2. Bocetos: «Bisagra» y «Bisagra en la Odin 2 Portal».
- Piezas: `ui/BisagraBase.kt` (letra, color, formas), `BisagraInicio.kt` (dos pantallas), `BisagraUnica.kt` (una pantalla: la bisagra es una línea
  a `UNION_UNA` del alto que sube o baja), `BisagraVentanas.kt` (Ajustes, Personalizar, Opciones, Temas y menú de DIPPO), `BisagraPerfil.kt`,
  `BisagraConfig.kt`, `BisagraIntro.kt`, `BisagraEfectos.kt` + `BisagraPintor.kt` (15 temas; `union` = altura de la bisagra en una pantalla).
- Estado: `estado/DipticoBisagra.kt` (`menuDippo`, `perfilSec`, `perfilSel`). Las ventanas usan las mismas `Opcion` de siempre.
- Mando: mantener L3 = menú de DIPPO; en el perfil L1/R1 secciones; en Ajustes ← → recorre los lomos y ↓ entra. Y en tus juegos = Opciones; en la ficha = Editar caja.
- Fotos: `CapturasBisagra.kt` (`u_*` = una pantalla, `t_*` = ventanas en la Thor). Quedan en el borrador privado `prueba-bisagra`.
