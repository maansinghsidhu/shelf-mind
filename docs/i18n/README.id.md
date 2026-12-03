# ShelfMind: Stok Dapur & Kedaluwarsa

**Pelacak stok dapur, kulkas, dan freezer offline dengan pemindai barcode & tanggal — bebas iklan, tanpa batas item, tanpa wajib login.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

ShelfMind adalah aplikasi Android Kotlin + Jetpack Compose asli yang dirancang dengan identitas visual **Organic Calm** (`io.appfactory.shelfmind`). Aplikasi langsung terbuka ke inventaris dapur lokal Anda untuk melacak Kulkas, Freezer, dan Dapur dalam urutan prioritas FIFO (First-In, First-Out), memindai barcode secara offline, dan menyelamatkan bahan sebelum basi.

---

## Kemampuan Utama: Gratis Selamanya vs. Pro

ShelfMind menyimpan **item tanpa batas** di tingkat gratis dan tidak pernah mewajibkan akun atau langganan. Bandingkan paket di **Paket & ShelfMind Pro** atau uji fitur Pro kapan saja di **Pengaturan → Pengembang & Pratinjau**.

| Kemampuan | Tingkat Gratis | ShelfMind Pro |
| :--- | :--- | :--- |
| **Pelacakan Dapur, Kulkas & Freezer** | Item & zona tanpa batas, sepenuhnya offline | Item & zona tanpa batas, sepenuhnya offline |
| **Barcode Offline & Memori Pribadi** | Pindai EAN/UPC dengan memori lokal + database 144 bahan pokok | Termasuk |
| **Linimasa FIFO & Daftar Belanja** | Prioritas Pakai Hari Ini, 48j, Minggu Ini + daftar belanja | Termasuk |
| **Cadangan Inventaris** | Ekspor/impor **JSON** dan **CSV** portabel | Termasuk |
| **HUD Visi Ganda Langsung** | Pemindai barcode offline sekali jalan | Pindai barcode + tanggal (`BEST BY`, `EXP`, `MHD`, `BB`) bersamaan dengan sorotan AR |
| **Pemindai Foto & Tambah Massal** | Input manual & kamera satu per satu | Ekstraksi tanggal foto + **Tambah Cepat Massal** |
| **Koki Penyelamat di Perangkat** | Linimasa prioritas standar | Ide hidangan lokal untuk bahan yang kedaluwarsa dalam **48j** |
| **Pengimpor Struk ke Dapur** | Input manual / CSV | Pengurai struk di perangkat untuk mengisi inventaris dalam hitungan detik |

---

## Jaminan Privasi, Isolasi Varian & Cloud Opsional

ShelfMind menerapkan pemisahan ketat saat kompilasi antara varian `foss` dan `play`:

| Jaminan | Varian `foss` (F-Droid / IzzyOnDroid / GitHub) | Varian `play` (Google Play) |
| :--- | :--- | :--- |
| **Akses Internet / Jaringan** | Nol izin `INTERNET`; 100% offline | Opsional hanya untuk masuk & cadangan cloud di Pengaturan |
| **Analitik, Iklan & Pelacak** | Nol iklan, nol analitik, nol telemetri | Nol iklan, nol SDK iklan pihak ketiga |
| **Cloud & Akun Opsional** | Diganti bersih oleh ekspor lokal JSON/CSV | Login opsional Google/Email, plus **Keluar** & **Hapus Akun** dua langkah |
| **Biner Berpemilik / GMS** | Tanpa Play Services, Firebase, atau ML Kit (hanya `tesseract4android` + `zxing`) | Credential Manager, Firebase Auth, Firestore & ML Kit Vision terisolasi di `src/play/` |
| **Build Reproducible** | `dependenciesInfo` dikecualikan; hanya Maven Central & Google Maven | Plugin `google-services` kondisional dengan fallback Pratinjau Lokal otomatis |

---

## Fitur Asli Android

- **Widget Glance Dapat Diubah Ukuran (`UseTodayWidget`)**: Menampilkan item *Pakai Hari Ini* dan *48j* di layar utama via `UseTodayWidgetReceiver`.
- **Aksi Notifikasi Interaktif (`NotificationActionReceiver`)**: Peringatan WorkManager offline memungkinkan ketuk `Tandai Habis`, `Pindah ke Freezer (+30h)`, atau `Tambah ke Daftar Belanja`.
- **Pintasan Aplikasi Statis (`shortcuts.xml`)**: Tekan lama ikon peluncur untuk akses cepat `Pindai makanan` atau `Koki Penyelamat`.
- **Target Berbagi Android (`ACTION_SEND`)**: Bagikan foto makanan (`image/*`) atau teks belanja/resep (`text/plain`) langsung ke ShelfMind.

---

## Bangun dari Kode Sumber

Memerlukan **JDK 17** dan **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Bangun APK debug FOSS 100% open-source (tanpa Play Services / Firebase)
./gradlew assembleFossDebug

# Jalankan tes unit JVM dan Robolectric/Compose untuk FOSS dan Play
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Bangun APK debug Google Play (otomatis ke Pratinjau Lokal jika google-services.json tidak ada)
./gradlew assemblePlayDebug
```

Menjalankan seluruh gerbang analisis statis dan pengujian:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Lisensi

ShelfMind dilisensikan di bawah [Apache License, Version 2.0](../../LICENSE).
