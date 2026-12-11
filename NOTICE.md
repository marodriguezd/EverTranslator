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

All original copyrights remain with their respective copyright holders.
