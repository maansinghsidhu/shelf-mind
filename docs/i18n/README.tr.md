# ShelfMind: Kiler ve Son Kullanma Tarihi Takibi

**Barkod ve tarih taramalı çevrimdışı kiler, buzdolabı ve dondurucu takipçisi — sıfır reklam, sıfır ürün sınırı, sıfır giriş duvarı.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

ShelfMind, **Organic Calm** görsel kimliği etrafında tasarlanmış yerel bir Kotlin + Jetpack Compose Android uygulamasıdır (`io.appfactory.shelfmind`). Buzdolabı, Dondurucu ve Kiler ürünlerini sıkı İlk Giren İlk Çıkar (FIFO) aciliyet sırasına göre düzenlemek, çevrimdışı barkod taramak ve bozulmadan kurtarmak için doğrudan yerel mutfak envanterinizi açar.

---

## Temel Özellikler: Sonsuza Dek Ücretsiz vs. Pro

ShelfMind ücretsiz sürümde **sınırsız ürün** saklar ve asla hesap veya abonelik gerektirmez. **Planlar ve ShelfMind Pro** ekranından karşılaştırabilir veya **Ayarlar → Geliştirici ve Önizleme** üzerinden Pro araçlarını deneyebilirsiniz.

| Özellik | Ücretsiz | ShelfMind Pro |
| :--- | :--- | :--- |
| **Kiler, Buzdolabı ve Dondurucu Takibi** | Sınırsız ürün ve bölge, tamamen çevrimdışı | Sınırsız ürün ve bölge, tamamen çevrimdışı |
| **Çevrimdışı Barkod ve Kişisel Hafıza** | Yerel hafıza + 144 temel gıda veritabanıyla EAN/UPC tarama | Dahil |
| **FIFO Zaman Çizelgesi ve Alışveriş Listesi** | Bugün Kullan, 48 Saat, Bu Hafta öncelikleri + liste | Dahil |
| **Envanter Yedekleri** | Taşınabilir **JSON** ve **CSV** dışa/içe aktarma | Dahil |
| **Çift Hedefli Canlı Görüş HUD** | Tek geçişli çevrimdışı barkod tarayıcı | Canlı AR ile eşzamanlı barkod + tarih (`BEST BY`, `EXP`, `MHD`, `BB`) tarama |
| **Fotoğraf ve Toplu Tarayıcı** | Manuel ve tek ürün kamera girişi | Fotoğraftan tarih çıkarma + **Toplu Hızlı Ekleme** |
| **Cihaz İçi Kurtarıcı Şef** | Standart aciliyet zaman çizelgesi | **48 Saat** içinde süresi dolacak malzemeler için yerel yemek fikirleri |
| **Fişten Kilere Aktarıcı** | Manuel / CSV girişi | Saniyeler içinde kileri dolduran cihaz içi market fişi ayrıştırıcısı |

---

## Gizlilik Garantisi, Sürüm İzolasyonu ve İsteğe Bağlı Bulut

ShelfMind, `foss` ve `play` ürün sürümleri arasında derleme zamanında katı ayrım uygular:

| Garanti | `foss` Sürümü (F-Droid / IzzyOnDroid / GitHub) | `play` Sürümü (Google Play) |
| :--- | :--- | :--- |
| **İnternet / Ağ Erişimi** | Sıfır `INTERNET` izni; %100 çevrimdışı | Yalnızca Ayarlar'da kullanıcı başlatırsa giriş ve bulut yedekleme için |
| **Analitik, Reklam ve İzleyiciler** | Sıfır reklam, sıfır analitik, sıfır telemetri | Sıfır reklam, sıfır üçüncü taraf reklam SDK'sı |
| **İsteğe Bağlı Bulut ve Hesap** | Yerel JSON/CSV dışa aktarma ile değiştirilir | İsteğe bağlı Google/E-posta girişi + **Çıkış Yap** ve **Hesabı Sil** |
| **Özel İkili Dosyalar / GMS** | Play Services, Firebase veya ML Kit yok (yalnızca `tesseract4android` + `zxing`) | Credential Manager, Firebase Auth, Firestore ve ML Kit Vision `src/play/` altında yalıtılır |
| **Tekrarlanabilir Derlemeler** | `dependenciesInfo` hariç; yalnızca Maven Central ve Google Maven | Yapılandırılmadığında otomatik Yerel Önizleme yedeği |

---

## Yerel Android Özellikleri

- **Boyutlandırılabilir Jetpack Glance Widget (`UseTodayWidget`)**: `UseTodayWidgetReceiver` aracılığıyla ana ekranda *Bugün Kullan* ve *48 Saat* ürünlerini gösterir.
- **Etkileşimli Bildirim Eylemleri (`NotificationActionReceiver`)**: Çevrimdışı WorkManager uyarılarında doğrudan `Tüketildi İşaretle`, `Dondurucuya Taşı (+30g)` veya `Listeye Ekle` dokunuşları sunar.
- **Statik Uygulama Kısayolları (`shortcuts.xml`)**: `Gıda tara` veya `Kurtarıcı Şef` için uygulama simgesine uzun basın.
- **Android Paylaşım Hedefi (`ACTION_SEND`)**: Herhangi bir uygulamadan fotoğraf (`image/*`) veya metni (`text/plain`) doğrudan ShelfMind'a paylaşın.

---

## Kaynaktan Derleme

**JDK 17** ve **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`) gerektirir.

```bash
# %100 açık kaynak FOSS hata ayıklama APK'sı oluşturun (Play Services / Firebase yok)
./gradlew assembleFossDebug

# FOSS ve Play için JVM ve Robolectric/Compose birim testlerini çalıştırın
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Google Play hata ayıklama APK'sı oluşturun (google-services.json yoksa Yerel Önizleme kullanır)
./gradlew assemblePlayDebug
```

Tam statik analiz ve test kapısını çalıştırmak için:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Lisans

ShelfMind [Apache License, Version 2.0](../../LICENSE) kapsamında lisanslanmıştır.
