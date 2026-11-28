# Generator study (T1.3)

Revisions as in [rules.md](rules.md). Read for behaviour only; no code was copied.

## GNOME Mahjongg

`Game.generate`, `Game.choose_tile_pairs` (`src/game.vala`).

1. Pair numbers `0, 2, 4, …` are shuffled (Fisher–Yates) with a seeded generator.
2. All positions start filled with blank tiles. The generator **plays the game**: it picks a random pair of free tiles,
   removes it and recurses, backtracking to the next pair on a dead end.
3. Faces are assigned while the recursion unwinds, so the removal sequence is a solution.

The deal is solvable by construction. The exception: if no order exists at all (for example a few tiles in one tall
stack), it drops the free-tile requirement and the deal is not solvable.

A face is `number / 4`, so pair numbers `4k` and `4k+2` share face `k`. A board of `N < 144` tiles always uses the same
first faces, and when `N` is not a multiple of 4 the last face contributes a single pair.

`Game.shuffle_remaining` (the reshuffle option) runs the same procedure on the tiles still on the board.

## KMahjongg

`GameData::generateStartPosition2`, `GameData::generateSolvableGame` (`src/gamedata.cpp`).

With "solvable games" on (the default), it **builds the pile up** instead of taking it apart:

1. Some positions on the bottom layer, at most one per apparent horizontal line, are marked as fillable.
2. Tiles are placed two at a time with equal faces. A position becomes fillable once everything under it is filled and
   it is the first in its line or all its neighbours on one side are filled.
3. Placement heuristics: the second tile of a pair avoids being beside or directly above the first, and of two candidate
   positions the higher one is preferred.
4. A dead end aborts the attempt; `GameView::createNewGame` retries up to 64 times.

Reading the placements backwards gives a solution. Faces come from a shuffled list of 144 tiles kept in pairs
(`GameData::randomiseFaces`), reshuffled every 144 tiles.

With the option off, random pairs get equal faces, avoiding the same row and layer, with no guarantee.

`GameData::shuffle` swaps faces among the remaining tiles 400 times at random. It does **not** guarantee a solvable
position.

## Difficulty

Neither project has a difficulty setting or measures hardness. Variety comes from the layout and the game number.
GNOME's `scorename` values such as `easy` or `difficult` are only high-score table keys.

## Compared with our design (§4 to §6)

**What we keep**

- Solvable by construction, from a recorded sequence of legal pair removals (as GNOME does), §5.2.
- A seed that reproduces a deal, §4.
- Preferring to take high tiles first, and keeping matching tiles apart: KMahjongg hard-codes both as placement
  heuristics; we express them as the weights `heightBias` and `distanceBias`.

**What we do differently**

- Retries with weighted random choice (up to 200 attempts) instead of recursive backtracking, so the cost is bounded in
  operations and the same on every device.
- No fallback to an unsolvable deal: a layout that cannot be ordered is rejected.
- Our own PRNG. Both projects depend on their toolkit's generator, which can change between versions.
- Faces are chosen as groups of four with controlled similarity and spread (§5.3, §5.4).
- Procedural layouts (§5.6), measured hardness and candidate selection (§6): new, with no counterpart in either.
- No shuffle (R-GAME-5).

## Note for Q4

Both projects deal boards whose size is not a multiple of 4 by letting one face contribute a single pair. Adopting that
for classic layouts would keep 19 more of them usable.
