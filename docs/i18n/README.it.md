# ShelfMind: Dispensa & Date

**Tracker offline di dispensa, frigo e freezer con scansione codici e date — zero pubblicità, zero limiti, nessun obbligo di accesso.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

ShelfMind è un'app Android nativa in Kotlin + Jetpack Compose progettata attorno all'identità visiva **Organic Calm** (`io.appfactory.shelfmind`). Si apre direttamente sul tuo inventario locale privato per gestire Frigo, Freezer e Dispensa in ordine di urgenza FIFO, scansionare codici a barre offline e salvare gli ingredienti prima che scadano.

---

## Funzionalità principali: Gratis per sempre vs Pro

ShelfMind archivia **articoli illimitati** nel piano gratuito e non richiede mai account o abbonamenti. Confronta i piani in **Piani & ShelfMind Pro** o prova gli strumenti Pro da **Impostazioni → Sviluppatore e anteprima**.

| Funzionalità | Piano Gratuito | ShelfMind Pro |
| :--- | :--- | :--- |
| **Gestione Dispensa, Frigo e Freezer** | Articoli e zone illimitati, 100% offline | Articoli e zone illimitati, 100% offline |
| **Codici a barre offline e memoria locale** | Scansiona EAN/UPC con memoria locale + 144 alimenti base | Incluso |
| **Timeline FIFO e lista spesa** | Priorità Usa oggi, 48h e Questa settimana + lista spesa | Incluso |
| **Backup inventario** | Export/import portatile in **JSON** e **CSV** | Incluso |
| **HUD visione live a doppio target** | Scanner offline codici a passaggio singolo | Scansione simultanea codice + scadenza (`BEST BY`, `EXP`, `MHD`, `BB`) con AR |
| **Scanner foto e inserimento a lotti** | Inserimento manuale e fotocamera singola | Estrazione data da foto + **Aggiunta rapida a lotti** |
| **Chef Salva-Spesa sul dispositivo** | Timeline d'urgenza standard | Idee pasto locali basate sugli ingredienti in scadenza entro **48h** |
| **Importatore scontrini** | Inserimento manuale / CSV | Parser locale di scontrini per popolare la dispensa in pochi secondi |

---

## Garanzia di privacy, isolamento flavor e cloud opzionale

ShelfMind impone una separazione rigorosa in compilazione tra `foss` e `play`:

| Garanzia | Flavor `foss` (F-Droid / IzzyOnDroid / GitHub) | Flavor `play` (Google Play) |
| :--- | :--- | :--- |
| **Accesso Internet / Rete** | Zero permesso `INTERNET`; 100% offline | Opzionale solo per accesso e backup cloud avviati in Impostazioni |
| **Analisi, pubblicità e tracciamento** | Zero pubblicità, zero analisi, zero telemetria | Zero pubblicità, zero SDK pubblicitari di terze parti |
| **Cloud & account opzionali** | Sostituito dall'export locale JSON/CSV | Accesso opzionale Google o Email con **Disconnetti** ed **Elimina account** |
| **Binari proprietari / GMS** | Zero Play Services, Firebase o ML Kit (solo `tesseract4android` + `zxing`) | Credential Manager, Firebase Auth, Firestore e ML Kit Vision isolati in `src/play/` |
| **Build riproducibili** | `dependenciesInfo` escluso; solo Maven Central e Google Maven | Plugin `google-services` condizionale con fallback automatico ad Anteprima Locale |

---

## Funzionalità native Android

- **Widget Glance ridimensionabile (`UseTodayWidget`)**: Mostra *Usa oggi* e *48h* nella schermata Home tramite `UseTodayWidgetReceiver`.
- **Azioni interattive nelle notifiche (`NotificationActionReceiver`)**: Gli avvisi offline WorkManager offrono `Segna consumato`, `Sposta in freezer (+30g)` o `Aggiungi alla lista spesa`.
- **Scorciatoie app (`shortcuts.xml`)**: Tieni premuta l'icona per aprire `Scansiona cibo` o `Chef Salva-Spesa`.
- **Destinazione condivisione Android (`ACTION_SEND`)**: Condividi foto (`image/*`) o testo (`text/plain`) direttamente in ShelfMind.

---

## Compilazione dal codice sorgente

Richiede **JDK 17** e **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compila APK debug FOSS 100% open-source (zero Play Services / Firebase)
./gradlew assembleFossDebug

# Esegui test unitari JVM e Robolectric/Compose (FOSS e Play)
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Compila APK debug Google Play (Anteprima Locale se manca google-services.json)
./gradlew assemblePlayDebug
```

Per eseguire l'intera suite di analisi statica e test:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Licenza

ShelfMind è distribuito sotto [Apache License, Version 2.0](../../LICENSE).
