# Phase 1 — HTML 기준 고정과 개발 준비

상태: 구현·검증 완료(네이티브 앱 구현 전). 일자: 2026-10-20, Asia/Seoul.

## 기준과 실행

- [구현 계획](../IMPLEMENTATION-PLAN.md)의 Phase 1만 수행했다. Gradle/Compose 앱·설치 빌드는 Phase 2에서 시작한다.
- [구현 설계](../ANDROID-IMPLEMENTATION.md)의 포트 분리 원칙에 따라 검증 판단과 파일 접근을 분리하고 `readBytes`를 주입했다. 이 Node 도구는 Android domain을 대신하지 않는다.
- [기준 manifest](../../tests/fixtures/phase1/baseline.json): HTML·콘텐츠·PRD/설계/계획·회귀 fixture·17개 사진 시트·268개 MP3 등 293개 파일의 SHA-256과 크기를 고정했다.
- [회귀 fixture](../../tests/fixtures/phase1/regressions.json): 동적 134 표시, 공개 전 평가 잠금, 8개 언어 설명, 사진 위 드래그, 첫 평가 Undo, 상세/확대의 기록 불변.
- [화면 목록](screens.md), [HTML과 Android 차이표](differences.md), [환경·외부 설정](environment.md), [브라우저 결과](../reference/html-baseline/report.json).

루트에서 Node.js 24 환경으로 실행한다.

```powershell
npm ci --ignore-scripts
npm test
npm run verify:phase1
npm run capture:phase1
```

브라우저 검사는 설치된 Edge를 사용한다. 다른 Chromium을 쓰려면 `BROWSER_EXECUTABLE`을 실행 파일 경로로 지정한다. 실행 결과는 git에서 제외한 `artifacts/phase1/`에 생성하며 고정된 기준 캡처를 자동 교체하지 않는다. 기본 검증 명령은 보관된 PNG 58장과 report·화면/언어 연결표의 무결성도 확인한다. 기준 갱신은 HTML/콘텐츠 변경 사유와 검증 증적을 확인한 뒤 manifest·캡처·문서를 함께 갱신하는 별도 변경이다.

## TDD 기록

1. 무조건 정상 판정을 내리는 검증 골격에 실패 조건 테스트를 먼저 작성했다.
2. 최초 Red: 18개 중 17개가 의도한 위반 코드를 반환하지 못해 실패, 정상 입력 1개만 통과했다. import/문법 오류가 실패 이유가 아니었다.
3. Green: 잘못된 해시·누락 파일·잘린 데이터·중복 ID·카테고리·언어·영어 카피 대체·음성/사진 매핑·화면/회귀 누락을 검출하도록 구현해 18개가 통과했다.
4. 커밋 후 [코드 리뷰](CODE-REVIEW.md)에서 검증 누락/입력 crash/UI key 누락을 재현하고 11개 회귀 테스트를 추가했다. 수정 후 총 29개가 통과한다.
5. 브라우저에서 8개 locale × 6개 회귀 = 48개 검사를 실행했다. 고정 HTML 캡처는 58장이다. 단어·예문 음성 재생/한국어 청음과 Android 테스트는 이번 단계의 실행 결과가 아니다.

캡처는 390×844 CSS px, Asia/Seoul, 초기 스크롤 위치의 HTML이다. 영어·일본어는 HTML에 존재하는 17개 화면 전체, 나머지 6개 언어는 카드·틀림 설명·단어장 대표 화면을 보관했다. 카드 공개·좌/우 피드백 6장을 추가했다. 화면 위쪽의 캡처만으로 스크롤 아래 설명을 검증했다고 간주하지 않으며 설명은 DOM 값도 대조했다.

## 다음 단계

Phase 2에서 Kotlin 모듈·Hilt·Gradle wrapper·아키텍처 검사·최소 JVM/계측 실행을 만든다. Kotlin/AGP/Gradle/JDK 호환 조합은 그 단계에서 공식 호환표를 확인해 고정한다. 현재 설치된 최신 도구 버전만으로 호환성을 추정하지 않는다. 원어민 검수·외부 계정·서명·배포 권리는 환경 문서의 미확인 상태를 유지한다.
