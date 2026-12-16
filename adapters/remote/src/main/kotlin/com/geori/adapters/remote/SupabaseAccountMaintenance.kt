package com.geori.adapters.remote
import com.geori.application.*
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*

class SupabaseAccountMaintenance(private val config:SupabaseConfig?,private val http:JsonHttpPort):AccountMaintenanceRemote {
 private suspend fun request(path:String,body:JsonObject,session:AuthSession?=null):AuthResult<JsonHttpResponse>{
  val c=config ?: return AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  return try{
   val headers=mutableMapOf("apikey" to c.publishableKey,"Content-Type" to "application/json");session?.let{headers["Authorization"]="Bearer "+it.accessToken}
   val r=http.execute(JsonHttpRequest("POST",c.url+path,headers,body.toString()))
   if(r.status in 200..299)AuthResult(r)else AuthResult(failure=when(r.status){401->AuthFailure.INVALID_CREDENTIAL;403->AuthFailure.OWNER_CHANGED;404->AuthFailure.NOT_CONFIGURED;429->AuthFailure.RATE_LIMIT;else->AuthFailure.SERVER})
  }catch(c:CancellationException){throw c}catch(_:java.io.IOException){AuthResult(failure=AuthFailure.NETWORK)}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
 override suspend fun reset(session:AuthSession,epoch:Long,operationId:String):AuthResult<Long>{
  val r=request("/rest/v1/rpc/sync_progress",buildJsonObject{put("p_operation_id",operationId);put("p_epoch",epoch);put("p_kind","RESET");put("p_word_id",JsonNull);put("p_snapshot",JsonNull);put("p_expected_revision",JsonNull)},session)
  val response=r.value ?: return AuthResult(failure=r.failure!!)
  return try{with(StudyWire){val o=Json.parseToJsonElement(response.body).jsonObject;val next=o.number("epoch");require(o.text("status") in setOf("RESET","STALE_EPOCH") && next>epoch);AuthResult(next)}}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
 override suspend fun logout(session:AuthSession):AuthResult<Unit>{val r=request("/auth/v1/logout?scope=local",buildJsonObject{},session);return if(r.value!=null)AuthResult(Unit)else AuthResult(failure=r.failure!!)}
 override suspend fun delete(session:AuthSession,operationId:String):AuthResult<Unit>{
  val r=request("/rest/v1/rpc/delete_study_account",buildJsonObject{put("p_operation_id",operationId)},session);val response=r.value ?: return AuthResult(failure=r.failure!!)
  return try{val value=Json.parseToJsonElement(response.body).jsonPrimitive;require(!value.isString && value.booleanOrNull==true);AuthResult(Unit)}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
 override suspend fun deletionConfirmed(operationId:String,ownerId:String):AuthResult<Boolean>{
  val r=request("/rest/v1/rpc/deletion_confirmed",buildJsonObject{put("p_operation_id",operationId);put("p_owner_id",ownerId)});val response=r.value ?: return AuthResult(failure=r.failure!!)
  return try{val value=Json.parseToJsonElement(response.body).jsonPrimitive;require(!value.isString);AuthResult(requireNotNull(value.booleanOrNull))}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
}
