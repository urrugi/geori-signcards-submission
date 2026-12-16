# Supabase staging 준비

이 폴더에는 실제 Supabase에 적용할 PostgreSQL migration만 둔다. 2026-10-21 무료 서울 staging 프로젝트에 migration 001–005를 적용했고 transactional staging-contract.sql이 통과했다. 실제 JWT/다중 연결 검증은 후속 단계에서 진행한다. 로컬 테스트의 auth.users/auth.uid()는 테스트 파일에서만 만든다. 실제 Supabase는 자체 Auth와 JWT 검증을 사용한다.

1. 무료 staging 프로젝트를 준비한다. 운영 사용자·운영 DB에는 먼저 적용하지 않는다.
2. Dashboard SQL Editor에서 migrations 파일을 번호 순서대로 실행한다. 실제 적용 후 Supabase 계정 두 개로 RLS와 RPC 계약을 다시 검증한다.
3. Project URL과 publishable key를 앱의 로컬 설정에 넣는다. 비밀 키(service_role/secret)와 DB password는 앱/저장소에 넣지 않는다.
4. 인증 공급자·redirect와 Android 서명 설정을 확인한다. 실제 이메일·Google·Apple 로그인은 별도 설정이 필요하다.

`npm test`는 PGlite(PostgreSQL WASM)에서 실제 SQL 제약과 SET ROLE authenticated/anon에 따른 RLS를 실행한다. Supabase hosted Auth, PostgREST, 네트워크/TLS와 운영 PostgreSQL의 동시 연결은 이 테스트의 범위가 아니다. 실제 staging 미검증 상태를 통과로 대체하지 않는다.

공식 기준: [RLS](https://supabase.com/docs/guides/database/postgres/row-level-security), [Database functions](https://supabase.com/docs/guides/database/functions), [PGlite API](https://pglite.dev/docs/api).

클라이언트는 자신의 최신 progress와 owner epoch만 읽는다. 직접 쓰기·epoch/revision 조작·멱등 원장 접근은 거절한다. 쓰기는 인증 uid에서 owner를 정하는 RPC로만 제공한다. word별 최신 기록 한 행만 유지하며, completed_operations는 전송 멱등 원장으로 사용자 학습 이력 화면에 노출하지 않는다. 원장 보존/정리는 재전송 보장과 함께 별도로 운영한다.


Phase 40의 계정 삭제는 `delete_study_account` RPC에서 Auth 사용자와 해당 owner의 기록을 한 transaction으로 삭제한다. 응답 유실 복구를 위해 무작위 operation UUID와 owner UUID의 SHA-256만 별도 receipt로 보관한다. 이메일·토큰·학습 데이터는 receipt에 넣지 않는다. `deletion_confirmed`는 이 식별자로 삭제 완료 여부(boolean)만 확인한다. 삭제된 uid의 잔여 JWT로 owner/학습 기록을 재생성할 수 없으며 auth.users FK가 거절한다. 상세 계약은 `tests/account-delete-contract.sql`이고 hosted staging에서 임시 fixture 전체 ROLLBACK으로 PASS했다. 실제 사용자 JWT 삭제 시나리오는 아직 대기다.

Migration 005는 이미 삭제된 uid의 잔여 JWT가 새 operation UUID로 재시도해도 receipt를 추가하지 않는다. 원래 삭제당 receipt 하나를 유지하고 owner hash 인덱스로 복구를 조회한다. 별도 만료 정책은 아직 정해지지 않았으므로 receipt가 즉시 삭제된다고 안내하지 않는다. hosted 회귀는 005 적용 후 PASS/ROLLBACK이며 실제 사용자 JWT 인증과 구분한다.
