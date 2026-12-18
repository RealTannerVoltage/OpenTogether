# OpenTogether

[![Daily build](https://github.com/RealTannerVoltage/OpenTogether/actions/workflows/dev-build.yml/badge.svg)](https://github.com/RealTannerVoltage/OpenTogether/actions/workflows/dev-build.yml)

You know [BedrockTogether](https://bedrocktogether.net/)? It's like that, but better, because it's completely free. (and ad-free, and GPLv3!) OpenTogether turns the Android phone already in your pocket (or that dusty desktop) into a full [MCXboxBroadcast](https://github.com/MCXboxBroadcast/Broadcaster) node: it embeds the upstream broadcaster core, signs in with your Microsoft account via device-code login, publishes the Xbox Live session, and sends joins straight to your Bedrock server. No subscriptions, no 24/7 gaming PC, no catch.

- **Broadcast from a phone or your desktop:** yeah, the whole node runs on your phone. Foreground service, Android 9+, done. Same engine on Windows, Linux, and macOS if you'd rather use the big computer
- **LAN broadcast too:** devices on the same network see the server in their Friends list without any Xbox account in the loop. Joins get relayed to the real server. It shows up under the server's own name, with the signed-in account's gamertag as the host once you've signed in (the server IP is the stand-in host before that)
- **Device-code sign-in:** no password ever typed on the device; open a URL, punch in a code, you're in
- **Material You UI (on Android):** wallpaper colors, big buttons, segmented game mode picker. It looks like Google made it, because one of them did. Desktop gets the same screen with a sensible palette
- **A welcome tour that doesn't overstay its visit:** first launch walks you through the three steps this app actually has, hands you a theme picker, then gets out of the way. Replayable from Settings if you miss it
- **Signed release APKs:** the CI build spits out a release-signed APK
- **$0, forever:** free and open source under GPL-3.0. Every line of it

## How it works

```
Xbox friends ──join──> Xbox Live session (the MCXboxBroadcast core, on your phone) ──relay──> your Bedrock server
```

The Microsoft device-code sign-in and Xbox session management run entirely on the device running the node. A foreground service keeps the broadcast alive; friends see it in their Bedrock "Friends" list and joining is relayed to the configured server.

## Project layout

| Module | Purpose |
| --- | --- |
| `broadcaster` | Vendored upstream MCXboxBroadcast core (GPL-3.0), adapted to run on Android 9+ (no AWT, no `java.net.http` requirement) |
| `shared` | The node engine, node settings, and the Compose screen. Both apps are thin shells around this |
| `androidApp` | Android Compose app: runs the broadcaster node on-device behind a foreground service |
| `desktopApp` | Compose Desktop app: the same node on Windows, Linux, and macOS |

The upstream broadcaster source is incorporated under GPL-3.0. See [LICENSE](LICENSE) and the attribution notes in the `broadcaster` module; modifications to upstream code are marked with `OpenTable modification` comments.

## Building

Requires JDK 17 or newer. Android builds also require Android SDK 37+.

```sh
./gradlew :androidApp:assembleDebug   # debug APK, for poking at things
./gradlew :androidApp:assembleRelease # release APK, properly signed if the keystore env vars are set
./gradlew :desktopApp:packageDistributionForCurrentOS # desktop installers for the OS you're on
./gradlew :headless:test              # probes DonutSMP through the broadcaster core, no UI needed
```

### CI

The [Daily build](https://github.com/RealTannerVoltage/OpenTogether/actions/workflows/dev-build.yml) workflow runs a headless test that pings DonutSMP through the broadcaster's own pipeline (if that stops working, something in the core broke), then bumps the Android version code and attaches the APK plus the desktop installers as raw files (no zip, you just download the thing) to a rolling release:

- `master`/`main` builds land on the [`dev` release](https://github.com/RealTannerVoltage/OpenTogether/releases/tag/dev)
- every other branch gets its own `dev-<branch>` release, so your experimental branch can't clobber main's build

It runs on demand and daily at 3:00 AM PST (11:00 UTC) unless nothing happens. Either way, the release always has the freshest build.

## Running the node

### On a phone

1. Open the app.
2. Enter the address and port of the Bedrock server to relay joins to, plus the broadcast name, world name, game mode, and player limit.
3. Tap **Start broadcast**. On first start (and when the session expires) the app shows a Microsoft device-code sign-in prompt: open the shown URL on any browser and enter the code.
4. Friends see the broadcast in their Bedrock "Friends" list and joining is relayed to the configured server.

The app must remain installed with the foreground service notification; Android may throttle a force-stopped app, so use the in-app Stop button.

### On a desktop

Same screen, same steps. Settings and the broadcaster cache live in `~/.config/opentogether` on Linux and macOS, or `%LOCALAPPDATA%\OpenTogether` on Windows. Grab an installer (or a portable tar.gz / pacman package on Arch) from the rolling dev release, or run it from source with `./gradlew :desktopApp:run`.

## Thanks

Shoutout to the whole (tiny) crew behind this thing:

- [RealTannerVoltage](https://github.com/RealTannerVoltage): the human who made this happen
- [mistral-vibe](https://github.com/apps/mistral-vibe): the AI pair programmer who typed a suspicious amount of the code
- [github-actions[bot]](https://github.com/RealTannerVoltage/OpenTogether/actions): builds it every single day without ever complaining
- Blacksmith: Was going to be bossed around by actions but is not able to work on personal accounts
- *Contributed to OpenTogether? Add yourself above this line, but below everyone else\*. Didn't do so? Me or another person/AI might!*

## License

OpenTogether is licensed under the GNU General Public License v3.0. It incorporates source from [MCXboxBroadcast](https://github.com/MCXboxBroadcast/Broadcaster), which is also GPL-3.0 licensed by rtm516 and contributors; those portions remain under their upstream license with modifications documented in the source.

## Footnotes
> \* adding your name is not suitable enough to be a change, you at least need to do something like make an asset, change a line of code, or fix spellings. show up with a name-only PR and you will be hearing "brother. you did *absolutely nothing!*" in the review comments
