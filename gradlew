#!/bin/sh
# Wrapper simple para este proyecto.
# En GitHub Actions, Gradle ya viene instalado por
# gradle/actions/setup-gradle, así que este script
# simplemente lo invoca. En tu PC, instala Gradle
# o genera el wrapper oficial con: gradle wrapper
exec gradle "$@"
