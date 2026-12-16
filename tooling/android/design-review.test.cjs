const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const path=require('node:path');
const vm=require('node:vm');

// Exercise the design prototype's session commands without audio or a browser.
function prototype(){
 const elements=new Map();
 const element=()=>({style:{setProperty(){},removeProperty(){}},classList:{toggle(){}},addEventListener(){},querySelector(){return null},querySelectorAll(){return []},clientHeight:900,clientWidth:700});
 const context=vm.createContext({innerWidth:900,ResizeObserver:class{observe(){}},getComputedStyle:()=>({getPropertyValue:k=>k.includes('width')?'390':'812'}),document:{documentElement:element(),addEventListener(){},querySelectorAll(){return []},querySelector(selector){if(!elements.has(selector))elements.set(selector,element());return elements.get(selector);}}});
 const base=path.resolve(__dirname,'../../prototype/design-review');
 for(const file of ['data.js','lessons.js','app.js'])vm.runInContext(fs.readFileSync(path.join(base,file),'utf8'),context,{filename:file});
 return source=>vm.runInContext(source,context);
}
test('word details cannot undo a paused lesson or change its ratings',()=>{
 const run=prototype();
 run("start();state.revealed=true;rate('got');navigate('book');state.bookDetail='0';state.screen='review';render();");
 const before=run('JSON.stringify({index:state.index,ratings:state.ratings,history:state.history,screen:state.screen,detail:state.bookDetail})');
 run('undo()');
 assert.equal(run('JSON.stringify({index:state.index,ratings:state.ratings,history:state.history,screen:state.screen,detail:state.bookDetail})'),before);
 assert.doesNotMatch(run("appHeader('review')"),/data-action="undo"/);
});
test('Undo still restores the last rating inside an active lesson',()=>{
 const run=prototype();
 run("start();state.revealed=true;rate('got');undo();");
 assert.equal(run('state.index'),0);
 assert.equal(run('JSON.stringify(state.ratings)'),'{}');
 assert.equal(run('state.revealed'),true);
 assert.equal(run('state.started'),true);
});
test('notebook keeps its settings origin across detail views and resets it for home entry',()=>{
 const run=prototype();
 run("navigate('settings');openMistakes();state.bookDetail='0';state.detailReturn='mistakes';state.screen='review';navigate('mistakes');");
 assert.match(run("appHeader('mistakes')"),/data-action="settings"/);
 run("navigate('home');openMistakes();");
 assert.match(run("appHeader('mistakes')"),/data-action="home"/);
});
