package com.geori.adapters.remote
import com.geori.application.*
import java.net.URLEncoder
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*

class SupabaseBrowserAuth(private val config:SupabaseConfig?,private val http:JsonHttpPort,private val now:()->Instant,private val appleEnabled:Boolean):BrowserAuthRemote {
 private fun encoded(value:String)=URLEncoder.encode(value,"UTF-8")
 override fun appleAuthorizationUrl(redirect:String,challenge:String):String? {
  val settings=config ?: return null
  if(!appleEnabled)return null
  return settings.url+"/auth/v1/authorize?provider=apple&redirect_to="+encoded(redirect)+"&code_challenge="+encoded(challenge)+"&code_challenge_method=s256"
 }
 private suspend fun send(path:String,body:JsonObject):JsonHttpResponse {
  val settings=requireNotNull(config)
  return http.execute(JsonHttpRequest("POST",settings.url+"/auth/v1/"+path,mapOf("apikey" to settings.publishableKey,"Content-Type" to "application/json"),body.toString()))
 }
 private fun error(response:JsonHttpResponse):AuthFailure {
  val code=runCatching{Json.parseToJsonElement(response.body).jsonObject["error_code"]?.jsonPrimitive?.content}.getOrNull()
  return when {response.status==429->AuthFailure.RATE_LIMIT;code=="otp_expired"->AuthFailure.EXPIRED;code in setOf("provider_disabled","provider_not_enabled","email_provider_disabled")->AuthFailure.NOT_CONFIGURED;response.status in 400..499->AuthFailure.INVALID_CREDENTIAL;else->AuthFailure.SERVER}
 }
 override suspend fun requestEmailLink(email:String,redirect:String,challenge:String):AuthResult<Unit> {
  if(config==null)return AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  return try {
   val result=send("otp?redirect_to="+encoded(redirect),buildJsonObject{put("email",email);put("create_user",true);put("code_challenge",challenge);put("code_challenge_method","s256")})
   if(result.status in 200..299)AuthResult(Unit) else AuthResult(failure=error(result))
  }catch(cancel:CancellationException){throw cancel}catch(_:java.io.IOException){AuthResult(failure=AuthFailure.NETWORK)}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
 override suspend fun exchange(code:String,verifier:String):AuthResult<AuthSession> {
  val settings=config ?: return AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  return try {
   val result=send("token?grant_type=pkce",buildJsonObject{put("auth_code",code);put("code_verifier",verifier)})
   if(result.status in 200..299)AuthResult(SupabaseEmailAuth(settings,http,now).session(result.body,null)) else AuthResult(failure=error(result))
  }catch(cancel:CancellationException){throw cancel}catch(_:java.io.IOException){AuthResult(failure=AuthFailure.NETWORK)}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
}
