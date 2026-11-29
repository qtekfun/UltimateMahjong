#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# SPDX-FileCopyrightText: UltimateMahjong contributors

# Draws the store icon (from the app's own launcher icon) and the phone screenshots (from the real screens, rendered
# on the JVM with Robolectric) and puts them into fastlane/metadata. Extra arguments are passed to Gradle.
# Look at the pictures before committing them.
set -euo pipefail

cd "$(dirname "$0")/.."
rendered=app/build/outputs/screenshots/store
rm -rf "$rendered"
./gradlew :app:testDebugUnitTest --rerun --tests '*.store.*' "$@"

for locale in en-US es-ES; do
    images="fastlane/metadata/android/$locale/images"
    mkdir -p "$images/phoneScreenshots"
    cp "$rendered/icon.png" "$images/icon.png"
    rm -f "$images/phoneScreenshots/"*.png
    cp "$rendered/$locale/"*.png "$images/phoneScreenshots/"
done
echo "Store images written to fastlane/metadata/android."
