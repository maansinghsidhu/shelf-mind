# 鲜架记（ShelfMind）：保质期与囤货追踪

**离线条码与日期扫描追踪冰箱、冷冻室和食品柜 — 零广告、零数量上限、免登录门槛。**

> **语言：** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

鲜架记（ShelfMind）是一款以 **Organic Calm** 设计语言打造的原生 Kotlin + Jetpack Compose Android 应用（`io.appfactory.shelfmind`）。打开即直达你的本地私密厨房库存，按先进先出（FIFO）紧急程度管理冷藏室、冷冻室与食品柜，离线扫码并在食材变质前及时消化。

---

## 核心功能：永久免费 vs. Pro

鲜架记在免费版中支持**无限条目存储**，永不强制登录或订阅。你可在**方案与 ShelfMind Pro**页面随时对比，或在**设置 → 开发者与预览**中实时体验 Pro 工具。

| 功能 | 免费版 | ShelfMind Pro |
| :--- | :--- | :--- |
| **食品柜、冷藏室与冷冻室追踪** | 无限条目与分区，完全离线 | 无限条目与分区，完全离线 |
| **离线条码与个人记忆** | 扫描 EAN/UPC 并本地记忆 + 内置 144 种常见食材库 | 已包含 |
| **FIFO 时间线与补货清单** | 今日使用、48 小时与本周紧急排序 + 购物补货清单 | 已包含 |
| **库存备份** | 完整便携 **JSON** 与 **CSV** 导出/导入 | 已包含 |
| **双目标实时视觉 HUD** | 单次离线条码扫描 | 实时 AR 同时扫描条码与包装日期（`BEST BY`, `EXP`, `MHD`, `BB`） |
| **照片与批量快录扫描** | 手动及单品相机录入 | 照片提取日期 + **批量快速添加** |
| **本地救急大厨** | 标准紧急度时间线 | 围绕 **48 小时**即将过期食材在本地生成实用菜谱 |
| **小票入库助手** | 手动 / CSV 录入 | 端侧解析购物小票，几秒填满厨房库存 |

---

## 隐私保证、风味隔离与可选云同步

鲜架记在编译期严格隔离 `foss` 与 `play` 两个产品风味（Flavor）：

| 保证 | `foss` 风味 (F-Droid / IzzyOnDroid / GitHub) | `play` 风味 (Google Play) |
| :--- | :--- | :--- |
| **网络访问** | 零 `INTERNET` 权限；100% 离线 | 仅在设置中用户主动登录与云备份时可选使用 |
| **分析、广告与追踪** | 零广告、零分析、零遥测 | 零广告、零第三方广告 SDK |
| **可选云端与账号** | 纯净替换为本地 JSON/CSV 导出 | 可选 Google 或邮箱登录，内置**退出登录**与两步**删除账号** |
| **闭源二进制 / GMS** | 无 Play 服务、无 Firebase、无 ML Kit（仅 `tesseract4android` + `zxing`） | Credential Manager、Firebase Auth、命名 Firestore 与 ML Kit Vision 严格置于 `src/play/` |
| **可复现构建** | 排除 `dependenciesInfo`；仅用 Maven Central 与 Google Maven | 条件启用 `google-services`，未配置时自动回退本地预览 |

---

## 原生 Android 特性

- **可调尺寸 Jetpack Glance 微件（`UseTodayWidget`）**：通过 `UseTodayWidgetReceiver` 在主屏幕直接显示*今日使用*与*48 小时内*条目。
- **可交互通知操作（`NotificationActionReceiver`）**：WorkManager 离线提醒支持在通知栏直接点击 `标记已消耗`、`移入冷冻 (+30天)` 或 `重新加入清单`。
- **静态应用快捷方式（`shortcuts.xml`）**：长按桌面图标直达 `扫描食材` 或 `救急大厨`。
- **Android 分享接收目标（`ACTION_SEND`）**：从任意应用直接分享食物图片（`image/*`）或清单/菜谱文本（`text/plain`）到鲜架记。

---

## 从源码构建

需要 **JDK 17** 与 **Android SDK Platform 35**（`minSdk = 26`，`targetSdk = 35`）。

```bash
# 构建 100% 开源 FOSS 调试版 APK（无 Play Services / Firebase）
./gradlew assembleFossDebug

# 运行 FOSS 与 Play 的本地 JVM 及 Robolectric/Compose 单元测试
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# 构建 Google Play 调试版 APK（若无 google-services.json 将自动使用本地预览模式）
./gradlew assemblePlayDebug
```

运行完整静态检查与测试门禁：

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## 开源许可

鲜架记（ShelfMind）基于 [Apache License, Version 2.0](../../LICENSE) 协议开源。
