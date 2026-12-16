"""Map frozen specification cases to actual test reports without inventing passes."""
from pathlib import Path
import argparse, hashlib, json, re, xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[2]
GROUPS={
 'AR':['PersistenceContractTest','RestoredStateValidationTest','StudyStoreBoundaryTest','CatalogServiceTest','BootstrapTest'],
 'SEL':['CandidatePolicyTest','HomeModesTest','CatalogReconciliationTest','RestoredContentTest'],
 'STG':['RatingQueueTest','StudyServiceTest','AgainDetailTest'],
 'UND':['StudyUndoTest','StudyServiceTest','StudyStoreBoundaryTest','StudyCancellationTest','StudyStorageTest','SyncRaceTest'],
 'SYN':['SyncBoundaryTest','AcknowledgementBoundaryTest','RemoteResetScreenTest','HomeRetryTest','ProgressSyncTest','AcknowledgementPolicyTest','StudySyncWorkerTest','SyncRaceTest'],
 'GST':['GesturePolicyTest','SwipeTest','CardFlowTest','PhotoDetailTest'],
 'AUD':['PlaybackTest','AudioTest','AudioLifecycleTest','AudioAssetsTest','MediaLatencyProbeTest'],
 'LOC':['WordbookOwnerTest','LanguageTest','LocalizedCatalogTest','SettingsServiceTest','LocaleMatrixTest','DataStorePreferencesTest','RestoredContentTest'],
 'CUL':['LocalizedCatalogTest'],
 'CNT':['CatalogDecoderTest','PhotoAssetsTest','AudioAssetsTest','HomeModesTest','AgainDetailTest'],
 'AUT':['AccountPreviewBoundaryTest','AccountRecoveryBoundaryTest','AuthFailureBoundaryTest','WordbookOwnerTest','EmailAuthTest','GoogleAuthTest','BrowserAuthTest','AccountSwitchTest','SessionServiceTest','AccountMaintenanceTest','AuthViewModelTest','AccountViewModelTest','AccountJournalTest','AccountScreenTest'],
 'DB':['PersistenceContractTest','RestoredStateValidationTest','StudyStorageTest','DataStorePreferencesTest','StudyStoreBoundaryTest','StudyCancellationTest'],
 'LIF':['OnboardingTest','SwipeTest','AudioLifecycleTest','StudyQueriesTest','LargeFontScreenTest'],
 'SEC':['PersistenceContractTest','AccountRecoveryBoundaryTest','AuthFailureBoundaryTest','WordbookOwnerTest','SessionVaultTest','BrowserAuthTest','EmailAuthTest','AccountMaintenanceTest','AccountJournalTest'],
 'MUT':[],
 'ACC':['WordbookOwnerTest','HomeRetryTest','RemoteResetScreenTest','HomeModesTest','OnboardingTest','AgainDetailTest','StudyQueriesTest','PhotoDetailTest','AccountSwitchTest','SettingsTest','AccountScreenTest','GeneratedStudySequenceTest']
}
SPECIAL={
 'AUD-07':('PENDING_HUMAN','268개 파일 청음·발음/문장 검수 미승인'),
 'CUL-01':('PENDING_HUMAN','문화·의미 검수 미승인'),
 'CUL-02':('PARTIAL','환급 의미 fixture 검사는 통과하나 사람 의미 검수 대기'),
 'CUL-03':('PENDING_HUMAN','일시 중단/휴무 의미 검수 대기'),
 'CUL-04':('PENDING_HUMAN','상황 적합성 검수 대기'),
 'CUL-05':('PENDING_HUMAN','영어 134개 bundle 독립 검수 미승인'),
 'CUL-06':('PENDING_HUMAN','일본어 134개 bundle 독립 검수 미승인'),
 'CUL-07':('PENDING_HUMAN','나머지 6개 언어 미승인'),
 'CNT-07':('BLOCKED_RIGHTS','사진/Typecast 상업 이용 권리·최종 고지 승인 대기'),
 'AUT-01':('PARTIAL','OTP 서버 어댑터 계약 통과; 승인 ADR-0001의 무료 메일 링크 사용, 실제 사용자 인증 미실행'),
 'AUT-02':('PARTIAL','단조 시간/OTP 입력 계약 통과; 현재 메일 링크 설정의 실제 로그인 대기'),
 'SEC-01':('PARTIAL','PGlite 및 hosted SQL role 계약 통과; 실제 두 사용자 JWT·동시 연결 미실행'),
 'SEC-02':('PARTIAL','알려진 secret 형식 소스/APK 검사 통과; 승인 release APK/AAB 검사 대기'),
 'SEC-07':('PARTIAL','삭제 journal/receipt/rollback 계약 통과; 실제 사용자 JWT 삭제 종단 미실행'),
 'LIF-05':('PENDING_HUMAN','자동 semantics/touch/큰 글자 증거는 있으나 사람 TalkBack 순서 세션 미실행'),
 'LIF-07':('BLOCKED_PERFORMANCE','debug TTFD p95 6840ms; release/실기기 성능 인수 대기'),
 'LIF-08':('PENDING_MEASUREMENT','정해진 반복·누수/메모리 장시간 실기기 측정 미실행'),
 'ACC-11':('BLOCKED_PERFORMANCE','대비/터치 자동 검사와 debug 원시 측정은 있으나 release/실기기 예산 및 AAB 크기 미검증'),
 'ACC-12':('PARTIAL','1000×80 생성 단계 통과; 실패가 없어서 실패 시 최소화 경로의 실제 재현 증거는 없음'),
 'AR-05':('PARTIAL','실제 DI debug 구성 빌드; coverage 기준 통과, release는 콘텐츠 gate에 차단'),
 'MUT-12':('PARTIAL','주입 오역으로 fixture 테스트 실패를 확인; 사람 검수 미승인'),
}

def main():
 parser=argparse.ArgumentParser();parser.add_argument('--native',nargs='*',default=[]);parser.add_argument('--core',default='docs/progress/test-results/core-jvm.xml');args=parser.parse_args()
 reports=[ROOT/args.core]+[ROOT/p for p in args.native]
 tests=[];inputs=[]
 for path in reports:
  data=path.read_bytes();inputs.append({'path':path.relative_to(ROOT).as_posix(),'sha256':hashlib.sha256(data).hexdigest()})
  for node in ET.fromstring(data).iter('testcase'):
   tests.append({'id':node.attrib.get('classname','')+'.'+node.attrib['name'],'testClass':node.attrib.get('classname','').split('.')[-1],'status':'FAIL' if node.find('failure') is not None or node.find('error') is not None else 'SKIP' if node.find('skipped') is not None else 'PASS','report':path.relative_to(ROOT).as_posix()})
 spec=ROOT/'docs/test-cases.json';source=json.loads(spec.read_text(encoding='utf-8'));mutations=json.loads((ROOT/'docs/progress/phase47-mutations.json').read_text())
 rows=[]
 for case in source['cases']:
  cid=case['id'];group=cid.split('-')[0];classes=GROUPS[group]
  evidence=[t for t in tests if t['testClass'] in classes]
  status,note='PARTIAL','관련 자동 검증 연결. 아래 그룹 증거가 케이스의 모든 조건을 검증했다는 의미는 아니며 수동/통합 인수 검토 필요.'
  exact=[t for t in evidence if cid.replace('-','') in t['id'].replace('-','')]
  if group in ['SEL','STG'] and exact and all(t['status']=='PASS' for t in exact):status,note='VERIFIED_AUTOMATED','해당 정책 경계/순서/간격의 실행 테스트 통과. 고정 날짜는 동등한 상대 날짜 fixture 사용.'
  if group=='MUT':
   mutation=next(r for r in mutations['mutations'] if r['id']==cid);evidence=[{'id':r['test'],'status':'EXPECTED_FAILURE_DETECTED','report':'docs/progress/phase47-mutations.json'} for r in mutation['testFailures']]
   status,note='VERIFIED_MUTATION','실제 소스 변이 후 테스트 실패, 원본 복원 후 전체 baseline 통과'
  if cid in SPECIAL:status,note=SPECIAL[cid]
  if any(t['status']=='FAIL' for t in evidence):status,note='FAILED_RELATED_TEST','관련 회귀 실패 존재. 수정·재실행 전 인수 불가.'
  rows.append({**case,'acceptanceStatus':status,'evidence':evidence,'assessment':note})
 assert len(rows)==136 and len({r['id'] for r in rows})==136
 counts={s:sum(r['acceptanceStatus']==s for r in rows) for s in sorted({r['acceptanceStatus'] for r in rows})}
 result={'specSha256':hashlib.sha256(spec.read_bytes()).hexdigest(),'caseCount':136,'status':'NOT_APPROVED','statusCounts':counts,'executionCounts':{status:sum(t['status']==status for t in tests) for status in ['PASS','FAIL','SKIP']},'executionStatus':'FAIL' if any(t['status']=='FAIL' for t in tests) else 'PASS_WITH_SKIPS' if any(t['status']=='SKIP' for t in tests) else 'PASS','testReports':inputs,'cases':rows}
 (ROOT/'docs/progress/phase48-acceptance.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
 table=['# 136개 명세 케이스와 실행 증거','', '완전한 136개 통과 보고서가 아니다. VERIFIED는 명시된 자동 범위, PARTIAL은 관련 테스트 증거가 있지만 전체 인수 미완료다. 실제 JWT·사람 검수·성능·권리 gate를 자동 테스트 수로 대체하지 않는다. JSON에 원본 report SHA와 실행 test ID를 보관한다.','', '|ID|제목|상태|판정|','|---|---|---|---|']
 table += [f"|{r['id']}|{r['title']}|{r['acceptanceStatus']}|{r['assessment']}|" for r in rows]
 (ROOT/'docs/progress/phase48-acceptance.md').write_text('\n'.join(table)+'\n',encoding='utf-8');print(json.dumps(counts))

if __name__=='__main__':main()
