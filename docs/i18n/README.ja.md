# ShelfMind（シェルフマインド）：食品期限管理

**バーコード＆日付OCR対応のオフライン食材・賞味期限管理 — 広告ゼロ・登録上限ゼロ・ログイン不要。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

ShelfMindは **Organic Calm** のデザインアイデンティティで設計されたネイティブ Kotlin + Jetpack Compose 製Androidアプリ（`io.appfactory.shelfmind`）です。冷蔵庫・冷凍庫・パントリーを先入れ先出し（FIFO）の緊急度順で整理し、オフラインでバーコードを読み取り、傷む前に食材を使い切れるようサポートします。

---

## 主な機能：ずっと無料 vs. Pro

ShelfMindは無料版でも**無制限の品目**を保存でき、アカウント登録や課金は一切不要です。**プランとShelfMind Pro**で比較でき、**設定 → 開発者＆プレビュー**からいつでもPro機能を試用できます。

| 機能 | 無料プラン | ShelfMind Pro |
| :--- | :--- | :--- |
| **パントリー・冷蔵庫・冷凍庫の管理** | 無制限の品目＆保管場所、完全オフライン | 無制限の品目＆保管場所、完全オフライン |
| **オフラインバーコード＆学習メモリ** | ローカル記憶＋144品目の定番食材DB付きEAN/UPCスキャン | 同梱 |
| **FIFOタイムライン＆買い物リスト** | 「今日使う」「48時間以内」「今週」＋自動補充リスト | 同梱 |
| **在庫バックアップ** | 持ち出し可能な **JSON** / **CSV** エクスポート＆インポート | 同梱 |
| **デュアルターゲットLive Vision HUD** | 単発のオフラインバーコードスキャン | バーコード＋印字日付（`BEST BY`, `EXP`, `MHD`, `BB`）をAR枠付きで同時スキャン |
| **写真＆一括スキャン** | 手動入力＆単体カメラ登録 | 写真からの日付抽出＋**一括クイック追加** |
| **端末内Rescue Chef（救済レシピ）** | 標準の緊急度タイムライン | **48時間以内**の食材に合わせた実用レシピを端末内で提案 |
| **レシート取り込みインポーター** | 手動 / CSV入力 | 買い物レシートを端末内で解析し数秒で在庫登録 |

---

## プライバシー保証、フレーバー分離、任意のクラウド同期

ShelfMindはコンパイル時に `foss` と `play` フレーバーを厳格に分離しています：

| 保証内容 | `foss` フレーバー (F-Droid / IzzyOnDroid / GitHub) | `play` フレーバー (Google Play) |
| :--- | :--- | :--- |
| **インターネット / 通信** | `INTERNET` 権限ゼロ、完全オフライン | 設定からのログイン・クラウドバックアップ時のみ任意で使用 |
| **分析・広告・トラッカー** | 広告ゼロ、分析ゼロ、テレメトリゼロ | 広告ゼロ、サードパーティ広告SDKゼロ |
| **任意のクラウド＆アカウント** | ローカルJSON/CSVエクスポートに置換 | 任意のGoogleまたはメールログイン（**ログアウト**＆二段階**アカウント削除**付き） |
| **プロプライエタリバイナリ / GMS** | Play Services・Firebase・ML Kitなし（`tesseract4android` + `zxing`のみ） | Credential Manager、Firebase Auth、Firestore、ML Kit Visionを `src/play/` に厳格分離 |
| **再現可能ビルド** | `dependenciesInfo` 除外、Maven Central & Google Mavenのみ | `google-services` の条件付き適用＆未設定時は自動でローカルプレビュー動作 |

---

## Androidネイティブ機能

- **サイズ変更可能なGlanceウィジェット (`UseTodayWidget`)**: `UseTodayWidgetReceiver` 経由でホーム画面に *今日使う* と *48時間以内* を表示。
- **インタラクティブ通知アクション (`NotificationActionReceiver`)**: WorkManagerによるオフライン通知から `消費済みにする`、`冷凍庫へ移動 (+30日)`、`買い物リストに再追加` を直接実行。
- **静的アプリショートカット (`shortcuts.xml`)**: アイコン長押しで `食材をスキャン` または `Rescue Chef` を起動。
- **Android共有ターゲット (`ACTION_SEND`)**: 写真（`image/*`）やテキスト（`text/plain`）を他アプリから直接ShelfMindへ共有可能。

---

## ソースからビルド

**JDK 17** と **Android SDK Platform 35**（`minSdk = 26`、`targetSdk = 35`）が必要です。

```bash
# 完全オープンソースのFOSSデバッグAPKをビルド（Play Services / Firebaseなし）
./gradlew assembleFossDebug

# FOSSとPlayのJVM＆Robolectric/Compose単体テストを実行
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Google Play用デバッグAPKをビルド（google-services.json未配置時は自動でローカルプレビュー）
./gradlew assemblePlayDebug
```

静的解析と全テストのフルゲートを実行するには：

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## ライセンス

ShelfMindは [Apache License, Version 2.0](../../LICENSE) の下でライセンスされています。
