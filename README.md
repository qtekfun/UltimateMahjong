# UltimateMahjong

Mahjong solitaire for Android (`com.qtekfun.ultimatemahjong`): fully offline, endless always-solvable levels generated from a seed, and deliberately designed not to be addictive. No ads, no tracking, no network permission.

Status: early development. Nothing playable yet.

## Building

Needs JDK 21 and the Android SDK (platform 37.1).

```bash
./gradlew spotlessCheck detekt lint test koverVerify assembleDebug
```

## Layout

| Path | Contents |
|---|---|
| `engine/` | Game logic, pure Kotlin/JVM |
| `app/` | Android app (Jetpack Compose) |
| `tools/` | JVM command-line tools (layout import, difficulty bench) |
| `docs/spec/` | Requirements, design, CI/release and task plan |

## Licence

GPL-3.0-or-later. See [LICENSE](LICENSE).
