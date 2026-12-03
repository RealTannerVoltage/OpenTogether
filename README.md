# OpenTogether

OpenTogether is a Kotlin Multiplatform Compose client for configuring and controlling a headless [MCXboxBroadcast](https://github.com/MCXboxBroadcast/Broadcaster) standalone host.

## Project layout

- `shared`: KMP models, API client, and Compose UI shared by Android and desktop.
- `androidApp`: Android Compose application.
- `desktopApp`: Compose Desktop application.
- `headless`: JVM control daemon that starts/stops the upstream standalone JAR.

The upstream broadcaster is a separate process. This project does not copy or link its GPL-3.0 source; download and use the standalone JAR from the upstream project and follow its license and account/TOS guidance.

## Build and run

Requires JDK 17 or newer. Android builds also require Android SDK 36.

```sh
./gradlew :desktopApp:run
./gradlew :androidApp:assembleDebug
./gradlew :headless:test
```

Run the headless controller on the host that will run MCXboxBroadcast:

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
