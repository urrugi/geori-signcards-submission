package com.geori.application
import com.geori.domain.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.CancellationException

enum class AccountActionKind { RESET, LOGOUT, DELETE }
data class PendingAccountAction(val id:String,val ownerId:String,val epoch:Long,val kind:AccountActionKind,val confirmed:Boolean=false,val confirmedEpoch:Long?=null){init{require(id.isNotBlank() && ownerId!="guest" && ownerId.isNotBlank() && epoch>=0);require(confirmedEpoch==null || confirmedEpoch>epoch);require(kind==AccountActionKind.RESET || confirmedEpoch==null);require(!confirmed || kind!=AccountActionKind.RESET || confirmedEpoch!=null)}}
interface AccountMaintenanceRemote {
 suspend fun reset(session:AuthSession,epoch:Long,operationId:String):AuthResult<Long>
 suspend fun logout(session:AuthSession):AuthResult<Unit>
 suspend fun delete(session:AuthSession,operationId:String):AuthResult<Unit>
 suspend fun deletionConfirmed(operationId:String,ownerId:String):AuthResult<Boolean>
}
class AccountMaintenanceService(private val store:StudyUnitOfWork,private val sessions:SessionService,private val remote:AccountMaintenanceRemote,private val ids:IdGeneratorPort){
 private val mutex=Mutex()
 private class Rejected(val failure:AuthFailure):RuntimeException()
 private suspend fun safe(block:suspend()->AuthResult<Unit>):AuthResult<Unit> = try{block()}catch(c:CancellationException){throw c}catch(r:Rejected){AuthResult(failure=r.failure)}catch(_:Exception){AuthResult(failure=AuthFailure.STORAGE)}
 suspend fun begin(kind:AccountActionKind):AuthResult<Unit> = mutex.withLock {safe {
  store.transact {
   val current=read()
   if(current.owner.ownerId=="guest")throw Rejected(AuthFailure.INVALID_CREDENTIAL)
   if(current.accountAction!=null && current.accountAction.kind!=kind)throw Rejected(AuthFailure.OWNER_CHANGED)
   if(current.accountAction==null)write(current.copy(owner=current.owner.copy(generation=Math.addExact(current.owner.generation,1)),version=Math.addExact(current.version,1),accountAction=PendingAccountAction(ids.next(),current.owner.ownerId,current.owner.progressEpoch,kind)))
  }
  resumeLocked()
 } }
 suspend fun resume():AuthResult<Unit> = mutex.withLock {safe{resumeLocked()}}
 suspend fun reauthenticate(session:AuthSession):AuthResult<Unit> = mutex.withLock {safe {
  val current=store.transact{read()}
  if(current.accountAction?.ownerId!=session.ownerId || current.owner.ownerId!=session.ownerId)return@safe AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)
  val saved=sessions.adopt(session)
  if(saved.failure!=null)saved else resumeLocked()
 } }
 private suspend fun resumeLocked():AuthResult<Unit> {
  val initial=store.transact{read()};var action=initial.accountAction ?: return AuthResult(Unit)
  if(!action.confirmed){
   var confirmedEpoch:Long?=null
   var receipt=false
   if(action.kind==AccountActionKind.DELETE){val result=remote.deletionConfirmed(action.id,action.ownerId);if(result.failure!=null)return AuthResult(failure=result.failure);receipt=result.value==true}
   if(!receipt){
    val granted=sessions.grant();val session=granted.value
    if(session==null){if(action.kind!=AccountActionKind.LOGOUT || granted.failure !in setOf(AuthFailure.INVALID_CREDENTIAL,AuthFailure.EXPIRED))return AuthResult(failure=granted.failure!!)}
    else {
     if(session.ownerId!=action.ownerId)return AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)
     when(action.kind){
      AccountActionKind.RESET->{val result=remote.reset(session,action.epoch,action.id);val epoch=result.value ?: return AuthResult(failure=result.failure!!);if(epoch<=action.epoch)return AuthResult(failure=AuthFailure.SERVER);confirmedEpoch=epoch}
      AccountActionKind.LOGOUT->{val result=remote.logout(session);if(result.failure!=null && result.failure!=AuthFailure.INVALID_CREDENTIAL)return AuthResult(failure=result.failure)}
      AccountActionKind.DELETE->{val result=remote.delete(session,action.id);if(result.failure!=null)return result}
     }
    }
   }
   action=action.copy(confirmed=true,confirmedEpoch=confirmedEpoch)
   store.transact {val current=read();if(current.accountAction?.id!=action.id || current.owner.ownerId!=action.ownerId)throw Rejected(AuthFailure.OWNER_CHANGED);write(current.copy(accountAction=action))}
  }
  store.transact {
   val current=read()
   if(current.accountAction?.id!=action.id || current.owner.ownerId!=action.ownerId)throw Rejected(AuthFailure.OWNER_CHANGED)
   if(action.kind==AccountActionKind.RESET){
    val epoch=action.confirmedEpoch ?: throw Rejected(AuthFailure.SERVER)
    write(StudyStore(owner=current.owner.copy(progressEpoch=epoch,generation=Math.addExact(current.owner.generation,1)),version=Math.addExact(current.version,1),stamina=current.stamina))
   }else{
    val cleared=sessions.clear(action.ownerId);if(cleared.failure!=null)throw Rejected(cleared.failure)
    val guest=archived("guest") ?: StudyStore()
    val next=guest.copy(owner=OwnerToken("guest",guest.owner.progressEpoch,Math.addExact(current.owner.generation,1)),version=Math.addExact(current.version,1),session=null,undo=null,recentCommands=emptyList(),accountAction=null,stamina=current.stamina)
    if(action.kind==AccountActionKind.DELETE)deleteOwner(action.ownerId)
    write(next)
   }
  }
  return AuthResult(Unit)
 }

}
