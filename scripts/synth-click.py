#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# SPDX-FileCopyrightText: UltimateMahjong contributors

"""Writes the tile sound: a short, soft click, as of two bone tiles touching.

Original sound, synthesised from a few damped sine waves and a trace of noise. The output is the same on every run.

Usage: scripts/synth-click.py [output.wav]
"""

import math
import random
import struct
import sys
import wave
from pathlib import Path

RATE = 22_050
SECONDS = 0.05
PEAK = 0.5
# (frequency in Hz, amplitude, time in seconds for the amplitude to fall by 1/e)
PARTIALS = ((1_850.0, 1.0, 0.0070), (3_120.0, 0.55, 0.0045), (760.0, 0.35, 0.0100))
NOISE_AMPLITUDE = 0.5
NOISE_DECAY = 0.0012
ATTACK = 0.0006
RELEASE = 0.005

DEFAULT_OUTPUT = Path(__file__).resolve().parent.parent / "app/src/main/res/raw/tile_click.wav"


def samples():
    noise = random.Random(144)
    count = int(RATE * SECONDS)
    previous = 0.0
    for index in range(count):
        t = index / RATE
        tone = sum(a * math.exp(-t / decay) * math.sin(2 * math.pi * f * t) for f, a, decay in PARTIALS)
        white = noise.uniform(-1.0, 1.0)
        # The difference of successive values keeps only the bright part of the noise.
        tone += NOISE_AMPLITUDE * math.exp(-t / NOISE_DECAY) * (white - previous) / 2
        previous = white
        # Short ramps at both ends, so that nothing pops.
        envelope = min(1.0, t / ATTACK, (count - 1 - index) / (RATE * RELEASE))
        yield tone * envelope


def main():
    output = Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT_OUTPUT
    values = list(samples())
    scale = PEAK * 32_767 / max(abs(v) for v in values)
    output.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(output), "wb") as file:
        file.setnchannels(1)
        file.setsampwidth(2)
        file.setframerate(RATE)
        file.writeframes(b"".join(struct.pack("<h", round(v * scale)) for v in values))


if __name__ == "__main__":
    main()
