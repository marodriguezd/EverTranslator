# EverTranslator

<div align="center">

<img src="materials/mipmap-xxhdpi/icon.png" alt="EverTranslator-Symbol" width="128" height="128" />

### OCR und Übersetzung auf dem Bildschirm für Android

[![Neueste Version](https://img.shields.io/github/v/release/marodriguezd/EverTranslator?style=for-the-badge&color=007ACC&logo=github)](https://github.com/marodriguezd/EverTranslator/releases/latest)
[![Build-Status](https://img.shields.io/github/actions/workflow/status/marodriguezd/EverTranslator/ci.yml?branch=master&style=for-the-badge&logo=github-actions&logoColor=white)](https://github.com/marodriguezd/EverTranslator/actions/workflows/ci.yml)
[![Lizenz: GPL v3](https://img.shields.io/badge/License-GPL_v3-blue.svg?style=for-the-badge)](LICENSE)
[![Plattform](https://img.shields.io/badge/Platform-Android%205.0%2B-green.svg?style=for-the-badge&logo=android)](https://developer.android.com)

</div>

[English](README.md) · [Español](README_ES.md) · **Deutsch** · [Français](README_FR.md) · [Italiano](README_IT.md) · [简体中文](README_ZH.md)

EverTranslator übersetzt Text, der auf dem Bildschirm anderer Android-Apps zu sehen ist. Eine schwebende Symbolleiste erfasst einen Bereich des Bildschirms, erkennt den Text auf dem Gerät und zeigt die Übersetzung in einem Panel über der aktuellen App an. Das Projekt ist ein Fork von [FireMaples/EverTranslator](https://github.com/firemaples/EverTranslator) und wird von [@marodriguezd](https://github.com/marodriguezd) gepflegt; [NOTICE.md](NOTICE.md) listet die Änderungen dieses Forks auf. Veröffentlichungen erfolgen ausschließlich über GitHub Releases.

**Inhalt**: [Herunterladen und Installieren](#herunterladen-und-installieren) · [Funktionen](#funktionen) · [Anforderungen und Berechtigungen](#anforderungen-und-berechtigungen) · [Galerie](#galerie) · [Aus dem Quellcode bauen](#aus-dem-quellcode-bauen) · [CI und Releases](#ci-und-releases) · [Support](#support) · [Lizenz und Namensnennung](#lizenz-und-namensnennung)

## Herunterladen und Installieren

Die aktuelle Version gibt es bei der [neuesten Release](https://github.com/marodriguezd/EverTranslator/releases/latest). Jede Release enthält zwei APKs:

- `EverTranslator-vX.Y.Z-dev-release.apk`: der normale Build. Diesen installieren.
- `EverTranslator-vX.Y.Z-dev-debug.apk`: Debug-Build, nützlich zum Testen oder zur Fehlersuche.

Android verlangt die Berechtigung „Unbekannte Apps installieren“ für den Browser oder Dateimanager, mit dem die APK geöffnet wird.

Installation über älteren Builds: Version 3.1.28 änderte die Anwendungs-ID vom ursprünglichen `tw.firemaples.onscreenocr` zu `com.marodriguezd.evertranslator` (die GitHub-Builds verwenden `com.marodriguezd.evertranslator_debug`). Android behandelt die neue ID als andere App, daher installiert sich der Fork neben einem Upstream-Build, statt ihn zu aktualisieren. Den alten Build nach dem Wechsel deinstallieren.

## Funktionen

- Bildschirmbereich erfassen: Ein Rechteck über einer beliebigen App aufziehen, und der darin enthaltene Text wird erkannt und übersetzt, ohne die App zu wechseln. Die Erfassung läuft über MediaProjection; die App hat keinen Bedienungshilfedienst.
- OCR auf dem Gerät: ML Kit Text Recognition deckt die lateinische, chinesische, japanische, koreanische und Devanagari-Schrift ab. Für andere Schriften kommt Tesseract zum Einsatz, das beim ersten Gebrauch eine Datendatei pro Sprache (etwa 2 bis 60 MB) aus dem eigenen Spiegel des Projekts lädt, [evertranslator-tessdata](https://github.com/marodriguezd/evertranslator-tessdata).
- Übersetzungsanbieter: Google ML Kit läuft auf dem Gerät und lädt ein Modell pro Sprachpaar. Microsoft Azure und MyMemory arbeiten online. Installierte Übersetzer-Apps (Google Übersetzer, Microsoft Translator, Papago, Yandex) lassen sich ebenfalls verwenden, und ein reiner OCR-Modus zeigt den erkannten Text ohne Übersetzung an.
- Schwebende Symbolleiste: bleibt über anderen Apps, mit einstellbarem Positionsverhalten, Transparenz und automatischem Abdunkeln in den Einstellungen.
- 16-KB-Seiten: Die nativen Bibliotheken sind für Android-Geräte mit 16 KB großen Speicherseiten ausgerichtet.

Keine Werbung und keine Telemetrie: Dieser Fork hat die AdMob- und Firebase-Integrationen des ursprünglichen Projekts entfernt, und OCR sowie die ML-Kit-Übersetzung laufen auf dem Gerät. Bei Auswahl eines Online-Anbieters (Azure oder MyMemory) wird der erkannte Text zur Übersetzung an den Dienst dieses Anbieters gesendet.

## Anforderungen und Berechtigungen

- Android 5.0 (API-Level 21) oder höher.
- Berechtigung „Über anderen Apps einblenden“, für die schwebende Symbolleiste.
- Bildschirmaufnahme (MediaProjection), wird beim Start der Symbolleiste angefordert.
- Netzwerkzugriff, nur für die Online-Anbieter und zum Herunterladen der Übersetzungsmodelle und Tesseract-Datendateien.

## Galerie

<div align="center">

<img src="materials/PlayStore/device-2016-12-08-204259.jpg" width="240px" alt="Screenshot 1" />
<img src="materials/PlayStore/device-2016-12-08-205120.jpg" width="240px" alt="Screenshot 2" />
<img src="materials/PlayStore/device-2016-12-08-205741.jpg" width="240px" alt="Screenshot 3" />
<img src="materials/PlayStore/screenshot_launch.png" width="240px" alt="Screenshot 4" />
<img src="materials/PlayStore/screenshot_floating_bar.png" width="240px" alt="Screenshot 5" />
<img src="materials/PlayStore/screenshot_ocr_region.png" width="240px" alt="Screenshot 6" />
<img src="materials/PlayStore/screenshot_settings.png" width="240px" alt="Screenshot 7" />

</div>

## Aus dem Quellcode bauen

Voraussetzungen: JDK 17 und das Android SDK mit Plattform 34. Gradle 8.3 kommt über den mitgelieferten `./gradlew`-Wrapper.

1. Repository klonen:

   ```bash
   git clone https://github.com/marodriguezd/EverTranslator.git
   cd EverTranslator
   ```

2. Den Pfad zum SDK angeben. Dazu `local.properties` im Projektstamm erstellen (beim Öffnen des Projekts in Android Studio entsteht die Datei von selbst):

   ```properties
   sdk.dir=/path/to/your/android-sdk
   ```

3. Debug-APK bauen:

   ```bash
   ./gradlew clean assembleDevDebug
   ```

   Ergebnis: `main/build/outputs/apk/dev/debug/main-dev-debug.apk`

4. Release-APK bauen:

   ```bash
   ./gradlew assembleDevRelease
   ```

   Ergebnis: `main/build/outputs/apk/dev/release/main-dev-release.apk`

## CI und Releases

- Die Continuous Integration (`.github/workflows/ci.yml`) führt `./gauntlet.sh` bei Pushes auf `master` und bei Pull Requests aus: Formatprüfung (ktlint), Android-Lint mit Warnungen als Fehler, die Unit-Test-Suite und die Guardrail-Tests des Projekts.
- Releases (`.github/workflows/release.yml`) werden durch Versions-Tags (`v*`) oder manuell per Workflow Dispatch ausgelöst. Der Workflow baut die Dev-APKs (Debug und Release) und hängt sie an die GitHub Release an. Jede Release beginnt als Pre-Release; sie wird erst dann eine volle Release, wenn der Maintainer sie auf einem Gerät getestet hat.
- Signierung: Der Release-Schlüssel stammt aus den Repository-Secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` und `KEY_PASSWORD`. Fehlen diese Secrets, erzeugt der Workflow einen einmaligen Keystore nur für diesen Lauf. Builds mit unterschiedlichen Schlüsseln können einander nicht aktualisieren, daher brauchen echte Releases die konfigurierten Secrets.

## Support

Fehlerberichte und Vorschläge gehören in den [GitHub-Issue-Tracker](https://github.com/marodriguezd/EverTranslator/issues).

## Lizenz und Namensnennung

EverTranslator steht unter der [GNU General Public License v3.0](LICENSE).

Das ursprüngliche Projekt ist EverTranslator von FireMaples ([firemaples/EverTranslator](https://github.com/firemaples/EverTranslator)). Dieser Fork wird von [@marodriguezd](https://github.com/marodriguezd) gepflegt. [NOTICE.md](NOTICE.md) enthält den vollständigen rechtlichen Hinweis und die Liste der Änderungen.
