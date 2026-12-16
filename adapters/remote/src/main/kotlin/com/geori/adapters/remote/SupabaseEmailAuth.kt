package com.geori.adapters.remote

import com.geori.application.*
import java.time.Instant
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*

class SupabaseEmailAuth(private val config:SupabaseConfig?,private val http:JsonHttpPort,private val now:()->Instant):EmailAuthRemote {
 private suspend fun send(path:String,body:JsonObject):JsonHttpResponse {
  val settings=requireNotNull(config)
  return http.execute(JsonHttpRequest("POST",settings.url+"/auth/v1/"+path,mapOf("apikey" to settings.publishableKey,"Content-Type" to "application/json"),body.toString()))
 }
 private fun error(response:JsonHttpResponse,verification:Boolean):AuthFailure {
  if(response.status==429)return AuthFailure.RATE_LIMIT
  if(response.status>=500 || response.status in 300..399)return AuthFailure.SERVER
  val code=runCatching { Json.parseToJsonElement(response.body).jsonObject["error_code"]?.jsonPrimitive?.content }.getOrNull()
  return when(code){
   "otp_expired"->AuthFailure.EXPIRED
   "over_email_send_rate_limit","over_request_rate_limit"->AuthFailure.RATE_LIMIT
   "email_provider_disabled","otp_disabled"->AuthFailure.NOT_CONFIGURED
   else->if(verification && response.status in 400..499)AuthFailure.INVALID_CODE else AuthFailure.SERVER
  }
 }
 override suspend fun request(email:String):AuthResult<Unit> {
  if(config==null)return AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  return try {
   val response=send("otp",buildJsonObject{put("email",email);put("create_user",true)})
   if(response.status in 200..299)AuthResult(Unit) else AuthResult(failure=error(response,false))
  }catch(cancel:CancellationException){throw cancel}catch(_:java.io.IOException){AuthResult(failure=AuthFailure.NETWORK)}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
 private fun JsonObject.string(key:String)=getValue(key).jsonPrimitive.let { require(it.isString);it.content.also { value->require(value.isNotBlank()) } }
 private fun JsonObject.number(key:String)=getValue(key).jsonPrimitive.let { require(!it.isString);requireNotNull(it.longOrNull) }
 internal fun session(body:String,email:String?):AuthSession {
  val json=Json.parseToJsonElement(body).jsonObject
  require(json.string("token_type").lowercase(Locale.ROOT)=="bearer")
  val user=json.getValue("user").jsonObject
  val id=user.string("id");require(UUID.fromString(id).toString()==id.lowercase(Locale.ROOT))
  val address=user.string("email");require(email==null || address.equals(email,ignoreCase=true))
  val instant=now()
  val expires=if("expires_at" in json)Instant.ofEpochSecond(json.number("expires_at")) else instant.plusSeconds(json.number("expires_in"))
  require(expires>instant)
  return AuthSession(id,address,json.string("access_token"),json.string("refresh_token"),expires)
 }
 override suspend fun verify(email:String,code:String):AuthResult<AuthSession> {
  if(config==null)return AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  return try {
   val response=send("verify",buildJsonObject{put("type","email");put("email",email);put("token",code)})
   if(response.status in 200..299)AuthResult(session(response.body,email)) else AuthResult(failure=error(response,true))
  }catch(cancel:CancellationException){throw cancel}catch(_:java.io.IOException){AuthResult(failure=AuthFailure.NETWORK)}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
}
