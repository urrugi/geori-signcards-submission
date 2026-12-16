"""Owned emulator debug measurements. Never clears user data; never claims release acceptance."""
import argparse,hashlib,json,math,re,subprocess,time,uuid,zipfile
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('--adb',required=True);p.add_argument('--serial',required=True);p.add_argument('--apk',required=True);p.add_argument('--samples',type=int,default=20);p.add_argument('--output',required=True);a=p.parse_args()
assert a.serial.startswith('emulator-') and 1<=a.samples<=50
out=Path(a.output);out.parent.mkdir(parents=True,exist_ok=True)
def adb(*args):return subprocess.check_output([a.adb,'-s',a.serial,*args],timeout=30).decode('utf8',errors='replace')
def millis(value):
 m=re.fullmatch(r'(?:(\d+)m)?(?:(\d+)s)?(?:(\d+)ms)?',value);assert m and any(m.groups()),'Invalid framework time';return int(m[1]or 0)*60000+int(m[2]or 0)*1000+int(m[3]or 0)
def percentile(values):return sorted(values)[math.ceil(.95*len(values))-1]
report={'buildType':'debug','acceptance':'PRELIMINARY; release device budgets unverified','serial':a.serial,'api':adb('shell','getprop','ro.build.version.sdk').strip(),'hardware':'emulator; host load uncontrolled','apkSha256':hashlib.sha256(Path(a.apk).read_bytes()).hexdigest(),'apkBytes':Path(a.apk).stat().st_size,'samples':[],'warmTransitionP95Ms':None,'audioFirstSoundP95Ms':None,'releaseAabDownloadBytes':None}
try:
 adb('install','-r',str(Path(a.apk).resolve()))
 for i in range(a.samples):
  marker='geori-perf-'+uuid.uuid4().hex;adb('shell','log','-t','GeoriPerf',marker)
  launch=adb('shell','am','start','-S','-W','-n','com.geori.signcards/com.geori.app.MainActivity')
  m=re.search(r'TotalTime:\s*(\d+)',launch);assert m,'No successful initial display timing'
  full=None;deadline=time.monotonic()+10
  while time.monotonic()<deadline:
   log=adb('logcat','-d','-s','ActivityTaskManager:I','GeoriPerf:I').split(marker)[-1]
   match=re.search(r'Fully drawn com\.geori\.signcards/[^:]+: \+([^\s]+)',log)
   if match:full=millis(match[1]);break
   time.sleep(.1)
  report['samples'].append({'index':i,'ttidMs':int(m[1]),'ttfdMs':full})
  if full is None:raise AssertionError('No fully drawn event; initial display is not full readiness')
 report['ttidP95Ms']=percentile([r['ttidMs']for r in report['samples']]);report['ttfdP95Ms']=percentile([r['ttfdMs']for r in report['samples']])
 memory=adb('shell','dumpsys','meminfo','com.geori.signcards');match=re.search(r'TOTAL PSS:\s*(\d+)',memory);report['lastProcessPssKb']=int(match[1])if match else None
 report['status']='MEASURED'
except Exception as error:report['status']='FAILED';report['errorType']=type(error).__name__;raise
finally:out.write_text(json.dumps(report,indent=2)+'\n',encoding='utf8')
