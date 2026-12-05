#!/usr/bin/env bash
# Compila e instala o APK no celular conectado por USB (depuração USB ligada).
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n io.github.nlobato.sentinela/.MainActivity
