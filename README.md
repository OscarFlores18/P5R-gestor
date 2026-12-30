# Urraca

Gestor personal para Android: misiones, calendario, hábitos, proyectos y notas. Todo se guarda en el celular y la app no usa Internet.

Hecho con Kotlin, Jetpack Compose y Room. El diseño, el personaje y los gráficos son originales.

## Compilar

```powershell
.\gradlew.bat testDebugUnitTest assembleRelease
```

El APK queda en `app/build/outputs/apk/release/app-release.apk`. Se firma con la clave de debug de esta computadora: para actualizar la app sin desinstalarla hay que compilar siempre con la misma clave.

## Dónde está cada cosa

| Archivo (`app/src/main/java/app/urraca/`) | Qué tiene |
| --- | --- |
| `Data.kt` | Tablas y consultas de Room |
| `Logic.kt` | Rachas, niveles, avisos y lectura de frases ("mañana a las 5 llamar al banco") |
| `Reminders.kt` | Alarmas y notificaciones |
| `Backup.kt` | Exportar e importar la copia |
| `ui/App.kt` | Menú y transición entre pantallas |
| `ui/Magpie.kt` | La urraca |
| `ui/Theme.kt` | Colores, letras y forma de boleto |
