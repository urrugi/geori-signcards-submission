"""Package an explicitly unapproved private debug RC from a clean Git revision.
No credentials, cloud uploads, release-gate bypasses, or store publishing.
"""
from pathlib import Path, PurePosixPath
import hashlib, json, shutil, subprocess, zipfile

ROOT=Path(__file__).resolve().parents[2]
def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT).decode('utf-8').strip()
def digest(path):return hashlib.sha256(path.read_bytes()).hexdigest()
def validate_source_path(name):
 path=PurePosixPath(name);assert path.parts[0]=='geori-source' and '..' not in path.parts and not path.is_absolute()
 assert '.git' not in path.parts and 'local.properties' not in path.parts
 assert not name.lower().endswith(('.keystore','.jks','.p12','.pfx')),'Signing credential in source archive'
 assert not any(p.startswith('.env') and p!='.env.example' for p in path.parts),'Environment credential file in source archive'
def main():
 assert not git('status','--porcelain'),'Commit all intended source/report changes before packaging'
 commit=git('rev-parse','HEAD');out=ROOT/'artifacts/releases/phase50';out.mkdir(parents=True,exist_ok=True)
 apk=ROOT/'app/build/outputs/apk/debug/app-debug.apk';apk_hash=digest(apk)
 matrices={api:json.loads((ROOT/f'docs/progress/phase48-api{api}.json').read_text(encoding='utf-8')) for api in [26,34,36]}
 for api,report in matrices.items():
  assert report['api']==str(api) and report['failed']==0 and report['passed']>0 and report['status'] in ['PASS','PASS_WITH_EXPLICIT_SKIPS'],f'API {api} regression not green'
  assert report['apkSha256']==apk_hash,f'API {api} verified a different APK'
 core=json.loads((ROOT/'docs/progress/phase48-core.json').read_text())
 assert set(core)=={'domain','application','adapters/local','adapters/remote','presentation'}
 assert all(row['tests']>0 and row['failures']==0 for row in core.values()),'Core regression not green'
 coverage=json.loads((ROOT/'docs/progress/coverage-followup.json').read_text(encoding='utf-8'))
 coverage_passed=True
 for counter,threshold in [('LINE',95),('BRANCH',90)]:
  metric=coverage['metrics'][counter];covered=metric['covered'];missed=metric['missed']
  assert type(covered) is int and type(missed) is int and covered>=0 and missed>=0 and covered+missed>0,'Invalid coverage counters'
  coverage_passed=coverage_passed and covered*100 >= threshold*(covered+missed)
 # The measured counters decide; a stale PASS label must not remove an actual blocker.
 coverage={**coverage,'status':'PASS_THRESHOLD' if coverage_passed else 'BLOCKED_THRESHOLD'}
 scan=json.loads((ROOT/'docs/progress/phase48-security-scan.json').read_text())
 assert scan['status']=='PASS' and not scan['findings'],'Known credential scan failed'
 assert scan.get('apkSha256')==apk_hash,'Security scan verified a different APK'
 assert digest(ROOT/'prototype/index.html')=='5bcf1dfa856e2cc5397234440fc95c6a39b472e50b4894885d1f9db98514b4ff','Frozen HTML changed'
 # Reject credential filenames before producing any archive, including a failed attempt's output.
 tracked=subprocess.check_output(['git','ls-files','-z'],cwd=ROOT).decode('utf-8').split('\0')
 for name in filter(None,tracked):validate_source_path('geori-source/'+name)
 shutil.copy2(apk,out/'geori-private-debug.apk')
 archive=out/'geori-source.zip'
 subprocess.run(['git','archive','--format=zip','--prefix=geori-source/','--output='+str(archive),commit],cwd=ROOT,check=True)
 with zipfile.ZipFile(archive) as bundle:
  assert bundle.testzip() is None,'Corrupted source archive'
  for name in bundle.namelist():
   validate_source_path(name)
  for required in ['README.md','docs/progress/phase50.md','docs/progress/phase48-acceptance.json','docs/RELEASE-GATES.md','docs/progress/coverage-followup.json']:
   assert 'geori-source/'+required in bundle.namelist(),'Missing handoff document: '+required
 for source,name in [('docs/progress/phase50.md','INSTALL-AND-STATUS.md'),('docs/RELEASE-GATES.md','RELEASE-GATES.md')]:shutil.copy2(ROOT/source,out/name)
 modules=['domain','application','test-support','adapters/local','adapters/platform','adapters/remote','presentation','app']
 files=['geori-private-debug.apk','geori-source.zip','INSTALL-AND-STATUS.md','RELEASE-GATES.md']
 manifest={
  'kind':'PRIVATE_DEBUG_RC','approvedForPublicDistribution':False,'sourceCommit':commit,
  'app':{'package':'com.geori.signcards','versionName':'0.1.0','versionCode':1,'minApi':26,'targetApi':36,'signer':'Android Debug; not a production signing identity'},
  'sourceTrees':{module:git('rev-parse',commit+':'+module) for module in modules},
  'artifacts':{name:{'bytes':(out/name).stat().st_size,'sha256':digest(out/name)} for name in files},
  'nativeMatrix':matrices,'coreTests':core,'coreCoverage':coverage,
  'publicReleaseBlockers':['real user JWT flow','independent review of 8 languages','human audio listening and commercial asset rights','human TalkBack session','release/physical-device performance','final privacy and operator approval','production signing/provider registration']+([] if coverage_passed else ['core coverage threshold']),
 }
 (out/'manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
 # Re-read every artifact after writing the manifest, so integrity checks inspect the delivered bytes.
 check=json.loads((out/'manifest.json').read_text(encoding='utf-8'))
 assert not check['approvedForPublicDistribution']
 for name,record in check['artifacts'].items():assert digest(out/name)==record['sha256'] and (out/name).stat().st_size==record['bytes']
 print(json.dumps({'status':'PRIVATE_PACKAGE_INTEGRITY_PASS','publicDistribution':'NOT_APPROVED','sourceCommit':commit,'directory':str(out)},ensure_ascii=True))

if __name__=='__main__':main()
