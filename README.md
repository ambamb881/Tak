# MikroTik Hotspot Manager

Android app for managing MikroTik hotspot users, active sessions, vouchers, and router connections.

## Build and run

1. Open this project in Android Studio and allow Gradle sync to finish.
2. Run the `app` configuration on an emulator or Android device.
3. Enter router connection details in the app.

Debug builds use the Android Gradle Plugin's generated debug keystore. For release builds, provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` through the build environment; do not commit keystore files or credentials.
