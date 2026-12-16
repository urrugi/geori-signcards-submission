# Android 빌드

JDK 21, Android SDK 36/build-tools 36.x가 필요하다. `local.properties`에는 각 기기의 SDK 경로를 둔다. 비밀키·개인 경로를 Git에 넣지 않는다.

Windows(PowerShell 7):

```powershell
$env:JAVA_HOME='JDK 21 설치 경로'
./tooling/android/gradle.ps1 verifyArchitecture :domain:test :application:test :app:assembleDebug
./tooling/android/gradle.ps1 :app:connectedDebugAndroidTest
```

Windows의 한글 경로는 Gradle forked JVM 테스트의 classpath 로딩 실패가 재현되므로 실행 도구가 임시 영문 junction을 사용한다. 소스 복사나 새 Git worktree가 아니며 같은 저장소를 가리킨다. 기존 경로를 덮어쓰지 않는다. 이 도구를 통해 빌드하며 AGP 경로 경고를 강제로 무시하지 않는다. UNIX에서는 `bash gradlew`로 같은 task를 실행한다.

고정 버전: AGP 9.4.0 / Gradle 9.6.0 / Kotlin·Compose compiler 2.4.10 / Hilt 2.60.1 / KSP 2.3.12 / Compose BOM 2026.02.01. Java/Kotlin bytecode target은 17, 실행 toolchain은 21이다. Compose의 더 최신 BOM은 compileSdk 37을 요구해 PRD의 compile/target 36을 유지할 수 있는 버전을 선택했다. Wrapper 배포 ZIP SHA-256도 고정했다.

기술 근거: [AGP 9.4 호환표](https://developer.android.com/build/releases/agp-9-4-0-release-notes), [Hilt](https://developer.android.com/training/dependency-injection/hilt-android), [Dagger 릴리스](https://github.com/google/dagger/releases), [KSP 릴리스](https://github.com/google/ksp/releases). 프로젝트에서 실제 빌드와 API 36 계측을 검증한다.

`npm test`는 기준 자료와 아키텍처 검증 도구의 Node 테스트다. Kotlin 테스트와 Android 계측 결과는 Gradle XML/HTML 보고서를 확인한다. 모든 앱 의존성은 고정 버전을 사용한다. 후속 데이터·UI 구현도 핵심에 Android/Room/Hilt를 가져오지 않는다.
