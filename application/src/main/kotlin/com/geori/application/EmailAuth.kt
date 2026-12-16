package com.geori.application
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
fun interface ElapsedTimePort { fun millis():Long }
interface EmailAuthRemote { suspend fun request(email:String):AuthResult<Unit>;suspend fun verify(email:String,code:String):AuthResult<AuthSession> }
enum class AuthFailure { INVALID_EMAIL,INVALID_CODE,EXPIRED,RATE_LIMIT,NETWORK,SERVER,NOT_CONFIGURED,NO_CREDENTIALS,CANCELLED,INVALID_CREDENTIAL,STORAGE,OWNER_CHANGED }
data class AuthResult<T>(val value:T?=null,val failure:AuthFailure?=null,val retryAfterSeconds:Long?=null) { init { require((value==null)!=(failure==null));require(retryAfterSeconds==null || retryAfterSeconds in 0..31536000) } }
class AuthSession(val ownerId:String,val email:String,val accessToken:String,val refreshToken:String,val expiresAt:Instant) { override fun toString()="AuthSession(REDACTED)" }
class EmailOtpService(private val remote:EmailAuthRemote,private val elapsed:ElapsedTimePort,val codeLength:Int=8) {
 init { require(codeLength in 6..10) }
 private val lock=Mutex()
 private val issued=linkedMapOf<String,Long>()
 private fun normalized(email:String)=email.trim().lowercase(Locale.ROOT)
 private fun valid(email:String)=email.length<=254 && email.matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
 private suspend fun <T> call(block:suspend()->AuthResult<T>):AuthResult<T> = try { block() } catch(cancel:CancellationException){throw cancel} catch(_:Exception){AuthResult(failure=AuthFailure.NETWORK)}
 suspend fun request(email:String):AuthResult<Unit> = lock.withLock {
  val address=normalized(email)
  if(!valid(address))return@withLock AuthResult(failure=AuthFailure.INVALID_EMAIL)
  val now=elapsed.millis()
  if(issued[address]?.let { (now-it).coerceAtLeast(0)<60000 }==true)return@withLock AuthResult(failure=AuthFailure.RATE_LIMIT)
  val result=call { remote.request(address) }
  if(result.failure==null){issued[address]=now;while(issued.size>16)issued.remove(issued.keys.first())}
  result
 }
 suspend fun verify(email:String,code:String):AuthResult<AuthSession> = lock.withLock {
  val address=normalized(email)
  if(!valid(address))return@withLock AuthResult(failure=AuthFailure.INVALID_EMAIL)
  if(!code.matches(Regex("[0-9]{$codeLength}")))return@withLock AuthResult(failure=AuthFailure.INVALID_CODE)
  if(issued[address]?.let { (elapsed.millis()-it).coerceAtLeast(0)>=600000 }==true)return@withLock AuthResult(failure=AuthFailure.EXPIRED)
  val result=call { remote.verify(address,code) }
  if(result.failure==null)issued.remove(address)
  result
 }
}
