# 거리 GEORI — 한국어 간판 학습 앱

한국을 방문하거나 방문할 외국인이 실제 간판 사진과 한국어 음성을 통해 여행에 필요한 단어를 익히는 Android 앱입니다. 대학 과제 제출을 위한 최종 소스 스냅샷이며, 이전 개발 저장소의 커밋 이력을 포함하지 않습니다.

## 주요 기능

- 간판 사진을 보고 뜻을 확인한 뒤 카드를 좌우로 스와이프하는 단어 학습
- 300개 단어, 단어·예문 음성 600개, 6개 주제와 34개 상황별 수업
- 진행 중인 학습 이어하기와 아직 완료하지 않은 수업 순서대로 시작하기
- 오답노트와 오래된 단어 복습, 마지막 학습일이 표시되는 단어장
- 학습한 단어 수와 주제별 성취를 보여주는 배지 11개
- 영어·일본어를 포함한 8개 언어 지원
- 매일 자정에 3개로 초기화되는 스태미나와 무한 스태미나 구매·복원 연동 코드
- 별도 앱 로그인 없이 학습 기록을 휴대폰에 저장
- 작은 화면과 큰 글자 설정을 고려한 스크롤 화면

## 실행 방법

1. Android Studio에서 이 저장소를 엽니다.
2. JDK 21과 Android SDK 36을 설치하고 Gradle 동기화를 실행합니다. 최소 지원 버전은 Android 8.0(API 26)입니다.
3. 에뮬레이터나 USB 디버깅을 허용한 Android 기기를 선택합니다.
4. `app`의 debug 빌드를 실행합니다.

`local.properties`는 Android Studio가 각 PC의 SDK 위치에 맞게 생성합니다. API 키, 서버 계정, 서명 키를 별도로 제공할 필요 없이 로컬 학습 기능을 실행할 수 있습니다. debug 서명 키는 각 개발 환경에서 자동 생성되며 이 저장소에는 포함하지 않습니다.

명령줄에서는 다음과 같이 빌드합니다.

```sh
./gradlew :app:assembleDebug
```

Windows에서는 `gradlew.bat :app:assembleDebug`를 사용할 수 있습니다.

## 구조와 테스트

Kotlin·Jetpack Compose 기반이며 도메인과 사용 사례를 Android/UI·저장소·플랫폼 구현에서 분리합니다. 포트·어댑터, 생성자 의존성 주입과 Hilt, 회귀 테스트를 사용합니다.

| 경로 | 역할 |
| --- | --- |
| `domain` | 학습·수업·스태미나 등 핵심 규칙 |
| `application` | 사용 사례와 포트 |
| `adapters` | 로컬 저장, 음성 등 외부 기능 연결 |
| `presentation` | 화면 상태와 표현 계층 |
| `app` | Android 앱 구성과 실제 화면 |
| `test-support`, `tests`, `tooling` | 테스트와 검증 도구 |
| `content` | 확장 학습 콘텐츠 |
| `prototype` | 초기 동작 기준 HTML과 자료 |
| `docs` | 요구사항, 설계와 검증 기준 |

```sh
./gradlew verifyArchitecture verifyLocalization :domain:test :application:test :presentation:testDebugUnitTest :app:assembleDebug
npm ci --ignore-scripts
npm test
npm run verify:phase1
```

Node.js 24와 JDK 21을 사용합니다. 기기 테스트는 에뮬레이터 또는 실제 Android 기기가 있어야 합니다. `prototype/index.html`은 초기 디자인 기준 자료이며, 제출 앱의 최신 UI와 기능은 Android 소스를 기준으로 확인합니다.

## 과제용 구현 범위

학습 기록은 기기에만 저장되며 앱 데이터 삭제 또는 제거 시 사라질 수 있습니다. 실제 Google Play 결제와 재설치 후 구매 복원 검증에는 개발자 등록, 상품 등록 및 Play 배포 설정이 필요합니다. 이 저장소를 내려받아 실행하는 것만으로 실제 상품이 판매되지는 않습니다. 과거 설계의 서버·로그인 어댑터와 테스트 자료는 일부 남아 있지만 현재 앱의 로그인 및 서버 동기화는 비활성화되어 있습니다.

그림·음성은 학습 기능 검토를 위한 자료입니다. 별도 오픈소스 라이선스를 부여하지 않았으며, 포함된 제3자 자료의 권리는 각 권리자에게 있습니다. 상업 배포나 재사용 전에는 권리·라이선스를 별도로 확인해야 합니다.
