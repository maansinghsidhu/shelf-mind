# ShelfMind(셸프마인드): 팬트리 및 유통기한

**바코드·유통기한 스캔 지원 오프라인 팬트리, 냉장고, 냉동실 관리 앱 — 광고 없음, 품목 제한 없음, 로그인 장벽 없음.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

ShelfMind는 **Organic Calm** 디자인 아이덴티티로 설계된 네이티브 Kotlin + Jetpack Compose 안드로이드 앱(`io.appfactory.shelfmind`)입니다. 냉장고, 냉동실, 팬트리 식재료를 선입선출(FIFO) 긴급도 순으로 관리하고 오프라인 바코드를 스캔하며 식재료가 상하기 전에 활용하도록 돕습니다.

---

## 주요 기능: 영구 무료 vs. Pro

ShelfMind는 무료 티어에서도 **무제한 품목**을 저장하며 계정이나 구독을 요구하지 않습니다. **요금제 및 ShelfMind Pro**에서 플랜을 비교하거나 **설정 → 개발자 및 미리보기**에서 언제든 Pro 도구를 체험할 수 있습니다.

| 기능 | 무료 티어 | ShelfMind Pro |
| :--- | :--- | :--- |
| **팬트리·냉장고·냉동실 관리** | 무제한 품목 및 구역, 완전 오프라인 | 무제한 품목 및 구역, 완전 오프라인 |
| **오프라인 바코드 및 로컬 기억** | 로컬 기억 + 144종 기본 DB 지원 EAN/UPC 스캔 | 포함 |
| **FIFO 타임라인 및 장보기 목록** | 오늘 사용, 48시간, 이번 주 우선 정렬 + 재구매 목록 | 포함 |
| **재고 백업** | 휴대 가능한 **JSON** / **CSV** 내보내기·가져오기 | 포함 |
| **듀얼 타겟 Live Vision HUD** | 단일 패스 오프라인 바코드 스캐너 | 바코드 + 인쇄 날짜(`BEST BY`, `EXP`, `MHD`, `BB`) 동시 AR 스캔 |
| **사진 및 일괄 스캐너** | 직접 입력 및 단일 카메라 촬영 | 사진 날짜 추출 + **일괄 빠른 추가** 장보기 스캐너 |
| **기기 내 구출 셰프(Rescue Chef)** | 기본 긴급도 타임라인 | **48시간** 이내 만료 식재료 중심의 로컬 레시피 제안 |
| **영수증 팬트리 가져오기** | 직접 입력 / CSV | 기기 내 영수증 파서로 몇 초 만에 주방 재고 등록 |

---

## 개인정보 보호, 플레이버 격리 및 선택형 클라우드 동기화

ShelfMind는 `foss`와 `play` 빌드 플레이버를 컴파일 타임에 엄격히 분리합니다:

| 보장 항목 | `foss` 플레이버 (F-Droid / IzzyOnDroid / GitHub) | `play` 플레이버 (Google Play) |
| :--- | :--- | :--- |
| **인터넷 / 네트워크 접근** | `INTERNET` 권한 0개; 100% 오프라인 | 설정에서 사용자가 로그인·클라우드 백업 시에만 선택적 사용 |
| **분석, 광고 및 추적기** | 광고 없음, 분석 없음, 원격 측정 없음 | 광고 없음, 서드파티 광고 SDK 없음 |
| **선택형 클라우드 및 계정** | 로컬 JSON/CSV 내보내기로 깔끔히 대체 | 선택형 Google/이메일 로그인 + 앱 내 **로그아웃** 및 2단계 **계정 삭제** |
| **독점 바이너리 / GMS** | Play Services, Firebase, ML Kit 없음(`tesseract4android` + `zxing`만 사용) | Credential Manager, Firebase Auth, Firestore, ML Kit Vision을 `src/play/`에 격리 |
| **재현 가능한 빌드** | `dependenciesInfo` 제외; Maven Central & Google Maven만 사용 | `google-services.json` 부재 시 로컬 미리보기로 자동 폴백 |

---

## 안드로이드 네이티브 기능

- **크기 조절 가능한 Glance 위젯(`UseTodayWidget`)**: `UseTodayWidgetReceiver`를 통해 홈 화면에 *오늘 사용* 및 *48시간* 품목을 표시합니다.
- **알림 내 바로 실행(`NotificationActionReceiver`)**: WorkManager 오프라인 알림에서 `소비 완료`, `냉동실로 이동 (+30일)`, `장보기 목록에 다시 추가`를 바로 누를 수 있습니다.
- **정적 앱 바로가기(`shortcuts.xml`)**: 런처 아이콘을 길게 눌러 `음식 스캔`이나 `구출 셰프`를 즉시 실행합니다.
- **안드로이드 공유 대상(`ACTION_SEND`)**: 다른 앱의 음식 사진(`image/*`)이나 텍스트(`text/plain`)를 ShelfMind로 바로 공유할 수 있습니다.

---

## 소스에서 빌드

**JDK 17** 및 **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`)가 필요합니다.

```bash
# 100% 오픈소스 FOSS 디버그 APK 빌드 (Play Services / Firebase 없음)
./gradlew assembleFossDebug

# FOSS 및 Play용 로컬 JVM 및 Robolectric/Compose 단위 테스트 실행
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Google Play 플레이버 디버그 APK 빌드 (google-services.json 없으면 로컬 미리보기 폴백)
./gradlew assemblePlayDebug
```

전체 정적 분석 및 테스트 게이트 실행:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## 라이선스

ShelfMind는 [Apache License, Version 2.0](../../LICENSE)을 따릅니다.
