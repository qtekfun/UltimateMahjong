# Rules study (T1.1)

Read for behaviour only; no code was copied.

| Project | Revision | Licence of the code |
|---|---|---|
| [KMahjongg](https://invent.kde.org/games/kmahjongg) | `5137130` | GPL-2.0-or-later |
| [libkmahjongg](https://invent.kde.org/games/libkmahjongg) | `86a0f85` | GPL-2.0-or-later (tile sets and backgrounds only; no game rules) |
| [GNOME Mahjongg](https://gitlab.gnome.org/GNOME/gnome-mahjongg) | `888ea7d` | GPL-3.0-or-later |

Coordinates are in half-tile units in all three descriptions below.

## Free tile

| | Covered from above | Blocked from the sides |
|---|---|---|
| KMahjongg (`GameScene::isSelectable`, `src/gamescene.cpp`; again in `GameData::findMove`, `src/gamedata.cpp`) | any tile on layer `z+1` with `\|dx\| ≤ 1` and `\|dy\| ≤ 1` | tiles at `x−2` **and** at `x+2` on the same layer, with `\|dy\| ≤ 1` |
| GNOME (`Tile.selectable` and `Game.create_tiles`, `src/game.vala`) | any tile on **any higher layer** with `\|dx\| ≤ 1` and `\|dy\| ≤ 1` | same as KMahjongg |
| `design.md` §3.2 at the time of the study | same as KMahjongg | same as both |

### Difference: layers above `z+1`

The two rules differ only when a tile at `z+2` or higher overlaps a tile that nothing at `z+1` covers.

- None of the 72 KMahjongg layouts contains such a case, so both rules play them identically.
- Procedural layouts with half offsets can produce it. Example: tiles at `(0,0,0)`, `(2,0,1)` and `(1,0,2)`. The top tile
  rests on the middle one and visibly overlaps the bottom one, yet under §3.2 the bottom tile counts as uncovered.

**Decision (Q1):** the owner chose the GNOME rule (any higher layer). `design.md` §3.2 now says so.

## Matching

| | Rule |
|---|---|
| KMahjongg (`GameData::isMatchingTile`) | same face, or both flowers, or both seasons |
| GNOME (`Tile.matches`) | tile numbers `0..143` grouped in fours; same group matches, so each of the flower and season groups matches within itself |

Both agree with `design.md` §3.3.

## Detecting "no moves"

- KMahjongg: `GameView::validMovesAvailable` calls `GameData::findMove` after each removal and redo.
  `KMahjongg::noMovesAvailable` then offers a new game or a restart.
- GNOME: `Game.can_move` (`moves_left != 0`). The dialog (`src/gnome-mahjongg.vala`) offers quit, new game, reshuffle
  (only with at least two free tiles) and continue, and mentions undo.

Neither warns about unwinnable positions while pairs remain. R-GAME-4 follows the same condition, with its own options
(undo, restart, exit) and without reshuffle or "new game".

## Undo and redo

- KMahjongg (`GameView::undo`, `GameView::redo`): a move list; unlimited undo; a new match clears redo.
- GNOME (`Game.undo`, `Game.redo`): each tile stores the move number that removed it; unlimited undo; a new move clears
  redo.

Same redo behaviour as R-HELP-3. Neither has an off or limited setting.

## Hints

- KMahjongg (`GameView::helpMove`): picks a random matching free pair, animates it and counts it as a "cheat" that lowers
  the score. An option also highlights the matches of the selected tile (`GameView::helpMatch`).
- GNOME (`Game.next_hint`): cycles through the matches of the selected tile, or through all matches, and adds a 30 s time
  penalty.

Neither checks that the hinted pair keeps the game solvable. R-HELP-1 does, adds no penalty, and never highlights
anything unprompted.

## Behaviour we deliberately leave out

Shuffle (both), scores, high-score tables and visible timers (both), time penalties (GNOME), automatic play of the final
tiles when all are free (GNOME `autoplay_end_game`), demo mode (KMahjongg).
