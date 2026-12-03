# ShelfMind : Stock & Dates

**Gestionnaire hors ligne de garde-manger, réfrigérateur et congélateur avec scan et OCR — zéro pub, zéro plafond, zéro inscription.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

ShelfMind est une application Android native en Kotlin + Jetpack Compose conçue autour d'une identité visuelle **Organic Calm** (`io.appfactory.shelfmind`). Elle s'ouvre directement sur votre inventaire local privé pour suivre Réfrigérateur, Congélateur et Garde-manger selon l'ordre d'urgence FIFO, scanner des codes-barres hors ligne et sauver vos ingrédients avant qu'ils ne se gâtent.

---

## Fonctionnalités clés : Gratuit pour toujours vs Pro

ShelfMind stocke **un nombre illimité d'articles** dans l'offre gratuite et n'exige jamais de compte ni d'abonnement. Comparez les offres sur **Offres & ShelfMind Pro** ou testez les outils Pro via **Paramètres → Développeur et aperçu**.

| Capacité | Offre gratuite | ShelfMind Pro |
| :--- | :--- | :--- |
| **Suivi Garde-manger, Frigo et Congélateur** | Articles et zones illimités, 100% hors ligne | Articles et zones illimités, 100% hors ligne |
| **Codes-barres hors ligne & mémoire locale** | Scan EAN/UPC avec mémoire locale + base de 144 aliments | Inclus |
| **Chronologie FIFO & liste de courses** | Priorités Aujourd'hui, 48h et Cette semaine + réassort | Inclus |
| **Sauvegardes d'inventaire** | Export/import portable en **JSON** et **CSV** | Inclus |
| **HUD vision double cible en direct** | Scan code-barres hors ligne simple passe | Scan simultané code-barres + date (`BEST BY`, `EXP`, `MHD`, `BB`) avec RA |
| **Scanner photo et ajout par lot** | Saisie manuelle et caméra simple | Extraction de date sur photo + **Ajout par lot** |
| **Chef Anti-Gaspi sur l'appareil** | Chronologie d'urgence standard | Idées de repas locales centrées sur vos produits à **48h** |
| **Importateur de ticket de caisse** | Saisie manuelle / CSV | Analyse locale de tickets pour remplir le stock en secondes |

---

## Confidentialité, isolation des variantes et synchro cloud optionnelle

ShelfMind applique une séparation stricte à la compilation entre les variantes `foss` et `play` :

| Garantie | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Accès Internet / Réseau** | Zéro permission `INTERNET` ; 100% hors ligne | Optionnel uniquement pour connexion et sauvegarde cloud dans Paramètres |
| **Analyses, pubs et traceurs** | Zéro pub, zéro analyse, zéro télémétrie | Zéro pub, zéro SDK publicitaire tiers |
| **Cloud & compte optionnels** | Remplacé par l'export local JSON/CSV | Connexion optionnelle Google ou e-mail, avec **Déconnexion** et **Supprimer le compte** |
| **Binaires propriétaires / GMS** | Zéro Play Services, Firebase ou ML Kit (`tesseract4android` + `zxing` seuls) | Credential Manager, Firebase Auth, Firestore et ML Kit Vision isolés dans `src/play/` |
| **Builds reproductibles** | `dependenciesInfo` exclu ; Maven Central & Google Maven seuls | Plugin `google-services` conditionnel avec repli automatique en Aperçu local |

---

## Atouts natifs Android

- **Widget Jetpack Glance redimensionnable (`UseTodayWidget`)** : Affiche vos articles *À consommer aujourd'hui* et *48h* sur l'écran d'accueil via `UseTodayWidgetReceiver`.
- **Actions interactives sur notifications (`NotificationActionReceiver`)** : Les alertes WorkManager hors ligne permettent d'appuyer sur `Marquer consommé`, `Congeler (+30j)` ou `Remettre sur la liste`.
- **Raccourcis d'application (`shortcuts.xml`)** : Appui long sur l'icône pour lancer `Scanner` ou `Chef Anti-Gaspi`.
- **Cible de partage Android (`ACTION_SEND`)** : Partagez des photos d'aliments (`image/*`) ou du texte (`text/plain`) directement dans ShelfMind.

---

## Compiler depuis les sources

Nécessite **JDK 17** et **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compiler l'APK debug FOSS 100% open-source (sans Play Services / Firebase)
./gradlew assembleFossDebug

# Lancer les tests unitaires JVM et Robolectric/Compose (FOSS & Play)
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Compiler l'APK debug Google Play (repli en Aperçu local si google-services.json est absent)
./gradlew assemblePlayDebug
```

Pour lancer toute la suite de vérification statique et de tests :

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Licence

ShelfMind est distribué sous licence [Apache License, Version 2.0](../../LICENSE).
