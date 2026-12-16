# 한국어 간판앱 — Android 네이티브 PRD·SRS

문서 버전: **2.3 — 300단어·수업·스태미나·학습 배지**<br>
최종 갱신일: **2026-10-27, Asia/Seoul**<br>
제품명: **거리 · GEORI / 한국어 간판앱**<br>
플랫폼·언어: **Android 네이티브 · Kotlin · Jetpack Compose**<br>
문서 목적: 개발자가 이 문서와 프로토타입·콘텐츠 원본으로 Android 앱을 구현하고 검증한다.

## 2026-10-27 추가: 학습 성취 배지 11개

개수 배지 5개(서로 다른 단어 1·10·50·100개 및 현재 전체 단어, 현재 300개)와 주제별 배지 6개(음식·교통·쇼핑·숙소·관광·안전)를 제공한다. 학습은 뜻 확인 뒤 자기평가가 저장된 상태를 뜻하며, Again도 한 번 학습한 것으로 센다. 숙달이나 실제 여행 능력을 보증하는 표현은 쓰지 않는다.

현재 활성 단어의 진행 기록으로 획득 여부를 계산한다. 같은 단어를 반복해도 수가 늘지 않고 어떤 학습 모드에서 배웠든 인정한다. 주제별 대상은 해당 주제 수업들의 wordId 합집합이며 같은 주제 안에서는 중복을 제거한다. 여러 주제에 공통으로 쓰는 단어는 각 주제의 진도에 반영될 수 있다. 별도 배지 점수나 수업별 중복 학습 이력을 만들지 않는다.

홈은 획득 수/11과 다음 개수 목표·진행 막대를 제공한다. 이를 누르면 배지 모음에서 11개의 이름·조건·진도·획득 여부를 확인한다. 획득 배지는 컬러, 미획득 배지는 흐리게 표시하며 조건은 미리 공개한다. 주제 배지의 버튼은 해당 주제 수업 목록으로 연결하고 뒤로가면 배지 모음으로 돌아온다. 하단 탭은 추가하지 않는다. 간판의 한글과 방패 모양을 사용한 네이티브 벡터 도형으로 구성하고 모든 안내·배지 이름은 기존 8개 언어로 제공한다.

수업 중 획득 조건을 충족해도 학습을 팝업으로 끊지 않는다. 수업 결과 화면에서만 짧은 진입 애니메이션과 새 배지 수를 보여준다. 한꺼번에 많이 획득하면 대표 배지 최대 3개를 표시하고 전체는 배지 모음에서 확인한다. 같은 배지를 반복 축하하지 않도록 로컬 계정별 알림 표시 기록을 저장한다. 이미 있던 학습 기록도 즉시 배지 진도에 인정하며, 미표시된 획득 배지는 다음 수업 완료 때 함께 안내할 수 있다.

Undo로 고유 학습 수가 줄면 실제 배지 상태도 다시 계산하되 같은 배지를 재달성했다고 축하를 반복하지 않는다. 학습 기록 초기화 시 배지 진도와 축하 표시 기록도 초기화하며 스태미나는 충전하지 않는다. 배지 조회·주제 이동·축하 표시는 스태미나를 차감하지 않는다. 획득 상태는 동기화된 단어 기록에서 파생되지만 축하 표시 기록 자체는 기기 로컬이며 서버 전역 알림 이력을 추가하지 않는다.

## 2026-10-26 추가: 광고 없는 과제용 스태미나

홈에 번개 3개와 남은 수/3을 표시한다. 상황별 수업 및 기본·미학습·오래된 순·복습에서 **새 세션을 실제 생성할 때 1개**를 사용한다. 후보가 없는 시작·교체 확인 취소·저장 실패·중복 요청은 차감하지 않는다. 이어하기, 뜻 공개, 평가, Undo, 단어장 열람에는 추가로 사용하지 않는다. 완료 후 다음 수업/다시 학습은 새 세션이므로 1개를 사용한다.

기기 현지 날짜가 바뀌는 오전 0시에 3개로 초기화하며 남은 수는 이월하지 않는다. 0개이면 새 세션을 차단하고 자정 초기화와 이어하기·단어장 이용 가능을 사용자 언어로 안내한다. 광고·광고 보상·결제·임의 충전 버튼은 없다. 도중 종료 시 진행 저장 안내와 함께 사용한 스태미나는 반환되지 않으며 이어하기에 추가 사용이 없다는 경고를 표시한다.

스태미나는 이 앱 설치의 로컬 상태다. 앱 재실행·로그인/로그아웃·학습 기록 초기화·계정 동기화로 충전되지 않는다. 서버 검증이나 기기 시간 조작 방지, 기기 간 잔여량 동기화는 대학교 과제 범위에 포함하지 않는다. 단어 학습 기록과 달리 Supabase로 업로드하지 않는다.

## 2026-10-26 적용 변경: 300개 단어와 34개 상황별 수업

사용자 요청에 따라 Android 현재 구현은 **300개 단어·개별 사진 300개·단어/예문 MP3 600개·설명 언어 8개·상황별 수업 34개**다. 아래 HTML 해시와 134개 기준표는 보존된 원본의 정보이며 현재 Android 콘텐츠 개수를 뜻하지 않는다. 이 절과 [확장 콘텐츠 원본](../content/expansion-300/README.md)이 충돌하는 과거 수량·범위보다 우선한다.

현재 Android의 완전한 콘텐츠는 [catalog.json](../adapters/local/src/main/assets/catalog.json), 사진/오디오 manifest 및 확장 원본에서 관리한다. 기존 HTML의 카드 공개·좌우 평가·색 변화·Again 설명·읽기·음성·Undo·마지막 학습일·복습 원칙은 유지한다. 신규 166개는 wordId 134–299로 추가하고 기존 ID와 학습 기록은 보존한다.

| 수업 주제 | 수업 수 | 대표 상황 |
| --- | ---: | --- |
| 음식·음료 | 9 | 가게 찾기, 주문, 식사·간식·음료, 재료·식단·해산물 |
| 교통 | 8 | 역, 발권, 승강장, 열차, 공항, 버스, 도보, 운행 변경 |
| 쇼핑 | 6 | 매장, 할인, 사이즈·시착, 결제, 교환·환급, 상품 라벨 |
| 숙소·공용시설 | 5 | 체크인, 요금, 객실, 공용시설, 공공시설 |
| 관광 | 3 | 방문 계획, 전시·공연, 대여·안내 |
| 안전 | 3 | 도움 요청, 출구, 위험 안내 |

홈의 상황별 수업 진입 → 전체/6개 주제 필터 → 수업 목록(이름·학습한 고유 단어 수/총수·미리보기) → 시작/이어하기/다시 학습 순서다. 수업별 8–10개 고정 표현을 정해진 순서로 제공하며 일부 단어는 여러 상황에 등장한다. 모든 300개가 적어도 한 수업에 포함된다. 수업에서 평가한 기록은 단어장·미학습·오래된 순·복습과 공유하고, 수업별 별도 이력 테이블은 만들지 않는다. 목록의 학습 수는 숙달도나 수업 수료증이 아니라 해당 표현을 한 번 이상 평가한 수다.

미완료인 같은 수업은 이어서 진행한다. 다른 미완료 세션을 바꿀 때 기존 교체 확인을 사용하고 취소하면 보존한다. 수업 종료 경고·Pause/Resume·재생성·Undo는 기존 학습과 같다. 완료 화면은 같은 주제의 다음 수업으로 이동하며 주제의 마지막 수업은 같은 수업을 다시 학습할 수 있다. 다른 주제로 자동 이동하지 않는다. 필터는 SavedState로 복원하고 활성 세션의 lessonId는 기존 세션 JSON에 선택 필드로 저장하여 이전 기록도 읽는다.

수업·주제·버튼 이름과 추가 단어의 뜻·상황 설명·예문 해설·읽기 팁은 8개 언어를 제공한다. 한국어 개념에서 표현을 고르고 문화적 차이가 있는 표현에는 별도 해설을 작성한다. 영어·일본어를 우선 사람 검수하되 나머지 언어도 영어 대체 없이 제공한다. 자동 완전성 검사는 자연스러움에 대한 출판 승인을 대체하지 않는다.

Typecast는 기존 효은·ssfm-v30·한국어·속도 0.85·MP3 설정으로 신규 332개를 무료 한도 안에서 생성했다. 상업 이용 권리와 사람 청음 검수는 기존 출시 gate로 남긴다. 광고 보상은 포함하지 않는다. 스태미나는 아래 과제용 규칙을 적용한다.

## 0. 이 문서를 사용하는 방법

### 0.1 기준 산출물과 우선순위

1. **이 문서 v2.0:** 제품 범위, Android 구조, 학습·저장·동기화 규칙, 수용 기준의 단일 기준이다. 기존 1.x 문서와 누적 수정 조각을 대체한다.
2. **[실행 프로토타입](../prototype/index.html):** 화면 분위기, 정보 순서, 사용자 조작, 텍스트와 상태 전환을 확인하는 기준이다.
3. **[개발콘텐츠 JSON](../prototype/assets/native-content.json):** 실제 실행 HTML에서 추출한 134개 단어, 8개 언어 콘텐츠, 표시 순서, 사진 셀, 음성 파일 매핑의 기준이다.
4. 원본 저장소 `prototype/assets/`: 사진 원본, 268개 MP3, 제작 출처와 파일 해시의 기준이다.

별도 기기로 인계할 때는 **Android 원본 리소스 묶음(출력 폴더의 한국어_간판앱_Android_리소스.zip)**을 함께 전달한다. ZIP에는 개발콘텐츠 JSON과 그 JSON이 참조하는 사진 시트·MP3·제작 출처가 들어 있다. 압축 해제 루트가 원본 `prototype/` 역할을 하므로 작성 기기의 절대 경로가 없어도 개발할 수 있다. 원본 사진과 MP3를 담은 묶음이며, 개별 WebP 추출과 APK 빌드는 아직 수행하지 않았다.

충돌하면 **사용자의 최신 확정 지시 → 이 문서의 명시적 Android 결정 → 현재 프로토타입 → 과거 문서** 순으로 적용한다. 화면을 HTML/WebView로 감싸는 방식은 채택하지 않는다. 화면은 Compose로 재구현하고 이미지·음성은 네이티브 리소스로 옮긴다. 브라우저의 가짜 로그인, 시연 패널, 저장 공간 제약까지 복제하지 않는다.

| 기준 항목 | 확인값 |
| --- | --- |
| HTML 파일 | `한국어_간판앱_인터랙티브_디자인.html` |
| HTML SHA-256 | `5bcf1dfa856e2cc5397234440fc95c6a39b472e50b4894885d1f9db98514b4ff` |
| HTML 크기 | `78790673` bytes, 약 75.1 MiB |
| 기준 Git 커밋 | `099238d0fa0c5ca1bbbe36005795a07b13f7794d` |
| 단어·대표 사진 | 134개 / 134개 |
| 한국어 음성 | 단어 134개 + 예문 134개 = 268개 MP3 |
| 설명 언어 | 8개 |
| 콘텐츠 버전 | `134-typecast-swipe-2026-10-15` |

작성 시 출력 HTML과 저장소 `prototype/index.html`의 해시를 대조한다. 이후 콘텐츠나 동작이 바뀌면 이 기준값과 JSON도 함께 갱신한다. localhost 주소와 `?v=...`는 미리보기용이며 앱 주소·버전 규칙이 아니다.

### 0.2 현재 확인된 것과 앞으로 만들 것

| 영역 | 현재 HTML | Android 구현 기준 |
| --- | --- | --- |
| 화면·카드·검색·복습 | 인터랙션 구현 및 브라우저 검증 | 동일한 흐름과 규칙을 네이티브로 구현 |
| 사진·단어·예문·설명 | 실제 포함된 콘텐츠 있음 | 번들로 옮겨 최초 실행부터 오프라인 제공 |
| Typecast 음성 | 268개 파일 포함, 오프라인 재생 확인 | 같은 MP3를 Media3로 로컬 재생 |
| 게스트 기록 | localStorage에 실제 저장 | Room에 실제 저장 |
| Google·Apple·이메일 | 로컬 시연, 실제 인증·메일 없음 | 실제 인증 공급자와 연결 |
| 계정 기록·동기화·삭제 | 로컬 시연 | 서버 인증·권한·충돌·삭제 구현 |
| Android 생명주기·뒤로가기·접근성 | 브라우저 동작만 존재 | 기기·프로세스 종료·TalkBack까지 별도 구현·검증 |
| 번역·한국어 음성 품질 | 제작 초안·자동 검증 | 출시 전 원어민 및 한국어 청음 검수 |

**이 문서는 Android 앱이 이미 구현되었다는 증명서가 아니다.** 아래 Android 요구와 수용 기준은 앞으로 구현할 계약이며, 현재 통과한 브라우저 검증과 구분한다.

## 1. 제품 정의와 범위

### 1.1 대상과 해결할 문제

한국을 방문했거나 방문할 예정이며 한글을 대략 읽을 수 있는 외국인이 대상이다. 한국어 간판·메뉴·시설 안내를 읽어도 뜻이나 상황을 연결하기 어려운 문제를 해결한다.

핵심 흐름은 **사진 보기 → 한국어와 로마자 읽기 → 뜻 떠올리기 → Reveal meaning → 자기평가 → 필요하면 예문·차이점 다시 학습 → 다음 복습**이다. 오른쪽 평가는 사용자가 익숙하다고 판단하는 것이며, 앱이 발음이나 정답을 자동 채점하는 의미가 아니다.

### 1.2 포함·제외

| 포함 | 제외 |
| --- | --- |
| 300개 고정 콘텐츠, 4개 카테고리, 8개 설명 언어 | 한글 자모 입문 과정, 문법 강의 |
| 단어·예문 로마자와 녹음형 생성 음성 | 발음 녹음·음성 인식·자동 발음 채점 |
| 기본 학습, 복습, 미학습, 마지막 학습이 오래된 순 | AI 개인화 기억 모델, 무한 복습 |
| 단어장, 검색, 마지막 학습 날짜, Undo, 세션 복구 | 사용자에게 전체 학습 이력·평가 타임라인 제공 |
| 게스트 사용, 선택형 로그인, 계정 기록 연결·동기화 | 로그인 강제, 광고·결제·구독·푸시 알림 |
| 사진 확대, 다국어 UI, 오프라인 핵심 학습 | 카메라·OCR·GPS·지도·사용자 사진 업로드 |
| Android 휴대폰 우선, 큰 화면에서 한 열 배치 | iOS, Wear OS, TV, 별도 관리자 웹 |

### 1.3 콘텐츠 구성과 언어

| 카테고리 ID | 표시 개념 | 현재 수량 |
| --- | --- | ---: |
| `food` | 음식·음료·재료·식단 | 74 |
| `shops` | 상점·쇼핑·결제·서비스 | 59 |
| `transport` | 교통·공항·숙박·관광 장소 | 77 |
| `notices` | 생활 안내·안전·시설·분리배출 | 90 |
| 전체 | 네 카테고리 합계 | **300** |

목록의 순서는 `zh-Hans → ja → zh-Hant → en → fil → vi → id → th`다. 언어의 자국어 이름과 코드·UI 문자열은 개발콘텐츠 JSON을 사용한다. 한국어는 학습 대상 언어이며 현재 설명 언어 선택지에는 없다.

이 순서는 이전 조사에서 정한 제품 결정으로 유지한다. 방한객의 국적을 모국어로 단정하지 않고 기기 언어는 초기 제안에만 쓴다. 통계 수치를 앱 로직에 넣지 않는다. 과거 조사 출처는 [한국관광공사 연간 통계 자료](https://touraz.kr/statistics?bbsSeq=310195_1127&boardMode=V&pageCD=index)이며 이 갱신에서 방문객 수를 새로 추정하지 않았다.

## 2. Android 구현 결정

다음은 사용자 확정인 Android·네이티브·Kotlin을 바탕으로 문서에서 선택한 구현 기본값이다.

| 항목 | 구현 기준 |
| --- | --- |
| 앱 언어·UI | Kotlin, Jetpack Compose, Material 3 구성요소를 앱 디자인 토큰으로 테마화 |
| Activity | Single Activity; 앱별 언어 호환을 위해 `AppCompatActivity` 안에서 Compose 사용 |
| 지원 하한 | `minSdk = 26` / Android 8.0 이상 |
| 초기 SDK | `compileSdk = 36`, `targetSdk = 36`; 제출 시 최신 Play 요구를 재확인 |
| 빌드 | Gradle Kotlin DSL, Version Catalog; Kotlin·AGP·Compose 호환 안정 버전을 프로젝트 생성 시 한 번 고정, 동적 `+` 금지 |
| 상태·도메인 | ViewModel, Coroutines, StateFlow, 단방향 UI 상태/이벤트, Repository와 UseCase |
| 내비게이션 | Navigation Compose, 화면 인자에는 ID만 전달 |
| 로컬 DB | Room; 콘텐츠·단어 진행·세션·Undo·동기화 대기열 |
| 설정 | Preferences DataStore; 언어·소리·온보딩 완료 |
| 사진 | 번들 이미지, 비동기 디코딩·캐시; 화면에서 전체 시트를 반복 디코딩하지 않음 |
| 음성 | Media3 ExoPlayer를 감싼 단일 `AudioPlaybackController`; MP3 번들 재생 |
| DI | Hilt; 테스트에서 Clock·DB·Auth·Player·Remote 교체 가능 |
| 서버 기본안 | Supabase Auth + PostgreSQL, 동기화·초기화·삭제는 서버 함수/Edge Functions에서 트랜잭션 처리 |
| HTTP·동기화 | 인증 어댑터와 HTTP 클라이언트 분리; WorkManager가 네트워크 연결 시 대기열 전송 |
| 결과물 | 개발용 APK, 배포용 AAB; `applicationId` 기본안 `com.geori.signlearn`은 배포 프로젝트 생성 전에 소유·중복 확인 |

Compose는 Android의 네이티브 UI 도구이며, 상태 분리·로컬 데이터 계층은 공식 아키텍처 권고를 따른다. [Compose](https://developer.android.com/compose), [Android 아키텍처](https://developer.android.com/topic/architecture/recommendations), [Room](https://developer.android.com/training/data-storage/room), [Media3](https://developer.android.com/media/media3/exoplayer).

2026-10-15 확인한 공식 안내는 2026-08-31부터 일반 신규 앱·업데이트에 API 36 이상을 요구한다. SDK 36 선택은 그 기준이며, 미래 제출 요건까지 보증하지 않는다. [Play target API 요구](https://developer.android.com/google/play/requirements/target-sdk).

### 2.1 프로토타입을 네이티브로 옮기는 원칙

- 데스크톱의 휴대폰 테두리, 가짜 상태바, 좌우 시연 패널, 시나리오 버튼은 앱에서 제거한다. 기기 상태바·내비게이션 영역은 실제 시스템 영역이다.
- 본문만 스크롤하고 헤더·하단 조작은 안전 영역 안에 고정한다. 가로 카드 드래그와 세로 본문 스크롤을 구별한다.
- `WindowInsets.safeDrawing`을 적용하고 이메일·코드 입력 화면의 하단 CTA에는 IME inset을 반영해 키보드에 가리지 않게 한다.
- 가벼운 사진 탭은 확대, 수평 드래그는 평가로 처리한다. 사진 위에 전체 면적의 별도 Button을 덮어 제스처를 가로채지 않는다.
- 웹의 CSS px는 Android dp로 옮긴다. 포인터의 물리 px는 `Density`를 사용해 환산한다. 글자는 sp로 지정한다.
- 웹 소스의 고정 숫자·영어 임시 오류 문구·시연 인증 코드를 제품 규칙으로 가져오지 않는다. 총 단어 수와 설명은 콘텐츠·상태에서 계산한다.
- 네이티브 앱은 HTML을 실행하지 않는다. 이 문서와 JSON은 구현 입력이며 HTML은 시각·행동 비교 대상으로만 사용한다.

## 3. 화면 구조와 내비게이션

### 3.1 화면 식별자

| ID | 프로토타입 route | Android 화면 | 진입·종료 |
| --- | --- | --- | --- |
| S00 | 시작 로직 | 시작·콘텐츠/DB 복구 | 첫 실행 S01, 이후 S03; 중단 세션은 S03의 Resume로 진입 |
| S01 | `onboarding` | 첫 설명 언어 선택 | Continue → S02 |
| S02 | `guide` | 사용 안내 | Continue → S03; 설정에서 재열람 시 뒤로 S14 |
| S03 | `home` | 학습 홈 | 카드·방식 선택·복습·Resume·언어 변경 |
| S04 | `card` | 간판 카드 | 오른쪽 다음/결과, 왼쪽 S05 |
| S05 | `reviewDetail` | 다시 학습 상세 | Continue → S04/S07; Undo → S04 |
| S06 | `zoom` | 사진 확대 | 뒤로 → 진입 화면의 같은 단어 |
| S07 | `result` | 세션 결과 | 같은 방식 계속 / 홈 / 단어 상세 / 로그인 |
| S08 | `wordbook` | 전체 단어장 | 필터·검색·S09 |
| S09 | `wordDetail` | 단어 상세 | 뒤로 → 진입한 단어장 또는 결과 |
| S10 | `login` | 로그인 방법 | Google·Apple 또는 S11, 게스트로 복귀 |
| S11 | `email` | 이메일 입력 | 전송 성공 → S12 |
| S12 | `code` | 이메일 코드 확인 | 인증 성공 → S13 또는 원래 화면 |
| S13 | `merge` | 게스트 기록 연결 | 병합/계정만 사용 → 연결 후 홈 또는 원래 비학습 화면 |
| S14 | `settings` | 설정 | 계정·언어·소리·안내·출처·초기화 |
| S15 | `account` | 계정·동기화 | 수동 동기화·로그아웃·삭제 |
| S16 | `language` | 설명 언어 변경 | Save → 진입 화면; 취소 시 기존 설정 |
| S17 | `sources` | 출처·개인정보·이용 조건 | section 인자로 구분, 뒤로 원래 화면 |

하단 탭은 **Learn / Wordbook / Settings** 세 개다. S03·S08·S14에서만 표시한다. 탭 전환 시 단어장 검색·카테고리·스크롤 위치를 보존한다. 활성 학습 화면에 별도 하단 탭을 넣지 않는다.

### 3.2 뒤로가기와 복구

- Android 뒤로가기는 키보드 → 열린 다이얼로그 → 사진 확대 → 현재 화면 순으로 처리한다.
- S04·S05에서 닫기/뒤로가기는 ‘저장하고 나가기 / 계속 학습’ 확인을 연다. 확정한 평가는 취소하지 않는다.
- S03에서 시스템 뒤로가기는 OS 기본 종료 흐름을 따른다. 홈에서 실수로 기록 초기화를 수행하지 않는다.
- 세션은 기기에 하나만 둔다. Resume는 mode·category·queue·답 공개·S05 여부를 복원한다. 다시 실행했다고 자동 평가·자동 재생하지 않는다.
- 프로세스가 종료되어도 Room의 마지막 트랜잭션을 복구한다. 재생 위치는 복구하지 않고, 다시 누르면 파일 처음부터 재생한다.
- 화면 회전·리사이즈는 세션을 새로 만들지 않는다. 세로 화면을 우선 설계하되 가로 화면에서도 본문 스크롤로 접근 가능하게 한다.

## 4. 공통 디자인·입력 규격

### 4.1 시각 토큰

| 토큰 | 기준 |
| --- | --- |
| Primary | `#1236C4` 강한 파랑 |
| Ink | `#182230` |
| Paper | `#F6F2E8` 아이보리 |
| Accent | `#FFC928` 노랑 |
| Muted / Divider | `#5B6472` / `#DBDEDF` |
| 오른쪽 평가 | 테두리 `#15803D`, 옅은 배경 `#DCFCE7`, 글자 `#14532D`, 체크 아이콘 |
| 왼쪽 평가 | 테두리 `#C2410C`, 옅은 배경 `#FFEDD5`, 글자 `#9A3412`, 반복 아이콘 |
| 콘텐츠 좌우 여백 | 기본 20dp, 좁은 폭 16dp |
| 주요 버튼 | 최소 높이 52dp, radius 6dp, 아이콘+문자 |
| 터치 영역 | 모든 주요 조작 최소 48×48dp; 설정 행 기본 56dp 이상 |
| 글자 | 한국어 단어 32sp 내외·굵게, 화면 제목 22sp, 본문 16sp, 로마자 14~16sp, 날짜 12~13sp |
| 카드 | 흰 배경, Ink 외곽선, radius 8dp |

한국 거리의 간판 같은 굵은 타이틀과 강한 색을 유지한다. 기본은 밝은 테마이며 동적 색상으로 파랑·노랑을 바꾸지 않는다. 폰트는 시스템 sans-serif와 한글 폴백으로 시작하고, 별도 번들 폰트 도입 시 라이선스를 명시한다. 줄임표로 단어·예문·의미를 숨기지 않고 줄바꿈한다.

휴대폰 폭 320~600dp에서는 한 열이다. 더 넓으면 콘텐츠 영역을 중앙 최대 480dp로 제한한다. 평가 버튼은 기본 가로 두 개이며 **350dp 이하 또는 큰 글씨로 들어가지 않으면 세로 배치**한다. Android 시스템 글자 크기 200%에서도 조작이 사라지지 않아야 한다.

### 4.2 사진과 확대

- 카드의 사진 Box는 폭 전체, 높이 `min(가용 폭, 310dp)`를 기준으로 한다. 추출된 정사각 사진을 `ContentScale.Fit`으로 표시해 글자가 잘리거나 찌그러지지 않게 한다. 웹의 높이 제한으로 생긴 이미지 왜곡은 복제하지 않는다.
- S05/S09 상세는 정사각 대표 사진을 폭에 맞춰 표시하며 본문과 함께 스크롤한다.
- 카드 사진의 노란 대상 프레임은 읽기 안내 장식이다. 현재 프레임 위치는 이미지 내용 검출 결과가 아니다. 네이티브에서는 기본 정규화 영역 `left=.17, top=.25, right=.83, bottom=.60`을 사용하되 글자를 가리는 경우 콘텐츠 검수로 조정한다.
- 확대는 선택 단어의 사진 한 장을 처음에 화면에 맞춰 보여준다. 1~3배, 핀치·이동·두 번 탭(1↔2배), +/−/초기화 지원. 확대 중 평가하지 않는다.
- 확대 하단은 한국어+로마자만 표시해 답 공개 전에 번역이 새어 나오지 않게 한다. 닫으면 같은 카드와 공개 상태로 돌아온다.

### 4.3 스와이프·탭 규칙

| 상태 | 오른쪽 | 왼쪽 | 세로 / 짧은 이동 |
| --- | --- | --- | --- |
| 답 숨김 | 중립 안내, 평가 없음 | 중립 안내, 평가 없음 | 스크롤 / 제자리 |
| 답 공개 | 초록 `✓ Got it` → 평가 확정 | 주황 `↺ Review again` → 평가 후 상세 | 스크롤 / 제자리 |
| 저장 중·다이얼로그·확대 | 새 평가 입력 잠금 | 새 평가 입력 잠금 | 해당 화면 기본 동작 |

문구는 선택 언어를 사용한다. `Reveal meaning`을 눌러야 평가 가능하다는 안내를 숨김 상태에서 상시 표시한다. 색만 쓰지 않고 체크/반복 아이콘과 문자를 함께 쓴다.

제스처 계약:

1. 사진·단어·설명 카드 표면에서 시작할 수 있다. 음성·Undo·평가 버튼에서 시작한 이동은 그 버튼 동작과 구별한다.
2. 누름 후 약 10dp의 이동과 방향 우세 `abs(dx) > 1.15×abs(dy)`를 확인하면 수평을 잡는다. 세로가 우세하면 부모 스크롤에 양보하고 평가하지 않는다. Android 입력 스택의 취소도 존중한다.
3. 평가 거리 `min(90dp, max(56dp, 카드 폭×0.20))`. 놓을 때 거리 이상이면서 `abs(dx)>abs(dy)`이면 확정한다. 속도만으로 임계값 미만 이동을 확정하지 않는다.
4. 표시 이동은 최대 ±160dp, 회전은 대략 `dx(dp)/28`도다. 이동 방향의 테두리·옅은 색·배지를 표시하고 임계값 도달을 추가 외곽선으로 표시한다.
5. 짧은 이동·취소는 약 180ms 동안 복귀하고 기록을 변경하지 않는다. 시스템 애니메이션 감소 설정에서는 회전·이동 효과를 줄인다.
6. 사진의 가벼운 탭은 확대한다. 수평 드래그로 판정한 뒤 놓는 동작에서 확대 탭을 추가 발생시키지 않는다.
7. 평가 버튼과 TalkBack custom action은 스와이프와 같은 UseCase를 호출한다. 드래그가 어려워도 모든 평가가 가능해야 한다.

## 5. 화면별 구현 계약

### S00·S01·S02 — 시작, 언어, 사용 안내

- S00은 Room 스키마와 콘텐츠 버전을 검사하고 정적 콘텐츠를 한 번의 트랜잭션으로 준비한다. 실패하면 복구/재시도 화면이며 빈 콘텐츠로 정상 진입하지 않는다.
- S01은 8개 언어를 자국어 이름+보조 영어 이름의 라디오 목록으로 표시한다. 지원하는 기기 언어를 제안하고 지원 밖이면 영어를 제안한다. 사용자가 바꿀 수 있다.
- `zh`는 script/지역을 확인해 간체·번체를 구분한다. `ja-JP→ja`, `en-US→en`, `fil-PH→fil`, `id-ID→id` 등은 언어 태그로 정규화한다. 국적·GPS 추론은 사용하지 않는다.
- S02는 ‘사진 읽기 / 뜻 보기 / 왼쪽 다시 학습·오른쪽 익혔어요’의 세 단계와 샘플 사진을 표시한다. 완료 후 S03, 이후에는 자동 반복하지 않는다.

### S03 — 학습 홈

위에서부터 로고·언어 버튼, 저장/계정 상태, 파랑 소개 카드, 진행 통계, 미완료 세션 Resume(있을 때), 카테고리, 기본 Learn, 두 개의 선택 학습 카드, 복습 카드, 단어장 링크, 하단 탭 순이다.

- 통계는 전체 활성 콘텐츠 기준: `학습한 고유 단어 수 / 전체 수`, 마지막 평가 Got it 수, 오늘까지 복습할 고유 단어 수. 현재 전체 분모는 300이며 상수로 쓰지 않는다.
- 카테고리는 All/Food & Drink/Shops/Transport & Places/Everyday Notices. 홈 통계는 전체 기준을 유지하고 학습 후보와 복습 카드만 카테고리를 적용한다.
- Resume는 `최초 고유 단어 중 평가한 수 / N`과 재개·새 세션을 표시한다.
- ‘미학습’과 ‘오래된 순’ 각각의 대상 개수는 최대 10으로 자르기 전 후보 수다.
- 복습 대상 0이면 정상 빈 상태를 보인다. 자동으로 다른 방식을 시작하지 않는다.
- 새 세션이 기존 미완료 큐를 대체하면 확인한다. 새 방식의 후보가 0인 경우에는 기존 세션을 먼저 지우지 않는다.

### S04 — 간판 카드

- 헤더: 닫기 / 방식 제목 / Undo. 상단 진행은 고유 단어 첫 평가 기준, 반복 카드가 있으면 별도 남은 수를 표시한다.
- 카드: 사진·프레임·확대 안내 → 한국어 단어+로마자 → 카테고리 → 공개 전 질문 또는 공개 후 대표 뜻·사용 맥락·단어 듣기·Typecast 출처.
- 하단은 숨김 상태의 Reveal 단일 버튼, 공개 상태의 Review again/Got it 두 버튼으로 바뀐다. 이 전환은 평가나 마지막 시각을 만들지 않는다.
- 공개 전에도 한국어와 로마자는 보인다. 뜻·설명·단어 듣기는 공개 후 제공한다. 단어장 상세에서는 항상 볼 수 있다.
- 저장 트랜잭션이 끝난 뒤에만 다음 카드/S05/S07로 이동한다. 저장 실패는 현재 카드·공개 상태를 유지하고 재시도를 제공한다.

### S05 — 다시 학습 상세

- 왼쪽 평가가 확정된 단어의 별도 전체 화면이다. 짧은 팝업으로 줄이지 않는다.
- 순서: 사진 → 한국어+로마자 → 뜻 → 사용 상황 → 한국어 예문 → 예문 로마자 → 선택 언어 예문 뜻 → 예문 듣기 → 읽기 팁·구분점 → 단어 듣기·출처.
- 하단 Continue와 재등장 안내를 고정한다. 3번째 노출이었다면 다음 세션에서 복습한다는 안내를 쓴다.
- Continue는 평가하지 않는다. 큐가 있으면 다음 S04, 없으면 S07. Undo는 방금 왼쪽 평가를 취소하고 그 카드의 답 공개 상태로 복원한다.
- 내용 전체를 스크롤해야 Continue가 활성화되는 제한은 없다. 중단·재개 때 이 상세 단계도 보존한다.

### S06 — 확대

4.2의 확대 규칙을 적용한다. 헤더 뒤로, 선택 사진, 한국어+로마자, 확대 조절을 제공한다. 사진 읽기 실패 시 같은 자리에서 다시 시도/닫기. 원래 화면을 재생성하면서 다른 단어로 바꾸지 않는다.

### S07 — 세션 결과

- `Session complete`, 연습한 고유 단어 N, 마지막 평가별 Got it A/Review again B, 추가 반복 횟수 R을 보여준다. `A+B=N`, `R=총 평가 횟수−N`이다.
- 최초 세션 단어 목록과 마지막 학습 표시를 제공한다. 행 탭은 S09. 전체 평가 시각 목록은 없다.
- Continue learning은 **같은 mode와 category**로 새 후보를 구한다. 홈 버튼은 S03. 결과의 Undo는 직전 평가를 복구해 S04로 돌아간다.
- 완료된 결과는 다음 세션 시작/계정 전환 전까지 복구 가능하다. 완료를 새 평가로 저장하지 않는다.

### S08·S09 — 단어장과 상세

- S08 헤더는 제목만 표시한다. 제거한 ‘60’ 같은 우상단 고정 숫자 배지를 다시 넣지 않는다.
- 저장 상태, 검색창, 4개 카테고리+All, **현재 검색 결과 수**, 순서대로 된 단어 목록을 표시한다.
- 검색은 한국어·로마자·선택 언어 뜻을 대상으로 한다. 앞뒤 공백 제거, 로마자/뜻의 대소문자 무시, 부분 일치. 초성 검색·예문 검색은 MVP에 없다.
- 각 행은 한국어+작은 로마자, 그 아래 작은 마지막 학습 날짜, 선택 언어 뜻, 최근 자기평가 배지를 표시한다. 미학습은 선택 언어의 ‘아직 학습하지 않음’이다. `New`를 모든 언어에서 영어로 고정하지 않는다.
- 날짜는 저장한 마지막 UTC 시각을 현재 기기 시간대와 선택 언어로 표시한다. 오늘/어제/그 이전 현지화 날짜로 구분하며 정확한 모든 시각 목록을 만들지 않는다.
- S09는 사진·단어·로마자·마지막 학습·뜻·단어 듣기·사용 상황·예문/로마자/번역/듣기·팁·출처, 학습한 단어일 때 다음 복습일을 표시한다.
- 상세 열기, 검색, 사진 확대, 음성 재생은 학습 평가·마지막 날짜·다음 복습일을 바꾸지 않는다.
- 빈 검색은 결과 없음+전체 필터/검색 지우기 동작을 제공한다.

### S10·S11·S12·S13 — 계정 연결

- S10은 Google/Apple/이메일/게스트 선택을 현재 시각 구조로 유지한다. 실제 인증 성공 전에는 계정 저장 완료로 표시하지 않는다.
- S11은 이메일 입력·전송. 유효성 오류는 입력 밑에, 요청 중 중복 전송 잠금. 전송 성공 때만 S12·재전송 타이머로 진행한다.
- S12는 숫자 6자리 입력, 붙여넣기 지원, 6자리일 때 Verify 활성, 자동 제출 없음. 만료·잘못된 코드·서버 요청 제한·연결 실패를 구분한다.
- 이메일 OTP 유효 10분, 재전송 최소 60초를 서버 설정으로 맞춘다. 실제 공급자 요청 제한도 존중한다. 앱 내 시연 코드 `111111`이나 성공 우회 로직을 release에 넣지 않는다.
- S13은 게스트·계정의 고유 학습 수, 게스트 기록 병합 / 계정 기록만 사용 / 취소를 제공한다. 최신 단어 상태 전체를 채택하는 병합 규칙은 10장에 따른다.
- 병합 성공 뒤 게스트 진행은 지우고 계정으로 전환한다. 계정만 사용하면 게스트 기록을 별도 공간에 남긴다. 인증/병합 취소·실패는 게스트 진행을 보존한다.
- 계정 연결 뒤 기존 게스트 세션·Undo는 종료한다. 로그인 진입이 결과 화면이었다면 연결 후 홈으로 이동한다.

### S14·S15·S16·S17 — 설정·계정·언어·정보

- 설정은 계정, 설명 언어, 소리 ON/OFF, 사용 안내, 출처, 개인정보, 이용 조건, 앱 버전, 학습 초기화로 구성한다.
- 소리 OFF는 현재 음성을 즉시 멈추고 이후 탭의 재생을 막는다. 언어/소리 설정은 계정 전환과 별개로 기기에 유지한다.
- 계정 화면은 마스킹 식별자, 실제 마지막 동기화 시각, 동기화 상태·재시도, 로그아웃·계정 삭제를 제공한다. 단어별 과거 시각 배열은 없다.
- S16은 Save 전까지 후보만 선택한다. 뒤로 취소 시 기존 언어 유지. Save 후 원래 화면/활성 세션의 같은 단어에 적용하고 기록을 변경하지 않는다.
- S17은 앱에 포함된 출처·개인정보·이용 조건을 오프라인 조회할 수 있다. Typecast 제작 설명·효은 이름·홈페이지와 무료 생성물 이용 범위를 표시한다. 외부 링크만 OS 브라우저로 연다.
- API 키·내부 운영 설정·제작용 콘솔 주소를 사용자 학습 흐름에 노출하지 않는다.

### 5.1 다이얼로그·에러 공통

| 상황 | 주 동작 | 보조/취소 | 보존할 상태 |
| --- | --- | --- | --- |
| 새 세션이 미완료 세션 대체 | 새 세션 | Resume / 취소 | 확정된 단어 기록 |
| 학습 나가기 | 저장하고 나가기 | 계속 학습 | 큐·공개·상세·Undo |
| 방식의 후보 없음 | 단어장 | 닫기 | 기존 세션·기록·Undo 모두 |
| 게스트 초기화 | 확인 | 취소 | 콘텐츠·언어·소리 |
| 계정 초기화 | 온라인 확인 | 취소 | 성공 전 기존 로컬 데이터 |
| 로그아웃 | 확인 | 취소 | 게스트와 해당 계정의 분리 |
| 계정 삭제 | 재인증 후 삭제 | 취소 | 실패 시 계정·학습 상태 |
| 로컬 저장 실패 | 다시 시도 | 현재 카드 유지 | 평가 직전 스냅샷 |
| 동기화 실패 | 재시도 | 오프라인 계속 | 로컬 평가는 성공 상태 유지 |

오류·확인·빈 상태는 8개 언어로 제공한다. 프로토타입에 남은 임시 영어 시스템 문구는 Android 문자열 리소스로 옮겨 번역한다.

## 6. 학습·복습 규칙 — 도메인 구현의 기준

### 6.1 용어와 정렬

- **미학습:** 해당 owner의 유효한 마지막 학습 시각이 없는 단어. 열어보거나 소리만 들은 것은 학습이 아니다.
- **Learned:** 한 번 이상 평가한 활성 단어의 고유 개수. **Got it:** 마지막 평가가 오른쪽인 고유 개수.
- **Due:** `nextDueDate <= 오늘의 기기 현지 LocalDate`인 활성 단어. 다시 학습으로 오늘 복습인 단어도 포함한다.
- `difficultyOrder`는 JSON의 실제 표시/학습 순서다. 동률이면 **숫자로 해석한 wordId** 오름차순이다. 문자열 정렬로 `10`을 `2`보다 먼저 두지 않는다.
- 최초 우선 카드 순서는 출구(30), 약국(15), 분식(0), 편의점(16), 입구(31), 주차장(32)다. 나머지도 JSON의 order를 그대로 쓴다. 매 실행 무작위로 섞지 않는다.
- 단어 하나의 사진이나 번역을 바꿔도 같은 wordId의 진행을 공유한다. 삭제된 ID를 다른 뜻의 단어에 재사용하지 않는다.

### 6.2 후보 구성

카테고리와 활성 콘텐츠 필터를 먼저 적용하고 아래 순서로 정렬한 뒤 **앞의 최대 10개**를 선택한다. 후보 개수 표시는 자르기 전 수량이다.

| mode | 후보 | 정렬 |
| --- | --- | --- |
| `learn` | Due + 미학습 | Due 먼저, Due는 nextDueDate 오래된 순, 이후 stable order; 미학습은 stable order |
| `review` | Due만 | nextDueDate 오래된 순, stable order |
| `unseen` | 미학습만 | stable order |
| `oldest` | 유효 lastLearnedAt이 있는 단어만 | lastLearnedAt 오래된 순, stable order |

`oldest`는 복습 예정일이 미래여도 수동으로 선택할 수 있으며 미학습을 포함하지 않는다. `learn`은 아직 복습일이 오지 않은 단어를 채우기용으로 넣지 않는다. 0개면 빈 상태, 1~9개면 실제 수량의 세션, 10개 이상이면 10개 세션이다.

### 6.3 세션 상태

```kotlin
enum class StudyMode { LEARN, REVIEW, UNSEEN, OLDEST }
enum class Rating { AGAIN, GOT }
enum class Phase { CARD, DETAIL, RESULT }

data class SessionWordState(
    val stageAtStart: Int,
    val hadAgain: Boolean = false,
    val appearances: Int = 0,
    val lastRating: Rating? = null
)
```

JSON/저장 직렬화 값은 소문자 `learn/review/unseen/oldest`, `again/got`, `card/detail/result`로 고정한다. Kotlin enum 이름을 바꿔도 저장 값은 변경하지 않는다.

세션에는 최초 selectedWordIds, 남은 queue, mode, category, revealed, phase, detailWordId, 각 단어의 stageAtStart/hadAgain/appearances/lastRating, 총 ratings를 저장한다. 카드가 한 번 평가될 때 appearances가 증가한다. 단순 표시 횟수나 재실행은 증가시키지 않는다.

### 6.4 평가와 다음 복습일

| 평가 | stage | nextDueDate | 화면 |
| --- | --- | --- | --- |
| AGAIN | 0 | 평가 당시 현지 오늘 | S05 |
| GOT, 세션에서 AGAIN 이력 있음 | 1 | 평가 당시 현지 내일 | 다음 S04 / S07 |
| GOT, 세션에서 AGAIN 이력 없음 | `min(4, stageAtStart+1)` | stage 1: +1일 / 2: +3일 / 3: +7일 / 4: +14일 | 다음 S04 / S07 |

성공 단계는 세션 시작 값을 기준으로 하므로 같은 세션에서 여러 번 평가해도 단계가 누적 상승하지 않는다. 단계·마지막 평가·마지막 시각·복습일은 하나의 스냅샷이다.

**AGAIN 반복 규칙:** 현재 카드를 queue 앞에서 제거하고 appearances를 1 올린다. appearances가 3 미만이면 남은 queue의 `min(2, queue.size)` 위치에 같은 ID를 한 번 삽입한다. 가능하면 두 장 뒤, 두 장 미만이면 끝이다. 세 번째 평가부터는 더 넣지 않는다. GOT은 재삽입하지 않는다.

예시:

| 시작 | 조작 | 기대 결과 |
| --- | --- | --- |
| 새 단어, stage 0 | GOT | stage 1, 내일, 마지막 시각 갱신 |
| stage 2 | GOT | stage 3, +7일 |
| stage 3 | AGAIN → GOT | stage 1, 마지막 GOT 당시 내일 |
| 새 단어 | AGAIN → AGAIN → AGAIN | stage 0, 오늘, 세션 내 3회 후 재삽입 종료 |
| 새 단어 1개 세션 | AGAIN | 자기 자신이 queue 끝에 남고 S05 진입; Continue 후 다시 카드 |
| 아무 단어 | Reveal / 확대 / 듣기 | progress·시각·stage·due 모두 불변 |

고유 단어 최대 10개, 단어당 최대 3회이므로 **총 평가 횟수는 최대 30회**다. 결과는 반복 중 마지막 평가를 기준으로 한다. 사용자가 Continue learning으로 새 세션을 시작하면 새 세션의 한도를 적용한다.

### 6.5 날짜·시계

- `Clock`와 `ZoneIdProvider`를 주입한다. 마지막 학습은 UTC `Instant`의 epoch milliseconds, 복습일은 ISO `yyyy-MM-dd`의 LocalDate로 저장한다.
- ‘오늘’은 세션 시작 때 고정하지 않고 **각 평가 시점**에 다시 계산한다. 23:59에 시작해 00:01에 평가하면 새 날짜 기준이다.
- 복습일은 평가 당시 계산한 달력 날짜다. 여행 중 시간대가 바뀌어도 저장한 due 날짜를 UTC로 재변환하지 않고 현재 현지 오늘과 비교한다. v1의 단순 날짜 규칙이다.
- 마지막 날짜 표시는 UTC 시각을 현재 기기 시간대와 선택 언어로 변환한다. 내부 ISO 날짜와 현지화된 표시 문자열을 분리한다.
- 앱 활성화·자정·시간대 변경 때 통계와 Due 목록을 다시 계산한다. 유효하지 않은 날짜를 조용히 다른 날짜로 만들지 않는다.

### 6.6 원자 저장·입력 잠금·Undo

평가 한 번을 다음 Room 트랜잭션으로 처리한다.

1. 화면 sessionId·현재 queue 첫 ID·답 공개·진행 버전을 확인한다. 중복 터치/키 입력/제스처는 같은 평가가 되도록 직렬화한다.
2. 해당 단어의 **평가 전 진행(없음도 가능)**과 세션 전체를 UndoSnapshot에 저장한다. 이전 Undo는 교체한다.
3. queue·횟수·마지막 평가·stage·lastLearnedAt·due·phase를 계산한다.
4. WordProgress, Session, SessionWordState를 저장하고 계정이면 Outbox를 함께 갱신한다.
5. 커밋 성공 뒤 UI 상태를 방출한다. 저장 실패는 롤백하고 카드를 그대로 유지한다. 서버 통신을 기다리며 로컬 평가를 막지 않는다.

Undo는 직전 **한 번의 평가**만 되돌린다. 이전 진행이 없었다면 새 기록을 제거하고, 있었다면 전체 스냅샷을 복원한다. queue·횟수·hadAgain·lastRating·stageAtStart·phase도 복원한다. 복원 카드는 답 공개 상태, Phase.CARD다. UndoSnapshot은 사용 뒤 비운다. S04/S05/S07에서 같은 규칙을 사용한다.

새 세션·소유자 전환·초기화·계정 삭제 시 이전 Undo를 폐기한다. 서버에 전송된 평가의 Undo는 10장의 조건부 복원 계약을 적용한다. Undo를 ‘새 평가’로 만들거나 마지막 시각을 현재로 덮어쓰지 않는다.

## 7. Kotlin 상태·로컬 데이터 설계

### 7.1 데이터 모델

| 저장소 / 모델 | 키·주요 필드 | 비고 |
| --- | --- | --- |
| Room `ContentMetadata` | contentVersion, schemaVersion, manifestHash | 번들/DB 정합성 |
| Room `Word` | wordId PK, categoryId, targetText, romanization, difficultyOrder, exampleKorean, exampleRomanization, imagePath, active | 정적 데이터 |
| Room `WordTranslation` | (wordId, locale) PK, meaning, context, exampleMeaning, readingTip | 300×8 = 2,400행 |
| Room `AudioAsset` | (wordId, kind) PK, path, sha256, bytes, voice, licenseRef | 600행, 파일은 DB 밖 |
| Room `Owner` | ownerId PK, kind(guest/account), serverUserId?, progressEpoch | 이메일을 PK로 쓰지 않음 |
| Room `ActiveOwner` | singleton PK, ownerId | 계정·세션 전환을 Room 트랜잭션으로 처리 |
| Room `WordProgress` | (ownerId,wordId) PK, rating, stage, lastLearnedAtMs, nextDueDate, localVersion, serverRevision?, progressEpoch | 최신 상태 한 행 |
| Room `StudySession` | sessionId PK, ownerId, mode, category, selectedIds, queue, revealed, phase, detailWordId?, ratings, status, version, startedAt | 기기별 하나의 현재/직전 세션 |
| Room `SessionWordState` | (sessionId,wordId) PK, stageAtStart, hadAgain, appearances, lastRating? | 현재 세션의 임시 집계 |
| Room `UndoSnapshot` | singleton/sessionId, targetOperationId, previousProgress?, previousSession, previousWordStates | 한 개, 사용/새 세션 때 폐기 |
| Room `SyncOutbox` | operationId PK, ownerId, wordId?, kind, payload, baseRevision?, epoch, localVersion, dependsOn?, status, attemptAt | 전송 대기 중에만 유지 |
| DataStore `AppSettings` | onboardingCompleted, locale, soundEnabled | 계정과 분리, 기본 sound=true |
| 보안 저장소 `AuthSession` | provider tokens, expiry, serverUserId | Keystore 기반 보호, 로그/번들에 포함 금지 |

Room Entity와 도메인 모델을 분리한다. 날짜·enum·ID의 TypeConverter는 저장 형식을 명시하고 migration 테스트를 둔다. 스키마 export를 버전 관리한다. destructive migration으로 학습 기록을 초기화하지 않는다.

**전체 학습 이벤트 테이블, 날짜 배열, 학습 횟수 타임라인은 만들지 않는다.** 최근 한 건의 진행, 현재 세션 집계, 직전 Undo와 임시 전송 데이터만 저장한다. 단어가 교체/비활성화되면 기록 ID는 유지하되 현재 합계·학습 후보에서는 제외한다.

### 7.2 상태·패키지 구조

초기 프로젝트는 과도하게 모듈을 쪼개지 않고 `:app` 모듈 안에 다음 책임을 분리한다.

```text
app/
  core/model, core/time, core/database, core/settings
  core/audio, core/content, core/network, core/auth, core/sync
  core/designsystem, core/navigation
  domain/study, domain/progress, domain/account
  feature/onboarding, feature/home, feature/study, feature/wordbook
  feature/settings, feature/auth, feature/account, feature/info
```

필수 도메인 진입점:

```kotlin
interface StudyRepository {
    suspend fun start(mode: StudyMode, category: CategoryId, replace: Boolean): StartResult
    suspend fun reveal(sessionId: String)
    suspend fun rate(sessionId: String, expectedWordId: String, rating: Rating): RateResult
    suspend fun undo(sessionId: String): UndoResult
    suspend fun continueAfterDetail(sessionId: String)
    fun observeSession(): Flow<StudySession?>
}
```

ViewModel은 `StateFlow<UiState>`를 제공하고 Compose는 lifecycle-aware 방식으로 수집한다. UI는 DB/네트워크를 직접 호출하지 않는다. `rate`에는 Mutex와 DB의 session.version 검사를 함께 적용한다. 버튼을 비활성화하는 것만으로 중복 저장을 막았다고 간주하지 않는다.

SavedStateHandle/Saveable은 route, 검색·필터·스크롤 같은 UI 복구에 쓰고, 학습 결과는 Room에 쓴다. 프로세스 복구 때 DB가 기준이며 화면 저장 값이 progress를 덮어쓰지 않는다.

### 7.3 로컬 저장·업데이트

- 최초 번들 import는 콘텐츠 전체 해시·300 ID·2,400 번역·600 오디오 참조를 검사한 뒤 커밋한다. import가 중단되면 재시도 가능해야 한다.
- 콘텐츠 업데이트는 별도 버전의 immutable assets와 DB 변경을 함께 배포한다. 같은 ID의 학습 기록은 유지한다.
- v1에서는 런타임 콘텐츠 다운로드·실시간 TTS·원격 번역을 하지 않는다. 앱 업데이트로 새 콘텐츠를 배포한다.
- Android의 앱 전용 공간만 사용한다. HTML localStorage를 Room이 자동 읽을 수 있다고 가정하지 않는다. 기존 HTML 기록은 개발용 테스트 fixture로만 수동 변환 가능하며 MVP 사용자용 이전 기능은 없다.
- 앱 제거·데이터 삭제 시 게스트 기록은 사라진다. 계정 기록은 서버에 정상 반영된 범위만 복원된다. v1에서는 민감한 인증/학습 데이터의 OS 자동 백업을 비활성화하고 계정 동기화로 복구한다.

## 8. 콘텐츠·사진·음성·다국어 인계

### 8.1 개발콘텐츠 JSON 사용

JSON의 `words`가 현재 HTML에서 추출한 정규화 스냅샷이다. 다음 필드를 그대로 연결한다.

| JSON 필드 | Android 의미 |
| --- | --- |
| wordId / categoryId / difficultyOrder | 영구 ID / 분류 / stable order |
| targetText / romanization | 한국어 단어 / 읽기 보조 |
| exampleKorean / exampleRomanization | 예문 / 예문 읽기 보조 |
| localized[locale].meaning | 대표 뜻 |
| localized[locale].context | 카드 기본 맥락·상세 사용 상황 |
| localized[locale].exampleMeaning | 예문 뜻 |
| localized[locale].readingTip | 단어 구별·읽기 팁 |
| photo.sourceAsset / normalizedCrop | 원본 사진 시트와 선택 셀 |
| photo.nativeAsset | **앞으로 생성할** 네이티브 개별 이미지의 예정 경로 |
| wordAudio / exampleAudio | 실제 MP3 원본 경로·해시·크기와 nativeAsset의 네이티브 복사 경로 |

`sourceRoot`는 작성 기기의 원본 위치 참고값이다. 앱 실행 코드에 Windows 경로를 넣지 않는다. `sourceAsset`, `wordAudio.asset`, `exampleAudio.asset`는 원본 `prototype/` 루트 기준이다. JSON에 적힌 nativeAsset은 아직 생성된 파일이라는 뜻이 아니다.

원본 분포:

| 원본 | 내용 |
| --- | --- |
| `prototype/index.html` | 실행 디자인·현재 동작·포함된 전체 리소스 |
| `assets/sign-photos.png` | 최초 6개, 3열×2행 |
| `assets/sign-photos-01.png` ~ `06.png` | 다음 54개, 각 3×3 |
| `assets/priority-signs-1.png` ~ `5.png` | 추가 30개, 각 3×2 |
| `assets/theme-signs-1.png` ~ `5.png` | 추가 44개, 각 3×3; 마지막 빈 셀은 미사용 |
| `assets/localized-details.json`, `example-readings.json` | 초기 카드 추가 설명·예문 표기 원본 일부 |
| `assets/expanded-vocabulary.json`, `theme-vocabulary.json` | 30개·44개 추가 단어 원본 |
| `assets/audio/catalog.json`, `manifest.json`, `usage-summary.json` | 600개 음성의 텍스트·ID·해시·제작 사용량 |
| 이미지 제작 JSON들 | 생성 프롬프트·사진 셀 매핑·출처 |

### 8.2 사진 추출·패키징

현재 300개 사진은 **AI 합성 학습 자료**다. 실제 특정 매장을 촬영한 것처럼 표기하지 않는다. 원본 이미지 권리 기록은 제작 JSON과 함께 유지한다.

네이티브 개발 시 결정적 import 도구를 만든다.

1. 각 `sourceAsset` 해시와 PNG 크기를 확인한다.
2. `columns=3`, `rows`, `cellIndex` 또는 normalizedCrop으로 해당 셀을 추출한다. 셀 좌표는 왼쪽 위부터 행 우선이다.
3. 원본 폭 W·높이 H에서 경계는 `round(col×W/3)`, `round((col+1)×W/3)`, `round(row×H/rows)`, `round((row+1)×H/rows)`로 계산해 홀수 크기 시트도 처리한다.
4. `content/images/word_000.webp` ~ `word_133.webp`처럼 ID별 한 장을 생성한다. 기본 lossless WebP 또는 원본 PNG로 글자 선명도를 유지한다. 손실 압축 채택 시 한글 가독성 비교 검수를 통과해야 한다.
5. 앱은 개별 이미지만 표시하고 원본 contact sheet와 HTML base64를 앱 안에 중복 포함하지 않는다.
6. 변환 전·후 ID 수와 누락·중복·잘못된 셀을 자동 검사하고 작은 화면에서 육안 비교한다. 생성 도구는 원본을 덮어쓰지 않는다.

사진은 사진자료의 학습 범위를 보여주는 것이며, 가게의 현재 운영 여부·음식 안전·시설 이용 가능 여부를 보증하지 않는다. 음식 재료·채식·비건·알레르기 설명의 구별점은 JSON 그대로 유지한다.

### 8.3 Typecast 음성 구현

- 사용 파일: 효은(Hyoeun), 한국어, ssfm-v30, 속도 0.85, 단어 300+예문 300 MP3. 기존 파일을 재사용하고 개발 중 재생 테스트 때문에 TTS API를 호출하지 않는다.
- 원본 파일명을 유지해 `prototype/assets/audio/00.mp3 → app/src/main/assets/content/audio/00.mp3`, `00-example.mp3 → content/audio/00-example.mp3`처럼 복사한다. ID `0`과 파일명 `00`의 차이를 매핑으로 처리한다.
- Media3의 로컬 asset DataSource로 `asset:///content/audio/00.mp3` 같은 URI를 재생한다. 한 개의 플레이어만 유지하고 파일 교체 시 이전 재생을 중단한다. HTML의 오디오 base64를 Kotlin 문자열로 옮기지 않는다.
- `AudioPlaybackController`는 `Idle/Buffering/Playing(wordId, kind)/Error`를 제공한다. UI 재구성으로 재생을 다시 시작하지 않는다. 클릭한 시점의 wordId/kind로 재생한다.
- 단어 듣기와 예문 듣기는 서로 다른 파일이다. 8개 설명 언어 모두 같은 한국어 음성을 쓴다. 로마자나 번역문을 읽지 않는다.
- 자동 재생 없음. 소리 OFF, 다른 파일 선택, 화면 이동, 앱 백그라운드, 오디오 포커스 상실, 이어폰 분리 때 중단한다. 포커스가 돌아와도 자동으로 이어 재생하지 않는다.
- 음성은 foreground의 짧은 학습 재생이다. 백그라운드 서비스·MediaSession 알림·재생 목록 화면을 만들지 않는다. AudioAttributes는 말소리 콘텐츠로 설정하고 플랫폼 오디오 포커스를 처리한다.
- 빠른 연속 탭에서는 마지막 요청만 유효하다. 이전 요청의 지연된 완료/오류 콜백이 새 재생을 끊거나 오류를 덮어쓰지 않게 generation ID를 비교한다.
- 누락·손상·재생 실패는 선택 언어 오류를 표시한다. 다른 목소리의 기기 TTS로 조용히 대체하지 않는다. 음성 오류가 카드 학습·저장을 막지는 않는다.
- 화면과 소리 설정을 바꿔도 학습 시각은 바꾸지 않는다. 현재 재생 위치는 영구 저장하지 않는다.

제작 사용량은 2026-10-15 확인 기준 15,000 중 총 1,675크레딧, 이 일괄 생성 추가분 1,673, 잔여 13,325였다. 이것은 **제작 기록**이지 앱 재생 제한이나 앞으로의 잔여량 상수가 아니다. 앱 재생은 API를 쓰지 않는다.

무료 플랜 생성물은 출처 표기를 갖춘 비상업용 프로토타입 용도다. 현재 음성을 상업용으로 자동 승인된 것으로 간주하지 않는다. 상업 배포 전 권리 확인 및 적합한 조건으로 재제작/교체가 필요하다. [Typecast API 조건](https://typecast.ai/pricing/api/), [출처 가이드](https://typecast.ai/guideline/).

출처 화면에는 제작 서비스 설명, 캐릭터명, 홈페이지를 넣고 재생 버튼 주변에는 `Typecast · 효은`을 표시한다. 기준 문구:

> This audio was produced with Typecast, an AI virtual actor service. Voice: Hyoeun (효은). https://typecast.ai

### 8.4 언어 리소스

| 앱 locale | Android 문자열 리소스 기본안 |
| --- | --- |
| en | `values/strings.xml` |
| zh-Hans | `values-b+zh+Hans/strings.xml` |
| ja | `values-ja/strings.xml` |
| zh-Hant | `values-b+zh+Hant/strings.xml` |
| fil | `values-b+fil/strings.xml` |
| vi | `values-vi/strings.xml` |
| id | `values-b+id/strings.xml` |
| th | `values-th/strings.xml` |

UI 문자열은 Android 리소스, 단어 콘텐츠는 Room의 locale별 행으로 구분한다. 코드의 영어 리터럴을 제품 문구로 쓰지 않는다. 복수·숫자·날짜는 locale에 맞게 표시하며 한국어·로마자는 공통 콘텐츠로 유지한다.

개발콘텐츠 JSON의 `ui`는 **프로토타입 문자열 스냅샷**이다. release 리소스로 무조건 전체 복사하지 않는다. `nativeUiPolicy`에 따라 `demo/demoCode/restart`는 시연 전용으로 제외하고, `synced/syncNow`의 ‘demo account’·‘demo progress’ 표현은 실제 계정 동기화 문구로 바꾼다. 시연 코드 `111111`은 인증 검증 코드에 사용하지 않는다. 프로토타입의 `New`, 저장·시간 만료·동기화 충돌 같은 코드 내 영어 문구도 네이티브에서 번역된 키로 만든다.

앱 내 언어 선택과 Android 앱별 언어 설정을 같은 상태로 연결한다. Android 13 이상과 이전 버전의 언어 적용 경로를 테스트한다. `AppCompatDelegate.setApplicationLocales`/언어 설정 구성은 공식 안내를 따르며 DataStore와 시스템 설정이 서로 덮어쓰는 루프를 만들지 않는다. [앱별 언어 설정](https://developer.android.com/guide/topics/resources/app-languages).

필수 콘텐츠/문자열 누락은 CI·콘텐츠 import 실패다. 선택한 언어의 설명 일부만 영어로 바뀌는 릴리스를 허용하지 않는다. 지원하지 않는 최초 기기 언어에 영어를 제안하는 것과 누락된 콘텐츠의 영어 혼합은 구분한다.

## 9. 인증·서버 구성

### 9.1 인증 공급자와 환경

선택형 로그인을 유지한다. Google은 Android Credential Manager에서 얻은 자격을 인증 서비스에서 검증하는 경로, Apple은 Android에서도 가능한 외부 OAuth 경로, 이메일은 실제 6자리 OTP 경로를 기본으로 한다. Apple을 위해 iOS SDK를 넣지 않는다. OAuth는 시스템 브라우저/Custom Tab과 검증된 callback, PKCE/state/nonce가 필요한 경로를 사용하며 비밀키를 앱에 포함하지 않는다.

인증 설정·메일 템플릿·이메일 10분 만료·재전송 간격·callback allowlist는 운영 프로젝트에서 실제 구성해야 한다. 공급자의 기본 Magic Link가 그대로 메일로 나가지 않도록 OTP 템플릿을 설정한다. 공급자 제한 응답은 그대로 처리하고 성공처럼 보여주지 않는다. [이메일 OTP](https://supabase.com/docs/guides/auth/auth-email-passwordless), [Google](https://supabase.com/docs/guides/auth/social-login/auth-google), [Apple](https://supabase.com/docs/guides/auth/social-login/auth-apple), [Credential Manager](https://developer.android.com/identity/sign-in/credential-manager-siwg).

| 환경 | 동작 |
| --- | --- |
| local/debug | 오프라인 학습 가능. 인증 테스트 더블은 명시적 debug flavor에서만 사용하고 시연 표시 |
| staging | 실제 테스트 인증 프로젝트·메일·동기화 서버와 연결 |
| release | 실제 공급자 설정·키·서버 권한·callback 검증을 통과한 기능만 성공 처리; 시연 계정·고정 코드 금지 |

Google/Apple 공급자 설정, SMTP/메일 발송 설정, 서버 프로젝트 URL·publishable client key, signing certificate 등록, redirect domain 소유는 외부 구성 작업이다. 아직 해당 자격이 준비되었다고 가정하지 않는다. 구성이 없어도 게스트 학습 구현·내부 APK 검증은 진행할 수 있으나 **실제 인증·동기화의 완료 기준은 통과한 것으로 처리하지 않는다.**

동일한 이메일 문자열만으로 서로 다른 공급자 계정을 합치지 않는다. 서버의 검증된 userId·연결 identity가 기준이다. Apple 비공개 이메일도 이 규칙을 따른다. 앱은 이메일을 로그인 식별 입력과 최소 표시 목적 외에 수집하지 않는다.

### 9.2 토큰·권한

- 인증 서비스가 발급한 userId를 서버 데이터 owner로 사용한다. 요청 body의 임의 userId를 믿지 않는다.
- refresh token은 Keystore 기반 암호화 저장, access token은 필요한 기간만 유지한다. 토큰·OTP·API 키·이메일 전체를 로그에 기록하지 않는다.
- 만료는 한 번의 refresh를 직렬화하고 재시도한다. refresh 실패는 동기화를 대기시키고 재로그인을 안내하되 로컬 기록을 삭제하지 않는다.
- Supabase service-role·SMTP·Apple signing secret·Typecast 키는 서버/제작 환경에만 둔다. APK에는 비밀키가 없어야 한다.
- 서버 테이블은 Row Level Security로 계정별 접근을 강제하고, 클라이언트가 revision/epoch를 마음대로 바꾸지 못하게 서버 함수로 갱신한다.

## 10. 동기화·계정 데이터 계약

### 10.1 기본 원칙

로컬 Room이 UI의 기준이다. 계정 사용자의 평가는 로컬 성공 즉시 적용하고 Outbox로 나중에 서버와 맞춘다. 네트워크 실패는 ‘로컬 저장 실패’로 표시하지 않는다. 게스트의 진행·세션은 서버에 보내지 않는다.

동기화는 로그인 후, 앱 foreground 복귀, 연결 복구, 수동 요청 때 예약한다. WorkManager는 네트워크 연결 제약과 backoff를 사용한다. 항상 실행되는 서비스나 정확한 주기 보장을 전제하지 않는다. [WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent).

- **서버 동기화 대상:** 단어별 최신 진행 스냅샷, 계정 epoch. **기기 전용:** 미완료 세션 큐·현재 상세 단계·스크롤·Undo 원본·소리/언어.
- 단어별 lastLearnedAt이 더 최신인 **전체 스냅샷**을 채택한다. stage는 A기기, due는 B기기에서 섞지 않는다. 같은 시각이면 기존 서버 스냅샷을 유지한다.
- 서버 시각보다 5분을 초과해 미래인 학습 시각은 자동 반영하지 않고 시간 설정 확인 오류를 반환한다. 시계가 틀린 두 기기의 실제 순서를 완벽히 복원할 수는 없다.
- contentVersion이 달라도 같은 wordId의 의미가 유지되는 경우 진행을 합칠 수 있다. 알 수 없는/폐기된 ID는 UI 집계에서 제외하고 서버 응답에서 식별해 격리한다.

### 10.2 충돌·중복·Undo

- 서버는 단어별 단조 증가 revision과 계정 progressEpoch를 부여한다. 클라이언트는 operationId(UUID), baseRevision, epoch, localVersion을 보낸다.
- 같은 operationId는 상태를 다시 적용하지 않는다. 임시 receipt에는 operationId·요청 해시·적용 revision·만료 시각만 저장한다. 과거 학습 스냅샷 목록을 저장하지 않는다. receipt는 30일 후 정리한다.
- 대기 중인 같은 단어 UPSERT는 전송 전 최신 스냅샷으로 합칠 수 있다. 이미 전송 중인 작업은 바꾸지 않고 후속 작업을 의존성 순으로 처리한다.
- 응답이 늦게 도착해도 응답에 대응하는 localVersion보다 새 로컬 버전이 있으면 UI/진행을 덮어쓰지 않는다. ACK는 revision·대기 상태만 갱신한다.
- Undo 대상이 미전송이면 Outbox를 복원 상태로 교체/제거한다. 전송 중이면 로컬을 복원하고 해당 작업 ACK 뒤에 실행할 조건부 UNDO 작업을 넣는다.
- 이미 전송된 평가는 `targetOperationId`가 적용한 서버 revision이 아직 현재일 때만 복원한다. 복원값은 이전 스냅샷 또는 null(이전 미학습)이다. 이 경로만 이전 lastLearnedAt으로 되돌릴 수 있다.
- 다른 기기가 그 revision을 바꿨다면 UNDO는 409로 거절하고 서버 최신 상태로 수렴한다. UI는 취소가 완료되지 않았음을 선택 언어로 알린다. 일반 UPSERT에 오래된 날짜를 넣어 Undo를 흉내 내지 않는다.

### 10.3 API 논리 계약

인증은 공급자 API를 사용하고, 아래 데이터 API는 Supabase Edge Function 또는 PostgreSQL RPC 어댑터로 구현한다. URL prefix가 달라도 필드·권한·원자성·오류 의미는 같아야 한다.

| 논리 API | 요청·응답 핵심 | 수용 기준 |
| --- | --- | --- |
| `GET /v1/me/progress` | Bearer token → serverNow, epoch, snapshotRevision, progress[] | 현재 계정의 최신 상태만 반환 |
| `POST /v1/me/progress:batch` | epoch, operations[{operationId,wordId,baseRevision,localVersion,snapshot}] | 항목별 applied/duplicate/conflict 반환, owner 검증 |
| `POST /v1/me/progress:undo` | operationId, targetOperationId, expectedRevision, epoch, restoreSnapshot? | 대상 revision CAS; null 복원 시 해당 기록 제거 |
| `POST /v1/me/progress:merge` | mergeId, expectedEpoch, guestSnapshots[] | 단어별 최신 전체 스냅샷, 계정 적용 후 확정 응답 |
| `POST /v1/me/progress:reset` | operationId, expectedEpoch | 한 트랜잭션으로 epoch 증가·계정 진행 삭제 |
| `DELETE /v1/me/account` | 최근 재인증, operationId | 인증 계정과 진행을 제거, 재요청도 안전 |

진행 snapshot 필드는 `wordId, rating, stage, lastLearnedAt(UTC ISO-8601), nextDueDate(ISO LocalDate)`다. ownerId·epoch·revision은 서버가 검증한다. HTTP 401 재인증, 403 권한 거절, 409 충돌/epoch 불일치, 422 잘못된 데이터/미래 시각, 429 요청 제한, 5xx 일시 실패를 구분한다. 오류 body는 `code, retryable, retryAfterSeconds?, currentRevision?, currentEpoch?, serverNow`를 제공한다.

현재 규모는 300개이므로 최초 전체 snapshot을 받아도 된다. 서버가 반환 중간에 다른 변경을 섞지 않도록 일관된 snapshotRevision을 반환한다. 무한 전체 다운로드 루프를 만들지 않는다.

### 10.4 병합·초기화·로그아웃·삭제

- 게스트 병합은 서버 성공을 확인한 뒤 하나의 로컬 전환 트랜잭션으로 계정 owner 활성화·게스트 진행 정리·게스트 세션/Undo 종료를 수행한다. 실패하면 게스트 기록은 그대로 남는다.
- ‘계정 기록만’은 게스트 기록을 전송하거나 삭제하지 않는다. 로그아웃 후 그 게스트 공간을 다시 사용한다.
- 계정 초기화는 온라인 확인 후 epoch를 올린다. 서버 성공 뒤 로컬 진행·세션·Undo·이전 Outbox를 비운다. 다른 기기의 이전 epoch 작업은 거절한다.
- 게스트 초기화는 로컬 트랜잭션이며 언어·소리·번들은 유지한다.
- 로그아웃은 현재 계정의 세션·Undo를 끝내고 인증 토큰·계정 표시 캐시를 정리한다. 이미 저장된 계정 데이터/미전송 Outbox는 계정 owner로 격리해 보관할 수 있으나 게스트에게 보이지 않고 토큰 없는 전송은 하지 않는다. 같은 계정 재로그인 시에만 동기화한다.
- 계정 삭제는 네트워크·재인증이 필요하다. 서버 성공 후 해당 계정의 로컬 데이터·토큰·대기열을 제거한다. 실패를 삭제 성공처럼 보여주지 않는다. 사진·음성·게스트 데이터는 계정 삭제 대상이 아니다.

## 11. 개인정보·보안·오프라인 정책

| 항목 | 기준 |
| --- | --- |
| 앱 권한 | 인증·동기화용 INTERNET, 네트워크 상태 확인; 카메라·마이크·위치·외부 저장소·알림 권한 요구 없음 |
| 게스트 수집 | 로컬 무작위 ownerId와 최신 단어 상태, 현재 세션. 서버 전송 없음 |
| 계정 수집 | 검증된 userId, 최소 인증 식별 정보, 단어별 최신 진행, 동기화 메타데이터 |
| 사용 이력 | 전체 평가 시각·발음 녹음·연락처·위치 수집 안 함 |
| 오프라인 가능 | 최초 설치 후 언어·가이드·4개 방식·단어장·사진·음성·게스트 기록·계정 로컬 학습 |
| 온라인 필요 | 최초 로그인·메일·OAuth·계정 복원·동기화·계정 초기화·삭제·외부 출처 링크 |
| 분석/오류 수집 | MVP는 개인 식별 분석 SDK를 기본으로 넣지 않음. 추후 도입 시 별도 고지·최소화 |
| 보관 | 최신 진행만 유지; 현재/직전 세션 임시 데이터는 교체 시 폐기; ACK 완료 Outbox 삭제 |
| 전송 | HTTPS만 사용; cleartext 허용 금지; secret과 OTP를 로그에서 제거 |

같은 기기의 계정 A/B/게스트를 반드시 격리한다. 앱 데이터 초기화·제거의 결과와 계정 서버 데이터 삭제를 개인정보 화면에서 구분한다. Android 시스템 데이터 백업에 인증 토큰을 맡기지 않는다.

## 12. 기능 요구사항·수용 기준 추적

| ID | 요구사항 | 화면/도메인 | 수용 기준 |
| --- | --- | --- | --- |
| FR-01 | 첫 언어 선택·안내 | S00~02 | 8개 언어 제안/선택, 완료 후 홈 |
| FR-02 | 콘텐츠 번들 | 7·8장 | 300 ID·300 사진·600 음성·2,400 번역 연결 |
| FR-03 | 홈 집계 | S03 | 2개 평가 시 `2 / 300`, 콘텐츠 추가 시 자동 분모 |
| FR-04 | 기본 학습 | 6.2 learn | Due 우선+미학습, 최대 10 |
| FR-05 | 복습 | 6.2 review | Due만, 미래 due 제외 |
| FR-06 | 미학습 선택 | 6.2 unseen | 평가 없는 단어만, 빈 후보 기존 세션 보존 |
| FR-07 | 오래된 순 | 6.2 oldest | 미학습 제외, 유효 시각 오래된 순, 미래 due 허용 |
| FR-08 | 뜻 공개 잠금 | S04 | Reveal 전 모든 평가 입력이 기록 불변 |
| FR-09 | 스와이프 | 4.3 | 사진 위 가로 동작, 초록/주황 문자, 세로 스크롤·탭 확대 공존 |
| FR-10 | 자기평가 | 6.4 | 단계·날짜·큐·횟수의 확정 규칙 |
| FR-11 | 다시 학습 | S05 | 맥락·예문·로마자·번역·팁·두 음성, Continue 추가 평가 없음 |
| FR-12 | 반복 제한 | 6.4 | 한 단어 최대 3평가, 세션 최대 30평가 |
| FR-13 | Undo | 6.6·10.2 | 직전 스냅샷 복구, 미학습 삭제 복원, 원격 CAS 충돌 안내 |
| FR-14 | 중단·복구 | 3.2 | 카드/상세·공개·큐·방식·평가 횟수 프로세스 종료 후 일치 |
| FR-15 | 결과·계속 | S07 | 마지막 평가 집계, 원래 mode/category로 다음 세션 |
| FR-16 | 검색·단어장 | S08 | 한국어·로마자·선택 언어 뜻, 필터·순서·결과 수 |
| FR-17 | 마지막 학습 | S08/09 | 최신 날짜만, 미학습 구분, 상세/듣기로 갱신 안 됨 |
| FR-18 | 확대 | S06 | 1~3배, 원래 화면·공개 상태 보존 |
| FR-19 | 음성 | 8.3 | 오프라인 단어/예문 재생, 한 개만 재생, mute/백그라운드/화면 이동 중단 |
| FR-20 | 언어 변경 | S16 | 같은 단어·기록 유지, UI와 콘텐츠 같은 설명 언어 |
| FR-21 | 실제 로그인 | S10~12 | 공급자/메일 검증, 고정 시연 코드 release 제외 |
| FR-22 | 게스트 연결 | S13·10.4 | 병합 성공 후 전환, 실패/취소 보존, 계정만 사용 선택 |
| FR-23 | 계정 동기화 | S15·10장 | offline Outbox, 중복·충돌·epoch·시계 오류 처리 |
| FR-24 | 초기화·로그아웃·삭제 | S14/15 | 확인·원격 성공/실패·소유자 격리 |
| FR-25 | 출처·이용 안내 | S17 | 합성 사진 고지, Typecast·효은·URL·이용 범위, 오프라인 조회 |
| FR-26 | 원자성·복구 | 6.6·7장 | 저장 실패·중복 입력·강제 종료에도 이중 평가 없음 |

## 13. 비기능 요구사항

목표는 Android 기기에서 측정하며 HTML 테스트 결과로 대신 통과 처리하지 않는다. 기준 기기는 RAM 4GB 이상 중급 기기와 최소 지원 API 에뮬레이터다.

| ID | 기준 |
| --- | --- |
| NFR-01 | 비행기 모드 최초 실행에서 콘텐츠·사진·단어/예문 음성·학습·기록이 작동 |
| NFR-02 | warm 화면 전환 300ms 이내 목표, cold 시작 3초 이내 목표; DB import는 측정해 필요 시 시작 상태 표시 |
| NFR-03 | 로컬 음성 탭→재생 300ms 이내 목표; 지연 시 buffering 표시, 네트워크로 대기하지 않음 |
| NFR-04 | 수평 드래그 시 부드러운 렌더링 목표; 메인 스레드에서 이미지 디코딩·JSON 대량 파싱·DB I/O 금지 |
| NFR-05 | 320dp 폭·200% 글자·TalkBack에서 단어/예문/주요 조작이 잘리거나 사라지지 않음 |
| NFR-06 | 색상 외 아이콘·문자로 평가 구분, 평가/확대의 대체 버튼·접근성 action 제공 |
| NFR-07 | 일반 글자 대비 4.5:1, 큰 글자·필수 UI 구성요소의 적합 대비를 검수 |
| NFR-08 | 화면 회전·프로세스 종료·저장 실패·이중 탭·gesture cancel에서도 progress/queue 불일치 없음 |
| NFR-09 | native 번들 중복 제거 후 배포 크기 100MB 이하 목표; 실제 AAB download size 측정, HTML 75.1MiB와 혼동하지 않음 |
| NFR-10 | 다른 userId 데이터 접근 불가, APK secret 0개, 로그에 OTP/token/전체 이메일 없음 |
| NFR-11 | 네트워크 실패가 로컬 학습을 막지 않으며 반복 동기화로 단어 상태가 수렴 |
| NFR-12 | 8개 UI·콘텐츠 번역 완전성 검사, 코드 리터럴·영어 혼합·비정상 날짜 표시 release 차단 |

## 14. 구현·검증 계획

### 14.1 구현 순서

| 단계 | 개발 산출물 | 완료 조건 |
| --- | --- | --- |
| A. 기반 | Kotlin/Compose 프로젝트·테마·내비게이션·Room·설정 | 실제 Android에서 3개 탭·언어·시작 복구 실행 |
| B. 콘텐츠 | JSON import·300 개별 사진·600 MP3·리소스 검사 | 오프라인 단어장·상세·음성 전체 참조 유효 |
| C. 학습 | 4개 방식·Reveal·평가·반복·Undo·세션 복구 | 순수 도메인·Room 원자성·기기 조작 테스트 통과 |
| D. UI 일치 | 홈·카드·확대·상세·결과·설정, 제스처 | 동일 fixture로 HTML과 Android 화면/결과 비교 |
| E. 실제 계정 | Auth·메일·서버/RLS·Outbox·병합·초기화·삭제 | staging에서 다기기·실패·계정 격리 테스트 |
| F. 출시 검수 | 8개 언어·음성 청음·접근성·권리·성능·배포 | 아래 release checklist 충족 |

단계 A~D를 구현하는 동안에도 계정 인터페이스는 정의한다. 테스트 더블은 debug에서만 사용하고 단계 E의 실제 인증 완료와 혼동하지 않는다. 네이티브 앱 구현은 이 문서 갱신 요청의 결과물에 포함되지 않으며 다음 개발 작업이다.

### 14.2 자동 테스트

**콘텐츠:** 300 ID 고유성·카테고리 29/29/42/34·difficultyOrder·8개 locale 필드·한국어/로마자·사진 셀·이미지 변환 결과·600 음성 해시/디코딩·시연 비밀키 부재를 검사한다.

**도메인:** 가짜 Clock로 자정·시간대, 0/1/9/10/10초과 후보, Due/미학습 혼합, 시각 동률, 오래된 순의 미래 due, 세션 내 AGAIN/GOT 조합, 반복 삽입 위치·3회 한도·결과 집계, 같은 mode/category 계속을 검사한다.

**저장:** 평가 중 I/O 실패, 중복 이벤트, 마지막 커밋 전후 프로세스 종료, 미학습의 첫 평가 Undo, 기존 기록 Undo, S05 복구, migration·콘텐츠 업데이트·owner 전환을 검사한다.

**UI/입력:** Reveal 전 잠금, 사진 탭/수평/수직/cancel/짧은 드래그, 오른쪽 초록 체크·왼쪽 주황, 버튼 대체, 확대 복귀, 한국어/로마자/뜻 검색, 언어 저장/취소, 300 분모·단어장 헤더 배지 제거를 검사한다.

**음성:** 단어/예문 정확한 파일, 연속 탭 교체, mute·화면 이동·백그라운드·포커스 상실 중단, 오프라인 재생, API 호출 0회, 듣기 시 기록 불변을 검사한다.

**서버:** 인증 실패/취소/OTP 만료/429, 토큰 갱신, user A/B 권한, 병합 동률·게스트 보존, Outbox 재전송·충돌·Undo 의존성·reset epoch·오래된 응답·미래 시각·실제 삭제를 검사한다.

### 14.3 기기·비교 검증

- API 26, API 33, API 36에서 최소 실행. 작은 휴대폰과 390dp 내외 기기, 넓은 화면을 포함한다.
- 8개 언어와 100%/200% 글자, TalkBack, 시스템 뒤로가기·키보드·회전, 유선/블루투스 출력, 비행기 모드, 느린 네트워크를 확인한다.
- 동일 콘텐츠·owner progress·Clock·세션 fixture로 HTML과 네이티브의 후보 ID, rating 결과, stage, due, 마지막 날짜, 결과 수를 비교한다. 픽셀 단위 CSS 복제가 아니라 정보·동작·시각 우선순위 일치를 확인한다.
- Android의 상태바·IME·권한·에러·생명주기는 네이티브 기준을 사용한다. HTML 시연 로그인으로 인증 테스트를 통과 처리하지 않는다.

### 14.4 출시 전 완료 조건과 실제 의존성

- [ ] 300개 카드·600개 음성·8개 언어 필수 필드와 원어민/한국어 청음 검수 완료.
- [ ] 사진의 한글 가독성·셀 추출·출처와 음성 이용 권리 확인. 상업 배포라면 현재 무료 음성의 허용 범위를 해결.
- [ ] 실제 Google·Apple·메일 인증 구성, SMTP 발송, callback·서명 등록, 서버/RLS 배포·권한 테스트 완료.
- [ ] 실제 계정 동기화·충돌·Undo·초기화·삭제 검증. 시연 코드·가짜 성공·debug 인증 release 제외.
- [ ] 오프라인·접근성·기기·성능·크기·secret 검사 통과.
- [ ] 개인정보처리방침·지원 연락처·스토어 데이터 공개 항목·applicationId·서명키·앱 아이콘/배포 이름 준비.
- [ ] 제출 시점 target API와 Play 정책 재확인, APK/AAB의 실제 설치·업데이트 검증.

위 외부 계정·정책·권리 자료는 아직 구성/승인되었다고 주장하지 않는다. 앱 로컬 기능의 개발 설계는 확정되어 있으며, 외부 설정 항목이 있다는 이유로 화면·학습·번들 구현을 미룰 필요는 없다.

## 15. 이전 문서 대비 최종 정리

| 이전 혼재 내용 | v2.0의 기준 |
| --- | --- |
| iOS·Android / React Native·Expo | Android 네이티브 Kotlin·Compose로 확정 |
| 60·90·300개 누적 수량 | 300개; 모든 UI 수량은 활성 콘텐츠에서 계산 |
| 브라우저 TTS / 생성 시도 중 | 실제 Typecast 단어·예문 MP3 600개, 로컬 재생 |
| 초기 단어 로마자·예문 미표기 | 모든 단어·예문 로마자와 8개 언어 설명 |
| 오른쪽 파랑·사진 버튼 드래그 무시 | 사진 탭/드래그 분리, 초록 체크·주황 반복 |
| 25%·다른 임계값·누적 패치 | 4.3의 20%, 최소 56·최대 90dp로 단일화 |
| Web localStorage·시연 로그인 | Room·DataStore·실제 Auth/서버 계약으로 분리 |
| 실제 촬영 사진이라고 읽힐 수 있는 표현 | 현재는 AI 합성 자료, 출처·권리 검수 명시 |
| 과거 단계별 메모가 본문과 충돌 | 현재 규칙만 본문에 통합, 이 표로 주요 변경 요약 |

## 16. 전체 단어 ID 목록

아래는 현재 실행 HTML에서 추출한 목록이다. 뜻·8개 언어 설명·예문·사진 셀·음성 해시는 개발콘텐츠 JSON을 따른다. ID는 0부터 시작하며, 화면 순서는 ID가 아닌 difficultyOrder를 사용한다.

| wordId | 한국어 | 로마자 | categoryId | difficultyOrder |
| --- | --- | --- | --- | ---: |
| 0 | 분식 | bunsik | food | 2 |
| 1 | 식당 | sikdang | food | 11 |
| 2 | 커피 | keopi | food | 12 |
| 3 | 빵집 | ppangjip | food | 13 |
| 4 | 음식 | eumsik | food | 14 |
| 5 | 포장 | pojang | food | 15 |
| 6 | 배달 | baedal | food | 16 |
| 7 | 메뉴 | menyu | food | 17 |
| 8 | 주문 | jumun | food | 18 |
| 9 | 계산 | gyesan | food | 19 |
| 10 | 물 | mul | food | 20 |
| 11 | 고기 | gogi | food | 21 |
| 12 | 국수 | guksu | food | 22 |
| 13 | 김밥 | gimbap | food | 23 |
| 14 | 매운맛 | maeunmat | food | 24 |
| 15 | 약국 | yakguk | shops | 1 |
| 16 | 편의점 | pyeonuijeom | shops | 3 |
| 17 | 마트 | mateu | shops | 27 |
| 18 | 서점 | seojeom | shops | 28 |
| 19 | 세탁소 | setakso | shops | 29 |
| 20 | 미용실 | miyongsil | shops | 30 |
| 21 | 은행 | eunhaeng | shops | 31 |
| 22 | 시장 | sijang | shops | 32 |
| 23 | 꽃집 | kkotjip | shops | 33 |
| 24 | 안경 | angyeong | shops | 34 |
| 25 | 옷 | ot | shops | 35 |
| 26 | 신발 | sinbal | shops | 36 |
| 27 | 화장품 | hwajangpum | shops | 37 |
| 28 | 문구 | mungu | shops | 38 |
| 29 | 할인 | harin | shops | 39 |
| 30 | 출구 | chulgu | transport | 0 |
| 31 | 입구 | ipgu | transport | 4 |
| 32 | 주차장 | juchajang | transport | 5 |
| 33 | 지하철 | jihacheol | transport | 43 |
| 34 | 버스 | beoseu | transport | 44 |
| 35 | 택시 | taeksi | transport | 45 |
| 36 | 역 | yeok | transport | 46 |
| 37 | 공항 | gonghang | transport | 47 |
| 38 | 표 | pyo | transport | 48 |
| 39 | 환승 | hwanseung | transport | 49 |
| 40 | 엘리베이터 | ellibeiteo | transport | 50 |
| 41 | 계단 | gyedan | transport | 51 |
| 42 | 승강장 | seunggangjang | transport | 52 |
| 43 | 정류장 | jeongnyujang | transport | 53 |
| 44 | 화장실 | hwajangsil | transport | 54 |
| 45 | 금연 | geumyeon | notices | 55 |
| 46 | 영업중 | yeongeopjung | notices | 56 |
| 47 | 휴무 | hyumu | notices | 57 |
| 48 | 환영 | hwanyeong | notices | 58 |
| 49 | 예약 | yeyak | notices | 59 |
| 50 | 무료 | muryo | notices | 60 |
| 51 | 유료 | yuryo | notices | 61 |
| 52 | 주의 | juui | notices | 62 |
| 53 | 위험 | wiheom | notices | 63 |
| 54 | 출입금지 | churipgeumji | notices | 64 |
| 55 | 비상구 | bisanggu | notices | 65 |
| 56 | 안내 | annae | notices | 66 |
| 57 | 문의 | munui | notices | 67 |
| 58 | 대기 | daegi | notices | 68 |
| 59 | 만석 | manseok | notices | 69 |
| 60 | 병원 | byeongwon | transport | 70 |
| 61 | 응급실 | eunggeupsil | transport | 71 |
| 62 | 경찰서 | gyeongchalseo | transport | 72 |
| 63 | 영업시간 | yeongeopsigan | notices | 73 |
| 64 | 준비 중 | junbi jung | notices | 74 |
| 65 | 주문 마감 | jumun magam | notices | 75 |
| 66 | 품절 | pumjeol | notices | 76 |
| 67 | 셀프 | selpeu | food | 77 |
| 68 | 반납 | bannap | notices | 78 |
| 69 | 결제 | gyeolje | shops | 79 |
| 70 | 카드 | kadeu | shops | 80 |
| 71 | 현금 | hyeongeum | shops | 81 |
| 72 | 영수증 | yeongsujeung | shops | 82 |
| 73 | 교통카드 | gyotongkadeu | transport | 83 |
| 74 | 충전 | chungjeon | transport | 84 |
| 75 | 잔액 | janaek | transport | 85 |
| 76 | 타는 곳 | taneun got | transport | 86 |
| 77 | 내리는 곳 | naerineun got | transport | 87 |
| 78 | 소화기 | sohwagi | notices | 88 |
| 79 | 대피 | daepi | notices | 89 |
| 80 | 미끄럼 주의 | mikkeureom juui | notices | 90 |
| 81 | 매진 | maejin | notices | 91 |
| 82 | 쓰레기통 | sseuregitong | notices | 92 |
| 83 | 환불 | hwanbul | shops | 93 |
| 84 | 환전 | hwanjeon | shops | 94 |
| 85 | 매표소 | maepyoso | transport | 95 |
| 86 | 방향 | banghyang | transport | 96 |
| 87 | 호텔 | hotel | transport | 97 |
| 88 | 프런트 | peureonteu | transport | 98 |
| 89 | 짐 보관 | jim bogwan | transport | 99 |
| 90 | 돼지고기 | dwaejigogi | food | 100 |
| 91 | 소고기 | sogogi | food | 101 |
| 92 | 닭고기 | dakgogi | food | 102 |
| 93 | 해산물 | haesanmul | food | 103 |
| 94 | 새우 | saeu | food | 104 |
| 95 | 우유 | uyu | food | 105 |
| 96 | 계란 | gyeran | food | 106 |
| 97 | 땅콩 | ttangkong | food | 107 |
| 98 | 밀 | mil | food | 108 |
| 99 | 채식 | chaesik | food | 109 |
| 100 | 비건 | bigeon | food | 110 |
| 101 | 알레르기 | allereugi | food | 111 |
| 102 | 출발 | chulbal | transport | 112 |
| 103 | 도착 | dochak | transport | 113 |
| 104 | 열차 | yeolcha | transport | 114 |
| 105 | 승차권 | seungchagwon | transport | 115 |
| 106 | 개찰구 | gaechalgu | transport | 116 |
| 107 | 출국 | chulguk | transport | 117 |
| 108 | 입국 | ipguk | transport | 118 |
| 109 | 수하물 | suhamul | transport | 119 |
| 110 | 탑승구 | tapseunggu | transport | 120 |
| 111 | 보관함 | bogwanham | transport | 121 |
| 112 | 면세 | myeonse | shops | 122 |
| 113 | 세금 환급 | segeum hwangeup | shops | 123 |
| 114 | 교환 | gyohwan | shops | 124 |
| 115 | 가격 | gagyeok | shops | 125 |
| 116 | 계산대 | gyesandae | shops | 126 |
| 117 | 여권 | yeogwon | shops | 127 |
| 118 | 접수 | jeopsu | shops | 128 |
| 119 | 번호표 | beonhopyo | shops | 129 |
| 120 | 객실 | gaeksil | transport | 130 |
| 121 | 체크인 | chekeuin | transport | 131 |
| 122 | 체크아웃 | chekeuaut | transport | 132 |
| 123 | 조식 | josik | food | 133 |
| 124 | 관광안내소 | gwangwangannaeso | transport | 300 |
| 125 | 분실물 | bunsilmul | notices | 135 |
| 126 | 남자 | namja | notices | 136 |
| 127 | 여자 | yeoja | notices | 137 |
| 128 | 장애인 | jangaein | notices | 138 |
| 129 | 휠체어 | hwilcheeo | notices | 139 |
| 130 | 수유실 | suyusil | notices | 140 |
| 131 | 유모차 | yumocha | notices | 141 |
| 132 | 재활용 | jaehwaryong | notices | 142 |
| 133 | 분리수거 | bullisugeo | notices | 143 |

## 17. 공식 기술 근거와 확인일

확인일: 2026-10-15. 아래는 선택한 Android/인증 구성의 기술 근거다. 제품의 복습 간격·카테고리·화면 구조는 이 문서의 자체 설계 결정이며 공식 플랫폼이 정한 학습법이라는 의미가 아니다.

| 자료 | 적용 범위 |
| --- | --- |
| [Jetpack Compose](https://developer.android.com/compose) | Kotlin 네이티브 UI |
| [Android 아키텍처 권고](https://developer.android.com/topic/architecture/recommendations) | UI 상태·ViewModel·데이터 계층 분리 |
| [Room](https://developer.android.com/training/data-storage/room) | 로컬 구조화 데이터 |
| [Media3 ExoPlayer](https://developer.android.com/media/media3/exoplayer) | 로컬 음성 플레이어 |
| [앱별 언어 설정](https://developer.android.com/guide/topics/resources/app-languages) | 앱 내/시스템 설명 언어 연계 |
| [WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent) | 지속 가능한 대기열 전송 예약 |
| [Play target API](https://developer.android.com/google/play/requirements/target-sdk) | 제출 시 API 요구 확인 |
| [Supabase 이메일 OTP](https://supabase.com/docs/guides/auth/auth-email-passwordless) | 실제 이메일 코드와 템플릿·만료 설정 |
| [Google 인증](https://supabase.com/docs/guides/auth/social-login/auth-google) · [Credential Manager](https://developer.android.com/identity/sign-in/credential-manager-siwg) | Android Google 로그인 |
| [Apple 인증](https://supabase.com/docs/guides/auth/social-login/auth-apple) | Android 외부 OAuth 경로 |
| [Typecast API 요금/사용 조건](https://typecast.ai/pricing/api/) · [출처 가이드](https://typecast.ai/guideline/) | 현재 무료 음성의 이용 범위·표시 |
