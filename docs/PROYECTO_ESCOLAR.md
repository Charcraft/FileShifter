# FileShifter — Proyecto escolar (Desarrollo de Aplicaciones Móviles)

**Suite ofimática para Android** — Kotlin + Jetpack Compose + Material 3.
Convierte, edita, escanea y valida documentos en el teléfono. Los archivos que
generas nunca salen del dispositivo; solo el buscador de bibliografía consulta
un catálogo abierto cuando hay conexión.

- **Alumno:** Carlos de Jesús Martínez Pineda
- **Matrícula:** 253432 — Grupo 4C
- **Materia:** Desarrollo de Aplicaciones Móviles
- **Arquitectura:** MVVM (View → ViewModel → Repository → Datos)
- **Versión:** 26.2.1 (historial de cambios en [CHANGELOG.md](../CHANGELOG.md))

---

## Estado del proyecto

| Comprobación | Resultado |
| --- | --- |
| `./gradlew assembleDebug` | ✅ compila |
| Instalación en dispositivo real (SM-A525M, Android 14) | ✅ |
| Pruebas unitarias (`testDebugUnitTest`) | ✅ 31/31 |
| Versión de tienda con R8 | ✅ APK firmado 26.2.1 probado en Moto G53 5G |
| Pruebas de extremo a extremo (`connectedDebugAndroidTest`) | ✅ 45/45 en Moto G53 5G, Android 13 (26.2.1) y en emulador Android 17 (2.1.0) |
| Conversión PDF → DOCX y DOCX → PDF verificada | ✅ contenido conservado |
| Archivos guardados en `Documentos/FileShifter` | ✅ visibles en el explorador |
| Consulta a Crossref con resultados en pantalla | ✅ verificado |
| Respaldo local del buscador sin conexión | ✅ verificado en modo avión |
| Conversión imagen → PDF verificada | ✅ PDF A4 de 1 página con la imagen |
| Rotación de PDF verificada | ✅ 2 páginas a 180° |
| Historial (Room) verificado | ✅ registro persistente |
| QR y portada de entrega verificados | ✅ archivos generados |

Detalle honesto de qué está terminado y qué falta: **[docs/ESTADO_ACTUAL.md](ESTADO_ACTUAL.md)**.
Evidencias de la ejecución en el teléfono: **[docs/evidencias](evidencias)**.

---

## Las funciones

| # | Función | Estado |
| --- | --- | --- |
| F1 | Convertir universal (PDF, DOCX, XLSX, PPTX, TXT, CSV, HTML, imágenes → PDF, TXT o DOCX) | ✅ |
| F2 | Imagen a PDF (unir o uno por imagen, desde galería o con la cámara) | ✅ |
| F3 | Editar PDF (unir, dividir, comprimir, rotar, eliminar, reordenar, marca de agua) | ✅ |
| F4 | Corrector ortográfico offline (tildes, repeticiones, errores frecuentes) | 🟡 básico |
| F5 | Modo Entrega (3 plantillas, formulario, vista previa, PDF) | 🟡 sin importar plantilla |
| F6 | Validador con semáforo, SHA-256 y QR | ✅ |
| F7 | Escáner con detección de bordes, corrección de perspectiva, filtros de escaneo, OCR y PDF | ✅ |
| F8 | QR / barras (leer, generar, historial y abrir el enlace leído) | ✅ |
| F9 | **Referencias bibliográficas** (Crossref, cita APA, bibliografía completa y respaldo offline) | ✅ |
| — | **Compartir / Abrir con FileShifter** desde cualquier app | ✅ |

Extras: **Historial** con Room, **Ajustes** con DataStore y flujo configurable
(los interruptores ya ocultan las sugerencias de Corregir / Entrega / Validar
en las tarjetas de resultado).

---

## Consumo de API

F9 resuelve el problema de citar fuentes al armar un trabajo. En lugar de que el
alumno copie la bibliografía a mano, la app consulta el catálogo abierto
**Crossref**, que no pide llave ni registro.

```
GET https://api.crossref.org/works
    ?query.bibliographic=jetpack+compose
    &rows=12
    &select=DOI,title,author,issued,container-title,publisher,type
User-Agent: FileShifter/<versión> (Android)
```

La respuesta se mapea a un modelo propio (`Referencia`) con título, autores, año,
fuente, tipo y DOI. De ahí se arma la cita en formato APA 7.

El flujo completo queda así:

```
ReferenciasScreen → ReferenciasViewModel → ReferenciasRepository
                                            ├── CrossrefApi (Retrofit)
                                            └── ReferenciaDao (Room)
```

Puntos que se cuidaron:

- **Carga:** botón deshabilitado y aviso «Consultando el catálogo…» con indicador.
- **Errores:** mensaje entendible y botón **Reintentar**; el repositorio hace un
  segundo intento antes de rendirse.
- **Sin resultados:** texto de ayuda para cambiar la búsqueda (autor, una palabra
  del título o el DOI).
- **Sin conexión:** se muestran las referencias guardadas que coinciden con la
  consulta, con un aviso claro de que se está leyendo del dispositivo.
- **Persistencia:** lo guardado vive en Room (tabla `referencia`, versión 3 de la
  base de datos con sus migraciones) y se puede borrar o vaciar.

---

## Evidencias

Ejecución real en un Galaxy A52 (SM-A525M, Android 14), 9 y 10 de noviembre de 2026.
Todas las capturas están en **[docs/evidencias](evidencias)**.

<table>
  <tr>
    <td align="center"><img src="evidencias/02_inicio.png" width="200"><br><sub>Inicio</sub></td>
    <td align="center"><img src="evidencias/08_modo_entrega.png" width="200"><br><sub>Modo Entrega</sub></td>
    <td align="center"><img src="evidencias/13_referencias_resultados.png" width="200"><br><sub>Referencias (Crossref)</sub></td>
    <td align="center"><img src="evidencias/15_referencias_sin_conexion.png" width="200"><br><sub>Sin conexión</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="evidencias/05_editar_pdf.png" width="200"><br><sub>Editar PDF</sub></td>
    <td align="center"><img src="evidencias/06_escaner.png" width="200"><br><sub>Escáner</sub></td>
    <td align="center"><img src="evidencias/16_historial.png" width="200"><br><sub>Historial (Room)</sub></td>
    <td align="center"><img src="evidencias/10_qr.png" width="200"><br><sub>QR / Barras</sub></td>
  </tr>
</table>

---

## Arquitectura MVVM

```
View (Compose)  →  ViewModel  →  Repository  →  Datos
```

```
com.example.fileshifter
├── FileShifterApp.kt              # Application: crea el contenedor de dependencias
├── MainActivity.kt                # Actividad de entrada; aloja Compose y la navegación
├── di/AppContainer.kt             # Inyección de dependencias manual
├── navigation/
│   ├── Routes.kt                  # Definición central de rutas (Screen)
│   └── AppNav.kt                  # NavHost, grafos anidados y transiciones
├── domain/
│   ├── model/                     # Un archivo por modelo, sin Android ni Room
│   ├── repository/                # Contratos (interfaces) de los repositorios
│   └── CorrectorOrtografico.kt    # Regla de negocio pura
├── data/
│   ├── remote/api/                # CrossrefApi y ClienteReferencias (Retrofit)
│   ├── remote/dto/                # CrossrefDto y su conversión a Referencia
│   ├── local/                     # AppDatabase y migraciones
│   │   ├── entity/                # HistorialEntity, ReferenciaEntity
│   │   └── dao/                   # HistorialDao, ReferenciaDao
│   ├── repository/                # Implementaciones (*RepositoryImpl)
│   └── source/                    # PDFBox, Office, OCR, escáner, QR y archivos
├── presentation/
│   ├── home/ convert/ image/ edit/ corrector/ delivery/ validator/
│   ├── scanner/ qr/ references/ history/ settings/ splash/ visor/
│   └── common/                    # Componentes, cámara, permisos y utilidades
└── ui/theme/                      # Colores, tipografía, tema y superficies de vidrio
```

Reglas que se respetan en todo el código:

1. La pantalla **no** abre archivos ni convierte nada: manda eventos.
2. El **ViewModel** guarda el estado y llama al repositorio.
3. El **repositorio** es la única puerta a PDFBox, Room, DataStore, ML Kit y la red.
4. Los flujos de varios pasos (Editar, Entrega) comparten un ViewModel dentro
   de un grafo de navegación anidado.

Documento completo: **[docs/ARQUITECTURA_MVVM.md](ARQUITECTURA_MVVM.md)**.

---

## Interfaz

La app reproduce el prototipo de Figma (`https://input-chop-13093493.figma.site`)
con un acabado **Liquid Glass** desde la versión 2.0.0:

- Barras de vidrio que desenfocan el contenido que pasa por detrás (Android 12+;
  en versiones anteriores, vidrio translúcido sin desenfoque).
- Fondo líquido con la identidad de la marca (azul marino, celeste y turquesa).
- Barra de pestañas flotante con una gota que se desliza y se estira como líquido.
- Botones que se hunden con un rebote de resorte, entrada escalonada de las
  herramientas y transiciones tipo "push".
- La bienvenida solo aparece la primera vez.

Elementos que se conservan del prototipo:

- Barra superior azul marino con el logotipo y el botón de regreso cuadrado.
- Franjas informativas celestes, tarjetas y chips con sombra suave.
- Pantalla de bienvenida con el logotipo, tres beneficios y botón **Comenzar**.
- Pasos numerados en Editar PDF y Modo Entrega; pestañas en QR.
- **Pantalla completa real (edge-to-edge)**: la app dibuja detrás de la barra de
  estado y de navegación, con insets correctos en notch, gestos y landscape.
- Rejilla adaptativa (2 o 3 columnas según el ancho) y contenido centrado con
  ancho máximo de 620 dp en tablets y plegables.
- **Icono de la app** con el logotipo: adaptive icon (fondo azul marino + tarjeta
  blanca con el documento), PNG para Android 7 y variante monocromática para
  iconos temáticos.

---

## Compilar y ejecutar

Requisitos: Android Studio, Android SDK 37.1, **JDK 21 para Gradle**.

> El daemon de Gradle se fija en Java 21 con
> `gradle/gradle-daemon-jvm.properties` porque el JDK 25 rompe el procesador
> KSP de Room. Si Gradle no encuentra el JDK, ajusta
> `org.gradle.java.installations.paths` en `gradle.properties`.

```bash
./gradlew assembleDebug                 # APK de depuración
./gradlew testDebugUnitTest             # lógica pura (corrector, formatos, detector)
./gradlew connectedDebugAndroidTest     # 45 pruebas reales en el teléfono
```

APK resultante: `app/build/outputs/apk/debug/app-debug.apk`.

### Versión de tienda (Google Play)

1. Crea una clave de subida **una sola vez** y guárdala fuera del repositorio:
   `keytool -genkeypair -v -keystore fileshifter-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000`
2. Crea `keystore.properties` en la raíz (está en `.gitignore`):
   ```
   storeFile=C:/ruta/fileshifter-upload.jks
   storePassword=...
   keyAlias=upload
   keyPassword=...
   ```
3. `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`
   (con R8; Play lo divide por arquitectura).

Cada versión publicada sube `versionCode` en uno, usa el formato `AA.M.m` en
`versionName` y lleva su etiqueta `vAA.M.m` y su entrada en `CHANGELOG.md`.

---

## Pruebas

Las pruebas instrumentadas corren en el teléfono y trabajan con archivos reales:
escriben el origen, convierten con el repositorio y vuelven a abrir el resultado
para comprobar su contenido (páginas del PDF, texto del DOCX, hash SHA-256,
lectura del QR con ML Kit). En total son **31 pruebas unitarias y 45 instrumentadas**.

| Suite | Casos | Qué cubre |
| --- | --- | --- |
| `ConversionE2ETest` | 7 | DOCX, TXT, HTML y CSV a PDF; PDF a TXT y a DOCX; varios archivos |
| `FlujoDocumentosE2ETest` | 6 | Imagen a PDF, guardado en Documentos, historial, validador, QR y barras |
| `NavegacionE2ETest` | 6 | Bienvenida, inicio y apertura de cada herramienta |
| `VisorE2ETest` | 7 | Miniaturas, caché, copia pública en el historial y dibujo del PDF en el visor |
| `RenombrarE2ETest` | 5 | Renombrar archivo, copia pública y registro; extensión, caracteres inválidos y duplicados |
| `EscaneoCalidadTest` | 1 | Resolución y calidad del escaneo en el dispositivo |
| `PortadaRenderTest` | 1 | Dibujo de la portada de entrega |
| `PdfEngineTest` | 8 | Unir, dividir, rotar, marca de agua, rangos, Unicode, URL larga y compresión real |
| `DetectorDocumentoTest` (JVM) | 5 | Esquinas del documento en imágenes claras y oscuras |
| `CorrectorOrtograficoTest` (JVM) | 6 | Tildes, repeticiones y errores frecuentes |
| `FormatosTest` (JVM) | 4 | Matriz de conversiones que ofrece la pantalla |

```bash
./gradlew testDebugUnitTest            # 31 pruebas de lógica
./gradlew connectedDebugAndroidTest    # 45 pruebas en el dispositivo
```

---

## Guardado de los archivos

Todo lo que genera la app se escribe en su carpeta privada y además se publica en
**`Documentos/FileShifter`**, para que el archivo se vea desde el explorador, se
pueda adjuntar a un correo o abrir con Word. En Android 10 o superior se usa
MediaStore, así que no hacen falta permisos de almacenamiento.

## Visor y caché

Cada documento generado se puede abrir dentro de la app, desde el botón **Ver**
de la tarjeta de resultado o tocando cualquier fila del historial:

| Tipo | Cómo se muestra |
| --- | --- |
| PDF | Página por página con `PdfRenderer`, desplazable |
| Imagen (PNG, JPG, WebP) | Vista completa a lo ancho |
| TXT, CSV, HTML | Texto seleccionable |
| DOCX, XLSX, PPTX | Vista previa del texto extraído + «Abrir con» |

Desde el visor se puede compartir el archivo o abrirlo con otra aplicación.

### Cambiar el nombre de un documento

En el historial, el menú de cada archivo tiene **Cambiar nombre**. El cambio
renombra las tres cosas a la vez:

1. el archivo de la carpeta privada,
2. la copia de `Documentos/FileShifter` (se vuelve a publicar y se borra la anterior),
3. el registro de Room, que el historial muestra al instante.

Se conserva la extensión original, se quitan los caracteres que Android no
permite en un nombre y, si ya existe un archivo con ese nombre, se agrega `_1`,
`_2`… en lugar de sobrescribirlo. La miniatura vieja se borra del caché para que
se regenere con el nombre nuevo.

El historial usa una **caché propia en `cacheDir/visor`** para mostrar la
miniatura del documento (primera página del PDF o la foto reducida). Esa caché:

- nunca se mezcla con los documentos del usuario;
- se puede borrar sin perder nada: la miniatura se regenera del original;
- se recorta sola al abrir la app (más de 7 días o más de 40 MB).

La ruta privada se usa solo para leer rápido y para procesar; la copia que
sobrevive a una desinstalación es la de `Documentos/FileShifter`. Ojo: después
de reinstalar, Android ya no considera a la app dueña de esas copias, así que el
historial (que se borra al desinstalar) no puede volver a abrirlas; siguen
disponibles desde el explorador de archivos.

Al eliminar un archivo del historial se borra su copia interna y, si se marca la
casilla, también la de Documentos. "Limpiar" vacía el historial y la carpeta
interna, pero conserva las copias de Documentos.

## Accesibilidad

- Todas las acciones con solo icono tienen descripción para TalkBack.
- Las tarjetas de herramienta usan altura mínima, así que el texto no se corta
  con el tamaño de letra grande del sistema.
- Los mensajes de resultado se anuncian como región activa al terminar.
- Los botones de acción mantienen un área táctil de 48 dp.
- El color de texto secundario se oscureció para pasar el contraste AA sobre el
  fondo claro de la app.


---

## Dependencias principales

| Área | Librería |
| --- | --- |
| UI | Jetpack Compose + Material 3 + Navigation Compose |
| Estado | Lifecycle ViewModel + StateFlow |
| Red | Retrofit + Gson (catálogo Crossref) |
| PDF | PDFBox-Android (`com.tom-roush`) |
| Office | Lector ZIP/XML propio (DOCX/XLSX/PPTX, sin macros) |
| OCR y códigos | ML Kit Text Recognition + Barcode Scanning |
| Cámara | CameraX |
| Datos | Room (historial, referencias) + DataStore (ajustes) |
| QR | ZXing core |

---

## Documentación

- `docs/ARQUITECTURA_MVVM.md` — capas, paquetes, inyección y flujos.
- `docs/ESTADO_ACTUAL.md` — auditoría de lo prometido vs. lo implementado.
- `docs/evidencias/` — capturas del funcionamiento en el teléfono.
- `README.md` — este archivo.

---

## Entrega

- **Release:** [v26.2.1](https://github.com/Charcraft/FileShifter/releases/tag/v26.2.1), con APK y AAB firmados.
- **Manual técnico:** [docs/manual](manual).
- **Evidencias:** [docs/evidencias/v26.2.1](evidencias/v26.2.1).
