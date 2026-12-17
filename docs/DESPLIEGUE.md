# Compilación, pruebas y despliegue

## Integración continua

| Flujo | Cuándo se ejecuta | Qué hace |
|-------|-------------------|----------|
| `Android CI` | Cada *push* a `main`/`develop` y cada *pull request* | Pruebas unitarias, Android Lint y APK de depuración (artefacto descargable). |
| `Vista previa` | Cada cambio que llega a `develop` | Compila el APK optimizado y lo publica en el pre-release **vista-previa**. |
| `Release` | Al crear una etiqueta `vX.Y.Z` | Ejecuta pruebas, compila y publica la versión estable con el `CHANGELOG`. |

## Probar en el celular

1. Entra a **Releases** del repositorio desde el navegador del celular con tu cuenta de GitHub.
2. Descarga `Finanzas-vista-previa.apk`.
3. Ábrelo y acepta instalar aplicaciones de esta fuente.

Todas las vistas previas se firman con la misma llave (`keystore/preview.jks`), así que cada nueva versión se instala encima de la anterior y **conserva los datos**. El `versionCode` aumenta automáticamente con el número de ejecución del flujo.

## Publicar una versión estable

```bash
git checkout main
git merge --no-ff develop
git tag -a v1.1.0 -m "Finanzas 1.1.0"
git push origin main --tags
```

Actualiza antes `versionName` en `app/build.gradle.kts` y el `CHANGELOG.md`.

## Firma para Google Play

La llave de vista previa **no** debe usarse en Google Play. Para producción:

1. Genera una llave privada:
   ```bash
   keytool -genkeypair -v -keystore finanzas-release.jks -alias finanzas -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Guárdala fuera del repositorio y crea `keystore.properties` en la raíz (ignorado por git):
   ```properties
   storeFile=../ruta/finanzas-release.jks
   storePassword=********
   keyAlias=finanzas
   keyPassword=********
   ```
3. Compila con `./gradlew bundleRelease` y sube el `.aab` a Play Console.
