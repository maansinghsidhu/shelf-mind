# ShelfMind — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.shelfmind` (Google Play) · `io.appfactory.shelfmind` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. Local-First Pantry Data
Your pantry items, expiry dates, restock list, learned barcodes, and preferences are stored locally on your device. Camera frames, barcode scans, and expiry OCR run **100% on your device** and are never uploaded to third-party servers.

## 2. Zero Ads & Zero Trackers
ShelfMind contains **zero advertising SDKs**, **zero cross-app tracking**, and **zero data brokers**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission**. Saved items, restock lists, and JSON/CSV backups remain exclusively in local device storage.

## 4. Optional Cloud Sync (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email in the Google Play build, your account authenticates through ShelfMind's isolated Identity Platform tenant (`shelf-mind-vovp2`) and backs up snapshots (protected in transit via TLS and encrypted at rest by Google Cloud Firestore) strictly to ShelfMind's dedicated Firestore database (`shelf-mind`). Only your signed-in account can read or write your records. ShelfMind contains **zero advertising SDKs**, **zero analytics**, and strips Advertising ID (`AD_ID`) and AdServices permissions. You can log out with one tap or permanently delete your cloud account and synced backups anytime from **Settings** or via our [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#shelf-mind). See also the unified [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#shelf-mind).

## 5. Data Portability & Permanent Account Deletion
You have full control over your data at all times:
- Export or import your entire inventory anytime as **JSON** or **CSV** directly from **Settings**.
- Clear temporary cache files without touching your pantry records.
- Log out or permanently delete your cloud backups and authentication account anytime from **Settings → Account & Cloud Backup → Delete account**.

## 6. Kitchen Guidance & Food Safety Disclaimer
ShelfMind provides shelf-life estimates, FIFO urgency sorting, OCR date extraction, and on-device meal suggestions as organizational aids only. Always inspect food visually and by smell, and follow official food safety guidelines before consuming perishable items.
