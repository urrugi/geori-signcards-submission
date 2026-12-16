package com.geori.application
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
fun interface AuthEntropyPort {fun next():String}
fun interface GoogleAuthRemote {suspend fun exchange(idToken:String,rawNonce:String):AuthResult<AuthSession>}
class GoogleChallenge(val attemptId:String,val hashedNonce:String)
sealed interface GoogleCredentialResult {class Token(val value:String):GoogleCredentialResult {override fun toString()="GoogleToken(REDACTED)"};data object Cancelled:GoogleCredentialResult;data object Unavailable:GoogleCredentialResult;data object NotConfigured:GoogleCredentialResult;data object Failed:GoogleCredentialResult}
fun interface GoogleCredentialPort {suspend fun request(hashedNonce:String):GoogleCredentialResult}
class GoogleSignInService(private val remote:GoogleAuthRemote,private val entropy:AuthEntropyPort,private val elapsed:ElapsedTimePort,private val enabled:Boolean){
 private data class Attempt(val id:String,val raw:String,val started:Long,val used:Boolean=false)
 private val lock=Mutex();private var active:Attempt?=null
 suspend fun start():AuthResult<GoogleChallenge> = lock.withLock {
  if(!enabled)return@withLock AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  val raw=entropy.next();val id=entropy.next();require(raw.isNotBlank() && id.isNotBlank())
  active=Attempt(id,raw,elapsed.millis())
  val hash=MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
  AuthResult(GoogleChallenge(id,hash))
 }
 suspend fun complete(attemptId:String,token:String):AuthResult<AuthSession> {
  var failure:AuthFailure?=null
  val attempt=lock.withLock {
   val candidate=active
   when {
    candidate==null || candidate.id!=attemptId || candidate.used->{failure=AuthFailure.CANCELLED;null}
    (elapsed.millis()-candidate.started).coerceAtLeast(0)>=300000->{active=null;failure=AuthFailure.EXPIRED;null}
    token.isBlank() || token.length>16384->{active=null;failure=AuthFailure.INVALID_CREDENTIAL;null}
    else->{active=candidate.copy(used=true);candidate}
   }
  } ?: return AuthResult(failure=requireNotNull(failure))
  return try {
   val result=try {remote.exchange(token,attempt.raw)}catch(cancel:CancellationException){throw cancel}catch(_:Exception){AuthResult<AuthSession>(failure=AuthFailure.NETWORK)}
   lock.withLock {
    if(active?.id!=attempt.id)AuthResult(failure=AuthFailure.CANCELLED) else {active=null;result}
   }
  }catch(cancel:CancellationException){
   withContext(NonCancellable){cancel(attempt.id)};throw cancel
  }
 }
 suspend fun cancel(attemptId:String){lock.withLock{if(active?.id==attemptId)active=null}}
}
