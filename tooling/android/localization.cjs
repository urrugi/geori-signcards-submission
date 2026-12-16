const locales=['en','ja','zh-Hans','zh-Hant','fil','vi','id','th'];
exports.violations=function(catalog,resources){
 const errors=[];const keyList=xml=>[...xml.matchAll(/<(?:string|plurals)\s+name="([^"]+)"/g)].map(v=>v[1]);
 const bodies=xml=>Object.fromEntries([...xml.matchAll(/<(string|plurals)\s+name="([^"]+)"[^>]*>([\s\S]*?)<\/\1>/g)].map(v=>[v[2],v[3]]));
 const signature=value=>JSON.stringify([...value.matchAll(/%(?:(\d+)\$)?([dsf])/g)].map((m,i)=>(m[1]||i+1)+':'+m[2]).sort());
 const englishBodies=bodies(resources.en||'');
 const english=keyList(resources.en||'').sort();
 for(const key of ['content_error','save_error','photo_error','word_count','study_progress'])if(!english.includes(key))errors.push('missing native '+key);
 for(const lang of locales){
  const xml=resources[lang]||'';const keys=keyList(xml);
  if(keys.length!==new Set(keys).size || JSON.stringify(keys.sort())!==JSON.stringify(english))errors.push(lang+' native resource keys');
  const translated=bodies(xml);
  for(const [key,reference] of Object.entries(englishBodies)){
   const value=translated[key];if(value===undefined)continue;
   if(lang!=='en' && ['content_error','save_error','photo_error'].includes(key) && value.trim()===reference.trim())errors.push(lang+'/'+key+' English leak');
   const items=body=>[...body.matchAll(/<item\s+quantity="([^"]+)"[^>]*>([\s\S]*?)<\/item>/g)];
   const baseItems=items(reference),localizedItems=items(value);
   if(baseItems.length){
    if(!localizedItems.some(v=>v[1]==='other'))errors.push(lang+'/'+key+' missing other plural');
    const expected=signature(baseItems.find(v=>v[1]==='other')[2]);
    if(!localizedItems.length || localizedItems.some(v=>signature(v[2])!==expected))errors.push(lang+'/'+key+' placeholder mismatch');
   }else if(signature(value)!==signature(reference))errors.push(lang+'/'+key+' placeholder mismatch');
  }
  const labels=catalog.ui[lang]||{};
  if(JSON.stringify(Object.keys(labels).sort())!==JSON.stringify(Object.keys(catalog.ui.en).sort()) || Object.values(labels).some(v=>typeof v!=='string'||!v.trim()))errors.push(lang+' UI copy keys');
  for(const word of catalog.words){
   if(!word.targetText?.trim() || !word.romanization?.trim() || !word.exampleKorean?.trim() || !word.exampleRomanization?.trim())errors.push(word.wordId+' Korean reading');
   const copy=word.localized?.[lang]||{};
   for(const key of ['meaning','context','exampleMeaning','readingTip']){
    if(typeof copy[key]!=='string'||!copy[key].trim())errors.push(word.wordId+'/'+lang+'/'+key+' missing');
    if(lang!=='en' && key!=='meaning' && copy[key]===word.localized.en[key] && /\b[a-z]{3,}\b/i.test(copy[key]))errors.push(word.wordId+'/'+lang+'/'+key+' English leak');
   }
  }
 }
 return errors;
};
if(require.main===module){
 const fs=require('node:fs');const path=require('node:path');const root=path.join(__dirname,'../..');
 const folders={'en':'values','ja':'values-ja','zh-Hans':'values-b+zh+Hans','zh-Hant':'values-b+zh+Hant','fil':'values-b+fil','vi':'values-vi','id':'values-in','th':'values-th'};
 const resources=Object.fromEntries(Object.entries(folders).map(([lang,folder])=>[lang,fs.readFileSync(path.join(root,'presentation/src/main/res',folder,'strings.xml'),'utf8')]));
 const errors=exports.violations(JSON.parse(fs.readFileSync(path.join(root,'adapters/local/src/main/assets/catalog.json'),'utf8')),resources);
 if(errors.length){process.stderr.write(errors.join('\n')+'\n');process.exitCode=1;}else process.stdout.write('8 native resource sets and all learning bundles complete.\n');
}
