# 거리 · 인터랙티브 HTML 디자인

2026-10-29 최신 디자인 검토본은 [design-review/GEORI-디자인.html](design-review/GEORI-디자인.html)이다. 홈의 학습 단어·배지 두 칸, 오답노트, 전체 34개 수업 미리보기와 최신 설정 구성을 포함하며 Android 앱에 반영했다. 첫 수업만 체험할 수 있는 디자인 검토본으로, 아래의 기존 전체 기능 프로토타입과 구분한다.

PRD·SRS v1.10를 기준으로 만든 모바일 앱 디자인 프로토타입이다. `index.html`을 Chrome 또는 Edge에서 열면 설치나 빌드 없이 실행된다. 사진·CSS·JavaScript가 HTML 안에 포함되어 있다. 데스크톱에서는 모바일 프레임과 시나리오 이동 패널, 작은 화면에서는 전체 화면 앱으로 표시된다.

## 체험 방법

1. 설명 언어를 선택하고 안내를 확인한다.
2. 홈에서 학습을 시작하고 Reveal을 누른다.
3. 왼쪽 드래그 또는 Review again은 자세한 설명을 열고 복습 큐에 넣는다. 오른쪽 드래그 또는 Got it은 다음 카드로 넘어간다.
4. Undo는 직전 평가·복습 큐·마지막 학습 시각을 복구한다.
5. Wordbook에서 단어를 검색하고 마지막 학습 날짜를 확인한다. 상세 보기만으로 날짜는 바뀌지 않는다.
6. 로그인 데모를 체험하려면 Google·Apple을 누르거나 이메일 형식의 샘플 값을 입력한다. 이메일 데모 코드는 **111111**이며 실제 메일은 보내지 않는다.

데스크톱 단축키: Space=뜻 공개, ←=다시 학습, →=익혔어요, Esc=뒤로/중단. 사진은 클릭해 확대하고 +/−, 마우스 휠, 드래그, 두 손가락으로 조작할 수 있다.

## 구현 범위와 한계

- 현재 134개 단어 목록과 8개 언어의 UI·단어 뜻 초안을 제공한다. 번역은 출시 전 원어민 검수가 필요하다.
- v1.1에서 사진 없는 54개 단어에 AI 생성 사진을 추가해 **60개 단어 모두 사진을 제공**한다. 음식·상점 간판뿐 아니라 교통 안내판과 생활 안내문도 포함한다. 기본 세션은 최대 10개 단어다.
- 134개 모든 단어의 기본 맥락, 다시 학습 상황 설명, 한국어 예문 뜻, 읽기 팁을 8개 지원 언어로 제공한다. 영어로 자동 대체하지 않으며, 한국어 예문과 로마자 발음은 학습 내용으로 유지한다. 추가 54개 단어의 번역 원본은 `assets/localized-details.json`에 보관하며 HTML에도 포함한다.
- 학습 시각, 복습 상태, 미완료 세션은 브라우저 localStorage에 저장한다. 모든 학습 시각의 목록은 저장하지 않고, 직전 Undo용 임시 스냅샷과 세션 집계만 유지한다.
- 로그인·계정 연결·삭제·동기화 표시도 로컬 데모다. 실제 Google/Apple 인증, 이메일 발송, 서버 저장, 기기 간 동기화는 구현하지 않았다. 실제 개인정보를 입력할 필요가 없다.
- 현재 발음은 Typecast 효은(Hyoeun) 음성 파일을 사용한다. 단어 134개와 예문 134개를 HTML에도 포함해 오프라인에서 재생한다. 브라우저 TTS나 재생 시 API 호출을 사용하지 않는다.
- 로컬 HTML 파일로 연 경우와 HTTP로 연 경우는 브라우저 저장 공간이 달라 진행 상태가 공유되지 않을 수 있다. 브라우저 저장 데이터 삭제 시 데모 기록도 삭제된다.
- 디자인 프로토타입이므로 실제 배포 환경의 인증 재시도 제한·서버 충돌·권한 정책·백업 삭제를 보증하지 않는다. 제품 출시 검증은 PRD·SRS의 기준을 따로 적용한다.

## 확인한 동작

Edge/Playwright로 첫 실행, 사진 디코딩, 공개 전 평가 제한, 실제 마우스 스와이프, 추가 설명, 재실행 이어하기, Undo와 시각 복원, 세션 결과, 60개 단어 검색, 상세 열람 시 날짜 유지, 빈 검색 결과, 8개 언어, 이메일·코드 오류, 게스트 기록 연결, 초기화 취소·확정, 320/390 너비를 검증한다. 확장 버전은 기본 10개 카드, 같은 세션 단어당 최대 3회 노출(최대 30회 평가)과 60개 단어 상세 사진 로딩을 확인한다. 주요 화면은 캡처해 시각적으로 점검한다. 실제 실행 결과는 검증 후 제작 기록에 추가한다.

## 이미지 제작 기록

사용 스킬: imagegen. 기본 내장 image_gen 도구를 사용했으며 API/CLI 우회는 사용하지 않았다. `assets/sign-photos.png`는 최초 6개 사진의 원본 contact sheet이며 `assets/sign-photos-01.png`~`06.png`는 각 9개 사진을 담은 추가 sheet다. HTML 안에 이미지를 포함하고 각 단어에 해당하는 부분을 표시한다. 실제 가게를 촬영한 사진이 아닌 합성 이미지임을 앱의 Content sources에서도 알린다.

최종 이미지 생성 프롬프트:

> Use case: photorealistic-natural. Asset type: photo assets for an interactive Korean vocabulary mobile prototype. Create ONE landscape contact sheet, exactly 3 columns and 2 rows of equal-sized photos, edge to edge without borders or gutters. Each cell is an independent authentic-looking daylight photograph of a Korean street sign, centered readable sign occupying most of the cell, weathered surfaces and surrounding architecture. No people, no logos, no captions outside photos. Top left: deep blue rectangular subway exit sign with exact Korean text '출구' in bold white and a white arrow. Top middle: small Korean pharmacy storefront sign exact text '약국' in red on ivory, red medical cross. Top right: yellow neighborhood snack-shop sign exact text '분식' in red, modest street storefront. Bottom left: green grocery convenience shop sign exact text '편의점' in white, no actual brand. Bottom middle: blue building entrance plaque exact text '입구' in white. Bottom right: weathered navy parking sign exact text '주차장' in white with P icon. Every Korean text must be accurately readable exactly as specified. Six distinct separate photographs aligned in a strict 3x2 grid, no extra text or watermarks. Photographic realism, candid Korean urban street details, no illustration. Output landscape ratio 3:2.


### v1.1 사진 확장 검증 결과

추가한 54개 사진의 한글을 육안으로 확인했다. Edge/Playwright로 60개 단어 상세의 사진을 오프라인 파일에서 모두 로드하고 placeholder가 없는지 확인했다. 기본 10개 카드 세션, 다시 학습 상세, Undo·마지막 시각, 최대 30회 반복, 검색, 로그인 데모·초기화, 8개 언어 및 작은 화면 회귀 검증을 통과했다. 추가 사진을 앱 안에 포함한 단일 HTML 크기는 약 21.9MB다.

추가 사진은 기본 내장 image_gen 도구로 생성했다. 아래 순서는 각 sheet의 왼쪽 위부터 오른쪽 아래까지이며 단어 ID와 매핑은 assets/image-generation.json에 기록했다.

#### 추가 sheet 1 — 식당, 커피, 빵집, 음식, 포장, 배달, 메뉴, 주문, 계산

최종 생성 프롬프트:

> Use case: photorealistic-natural. Asset type: Korean vocabulary app photographic sign assets. Create one square contact sheet of exactly 3 columns by 3 rows of equal-sized independent square photographs, zero gutters, zero borders, aligned tile edges at exactly thirds. Photorealistic everyday Korean streets and indoor public/shop notice signs. Each cell shows one large clearly readable Korean sign in natural daylight with realistic architectural surroundings. Signs may be storefronts, window stickers, menu plaques or public wayfinding as appropriate to each word. Make the MAIN text exactly the specified word, complete and correctly spelled, no other writing, no English translations, no brands, no people, no watermarks. Vary warm/weathered shop signs, blue/green directional signs, paper notices. The cell order left-to-right top-to-bottom is: 1: "식당"; 2: "커피"; 3: "빵집"; 4: "음식"; 5: "포장"; 6: "배달"; 7: "메뉴"; 8: "주문"; 9: "계산". All nine phrases accurately readable. Main sign occupies central 65 percent, text centered around vertical 40 percent. Do not merge tiles or spill text into neighboring tile. Exactly nine separate street-sign photographs in a precise 3x3 grid. Large square output. No illustrative graphics or UI.

#### 추가 sheet 2 — 물, 고기, 국수, 김밥, 매운맛, 마트, 서점, 세탁소, 미용실

최종 생성 프롬프트:

> Use case: photorealistic-natural. Asset type: Korean vocabulary app photographic sign assets. Create one square contact sheet of exactly 3 columns by 3 rows of equal-sized independent square photographs, zero gutters, zero borders, aligned tile edges at exactly thirds. Photorealistic everyday Korean streets and indoor public/shop notice signs. Each cell shows one large clearly readable Korean sign in natural daylight with realistic architectural surroundings. Signs may be storefronts, window stickers, menu plaques or public wayfinding as appropriate to each word. Make the MAIN text exactly the specified word, complete and correctly spelled, no other writing, no English translations, no brands, no people, no watermarks. Vary warm/weathered shop signs, blue/green directional signs, paper notices. The cell order left-to-right top-to-bottom is: 1: "물"; 2: "고기"; 3: "국수"; 4: "김밥"; 5: "매운맛"; 6: "마트"; 7: "서점"; 8: "세탁소"; 9: "미용실". All nine phrases accurately readable. Main sign occupies central 65 percent, text centered around vertical 40 percent. Do not merge tiles or spill text into neighboring tile. Exactly nine separate street-sign photographs in a precise 3x3 grid. Large square output. No illustrative graphics or UI.

#### 추가 sheet 3 — 은행, 시장, 꽃집, 안경, 옷, 신발, 화장품, 문구, 할인

최종 생성 프롬프트:

> Use case: photorealistic-natural. Asset type: Korean vocabulary app photographic sign assets. Create one square contact sheet of exactly 3 columns by 3 rows of equal-sized independent square photographs, zero gutters, zero borders, aligned tile edges at exactly thirds. Photorealistic everyday Korean streets and indoor public/shop notice signs. Each cell shows one large clearly readable Korean sign in natural daylight with realistic architectural surroundings. Signs may be storefronts, window stickers, menu plaques or public wayfinding as appropriate to each word. Make the MAIN text exactly the specified word, complete and correctly spelled, no other writing, no English translations, no brands, no people, no watermarks. Vary warm/weathered shop signs, blue/green directional signs, paper notices. The cell order left-to-right top-to-bottom is: 1: "은행"; 2: "시장"; 3: "꽃집"; 4: "안경"; 5: "옷"; 6: "신발"; 7: "화장품"; 8: "문구"; 9: "할인". All nine phrases accurately readable. Main sign occupies central 65 percent, text centered around vertical 40 percent. Do not merge tiles or spill text into neighboring tile. Exactly nine separate street-sign photographs in a precise 3x3 grid. Large square output. No illustrative graphics or UI.

#### 추가 sheet 4 — 지하철, 버스, 택시, 역, 공항, 표, 환승, 엘리베이터, 계단

최종 생성 프롬프트:

> Use case: photorealistic-natural. Asset type: Korean vocabulary app photographic sign assets. Create one square contact sheet of exactly 3 columns by 3 rows of equal-sized independent square photographs, zero gutters, zero borders, aligned tile edges at exactly thirds. Photorealistic everyday Korean streets and indoor public/shop notice signs. Each cell shows one large clearly readable Korean sign in natural daylight with realistic architectural surroundings. Signs may be storefronts, window stickers, menu plaques or public wayfinding as appropriate to each word. Make the MAIN text exactly the specified word, complete and correctly spelled, no other writing, no English translations, no brands, no people, no watermarks. Vary warm/weathered shop signs, blue/green directional signs, paper notices. The cell order left-to-right top-to-bottom is: 1: "지하철"; 2: "버스"; 3: "택시"; 4: "역"; 5: "공항"; 6: "표"; 7: "환승"; 8: "엘리베이터"; 9: "계단". All nine phrases accurately readable. Main sign occupies central 65 percent, text centered around vertical 40 percent. Do not merge tiles or spill text into neighboring tile. Exactly nine separate street-sign photographs in a precise 3x3 grid. Large square output. No illustrative graphics or UI.

#### 추가 sheet 5 — 승강장, 정류장, 화장실, 금연, 영업중, 휴무, 환영, 예약, 무료

최종 생성 프롬프트:

> Use case: photorealistic-natural. Asset type: Korean vocabulary app photographic sign assets. Create one square contact sheet of exactly 3 columns by 3 rows of equal-sized independent square photographs, zero gutters, zero borders, aligned tile edges at exactly thirds. Photorealistic everyday Korean streets and indoor public/shop notice signs. Each cell shows one large clearly readable Korean sign in natural daylight with realistic architectural surroundings. Signs may be storefronts, window stickers, menu plaques or public wayfinding as appropriate to each word. Make the MAIN text exactly the specified word, complete and correctly spelled, no other writing, no English translations, no brands, no people, no watermarks. Vary warm/weathered shop signs, blue/green directional signs, paper notices. The cell order left-to-right top-to-bottom is: 1: "승강장"; 2: "정류장"; 3: "화장실"; 4: "금연"; 5: "영업중"; 6: "휴무"; 7: "환영"; 8: "예약"; 9: "무료". All nine phrases accurately readable. Main sign occupies central 65 percent, text centered around vertical 40 percent. Do not merge tiles or spill text into neighboring tile. Exactly nine separate street-sign photographs in a precise 3x3 grid. Large square output. No illustrative graphics or UI.

#### 추가 sheet 6 — 유료, 주의, 위험, 출입금지, 비상구, 안내, 문의, 대기, 만석

최종 생성 프롬프트:

> Use case: photorealistic-natural. Asset type: Korean vocabulary app photographic sign assets. Create one square contact sheet of exactly 3 columns by 3 rows of equal-sized independent square photographs, zero gutters, zero borders, aligned tile edges at exactly thirds. Photorealistic everyday Korean streets and indoor public/shop notice signs. Each cell shows one large clearly readable Korean sign in natural daylight with realistic architectural surroundings. Signs may be storefronts, window stickers, menu plaques or public wayfinding as appropriate to each word. Make the MAIN text exactly the specified word, complete and correctly spelled, no other writing, no English translations, no brands, no people, no watermarks. Vary warm/weathered shop signs, blue/green directional signs, paper notices. The cell order left-to-right top-to-bottom is: 1: "유료"; 2: "주의"; 3: "위험"; 4: "출입금지"; 5: "비상구"; 6: "안내"; 7: "문의"; 8: "대기"; 9: "만석". All nine phrases accurately readable. Main sign occupies central 65 percent, text centered around vertical 40 percent. Do not merge tiles or spill text into neighboring tile. Exactly nine separate street-sign photographs in a precise 3x3 grid. Large square output. No illustrative graphics or UI.



## 영문 발음 표기 추가

60개 단어 모두에 로마자 발음을 추가했습니다. 학습 카드(답 공개 전 포함), 다시 학습 설명, 전체 단어장, 단어 상세, 결과 목록, 사진 확대에서 볼 수 있습니다. 단어장에서는 `chulgu`처럼 로마자로도 검색할 수 있습니다. 마지막 학습 날짜와 발음 듣기는 그대로 제공합니다.

[국어의 로마자 표기법](https://www.law.go.kr/LSW/admRulInfoR.do?admRulSeq=2100000241560&chrClsCd=010201)을 적용하며, 영어식 음성 기호가 아닌 읽기 보조 표기입니다.


## 상세 설명 언어 오류 수정

추가 54개 단어의 상세 설명에 빠져 있던 중국어 간체·번체, 일본어, 필리핀어, 베트남어, 인도네시아어, 태국어를 채웠다. 선택 언어의 기본 맥락과 다시 학습 설명·예문 뜻·읽기 팁을 제공하며, 단어 상세에도 같은 내용을 사용한다. 영어 자동 대체와 번역 대기 안내를 제거했다. 기존 저장 키와 단어 ID를 유지해 학습 기록을 보존한다.


## 선택 학습 방식

홈에서 미학습 단어만 학습하거나, 학습한 단어를 마지막 학습 시각이 오래된 순으로 학습할 수 있다. 선택한 카테고리에서 최대 10개를 구성한다. 오래된 순은 복습 예정일과 무관하게 직접 선택할 수 있고, 미학습 단어는 포함하지 않는다. 결과의 계속 학습도 같은 방식을 유지한다. 대상이 없으면 안내하며, 기존 기록과 미완료 세션은 유지한다.


## 한국어 예문 발음 표기

다시 학습 설명과 단어 상세에 있는 60개 한국어 예문 모두에 영문 발음을 추가했다. 한국어 문장 바로 아래에 작게 표시하고 그 아래에 선택 언어의 뜻을 제공한다. `assets/example-readings.json`에서 예문과 발음 쌍을 관리한다. 조사가 붙으며 이어지는 소리와 활용형을 반영하며, 예문 오디오를 추가한 것은 아니다.


## 2026-10-15 여행 핵심 단어 30개 확장

기존 60개에 조사 보고서의 우선 후보 30개를 추가해 현재는 90개다. 위의 v1.1·발음 추가 등 제작 이력에 나오는 60개 수량은 당시 기준이다.

새 단어 모두 사진·단어 및 예문 로마자 표기·한국어 예문·8개 언어의 뜻과 상세 설명을 제공한다. 각 읽기 팁은 단어의 구별점과 상황을 설명한다. 새 데이터는 assets/expanded-vocabulary.json, 합성 사진은 assets/priority-signs-1.png~5.png다. 내장 image_gen 도구와 imagegen 스킬을 사용했으며 최종 프롬프트 5개와 단어 ID·사진 매핑은 assets/priority-image-generation.json에 기록했다. 기존 단어 ID와 브라우저 저장 키를 유지한다. 음성은 계속 브라우저의 한국어 음성 합성을 사용한다.

검증 결과는 확장 완료 후 아래에 기록한다.

2026-10-15 검증: Edge/Playwright에서 90개 사진의 오프라인 로드, 새 단어의 8개 언어별 상세 240개 화면 및 다시 학습 8개 흐름, 로마자·선택 언어 검색, 320px 줄바꿈, 기존 60개 ID·기록 유지, 새 단어 평가·Undo를 확인했다. 기존 전체 기능 회귀 검증(스와이프, 공개 전 평가 제한, 최대 30회 반복, 재개, 로그인 데모·초기화)과 미학습/오래된 순 선택 검증도 통과했다. 번역은 출시 전 원어민 검수가 필요하다.


## 2026-10-15 테마 단어 44개 확장

최신 콘텐츠는 총 134개다. 위의 제작 이력에 나오는 60개·90개는 당시 기준이다. 조사 보고서의 나머지 44개에 사진, 단어·예문 로마자, 한국어 예문, 8개 언어의 뜻·상황 설명·예문 뜻·단어별 팁을 채웠다. 새 ID는 90~133이며 기존 기록과 미완료 세션은 유지한다. 단어장 상단의 고정 숫자 배지는 제거하고 목록의 실제 단어 수를 표시한다.

새 데이터: assets/theme-vocabulary.json. 합성 사진 원본: assets/theme-signs-1.png~5.png. imagegen 스킬과 내장 image_gen 도구를 사용했으며 최종 프롬프트·사진 순서·ID는 assets/theme-image-generation.json에 저장했다. 마지막 원본의 9번째 칸은 사용하지 않는다. 사진은 실제 촬영 자료가 아니며 앱에도 합성 자료로 고지한다.

원어민 번역 검수와 현장 사진 기반 학습 검증은 출시 전 과제로 남는다. 현재 오디오는 브라우저 음성 합성이며 Typecast API 호출은 수행하지 않았다.

확장 검증 완료: Edge/Playwright에서 새 44개 × 8개 언어의 상세 화면 352개와 언어별 다시 학습 8개 흐름을 확인했다. 134개 사진은 오프라인에서 전부 로드되며, 로마자·선택 언어 검색, 320px 줄바꿈, 기존 90개 기록 보존, 새 단어 평가·Undo, 미학습/오래된 순·카테고리 필터·재개·계정 분리, 스와이프와 최대 30회 반복 등 전체 회귀 검증을 통과했다. 44개 듣기 버튼이 올바른 한국어 단어를 브라우저 음성 합성에 전달하는지 모의 음성 엔진으로 검증했으며 실제 스피커 음질을 검수한 것은 아니다. 제거 요청한 단어장 상단 숫자 배지도 없는 것을 확인했다.


## 2026-10-15 Typecast 단어·예문 음성 적용

최신 음성 구현은 위 제작 이력의 브라우저 TTS 설명을 대체한다. Typecast ssfm-v30 효은(Hyoeun), 한국어, 보통 감정, 속도 0.85로 단어 134개와 예문 134개를 생성했다. assets/audio/의 MP3 268개가 원본이며 index.html에도 포함한다. 기존 단어 Listen은 단어 파일을 재생하고, 다시 학습·단어 상세의 예문에는 8개 언어로 예문 듣기를 제공한다. 재생 시 API 키나 서버가 필요 없고 외부 네트워크 요청도 없다. 다른 음성 시작·화면 전환·소리 끄기·백그라운드 전환 시 기존 재생을 중단한다. 음성만 들어서는 학습 평가나 마지막 날짜가 바뀌지 않는다.

무료 한도 확인: 15,000 중 작업 전 사용량 2, 추가 1,673, 최종 사용량 1,675, 잔여 13,325크레딧. 기존 분식 파일은 재사용했다. 중간 속도 제한 후 이미 완성한 파일은 건너뛰고 요청 간격을 늘려 누락분만 생성했다. 요청 실패를 자동 재전송하지 않는다. scripts/generate-audio.cjs는 무료 플랜·잔여량·최대 신규 글자 수를 검사하며 인증 키는 실행 환경 변수에서만 읽는다.

출처: This audio was produced with Typecast, an AI virtual actor service. Voice: Hyoeun (효은). https://typecast.ai
무료 플랜 음성은 비상업용 프로토타입에 한정되며 출처 표기가 필요하다. 상업 출시 전 해당 권리를 확보하고 적절한 조건으로 음성을 다시 제작해야 한다. 공식 조건: https://typecast.ai/pricing/api/ · https://typecast.ai/guideline/

검증: MP3 268개의 파일 해시·텍스트 매핑·전체 디코딩과 비무음 신호를 확인했다. 오프라인에서 단어·예문 버튼이 실제 내장 음성을 재생하는지, 소리 끄기·빠른 음성 전환·화면 이동 중단, 8개 언어의 예문 버튼과 320px 화면, 상세와 다시 학습의 기록 유지·Undo, 외부 HTTP 요청 0회를 확인했다. 한국어 발음과 자연스러움에 대한 사람의 청음 검수는 별도 출시 전 작업이다. HTML은 약 75.1MB다.


## 2026-10-15 사진 드래그 및 방향 피드백 개선

뜻 공개 후 사진 위에서도 마우스·터치로 평가할 수 있다. 사진을 가볍게 누르면 확대하고, 가로 이동이 시작되면 카드가 제스처를 이어받아 확대 클릭을 억제한다. 터치의 사진 버튼 암시적 캡처를 카드로 넘길 때 발생하는 하위 요소의 캡처 해제는 제스처 취소로 처리하지 않는다. 세로 이동은 스크롤로 유지한다.

오른쪽은 초록색 카드 테두리·옅은 녹색 배경·체크와 선택 언어의 Got it, 왼쪽은 주황색과 Review again을 표시한다. 뜻 공개 전에는 8개 언어로 먼저 뜻을 보라는 안내를 표시하며 평가하지 않는다. 짧은 이동과 취소도 기록을 바꾸지 않는다. 기준 거리는 카드 너비의 20%로, 최소 56px·최대 90px다.

실제 마우스와 Chromium 터치 입력으로 사진 탭 확대, 사진 드래그, 공개 전 잠금, 오른쪽 초록색 체크, 왼쪽 상세 진입, 단일 평가와 Undo, 짧은 이동·취소·세로 스크롤, 8개 언어의 표시를 검증했다. 제스처 CSS 원본은 assets/swipe.css이며 HTML에도 포함한다.
