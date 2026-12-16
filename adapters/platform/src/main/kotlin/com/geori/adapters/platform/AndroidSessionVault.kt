package com.geori.adapters.platform
import android.content.Context
import android.util.AtomicFile
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.geori.application.*
import java.io.*
import java.security.KeyStore
import java.time.Instant
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
internal object SessionCodec {
 fun encode(s:AuthSession):ByteArray=ByteArrayOutputStream().also { bytes->DataOutputStream(bytes).use {o->o.writeInt(1);for(v in listOf(s.ownerId,s.email,s.accessToken,s.refreshToken)){require(v.isNotBlank() && v.length<=16384);o.writeUTF(v)};o.writeLong(s.expiresAt.epochSecond);o.writeInt(s.expiresAt.nano)} }.toByteArray()
 fun decode(bytes:ByteArray):AuthSession {require(bytes.size<=131072);return DataInputStream(ByteArrayInputStream(bytes)).use {i->require(i.readInt()==1);val fields=(1..4).map{i.readUTF().also{v->require(v.isNotBlank() && v.length<=16384)}};val expiry=Instant.ofEpochSecond(i.readLong(),i.readInt().toLong());require(i.available()==0);AuthSession(fields[0],fields[1],fields[2],fields[3],expiry)}}
}
/** App-private ciphertext; Keystore key is non-exportable. Never touches the study database. */
class AndroidSessionVault(context:Context):SessionVault {
 private val file=AtomicFile(File(context.noBackupFilesDir,"auth-session.v1"))
 private val mutex=Mutex()
 private fun key():javax.crypto.SecretKey {
  val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
  return (store.getKey("geori.auth.v1",null) as? javax.crypto.SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply {
   init(KeyGenParameterSpec.Builder("geori.auth.v1",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
  }.generateKey()
 }
 override suspend fun read():AuthSession?=withContext(Dispatchers.IO){mutex.withLock {
  val encrypted=try{file.openRead().use {input->val bytes=ByteArrayOutputStream();val chunk=ByteArray(4096);while(true){val n=input.read(chunk);if(n<0)break;require(bytes.size()+n<=131072);bytes.write(chunk,0,n)};bytes.toByteArray()}}catch(_:FileNotFoundException){return@withLock null}
  try{require(encrypted.size>=29 && encrypted[0]==1.toByte());val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,encrypted.copyOfRange(1,13)));SessionCodec.decode(cipher.doFinal(encrypted.copyOfRange(13,encrypted.size)))}
  catch(_:java.security.GeneralSecurityException){file.delete();null}catch(_:IllegalArgumentException){file.delete();null}catch(_:EOFException){file.delete();null}
 }}
 override suspend fun write(session:AuthSession?)=withContext(Dispatchers.IO){mutex.withLock {
  if(session==null){file.delete();check(!file.baseFile.exists());return@withLock}
  val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());check(cipher.iv.size==12)
  val plain=SessionCodec.encode(session)
  val bytes=try{byteArrayOf(1)+cipher.iv+cipher.doFinal(plain)}finally{plain.fill(0)}
  val out=file.startWrite();try{out.write(bytes);file.finishWrite(out)}catch(t:Throwable){file.failWrite(out);throw t}
 }}
}
