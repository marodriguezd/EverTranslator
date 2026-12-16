# EverTranslator

<div align="center">

<img src="materials/mipmap-xxhdpi/icon.png" alt="Icono de EverTranslator" width="128" height="128" />

### OCR y traducción en pantalla para Android

[![Última versión](https://img.shields.io/github/v/release/marodriguezd/EverTranslator?style=for-the-badge&color=007ACC&logo=github)](https://github.com/marodriguezd/EverTranslator/releases/latest)
[![Estado de la compilación](https://img.shields.io/github/actions/workflow/status/marodriguezd/EverTranslator/ci.yml?branch=master&style=for-the-badge&logo=github-actions&logoColor=white)](https://github.com/marodriguezd/EverTranslator/actions/workflows/ci.yml)
[![Licencia: GPL v3](https://img.shields.io/badge/License-GPL_v3-blue.svg?style=for-the-badge)](LICENSE)
[![Plataforma](https://img.shields.io/badge/Platform-Android%205.0%2B-green.svg?style=for-the-badge&logo=android)](https://developer.android.com)

</div>

[English](README.md) · **Español** · [Deutsch](README_DE.md) · [Français](README_FR.md) · [Italiano](README_IT.md) · [简体中文](README_ZH.md)

EverTranslator traduce el texto que se ve en la pantalla de otras aplicaciones de Android. Una barra de herramientas flotante captura una zona de la pantalla, reconoce el texto en el propio dispositivo y muestra la traducción en un panel sobre la aplicación actual. Es un fork de [FireMaples/EverTranslator](https://github.com/firemaples/EverTranslator), mantenido por [@marodriguezd](https://github.com/marodriguezd); [NOTICE.md](NOTICE.md) recoge los cambios de este fork. Las versiones se publican únicamente a través de GitHub Releases.

**Contenido**: [Descarga e instalación](#descarga-e-instalación) · [Características](#características) · [Requisitos y permisos](#requisitos-y-permisos) · [Galería](#galería) · [Compilar desde el código fuente](#compilar-desde-el-código-fuente) · [CI y releases](#ci-y-releases) · [Soporte](#soporte) · [Licencia y atribución](#licencia-y-atribución)

## Descarga e instalación

Descarga la versión actual desde la [última release](https://github.com/marodriguezd/EverTranslator/releases/latest). Cada release adjunta dos APK:

- `EverTranslator-vX.Y.Z-dev-release.apk`: la compilación normal. Instala esta.
- `EverTranslator-vX.Y.Z-dev-debug.apk`: compilación de depuración, útil para pruebas o para diagnosticar problemas.

Android pide el permiso de «instalar aplicaciones desconocidas» para el navegador o el gestor de archivos con el que abras el APK.

Instalación sobre compilaciones anteriores: la versión 3.1.28 cambió el identificador de aplicación del `tw.firemaples.onscreenocr` original a `com.marodriguezd.evertranslator` (las compilaciones de GitHub usan `com.marodriguezd.evertranslator_debug`). Android trata el nuevo identificador como una aplicación distinta, así que el fork se instala junto a la compilación original en lugar de actualizarla. Desinstala la compilación antigua cuando hayas hecho el cambio.

## Características

- Captura de una zona de la pantalla: dibuja un rectángulo sobre cualquier aplicación y el texto que contiene se reconoce y se traduce, sin cambiar de aplicación. La captura usa MediaProjection; la aplicación no tiene servicio de accesibilidad.
- OCR en el dispositivo: ML Kit Text Recognition cubre los alfabetos latino, chino, japonés, coreano y devanagari. El resto de alfabetos usa Tesseract, que descarga un archivo de datos por idioma (de unos 2 a 60 MB) la primera vez desde el espejo propio del proyecto, [evertranslator-tessdata](https://github.com/marodriguezd/evertranslator-tessdata).
- Proveedores de traducción: Google ML Kit funciona en el dispositivo y descarga un modelo por par de idiomas. Microsoft Azure y MyMemory funcionan en línea. También se pueden usar aplicaciones de traducción instaladas (Google Translate, Microsoft Translator, Papago, Yandex), y un modo de solo OCR muestra el texto reconocido sin traducirlo.
- Barra de herramientas flotante: permanece sobre las demás aplicaciones, con comportamiento de posición, transparencia y atenuación automática configurables en Ajustes.
- Páginas de 16 KB: las bibliotecas nativas están alineadas para los dispositivos Android que usan páginas de memoria de 16 KB.

Sin anuncios y sin telemetría: este fork eliminó las integraciones de AdMob y Firebase del proyecto original, y el OCR y la traducción de ML Kit se ejecutan en el dispositivo. Cuando se selecciona un proveedor en línea (Azure o MyMemory), el texto reconocido se envía al servicio de ese proveedor para traducirlo.

## Requisitos y permisos

- Android 5.0 (API 21) o superior.
- Permiso de «mostrar sobre otras aplicaciones», para la barra flotante.
- Captura de pantalla (MediaProjection), que se solicita al iniciar la barra.
- Acceso a la red, solo para los proveedores en línea y para descargar los modelos de traducción y los archivos de datos de Tesseract.

## Galería

<div align="center">

<img src="materials/PlayStore/device-2016-12-08-204259.jpg" width="240px" alt="Captura 1" />
<img src="materials/PlayStore/device-2016-12-08-205120.jpg" width="240px" alt="Captura 2" />
<img src="materials/PlayStore/device-2016-12-08-205741.jpg" width="240px" alt="Captura 3" />
<img src="materials/PlayStore/screenshot_launch.png" width="240px" alt="Captura 4" />
<img src="materials/PlayStore/screenshot_floating_bar.png" width="240px" alt="Captura 5" />
<img src="materials/PlayStore/screenshot_ocr_region.png" width="240px" alt="Captura 6" />
<img src="materials/PlayStore/screenshot_settings.png" width="240px" alt="Captura 7" />

</div>

## Compilar desde el código fuente

Requisitos previos: JDK 17 y el SDK de Android con la plataforma 34. Gradle 8.3 llega a través del wrapper `./gradlew` incluido.

1. Clona el repositorio:

   ```bash
   git clone https://github.com/marodriguezd/EverTranslator.git
   cd EverTranslator
   ```

2. Indica la ruta de tu SDK. Crea `local.properties` en la raíz del proyecto (al abrir el proyecto en Android Studio se crea solo):

   ```properties
   sdk.dir=/path/to/your/android-sdk
   ```

3. Compila un APK de depuración:

   ```bash
   ./gradlew clean assembleDevDebug
   ```

   Resultado: `main/build/outputs/apk/dev/debug/main-dev-debug.apk`

4. Compila un APK de release:

   ```bash
   ./gradlew assembleDevRelease
   ```

   Resultado: `main/build/outputs/apk/dev/release/main-dev-release.apk`

## CI y releases

- La integración continua (`.github/workflows/ci.yml`) ejecuta `./gauntlet.sh` en los pushes a `master` y en las pull requests: comprobación de formato (ktlint), lint de Android con los avisos como errores, la suite de tests unitarios y los tests guardarraíl del proyecto.
- Las releases (`.github/workflows/release.yml`) se activan con etiquetas de versión (`v*`) o manualmente mediante workflow dispatch. El flujo compila los APK dev de depuración y de release y los adjunta a la GitHub Release. Toda release empieza como pre-release; pasa a release completa solo después de que el mantenedor la haya probado en un dispositivo.
- Firma: la clave de release sale de los secretos del repositorio `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` y `KEY_PASSWORD`. Si faltan esos secretos, el flujo genera un almacén de claves de un solo uso para esa ejecución. Las compilaciones firmadas con claves distintas no pueden actualizarse entre sí, así que las releases de verdad requieren los secretos configurados.

## Soporte

Los informes de errores y las sugerencias van al [sistema de issues de GitHub](https://github.com/marodriguezd/EverTranslator/issues).

## Licencia y atribución

EverTranslator se distribuye bajo la [Licencia Pública General GNU v3.0](LICENSE).

El proyecto original es EverTranslator, de FireMaples ([firemaples/EverTranslator](https://github.com/firemaples/EverTranslator)). Este fork lo mantiene [@marodriguezd](https://github.com/marodriguezd). [NOTICE.md](NOTICE.md) contiene el aviso legal completo y la declaración de modificaciones.
