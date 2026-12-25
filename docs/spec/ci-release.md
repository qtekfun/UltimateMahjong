# UltimateMahjong — CI, Dependabot and releases

Same model as the other Ultimate apps (UltimateKeys/UltimateGallery/UltimateAlarm). If one of those repos is available under `qtekfun/`, read its `.github/` and `RELEASING.md` and mirror them; this document is authoritative where they differ.

## 1. General rules

- All third-party actions **pinned by full commit SHA** with the version in a trailing comment (`uses: actions/checkout@<sha> # v4.x.y`).
- SPDX header on every workflow file.
- Top-level `permissions: contents: read`; widen only per job when needed.
- `concurrency: group: ${{ github.workflow }}-${{ github.ref }}`, `cancel-in-progress: true` for PR workflows.
- Toolchain: JDK 21 (Temurin) via `actions/setup-java`, `gradle/actions/setup-gradle` with caching, Gradle wrapper validated.
- Gradle dependency verification on (`gradle/verification-metadata.xml`, sha256).

## 2. `ci.yml`

Triggers: `pull_request` (all branches), `push` to `master`.

Jobs:

1. **quality**: `./gradlew spotlessCheck detekt lint`.
2. **test**: `./gradlew test koverVerify koverXmlReport`. Upload Kover HTML report as an artifact (7 days). Thresholds in `build.gradle.kts`: `engine` ≥ 90 % lines; `app` ≥ 70 % lines.
3. **golden**: `./gradlew :engine:test --tests '*Golden*'` (also part of `test`, kept as a separate named check so a generator change is obvious in the PR).
4. **build**: `./gradlew assembleDebug assembleRelease` (release unsigned in CI). Upload the debug APK as an artifact (7 days).
5. **permissions** (needs build): run `apkanalyzer manifest permissions` (from the Android SDK cmdline-tools on the runner) on the release APK and fail if the output contains any of: `android.permission.INTERNET`, `android.permission.ACCESS_NETWORK_STATE`, `android.permission.ACCESS_WIFI_STATE`, `android.permission.POST_NOTIFICATIONS`. Print the full permission list in the log.
6. **bench-smoke** (needs test): `./gradlew :tools:bench:run --args="--from 1 --to 40 --samples 3 --out build/bench"`; fails on monotonicity violation; uploads `report.md`.

Branch protection on `master` requires all six checks (the owner enables it; the `gh api` command for it is in `docs/HUMAN_TASKS.md`).

## 3. `bench.yml`

`workflow_dispatch` with inputs `from`, `to`, `samples`. Runs the full bench and uploads `report.csv` + `report.md` (30 days). Used in Phase 4 and whenever `DifficultyCurve` changes.

## 4. `dependabot-verification.yml`

For Dependabot PRs only (`if: github.actor == 'dependabot[bot]'`): refresh `verification-metadata.xml` on the PR branch (`./gradlew --write-verification-metadata sha256 help`), commit as `build: refresh dependency verification metadata`, push, then run `./gradlew --dependency-verification strict check`. Needs `contents: write` for that job only.

`.github/dependabot.yml`: ecosystems `gradle` and `github-actions`, weekly, grouped (one PR per ecosystem), commit prefixes `build` and `ci`. Dependabot PRs may be merged during a phase when all checks are green and the bump is patch/minor; majors are listed in `PROGRESS.md` for the owner.

## 5. Signing and `release.yml`

### 5.1 Gradle signing config

```kotlin
val releaseKeystore: String? = System.getenv("UM_KEYSTORE_FILE")

android {
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("UM_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("UM_KEY_ALIAS")
                keyPassword = System.getenv("UM_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    dependenciesInfo { includeInApk = false; includeInBundle = false }   // F-Droid
}
```

Without the variables, `assembleRelease` produces an unsigned APK (what F-Droid builds before comparing).

Version: `appVersion=X.Y.Z[-rc.N]` in `gradle.properties`; `versionCode = major*1000000 + minor*10000 + patch*100 + (if rc then N else 99)`, so `1.0.0-rc.1` (1000001) < `1.0.0` (1000099). Document the formula in `RELEASING.md`.

### 5.2 `release.yml`

Trigger: `push` of tags `v*`. `permissions: contents: write`.

1. Checkout (`persist-credentials: false`); same toolchain setup as CI.
2. Fail if the tag ≠ `v` + `appVersion` from `gradle.properties`.
3. Decode `UM_KEYSTORE_BASE64` into `$RUNNER_TEMP/release.jks`, export `UM_KEYSTORE_FILE`; pass `UM_KEYSTORE_PASSWORD`, `UM_KEY_ALIAS`, `UM_KEY_PASSWORD` as env. If any secret is missing, fail with `Signing secrets missing — see RELEASING.md`.
4. `./gradlew check assembleRelease`; delete the keystore afterwards (`if: always()`).
5. Run the permissions check (§2 job 5) on the signed APK.
6. Copy the APK to `UltimateMahjong-<version>.apk`; generate `SHA256SUMS.txt`.
7. Extract the notes for that version from `CHANGELOG.md` (section between `## [<version>]` and the next `## [`).
8. `gh release create <tag> UltimateMahjong-<version>.apk SHA256SUMS.txt --title "UltimateMahjong <version>" --notes-file notes.md`, adding `--prerelease` for `-rc.N` tags. Uses `github.token`.

## 6. Making a release (end of every phase)

1. `git checkout master && git pull`, then create branch `chore/release-X.Y.Z`.
2. Move `[Unreleased]` in `CHANGELOG.md` (Keep a Changelog format) under `## [X.Y.Z] - YYYY-MM-DD`; update compare links. Mirror the notes into `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` and `es-ES/…`.
3. Set `appVersion=X.Y.Z` in `gradle.properties`.
4. PR `chore: release X.Y.Z` → all checks green → squash-merge.
5. `git checkout master && git pull && git tag vX.Y.Z && git push origin vX.Y.Z`.
6. `gh run watch` the Release workflow. If it fails only because signing secrets are missing, note it in `PROGRESS.md` and continue; when the owner confirms the secrets exist, `gh run rerun <id>`.
7. Keep `RELEASING.md` in sync with this procedure.

## 7. F-Droid metadata

`fastlane/metadata/android/{en-US,es-ES}/`: `title.txt`, `short_description.txt`, `full_description.txt` (mention: offline, no ads, no tracking, no network permission, designed not to be addictive), `changelogs/`, `images/icon.png`, phone screenshots (added in Phase 10). No submission to F-Droid yet; just keep metadata valid.
