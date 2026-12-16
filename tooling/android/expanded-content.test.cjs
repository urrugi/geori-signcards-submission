const {test}=require('node:test');const assert=require('node:assert/strict');const fs=require('node:fs');const crypto=require('node:crypto');
const catalog=JSON.parse(fs.readFileSync('adapters/local/src/main/assets/catalog.json','utf8'));
test('300 stable word IDs and 34 complete lessons cover every word',()=>{
 assert.equal(catalog.words.length,300);assert.deepEqual(catalog.words.map(w=>Number(w.wordId)).sort((a,b)=>a-b),Array.from({length:300},(_,i)=>i));assert.equal(catalog.lessons.length,34);
 assert.equal(new Set(catalog.lessons.map(l=>l.id)).size,34);assert.equal(new Set(catalog.lessons.map(l=>l.topic)).size,6);
 for(const l of catalog.lessons){assert.ok(l.wordIds.length>=8&&l.wordIds.length<=10);assert.equal(new Set(l.wordIds).size,l.wordIds.length);for(const lang of Object.keys(catalog.ui))assert.ok(catalog.ui[lang]['lesson.'+l.id]);}
 assert.equal(new Set(catalog.lessons.flatMap(l=>l.wordIds)).size,300);
});
test('each expanded word has an individual photo and two hash-verified Typecast clips',()=>{
 const manifest=JSON.parse(fs.readFileSync('adapters/local/src/main/assets/audio-manifest.json','utf8'));assert.equal(manifest.entries.length,600);
 assert.equal(new Set(manifest.entries.map(e=>e.id+'/'+e.kind)).size,600);
 for(const w of catalog.words){
  const stem=w.wordId.padStart(3,'0');for(const folder of ['images','thumbs'])assert.ok(fs.statSync(`adapters/local/src/main/assets/content/${folder}/word_${stem}.webp`).size>1000);
  for(const kind of ['word','example']){const e=manifest.entries.find(e=>e.id===w.wordId&&e.kind===kind);assert.ok(e);const b=fs.readFileSync('adapters/local/src/main/assets/content/audio/'+e.file);assert.equal(b.length,e.bytes);assert.equal(crypto.createHash('sha256').update(b).digest('hex'),e.sha256);}
 }
});
test('new example readings and all eight explanatory fields are available',()=>{const added=catalog.words.filter(w=>Number(w.wordId)>=134);assert.equal(added.length,166);for(const w of added){assert.ok(w.romanization.trim());assert.ok(w.exampleRomanization.trim());assert.ok(w.exampleKorean.trim());assert.equal(Object.keys(w.localized).length,8);for(const copy of Object.values(w.localized))for(const key of ['meaning','context','exampleMeaning','readingTip'])assert.ok(copy[key].trim())}});
