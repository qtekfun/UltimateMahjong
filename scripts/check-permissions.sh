#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# SPDX-FileCopyrightText: UltimateMahjong contributors

# Prints the permissions of an APK and fails if it declares a forbidden one.
set -euo pipefail

apk="${1:?usage: check-permissions.sh <apk>}"
analyzer="$(command -v apkanalyzer || echo "${ANDROID_HOME:?}/cmdline-tools/latest/bin/apkanalyzer")"

permissions="$("$analyzer" manifest permissions "$apk")"
printf 'Permissions of %s:\n%s\n' "$apk" "$permissions"

forbidden='android\.permission\.(INTERNET|ACCESS_NETWORK_STATE|ACCESS_WIFI_STATE|POST_NOTIFICATIONS)'
if grep -Eq "$forbidden" <<<"$permissions"; then
    echo "Forbidden permission found." >&2
    exit 1
fi
echo "No forbidden permissions."
