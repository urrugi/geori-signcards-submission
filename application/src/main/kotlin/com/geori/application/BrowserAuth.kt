package com.geori.application
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
fun interface ExternalBrowserPort { fun open(url:String):Boolean }
enum class BrowserAuthProvider { APPLE,EMAIL_LINK }
class BrowserAuthRequest(val attemptId:String,val launchUrl:String?)
interface BrowserAuthRemote {
 fun appleAuthorizationUrl(redirect:String,challenge:String):String?
 suspend fun requestEmailLink(email:String,redirect:String,challenge:String):AuthResult<Unit>
 suspend fun exchange(code:String,verifier:String):AuthResult<AuthSession>
}
class BrowserAuthService(private val remote:BrowserAuthRemote,private val entropy:AuthEntropyPort,private val elapsed:ElapsedTimePort) {
 private data class Attempt(val state:String,val verifier:String,val started:Long,val email:String?=null,val used:Boolean=false)
 private val lock=Mutex();private var active:Attempt?=null
 private val sent=linkedMapOf<String,Long>();private var sending=false
 private fun attempt(email:String?=null):Attempt {
  val state=entropy.next();val verifier=entropy.next()
  require(state.matches(Regex("[A-Za-z0-9_-]{43,128}")) && verifier.matches(Regex("[A-Za-z0-9_-]{43,128}")))
  return Attempt(state,verifier,elapsed.millis(),email)
 }
 private fun redirect(a:Attempt)="com.geori.signcards://auth/callback/"+a.state
 private fun challenge(a:Attempt)=Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(a.verifier.toByteArray(Charsets.US_ASCII)))
 suspend fun startApple():AuthResult<BrowserAuthRequest> = lock.withLock {
  val a=attempt();val url=remote.appleAuthorizationUrl(redirect(a),challenge(a)) ?: return@withLock AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  active=a;AuthResult(BrowserAuthRequest(a.state,url))
 }
 suspend fun emailLink(email:String):AuthResult<BrowserAuthRequest> {
  val address=email.trim().lowercase(Locale.ROOT)
  if(address.length>254 || !address.matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")))return AuthResult(failure=AuthFailure.INVALID_EMAIL)
  val a=lock.withLock {
   if(sending || sent[address]?.let{(elapsed.millis()-it).coerceAtLeast(0)<60000}==true)return AuthResult(failure=AuthFailure.RATE_LIMIT)
   attempt(address).also{active=it;sending=true}
  }
  return try {
   val result=try{remote.requestEmailLink(address,redirect(a),challenge(a))}catch(cancel:CancellationException){throw cancel}catch(_:Exception){AuthResult<Unit>(failure=AuthFailure.NETWORK)}
   lock.withLock {
    sending=false
    if(result.failure==null){sent[address]=a.started;while(sent.size>16)sent.remove(sent.keys.first())}
    if(active?.state!=a.state)AuthResult(failure=AuthFailure.CANCELLED)
    else if(result.failure!=null){active=null;AuthResult(failure=result.failure)}
    else AuthResult(BrowserAuthRequest(a.state,null))
   }
  }catch(cancel:CancellationException){withContext(NonCancellable){lock.withLock{sending=false};cancel(a.state)};throw cancel}
 }
 suspend fun complete(uri:String):AuthResult<AuthSession> {
  var failure:AuthFailure?=null;var code=""
  val a=lock.withLock {
   val pending=active
   if(pending==null || pending.used){failure=AuthFailure.CANCELLED;return@withLock null}
   if((elapsed.millis()-pending.started).coerceAtLeast(0)>=600000){active=null;failure=AuthFailure.EXPIRED;return@withLock null}
   val parameters=runCatching {
    val parsed=URI(uri)
    require(parsed.scheme=="com.geori.signcards" && parsed.host=="auth" && parsed.port==-1 && parsed.userInfo==null && parsed.rawFragment==null && parsed.rawPath=="/callback/"+pending.state)
    val pairs=requireNotNull(parsed.rawQuery).split('&').map { raw->val kv=raw.split('=',limit=2);require(kv.size==2);URLDecoder.decode(kv[0],"UTF-8") to URLDecoder.decode(kv[1],"UTF-8") }
    require(pairs.map{it.first}.distinct().size==pairs.size && pairs.all{it.first in setOf("code","error","error_code","error_description")})
    pairs.toMap()
   }.getOrNull()
   if(parameters==null){failure=AuthFailure.INVALID_CREDENTIAL;return@withLock null}
   if("error" in parameters && "code" !in parameters){active=null;failure=when {parameters["error_code"]=="otp_expired"->AuthFailure.EXPIRED;parameters["error_code"] in setOf("provider_disabled","provider_not_enabled")->AuthFailure.NOT_CONFIGURED;parameters["error"]=="access_denied"->AuthFailure.CANCELLED;else->AuthFailure.SERVER};return@withLock null}
   val value=parameters["code"]
   if(parameters.keys!=setOf("code") || value.isNullOrBlank() || value.length>4096){failure=AuthFailure.INVALID_CREDENTIAL;return@withLock null}
   code=value;active=pending.copy(used=true);pending
  } ?: return AuthResult(failure=requireNotNull(failure))
  return try {
   val result=try{remote.exchange(code,a.verifier)}catch(cancel:CancellationException){throw cancel}catch(_:Exception){AuthResult<AuthSession>(failure=AuthFailure.NETWORK)}
   lock.withLock {
    if(active?.state!=a.state)AuthResult(failure=AuthFailure.CANCELLED)
    else {active=null;if(result.value!=null && a.email!=null && !result.value.email.equals(a.email,ignoreCase=true))AuthResult(failure=AuthFailure.INVALID_CREDENTIAL) else result}
   }
  }catch(cancel:CancellationException){withContext(NonCancellable){cancel(a.state)};throw cancel}
 }
 suspend fun cancel(attemptId:String){lock.withLock{if(active?.state==attemptId)active=null}}
}
