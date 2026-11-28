# Layout format and licence study (T1.2)

Source: [KMahjongg](https://invent.kde.org/games/kmahjongg) at `5137130`, `src/boardlayout.cpp` and `layouts/`.

## Format

`design.md` §8.1 is **confirmed** against `BoardLayout`:

- First line `kmahjongg-layout-v1.1` or `kmahjongg-layout-v1.0`.
- v1.1 has `w`, `h` and `d` lines (width, height, depth). v1.0 has none and uses 32 × 16 × 5.
- Lines starting with `#` are comments, anywhere after the first line.
- The remaining lines are concatenated: `d` blocks of `h` rows of `w` characters. Only the total length is checked.
- A grid unit is half a tile; `x` grows to the right, `y` downwards, blocks go from the bottom layer up.
- A tile is `1` (top left), `2` (top right), `4` (bottom left), `3` (bottom right), as written by `insertTile`.

Details that matter for our parser:

- KMahjongg counts only the `1` marks. It never checks the other three quarters, so inconsistent files load there.
- `castle.layout` (two tiles) and `crab.layout` (one tile) have a `2` where a `3` belongs, in the bottom-right quarter
  (`castle` lines 44 and 61, `crab` line 44, column 16). The position is still unambiguous. §8.1 asks us to report
  inconsistencies, so a strict parser rejects both files (open question Q3).
- Any character other than `1`–`4` is empty.
- Names come from the matching `.desktop` file (`Name`, `Name[es]`, `FileName`).

## What the 72 layouts contain

- All have an even number of tiles, and no two tiles overlap on a layer.
- Every tile above the bottom layer overlaps a tile directly below it: none has floating tiles.
- 14 have more than 144 tiles (up to 228).
- **19 have a tile count that is not a multiple of 4.** `design.md` §5.3 assumes it always is, so these cannot be dealt
  as designed (open question Q4).

## Licence

**No layout file states a licence.** Checked: file headers and comments, `.license` side files, `REUSE.toml` and
`.reuse/` (neither exists), and the `.desktop` files (they carry an author, no licence).

What does exist, at project level:

- `org.kde.kmahjongg.appdata.xml` declares `project_license` GPL-2.0-or-later.
- `LICENSES/` holds GPL-2.0-or-later, BSD-3-Clause, CC0-1.0 and GFDL-1.2-or-later.
- The source files carry GPL-2.0-or-later headers.
- History: the layouts credited to "alchark" (Alexey Charkov) entered in commit `73892a2` (2009); the rest are credited
  to "KDE Games team" and appear in `0b5bbbd` (1999) or `5b21a59` (2009).

It is reasonable to infer that the layouts are covered by the project licence, but nothing says so file by file.
§8.2 says that anything unclear is skipped and listed for the owner, so **no layout is marked importable** until the
owner decides (open question Q2).

GNOME Mahjongg's `data/maps/mahjongg.map` (10 layouts, none above 144 tiles) does carry an explicit GPL-3.0-or-later
header. It is a different, XML-like format and is not in the scope of §8; it is noted here as an alternative.

## Layouts

"Importable" is **pending** for every row (Q2). "Notes" lists what else would affect an import.

| File | Name | Format | Tiles | Layers | Credited author | Licence in file | Importable | Notes |
|---|---|---|---|---|---|---|---|---|
| `4_winds.layout` | 4 Winds | v1.0 | 128 | 4 | KDE Games team | none | pending | – |
| `alien.layout` | Alien | v1.0 | 152 | 5 | KDE Games team | none | pending | over 144 |
| `altar.layout` | Altar | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `arena.layout` | Arena | v1.0 | 144 | 4 | KDE Games team | none | pending | – |
| `arrow.layout` | Arrow | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `atlantis.layout` | Atlantis | v1.0 | 132 | 4 | KDE Games team | none | pending | – |
| `aztec.layout` | Aztec | v1.0 | 142 | 5 | KDE Games team | none | pending | not a multiple of 4 |
| `balance.layout` | Balance | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `bat.layout` | Bat | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `bug.layout` | Bug | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `castle.layout` | Castle | v1.1 | 156 | 4 | alchark | none | pending | bad quarter marks, over 144 |
| `castle2.layout` | Castle View | v1.0 | 146 | 5 | KDE Games team | none | pending | not a multiple of 4, over 144 |
| `cat.layout` | Cat | v1.1 | 144 | 4 | alchark | none | pending | – |
| `chains.layout` | Chains | v1.0 | 120 | 3 | KDE Games team | none | pending | – |
| `checkered.layout` | Checkered | v1.0 | 144 | 2 | KDE Games team | none | pending | – |
| `chip.layout` | Chip | v1.0 | 144 | 4 | KDE Games team | none | pending | – |
| `clubs.layout` | Clubs | v1.0 | 74 | 2 | KDE Games team | none | pending | not a multiple of 4 |
| `columns.layout` | Columns | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `crab.layout` | Crab | v1.1 | 144 | 4 | alchark | none | pending | bad quarter marks |
| `cross.layout` | Cross | v1.0 | 222 | 4 | KDE Games team | none | pending | not a multiple of 4, over 144 |
| `default.layout` | Default | v1.1 | 144 | 5 | KDE Games team | none | pending | – |
| `dragon.layout` | Dragon | v1.1 | 144 | 4 | alchark | none | pending | – |
| `eagle.layout` | Eagle | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `enterprise.layout` | Enterprise | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `explosion.layout` | Explosion | v1.0 | 138 | 4 | KDE Games team | none | pending | not a multiple of 4 |
| `flowers.layout` | Flowers | v1.0 | 144 | 4 | KDE Games team | none | pending | – |
| `future.layout` | Future | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `galaxy.layout` | Galaxy | v1.0 | 140 | 5 | KDE Games team | none | pending | – |
| `garden.layout` | Garden | v1.0 | 144 | 4 | KDE Games team | none | pending | – |
| `girl.layout` | Girl | v1.0 | 178 | 5 | KDE Games team | none | pending | not a multiple of 4, over 144 |
| `glade.layout` | Glade | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `grid.layout` | Grid | v1.0 | 134 | 4 | KDE Games team | none | pending | not a multiple of 4 |
| `helios.layout` | Helios | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `hole.layout` | Hole | v1.0 | 208 | 5 | KDE Games team | none | pending | over 144 |
| `inner_circle.layout` | Inner Circle | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `key.layout` | Key | v1.0 | 130 | 5 | KDE Games team | none | pending | not a multiple of 4 |
| `km.layout` | KM | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `labyrinth.layout` | Labyrinth | v1.0 | 110 | 5 | KDE Games team | none | pending | not a multiple of 4 |
| `mask.layout` | Mask | v1.0 | 168 | 4 | KDE Games team | none | pending | over 144 |
| `maya.layout` | Maya | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `maze.layout` | Maze | v1.0 | 194 | 2 | KDE Games team | none | pending | not a multiple of 4, over 144 |
| `mesh.layout` | Mesh | v1.0 | 144 | 2 | KDE Games team | none | pending | – |
| `moth.layout` | Moth | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `order.layout` | Order | v1.0 | 144 | 4 | KDE Games team | none | pending | – |
| `pattern.layout` | Pattern | v1.0 | 144 | 3 | KDE Games team | none | pending | – |
| `penta.layout` | Penta | v1.0 | 130 | 5 | KDE Games team | none | pending | not a multiple of 4 |
| `pillars.layout` | Pillars | v1.0 | 118 | 2 | KDE Games team | none | pending | not a multiple of 4 |
| `pirates.layout` | Pirates | v1.0 | 144 | 4 | KDE Games team | none | pending | – |
| `pyramid.layout` | Pyramid | v1.0 | 204 | 5 | KDE Games team | none | pending | over 144 |
| `rocket.layout` | Rocket | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `shield.layout` | Shield | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `spider.layout` | Spider | v1.1 | 144 | 4 | alchark | none | pending | – |
| `squares.layout` | Squares | v1.0 | 144 | 4 | KDE Games team | none | pending | – |
| `squaring.layout` | Squaring | v1.0 | 144 | 4 | KDE Games team | none | pending | – |
| `stadion.layout` | Stadion | v1.0 | 128 | 5 | KDE Games team | none | pending | – |
| `stairs.layout` | Stairs | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `star.layout` | Star | v1.0 | 122 | 5 | KDE Games team | none | pending | not a multiple of 4 |
| `star_ship.layout` | Star Ship | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `stax.layout` | Stacks | v1.0 | 164 | 5 | KDE Games team | none | pending | over 144 |
| `swirl.layout` | Swirl | v1.0 | 122 | 5 | KDE Games team | none | pending | not a multiple of 4 |
| `temple.layout` | Temple | v1.0 | 144 | 4 | KDE Games team | none | pending | – |
| `the_door.layout` | The Door | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `theatre.layout` | Theatre | v1.0 | 154 | 5 | KDE Games team | none | pending | not a multiple of 4, over 144 |
| `time_tunnel.layout` | Time Tunnel | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `tomb.layout` | Tomb | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `totem.layout` | Totem | v1.0 | 114 | 5 | KDE Games team | none | pending | not a multiple of 4 |
| `tower.layout` | Tower | v1.0 | 228 | 5 | KDE Games team | none | pending | over 144 |
| `triangle.layout` | Triangle | v1.0 | 190 | 5 | KDE Games team | none | pending | not a multiple of 4, over 144 |
| `up&down.layout` | Up&Down | v1.0 | 222 | 5 | KDE Games team | none | pending | not a multiple of 4, over 144 |
| `Vi.layout` | Vi | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `well.layout` | Well | v1.0 | 144 | 5 | KDE Games team | none | pending | – |
| `X_shaped.layout` | X-shaped | v1.0 | 134 | 5 | KDE Games team | none | pending | not a multiple of 4 |
