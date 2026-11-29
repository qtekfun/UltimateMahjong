# Decisions

Choices made where the specification left room, or on top of it, newest last. The owner can overturn any of them.
Smaller task-level notes are in `PROGRESS.md`.

## 2026-11-29

| # | Decision | Reason |
|---|---|---|
| 1 | The owner asked to carry on to a production-ready app without stopping at the phase gates. Phases 6 to 10 are done in order of dependencies. | Owner instruction. CI, signing and privacy rules are unchanged. |
| 2 | The game screen hides the system bars; landscape puts the controls at the sides. Orientation stays free. | The device test found the board too small; R-GAME-6 asks for both orientations. |
| 3 | Portrait keeps fitting the whole board. No initial zoom and no taller layouts for now. | Both change the specification; pinch zoom already enlarges tiles. |
| 4 | Visual design is treated as its own work, although `tasks.md` has no task for it: tile bodies, felt, theme and screens. | The device test found the interface poor. |
| 5 | All artwork stays drawn in code, with no image assets or new libraries. | Clean-room rule, small APK, dependency list. |
| 6 | Index labels read `D1`, `B3`, `C7`, `E`/`S`/`W`/`N`, `R`/`G`/`Wh`, `F1`, `S1`; the artwork moves down to make room. | R-UI-2 gives only some examples. |
| 7 | *Dim blocked tiles* darkens the tile face; it stays off by default. | R-UI-3. |
| 8 | The app's jade colours are the default look; the dynamic colour of Android is an option in Settings. | It matches the felt and the tiles. R-UI-1 still holds: dynamic colour is available. |
| 9 | The theme uses Material 3 Expressive with the standard (non-bouncing) motion scheme. | A calm app (R-AA). |
