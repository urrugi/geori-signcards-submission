'use strict';
const path=require('node:path');const {validateBaseline}=require('./baseline.cjs');const {repositoryReader}=require('./repository-reader.cjs');
async function main(){
  const readBytes=repositoryReader(path.resolve(__dirname,'../..'));
  const json=async p=>JSON.parse((await readBytes(p)).toString('utf8'));
  const [baseline,content,testCases,regressions,captureReport,capturePlan]=await Promise.all(['tests/fixtures/phase1/baseline.json','prototype/assets/native-content.json','docs/test-cases.json','tests/fixtures/phase1/regressions.json','docs/reference/html-baseline/report.json','docs/phase1/capture-plan.json'].map(json));
  const violations=await validateBaseline({baseline,content,testCases,regressions,captureReport,capturePlan,readBytes});
  console.log(JSON.stringify({passed:violations.length===0,files:baseline.files.length,screens:baseline.screens.length,locales:baseline.locales.length,archivedScreenshots:captureReport.screenshots.length,screenLocaleSlots:capturePlan.entries.length,violations},null,2));
  if(violations.length)process.exitCode=1;
}
main().catch(e=>{console.error(e.message);process.exitCode=1;});
