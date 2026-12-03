# Changelog

Todos los cambios importantes de FileShifter se anotan aquí.
El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/). Desde la
26.2.1 las versiones usan el formato **AA.M.m** de la política de control de versiones
del curso:

- **AA**: año de publicación (26 = 2026).
- **M**: cambio mayor (módulo nuevo o reestructuración importante).
- **m**: cambio menor (correcciones y ajustes).

Las versiones 1.0.0 a 2.2.0-beta.1 usaron versionado semántico y se conservan como
historial. Cada versión publicada sube `versionCode` en uno y lleva una etiqueta en git.

## [26.2.1] - 2026-12-02

Versión de la entrega final. Incluye todo lo probado en la 2.2.0-beta.1.

### Arquitectura
- **Modelos separados**: `Models.kt` se dividió en un archivo por modelo dentro de
  `domain/model`, sin dependencias de Android ni de Room.
- **UiState separados**: cada estado de pantalla salió del archivo de su ViewModel.
  Inicio, Historial y Ajustes ahora exponen un único `UiState`.
- **Contratos e implementaciones** de los repositorios en `domain/repository` y
  `data/repository`.
- **API y base local** por responsabilidad: `data/remote/api`, `data/remote/dto`,
  `data/local/entity` y `data/local/dao`.
- La interfaz ya no conoce las entidades de Room: usa `RegistroHistorial` y `Referencia`.

### Empaquetado
- APK y AAB firmados con un KeyStore propio (RSA de 4096 bits). Las versiones
  anteriores usaban una clave de prueba, así que hay que desinstalarlas antes.

### Verificado
- 31 pruebas unitarias y 45 instrumentadas en un Moto G53 5G (Android 13).
- APK release con R8 instalado en el mismo teléfono: Crossref, Modo Entrega, visor,
  validador, QR, historial tras cerrar la app y búsqueda en modo avión.

## [2.2.0-beta.1] - 2026-11-24

### Nuevo
- **Editar PDF con miniaturas**: tocar las páginas para eliminarlas y moverlas con
  flechas para reordenarlas (accesible con TalkBack); el campo de rangos sigue
  disponible y se sincroniza.
- **Actualizaciones dentro de la app** con la API oficial de Google Play: las
  normales se descargan mientras usas la app y aparece "Actualización lista ·
  Reiniciar"; las críticas (prioridad 4–5) se instalan antes de continuar. El
  aviso automático sale una vez por versión; en Ajustes → Acerca de se puede
  buscar a mano.

### Corregido
- **Causa real del cierre al abrir QR / Barras** (confirmada en un Galaxy A52 con
  Android 14): en la versión de tienda, R8 en modo completo dejaba nulo el
  componente del lector de ML Kit y `BarcodeScanning.getClient()` lanzaba un
  `NullPointerException`. Se añadieron reglas de R8 para ML Kit. El OCR del escáner
  usaba el mismo mecanismo y ahora está verificado en el teléfono.
- El botón de tomar foto del escáner no tenía nombre para TalkBack.
- **Cierre al abrir QR / Barras**: la vista previa de la cámara ya no queda dentro
  del vidrio desenfocado (no se puede capturar una superficie de cámara) y la
  cámara se apaga en orden: primero el análisis, luego los casos de uso y al
  final el hilo. Lo mismo para la cámara del escáner.
- El lector de códigos analiza a 1280×720 (antes, resolución completa) y solo
  avisa cuando el código cambia.

### Rendimiento
- Las sombras de vidrio se desenfocan una sola vez por tamaño en un mapa de
  alfa a 1/4 de resolución, en lugar de en cada fotograma. Ahora también se
  ven en Android 8.
- El desenfoque de las barras trabaja sobre una copia reducida (Haze `inputScale`).
- **Fondo líquido "horneado"**: antes pintaba 4 degradados de pantalla completa en
  cada fotograma; ahora se dibuja una vez en una imagen a 1/6 y solo se escala.
- Relleno y velo del vidrio en un solo pase; sin fondos duplicados de ventana y Surface.
- **Medido en Galaxy A52 (90 Hz)**, mismo recorrido (desplazar Inicio y cambiar de
  pestañas): fotogramas lentos del 24.5 % al ~10.6 %, fotograma mediano de 32 ms a
  19 ms y GPU mediana de 17 ms a 10 ms.

### Cambiado
- Ajustes ya no muestra la matrícula: ahora hay una tarjeta "Acerca de" con la
  versión y el estado de las actualizaciones.

## [2.1.0] - 2026-11-23

### Nuevo
- **Compartir con FileShifter / Abrir con FileShifter**: desde WhatsApp, Gmail,
  el explorador o cualquier app. Las imágenes van a Imagen a PDF, los PDF a
  Editar PDF y los documentos de Office, texto, CSV y HTML a Convertir, ya
  cargados. Solo se aceptan URIs `content://` (nunca rutas de archivo ajenas).
- **Modo Entrega recuerda tus datos** (nombre, matrícula, institución, carrera y
  docente) solo en este teléfono; se pueden olvidar con un toque.
- **Buscador en el historial**, sin importar acentos ni mayúsculas.
- **Referencias: "Copiar bibliografía"**: todas las guardadas en APA 7, en orden
  alfabético, listas para pegar.
- **Validador: el QR se comparte como imagen** junto con el resumen y el hash.

### Pantalla de carga y logotipo
- Pantalla de carga oficial (`core-splashscreen`) con el fondo de la marca y
  salida animada (el logo crece y se desvanece, 300 ms).
- **Logotipo recentrado**: el documento y la burbuja de la flecha estaban 4 dp a
  la derecha del centro; se corrigió en el logo, el icono de la app y la barra.
- El icono de arranque cabe en la zona segura (antes el sistema lo recortaba).
- La bienvenida ya no anida una tarjeta dentro de otra.

### Accesibilidad y flujo
- Respeta **"Quitar animaciones"** del sistema: entradas escalonadas, anillos de
  la bienvenida y salida del arranque se omiten.
- Con **letra grande** el inicio pasa a 2 columnas y los títulos usan 2 líneas.
- Más contraste en subtítulos y etiquetas que seguían en celeste claro.
- Si un archivo compartido no trae extensión, el tipo se deduce de su MIME.
- Prueba automática de accesibilidad (Accessibility Test Framework de Google)
  en 9 pantallas: etiquetas, tamaño táctil y contraste.

### Verificado
- 29 pruebas unitarias y 45 instrumentadas en verde (emulador Android 17, 16 KB).
- Versión de tienda (R8): arranque en frío en 0.97 s y "Compartir con
  FileShifter" desde la app Archivos hasta el PDF convertido.

## [2.0.0] - 2026-11-22

### Rediseño Liquid Glass
Nueva interfaz de vidrio líquido que conserva la identidad (azul marino
`#0C3B5E`, celeste `#0EA5E9`, logotipo y tipografía):
- **Barras de vidrio** que desenfocan lo que pasa por detrás (Android 12+, con
  Haze); en Android 8–11, vidrio translúcido sin desenfoque.
- **Fondo líquido** estático con manchas de luz de la marca (no se anima, para
  que el desenfoque no se recalcule).
- **Barra de pestañas flotante** con una gota que viaja con resorte entre
  pestañas y se estira según su velocidad.
- Tarjetas, campos, chips, pasos y paneles de acción con relleno translúcido,
  brillo superior y borde especular; sombras azuladas que no ensucian el vidrio.
- Campos de texto cuyo borde se ilumina al enfocarlos.
- Se eliminó el neumorfismo (dibujaba ~28 rectángulos por tarjeta en cada fotograma).

### Animaciones
- Botones y tarjetas se hunden con rebote de resorte al tocarlos.
- Entrada escalonada de las herramientas del inicio (solo la primera vez).
- Transiciones "push" de 320 ms con curva suave.
- Icono del resultado que "salta" al terminar una operación; pasos que se encienden.
- Bienvenida con anillos que respiran alrededor del logo.

### Cambiado
- La **bienvenida solo se muestra la primera vez**; después la app abre en Inicio.
- El inicio y el historial se desplazan por debajo de las barras de vidrio.
- El inicio solo carga los 3 archivos recientes (antes cargaba todo el historial).
- Los menús de tres puntos se cierran al elegir una opción.
- Textos de marketing alineados con el modelo de pago único: "Sin anuncios", "Privado".

### Corregido tras probar en emulador (Android 17, páginas de 16 KB)
- La barra de estado de la bienvenida mostraba iconos blancos sobre fondo claro.
- Contraste AA: enlaces, subtítulos y elementos activos pasan de celeste
  `#0EA5E9` a `#0369A1` (misma familia de marca) cuando son texto.
- Tocar cualquier parte de un campo de texto (también su etiqueta) lo enfoca.
- Al buscar referencias se cierra el teclado para ver los resultados.
- La miniatura del historial muestra la parte superior del documento.
- Pestañas del lector QR sobre vidrio en lugar de blanco opaco.

### Verificado
- 29 pruebas unitarias y 41 instrumentadas (antes 39) en verde, en un emulador
  Android 17 con páginas de 16 KB.
- Versión de tienda (R8) instalada y usada: búsqueda en Crossref y conversión
  de un DOCX con tabla a PDF con acentos, comillas tipográficas, raya y €.

## [1.4.0] - 2026-11-22

### Plataforma
- `targetSdk` 36 (requisito actual de Google Play) y `compileSdk` 37.1.
- Dependencias al día: Compose BOM 2026.11.01, Lifecycle 2.11, Navigation 2.10,
  Activity 1.13, CameraX 1.7, DataStore 1.3, Core 1.19, ExifInterface 1.4.
- **ML Kit OCR 16.0.1**: bibliotecas nativas alineadas a 16 KB (Play lo exige).
- **R8 activado** en la versión de tienda (código y recursos sin usar fuera).
  APK universal: 73 MB → 69 MB; el AAB para Play (38 MB) se divide por
  arquitectura, así que cada usuario descarga mucho menos.
- Se quitaron 8 MB de datos de criptografía post-cuántica de BouncyCastle que
  PDFBox no usa, y la dependencia Apache POI, que no se usaba.
- `profileinstaller`: instala los perfiles de arranque de Compose/AndroidX.
- Firma de tienda configurable con `keystore.properties` (fuera de git).
- Atrás predictivo (Android 13+).

### Seguridad y privacidad
- Sin copia de seguridad en la nube ni traspaso de datos: el historial, los
  ajustes y las referencias no salen del teléfono.
- Configuración de red: solo HTTPS y solo certificados del sistema.
- La consulta a Crossref ya no envía un correo personal en el User-Agent.

### Corregido
- Tamaños y hashes con formato independiente del idioma del sistema.

## [1.3.1] - 2026-11-22

### Corregido
- **Word y PowerPoint con tablas**: el texto ya no sale con trozos de XML. El
  extractor de DOCX, XLSX y PPTX ahora usa un lector XML real en lugar de
  expresiones regulares.
- **Excel**: las celdas vacías con formato ya no recorren los valores; se conservan
  las columnas vacías, las hojas salen en el orden del libro (antes `sheet10` iba
  antes que `sheet2`), las fechas se muestran como fecha y los decimales sin ruido.
- **Formatos antiguos** (.doc, .xls, .ppt): mensaje claro que pide guardarlos como
  .docx, .xlsx o .pptx en lugar de "no se encontró texto".
- **DOCX generado dañado**: se quitan los caracteres que XML no admite (nulos,
  saltos de página de PDF) y los tabuladores se escriben como tabuladores de Word.
- **Archivos sobrescritos**: convertir dos veces el mismo archivo ya no reemplaza
  el anterior; todas las salidas usan un nombre libre (`_1`, `_2`…).
- **Nombres con acentos**: "Tarea_Español" ya no se guarda como "Tarea_Espa_ol".
- **Comprimir PDF** ahora comprime de verdad: vuelve a codificar las imágenes
  grandes. Si el PDF ya está optimizado lo dice y no deja una copia inútil.
- **Texto a PDF**: fuente Unicode incrustada (comillas tipográficas, rayas, €,
  griego, cirílico); las líneas se cortan por ancho real, las palabras muy largas
  (URL) se parten y las páginas llevan número.
- **Marca de agua** centrada en la diagonal de cada página, con transparencia real.
- **Fotos de lado**: imagen a PDF, visor y OCR respetan la orientación EXIF.
- **Cierres por memoria**: el visor y el OCR reducen las fotos al decodificarlas;
  los PDF se abren con memoria acotada (lo que no cabe va a un archivo temporal).
- **PDF con contraseña o dañado**: mensaje claro en lugar de un error técnico.
- **Borrar del historial** ahora borra también el archivo interno, y permite
  borrar la copia de Documentos/FileShifter. "Limpiar" vacía también la carpeta interna.
- **Historial con muchos archivos**: la lista ahora es perezosa (solo carga las
  miniaturas visibles).
- **Cierre al regresar** de Editar PDF o Modo Entrega durante la animación.
- **Corrector**: ya no marca palabras válidas sin tilde ("practica", "publico",
  "numero", "ultimo"); une tilde y mayúscula al inicio de oración ("Aquí"); no
  deja doble espacio al quitar una palabra repetida; las abreviaturas ("etc.",
  "Dr.") ya no cuentan como fin de oración; revisa en segundo plano y en tiempo
  lineal (antes un texto largo congelaba la pantalla).
- **Convertir varios archivos**: si uno falla, los demás se convierten y el
  mensaje dice cuál falló y por qué.
- **Quitar un archivo** de la lista de Convertir actualiza los formatos de salida.
- **Renombrar**: "mi.tarea" ya no pierde la extensión; la copia de Documentos se
  renombra en su sitio en lugar de duplicarse.
- **Textos con acentos de Excel/Windows** (CSV en Windows-1252) se leen bien.
- **Tamaño de archivo** real cuando el proveedor no lo informa.
- **Editar PDF**: eliminar o reordenar sin páginas válidas da un aviso; reordenar
  conserva al final las páginas no mencionadas en lugar de perderlas.
- Las copias temporales (fotos, lectura de QR) se borran solas; la limpieza de
  caché ya no retrasa el arranque.
- Los errores internos ya no se muestran en crudo al usuario.
