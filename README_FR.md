# EverTranslator

<div align="center">

<img src="materials/mipmap-xxhdpi/icon.png" alt="Icône d'EverTranslator" width="128" height="128" />

### OCR et traduction à l'écran pour Android

[![Dernière version](https://img.shields.io/github/v/release/marodriguezd/EverTranslator?style=for-the-badge&color=007ACC&logo=github)](https://github.com/marodriguezd/EverTranslator/releases/latest)
[![État du build](https://img.shields.io/github/actions/workflow/status/marodriguezd/EverTranslator/ci.yml?branch=master&style=for-the-badge&logo=github-actions&logoColor=white)](https://github.com/marodriguezd/EverTranslator/actions/workflows/ci.yml)
[![Licence : GPL v3](https://img.shields.io/badge/License-GPL_v3-blue.svg?style=for-the-badge)](LICENSE)
[![Plateforme](https://img.shields.io/badge/Platform-Android%205.0%2B-green.svg?style=for-the-badge&logo=android)](https://developer.android.com)

</div>

[English](README.md) · [Español](README_ES.md) · [Deutsch](README_DE.md) · **Français** · [Italiano](README_IT.md) · [简体中文](README_ZH.md)

EverTranslator traduit le texte affiché à l'écran des autres applications Android. Une barre d'outils flottante capture une zone de l'écran, reconnaît le texte sur l'appareil et affiche la traduction dans un panneau par-dessus l'application en cours. C'est un fork de [FireMaples/EverTranslator](https://github.com/firemaples/EverTranslator), maintenu par [@marodriguezd](https://github.com/marodriguezd) ; [NOTICE.md](NOTICE.md) liste les modifications apportées dans ce fork. Les versions sont publiées uniquement via GitHub Releases.

**Sommaire** : [Téléchargement et installation](#téléchargement-et-installation) · [Fonctionnalités](#fonctionnalités) · [Configuration requise et autorisations](#configuration-requise-et-autorisations) · [Galerie](#galerie) · [Compiler depuis les sources](#compiler-depuis-les-sources) · [CI et publications](#ci-et-publications) · [Assistance](#assistance) · [Licence et attribution](#licence-et-attribution)

## Téléchargement et installation

La version actuelle se trouve dans la [dernière publication](https://github.com/marodriguezd/EverTranslator/releases/latest). Chaque publication joint deux APK :

- `EverTranslator-vX.Y.Z-dev-release.apk` : le build normal. C'est celui à installer.
- `EverTranslator-vX.Y.Z-dev-debug.apk` : build de débogage, utile pour les tests ou le diagnostic.

Android demande l'autorisation « installer des applications inconnues » pour le navigateur ou le gestionnaire de fichiers avec lequel l'APK est ouvert.

Installation par-dessus d'anciens builds : la version 3.1.28 a changé l'identifiant d'application, de l'original `tw.firemaples.onscreenocr` vers `com.marodriguezd.evertranslator` (les builds GitHub utilisent `com.marodriguezd.evertranslator_debug`). Android traite le nouvel identifiant comme une autre application : le fork s'installe donc à côté d'un build d'origine au lieu de le mettre à jour. Désinstaller l'ancien build une fois le changement effectué.

## Fonctionnalités

- Capture d'une zone de l'écran : tracer un rectangle sur n'importe quelle application et le texte qu'il contient est reconnu et traduit, sans changer d'application. La capture passe par MediaProjection ; l'application n'a pas de service d'accessibilité.
- OCR sur l'appareil : ML Kit Text Recognition couvre les écritures latine, chinoise, japonaise, coréenne et devanagari. Les autres écritures utilisent Tesseract, qui télécharge au premier usage un fichier de données par langue (environ 2 à 60 Mo) depuis le miroir propre au projet, [evertranslator-tessdata](https://github.com/marodriguezd/evertranslator-tessdata).
- Fournisseurs de traduction : Google ML Kit fonctionne sur l'appareil et télécharge un modèle par paire de langues. Microsoft Azure et MyMemory fonctionnent en ligne. Les applications de traduction installées (Google Traduction, Microsoft Translator, Papago, Yandex) peuvent aussi être utilisées, et un mode OCR seul affiche le texte reconnu sans le traduire.
- Barre d'outils flottante : elle reste au-dessus des autres applications, avec comportement de position, transparence et atténuation automatique réglables dans les Paramètres.
- Pages de 16 Ko : les bibliothèques natives sont alignées pour les appareils Android qui utilisent des pages mémoire de 16 Ko.

Ni publicité ni télémétrie : ce fork a retiré les intégrations AdMob et Firebase du projet d'origine, et l'OCR comme la traduction ML Kit s'exécutent sur l'appareil. Quand un fournisseur en ligne (Azure ou MyMemory) est sélectionné, le texte reconnu est envoyé au service de ce fournisseur pour être traduit.

## Configuration requise et autorisations

- Android 5.0 (API 21) ou version ultérieure.
- Autorisation « s'afficher par-dessus d'autres applications », pour la barre d'outils flottante.
- Capture d'écran (MediaProjection), demandée au démarrage de la barre d'outils.
- Accès réseau, uniquement pour les fournisseurs en ligne et pour télécharger les modèles de traduction et les fichiers de données Tesseract.

## Galerie

<div align="center">

<img src="materials/PlayStore/device-2016-12-08-204259.jpg" width="240px" alt="Capture d'écran 1" />
<img src="materials/PlayStore/device-2016-12-08-205120.jpg" width="240px" alt="Capture d'écran 2" />
<img src="materials/PlayStore/device-2016-12-08-205741.jpg" width="240px" alt="Capture d'écran 3" />
<img src="materials/PlayStore/screenshot_launch.png" width="240px" alt="Capture d'écran 4" />
<img src="materials/PlayStore/screenshot_floating_bar.png" width="240px" alt="Capture d'écran 5" />
<img src="materials/PlayStore/screenshot_ocr_region.png" width="240px" alt="Capture d'écran 6" />
<img src="materials/PlayStore/screenshot_settings.png" width="240px" alt="Capture d'écran 7" />

</div>

## Compiler depuis les sources

Prérequis : JDK 17 et le SDK Android avec la plateforme 34. Gradle 8.3 est fourni par le wrapper `./gradlew` inclus.

1. Cloner le dépôt :

   ```bash
   git clone https://github.com/marodriguezd/EverTranslator.git
   cd EverTranslator
   ```

2. Indiquer le chemin du SDK. Créer `local.properties` à la racine du projet (l'ouverture du projet dans Android Studio le crée automatiquement) :

   ```properties
   sdk.dir=/path/to/your/android-sdk
   ```

3. Compiler un APK de débogage :

   ```bash
   ./gradlew clean assembleDevDebug
   ```

   Résultat : `main/build/outputs/apk/dev/debug/main-dev-debug.apk`

4. Compiler un APK de publication :

   ```bash
   ./gradlew assembleDevRelease
   ```

   Résultat : `main/build/outputs/apk/dev/release/main-dev-release.apk`

## CI et publications

- L'intégration continue (`.github/workflows/ci.yml`) exécute `./gauntlet.sh` sur les pushes vers `master` et sur les pull requests : contrôle de format (ktlint), lint Android avec les avertissements traités comme des erreurs, la suite de tests unitaires et les tests garde-fous du projet.
- Les publications (`.github/workflows/release.yml`) sont déclenchées par les étiquettes de version (`v*`) ou manuellement par workflow dispatch. Le workflow compile les APK dev de débogage et de publication et les joint à la GitHub Release. Chaque publication commence comme pré-version ; elle ne devient une version complète qu'après que le mainteneur l'a testée sur un appareil.
- Signature : la clé de publication vient des secrets du dépôt `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` et `KEY_PASSWORD`. Si ces secrets manquent, le workflow génère un keystore à usage unique pour cette exécution. Des builds signés avec des clés différentes ne peuvent pas se mettre à jour entre eux, donc les vraies publications exigent les secrets configurés.

## Assistance

Les rapports de bugs et les suggestions vont dans le [suivi des problèmes GitHub](https://github.com/marodriguezd/EverTranslator/issues).

## Licence et attribution

EverTranslator est distribué sous la [licence publique générale GNU v3.0](LICENSE).

Le projet d'origine est EverTranslator, de FireMaples ([firemaples/EverTranslator](https://github.com/firemaples/EverTranslator)). Ce fork est maintenu par [@marodriguezd](https://github.com/marodriguezd). [NOTICE.md](NOTICE.md) contient l'avis légal complet et la déclaration des modifications.
