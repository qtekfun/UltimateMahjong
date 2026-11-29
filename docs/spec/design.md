# UltimateMahjong — Design

## 1. Module layout

```
UltimateMahjong/
├── engine/                 # pure Kotlin/JVM library. No Android imports.
│   └── com.qtekfun.ultimatemahjong.engine
│       ├── rng/            # SplitMix64, Pcg32, seed derivation
│       ├── model/          # Position, Face, MatchClass, Board, Layout, TileSet (bitset)
│       ├── rules/          # Topology (precomputed neighbours), freeness, pairs, GameState reducer
│       ├── layout/         # ProceduralLayoutGenerator, layout validation
│       ├── generate/       # RemovalOrderBuilder, FaceAssigner, LevelGenerator
│       ├── solve/          # ExactSolver, PlayoutEvaluator, safe-move reductions
│       ├── difficulty/     # DifficultyCurve, Hardness, candidate selection
│       └── format/         # JSON level/pack/backup (kotlinx.serialization), validation, KMahjongg .layout parser
├── app/                    # Android app (Compose)
│   └── com.qtekfun.ultimatemahjong
│       ├── di/             # AppContainer (manual DI)
│       ├── data/           # Room DB, DAOs, DataStore settings, repositories
│       ├── ui/home, ui/game, ui/end, ui/free, ui/path, ui/stats, ui/settings, ui/io, ui/about
│       ├── ui/board/       # BoardRenderer, TileFacePainter, hit testing, zoom/pan
│       └── ui/theme/       # M3 Expressive theme, tile themes
├── tools/layout-import/    # JVM CLI: KMahjongg .layout -> our layout JSON assets
├── tools/bench/            # JVM CLI: difficulty calibration report
└── docs/                   # spec/, research/, RELEASING.md
```

`engine` is consumed by `app`, `tools:layout-import` and `tools:bench`. All game logic lives in `engine` and is unit-tested on the JVM.

## 2. Dependencies (allowed list)

Ask before adding anything else.

- Kotlin (latest stable), KSP, Android Gradle Plugin (latest stable), JDK 21 toolchain.
- Compose BOM, `material3` (version with Expressive APIs), `navigation-compose`, `lifecycle-viewmodel-compose`, `lifecycle-runtime-compose`, `activity-compose`, `core-ktx`, `appcompat` (per-app language only).
- Room (runtime, ktx, compiler via KSP), DataStore Preferences.
- `kotlinx-serialization-json`, `kotlinx-coroutines`.
- Tests: JUnit 5, Kotest (assertions + property), Turbine, Robolectric, Compose UI test, `kotlinx-coroutines-test`.
- Build quality: Kover, detekt, Spotless + ktlint, Gradle dependency verification.
- Charts: **no library**; draw with Compose `Canvas`.
- Font: a subset of Noto Serif CJK (SIL OFL 1.1) with only the glyphs listed in §10.2, committed with its licence.

No networking, analytics, crash-reporting, ads or Google Play Services libraries.

## 3. Board model and rules

### 3.1 Coordinates

- Unit = half a tile. A tile at `(x, y, z)` covers cells `x..x+1` × `y..y+1` on layer `z`.
- `x, y ∈ 0..255`, `z ∈ 0..15`. Positions are stored by index `0..n-1`; the index is the identity of a tile slot.
- Two positions on the same layer **overlap** if `|dx| < 2 && |dy| < 2`. Overlaps on the same layer are invalid.
- This matches KMahjongg's grid, where one tile spans 2×2 characters (confirm in Phase 1, `tasks.md` T1.2).

### 3.2 Freeness

Precompute once per layout in `Topology`:

- `above[i]`: indices `j` with `z_j > z_i` (any higher layer), `|x_j − x_i| < 2`, `|y_j − y_i| < 2`.
- `left[i]`: indices `j` with `z_j = z_i`, `x_j = x_i − 2`, `|y_j − y_i| < 2`.
- `right[i]`: indices `j` with `z_j = z_i`, `x_j = x_i + 2`, `|y_j − y_i| < 2`.

Tile `i` present in set `P` is **free** iff no `j ∈ above[i]` is in `P`, and (no `j ∈ left[i]` is in `P` or no `j ∈ right[i]` is in `P`).

KMahjongg only looks at layer `z + 1`; GNOME Mahjongg counts any higher layer. The owner chose the GNOME rule, so that a visibly covered tile is never free (see `docs/research/rules.md`).

### 3.3 Faces and matching

Canonical face ids (also used as accessibility index labels):

| Group | Ids | Copies in a full set | Match class |
|---|---|---|---|
| Dots (circles) | `D1`…`D9` | 4 each | itself |
| Bamboo | `B1`…`B9` | 4 each | itself |
| Characters | `C1`…`C9` | 4 each | itself |
| Winds | `WE WS WW WN` | 4 each | itself |
| Dragons | `DR DG DW` | 4 each | itself |
| Flowers | `F1 F2 F3 F4` | 1 each | `FLOWER` (any flower matches any flower) |
| Seasons | `S1 S2 S3 S4` | 1 each | `SEASON` |

`MatchClass` = face id for normal faces, `FLOWER`, `SEASON`. Two tiles match iff their match classes are equal (and they are different tiles).

A **face group** is 4 tiles of one match class: e.g. four `B3`, or `F1 F2 F3 F4`. A full set has 36 face groups = 144 tiles. A double set (large boards) has 72 face groups = 288 tiles; each group appears twice.

### 3.4 TileSet

`TileSet` is a fixed-size bitset on `LongArray` with `contains`, `add`, `remove`, `copy`, `size`, `iterator` in ascending index order, and a 64-bit hash (for solver memo). Never iterate a `HashSet` where order affects results.

### 3.5 Game state reducer

`GameState` (immutable): `level`, `present: TileSet`, `selected: Int?`, `hint: Pair<Int,Int>?`, `history: List<Move>`, `redo: List<Move>`, `hintsUsed`, `undosUsed`, `status ∈ {Playing, Won, Stuck}`.

`reduce(state, action)` with actions `Tap(i)`, `Hint(pair)`, `Undo`, `Redo`, `Restart`. Rules from `requirements.md` R-GAME-1…4 and R-HELP. Undo availability depends on the undo setting passed in. After each move compute `status`: `Won` if empty; `Stuck` if no matching free pair; else `Playing`. The reducer is pure and fully unit-tested.

## 4. Randomness and determinism

- `SplitMix64(seed)` for seed derivation; `Pcg32` (or Xoshiro256**) as the stream generator. Implement both in `engine/rng` with published test vectors.
- `rng.fork(label: String)` derives an independent stream: `SplitMix64(state xor fnv1a64(label))`. Use forks so that changing one step (e.g. face assignment) does not shift the stream of another (layout).
- Random choices from collections always iterate in a defined order (indices ascending).
- Generation budgets are **operation counts**, never wall-clock time, so output is identical on every device.
- `GENERATOR_VERSION = 1` constant. Golden tests (§11) pin output.

## 5. Level generation

### 5.1 Overview

```
generateLevel(seed, d, settings):
    params = DifficultyCurve.params(d, settings.largeBoards)
    rng = Pcg32(seed)
    layout = (classic layout chosen by caller) ?: ProceduralLayoutGenerator.generate(params, rng.fork("layout"))
    candidates = []
    for c in 0 until params.candidates:
        crng = rng.fork("candidate-$c")
        order = RemovalOrderBuilder.build(layout, params, crng.fork("order")) ?: continue
        faces = FaceAssigner.assign(order, params, crng.fork("faces"))
        board = Board(layout, faces)
        h = Hardness.measure(board, params, crng.fork("measure"))
        candidates += (board, h)
    return candidates.minBy { |h.score − params.targetScore| }   // tie → lower c
```

If no candidate is produced after the attempt limits, the procedural layout is regenerated with `rng.fork("layout-retry-k")` (k up to 20). For a classic layout that never succeeds, throw — this must be caught by tests, never in production.

### 5.2 RemovalOrderBuilder (solvable by construction)

Build the deal backwards by simulating a legal play on the empty layout:

```
build(layout, params, rng): List<Pair<Int,Int>>?
    for attempt in 0 until 200:
        remaining = all positions
        order = []
        while remaining not empty:
            free = topology.free(remaining)          // ascending indices
            if free.size < 2: break                   // dead end → next attempt
            (a, b) = choosePair(free, params, rng)
            remaining -= {a, b}; order += (a, b)
        if remaining empty: return order
    return null
```

Assigning one match class to each `(a, b)` (§5.4) makes the deal solvable by playing `order` forward. Proof: at step k both tiles are free given exactly the tiles still present.

`choosePair`: enumerate all unordered pairs of `free` (≤ ~1 000 pairs) in lexicographic order, weight each:

```
w(a,b) = exp( params.distanceBias * dist(a,b) / maxDist
            + params.heightBias  * (z_a + z_b) / (2 * maxZ) )
```

`dist` = Manhattan distance in half-tile units including `4*|dz|`. Sample proportionally using `rng.nextDouble()`. Positive `distanceBias` spreads matching tiles apart (harder to spot); positive `heightBias` removes high tiles first (more natural deals).

### 5.3 Face groups for a board of N tiles

`N` is even. Number of face groups `g = ceil(N / 4)`. Generated tile counts are multiples of 4; some classic layouts are not (`N mod 4 = 2`), and then the last chosen group contributes a single pair (for flowers and seasons, two of the four faces).

- Choose which groups to use with `rng.fork("groups")`: sort all 36 groups (34 faces + FLOWER + SEASON) by a **similarity ordering** controlled by `params.similarity ∈ [0,1]`:
  - `similarity = 0`: pick groups maximising visual distinctness (round-robin over suits/honours: D, B, C, winds, dragons, flowers, seasons, then next number).
  - `similarity = 1`: pick contiguous runs inside the same suit (e.g. `B2 B3 B4 B5`), which look alike.
  - In between: each pick, with probability `similarity` take the nearest unused neighbour of the previous pick (same suit, number ±1), otherwise the next round-robin group.
- For `N > 144` (large boards): use all 36 groups once, then repeat groups chosen the same way until `g` is reached.

### 5.4 FaceAssigner

Each face group of 4 provides two **pair tokens**. For a normal face (`B3`) both tokens are `(B3, B3)`. For FLOWER the tokens are a random split of `F1..F4` into two pairs; same for SEASON.

Distribute the `g * 2` tokens over the `N / 2` pairs of `order`:

```
tokens = shuffled list of all tokens (rng)
positionsInOrder = 0 until N/2
for each face group, its two tokens are placed at order indices i and j where
    |i − j| ≈ params.tokenSpread * (N/2)      // 0 = adjacent pairs, 1 = far apart
```

Implementation: shuffle groups, assign the first token of each group to the earliest free order slot, and the second token to the free slot closest to `i + round(tokenSpread * N/2 * u)` with `u = rng.nextDouble()` (wrap to the nearest free slot if beyond the end). Deterministic tie-break: lower index.

Within each pair `(a, b)`, if the token is a flower/season split, assign the two faces to `a` and `b` in rng order.

### 5.5 Layout validity

A layout is valid when: positions are unique; no same-layer overlaps (§3.1); count is even and ≥ 2; for procedural layouts every tile with `z > 0` overlaps at least one tile on `z − 1` (supported). Imported layouts skip the support check (some classic layouts have floating peaks) but must pass the rest.

### 5.6 ProceduralLayoutGenerator

Input: `N`, `maxLayers L`, `halfOffsets`, rng. Output: a valid layout with exactly `N` positions, mirror-symmetric about a vertical axis.

1. **Layer sizes.** `L' = min(L, max(1, floor(log2(N / 8))))`. Sizes `n_0 ≥ n_1 ≥ …` with `n_{k+1} ≈ 0.5 * n_k`, each even, summing to `N` (put rounding remainder on layer 0).
2. **Half grid.** Work on the left half only, on a tile grid (each cell = one tile = 2×2 half-units). Target half-board in tiles: height `H = round(sqrt(n_0 / 2 / 0.65))`, width `W = ceil((n_0 / 2) / H) + 1`. The axis is the right edge of the half grid; the right half is its mirror, so every layer count is even automatically.
3. **Layer 0.** Grow a connected blob of `n_0 / 2` cells (Eden growth): start at the cell touching the axis in the middle row; repeatedly add a random frontier cell, weight `1 + 2 * filledNeighbours` (compact shapes); cells must stay inside `W × H`.
4. **Upper layers.** Candidates for layer `k+1` are cells directly above a layer-`k` cell. If `halfOffsets` is on, also allow positions offset by `(+1, +1)` half-units that sit on a 2×2 block of layer-`k` cells (pyramid peaks). Grow a blob of `n_{k+1} / 2` starting from the candidate nearest the layer-`k` centroid. If there are not enough candidates, add the shortfall to layer 0 by growing it further.
5. **Row offsets.** If `halfOffsets` is on, with probability 0.25 per row of layer 0 shift the row by 1 half-unit away from the axis (keep mirror symmetry and no overlaps).
6. **Mirror** to the right half, convert to half-unit coordinates, normalise so min x = min y = 0.
7. **Check** §5.5 and that `RemovalOrderBuilder` succeeds within its 200 attempts; otherwise retry with `rng.fork("layout-retry-k")`.

## 6. Difficulty

### 6.1 Hardness measurement

`Hardness.measure(board, params, rng)` runs `params.playouts` (K) simulated games:

- Half of them use the **random player**: at each step pick uniformly among all currently matchable free pairs.
- Half use the **careful player**: first apply safe moves (§6.2) if any; otherwise prefer matchable pairs in which at least one tile covers or side-blocks another present tile (removing it unlocks something), picking uniformly among those; if none, pick uniformly among all matchable pairs.

Outputs:

- `wins` (playouts that clear the board), `K`.
- `successRate = (wins + 0.5) / (K + 1)`.
- `meanBranching` = mean number of matchable pairs per step.
- `score = −log2(successRate) + 0.5 * log2(N / 36) + 1.0 * params.similarity`.

The playout evaluator must be allocation-free in the inner loop (reuse arrays, incremental free-set update using `Topology`).

### 6.2 Safe moves (used by careful player and ExactSolver)

For a match class with `r` tiles remaining:

- `r == 2` and both free → removing them is safe.
- `r == 4` and all four free → removing them as any two pairs is safe.

### 6.3 ExactSolver

DFS over `TileSet` states with:

1. Apply all safe moves greedily (they never lose).
2. Branch over matchable pairs; for classes with 3 free tiles, branch over the 3 possible pairs.
3. Memo of visited losing states keyed by `TileSet.hash` (open addressing, capped size).
4. Budget: max node count (`NodeBudget`), deterministic.

Result: `Solvable(path)`, `Unsolvable`, `Unknown` (budget exhausted). Uses:

- Hints (R-HELP-1): run from the current state with a budget calibrated to ≤ 300 ms on the Pixel 8 (start with 200 000 nodes; the bench measures nodes/second on JVM, Phase 5 measures on device). First move of the found path = hint. On `Unknown`/`Unsolvable` → any matchable pair (lowest indices).
- Import validation (§7.3) with 2 000 000 nodes, off the main thread.
- Tests: every generated deal in property tests must be `Solvable` or `Unknown`, never `Unsolvable`.

### 6.4 DifficultyCurve

All calibration constants live in one object, `DifficultyCurve`, so Phase 4 can tune them in one place. Initial values:

| Parameter | Formula (d ≥ 1) |
|---|---|
| `tileCount` N | `min(144, 36 + 8*(d−1))`; with large boards and `d ≥ 30`: `min(288, 144 + 8*floor((d−30)/2))` |
| `maxLayers` L | `min(5, 1 + floor((d−1)/3))`; with large boards and `d ≥ 60`: `min(7, 5 + floor((d−60)/30))` |
| `similarity` | `clamp((d − 10) / 40, 0, 1)` |
| `distanceBias` | `clamp((d − 5) / 30, 0, 1.5)` |
| `heightBias` | `1.0` (constant) |
| `tokenSpread` | `clamp(0.1 + d / 60, 0.1, 0.9)` |
| `halfOffsets` | `d ≥ 20` (procedural layouts may offset rows/peaks by half a tile) |
| `candidates` M | `min(96, 4 + floor(d / 2))` |
| `playouts` K | `min(256, 64 + 2*d)`; candidates are first screened with K=32 and only the best 4 are measured with full K |
| `targetScore` | `4.0 * ln(1 + d / 5.0)` (unbounded, strictly increasing) |

Total work must stay within R-NFR-1. If it does not, reduce `candidates`/`playouts` in `DifficultyCurve`, not elsewhere.

### 6.5 Path and seeds

- `pathSeed(n) = SplitMix64(0x554D504154480000 xor n).next()` ("UMPATH").
- Path level `n`: difficulty `d = n`, seed `pathSeed(n)`.
- If `n % 10 == 0`: classic layout = the `k`-th entry (sorted by id) of classic layouts with `tileCount ≤ tileCount(d)`, `k = pathSeed(n) mod count`; if none qualify, procedural. When a classic layout is used, its own tile count replaces `tileCount(d)`.
- Free-mode random seed: from `SecureRandom` in the app (not in the engine); stored with the game so it can be replayed/exported.
- Path levels are generated with `largeBoards = false` always, so the path is the same for everyone. Large boards affect free mode only.

### 6.6 Bench (`tools/bench`)

`./gradlew :tools:bench:run --args="--from 1 --to 150 --samples 48 --out build/bench"` (48 samples, so that the
monotonicity check measures the curve rather than noise; owner decision after `calibration-v1.md`):

- For each `d`, generate `samples` levels with seeds `pathSeed(d*1000+s)`, record N, layers, score, successRate, branching, generator operation count, and JVM ms.
- Write `report.csv` and `report.md` (table per d: mean/min/max score; a text sparkline; flagged regressions).
- Check: rolling mean of score over windows of 10 levels is non-decreasing within 0.15 tolerance. Exit code 1 if violated.
- Also measures ExactSolver nodes/second for the hint budget.

## 7. Level files

### 7.1 Single level (`ultimatemahjong-level`, formatVersion 1)

```json
{
  "format": "ultimatemahjong-level",
  "formatVersion": 1,
  "id": "3f9a1c0be2d74411",
  "name": "Path level 42",
  "createdAt": "2026-11-28T10:00:00Z",
  "app": { "name": "UltimateMahjong", "version": "0.9.0" },
  "origin": {
    "type": "generator",
    "generatorVersion": 1,
    "seed": "0x9e3779b97f4a7c15",
    "difficulty": 42,
    "mode": "path",
    "pathLevel": 42,
    "layout": "procedural"
  },
  "metrics": { "tileCount": 120, "layers": 4, "score": 6.31, "successRate": 0.0124 },
  "board": {
    "positions": [[10, 4, 0], [12, 4, 0], [11, 5, 1]],
    "tiles": ["B3", "WE", "B3"]
  }
}
```

- `origin.type ∈ {generator, imported, custom}`; non-generator origins omit generator fields. `layout` is `procedural`, `classic:<id>` or `custom:<id>`.
- `seed` is a hex string (64-bit values do not survive JSON numbers in many tools).
- `positions[i]` and `tiles[i]` are parallel arrays.
- `id` = first 16 hex chars of SHA-256 over the canonical form: entries `(z, y, x, face)` sorted ascending, serialized as `z,y,x,face;` UTF-8.
- `metrics` is informative; ignored on import (recomputed).
- Unknown fields are ignored on import (forward compatibility). `formatVersion > 1` → error "Made with a newer version".

### 7.2 Level pack (`ultimatemahjong-pack`, formatVersion 1)

```json
{ "format": "ultimatemahjong-pack", "formatVersion": 1, "name": "Path 1–50",
  "createdAt": "…", "app": { … }, "levels": [ { level object }, … ] }
```

Max 500 levels per pack on export; import accepts up to 2 000.

### 7.3 Import validation (in order, first failure wins)

1. Valid JSON, known `format`, `formatVersion` supported.
2. `positions.size == tiles.size`, even, `2 ≤ n ≤ 576`.
3. Coordinates in range; no same-layer overlaps; no duplicate positions.
4. Every face id valid; every normal face appears an even number of times; total flowers even; total seasons even.
5. ExactSolver with 2 000 000 nodes: `Unsolvable` → reject ("This level cannot be solved"); `Unknown` → accept and mark *unverified*.
6. Duplicate `id` already imported → offer to skip.

Error messages are localized and name the failing rule and, where useful, the index.

### 7.4 Backup (`ultimatemahjong-backup`, formatVersion 1)

`{ format, formatVersion, createdAt, app, settings: {…}, path: { currentLevel, highestSolved, solved: [ {level, solvedAt} ] }, games: [ GameRecord… ], imported: [ level objects ], customLayouts: [ layout objects ] }`. The in-progress game is not included.

### 7.5 Layout JSON (assets and custom layouts)

`{ "format": "ultimatemahjong-layout", "formatVersion": 1, "id": "turtle", "name": { "en": "Turtle", "es": "Tortuga" }, "source": "KMahjongg default.layout", "license": "GPL-2.0-or-later", "attribution": "…", "positions": [[x,y,z], …] }`

## 8. KMahjongg layouts (Phase 1 research + import)

### 8.1 Format (to be confirmed against `BoardLayout.cpp` in T1.2)

```
kmahjongg-layout-v1.1
# comment
w32          # board width in grid units (half tiles)
h16          # board height
d5           # depth (layers)
<d blocks of h lines, each w characters>
```

- `.` = empty. A tile's four quarters are marked `1` (top-left), `2` (top-right), `4` (bottom-left), `3` (bottom-right) — e.g. rows `1212…` above `4343…`.
- Each `1` at column `x`, row `y` of block `z` = position `(x, y, z)`. Validate that `2`, `3`, `4` are where expected; report inconsistencies.
- `kmahjongg-layout-v1.0`: no `w/h/d` lines; defaults `w=32, h=16, d=5`.
- The matching `.desktop` file provides the name (`Name=`, `Name[es]=`) and `FileName=`.

### 8.2 Importer and licensing

- `tools/layout-import` reads `.layout` + `.desktop` pairs and writes `app/src/main/assets/layouts/classic/<id>.json` (§7.5) plus `NOTICE.md` listing source file, copyright and licence for each.
- Import only layouts whose licence is GPL-2.0-or-later or another GPL-3.0-compatible licence. No KMahjongg layout file states one; the owner decided that they are taken under the project licence, GPL-2.0-or-later, with attribution (`docs/research/layouts.md`). A layout from any other source with an unclear licence is skipped and listed for the owner.
- The parser stays strict. `tools/layout-import` corrects the known quarter-mark typos in `castle` and `crab` before parsing, from an explicit list.
- Each imported layout must pass layout validation and `RemovalOrderBuilder` must succeed at least once in 200 attempts with default params; failures are listed and skipped.
- The same parser runs in the app for user-imported `.layout` files (R-EXP-5).

## 9. App architecture

### 9.1 Persistence

Room database `ultimatemahjong.db`:

- `game_record` (R-STAT-1 fields + `levelJson` for replay/export of free and imported levels; path levels store only n and regenerate).
- `path_progress` (single row: `currentLevel`, `highestSolved`) and `path_solved` (`level`, `solvedAt`).
- `saved_game` (single row: level JSON, move list, redo list, counters, `activeMs`, mode info).
- `imported_level` (id, name, json, verified flag, importedAt).
- `custom_layout` (id, name, json).

Migrations are explicit and tested (Room `MigrationTestHelper`); schema exported to `app/schemas/`.

DataStore Preferences `settings`: `undoMode` (OFF/LIMITED/UNLIMITED), `undoLimit`, `tileTheme`, `indexLabels`, `dimBlocked`, `largeBoards`, `tileSound`, `haptics`, `themeMode`, `dynamicColor`.

### 9.2 Screens and navigation

`Home → Game`, `Home → FreeSetup → Game`, `Home → PathList → Game`, `Home → Stats → (History item → Game | Export)`, `Home → Import`, `Home → Settings → About`. `Game → End → (Game | Home)`. Generation runs in a ViewModel on `Dispatchers.Default`.

### 9.3 Suggested difficulty

From the last 10 free-mode games with result *won* or *no pairs left*:

- `base` = median difficulty (if no such games: current path level, or 5 if path not started).
- `adj` = Σ over those games: won with 0 hints and ≤ 2 undos → +1; won otherwise → 0; not won → −1; clamp to [−3, +3].
- `suggested = max(1, base + adj)`.

### 9.4 Active time

Measured with `SystemClock.elapsedRealtime()` deltas while the game screen is `RESUMED`; persisted in `saved_game` every move and on pause.

## 10. Rendering

### 10.1 Board

- Compute bounding box of positions; tile face width `tw`, height `th = 1.3 * tw`; one grid unit = `tw/2` × `th/2`; layer offset `(−0.12*tw, −0.12*tw)` per z, so side faces show on the right and bottom.
- Fit to the available area at zoom 1; pinch-zoom 1×–4×, pan clamped to the board.
- Draw order: sort by `(z, x + y, y)` ascending (final rule from Phase 5: with `(z, y, x)` a tile half a row lower drew its side face over its right neighbour). Each tile also casts a soft shadow, which shows only on lower layers and makes them readable. Hit test: reverse draw order, first tile whose **top face** rect contains the point. Verify visually with the turtle layout in Phase 5 and adjust ordering if overlaps look wrong (document the final rule).
- Draw tiles into an `ImageBitmap` cache per face and theme at the current tile size; redraw cache only on size/theme change, to keep 60 fps.
- Selection: thicker accent outline + slight lift. Hint: both tiles get a soft pulsing outline until next action. Removal: 150 ms fade/scale out.

### 10.2 Tile faces (own vector art)

`TileFacePainter` draws each face with Compose `DrawScope` primitives — original artwork, not copied from any tile set:

- Dots `D1–D9`: circles in the traditional arrangements, blue/green/red rings.
- Bamboo `B1–B9`: segmented sticks in traditional arrangements; `B1` = a single large stylised stalk with a leaf (original design).
- Characters `C1–C9`: numeral glyph `一二三四五六七八九` in blue above `萬` in red.
- Winds: `東 南 西 北`. Dragons: `中` red, `發` green, white dragon = blue rectangular frame.
- Flowers `F1–F4`: one and the same picture (a red blossom) for all four. Seasons `S1–S4`: one and the same picture (a sun over water) for all four. Tiles that match look identical (owner's decision, 2026-11-29).
- CJK glyphs from the bundled Noto Serif CJK subset containing exactly: `一二三四五六七八九萬東南西北中發梅蘭菊竹春夏秋冬`. Subset produced by `scripts/subset-font.sh` (fonttools `pyftsubset`), committed with `OFL.txt`.
- Index labels (R-UI-2) drawn in a corner with the face id; the four flowers share the label `F` and the four seasons `T`, because they match.
- Themes: *Classic* (ivory body, green-ish side), *Dark* (charcoal body, light symbols), *High contrast* (white body, black outlines, saturated symbols, labels forced on).

## 11. Testing strategy

- `engine`: ≥ 90 % line coverage (Kover rule), 100 % on `rules/` and `format/validation`. Property tests (Kotest, fixed seeds list + 200 random seeds per run):
  - Every generated deal for `d ∈ {1, 2, 5, 10, 20, 40, 80, 150, 500}` is solvable by its own removal order and the ExactSolver never returns `Unsolvable`.
  - Generated layouts: no overlaps, supported upper tiles, even count, tile count == `tileCount(d)`.
  - Export → import round trip preserves the board and `id`.
  - Reducer invariants: removed tiles never return except by undo; undo/redo symmetry; hint/undo counters.
- **Golden tests**: `engine/src/test/resources/golden.json` with 30 `(generatorVersion, seed, difficulty) → id` entries covering path levels 1–30 and some free-mode classic layouts. A test regenerates and compares. Updating goldens requires bumping `GENERATOR_VERSION`.
- `app`: ViewModel tests with Turbine; Room migration tests; Robolectric/Compose UI tests for home, game interactions (tap, match, undo, hint, stuck dialog), end screen (two equal buttons, no auto-advance), export/import flows with fake SAF URIs. Coverage threshold 70 %.
- CI check that the merged manifest has no network or notification permissions (`ci-release.md` §3).
