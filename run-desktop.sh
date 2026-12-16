#!/bin/sh
# Run the desktop app on *NIX-based systems. cd first so it works from any directory.
cd "$(dirname "$0")" || exit 1
exec ./gradlew :desktopApp:run
