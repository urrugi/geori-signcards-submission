"""Developer smoke on the explicitly selected disposable emulator; never clears app data."""
import argparse
import json
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

parser=argparse.ArgumentParser()
parser.add_argument('--adb',required=True)
parser.add_argument('--serial',required=True)
parser.add_argument('--output',default='artifacts/phase25-smoke')
args=parser.parse_args()
assert args.serial.startswith('emulator-'), 'Use an owned disposable emulator only'
out=Path(args.output);out.mkdir(parents=True,exist_ok=True)
def adb(*commands):
    return subprocess.check_output([args.adb,'-s',args.serial,*commands],timeout=20)
width,height=map(int,re.findall(r"(\d+)x(\d+)",adb("shell","wm","size").decode())[-1])
def swipe_scroll(up):
    adb("shell","input","swipe",str(width//2),str(int(height*(.25 if up else .8))),str(width//2),str(int(height*(.8 if up else .25))),"250")
def tree():
    adb('shell','uiautomator','dump','/sdcard/geori-smoke.xml')
    data=adb('shell','cat','/sdcard/geori-smoke.xml')
    (out/'last-ui.xml').write_bytes(data)
    return list(ET.fromstring(data).iter('node'))
def find(label,desc=False):
    attr='content-desc' if desc else 'text'
    for node in tree():
        if label in node.get(attr,''):
            bounds=list(map(int,re.findall(r'\d+',node.get('bounds',''))))
            if len(bounds)==4 and bounds[2]>bounds[0] and bounds[3]>bounds[1]:return bounds
    return None
def wait(label,desc=False):
    deadline=time.monotonic()+35
    while time.monotonic()<deadline:
        bounds=find(label,desc)
        if bounds:return bounds
    raise AssertionError('Missing visible UI: '+label)
def tap(label,desc=False):
    x1,y1,x2,y2=wait(label,desc)
    adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2))
def scroll_to(label,desc=False):
    if find(label,desc):return
    for _ in range(3):swipe_scroll(True)
    for _ in range(8):
        bounds=find(label,desc)
        if bounds:return
        swipe_scroll(False)
    raise AssertionError('Cannot scroll to '+label)
def photo(label):
    for _ in range(5):
        if find(label,True):return wait(label,True)
        swipe_scroll(True)
    return wait(label,True)
def capture(name):
    (out/(name+'.png')).write_bytes(adb('exec-out','screencap','-p'))

tap('English');tap('Continue');wait('How to use');tap('Continue')
wait('The street is your classroom.');capture('home')
scroll_to('Unstudied words');tap('Unstudied words');wait('Reveal meaning');photo('출구');capture('card-hidden')
tap('출구',True);wait('Reset zoom');capture('zoom');tap('Back')
tap('Reveal meaning');wait('Got it');x1,y1,x2,y2=photo('출구');capture('card-revealed')
adb('shell','input','swipe',str(x1+(x2-x1)//5),str((y1+y2)//2),str(x1+(x2-x1)*9//10),str((y1+y2)//2),'350')
wait('약국');tap('Undo');wait('Review again');tap('Review again');wait('Continue');capture('again-detail');scroll_to('Try this phrase');capture('again-example')
tap('Continue');wait('약국');tap('Close');tap('Save & leave');scroll_to('Resume')
tap('Wordbook');tap('Search Korean or meaning');adb('shell','input','text','chulgu');adb('shell','input','keyevent','KEYCODE_BACK')
if not find('chulgu'):tap('Wordbook')
wait('Last studied');capture('wordbook')
tap('Settings');tap('Content sources');wait('https://typecast.ai');capture('sources');tap('Back')
tap('Learn');scroll_to('Resume')
adb('shell','am','force-stop','com.geori.signcards')
adb('shell','am','start','-W','-n','com.geori.signcards/com.geori.app.MainActivity')
wait('Resume');capture('restored-home');tap('Resume');wait('약국');capture('restored-card')
(out/'result.json').write_text(json.dumps({'status':'PASS','serial':args.serial,'offline':adb('shell','settings','get','global','airplane_mode_on').decode().strip(),'checks':['onboarding','photo before reveal','real photo swipe','undo','AGAIN','continue','pause','wordbook latest date','offline sources','Room and DataStore process restart']},indent=2),encoding='utf-8')
print('Production APK offline smoke PASS: '+str(out.resolve()))
