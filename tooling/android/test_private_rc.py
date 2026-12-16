import hashlib, importlib.util, json, subprocess, tempfile, unittest
from pathlib import Path
from unittest.mock import patch

REAL_ROOT=Path(__file__).resolve().parents[2]
spec=importlib.util.spec_from_file_location('private_rc',Path(__file__).with_name('package-private-rc.py'));rc=importlib.util.module_from_spec(spec);spec.loader.exec_module(rc)

class PrivateRcTest(unittest.TestCase):
 def fixture(self,root,scan_matches=True,credential=False,coverage_passes=True):
  def write(path,value):
   target=root/path;target.parent.mkdir(parents=True,exist_ok=True)
   target.write_bytes(value if isinstance(value,bytes) else value.encode('utf-8'))
  write('.gitignore','artifacts/\n**/build/\n');write('README.md','TEST FIXTURE, NEVER PUBLISH')
  write('prototype/index.html',(REAL_ROOT/'prototype/index.html').read_bytes())
  apk=b'fixture apk bytes';sha=hashlib.sha256(apk).hexdigest();write('app/build/outputs/apk/debug/app-debug.apk',apk)
  for name in ['domain','application','test-support','adapters/local','adapters/platform','adapters/remote','presentation','app']:write(name+'/.keep','fixture')
  for api in [26,34,36]:write(f'docs/progress/phase48-api{api}.json',json.dumps({'api':str(api),'failed':0,'passed':1,'status':'PASS','apkSha256':sha}))
  write('docs/progress/phase48-core.json',json.dumps({m:{'tests':1,'failures':0} for m in ['domain','application','adapters/local','adapters/remote','presentation']}))
  write('docs/progress/coverage-followup.json',json.dumps({'status':'PASS_THRESHOLD' if coverage_passes else 'BLOCKED_THRESHOLD','metrics':{'LINE':{'covered':98,'missed':2},'BRANCH':{'covered':91 if coverage_passes else 70,'missed':9 if coverage_passes else 30}}}))
  write('docs/progress/phase48-security-scan.json',json.dumps({'status':'PASS','findings':[],'apkSha256':sha if scan_matches else '0'*64}))
  for file in ['docs/progress/phase50.md','docs/RELEASE-GATES.md','docs/progress/phase48-acceptance.json']:write(file,'TEST FIXTURE')
  if credential:write('ops/forgotten.keystore','sensitive signing fixture')
  def git(*args):subprocess.run(['git',*args],cwd=root,check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
  git('init');git('add','.');git('-c','user.name=Fixture','-c','user.email=fixture@example.invalid','commit','-m','fixture')
 def run_fixture(self,check,**options):
  parent=REAL_ROOT/'artifacts/phase50-tests';parent.mkdir(parents=True,exist_ok=True)
  with tempfile.TemporaryDirectory(prefix='rc-',dir=parent) as name:
   root=Path(name).resolve();assert root.is_relative_to(parent.resolve())
   self.fixture(root,**options)
   with patch.object(rc,'ROOT',root):check(root)
 def test_private_package_keeps_unapproved_status_and_exact_bytes(self):
  def check(root):
   rc.main();manifest=json.loads((root/'artifacts/releases/phase50/manifest.json').read_text());self.assertFalse(manifest['approvedForPublicDistribution']);self.assertEqual('PRIVATE_DEBUG_RC',manifest['kind'])
   self.assertEqual(hashlib.sha256(b'fixture apk bytes').hexdigest(),manifest['artifacts']['geori-private-debug.apk']['sha256'])
   self.assertNotIn('branch coverage threshold',manifest['publicReleaseBlockers'])
   self.assertNotIn('core coverage threshold',manifest['publicReleaseBlockers'])
   self.assertEqual('PASS_THRESHOLD',manifest['coreCoverage']['status'])
  self.run_fixture(check)
 def test_failed_measured_coverage_remains_blocked_even_with_stale_pass_label(self):
  def check(root):
   path=root/'docs/progress/coverage-followup.json';report=json.loads(path.read_text());report['status']='PASS_THRESHOLD';path.write_text(json.dumps(report))
   subprocess.run(['git','add','.'],cwd=root,check=True,stdout=subprocess.DEVNULL)
   subprocess.run(['git','-c','user.name=Fixture','-c','user.email=fixture@example.invalid','commit','-m','stale label fixture'],cwd=root,check=True,stdout=subprocess.DEVNULL)
   rc.main();manifest=json.loads((root/'artifacts/releases/phase50/manifest.json').read_text())
   self.assertIn('core coverage threshold',manifest['publicReleaseBlockers']);self.assertEqual('BLOCKED_THRESHOLD',manifest['coreCoverage']['status']);self.assertFalse(manifest['approvedForPublicDistribution'])
  self.run_fixture(check,coverage_passes=False)
 def test_stale_security_scan_cannot_approve_different_apk(self):
  def check(root):
   with self.assertRaises(AssertionError):rc.main()
  self.run_fixture(check,scan_matches=False)
 def test_tracked_signing_credential_never_enters_deliverable_source(self):
  def check(root):
   with self.assertRaises(AssertionError):rc.main()
   self.assertFalse((root/'artifacts/releases/phase50/geori-source.zip').exists())
  self.run_fixture(check,credential=True)
 def test_dirty_source_is_not_silently_omitted_from_source_bundle(self):
  def check(root):
   (root/'README.md').write_text('uncommitted change')
   with self.assertRaises(AssertionError):rc.main()
  self.run_fixture(check)

if __name__=='__main__':unittest.main()
