#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# SPDX-FileCopyrightText: UltimateMahjong contributors

# Builds the glyph subset used on the tile faces (design §10.2) from a Noto Serif CJK variable font collection.
# Needs fonttools (pyftsubset and fonttools on PATH).
set -euo pipefail

source="${1:?usage: subset-font.sh <NotoSerifCJK-VF.ttc>}"
out="app/src/main/res/font/noto_serif_cjk_tiles.otf"
glyphs="一二三四五六七八九萬東南西北中發梅蘭菊竹春夏秋冬"
# Face 3 of the collection is the Traditional Chinese variant.
font_number=3
weight=700

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

pyftsubset "$source" --font-number="$font_number" --text="$glyphs" --layout-features='' --name-IDs='*' \
    --output-file="$work/subset.otf"
fonttools varLib.instancer "$work/subset.otf" wght="$weight" --output "$work/instance.otf"
# CFF rather than CFF2, which older font renderers handle better.
fonttools cffLib.CFF2ToCFF "$work/instance.otf" -o "$out"
echo "wrote $out"
