# SimplePDF — app Android simple

App muy simple para leer PDF, guardarlos e imprimirlos.

## Qué hace

- **Abrir PDF:** elige un PDF del teléfono. Se muestra página por página
  con los botones Anterior / Siguiente.
- **Guardar:** al abrir un PDF, se copia a la carpeta interna de la app
  y se guarda su nombre, ruta, tamaño y fecha en su propia base de datos
  (Room, archivo `simplepdf.db`). El botón **Guardar** guarda el PDF
  abierto si aún no estaba guardado. Los PDF guardados aparecen en la
  lista de abajo; toca uno para abrirlo de nuevo.
- **Imprimir:** usa el sistema de impresión de Android
  (`PrintManager`). Elige impresora o "Guardar como PDF".

No necesita internet ni permisos especiales. Usa `PdfRenderer`,
que viene incluido en Android (API 24+).

## Cómo subirlo a GitHub y que se genere el APK solo

Hay dos formas, las dos funcionan. La Action detecta **cualquier ZIP**.

### Opción A — subir el ZIP tal cual (la más simple)

1. En GitHub, crea un repositorio nuevo (vacío, sin README).
2. Sube el archivo `SimplePDF.zip` a la raíz del repositorio
   y haz push a la rama `main` (o `master`).
   También funciona si el ZIP se llama distinto: la Action busca
   cualquier archivo `*.zip` en el repo.
3. La Action `.github/workflows/build-apk.yml` se ejecuta sola:
   detecta el ZIP, lo descomprime, instala Java 17 y el Android SDK,
   compila con Gradle y genera el APK.
4. Cuando termine (Actions > Generar APK > el run en verde),
   descarga el APK en **Artifacts > simplepdf-debug**.
   El archivo dentro es `app-debug.apk`. Instálalo en tu teléfono.

> Importante: para que la Action exista, el repositorio también debe
> tener la carpeta `.github/workflows/build-apk.yml`. Si subes solo
> el ZIP, esa carpeta va dentro del ZIP, pero GitHub no la ve hasta
> descomprimir. Por eso, la primera vez sube también esa carpeta
> suelta en la raíz, o sube el proyecto descomprimido (opción B).
> Después de esa primera vez, ya puedes actualizar solo con el ZIP.

### Opción B — subir el proyecto descomprimido

1. Descomprime el ZIP en tu PC.
2. Sube **el contenido descomprimido** a la raíz del repositorio,
   es decir, que en la raíz queden `app/`, `build.gradle.kts`,
   `settings.gradle.kts` y la carpeta `.github/`.
3. Haz push a `main`. La Action compila directo, sin buscar ZIP.

También puedes lanzar la Action a mano: Actions > Generar APK >
Run workflow.

## Compilar en tu PC (opcional)

Necesitas Android Studio o Gradle + Android SDK (API 34, Java 17):

```bash
gradle assembleDebug
# El APK queda en: app/build/outputs/apk/debug/app-debug.apk
```

## Estructura

```
.
├── .github/workflows/build-apk.yml   # Action que genera el APK
├── app/
│   ├── build.gradle.kts             # Dependencias: Room, AppCompat
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/simplepdf/
│       │   ├── MainActivity.kt      # Abrir, ver, guardar, imprimir
│       │   ├── PdfPrintAdapter.kt   # Impresión con PrintManager
│       │   └── data/
│       │       ├── PdfDoc.kt        # Tabla de la BD
│       │       ├── PdfDao.kt
│       │       └── AppDatabase.kt   # Base de datos Room
│       └── res/layout/activity_main.xml
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```
