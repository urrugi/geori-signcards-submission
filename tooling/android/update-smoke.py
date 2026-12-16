"""Verify install -r keeps synthetic guest progress, locale, and queued study.
Use after local-smoke.py on the explicitly owned review emulator; never clear data.
"""
from pathlib import Path
import argparse, hashlib, json, re, sqlite3, subprocess, time, xml.etree.ElementTree as ET

def main():
 parser=argparse.ArgumentParser();parser.add_argument('--adb',required=True);parser.add_argument('--serial',required=True);parser.add_argument('--apk',required=True);parser.add_argument('--baseline-apk');parser.add_argument('--output',required=True);args=parser.parse_args()
 assert args.serial.startswith('emulator-')
 def adb(*values):return subprocess.check_output([args.adb,'-s',args.serial,*values],timeout=40)
 assert adb('emu','avd','name').decode().splitlines()[0] in ['Geori_API34_Review_20261021','Geori_API34_Upgrade_20261021'],'Use the owned Phase 49 fixtures only'
 def installed_hash():
  path=adb('shell','pm','path','com.geori.signcards').decode().strip().removeprefix('package:')
  assert path.startswith('/data/app/') and path.endswith('/base.apk') and re.fullmatch(r'[A-Za-z0-9/_=+.~\-]+',path)
  return adb('shell','sha256sum',path).decode().split()[0]
 before_hash=installed_hash();after_hash=hashlib.sha256(Path(args.apk).read_bytes()).hexdigest()
 if args.baseline_apk:
  assert before_hash==hashlib.sha256(Path(args.baseline_apk).read_bytes()).hexdigest() and before_hash!=after_hash,'The installed baseline must actually differ from the update APK'
 out=Path(args.output);out.mkdir(parents=True,exist_ok=True)
 def stored_schema(label):
  folder=out/label;folder.mkdir(exist_ok=True)
  for name in ['study.db','study.db-wal']:
   result=subprocess.run([args.adb,'-s',args.serial,'exec-out','run-as','com.geori.signcards','cat','databases/'+name],capture_output=True,timeout=40)
   if result.returncode==0:(folder/name).write_bytes(result.stdout)
   else:assert name.endswith('-wal'),'Missing fixture database'
  with sqlite3.connect((folder/'study.db').resolve().as_uri()+'?mode=ro',uri=True) as database:return database.execute('PRAGMA user_version').fetchone()[0]
 def nodes():
  adb('shell','uiautomator','dump','/sdcard/geori-update.xml');data=adb('shell','cat','/sdcard/geori-update.xml');return list(ET.fromstring(data).iter('node'))
 def find(label):
  for node in nodes():
   if label in node.get('text',''):
    bounds=list(map(int,re.findall(r'\d+',node.get('bounds',''))))
    if len(bounds)==4:return bounds
 def wait(label):
  deadline=time.monotonic()+35
  while time.monotonic()<deadline:
   bounds=find(label)
   if bounds:return bounds
  raise AssertionError('Missing update UI: '+label)
 def tap(label):
  x1,y1,x2,y2=wait(label);adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2))
 def screenshot(name): (out/(name+'.png')).write_bytes(adb('exec-out','screencap','-p'))
 def book_snapshot():
  tap('Wordbook');wait('Search Korean or meaning')
  edit=next(n for n in nodes() if n.get('class','').endswith('EditText'))
  if edit.get('text')!='chulgu':
   assert not edit.get('text'),'Unexpected non-fixture search; do not overwrite user input'
   tap('Search Korean or meaning');adb('shell','input','text','chulgu');adb('shell','input','keyevent','KEYCODE_BACK')
  wait('2 words');wait('Last studied: Today')
  visible=[n.get('text') for n in nodes() if n.get('text')]
  records=[text for text in visible if text.startswith('Last studied:')]
  assert len(records)==2 and 'Last studied: Today' in records and 'Last studied: Not studied yet' in records
  assert 'Exit' in visible
  return records
 # The preceding smoke ends on the next, unrevealed pharmacy card.
 wait('약국');wait('Reveal meaning');tap('Close');tap('Save & leave')
 before=book_snapshot();screenshot('before-update-wordbook')
 adb('shell','am','force-stop','com.geori.signcards')
 before_schema=stored_schema('before-database')
 if args.baseline_apk:assert before_schema==1,'Expected the Phase 25 v1 database fixture'
 assert b'Success' in adb('install','-r',str(Path(args.apk).resolve()))
 assert installed_hash()==after_hash
 adb('shell','am','start','-W','-n','com.geori.signcards/com.geori.app.MainActivity')
 wait('The street is your classroom.');wait('Resume');screenshot('after-update-home')
 after=book_snapshot();assert before==after;screenshot('after-update-wordbook')
 adb('shell','am','force-stop','com.geori.signcards');after_schema=stored_schema('after-database')
 assert after_schema==3,'Expected the current v3 database'
 adb('shell','am','start','-W','-n','com.geori.signcards/com.geori.app.MainActivity');wait('Resume')
 tap('Resume');wait('약국');wait('Reveal meaning');screenshot('after-update-queued-card')
 report={'status':'PASS','kind':'UPGRADE_DIFFERENT_APK' if before_hash!=after_hash else 'REINSTALL_SAME_APK','api':34,'serial':args.serial,'beforeInstalledApkSha256':before_hash,'apkSha256':after_hash,'schemaBefore':before_schema,'schemaAfter':after_schema,'beforeLastStudyLabels':before,'afterLastStudyLabels':after,'checks':['install -r without data clearing','English locale and completed intro preserved','latest study labels unchanged','unseen row still unseen','same paused session resumes pharmacy card without rating it']}
 (out/'result.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8');print('Production APK update smoke PASS')

if __name__=='__main__':main()
