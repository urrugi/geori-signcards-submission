"""Validate and import only corrected example clips. No network requests."""
import hashlib,json,shutil,sys
from pathlib import Path
from mutagen.mp3 import MP3
ROOT=Path(__file__).resolve().parents[2]
ASSETS=ROOT/'adapters/local/src/main/assets'
def read(path):return json.loads(path.read_text(encoding='utf-8'))
def write(path,value):path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
def main(directory):
 words={w['wordId']:w for w in read(ROOT/'content/expansion-300/words.json')}
 manifest=read(ASSETS/'audio-manifest.json');media=read(ROOT/'content/expansion-300/media.json')
 entries={(e['id'],e['kind']):e for e in manifest['entries']};progress=read(directory/'progress.json')
 required={id+'/example' for id,w in words.items() if entries[id,'example']['text']!=w['exampleKorean']}
 assert required<=progress.keys(),'Some changed Korean examples still need matching audio'
 assert progress,'No corrected clips'
 for key,e in progress.items():
  id=e['id'];assert id in words and e['kind']=='example' and key==id+'/example'
  assert e['file']==f'{id}-example.mp3' and e['text']==words[id]['exampleKorean']
  clip=directory/e['file'];data=clip.read_bytes()
  assert len(data)==e['bytes'] and hashlib.sha256(data).hexdigest()==e['sha256'] and MP3(clip).info.length>0
 for e in progress.values():
  target=ASSETS/'content/audio'/e['file'];shutil.copy2(directory/e['file'],target)
  entries[e['id'],'example'].update({k:v for k,v in e.items() if k!='textSha256'})
  media[e['id']]['exampleAudio'].update(sha256=e['sha256'],bytes=e['bytes'])
 write(ASSETS/'audio-manifest.json',manifest);write(ROOT/'content/expansion-300/media.json',media)
 print(f'Imported {len(progress)} corrected example clips; other clips and all photos preserved.')
if __name__=='__main__':main(Path(sys.argv[1]))
