package com.geori.adapters.remote
import com.geori.application.*
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*

class SupabaseGoogleAuth(private val config:SupabaseConfig?,private val http:JsonHttpPort,private val now:()->Instant):GoogleAuthRemote {
 override suspend fun exchange(idToken:String,rawNonce:String):AuthResult<AuthSession> {
  val settings=config ?: return AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  if(idToken.isBlank() || rawNonce.isBlank())return AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)
  return try {
   val body=buildJsonObject {put("provider","google");put("id_token",idToken);put("nonce",rawNonce)}
   val result=http.execute(JsonHttpRequest("POST",settings.url+"/auth/v1/token?grant_type=id_token",mapOf("apikey" to settings.publishableKey,"Content-Type" to "application/json"),body.toString()))
   if(result.status in 200..299)AuthResult(SupabaseEmailAuth(settings,http,now).session(result.body,null))
   else {
    val code=runCatching{Json.parseToJsonElement(result.body).jsonObject["error_code"]?.jsonPrimitive?.content}.getOrNull()
    AuthResult(failure=when {result.status==429->AuthFailure.RATE_LIMIT;code in listOf("provider_disabled","provider_not_enabled")->AuthFailure.NOT_CONFIGURED;result.status in 400..499->AuthFailure.INVALID_CREDENTIAL;else->AuthFailure.SERVER})
   }
  }catch(cancel:CancellationException){throw cancel}catch(_:java.io.IOException){AuthResult(failure=AuthFailure.NETWORK)}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
}
