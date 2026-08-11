# Repository Memory - EverTranslator

## Active Experimental Branches
- **`exp/material3-2026-optimization`**: Experimental branch created on 2026-08-07.
  - Upgraded to Material Design 3 (Material You 2026 specs) & `compileSdk 34`.
  - Implemented M3 themes (`Theme.Material3.DayNight`) and dynamic color palettes (`CoreApplication.kt`).
  - Performance optimizations in `ScreenExtractor.kt` (fast 32x grid sampling for screen capture) and `BitmapCache.kt` (soft reference recycling).

## CI/CD Pipeline
- `.github/workflows/ci.yml` triggers on `master`, `dep/**`, and `exp/**`.
- Generates `main-dev-debug.apk` artifact on GitHub Actions.
- Environmental rule: Heavy local Gradle builds are prohibited on mobile/embedded host ARM64; verification is strictly executed on GitHub Actions via `gh` CLI.

## Releases
- **v3.1.27** (2026-08-11): versionCode 119, versionName `3.1.27`.
  - Commit `a030831` (`chore(release): bump to 3.1.27`), tag `v3.1.27` pushed to `origin`.
  - GitHub Actions Release run `31482569339` (SUCCESS, 6m47s). CI run `31482559984` (SUCCESS).
  - Assets: `EverTranslator-v3.1.27-dev-debug.apk` + `EverTranslator-v3.1.27-dev-release.apk`.
  - Changelog: fix screen-circling overlay detach on idle; README redesign for fork + GPL v3.0 docs (`NOTICE.md`).
  - Release: https://github.com/marodriguezd/EverTranslator/releases/tag/v3.1.27
