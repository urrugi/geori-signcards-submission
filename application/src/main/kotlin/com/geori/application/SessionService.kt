package com.geori.application
import java.time.Instant
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.CancellationException
interface SessionVault { suspend fun read():AuthSession?; suspend fun write(session:AuthSession?) }
fun interface SessionRefreshPort { suspend fun refresh(refreshToken:String):AuthResult<AuthSession> }
class SessionService(private val vault:SessionVault,private val remote:SessionRefreshPort,private val now:()->Instant) {
 private val lock=Mutex()
 private suspend fun <T> safely(block:suspend()->AuthResult<T>):AuthResult<T> = try{block()}catch(c:CancellationException){throw c}catch(_:Exception){AuthResult(failure=AuthFailure.STORAGE)}
 suspend fun adopt(session:AuthSession):AuthResult<Unit> = lock.withLock { safely {
  if(session.expiresAt<=now())AuthResult(failure=AuthFailure.EXPIRED) else {vault.write(session);AuthResult(Unit)}
 } }
 suspend fun identity():String? = lock.withLock { vault.read()?.ownerId }
 suspend fun grant(rejectedToken:String?=null):AuthResult<AuthSession> = lock.withLock { safely {
  val current=vault.read() ?: return@safely AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)
  if(current.expiresAt>now().plusSeconds(60) && current.accessToken!=rejectedToken)return@safely AuthResult(current)
  val result=try{remote.refresh(current.refreshToken)}catch(c:CancellationException){throw c}catch(_:Exception){AuthResult(failure=AuthFailure.NETWORK)}
  val renewed=result.value
  if(renewed!=null) {
   if(renewed.ownerId!=current.ownerId || renewed.expiresAt<=now()){vault.write(null);AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)}
   else {vault.write(renewed);AuthResult(renewed)}
  } else {if(result.failure==AuthFailure.INVALID_CREDENTIAL || result.failure==AuthFailure.EXPIRED)vault.write(null);result}
 } }
 suspend fun clear(ownerId:String?=null):AuthResult<Unit> = lock.withLock { safely {
  val current=if(ownerId!=null)vault.read()else null
  if(current!=null && current.ownerId!=ownerId)AuthResult(failure=AuthFailure.OWNER_CHANGED)else{vault.write(null);AuthResult(Unit)}
 } }
}
