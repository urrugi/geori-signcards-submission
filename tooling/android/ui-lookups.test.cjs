const {test}=require('node:test');const assert=require('node:assert/strict');const fs=require('node:fs');const path=require('node:path');
const walk=d=>fs.readdirSync(d,{withFileTypes:true}).flatMap(f=>f.isDirectory()?walk(path.join(d,f.name)):f.name.endsWith('.kt')?[path.join(d,f.name)]:[]);
test('every literal catalog UI lookup exists in all eight released language packs',()=>{
 const {ui}=JSON.parse(fs.readFileSync('adapters/local/src/main/assets/catalog.json','utf8'));
 for(const file of walk('presentation/src/main/kotlin'))for(const m of fs.readFileSync(file,'utf8').matchAll(/\bt\("([^"]+)"\)/g))for(const [language,labels]of Object.entries(ui))assert.ok(labels[m[1]],`${file}: ${language}/${m[1]} missing`);
});
