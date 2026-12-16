import hashlib,json,shutil,subprocess,sys,tempfile,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
class AudioCorrectionToolsTest(unittest.TestCase):
 def setUp(self):
  self.temp=tempfile.TemporaryDirectory(dir=ROOT/'artifacts');self.directory=Path(self.temp.name)
 def tearDown(self):self.temp.cleanup()
 def run_generator(self,*args):
  return subprocess.run([sys.executable,str(ROOT/'tooling/android/generate-expanded-audio.py'),'--ids','137','--kind','example','--output-dir',str(self.directory),*args],capture_output=True,text=True,cwd=ROOT,encoding='utf-8')
 def test_dry_run_selects_only_one_example_without_credentials(self):
  result=self.run_generator();self.assertEqual(0,result.returncode,result.stderr)
  self.assertEqual({'pendingClips':1,'requestedCharacters':len('표지에 “추가 주문”이라고 쓰여 있어요.'),'dryRun':True},json.loads(result.stdout))
  self.assertEqual([],list(self.directory.glob('*.mp3')))
 def test_bad_selection_limit_budget_and_output_are_rejected_before_network(self):
  for args in [('--ids','9999'),('--limit','0'),('--budget-characters','0'),('--output-dir',str(ROOT/'content'))]:
   with self.subTest(args=args):self.assertNotEqual(0,self.run_generator(*args).returncode)
 def test_unchanged_cached_clip_is_reused_and_changed_text_stops(self):
  words=json.loads((ROOT/'content/expansion-300/words.json').read_text(encoding='utf-8'));text=next(w for w in words if w['wordId']=='137')['exampleKorean']
  source=ROOT/'adapters/local/src/main/assets/content/audio/137-example.mp3';shutil.copy2(source,self.directory/source.name)
  entry=dict(file=source.name,textSha256=hashlib.sha256(text.encode()).hexdigest(),sha256=hashlib.sha256(source.read_bytes()).hexdigest())
  index=self.directory/'progress.json';index.write_text(json.dumps({'137/example':entry}),encoding='utf-8')
  result=self.run_generator();self.assertEqual(0,result.returncode,result.stderr);self.assertEqual(0,json.loads(result.stdout)['pendingClips'])
  entry['textSha256']='old-text';index.write_text(json.dumps({'137/example':entry}),encoding='utf-8')
  self.assertNotEqual(0,self.run_generator().returncode)
 def test_importer_rejects_wrong_text_without_changing_asset_manifests(self):
  paths=[ROOT/'adapters/local/src/main/assets/audio-manifest.json',ROOT/'content/expansion-300/media.json'];before=[p.read_bytes() for p in paths]
  (self.directory/'progress.json').write_text(json.dumps({'137/example':dict(id='137',kind='example',file='137-example.mp3',text='wrong')}),encoding='utf-8')
  result=subprocess.run([sys.executable,str(ROOT/'tooling/android/import-corrected-audio.py'),str(self.directory)],capture_output=True,cwd=ROOT)
  self.assertNotEqual(0,result.returncode);self.assertEqual(before,[p.read_bytes() for p in paths])
if __name__=='__main__':unittest.main()
