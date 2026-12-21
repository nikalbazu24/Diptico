# Díptico 3.2 beta — Fangames, Navia XP y formas de Rissho

- **Cambiado · Ícono nuevo:** la D partida en dos (como las dos pantallas de la Thor), en negro, marfil y un hilo de coral. Cambia en el lanzador, en la pantalla de carga, en el banner de Android TV y en el ícono con tema de Android 13 (de un solo color).
- **Agregado · Seis formas para tus widgets:** Redondeada, Redonda, Píldora, Gota, Hoja y Recta, con las mismas proporciones de Rissho. Se eligen en el editor de widgets › Geometría (antes «Esquinas»). El editor sigue siendo el de Díptico.
- **Agregado · Colores y estilos de Rissho:** los ocho colores de Rissho en la paleta del widget; Tiempo jugado en Número, Anillo, Barra o Barras (tus 7 más jugados) y Batería en Número.
- **Agregado · Demostración de widgets:** al actualizar, el recorrido de novedades muestra widgets de muestra que pasan por las seis formas y por los estilos nuevos.
- **Agregado · Plataforma Fangames:** la consola de RPG Maker ahora se llama Fangames (tus juegos y ajustes siguen igual). Detecta Game.ini y los archivos de RPG Maker XP, VX y VX Ace, y avisa si hay fangames repetidos en dos carpetas.
- **Agregado · Navia XP integrado:** Díptico abre el fangame elegido directo en Navia XP (verificado en su APK oficial 0.2.5). Antes de abrir revisa que Navia XP esté instalado, que su versión sirva, que Díptico tenga permiso para la carpeta, que el juego siga ahí y que esté en la memoria interna o la SD; si algo falla, explica qué hacer.
- **Corregido · El foco tapaba a los widgets vecinos:** el marco del widget elegido iba por fuera y el widget crecía; ahora el marco va por dentro y el widget queda en su lugar.
- **Corregido · Formas curvas que cortaban el contenido:** en Redonda, Gota, Píldora y Hoja el texto y los íconos se corren hacia adentro para que no se corten.
- **Migración segura:** tus widgets guardados quedan con la forma Recta si tenían esquinas rectas, y Redondeada si no; se conservan posición, página, tamaño, estilo, color, transparencia y diseño.
- **Se mantiene:** Esmeralda como tema principal y Marfil como claro, widgets siempre en la pantalla de arriba de la Thor y sticks independientes en la personalización de consolas.
- **Qué probar en la Thor:**
  1. Al abrir por primera vez debe salir el recorrido de novedades con la demostración de formas y estilos.
  2. Mantén A sobre un widget › Geometría: prueba las seis formas; el texto no debe cortarse y el marco no debe tapar a los vecinos.
  3. Agrega un fangame en Navia XP (Agregar juego › carpeta con Game.ini). Luego, en Díptico › Fangames, elígelo y aprieta A: debe abrirse directo el juego, sin pasar por la biblioteca de Navia XP.
  4. Prueba un fangame que NO esté en Navia XP: Navia XP dirá que el juego no está (eso es de Navia XP; agrégalo ahí una vez).
  5. Revisa que tus widgets, temas y biblioteca sigan igual que antes de actualizar.
  6. Mira el ícono nuevo en el lanzador de la Thor, en la pantalla de carga al abrir y (si usas Android 13+ con íconos con tema) en un solo color. La D no debe quedar cortada en el círculo.

---

# Díptico 2.2.3 beta — GBADuo, Asterwake y Alpine

- **Agregado · GBADuo y GBADuo ES para Game Boy, Game Boy Color y Game Boy Advance:** aparecen como emuladores de esas tres consolas en Ajustes › Juegos y emuladores (y al elegir emulador para un juego). Díptico les pasa el juego con permiso de lectura, así abren directo sin preguntar. GBADuo ES es tu edición en español (github.com/nikalbazu24/gba-duo-ES) y GBADuo la original (github.com/khumam/gba-duo); se pueden tener las dos.
- **Agregado · Asterwake (github.com/Link-248/asterwake):** juegos de Switch 2 y Switch como app nativa (.nup). Aparece en Switch y Switch 2; Díptico le pasa la ruta del .nup, igual que a Peanuts y Banana.
- **Agregado · Alpine (github.com/AlpineBuilds/alpine-releases):** el mismo motor nativo afinado para la AYN Thor. También en Switch y Switch 2, por ruta.
- **Cambiado · Elección automática de los .nup:** si nadie eligió emulador a mano, los .nup siguen yendo primero a Banana Native (juegos de su lista) y Peanuts Native (Switch 1). Si ninguno de esos aplica, van a **Asterwake** y, si no está, a **Alpine**.
- **Agregado · Emuladores al día:** GBADuo ES, GBADuo, Asterwake y Alpine se instalan y actualizan desde ahí (Alpine se instala encima, sin borrar partidas).
- **Agregado · Centro de Switch 2 y ports:** filas nuevas para Asterwake y Alpine, con qué son, consejos y botón para instalarlos o abrirlos.
- **Mejorado · Avisos cuando un .nup no abre:** si es con Asterwake o Alpine, Díptico explica que necesitan «Acceso a todos los archivos» y que el juego tiene que estar preparado.
- **Qué probar en la Thor:**
  1. Con GBADuo ES instalada, elígela para Game Boy Advance en Ajustes › Juegos y emuladores y abre un juego: debe empezar directo en GBADuo, sin pedir el archivo.
  2. Haz lo mismo con un juego de Game Boy o Color.
  3. Con Asterwake (o Alpine) instalado, abre un .nup ya preparado desde Díptico: debe arrancar el juego directo. Si no está preparado, debe abrirse la pantalla de Asterwake para hacerlo.
  4. Mira Ajustes › Emuladores al día: deben aparecer los que tengas instalados, con su versión.

---

# Díptico 2.2.2 beta — actualizar sin sorpresas

- **Corregido · Errores de actualización que no decían nada:** si la descarga o la instalación fallaban, Díptico a veces se quedaba callada o mostraba el mensaje técnico de Android. Ahora explica en simple qué pasó (cancelada, sin espacio, archivo dañado, bloqueada por Android) y lo anota en el reporte de fallas.
- **Agregado · Aviso de firma distinta:** si la Díptico instalada está firmada distinto a la oficial (por ejemplo, una copia de prueba sacada de una rama o del borrador de capturas), Android nunca deja instalar encima. Díptico ahora lo detecta antes de bajar o de instalar y explica qué hacer: respaldo, desinstalar e instalar la oficial desde GitHub (con un botón que abre la página).
- **Cambiado · Acerca de:** muestra la versión real y si tu copia es **oficial** (se actualiza sola) o **copia de prueba**.
- **Qué probar en la Thor:** instala esta versión a mano desde esta página. Luego mira Ajustes › Acerca de: debe decir «oficial». Con la próxima versión, prueba Acerca de › Descargar e instalar: debe instalarse encima sin error.

---

# Díptico 2.2.1 beta — bordes limpios

- **Corregido · Esquinas negras en los widgets:** al marcar un widget en Tu espacio (con el mando o al editar), detrás del borde blanco asomaban esquinas cuadradas negras. Ahora el fondo y el contenido del widget se recortan con la misma forma redondeada del borde.
- **Qué probar en la Thor:** en Tu espacio, muévete entre tus widgets con el mando y entra a Editar: el borde blanco debe verse limpio, sin esquinas negras por fuera.

---

# Díptico 2.2 beta — más fluida y más liviana

- **Mejorado · Moverse es más liviano:** en la colección (cuadrícula, lista y carrusel), en la fila de consolas y en la rejilla de carpetas, al mover la selección ahora se redibujan solo las dos casillas que cambian (la que dejas y la que eliges), no todas las que se ven. Es lo que más trabajo le daba a la Thor al recorrer la colección con el mando.
- **Cambiado · Díptico pesa unos 13 MB menos (de 36,5 a ~23,7 MB):** el motor de la IA de DIPPO (MediaPipe) ya no viene dentro del APK. Se baja junto con el modelo en Menú › DIPPO › IA en tu consola. Si ya tenías el modelo bajado, el motor (13 MB) se baja solo unos segundos después de abrir Díptico, y DIPPO sigue pensando en la consola como antes. Se comprueba con su huella antes de usarlo.
- **Mejorado · Informe de fluidez sin medidor:** Díptico anota solo y sin gastar batería cuánto tarda cada cuadro que dibuja de verdad, en qué pantalla y en qué vista (la misma medición que usa Google en Android). Ya no hay que encender el medidor (que además obligaba a dibujar sin parar y ensuciaba la medida). El informe queda en la consola hasta que lo mandas desde Ajustes › Sistema › Enviar informe de fluidez.
- **Corregido · La música completa ya se bajaba aparte desde la 2.1:** el pendiente de «sacar la música del APK» estaba listo; lo que pesaba de más era el motor de la IA.
- **Qué probar en la Thor:**
  1. Recorre la colección con el mando rápido (mantén la cruceta) en cuadrícula, lista y estante, y recorre las carpetas: debe sentirse igual o más suave que antes, sin saltos.
  2. Si usas la IA en tu consola: abre Díptico, espera medio minuto y háblale a DIPPO; debe responder sin internet. Si no la usabas, en Menú › DIPPO debe decir «Bajar (1,6 GB)».
  3. Usa Díptico unos 10 minutos como siempre (colección, carpetas, ajustes, abrir un juego y volver) y manda Ajustes › Sistema › Enviar informe de fluidez: con eso veo dónde se traba de verdad la Thor y la próxima mejora va directo ahí.

---

# Díptico 2.1.1 beta — todo en tu idioma

- **Traducido · ~1.500 textos más:** Ajustes y sus ayudas, avisos de error y de instalación, recorrido y mensajes de DIPPO, fichas e historia de las consolas, widgets, logros y novedades, en inglés, portugués, chino y japonés. Quedan sin traducir solo nombres propios (juegos, consolas, emuladores) y códigos técnicos.
- **Qué probar en la Thor:** cambia el idioma en Ajustes › Idioma a inglés, portugués, chino y japonés (uno a la vez) y recorre Ajustes, la galería de widgets, el recorrido de DIPPO y una carpeta de consola: no debería quedar texto en español, y ninguno debería verse cortado o con `{0}` suelto.

---

# Díptico 2.1 beta — más tuyo y más rápido

- **Cambiado · Fan games con Navia XP:** los fan games de Pokémon y RPG Maker XP (carpetas con `Game.ini`) ahora se abren con **Navia XP** (github.com/ziksanchez/NaviaXP-Updates). Díptico le pasa la carpeta del juego y Navia XP lo abre directo. La primera vez hay que agregar cada juego dentro de Navia XP (Agregar juego › la carpeta con `Game.ini`); si no está en su biblioteca, Navia XP avisa que no lo encuentra. Navia XP también aparece en **Emuladores al día** para instalarla y actualizarla.
- **Quitado · Gahvoria:** ya no se usa ni se ofrece (tampoco los accesos `.gahvoria`).
- **Agregado · Widget «Sigue jugando»:** tu último juego en grande, cuándo lo jugaste y dónde ibas; un toque (o A) y vuelves a jugar. Está primero en «Para ti» de la galería de widgets.
- **Agregado · Control desde el teléfono:** en Ajustes › Lo esencial (y en Controles). Escaneas un código con el teléfono (misma Wi-Fi) y ves tu colección con buscador y filtros (recientes, favoritos, por consola): «Elegir» deja el juego listo en la consola y «Jugar» lo abre. Lleva un código secreto que cambia cada vez y se apaga solo tras 30 minutos sin uso.
- **Agregado · Compartir tu colección:** en Ajustes › Respaldo arma una página bonita (un archivo .html) con tus consolas, juegos, horas y favoritos, sin rutas ni datos de tus carpetas. Queda en Descargas › Díptico y se abre el menú para mandarla.
- **Agregado · Colores de la consola:** en las carpetas, los botones y brillos de Díptico toman el color de la consola elegida (Ajustes › Personalización; viene encendido).
- **Agregado · Vibración que acompaña:** abrir y cerrar ventanas, cambiar de consola, girar la caja y deslizar entre pantallas traen un golpecito (si la vibración está encendida en Ajustes › Controles).
- **Cambiado · App más liviana (~14 MB menos):** Díptico trae una parte de cada canción; la **música completa** (todas las partes y las versiones de noche) se baja si la quieres en Ajustes › Música › Música completa, y ahí mismo se borra.
- **Mejorado · Arranque más rápido:** tu colección guardada aparece al tiro y la revisión de carpetas espera a que las dos pantallas terminen de dibujarse.
- **Mejorado · Transiciones parejas:** al abrir o cerrar una ventana, lo nuevo entra con el mismo fundido corto en todas (antes varias aparecían de golpe), y los cambios de imagen respetan Ajustes › Animaciones (lentas, rápidas o apagadas).
- **Mejorado · Respaldo:** «Respaldo en Google Drive» y «Música completa» están en Lo esencial; si no tienes respaldo y ya tienes juegos, DIPPO te lo recuerda una vez al mes.
- **Mejorado · Orden interno:** los datos de Díptico salieron del archivo principal (que ya pasaba las 6.000 líneas) a uno propio, y hay pruebas nuevas para la música descargable, la página de la colección y el control desde el teléfono.
- **Traducido:** unos 190 textos más (primera configuración, recorrido de DIPPO, Ajustes y todo lo nuevo) en inglés, portugués, chino y japonés.
- **Qué probar en la Thor:**
  1. Instala Navia XP desde Ajustes › Emuladores al día, agrega un fan game en Navia XP y ábrelo desde Díptico: debe entrar directo al juego.
  2. Galería de widgets › «Sigue jugando»: agrégalo, tócalo y mira que abra tu último juego.
  3. Ajustes › Lo esencial › «Control desde el teléfono»: escanea el código, busca un juego y prueba «Elegir» y «Jugar».
  4. Ajustes › Música › «Música completa»: bájala (14 MB) y escucha que cambien las partes.
  5. Abre y cierra Ajustes y la búsqueda: deben entrar con un fundido suave. Recorre las carpetas: el color cambia con cada consola.
  6. Ajustes › Respaldo › «Compartir tu colección» y abre la página en el teléfono.

---

# Díptico 2.0.4 beta — cada movimiento suena

- **Agregado · Sonido en todo lo que se mueve:** abrir y cerrar cualquier ventana (Ajustes, búsqueda, ficha, perfil, galería), volver de una consola a las carpetas, cambiar de consola con L1/R1 o el dedo, dar vuelta la caja (girar), cambiar la vista de la colección o de las carpetas y empezar a jugar. Antes varias de estas acciones eran mudas, sobre todo con el dedo o cuando las hacía DIPPO.
- **Agregado · Sonido de «jugar»:** existía pero nunca sonaba; ahora acompaña el momento en que se abre el juego.
- **Corregido · Deslizar a destiempo:** al pasar entre Tu espacio y tus juegos con el dedo, el sonido llegaba recién al terminar el movimiento; ahora suena al empezar.
- **Corregido · Sonidos dobles:** cuando el mando y la pantalla avisaban la misma acción sonaba dos veces encima; ahora suena una sola (los clics al moverte por las listas no cambian). Al entrar a una consola ya no se oye el «cambio de consola» encima del acorde de encendido.
- **Agregado · Botón para borrar ramas viejas (GitHub):** en la pestaña Actions del repositorio, «Borrar ramas viejas» deja solo `main`. No cambia nada en la app.
- **Qué probar en la Thor:** con el sonido de la interfaz encendido, abrir y cerrar Ajustes con Start y B; entrar a una consola y volver con B; cambiar de consola con L1/R1; girar la caja y cambiar la vista con R3; deslizar con el dedo entre Tu espacio y tus juegos (el sonido debe ir junto al movimiento); abrir un juego (suena «jugar»). Nada debería sonar dos veces seguidas.

---

# Díptico 2.0.3 beta — más limpio, simple y fluido

- **Cambiado · Un solo diseño:** Colección viva es el único diseño de Díptico. Se quitó el interruptor para volver al diseño viejo y todas sus pantallas. Con una ventana abierta (búsqueda, opciones, ficha…), la pantalla de arriba ya no salta a la portada vieja.
- **Quitado · Lo que ya no se usaba:** Liquid Glass (estaba apagado de por vida), la vitrina de cajas vieja, el editor «Lugar en la vitrina», los inicios viejos de una pantalla y la tele, y unas 4.700 líneas de código sin uso.
- **Quitado · Ajustes sin efecto:** Vista de consolas, Barra de abajo, Estilo, Tono, Tamaño y Recorrido de las carpetas, Abrir carpetas, Portada de arriba, Fondo difuminado con la caja 3D, Barra de accesos, Íconos en las carpetas y Trucos de DIPPO. Ninguna cambiaba nada en el diseño actual.
- **Mejorado · Fluidez:** la biblioteca y sus imágenes viven en archivos propios (antes iban dentro del archivo de ajustes, que Android cargaba entero al abrir y reescribía con cada ajuste). Se migra sola. Las descargas avisan su avance como mucho 4–5 veces por segundo (antes redibujaban las dos pantallas decenas de veces por segundo).
- **Mejorado · Al día:** Android 15 (SDK 35), Compose 1.8 y AGP 8.7: interfaz más fluida y lista para equipos nuevos.
- **Agregado · Guía de botones:** Ajustes › Controles › «Guía de botones» muestra todo lo que hace el mando.
- **Agregado · Saltar el recorrido con el mando:** mantener B un segundo (el botón «Saltar» sigue para el dedo).
- **Quitado · Combinaciones de botones:** se acabaron Start + R3, Start + L3, Start + A, los dobles toques y los botones extra «con Start». Cada botón hace una sola cosa: Start abre Ajustes (mantenerlo, el centro de control), L3 busca y R3 cambia la vista; tus apps y tu perfil se abren con sus botones en pantalla. Bonus: L3, R3 y Start responden al instante (antes esperaban un tercio de segundo por si venía un doble toque).
- **Agregado · «Lo esencial» en Ajustes:** es la primera sección y junta lo de todos los días (tema, modo, letra, pantallas, música, buscar juegos, guía de botones, idioma y DIPPO). Las ocho secciones completas siguen debajo.
- **Mejorado · Reportes más útiles:** 52 errores que Díptico se tragaba en silencio ahora quedan anotados (uno igual como mucho por minuto) y viajan en el próximo reporte a tu Drive.
- **Agregado · Android TV:** Díptico aparece en el inicio de la tele (con su banner). En teléfonos (APK -movil) se usa siempre acostado.
- **Agregado · Cuentas cifradas:** las claves de RetroAchievements, IA, Discord y raspadores se guardan cifradas con el Keystore del equipo (las viejas se cifran solas).
- **Corregido · Carpetas abajo:** la carpeta elegida ya no queda cortada ni tapada por los botones flotantes.
- **Corregido · Repetidos:** DIPPO ya no repite «Ibas en…» cuando el próximo paso está al lado; en Tu espacio, si hay un reloj grande, la hora no se repite arriba.
- **Traducido:** 230 textos más (Ajustes, avisos y botones) en inglés, portugués, chino y japonés.
- **Qué probar en la consola:** abrir Díptico (la biblioteca debe aparecer igual que antes); moverse por carpetas hasta la última fila; L3, R3 y Start (ahora responden al instante); abrir Ajustes (parte en «Lo esencial»); Ajustes › Controles › Guía de botones; abrir una búsqueda o la ficha y mirar que arriba no cambie el estilo; mantener B en el recorrido («Volver a configurar»); si usas RetroAchievements o la IA, comprobar que sigue conectada.

---

# Díptico 2.0.2 beta — ports en su consola

- **Agregado · Elegir consola al agregar un port:** al marcar una app en **Ajustes › Biblioteca › Ports y apps**, Díptico ahora pregunta a qué consola corresponde (sugiriendo automáticamente la consola original cuando la reconoce, por ejemplo PS4, N64, GameCube o Xbox 360).
- **Agregado · Carpeta interna e identificador propio (`.dipticoport`):** aunque no tengas ninguna carpeta de ROMs de esa consola (por ejemplo PS4), Díptico crea su carpeta interna (`ports_consolas/<consola>/`) con un identificador propio para reconocer el port y mostrar la consola y el juego en la parrilla de biblioteca.
- **Mejorado · Lanzamiento directo y vuelta limpia:** los ports y apps de juegos se abren limpiando la tarea (`CLEAR_TASK` / `CLEAR_TOP`) para entrar directo al juego y volver directo a Díptico al salir.
- **Simplificado · Selector de consolas y emuladores en Ajustes:** los desplegables de emuladores ahora muestran solo emuladores compatibles instalados (sin mezclar todas las apps del sistema), solo aparecen tus consolas con ROMs reales, y la lista por juego muestra únicamente los juegos con emulador propio.
- **Corregido · Lanzamiento de Peanuts Native:** ahora se envía siempre la ruta real del `.nup` o carpeta en el extra `"game"` junto con el URI en `intent.data` (y `ACTION_VIEW`), y se reconocen ambos paquetes de Peanuts Native (`dev.nxnative.android.peanuts` y `dev.nxnative.android`).
- **Qué probar en la consola:** ir a Ajustes › Biblioteca › Ports y apps, elegir una app port (por ejemplo un port de PS4 o N64), asignarle su consola, verificar que aparece la carpeta de esa consola en la parrilla con el juego adentro y abrirlo/salir para confirmar la vuelta directa a Díptico.

---

# Díptico 2.0.2 beta — más fluido y ordenado

- **Corregido · Pantalla superior y memoria:** deslizar entre widgets y tu juego ya no se corta ni monta las dos páginas a la vez. Díptico ahora libera cachés con `onTrimMemory()` al abrir un juego o pasar a segundo plano.
- **Corregido · Carpetas y reinicio limpio:** se desactivó el respaldo automático de Android para que borrar datos o reinstalar no devuelva carpetas sin permiso ni ajustes viejos, y el escáner avisa claro si Android revocó un permiso.
- **Cambiado · Biomeria como vinculación:** Biomeria ya no aparece como emulador ni en Emuladores al día; vive en **Ajustes › Cuentas y conexiones** junto a Discord, RetroAchievements, Banana Native y Peanuts Native.
- **Agregado · Ports nativos en carpetas de `switch 2`:** Díptico reconoce ports de Banana Native (Switch 2) y Peanuts Native (Switch 1) en carpetas sin `.nup` dentro de `switch 2`, permite personalizarlos y los abre directo por Title ID.
- **Corregido · Biblioteca sin ruido:** se ignoran carpetas temporales `WORK-` / `*-work` en Switch y Switch 2, y carpetas/archivos de metadatos como `Boxshelf art` y `Boxshelf manuals` en Wii U y el resto de consolas.
- **Corregido · Project Lemon:** se limpia la tarea al lanzar un juego para volver directo a Díptico al salir en vez de quedar en la pantalla del emulador.
- **Pulido · Bordes, anti-aliasing y límites:** filtrado en alta calidad en carátulas, consolas y avatares para eliminar dientes de sierra; recorte (`clipToBounds`) en lienzos, temas y burbujas de DIPPO para que ningún texto ni burbuja se escape de la pantalla.
- **Optimizado · Recursos y pantalla auxiliar:** se quitó la lectura y visualización de temperatura de la pantalla auxiliar mientras se juega, se aisló el cronómetro de sesión para no recomponer toda la pantalla cada segundo, se activó `isShrinkResources` en release y se corrigieron fugas de recursos (`MediaPlayer`, `MediaRecorder`, `MediaCodec`, `HttpURLConnection`, `LupaServicio`).
- **Mejorado · Primera experiencia:** onboarding más corto (sin pedir claves técnicas al inicio), botón directo «Empezar a jugar» (aterrizando directo en tus juegos) junto a «Ver recorrido» opcional, descarga directa al tocar un emulador faltante, reconocimiento de carpetas con nombres amigables (`PlayStation 2`, `Game Boy Advance`, `Nintendo 64`, `Wii U`…), limpieza de la opción sin efecto «Menú simple» y acceso directo para activar la IA desde el chat de DIPPO.
- **Simplificado · Menú de ajustes y editor de consolas:** se eliminaron opciones duplicadas y obsoletas en Ajustes (Íconos de consola, Discord duplicado en búsqueda, Discord · canal suelto, temperatura en partida, Cerrar el menú), se agrupó «Idioma» en su propio submenú y al personalizar una consola o elegir su ícono/portada en dos pantallas todas las opciones se ven arriba y la vista previa en grande abajo.
- **Corregido · Recorrido de DIPPO (pasos 11–17):** DIPPO ahora queda encima de la tarjeta de perfil en el paso 16, `Start + A` no abre el editor de perfil por accidente, los pasos 8, 9 y 11–14 salen en la pantalla inferior con sus atajos reales y se agregaron botones **Anterior** y **Saltar**.
- **Qué probar en la consola:** revisar `switch` y `switch 2` (sin carpetas `WORK-`) y `wiiu` (sin `Boxshelf art` ni `Boxshelf manuals`); deslizar la pantalla superior; entrar a Ajustes › Cuentas y conexiones › Biomeria; recorrer el tour del paso 11 al 17.

---

# Díptico 2.0.2 beta — widgets primero

- **Agregado · Díptico abre en tus widgets:** al encender se ven primero los widgets. Deslizando se llega al inicio con tu juego y, siguiendo, de vuelta a los widgets, sin fin y para los dos lados. El botón, R2/L2 y DIPPO mueven la misma cinta. Quien tenía otro arranque elegido pasa una vez a widgets (se cambia en Ajustes › Inicio › Al abrir). El modo seguro sigue abriendo en la portada.
- **Cambiado · Configuración de la primera vez:** todo en la pantalla principal, con «¡Bienvenido!», la fila de pasos con sus nombres, letras más grandes y los personajes dentro de su propia fila. Abajo solo el logo de Díptico animado. Con una pantalla, el logo va chico en la esquina.
- **Cambiado · Recorrido de DIPPO:** 17 pasos que parten en los widgets. Cada paso pide hacer algo de verdad (con el mando, el dedo o «Probar ahora») y no se sigue hasta hacerlo; B ya no lo cierra y se quitó «Saltar recorrido». Los textos caben enteros.
- **Corregido · Fluidez:** el deslizamiento widgets ↔ juego ya no rearma las páginas; la lista de fotos de consolas se lee una sola vez en vez de en cada cambio de consola (antes en el hilo principal).
- **Quitado:** las vistas previas de cada paso de la configuración (estorbaban y achicaban las letras).
- **Qué probar en la consola:** abrir Díptico (debe partir en widgets); deslizar muchas veces seguidas hacia ambos lados; L2/R2 seguidos rápido; «Volver a configurar» y recorrer todo el tour solo con el mando, y otra vez solo con el dedo; el tour en la Odin 2 Portal.

---

# Díptico 2.0.1 beta — emuladores más confiables

Arreglos de una revisión del lanzador de juegos y apps.

- **Tu elección manda:** el emulador elegido para una consola gana a las recomendaciones (Banana Native, PokeDaisy, Peanuts Native). El elegido para un juego sigue ganando a todo.
- **Emulador correcto:** Díptico solo ofrece un emulador si tiene de verdad la pantalla que abre juegos (y está abierta a otras apps); si no, prueba el siguiente. Si está instalado pero en una versión que no sirve, dice «actualiza X» en vez de «instala X». Las apps sin ícono ya no aparecen como «no instalada».
- **Cierre rápido:** si el emulador se cae en los primeros 4 segundos, Díptico lo vuelve a mirar a los 4,5 s y DIPPO explica qué pudo pasar (antes se ignoraba).
- **Carpetas de solo lectura:** primero se pide lectura y escritura, luego solo lectura y al final sin permisos.
- **Rutas:** en Descargas o la nube ya no se inventa una ruta falsa; para `%ROM%` se manda el documento.
- **Reglas:** se reconoce Play! (`%EMULATOR_PLAY!%`); melonDS deja de duplicar a WatermelonDS; se borró una regla de MAME4droid sin uso; ARMSX2 `com.nanodata.armsx2` primero; los paquetes «camuflados» (Genshin, PUBG, AnTuTu…) ya no esconden esos juegos reales de «Juegos de Android».
- **Emuladores al día:** Winlator Cmod ya no se confunde con Winlator; si el APK bajado es de otra app, no se instala ni se ofrece desinstalar nada.
- **Biomeria:** el enlace nunca lleva `source_frontend` dos veces y, si Biomeria no da permiso, queda anotado el motivo.
- **Qué probar en la consola:** elegir un emulador para PS2 y ver que se usa; un juego de una carpeta de solo lectura; cerrar un emulador a la fuerza recién abierto (debe salir el aviso de DIPPO); Emuladores al día con Winlator Cmod instalado.

---

# Díptico 2.0.1 beta — Peanuts Native a punto

Compatibilidad completa con **Peanuts Native** (juegos de Switch 1 convertidos en apps nativas, archivos `.nup`).

- **Se abre bien:** Díptico le pasa a Peanuts la ruta del `.nup` (la forma que su documentación recomienda) por su entrada para lanzadores `dev.peanuts.launch.LaunchActivity`.
- **También desde la carpeta de Switch 2:** un `.nup` cuyo nombre trae el código de un juego de Switch 1 (empieza con `0100`) se abre con Peanuts. Los de Switch 2 (`0400…`) siguen con NovaS o Banana Native, igual que antes.
- **Avisos claros antes de abrir:** si el archivo termina en `.NUP` con mayúsculas, o está en un lugar sin ruta (Descargas, la nube), Díptico explica qué hacer en vez de mandar una ruta que Peanuts no puede leer. La raíz «Documentos» del selector de Android ahora se traduce bien a su ruta (sirve para todos los emuladores).
- **Si el juego se cierra enseguida:** DIPPO recuerda darle a Peanuts «Acceso a todos los archivos» y terminar de prepararlo en su pantalla; si no la tienes, te sugiere instalarla.
- **En el centro de ports:** fila «Peanuts Native» en Ports nativos (instala desde GitHub o la abre). La carpeta de Switch tiene la pastilla «Peanuts y ports».
- **Emuladores al día:** Peanuts publica «v0.1.8-1» y la app dice «0.1.8»: ya no aparece siempre como desactualizada.
- **Qué probar en la consola:** un `.nup` de Switch 1 en la memoria interna y otro en la SD; Peanuts sin y con «Acceso a todos los archivos»; un `.nup` en la carpeta de Switch 2 con `[0100…]` en el nombre; Ports nativos › Peanuts Native › A.

---

# Díptico 2.0.1 beta — mejoras oficiales del Home y las carpetas

Esta actualización incorpora los ajustes probados en Díptico Pruebas a la **aplicación oficial**, manteniendo su identificador `cl.nikalbazu.diptico`, su firma y los datos de la instalación existente.

- **Home compacto en una pantalla:** selector de consolas centrado, carpeta activa más destacada, botón Entrar accesible y Dippo independiente.
- **Dock coherente:** apps fijadas en una barra vertical derecha, tanto en Home como dentro de una consola.
- **Perfil en la esquina:** Dippo, hora, batería y fotografía del usuario quedan fijos arriba a la derecha.
- **Caja 3D sin solapamientos:** contenedor limitado para que la caja no invada la barra superior; títulos y acciones Jugar, Ficha y Editar caja más compactos.
- **Carrusel de juegos:** una sola fila horizontal de carátulas dentro de las carpetas en el modo de una pantalla, conservando navegación con mando, Select y las demás vistas.
- **Recarga uniforme:** el botón de actualizar juegos tiene la misma apariencia que los demás botones.
- **Apps amigas:** Biomeria Launcher (tus instancias de Minecraft aparecen en la carpeta Minecraft, se abren desde Díptico, vuelves al salir y se suman sus horas), PokeDaisy (abre tus juegos de Pokémon de GB, GBC, GBA y DS) y Peanuts Native (abre los .nup de Switch). Las tres aparecen en Emuladores al día.
- **Compatibilidad:** se conservan las vistas de dos pantallas, la configuración de la APK oficial, el actualizador y la firma de publicación.
- **Validación:** pruebas de diseño automatizadas; se recomienda además revisar en una consola Android real, especialmente tamaño de portadas y navegación.

---

# Díptico 2.0.0 — lanzamiento oficial

Díptico 2.0.0 oficial reúne Colección viva, el Home compacto de una pantalla y la recarga directa de las carpetas de juegos. Se distribuye con el paquete y la firma originales y puede actualizar la instalación oficial existente.

- **Inicio renovado para una pantalla:** carpetas y consolas visibles, juego destacado, biblioteca accesible y navegación táctil o con mando.
- **Actualizar juegos desde el inicio (↻):** botón pequeño en una y dos pantallas, Colección viva, widgets y modo TV para volver a leer las carpetas y descubrir juegos nuevos sin reiniciar Díptico. Durante el escaneo aparece un indicador y al terminar se informa el resultado.
- **Vitrina y biblioteca renovadas:** arte del juego protagonista, cajas 3D y navegación adaptada a una o dos pantallas.
- **Colección viva:** representación de consolas, carátulas persistentes, personalización y nuevas vistas.
- **Tu espacio:** páginas de widgets editables con controles de mando o táctiles, tamaños y fondos.
- **DIPPO, ajustes y temas:** acceso al asistente, selección de temas, widgets y música viva.
- **Compatibilidad:** APK para consolas Android y variante móvil. Se conserva el identificador de aplicación y se utiliza la misma firma de distribución configurada en GitHub.
- **Antes de instalar:** conserva una copia de seguridad de tus ajustes y datos. La fluidez, el comportamiento de emuladores y el modo de dos pantallas deben verificarse en una consola real.

## Detalle de cambios incluidos

- **Cuatro temas nuevos que cambian todo (pestaña Nuevos de la tienda):** Recortes (cartón, cinta adhesiva, lo elegido con línea de tijera, letra hecha a mano y sonidos de papel), Acuario de DIPPO (rayos de luz de mar, burbujas, DIPPO nadando al fondo, tarjetas redondas como gotas y sonidos de burbuja), Salón Recreativo (luces de marquesina que corren, líneas de pantalla, bordes de neón, letra de 8 bits en los títulos y sonidos de ficha) y Constelación (cielo con estrellas unidas por líneas de luz, estrella fugaz, letra fina y campanitas de cristal). Cada uno trae su fondo, forma de tarjetas, manera de marcar lo elegido, letra, decoración y sonidos.
- **Tienda con vista previa en cinco pantallas:** al elegir un tema, la otra pantalla lo muestra en Inicio, Biblioteca, Widgets, Menús y Ficha. Se cambia con L2/R2 o tocando las pestañas.
- **Probar 30 s:** con Y el tema se pone de verdad en las dos pantallas por 30 segundos y después vuelve el tuyo solo. A lo deja puesto; Y otra vez quita la prueba.
- **Personalizar:** con X partes desde el tema elegido en «Mezclar mi tema» (fondo, colores, decoración, sonidos).
- **Temas remasterizados (pestaña Remasterizados):** nueve clásicos rehechos completos (fondo, forma, letra, sonidos y música), cada uno con algo vivo: Nieve (se junta abajo y en el borde de arriba mientras no tocas nada, se sacude al moverte y la pantalla se empaña al minuto), Lava (sube y brilla con la temperatura real; con «muy caliente» late en rojo), Bosque (hojas y rayos de día, naranjo al atardecer, luciérnagas de noche, según la hora real), Medianoche (la luna con la fase real de esta noche y estrellas fugaces), Océano (la marea sigue la batería; con poca asoma la arena y al cargar suben burbujas), Sakura (los pétalos se juntan si te quedas quieto y el viento los barre), Portátil clásica (pantalla verde con rejilla que se pone pálida con poca batería), Atardecer (el cielo y el sol o la luna siguen la hora real) y Fogata (crece con tu racha de días; sin racha quedan brasas). Lo especial se puede cambiar por la decoración simple en Decoraciones.
- **Widgets nuevos (pestaña Widgets de la tienda):** DIPPO te propone (qué jugar según la hora; de noche, algo corto), Te extraña (un juego que dejaste hace más de dos semanas, con tu paso), Tu semana (barras por día, mejor día y racha), Tu equipo (batería, temperatura y espacio libre), Un recuerdo (lo que jugabas hace una semana, un mes o un año) y Radio del tema (pausa, otra parte y silencio por 1 hora). A los pone o los quita del inicio; la otra pantalla muestra el widget con tus datos.
- **Música viva:** las 13 canciones de Díptico rehechas desde cero, cada una en 4 partes (Tema, Vuelta, Brillo y Respiro) y en versión de día y de noche. Se encadenan en otro orden cada vez, de noche (20:00 a 7:00) suenan más suaves, en Ajustes se calman, cada 6 a 9 minutos hay un silencio de 15 a 30 s y cada 20 minutos cambian de tono.
- **Quitado:** las 13 canciones antiguas en bucle (las reemplaza la música viva).
- **Cambiado:** la tienda de temas tiene ocho pestañas: Nuevos, Remasterizados, Widgets, Incluidos, Calendario, Exclusivos, Mis temas y Clásicos (los temas originales tal como eran).
- **Qué probar en la Thor:** Ajustes › Estilo › Elegir tema › pestaña Nuevos; recorrer los 4 temas mirando arriba; L2/R2 para cambiar la vista; Y para probar uno 30 s (fijarse que vuelva solo); A para dejarlo; oír los sonidos al moverte y al abrir un juego; ver que los títulos con letra de 8 bits no se corten. Remasterizados: poner Nieve y dejar la consola quieta 2 minutos (debe juntarse nieve y empañarse) y luego mover la cruceta; poner Océano con poca batería y enchufarla; Lava después de jugar un rato. Widgets: ponerlos desde la tienda y mirar el inicio de widgets. Música: dejarla sonar 10 minutos y notar que cambia de parte y hace un descanso; probar el ⏭ y el «1 h» del widget Radio.
