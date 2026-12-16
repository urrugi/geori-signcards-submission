"""Opt-in Typecast expansion generation. Defaults to dry-run; never changes plans.
Secrets are read from a caller-supplied file outside Git and never logged.
"""
import argparse,concurrent.futures,hashlib,json,pathlib,threading,time
ROOT=pathlib.Path(__file__).resolve().parents[2]
def main():
 p=argparse.ArgumentParser();p.add_argument('--generate',action='store_true');p.add_argument('--key-file',type=pathlib.Path);p.add_argument('--limit',type=int,default=332);p.add_argument('--budget-characters',type=int,default=4000)
 p.add_argument('--ids',help='Explicit comma-separated word IDs');p.add_argument('--kind',choices=['word','example','all'],default='all');p.add_argument('--output-dir',type=pathlib.Path,default=ROOT/'artifacts/expansion-audio-20261026');args=p.parse_args()
 assert args.limit>0 and args.budget_characters>=0
 words=json.loads((ROOT/'content/expansion-300/words.json').read_text(encoding='utf-8'))
 selected=set(args.ids.split(',')) if args.ids is not None else {w['wordId'] for w in words}
 assert selected and selected<={w['wordId'] for w in words},'Unknown word IDs'
 kinds=['word','example'] if args.kind=='all' else [args.kind]
 jobs=[(w['wordId'],kind,w['targetText'] if kind=='word' else w['exampleKorean']) for w in words if w['wordId'] in selected for kind in kinds][:args.limit]
 output=args.output_dir.resolve();assert output.is_relative_to((ROOT/'artifacts').resolve()),'Generation output must stay in ignored artifacts'
 output.mkdir(parents=True,exist_ok=True);indexFile=output/'progress.json'
 index=json.loads(indexFile.read_text(encoding='utf-8')) if indexFile.exists() else {}
 pending=[]
 for id,kind,text in jobs:
  name=f'{int(id):02}'+('-example' if kind=='example' else '')+'.mp3';key=id+'/'+kind;hash=hashlib.sha256(text.encode()).hexdigest();entry=index.get(key)
  if entry:
   assert entry['textSha256']==hash,'Text changed; do not silently regenerate paid requests'
   assert (output/name).exists() and hashlib.sha256((output/name).read_bytes()).hexdigest()==entry['sha256'],'Existing audio missing or changed'
  else:
   assert not (output/name).exists(),'Unindexed audio needs inspection before retry'
   pending.append((id,kind,text,name,hash))
 requested=sum(len(x[2]) for x in pending);assert requested<=args.budget_characters
 print(json.dumps({'pendingClips':len(pending),'requestedCharacters':requested,'dryRun':not args.generate}),flush=True)
 if not args.generate:return
 assert args.key_file is not None and args.key_file.is_file()
 from typecast import Typecast
 from typecast.models import TTSRequest,Output,PresetPrompt
 import requests
 key=args.key_file.read_text(encoding='utf-8').strip()
 class BoundedSession(requests.Session):
  def request(self,*a,**kw):kw.setdefault('timeout',(15,120));return super().request(*a,**kw)
 def client():return Typecast(host='https://api.typecast.ai',api_key=key,session=BoundedSession())
 c=client();before=c.get_my_subscription().model_dump(mode='json');c.session.close()
 assert before['plan']=='free','Only the verified free plan is allowed'
 remaining=before['credits']['plan_credits']-before['credits']['used_credits']
 assert requested+256<=remaining,'Insufficient free credits; generation stopped'
 (output/'subscription-before.json').write_text(json.dumps(before,indent=2),encoding='utf-8')
 print(json.dumps({'plan':before['plan'],'freeRemaining':remaining,'concurrency':min(2,before['limits']['concurrency_limit'])}),flush=True)
 lock=threading.Lock();stop=threading.Event();errors=[]
 def job(item):
  if stop.is_set():return
  id,kind,text,name,textHash=item;c=client()
  try:
   response=c.text_to_speech(TTSRequest(voice_id='tc_691d49ccc47926d741f15913',text=text,model='ssfm-v30',language='kor',prompt=PresetPrompt(emotion_preset='normal'),output=Output(audio_tempo=.85,audio_format='mp3',target_lufs=-16)))
   data=response.audio_data
   (output/(name+'.received')).write_bytes(data)
   from mutagen.mp3 import MP3
   import io
   duration=MP3(io.BytesIO(data)).info.length
   assert response.format=='mp3' and duration>0 and len(data)>1000
   assert data[:3]==b'ID3' or data[0]==255 and data[1]&224==224,'Invalid MP3 response'
   (output/name).write_bytes(data)
   with lock:
    index[id+'/'+kind]={'id':id,'kind':kind,'text':text,'textSha256':textHash,'file':name,'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest(),'durationSeconds':duration}
    temporary=indexFile.with_suffix('.next');temporary.write_text(json.dumps(index,ensure_ascii=False,indent=2),encoding='utf-8');temporary.replace(indexFile)
    print(json.dumps({'saved':id+'/'+kind,'completed':len(index),'duration':duration}),flush=True)
  except Exception as e:
   stop.set()
   with lock:errors.append({'clip':id+'/'+kind,'errorType':type(e).__name__});print(json.dumps(errors[-1]),flush=True)
  finally:c.session.close()
 with concurrent.futures.ThreadPoolExecutor(max_workers=min(2,before['limits']['concurrency_limit'])) as pool:list(pool.map(job,pending))
 if errors:raise SystemExit('Generation stopped on error; successful files retained, no automatic retries.')
 c=client();after=c.get_my_subscription().model_dump(mode='json');c.session.close();(output/'subscription-after.json').write_text(json.dumps(after,indent=2),encoding='utf-8')
 print(json.dumps({'saved':len(index),'plan':after['plan'],'reportedUsedCredits':after['credits']['used_credits'],'usageMayLagMinutes':2}),flush=True)
if __name__=='__main__':main()
