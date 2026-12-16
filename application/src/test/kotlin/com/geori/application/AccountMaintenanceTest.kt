package com.geori.application
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
class AccountMaintenanceTest {
 @Test fun staminaSurvivesResetLogoutAndDeletion()=runTest {
  for(kind in AccountActionKind.entries){
   val stamina=DailyStamina(LocalDate.of(2026,10,21),0);val db=MemoryStudyStore(account().copy(stamina=stamina))
   val remote=Remote().apply{fail=false};val service=AccountMaintenanceService(db,sessions(vault()),remote,ids())
   assertNull(service.begin(kind).failure);assertEquals(stamina,db.changes.value.stamina)
  }
 }
 private val now=Instant.parse("2026-10-21T00:00:00Z");private val id=WordId("0");private val p=WordProgress(id,1,now,LocalDate.parse("2026-10-22"),Rating.GOT)
 private class Vault:SessionVault{var value:AuthSession?=null;var fail=false;var onClear:(()->Unit)?=null;override suspend fun read()=value;override suspend fun write(session:AuthSession?){if(fail)error("disk");value=session;if(session==null)onClear?.invoke()}}
 private class Remote:AccountMaintenanceRemote{var fail=true;var confirmed=false;val resetIds=mutableListOf<String>();override suspend fun reset(session:AuthSession,epoch:Long,operationId:String):AuthResult<Long>{resetIds+=operationId;return if(fail)AuthResult(failure=AuthFailure.NETWORK)else AuthResult(epoch+1)};override suspend fun logout(session:AuthSession):AuthResult<Unit> = if(fail)AuthResult(failure=AuthFailure.NETWORK)else AuthResult(Unit);override suspend fun delete(session:AuthSession,operationId:String):AuthResult<Unit>{confirmed=true;return if(fail)AuthResult(failure=AuthFailure.NETWORK)else AuthResult(Unit)};override suspend fun deletionConfirmed(operationId:String,ownerId:String)=AuthResult(confirmed)}
 private fun sessions(v:Vault)=SessionService(v,SessionRefreshPort{AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)}){now}
 private fun ids()=object:IdGeneratorPort{var n=0;override fun next()="action-${++n}"}
 private fun vault()=Vault().apply{value=AuthSession("account","a@example.com","access","refresh",now.plusSeconds(3600))}
 private fun account()=StudyStore(owner=OwnerToken("account"),version=5,progress=mapOf(id to p),fences=mapOf(id to RevisionFence(2,7)))
 @Test fun resetFailureKeepsDataAndPersistentIntentRetriesSameOperationAfterServiceRestart()=runTest {val db=MemoryStudyStore(account());val v=vault();val r=Remote();val a=AccountMaintenanceService(db,sessions(v),r,ids());assertEquals(AuthFailure.NETWORK,a.begin(AccountActionKind.RESET).failure);assertEquals(p,db.changes.value.progress[id]);val pending=db.changes.value.accountAction!!;r.fail=false;val restarted=AccountMaintenanceService(db,sessions(v),r,ids());assertNull(restarted.resume().failure);assertEquals(listOf(pending.id,pending.id),r.resetIds);val next=db.changes.value;assertTrue(next.progress.isEmpty());assertEquals(1,next.owner.progressEpoch);assertTrue(next.owner.generation>0);assertNull(next.accountAction);assertNotNull(v.value)}
 @Test fun lostDeleteReplyCanBeConfirmedWithoutAnySurvivingTokenAndPurgesOnlyThatOwner()=runTest {val db=MemoryStudyStore(StudyStore(progress=mapOf(id to p)));db.transact{write(account())};val v=vault();val r=Remote();val service=AccountMaintenanceService(db,sessions(v),r,ids());assertEquals(AuthFailure.NETWORK,service.begin(AccountActionKind.DELETE).failure);assertEquals("account",db.changes.value.owner.ownerId);v.value=null;assertNull(AccountMaintenanceService(db,sessions(v),r,ids()).resume().failure);assertEquals("guest",db.changes.value.owner.ownerId);assertEquals(p,db.changes.value.progress[id]);assertNull(db.transact{archived("account")});assertNull(v.value)}
 @Test fun logoutFailureKeepsAccountAndSuccessPreservesItsUnsentWorkInArchive()=runTest {val account=account().copy(outbox=listOf(PendingOperation("op",id,2,OperationKind.UPSERT,p)));val db=MemoryStudyStore(account);val v=vault();val r=Remote();val service=AccountMaintenanceService(db,sessions(v),r,ids());assertEquals(AuthFailure.NETWORK,service.begin(AccountActionKind.LOGOUT).failure);assertEquals(account.progress,db.changes.value.progress);r.fail=false;assertNull(service.resume().failure);assertEquals("guest",db.changes.value.owner.ownerId);assertEquals(account.outbox,db.transact{archived("account")}!!.outbox);assertNull(v.value)}
 @Test fun confirmedDeleteSurvivesVaultOrLocalStorageFailureAndNeverClaimsSuccessEarly()=runTest {val db=MemoryStudyStore(account());val v=vault();v.fail=true;val r=Remote().apply{fail=false};val service=AccountMaintenanceService(db,sessions(v),r,ids());assertEquals(AuthFailure.STORAGE,service.begin(AccountActionKind.DELETE).failure);assertTrue(db.changes.value.accountAction!!.confirmed);assertEquals(p,db.changes.value.progress[id]);v.fail=false;db.failBeforeCommit=true;assertEquals(AuthFailure.STORAGE,service.resume().failure);assertEquals(p,db.changes.value.progress[id]);db.failBeforeCommit=false;assertNull(service.resume().failure);assertEquals("guest",db.changes.value.owner.ownerId)}
 @Test fun confirmedDeleteCanFinishAfterTokenWasClearedButDatabaseCommitFailed()=runTest {
  val db=MemoryStudyStore(account());val v=vault();val r=Remote().apply{fail=false};v.onClear={db.failBeforeCommit=true}
  val service=AccountMaintenanceService(db,sessions(v),r,ids());assertEquals(AuthFailure.STORAGE,service.begin(AccountActionKind.DELETE).failure)
  assertNull(v.value);assertEquals("account",db.changes.value.owner.ownerId);assertTrue(db.changes.value.accountAction!!.confirmed)
  db.failBeforeCommit=false;v.onClear=null;assertNull(service.resume().failure);assertEquals("guest",db.changes.value.owner.ownerId);assertNull(db.changes.value.accountAction)
 }

}
