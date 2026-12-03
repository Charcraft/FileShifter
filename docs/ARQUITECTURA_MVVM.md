# FileShifter — Arquitectura MVVM

Documento de arquitectura del proyecto, alineado a la Unidad II de la materia
**Desarrollo de Aplicaciones Móviles** (4C) y al proyecto base `mvvm_c`.

## 1. Capas

```
View / UI  →  ViewModel  →  Repository  →  Datos
 (Compose)     (estado)      (contratos)    (PDFBox, Room, DataStore, ML Kit)
```

| Capa | Paquete | Responsabilidad |
| --- | --- | --- |
| View | `presentation/<feature>/*Screen.kt` | Dibuja la pantalla, emite eventos, observa el estado. No decide nada. |
| UiState | `presentation/<feature>/*UiState.kt` | Estado inmutable de la pantalla: contenido, carga, error y vacío. |
| ViewModel | `presentation/<feature>/*ViewModel.kt` | Recibe eventos, valida, llama al repositorio y expone el `UiState` con `StateFlow`. |
| Modelo | `domain/model/` | Un archivo por modelo. No dependen de Android, Room ni Retrofit. |
| Repository | `domain/repository/` (contrato) y `data/repository/` (implementación) | Acceso único a los datos. La UI nunca toca Room, DataStore ni Retrofit. |
| Datos | `data/local/`, `data/remote/`, `data/source/` | Room, cliente y DTO de Crossref, motores PDF/Office, ML Kit y archivos. |

## 2. Regla de oro

La pantalla **no** abre archivos, **no** convierte PDF y **no** guarda nada.
Solo hace dos cosas:

1. Mandar eventos al ViewModel (`onArchivosSeleccionados`, `onConvertir`, ...).
2. Pintar el `UiState` que el ViewModel produce.

## 3. Flujo de una acción (ejemplo: convertir imágenes a PDF)

```
Usuario toca "Convertir a PDF"
        ↓ evento
ImageToPdfViewModel.convertir()
        ↓
DocumentoRepository.imagenesAPdf(...)
        ↓
PdfEngine (PDFBox) escribe el archivo
        ↓
HistorialRepository guarda el registro (Room)
        ↓
ViewModel publica nuevo estado: ImageToPdfUiState(resultado = ...)
        ↓
La pantalla muestra el resultado
```

## 4. Estructura de paquetes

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

Cada módulo repite el mismo trío de archivos:

```
ConvertScreen.kt      ← View
ConvertViewModel.kt   ← ViewModel
ConvertUiState.kt     ← estado que observa la View
```

### Corrección aplicada tras la revisión

| Antes | Ahora |
| --- | --- |
| `data/model/Models.kt` con 14 modelos juntos | `domain/model/` con un archivo por modelo |
| `ConvertUiState` dentro de `ConvertViewModel.kt` (y 8 módulos más) | `*UiState.kt` propio en cada módulo |
| Inicio, Historial y Ajustes con varios `StateFlow` sueltos | `HomeUiState`, `HistoryUiState` y `SettingsUiState` |
| Pantallas que recibían `HistorialEntity` y `ReferenciaEntity` (Room) | Modelos de dominio `RegistroHistorial` y `Referencia` |
| `Repositories.kt` con contratos e implementaciones | Contratos en `domain/repository`, implementaciones en `data/repository` |
| DTO de Crossref junto al cliente Retrofit | `data/remote/dto` y `data/remote/api` |

## 5. Inyección de dependencias

Sin Hilt, para mantenerlo legible en clase:

- `FileShifterApp` crea un `AppContainer` (`di/AppContainer.kt`) con los repositorios (Room, DataStore,
  PDFBox y ML Kit viven ahí).
- La función `appViewModel { ... }` (en `presentation/common/ViewModelExt.kt`)
  construye el ViewModel con las dependencias del contenedor y lo guarda en el
  `ViewModelStore` de la pantalla o del grafo de navegación.

```kotlin
val vm: ConvertViewModel = appViewModel { ConvertViewModel(it.documentoRepository) }
```

## 6. Flujos con varios pasos

`Editar PDF` y `Modo Entrega` usan un **grafo de navegación anidado** y un ViewModel
compartido (`EditFlowViewModel`, `DeliveryViewModel`) obtenido con
`navController.getBackStackEntry("edit_flow")`. Así la selección sobrevive a los
cambios de paso y a la rotación de pantalla.

## 7. Persistencia

| Qué | Cómo |
| --- | --- |
| Historial de archivos generados | Room (`HistorialEntity` + `HistorialDao`) |
| Referencias bibliográficas guardadas | Room (`ReferenciaEntity` + `ReferenciaDao`, migraciones 1 → 2 → 3) |
| Preferencias del flujo (sugerir corrector/entrega/validador) | DataStore Preferences |
| Archivos generados | carpeta externa privada `FileShifter/` + `FileProvider` para compartir |

## 8. Pruebas

- `./gradlew assembleDebug` compila toda la app.
- `./gradlew testDebugUnitTest` ejecuta las pruebas de lógica pura
  (`CorrectorOrtograficoTest`: tildes, repeticiones, errores frecuentes).
- `./gradlew connectedDebugAndroidTest` ejecuta `PdfEngineTest` en el teléfono:
  crear/leer PDF, rotar, marca de agua, comprimir, unir, dividir, eliminar,
  reordenar y parseo de rangos de páginas.

## 9. Flujo configurable

Los interruptores de Ajustes se guardan con DataStore. `TarjetaResultado` los lee
y muestra u oculta las sugerencias **Corregir / Entrega / Validar** al terminar
una conversión, tal como describe la propuesta.

## 10. Flujo con red (buscador de referencias)

Es el único punto de la app que usa internet, y sigue la misma regla de capas:

```
ReferenciasScreen            (View: campo, lista, avisos)
        ↓ evento
ReferenciasViewModel         (UiState: consulta, cargando, error, resultados)
        ↓
ReferenciasRepository        (contrato; decide red o caché)
        ├── CrossrefApi      (Retrofit + Gson, data/remote)
        └── ReferenciaDao    (Room, respaldo sin conexión)
```

Decisiones que vale la pena defender en la revisión:

1. **El ViewModel no conoce Retrofit.** Solo recibe `Result<List<Referencia>>`.
2. **El reintento vive en el repositorio**, no en la pantalla: si la primera
   llamada falla, espera 600 ms y lo intenta otra vez.
3. **El modo sin conexión no es un caso aparte:** si la red falla, el mismo método
   devuelve lo guardado y el `UiState` marca `desdeCache = true` para que la
   pantalla lo explique con un aviso.
4. **La migración de Room está declarada** (1 → 2). El historial que ya tenía el
   usuario no se pierde al actualizar.
