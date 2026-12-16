const {test}=require('node:test');const assert=require('node:assert/strict');
const fs=require('node:fs');const path=require('node:path');const {violations}=require('./localization.cjs');
const catalog=JSON.parse(fs.readFileSync(path.join(__dirname,'../../adapters/local/src/main/assets/catalog.json'),'utf8'));
const folders={'en':'values','ja':'values-ja','zh-Hans':'values-b+zh+Hans','zh-Hant':'values-b+zh+Hant','fil':'values-b+fil','vi':'values-vi','id':'values-in','th':'values-th'};
const resources=Object.fromEntries(Object.entries(folders).map(([lang,folder])=>[lang,fs.readFileSync(path.join(__dirname,'../../presentation/src/main/res',folder,'strings.xml'),'utf8')]));
test('all bundled native resources and 1072 copy bundles complete',()=>assert.deepEqual(violations(catalog,resources),[]));
test('single English explanation cannot leak into Japanese',()=>{const bad=structuredClone(catalog);bad.words[0].localized.ja.context=bad.words[0].localized.en.context;assert.ok(violations(bad,resources).some(v=>v.includes('English')));});
test('missing Thai native error must fail before English fallback',()=>{const bad={...resources,th:resources.th.replace(/<string name="audio_usage">[\s\S]*?<\/string>/,'')};assert.ok(violations(catalog,bad).some(v=>v.includes('th')));});
test('missing example reading must fail',()=>{const bad=structuredClone(catalog);bad.words[0].exampleRomanization='';assert.ok(violations(bad,resources).length);});

test('native error English clone fails',()=>{
 const sentence=resources.en.match(/<string name="save_error">([\s\S]*?)<\/string>/)[1];
 const bad={...resources,ja:resources.ja.replace(/(<string name="save_error">)[\s\S]*?(<\/string>)/,(_,a,b)=>a+sentence+b)};
 assert.ok(violations(catalog,bad).some(v=>v.includes('ja/save_error')));
});
test('lost plural count placeholder fails',()=>{
 const bad={...resources,vi:resources.vi.replace('%d','')};
 assert.ok(violations(catalog,bad).some(v=>v.includes('placeholder')));
});
