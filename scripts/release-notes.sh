#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# SPDX-FileCopyrightText: UltimateMahjong contributors

# Prints the CHANGELOG.md section of one version, and fails if it is missing or empty.
set -euo pipefail

version="${1:?usage: release-notes.sh <version>}"
notes="$(awk -v heading="## [$version]" '
    index($0, heading) == 1 { found = 1; next }
    found && (/^## \[/ || /^\[[^]]+\]: /) { exit }
    found { print }
' CHANGELOG.md)"

if [[ -z "${notes//[[:space:]]/}" ]]; then
    echo "CHANGELOG.md has no notes for $version" >&2
    exit 1
fi
printf '%s\n' "$notes"
