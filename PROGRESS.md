# Progress

## Tasks

| Task | Status | PR |
|---|---|---|
| T0.1 Project skeleton | Done | [#1](https://github.com/qtekfun/UltimateMahjong/pull/1) |

## Decisions

- T0.1: `compileSdk` 37.1 (required by Compose 1.13), `targetSdk` 37, JDK 21 toolchain.
- T0.1: `android:allowBackup="false"`, so no app data leaves the device through system backup. Manual backup is R-EXP-6.
- T0.1: debug builds use the `.debug` application id suffix.
- T0.1: committed specs use neutral wording; R-AA-1 now lists the forbidden mechanics itself. No requirement changed.
- T0.1: the missing-secrets message in `ci-release.md` points to `RELEASING.md`.

## Open questions

None.
