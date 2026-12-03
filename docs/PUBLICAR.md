# Publicar en Google Play

## 1. Clave de subida (una sola vez)

```bash
keytool -genkeypair -v -keystore fileshifter-release.jks -storetype PKCS12 \
  -alias fileshifter -keyalg RSA -keysize 4096 -validity 10000
```

Guarda el `.jks` y sus contraseñas **fuera del repositorio** y con respaldo. Si se
pierde, Google Play permite restablecer la clave de subida, pero es un trámite lento.

## 2. `keystore.properties` en la raíz (ignorado por git)

```
storeFile=C:/ruta/fileshifter-release.jks
storePassword=...
keyAlias=fileshifter
keyPassword=...
```

## 3. Generar el paquete

1. Sube `versionCode` en 1 y ajusta `versionName` (formato AA.M.m) en `app/build.gradle.kts`.
2. Añade la entrada en `CHANGELOG.md`.
3. `./gradlew testDebugUnitTest connectedDebugAndroidTest assembleRelease bundleRelease`
   - APK: `app/build/outputs/apk/release/app-release.apk`
   - AAB: `app/build/outputs/bundle/release/app-release.aab`
4. Verifica las firmas:
   ```bash
   apksigner verify --verbose --print-certs app-release.apk
   jarsigner -verify app-release.aab
   ```
5. Sube `app/build/outputs/bundle/release/app-release.aab` a Play Console.
6. Publica el release desde `develop` con la etiqueta `vAA.M.m`.

## 4. Actualizaciones dentro de la app

La app avisa sola cuando hay una versión nueva en Google Play (API de In-App
Updates). Solo funciona si se instaló desde Play; las copias instaladas desde un
APK muestran en Ajustes que se actualizan por la tienda.

- **Normal:** se descarga en segundo plano y aparece "Actualización lista · Reiniciar".
- **Crítica** (por ejemplo, un error que daña archivos): publica la versión con
  `inAppUpdatePriority` 4 o 5. Esa prioridad se fija con la API de publicación de
  Google Play (o herramientas como Fastlane `supply`), no desde la página web de
  Play Console. La app la instala antes de dejar seguir.
- Para probarlo antes de publicar: pista de **prueba interna** + *Internal app sharing*.

Google Play no permite que una app de la tienda se actualice descargando APK por
su cuenta, por eso no hay actualizador desde GitHub.

## 5. Ficha de Play Console

- **Precio:** app de pago (pago único), sin compras dentro de la app ni anuncios.
- **Política de privacidad:** URL pública de [PRIVACIDAD.md](../PRIVACIDAD.md).
- **Seguridad de los datos:** no se recopilan ni se comparten datos; los datos se
  procesan en el dispositivo; tráfico cifrado (HTTPS) para Crossref.
- **Clasificación de contenido:** herramienta de productividad, sin contenido sensible.
- **Público objetivo:** mayores de 13 años.
- **Capturas:** `docs/capturas/` (teléfono) y `docs/capturas/portada.png` como gráfico de funciones (1024 × 500 recortado).
