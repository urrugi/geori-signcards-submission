// Offline asset generation only. Never put TYPECAST_API_KEY in the app or repository.
const fs=require('fs'),path=require('path'),crypto=require('crypto');
const directory=path.resolve(__dirname,'../assets/audio');
const catalog=JSON.parse(fs.readFileSync(path.join(directory,'catalog.json'),'utf8'));
const voice={id:'tc_691d49ccc47926d741f15913',name:'효은',englishName:'Hyoeun',model:'ssfm-v30'};
const output={audio_tempo:.85,audio_format:'mp3',target_lufs:-16};
const attribution='Audio generated using Typecast (https://typecast.ai)';
const userAgent='typecast-direct/1 node-fetch typecast-integration/1 (source=api-docs; generated_by=codex)';
let before,after,failed=false,completed=0,requestedCharacters=0,nextRequestAt=Date.now();
const previous=fs.existsSync(path.join(directory,'manifest.json'))?JSON.parse(fs.readFileSync(path.join(directory,'manifest.json'),'utf8')):null;
const runs=[...(previous?.runs||[]),...(previous?.before?[{before:previous.before,after:previous.after,requestedCharacters:previous.requestedCharacters}]:[])];
const exists=e=>fs.existsSync(path.join(directory,e.file))&&fs.statSync(path.join(directory,e.file)).size>1000;
function manifest(){
 const entries=catalog.filter(exists).map(e=>{const b=fs.readFileSync(path.join(directory,e.file));return {...e,bytes:b.length,sha256:crypto.createHash('sha256').update(b).digest('hex')};});
 fs.writeFileSync(path.join(directory,'manifest.json'),JSON.stringify({provider:'Typecast',homepage:'https://typecast.ai',voice,language:'kor',output,attribution,usage:'Free-plan assets: non-commercial prototype only; attribution required. Commercial release needs appropriate rights and regenerated assets.',generatedAt:new Date().toISOString(),runs,before,after,requestedCharacters,entries},null,2)+'\n');
}
async function subscription(key){
 const r=await fetch('https://api.typecast.ai/v1/users/me/subscription',{headers:{'X-API-KEY':key,'User-Agent':userAgent},signal:AbortSignal.timeout(30000)});
 if(!r.ok)throw Error('Subscription HTTP '+r.status);
 const d=await r.json();if(d.plan!=='free')throw Error('Stopped: this generator only runs on the free plan.');
 if(!Number.isFinite(d.credits?.plan_credits)||!Number.isFinite(d.credits?.used_credits))throw Error('Cannot verify free balance.');
 return {plan:d.plan,credits:d.credits,concurrency:Math.min(2,d.limits?.concurrency_limit||1),checkedAt:new Date().toISOString()};
}
(async()=>{
 const key=process.env.TYPECAST_API_KEY;if(!key)throw Error('Set TYPECAST_API_KEY in the process environment.');
 if(catalog.length!==268||new Set(catalog.map(e=>e.file)).size!==268||catalog.some(e=>!/^\d+(-example)?\.mp3$/.test(e.file)))throw Error('Unexpected audio catalog.');
 const pending=catalog.filter(e=>!exists(e));const characters=pending.reduce((n,e)=>n+e.text.length,0);
 if(characters>2000)throw Error('Stopped: maximum 2000 new characters per run.');
 before=await subscription(key);
 if(characters+32>before.credits.plan_credits-before.credits.used_credits)throw Error('Stopped: insufficient free credits including safety reserve.');
 console.log(JSON.stringify({plan:before.plan,reused:catalog.length-pending.length,pending:pending.length,characters,remaining:before.credits.plan_credits-before.credits.used_credits,concurrency:before.concurrency}));
 manifest();let cursor=0;
 async function worker(){while(!failed&&cursor<pending.length){const e=pending[cursor++];try{
  const startAt=Math.max(Date.now(),nextRequestAt);nextRequestAt=startAt+1000;
  await new Promise(resolve=>setTimeout(resolve,Math.max(0,startAt-Date.now())));if(failed)return;
  const r=await fetch('https://api.typecast.ai/v1/text-to-speech',{method:'POST',headers:{'X-API-KEY':key,'Content-Type':'application/json','User-Agent':userAgent},body:JSON.stringify({voice_id:voice.id,text:e.text,language:'kor',model:voice.model,prompt:{emotion_type:'preset',emotion_preset:'normal',emotion_intensity:0},output,seed:42}),signal:AbortSignal.timeout(60000)});
  if(!r.ok){let code='';try{const error=await r.json();code=String(error.error_code||error.code||'').replace(/[^A-Z0-9_]/g,'').slice(0,100)}catch{}throw Error('Synthesis HTTP '+r.status+' '+code+' at '+e.file);}
  const bytes=Buffer.from(await r.arrayBuffer());if(bytes.length<1000||!/audio|octet-stream/.test(r.headers.get('content-type')||''))throw Error('Invalid audio '+e.file);
  fs.writeFileSync(path.join(directory,e.file),bytes);requestedCharacters+=e.text.length;completed++;manifest();
  if(completed%10===0||completed===pending.length)console.log('Generated '+completed+'/'+pending.length);
 }catch(err){failed=true;throw err;}}}
 const results=await Promise.allSettled(Array.from({length:before.concurrency},worker));
 after=await subscription(key);manifest();
 console.log(JSON.stringify({complete:catalog.every(exists),files:catalog.filter(exists).length,newCharacters:requestedCharacters,usedBefore:before.credits.used_credits,usedAfter:after.credits.used_credits,freeRemaining:after.credits.plan_credits-after.credits.used_credits}));
 const failure=results.find(r=>r.status==='rejected');if(failure)throw failure.reason;
})().catch(e=>{console.error(e.name==='TimeoutError'?'Stopped: request timed out; no automatic retry.':e.message);process.exitCode=1});
