# Privacy policy

UltimateMahjong collects nothing. The app has no network permission, no accounts, no ads, no analytics and no crash
reporting, and no data leaves your device unless you send a file out yourself.

## What is kept on your device

In the app's private storage, which other apps cannot read:

- your settings, including the language chosen in the app;
- the game in progress;
- your place on the path and the dates on which you first solved its levels;
- a history of the games you solved or gave up: mode, level, difficulty, seed, layout, tile count, start and end
  times, time spent, hints, undos and result. The statistics screen is worked out from it;
- the levels you imported;
- the layouts you imported, each with the name of its file;
- the last file you exported (a level, a pack or a backup), as a temporary copy in the app's cache.

The app opts out of Android's cloud backup and device-to-device transfer, so this data is not copied that way.

## When something leaves the app

Only when you ask for it:

- **Export and share.** You choose where a file is saved, or which app receives it. A shared file can be read by the
  app you pick, and what it does with it is up to that app. A level file holds the board, the level's name, how it was
  generated, the app's name and version, and the date and time of the export. It does not hold your history or anything
  that identifies you or your device.
- **Backup.** A backup is a file you export in the same way, from *Import and export*. Unlike a level file, it holds
  your data: settings and language, place on the path and solved levels, the history of games with its dates and times,
  imported levels and imported layouts with their names, as well as the app's name and version and the date and time of
  the export. The game in progress is not in it, nor anything that identifies your device. The file is not encrypted,
  so keep it, and share it, with that in mind.
- **Import and restore.** The app reads only the file you pick: a level or pack, a layout or a backup.
- **Source code link.** The link on the About screen opens in your web browser. The browser, not the app, connects to
  GitHub, under GitHub's own privacy terms.

Downloading the app, from GitHub or elsewhere, and the keyboard and other system software of your device are outside
the app and follow their own terms.

## Deleting your data

*Reset statistics* in Settings deletes the history of games, *Reset path progress* starts the path over, and imported
levels and layouts can be deleted one by one. Restoring a backup replaces what the app holds, except the game in
progress, with what is in the file. Uninstalling the app, or clearing its storage in Android's settings, removes
everything the app kept. Files you exported stay where you put them.

## Permissions

The app asks for no Android permission that gives access to your data, your device or the network. The only one in its
manifest is a private one, added by the Android libraries, which keeps other apps away from the app's internal message
receivers.

## Checking this yourself

The source code is public. The manifest of a built APK can be printed with `apkanalyzer manifest print <apk>`.
`scripts/check-permissions.sh`, run by CI and for every release, fails if a network or notification permission
appears. A unit test (`ManifestPrivacyTest`), run with the other tests, fails if the app asks for any new permission or
if the emoji font initializer returns.

## What the libraries bring

Audit of the merged manifest of the release build and of its runtime dependencies, done on the code after version
0.10.0. The dependencies are AndroidX (with Compose), the Kotlin libraries, Okio, Guava's `ListenableFuture` and
JSpecify; there are no Google Play services, Firebase or other service SDKs.

| Manifest entry | Comes from | What it does | Decision |
|---|---|---|---|
| `EmojiCompatInitializer` | emoji2, through appcompat | At startup asks a font provider in **another app** for an emoji font; that app may download it | Removed |
| `ProcessLifecycleInitializer` | lifecycle | Follows whether the app is in the foreground | Kept: stays inside the app |
| `ProfileInstallerInitializer`, `ProfileInstallReceiver` | profileinstaller | Installs the compilation profile shipped in the APK. The receiver is exported but requires `android.permission.DUMP`, which ordinary apps cannot get | Kept: no user data, no network |
| `MultiInstanceInvalidationService` | Room | Keeps database instances of several processes in step; not exported, and not used by the app | Kept: unreachable from outside |
| `androidx.window.extensions`, `androidx.window.sidecar` (optional) | window | System libraries that describe foldable screens | Kept |
| `FileProvider` | the app | Not exported; lets the app chosen in the share sheet read the exported file | Needed |
| `AppLocalesMetadataHolderService` | the app, for appcompat | A disabled entry that holds a setting of the per-app language | Needed |

The manifest declares no `<queries>`, and the app's code opens no network connection.

## Questions

Open an issue at <https://github.com/qtekfun/UltimateMahjong/issues>.
