# ShelfMind: Vorrat & Ablauf

**Offline-Vorrats-, Kühlschrank- & Gefrierfach-Tracker mit Barcode- & Datumsscan — ohne Werbung, ohne Artikellimit, ohne Anmeldezwang.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

ShelfMind ist eine native Android-App in Kotlin + Jetpack Compose mit der Designsprache **Organic Calm** (`io.appfactory.shelfmind`). Sie startet direkt in deinem lokalen Kücheninventar, sortiert Kühlschrank, Gefrierfach und Speisekammer nach First-In, First-Out (FIFO), scannt Barcodes offline und rettet bald ablaufende Zutaten vor dem Verderben.

---

## Kernfunktionen: Für immer kostenlos vs. Pro

ShelfMind speichert **unbegrenzte Artikel** in der kostenlosen Stufe und verlangt nie ein Konto oder Abo. Vergleiche Tarife unter **Tarife & ShelfMind Pro** oder teste Pro-Werkzeuge jederzeit über **Einstellungen → Entwickler & Vorschau**.

| Funktion | Kostenlos | ShelfMind Pro |
| :--- | :--- | :--- |
| **Speisekammer, Kühlschrank & Gefrierfach** | Unbegrenzte Artikel & Zonen, komplett offline | Unbegrenzte Artikel & Zonen, komplett offline |
| **Offline-Barcode & lokales Gedächtnis** | EAN/UPC mit lokalem Speicher + 144 Grundnahrungsmittel | Enthalten |
| **FIFO-Zeitachse & Einkaufsliste** | Heute, 48 Std. & Diese Woche + Nachfüll-Liste | Enthalten |
| **Inventar-Backups** | Portabler **JSON**- und **CSV**-Export/-Import | Enthalten |
| **Dual-Target Live-Vision-HUD** | Offline-Einzelscan für Barcodes | Gleichzeitiger Barcode- & Datumsscan (`BEST BY`, `EXP`, `MHD`, `BB`) mit Live-AR |
| **Foto- & Stapel-Scanner** | Manuell & Einzelkamera | Foto-Datumsextraktion + **Stapel-Schnellscan** |
| **Lokaler Retter-Koch** | Standard-Dringlichkeitsliste | Lokale Rezeptideen für **48 Std.**-Zutaten direkt auf dem Gerät |
| **Kassenbon-Importer** | Manuell / CSV | Lokaler Kassenbon-Parser zum schnellen Auffüllen des Vorrats |

---

## Datenschutzgarantie, Flavor-Trennung & optionales Cloud-Sync

ShelfMind erzwingt strikte Kompilierungs-Trennung zwischen `foss` und `play`:

| Garantie | `foss`-Flavor (F-Droid / IzzyOnDroid / GitHub) | `play`-Flavor (Google Play) |
| :--- | :--- | :--- |
| **Internet- / Netzwerkzugriff** | Keine `INTERNET`-Berechtigung; 100% offline | Optional nur für nutzerinitiierte Anmeldung & Cloud-Backup |
| **Analysen, Werbung & Tracker** | Keine Werbung, keine Analyse, keine Telemetrie | Keine Werbung, keine Werbe-SDKs von Drittanbietern |
| **Optionale Cloud & Konto** | Sauber durch lokalen JSON/CSV-Export ersetzt | Optionaler Google- oder E-Mail-Login mit **Abmelden** & zweistufigem **Konto löschen** |
| **Proprietäre Binärdateien / GMS** | Kein Play Services, Firebase oder ML Kit (`tesseract4android` + `zxing`) | Credential Manager, Firebase Auth, Firestore & ML Kit Vision strikt unter `src/play/` |
| **Reproduzierbare Builds** | `dependenciesInfo` ausgeschlossen; nur Maven Central & Google Maven | Bedingtes `google-services`-Plugin mit automatischer Lokaler Vorschau |

---

## Native Android-Funktionen

- **Größenveränderbares Glance-Widget (`UseTodayWidget`)**: Zeigt *Heute verbrauchen* und *48 Std.* direkt auf dem Startbildschirm via `UseTodayWidgetReceiver`.
- **Interaktive Benachrichtigungsaktionen (`NotificationActionReceiver`)**: Offline-WorkManager-Hinweise bieten `Verbraucht`, `Einfrieren (+30T)` und `Auf die Einkaufsliste`.
- **Statische App-Shortcuts (`shortcuts.xml`)**: Langes Drücken öffnet `Lebensmittel scannen` oder `Retter-Koch`.
- **Android-Teilen-Ziel (`ACTION_SEND`)**: Teile Lebensmittelfotos (`image/*`) oder Texte (`text/plain`) direkt mit ShelfMind.

---

## Aus dem Quellcode bauen

Benötigt **JDK 17** und **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# 100% Open-Source FOSS Debug-APK bauen (ohne Play Services / Firebase)
./gradlew assembleFossDebug

# JVM- & Robolectric/Compose-Tests für FOSS und Play ausführen
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Google Play Debug-APK bauen (fällt ohne google-services.json auf Lokale Vorschau zurück)
./gradlew assemblePlayDebug
```

Komplette statische Analyse und Tests ausführen:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Lizenz

ShelfMind steht unter der [Apache License, Version 2.0](../../LICENSE).
