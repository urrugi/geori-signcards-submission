const {test}=require('node:test');const assert=require('node:assert/strict');
const {applyOverrides}=require('./copy-overrides.cjs');
const fixture=()=>({languages:[{tag:'en'}],words:[{wordId:'0',localized:{en:{meaning:'Old'}}}]});
test('copy edits survive export without mutating reference catalog',()=>{const original=fixture();const next=applyOverrides(original,{'0':{en:{meaning:'New'}}});assert.equal(next.words[0].localized.en.meaning,'New');assert.equal(original.words[0].localized.en.meaning,'Old');});
test('unknown word and locale cannot silently disappear',()=>{assert.throws(()=>applyOverrides(fixture(),{'8':{en:{meaning:'New'}}}));assert.throws(()=>applyOverrides(fixture(),{'0':{de:{meaning:'New'}}}));});
test('empty or structural edits cannot corrupt learning records',()=>{assert.throws(()=>applyOverrides(fixture(),{'0':{en:{meaning:' '}}}));assert.throws(()=>applyOverrides(fixture(),{'0':{en:{wordId:'9'}}}));});

test('copy changes invalidate version, key ordering does not',()=>{
 const {nativeContentVersion}=require('./copy-overrides.cjs');
 const a={'0':{en:{meaning:'A',context:'B'}}};const b={'0':{en:{context:'B',meaning:'A'}}};
 assert.equal(nativeContentVersion('base',a),nativeContentVersion('base',b));
 assert.notEqual(nativeContentVersion('base',a),nativeContentVersion('base',{'0':{en:{meaning:'C',context:'B'}}}));
 assert.notEqual(nativeContentVersion('base',a),nativeContentVersion('base2',a));
});
