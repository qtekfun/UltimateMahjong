# Changelog

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Changed

- A new look for the screen after solving a level, on the same table as the game.

## [1.0.0-rc.1] - 2026-11-29

### Added

- Store listing in English and Spanish, with the icon and phone screenshots drawn from the app by
  `scripts/store-images.sh`.
- A privacy policy (`docs/PRIVACY.md`) and a README for players and contributors.

### Changed

- New launcher icon, with its own shape for themed icons: there the old one showed as a plain block.

### Removed

- The app no longer asks the font provider of another app for an emoji font when it starts. A test keeps it that way.

## [0.10.0] - 2026-11-29

### Changed

- A new look for the board: thicker tiles with soft shadows, redrawn artwork for all 42 faces, a woven felt that covers
  the whole screen and new controls with icons.
- The four flower tiles now look identical, and so do the four season tiles: whatever makes a pair looks the same.
- Screens, dialogs and the game controls adapt to large font sizes without cutting words or hiding anything.
- The selection outline of the classic tiles has more contrast against the felt.
- Spanish wording reviewed.

### Added

- Import of KMahjongg `.layout` files as your own layouts, offered in the free mode layout list at any difficulty.
- Backup of all the data in one file (settings, language, path progress, history, imported levels and layouts), and
  restoring it after asking, from *Import and export*.
- Screen reader support on the board: every tile is named and said to be free or blocked, can be activated, and is read
  row by row. Selection, removed pairs, the hint asked for and the "no pairs left" and end screens are announced.

## [0.8.0] - 2026-11-29

### Added

- Settings, reached from the home screen: undo (off, limited to 1, 3, 5 or 10, or unlimited), large boards, tile theme
  with a preview, index labels, dimming of blocked tiles, light or dark theme, wallpaper colours (off by default), tile
  sound (off by default), vibration and the language of the app.
- An original soft tile click, synthesised by `scripts/synth-click.py`.
- About screen, reached from Settings: version, licence, link to the source, credits and the licences of the
  third-party software.
- Export of a level as a file, from the game and the end screen: save it with the system file picker or share it. The
  app needs no permission for either.
- Export of a range of up to 500 path levels as one level pack.
- Import of level and pack files, from *Import* on the home screen. Every file is checked first, and a refused one says
  why. Imported levels are listed, played like free levels, exported again or deleted.
- *Reset statistics* and *Reset path progress*, two separate actions in Settings, each asking first.
- Free mode suggests a difficulty from the last ten free games, in a *Suggested* chip. It is preselected until
  another difficulty is chosen, and appears nowhere else.
- Statistics screen, reached from the home screen: games played and solved, averages of time, hints and undos by
  difficulty, a chart of the difficulty of the solved levels over time, and the history of games, each with *Play
  again* for the very same level and *Export*. No statistic is shown during play.

## [0.7.0] - 2026-11-29

### Added

- End screen after solving a level, with difficulty, time, hints and undos, and two buttons of the same size and
  style: *Continue* (the next path level, or back to the free mode setup) and *Exit*. Nothing is celebrated or
  starts by itself. *Export level* is shown but not available yet.
- Free mode setup: any difficulty (typed, or a slider up to 100), a random shape or one of the 72 classic
  layouts picked from a list with their shapes, and a random or typed seed.
- Path mode: an endless sequence of levels, the same on every device, with *Continue path* on the home screen.
  Only solving the current level moves on. Solved levels are listed with their date and can be played again.
- A history of games, kept on the device: every solved or given up game with its mode, difficulty, seed, layout,
  dates, active time, hints, undos and result. Nothing of it is shown during play. The saved game of earlier
  versions is kept when the database is upgraded.
- Home screen in place of the provisional start screen: a still picture of tiles on felt, Continue when there is a
  game to go back to, and free mode.
- A Material 3 Expressive theme for the whole app, light and dark, in jade colours, serif titles, rounded shapes
  and shared buttons, cards and choice groups.
- The time actually spent on a game is measured while the app is in the foreground and kept with the saved game. It is
  not shown during play, and does not count while another screen covers the game.
- Tiles with visible thickness, a soft shadow and a felt table under them.
- Dark and high-contrast tile themes, optional index labels and optional dimming of blocked tiles, ready for the
  settings screen.

### Fixed

- The tile gallery is no longer part of any build. Debug builds had a second icon for it, and after opening it the
  game's own icon showed the gallery too, because both shared one Android task.
- The board is larger. The game screen hides the system bars (a swipe from an edge shows them for a moment) and stays
  clear of the display cutout. In landscape the buttons are in a column at each side, so the board takes the whole
  height.

## [0.6.0] - 2026-11-28

### Added

- Original tile artwork for the 42 faces (Classic theme) with a bundled font subset; a tile gallery in debug builds.
- Board renderer: fitted to the screen, pinch zoom up to 4×, pan, tap on the topmost tile, selection, hint, shake and
  removal effects.
- Playable game screen with hint, undo, redo, restart and the "No pairs left" dialog, in English and Spanish, with a
  provisional start screen.
- The game is saved after every move and comes back as it was, also after the system closes the app.

### Changed

- Generator version 3: up to 96 candidates (was 48), reached sooner, which makes mid and late levels a little harder.
  Levels differ from those of 0.5.0.

## [0.5.0] - 2026-11-28

### Added

- Engine: playout evaluator and hardness score.
- Engine: exact solver with hints; imported levels that cannot be solved are rejected.
- Difficulty bench (`tools/bench`), a workflow to run it on demand and a short run on every pull request.

### Changed

- Generator version 2: the level generator now measures every candidate and picks the one closest to the target
  difficulty, so the same seed and difficulty give a different level than in 0.4.0.

## [0.4.0] - 2026-11-28

### Added

- Engine: level generator and the endless path, pinned by golden tests (generator version 1).
- Engine: removal-order builder, which makes every generated deal solvable.
- Engine: face group choice and face assignment, controlled by similarity and token spread.
- Engine: difficulty parameters and a procedural generator of symmetric, supported layouts.

## [0.3.0] - 2026-11-28

### Added

- Engine: deterministic random numbers (SplitMix64, PCG32 with forked streams).
- Engine: board model (positions, faces, match classes, layouts, tile sets).
- Engine: free-tile rules, matchable pairs and layout validation.
- Engine: game state and reducer with selection, hints, undo and redo.
- Engine: level, pack and layout JSON with canonical level ids and import validation.

## [0.2.0] - 2026-11-28

### Added

- Parser for KMahjongg `.layout` files (versions 1.0 and 1.1) with line and column errors.
- 72 classic layouts from KMahjongg bundled with the app, converted by `tools/layout-import`, with their notice.

## [0.1.0] - 2026-11-28

### Added

- Project skeleton: `:engine`, `:app`, `:tools:layout-import` and `:tools:bench` modules, with a placeholder screen.
- Quality tooling: Spotless with ktlint, detekt, Android lint with warnings as errors, Kover thresholds, JUnit 5 and Kotest in `:engine`.
- CI: six checks on pull requests and `main`, Dependabot, and Gradle dependency verification.
- Release pipeline: signed APK published from `v*` tags, shrunk release build, version code derived from `appVersion`, store metadata.

[Unreleased]: https://github.com/qtekfun/UltimateMahjong/compare/v0.8.0...HEAD
[1.0.0-rc.1]: https://github.com/qtekfun/UltimateMahjong/compare/v0.10.0...v1.0.0-rc.1
[0.10.0]: https://github.com/qtekfun/UltimateMahjong/compare/v0.8.0...v0.10.0
[0.8.0]: https://github.com/qtekfun/UltimateMahjong/compare/v0.7.0...v0.8.0
[0.7.0]: https://github.com/qtekfun/UltimateMahjong/compare/v0.6.0...v0.7.0
[0.6.0]: https://github.com/qtekfun/UltimateMahjong/compare/v0.5.0...v0.6.0
[0.5.0]: https://github.com/qtekfun/UltimateMahjong/compare/v0.4.0...v0.5.0
[0.4.0]: https://github.com/qtekfun/UltimateMahjong/compare/v0.3.0...v0.4.0
[0.3.0]: https://github.com/qtekfun/UltimateMahjong/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/qtekfun/UltimateMahjong/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/qtekfun/UltimateMahjong/releases/tag/v0.1.0
