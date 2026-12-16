'use strict';
const {createHash}=require('node:crypto');
const sameSet=(a,b)=>a.length===b.length&&new Set(a).size===a.length&&a.every(x=>b.includes(x));
const key=s=>`${s.locale}/${s.screenId}/${s.scenario}`;
async function validateCaptureEvidence({baseline,captureReport:report,capturePlan:plan,readBytes}){
  const errors=[];const add=(code,location)=>errors.push({code,location});
  if(!report||!Array.isArray(report.screenshots)||!Array.isArray(report.checks)||!Array.isArray(plan?.entries))return [{code:'CAPTURE_STATUS',location:'report/plan missing'}];
  if(report.screenshots.some(s=>!s||typeof s!=='object')||report.checks.some(c=>!c||typeof c!=='object')||plan.entries.some(e=>!e||typeof e!=='object'))return [{code:'CAPTURE_STATUS',location:'invalid records'}];
  if(report.status!=='passed'||!Array.isArray(report.pageErrors)||!Array.isArray(report.externalRequests)||report.pageErrors.length||report.externalRequests.length)add('CAPTURE_STATUS','report');
  if(report.prototypeSha256!==baseline.htmlSha256)add('CAPTURE_SOURCE','report');
  const primary=[];
  for(const locale of baseline.locales||[])for(const screen of baseline.screens||[])if(screen.route&&(['en','ja'].includes(locale)||['S04','S05','S08'].includes(screen.screenId)))primary.push({locale,screenId:screen.screenId,scenario:screen.scenario});
  const expected=[...primary];
  for(const locale of ['en','ja'])for(const scenario of ['card-revealed','swipe-right','swipe-left'])expected.push({locale,screenId:'S04',scenario});
  if(!sameSet(report.screenshots.map(key),expected.map(key))||new Set(report.screenshots.map(s=>s.file)).size!==report.screenshots.length)add('CAPTURE_COVERAGE','screenshots');
  for(const shot of report.screenshots){
    if(typeof shot.file!=='string'||!/^[-A-Za-z0-9]+\.png$/.test(shot.file)){add('CAPTURE_COVERAGE','filename');continue;}
    const file='docs/reference/html-baseline/'+shot.file;
    try{
      const bytes=await readBytes(file);
      if(bytes.length!==shot.bytes||createHash('sha256').update(bytes).digest('hex')!==shot.sha256||bytes.subarray(0,8).toString('hex')!=='89504e470d0a1a0a')add('CAPTURE_INTEGRITY',file);
    }catch{add('CAPTURE_MISSING',file);}
  }
  const expectedChecks=(baseline.locales||[]).flatMap(locale=>(baseline.regressionIds||[]).map(id=>`${locale}/${id}`));
  if(!sameSet(report.checks.map(c=>`${c.locale}/${c.id}`),expectedChecks)||report.checks.some(c=>c.passed!==true))add('CAPTURE_CHECKS','checks');
  const slots=(baseline.locales||[]).flatMap(locale=>(baseline.screens||[]).map(s=>`${locale}/${s.screenId}`));
  if(!sameSet(plan.entries.map(e=>`${e.locale}/${e.screenId}`),slots))add('CAPTURE_PLAN','slots');
  for(const entry of plan.entries){
    const screen=baseline.screens.find(s=>s.screenId===entry.screenId);
    const expectedShot=primary.find(s=>s.locale===entry.locale&&s.screenId===entry.screenId);
    const status=entry.screenId==='S00'?'native-only':expectedShot?'captured':'planned';
    const shot=expectedShot&&report.screenshots.find(s=>key(s)===key(expectedShot));
    if(!screen||entry.status!==status||(status==='captured'?entry.file!==shot?.file:entry.file!==null))add('CAPTURE_PLAN',`${entry.locale}/${entry.screenId}`);
  }
  return errors;
}
module.exports={validateCaptureEvidence};
