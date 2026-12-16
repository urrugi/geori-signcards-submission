package com.geori.adapters.remote
import com.geori.application.*
import com.geori.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*
internal object StudyWire {
 fun JsonObject.text(key:String)=getValue(key).jsonPrimitive.let{require(it.isString);it.content}
 fun JsonObject.number(key:String)=getValue(key).jsonPrimitive.let{require(!it.isString);requireNotNull(it.longOrNull)}
 fun snapshot(p:WordProgress)=buildJsonObject{put("stage",p.stage);put("last_studied_at",p.lastLearnedAt.toString());put("due_date",p.due.toString());put("rating",p.rating.name)}
 fun decode(body:String,owner:String):AccountSnapshot {
  val o=Json.parseToJsonElement(body).jsonObject;require(o.text("owner_id")==owner);val epoch=o.number("epoch");val revision=o.number("revision");require(epoch>=0 && revision>=0)
  val progress=linkedMapOf<WordId,WordProgress>();val fences=linkedMapOf<WordId,Long>();val rows=o.getValue("progress").jsonArray;val versions=o.getValue("fences").jsonArray;require(rows.size<=2000 && versions.size<=2000)
  for(element in versions){val f=element.jsonObject;require(f.text("owner_id")==owner);val word=WordId(f.number("word_id").toString());val v=f.number("server_revision");require(v in 1..revision && word !in fences);fences[word]=v}
  for(element in rows){val p=element.jsonObject;require(p.text("owner_id")==owner && p.number("progress_epoch")==epoch);val stage=p.number("stage");require(stage in 0..4);val v=p.number("server_revision");val value=RemoteProgressDto(owner,p.number("word_id").toString(),stage.toInt(),p.text("last_studied_at"),p.text("due_date"),p.text("rating"),v,epoch).toDomain();require(value.wordId !in progress && fences[value.wordId]==v);progress[value.wordId]=value}
  return AccountSnapshot(owner,epoch,progress,fences)
 }
}
class SupabaseAccounts(private val config:SupabaseConfig?,private val http:JsonHttpPort):AccountRemote {
 private suspend fun call(session:AuthSession,path:String,body:JsonObject):AuthResult<AccountSnapshot>{
  val c=config ?: return AuthResult(failure=AuthFailure.NOT_CONFIGURED)
  return try{
   val r=http.execute(JsonHttpRequest("POST",c.url+"/rest/v1/rpc/"+path,mapOf("apikey" to c.publishableKey,"Authorization" to "Bearer "+session.accessToken,"Content-Type" to "application/json"),body.toString()))
   if(r.status in 200..299)AuthResult(StudyWire.decode(r.body,session.ownerId))else AuthResult(failure=when(r.status){401,403->AuthFailure.INVALID_CREDENTIAL;429->AuthFailure.RATE_LIMIT;400,409->AuthFailure.OWNER_CHANGED;else->AuthFailure.SERVER})
  }catch(c:CancellationException){throw c}catch(_:java.io.IOException){AuthResult(failure=AuthFailure.NETWORK)}catch(_:Exception){AuthResult(failure=AuthFailure.SERVER)}
 }
 override suspend fun load(session:AuthSession)=call(session,"load_study_state",buildJsonObject{})
 override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>)=call(session,"merge_guest_progress",buildJsonObject{put("p_epoch",epoch);put("p_items",buildJsonArray{for((id,p)in progress.toSortedMap(compareBy{it.value.toInt()}))add(buildJsonObject{put("operation_id",operations.getValue(id));put("word_id",id.value.toInt());put("snapshot",StudyWire.snapshot(p))})})})
}
