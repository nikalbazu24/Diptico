# Refinamiento para Thor — candidata privada

Base: candidata firmada 945 (43a320b12211f188d35f537de5a7efd0144fb091), probada físicamente por Nicolás. Issue #74.

- Transiciones de inicio y espacios: guardar distribución antes de salir; restablecer estados de ambos editores, selección y paneles. No borrar widgets.
- Configuración inicial: los dos sticks siguen la cruceta, independientemente del modo configurado.
- Iconos de 12 píxeles, personajes de 16 píxeles y familias de consola originales; conservar logo y mascota, identificadores guardados y estilos alternativos.
- Contraste mínimo objetivo 4.5:1 para texto sobre fondos de temas integrados, muestras de tema auténticas y selección de personaje individual.
- Menú de acceso rápido simplificado, perfil único, categorías y búsqueda; evitar submenús anidados.
- Biomeria independiente: no sincronizar ni mostrar su catálogo sintético como emulador, no borrar datos previos ni tocar su repositorio.

## Validación

CI ejecutará los tests existentes, RefinamientoThorTest y capturas de configuración/perfil/ajustes. La compilación firmada solo genera artefactos privados y comprueba el certificado de ambas variantes. No hay publicación ni fusión automática.

Antes de distribuir: instalar sobre la 945 sin desinstalar y con respaldo; comprobar biblioteca/preferencias, navegar ambas pantallas varias veces, editar widgets y volver al inicio por toque y gatillo, probar mandos en configuración inicial de una instalación de prueba, revisar Nieve y otros temas, iconos y legibilidad en las dos pantallas físicas. No se considera verificado en hardware hasta que Nicolás lo confirme.
