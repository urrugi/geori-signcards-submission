package com.geori.adapters.remote
import com.geori.application.*
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*
class SupabaseSessionRefresh(private val config:SupabaseConfig?,private val http:JsonHttpPort,private val now:()->Instant):SessionRefreshPort {
 override suspend fun refresh(refreshToken:String):AuthResult<AuthSession> {
  val c=config ?: return AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  return try {
   val r=http.execute(JsonHttpRequest("POST",c.url+"/auth/v1/token?grant_type=refresh_token",mapOf("apikey" to c.publishableKey,"Content-Type" to "application/json"),buildJsonObject{put("refresh_token",refreshToken)}.toString()))
   if(r.status in 200..299)AuthResult(SupabaseEmailAuth(c,http,now).session(r.body,null))
   else AuthResult(failure=when {r.status==429->AuthFailure.RATE_LIMIT;r.status>=500->AuthFailure.SERVER;r.status in 400..499->AuthFailure.INVALID_CREDENTIAL;else->AuthFailure.SERVER})
  }catch(c:CancellationException){throw c}catch(_:java.io.IOException){AuthResult(failure=AuthFailure.NETWORK)}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
}
