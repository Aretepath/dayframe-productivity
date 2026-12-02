# Dayframe Productivity

Dayframe is a dark-mode Android productivity app for creating plans, setting goals, tracking goal steps, and reviewing completed goals.

## Android app

Open this folder in Android Studio and run the `app` configuration. To build a debug APK from PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## AI Coach

The AI Coach is optional and requires a separately configured backend and model-provider API key. The Android app does not contain the provider key. See [server/README.md](server/README.md) for backend setup.
