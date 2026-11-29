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
| 10 | A game is recorded once, when it ends for good: solved, restarted, or replaced by another game. *Exit* alone records nothing, because the game can be continued. | R-STAT-1 says finished or abandoned; recording each exit would count one game many times. |
| 11 | A game in which nothing was done (no pair removed, no hint, no undo) is not recorded. | Opening a level and leaving it is not a game; it would distort the statistics. |
| 12 | The result is *no pairs left* whenever the game given up had no matchable pair, however it was left; otherwise *exited*. | R-STAT-1 and design §9.3 need to tell a lost game from an unfinished one. |
| 13 | `saved_game` gains the start time and whether the seed was typed. | Both are needed after the app is closed: for the record and for returning to the free mode setup (R-END-3). |
| 14 | `room-testing` is added as a test dependency. | Design §9.1 asks for `MigrationTestHelper`, which lives there. |
| 15 | The home screen shows *Continue path (level n)* and, separately, *Continue game* when the saved game is something else. The path button alone goes back to the saved game when that is the level it is at. | R-AA-5 names the path button; R-GAME-7 asks that any game can be resumed. |
| 16 | Starting another game replaces the saved one without asking. | There is one saved game (design §9.1), and the app asks nothing it does not need to. |
| 17 | The list of solved levels is reached from the home screen once a level has been solved, latest level first. It keeps the date of the first time each level was solved. | R-MODE-3: a plain list of number and date. |
| 18 | *Exit* on the game screen returns to the home screen, wherever the game was started from. | The home screen is where a left game is continued. |
| 19 | A typed seed is a whole number, decimal (64-bit, may be negative) or hexadecimal as written in level files (`0x…`). Words are not accepted. | Matches design §7.1 and needs no hashing rule that would have to be kept forever. |
| 20 | The difficulty field takes up to nine digits. | No practical limit (R-MODE-4) that still fits the number type; the curve stops changing long before. |
| 21 | Free mode starts at difficulty 5 and remembers its choices until the app is closed. | The suggestion of R-STAT-4 comes with T7.3; storing the choices would be one more setting. |
| 22 | The two buttons of the end screen sit side by side, both in the quieter tonal style. | R-END-2: side by side neither comes first, and neither uses the strongest style. |
| 23 | Until levels can be exported, *Export level* is shown disabled. | T6.4 asks for a placeholder; a button that does nothing when pressed would look broken. |
| 24 | After a free game with a typed seed, the setup shows that seed in decimal, even if it was typed in hexadecimal. | It is the same number; the level file does not keep how it was typed. |
| 25 | *Back* on the end screen does the same as *Exit*. | The solved level cannot be gone back to. |
| 26 | Undo limit defaults to 3 when *Limited* is chosen. A change applies to the game in progress too, and the undos already used count against the new limit. | The specification gives the choices, not the default. |
| 27 | Sound and vibration answer only the player's tap: picking a tile and removing a pair. Nothing for a blocked tile, a deselection, hint, undo, redo or winning. | R-GAME-1, R-END-1, R-AA-4. |
| 28 | Vibration uses the view's touch feedback, which needs no permission and respects the system setting. | No new permission. |
| 29 | The language is not a DataStore key: AppCompat keeps it, and Android 13 and later list it in the system settings. `MainActivity` is an `AppCompatActivity` for this. | R-UI-4; design §2 lists `appcompat` for this only. A later backup (T8.5) must read it from AppCompat. |
| 30 | Index labels show as on and cannot be switched off with high-contrast tiles; the stored choice is kept for the other themes. | R-UI-2. |
| 31 | The tile theme is independent of the light or dark theme of the app. | They are separate settings in design §9.1. |
| 32 | Only English and Spanish resources are packaged, also for the libraries. | R-UI-4 and the APK size limit (R-NFR-4). |
| 33 | Settings is one self-contained destination (`SettingsFlow`), opened from a text button on the home screen. | It is one route of the app navigation, and its pages stay inside it. |
| 34 | About is reached from Settings. It lists third-party software by publisher, not artifact by artifact, from a hand-written list; each entry opens the full licence text, bundled with the app. | R-UI-6; no licence plugin is in the dependency list. |
| 35 | The source link opens the project's GitHub page in the browser, and its address is shown for copying where there is none. The app itself stays without network access. | R-UI-6, R-AA-6. |
| 36 | Export prepares the file first and then offers *Save to a file* or *Share*, the same everywhere it starts. | One button per place stays enough (R-EXP-1, R-END-4). |
| 37 | The exported file is written to a cache folder, the only one the file provider can show; one file is kept. | Sharing needs no permission, and the save survives the app being closed while the file picker is open. |
| 38 | A path level in the history can be exported only if it was played with the current generator version. | Path games store no board (design §9.1); an older one would now come out different. |
| 39 | `androidx.core:core-ktx` is declared, for `FileProvider`. | It is on the dependency list and was already part of the app. |
| 40 | *Import* on the home screen opens *Import and export*: importing, the export of a pack of path levels and the Imported list. | R-AA-5 names the entry; R-EXP-2 asks for a pack but not where, and any range can be chosen, solved or not. |
| 41 | Level and pack files are read up to 16 MB, and a file with more than three million values is refused before it is parsed. Names are cut to one line of 80 characters, and only known origin values are kept. | Imported files are not trusted; the limits are far above a pack of 2 000 levels. |
| 42 | When some levels are imported already, the player chooses to skip or to replace them, once for the whole file. | Design §7.3 step 6 offers to skip; asking per level of a pack would be unusable. |
| 43 | A game of an imported level has mode `imported` and no path number, and keeps its generator fields. *Continue* on its end screen goes back to the Imported list. | It must never move the path on, and an export of it still says how it was made (R-EXP-3). R-END-3 covers free mode only. |
| 44 | Imported levels are stored rebuilt from their validated board; a level without a name takes that of its pack and a number, or shows as *Imported level*. | Nothing of a file is kept that the app does not understand. |
| 45 | The file picker accepts any type. | Apps label JSON files in different ways; the content is checked anyway. |
| 46 | Statistics has two views, *Overview* and *History*. On the home screen it is the first of the quiet entries, before *Import* and *Settings* (R-AA-5). | A list of hundreds of games would put everything else out of reach. |
| 47 | *Played* counts every recorded game. Averages are of solved games only, in the difficulty bands 1–10, 11–25, 26–50, 51–100 and 101 or more; only bands with a solved game are shown. | R-STAT-2 names no bands. The time of a game given up says little. |
| 48 | The chart shows the last 100 solved levels, evenly spaced in the order they were solved, with dates at both ends; its axis does not start at zero. A tap reads one point. | Spacing by date would crowd days of play together; more points than that cannot be told apart on a phone. |
| 49 | *Play again* generates a path level from its number and opens any other game from the level kept with its record. It is not offered for a path game of another generator version. It is a game like any other: it replaces the saved one (decision 16) and is recorded. | R-STAT-3 asks for the exact level; another generator would make a different one. |
| 50 | A history entry offers *Export* only when its level can be made again, as *Play again* does; otherwise neither button is there. Export opens the same dialog as everywhere else. | A button that can only fail would be noise (decision 38). |
| 51 | The suggested difficulty is preselected until the player types or slides to another; tapping the chip takes it again. This replaces the fixed 5 of decision 21. | R-MODE-4: preselected, never forced. |
| 52 | After a free game, *Continue* keeps its difficulty even if the suggestion has changed; the chip shows the new one. | R-END-3 asks for the same parameters. |
| 53 | When the median of design §9.3 falls between two difficulties it is rounded down. | The specification does not say; the gentler choice. |
| 54 | Both resets are a card of their own at the end of Settings. A reset with nothing to erase is disabled. | R-STAT-5 puts them in Settings. |
| 55 | Resetting the path also gives up a path game in progress: it goes to the history if anything was done in it, and cannot be continued. Other saved games stay. | Continuing and solving it would undo the reset. |
| 56 | Solving a path level beyond the current one changes neither the progress nor the list of solved levels. Only the history can start such a level, after a reset. | Only the current level moves the path on (R-MODE-2). |
| 57 | The board is redrawn: thicker tiles with a rounded extruded edge and a blurred shadow, new artwork for the 42 faces (a peacock for B1, a picture for each flower and season) and a woven felt. All of it is drawn by code. | The owner found the board unattractive. No image assets and no new dependency. |
| 58 | The felt covers the whole game screen and the controls are dark translucent pills with an icon and a label. | One surface instead of a board between two black bars; the same contrast on every felt. |
| 59 | With index labels on, the whole drawing shrinks below the label and flowers and seasons drop their own number. | Nothing is hidden under the label, which already carries the number. |
| 60 | A custom layout may have up to 288 tiles and must be dealable with the easiest and the hardest generator weights; otherwise it is refused. The file is read up to 2 MB. | 288 is the largest board the app deals (R-MODE-7); a layout the generator cannot clear would stop every game on it (design §8.2). |
| 61 | A custom layout is named after its file, and its id is a hash of its positions, so importing the same tiles again only renames it. | The `.desktop` file that holds KMahjongg names is not part of what the player picks. |
| 62 | Custom layouts appear in the free mode list of layouts before the classic ones, and are deleted from *Import and export*. The path never uses them. | R-EXP-5; the path is the same for everyone (R-MODE-1). |
| 63 | The glyph of a flower stands on a red round band and that of a season on a blue square band. | Any flower matches any flower and any season any season (design §5.1); the owner took such a hint for a bug. |
| 64 | The backup is on *Import and export*, not in Settings. | It is one more import and export, and shares their dialogs. |
| 65 | One wrong entry refuses the whole backup, and restoring replaces everything in one transaction. Imported levels are checked again but not solved again; their *verified* mark travels in a `verified` field of the level object. | A backup replaces the data, so half of one is worse than none; solving thousands of levels would take too long. |
| 66 | The game in progress is neither in a backup nor discarded when one is restored. | Design §7.4 leaves it out; deleting it would lose something the backup cannot give back. |
| 67 | Settings travel as text under their DataStore names, plus `language` (empty to follow the system). A backup without settings leaves them as they are. | AppCompat keeps the language (decision 29). |
| 68 | A backup is written and read up to 48 MB; exporting more is refused rather than writing a file that could not be restored. | The whole file is checked in memory on a phone. |
| 69 | The four flowers are drawn identically, and so are the four seasons: no glyph, number or band. Labels are `F` and `T`. Replaces decision 63. Matching rules and levels are unchanged. | The owner reads no Chinese: tiles that match must look the same, not be related in meaning. |
| 70 | A screen reader gets one node per present tile, with its name, *free* or *blocked*, and *hint* while a hint is shown; the selected tile is marked as selected. Nothing is drawn and nothing changes for sighted play. | R-UI-5. Free and blocked are required by it, also with *Dim blocked tiles* off. |
| 71 | A tile with less than a quarter of its face showing is called *Covered tile*, without its face. A tile of which nothing shows is left out of the tree by Android until it is uncovered. | A screen reader must not tell more than the screen shows. |
| 72 | Tiles are read row by row, from the left, the top tile first; the order of the screen is menu, board, moves. Names carry no row, column or layer. Flowers are all *Flower* and seasons all *Season*, as they are drawn (decision 69). | R-UI-5 gives the form of the description; exploring by touch gives the position. |
| 73 | The board announces only the answer to a player's action: selection, deselection, blocked tap, removed pair, tiles put back and the hint asked for. It never counts pairs or says what matches. | R-HELP-1 and the rule of no unsolicited help. |
| 74 | Tile nodes keep the size of the tile instead of growing to 48 dp, and tiles zoomed out of view are not offered. | Enlarged targets hide neighbouring tiles from screen readers; the board offers zoom (R-UI-5). |
| 75 | With large fonts, choices wrap into more rows, the end screen buttons and the chosen layout stack vertically, the game controls and the buttons of list entries wrap, dialog messages scroll, and the app name shrinks only if it would not fit. The end buttons keep equal size and style. | No word is cut at 2x font size. R-END-2 still holds; this refines decision 22. |
| 76 | The selection outline of the classic tiles is a slightly lighter amber. | 3:1 contrast against the felt. |
| 77 | Spanish: *Desactivado*, *Manual* (seed), *Jugadas deshechas*, *Tablero personalizado*, *Etiquetas en las fichas*, *Sonido y vibración*, among other wording fixes. Spoken suit names are *Círculos*, *Bambú* and *Caracteres*. | T9.4 review: natural Spanish of Spain, and no label that reads like a hint. |
| 78 | The emoji2 startup initializer is removed from the manifest; the other initializers stay. A unit test (`ManifestPrivacyTest`) fails if it returns. | It queries a font provider in another app, which may download the font. The app shows no emoji of its own, and Android draws those in level names (R-AA-6). |
| 79 | Store screenshots are Robolectric renders of the real screens, with generated levels, default settings (one shows high contrast) and no system bars. Statistics and the end screen are not shown. | They match what the app draws; those two screens would need made-up results. Device screenshots from the owner can replace them (T10.3). |
| 80 | The launcher icon is one thick tile with a ring and a dot; themed icons get their own drawable with the motif cut out. | The old monochrome layer reused the coloured one and became a solid block. |
| 81 | The privacy policy is `docs/PRIVACY.md`; questions go to the GitHub issues. | No address is published in the repository. |
| 82 | A test allows exactly one permission in the merged manifest, the private one of `androidx.core`, and tripwire tests refuse network, notification, scheduling and countdown APIs and the words of the mechanics of R-AA-1 in the strings. | R-AA-1, R-AA-2, R-AA-6; the CI check names only four permissions. A change that trips one is to be reviewed against the audit, not worked around. |
| 83 | The end screen lies on the felt of the chosen tile theme: a matched pair, the title, the figures on a slab shaped like a tile, and two identical translucent buttons. Nothing moves and nothing is celebrated. | The owner found the plain screen very poor; R-END and R-AA still hold. |
