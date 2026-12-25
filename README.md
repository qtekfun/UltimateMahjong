<img src="fastlane/metadata/android/en-US/images/icon.png" alt="" width="96">

# UltimateMahjong

Mahjong solitaire for Android that works fully offline, makes endless solvable levels from a seed, and is deliberately
designed not to be addictive. No ads, no tracking, no network permission.

<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_game.png" alt="A turtle board during a game" width="200">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_home.png" alt="The home screen" width="200">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_layouts.png" alt="The list of classic layouts" width="200">
</p>

The pictures are drawn on a computer from the app's own screens (`scripts/store-images.sh`).

## Features

- **Path mode:** numbered levels without end, of rising difficulty. A level is the same on every device running the
  same version of the level generator. Every tenth level uses a classic layout when its size suits the difficulty.
- **Free mode:** any difficulty, a random shape or one of 72 classic layouts, a random or typed seed. A suggested
  difficulty follows your latest games. Optional boards of up to 288 tiles.
- **Always solvable:** every generated deal has a solution. Wrong choices can still leave you without pairs.
- **Help only on request:** a hint button; undo and redo, which can be limited or switched off.
- **Saved as you go:** the game comes back as you left it.
- **Statistics:** games played and solved, averages by difficulty, a chart, and a history to play again or export from.
- **Level files:** export a level or a range of up to 500 path levels; import level and pack files.
- **Your own layouts:** import KMahjongg `.layout` files of up to 288 tiles and play them in free mode at any difficulty.
- **Backup:** settings, path progress, history, imported levels and layouts in one file, to restore later or on another
  phone. The game in progress is not included.
- **Look and feel:** classic, dark and high-contrast tiles, corner labels, dimming of blocked tiles, light and dark
  theme, optional wallpaper colours, optional tile sound, vibration, zoom and pan, portrait and landscape, English and
  Spanish.
- **Accessibility:** with a screen reader, every tile is named and said to be free or blocked; screens adapt to large
  font sizes.

### What it does not do

No streaks, daily rewards, currencies, achievements, leaderboards or notifications. No timer on screen while you play,
no confetti, no level that starts by itself. Sound is off until you switch it on. The only thing the game tells you
unasked while you play is that there are no pairs left.

## Privacy

The app has no network permission and collects nothing. See the [privacy policy](docs/PRIVACY.md).

## Install

Needs Android 12 or later. Google services are not required.

1. From the [latest release](https://github.com/qtekfun/UltimateMahjong/releases/latest), download
   `UltimateMahjong-<version>.apk` and `SHA256SUMS.txt`.
2. Optionally check the download: `sha256sum -c SHA256SUMS.txt`.
3. Open the APK on the phone and allow the installation when Android asks.

The app does not update itself; install newer releases over the old one. This page describes the `master` branch, which
may be ahead of the latest release: the [changelog](CHANGELOG.md) says what each version holds.

## Build

Needs JDK 21 and the Android SDK with platform 37.1 (`ANDROID_HOME`, or `sdk.dir` in `local.properties`).

```bash
./gradlew assembleDebug      # app/build/outputs/apk/debug/
./gradlew assembleRelease    # unsigned unless the signing variables are set, see docs/RELEASING.md
```

## Contribute

Before a pull request, this should pass locally:

```bash
./gradlew --dependency-verification strict spotlessCheck detekt lint test koverVerify assembleDebug assembleRelease
```

- The documents in `docs/spec/` are the source of truth. Choices made on top of them are in `docs/DECISIONS.md`.
- Nothing that needs the network or tries to bring the player back is accepted (requirements, section R-AA).
- `engine/` is plain Kotlin without Android. A change that alters the level made for some seed and difficulty must
  raise `GENERATOR_VERSION` and update the golden tests.
- User-facing text goes in `values/` and `values-es/`. Source files carry the SPDX header.
- Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/).
- A new dependency needs agreement first. Gradle verifies checksums (`gradle/verification-metadata.xml`).

## Layout

| Path | Contents |
|---|---|
| `engine/` | Rules, generator, solver, difficulty and file formats, pure Kotlin/JVM |
| `app/` | The Android app (Jetpack Compose, Material 3) |
| `tools/layout-import/` | Converts the KMahjongg layouts into the app's assets |
| `tools/bench/` | Difficulty bench |
| `scripts/` | Permission check, release notes, tile font, click sound, store pictures |
| `fastlane/metadata/` | Store listing in English and Spanish |
| `docs/` | Specification, decisions, research, privacy and releasing |

## Licence and credits

UltimateMahjong is free software under the [GNU General Public License](LICENSE), version 3 or later, with no warranty.

- The classic layouts are converted from [KMahjongg](https://invent.kde.org/games/kmahjongg), by the KDE Games team and
  Alexey Charkov, under GPL-2.0-or-later. The [notice](app/src/main/assets/layouts/classic/NOTICE.md) credits each one.
- KMahjongg and [GNOME Mahjongg](https://gitlab.gnome.org/GNOME/gnome-mahjongg) were studied for inspiration; none of
  their code is used.
- Chinese characters on the tiles: a subset of Noto Serif CJK, © Adobe, SIL Open Font License 1.1.
- The tile artwork, icon and click sound were made for this project.
- Third-party libraries and their licences are listed in the app, under *Settings*, *About*.
