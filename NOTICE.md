# Notice & Copyright Information

## EverTranslator (Independent Fork)

This repository is an independent open-source fork of **EverTranslator**, modified and maintained by **[@marodriguezd](https://github.com/marodriguezd)**.

---

### 📜 License
This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)**.  
A complete copy of the license is available in the [LICENSE](LICENSE) file.

---

### 👤 Original Work & Copyright
- **Original Project**: EverTranslator
- **Original Author / Creator**: FireMaples ([firemaples/EverTranslator](https://github.com/firemaples/EverTranslator))
- **Original Repository**: https://github.com/firemaples/EverTranslator
- **Fork Maintainer**: [@marodriguezd](https://github.com/marodriguezd)
- **Fork Repository**: https://github.com/marodriguezd/EverTranslator

---

### 📝 Statement of Modifications
In accordance with **Section 5(a) of the GNU General Public License v3.0**, this repository contains modified work based on the original EverTranslator project. Key modifications made by @marodriguezd include:

1. **Independent Release Pipeline**: Transitioned from legacy Google Play Store distribution to an automated, self-contained GitHub Actions CI/CD release workflow (`.github/workflows/release.yml`).
2. **Modernization & Refactoring**: Upgraded build toolchains to modern Android SDK standards (API Level 34 / compileSdk 34), Gradle 8+, and JDK 17.
3. **UI & Performance Enhancements**: Introduced Material Design 3 dynamic themes, optimized screen capture grid sampling (`ScreenExtractor.kt`), and improved bitmap cache recycling.
4. **Maintenance & Bug Fixes**: Continuous refactoring, bug fixes, and active maintenance driven by standalone commits.
5. **Identity & Privacy Sanitation (3.1.28)**: Renamed the application id, namespace and Kotlin packages from `tw.firemaples.onscreenocr` to `com.marodriguezd.evertranslator`; removed the AdMob advertising integration and all Firebase services (Analytics, Crashlytics, Performance, Remote Config) so the app ships with no ads and no telemetry — events and traces are logged locally only, and configuration is bundled in the APK; releases are now always published as pre-releases until manually promoted by the maintainer.
6. **Audit Round & 16 KB Support (3.1.29)**: Full-codebase audit fixes — concurrency hardening in capture and state management, recognizer lifecycle/leak fixes, provider error bodies now read (Azure out-of-quota detection), OCR traineddata downloaded from the maintainer's own mirror repository, a single registry for external translator apps, removal of the upstream signature check, and a purge of 273 unused resources. Native libraries are now aligned for 16 KB memory page sizes (ML Kit 16.0.1/17.0.3/17.0.6, Tesseract 5.5.1 via tesseract4android 4.9.0, android-gif-drawable 1.2.32), and releases from this version on are signed with the maintainer's persistent release key so updates install over previous versions.
7. **Verdigrís Theme (3.1.30)**: The Material 3 color tokens in both the light and dark schemes were regenerated from Verdigrís, the maintainer's fleet-wide house theme sampled from Project Mountain's rendered interface (dark primary #A5D48B, secondary #85D7AE, tertiary #FFB86A, surface #11131A), replacing the factory violet baseline. The borderless button text color now follows the theme primary instead of a hardcoded value.
8. **Verdigrís Rendered (3.1.31)**: Removed the Material You dynamic-colors application (`DynamicColors.applyToActivitiesIfAvailable`) inherited from upstream. On Android 12 and newer it silently replaced the app's own color tokens with the system wallpaper palette, so the Verdigrís scheme introduced in 3.1.30 never actually rendered; the app now always uses its own theme colors.
9. **Verdigrís Container Roles (3.1.32)**: Mapped the remaining Material 3 roles to the Verdigrís tokens — the surface container family (lowest/low/container/high/highest), surface dim and bright, outline variant, and the inverse roles — in both color schemes. The themes previously covered only the classic roles, so components using the container roles (app bars, menus, dialogs, sheets) still rendered the Material library's factory violet-grey; device verification of 3.1.31 caught the app bar at the baseline #211F26 while the rest of the screen already matched Verdigrís exactly.
10. **ML Kit Cold-Install Check (3.1.33)**: On a fresh install, ML Kit's bulk enumeration of its downloaded translation models fails inside the library (translate 17.0.3) before any model exists, so the resource check could only report an error and the default translation provider never started. The check now falls back to asking ML Kit about each needed language individually when the bulk enumeration fails; genuine errors still surface exactly as before, and behavior with models already on the device is unchanged.

11. **Receiver Flag & ML Kit Model Route (3.1.34)**: Two defects left by the Android 14+ platform rules and by ML Kit's model store are fixed. The floating service died silently at the first translation attempt because the result panel registered its close-system-dialogs receiver without the exported flag the platform now requires; the receiver is now registered as not exported, the same correction applied to the S Pen receiver in the previous cycle. And the translation-model check no longer queries ML Kit's RemoteModelManager — on a fresh install its queries fail inside the library before any model exists, which kept the default provider from ever starting; the check now ensures the selected pair's model through the Translator client itself (downloadModelIfNeeded), showing the download progress dialog only when a download is actually in flight and surfacing any failure explicitly.

12. **ML Kit Kept Intact in Release Builds (3.1.35)**: The current Android build toolchain shrinks and obfuscates the ML Kit libraries' internal classes despite their bundled consumer rules, which left the library's model machinery broken in release builds only: enumerating the downloaded models failed inside the library, the Translator client's own model download crashed the process with an internal null-pointer exception, and text recognition failed the same way, all on a fresh install, while the unminified build worked throughout. The release build now keeps the ML Kit packages (`com.google.mlkit.**` and the `com.google.android.gms.internal.mlkit_*` internals) intact; the application's own code remains shrunk and obfuscated as before. Verified on device from a cold install: the model download, the capture, the recognition and the translation all complete.

All original copyrights remain with their respective copyright holders.
