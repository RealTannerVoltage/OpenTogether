## Project structure

- `shared` contains Kotlin Multiplatform models, networking, and the shared Compose screen.
- `androidApp` is the Android Jetpack Compose entry point.
- `desktopApp` is the Compose Desktop entry point.
- `headless` is the JVM controller for the separate MCXboxBroadcast standalone JAR.

## Build and validation

Use the Gradle wrapper:

```bash
./gradlew :headless:test
./gradlew :desktopApp:compileKotlin
./gradlew :androidApp:assembleDebug
```

Android builds require Android SDK 36. Desktop and headless tasks can be built with JDK 17+.

Do not add Expo or React Native code back into this repository. Keep platform-independent request models and validation in `shared`; platform-specific integrations belong in the relevant source set or app module.

The headless control server must remain loopback-bound and require a bearer token. Remote access should be provided through HTTPS, not by exposing its HTTP listener directly.
