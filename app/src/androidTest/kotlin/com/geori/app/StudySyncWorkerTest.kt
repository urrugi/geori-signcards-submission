package com.geori.app
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.*
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
class StudySyncWorkerTest {
 @Test fun injectedWorkerRetriesTransientAndStopsPermanentFailuresWithoutDroppingOutbox()=runBlocking {
  val context=InstrumentationRegistry.getInstrumentation().targetContext;val now=Instant.parse("2026-10-21T00:00:00Z");val id=WordId("0");val p=WordProgress(id,1,now,LocalDate.parse("2026-10-22"),Rating.GOT)
  for((failure,expected) in listOf(AuthFailure.NETWORK to ListenableWorker.Result.retry(),AuthFailure.OWNER_CHANGED to ListenableWorker.Result.failure())){
   val store=MemoryStudyStore(StudyStore(owner=OwnerToken("account"),progress=mapOf(id to p),fences=mapOf(id to RevisionFence(1)),outbox=listOf(PendingOperation("op",id,1,OperationKind.UPSERT,p))))
   val session=SessionService(object:SessionVault{override suspend fun read()=AuthSession("account","a@example.com","access","refresh",now.plusSeconds(3600));override suspend fun write(session:AuthSession?){}},SessionRefreshPort{error("unused")}){now}
   val sync=ProgressSyncService(store,session,ProgressSyncRemote{_,_,_->AuthResult(failure=failure)})
   val worker=TestListenableWorkerBuilder<StudySyncWorker>(context).setWorkerFactory(StudyWorkerFactory(sync)).build()
   assertEquals(expected,worker.doWork());assertEquals(1,store.changes.value.outbox.size);assertEquals(p,store.changes.value.progress[id])
  }
 }
 @Test fun emptyOutboxStillPullsOtherDeviceChangesAndReportsVerifiedSnapshot()=runBlocking {
  val context=InstrumentationRegistry.getInstrumentation().targetContext;val now=Instant.parse("2026-10-21T00:00:00Z");val id=WordId("0")
  val p=WordProgress(id,2,now,LocalDate.parse("2026-10-24"),Rating.GOT)
  val store=MemoryStudyStore(StudyStore(owner=OwnerToken("account")))
  val sessions=SessionService(object:SessionVault{override suspend fun read()=AuthSession("account","a@example.com","access","refresh",now.plusSeconds(3600));override suspend fun write(session:AuthSession?){}},SessionRefreshPort{error("unused")}){now}
  var loads=0
  val accounts=object:AccountRemote{override suspend fun load(session:AuthSession):AuthResult<AccountSnapshot>{loads++;return AuthResult(AccountSnapshot("account",0,mapOf(id to p),mapOf(id to 7L)))};override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot> = error("no merge")}
  val sync=ProgressSyncService(store,sessions,ProgressSyncRemote{_,_,_->error("no local upload")},accounts)
  val worker=TestListenableWorkerBuilder<StudySyncWorker>(context).setWorkerFactory(StudyWorkerFactory(sync)).build()
  assertEquals(ListenableWorker.Result.success(),worker.doWork());assertEquals(1,loads);assertEquals(p,store.changes.value.progress[id]);assertTrue(sync.status.value.verified)
 }
}
