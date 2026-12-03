<p align="center">
  <img src="docs/capturas/portada.png" alt="FileShifter: convierte, edita y escanea documentos sin internet" width="100%">
</p>

<p align="center">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-0C3B5E?logo=android&logoColor=white">
  <img alt="Versión 26.2.1" src="https://img.shields.io/badge/versi%C3%B3n-26.2.1-0EA5E9">
  <img alt="100% offline" src="https://img.shields.io/badge/100%25-offline-0369A1">
  <img alt="Sin anuncios" src="https://img.shields.io/badge/sin-anuncios-0369A1">
  <img alt="CI" src="https://github.com/Charcraft/FileShifter/actions/workflows/ci.yml/badge.svg">
  <img alt="Kotlin y Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white">
</p>

<h3 align="center">La oficina de documentos que cabe en tu bolsillo.<br>Sin cuentas, sin anuncios y sin subir tus archivos a ningún servidor.</h3>

---

## ¿Qué es FileShifter?

FileShifter reúne en una sola app todo lo que un estudiante o profesionista necesita
para entregar documentos desde el teléfono: **convertir, editar PDF, escanear con la
cámara, corregir la ortografía, armar la portada, citar fuentes y validar el archivo
final**. Todo se procesa en el propio teléfono, así que funciona en el aula, en el
transporte o sin datos, y tus documentos nunca salen de tu dispositivo.

**Pago único. Todas las herramientas incluidas. Sin suscripción y sin anuncios.**

## Funciones

| | Herramienta | Qué hace |
|---|---|---|
| 🔄 | **Convertir** | Word, Excel, PowerPoint, PDF, TXT, CSV, HTML e imágenes a **PDF, TXT o DOCX**. Conserva tablas, acentos, comillas tipográficas y €. |
| 🖼️ | **Imagen a PDF** | Une fotos en un PDF o crea uno por imagen, desde la galería o la cámara, con tres niveles de calidad. Respeta la orientación de la foto. |
| ✂️ | **Editar PDF** | Unir, dividir, rotar, **comprimir de verdad**, marca de agua, y **eliminar o reordenar páginas tocando sus miniaturas**. |
| 📷 | **Escáner** | Detecta los bordes de la hoja, corrige la perspectiva, aplica filtros de escaneo y reconoce el texto (OCR) sin conexión. |
| ✍️ | **Corrector** | Revisa tildes, palabras repetidas, errores frecuentes y mayúsculas, sin marcar palabras correctas. |
| 🎓 | **Modo Entrega** | Portadas escolares y formales en tres plantillas, con logo. **Recuerda tus datos** para la siguiente entrega. |
| 📚 | **Referencias** | Busca libros y artículos en el catálogo abierto Crossref y genera la cita **APA 7**. Copia toda la bibliografía con un toque. |
| ✅ | **Validador** | Semáforo de peso, páginas y tamaño de hoja, huella **SHA-256** y un QR para comprobar que el archivo es el mismo. |
| 🔳 | **QR y códigos de barras** | Lee desde la cámara o una imagen y genera QR y CODE-128. |
| 🗂️ | **Historial** | Miniaturas, buscador, visor interno, renombrar y compartir. Copia automática en `Documentos/FileShifter`. |

**Siempre al día:** cuando publicas una versión nueva en Google Play, la app la
descarga en segundo plano y te avisa con *Actualización lista · Reiniciar*.

**Compartir con FileShifter:** desde WhatsApp, Gmail o el explorador, elige
*Convertir con FileShifter* o *Editar con FileShifter* y el archivo llega directo a
la herramienta correcta.

## Capturas

<p align="center">
  <img src="docs/capturas/inicio.png" width="23%" alt="Inicio con las herramientas">
  <img src="docs/capturas/convertir.png" width="23%" alt="Conversión terminada">
  <img src="docs/capturas/entrega.png" width="23%" alt="Plantillas del Modo Entrega">
  <img src="docs/capturas/visor.png" width="23%" alt="Visor de PDF">
</p>
<p align="center">
  <img src="docs/capturas/historial.png" width="23%" alt="Historial">
  <img src="docs/capturas/ajustes.png" width="23%" alt="Ajustes">
</p>

Diseño **Liquid Glass** con la identidad de la marca: barras de vidrio que desenfocan
el contenido, barra de pestañas flotante con una gota que se desliza como líquido y
animaciones de resorte. Respeta *Quitar animaciones* y la letra grande del sistema.

## Privacidad primero

- **Tus documentos no salen del teléfono.** No hay servidores, cuentas ni analíticas.
- **Sin anuncios y sin rastreo.**
- La única conexión opcional es la búsqueda de bibliografía en Crossref (catálogo
  abierto); solo se envía el texto que buscas, por HTTPS.
- Sin copia de seguridad en la nube: el historial y los ajustes se quedan en el dispositivo.

Política completa: **[PRIVACIDAD.md](PRIVACIDAD.md)**.

## Calidad

| | |
|---|---|
| Pruebas unitarias | 31 |
| Pruebas en dispositivo | 45 (conversión real, PDF, visor, navegación, accesibilidad) |
| Accesibilidad | Revisión automática con Accessibility Test Framework: etiquetas, tamaño táctil y contraste |
| Compatibilidad | Android 8.0 a 17, páginas de memoria de 16 KB (requisito de Google Play) |
| Arranque en frío | ~1 s (versión de tienda, emulador) |

## Tecnología

| Área | Se usa |
|---|---|
| Lenguaje e interfaz | Kotlin 2.2.10 · Jetpack Compose · Material 3 · Navigation Compose |
| Arquitectura | MVVM con `StateFlow`, repositorios e inyección manual (`AppContainer`) |
| API REST | [Crossref](https://api.crossref.org) con Retrofit y Gson (`GET /works`) |
| Almacenamiento | Room (historial y referencias) · DataStore (ajustes y datos del alumno) |
| Dispositivo | CameraX · ML Kit (OCR y códigos) · ZXing · PDFBox-Android |
| Release | R8, APK y AAB firmados |

## Estructura MVVM

```
View (Compose)  →  ViewModel + UiState  →  Repository  →  Room · DataStore · Crossref · PDFBox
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

Cada módulo de `presentation` separa sus tres responsabilidades en archivos propios:

```
presentation/convert/
├── ConvertScreen.kt       # View: dibuja el estado y emite eventos
├── ConvertViewModel.kt    # Recibe eventos y llama al repositorio
└── ConvertUiState.kt      # Estado inmutable que observa la pantalla
```

Detalle y decisiones técnicas: **[docs/ARQUITECTURA_MVVM.md](docs/ARQUITECTURA_MVVM.md)**.

## Instalar el APK

1. Descarga `FileShifter-26.2.1.apk` desde [Releases](https://github.com/Charcraft/FileShifter/releases).
2. Ábrelo en un teléfono con Android 8.0 o superior y permite instalar desde esa fuente.

Con `adb`: `adb install FileShifter-26.2.1.apk`

> Las versiones 2.2.0-beta.1 y anteriores se firmaron con una clave de prueba.
> Si tienes una instalada, desinstálala antes: Android no actualiza entre firmas distintas.

## Compilar

Requisitos: Android Studio, Android SDK 37.1 y JDK 21. El código funcional está en `develop`.

```bash
git clone -b develop https://github.com/Charcraft/FileShifter.git
cd FileShifter
./gradlew assembleDebug                   # APK de prueba
./gradlew testDebugUnitTest               # 31 pruebas de lógica
./gradlew connectedDebugAndroidTest       # 45 pruebas en un teléfono o emulador
./gradlew assembleRelease bundleRelease   # APK y AAB firmados (requiere keystore.properties)
```

La firma se lee de `keystore.properties`, que no se sube al repositorio. Pasos en
[docs/PUBLICAR.md](docs/PUBLICAR.md).

## Ramas y versiones

| Rama | Contenido |
|---|---|
| `main` | Solo la estructura inicial del proyecto, como referencia |
| `develop` | Código funcional e integrado; de aquí salen los releases |
| `feature/*` | Un cambio por rama; se integra a `develop` con Pull Request |

Las versiones usan el formato **AA.M.m** (año, cambio mayor, cambio menor). Las versiones
1.0.0 a 2.2.0-beta.1 son anteriores a esta convención. Cada una está descrita en
**[CHANGELOG.md](CHANGELOG.md)**.

## Documentación

- [Manual técnico (PDF)](docs/manual/Manual_Tecnico_FileShifter_26.2.1.pdf)
- [Arquitectura MVVM](docs/ARQUITECTURA_MVVM.md)
- [Evidencias de la versión 26.2.1](docs/evidencias/v26.2.1)
- [Firma y empaquetado](docs/PUBLICAR.md)

## Licencia

© 2026 Carlos de Jesús Martínez Pineda. **Todos los derechos reservados.**
FileShifter es software comercial; el código se muestra como portafolio y no puede
copiarse, redistribuirse ni publicarse en tiendas sin permiso. Ver [LICENSE](LICENSE)
y las [licencias de terceros](docs/LICENCIAS_TERCEROS.md).

---

<sub>FileShifter nació como proyecto de la materia Desarrollo de Aplicaciones Móviles;
la documentación académica está en [docs/PROYECTO_ESCOLAR.md](docs/PROYECTO_ESCOLAR.md).</sub>
