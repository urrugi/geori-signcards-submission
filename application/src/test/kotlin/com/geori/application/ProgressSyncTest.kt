package com.geori.application
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
class ProgressSyncTest {
 private val now=Instant.parse("2026-10-21T00:00:00Z");private val id=WordId("0");private val p=WordProgress(id,1,now,LocalDate.parse("2026-10-22"),Rating.GOT)
 private val owner=OwnerToken("account")
 private fun state()=StudyStore(owner=owner,version=1,progress=mapOf(id to p),fences=mapOf(id to RevisionFence(1)),outbox=listOf(PendingOperation("op",id,1,OperationKind.UPSERT,p)),stamina=DailyStamina(LocalDate.of(2026,10,21),0))
 private fun sessions()=SessionService(object:SessionVault{override suspend fun read()=AuthSession("account","a@x.com","token","refresh",now.plusSeconds(3600));override suspend fun write(session:AuthSession?){}},SessionRefreshPort{AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)}){now}
 @Test fun transientErrorsKeepInFlightPayloadForSameIdRetry()=runTest {for(reason in listOf(AuthFailure.NETWORK,AuthFailure.RATE_LIMIT,AuthFailure.SERVER)){val db=MemoryStudyStore(state());var sent=0;val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,op->assertEquals("op",op.id);sent++;AuthResult(failure=reason)});assertEquals(SyncStep.RETRY,service.step());assertTrue(db.changes.value.outbox.single().inFlight);assertEquals(p,db.changes.value.progress[id]);assertEquals(SyncStep.RETRY,service.step());assertEquals(2,sent)}}
 @Test fun authOrValidationFailuresPreserveWorkWithoutInfiniteAutomaticRetry()=runTest {for(reason in listOf(AuthFailure.INVALID_CREDENTIAL,AuthFailure.OWNER_CHANGED)){val db=MemoryStudyStore(state());val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(failure=reason)});assertEquals(if(reason==AuthFailure.INVALID_CREDENTIAL)SyncStep.NEEDS_AUTH else SyncStep.BLOCKED,service.step());assertEquals(1,db.changes.value.outbox.size)}}
 @Test fun acknowledgedOperationIsRemovedAndDependentUndoGetsRevision()=runTest {val db=MemoryStudyStore(state().let{it.copy(fences=mapOf(id to RevisionFence(2)),progress=emptyMap(),outbox=it.outbox+PendingOperation("undo",id,2,OperationKind.UNDO,null,dependsOn="op"))});val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,op->assertEquals("op",op.id);AuthResult(SyncReply(SyncStatus.APPLIED,0,7,p))});assertEquals(SyncStep.PROGRESSED,service.step());val next=db.changes.value;assertTrue(next.progress.isEmpty());assertNull(next.outbox.single().dependsOn);assertEquals(7,next.outbox.single().expectedServerRevision)}
 @Test fun guestAndWrongVaultOwnerNeverTransmit()=runTest {for(s in listOf(StudyStore(),state().copy(owner=OwnerToken("other")))){val db=MemoryStudyStore(s);val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->error("must not send")});assertTrue(service.step() in setOf(SyncStep.IDLE,SyncStep.NEEDS_AUTH))}}
 @Test fun delayedAcknowledgementCannotAffectAnotherOwner()=runTest {val db=MemoryStudyStore(state());val gate=CompletableDeferred<Unit>();val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->gate.await();AuthResult(SyncReply(SyncStatus.APPLIED,0,1,p))});val pending=async{service.step()};runCurrent();db.transact{write(StudyStore(owner=OwnerToken("other",generation=1),version=3))};gate.complete(Unit);pending.await();assertEquals("other",db.changes.value.owner.ownerId);assertTrue(db.changes.value.progress.isEmpty())}
 @Test fun laterUpsertDependsOnInflightButNeverSendsUndoCasField()=runTest {
  val newer=p.copy(stage=2,lastLearnedAt=now.plusSeconds(1))
  val db=MemoryStudyStore(state().let{it.copy(progress=mapOf(id to newer),fences=mapOf(id to RevisionFence(2)),outbox=it.outbox+PendingOperation("next",id,2,OperationKind.UPSERT,newer,dependsOn="op"))})
  var calls=0;val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,operation->calls++;if(operation.id=="next"){assertNull(operation.expectedServerRevision);assertNull(operation.dependsOn)};AuthResult(SyncReply(SyncStatus.APPLIED,0,calls.toLong(),operation.progress))})
  assertEquals(SyncStep.PROGRESSED,service.step());assertEquals(SyncStep.PROGRESSED,service.step());assertTrue(db.changes.value.outbox.isEmpty());assertEquals(newer,db.changes.value.progress[id])
 }

 @Test fun retryAfterSurvivesWorkerRecreationAndPreventsEarlyHttpCalls()=runTest {
  val db=MemoryStudyStore(state());var time=now;var calls=0
  val remote=ProgressSyncRemote{_,_,_->calls++;AuthResult<SyncReply>(failure=AuthFailure.RATE_LIMIT,retryAfterSeconds=300)}
  assertEquals(SyncStep.RETRY,ProgressSyncService(db,sessions(),remote){time}.step());assertEquals(1,calls)
  time=now.plusSeconds(299);assertEquals(SyncStep.RETRY,ProgressSyncService(db,sessions(),remote){time}.step());assertEquals(1,calls)
  time=now.plusSeconds(300);ProgressSyncService(db,sessions(),remote){time}.step();assertEquals(2,calls)
 }

 @Test fun undoOfServerRejectedRatingCannotDeleteAnotherDevicesProgress()=runTest {
  val other=p.copy(stage=3,lastLearnedAt=now.plusSeconds(10))
  val db=MemoryStudyStore(state().let{it.copy(progress=emptyMap(),fences=mapOf(id to RevisionFence(2)),outbox=it.outbox+PendingOperation("undo",id,2,OperationKind.UNDO,null,dependsOn="op"))})
  var calls=0;val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->calls++;AuthResult(SyncReply(SyncStatus.SERVER_WINS,0,10,other))})
  assertEquals(SyncStep.PROGRESSED,service.step());assertTrue(db.changes.value.outbox.isEmpty());assertEquals(other,db.changes.value.progress[id]);assertEquals(2,db.changes.value.fences.getValue(id).localVersion);assertEquals(SyncStep.IDLE,service.step());assertEquals(1,calls)
 }

 @Test fun transportMetadataDoesNotInvalidateAnOtherwiseCurrentUserCommand()=runTest {
  val db=MemoryStudyStore(state());val gate=CompletableDeferred<Unit>()
  val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->gate.await();AuthResult(SyncReply(SyncStatus.APPLIED,0,7,p))})
  val pending=async{service.step()};runCurrent();assertEquals(1,db.changes.value.version);gate.complete(Unit);pending.await();assertEquals(1,db.changes.value.version);assertTrue(db.changes.value.outbox.isEmpty())
 }
 @Test fun serverResetRebasesEpochAndInvalidatesOldQueueAndGeneration()=runTest {
  val db=MemoryStudyStore(state());val fresh=p.copy(stage=2)
  val account=object:AccountRemote{override suspend fun load(session:AuthSession)=AuthResult(AccountSnapshot("account",1,mapOf(id to fresh),mapOf(id to 8L)));override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot> = error("must not import old progress")}
  val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(SyncReply(SyncStatus.STALE_EPOCH,1,0,null))},account)
  assertEquals(SyncStep.PROGRESSED,service.step());val next=db.changes.value;assertEquals(1,next.owner.progressEpoch);assertEquals(1,next.owner.generation);assertEquals(fresh,next.progress[id]);assertTrue(next.outbox.isEmpty());assertNull(next.session);assertEquals(state().stamina,next.stamina)
 }
 @Test fun serverRejectedFutureTimestampDoesNotPermanentlyBlockLaterLearning()=runTest {
  val db=MemoryStudyStore(state());val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(SyncReply(SyncStatus.CLOCK_SKEW,0,0,null))})
  assertEquals(SyncStep.PROGRESSED,service.step());assertTrue(db.changes.value.outbox.isEmpty());assertTrue(db.changes.value.progress.isEmpty());assertEquals(1,db.changes.value.fences.getValue(id).localVersion)
 }

 @Test fun rejectedRatingCannotLeaveUndoArmedAgainstWinner()=runTest {
  val business=StudyBusinessState(listOf(id),listOf(id),StudyMode.LEARN,null,mapOf(id to 0),revealed=true)
  val db=MemoryStudyStore(state().copy(undo=UndoBusinessSnapshot("session",business,id,null)))
  val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(SyncReply(SyncStatus.SERVER_WINS,0,10,p.copy(stage=3)))})
  service.step();assertNull(db.changes.value.undo)
 }

 @Test fun historicalAcknowledgementIsFollowedByAuthoritativePullAfterProtectedOutboxDrains()=runTest {
  val winner=p.copy(stage=3,lastLearnedAt=now.plusSeconds(10))
  val business=StudyBusinessState(listOf(id),listOf(id),StudyMode.LEARN,null,mapOf(id to 0),revealed=true)
  val db=MemoryStudyStore(state().copy(fences=mapOf(id to RevisionFence(1,10)),undo=UndoBusinessSnapshot("session",business,id,null)))
  val accounts=object:AccountRemote{override suspend fun load(session:AuthSession)=AuthResult(AccountSnapshot("account",0,mapOf(id to winner),mapOf(id to 10L)));override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot> = error("not import")}
  val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(SyncReply(SyncStatus.APPLIED,0,7,p))},accounts)
  service.step();assertTrue(db.changes.value.outbox.isEmpty());service.pull();assertEquals(winner,db.changes.value.progress[id]);assertEquals(10,db.changes.value.fences.getValue(id).serverRevision);assertNull(db.changes.value.undo)
 }

 @Test fun equalSnapshotServerWinsDoesNotFalselyClaimAnotherDeviceChangedIt()=runTest {
  val db=MemoryStudyStore(state());val service=ProgressSyncService(db,sessions(),ProgressSyncRemote{_,_,_->AuthResult(SyncReply(SyncStatus.SERVER_WINS,0,7,p))})
  service.step();assertNull(service.notice.value)
 }

}
