# Recuperación de Díptico 3.1 — candidata de validación

- Base exacta: `81680a07f1487263e8fafdc64863a19bf22815f2` (Díptico 2.2.3, release v2.0.1-beta.885).
- Archivo Origami: `archive/origami-3.0.7` (`619d103afffe765de96fe365ef335a5be8c5db9e`).
- Este árbol recupera Colección viva, Tu espacio, DIPPO, iconos, temas, mando y las dos variantes Android originales. No mezcla Biomeria ni incorpora el diseño Origami.
- El paquete oficial permanece `cl.nikalbazu.diptico`. Almacen.kt tiene el mismo blob en ambas bases, pero eso no demuestra compatibilidad de todos los datos.
- El canal futuro usa exclusivamente etiquetas `diptico-v3.1.0-beta.N` con APK `Diptico-v3.1.0-beta.N.apk` y `Diptico-v3.1.0-beta.N-movil.apk`. Las candidatas RC y Origami nunca se ofrecen automáticamente. El retorno desde instalaciones viejas requiere instalación manual respaldada; no crear etiquetas puente que actualicen por sorpresa.
- CI genera artefactos de prueba. Una candidata firmada requiere ejecución manual con preparar_firma, verifica la huella de distribución y usa el mismo número monotónico de la compilación, superior a 943. No se publica en Releases por este flujo.
- No desinstalar la versión actual para instalar una copia sin firma oficial.

## Validación obligatoria antes de fusionar/publicar

1. Ejecutar pruebas JVM y compilar APK completa y móvil; revisar informes y firma de cada APK.
2. Hacer respaldo verificable de ajustes, biblioteca, colecciones, estadísticas, notas, medios y partidas del emulador; no publicar credenciales.
3. En dispositivo de prueba, instalar sobre Díptico 2.2.3 y sobre Origami 3.0.7 por separado, con APK firmado y versionCode superior. Comparar datos antes/después, verificar permisos SAF y regresar de manera segura si hay una falla. No intentar un downgrade directo.
4. Probar AYN Thor con mando, ambas pantallas, suspensión y retorno al juego; probar móvil/una pantalla, widgets, DIPPO y emuladores.
5. Verificar que el canal de actualización no muestra Origami, RC, borradores ni APK de otra variante.
6. Solo después de la aprobación explícita, preparar notas y tour de novedades, publicar release firmado, adaptar enlaces públicos y considerar renombrar el repositorio. Sin force push.

## Preservación

No ejecutar las automatizaciones históricas de eliminación de ramas/releases. En la rama recuperada quedan convertidas en inventarios de solo lectura. El repositorio Biomeria-Launcher permanece independiente.
