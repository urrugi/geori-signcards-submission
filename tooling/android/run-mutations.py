"""Inject one specified defect at a time; restore exact bytes even on test failure.
Run only with no concurrent Gradle builds. Failure must be an executed test,
never a compilation/download error. Logs are local artifacts, summary is reviewable.
"""
from pathlib import Path
import argparse, hashlib, json, os, subprocess, xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parents[2]
D='domain/src/main/kotlin/com/geori/domain/'
A='application/src/main/kotlin/com/geori/application/'
L='adapters/local/src/main/'
MUTATIONS=[
 ('01',D+'StudyPolicy.kt','date <= today','date < today',':domain:test','com.geori.domain.CandidatePolicyTest'),
 ('02',D+'RatingPolicy.kt','stageAtStart+1','stageAtStart+2',':domain:test','com.geori.domain.RatingQueueTest'),
 ('03',D+'RatingPolicy.kt','rating == Rating.AGAIN && count < 3','rating == Rating.AGAIN && count < 4',':domain:test','com.geori.domain.RatingQueueTest'),
 ('04',D+'RatingPolicy.kt','remaining.add(minOf(2,remaining.size),current)','remaining.add(0,current)',':domain:test','com.geori.domain.RatingQueueTest'),
 ('05',D+'StudyPolicy.kt','compareBy<WordDefinition> { progress.getValue(it.id).lastLearnedAt }','compareByDescending<WordDefinition> { progress.getValue(it.id).lastLearnedAt }',':domain:test','com.geori.domain.CandidatePolicyTest'),
 ('06',A+'StudyPorts.kt','next.copy(version=Math.addExact(before.version,1)','next.copy(version=if(action==StudyAction.Undo)before.version else Math.addExact(before.version,1)',':application:test','com.geori.application.StudyUndoTest'),
 ('07',A+'StudyPorts.kt','fences=before.fences+(undo.wordId to revision)','fences=before.fences-undo.wordId',':application:test','com.geori.application.StudyUndoTest'),
 ('08',A+'AcknowledgementPolicy.kt','if(state.owner != owner) return state','// mutant: owner guard removed',':application:test','com.geori.application.AcknowledgementPolicyTest'),
 ('09',A+'StudyPorts.kt','if (input.commandId in before.recentCommands) reject(StudyFailure.DUPLICATE)','// mutant: duplicate guard removed',':application:test','com.geori.application.StudyServiceTest'),
 ('10',A+'Playback.kt','event.request==value.request && value.status','value.status',':application:test','com.geori.application.PlaybackTest'),
 ('11',L+'kotlin/com/geori/adapters/local/LocalizedCatalog.kt','val data=localized.getJSONObject(language.tag)','val data=localized.getJSONObject(language.tag).also { row -> listOf("meaning","context","exampleMeaning","readingTip").forEach { key -> if(!row.has(key))row.put(key,english.getString(key)) } }',':adapters:local:testDebugUnitTest','com.geori.adapters.local.LocalizedCatalogTest'),
 ('12',L+'assets/catalog.json','"meaning": "Tax refund"','"meaning": "Product refund"',':adapters:local:testDebugUnitTest','com.geori.adapters.local.LocalizedCatalogTest'),
]

def main():
 parser=argparse.ArgumentParser();parser.add_argument('--only',nargs='*');args=parser.parse_args()
 out=ROOT/'artifacts'/'phase47-mutations';out.mkdir(parents=True,exist_ok=True)
 summary_path=ROOT/'docs/progress/phase47-mutations.json'
 summary=json.loads(summary_path.read_text(encoding='utf-8')) if summary_path.exists() else {'scope':'Executed test failures under 12 deliberate defects; human semantic review remains pending','mutations':[]}
 for mid,file,old,new,task,test in MUTATIONS:
  if args.only and mid not in args.only:continue
  target=ROOT/file;original=target.read_bytes();source=original.decode('utf-8');assert source.count(old)==1,(mid,'non-unique mutation anchor')
  prefix=task.removesuffix(':test').removesuffix(':testDebugUnitTest').strip(':').replace(':','/')
  result_dir=ROOT/prefix/'build/test-results'/('testDebugUnitTest' if 'Debug' in task else 'test')
  env=dict(os.environ,JAVA_HOME='C:/Program Files/Java/jdk-21')
  try:
   target.write_bytes(source.replace(old,new).encode('utf-8'))
   command=['pwsh','-NoProfile','-ExecutionPolicy','Bypass','-File',str(ROOT/'tooling/android/gradle.ps1'),task,'--tests',test,'--console=plain']
   run=subprocess.run(command,cwd=ROOT,env=env,capture_output=True,timeout=180)
   log=run.stdout+run.stderr;(out/f'MUT-{mid}.log').write_bytes(log)
   failures=[]
   for xml in result_dir.glob('TEST-*.xml'):
    root=ET.parse(xml).getroot()
    for case in root.findall('testcase'):
     failure=case.find('failure')
     if failure is not None:failures.append({'test':root.attrib['name']+'.'+case.attrib['name'],'type':failure.attrib.get('type','')})
   assertions=failures
   killed=run.returncode!=0 and bool(assertions) and b'> Task '+task.encode()+b' FAILED' in log
   row={'id':'MUT-'+mid,'source':file,'sourceSha256':hashlib.sha256(original).hexdigest(),'status':'KILLED' if killed else 'INVALID_OR_SURVIVED','testFailures':assertions,'exitCode':run.returncode}
   summary['mutations']=[r for r in summary['mutations'] if r['id']!=row['id']]+[row]
   summary['mutations'].sort(key=lambda r:r['id']);summary_path.write_text(json.dumps(summary,indent=2)+'\n',encoding='utf-8')
   print(mid,row['status'],len(assertions),flush=True)
   if not killed:raise RuntimeError('Mutant survived or failed without an executed test failure; inspect log')
  finally:
   target.write_bytes(original)
   assert hashlib.sha256(target.read_bytes()).digest()==hashlib.sha256(original).digest()

if __name__=='__main__':main()
