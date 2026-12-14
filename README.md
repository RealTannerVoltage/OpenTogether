# OpenTogether

OpenTogether turns an Android phone (or desktop) into an actual [MCXboxBroadcast](https://github.com/MCXboxBroadcast/Broadcaster) broadcaster node: it runs the upstream broadcaster core in-process, signs in with your Microsoft account using device-code sign-in, publishes the Xbox Live session, and relays joins to your Bedrock server. It can also act as a remote control for a separate headless MCXboxBroadcast host.

## Project layout

- `broadcaster`: vendored upstream MCXboxBroadcast core (GPL-3.0), adapted to run on Android 9+ (no AWT, no `java.net.http` requirement) and desktop JVMs.
- `shared`: KMP models, API client, and Compose UI shared by Android and desktop.
- `androidApp`: Android Compose application. Runs the broadcaster node in a foreground service ("This device" tab) or controls a remote headless host ("Remote host" tab).
- `desktopApp`: Compose Desktop application (remote control client).
- `headless`: JVM control daemon that starts/stops the upstream standalone JAR.

The upstream broadcaster source is incorporated under GPL-3.0. See LICENSE and the attribution notes in the `broadcaster` module; modifications to upstream code are marked with `OpenTable modification` comments.

## Android requirements

Android 9 (API 28) or newer. On Android 9-13 HTTP requests use a `HttpURLConnection`-based fallback; Android 14+ and desktop JVMs use the platform's `java.net.http`. Microsoft device-code sign-in and Xbox session management run on the phone itself; the broadcast is kept alive by a foreground service.

## Build and run

Requires JDK 17 or newer. Android builds also require Android SDK 36+.

```sh
./gradlew :desktopApp:run
./gradlew :androidApp:assembleDebug
./gradlew :headless:test
```

## Running the node on a phone

1. Open the app, stay on the "This device" tab.
2. Enter the address and port of the Bedrock server to relay joins to, plus the broadcast name, world name, game mode, and player limit.
3. Tap "Start broadcast". On first start (and when the session expires) the app shows a Microsoft device-code sign-in prompt: open the shown URL on any browser and enter the code.
4. Friends see the broadcast in their Bedrock "Friends" list and joining is relayed to the configured server.

The app must remain installed with the foreground service notification; Android may throttle a force-stopped app, so use the in-app Stop button.

## Running a headless host instead

Keep using the "Remote host" tab with the headless controller on the host that will run MCXboxBroadcast:

```sh
export OPENTOGETHER_CONTROL_TOKEN='<a random secret of at least 32 characters>'
./gradlew :headless:run --args='--jar /path/to/MCXboxBroadcastStandalone.jar --data-dir /var/lib/opentogether'
```

The daemon binds only to `127.0.0.1:8765` by default. For use from a phone or another computer, expose it through an HTTPS reverse proxy that forwards to the loopback address. Do not expose the HTTP listener directly to an untrusted network. Enter the HTTPS URL and the same control token in the app. The control token is kept in app memory only and is not saved.

The UI configures the Bedrock server address, port, broadcast name, world name, mode, and player limit. Starting the broadcast launches the upstream JAR in the daemon's data directory, writes its `config.yml`, and writes process output to `mcxboxbroadcast.log`. Microsoft device-code sign-in is performed by the upstream broadcaster on the host.

## Control API

All `/api/v1/*` endpoints require `Authorization: Bearer <token>`.

- `GET /api/v1/status`
- `GET /api/v1/config`
- `PUT /api/v1/config` with a `BroadcastConfig` JSON object
- `POST /api/v1/broadcast/start`
- `POST /api/v1/broadcast/stop`
- `GET /health` (local health check)

## License

OpenTogether is licensed under the GNU General Public License v3.0. It incorporates source from [MCXboxBroadcast](https://github.com/MCXboxBroadcast/Broadcaster), which is also GPL-3.0 licensed by rtm516 and contributors; those portions remain under their upstream license with modifications documented in the source.
