# 개발 환경과 외부 준비 상태

확인일: 2026-10-20 (Asia/Seoul). 설치 여부와 실제 앱 빌드 검증은 구분한다.

| 항목 | 실제 확인 | 판정/다음 조치 |
| --- | --- | --- |
| OS | Windows build 22631 | Windows 개발 환경 확인 |
| Node | 24.19.0 | Phase 1 도구·node:test 실행 가능 |
| Python | 3.10.7 | 문서/기존 에셋 작업용, 검증 CLI 필수 의존 아님 |
| Android Studio | AI-261.26222.65.2614.16204760 | 설치 확인, IDE 실행/앱 빌드 미검증 |
| PATH Java | Oracle 21.0.6 | java 실행 확인 |
| Studio JBR/JDK | OpenJDK/javac 25.0.3 | 컴파일러 설치 확인; Phase 2 호환 JDK 명시 필요 |
| SDK platform | android-36, android-37.0 | 계획 compile/target 36 설치 확인; 37로 자동 상향하지 않음 |
| Build tools | 36.0.0, 36.1.0 | 설치 확인 |
| ADB | 1.0.41 / 37.0.1-15733141 | 실행 가능, 연결된 기기 없음 |
| AVD | CodexAndroidTest_API36_20260930 | 기존 API 36 설정 확인; 부팅/계측 미실행 |
| 가속 | emulator -accel-check: 0, WHPX usable | 하이퍼바이저 가속 사용 가능 |
| Gradle | 캐시 9.6.0 존재, PATH gradle 없음 | 캐시 버전을 채택한 것은 아님. Phase 2에서 wrapper/AGP/JDK 조합 고정 |
| Kotlin | PATH kotlinc 없음 | Gradle Kotlin plugin으로 구성 예정, Phase 1 장애 아님 |
| 브라우저 | 설치된 Edge + Playwright 1.62.1 | 실제 HTML 실행·58장 캡처·48개 회귀 검사 |

프로젝트용 `JAVA_HOME`, `ANDROID_HOME`은 Phase 2의 호환 도구 선정 후 로컬 설정에 둔다. 특정 개발자의 절대 경로를 빌드 스크립트에 박아 넣지 않는다. local.properties·키·토큰·keystore는 Git에서 제외한다.

## 외부 설정 체크리스트

아래는 계정에 로그인해 확인하지 않았다. 도구가 설치되어 있다는 이유로 준비 완료로 표시하지 않는다. 이번 Phase에서는 외부 API·메일 발송·유료 TTS 호출을 하지 않았다.

| 의존성 | 현재 상태 | 준비할 값/행동(비밀값은 저장소에 기록 금지) | 필요 시점 |
| --- | --- | --- | --- |
| Supabase staging | 미확인 | 테스트 프로젝트·RLS·redirect 허용, service role은 서버만 | 31 |
| Google 인증 | 미확인 | applicationId·테스트 계정·서명 fingerprint·client 설정 | 34 |
| Apple OAuth | 미확인 | 사용 가능한 계정·서비스/redirect 설정·server secret 보관 | 35 |
| 이메일 OTP | 미확인 | 발송 공급자·테스트 허용·만료/재전송 제한 | 33 |
| 서명/Play 계정 | 미확인 | applicationId 확정·서명키 안전 보관·배포 계정 | 34,50 |
| 8개 언어 검수 | 미승인 | 영어/일본어 우선·다른 6개도 역량 있는 검수자 승인 | 28~30,출시 |
| 음성/사진 배포 권리 | 출시 미승인 | 비상업 프로토타입 조건과 출시 용도 권한 확인 | 46,출시 |

이 항목들은 현재 로컬 학습 개발을 막지 않으며 필요한 시점까지 준비한다. 공개 배포를 승인받은 상태도 아니다.
