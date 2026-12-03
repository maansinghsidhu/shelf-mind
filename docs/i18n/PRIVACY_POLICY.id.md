# ShelfMind — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-03 · **ID Paket:** `io.appfactory.shelfmind`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Data Dapur Lokal Pertama
Item dapur, tanggal kedaluwarsa, daftar belanja, barcode yang dipelajari, dan preferensi Anda disimpan secara lokal di perangkat Anda. Bingkai kamera, pemindaian barcode, dan OCR tanggal berjalan **100% di perangkat Anda** dan tidak pernah diunggah ke server pihak ketiga.

## 2. Nol Iklan & Nol Pelacak
ShelfMind mengandung **nol SDK periklanan**, **nol pelacakan lintas aplikasi**, dan **nol pialang data**.

## 3. Mode Offline Open-Source (Varian `foss`)
Build open-source `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) menyatakan **nol izin `INTERNET`**. Item tersimpan, daftar belanja, dan cadangan JSON/CSV tetap berada secara eksklusif di penyimpanan perangkat lokal.

## 4. Sinkronisasi Cloud Opsional (Varian `play`)
Masuk akun bersifat opsional sepenuhnya. Jika Anda memilih masuk dengan Google atau Email di build Google Play, akun Anda diautentikasi melalui tenant Identity Platform terisolasi milik ShelfMind (`shelf-mind-vovp2`) dan mencadangkan snapshot khusus ke database Firestore milik ShelfMind (`shelf-mind`). Hanya akun Anda yang masuk yang dapat membaca atau menulis catatan Anda.

## 5. Portabilitas Data & Penghapusan Akun Permanen
Anda memiliki kendali penuh atas data Anda kapan saja:
- Ekspor atau impor seluruh inventaris kapan pun sebagai **JSON** atau **CSV** langsung dari **Pengaturan**.
- Hapus file cache sementara tanpa menyentuh catatan dapur Anda.
- Keluar atau hapus secara permanen cadangan cloud serta akun autentikasi Anda kapan saja melalui **Pengaturan → Akun & Cadangan Cloud → Hapus akun**.

## 6. Panduan Dapur & Penafian Keamanan Pangan
ShelfMind menyediakan perkiraan umur simpan, pengurutan FIFO, ekstraksi tanggal OCR, dan saran masakan di perangkat hanya sebagai alat bantu organisasi. Selalu periksa makanan secara visual maupun bau, dan ikuti pedoman keamanan pangan resmi sebelum mengonsumsi bahan yang mudah rusak.
