# Compila e instala o APK no celular conectado por USB (depuração USB ligada).
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n io.github.nlobato.sentinela/.MainActivity
