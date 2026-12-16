# 한국어 간판앱 — Android·Kotlin 구현 설계서

버전: **1.0 · 구현 시 준수할 설계 계약**<br>
작성일: **2026-10-20, Asia/Seoul**<br>
대상: Android 네이티브 / Kotlin / Jetpack Compose<br>
선행 문서: [PRD·SRS v2.3](PRD-SRS.md)<br>
화면 기준: [최종 HTML 프로토타입](../prototype/index.html)

## 2026-10-27 배지 설계 적용

Domain `BadgePolicy`는 활성 단어와 주제 수업의 집합, 기존 진행 wordId 집합만으로 `BadgeProgress` 11개를 계산한다. 주제 인원수·기준은 UI나 DB에 중복 구현하지 않는다. UI는 순수 도메인 결과를 표시하며 기존 catalog/학습 포트를 생성자로 주입받는 구조를 유지한다.

수업의 CARD/DETAIL→RESULT 전환에서 `StudyService`가 현재 획득 배지 중 알림을 표시하지 않은 ID를 계산하고 세션·학습 기록·알림 ID를 동일 트랜잭션으로 커밋한다. `StudyOutcome.newBadgeIds`는 성공한 명령에만 반환하며 실패·중복·오래된 owner/version에는 새 축하가 없다. 앱 재생성·데이터 재읽기·계정 전환에는 순간 축하 상태를 재생하지 않는다. Undo는 현재 진도를 복구하지만 이미 표시한 알림은 되돌리지 않고 Reset은 양쪽 모두 초기화한다.

Room v5는 `StudySessionControl.announcedBadges`에 기본값 []인 열을 추가한다. 별도 전체 학습 이력이나 배지 획득 사실 테이블은 만들지 않는다. 계정 archive에 알림 ID가 보존되고 같은 epoch의 재로그인에 복원되며 다른 계정·새 epoch에는 섞지 않는다. 사용자가 게스트 기록 가져오기를 선택하면 해당 게스트 알림 ID도 함께 합쳐 중복 축하를 막으며, 가져오지 않으면 옮기지 않는다. 기존 v1→v2→v3→v4→v5 연쇄 migration으로 기록·outbox·스태미나를 보존한다.

TDD는 비활성/알 수 없는 ID 제외, 1/10/50/100/전체 경계, 주제 중복 단어 합집합, 빈 주제 비획득, 모든 모드 공유, Again 경유 완료, Undo/Reset, 롤백·중복 알림 방지, 재로그인·재생성·재읽기, Room 저장/이전 스키마 이동, 8개 언어·주제 이동·스태미나 비차감을 포함한다. 기존 전체 코어 LINE≥95%, BRANCH≥90% 기준을 유지한다.

## 2026-10-26 스태미나 설계 적용

광고 없는 과제용 일일 스태미나는 domain의 `DailyStamina`/`StaminaPolicy`에서 0–3과 현지 날짜별 갱신을 결정한다. `StudyService`는 검증·교체 확인·후보 확인 후 새 세션과 스태미나 차감을 **같은 StudyUnitOfWork 트랜잭션**으로 커밋한다. 기존 stale/version/owner/중복 명령 차단을 유지하고 `NO_STAMINA`를 명시적 결과로 반환한다. Resume/Undo/Reset 경로는 차감·환불하지 않는다.

Room v4는 설치 단위 `DailyStamina` 단일 행을 추가하며 v3→v4 및 이전 연쇄 migration을 제공한다. 기존 세션·기록·outbox·인증 정보를 삭제하지 않는다. 로그인 전환·로그아웃·서버 epoch reset·계정 삭제 후 로컬 게스트 복귀에도 현재 설치의 스태미나를 보존한다. UI는 HomeSnapshot의 주입된 현재 시각/시간대와 도메인 정책으로 표시하며 기존 SystemStudyClock의 날짜/시간대 변경 신호로 자정 표시가 갱신된다. 앱 진입 후 첫 새 세션 생성 시 해당 날짜의 잔여량을 영속화한다.

검증은 3회 차감/4회 거부, 한국 현지 자정 경계, 빈 후보·교체 취소·중복·저장 롤백·Resume·Undo·Reset 불변, 계정 경계 보존, 실제 Room v1/v2/v3→v4와 재실행, 8개 언어 안내, 종료 경고 및 0개 이어하기를 포함한다. 광고 SDK·유료/서버 의존성을 추가하지 않는다.

## 2026-10-26 수업 확장 적용

300단어/600음성과 34개 상황별 수업은 PRD v2.1의 확장 계약을 따른다. 기존 HTML 원본은 동결하고 추가 콘텐츠를 native export에서 병합한다. `LessonDefinition`은 Android 비의존 도메인, `ContentCatalogPort.lessons()`는 출력 포트, `StudyAction.Start.lessonId`와 `StudyService`는 애플리케이션 정책, JSON/asset 로더는 어댑터, `LessonsScreen`과 `GeoriViewModel`은 표시·입력 책임을 가진다. 생성자 DI를 유지하며 서비스 로케이터·UI의 DB 직접 접근을 추가하지 않는다.

수업 선택은 최대 10개의 정확한 ID 집합을 생성한다. 같은 단어의 기존 진행·마지막 날짜·outbox를 재사용하고 UI가 학습 기록을 별도 저장하지 않는다. 알 수 없는 수업/비활성 단어/복습 모드와 수업 ID 혼합은 실패하며 기존 세션을 덮어쓰지 않는다. `lessonId`는 세션·Undo JSON의 선택 필드로 저장하며 이전 스냅샷에서 누락돼도 null로 해석한다. Room 스키마 변경 없이 기존 세션·로그인을 유지한다.

TDD로 수업 정확한 순서/공유 기록/잘못된 요청 거부를 RED→GREEN 검증한다. 도메인 수업 불변식, 로더의 참조·제목·순서 검증, 이전 JSON 호환, ViewModel 교체·취소·주제 내 다음 수업, 에뮬레이터 수업 완료·재개·8언어 재생성, 300개 사진/썸네일과 600개 MP3 해시·Android PCM 디코드 테스트를 둔다. 기존 코어 LINE ≥95%, BRANCH ≥90% 기준을 낮추거나 제외 클래스를 추가하지 않는다.

## 0. 결정 사항과 적용 범위

### 0.1 사용자 확정 사항

- Android 네이티브 앱을 Kotlin으로 구현한다.
- **헥사고날 아키텍처, 의존성 주입, TDD는 구현 의무**다. 일정 때문에 생략하거나 문서에만 남겨두지 않는다.
- 영어를 기본 설명 언어로 삼고 일본어를 핵심 지원 언어로 검수한다.
- 사용자 확인 결과 **기존 8개 언어를 유지하고 영어·일본어를 우선 검수**한다. 나머지 6개를 삭제·숨김·영어 대체하지 않는다.
- 학습 설명은 각 언어 사용자가 상황을 이해할 수 있도록 현지화한다. 단어를 기계적으로 치환한 설명을 출시하지 않는다.

### 0.2 원본과 설계의 관계

| 기준 | 식별값 |
| --- | --- |
| PRD·SRS | v2.0 / SHA-256 `fff8ef9c1fc2162ecb4590a20d9da7a469803b53f73c4d2d32de47ee84653cb7` |
| HTML | SHA-256 `5bcf1dfa856e2cc5397234440fc95c6a39b472e50b4894885d1f9db98514b4ff` |
| 콘텐츠 | 단어/사진 300개, 음성 600개, 설명 8개 언어 |
| 카테고리 | food 29 / shops 29 / transport 42 / notices 34 |
| 개발 데이터 | [콘텐츠 JSON](../prototype/assets/native-content.json) |
| 원본 리소스 | [사진·음성 묶음](RESOURCE-REFERENCE.md) |

제품 화면·학습 간격·기록 범위는 PRD를 유지한다. 이 문서는 PRD 7장의 패키지 초안을 **검증 가능한 모듈 경계·포트·어댑터로 구체화**하고, Undo/동기화의 동시성 토큰과 현지화 출판 절차를 보강한다. HTML의 시연 인증을 실제 인증으로 간주하지 않는다.

이 문서는 **설계·테스트 명세**다. 포함한 Kotlin 조각은 계약 예시이며 완성 Android 프로젝트가 아니다. 아래 테스트를 이미 Android에서 실행했다고 주장하지 않는다. 결함 예방과 회귀 검출을 출시 조건으로 만들며, 테스트 통과만으로 모든 미발견 결함이 없음을 보증하지는 않는다.

### 0.3 필수 구현 규칙

| 규칙 | 구현 의무 | 위반 시 |
| --- | --- | --- |
| R-01 | domain은 Android·Room·Hilt·Supabase·UI·문자열 리소스를 알지 못한다 | 아키텍처 검사 실패 |
| R-02 | 외부 접근은 application이 정의한 포트로만 수행한다 | 빌드/리뷰 차단 |
| R-03 | 의존성은 생성자로 명시하고 최외곽 composition root에서 조립한다 | 서비스 로케이터·숨은 전역 참조 거절 |
| R-04 | 변경할 행동의 실패 테스트를 먼저 작성하고 실패 원인을 확인한다 | TDD 증거 없는 기능 변경 반려 |
| R-05 | 평가·Undo·대기열은 원자 저장하며 버전은 되감지 않는다 | P0 테스트 실패, 출시 차단 |
| R-06 | 설명의 의미 ID와 언어별 카피를 분리하고 사람의 현지화 검수를 통과한다 | 해당 콘텐츠 배포 차단 |
| R-07 | 모든 유료/외부 서비스는 테스트 대역을 제공한다 | CI에서 실제 서비스 호출 금지 |
| R-08 | 실패·취소·재시도·경계값·프로세스 종료를 성공 경로와 함께 테스트한다 | 필수 케이스 미충족 시 병합 차단 |

## 1. 변경 경계와 모듈 구조

### 1.1 헥사고날 구조

```mermaid
flowchart LR
  UI[Compose · ViewModel 어댑터] --> IN[입력 포트 · UseCase]
  WORK[WorkManager 어댑터] --> IN
  IN --> DOMAIN[순수 Kotlin 모델 · 정책 · 상태 전이]
  IN --> OUT[출력 포트]
  ROOM[Room · DataStore 어댑터] -. 구현 .-> OUT
  NET[Auth · Sync HTTP 어댑터] -. 구현 .-> OUT
  MEDIA[Media3 · Android 플랫폼 어댑터] -. 구현 .-> OUT
  CONTENT[Asset · 현지화 카탈로그 어댑터] -. 구현 .-> OUT
  FAKE[테스트 Fake · 가상 시계] -. 구현 .-> OUT
  ROOT[app · Hilt 조립] -. 연결 .-> UI
  ROOT -. 연결 .-> ROOM
  ROOT -. 연결 .-> NET
  ROOT -. 연결 .-> MEDIA
```

실선은 코드 의존 방향, 점선 ‘구현’은 외곽 클래스가 내부 인터페이스를 구현함을 뜻한다. business core가 구체 어댑터를 import하지 않는다. HTML·DB·서버 SDK를 교체해도 학습 정책 테스트가 그대로 실행되어야 한다. 이 경계 선택은 [헥사고날 아키텍처 원문](https://alistair.cockburn.us/hexagonal-architecture)에 근거한다.

### 1.2 Gradle 모듈

| 모듈 | 종류 | 허용하는 프로젝트 의존성 | 책임 |
| --- | --- | --- | --- |
| `:domain` | Kotlin/JVM | 없음 | 값 객체, 불변 모델, 후보·복습·반복·병합 정책 |
| `:application` | Kotlin/JVM | domain | 입력/출력 포트, 트랜잭션 유스케이스, 상태 조정 |
| `:adapters:local` | Android library | application, domain | Room, DataStore, 보안 토큰 저장, 번들 import |
| `:adapters:remote` | Android library | application, domain | 인증 교환·동기화·삭제 HTTP, DTO 매핑 |
| `:adapters:platform` | Android library | application, domain | Media3, OAuth UI, Clock/locale/네트워크/생명주기 |
| `:presentation` | Android library | application, domain | Compose, ViewModel, UI 상태·현지화 렌더링·내비게이션 |
| `:app` | Android application | presentation, application, 모든 adapters | Application/Activity, Hilt 바인딩, manifest·variant |
| `:test-support` | Kotlin/JVM test fixture | application, domain | 고정 fixture, Fake 포트, 계약 테스트 도구; 테스트 의존만 허용 |

`:domain`은 Kotlin 표준 라이브러리·`java.time`만 허용한다. `:application`에는 Kotlin coroutines/Flow를 허용하지만 Android·DB·HTTP SDK 의존은 금지한다. domain/application에는 `@Inject`, `@Entity`, `@Serializable` 같은 프레임워크/직렬화 어노테이션도 두지 않는다. 경계 DTO와 Entity는 어댑터에 둔다.

모듈 안은 기능별 패키지로 나눈다. 300개 단어를 위해 단어별 클래스를 만들지 않는다. 재사용이 확인되지 않은 공통 프레임워크·제네릭 BaseRepository를 선제 도입하지 않는다.

### 1.3 자동 경계 검사

- Gradle 프로젝트 의존 그래프를 위 allowlist와 비교한다. `presentation → adapters:local` 같은 참조는 CI 실패다.
- domain/application 소스의 금지 import, 전역 Android Context, `GlobalScope`, 정적 서비스 로케이터를 정적 검사한다.
- core 프로덕션 코드의 직접 `Instant.now()/LocalDate.now()/UUID.randomUUID()`와 실제 `Dispatchers.IO` 접근을 금지하고 포트/주입 값으로 받는다.
- release dependency graph에 test-support·fake Auth·시연 OTP가 포함되면 실패한다.
- domain/application의 JVM 테스트는 Android SDK·에뮬레이터·인터넷 없이 실행되어야 한다.

## 2. 도메인 모델과 불변조건

### 2.1 주요 값·모델

```kotlin
@JvmInline value class WordId(val value: String)
@JvmInline value class SessionId(val value: String)
@JvmInline value class CommandId(val value: String)
enum class StudyMode { LEARN, REVIEW, UNSEEN, OLDEST }
enum class Rating { AGAIN, GOT }
enum class ClipKind { WORD, EXAMPLE }
enum class LocaleId { EN, JA, ZH_HANS, ZH_HANT, FIL, VI, ID, TH }

data class OwnerToken(
    val ownerId: String,
    val progressEpoch: Long,
    val generation: Long
)

data class RateCommand(
    val commandId: CommandId,
    val owner: OwnerToken,
    val sessionId: SessionId,
    val expectedSessionVersion: Long,
    val expectedWordId: WordId,
    val rating: Rating
)
```

값 객체에는 생성 시 검증을 둔다. ID는 기존 0~133의 문자열을 보존하고 정렬 때만 숫자로 비교한다. DTO/DB 값이 검증에 실패하면 명시적 매핑 오류로 반환한다. 알 수 없는 enum을 GOT으로 기본 변환하지 않는다.

도메인 모델은 `WordDefinition`, `WordProgress`, `StudyBusinessState`, `SessionWordState`, `UndoBusinessSnapshot`, `OwnerToken`, `RevisionFence`, `ContentIdentity`다. 현지화 문장과 사진 Bitmap은 학습 정책 입력에 들어가지 않는다.

### 2.2 불변조건 INV-01~INV-12

| ID | 조건 |
| --- | --- |
| INV-01 | session.selectedIds는 중복 없는 활성 단어 최대 10개 |
| INV-02 | queue에는 selectedIds의 ID만 있으며 허용한 반복 수를 넘지 않음 |
| INV-03 | 한 단어 appearances는 0~3, 최종 평가 횟수는 최대 30 |
| INV-04 | Reveal·읽기·사진 확대·음성·언어 변경은 WordProgress 불변 |
| INV-05 | stage는 0~4; AGAIN은 0, GOT은 1~4 |
| INV-06 | lastLearnedAt/rating/stage/due는 같은 평가 스냅샷 |
| INV-07 | 결과 Got+Again=실제 평가한 고유 단어 수; extra=ratings−고유 수 |
| INV-08 | owner/epoch/generation이 다른 작업은 현재 데이터에 적용 불가 |
| INV-09 | sessionVersion과 local revision fence는 성공한 변경마다 증가, Undo로 감소하지 않음 |
| INV-10 | 같은 입력/오래된 카드 입력으로 추가 평가가 일어나지 않음 |
| INV-11 | 선택한 설명 언어가 바뀌어도 wordId·복습 상태·음성의 한국어 내용 불변 |
| INV-12 | 활성 플레이어는 최대 1개, 화면/owner 변경 후 이전 콜백이 새 재생·UI를 변경하지 못함 |

### 2.3 학습 정책 함수

순수 함수로 다음을 분리한다.

| 정책 | 입력 | 출력 |
| --- | --- | --- |
| `CandidatePolicy` | mode, category, active words, progress, today | 정렬된 후보 ID |
| `RatingPolicy` | stageAtStart, hadAgain, rating, evaluationDate | stage, due |
| `QueuePolicy` | queue, currentId, appearances, rating | 새 queue·노출 횟수 |
| `StudyReducer` | business state, command, evaluation instant/date | Mutation 또는 명시적 거절 |
| `MergePolicy` | 두 진행 스냅샷, server revision 규칙 | 채택할 **전체** 스냅샷 |
| `LocaleSelectionPolicy` | 저장 선택, 기기 locale 목록, 지원 카탈로그 | 선택/제안 locale |

PRD의 +1/+3/+7/+14일, AGAIN 오늘, 두 장 뒤 재삽입, 3회 한도, 4개 mode는 그대로 유지한다. 정책 변경은 데이터 버전/ADR/fixture를 함께 바꾸는 작업이며 화면 코드의 상수만 수정하지 않는다.

### 2.4 의미 있는 오류 타입

UseCase는 `NotRevealed`, `StaleInput`, `NoCandidates`, `OwnerChanged`, `StorageFailure`, `ContentUnavailable`, `AuthenticationRequired`, `RemoteConflict`, `RateLimited`, `ClockSkew` 같은 코드와 타입화된 인자를 반환한다. domain/application은 사용자용 영어/일본어 문장을 만들지 않는다. presentation의 `UiMessageMapper`가 리소스 키와 인자로 렌더링한다. SDK exception·서버 raw message를 Toast에 그대로 출력하지 않는다.

## 3. 포트와 유스케이스

### 3.1 입력 포트

| 입력 포트 | 주요 명령 | 호출자 |
| --- | --- | --- |
| `StudyCommands` | Start, Reveal, Rate, ContinueDetail, Pause, Resume, Undo | Study/Home ViewModel |
| `StudyQueries` | ObserveHome, ObserveSession, CandidatesCount | ViewModel |
| `WordbookQueries` | Search, ObserveDetail | Wordbook ViewModel |
| `PlaybackCommands` | PlayWord, PlayExample, Stop, SetSound | 화면·생명주기 어댑터 |
| `PreferencesCommands` | ProposeLocale, SaveLocale, SetSound | 설정·온보딩 |
| `AccountCommands` | SignIn, MergeGuest, UseAccountOnly, Logout, Reset, Delete | 계정 UI |
| `SyncCommands` | RunOnce, Retry, ApplyRemote | WorkManager·수동 동기화 |

읽기 query와 변경 command를 구분한다. Query로 날짜를 갱신하는 부작용을 넣지 않는다. 모든 평가 경로는 같은 Rate 유스케이스를 호출한다.

### 3.2 출력 포트

| 포트 | 책임 | 실제 어댑터 | 테스트 대역 |
| --- | --- | --- | --- |
| `StudyUnitOfWork` | owner·session·progress·fence·Undo·Outbox 원자 읽기/쓰기 | Room | rollback 지원 InMemory UoW |
| `ContentCatalogPort` | 언어 중립 정의·버전·활성 ID | 번들+Room | FixedCatalog |
| `LearningCopyPort` | concept/scene/locale별 현지화 카피 | LocalizedCatalog | ReviewedCopyFixture |
| `SettingsPort` | 앱 설정 관찰/저장 | DataStore | InMemorySettings |
| `ClockPort` | UTC Instant와 현재 ZoneId | SystemClockAdapter | Fixed/MutableClock |
| `IdGeneratorPort` | command/session/operation ID | UUID adapter | SequenceIds |
| `AudioOutputPort` | 로컬 파일 재생·정지·이벤트 | Media3 | ControlledAudioOutput |
| `AssetIntegrityPort` | 경로·해시·디코딩 검사 | Assets adapter | fixture files |
| `IdentityLauncherPort` | Google 자격 요청·Apple OAuth UI | Android platform | Cancel/Success fixture |
| `AuthGatewayPort` | 자격 검증·OTP·토큰 교환 | Auth HTTP adapter | ScriptedAuthGateway |
| `TokenVaultPort` | 보안 토큰 보관 | Keystore adapter | InMemoryVault |
| `RemoteProgressPort` | snapshot·batch·조건부 Undo·epoch reset/delete | 서버 adapter | ScriptedRemote + HTTP test server |
| `SyncSchedulerPort` | 연결 제약 작업 예약/취소 | WorkManager | RecordingScheduler |

UI locale API·Media3 callback·Room Entity·Supabase DTO를 포트 반환값으로 노출하지 않는다. Flow는 immutable snapshot을 내보낸다. timestamp·숫자·nullable 의미는 DTO mapper의 계약 테스트로 고정한다.

### 3.3 트랜잭션 포트 예시

```kotlin
interface StudyUnitOfWork {
    suspend fun <T> transact(block: suspend StudyTransaction.() -> T): T
}

interface StudyTransaction {
    suspend fun load(owner: OwnerToken, sessionId: SessionId): StudyAggregate
    suspend fun apply(mutation: StudyMutation)
}
```

트랜잭션 안의 메서드는 domain/application 타입만 받는다. Room 어댑터는 `withTransaction` 안에서 같은 DB 스코프의 DAO만 사용한다. 이 포트에 HTTP·Player 기능은 없으므로 평가 트랜잭션에 네트워크를 끼워 넣을 수 없다.

InMemory 구현도 시작 시 deep snapshot을 만들고 실패/취소 시 롤백한다. Fake가 학습 정책을 다시 구현하지 않도록 저장·제어 역할만 맡긴다. 실제 정책은 동일 UseCase/Reducer를 호출한다. Fake와 Room에 동일한 포트 계약 테스트를 실행한다.

## 4. 의존성 주입과 생명주기

### 4.1 Hilt 조립 규칙

- Hilt는 Android 외곽에서 사용한다. core 객체는 일반 생성자를 가지고 `:app`의 `@Provides`가 조립한다.
- ViewModel은 입력 포트만 생성자 주입받는다. DAO·HTTP client·ExoPlayer를 ViewModel에 직접 주입하지 않는다.
- SDK instance·Room DB·HTTP client·AudioOutput은 app scope, 화면 상태는 ViewModel scope, 평가 트랜잭션은 호출 단위다.
- core 서비스가 Android Activity/Composable을 참조하거나 app scope 객체가 Activity를 잡지 않게 한다.
- `@Provides`/`@Binds`와 qualifier를 사용한다. 런타임 `if (test)` 분기, 전역 container.get, 싱글턴 임의 접근으로 테스트 대역을 고르지 않는다.

```kotlin
@Module
@InstallIn(SingletonComponent::class)
object StudyComposition {
    @Provides
    fun studyCommands(
        store: StudyUnitOfWork,
        clock: ClockPort,
        ids: IdGeneratorPort,
        catalog: ContentCatalogPort
    ): StudyCommands = StudyService(store, clock, ids, catalog)
}
```

위 코드는 조립 형태의 예시다. 실제 UseCase 구현 전에 해당 계약의 실패 테스트를 작성한다. Hilt 사용과 교체 방식은 [공식 DI 안내](https://developer.android.com/training/dependency-injection/hilt-android), [Hilt 테스트 안내](https://developer.android.com/training/dependency-injection/hilt-testing)를 따른다.

### 4.2 환경별 교체

| 환경 | Auth/Remote | Clock·Player | 데이터 |
| --- | --- | --- | --- |
| domain/application JVM test | Fake port | 가상 시계·제어 callback | 고정 fixture |
| adapter contract test | 실제 mapper+테스트 HTTP/DB | 제어 가능한 플랫폼 래퍼 | 임시 DB·응답 fixture |
| UI test | Fake 입력/출력 포트, Hilt test binding | 가상 시간·제어 Player | owner·언어별 독립 seed |
| staging | 실제 테스트 서버·인증 계정 | 실제 플랫폼 | 테스트 전용 owner |
| release | 실제 검증 서버 | 실제 플랫폼 | 승인 콘텐츠·비밀 없는 config |

테스트에서는 `@TestInstallIn` 등으로 모듈을 교체한다. 테스트 클래스 하나의 대역이 다른 테스트에 누수되지 않도록 매 테스트 새 DB·새 Scope·고정 Clock을 만든다. 실제 Typecast·이메일·유료 API는 CI에서 호출하지 않는다.

## 5. 평가·Undo의 원자성과 경쟁 조건

### 5.1 단일 평가 시퀀스

```mermaid
sequenceDiagram
  participant U as ViewModel
  participant A as StudyCommands
  participant D as 순수 Reducer
  participant R as Room UoW
  U->>A: Rate(owner, session, expectedVersion, wordId, commandId)
  A->>R: transact
  R-->>A: 일관된 aggregate
  A->>A: owner·version·word·revealed 검증
  A->>D: reduce(snapshot, rating, clock)
  D-->>A: 비즈니스 mutation
  A->>R: progress·session·Undo·fence·Outbox 저장
  R-->>A: commit
  A-->>U: 결과 / DB Flow 상태
```

Mutex는 빠른 UI 중복을 줄이는 보조 수단이다. 최종 안전성은 트랜잭션 안에서 owner token·현재 wordId·revealed·sessionVersion을 재검사하는 데서 얻는다. DB 커밋 이후 UI 응답이 취소되어도 같은 command가 다시 적용되지 않아야 한다.

### 5.2 Undo에서 되감으면 안 되는 값

**Undo는 학습 비즈니스 상태만 복원한다. 동시성 토큰을 복원하지 않는다.**

예: sessionVersion 7에서 GOT 적용→8, Undo→9다. queue·stage·날짜는 7 시점의 의미로 돌아가지만 version을 7로 낮추지 않는다. 지연된 `expectedVersion=7` 입력은 계속 오래된 입력으로 거절된다.

- `UndoBusinessSnapshot`에 queue·세션 집계·이전 progress를 넣고 version·owner generation·epoch·command 제어 메타데이터는 넣지 않는다. 타입으로 분리해 실수 복원을 막는다.
- 최근 commandId/처리 revision만 임시 보관한다. 같은 최신 command의 재호출은 재적용하지 않고 현재 상태를 반환할 수 있다. 오래된 command는 version 검사로 거절한다. 전체 학습 이벤트 로그를 만들지 않는다.
- 미학습의 첫 평가를 Undo하면 WordProgress 행을 제거한다. **RevisionFence 행은 유지·증가**시켜 늦게 온 ACK가 삭제된 학습을 되살리지 못하게 한다.
- 새 세션/owner 변경/reset은 새로운 sessionId·generation/epoch를 사용한다. 이전 화면의 callback·오래된 명령은 실패해야 한다.

### 5.3 DB 제어 메타데이터

PRD의 논리 진행 모델을 다음 물리 테이블로 보강한다.

| 테이블 | 역할 |
| --- | --- |
| WordProgress | 사용자의 최신 rating/stage/last/due, 행 없음은 미학습 |
| WordRevisionFence | ownerId+wordId의 localVersion/serverRevision/epoch; progress가 없어도 유지 |
| StudySessionControl | 단조 sessionVersion, 최근 commandId, owner token |
| UndoBusinessSnapshot | 직전 평가 전 비즈니스 값만, 1개 |
| SyncOutbox | 미확정 전송과 의존성, ACK 후 정리 |

이 제어 정보는 과거 학습 시각 목록이 아니다. `localVersion`은 fence를 단일 진실로 두고 progress 조회 모델에 조합한다. 같은 값을 두 테이블에서 독립 증가시키지 않는다. Room migration은 이전 구조의 localVersion을 fence로 옮긴다.

### 5.4 실패 지점

`progress 저장 후/session 저장 전`, `Undo 저장 후/Outbox 저장 전`, `commit 직전 취소`, `commit 직후 UI 응답 유실`, `두 입력 동시 도착`을 각각 결함 주입한다. 커밋 전 실패는 완전 롤백, 커밋 후 재호출은 추가 평가 없음이 기대값이다. DB 실패를 성공 애니메이션만으로 가리지 않는다.

## 6. 동기화·계정 경계

### 6.1 버전과 응답 적용

요청 시작 때 `(ownerId, epoch, generation, wordId, localVersion)`을 캡처한다. 응답 적용 직전에 다시 검사한다. 계정 변경·삭제·reset으로 token이 달라졌다면 응답이 성공이어도 이전 데이터를 현재 owner에 쓰지 않는다.

네트워크 DTO와 domain snapshot은 별도다. 서버 revision은 localVersion과 비교하거나 같은 카운터처럼 더하지 않는다. 서버 충돌 정책은 최신 유효 lastLearnedAt의 전체 스냅샷 채택이다. 동률은 서버 유지, 서버보다 5분 초과 미래 시각은 ClockSkew다.

### 6.2 전송과 Undo

- 단어별 Outbox를 직렬 처리하고 다른 단어는 안전한 범위에서 병렬 처리할 수 있다.
- 미전송 UPSERT는 최신 상태로 합친다. 전송 중 작업은 바꾸지 않고 후속 작업이 `dependsOn`을 참조한다.
- 전송 중인 첫 평가를 Undo해 미학습으로 돌아가면, ACK를 기다리는 조건부 UNDO를 추가한다. 오래된 ACK는 UI progress를 다시 만들지 않는다.
- ACK의 localVersion이 현재 fence보다 작으면 최신 로컬 스냅샷을 덮어쓰지 않는다. 서버 revision과 의존 작업 처리만 조정한다.
- 원격에서 이미 다른 기기가 수정한 revision은 UNDO CAS가 실패해야 한다. 서버 최신 상태로 수렴하고 현지화된 설명을 보인다.
- 네트워크 timeout은 동일 operationId로 재전송한다. 새 ID를 만들어 같은 평가를 두 번 전송하지 않는다.
- 401 refresh는 동시에 한 번만 수행한다. 429는 Retry-After를 존중하고 5xx는 backoff, 403/422는 무한 재시도하지 않는다.

### 6.3 실제 인증과 전환

Google/Apple UI는 플랫폼 어댑터, 자격 검증/OTP는 remote 어댑터로 분리한다. UI 취소는 정상 취소 결과다. 실제 인증 성공과 게스트 병합 완료를 구분한다. 병합 실패 시 게스트 데이터·선택을 보존한다.

계정 초기화는 서버 epoch 성공 후 로컬 원자 전환, 계정 삭제는 실제 서버 삭제 후 로컬 정리다. 로그아웃은 guest 공간으로 전환하고 이전 계정의 작업이 guest DB 상태를 바꾸지 못하도록 generation을 올린다. 별도 owner로 보관된 대기 작업은 해당 계정 재인증 전에는 전송하지 않는다.

## 7. Compose·제스처·오디오 설계

### 7.1 상태와 일회성 효과

`UiState`는 immutable이고 `StateFlow`로 관찰한다. navigation/snackbar는 event ID를 가진 효과로 전달해 재구성/회전 때 중복 수행하지 않는다. process 복구 시 DB 세션 phase를 기준으로 화면을 정하고 이전 Play 이벤트를 재생하지 않는다.

route에는 wordId/sessionId/returnRoute만 전달한다. 큰 콘텐츠 객체·HTML·Bitmap·토큰을 navigation argument로 넘기지 않는다. 검색/필터/scroll은 Saveable, 진행은 Room, 설정은 DataStore가 기준이다.

### 7.1.1 화면과 상태 소유권

모든 화면은 PRD S00~S17의 내용·순서를 따른다. `Loading/Ready/Empty/Error` 중 적용 가능한 상태를 명시하고, Error에는 사용자 언어의 설명과 재시도/복귀를 제공한다. 네트워크 로딩이 로컬 학습 화면 전체를 막지 않는다.

| 화면 | 상태 소유자 · 입력 | 핵심 행동과 복원 |
| --- | --- | --- |
| S00 시작 | Bootstrap VM · catalog/settings/account | 번들 검증·DB 이행 후 복원 route 결정; 실패 재시도 |
| S01 최초 언어 | Locale VM · Preferences | 8개 제안·선택; 저장 후 안내 |
| S02 안내 | Onboarding VM · Settings | 공개→평가·좌우 의미 안내; 완료 플래그 저장 |
| S03 홈 | Home VM · StudyQueries | 4가지 모드·카테고리별 실제 후보 수·동적 진행; 새 세션/재개 |
| S04 학습 카드 | Study VM · StudyCommands/Queries | 공개·평가·Undo; DB phase가 복원 기준 |
| S05 다시 학습 설명 | 동일 Study VM · LearningCopy | 상세 뜻·예문·읽기 보조·음성; Continue는 무평가 |
| S06 확대 | Photo VM 또는 route state | 1~3배·닫기; caller route와 공개 상태 보존 |
| S07 결과 | Result VM · StudyQueries | 고유 단어 집계·추가 반복; 원래 방식으로 계속 |
| S08 단어장 | Wordbook VM · WordbookQueries | 한국어/로마자/뜻 검색·필터·마지막 날짜; query와 scroll 복원 |
| S09 단어 상세 | Detail VM · WordbookQueries | 사진·설명·발음·예문·마지막 날짜; 보기로 진행 변경 금지 |
| S10 로그인 | Auth VM · AccountCommands | Google/Apple/email; 실제 성공·취소·실패 분리 |
| S11 이메일 | 동일 Auth VM | 이메일 검증 후 코드 요청; 중복 요청 잠금 |
| S12 코드 | 동일 Auth VM | 서버 만료·재전송 제한·입력 오류; 코드 로그 금지 |
| S13 게스트 연결 | Merge VM · AccountCommands | 병합 또는 계정만 사용; 완료 전 guest 원본 보존 |
| S14 설정 | Settings VM · Preferences/Account | 언어·소리·초기화·출처; 파괴적 동작 확인 |
| S15 계정 | Account VM · Account/Sync | 인증 상태·동기화·로그아웃·삭제; 실패 후 재시도 |
| S16 언어 변경 | Locale VM · Preferences | 현재 단어 유지; 늦은 이전 언어 조회 무효화 |
| S17 출처 | Sources VM · ContentCatalog | 합성 사진·음성 제작자·URL·이용 조건을 offline 표시 |

Auth VM의 코드 입력 같은 민감 상태는 저장 가능한 일반 화면 상태와 구분한다. OTP/토큰을 SavedStateHandle에 영속 저장하지 않는다. 확대 배율처럼 휘발 상태를 학습 DB에 쌓지 않는다. confirmation은 UI가 관리하고, 최종 데이터 변경은 같은 입력 포트의 owner/version 검증을 거친다.

### 7.2 제스처 어댑터

- `GestureDecision`은 `TapPhoto/HorizontalDrag/VerticalScroll/Cancel/BelowThreshold`다. 화면 좌표를 dp로 환산한 뒤 테스트 가능한 판정기로 처리한다.
- 사진의 탭과 드래그를 하나의 입력 흐름에서 조정한다. 중첩 full-size Button이 drag를 무시하게 만들지 않는다.
- 답 공개 전에는 중립 안내, 공개 후 오른쪽 초록 체크·Got it, 왼쪽 주황 반복·Review again이다. 라벨은 사용자 언어다.
- 임계값 20%, 최소 56·최대 90dp, 수평 우세 1.15, 최대 표시 이동 160dp는 PRD와 일치시킨다.
- 드래그 취소·짧은 이동·수직 이동은 Rate를 호출하지 않는다. commit 한 번 뒤 늦은 pointer-up이 추가 Rate나 확대를 만들지 않는다.
- TalkBack action·평가 버튼도 같은 RateCommand를 사용한다. 색만으로 의미를 전달하지 않는다.

### 7.3 단일 재생 조정기

`PlaybackCoordinator`가 요청 번호와 `(wordId, kind)`를 갖고 `AudioOutputPort`를 제어한다. 실제 Media3는 이 포트 구현이다. 요청 A 후 B를 재생했을 때 A의 ended/error가 도착해도 B를 중단하지 않는다.

화면 전환·owner 변경·mute·백그라운드·포커스 상실·이어폰 분리는 Stop 입력이다. 재생 상태를 progress에 쓰지 않는다. 단어와 예문의 파일 참조는 content manifest에서 읽으며, 런타임 TTS API·브라우저 TTS·자동 재생은 없다.

600개 로컬 파일의 해시·디코딩 검사는 자동화한다. 자연스러운 한국어 발음과 억양은 별도 청음 검수다. 무료 Typecast 음성의 비상업용·출처 조건은 PRD를 유지하며 키를 APK에 넣지 않는다.

## 8. 다국어와 문화에 맞는 학습 설명

### 8.1 의미와 표현의 분리

지원 locale은 `zh-Hans, ja, zh-Hant, en, fil, vi, id, th` 8개를 유지한다. 영어는 기본 설명 언어이며 영어·일본어를 우선 정밀 검수한다. 단말 언어가 미지원이면 영어를 제안하고 사용자가 선택한 언어를 우선한다. 사용자 선택과 Android 앱별 언어 설정의 변경은 하나의 locale 상태로 수렴시킨다.

한국어 원어의 **의미·사용 장면**을 `ConceptDefinition`으로 정의한다. 기본 conceptId는 wordId에 대응하며 다의어는 sceneId로 구분한다. 한국어 학습 목표, 실제 사용 장소, 포함/제외 의미, 오해 주의점을 원천 정보로 유지한다. 영어 설명을 일본어로 연쇄 번역하지 않고 각 언어의 작성자가 같은 의미 정의와 사진을 보고 설명한다.

- UI 문구: 안정적인 key + 타입이 있는 매개변수 + 언어별 복수형/날짜 포맷. 문장 조각을 이어 붙이지 않는다.
- 학습 콘텐츠: `(conceptId, sceneId, locale, conceptVersion, localeRevision)`로 조회한다. 뜻·설명·예문 해설은 하나의 검수된 묶음이다.
- 한국어 단어·한국어 예문·읽기 표기·한국어 음성은 학습 대상 데이터다. UI 언어가 바뀌어도 한국어를 다른 나라 단어로 치환하지 않는다.
- domain에 Android resource ID, Context, 번역된 오류 문장을 넣지 않는다. `LearningCopyPort`와 UI formatter가 표시를 담당한다.

### 8.2 작성 예시와 금지할 오해

아래는 작성 방향의 예이며 사람의 검수를 이미 통과한 출판 카피라는 뜻은 아니다.

| 한국어 | 영어 방향 | 일본어 방향 | 지켜야 할 의미 |
| --- | --- | --- | --- |
| 분식 | Korean snack-shop food; examples such as tteokbokki | 韓国の軽食。トッポッキなどを扱う店 | 밀가루 음식만을 뜻한다고 설명하지 않음 |
| 포장 | To go / Takeaway | 持ち帰り | 식당에서는 음식의 테이크아웃 의미 |
| 셀프 | Self-service; collect water or utensils yourself when indicated | セルフサービス。表示に応じて水や食器を自分で取ります | 모든 가게의 모든 서비스가 셀프라고 일반화하지 않음 |
| 계산대 | Checkout / Cashier | レジ | calculation stand, 計算台 같은 기계적 치환 금지 |
| 번호표 | Queue ticket; take a number and wait | 整理券。番号を取って順番を待ちます | 승차권과 구별 |
| 준비 중 | Not serving yet / Service temporarily paused, depending on context | 準備中。営業開始前や一時的に対応を止めている状態 | 하루 종일 휴무라고 단정하지 않음 |
| 세금 환급 | Tax refund | 税金の払い戻し | 상품 반품·일반 환불·면세 구매와 구별 |

Exit/出口처럼 관용적으로 정확한 대응어는 그대로 쓴다. 직역 금지는 자연스러운 표준어를 억지로 바꾸라는 뜻이 아니라, 원문 구조를 기계적으로 옮겨 이해를 해치지 말라는 원칙이다. 영어는 특정 국가의 속어에 기대지 않는 쉬운 표현, 일본어 설명은 간결하고 자연스러운 です・ます체를 기본으로 한다. 한국 음식은 외국 음식과 동일하다고 바꾸지 않으며 한국의 원화·가게 이용 맥락을 보존한다. 같은 언어 사용자 모두에게 동일한 문화 경험이 있다고 가정하지 않는다.

### 8.3 현지화 출판 계약

`DRAFT → LINGUISTIC_REVIEWED → KOREAN_SEMANTICS_APPROVED → PUBLISHED` 상태와 작성자·언어 검수자·한국어 의미 검수자·검수 버전·시각을 저장한다. 의미 버전이 바뀌면 관련 locale을 재검수 대상으로 돌린다. 기존 HTML 문구는 가져올 때 DRAFT이며 자동으로 승인하지 않는다.

8개 언어 모두 필드 완전성·안전 관련 의미·잘못된 안내 여부를 검수한다. 영어·일본어는 먼저 전체 300개를 집중 검수하고, 다른 6개도 출시 전 해당 언어 검수자의 승인을 받는다. 우선순위가 낮다는 이유로 영어 설명으로 대체하지 않는다. 원어민 또는 동등한 언어 역량 검수자가 의미 정확성·상황 이해·자연스러움·초급자 접근성을 각각 5점 중 4점 이상 평가하고 치명적 의미 오류는 0건이어야 한다. 의료·안전·결제 안내는 근거 없는 보장을 넣지 않는다. 자동 검사나 LLM 검토만으로 문화 적합성을 승인하지 않는다.

검수용 레코드에는 원문/사진/의미 정의/8개 카피/검수 의견을 함께 보여 준다. 일본어 리뷰는 영어와 같은 문장 구조인지가 아니라 같은 상황을 정확하게 이해시키는지 평가한다. 변경 diff와 승인 이력을 콘텐츠 제작 저장소에 남기며 사용자 학습 기록과 혼합하지 않는다.

### 8.4 실행 시 일관성

언어 변경은 `flatMapLatest` 또는 localeGeneration으로 오래된 조회 결과를 무효화한다. 같은 wordId를 유지하고 진행·음성·세션 순서는 바꾸지 않는다. 긴 문장은 줄바꿈·스크롤을 허용하고 글자 축소로 숨기지 않는다. 날짜·수량·접근성 라벨·오류·다시 학습 설명도 선택한 언어로 표시한다.

지원 언어의 필수 카피 누락은 빌드 단계에서 실패한다. 손상된 설치 등 실행 오류에서는 해당 언어의 오류 화면과 복구 동작을 표시한다. 학습 설명 일부를 조용히 영어로 섞는 fallback은 금지한다. 미지원 단말 언어에서 초기 기본 언어를 고르는 정책과 콘텐츠 누락 처리는 별개다.

## 9. TDD와 테스트 실행 계약

### 9.1 변경마다 Red → Green → Refactor

1. 수용 조건과 이 문서의 케이스 ID를 선택하고 실제 정책/UseCase를 호출하는 실패 테스트를 먼저 만든다.
2. 변경 전 테스트가 의도한 이유로 실패한 결과를 확인한다. 문법 오류·환경 장애만으로 Red를 인정하지 않는다.
3. 최소 구현으로 통과시킨 뒤 포트와 책임을 정리한다. Refactor 후 관련 테스트를 다시 실행한다.
4. 버그 수정은 재현 테스트를 먼저 추가한다. PR에 케이스 ID, Red 실패 요지, Green 결과, 새 판단 사항을 기록한다.

행동이 바뀌는 작업에서 먼저 구현하고 사후 테스트만 추가한 것을 TDD로 인정하지 않는다. 정적 에셋/문구 변경은 콘텐츠 계약 검사와 언어 검수로 검증한다. 단순 getter를 위한 형식적 테스트 대신 정책·경계·관찰 가능한 결과를 확인한다.

### 9.2 테스트 층과 대역

| 층 | 도구/실행 위치 | 검증 |
| --- | --- | --- |
| domain/application | Kotlin JVM, JUnit 5, kotlinx-coroutines-test | 실제 정책과 UseCase, 고정 Clock/ID, port Fake |
| 어댑터 계약 | JVM HTTP test server 및 Android Room 계측 | Fake/실제 구현의 공통 계약, DTO, transaction, 오류 변환 |
| UI | AndroidJUnit4, Compose UI test | semantics 기반 사용자 행동·접근성·복원 |
| 플랫폼 | 실제/에뮬레이터 Android | Media3, 포커스, lifecycle, DB migration, OAuth callback |
| 콘텐츠/현지화 | 빌드 검사 + 사람 검수 | 300개/600개/8개, 의미·권리·문화 적합성 |
| staging 종단 | 전용 테스트 계정/백엔드 | 실제 인증·RLS·병합·충돌·계정 삭제 |

버전은 프로젝트 생성 시 공식 호환표와 안정 릴리스 기준으로 고정하고 lock/version catalog에 남긴다. domain의 JUnit 5와 Android 계측의 AndroidJUnit4를 무작정 같은 runner로 묶지 않는다. `runTest`의 가상 시간·기본 단일 스레드 실행은 실제 병렬 안전성의 증거가 아니다. 별도 Room 병렬 writer/동기화 테스트에서 barrier로 순서를 통제하고 실제 경쟁을 만든다.

실제 정책을 Fake로 대체하지 않는다. Fake 저장소와 Room에 동일한 계약 테스트를 적용한다. 시스템 시간·랜덤 ID·네트워크·미디어만 포트로 제어하며 테스트에 실제 sleep·유료 TTS·개인 계정·운영 데이터는 사용하지 않는다. 테스트 실패 seed와 입력 시퀀스를 보존해 재현한다.

### 9.3 생성·회귀·변이 검사

- 경계값 0/1/9/10/11개, 날짜 전후, stage 0~4, 등장 1~3회를 명시 예제로 검사한다.
- 고정 seed로 최소 1,000개 행동 시퀀스를 생성해 Rate/Undo/Resume/locale 변경 뒤 INV-01~12를 검사한다. 실패 시 최소 재현 시퀀스를 보존한다.
- HTML에서 추출한 대표 시나리오를 회귀 fixture로 사용하되 기대값은 PRD의 규칙에서 독립적으로 작성한다. HTML 버그까지 정답으로 복제하지 않는다.
- 핵심 정책의 line coverage 95% 이상, branch 90% 이상을 기본 기준으로 한다. 예외는 사유와 대체 검증을 리뷰 기록에 남긴다. 수치만으로 통과시키지 않는다.
- 아래 MUT 케이스의 변이 12개는 전부 검출되어야 한다. 자동 변이 도구 또는 재현 가능한 패치 harness로 한 번에 하나만 주입하고 테스트 실패를 확인한다. 원복 확인 후 다음 변이를 실행한다.

## 10. 빌드·출시·변경 관리

### 10.1 필수 파이프라인

`의존성/금지 import 검사 → JVM 정책·UseCase → 계약/DTO → Room migration·Compose 계측 → 콘텐츠·현지화 → staging → release 승인` 순으로 운영한다. 독립 작업은 병렬화할 수 있지만 앞 단계 실패를 무시하지 않는다.

- 모든 P0/P1 자동 테스트 통과, P0/P1 수동 검수 승인, 미해결 치명/높음 결함 0건을 출시 조건으로 한다. P2 미완료는 영향·담당자·기한을 명시해 승인한다.
- 실패를 숨기는 무조건 재시도는 금지한다. P0/P1 flaky 테스트를 격리 목록으로 보내 출시를 통과시키지 않는다.
- minSdk 26, 중간 API, target/compile 36 기준 환경을 검증하고 최소/최신 지원 환경의 기기·OS·locale·글꼴 크기·빌드 ID를 기록한다. target 변경 시 공식 배포 요건을 다시 확인한다.
- release artifact에서 시연 OTP `111111`, 가짜 로그인/동기화, 데모 툴바, API secret, 개인정보 로그를 검사한다. 백엔드 URL·공개 설정과 비밀키를 구분한다.
- 서명 빌드·staging RLS·음성/사진 배포 권리·개인정보 처리 고지·8개 언어 승인이 완료되어야 배포한다. 이 문서 작성으로 승인된 것으로 간주하지 않는다.

### 10.2 변경 영향표

| 변경 | 바꿀 영역 | 유지되어야 하는 계약 | 필수 확인 |
| --- | --- | --- | --- |
| 음성 제공사 교체 | AudioOutput/asset 제작 어댑터·manifest | Playback 입력, wordId/kind, 정지 규칙 | AUD/CNT/권리 검수 |
| 백엔드 교체 | remote DTO/adapter·조립 | owner/version/멱등성·동기화 포트 | SYN/AUT/SEC 계약 |
| 언어 추가 | UI resource·LearningCopy·검수 catalog | conceptId·한국어 음성·진행 | LOC/CUL + UI 길이 |
| 135번째 단어 | content manifest·asset | 안정 ID·기존 progress | CNT/SEL/동적 개수 |
| 학습 간격 변경 | domain 정책 + 정책 버전 | 과거 기록 해석 명시 | STG/DB + 마이그레이션 결정 |
| 화면 재배치 | presentation | UseCase 입력·원자 저장 | GST/LIF/접근성 |

### 10.3 주요 결정 기록

ADR-01: WebView 대신 Compose 네이티브. ADR-02: 핵심과 외부를 별도 모듈로 격리. ADR-03: Hilt는 외곽 조립에만 사용. ADR-04: 진행은 최신 스냅샷, 사용자 전체 학습 이력은 저장하지 않음. ADR-05: 버전/fence는 Undo로 되감지 않음. ADR-06: 번역 문자열과 의미 정의 분리, 8개 유지·영어/일본어 우선 검수. ADR-07: 앱은 로컬 MP3 재생, 런타임 TTS 생성 제외. ADR-08: 원격 정책에 맞는 실제 인증/계정 경계 적용.

ADR을 바꾸면 이유·대안·데이터 이행·테스트 영향을 기록하고 PRD와 이 문서를 함께 갱신한다. 콘텐츠 schemaVersion과 DB schemaVersion은 독립 관리하며, 새 콘텐츠 버전을 받아도 wordId를 재사용하지 않는다. 삭제/비활성 단어의 기존 진행은 자동으로 다른 단어에 연결하지 않는다.

## 11. 구현 순서와 완료 조건

1. **순수 정책 세로 단면:** 후보 선택→세션→평가→Undo를 JVM에서 TDD로 완성. 전체 불변식과 변이 검사 통과.
2. **로컬 영속화:** 동일 계약을 Room에 적용하고 프로세스 종료/버전 상승/최초 평가 Undo를 검증. offline 학습 완료 가능.
3. **학습 화면:** 실제 포트에 Compose 연결. 공개 전 잠금·스와이프·접근성 버튼·상세·결과·재개 완성.
4. **단어장·설정·음성:** 동적 총개수, 마지막 학습일, 전체 asset, 중단/복원 규칙 검증.
5. **8개 언어:** 전 화면·학습 설명 완전성 검사, 영어/일본어 우선 사람 검수, 다른 6개 승인.
6. **계정·동기화:** 실제 staging 인증부터 시작해 guest 병합·오프라인 재전송·Undo 충돌·소유자 변경 검증.
7. **출시 검증:** 계측·성능·접근성·권리 검수·P0/P1 전체 승인. 테스트 보고서에 명세 케이스를 실제 실행 결과와 연결.

각 단면은 실패 테스트→최소 구현→리팩터링→실제 어댑터 검증 순으로 끝낸다. UI 완성 후 핵심 규칙을 사후 연결하는 순서로 진행하지 않는다.

## 12. 테스트 케이스 명세

[기계 판독용 테스트 목록](test-cases.json)은 아래 표와 같은 케이스다. 모든 케이스의 현재 상태는 **명세 작성 / 미구현·미실행**이다. 아래 Given/When/Then은 기대 행동이며 실제 통과 결과가 아니다. P0는 데이터·인증·진행 무결성, P1은 필수 제품 동작, P2는 보조 품질을 뜻한다. 수동 언어·청음 검수도 CI에서 승인 증적을 확인한다.

총 **136개** 케이스. 각 분류의 실행 층은 JSON에 명시한다.

### 요구사항 추적표

| PRD 요구사항 | 연결 테스트 분류 |
| --- | --- |
| FR-01 | LOC, ACC |
| FR-02 | CUL, CNT |
| FR-03 | CNT |
| FR-04 | SEL |
| FR-05 | SEL |
| FR-06 | SEL, ACC |
| FR-07 | SEL |
| FR-08 | GST |
| FR-09 | GST |
| FR-10 | STG, MUT |
| FR-11 | LOC, CUL, ACC |
| FR-12 | STG |
| FR-13 | UND, DB, MUT |
| FR-14 | DB, LIF |
| FR-15 | STG, ACC |
| FR-16 | ACC |
| FR-17 | DB, ACC |
| FR-18 | GST, ACC |
| FR-19 | AUD, LIF |
| FR-20 | LOC, MUT |
| FR-21 | AUT, SEC |
| FR-22 | AUT, ACC |
| FR-23 | SYN, SEC, MUT |
| FR-24 | SYN, AUT, SEC, ACC |
| FR-25 | CNT, ACC |
| FR-26 | UND, DB, LIF |

### AR — 모듈·주입 계약

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| AR-01 · P0 — 핵심 Android 격리 | domain/application 모듈 | 의존 그래프 검사 | domain에 Android 의존이 없고 application은 승인된 coroutines 외 외부 SDK를 참조하지 않는다 |
| AR-02 · P0 — UI 저장소 우회 금지 | presentation 소스 | 금지 import 검사 | Room·Supabase·구체 adapter 직접 참조는 빌드 실패한다 |
| AR-03 · P1 — 생성자 교체 가능성 | 동일 UseCase | Clock/저장 포트를 Fake로 주입 | 실제 디스크·네트워크 없이 동일 계약을 실행한다 |
| AR-04 · P0 — 전역 상태 금지 | 전체 핵심 소스 | 서비스 로케이터·GlobalScope 검사 | 숨은 외부 접근과 전역 작업 생성이 검출된다 |
| AR-05 · P1 — DI release 구성 | release graph | 앱 생성 | 모든 입력 포트가 실제 구현으로 연결되고 Fake 인증이 없다 |
| AR-06 · P1 — DI test 구성 | Hilt test graph | 저장·오디오 대역 교체 | 운영 어댑터가 호출되지 않는다 |
| AR-07 · P0 — 모듈 순환 금지 | 전체 Gradle graph | 방향 allowlist 검사 | 순환 또는 역방향 참조는 실패한다 |
| AR-08 · P1 — 오류의 언어 중립성 | 서버 오류 코드 | UseCase 실패 반환 | 안정적인 typed error이고 raw SDK 문장·Context가 없다 |

### SEL — 후보 선택

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| SEL-01 · P1 — 후보 경계 수 | 후보 0/1/9/10/11개 | 세션 생성 | 선택 개수는 각각 0/1/9/10/10이며 중복이 없다 |
| SEL-02 · P1 — 기본 학습 우선순위 | 기한 경과·오늘·미학습·미래 단어 | learn 선택 | 기한 오름차순 후 미학습으로 채우고 미래 학습 단어는 제외한다 |
| SEL-03 · P1 — 기한 동률 | dueDate가 같은 단어 | 후보 정렬 | difficultyOrder 다음 숫자 ID로 결정적 정렬한다 |
| SEL-04 · P1 — 미학습 전용 | lastStudiedAt 유무 혼합 | unseen 선택 | 유효한 마지막 학습 시각이 없는 단어만 선택한다 |
| SEL-05 · P1 — 오래된 단어 | 미래 due를 가진 과거 학습 단어 포함 | oldest 선택 | 미학습을 제외하고 마지막 학습 시각 오름차순으로 포함한다 |
| SEL-06 · P1 — 복습 전용 | 어제·오늘·내일 due | review 선택 | 어제와 오늘만 포함한다 |
| SEL-07 · P1 — 카테고리와 개수 | 전체 300개·필터 적용 | 모드별 개수와 세션 조회 | 표시 개수는 cap 전 후보 수이며 세션은 선택 카테고리 최대 10개다 |
| SEL-08 · P1 — 비활성 ID | 진행에만 남은 비활성 단어 | 후보와 총개수 계산 | 활성 카탈로그 기준이며 알 수 없는 ID가 화면에 나타나지 않는다 |

### STG — 단계·대기열

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| STG-01 · P0 — 단계별 간격 | 평가일 2026-10-15·시작 stage 0/1/2/3/4 | 각 GOT | stage 1/2/3/4/4, due 10-16/10-18/10-22/10-29/10-29다 |
| STG-02 · P0 — AGAIN 초기화 | 시작 stage 3 | AGAIN | stage 0·due 2026-10-15이고 상세 phase로 간다 |
| STG-03 · P0 — 틀린 뒤 정답 | stage 3에서 AGAIN 이력 | 같은 세션 GOT | stage 1·due 10-16로 저장한다 |
| STG-04 · P0 — 세션 중복 상승 금지 | 이미 GOT한 단어 | 허용된 재등장 평가 | 세션 시작 기준 한 단계 이상 추가 상승하지 않는다 |
| STG-05 · P1 — 두 장 뒤 삽입 | 뒤에 다른 카드 3장 | AGAIN | 다른 두 장 다음에 재등장한다 |
| STG-06 · P1 — 짧은 대기열 삽입 | 남은 카드 0장 또는 1장 | AGAIN | 대기열 끝에 삽입하고 마지막 상세 화면도 표시한다 |
| STG-07 · P0 — 등장 상한 | 단어가 세 번째 등장 | AGAIN | 네 번째로 삽입하지 않으며 최대 10단어 세션 평가 수는 30을 넘지 않는다 |
| STG-08 · P0 — 결과 집계 | 반복·정답 혼합 세션 완료 | 결과 조회 | 선택한 고유 단어 기준 합계가 일치하고 반복 등장으로 부풀지 않는다 |

### UND — Undo·원자성·경쟁

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| UND-01 · P0 — 첫 평가 취소 | 진행 행이 없던 단어 평가 | Undo | 진행 행은 삭제되고 세션·대기열은 이전 상태, 카드는 공개 상태다 |
| UND-02 · P0 — 버전 비복원 | sessionVersion 7에서 평가 후 8 | Undo | 사업 상태는 돌아가되 sessionVersion은 9가 된다 |
| UND-03 · P0 — 재등장 취소 | AGAIN으로 대기열 삽입 완료 | Undo | 삽입·등장 수·틀림 플래그·진행을 함께 복원한다 |
| UND-04 · P0 — 중복 입력 | 같은 commandId 평가 두 번 | 동시 전송 | 저장은 한 번이고 결과는 재시도 가능한 동일 결과 또는 명시적 중복이다 |
| UND-05 · P0 — 실제 writer 경쟁 | 서로 다른 명령이 같은 expectedVersion 사용 | Room writer를 barrier로 동시 실행 | 한 명령만 성공하고 다른 명령은 stale 상태로 재조회한다 |
| UND-06 · P0 — 커밋 전 종료 | 평가 transaction 내부 단계별 실패 주입 | 재시작 | 부분 progress·session·outbox가 존재하지 않는다 |
| UND-07 · P0 — 응답 유실 | commit 성공 직후 응답 전 종료 | 같은 명령 재시도 | 평가가 추가 적용되지 않고 저장 상태를 재구성한다 |
| UND-08 · P0 — 삭제 후 fence 유지 | 첫 평가 Undo로 progress 삭제 | 이전 평가 ACK 도착 | 증가한 WordRevisionFence 때문에 진행이 부활하지 않는다 |

### SYN — 동기화·소유자

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| SYN-01 · P0 — 로그아웃 지연 응답 | 계정 A 동기화 대기 | 로그아웃 후 A 응답 | guest와 새 계정 데이터를 바꾸지 않는다 |
| SYN-02 · P0 — 초기화 epoch | 이전 epoch 작업 전송 중 | 초기화 성공 후 ACK | 낡은 epoch 작업을 적용하지 않는다 |
| SYN-03 · P0 — 새 로컬 평가 보존 | version 12 평가 후 13 평가 | version 12 ACK | 13의 최신 스냅샷을 덮어쓰지 않는다 |
| SYN-04 · P0 — 통신 멱등성 | 서버 처리 후 timeout | 동일 operationId 재전송 | 원격 평가는 한 번만 적용된다 |
| SYN-05 · P0 — 원격 Undo 충돌 | 다른 기기가 revision 변경 | 이전 revision에 CAS Undo | 실패를 알리고 서버 최신 상태로 수렴한다 |
| SYN-06 · P0 — 통째 최신 스냅샷 | 서로 다른 시간의 progress | 병합·동률 병합 | 최신 유효 스냅샷 전체를 선택하며 동률은 서버 우선이다 |
| SYN-07 · P0 — 미래 시각 공격 | 서버 시각보다 5분 초과 미래 | 업로드 | 거절되고 잘못된 미래 기록이 우선하지 않는다 |
| SYN-08 · P1 — 재시도 분류 | 401 동시·429·403·422·5xx | worker 실행 | refresh 한 번, Retry-After 준수, 영구 오류 종료, 일시 오류 backoff다 |

### GST — 카드·제스처

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| GST-01 · P1 — 공개 전 잠금 | 답 미공개 | 좌우 드래그·평가 버튼 | 평가되지 않고 공개 안내를 표시한다 |
| GST-02 · P1 — 공개 후 방향 | 답 공개 | 좌·우 드래그 | 좌는 주황 반복, 우는 초록 체크와 정답 라벨이며 선택 언어다 |
| GST-03 · P1 — 임계값 경계 | 너비 200/400/600dp | 임계값 바로 아래·동일·위 드래그 | 56/80/90dp 기준에 따라 commit 경계가 일관적이다 |
| GST-04 · P1 — 수평 우세 경계 | 10dp 이상 이동 | 수평/수직 비율 1.14와 1.16 | 수직 스크롤과 수평 drag를 분리하고 세로 이동은 평가하지 않는다 |
| GST-05 · P1 — 사진 확대 | 사진 영역 짧은 탭 | pointer up | 확대만 열리고 진행은 변하지 않는다 |
| GST-06 · P0 — 드래그 뒤 합성 클릭 | 스와이프 commit 완료 | 늦은 up/click 전달 | 추가 평가나 사진 확대가 없다 |
| GST-07 · P1 — 취소 입력 | 임계값을 넘는 드래그 중 | pointer cancel | 평가 없이 원위치로 복귀한다 |
| GST-08 · P1 — 접근성 동등성 | TalkBack 켜짐 | 평가 action 또는 버튼 | 드래그와 같은 UseCase·멱등성 규칙을 적용한다 |

### AUD — 음성

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| AUD-01 · P1 — 단어와 예문 분리 | wordId와 kind | 각 재생 버튼 | 서로 맞는 MP3가 선택된다 |
| AUD-02 · P1 — 빠른 연속 재생 | A 재생 후 B 요청 | A ended/error 지연 | B가 유지되고 동시 재생은 없다 |
| AUD-03 · P1 — 화면 이탈 | 재생 중 | 다른 화면·뒤로·owner 변경 | 즉시 정지하고 새 화면에서 자동 재생하지 않는다 |
| AUD-04 · P1 — 플랫폼 중단 | 재생 중 | mute·백그라운드·포커스 상실·이어폰 분리 각각 | 정지 상태로 수렴한다 |
| AUD-05 · P1 — 오프라인 | 네트워크 차단 | 단어·예문 재생 | 로컬 음성으로 동작하고 TTS API를 호출하지 않는다 |
| AUD-06 · P1 — 손상 파일 | decode 실패 asset | 재생 | 현지화 오류·재시도 동작을 제공하며 진행은 변하지 않는다 |
| AUD-07 · P1 — 한국어 청음 | 600개 파일과 원문 | 사람이 전체 청음 | 누락·잘못된 문장·심각한 발음 오류가 없고 결과를 파일별 기록한다 |
| AUD-08 · P0 — 늦은 prepare | stop 이후 준비 완료 callback | 재생 상태 갱신 | 취소된 요청이 다시 재생되지 않는다 |

### LOC — 다국어 실행

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| LOC-01 · P1 — 8개 완전성 | 300개×8locale | 필수 필드 검사 | 뜻·설명·예문 해설·UI 필수 key가 모두 존재한다 |
| LOC-02 · P1 — 틀림 설명 언어 | 각 locale 선택 | AGAIN 후 상세 | 뜻·상세·오류·버튼에 영어 누출이 없다 |
| LOC-03 · P1 — 변경 경쟁 | 느린 영어 조회와 빠른 일본어 조회 | 일본어로 전환 | 늦은 영어 결과가 일본어를 덮어쓰지 않는다 |
| LOC-04 · P0 — 언어와 진행 분리 | 진행·현재 wordId 있음 | 언어만 변경 | wordId·단계·마지막 시각·한국어 음성은 불변이다 |
| LOC-05 · P1 — 미지원 단말 언어 | 지원하지 않는 시스템 언어 | 첫 실행 | 영어를 기본 제안하고 8개 선택지를 제공한다 |
| LOC-06 · P1 — 강제 누락 | 지원 언어 설명 하나 제거 | release content 검사 | 조용한 영어 fallback 없이 빌드 실패한다 |
| LOC-07 · P1 — 수량과 날짜 | 각 언어·시간대·0/1/300 | 표시 | 문장 조립 오류 없이 올바른 수량·오늘/어제·날짜 포맷이다 |
| LOC-08 · P1 — 시스템 앱 언어 | 앱에서 ja 선택 후 시스템에서 en 변경 | 재실행·복귀 | 설정과 표시가 하나의 locale로 일치하고 진행은 유지된다 |

### CUL — 문화·의미 검수

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| CUL-01 · P1 — 직역 오해 방지 | 분식·계산대 영/일 카피 | 의미·자연스러움 검수 | 밀가루만·計算台 같은 오해가 없고 상황을 이해시킨다 |
| CUL-02 · P1 — 환급 구분 | 세금 환급 카피 | 반품·면세와 비교 | 세금 환급을 일반 환불이나 면세와 동일시하지 않는다 |
| CUL-03 · P1 — 휴무 구분 | 준비 중 카피와 사진 | 장면 검수 | 일시 중단과 하루 휴무를 구분한다 |
| CUL-04 · P1 — 이용 행동 안내 | 셀프·번호표·포장 | 초급자 이해 검수 | 무엇을 해야 하는지 설명하고 가게별 차이를 과도하게 일반화하지 않는다 |
| CUL-05 · P1 — 영어 우선 정밀 검수 | 영어 300개 | 4축 평가 | 각 축 4/5 이상·치명 의미 오류 0건·검수자 증적이 있다 |
| CUL-06 · P1 — 일본어 우선 정밀 검수 | 일본어 300개 | 한국어 의미에서 독립 검수 | 자연스러운 문장·초급자 이해 기준을 충족한다 |
| CUL-07 · P1 — 다른 6개 승인 | 나머지 6개 언어 | 언어별 검수 | 필수 의미·문화 검수 승인이 있고 미승인을 영어로 숨기지 않는다 |
| CUL-08 · P1 — 의미 변경 재검수 | 승인 콘텐츠 conceptVersion 변경 | 출판 검사 | 종전 승인이 무효화되고 새 버전 검수 전 출판하지 않는다 |

### CNT — 콘텐츠·수량

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| CNT-01 · P1 — 기준 개수 | 기준 manifest | 데이터 검사 | 고유 단어 300·단어 음성 300·예문 음성 300이며 중복 ID가 없다 |
| CNT-02 · P1 — 사진 매핑 | 300개 사진 셀 | 경계·해시·내용 검사 | 시트 범위가 유효하고 단어와 사진이 맞는다 |
| CNT-03 · P1 — 카테고리 합 | 기준 manifest | 집계 | 29/29/42/34이며 합은 300다 |
| CNT-04 · P1 — 고정 60 회귀 | 학습 2개인 전체 카탈로그 | 홈·단어장 조회 | 2/300와 실제 검색 결과 수를 보이며 오래된 60 배지가 없다 |
| CNT-05 · P1 — 콘텐츠 확장 | 유효한 135번째 fixture 추가 | 홈·검색·후보 조회 | 총수·분모가 135로 동적으로 변한다 |
| CNT-06 · P0 — 참조 무결성 | 없거나 중복된 audio/word ID | 콘텐츠 검사 | release 빌드 실패와 구체적 파일 오류를 제공한다 |
| CNT-07 · P1 — 출처와 권리 | 사진·음성 provenance | 릴리스 검수 | 필요한 출처·사용 조건을 확인하고 미승인 권리는 배포 차단한다 |
| CNT-08 · P1 — 발음 보조 | 단어·한국어 예문 상세 | 읽기 표기 조회 | 두 학습 대상 모두 읽기 보조를 제공하고 선택 언어 설명과 혼동하지 않는다 |

### AUT — 인증·게스트

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| AUT-01 · P0 — 진짜 OTP | release 환경 | 잘못된 코드·시연 코드 입력 | 실제 서버 검증 없이 인증 성공하지 않는다 |
| AUT-02 · P1 — OTP 경계 | 10분 만료·60초 재전송 정책 | 경계 전후 입력 | 서버 정책과 표시가 일치하며 단말 시간 변경으로 우회하지 않는다 |
| AUT-03 · P1 — OAuth 취소 | Google/Apple 인증 UI | 사용자 취소 | 게스트 데이터·화면 복귀 상태를 보존한다 |
| AUT-04 · P0 — 병합 실패 | guest 기록과 인증 성공 | 병합 네트워크 실패 | 인증과 병합을 구분하고 guest 원본을 유실하지 않는다 |
| AUT-05 · P0 — 병합 재시도 | 병합 응답 유실 | 같은 작업 재시도 | 중복 복사 없이 최신 스냅샷 규칙으로 수렴한다 |
| AUT-06 · P0 — 계정 삭제 실패 | 서버 삭제 실패 | 삭제 요청 | 완료라고 표시하거나 로컬을 먼저 영구 삭제하지 않는다 |
| AUT-07 · P0 — 갱신 토큰 경합 | 동시 401 요청 다수 | refresh | 한 번만 갱신하고 실패 시 재인증으로 수렴한다 |
| AUT-08 · P0 — 소유자 분리 | A·B·guest 데이터 존재 | 계정 전환 | 다른 owner의 단어 진행·outbox를 읽거나 전송하지 않는다 |

### DB — 저장·이행

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| DB-01 · P0 — 전체 지원 migration | 내보낸 각 과거 schema | 최신 DB로 이행 | 진행·owner·세션·fence를 보존하고 destructive fallback하지 않는다 |
| DB-02 · P0 — 최초 Undo 저장 | 첫 평가를 Undo한 DB | 프로세스 종료 후 재오픈 | 진행 null과 유지된 fence가 그대로 복원된다 |
| DB-03 · P0 — 세션 phase 복원 | 카드·상세·결과 각각 저장 | 프로세스 재생성 | 올바른 phase·queue·mode로 재개하고 평가를 다시 적용하지 않는다 |
| DB-04 · P1 — 마지막 기록만 | 같은 단어를 여러 날 평가 | DB 조회 | 최신 시각만 사용자 진행으로 남고 무한 이력 테이블을 만들지 않는다 |
| DB-05 · P0 — 저장 용량 부족 | transaction 쓰기 실패 | 평가 | 기존 상태 보존·현지화 오류이며 UI만 성공 표시하지 않는다 |
| DB-06 · P1 — 설정 내구성 | locale·mute 저장 | 앱 재시작 | 설정 복원과 진행 DB가 독립적으로 일관적이다 |
| DB-07 · P0 — Outbox 정리 | ACK 완료와 보류 작업 혼합 | 정리 작업 | 미승인 작업은 보존하고 완료 메타데이터는 정책대로 제한한다 |
| DB-08 · P0 — 같은 시간 ID 정렬 | ID 2와 10의 동일 우선순위 | 저장·조회 후 정렬 | 문자열 10→2가 아니라 숫자 2→10 순서를 보존한다 |

### LIF — 수명주기·접근성·성능

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| LIF-01 · P1 — 회전 중 평가 | 평가 요청 진행 중 | 회전·재구성 | 평가 한 번·동일 결과이며 snackbar/navigation도 중복되지 않는다 |
| LIF-02 · P1 — 앱 종료 재개 | 평가 저장 후 강제 프로세스 종료 | 다시 실행 | DB의 마지막 완료 상태로 돌아오고 이전 음성을 자동 재생하지 않는다 |
| LIF-03 · P1 — 날짜·시간대 변경 | 23:59 평가 전후·시간대 전환 | 다음 평가·화면 새로고침 | UTC 마지막 시각과 현지 날짜 due 규칙을 구별한다 |
| LIF-04 · P1 — 큰 글꼴 | 최대 지원 fontScale·긴 8개 언어 | 전 화면 순회 | 필수 텍스트·버튼이 잘리지 않고 스크롤·조작 가능하다 |
| LIF-05 · P1 — TalkBack 순서 | 8개 언어·아이콘 버튼 | 접근성 탐색 | 의미 있는 라벨과 순서·터치 대상이 있고 색만 의존하지 않는다 |
| LIF-06 · P1 — 오프라인 핵심 흐름 | 앱 설치 후 비행기 모드 | 학습→Undo→재개→검색→재생 | 계정 동작 외 핵심 로컬 학습이 가능하다 |
| LIF-07 · P2 — 성능 예산 | 대표 중급 기기 release 빌드 | cold start·목록 스크롤·드래그 측정 | PRD 성능 예산을 충족하고 측정 기기·표본·p95를 보고한다 |
| LIF-08 · P1 — 메모리 반복 | 확대·재생·화면 전환 100회 | 메모리 관찰 | player·bitmap·observer 누수가 없고 OOM 없이 동작한다 |

### SEC — 보안·개인정보

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| SEC-01 · P0 — RLS 교차 접근 | 계정 A 자격증명 | B progress 읽기·쓰기·삭제 | 서버가 거절한다 |
| SEC-02 · P0 — secret 유출 | release APK·소스·로그 | 비밀값 검사 | 서비스 역할 키·TTS key·refresh token이 노출되지 않는다 |
| SEC-03 · P0 — 로컬 자격 보관 | 로그인 토큰 | 저장·백업 검사 | vault 정책을 따르고 일반 Room/로그/백업에 평문으로 남지 않는다 |
| SEC-04 · P0 — 위조 callback | 잘못된 state·nonce·redirect | OAuth 응답 | 인증을 거절하고 기존 owner 상태를 보존한다 |
| SEC-05 · P0 — 잘못된 업로드 | 다른 owner·음수 stage·범위 밖 버전 | 서버 DTO 검증 | 유효하지 않은 스냅샷을 저장하지 않는다 |
| SEC-06 · P0 — 입력 길이·문자 | 과도한 길이·유니코드·쿼리 특수문자 | 검색·이메일 입력 | 충돌·SQL 주입 없이 검증·검색한다 |
| SEC-07 · P0 — 계정 삭제 재접근 | 서버 삭제 성공 | 이전 토큰·worker로 접근 | 서버 접근 불가이며 로컬 해당 계정 데이터가 정리된다 |
| SEC-08 · P1 — 로그 최소화 | 학습·오류·인증 흐름 | 진단 로그 검사 | 이메일·토큰·개인 학습 본문을 무단 기록하지 않는다 |

### MUT — 의도적 결함 검출

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| MUT-01 · P0 — due 비교 뒤집기 | dueDate<=today 정책 | < 로 변이 | 오늘 복습 테스트가 실패한다 |
| MUT-02 · P0 — 단계 두 칸 상승 | GOT stage+1 | +2로 변이 | 단계 간격 테스트가 실패한다 |
| MUT-03 · P0 — 등장 네 번 | 최대 3회 | 4회로 변이 | 등장·최대 30회 테스트가 실패한다 |
| MUT-04 · P1 — 재삽입 위치 변경 | 두 장 뒤 삽입 | 맨 앞 삽입으로 변이 | 대기열 순서 테스트가 실패한다 |
| MUT-05 · P1 — 오래된 순서 반전 | oldest 오름차순 | 내림차순 변이 | 후보 테스트가 실패한다 |
| MUT-06 · P0 — Undo 버전 되감기 | 단조 증가 버전 | snapshot의 이전 버전 복원 | 늦은 명령·Undo 테스트가 실패한다 |
| MUT-07 · P0 — fence 제거 | null progress 뒤 fence 유지 | fence 삭제 | 낡은 ACK 부활 방지 테스트가 실패한다 |
| MUT-08 · P0 — owner 검사 제거 | 응답 owner 확인 | 확인 생략 | 로그아웃 지연 응답 테스트가 실패한다 |
| MUT-09 · P0 — 중복 명령 허용 | command 멱등성 | 중복 검증 제거 | 중복 평가 테스트가 실패한다 |
| MUT-10 · P1 — 오래된 오디오 callback 허용 | request generation 검사 | 검사 생략 | A callback이 B를 끄는 테스트가 실패한다 |
| MUT-11 · P1 — 영어 fallback 도입 | 지원 언어 누락 실패 | 영어 자동 대체 | 카피 누락·영어 누출 테스트가 실패한다 |
| MUT-12 · P1 — 환급 오역 삽입 | 세금 환급 설명 | 일반 상품 환불로 변경 | 의미 fixture 검토와 사람 검수에서 차단된다 |

### ACC — 전체 수용 조건 보완

| ID · 우선순위 | Given | When | Then |
| --- | --- | --- | --- |
| ACC-01 · P1 — 안내 완료 복원 | 첫 실행·언어 선택·안내 완료 | 앱 재실행 | 선택 언어로 홈에 진입하고 안내를 반복 강제하지 않는다 |
| ACC-02 · P1 — 빈 후보와 진행 중 세션 | 기존 진행 중 세션·선택 모드 후보 0개 | 새 학습 시작 | 빈 상태를 설명하고 기존 세션을 덮어쓰지 않는다 |
| ACC-03 · P1 — 다음 세션 방식 유지 | oldest와 카테고리 선택 후 완료 | 계속 학습 | 원래 mode/category 기준으로 새 후보를 계산한다 |
| ACC-04 · P1 — 상세 Continue 무평가 | AGAIN 후 상세 화면 | 설명 읽기·듣기·Continue | 추가 평가 없이 이미 저장한 대기열로 이동한다 |
| ACC-05 · P1 — 검색 3종과 조합 | 한국어·로마자·선택 언어 뜻 | 각 검색 및 카테고리 조합 | 해당 결과와 실제 결과 수가 일치하고 검색만으로 기록이 바뀌지 않는다 |
| ACC-06 · P1 — 마지막 학습 표시 | 미학습·오늘·어제·과거 학습 단어 | 단어장·상세 조회 | 단어 아래 작게 최신 날짜만 표시하고 전체 학습 이력을 노출하지 않는다 |
| ACC-07 · P1 — 사진 확대 복귀 | 공개된 카드 또는 상세 | 1~3배 확대 후 닫기 | 원래 화면·스크롤·답 공개 상태로 돌아온다 |
| ACC-08 · P0 — 계정만 사용 | guest와 account 기록 동시 존재 | 확인 후 계정만 사용 | guest를 무단 병합하지 않고 계정 공간으로 전환한다 |
| ACC-09 · P1 — 출처 오프라인 | 비행기 모드 | 출처 화면 | 합성 사진 고지·Typecast 효은·출처 URL·이용 조건을 조회한다 |
| ACC-10 · P1 — 명시적 재설정 | 진행 존재 | 초기화 확인 취소·서버 실패·성공 각각 | 취소/실패는 보존하고 성공만 새 epoch로 초기화한다 |
| ACC-11 · P1 — 접근성·성능 수치 | 320dp·200% 글자·대표 기기 | 전 화면과 release 측정 | 대비 4.5:1 기준, warm 300ms·cold 3초·음성 300ms 목표와 AAB 100MB 목표를 각각 보고한다 |
| ACC-12 · P0 — 모델 기반 시퀀스 | 고정 seed 1000개 행동 시퀀스 | 평가·Undo·재개·언어 변경 생성 | INV-01~12가 매 단계 성립하고 실패 seed·최소 시퀀스를 남긴다 |


## 13. 근거 자료와 사용 범위

외부 문서는 기술 선택과 테스트 방식의 근거다. 앱 고유의 학습 규칙·간격·동기화 계약은 PRD와 본 설계가 정한다.

- [Alistair Cockburn — Hexagonal Architecture](https://alistair.cockburn.us/hexagonal-architecture): 외부 기술과 핵심 동작을 포트/어댑터로 분리하는 원칙.
- [Android — Hilt](https://developer.android.com/training/dependency-injection/hilt-android), [Hilt testing](https://developer.android.com/training/dependency-injection/hilt-testing): Android 외곽 조립 및 테스트 바인딩 교체.
- [Android — Testing fundamentals](https://developer.android.com/training/testing/fundamentals), [Compose testing](https://developer.android.com/develop/ui/compose/testing): 층별 테스트와 UI semantics 검사.
- [Kotlin — kotlinx-coroutines-test](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-test/): 제어 가능한 가상 시간과 dispatcher; 실제 병렬 테스트와 구분.
- [Android — Room testing](https://developer.android.com/training/data-storage/room/testing-db): 실제 DB 동작 검증.
- [Android — Localization](https://developer.android.com/guide/topics/resources/localization): 언어별 리소스와 기본 리소스 처리. 문화별 학습 카피 검수는 이 문서의 별도 제품 규칙이다.
