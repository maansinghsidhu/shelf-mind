# ShelfMind — プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージID:** `io.appfactory.shelfmind`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. ローカル優先の食材データ
パントリーの品目、賞味期限、買い物リスト、学習済みバーコード、設定はすべて端末内にローカル保存されます。カメラ映像、バーコード読み取り、日付OCRは**100%端末内で完結**し、外部サーバーへ送信されることはありません。

## 2. 広告ゼロ・トラッカーゼロ
ShelfMindには**広告SDK**、**アプリ間トラッキング**、**データブローカー**が一切含まれていません。

## 3. オープンソースのオフラインモード（`foss` フレーバー）
オープンソース版 `foss` ビルド（F-Droid、IzzyOnDroid、GitHub Releasesで配布）は **`INTERNET` 権限を一切宣言しません**。保存された品目、リスト、JSON/CSVバックアップは端末内のローカルストレージにのみ保持されます。

## 4. 任意のクラウド同期（`play` フレーバー）
アカウントへのログインは完全に任意です。Google Play版でGoogleまたはメールによるサインインを選択した場合、ShelfMind専用の分離されたIdentity Platformテナント（`shelf-mind-vovp2`）で認証され、専用Firestoreデータベース（`shelf-mind`）にのみスナップショットが保存されます。データの読み書きはサインインしたご本人のアカウントのみが行えます。

## 5. データポータビリティとアカウントの完全削除
いつでもご自身のデータを完全に管理できます：
- **設定**から **JSON** または **CSV** 形式で在庫全体をエクスポート・インポートできます。
- パントリーの記録に触れることなく一時キャッシュのみを削除できます。
- **設定 → アカウントとクラウドバックアップ → アカウントを削除**から、いつでもログアウトまたはクラウドバックアップと認証アカウントを完全削除できます。

## 6. キッチンガイドおよび食品安全に関する免責事項
ShelfMindが提供する保存期間の目安、FIFO優先順位付け、OCRによる日付抽出、端末内レシピ提案は整理の補助を目的としています。生鮮食品などを召し上がる際は、必ず見た目やにおいを確認し、公的な食品安全ガイドラインに従ってください。
