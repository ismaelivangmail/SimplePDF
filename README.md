# PDF Simple
Lector de PDF minimalista: abrir, imprimir y guardar en base de datos propia.

## Compilar con GitHub
1. Sube el CONTENIDO de esta carpeta al repositorio (rama `main`), incluida la carpeta oculta `.github`.
2. Pestaña **Actions** -> se ejecuta "Compilar APK" en cada push.
3. El APK queda en **Releases** -> Assets (descarga el .apk, no el zip de Artifacts).

## Actualizar
- Cada push genera una versión nueva (`versionCode` = nº de ejecución).
- Todos los APK van firmados con la misma clave (`app/release.keystore`),
  así que se instalan ENCIMA de la anterior sin desinstalar ni perder datos.

## Seguridad
La clave (contraseña `simplepdf123`) está en el repo para que sea simple.
Usa un repositorio PRIVADO si no quieres que otros puedan firmar APKs "como tú".
