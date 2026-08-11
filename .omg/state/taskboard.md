# Taskboard - Create Debug APK on GitHub Actions

| Task ID | Task Description | Owner | Priority | Status | Verification |
| --- | --- | --- | --- | --- | --- |
| TASK-01 | Configure `compileSdk 34` & dependencies for Material Design 3 | main-agent | High | DONE | `build.gradle` updated, `compileSdk 34` |
| TASK-02 | Trigger CI workflow on branch `exp/material3-2026-optimization` | main-agent | High | DONE | CI workflow triggered via push |
| TASK-03 | Build Debug APK with Gradle in GitHub Actions runner | main-agent | High | DONE | GitHub Actions run `31162496090` completed (`✓ build in 3m38s`) |
| TASK-04 | Upload artifact `main-dev-debug.apk` to GitHub Actions | main-agent | High | DONE | Artifact `main-dev-debug.apk` uploaded and ready |
| REL-3.1.27 | Bump version, build and publish release 3.1.27 via GitHub Actions | main-agent | High | DONE | Release workflow `31482569339` SUCCESS, tag `v3.1.27`, both dev APKs attached, changelog set |
