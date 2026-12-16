# ADR 0003 — 계정 작업의 영속 복구

서버와 Android Room/Keystore를 하나의 원자 transaction으로 묶을 수 없다. 요청 UUID·owner·epoch·종류·확인 여부를 Room journal에 먼저 기록하며, 서버 성공을 저장한 뒤 로컬 정리를 한다. 저장소 오류/종료 시 동일 journal을 재개한다. journal이 있는 동안 일반 학습 명령과 계정 교체를 거절한다.

RESET은 server epoch 증가가 확인되어야 진행을 지운다. LOGOUT은 성공 또는 이미 만료된 인증 확인 뒤 토큰을 지우고 guest로 돌아간다. DELETE는 서버의 true 또는 삭제 완료 receipt가 있어야 로컬 owner를 영구 제거한다. receipt의 무작위 작업 UUID·owner UUID SHA-256은 응답 유실/다른 기기 삭제 복구용 기술 메타데이터이며 이메일/토큰/학습 데이터가 아니다. 공개 RPC는 완료 boolean만 반환하고 계정 접근 권한을 부여하지 않는다. 기술 receipt의 운영 보존 정책과 사용자 고지 검수는 출시 gate에서 확인한다.

로그아웃 시 미전송 계정 기록은 이 기기의 계정 archive에 보존한다. 같은 계정으로 재인증하면 이어서 전송한다. 다른 계정에는 섞이지 않는다. 삭제 시 해당 archive도 제거한다. 사용자 언어/소리 설정은 계정 작업으로 변경하지 않는다.
