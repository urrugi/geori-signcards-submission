package com.geori.application
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.Instant
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountRecoveryBoundaryTest {
 private val now=Instant.parse("2026-10-21T00:00:00Z")
 private fun session(owner:String="a",expires:Instant=Instant.MAX)=AuthSession(owner,"a@example.com","access","refresh",expires)
 private class Fixture {
  val db=MemoryStudyStore(StudyStore(owner=OwnerToken("a")))
  var value:AuthSession?=AuthSession("a","a@example.com","access","refresh",Instant.MAX)
  var failWrite=false;var receipt:AuthResult<Boolean> = AuthResult(false);var reset:AuthResult<Long> = AuthResult(1L)
  var response:AuthResult<Unit> = AuthResult(Unit);var calls=0;var hook:suspend()->Unit = {}
  val sessions=SessionService(object:SessionVault{override suspend fun read()=value;override suspend fun write(session:AuthSession?){if(failWrite)error("vault");value=session}},SessionRefreshPort{AuthResult(failure=AuthFailure.EXPIRED)}){Instant.parse("2026-10-21T00:00:00Z")}
  val remote=object:AccountMaintenanceRemote{
   override suspend fun reset(session:AuthSession,epoch:Long,operationId:String):AuthResult<Long>{calls++;hook();return reset}
   override suspend fun logout(session:AuthSession):AuthResult<Unit>{calls++;hook();return response}
   override suspend fun delete(session:AuthSession,operationId:String):AuthResult<Unit>{calls++;hook();return response}
   override suspend fun deletionConfirmed(operationId:String,ownerId:String)=receipt
  }
  var n=0;val service=AccountMaintenanceService(db,sessions,remote,object:IdGeneratorPort{override fun next()="action-${++n}"})
 }
 @Test fun guestAndConflictingMaintenanceCannotCreateOrReplaceAnIntent()=runTest {
  val f=Fixture();f.db.transact{write(StudyStore())}
  assertEquals(AuthFailure.INVALID_CREDENTIAL,f.service.begin(AccountActionKind.RESET).failure);assertNull(f.db.changes.value.accountAction)
  f.db.transact{write(StudyStore(owner=OwnerToken("a"),accountAction=PendingAccountAction("existing","a",0,AccountActionKind.DELETE)))}
  assertEquals(AuthFailure.OWNER_CHANGED,f.service.begin(AccountActionKind.RESET).failure);assertEquals("existing",f.db.changes.value.accountAction!!.id)
 }
 @Test fun resumeWithoutIntentIsNoOpAndReauthenticationRequiresBothOwnerChecks()=runTest {
  val f=Fixture();assertNull(f.service.resume().failure);assertEquals(0,f.calls)
  assertEquals(AuthFailure.INVALID_CREDENTIAL,f.service.reauthenticate(session()).failure)
  f.db.transact{write(read().copy(accountAction=PendingAccountAction("op","a",0,AccountActionKind.RESET)))}
  assertEquals(AuthFailure.INVALID_CREDENTIAL,f.service.reauthenticate(session("b")).failure)
  f.failWrite=true;assertEquals(AuthFailure.STORAGE,f.service.reauthenticate(session()).failure)
  f.failWrite=false;assertEquals(AuthFailure.EXPIRED,f.service.reauthenticate(session(expires=now)).failure)
  assertNull(f.service.reauthenticate(session()).failure);assertEquals(1,f.db.changes.value.owner.progressEpoch)
 }
 @Test fun deleteReceiptFailureAndMissingOrWrongTokenKeepPersistentWork()=runTest {
  for(kind in listOf(AccountActionKind.RESET,AccountActionKind.DELETE)){
   val f=Fixture();f.value=null
   assertEquals(AuthFailure.INVALID_CREDENTIAL,f.service.begin(kind).failure);assertNotNull(f.db.changes.value.accountAction);assertEquals("a",f.db.changes.value.owner.ownerId)
  }
  val f=Fixture();f.receipt=AuthResult(failure=AuthFailure.NETWORK)
  assertEquals(AuthFailure.NETWORK,f.service.begin(AccountActionKind.DELETE).failure);assertEquals(0,f.calls)
  val g=Fixture();g.value=session("b");assertEquals(AuthFailure.INVALID_CREDENTIAL,g.service.begin(AccountActionKind.RESET).failure);assertEquals(0,g.calls)
 }
 @Test fun logoutCanRecoverWithoutTokenButNotDuringNetworkFailure()=runTest {
  val f=Fixture();f.value=null;assertNull(f.service.begin(AccountActionKind.LOGOUT).failure);assertEquals("guest",f.db.changes.value.owner.ownerId)
  val g=Fixture();g.response=AuthResult(failure=AuthFailure.INVALID_CREDENTIAL)
  assertNull(g.service.begin(AccountActionKind.LOGOUT).failure);assertNull(g.value)
 }
 @Test fun resetRequiresStrictlyNewerEpochAndRetainsSameIntentOnRetry()=runTest {
  val f=Fixture();f.reset=AuthResult(0L)
  assertEquals(AuthFailure.SERVER,f.service.begin(AccountActionKind.RESET).failure);assertFalse(f.db.changes.value.accountAction!!.confirmed)
  f.reset=AuthResult(failure=AuthFailure.NETWORK);assertEquals(AuthFailure.NETWORK,f.service.resume().failure)
  f.reset=AuthResult(2L);assertNull(f.service.begin(AccountActionKind.RESET).failure);assertEquals(2,f.db.changes.value.owner.progressEpoch)
 }
 @Test fun ownerSwitchDuringServerReplyCannotPurgeNewOwner()=runTest {
  val f=Fixture();f.hook={f.db.transact{write(StudyStore(owner=OwnerToken("b")))}}
  assertEquals(AuthFailure.OWNER_CHANGED,f.service.begin(AccountActionKind.RESET).failure);assertEquals("b",f.db.changes.value.owner.ownerId)
 }
 @Test fun cancellationKeepsUnconfirmedIntentForExplicitRecovery()=runTest {
  val f=Fixture();f.hook={awaitCancellation()}
  val pending=launch{f.service.begin(AccountActionKind.RESET)};runCurrent();pending.cancelAndJoin()
  assertFalse(f.db.changes.value.accountAction!!.confirmed);assertEquals("a",f.db.changes.value.owner.ownerId)
  f.hook={};assertNull(f.service.resume().failure)
 }
 @Test fun sessionIdentityClearAndRefreshAreOwnerBoundAndExpiryChecked()=runTest {
  val f=Fixture();assertEquals("a",f.sessions.identity())
  assertEquals(AuthFailure.OWNER_CHANGED,f.sessions.clear("b").failure);assertNotNull(f.value)
  assertNull(f.sessions.clear("a").failure);assertNull(f.sessions.identity());assertNull(f.sessions.clear("a").failure)
  assertNull(f.sessions.adopt(session()).failure)
  val expired=SessionService(object:SessionVault{override suspend fun read()=session(expires=now);override suspend fun write(session:AuthSession?){f.value=session}},SessionRefreshPort{AuthResult(session(expires=now))}){now}
  assertEquals(AuthFailure.INVALID_CREDENTIAL,expired.grant().failure);assertNull(f.value)
 }
}
