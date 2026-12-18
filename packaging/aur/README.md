# AUR packaging

Two AUR packages live here, mirrored as directories. Neither is published
automatically; an AUR account pushes each directory's contents to the
corresponding AUR git repository (`ssh://aur@aur.archlinux.org/<pkgname>.git`).

- `opentogether/` — builds the Compose Desktop app from the
  `desktop-v<pkgver>` source tag using the Gradle wrapper. Requires
  `jdk17-openjdk` at build time; the resulting package bundles its own
  jlink runtime.
- `opentogether-bin/` — installs the `OpenTogether-desktop-v<pkgver>-amd64.deb`
  asset from the `desktop-v<pkgver>` GitHub release, plus a launcher,
  .desktop entry, and icon (none of which the deb ships).

## Installing

With an AUR helper (paru, yay, whatever you got):

```sh
# prebuilt: downloads the release deb, installs it, adds launcher and icon
paru -S opentogether-bin

# from source: compiles the desktop-v<pkgver> tag with the gradle wrapper
# (needs jdk17-openjdk, everything else gets bundled)
paru -S opentogether
```

Without a helper, the old-fashioned way: grab the PKGBUILD directory's
contents, run `makepkg -si` inside it. `opentogether` conflicts with
`opentogether-bin`, so pick one.

## Release flow

Release assets wear the tag on their sleeve: `OpenTogether-<tag>.apk`,
`OpenTogether-<tag>-Installer.exe` for Windows (NSIS installer), and
`OpenTogether-<tag>-amd64-linux.<ext>` for everything else (`.deb`,
`.rpm`, `.pkg.tar.zst`, `.AppImage`, `.tar.gz`). The daily build workflow
publishes dev releases tagged `dev-<shortsha>`. Uploading to an existing
release is idempotent (`--clobber`), so re-runs replace the assets. When
cutting a new desktop version:

1. Bump `packageVersion` in `desktopApp/build.gradle.kts`.
2. After the workflow publishes the release, bump `pkgver` (reset
   `pkgrel` to 1) in both PKGBUILDs and run `updpkgsums` in each to
   replace the `SKIP` checksums with real ones.
3. Commit and push each package to its AUR repository.
