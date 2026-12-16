# 공개 배포 인수 기준 — 현재 미승인

기능 구현과 공개 배포 승인을 구분한다. 테스트 수나 SQL fixture 성공을 실제 사용자 인증·사람 검수·권리 승인으로 대체하지 않는다. 최종 APK SHA와 기기별 실행 기록은 Phase 48~50 보고서에 연결한다. 아래 미완료 항목이 남아 있으므로 스토어 공개를 진행하지 않는다.

|기준|현재 판정|증거/남은 작업|
|---|---|---|
|최종 HTML/핵사고날·DI|자동 검사 통과|고정 prototype과 8모듈 의존 검사. frozen 설계/계획은 자동 덮어쓰기 하지 않음.|
|JVM·서버 계약|206 JVM·85 Node 통과|core/local/remote/presentation 및 실제 PGlite SQL. Node 개수는 테스트 명세 136개와 다름.|
|Android 매트릭스|자동 회귀 통과|API 26: 52 PASS/1 SKIP, API 34·36: 각각 53 PASS/1 SKIP, 실패 0. 최초 실패와 수정·재실행을 Phase 48에서 구분.|
|core coverage|PASS|전체 domain/application line 97.917%, branch 90.146%; 기준 95%/90%. 분모·제외·기준 변경 없이 verifyCoreCoverage 통과. docs/progress/coverage-followup.json 참조.|
|8개 언어 출판|PENDING|134×8=1,072 bundle DRAFT. 영어·일본어 우선 독립 언어/한국어 의미 검수 후 나머지 6개 검수. verifyContentPublication이 release를 차단.|
|실제 로그인·동기화|PENDING|무료 Supabase/Google debug 설정과 SQL 계약 완료. 본인 Google/메일 링크→병합→오프라인→sync→Undo→로그아웃→재로그인 실제 JWT 종단 미실행. 임의 로그인 메일 미발송.|
|음성·상업 권리|PENDING|268 MP3 hash/Android decode/Media3 playback 검증. 사람 청음과 Typecast 상업 이용 권리·사진 권리 승인 자료 필요. 추가 유료 TTS 호출 없음.|
|접근성|PARTIAL|320dp·200%·8개 언어 및 주요 touch/대비 자동 검사. 실제 TalkBack 탐색 순서·청취 세션 대기.|
|성능·크기|BLOCKED|Phase 45 당시 debug APK 측정 TTFD p95 6840ms, 첫 Media3 PLAYING callback 2040ms. release·실기기 cold/warm/실제 첫 소리와 AAB download size 미검증. 수치를 통과로 해석하지 않음.|
|개인정보·운영 정책|PENDING|PRIVACY-RELEASE-DRAFT.md는 기술 초안. 운영 주체·보존 기간·삭제 receipt·공급자 처리·정식 정책과 권리 고지 승인 필요.|
|보안|PARTIAL|알려진 secret 형식 source/debug APK 검사, backup/cleartext 차단·암호화 vault·RLS 계약 통과. 승인 release 산출물 검사와 실제 사용자 종단 미실행.|
|운영 서명·공급자|PENDING|현재 Android debug 서명. production 서명/Google release SHA 등록 미완료, Apple 미설정. 새로운 자격·결제·약관 동의를 임의 진행하지 않음.|

비공개 debug APK는 위 제한 아래 로컬 기능을 검증하는 용도다. 인증 정보는 Git/채팅/소스 ZIP에 넣지 않는다. 배포용 승인 파일을 AI가 사람 검수로 대신 작성하지 않는다. 오류 수정은 실패 회귀→구현→관련 테스트→커밋→리뷰 순서로 이어간다.
