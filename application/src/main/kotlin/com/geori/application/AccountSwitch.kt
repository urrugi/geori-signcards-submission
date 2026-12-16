package com.geori.application
import com.geori.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
class AccountSnapshot(val ownerId:String,val epoch:Long,val progress:Map<WordId,WordProgress>,val revisions:Map<WordId,Long>){init{require(ownerId.isNotBlank() && epoch>=0);require(progress.all{it.key==it.value.wordId});require(revisions.values.all{it>0});require(progress.keys.all{it in revisions})}}
data class AccountPreview(val guestWords:Int,val accountWords:Int)
interface AccountRemote {
 suspend fun load(session:AuthSession):AuthResult<AccountSnapshot>
 suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot>
}
class AccountSwitchService(private val store:StudyUnitOfWork,private val sessions:SessionService,private val remote:AccountRemote){
 private val mutex=Mutex()
 private class Rejected(val failure:AuthFailure):RuntimeException()
 suspend fun preview(session:AuthSession):AuthResult<AccountPreview> = mutex.withLock {
  try{
   val before=store.transact{read()}
   if(before.owner.ownerId!="guest")return@withLock AuthResult(failure=AuthFailure.OWNER_CHANGED)
   val loaded=remote.load(session);val snapshot=loaded.value ?: return@withLock AuthResult(failure=loaded.failure!!)
   if(snapshot.ownerId!=session.ownerId)return@withLock AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)
   val current=store.transact{read()}
   if(current.owner!=before.owner || current.version!=before.version)return@withLock AuthResult(failure=AuthFailure.OWNER_CHANGED)
   AuthResult(AccountPreview(before.progress.size,snapshot.progress.size))
  }catch(c:CancellationException){throw c}catch(_:Exception){AuthResult(failure=AuthFailure.STORAGE)}
 }
 suspend fun activate(session:AuthSession,mergeGuest:Boolean):AuthResult<StudyStore> = mutex.withLock {
  try {
   val before=store.transact{read()}
   if(before.accountAction!=null)return@withLock AuthResult(failure=AuthFailure.OWNER_CHANGED)
   if(before.owner.ownerId!="guest" && before.owner.ownerId!=session.ownerId)return@withLock AuthResult(failure=AuthFailure.OWNER_CHANGED)
   val loaded=remote.load(session);val base=loaded.value ?: return@withLock AuthResult(failure=loaded.failure!!)
   if(base.ownerId!=session.ownerId)return@withLock AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)
   val imported=if(mergeGuest && before.owner.ownerId=="guest" && before.progress.isNotEmpty()) {
    val operations=before.progress.mapValues { (id,p)->UUID.nameUUIDFromBytes("merge:v1:${session.ownerId}:${base.epoch}:${before.owner.progressEpoch}:${id.value}:${p.stage}:${p.lastLearnedAt}:${p.due}:${p.rating}".toByteArray(Charsets.UTF_8)).toString() }
    remote.merge(session,base.epoch,before.progress,operations)
   } else AuthResult(base)
   val snapshot=imported.value ?: return@withLock AuthResult(failure=imported.failure!!)
   if(snapshot.ownerId!=session.ownerId || snapshot.epoch!=base.epoch)return@withLock AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)
   store.transact {
    val current=read()
    if(current.owner!=before.owner || current.version!=before.version)throw Rejected(AuthFailure.OWNER_CHANGED)
    // Reauthentication keeps pending local work. A normal guest transition starts a fresh session.
    val retained=if(current.owner.ownerId==session.ownerId)current else archived(session.ownerId)
    val same=retained?.owner?.progressEpoch==snapshot.epoch
    val protected=if(same)retained!!.outbox.map{it.wordId}.toSet()else emptySet()
    val progress=snapshot.progress.toMutableMap();if(same)for((id,p) in retained!!.progress)if(id in protected)progress[id]=p
    for(id in protected)if(id !in retained!!.progress)progress.remove(id)
    val fences=snapshot.revisions.mapValues{RevisionFence(0,it.value)}.toMutableMap()
    if(same)for((id,f) in retained!!.fences)fences[id]=f.copy(serverRevision=maxOf(f.serverRevision,snapshot.revisions[id]?:0))
    val notices=(if(same)retained!!.announcedBadgeIds else emptySet())+
        (if(mergeGuest && current.owner.ownerId=="guest")current.announcedBadgeIds else emptySet())
    val next=StudyStore(owner=OwnerToken(session.ownerId,snapshot.epoch,Math.addExact(current.owner.generation,1)),version=Math.addExact(current.version,1),progress=progress,fences=fences,outbox=if(same)retained!!.outbox else emptyList(),stamina=current.stamina,announcedBadgeIds=notices)
    val adoption=sessions.adopt(session);if(adoption.failure!=null)throw Rejected(adoption.failure)
    write(next);AuthResult(next)
   }
  }catch(c:CancellationException){throw c}catch(r:Rejected){AuthResult(failure=r.failure)}catch(_:Exception){AuthResult(failure=AuthFailure.STORAGE)}
 }

}
