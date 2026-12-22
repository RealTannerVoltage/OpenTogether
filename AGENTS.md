## Project structure

- `broadcaster` contains the vendored MCXboxBroadcast core (GPL-3.0, Java). It is adapted to run on Android 9+ and desktop JVMs; changes to upstream code are marked with `OpenTable modification` comments and must keep working on both the real `java.net.http` path (desktop, Android 14+) and the `HttpURLConnection` fallback in `core/http`.
- `shared` contains the node engine, node settings, the LAN discovery responder, and the Compose screen that both apps use. Android-only stuff (foreground service, Logcat logger) stays in `androidApp`; the desktop shell lives in `desktopApp`.
- `androidApp` is the Android Jetpack Compose entry point. It runs the broadcaster node in a foreground service (`androidApp/.../node/`).
- `desktopApp` is the Compose Desktop entry point. It runs the same node engine; settings and cache go in `~/.config/opentogether` on Linux/macOS and `%LOCALAPPDATA%\OpenTogether` on Windows.
- `headless` is the JVM test harness: `./gradlew :headless:test` probes DonutSMP through the broadcaster's ping pipeline to make sure the core still brain.

## Build and validation

Use the Gradle wrapper:

```bash
./gradlew :headless:test :shared:jvmTest
./gradlew :androidApp:assembleDebug
./gradlew :desktopApp:compileKotlin
```

Android builds require Android SDK 37 and target Android 9 (API 28) or newer: avoid APIs newer than API 28 in `broadcaster` and app code unless guarded at runtime, and do not use AWT or sqlite-jdbc (no runtime support on Android). The `broadcaster` module itself builds with JDK 17+.

This project is GPL-3.0 licensed; the `broadcaster` module contains MCXboxBroadcast source under the same license.

Do not add Expo or React Native code back into this repository.

## Dev builds are manual only

The dev build workflow (`.github/workflows/dev-build.yml`) only runs when someone explicitly triggers it. Never trigger builds on your own:

- Do not attempt to run dev builds or tag builds without asking the user first.
- If you are unable to ask, do not run the build.
- If you are unable to run the build, tell the user that you literally can't.

## Casualness policy (for AI contributors)

This project is a casual project, and AI contributors ("clankers") are expected to keep it that way:

- Write user-facing docs (README, comments people will actually read) in a relaxed, human voice. If it sounds like a lawyer, a press release, or a corporate handbook, rewrite it.
- Do not use em-dashes. They sound like a lawyer or an AI. Use commas, colons, or separate sentences.
- No corporate filler: no "robust", "seamless", "elegant", "leverage", "furthermore". Say the thing plainly.
- Jokes are allowed and encouraged where they fit. The README has a footnote threatening name-only PRers with "brother. you did *absolutely nothing!*". That is the correct energy.
- Code comments should describe behavior, but they are legally obligated to be funny about it ("make sure the headless brain still brain" is fine).
- The legal bits (LICENSE, GPL notices) stay formal. Casualness does not override GPL-3.0.

## Commit Policy

Make sure to commit after every turn, and remember these tips:

- make them sound like commands, with cryptic decription text and your email as either co-author or author (if author, add your boss as the co-author)
- follow the casualness policy... OR ELSE!!!!