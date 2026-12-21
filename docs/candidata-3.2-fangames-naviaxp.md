# Díptico 3.2.0-rc.954 · Fangames, Navia XP y widgets de Rissho

Rama: `feat/fangames-naviaxp-widgets` (sale de `feat/widgets-rissho` = `feat/identidad-esmeralda-marfil`, e0f010a).
Compilación: GitHub Actions #954, `3.2.0-rc.954`, firmada con la firma de distribución (huella verificada por el CI).
No se publicó en Releases ni se tocó `main`.

## Auditoría de partida

- La rama más avanzada era `feat/widgets-rissho` (idéntica a `feat/identidad-esmeralda-marfil`). Ya contenía
  `recovery/diptico` (Díptico 2.2.3 restaurado), refinamiento Thor (#74, #76), personalización con sticks (#78),
  widgets fijos arriba (#80) y Esmeralda/Marfil (#82).
- La 952 falló; la 953 (3.1.0-rc.953) fue la última buena. Esta es la 954.
- `feat/widgets-rissho` todavía no tenía código de widgets de Rissho.

## Cambios

### Agregado
- Seis geometrías de Rissho (Redondeada, Redonda, Píldora, Gota, Hoja, Recta), sacadas de `FormaPieza` en
  nikalbazu24/Rissho (repositorio propio, sin problema de licencia). Mismas proporciones sobre el lado menor.
- Los 8 colores de Rissho en la paleta del widget.
- Estilos de datos de Rissho: Tiempo jugado (Número, Anillo, Barra, Barras) y Batería (Número).
- Plataforma **Fangames** (antes «RPG Maker»; mismo id `rpgmaker`, así no se pierden juegos ni ajustes).
- Arquitectura de motores de fangames (`emu/MotoresFangames.kt`) y proveedor **Navia XP**.
- Aviso de fangames repetidos al actualizar la biblioteca.
- Detección también con Game.rgssad / .rgss2a / .rgss3a.

### Cambiado
- En el editor de widgets, «Esquinas» pasa a «Geometría». El editor es el mismo de Díptico.
- El aro del widget enfocado va por dentro y el widget ya no crece al enfocarlo: no tapa a los vecinos.
- Lanzar un fangame revisa antes: Navia XP instalado, versión, permiso de la carpeta, que la carpeta exista y que
  tenga ruta real. Cada caso tiene su mensaje con la solución.

### Migración
- Widgets guardados sin forma: «Rectas» (radio ≤ 6) → Recta; el resto → Redondeada. Se conservan posición, página,
  tamaño, estilo, color, transparencia, variante y escala. Los perfiles visuales también guardan la forma.

## Navia XP: lo verificado (APK oficial 0.2.5, versionCode 20)

- Paquete `com.naviaxp`; firma SHA-256 `4564a43a…29f7`, igual a la de su README.
- Única pantalla exportada: `com.hatkid.mkxpz.launcher.LauncherEntryActivity` (solo MAIN/LAUNCHER; sin esquemas
  URI ni enlaces profundos).
- Acepta los extras `shortcutGamePath` y `shortcutGameId` (los de sus accesos directos) y abre el juego cuyo `path`
  es IGUAL a la ruta (`File.getPath()` de la carpeta, p. ej. `/storage/emulated/0/Fangames/Juego`).
- Si el juego no está en su biblioteca muestra «el juego ya no está». No hay interfaz pública para agregar juegos
  desde otra app: `LauncherBridge` solo conversa con `com.fangamelauncher.app`; los accesos directos fijados solo los
  lee el launcher predeterminado.
- Lee rutas reales (READ_EXTERNAL_STORAGE + MANAGE_EXTERNAL_STORAGE).

## Informe de pruebas

| Prueba | Tipo | Resultado |
| --- | --- | --- |
| 21 suites existentes (perfiles, navegación, estabilidad, Thor, identidad…) | Simulada (Robolectric, CI) | Pasan |
| Editor de widgets (gestos) | Simulada (CI) | Pasa |
| `FangamesNaviaWidgetsTest` (11 pruebas: migración, formas, Fangames, repetidos, ruta, orden, sin Navia XP, versión, instalado, carpeta) | Simulada (CI) | Pasan |
| Compilación release + firma de distribución | Real (CI) | OK |
| Manifiesto y código de Navia XP 0.2.5 | Real (APK oficial) | Verificado |
| Abrir un fangame con Navia XP instalado | Física | **Pendiente en la Thor** |
| Navia XP en la pantalla elegida / volver a Díptico | Física | **Pendiente en la Thor** |
| Formas, aro interior y estilos nuevos en pantalla | Física | **Pendiente en la Thor** |
| Actualizar encima de la 953 sin perder datos | Física | **Pendiente en la Thor** |

No hubo ADB ni equipo físico en la sesión.

## Instalar y actualizar

1. Bajar el artefacto `Diptico-APK` de la compilación #954 en Actions y descomprimirlo.
2. Instalar `Diptico-v3.2.0-rc.954.apk` encima de la versión actual (misma firma, número mayor).

## Limitaciones pendientes

- Navia XP solo abre juegos que ya agregaste en su biblioteca (una vez por juego).
- El juego debe estar en la memoria interna o la SD; Descargas, nube o USB no tienen ruta real.
- Volver a un fangame ya abierto vuelve a pedirle el juego a Navia XP; no se puede controlar su interfaz.
- Textos nuevos todavía sin traducir a inglés, portugués, japonés y chino.
- Las «Barras» de Tiempo jugado muestran tus 7 juegos más jugados: Díptico no guarda el tiempo por día.
- Las novedades dentro de la app no se actualizaron (se hace al publicar en main).
- JoiPlay y Kirin: la arquitectura está lista, pero no se agregan hasta verificar sus APK oficiales.
