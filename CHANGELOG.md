# Changelog

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- Project skeleton: `:engine`, `:app`, `:tools:layout-import` and `:tools:bench` modules, with a placeholder screen.
- Quality tooling: Spotless with ktlint, detekt, Android lint with warnings as errors, Kover thresholds, JUnit 5 and Kotest in `:engine`.
- CI: six checks on pull requests and `main`, Dependabot, and Gradle dependency verification.
- Release pipeline: signed APK published from `v*` tags, shrunk release build, version code derived from `appVersion`, store metadata.
