# Anti-addiction and requirements audit (T10.2)

Date: 2026-11-29. Scope: `requirements.md` §R-AA, R-HELP-1 and R-GAME-4, and then every requirement ID.

How to read the *Verified by* columns:

- **Test**: an automated test fails if the rule is broken in the way the test looks for.
- **Tripwire**: an automated check for the usual ingredients of a mechanic (a permission, a platform API, a word). It
  does not prove absence: a mechanic built from other parts, or worded differently, passes it.
- **CI**: a job in `.github/workflows/ci.yml`.
- **Manual**: read in the code for this audit. Nothing stops a later change from breaking it except review.

Test names are `Class.method`.

## Summary

No forbidden mechanic, no network access and no unsolicited help was found. No code was changed; tests were added.

Requirements that are **not met, not shown to be met, or met with a departure**:

| ID | Finding |
|---|---|
| R-MODE-6 | **The full bench fails its monotonicity check.** With 48 samples over difficulties 1 to 150 a few windows fall just past the 0.15 tolerance on the flat part of the curve (`calibration-v1.md`). CI only runs difficulties 1 to 40. Already an open question in `PROGRESS.md`. |
| R-NFR-2 | **Not shown to be met.** The hint has a budget of 200 000 solver nodes and no limit in time. The development machine measured p95 near 115 ms and up to about 270 ms from a full board (`calibration-v1.md`); a phone several times slower would pass 300 ms. Needs timing on the test devices (`HUMAN_TASKS.md`). |
| R-NFR-1, R-NFR-3 | **Not measured on a phone.** Generation time was measured on the development machine only; frame rate not at all. |
| R-NFR-5 | Not tried on a phone without Google services. |
| R-GAME-7 | The moves, counters and time are restored, but after process death the selected tile and a shown hint are not (noted in `PROGRESS.md`, T5.4). |
| R-STAT-1 | A game in which nothing was done is not recorded, and *Exit* records nothing until another game replaces the one left (decisions 10 and 11). |
| R-STAT-3 | A path game of an older generator version can be neither replayed nor exported (decisions 38, 49 and 50). |
| R-AA-5 | The home screen also shows *Continue game* and *Solved levels* (decisions 15 and 17). Neither is a badge or a counter. |
| R-MODE-4 | The difficulty field takes at most nine digits (decision 20). |

## Forbidden mechanics (R-AA-1)

`AntiAddictionTest.noTextOfTheAppSpeaksOfAnEngagementMechanic` (a tripwire) scans every English and Spanish string
for the words of these mechanics. It applies to every row and is not repeated.

The database holds six tables (`saved_game`, `game_record`, `path_progress`, `path_solved`, `imported_level`,
`custom_layout`) and the settings ten keys. None of them stores anything a streak, currency or achievement would need
(manual: `app/schemas/`, `SettingsRepository`).

| Mechanic | How its absence is verified |
|---|---|
| Streaks | Manual: nothing compares the dates of games; they are only formatted (history, path list) and ordered (chart, lists). |
| Daily rewards | Tripwire: no alarm or job scheduling API (`AntiAddictionTest.noSourceUsesTheNetworkNotificationsSchedulingOrCountdowns`). Manual: the wall clock is only used to date records, imports and exported files. |
| Currencies | Manual: no such table, setting or screen. |
| Achievements, badges | Test: `HomeScreenTest.theHomeScreenShowsTheseTextsAndNothingElse` (home screen only). Manual elsewhere. |
| Leaderboards | Test: no network permission (see below), so there is nothing to compare with. Manual: no ranking of one's own games either. |
| Notifications | Test: `AntiAddictionTest.theOnlyPermissionIsThePrivateOneOfAndroidx` (no `POST_NOTIFICATIONS`). Tripwire: no notification API in the sources. CI: `permissions` job. |
| Loot, random rewards | Manual: the app's only random source is `SecureRandom` for the seed of a free game (`AppContainer.newSeed`); the engine's generator only deals levels. |
| Countdown timers | Tripwire: no `CountDownTimer` or `java.util.Timer`. Manual: no `delay` call anywhere in the app. |
| Auto-starting the next level | Test: `EndScreenFlowTest.finishingAPathLevelShowsTheEndScreenAndContinueStartsTheNext` waits ten minutes and nothing starts. |
| Visible play timer | Test: `StatisticsFlowTest.noStatisticAppearsOnTheGameScreenThoughThereIsAHistory` (no time or figure on screen), `GameActiveTimeTest.theTimeIsGivenOnlyOnceSolvedAndThenStops` (the screen is not even given the time). |
| "Better than X %" | Test: no network permission. Manual: statistics shows counts and averages only, with no comparison. |
| Confetti, jackpot effects | **Manual only.** All the animations are: removal (150 ms fade and shrink), shake of a blocked tile (250 ms), pulse of a hint the player asked for, and plain fades between screens (220 and 300 ms). The home artwork is still. |
| Nag dialogs | Test: `EndScreenTest` and `EndScreenFlowTest` (two equal buttons, none focused). Manual: no text urges on; every dialog answers a tap (restart, delete, reset, import, export, restore) except *No pairs left*. |

## The other anti-addiction rules

| ID | How it is verified |
|---|---|
| R-AA-2 | Test: `AntiAddictionTest.theOnlyPermissionIsThePrivateOneOfAndroidx` reads the merged manifest. CI: `permissions` runs `scripts/check-permissions.sh` on the release APK. Tripwire: no notification API. |
| R-AA-3 | Test: `GameActiveTimeTest`, `ActiveTimeTest`, `ActiveTimeLifecycleTest.onlyTheTimeInTheForegroundCounts`, `CoveredGameTest`, `StatisticsFlowTest.noStatisticAppearsOnTheGameScreenThoughThereIsAHistory`. |
| R-AA-4 | Test: `SettingsRepositoryTest.theDefaultsAreQuietAndHelpFree` (sound off, haptics on), `TileFeedbackTest`. Manual: the only sound is the tile click and only a tap plays it. How it sounds and feels, and whether buttons make the system's own touch sound, was not checked on a device. |
| R-AA-5 | Test: `HomeScreenTest.theHomeScreenShowsTheseTextsAndNothingElse`, `everyChoiceLeadsWhereItSays`. |
| R-AA-6 | Test: `AntiAddictionTest.theOnlyPermissionIsThePrivateOneOfAndroidx` allows exactly one permission, the private one `androidx.core` declares, so any other fails, from whatever dependency. Tripwire: no networking API in the sources. CI: `permissions` (a list of four forbidden permissions on the release APK; the unit test is stricter). Manual: the release runtime classpath holds Jetpack, Kotlin, kotlinx, Okio, Protocol Buffers, Guava's `ListenableFuture` and JSpecify, none of them networking, analytics, advertising or Play Services. The About screen's source link opens the browser. |

## No unsolicited help (R-HELP-1)

| Claim | How it is verified |
|---|---|
| A hint appears only when the button is tapped | Test: `GameScreenTest.aHintAppearsOnlyWhenAskedAndIsCounted` and `aPositionThatCannotBeWonIsNotSpokenOfWhilePairsRemain`. Manual: `GameViewModel.hint` has one caller, the hint button, and the solver is otherwise used only to check imported levels. |
| It lasts until the next action | Test: `ReducerTest` "a hint is counted, shown until the next action and must be playable". |
| It is a pair that keeps the game solvable, if found | Test: `ExactSolverTest` "a hint keeps the game solvable, or is any pair when none does". The time limit is R-NFR-2, above. |
| No move is highlighted otherwise | Manual: the board draws only the selection, a requested hint and, if the player turns it on, dimmed blocked tiles. Test: dimming is off by default (`SettingsRepositoryTest`). |
| Screen readers are told no more | Test: `BoardAccessibilityTest.selectionBlockedTapsAndHintsAreSaid`, `theNewsAreOnlyAboutWhatChanged`, `aCoveredFaceIsNotNamed`. Free and blocked are always said, as R-UI-5 requires (decision 70). |

## Only "No pairs left" (R-GAME-4)

| Claim | How it is verified |
|---|---|
| Shown with zero matchable free pairs and tiles left | Test: `GameScreenTest.withNoPairsLeftTheDialogOffersUndoRestartAndExit`, `ReducerTest` "no matchable pair means stuck, and undo gets out of it". |
| Never earlier, never "unwinnable" | Test: `GameScreenTest.aPositionThatCannotBeWonIsNotSpokenOfWhilePairsRemain`: a position the solver proves lost, with a pair left, shows nothing however long one waits. Manual: the game never runs the solver by itself. |
| Undo only if enabled and possible | Test: `GameScreenTest.withUndoOffTheStuckDialogDoesNotOfferIt`. The used-up limit relies on `ReducerTest` "undo follows the setting"; no dialog test. |
| Neutral wording | Manual: title "No pairs left"; buttons *Undo*, *Restart level*, *Exit*. |

## Every requirement

"covers" means a test file or method carries a `covers R-...` comment.

| ID | Covered by | Notes |
|---|---|---|
| R-GAME-1 | `ReducerTest`, `TopologyTest`, `GameScreenTest`, `TileFeedbackTest` | |
| R-GAME-2 | `ReducerTest`, `GameScreenTest` | |
| R-GAME-3 | `RemovalOrderBuilderTest`, `LevelGeneratorTest`, `ExactSolverTest` | |
| R-GAME-4 | `ReducerTest`, `GameScreenTest` | See above. |
| R-GAME-5 | `ReducerTest` "these are all the actions on a game, and none of them shuffles" | Added by this audit. |
| R-GAME-6 | `BoardViewTest`, `GameScreenLayoutTest`, `MainActivityTest.turningThePhoneKeepsTheGame` | Rotation test added. Pan is tested as arithmetic (`BoardGeometryTest`). |
| R-GAME-7 | `MainActivityTest`, `SavedGameTest`, `RestoreTest`, `MigrationTest`, `GameActiveTimeTest` | See *Summary*. |
| R-GAME-8 | `ModelTest`, `FaceAssignerTest` | Flowers are drawn alike, and so are seasons, by the owner's decision (69). |
| R-HELP-1 | `ExactSolverTest`, `GameScreenTest` | See above. |
| R-HELP-2 | `ReducerTest`, and in the records `StatisticsTest` | Hints are never limited or penalised (manual). They do affect the suggested difficulty, as design §9.3 says. |
| R-HELP-3 | `ReducerTest`, `GameScreenTest`, `TileFeedbackTest`, `SettingsRepositoryTest`, `SettingsScreenTest`, `SettingsActivityTest` | |
| R-HELP-4 | `ReducerTest`, `GameRecordsTest` | |
| R-MODE-1 | `PathTest`, `PathModeTest`, `LevelGeneratorTest`, `GoldenTest` | Same result across devices rests on the engine's own generator and the golden file; only the JVM runs it in CI. |
| R-MODE-2 | `PathTest`, `PathModeTest`, `EndScreenFlowTest` | |
| R-MODE-3 | `PathTest`, `PathModeTest`, `PathListScreenTest` | |
| R-MODE-4 | `FreeModeTest`, `FreeSetupTest`, `CustomLayoutTest` | See *Summary*. |
| R-MODE-5 | `PathTest`, `FreeModeTest`, `LevelGeneratorTest` | |
| R-MODE-6 | `DifficultyCurveTest`, `LevelGeneratorTest` "harder requests give harder deals", CI `bench-smoke` | See *Summary*. |
| R-MODE-7 | `DifficultyCurveTest`, `FreeSetupTest`, `SettingsRepositoryTest`, `SettingsScreenTest`, `SettingsActivityTest` | |
| R-END-1 | `EndScreenTest`, `EndScreenFlowTest` | That the screen is calm is manual. |
| R-END-2 | `EndScreenTest`, `EndScreenFlowTest` | |
| R-END-3 | `EndScreenFlowTest`, `FreeSetupTest` | |
| R-END-4 | `EndScreenTest`, `EndScreenFlowTest` | |
| R-AA-1 | `AntiAddictionTest`, `HomeScreenTest`, `EndScreenFlowTest`, `StatisticsScreenTest` | Partly manual, see above. |
| R-AA-2 | `AntiAddictionTest` | Had no test before this audit. |
| R-AA-3 | `GameScreenTest`, `ActiveTimeTest`, `ActiveTimeLifecycleTest`, `CoveredGameTest`, `GameActiveTimeTest`, `StatisticsFlowTest` | |
| R-AA-4 | `SettingsRepositoryTest`, `SettingsScreenTest`, `TileFeedbackTest` | |
| R-AA-5 | `HomeScreenTest`, `PathModeTest`, `SettingsActivityTest`, `StatisticsFlowTest` | |
| R-AA-6 | `AntiAddictionTest`, CI `permissions` | Had only the CI check before. |
| R-STAT-1 | `GameRecordsTest`, `GameRecordDaoTest`, `MigrationTest` | See *Summary*. |
| R-STAT-2 | `StatisticsTest`, `StatisticsScreenTest`, `StatisticsFlowTest` | |
| R-STAT-3 | `StatisticsTest`, `StatisticsScreenTest`, `StatisticsFlowTest`, `ExportViewModelTest` | See *Summary*. |
| R-STAT-4 | `SuggestedDifficultyTest`, `GameRecordDaoTest`, `FreeModeTest` | |
| R-STAT-5 | `PathTest`, `ResetSectionTest`, `StatisticsFlowTest` | |
| R-EXP-1 | `LevelExportTest`, `LevelJsonTest`, `ExportFlowTest`, `ExportViewModelTest`, `ImportViewModelTest`, `StatisticsFlowTest` | The system file picker and share sheet were not tried on a device. |
| R-EXP-2 | `UntrustedLevelTest`, `ImportViewModelTest`, `ImportFlowTest` | |
| R-EXP-3 | `LevelExportTest`, `LevelJsonTest`, `ExportViewModelTest`, `ImportViewModelTest` | |
| R-EXP-4 | `LevelJsonTest`, `UntrustedLevelTest`, `ImportViewModelTest`, `ImportFlowTest`, `ProblemTextTest` | |
| R-EXP-5 | `KmahjonggLayoutParserTest`, `KmahjonggImportTest`, `CustomLayoutTest` | |
| R-EXP-6 | `BackupImportTest`, `BackupTest`, `BackupFlowTest` | |
| R-UI-1 | `SettingsScreenTest`, `SettingsRepositoryTest.theThemeModeOverridesTheSystem` | Expressive theme and dynamic colour: manual (`Theme.kt`). Dynamic colour is off by default (decision 8). |
| R-UI-2 | `SettingsRepositoryTest`, `SettingsScreenTest`, `BoardViewTest.highContrastAlwaysShowsIndexLabels`, `TileSheetPictureTest` | |
| R-UI-3 | `SettingsRepositoryTest`, `SettingsScreenTest`, `BoardViewTest.onlyTilesThatCannotBeTakenCountAsBlocked` | That nothing differs with dimming off is manual. |
| R-UI-4 | `SettingsScreenTest`, `SettingsActivityTest`, `PathListScreenTest`, `ResetSectionTest`, `StatisticsScreenTest` | Lint `MissingTranslation` is an error (CI `quality`). |
| R-UI-5 | `BoardAccessibilityTest`, `ScreensAccessibilityTest`, `ContrastTest`, `GameScreenLayoutTest` | "Colour is never the only carrier" is manual. Not tried with TalkBack on a device. |
| R-UI-6 | `AboutScreenTest`, `LicenceScreenTest`, `SettingsActivityTest` | The third-party list is written by hand (decision 34); it matches today's release classpath (manual). |
| R-NFR-1 | No test: time on a phone cannot be asserted on the build machine. | Bench: p95 about 110 ms on the development machine. Generation runs off the main thread (manual: `GameViewModel.newGame`). |
| R-NFR-2 | No timing test. `ExactSolverTest` "the budget is respected" | See *Summary*. |
| R-NFR-3 | No test: needs a device. | Tiles are cached as bitmaps (`TileBitmapCache`). |
| R-NFR-4 | No test or CI check. | Manual: the unsigned release APK of this audit is 3.9 MB. |
| R-NFR-5 | No test. | `minSdk` 31 and no Google Play Services on the classpath (manual). |
