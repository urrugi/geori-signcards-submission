const {test}=require('node:test');const assert=require('node:assert/strict');const fs=require('node:fs');
const catalog=JSON.parse(fs.readFileSync('adapters/local/src/main/assets/catalog.json','utf8'));
const source=JSON.parse(fs.readFileSync('content/badge-ui.json','utf8'));
const topics=['food','transport','shopping','stay','tourism','safety'];
const ids=['words-1','words-10','words-50','words-100','words-all',...topics.map(t=>'topic-'+t)];
test('11 badge titles and rules have native copy in all eight languages',()=>{
 assert.equal(Object.keys(source).length,8);
 for(const [locale,labels] of Object.entries(source)){
  for(const key of ['badges','badgeNext','badgeAll','badgeCollectionHint','badgeCountRule','badgeTopicRule','badgeEarned','badgeLocked','badgeNew','resetSub',...ids.map(id=>'badge.'+id)]){
   assert.ok(labels[key]?.trim(),locale+'/'+key);assert.equal(catalog.ui[locale][key],labels[key]);
   if(locale!=='en')assert.notEqual(labels[key],source.en[key],locale+'/'+key+' English fallback');
  }
 }
});
test('topic badge populations are nonempty unique sets drawn from active catalog IDs',()=>{
 const active=new Set(catalog.words.filter(w=>w.active!==false).map(w=>w.wordId));const total=new Set();
 for(const topic of topics){const members=new Set(catalog.lessons.filter(l=>l.topic===topic).flatMap(l=>l.wordIds));assert.ok(members.size>0);for(const id of members){assert.ok(active.has(id));total.add(id)}}
 assert.equal(total.size,active.size);
});
