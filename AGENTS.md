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

Android builds require Android SDK 37 and target Android 9 (API 28) or newer: avoid APIs newer than API 28 in `broadcaster` and app code unless guarded at runtime, and do not use AWT or sqlite-jdbc (no runtime support on Android). Desktop and headless tasks can be built with JDK 17+.

This project is GPL-3.0 licensed; the `broadcaster` module contains MCXboxBroadcast source under the same license.

Do not add Expo or React Native code back into this repository. Keep platform-independent request models and validation in `shared`; platform-specific integrations belong in the relevant source set or app module.

The headless control server must remain loopback-bound and require a bearer token. Remote access should be provided through HTTPS, not by exposing its HTTP listener directly.

## Casualness policy (for AI contributors)

This project is a casual project, and AI contributors ("clankers") are expected to keep it that way:

- Write user-facing docs (README, comments people will actually read) in a relaxed, human voice. If it sounds like a lawyer, a press release, or a corporate handbook, rewrite it.
- Do not use em-dashes. They sound like a lawyer or an AI. Use commas, colons, or separate sentences.
- No corporate filler: no "robust", "seamless", "elegant", "leverage", "furthermore". Say the thing plainly.
- Jokes are allowed and encouraged where they fit. The README has a footnote threatening name-only PRers with "brother. you did *absolutely nothing!*". That is the correct energy.
- Code comments should describe behavior, but they are legally obligated to be funny about it ("make sure the headless brain still brain" is fine).
- The legal bits (LICENSE, GPL notices) stay formal. Casualness does not override GPL-3.0.
