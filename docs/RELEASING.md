# Releasing

## Version

`appVersion` in `gradle.properties` is `X.Y.Z` or `X.Y.Z-rc.N`. The version code is derived from it:

```
versionCode = X*1000000 + Y*10000 + Z*100 + (N for -rc.N, otherwise 99)
```

So `1.0.0-rc.1` (1000001) sorts before `1.0.0` (1000099). `Y` and `Z` stay below 100 and `N` between 1 and 98.

## Steps

1. `git checkout master && git pull`, then create `chore/release-X.Y.Z`.
2. In `CHANGELOG.md`, move `[Unreleased]` under `## [X.Y.Z] - YYYY-MM-DD` and update the compare links.
3. Copy the notes into `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` and the `es-ES` equivalent.
4. Set `appVersion=X.Y.Z` in `gradle.properties`.
5. Open the PR `chore: release X.Y.Z`; squash-merge when every check is green.
6. `git checkout master && git pull && git tag vX.Y.Z && git push origin vX.Y.Z`.
7. `gh run watch` the Release workflow.

## Signing

The Release workflow reads four repository secrets: `UM_KEYSTORE_BASE64`, `UM_KEYSTORE_PASSWORD`, `UM_KEY_ALIAS` and
`UM_KEY_PASSWORD`. The repository owner creates the key and the secrets; the keystore is never committed.

If a release failed only because the secrets were missing, add them and run `gh run rerun <run-id>`.

Without `UM_KEYSTORE_FILE`, `./gradlew assembleRelease` produces an unsigned APK, which is what F-Droid builds.
