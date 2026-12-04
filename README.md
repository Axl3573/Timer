# Timer

Timer es una aplicación Android para registrar medicamentos y recibir recordatorios de cuándo tomarlos. Permite guardar el nombre y la dosis, programar recordatorios diarios a una hora concreta o con una frecuencia en horas, y consultar el tiempo restante hasta la próxima notificación.

La aplicación guarda los medicamentos y las preferencias localmente mediante SQLite. Las notificaciones pueden reproducir `sound.wav` en bucle hasta que se acepten o descarten. También se vuelven a programar después de reiniciar el dispositivo.

## Funcionalidades

- Pantalla de bienvenida con configuración del nombre y color favorito.
- Registro de medicamentos diarios o con una frecuencia personalizada.
- Lista de medicamentos con contador hasta el próximo recordatorio.
- Notificaciones con sonido y acciones para aceptar o descartar.
- Almacenamiento local SQLite y reprogramación de alarmas tras reiniciar.

## Requisitos para compilar

- Android Studio con soporte para Android Gradle Plugin 9.3.0.
- JDK 17 o posterior.
- Android SDK Platform 37 y las herramientas de compilación correspondientes.
- Dispositivo o emulador Android 6.0 (API 23) o posterior para ejecutar la app.

## Compilar

Abre el proyecto en Android Studio y espera a que termine la sincronización de Gradle. También puedes compilar desde PowerShell, en la carpeta raíz del proyecto:

```powershell
.\gradlew.bat assembleDebug
```

El APK de depuración se genera en:

```text
app\build\outputs\apk\debug\app-debug.apk
```

## Instalar

### Desde Android Studio

1. Conecta un dispositivo con la depuración USB activada o inicia un emulador.
2. Abre el proyecto y selecciona la configuración `app`.
3. Pulsa **Run** para compilar, instalar y abrir la aplicación.

### Con ADB

Con el dispositivo conectado y autorizado para depuración USB:

```powershell
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

Para abrir la aplicación instalada:

```powershell
adb shell monkey -p com.example.timer 1
```

En la primera ejecución, concede los permisos de notificaciones y de alarmas exactas cuando Android los solicite para que los recordatorios puedan funcionar correctamente. Los nombres y pasos de configuración pueden variar según el fabricante del dispositivo.
