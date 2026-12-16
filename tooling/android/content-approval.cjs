const locales=['en','ja','zh-Hans','zh-Hant','fil','vi','id','th'];
const canonical=value=>Array.isArray(value)?value.map(canonical):value&&typeof value==='object'?Object.fromEntries(Object.keys(value).sort().map(k=>[k,canonical(value[k])])):value;
const hash=value=>require('node:crypto').createHash('sha256').update(JSON.stringify(canonical(value))).digest('hex');
function fingerprints(word,locale){
 if(!word.localized[locale])throw new Error('Unknown locale');
 return {conceptVersion:hash({scene:word.categoryId,korean:word.targetText,example:word.exampleKorean,reading:word.romanization,exampleReading:word.exampleRomanization,photo:word.photo,definition:word.conceptDefinition}),localeRevision:hash(word.localized[locale])};
}
function advance(record,event,word){
 const current=fingerprints(word,record.locale);
 if(record.wordId!==word.wordId || record.conceptVersion!==current.conceptVersion || record.localeRevision!==current.localeRevision || event.conceptVersion!==current.conceptVersion || event.localeRevision!==current.localeRevision)throw new Error('Changed content requires new DRAFT review');
 const next={DRAFT:'LINGUISTIC_REVIEWED',LINGUISTIC_REVIEWED:'KOREAN_SEMANTICS_APPROVED',KOREAN_SEMANTICS_APPROVED:'PUBLISHED'}[record.status];
 if(!next || event.type!==next)throw new Error('Cannot skip review stage');
 if(event.qualifiedHuman!==true || typeof event.reviewer!=='string'||!event.reviewer.trim()||event.reviewer===record.author || typeof event.evidence!=='string'||!event.evidence.trim()||!Number.isFinite(Date.parse(event.at)))throw new Error('Independent human review evidence required');
 const history=record.history||[];
 if(history.length && Date.parse(event.at)<Date.parse(history.at(-1).at))throw new Error('Review time must not go backwards');
 if(next==='LINGUISTIC_REVIEWED' && ['accuracy','naturalness','sceneClarity','beginnerEase'].some(k=>!Number.isInteger(event.scores?.[k])||event.scores[k]<4||event.scores[k]>5))throw new Error('Every review axis must score at least four');
 if(next!=='PUBLISHED' && event.criticalErrors!==0)throw new Error('Critical meaning errors remain');
 if(next==='KOREAN_SEMANTICS_APPROVED' && event.reviewer===history.find(e=>e.type==='LINGUISTIC_REVIEWED')?.reviewer)throw new Error('Independent Korean semantics reviewer required');
 return {...record,status:next,history:[...history,structuredClone(event)]};
}
function publicationErrors(catalog,records){
 const errors=[],index=new Map();
 for(const record of records){const key=record.wordId+'/'+record.locale;if(index.has(key))errors.push(key+' duplicate approval');index.set(key,record);}
 for(const word of catalog.words)for(const locale of locales){
  const key=word.wordId+'/'+locale,record=index.get(key);index.delete(key);
  if(!record){errors.push(key+' missing approval');continue;}
  try{
   if(!record.author?.trim())throw new Error('Missing author');
   let replay={wordId:word.wordId,locale,author:record.author,...fingerprints(word,locale),status:'DRAFT'};
   for(const event of record.history||[])replay=advance(replay,event,word);
   if(replay.status!=='PUBLISHED' || record.status!==replay.status || record.conceptVersion!==replay.conceptVersion || record.localeRevision!==replay.localeRevision)throw new Error('Not published at current revision');
  }catch(error){errors.push(key+' '+error.message);}
 }
 for(const key of index.keys())errors.push(key+' unexpected approval');
 return errors;
}
module.exports={fingerprints,advance,publicationErrors,locales};
if(require.main===module){
 const fs=require('node:fs'),path=require('node:path'),root=path.resolve(__dirname,'../..');
 const catalog=JSON.parse(fs.readFileSync(path.join(root,'adapters/local/src/main/assets/catalog.json'),'utf8'));
 const records=JSON.parse(fs.readFileSync(path.join(root,'content/approvals.json'),'utf8'));
 const errors=publicationErrors(catalog,records);
 if(errors.length){process.stderr.write(errors.slice(0,12).join('\n')+'\nPublication blocked: '+errors.length+' pending/invalid bundles.\n');process.exitCode=1;}else process.stdout.write(`All ${catalog.words.length*locales.length} bundles approved at current revisions.\n`);
}
