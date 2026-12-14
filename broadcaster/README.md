# broadcaster

Vendored copy of the [MCXboxBroadcast](https://github.com/MCXboxBroadcast/Broadcaster) `core` module by rtm516 and contributors, licensed GPL-3.0 (see the repository root LICENSE).

Modifications from upstream (also marked with `OpenTable modification` comments in the source):

- `BuildData.java` is static instead of blossom-template generated.
- `core/http/` adds a minimal, API-compatible replacement for the subset of `java.net.http` the code uses, so the same call sites run on desktop JVMs and Android 14+ (real `java.net.http`) and on older Android versions (an `HttpURLConnection` engine). The engine is chosen once at runtime.
- `AuthManager` picks the auth library's `URLConnection` executor when `java.net.http` is unavailable.
- `FileStorageManager` falls back to a file-based player history store when sqlite-jdbc cannot load (it ships desktop natives only) and uses `Files.readAllBytes`/`write` instead of `readString`/`writeString`.
- `GalleryManager` hashes raw image bytes instead of decoded AWT pixel data; AWT is not available on Android.
- Small Java 9+ API replacements (`String.formatted`/`isBlank`/`repeat`, `Map.of`) for Android 9 compatibility.
