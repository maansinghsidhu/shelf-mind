# शेल्फमाइंड (ShelfMind): पेंट्री व एक्सपायरी ट्रैकर

**बारकोड और तारीख स्कैन के साथ ऑफलाइन पेंट्री, फ्रिज और फ्रीजर एक्सपायरी ट्रैकर — शून्य विज्ञापन, शून्य आइटम सीमा, बिना लॉगिन।**

> **भाषाएं:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

ShelfMind **Organic Calm** विज़ुअल पहचान पर बना एक नेटिव Kotlin + Jetpack Compose Android ऐप (`io.appfactory.shelfmind`) है। यह सीधे आपकी निजी स्थानीय रसोई सूची में खुलता है ताकि आप फ्रिज, फ्रीजर और पेंट्री के सामान को FIFO (पहले आओ, पहले पाओ) प्राथमिकता में ट्रैक कर सकें, ऑफलाइन बारकोड स्कैन कर सकें और सामान खराब होने से पहले उपयोग कर सकें।

---

## मुख्य क्षमताएं: हमेशा मुफ्त बनाम Pro

ShelfMind मुफ्त स्तर में **असीमित आइटम** सहेजता है और कभी भी खाता या सदस्यता नहीं मांगता। आप **प्लान व ShelfMind Pro** पर प्लान की तुलना कर सकते हैं या **सेटिंग्स → डेवलपर व प्रीव्यू** से Pro टूल आज़मा सकते हैं।

| क्षमता | मुफ्त स्तर | ShelfMind Pro |
| :--- | :--- | :--- |
| **पेंट्री, फ्रिज और फ्रीजर ट्रैकिंग** | असीमित आइटम व ज़ोन, पूरी तरह ऑफलाइन | असीमित आइटम व ज़ोन, पूरी तरह ऑफलाइन |
| **ऑफलाइन बारकोड और स्थानीय मेमोरी** | स्थानीय मेमोरी + 144-आइटम डेटाबेस के साथ EAN/UPC स्कैन | शामिल |
| **FIFO टाइमलाइन और रीस्टॉक सूची** | आज उपयोग करें, 48 घंटे, इस सप्ताह प्राथमिकता + सूची | शामिल |
| **इन्वेंटरी बैकअप** | पोर्टेबल **JSON** और **CSV** एक्सपोर्ट/इम्पोर्ट | शामिल |
| **डुअल-टारगेट लाइव विज़न HUD** | सिंगल-पास ऑफलाइन बारकोड स्कैनर | लाइव AR के साथ बारकोड + एक्सपायरी (`BEST BY`, `EXP`, `MHD`, `BB`) एक साथ स्कैन |
| **फोटो और बैच स्कैनर** | मैन्युअल व सिंगल-आइटम कैमरा एंट्री | फोटो से तारीख निकालें + **बैच क्विक-ऐड** |
| **ऑन-डिवाइस रेस्क्यू शेफ** | मानक प्राथमिकता टाइमलाइन | **48 घंटे** में खत्म होने वाली सामग्री पर स्थानीय रेसिपी सुझाव |
| **रसीद से पेंट्री इम्पोर्टर** | मैन्युअल / CSV एंट्री | सेकंडों में स्टॉक भरने के लिए ऑन-डिवाइस रसीद पार्सर |

---

## गोपनीयता गारंटी, फ्लेवर अलगाव और वैकल्पिक क्लाउड सिंक

ShelfMind अपने `foss` और `play` बिल्ड फ्लेवर के बीच कड़ा कंपाइल-टाइम अलगाव रखता है:

| गारंटी | `foss` फ्लेवर (F-Droid / IzzyOnDroid / GitHub) | `play` फ्लेवर (Google Play) |
| :--- | :--- | :--- |
| **इंटरनेट / नेटवर्क पहुंच** | शून्य `INTERNET` अनुमति; 100% ऑफलाइन | केवल सेटिंग्स में साइन-इन व क्लाउड बैकअप के लिए वैकल्पिक |
| **एनालिटिक्स, विज्ञापन व ट्रैकर्स** | शून्य विज्ञापन, शून्य एनालिटिक्स, शून्य टेलीमेट्री | शून्य विज्ञापन, शून्य तृतीय-पक्ष विज्ञापन SDK |
| **वैकल्पिक क्लाउड व खाता** | स्थानीय JSON/CSV एक्सपोर्ट से प्रतिस्थापित | वैकल्पिक Google या ईमेल लॉगिन, इन-ऐप **लॉग आउट** और **खाता हटाएं** के साथ |
| **प्रोप्राइटरी बाइनरी / GMS** | कोई Play Services, Firebase या ML Kit नहीं (`tesseract4android` + `zxing` केवल) | Credential Manager, Firebase Auth, Firestore व ML Kit Vision `src/play/` में सीमित |
| **रीप्रोड्यूसिबल बिल्ड** | `dependenciesInfo` बाहर; केवल Maven Central व Google Maven | अनकॉन्फ़िगर होने पर स्वचालित लोकल प्रीव्यू फ़ॉलबैक |

---

## नेटिव Android सुपरपावर

- **रीसाइज़ेबल Jetpack Glance विजेट (`UseTodayWidget`)**: `UseTodayWidgetReceiver` के माध्यम से होम स्क्रीन पर *आज उपयोग करें* और *48 घंटे* के आइटम दिखाता है।
- **इंटरैक्टिव नोटिफिकेशन एक्शन (`NotificationActionReceiver`)**: WorkManager ऑफलाइन अलर्ट से सीधे `इस्तेमाल हुआ चिह्नित करें`, `फ्रीजर में रखें (+30 दिन)` या `सूची में फिर जोड़ें` चुनें।
- **स्टैटिक ऐप शॉर्टकट (`shortcuts.xml`)**: `फूड स्कैन करें` या `रेस्क्यू शेफ` के लिए ऐप आइकन दबाकर रखें।
- **Android शेयर टारगेट (`ACTION_SEND`)**: किसी भी ऐप से फोटो (`image/*`) या टेक्स्ट (`text/plain`) सीधे ShelfMind में शेयर करें।

---

## सोर्स से बिल्ड करें

**JDK 17** और **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`) आवश्यक है।

```bash
# 100% ओपन-सोर्स FOSS डीबग APK बनाएं (बिना Play Services / Firebase)
./gradlew assembleFossDebug

# FOSS और Play के लिए JVM व Robolectric/Compose यूनिट टेस्ट चलाएं
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Google Play डीबग APK बनाएं (google-services.json न होने पर लोकल प्रीव्यू उपयोग होगा)
./gradlew assemblePlayDebug
```

पूर्ण स्टैटिक एनालिसिस और टेस्ट गेट चलाने के लिए:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## लाइसेंस

ShelfMind [Apache License, Version 2.0](../../LICENSE) के तहत लाइसेंस प्राप्त है।
