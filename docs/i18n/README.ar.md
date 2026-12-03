# شلف مايند (ShelfMind): المخزن وتاريخ الصلاحية

**متتبع مخزن الطعام والثلاجة والفريزر بلا إنترنت مع مسح الباركود والتواريخ — بلا إعلانات، بلا حد للعناصر، بلا جدار تسجيل دخول.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

شلف مايند (ShelfMind) هو تطبيق أندرويد أصلي بـ Kotlin + Jetpack Compose صُمّم حول هوية بصرية **Organic Calm** (`io.appfactory.shelfmind`). يفتح مباشرة على مخزون مطبخك المحلي الخاص لتنظيم الثلاجة والفريزر والمخزن بترتيب الأولوية FIFO (الوارد أولاً يُصرف أولاً)، ومسح الباركود بلا إنترنت وإنقاذ المكونات قبل أن تفسد.

---

## القدرات الرئيسية: مجاني للأبد مقابل Pro

يحفظ ShelfMind **عناصر غير محدودة** في الخطة المجانية ولا يتطلب أبداً حساباً أو اشتراكاً. يمكنك مقارنة الخطط في **الخطط وShelfMind Pro** أو تجربة أدوات Pro في أي وقت عبر **الإعدادات ← المطور والمعاينة**.

| القدرة | الخطة المجانية | ShelfMind Pro |
| :--- | :--- | :--- |
| **متابعة المخزن والثلاجة والفريزر** | عناصر ومناطق غير محدودة، بلا إنترنت بالكامل | عناصر ومناطق غير محدودة، بلا إنترنت بالكامل |
| **باركود بلا إنترنت وذاكرة شخصية** | مسح EAN/UPC بذاكرة محلية + قاعدة بيانات 144 صنفاً أساسياً | مشمول |
| **خط FIFO الزمني وقائمة التموين** | أولويات استخدم اليوم و48 ساعة وهذا الأسبوع + قائمة التسوق | مشمول |
| **نسخ احتياطي للمخزون** | تصدير واستيراد محمول بصيغتي **JSON** و**CSV** | مشمول |
| **شاشة رؤية مزدوجة مباشرة (HUD)** | ماسح باركود بلا إنترنت بتمريرة واحدة | مسح متزامن للباركود + التاريخ (`BEST BY`, `EXP`, `MHD`, `BB`) مع AR |
| **ماسح الصور والإضافة المجمعة** | إدخال يدوي وكاميرا فردية | استخراج التاريخ من الصور + **إضافة مجمعة سريعة** |
| **شيف الإنقاذ على الجهاز** | الخط الزمني القياسي للأولوية | أفكار وجبات محلية تعتمد على مكونات **48 ساعة** |
| **مستورد الفواتير إلى المخزن** | إدخال يدوي / CSV | محلل فواتير محلي لتعبئة المخزن في ثوانٍ |

---

## ضمان الخصوصية، عزل النسخ والمزامنة السحابية الاختيارية

يفرض ShelfMind فصلاً صارماً وقت الترجمة بين نسختي `foss` و`play`:

| الضمان | نسخة `foss` (F-Droid / IzzyOnDroid / GitHub) | نسخة `play` (Google Play) |
| :--- | :--- | :--- |
| **الوصول للإنترنت / الشبكة** | بدون إذن `INTERNET` تماماً؛ 100% بلا إنترنت | اختياري فقط لتسجيل الدخول والنسخ السحابي من الإعدادات |
| **التحليلات والإعلانات والتتبع** | بدون إعلانات، بدون تحليلات، بدون قياس عن بُعد | بدون إعلانات، بدون حزم إعلانية خارجية |
| **السحابة والحساب الاختياريان** | يُستبدل بتصدير محلي JSON/CSV | تسجيل دخول اختياري بـ Google أو البريد + **تسجيل خروج** و**حذف الحساب** |
| **المكتبات المغلقة / GMS** | بدون خدمات Play أو Firebase أو ML Kit (`tesseract4android` + `zxing` فقط) | Credential Manager وFirebase Auth وFirestore وML Kit Vision محصورة في `src/play/` |
| **بناءات قابلة للتكرار** | استبعاد `dependenciesInfo`؛ Maven Central وGoogle Maven فقط | تفعيل `google-services` شرطياً مع معاينة محلية تلقائية |

---

## قدرات أندرويد الأصلية

- **أداة Jetpack Glance قابلة لتغيير الحجم (`UseTodayWidget`)**: تعرض عناصر *استخدم اليوم* و*48 ساعة* على الشاشة الرئيسية عبر `UseTodayWidgetReceiver`.
- **إجراءات إشعارات تفاعلية (`NotificationActionReceiver`)**: تتيح تنبيهات WorkManager النقر على `تحديد كمستهلك` أو `نقل للفريزر (+30ي)` أو `إعادة لقائمة التسوق`.
- **اختصارات التطبيق الثابتة (`shortcuts.xml`)**: اضغط مطولاً على الأيقونة للوصول إلى `مسح طعام` أو `شيف الإنقاذ`.
- **هدف مشاركة أندرويد (`ACTION_SEND`)**: شارك صور الطعام (`image/*`) أو النصوص (`text/plain`) مباشرة إلى ShelfMind.

---

## البناء من المصدر

يتطلب **JDK 17** و**Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# بناء ملف APK مفتوح المصدر 100% نسخة FOSS (بدون خدمات Play أو Firebase)
./gradlew assembleFossDebug

# تشغيل اختبارات JVM وRobolectric/Compose للنسختين FOSS وPlay
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# بناء APK نسخة Google Play (ينتقل تلقائياً للمعاينة المحلية عند غياب google-services.json)
./gradlew assemblePlayDebug
```

لتشغيل بوابة التحليل الثابت والاختبارات الكاملة:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## الترخيص

ShelfMind مرخّص بموجب [Apache License, Version 2.0](../../LICENSE).
