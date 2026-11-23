<p align="center">
  <img src="docs/capturas/portada.png" alt="FileShifter: convierte, edita y escanea documentos sin internet" width="100%">
</p>

<p align="center">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-0C3B5E?logo=android&logoColor=white">
  <img alt="Versión 2.1.0" src="https://img.shields.io/badge/versi%C3%B3n-2.1.0-0EA5E9">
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

Kotlin · Jetpack Compose · Material 3 · MVVM · Room · DataStore · PDFBox-Android ·
ML Kit (OCR y códigos, en el dispositivo) · CameraX · Haze (vidrio) · R8.

Arquitectura y decisiones técnicas: **[docs/ARQUITECTURA_MVVM.md](docs/ARQUITECTURA_MVVM.md)**.

## Compilar

Requisitos: Android Studio, Android SDK 37.1 y JDK 21.

```bash
./gradlew assembleDebug               # APK de prueba
./gradlew testDebugUnitTest           # pruebas de lógica
./gradlew connectedDebugAndroidTest   # pruebas en un teléfono o emulador
./gradlew bundleRelease               # AAB para Google Play (requiere keystore.properties)
```

La firma de la versión de tienda se lee de `keystore.properties`, que no se sube al
repositorio. Pasos en [docs/PUBLICAR.md](docs/PUBLICAR.md).

## Historial de versiones

Cada versión sigue [versionado semántico](https://semver.org/lang/es/) y está
descrita en **[CHANGELOG.md](CHANGELOG.md)**.

## Licencia

© 2026 Carlos de Jesús Martínez Pineda. **Todos los derechos reservados.**
FileShifter es software comercial; el código se muestra como portafolio y no puede
copiarse, redistribuirse ni publicarse en tiendas sin permiso. Ver [LICENSE](LICENSE)
y las [licencias de terceros](docs/LICENCIAS_TERCEROS.md).

---

<sub>FileShifter nació como proyecto de la materia Desarrollo de Aplicaciones Móviles;
la documentación académica está en [docs/PROYECTO_ESCOLAR.md](docs/PROYECTO_ESCOLAR.md).</sub>
