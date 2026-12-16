# 300단어 · 상황별 수업 확장

2026-10-26. HTML의 기존 134개를 보존하고 Android에 166개를 추가한다. 기존 wordId 0–133은 재번호를 부여하지 않으며 신규는 134–299다. 설명 언어 8개를 유지한다.

- `words.psv`, `build_words.py`, `context-notes.psv`, `apply_notes.py`, `words.json`: 단어·예문·로마자·8개 언어 설명 원본. 문화적 오해가 쉬운 인분·공깃밥·곱빼기·반찬·갈비·순두부·1인1메뉴·급행·상행·하행·간편결제·보증금·대여·교통약자석에는 별도 설명이 있다.
- `lessons.psv`, `lessons.json`, `lesson-ui.json`, `interface.psv`: 6개 주제, 34개 수업, 각 8–10개 고정 표현. 전체 300개를 포함하고 상황에 따라 일부 표현은 중복된다.
- `photos/sheet-00.png`–`sheet-27.png`, `photo-prompts.json`: 기존 방식과 같은 image_gen 합성 사진 원본과 전체 프롬프트. 3×2 격자를 비율로 잘라 개별 WebP·썸네일 166쌍을 만든다. 마지막 시트의 빈 두 칸은 사용하지 않는다. 실제 매장 촬영 사진이 아니다.
- `media.json`: 사진 원본·셀·SHA와 Typecast MP3 참조. APK는 개별 WebP와 MP3만 포함하고 원본 시트는 포함하지 않는다.

## 재현

Python 3.10에서 `python -m pip install -r tooling/android/requirements-content-generation.txt` 후 저장소 루트에서 실행한다.

```powershell
python content/expansion-300/build_words.py
python content/expansion-300/apply_notes.py
node tooling/android/export-catalog.cjs
node --test tooling/android/expanded-content.test.cjs
```

이미 생성된 텍스트·미디어는 Git에 포함한다. 일반 빌드·테스트는 외부 TTS 호출이나 Python 설치가 필요 없다. 사진·MP3를 다시 가져와야 할 때만 `python tooling/android/import-expanded-media.py <ignored-generation-directory>`를 사용한다. 해당 디렉터리는 생성 MP3와 해시·텍스트가 든 progress.json을 포함해야 한다.

음성 생성 도구 `generate-expanded-audio.py`는 기본 dry-run이며 명시적 `--generate --key-file <Git 외부 키 파일>` 없이는 API를 호출하지 않는다. 기존 파일은 해시와 텍스트로 재사용하며 무료 플랜·잔여량·동시 요청 2개를 확인한다. 키는 앱·Git·문서에 포함하지 않는다. 읽기/예문을 고치면 기존 음성을 무조건 재사용하지 말고 재생성 범위와 무료 잔여량을 다시 확인한다.

## Typecast 제작 기록과 한계

기존 효은(Hyoeun), `tc_691d49ccc47926d741f15913`, `ssfm-v30`, 한국어, tempo 0.85, MP3, -16 LUFS 설정을 유지했다. 신규 단어 166 + 예문 166 = 332개를 만들었고 기존 268개와 합쳐 600개다. 무료 15,000 중 사용량은 제작 전 1,675 → 제작 후 4,588(증가 2,913, 초기 확인 요청 2글자 포함)이다. 유료 플랜 변경·결제는 하지 않았다. 개별 음성의 파일 해시와 바이트·길이는 audio-manifest.json에 있다.

무료 API 제작 음성은 비상업적 이용·출처 표시 조건이 있다. 광고를 넣어 공개 배포하려면 상업 이용 권한을 별도로 해결해야 한다. 기존 attribution과 release gate를 유지한다. [공식 요금·권리 안내](https://typecast.ai/pricing/api/). 파일 디코드 검사는 사람의 한국어 청음 검수가 아니다. 8개 언어 콘텐츠는 AI 초안이며 신규 1,328개 승인 기록도 DRAFT로 보존한다. 영어·일본어를 우선 검수하되 원어민·한국어 의미 승인 없이 PUBLISHED로 승격하지 않는다.

## QA 후속 교정 · 2026-10-26

[QA 7건 수정 결과](../../docs/progress/qa-content-remediation-20261026.md). `english-examples.psv`는 신규 166개의 독립 영어 예문 원본이고 `romanization-corrections.json`은 확인한 음운 변화의 보정 목록이다. 읽기 팁의 위치 안내와 일본어 단위도 원본에서 고친다.

수정된 한국어 예문은 조사 45개와 건너편 질문 1개이며, 예문 MP3 46개만 같은 목소리 설정으로 다시 만들었다. 기존 제작 뒤 무료 사용량 4,588에서 936글자 추가하여 5,524/15,000이다. 전체 번들은 여전히 300단어·600음성이며 바뀌지 않은 554개를 재사용한다.

부분 재생성에는 `generate-expanded-audio.py --ids <comma-separated-IDs> --kind example --output-dir artifacts/<new-run>`을 사용한다. 기본 dry-run으로 대상 수·예산을 확인한 뒤 승인된 무료 범위에서만 `--generate --key-file <Git-외부-파일>`로 실행한다. 완료된 디렉터리는 `import-corrected-audio.py <directory>`로 반영한 뒤 native export·회귀 검사를 수행한다. 원문이 바뀐 이전 캐시를 조용히 덮어쓰거나 한국어만 바꾸고 음성을 그대로 두지 않는다. 전체 원본 import에 예전 오디오 캐시를 넣으면 원문 불일치 검사가 차단하는 것이 정상이다.
