// Native-only copy corrections: preserve the reference HTML and immutable word IDs.
exports.applyInterfaceOverrides=function(catalog,corrections){
 const result=structuredClone(catalog);
 for(const [lang,labels] of Object.entries(corrections.ui)){
  if(!result.ui[lang])throw new Error('Unknown UI language '+lang);
  for(const [key,value] of Object.entries(labels)){
   if(!(key in result.ui[lang]) && key!=='emailAddress')throw new Error('Unknown UI key '+key);
   if(typeof value!=='string'||!value.trim())throw new Error('Empty UI copy '+key);
   result.ui[lang][key]=value;
  }
 }
 for(const [id,fields] of Object.entries(corrections.examples)){
  const word=result.words.find(w=>w.wordId===id);if(!word)throw new Error('Unknown example word '+id);
  for(const [key,value] of Object.entries(fields)){
   if(!['exampleKorean','exampleRomanization'].includes(key)||typeof value!=='string'||!value.trim())throw new Error('Invalid example correction '+key);
   word[key]=value;
  }
 }
 return result;
};
