# Publicar en Google Play

## 1. Clave de subida (una sola vez)

```bash
keytool -genkeypair -v -keystore fileshifter-upload.jks -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000
```

Guarda el `.jks` y sus contraseñas **fuera del repositorio** y con respaldo. Si se
pierde, Google Play permite restablecer la clave de subida, pero es un trámite lento.

## 2. `keystore.properties` en la raíz (ignorado por git)

```
storeFile=C:/ruta/fileshifter-upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

## 3. Generar el paquete

1. Sube `versionCode` en 1 y ajusta `versionName` (semver) en `app/build.gradle.kts`.
2. Añade la entrada en `CHANGELOG.md`.
3. `./gradlew testDebugUnitTest connectedDebugAndroidTest bundleRelease`
4. Sube `app/build/outputs/bundle/release/app-release.aab` a Play Console.
5. Etiqueta la versión: `git tag -a vX.Y.Z -m "FileShifter X.Y.Z"`.

## 4. Ficha de Play Console

- **Precio:** app de pago (pago único), sin compras dentro de la app ni anuncios.
- **Política de privacidad:** URL pública de [PRIVACIDAD.md](../PRIVACIDAD.md).
- **Seguridad de los datos:** no se recopilan ni se comparten datos; los datos se
  procesan en el dispositivo; tráfico cifrado (HTTPS) para Crossref.
- **Clasificación de contenido:** herramienta de productividad, sin contenido sensible.
- **Público objetivo:** mayores de 13 años.
- **Capturas:** `docs/capturas/` (teléfono) y `docs/capturas/portada.png` como gráfico de funciones (1024 × 500 recortado).
