## Project structure

- `broadcaster` contains the vendored MCXboxBroadcast core (GPL-3.0, Java). It is adapted to run on Android 9+ and desktop JVMs; changes to upstream code are marked with `OpenTable modification` comments and must keep working on both the real `java.net.http` path (desktop, Android 14+) and the `HttpURLConnection` fallback in `core/http`.
- `shared` contains Kotlin Multiplatform models, networking, and the shared Compose screen.
- `androidApp` is the Android Jetpack Compose entry point. Its "This device" tab runs the broadcaster node in a foreground service (`androidApp/.../node/`); the "Remote host" tab uses the shared control API.
- `desktopApp` is the Compose Desktop entry point.
- `headless` is the JVM controller for the separate MCXboxBroadcast standalone JAR.

## Build and validation

Use the Gradle wrapper:

```bash
./gradlew :headless:test
./gradlew :desktopApp:compileKotlin
./gradlew :androidApp:assembleDebug
```

Android builds require Android SDK 36 and target Android 9 (API 28) or newer: avoid APIs newer than API 28 in `broadcaster` and app code unless guarded at runtime, and do not use AWT or sqlite-jdbc (no runtime support on Android). Desktop and headless tasks can be built with JDK 17+.

This project is GPL-3.0 licensed; the `broadcaster` module contains MCXboxBroadcast source under the same license.

Do not add Expo or React Native code back into this repository. Keep platform-independent request models and validation in `shared`; platform-specific integrations belong in the relevant source set or app module.

The headless control server must remain loopback-bound and require a bearer token. Remote access should be provided through HTTPS, not by exposing its HTTP listener directly.
