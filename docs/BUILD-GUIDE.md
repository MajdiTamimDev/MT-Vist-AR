# Build & Test Guide

## Local / CI Gradle Commands
- Run all unit and Robolectric tests:
  ```bash
  gradle :app:testDebugUnitTest
  ```
- Assemble Debug & Release APKs:
  ```bash
  gradle :app:assembleDebug :app:assembleRelease
  ```

## CI Notes
- `.github/workflows/build.yml` runs on Ubuntu with JDK 21, generates ephemeral debug/CI keystores when absent, runs `:app:testDebugUnitTest`, and uploads `app-debug.apk` and `app-release.apk`.
- Robolectric tests pin `@Config(sdk = [34])` so local/CI builds remain reproducible without external SDK 36 artifact fetches.
