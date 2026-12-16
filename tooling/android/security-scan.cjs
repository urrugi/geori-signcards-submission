const fs=require('node:fs');const path=require('node:path');const cp=require('node:child_process');const zlib=require('node:zlib');
function scanText(text){
 const rules=[['google-client-secret',/GOCSPX-[A-Za-z0-9_-]{16,}/],['supabase-secret',/sb_secret_[A-Za-z0-9_-]{20,}/],['typecast-secret',/__plt[A-Za-z0-9_-]{30,}/],['github-token',/gh[pousr]_[A-Za-z0-9]{30,}/],['private-key',/-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----/]];
 const found=rules.filter(([,r])=>r.test(text)).map(([name])=>name);
 for(const m of text.matchAll(/eyJ[A-Za-z0-9_-]+\.([A-Za-z0-9_-]+)\.[A-Za-z0-9_-]{16,}/g)){try{if(JSON.parse(Buffer.from(m[1],'base64url').toString()).role==='service_role')found.push('service-role-jwt')}catch{}}
 return [...new Set(found)];
}
function zipEntries(bytes){
 let end=-1;for(let i=bytes.length-22;i>=Math.max(0,bytes.length-65557);i--)if(bytes.readUInt32LE(i)===0x06054b50){end=i;break}
 if(end<0)throw new Error('Missing ZIP directory');
 const count=bytes.readUInt16LE(end+10);let cursor=bytes.readUInt32LE(end+16),total=0;const rows=[];
 for(let i=0;i<count;i++){
  if(bytes.readUInt32LE(cursor)!==0x02014b50)throw new Error('Invalid ZIP directory');
  const method=bytes.readUInt16LE(cursor+10),size=bytes.readUInt32LE(cursor+20),expected=bytes.readUInt32LE(cursor+24),length=bytes.readUInt16LE(cursor+28),extra=bytes.readUInt16LE(cursor+30),comment=bytes.readUInt16LE(cursor+32),offset=bytes.readUInt32LE(cursor+42);
  const name=bytes.subarray(cursor+46,cursor+46+length).toString('utf8');cursor+=46+length+extra+comment;
  if(expected>50*1024*1024 || total+expected>256*1024*1024)throw new Error('Oversized ZIP entry');total+=expected;
  if(bytes.readUInt32LE(offset)!==0x04034b50)throw new Error('Invalid ZIP entry');
  const start=offset+30+bytes.readUInt16LE(offset+26)+bytes.readUInt16LE(offset+28);if(start+size>bytes.length)throw new Error('Truncated ZIP entry');
  const encoded=bytes.subarray(start,start+size);const decoded=method===0?encoded:method===8?zlib.inflateRawSync(encoded,{maxOutputLength:50*1024*1024}):null;
  if(!decoded || decoded.length!==expected)throw new Error('Invalid ZIP method or length');rows.push({name,bytes:decoded});
 }
 return rows;
}
function validateApk(entries){if(!entries.some(e=>e.name==='AndroidManifest.xml')||!entries.some(e=>/^classes(?:[0-9]+)?\.dex$/.test(e.name)))throw new Error('Missing Android APK manifest or DEX');}
exports.validateApk=validateApk;exports.scanText=scanText;exports.zipEntries=zipEntries;
if(require.main===module){
 const apk=process.argv[2],output=process.argv[3];if(!apk||!output)throw new Error('Usage: security-scan.cjs APK REPORT');
 const tracked=[...new Set(cp.execFileSync('git',['ls-files','--cached','--others','--exclude-standard','-z']).toString('utf8').split('\0').filter(Boolean))];const findings=[];let sources=0;
 for(const file of tracked)if(/\.(?:kt|kts|xml|json|md|sql|cjs|py|ps1|properties|toml|ya?ml)$/.test(file)){sources++;for(const rule of scanText(fs.readFileSync(file,'utf8')))findings.push({file,rule})}
 const apkBytes=fs.readFileSync(apk);const entries=zipEntries(apkBytes);validateApk(entries);for(const entry of entries)if(/(?:\.dex|\.json|\.xml|\.properties|\.txt)$/.test(entry.name))for(const rule of scanText(entry.bytes.toString('latin1')))findings.push({file:'APK/'+entry.name,rule});
 const report={scope:'Known credential shapes in tracked and untracked nonignored source and debug APK; not a guarantee against all secrets',sourcesScanned:sources,apkSha256:require("node:crypto").createHash("sha256").update(apkBytes).digest("hex"),apkEntries:entries.length,findings,status:findings.length?'FAIL':'PASS'};
 fs.writeFileSync(output,JSON.stringify(report,null,2)+'\n');console.log(JSON.stringify({status:report.status,findings:findings.length,sources,apkEntries:entries.length}));if(findings.length)process.exitCode=1;
}
