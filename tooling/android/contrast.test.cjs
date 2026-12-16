const fs=require('node:fs');const {test}=require('node:test');const assert=require('node:assert/strict');
const luminance=hex=>{const rgb=hex.match(/../g).map(x=>parseInt(x,16)/255).map(x=>x<=.04045?x/12.92:((x+.055)/1.055)**2.4);return rgb[0]*.2126+rgb[1]*.7152+rgb[2]*.0722};
const contrast=(a,b)=>{const x=luminance(a),y=luminance(b);return(Math.max(x,y)+.05)/(Math.min(x,y)+.05)};
test('native text palette meets 4.5 contrast on its actual adjacent surfaces',()=>{
 const source=fs.readFileSync('presentation/src/main/kotlin/com/geori/presentation/Theme.kt','utf8');
 const color=name=>source.match(new RegExp('val '+name+'=Color\\(0xFF([A-Fa-f0-9]{6})\\)'))[1];
 for(const [front,back]of [['Ink','Paper'],['Muted','Paper'],['Ink','Yellow'],['Blue','Paper']])assert.ok(contrast(color(front),color(back))>=4.5,front+'/'+back);
 assert.ok(contrast('FFFFFF',color('Blue'))>=4.5);
 for(const text of ['006744','773000'])assert.ok(contrast(text,'FFFFFF')>=4.5);
 assert.equal(contrast('000000','FFFFFF'),21);
});
