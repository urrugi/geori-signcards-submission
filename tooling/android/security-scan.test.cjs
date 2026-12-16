const {test}=require('node:test');const assert=require('node:assert/strict');const {scanText,zipEntries}=require('./security-scan.cjs');
test('scanner detects credential shapes without returning sensitive matched text',()=>{
 const secret='GOCSPX-'+'x'.repeat(24);const found=scanText(secret+' sb_secret_'+'x'.repeat(30)+' __plt'+'x'.repeat(40));
 assert.deepEqual(new Set(found),new Set(['google-client-secret','supabase-secret','typecast-secret']));assert.ok(!JSON.stringify(found).includes(secret));
});
test('public client configuration is allowed but service-role JWT is rejected',()=>{
 const token=Buffer.from('{}').toString('base64url')+'.'+Buffer.from(JSON.stringify({role:'service_role'})).toString('base64url')+'.'+'x'.repeat(20);
 assert.deepEqual(scanText('sb_publishable_'+'x'.repeat(30)+' 123.apps.googleusercontent.com'),[]);
 // A normal JWT header starts with eyJ.
 const jwt=Buffer.from(JSON.stringify({alg:'HS256'})).toString('base64url')+token.substring(token.indexOf('.'));
 assert.ok(scanText(jwt).includes('service-role-jwt'));
});
test('malformed ZIP fails closed',()=>assert.throws(()=>zipEntries(Buffer.from('not an apk'))));

test('compressed DEX contents are inspected instead of only ZIP filenames',()=>{
 const zlib=require('node:zlib');const name=Buffer.from('classes.dex');const data=Buffer.from('GOCSPX-'+'x'.repeat(24));const packed=zlib.deflateRawSync(data);
 const local=Buffer.alloc(30);local.writeUInt32LE(0x04034b50);local.writeUInt16LE(8,8);local.writeUInt32LE(packed.length,18);local.writeUInt32LE(data.length,22);local.writeUInt16LE(name.length,26);
 const central=Buffer.alloc(46);central.writeUInt32LE(0x02014b50);central.writeUInt16LE(8,10);central.writeUInt32LE(packed.length,20);central.writeUInt32LE(data.length,24);central.writeUInt16LE(name.length,28);
 const end=Buffer.alloc(22);end.writeUInt32LE(0x06054b50);end.writeUInt16LE(1,8);end.writeUInt16LE(1,10);end.writeUInt32LE(central.length+name.length,12);end.writeUInt32LE(local.length+name.length+packed.length,16);
 const entries=zipEntries(Buffer.concat([local,name,packed,central,name,end]));assert.equal(entries.length,1);assert.equal(entries[0].name,'classes.dex');assert.deepEqual(scanText(entries[0].bytes.toString()),['google-client-secret']);
});

test("APK validation rejects ordinary ZIP archives",()=>{const {validateApk}=require("./security-scan.cjs");assert.throws(()=>validateApk([]));assert.throws(()=>validateApk([{name:"classes.dex"}]));assert.doesNotThrow(()=>validateApk([{name:"AndroidManifest.xml"},{name:"classes2.dex"}]));});
