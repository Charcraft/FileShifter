# FileShifter

Suite de documentos para Android: convierte, edita, escanea y valida archivos en el
teléfono. Kotlin, Jetpack Compose y MVVM.

> **Esta rama contiene solo la estructura inicial del proyecto, sin código funcional.**
> El código está en **[`develop`](https://github.com/Charcraft/FileShifter/tree/develop)**.

| Qué buscas | Dónde está |
|---|---|
| Código fuente e instrucciones | [Rama `develop`](https://github.com/Charcraft/FileShifter/tree/develop) |
| APK y AAB firmados, versión 26.2.1 | [Release v26.2.1](https://github.com/Charcraft/FileShifter/releases/tag/v26.2.1) |
| Manual técnico (PDF) | [docs/manual](https://github.com/Charcraft/FileShifter/blob/develop/docs/manual/Manual_Tecnico_FileShifter_26.2.1.pdf) |
| Historial de cambios | [CHANGELOG.md](https://github.com/Charcraft/FileShifter/blob/develop/CHANGELOG.md) |

## Ramas

| Rama | Propósito |
|---|---|
| `main` | Estructura inicial, como referencia |
| `develop` | Código integrado y origen de los releases |
| `feature/*` | Un cambio por rama; se integra a `develop` con Pull Request |

## Estructura

```
app/src/main/java/com/example/fileshifter
├── di/              Inyección de dependencias
├── navigation/      Rutas y navegación
├── domain/
│   ├── model/       Modelos, uno por archivo
│   └── repository/  Contratos
├── data/
│   ├── local/       Room: entity/ y dao/
│   ├── remote/      Retrofit: api/ y dto/
│   ├── repository/  Implementaciones
│   └── source/      PDF, Office, OCR, escáner, QR y archivos
├── presentation/    Un paquete por módulo: Screen, ViewModel y UiState
└── ui/theme/        Colores, tipografía y tema
```

Las carpetas vacías se conservan con un archivo `.gitkeep`.
