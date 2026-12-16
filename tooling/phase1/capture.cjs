'use strict';
// Drives the frozen HTML only. This is reference QA, not native Android testing.
const fs=require('node:fs/promises');const path=require('node:path');const {pathToFileURL}=require('node:url');
const {createHash}=require('node:crypto');const assert=require('node:assert/strict');const {chromium}=require('playwright');
const root=path.resolve(__dirname,'../..');const output=path.join(root,'artifacts/phase1');
const readJson=async p=>JSON.parse(await fs.readFile(path.join(root,p),'utf8'));
const hash=bytes=>createHash('sha256').update(bytes).digest('hex');
async function main(){
  await fs.mkdir(output,{recursive:true});
  const report={schemaVersion:1,status:'running',generatedAt:new Date().toISOString(),scope:'HTML reference; not Android acceptance',viewport:{width:390,height:844},screenshots:[],checks:[],pageErrors:[],externalRequests:[]};
  await fs.writeFile(path.join(output,'report.json'),JSON.stringify(report,null,2)+'\n');
  const baseline=await readJson('tests/fixtures/phase1/baseline.json');
  const content=await readJson('prototype/assets/native-content.json');
  const html=path.join(root,'prototype/index.html');
  report.prototypeSha256=hash(await fs.readFile(html));assert.equal(report.prototypeSha256,baseline.htmlSha256);
  const executablePath=process.env.BROWSER_EXECUTABLE;
  const browser=await chromium.launch({headless:true,...(executablePath?{executablePath}:{channel:'msedge'})});
  report.browserVersion=browser.version();
  let context;
  try{
    for(const locale of baseline.locales){
      context=await browser.newContext({viewport:report.viewport,locale:'en-US',timezoneId:'Asia/Seoul',reducedMotion:'reduce'});
      // No real network, credentials, accounts or emails are used.
      await context.route(/^https?:/,route=>{report.externalRequests.push(route.request().url());return route.abort();});
      const page=await context.newPage();page.on('pageerror',e=>report.pageErrors.push(e.message));
      await page.goto(pathToFileURL(html).href);
      async function seed(){
        await page.evaluate(l=>{
          store={locale:l,onboard:true,sound:false,guest:{'30':{rating:'got',stage:1,last:'2026-10-19T03:00:00.000Z',due:'2099-01-01'},'15':{rating:'again',stage:0,last:'2026-10-18T03:00:00.000Z',due:'2026-10-18'}},accounts:{},user:null,session:null,undo:null};
          pendingLang=l;category='all';bookCat='all';bookScroll=0;search='';modalState=null;authError='';returnRoute='home';zoomLevel=1;busy=false;go('home');
        },locale);
      }
      async function shot(name,screenId){
        await page.locator('#app').waitFor({state:'visible'});
        await page.evaluate(async()=>{await document.fonts.ready;await Promise.all([...document.querySelectorAll('#app img')].map(i=>i.decode()));});
        const file=`${locale}-${screenId}-${name}.png`;
        assert(!report.screenshots.some(s=>s.file===file),'Screenshot filenames must be unique');
        const bytes=await page.screenshot({animations:'disabled'});
        await fs.writeFile(path.join(output,file),bytes);report.screenshots.push({screenId,locale,scenario:name,file,sha256:hash(bytes),bytes:bytes.length});
      }
      async function start(revealed=false){
        await seed();await page.evaluate(()=>{store.guest={};GEORI.start('learn',true);});
        if(revealed)await page.locator('[data-action="reveal"]').click();
      }
      async function drag(dx,captureName){
        await page.waitForFunction(()=>!document.getElementById('swipe')||getComputedStyle(document.getElementById('swipe')).transform==='none');
        const box=await page.locator('.photo').first().boundingBox();
        const x=dx<0?box.x+box.width-45:box.x+45,y=box.y+70;
        await page.mouse.move(x,y);await page.mouse.down();await page.mouse.move(x+dx,y,{steps:12});
        if(captureName)await shot(captureName,'S04');
      }
      // en/ja: every HTML screen; remaining locales: core card/detail/wordbook.
      const screens=baseline.screens.filter(s=>s.route&&(['en','ja'].includes(locale)||['S04','S05','S08'].includes(s.screenId)));
      for(const s of screens){
        await seed();
        await page.evaluate(({scenario,route})=>{
          if(['card-hidden','review-detail','zoom','result'].includes(scenario)){store.guest={};start('learn',true);}
          if(scenario==='review-detail'){reveal();rate('again');}
          else if(scenario==='result'){let guard=0;while(store.session.queue.length&&guard++<30){reveal();rate('got');}}
          else if(scenario==='zoom')go('zoom',{id:store.session.queue[0],return:'card',returnData:{}});
          else if(scenario==='word-detail')go('wordDetail',{id:'30',from:'wordbook'});
          else if(scenario==='code'){authEmail='phase1@example.com';codeSentAt=Date.now();go('code');}
          else if(scenario==='merge'||scenario==='account'){
            authEmail='phase1@example.com';store.accounts[authEmail]={progress:{},provider:'HTML demo'};
            if(scenario==='account')store.user=authEmail;go(route);
          }else if(scenario==='language')go(route,{from:'settings'});
          else if(scenario==='sources')go(route,{from:'settings'});
          else if(!['card-hidden','review-detail','result'].includes(scenario))go(route);
        },s);
        assert.equal(await page.evaluate(()=>GEORI.getRoute()),s.route);
        await shot(s.scenario,s.screenId);
      }
      await seed();
      const stat=await page.locator('.stat').first().innerText();assert.match(stat,/2\s*\/\s*134/);
      await page.evaluate(()=>GEORI.go('wordbook'));
      assert.equal(await page.locator('.header > .badge.yellow').count(),0);
      report.checks.push({id:'REG-COUNT',locale,passed:true});
      await start();
      const locked=await page.evaluate(()=>JSON.stringify(GEORI.getState()));
      await drag(120);assert.equal(await page.locator('#swipe').getAttribute('data-swipe'),'locked');await page.mouse.up();
      await page.evaluate(()=>{GEORI.rate('got');GEORI.rate('again');});
      assert.equal(await page.evaluate(()=>JSON.stringify(GEORI.getState())),locked);
      report.checks.push({id:'REG-REVEAL',locale,passed:true});
      await page.locator('[data-action="reveal"]').click();
      if(['en','ja'].includes(locale))await shot('card-revealed','S04');
      const beforeGot=await page.evaluate(()=>GEORI.getState());const wordId=beforeGot.session.queue[0];
      assert.equal(beforeGot.guest[wordId],undefined,'Undo fixture must start from an unseen word');
      await drag(120,['en','ja'].includes(locale)?'swipe-right':null);
      assert.equal(await page.locator('#swipe').getAttribute('data-swipe'),'got');
      assert.equal(await page.locator('.drag-label').innerText(),await page.evaluate(()=>'✓ '+T('got')));
      await page.mouse.up();assert.equal(await page.evaluate(()=>GEORI.getState().session.ratings),1);
      await page.locator('[data-action="undo"]').click();
      assert.deepEqual(await page.evaluate(()=>GEORI.getState().guest),beforeGot.guest);
      assert.equal(await page.evaluate(id=>GEORI.getState().guest[id],wordId),undefined);
      assert.equal(await page.evaluate(()=>GEORI.getState().session.revealed),true);
      report.checks.push({id:'REG-UNDO',locale,passed:true});
      await drag(-120,['en','ja'].includes(locale)?'swipe-left':null);
      assert.equal(await page.locator('.drag-label').innerText(),await page.evaluate(()=>'↺ '+T('again')));
      await page.mouse.up();assert.equal(await page.evaluate(()=>GEORI.getRoute()),'reviewDetail');
      assert.equal(await page.evaluate(()=>GEORI.getState().session.ratings),1);
      report.checks.push({id:'REG-SWIPE',locale,passed:true});
      const body=await page.locator('#app').innerText();
      const w=content.words.find(w=>w.wordId===wordId);
      for(const value of Object.values(w.localized[locale]))assert(body.includes(value),`Missing ${locale} learning copy`);
      assert(body.includes(w.exampleKorean));assert(body.includes(w.exampleRomanization));
      report.checks.push({id:'REG-LOCALE',locale,passed:true});
      const beforeRead=await page.evaluate(()=>JSON.stringify(GEORI.getState().guest));
      await page.evaluate(()=>GEORI.go('wordbook'));await page.locator('[data-action="word"]').first().click();
      await page.locator('.photo [data-action="zoom"]').click();await page.locator('[data-action="back"]').click();
      assert.equal(await page.evaluate(()=>JSON.stringify(GEORI.getState().guest)),beforeRead);
      report.checks.push({id:'REG-READONLY',locale,passed:true});
      await context.close();context=null;
    }
    assert.deepEqual(report.pageErrors,[]);assert.deepEqual(report.externalRequests,[]);
    assert.equal(report.checks.length,48);assert.equal(report.screenshots.length,58);
    report.status='passed';
  }catch(e){report.status='failed';report.failure=e.message;throw e;}
  finally{
    if(context)await context.close();await browser.close();
    await fs.writeFile(path.join(output,'report.json'),JSON.stringify(report,null,2)+'\n');
  }
  console.log(JSON.stringify({status:report.status,screenshots:report.screenshots.length,checks:report.checks.length,locales:baseline.locales.length}));
}
main().catch(e=>{console.error(e);process.exitCode=1;});
