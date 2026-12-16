package com.geori.adapters.remote
import com.geori.application.*
import com.geori.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*
class SupabaseProgressSync(private val config:SupabaseConfig?,private val http:JsonHttpPort):ProgressSyncRemote {
 override suspend fun send(session:AuthSession,owner:OwnerToken,operation:PendingOperation):AuthResult<SyncReply> {
  val c=config ?: return AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  if(owner.ownerId!=session.ownerId)return AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)
  return try{
   val body=buildJsonObject{put("p_operation_id",operation.id);put("p_epoch",owner.progressEpoch);put("p_kind",operation.kind.name);put("p_word_id",operation.wordId.value.toInt());put("p_snapshot",operation.progress?.let(StudyWire::snapshot)?:JsonNull);put("p_expected_revision",operation.expectedServerRevision?.let(::JsonPrimitive)?:JsonNull)}
   val r=http.execute(JsonHttpRequest("POST",c.url+"/rest/v1/rpc/sync_progress",mapOf("apikey" to c.publishableKey,"Authorization" to "Bearer "+session.accessToken,"Content-Type" to "application/json"),body.toString()))
   if(r.status !in 200..299)return AuthResult(failure=when(r.status){401->AuthFailure.INVALID_CREDENTIAL;403,400,409,422->AuthFailure.OWNER_CHANGED;429->AuthFailure.RATE_LIMIT;else->AuthFailure.SERVER},retryAfterSeconds=r.retryAfterSeconds)
   val o=Json.parseToJsonElement(r.body).jsonObject
   with(StudyWire){
    val status=SyncStatus.valueOf(o.text("status"));val epoch=o.number("epoch");val revision=o.number("revision");require(epoch>=0 && revision>=0)
    val p=o.getValue("progress").takeUnless{it==JsonNull}?.jsonObject
    val progress=p?.let{require(it.text("owner_id")==session.ownerId && it.number("progress_epoch")==epoch);val stage=it.number("stage");require(stage in 0..4);val rowRevision=it.number("server_revision");require(rowRevision in 1..revision);RemoteProgressDto(it.text("owner_id"),it.number("word_id").toString(),stage.toInt(),it.text("last_studied_at"),it.text("due_date"),it.text("rating"),rowRevision,epoch).toDomain()}
    require(progress==null || progress.wordId==operation.wordId)
    AuthResult(SyncReply(status,epoch,revision,progress))
   }
  }catch(c:CancellationException){throw c}catch(_:java.io.IOException){AuthResult(failure=AuthFailure.NETWORK)}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
}
