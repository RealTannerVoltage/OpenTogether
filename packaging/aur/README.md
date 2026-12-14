# AUR packaging

Two AUR packages live here, mirrored as directories. Neither is published
automatically; an AUR account pushes each directory's contents to the
corresponding AUR git repository (`ssh://aur@aur.archlinux.org/<pkgname>.git`).

- `opentogether/` — builds the Compose Desktop app from the
  `desktop-v<pkgver>` source tag using the Gradle wrapper. Requires
  `jdk17-openjdk` at build time; the resulting package bundles its own
  jlink runtime.
- `opentogether-bin/` — installs the `opentogether_<pkgver>_amd64.deb`
  asset from the `desktop-v<pkgver>` GitHub release, plus a launcher,
  .desktop entry, and icon (none of which the deb ships).

## Release flow

The daily build workflow publishes a release tagged `desktop-v<version>`
where `<version>` is the `packageVersion` in `desktopApp/build.gradle.kts`.
Releases carry the Linux installers (`.deb`, `.rpm`, `.pkg.tar.zst`), a
portable `.tar.gz`, the Windows installers (`.msi`/`.exe`), and a
`SHA256SUMS` file. Uploading to an existing release is idempotent
(`--clobber`), so re-runs replace the assets. When cutting a new desktop
version:

1. Bump `packageVersion` in `desktopApp/build.gradle.kts`.
2. After the workflow publishes the release, bump `pkgver` (reset
   `pkgrel` to 1) in both PKGBUILDs and run `updpkgsums` in each to
   replace the `SKIP` checksums with real ones.
3. Commit and push each package to its AUR repository.
