package com.geori.application

import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SyncBoundaryTest {
 private val id=WordId("0");private val b=WordId("1");private val now=Instant.parse("2026-10-21T00:00:00Z")
 private val p=WordProgress(id,1,now,LocalDate.of(2026,10,22),Rating.GOT)
 private val owner=OwnerToken("a")
 private val op=PendingOperation("op",id,1,OperationKind.UPSERT,p)
 private fun initial()=StudyStore(owner=owner,progress=mapOf(id to p),fences=mapOf(id to RevisionFence(1)),outbox=listOf(op))
 private class Vault(var value:AuthSession?):SessionVault{override suspend fun read()=value;override suspend fun write(session:AuthSession?){value=session}}
 private fun session(owner:String="a")=AuthSession(owner,"a@example.com","access","refresh",now.plusSeconds(3600))
 private fun sessions(v:Vault=Vault(session()),refresh:suspend()->AuthResult<AuthSession> = {AuthResult(failure=AuthFailure.EXPIRED)})=SessionService(v,SessionRefreshPort{refresh()}){now}
 private fun remote(load:suspend()->AuthResult<AccountSnapshot>)=object:AccountRemote{
  override suspend fun load(session:AuthSession)=load()
  override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot> = error("not an import")
 }
 @Test fun pendingMaintenanceAndDependenciesPreventNetworkCalls()=runTest {
  for(state in listOf(initial().copy(accountAction=PendingAccountAction("act","a",0,AccountActionKind.DELETE)),initial().copy(outbox=listOf(op.copy(dependsOn="missing"))))){
   val service=ProgressSyncService(MemoryStudyStore(state),sessions(),ProgressSyncRemote{_,_,_->error("must not send")},remote{error("must not load")})
   assertEquals(SyncStep.BLOCKED,service.step())
   if(state.accountAction!=null)assertEquals(SyncStep.BLOCKED,service.pull())
  }
 }
 @Test fun allTransportFailuresKeepPayloadAndUseExplicitRetryPolicy()=runTest {
  for(reason in AuthFailure.entries){
   val db=MemoryStudyStore(initial());val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(failure=reason)})
   val expected=when(reason){AuthFailure.NETWORK,AuthFailure.SERVER,AuthFailure.STORAGE,AuthFailure.RATE_LIMIT->SyncStep.RETRY;AuthFailure.EXPIRED,AuthFailure.INVALID_CREDENTIAL->SyncStep.NEEDS_AUTH;else->SyncStep.BLOCKED}
   assertEquals(expected,service.step(),reason.name);assertEquals(p,db.changes.value.progress[id]);assertEquals("op",db.changes.value.outbox.single().id)
  }
 }
 @Test fun refreshRetriesOnceAndMustStillBelongToOriginalOwner()=runTest {
  val db=MemoryStudyStore(initial());var calls=0
  val service=ProgressSyncService(db,sessions(refresh={AuthResult(session().let{AuthSession(it.ownerId,it.email,"new","r",it.expiresAt)})}),ProgressSyncRemote{s,_,_->calls++;if(calls==1)AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)else{assertEquals("new",s.accessToken);AuthResult(SyncReply(SyncStatus.APPLIED,0,1,p))}})
  assertEquals(SyncStep.PROGRESSED,service.step());assertEquals(2,calls);assertTrue(db.changes.value.outbox.isEmpty())
 }
 @Test fun invalidRepliesCannotAcknowledgeOrErasePendingLearning()=runTest {
  for(reply in listOf(SyncReply(SyncStatus.APPLIED,1,1,p),SyncReply(SyncStatus.APPLIED,0,-1,p),SyncReply(SyncStatus.APPLIED,0,0,p),SyncReply(SyncStatus.APPLIED,0,1,p.copy(wordId=b)),SyncReply(SyncStatus.APPLIED,0,1,null))){
   val db=MemoryStudyStore(initial());val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(reply)})
   assertTrue(service.step() in setOf(SyncStep.BLOCKED,SyncStep.RETRY));assertEquals(p,db.changes.value.progress[id]);assertEquals(1,db.changes.value.outbox.size)
  }
 }
 @Test fun staleEpochNeedsAuthoritativeMatchingSnapshot()=runTest {
  val snapshots=listOf<AuthResult<AccountSnapshot>>(AuthResult(failure=AuthFailure.NETWORK),AuthResult(AccountSnapshot("other",1,emptyMap(),emptyMap())),AuthResult(AccountSnapshot("a",0,emptyMap(),emptyMap())))
  for(snapshot in snapshots){
   val db=MemoryStudyStore(initial());val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(SyncReply(SyncStatus.STALE_EPOCH,1,0,null))},remote{snapshot})
   assertTrue(service.step() in setOf(SyncStep.BLOCKED,SyncStep.RETRY));assertEquals(0,db.changes.value.owner.progressEpoch);assertEquals(p,db.changes.value.progress[id])
  }
  for(epoch in listOf(0L,1L)){
   val db=MemoryStudyStore(initial());assertEquals(SyncStep.BLOCKED,ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(SyncReply(SyncStatus.STALE_EPOCH,epoch,0,null))}).step())
  }
 }
 @Test fun pullChecksGuestCredentialsOwnerAndEpochBeforeAdoption()=runTest {
  val never=ProgressSyncRemote{_,_,_->error("pull never sends")}
  assertEquals(SyncStep.IDLE,ProgressSyncService(MemoryStudyStore(),sessions(),never,remote{error("guest")}).pull())
  assertEquals(SyncStep.IDLE,ProgressSyncService(MemoryStudyStore(initial()),sessions(),never).pull())
  assertEquals(SyncStep.NEEDS_AUTH,ProgressSyncService(MemoryStudyStore(initial()),sessions(Vault(null)),never,remote{error("no session")}).pull())
  assertEquals(SyncStep.NEEDS_AUTH,ProgressSyncService(MemoryStudyStore(initial()),sessions(Vault(session("other"))),never,remote{error("wrong owner")}).pull())
  for(snapshot in listOf(AccountSnapshot("other",2,emptyMap(),emptyMap()),AccountSnapshot("a",0,emptyMap(),emptyMap()))){
   val db=MemoryStudyStore(initial().copy(owner=OwnerToken("a",1)))
   assertEquals(SyncStep.BLOCKED,ProgressSyncService(db,sessions(),never,remote{AuthResult(snapshot)}).pull());assertEquals(p,db.changes.value.progress[id])
  }
 }
 @Test fun pullPreservesPendingTombstoneAndNewerLocalServerFence()=runTest {
  val undo=PendingOperation("undo",id,2,OperationKind.UNDO,null)
  val db=MemoryStudyStore(initial().copy(progress=mapOf(b to p.copy(wordId=b)),outbox=listOf(undo),fences=mapOf(id to RevisionFence(2,4),b to RevisionFence(1,9))))
  val snapshot=AccountSnapshot("a",0,mapOf(id to p),mapOf(id to 5L,b to 8L))
  val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->error("pull only")},remote{AuthResult(snapshot)})
  assertEquals(SyncStep.IDLE,service.pull());assertFalse(id in db.changes.value.progress);assertEquals(p.copy(wordId=b),db.changes.value.progress[b]);assertTrue(service.status.value.verified)
  val version=db.changes.value.version;service.pull();assertEquals(version,db.changes.value.version)
 }
 @Test fun delayedPullCannotWriteIntoNewOwnerOrConfirmItsStatus()=runTest {
  val db=MemoryStudyStore(initial());val gate=CompletableDeferred<Unit>()
  val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->error("pull")},remote{gate.await();AuthResult(AccountSnapshot("a",1,emptyMap(),emptyMap()))})
  val pending=async{service.pull()};runCurrent();db.transact{write(StudyStore(owner=OwnerToken("b")))};gate.complete(Unit)
  assertEquals(SyncStep.IDLE,pending.await());assertEquals("b",db.changes.value.owner.ownerId);assertFalse(service.status.value.verified)
 }
 @Test fun noticesAreOwnerScopedAndOnlyMatchingDismissalClearsThem()=runTest {
  val db=MemoryStudyStore(initial());val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(SyncReply(SyncStatus.CONFLICT,0,2,p.copy(stage=2)))})
  service.step();val notice=service.notice.value!!;assertEquals(SyncNoticeKind.CONFLICT,notice.kind)
  service.dismissNotice(notice.id+1);assertEquals(notice,service.notice.value);service.dismissNotice(notice.id);assertNull(service.notice.value);service.dismissNotice(notice.id)
 }
 @Test fun cancellationIsNotConvertedIntoRetryOrDataLoss()=runTest {
  val db=MemoryStudyStore(initial());val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->awaitCancellation()},remote{awaitCancellation()})
  val step=launch{service.step()};runCurrent();step.cancelAndJoin();assertEquals(p,db.changes.value.progress[id])
  val pull=launch{service.pull()};runCurrent();pull.cancelAndJoin();assertEquals(p,db.changes.value.progress[id])
 }
}
