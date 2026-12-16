package com.geori.application
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.Instant
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountPreviewBoundaryTest {
 private val session=AuthSession("a","a@example.com","access","refresh",Instant.MAX)
 private fun service(db:MemoryStudyStore,load:suspend()->AuthResult<AccountSnapshot>):AccountSwitchService {
  val vault=object:SessionVault{override suspend fun read():AuthSession?=null;override suspend fun write(session:AuthSession?){}}
  return AccountSwitchService(db,SessionService(vault,SessionRefreshPort{error("unused")}){Instant.EPOCH},object:AccountRemote{
   override suspend fun load(session:AuthSession)=load()
   override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot> = error("unused")
  })
 }
 @Test fun previewDoesNotLoadForAnAlreadyActiveAccount()=runTest {
  val db=MemoryStudyStore(StudyStore(owner=OwnerToken("a")))
  assertEquals(AuthFailure.OWNER_CHANGED,service(db){error("must not load")}.preview(session).failure)
 }
 @Test fun previewFailureAndCancellationNeverAdoptOrChangeLocalData()=runTest {
  val db=MemoryStudyStore();val initial=db.changes.value
  assertEquals(AuthFailure.NETWORK,service(db){AuthResult(failure=AuthFailure.NETWORK)}.preview(session).failure)
  assertEquals(AuthFailure.STORAGE,service(db){error("transport crashed")}.preview(session).failure)
  val task=launch{service(db){awaitCancellation()}.preview(session)};runCurrent();task.cancelAndJoin();assertEquals(initial,db.changes.value)
 }
 @Test fun previewRejectsChangesInEitherOwnerOrVersionWhileLoading()=runTest {
  for(changeOwner in listOf(false,true)){
   val db=MemoryStudyStore();val gate=CompletableDeferred<Unit>()
   val s=service(db){gate.await();AuthResult(AccountSnapshot("a",0,emptyMap(),emptyMap()))}
   val task=async{s.preview(session)};runCurrent()
   db.transact{write(if(changeOwner)StudyStore(owner=OwnerToken("b"))else read().copy(version=1))}
   gate.complete(Unit);assertEquals(AuthFailure.OWNER_CHANGED,task.await().failure)
  }
 }
 @Test fun activationCannotReplacePendingMaintenanceOrAnotherAccount()=runTest {
  for(initial in listOf(StudyStore(owner=OwnerToken("b")),StudyStore(owner=OwnerToken("a"),accountAction=PendingAccountAction("op","a",0,AccountActionKind.RESET)))){
   val db=MemoryStudyStore(initial);assertEquals(AuthFailure.OWNER_CHANGED,service(db){error("must not load")}.activate(session,false).failure);assertEquals(initial,db.changes.value)
  }
 }
}
