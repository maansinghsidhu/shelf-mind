# ShelfMind — 개인정보처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.shelfmind`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 로컬 우선 팬트리 데이터
팬트리 품목, 유통기한, 장보기 목록, 학습된 바코드 및 환경설정은 기기 내에 로컬로 저장됩니다. 카메라 프레임, 바코드 스캔 및 유통기한 OCR은 **100% 기기 내에서 실행**되며 외부 서버로 전송되지 않습니다.

## 2. 광고 없음 및 추적기 없음
ShelfMind에는 **광고 SDK**, **앱 간 추적**, **데이터 브로커**가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드(`foss` 플레이버)
오픈소스 `foss` 빌드(F-Droid, IzzyOnDroid, GitHub Releases 배포)는 **`INTERNET` 권한을 전혀 선언하지 않습니다**. 저장된 품목, 목록 및 JSON/CSV 백업은 기기의 로컬 저장소에만 보관됩니다.

## 4. 선택형 클라우드 동기화(`play` 플레이버)
계정 로그인은 전적으로 선택 사항입니다. Google Play 버전에서 Google 또는 이메일로 로그인하면 ShelfMind의 격리된 Identity Platform 테넌트(`shelf-mind-vovp2`)를 통해 인증되며 전용 Firestore 데이터베이스(`shelf-mind`)에만 스냅샷이 백업됩니다. 로그인한 본인 계정만 기록을 읽거나 쓸 수 있습니다.

## 5. 데이터 이동성 및 영구 계정 삭제
언제든지 자신의 데이터를 완전히 제어할 수 있습니다:
- **설정**에서 전체 재고를 **JSON** 또는 **CSV**로 내보내거나 가져올 수 있습니다.
- 팬트리 기록을 건드리지 않고 임시 캐시 파일만 지울 수 있습니다.
- **설정 → 계정 및 클라우드 백업 → 계정 삭제**에서 언제든 로그아웃하거나 클라우드 백업 및 인증 계정을 영구 삭제할 수 있습니다.

## 6. 주방 안내 및 식품 안전 면책 조항
ShelfMind는 보관 기간 추정, FIFO 정렬, OCR 날짜 추출 및 기기 내 요리 제안을 정리 보조 용도로만 제공합니다. 상하기 쉬운 식품을 섭취하기 전에는 반드시 눈과 냄새로 상태를 확인하고 공식 식품 안전 지침을 따르세요.
