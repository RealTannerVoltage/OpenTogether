# OpenTogether

[![Daily build](https://github.com/RealTannerVoltage/OpenTogether/actions/workflows/daily-build.yml/badge.svg)](https://github.com/RealTannerVoltage/OpenTogether/actions/workflows/daily-build.yml)

You know [BedrockTogether](https://bedrocktogether.net/)? It's like that, but better, because it's completely free. (and ad-free, and GPLv3!) OpenTogether turns the Android phone already in your pocket into a full [MCXboxBroadcast](https://github.com/MCXboxBroadcast/Broadcaster) node: it embeds the upstream broadcaster core, signs in with your Microsoft account via device-code login, publishes the Xbox Live session, and sends joins straight to your Bedrock server. No subscriptions, no 24/7 gaming PC, no catch. Want to run the node on a real machine instead? It drives a headless MCXboxBroadcast host as a remote control too.

- **Broadcast from a phone:** yeah, the whole node runs on your phone. Foreground service, Android 9+, done. That dusty desktop can finally sleep
- **Remote control:** got a headless MCXboxBroadcast host running elsewhere? Drive it from the app or the desktop client
- **Device-code sign-in:** no password ever typed on the device; open a URL, punch in a code, you're in
- **Signed release APKs:** the CI build spits out a release-signed APK and desktop installers
- **$0, forever:** free and open source under GPL-3.0. Every line of it

## How it works

```
Xbox friends ──join──> Xbox Live session (the MCXboxBroadcast core, on your phone) ──relay──> your Bedrock server
```

The Microsoft device-code sign-in and Xbox session management run entirely on the device running the node. A foreground service keeps the broadcast alive; friends see it in their Bedrock "Friends" list and joining is relayed to the configured server.

## Project layout

| Module | Purpose |
| --- | --- |
| `broadcaster` | Vendored upstream MCXboxBroadcast core (GPL-3.0), adapted to run on Android 9+ (no AWT, no `java.net.http` requirement) and desktop JVMs |
| `shared` | KMP models, API client, and Compose UI shared by Android and desktop |
| `androidApp` | Android Compose app: runs the node on-device ("This device" tab) or controls a headless host ("Remote host" tab) |
| `desktopApp` | Compose Desktop remote-control client |
| `headless` | JVM control daemon that starts/stops the upstream standalone JAR |

The upstream broadcaster source is incorporated under GPL-3.0. See [LICENSE](LICENSE) and the attribution notes in the `broadcaster` module; modifications to upstream code are marked with `OpenTable modification` comments.

## Building

Requires JDK 17 or newer. Android builds also require Android SDK 37+.

```sh
./gradlew :desktopApp:run             # yeet the desktop client into action
./gradlew :androidApp:assembleDebug   # debug APK, for poking at things
./gradlew :androidApp:assembleRelease # release APK, properly signed if the keystore env vars are set
./gradlew :headless:test              # make sure the headless brain still brain
```

### CI

The [Daily build](https://github.com/RealTannerVoltage/OpenTogether/actions/workflows/daily-build.yml) workflow checks out the branch that triggered it, bumps the Android version code, and attaches everything as raw files (no zip, you just download the thing) to a rolling release:

- `master`/`main` builds land on the [`dev` release](https://github.com/RealTannerVoltage/OpenTogether/releases/tag/dev)
- every other branch gets its own `dev-<branch>` release, so your experimental branch can't clobber main's build
- a release-signed Android APK, plus desktop installers: `.msi`, `.exe`, `.deb`, `.rpm`, `.pkg.tar.zst`, and a portable `.tar.gz`

It runs on every push, on demand, and daily at 3:00 AM PST (11:00 UTC) unless nothing happens. Or the other way around. Either way, the release always has the freshest build.

## Running the node on a phone

1. Open the app and stay on the **This device** tab.
2. Enter the address and port of the Bedrock server to relay joins to, plus the broadcast name, world name, game mode, and player limit.
3. Tap **Start broadcast**. On first start (and when the session expires) the app shows a Microsoft device-code sign-in prompt: open the shown URL on any browser and enter the code.
4. Friends see the broadcast in their Bedrock "Friends" list and joining is relayed to the configured server.

The app must remain installed with the foreground service notification; Android may throttle a force-stopped app, so use the in-app Stop button.

## Running a headless host instead

Keep using the **Remote host** tab with the headless controller on the host that will run MCXboxBroadcast:

```sh
export OPENTOGETHER_CONTROL_TOKEN='<a random secret of at least 32 characters>'
./gradlew :headless:run --args='--jar /path/to/MCXboxBroadcastStandalone.jar --data-dir /var/lib/opentogether'
```

The daemon binds only to `127.0.0.1:8765` by default. For use from a phone or another computer, expose it through an HTTPS reverse proxy that forwards to the loopback address. Do not expose the HTTP listener directly to an untrusted network. Enter the HTTPS URL and the same control token in the app. The control token is kept in app memory only and is not saved.

The UI configures the Bedrock server address, port, broadcast name, world name, mode, and player limit. Starting the broadcast launches the upstream JAR in the daemon's data directory, writes its `config.yml`, and writes process output to `mcxboxbroadcast.log`. Microsoft device-code sign-in is performed by the upstream broadcaster on the host.

## Control API

All `/api/v1/*` endpoints require `Authorization: Bearer <token>`.

| Method | Endpoint | Description |
| --- | --- | --- |
| GET | `/api/v1/status` | Current broadcast status |
| GET | `/api/v1/config` | Current broadcast configuration |
| PUT | `/api/v1/config` | Update configuration (`BroadcastConfig` JSON) |
| POST | `/api/v1/broadcast/start` | Start the broadcast |
| POST | `/api/v1/broadcast/stop` | Stop the broadcast |
| GET | `/health` | Local health check |

## Thanks

Shoutout to the whole (tiny) crew behind this thing:

- [RealTannerVoltage](https://github.com/RealTannerVoltage): the human who made this happen
- [mistral-vibe](https://github.com/apps/mistral-vibe): the AI pair programmer who typed a suspicious amount of the code
- [github-actions[bot]](https://github.com/RealTannerVoltage/OpenTogether/actions): builds it every single day without ever complaining
- *Contributed to OpenTogether? Add yourself above this line, but below everyone else\*. Didn't do so? Me or another person/AI might!*

## License

OpenTogether is licensed under the GNU General Public License v3.0. It incorporates source from [MCXboxBroadcast](https://github.com/MCXboxBroadcast/Broadcaster), which is also GPL-3.0 licensed by rtm516 and contributors; those portions remain under their upstream license with modifications documented in the source.

## Footnotes
> \* adding your name is not suitable enough to be a change, you at least need to do something like make an asset, change a line of code, or fix spellings. show up with a name-only PR and you will be hearing "brother. you did *absolutely nothing!*" in the review comments