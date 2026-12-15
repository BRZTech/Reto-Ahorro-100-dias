# Reto 100 Casillas · App Android (CLP)

Proyecto completo listo para compilar el archivo `.apk` instalable mediante **GitHub Actions**.

## Estructura de carpetas
- `.github/workflows/main.yml`: Flujo automatizado con Java 17, Gradle 8.7 y generación del ícono personalizado (`$` + `Reto 100`).
- `app/src/main/assets/index.html`: Interfaz y lógica completa de ahorro en CLP.
- `app/src/main/java/cl/brz/reto100casillas/`: Código nativo Kotlin (`MainActivity.kt` y `ReminderReceiver.kt`) para notificaciones en segundo plano, calendario `.ics` y respaldo JSON.
- `app/src/main/res/mipmap-*/`: Íconos personalizados del lanzador (`ic_launcher.png` e `ic_launcher_round.png`).
