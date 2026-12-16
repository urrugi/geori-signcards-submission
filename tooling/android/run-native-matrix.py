"""Run the real instrumentation APK on one explicitly owned emulator.
Keep raw AndroidJUnitRunner status and fail closed on abort/missing test results.
Unlike UTP this leaves APK/data installed for the subsequent production smoke.
"""
from pathlib import Path
import argparse, hashlib, json, re, subprocess, time, xml.etree.ElementTree as ET

def parse(raw):
 block={};last=None;finished=[];expected=None;completed=False
 for line in raw.splitlines():
  if line.startswith('INSTRUMENTATION_STATUS: '):
   key,sep,value=line[len('INSTRUMENTATION_STATUS: '):].partition('=')
   if sep:block[key]=value;last=key
  elif line.startswith('INSTRUMENTATION_STATUS_CODE: '):
   code=int(line.rsplit(': ',1)[1]);last=None
   if 'numtests' in block:
    number=int(block['numtests']);assert expected in (None,number),'Inconsistent test count';expected=number
   if code in (0,-1,-2,-3,-4):
    assert block.get('class') and block.get('test'),'Missing terminal test identity'
    finished.append({**block,'code':code})
   block={}
  elif line.startswith('INSTRUMENTATION_CODE: '):completed=line.endswith(': -1')
  elif last: block[last]+='\n'+line
 assert completed,'Instrumentation aborted or missing completion'
 assert expected is not None and expected>0 and len(finished)==expected,'Missing terminal results'
 assert len({(r['class'],r['test']) for r in finished})==expected,'Duplicate terminal result'
 return finished

def main():
 parser=argparse.ArgumentParser();parser.add_argument('--adb',required=True);parser.add_argument('--serial',required=True);parser.add_argument('--output',required=True);parser.add_argument('--apk',required=True);parser.add_argument('--test-apk',required=True);args=parser.parse_args()
 assert args.serial.startswith('emulator-'),'An explicitly owned disposable emulator is required'
 def adb(*values,timeout=60):return subprocess.check_output([args.adb,'-s',args.serial,*values],timeout=timeout)
 name=adb('emu','avd','name').decode().splitlines()[0]
 assert name=='CodexAndroidTest_API36_20260930' or name in ['Geori_API26_Review_20261021','Geori_API34_Review_20261021'],'Refusing unknown AVD'
 assert adb('shell','getprop','sys.boot_completed').decode().strip()=='1','Wait for emulator boot completion before running tests'
 output=Path(args.output);output.parent.mkdir(parents=True,exist_ok=True)
 before={'avd':name,'serial':args.serial,'api':adb('shell','getprop','ro.build.version.sdk').decode().strip(),'airplaneMode':adb('shell','settings','get','global','airplane_mode_on').decode().strip(),'apkSha256':hashlib.sha256(Path(args.apk).read_bytes()).hexdigest(),'testApkSha256':hashlib.sha256(Path(args.test_apk).read_bytes()).hexdigest()}
 # A previous PASS must never masquerade as the current attempt while it runs or aborts.
 output.with_suffix('.json').write_text(json.dumps({**before,'status':'RUNNING'},indent=2)+'\n',encoding='utf-8')
 try:
  for path in [args.apk,args.test_apk]:assert b'Success' in adb('install','-r',str(Path(path).resolve()))
  start=time.monotonic()
  with output.with_suffix('.log').open('wb') as log:
   result=subprocess.run([args.adb,'-s',args.serial,'shell','am','instrument','-w','-r','-e','timeout_msec','120000','com.geori.signcards.test/com.geori.app.GeoriTestRunner'],stdout=log,stderr=subprocess.STDOUT,timeout=1500)
  assert result.returncode==0,'ADB instrumentation failed'
  rows=parse(output.with_suffix('.log').read_text(encoding='utf-8'))
 except BaseException:
  output.with_suffix('.json').write_text(json.dumps({**before,'status':'ABORTED'},indent=2)+'\n',encoding='utf-8')
  raise
 root=ET.Element('testsuite',name=name,tests=str(len(rows)),failures=str(sum(r['code'] in (-1,-2) for r in rows)),errors='0',skipped=str(sum(r['code'] in (-3,-4) for r in rows)),time=str(round(time.monotonic()-start,3)))
 for row in rows:
  case=ET.SubElement(root,'testcase',classname=row['class'],name=row['test'])
  if row['code'] in (-1,-2):ET.SubElement(case,'failure',type='AndroidInstrumentationFailure').text=row.get('stack',row.get('stream','Test failed'))
  elif row['code'] in (-3,-4):ET.SubElement(case,'skipped').text=row.get('stack','Ignored')
 ET.ElementTree(root).write(output.with_suffix('.xml'),encoding='utf-8',xml_declaration=True)
 report={**before,'tests':len(rows),'passed':sum(r['code']==0 for r in rows),'failed':int(root.attrib['failures']),'skipped':int(root.attrib['skipped']),'seconds':float(root.attrib['time']),'status':'FAIL' if int(root.attrib['failures']) else 'PASS_WITH_EXPLICIT_SKIPS' if int(root.attrib['skipped']) else 'PASS'}
 output.with_suffix('.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8');print(json.dumps(report))
 if report['failed']:raise SystemExit(1)

if __name__=='__main__':main()
