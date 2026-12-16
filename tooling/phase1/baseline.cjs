'use strict';
const {createHash}=require('node:crypto');
const {validateCaptureEvidence}=require('./capture-evidence.cjs');
const REQUIRED_LOCALES=['zh-Hans','ja','zh-Hant','en','fil','vi','id','th'];
const COUNTS={words:134,photos:134,audio:268,locales:8};
const CATEGORIES={food:29,shops:29,transport:42,notices:34};
const REGRESSIONS=['REG-COUNT','REG-REVEAL','REG-LOCALE','REG-SWIPE','REG-UNDO','REG-READONLY'];
const sameSet=(a,b)=>a.length===b.length&&new Set(a).size===a.length&&a.every(x=>b.includes(x));
const text=v=>typeof v==='string'&&v.trim().length>0;
const safePath=p=>typeof p==='string'&&!p.includes('\\')&&!p.includes(':')&&!p.startsWith('/')&&!p.split('/').some(x=>!x||x==='.'||x==='..');

// Pure validation decisions; repository I/O is an injected output port.
async function validateBaseline({baseline,content,testCases,regressions,captureReport,capturePlan,readBytes}) {
  const errors=[];const add=(code,location)=>errors.push({code,location});
  if(!Array.isArray(baseline?.files)||!Array.isArray(content?.words)||!Array.isArray(testCases?.cases)||!Array.isArray(regressions?.scenarios))return [{code:'INVALID_INPUT',location:'root'}];
  if(!Array.isArray(baseline.screens)||!Array.isArray(baseline.locales)||baseline.files.some(f=>!f||typeof f!=='object')||content.words.some(w=>!w||typeof w!=='object')||testCases.cases.some(c=>!c||typeof c.id!=='string')||regressions.scenarios.some(s=>!s||typeof s.id!=='string'))return [{code:'INVALID_INPUT',location:'records'}];
  const files=new Map();
  for(const f of baseline.files){
    if(!safePath(f.path)||files.has(f.path)){add('MANIFEST_PATH',String(f.path));continue;}
    files.set(f.path,f);
    try{
      const bytes=await readBytes(f.path);
      if(bytes.length!==f.bytes||createHash('sha256').update(bytes).digest('hex')!==f.sha256)add('FILE_INTEGRITY',f.path);
    }catch{add('FILE_MISSING',f.path);}
  }
  const html=files.get('prototype/index.html');
  if(!html||content.prototypeSha256!==baseline.htmlSha256||html.sha256!==baseline.htmlSha256)add('SOURCE_LINK','prototype/index.html');
  if(content.words.length!==COUNTS.words||Object.entries(COUNTS).some(([k,v])=>content.counts?.[k]!==v||baseline.counts?.[k]!==v))add('WORD_COUNT','counts');
  if(!sameSet(content.words.map(w=>w.wordId),Array.from({length:134},(_,i)=>String(i))))add('WORD_IDS','words');
  if(!sameSet(Array.isArray(content.languages)?content.languages.map(l=>l?.tag):[],REQUIRED_LOCALES)||!sameSet(baseline.locales||[],REQUIRED_LOCALES))add('LOCALES','languages');
  const counts={};const audioPaths=new Set();const photos=new Set();
  const uiKeys=Object.keys(content.ui?.en||{});
  for(const locale of REQUIRED_LOCALES){
    if(!uiKeys.length||!sameSet(Object.keys(content.ui?.[locale]||{}),uiKeys))add('UI_KEYS',locale);
  }
  for(const w of content.words){
    if(!w||typeof w.wordId!=='string'){add('WORD_IDS','words');continue;}
    counts[w.categoryId]=(counts[w.categoryId]||0)+1;
    for(const l of REQUIRED_LOCALES){
      const copy=w.localized?.[l];
      if(!copy||['meaning','context','exampleMeaning','readingTip'].some(k=>!text(copy[k])))add('LOCALIZED_COPY',`${w.wordId}/${l}`);
      if(l!=='en'&&copy&&w.localized?.en&&['context','exampleMeaning','readingTip'].every(k=>copy[k]===w.localized.en[k]))add('COPY_FALLBACK',`${w.wordId}/${l}`);
      if(!content.ui?.[l]||Object.values(content.ui[l]).some(v=>!text(v)))add('LOCALIZED_COPY',`ui/${l}`);
    }
    if(!text(w.targetText)||!text(w.romanization)||!text(w.exampleKorean)||!text(w.exampleRomanization))add('LOCALIZED_COPY',w.wordId);
    for(const [key,suffix] of [['wordAudio',''],['exampleAudio','-example']]){
      const ref=w[key];const relative='prototype/'+ref?.asset;
      if(!ref||ref.asset!==`assets/audio/${w.wordId.padStart(2,'0')}${suffix}.mp3`||audioPaths.has(relative))add('AUDIO_MAPPING',`${w.wordId}/${key}`);
      audioPaths.add(relative);
      const file=files.get(relative);
      if(!file||file.sha256!==ref?.sha256||file.bytes!==ref?.bytes)add('RESOURCE_REFERENCE',relative);
    }
    const p=w.photo;const relative='prototype/'+p?.sourceAsset;photos.add(relative);
    const file=files.get(relative);
    if(!file||file.sha256!==p?.sourceSha256)add('RESOURCE_REFERENCE',relative);
    const crop=p?.normalizedCrop;
    if(!p||p.columns!==3||!Number.isInteger(p.rows)||p.rows<1||!Number.isInteger(p.cellIndex)||p.cellIndex<0||p.cellIndex>=p.columns*p.rows||!crop||![crop.x,crop.y,crop.width,crop.height].every(Number.isFinite)||crop.x<0||crop.y<0||crop.width<=0||crop.height<=0||crop.x+crop.width>1.000001||crop.y+crop.height>1.000001)add('PHOTO_MAPPING',w.wordId);
  }
  if(Object.keys(counts).length!==4||Object.entries(CATEGORIES).some(([k,v])=>counts[k]!==v||content.counts?.categories?.[k]!==v))add('CATEGORIES','words');
  if(audioPaths.size!==268||photos.size!==17)add('RESOURCE_REFERENCE','asset counts');
  const screens=baseline.screens||[];
  if(!sameSet(screens.map(s=>s.screenId),Array.from({length:18},(_,i)=>'S'+String(i).padStart(2,'0')))||screens.find(s=>s.screenId==='S00')?.referenceKind!=='native-only'||screens.some(s=>s.screenId!=='S00'&&!text(s.route)))add('SCREENS','screens');
  if(!sameSet(regressions.scenarios.map(s=>s.id),REGRESSIONS)||!sameSet(baseline.regressionIds||[],REGRESSIONS))add('REGRESSIONS','scenarios');
  const ids=new Set(testCases.cases.map(c=>c.id));
  for(const s of regressions.scenarios)if(!s.testRefs?.length||s.testRefs.some(id=>!ids.has(id)))add('TEST_REFERENCE',s.id);
  errors.push(...await validateCaptureEvidence({baseline,captureReport,capturePlan,readBytes}));
  return errors;
}
module.exports={validateBaseline,safePath};
