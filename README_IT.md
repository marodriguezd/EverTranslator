# EverTranslator

<div align="center">

<img src="materials/mipmap-xxhdpi/icon.png" alt="Icona di EverTranslator" width="128" height="128" />

### OCR e traduzione su schermo per Android

[![Ultima versione](https://img.shields.io/github/v/release/marodriguezd/EverTranslator?style=for-the-badge&color=007ACC&logo=github)](https://github.com/marodriguezd/EverTranslator/releases/latest)
[![Stato della build](https://img.shields.io/github/actions/workflow/status/marodriguezd/EverTranslator/ci.yml?branch=master&style=for-the-badge&logo=github-actions&logoColor=white)](https://github.com/marodriguezd/EverTranslator/actions/workflows/ci.yml)
[![Licenza: GPL v3](https://img.shields.io/badge/License-GPL_v3-blue.svg?style=for-the-badge)](LICENSE)
[![Piattaforma](https://img.shields.io/badge/Platform-Android%205.0%2B-green.svg?style=for-the-badge&logo=android)](https://developer.android.com)

</div>

[English](README.md) · [Español](README_ES.md) · [Deutsch](README_DE.md) · [Français](README_FR.md) · **Italiano** · [简体中文](README_ZH.md)

EverTranslator traduce il testo mostrato sullo schermo delle altre applicazioni Android. Una barra degli strumenti mobile cattura una zona dello schermo, riconosce il testo sul dispositivo e mostra la traduzione in un pannello sopra l'applicazione corrente. È un fork di [FireMaples/EverTranslator](https://github.com/firemaples/EverTranslator), mantenuto da [@marodriguezd](https://github.com/marodriguezd); [NOTICE.md](NOTICE.md) elenca le modifiche di questo fork. Le versioni sono pubblicate esclusivamente tramite GitHub Releases.

**Contenuto**: [Download e installazione](#download-e-installazione) · [Funzionalità](#funzionalità) · [Requisiti e autorizzazioni](#requisiti-e-autorizzazioni) · [Galleria](#galleria) · [Compilare dai sorgenti](#compilare-dai-sorgenti) · [CI e release](#ci-e-release) · [Supporto](#supporto) · [Licenza e attribuzione](#licenza-e-attribuzione)

## Download e installazione

La versione corrente si trova nell'[ultima release](https://github.com/marodriguezd/EverTranslator/releases/latest). Ogni release allega due APK:

- `EverTranslator-vX.Y.Z-dev-release.apk`: la build normale. Installa questa.
- `EverTranslator-vX.Y.Z-dev-debug.apk`: build di debug, utile per test o diagnosi.

Android chiede l'autorizzazione «installa app sconosciute» per il browser o il file manager con cui viene aperto l'APK.

Installazione sopra build precedenti: la versione 3.1.28 ha cambiato l'ID applicazione dall'originale `tw.firemaples.onscreenocr` a `com.marodriguezd.evertranslator` (le build GitHub usano `com.marodriguezd.evertranslator_debug`). Android tratta il nuovo ID come un'applicazione diversa, quindi il fork si installa accanto alla build originale invece di aggiornarla. Disinstalla la vecchia build dopo il passaggio.

## Funzionalità

- Cattura di una zona dello schermo: disegna un rettangolo sopra qualsiasi applicazione e il testo contenuto viene riconosciuto e tradotto, senza cambiare applicazione. La cattura usa MediaProjection; l'applicazione non ha un servizio di accessibilità.
- OCR sul dispositivo: ML Kit Text Recognition copre le scritture latina, cinese, giapponese, coreana e devanagari. Le altre scritture usano Tesseract, che al primo uso scarica un file di dati per lingua (circa 2–60 MB) dal mirror proprio del progetto, [evertranslator-tessdata](https://github.com/marodriguezd/evertranslator-tessdata).
- Fornitori di traduzione: Google ML Kit funziona sul dispositivo e scarica un modello per coppia di lingue. Microsoft Azure e MyMemory funzionano online. Si possono usare anche le applicazioni di traduzione installate (Google Traduttore, Microsoft Translator, Papago, Yandex), e una modalità solo OCR mostra il testo riconosciuto senza tradurlo.
- Barra degli strumenti mobile: resta sopra le altre applicazioni, con comportamento di posizione, trasparenza e oscuramento automatico configurabili nelle Impostazioni.
- Pagine da 16 KB: le librerie native sono allineate per i dispositivi Android che usano pagine di memoria da 16 KB.

Nessuna pubblicità e nessuna telemetria: questo fork ha rimosso le integrazioni AdMob e Firebase del progetto originale, e l'OCR e la traduzione ML Kit vengono eseguiti sul dispositivo. Quando si seleziona un fornitore online (Azure o MyMemory), il testo riconosciuto viene inviato al servizio di quel fornitore per la traduzione.

## Requisiti e autorizzazioni

- Android 5.0 (API 21) o superiore.
- Autorizzazione «mostra sopra altre app», per la barra degli strumenti mobile.
- Cattura dello schermo (MediaProjection), richiesta all'avvio della barra.
- Accesso alla rete, solo per i fornitori online e per scaricare i modelli di traduzione e i file di dati di Tesseract.

## Galleria

<div align="center">

<img src="materials/PlayStore/device-2016-12-08-204259.jpg" width="240px" alt="Schermata 1" />
<img src="materials/PlayStore/device-2016-12-08-205120.jpg" width="240px" alt="Schermata 2" />
<img src="materials/PlayStore/device-2016-12-08-205741.jpg" width="240px" alt="Schermata 3" />
<img src="materials/PlayStore/screenshot_launch.png" width="240px" alt="Schermata 4" />
<img src="materials/PlayStore/screenshot_floating_bar.png" width="240px" alt="Schermata 5" />
<img src="materials/PlayStore/screenshot_ocr_region.png" width="240px" alt="Schermata 6" />
<img src="materials/PlayStore/screenshot_settings.png" width="240px" alt="Schermata 7" />

</div>

## Compilare dai sorgenti

Prerequisiti: JDK 17 e l'SDK Android con la piattaforma 34. Gradle 8.3 arriva tramite il wrapper `./gradlew` incluso.

1. Clona il repository:

   ```bash
   git clone https://github.com/marodriguezd/EverTranslator.git
   cd EverTranslator
   ```

2. Indica il percorso del tuo SDK. Crea `local.properties` nella radice del progetto (aprendo il progetto in Android Studio viene creato automaticamente):

   ```properties
   sdk.dir=/path/to/your/android-sdk
   ```

3. Compila un APK di debug:

   ```bash
   ./gradlew clean assembleDevDebug
   ```

   Risultato: `main/build/outputs/apk/dev/debug/main-dev-debug.apk`

4. Compila un APK di release:

   ```bash
   ./gradlew assembleDevRelease
   ```

   Risultato: `main/build/outputs/apk/dev/release/main-dev-release.apk`

## CI e release

- L'integrazione continua (`.github/workflows/ci.yml`) esegue `./gauntlet.sh` sui push verso `master` e sulle pull request: controllo del formato (ktlint), lint Android con gli avvisi trattati come errori, la suite di test unitari e i test guardrail del progetto.
- Le release (`.github/workflows/release.yml`) si attivano con i tag di versione (`v*`) o manualmente tramite workflow dispatch. Il workflow compila gli APK dev di debug e di release e li allega alla GitHub Release. Ogni release inizia come pre-release; diventa una release completa solo dopo che il manutentore l'ha provata su un dispositivo.
- Firma: la chiave di release proviene dai segreti del repository `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD`. Se mancano questi segreti, il workflow genera un keystore monouso per quella esecuzione. Le build firmate con chiavi diverse non possono aggiornarsi a vicenda, quindi le release vere richiedono i segreti configurati.

## Supporto

Segnalazioni di bug e suggerimenti vanno nel [tracker delle issue di GitHub](https://github.com/marodriguezd/EverTranslator/issues).

## Licenza e attribuzione

EverTranslator è distribuito con la [Licenza Pubblica Generica GNU v3.0](LICENSE).

Il progetto originale è EverTranslator di FireMaples ([firemaples/EverTranslator](https://github.com/firemaples/EverTranslator)). Questo fork è mantenuto da [@marodriguezd](https://github.com/marodriguezd). [NOTICE.md](NOTICE.md) contiene l'avviso legale completo e la dichiarazione delle modifiche.
