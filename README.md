# ShelfMind: Pantry & Expiry

![ShelfMind Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="shelf-mind screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="shelf-mind screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="shelf-mind screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="shelf-mind screenshot 4" /> |
<!-- SCREENSHOTS:END -->

**Offline pantry, fridge & freezer expiry tracker with barcode & date scan — zero ads, zero item caps, zero login wall.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![App Page](https://img.shields.io/badge/App%20Page-Northfield%20Software-2D6A4F?logo=googlechrome&logoColor=white)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/shelf-mind.html)
[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](LICENSE)

ShelfMind is a native Kotlin + Jetpack Compose Android app engineered around an **Organic Calm** design identity (`io.appfactory.shelfmind`). Learn more on the [ShelfMind app page](https://maansinghsidhu.github.io/northfield-software-ltd/apps/shelf-mind.html) or download signed FOSS APKs from [GitHub Releases](https://github.com/maansinghsidhu/shelf-mind/releases). It launches directly into your private local kitchen inventory so you can track Fridge, Freezer, and Pantry items in strict First-In, First-Out (FIFO) urgency order, scan barcodes offline, and rescue soon-to-expire ingredients before they spoil.

---

## Key Capabilities: Free Forever vs. Pro

ShelfMind stores **unlimited items** in the free tier and never requires an account or subscription to track your kitchen. You can compare plans anytime on the **Plans & ShelfMind Pro** screen or evaluate Pro tools at runtime via **Settings → Developer & Preview**.

| Capability | Free Tier | ShelfMind Pro |
| :--- | :--- | :--- |
| **Pantry, Fridge & Freezer Tracking** | Unlimited items & zones, completely offline | Unlimited items & zones, completely offline |
| **Offline Barcode & Personal Memory** | Scan EAN/UPC barcodes with local product memory + 144-item staple database | Included |
| **FIFO Timeline & Restock List** | Use Today, 48h, and This Week urgency sorting + grocery restock list | Included |
| **Inventory Backups** | Full portable **JSON** and **CSV** export/import | Included |
| **Dual-Target Live Vision HUD** | Single-pass offline barcode scanner | Simultaneous barcode + stamped expiry (`BEST BY`, `EXP`, `MHD`, `BB`) live camera HUD with AR highlights |
| **Photo & Batch Scanner** | Manual & single-item camera entry | Photo expiry extraction + **Batch Quick-Add** haul scanner |
| **On-Device Rescue Chef** | Standard urgency timeline | Local meal & recipe suggestions prioritized around **48h** soon-to-expire ingredients |
| **Receipt-to-Pantry Importer** | Manual / CSV entry | On-device grocery receipt parser to populate pantry items in seconds |

---

## Privacy Guarantee, Flavor Isolation & Optional Cloud Sync

ShelfMind enforces strict compile-time separation between its `foss` and `play` product flavors:

| Guarantee | `foss` Flavor (F-Droid / IzzyOnDroid / GitHub) | `play` Flavor (Google Play) |
| :--- | :--- | :--- |
| **Internet / Network Access** | Zero `INTERNET` permission; 100% offline | Optional only for user-initiated sign-in & cloud backup in Settings |
| **Analytics, Ads & Trackers** | Zero ads, zero analytics, zero telemetry | Zero ads, zero third-party ad SDKs |
| **Optional Cloud Sync & Auth** | Replaced cleanly with local JSON/CSV export | Optional 1-tap Google Sign-In or Email/Password with isolated tenant & database, plus in-app **Log Out** & two-step **Delete Account** |
| **Proprietary Binaries / GMS** | Zero Play Services, zero Firebase, zero ML Kit (`tesseract4android` + `zxing` only) | Credential Manager, Firebase Auth, Named Firestore & ML Kit Vision strictly under `src/play/` |
| **Reproducible Builds** | `dependenciesInfo` excluded; Maven Central & Google Maven only | Conditional `google-services` plugin with automatic Local Preview fallback when unprovisioned |

---

## Native Android Superpowers

- **Resizable Jetpack Glance Widget (`UseTodayWidget`)**: Displays your *Use Today* and *48h* items directly on the home screen via `UseTodayWidgetReceiver` with instant refresh.
- **Rich Interactive Notification Actions (`NotificationActionReceiver`)**: Offline WorkManager expiry alerts let you tap `Mark Consumed`, `Move to Freezer +30d`, or `Re-add to Grocery List` straight from the notification shade.
- **Static App Shortcuts (`shortcuts.xml`)**: Long-press the launcher icon for instant access to `Scan food` or `Rescue Chef`.
- **Android Share Target (`ACTION_SEND`)**: Share food photos (`image/*`) or grocery/recipe text (`text/plain`) from any app directly into ShelfMind.

---

## Build from Source

Requires **JDK 17** and **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Build 100% open-source FOSS debug APK (zero Play Services / Firebase)
./gradlew assembleFossDebug

# Run local JVM & Robolectric/Compose unit tests for FOSS and Play
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Build Google Play flavor debug APK (auto-falls back to Local Preview if google-services.json is absent)
./gradlew assemblePlayDebug
```

To run the full static analysis and test gate:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## License

ShelfMind is licensed under the [Apache License, Version 2.0](LICENSE).
