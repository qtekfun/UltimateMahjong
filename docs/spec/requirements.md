# UltimateMahjong — Requirements

IDs are stable; reference them in PRs and tests (e.g. `// covers R-GAME-4`).

## Glossary

- **Position:** a slot `(x, y, z)` on the board where a tile can sit. Units are half-tiles in x/y; z is the layer (0 = bottom).
- **Layout:** a set of positions (an even number of them).
- **Deal / level:** a layout plus a tile face for every position.
- **Free tile:** a tile with no tile covering it from above and with its left side or its right side open (see `design.md` §3.2).
- **Pair:** two free tiles whose faces match (same face; or any two flowers; or any two seasons).
- **Difficulty:** an integer `d ≥ 1` requested by the player or the path, mapped to generator parameters and a target measured hardness (`design.md` §6).

## R-GAME — Core game

- **R-GAME-1** The player taps a free tile to select it; tapping a second free tile that matches removes both. Tapping a non-matching free tile moves the selection to it. Tapping the selected tile deselects it. Tapping a blocked tile does nothing except a short, subtle shake (no sound by default).
- **R-GAME-2** The game is won when all tiles are removed.
- **R-GAME-3** Every generated deal is solvable (guaranteed by construction, verified by tests).
- **R-GAME-4** When there are zero matchable free pairs and tiles remain, show a neutral dialog "No pairs left" with: *Undo* (only if undo is enabled and possible), *Restart level*, *Exit*. Never warn earlier, never warn that the position is unwinnable while pairs remain.
- **R-GAME-5** No shuffle feature.
- **R-GAME-6** Board supports pinch-zoom and pan; it fits the screen by default in portrait and landscape. Rotation keeps game state.
- **R-GAME-7** The game auto-saves after every move; leaving and returning (or process death) resumes exactly where it was.
- **R-GAME-8** Tile set: standard 144-tile set (4 × 34 suit/honour faces + 4 flowers + 4 seasons). Smaller boards use a subset of faces, always in groups that keep the deal consistent (`design.md` §5.4).

## R-HELP — Hints and undo

- **R-HELP-1** A hint button highlights one valid pair until the next action. Hints appear **only** when the button is tapped. If the solver can find a pair that keeps the game solvable within its time budget, that pair is shown; otherwise any valid pair.
- **R-HELP-2** Each hint use is counted for the current game and stored in statistics. Hints are never penalised in any other way and never limited.
- **R-HELP-3** Undo is configured in Settings: *Off*, *Limited* (N per game, N ∈ {1, 3, 5, 10}) or *Unlimited*. Default *Unlimited*. Redo is available while no new move has been made after undoing.
- **R-HELP-4** Undo uses are counted in statistics.

## R-MODE — Modes and progression

- **R-MODE-1 Path mode:** an endless sequence of levels 1, 2, 3, … Level `n` uses difficulty `n` and a seed derived deterministically from `n` (`design.md` §6.5), so the path is identical on every install and every device. The player's current path level is saved.
- **R-MODE-2** After finishing a level (won) in path mode, show the end screen (R-END). *Continue* starts level `n+1`; *Exit* returns home. Losing (restart/exit from R-GAME-4) does not advance the path.
- **R-MODE-3** The player may replay any already-completed path level from a simple list (number + date solved), without stars, ranks or scores.
- **R-MODE-4 Free mode:** the player chooses difficulty (number field + slider, no upper limit in the field; slider covers 1–100), layout type (*Procedural* or one of the classic layouts) and seed (*Random* or typed). A "Suggested: d" chip shows the recommended difficulty (R-STAT-4); it is preselected but never forced.
- **R-MODE-5** Classic layouts are available in free mode. In path mode, every 10th level (10, 20, 30, …) uses a classic layout chosen deterministically (`design.md` §6.5) when its tile count is allowed at that difficulty; otherwise procedural.
- **R-MODE-6** Difficulty has no upper bound. Measured hardness is non-decreasing on average with `d` (verified by the bench, `design.md` §6.6).
- **R-MODE-7** Setting *Large boards* (default off) allows boards beyond 144 tiles (up to 288, two tile sets) at high difficulty.

## R-END — End-of-level screen

- **R-END-1** Shows: "Level solved" (or "Level n solved"), difficulty, active time, hints used, undos used. Calm visual, no animation beyond a short fade, no sound by default.
- **R-END-2** Two buttons of identical size, style and emphasis: *Continue* and *Exit*. Neither is focused or highlighted by default. No countdown, no auto-advance, no "one more?" text.
- **R-END-3** In free mode *Continue* returns to the free-mode setup with the same parameters (new random seed if seed was random).
- **R-END-4** An *Export level* action is available on the end screen (secondary, text button).

## R-AA — Anti-addiction (non-negotiable)

- **R-AA-1** None of these mechanics exist anywhere in the app: streaks, daily rewards, currencies, achievements/badges, leaderboards, notifications of any kind, loot or random rewards, countdown timers, auto-starting the next level, visible play timer during a game, "you're X% better than others", confetti/jackpot effects, nag dialogs to keep playing.
- **R-AA-2** No notifications: the app does not request `POST_NOTIFICATIONS` and posts none.
- **R-AA-3** No visible timer during play. Active time is measured (paused when the app is not in foreground) and only shown on the end screen and in statistics.
- **R-AA-4** No sounds by default. Optional soft tile sound in Settings (off by default). Haptics optional (on by default, subtle).
- **R-AA-5** The home screen shows *Continue path (level n)*, *Free mode*, *Statistics*, *Import*, *Settings*. No badges, counters or "new" dots.
- **R-AA-6** The app declares no network permission and includes no dependency that does.

## R-STAT — Statistics

- **R-STAT-1** Every finished or abandoned game is stored: mode, path level (if any), difficulty, generator version, seed, layout id, tile count, started/ended timestamps, active time, hints, undos, result (*won*, *no pairs left → restarted*, *exited*).
- **R-STAT-2** A separate Statistics screen shows: games played and solved; per-difficulty-band averages (active time, hints, undos); a line chart of solved difficulty over time; a history list. Nothing from statistics is shown during a game.
- **R-STAT-3** Each history entry can regenerate the exact level (replay) and export it.
- **R-STAT-4** Suggested difficulty for free mode: computed from the last 10 free-mode games (`design.md` §9.3). Shown only as the chip in R-MODE-4.
- **R-STAT-5** Settings has *Reset statistics* with confirmation. It does not reset path progress (separate action *Reset path progress*).

## R-EXP — Export and import

- **R-EXP-1** Export the current/finished level as a single JSON file (`design.md` §7.1) via the system file picker (Storage Access Framework, `ACTION_CREATE_DOCUMENT`) or via the Android share sheet. Default file name `ultimatemahjong-<mode>-d<difficulty>-<seed>.json`.
- **R-EXP-2** Export a range of path levels (from A to B, max 500) as one level-pack JSON (`design.md` §7.2).
- **R-EXP-3** The exported file contains the full layout and every tile face, so it can be played without regenerating; it also contains generator info when the level came from the generator.
- **R-EXP-4** Import a level or pack JSON via `ACTION_OPEN_DOCUMENT`. Validation (`design.md` §7.3); invalid files show a clear error naming the problem. Imported levels appear in an *Imported* list and are played like free-mode levels.
- **R-EXP-5** Import KMahjongg `.layout` files as custom layouts (`design.md` §8), playable in free mode with any difficulty.
- **R-EXP-6** Backup: export/import of all app data (settings, path progress, statistics, imported levels) as one JSON file. Import replaces current data after confirmation.

## R-UI — Interface

- **R-UI-1** Kotlin + Compose, Material 3 Expressive, dynamic colour on Android 12+, light/dark following the system with manual override.
- **R-UI-2** Tile themes: *Classic* (ivory tiles), *Dark*, *High contrast*. Option *Index labels* (small corner label like `B3`, `D7`, `C1`, `E`, `R`) for accessibility, off by default; forced on in *High contrast*.
- **R-UI-3** Free tiles are visually distinguishable from blocked ones only if the setting *Dim blocked tiles* is on (default off — finding free tiles is part of the mental training).
- **R-UI-4** Languages: English (default) and Spanish, following the system locale with in-app override (per-app language API).
- **R-UI-5** Accessibility: every tile has a TalkBack description ("Bamboo 3, free" / "…, blocked"); touch targets meet 48 dp at the default zoom or the board offers zoom; colour is never the only carrier of information.
- **R-UI-6** About screen: version, licence, credits to KMahjongg and GNOME Mahjongg (inspiration and layouts), list of third-party licences, link to source.

## R-NFR — Non-functional

- **R-NFR-1** Generating a level up to 144 tiles takes < 1.5 s on the Pixel 8 at any difficulty (p95), off the main thread, with a calm loading indicator.
- **R-NFR-2** Hint computation returns within 300 ms (solver budget), falling back to any valid pair.
- **R-NFR-3** 60 fps board interaction on both test devices with 144 tiles.
- **R-NFR-4** APK size < 15 MB.
- **R-NFR-5** Works on any Android 12+ phone with or without Google services. Test devices: Pixel 8, OPPO Find X9 Ultra (global ROM).
