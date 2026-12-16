# EverTranslator

<div align="center">

<img src="materials/mipmap-xxhdpi/icon.png" alt="EverTranslator icon" width="128" height="128" />

### On-screen OCR and translation for Android

[![Latest Release](https://img.shields.io/github/v/release/marodriguezd/EverTranslator?style=for-the-badge&color=007ACC&logo=github)](https://github.com/marodriguezd/EverTranslator/releases/latest)
[![Build Status](https://img.shields.io/github/actions/workflow/status/marodriguezd/EverTranslator/ci.yml?branch=master&style=for-the-badge&logo=github-actions&logoColor=white)](https://github.com/marodriguezd/EverTranslator/actions/workflows/ci.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPL_v3-blue.svg?style=for-the-badge)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%205.0%2B-green.svg?style=for-the-badge&logo=android)](https://developer.android.com)

</div>

**English** · [Español](README_ES.md) · [Deutsch](README_DE.md) · [Français](README_FR.md) · [Italiano](README_IT.md) · [简体中文](README_ZH.md)

EverTranslator translates text shown on the screen of other Android apps. A floating toolbar captures a region of the screen, recognizes the text on the device, and shows the translation in a panel over the current app. It is a fork of [FireMaples/EverTranslator](https://github.com/firemaples/EverTranslator), maintained by [@marodriguezd](https://github.com/marodriguezd); [NOTICE.md](NOTICE.md) lists the changes made in this fork. Releases are published only through GitHub Releases.

**Contents**: [Download and install](#download-and-install) · [Features](#features) · [Requirements and permissions](#requirements-and-permissions) · [Gallery](#gallery) · [Building from source](#building-from-source) · [CI and releases](#ci-and-releases) · [Support](#support) · [License and attribution](#license-and-attribution)

## Download and install

Get the current version from the [latest release](https://github.com/marodriguezd/EverTranslator/releases/latest). Each release attaches two APKs:

- `EverTranslator-vX.Y.Z-dev-release.apk`: the normal build. Install this one.
- `EverTranslator-vX.Y.Z-dev-debug.apk`: debug build, useful for testing or troubleshooting.

Android asks for the "install unknown apps" permission for the browser or file manager you open the APK with.

Installing over older builds: release 3.1.28 changed the application id from the upstream `tw.firemaples.onscreenocr` to `com.marodriguezd.evertranslator` (the GitHub release builds use `com.marodriguezd.evertranslator_debug`). Android treats the new id as a different app, so the fork installs alongside an upstream build instead of updating it. Uninstall the old build once you have switched.

## Features

- Screen region capture: drag a rectangle over any app and the text inside it is recognized and translated, without switching apps. Capture uses MediaProjection; the app has no accessibility service.
- On-device OCR: ML Kit Text Recognition covers Latin, Chinese, Japanese, Korean, and Devanagari scripts. Other scripts use Tesseract, which downloads a data file per language (about 2 to 60 MB) on first use from this project's own mirror, [evertranslator-tessdata](https://github.com/marodriguezd/evertranslator-tessdata).
- Translation providers: Google ML Kit runs on the device and downloads a model per language pair. Microsoft Azure and MyMemory work online. Installed translator apps (Google Translate, Microsoft Translator, Papago, Yandex) can also be used, and an OCR-only mode shows the recognized text without translating it.
- Floating toolbar: stays over other apps, with configurable position behavior, transparency, and auto-dim in Settings.
- 16 KB page sizes: the native libraries are aligned for Android devices that use 16 KB memory pages.

No ads and no telemetry: this fork removed the AdMob and Firebase integrations of the upstream project, and OCR and ML Kit translation run on the device. When an online provider (Azure or MyMemory) is selected, the recognized text is sent to that provider's service for translation.

## Requirements and permissions

- Android 5.0 (API level 21) or higher.
- "Display over other apps" permission, for the floating toolbar.
- Screen capture (MediaProjection), requested when the toolbar starts.
- Network access, only for the online providers and for downloading translation models and Tesseract data files.

## Gallery

<div align="center">

<img src="materials/PlayStore/device-2016-12-08-204259.jpg" width="240px" alt="Screenshot 1" />
<img src="materials/PlayStore/device-2016-12-08-205120.jpg" width="240px" alt="Screenshot 2" />
<img src="materials/PlayStore/device-2016-12-08-205741.jpg" width="240px" alt="Screenshot 3" />
<img src="materials/PlayStore/screenshot_launch.png" width="240px" alt="Screenshot 4" />
<img src="materials/PlayStore/screenshot_floating_bar.png" width="240px" alt="Screenshot 5" />
<img src="materials/PlayStore/screenshot_ocr_region.png" width="240px" alt="Screenshot 6" />
<img src="materials/PlayStore/screenshot_settings.png" width="240px" alt="Screenshot 7" />

</div>

## Building from source

Prerequisites: JDK 17 and the Android SDK with platform 34. Gradle 8.3 comes through the included `./gradlew` wrapper.

1. Clone the repository:

   ```bash
   git clone https://github.com/marodriguezd/EverTranslator.git
   cd EverTranslator
   ```

2. Point the build at your SDK. Create `local.properties` in the project root (opening the project in Android Studio creates it for you):

   ```properties
   sdk.dir=/path/to/your/android-sdk
   ```

3. Build a debug APK:

   ```bash
   ./gradlew clean assembleDevDebug
   ```

   Output: `main/build/outputs/apk/dev/debug/main-dev-debug.apk`

4. Build a release APK:

   ```bash
   ./gradlew assembleDevRelease
   ```

   Output: `main/build/outputs/apk/dev/release/main-dev-release.apk`

## CI and releases

- Continuous integration (`.github/workflows/ci.yml`) runs `./gauntlet.sh` on pushes to `master` and on pull requests: format check (ktlint), Android lint with warnings as errors, the unit test suite, and the project guardrail tests.
- Releases (`.github/workflows/release.yml`) are triggered by version tags (`v*`) or manually through workflow dispatch. The workflow builds the dev debug and release APKs and attaches them to the GitHub Release. Every release starts as a pre-release; it becomes a full release only after the maintainer has tested it on a device.
- Signing: the release key comes from the repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`. If those secrets are missing, the workflow generates a one-off keystore for that run. Builds signed with different keys cannot update each other, so real releases require the configured secrets.

## Support

Bug reports and suggestions go to the [GitHub issue tracker](https://github.com/marodriguezd/EverTranslator/issues).

## License and attribution

EverTranslator is licensed under the [GNU General Public License v3.0](LICENSE).

The original project is EverTranslator by FireMaples ([firemaples/EverTranslator](https://github.com/firemaples/EverTranslator)). This fork is maintained by [@marodriguezd](https://github.com/marodriguezd). [NOTICE.md](NOTICE.md) carries the full legal notice and the statement of modifications.
