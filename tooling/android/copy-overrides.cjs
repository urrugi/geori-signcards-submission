exports.applyOverrides=function(catalog,overrides={}){
 const result=structuredClone(catalog);const index=new Map(result.words.map(w=>[w.wordId,w]));
 for(const [id,languages] of Object.entries(overrides)){
  const word=index.get(id);if(!word)throw new Error('Unknown copy word '+id);
  for(const [locale,fields] of Object.entries(languages)){
   if(!word.localized[locale])throw new Error('Unknown copy locale '+locale);
   for(const [key,value] of Object.entries(fields)){
    if(!['meaning','context','exampleMeaning','readingTip'].includes(key)||typeof value!=='string'||!value.trim())throw new Error('Invalid copy field '+key);
    word.localized[locale][key]=value;
   }
  }
 }
 return result;
};

exports.nativeContentVersion=function(base,overrides){
 const canonical=value=>Array.isArray(value)?value.map(canonical):value&&typeof value==='object'?Object.fromEntries(Object.keys(value).sort().map(key=>[key,canonical(value[key])])):value;
 const digest=require('node:crypto').createHash('sha256').update(JSON.stringify(canonical(overrides))).digest('hex');
 return base+'-native-'+digest;
};
