const fs=require('node:fs');const path=require('node:path');const {violations,dependenciesFromBuild}=require('./architecture.cjs');const root=path.resolve(__dirname,'../..');
const modules=['domain','application','test-support','presentation','adapters:local','adapters:remote','adapters:platform','app'];
const walk=d=>!fs.existsSync(d)?[]:fs.readdirSync(d,{withFileTypes:true}).flatMap(f=>f.isDirectory()?walk(path.join(d,f.name)):f.name.endsWith('.kt')?[fs.readFileSync(path.join(d,f.name),'utf8')]:[]);
const graph=Object.fromEntries(modules.map(m=>{const p=path.join(root,m.replaceAll(':','/'));const b=fs.readFileSync(path.join(p,'build.gradle.kts'),'utf8');return [m,{deps:dependenciesFromBuild(b),sources:walk(path.join(p,'src/main'))}]}));
const errors=violations(graph);console.log(JSON.stringify({modules:modules.length,errors}));if(errors.length)process.exitCode=1;
