# ADR-02 — 사용자 입력 버전과 전송 메타데이터

StudyStore.version은 UI가 검증하는 학습 사업 상태의 단조 버전이다. 평가/Reveal/Undo/세션/초기화/owner 전환 또는 서버 snapshot 채택으로 진행·Undo가 달라지면 증가한다. inFlight·Retry-After·동일 snapshot ACK만 달라지면 유지한다. operation UUID/localVersion/serverRevision/owner generation/epoch는 별도 단조 fence로 검증한다. 전송 표식 때문에 화면에 보이는 유효한 평가·Undo가 오래된 입력으로 거절되는 일을 막는다. transport write는 학습 business state를 덮어쓰지 않는다. 원자 Room transaction은 그대로다.

전송하지 않은 평가의 Undo는 서버 CAS를 실행하지 않는다. 최초 학습은 대기 작업만 취소하고, 이전 snapshot이 있으면 LWW UPSERT로 복원한다. 전송 중/성공한 평가만 조건부 UNDO 대상이다. SERVER_WINS/CONFLICT/ClockSkew로 적용되지 않은 작업의 Undo는 타 기기 winner를 바꾸지 않는다. ClockSkew는 같은 operation UUID의 거절 결과가 서버 ledger에 남으므로 무한 재시도하지 않고 서버 snapshot으로 수렴한 뒤 기기 시계 확인/재학습을 안내한다.

서버 reset의 더 높은 epoch가 확인되면 authenticated snapshot을 다시 읽고 owner가 여전히 같을 때 progress/session/Undo/Outbox를 새 epoch로 원자 전환하며 generation을 올린다. 오래된 epoch를 새 작업으로 재업로드하지 않는다. 변경은 최종 HTML의 학습/Undo 동작을 보존하는 실제 동기화 구현 결정이다.
