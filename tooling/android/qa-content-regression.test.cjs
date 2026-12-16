const {test}=require('node:test');const assert=require('node:assert/strict');const fs=require('node:fs');
const catalog=JSON.parse(fs.readFileSync('adapters/local/src/main/assets/catalog.json','utf8'));
const added=catalog.words.filter(w=>+w.wordId>=134),word=id=>catalog.words.find(w=>w.wordId===String(id));
test('NQA-01 every quoted Korean label uses the correct particle and matching audio text',()=>{
 const audio=JSON.parse(fs.readFileSync('adapters/local/src/main/assets/audio-manifest.json','utf8')).entries;
 const noticeIds=fs.readFileSync('content/expansion-300/words.psv','utf8').trim().split(/\r?\n/).flatMap((row,i)=>row.split('|')[1]==='notice'?[String(i+134)]:[]);assert.equal(noticeIds.length,69);
 for(const id of noticeIds){const w=word(id);const m=w.exampleKorean.match(/^표지에 “(.+)”(이?라고) 쓰여 있어요\.$/);assert.ok(m,w.wordId+' missing label example');
  const last=[...m[1]].filter(c=>/[가-힣]/.test(c)).at(-1);assert.equal(m[2],(last.charCodeAt(0)-0xac00)%28?'이라고':'라고',w.wordId);
  assert.equal(audio.find(e=>e.id===w.wordId&&e.kind==='example').text,w.exampleKorean,w.wordId);assert.match(w.exampleRomanization,m[2]==='이라고'?/irago/:/rago/);
 }
});
test('NQA-02 native wordbook entry never contains a stale fixed word count',()=>{for(const labels of Object.values(catalog.ui))assert.doesNotMatch(labels.browse,/\d+/)});
test('NQA-03 English examples are authored for the situation rather than dictionary-slot fragments',()=>{
 const expected={191:'Where is the pedestrian crossing?',207:'How do I get to the other side?',212:'Where can I get tickets?',235:'Could I have a receipt, please?',283:'Do you have an audio guide?',293:'Where is the AED?'};
 for(const [id,text] of Object.entries(expected))assert.equal(word(id).localized.en.exampleMeaning,text,id);
});
test('NQA-04 acronyms and proper names retain their capitalization',()=>{for(const w of added)for(const value of Object.values(w.localized.en))assert.doesNotMatch(value,/vAT|korean\b/);for(const key of ['meaning','context','exampleMeaning','readingTip'])assert.match(word(231).localized.en[key],/VAT/)});
test('NQA-05 sound-change corrections appear in words and sentence readings',()=>{for(const [id,reading] of Object.entries({143:'eumnyo',144:'tansaneumnyo',175:'gungmul',269:'ipjangnyo',270:'gwallam sigan',276:'gwallam',298:'bisang yeollakcheo'})){assert.equal(word(id).romanization,reading,id);assert.ok(word(id).exampleRomanization.includes(reading),id)}});
test('NQA-06 Japanese portion unit is distinct from the question example',()=>{assert.equal(word(134).localized.ja.meaning,'～人前（料理の量を数える単位）');assert.equal(word(134).localized.ja.exampleMeaning,'何人前ですか。');assert.doesNotMatch(word(134).localized.ja.readingTip,/何人前/)});
test('NQA-07 reading tips do not depend on the position of the example',()=>{for(const w of added)for(const copy of Object.values(w.localized))assert.doesNotMatch(copy.readingTip,/below|下の例文|下面的例句|下方例句|bên dưới|di bawah|ด้านล่าง/)});
