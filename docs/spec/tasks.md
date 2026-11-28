# UltimateMahjong — Phased plan

Work top to bottom. One PR per task (split large ones). Each task lists what "done" means; do not move on until it is true and CI is green. Release at the end of each phase with the version shown (`ci-release.md` §6).

| Phase | Theme | Release |
|---|---|---|
| 0 | Repo, CI, release pipeline | 0.1.0 |
| 1 | Research ("reverse engineering") + layout import | 0.2.0 |
| 2 | Engine core: model, rules, RNG, reducer, formats | 0.3.0 |
| 3 | Generator: removal order, faces, procedural layouts | 0.4.0 |
| 4 | Solver, hardness, difficulty curve, bench — **STOP for owner review** | 0.5.0 |
| 5 | Tile art, board, playable game — **STOP for device test** | 0.6.0 |
| 6 | Path mode, free mode, end screen, resume | 0.7.0 |
| 7 | Statistics and suggested difficulty | 0.8.0 |
| 8 | Export, import, backup | 0.9.0 |
| 9 | Settings, themes, accessibility, i18n polish | 0.10.0 |
| 10 | Performance, F-Droid metadata, release candidate | 1.0.0-rc.1 |

---

## Phase 0 — Repo, CI, release pipeline

**T0.1 Project skeleton.** Gradle Kotlin DSL, version catalog, modules `:engine` (JVM), `:app` (Android, minSdk 31, target/compile latest stable), `:tools:layout-import`, `:tools:bench` (JVM apps). Placeholder Compose screen "UltimateMahjong". GPL-3.0 `LICENSE`, `README.md`, `CHANGELOG.md`, `PROGRESS.md`, `docs/HUMAN_TASKS.md`, REUSE-style SPDX headers. Specs moved to `docs/spec/`.
*Done:* `./gradlew assembleDebug test` works locally; app launches showing the placeholder.

**T0.2 Quality tooling.** Spotless+ktlint, detekt (config committed), Android lint (warnings as errors except a documented baseline), Kover with thresholds (`ci-release.md` §2), JUnit 5 + Kotest wired in `engine`.
*Done:* `./gradlew spotlessCheck detekt lint test koverVerify` green.

**T0.3 CI workflows.** `ci.yml` (all six jobs; bench-smoke and golden may be no-op stubs that pass until Phase 3/4 — mark them `TODO(T3.x)`), `dependabot.yml`, `dependabot-verification.yml`, Gradle dependency verification.
*Done:* PR shows all checks green; permissions job prints the permission list and passes.

**T0.4 Release pipeline.** Signing config, `release.yml`, `RELEASING.md`, versionCode formula, `fastlane/metadata` skeleton (en-US, es-ES). Add the branch-protection `gh api` command and the reminder about the signing-key setup to `docs/HUMAN_TASKS.md`.
*Done:* release 0.1.0 tagged; workflow runs (signed APK if secrets exist; otherwise fails only at the secrets step, noted in `PROGRESS.md`).

---

## Phase 1 — Research ("reverse engineering") and layout import

Clone `https://invent.kde.org/games/kmahjongg`, `https://invent.kde.org/games/libkmahjongg` and `https://gitlab.gnome.org/GNOME/gnome-mahjongg` **outside the repo** (e.g. `/tmp/research`). Read; do not copy code.

**T1.1 Rules study** → `docs/research/rules.md`: free-tile rule in each project (file and function names), matching rules for flowers/seasons, how each detects "no moves", how undo/hint work, differences with `design.md` §3.2. *Done:* document written; any difference flagged as a question in `PROGRESS.md`.

**T1.2 Layout format study** → `docs/research/layouts.md`: confirm `design.md` §8.1 against `BoardLayout.cpp` (v1.0 and v1.1, quarter markers, coordinate system); list every layout file with its licence from REUSE metadata/headers. *Done:* table of layouts with licence and an "importable yes/no" column.

**T1.3 Generator study** → `docs/research/generation.md`: how GNOME Mahjongg guarantees solvable deals, how KMahjongg generates solvable games and what its shuffle does, any difficulty notion. Compare with `design.md` §5. *Done:* document with a short "what we keep / what we do differently" section.

**T1.4 KMahjongg parser in `engine/format`.** Parses v1.0 and v1.1, returns positions or a typed error. Tests with fixtures copied from layouts marked importable (fixtures keep their licence headers).
*Done:* parser tests pass for all importable layouts; inconsistent quarter markers produce errors with line/column.

**T1.5 `tools/layout-import`.** Writes `app/src/main/assets/layouts/classic/*.json` (§7.5) and `NOTICE.md`; skips non-importable layouts. Generated assets committed. (Feasibility check with `RemovalOrderBuilder` is added in T3.1 — leave a TODO.)
*Done:* assets present for all importable layouts; NOTICE lists source, copyright and licence for each.

---

## Phase 2 — Engine core

**T2.1 RNG.** `SplitMix64`, `Pcg32` (or Xoshiro256**), `fork(label)`, `nextInt(bound)` without modulo bias, `nextDouble()`, weighted choice. Tests against published vectors. *Done:* vectors match; 100 % coverage of `rng/`.

**T2.2 Model.** `Position`, `Face` (ids §3.3), `MatchClass`, `Layout`, `Board`, `TileSet`. *Done:* unit tests incl. `TileSet` hash stability.

**T2.3 Topology and rules.** `Topology` precomputation, `isFree`, `freeTiles`, `matchablePairs`, layout validation (§5.5). *Done:* hand-built test boards (single row, stacks, half-offset peak, turtle) with expected free sets; 100 % coverage of `rules/`.

**T2.4 Game reducer.** `GameState`, actions, undo modes, counters, status (§3.5). *Done:* property tests for invariants (`design.md` §11).

**T2.5 Level JSON.** Level, pack, layout formats (§7.1, §7.2, §7.5), canonical id, validation steps 1–4 and 6 (step 5 solver added in T4.2). *Done:* round-trip tests, every validation error covered by a test.

---

## Phase 3 — Generator

**T3.1 RemovalOrderBuilder** (§5.2) with weights. Hook the feasibility check into `tools/layout-import` and re-run it. *Done:* for every classic layout and 200 random seeds, `build` returns an order and replaying it is legal at every step.

**T3.2 Face groups + FaceAssigner** (§5.3, §5.4). *Done:* tests that face counts are consistent for N = 36…288 and that `similarity`/`tokenSpread` change outputs as described (statistical test with fixed seeds).

**T3.3 ProceduralLayoutGenerator** (§5.6). *Done:* property tests over d = 1…200: exact N, valid, symmetric, supported, builder succeeds.

**T3.4 LevelGenerator** (§5.1) using a temporary hardness stub (score = 0) and `DifficultyCurve` parameter formulas (§6.4). Golden tests (§11) with 30 entries; `GENERATOR_VERSION = 1`. Enable the `golden` CI job. *Done:* goldens stable across two CI runs and locally.

---

## Phase 4 — Solver, hardness, difficulty

**T4.1 Playout evaluator + Hardness** (§6.1, §6.2). Allocation-free inner loop. *Done:* unit tests on tiny boards with known outcomes (a 4-tile trap board has success < 1; a flat row of pairs has success 1).

**T4.2 ExactSolver** (§6.3) + import validation step 5. *Done:* solves all generated boards in tests (`Solvable` or `Unknown`, never `Unsolvable`); a hand-built unsolvable board returns `Unsolvable`; budget respected.

**T4.3 Real candidate selection** in `LevelGenerator`; regenerate goldens and **bump `GENERATOR_VERSION` to 2** only if any 0.4.0 output changes (it will — document it in CHANGELOG).

**T4.4 Bench** (§6.6) + `bench.yml`; enable bench-smoke in CI. Run `--from 1 --to 150 --samples 12` and commit `docs/research/calibration-v1.md` with the report, JVM timings, solver nodes/second, and your proposed constant changes.

**STOP.** Release 0.5.0, then ask the owner to review `calibration-v1.md`. Apply the owner's requested changes to `DifficultyCurve` (bump `GENERATOR_VERSION`, regenerate goldens) before Phase 5.

---

## Phase 5 — Playable game

**T5.1 Font subset + TileFacePainter** (§10.2) with Classic theme; a debug "tile gallery" screen (debug builds only) showing all 42 faces. *Done:* Robolectric Compose test renders the gallery and saves a PNG artifact (`captureToImage`); if a screenshot library such as Roborazzi is wanted, ask first.

**T5.2 Board renderer** (§10.1): layout fit, layer offsets, bitmap cache, zoom/pan, hit testing. *Done:* turtle layout renders correctly; tapping each tile selects the topmost one under the finger (UI test with coordinates).

**T5.3 Game screen**: GameViewModel on the reducer, selection, match animation, hint button (solver budget, R-HELP-1), undo/redo per setting, "No pairs left" dialog (R-GAME-4), back/exit, restart. Free tiles not dimmed by default. *Done:* UI tests for match, mismatch, blocked tap, hint, undo, stuck dialog.

**T5.4 Auto-save and resume** (R-GAME-7) with `saved_game`. *Done:* test survives process death (Robolectric recreate) mid-game.

**STOP.** Release 0.6.0. Ask the owner to play on Pixel 8 and OPPO Find X9 Ultra and report: frame rate, tile legibility, hit accuracy, hint latency (log solver nodes/ms in debug builds). Fix reported issues before Phase 6.

---

## Phase 6 — Modes and end screen

**T6.1 Home screen** (R-AA-5). **T6.2 Path mode** (R-MODE-1…3, R-MODE-5; §6.5) incl. path list for replays. **T6.3 Free mode setup** (R-MODE-4, R-MODE-7) with classic layout picker. **T6.4 End screen** (R-END): equal buttons, no auto-advance, export action placeholder until Phase 8. **T6.5 Active time** (§9.4).
*Done:* UI tests: finishing a path level shows the end screen with two buttons of equal size and no focused default; Continue → level n+1; Exit → home; losing does not advance.

---

## Phase 7 — Statistics

**T7.1** `game_record` writes for every outcome (R-STAT-1). **T7.2** Statistics screen with Canvas line chart and history list (R-STAT-2, R-STAT-3). **T7.3** Suggested difficulty (§9.3) and chip in free setup. **T7.4** Reset statistics / reset path progress (R-STAT-5).
*Done:* unit tests for §9.3 with table-driven cases; UI test that no statistic appears on the game screen.

---

## Phase 8 — Export and import

**T8.1** Export single level (SAF + share sheet), from the game menu, end screen and history (R-EXP-1, R-EXP-3). **T8.2** Export path range as pack (R-EXP-2). **T8.3** Import level/pack with validation and *Imported* list (R-EXP-4). **T8.4** Import KMahjongg `.layout` as custom layout (R-EXP-5). **T8.5** Full backup export/import (R-EXP-6, §7.4).
*Done:* round-trip instrumentation-free tests with fake URIs; each validation error shows its localized message.

---

## Phase 9 — Settings, themes, accessibility, i18n

**T9.1** Settings screen with every DataStore key (§9.1), undo mode/limit, large boards, sound/haptics. **T9.2** Dark and High-contrast tile themes, index labels, dim blocked tiles (R-UI-2, R-UI-3). **T9.3** TalkBack descriptions and focus order on the board (R-UI-5). **T9.4** Full Spanish translation, per-app language. **T9.5** About screen with credits and licences (R-UI-6).
*Done:* accessibility checks in Compose UI tests; no missing translations (lint `MissingTranslation` as error).

---

## Phase 10 — Release candidate

**T10.1** Baseline profile and performance pass for R-NFR-1…4 (measure generation p95 with a macrobenchmark or debug timing on both devices — ask the owner to run it). **T10.2** Final audit against `requirements.md` §R-AA, R-HELP-1 and R-GAME-4 (no network, no engagement mechanics, no unsolicited help); write `docs/research/anti-addiction-audit.md` listing each forbidden mechanic and how its absence is verified. **T10.3** F-Droid metadata complete with screenshots (owner provides device screenshots or approves emulator ones). **T10.4** Release `1.0.0-rc.1`.
*Done:* all requirement IDs referenced by at least one test or a line in the audit document.
