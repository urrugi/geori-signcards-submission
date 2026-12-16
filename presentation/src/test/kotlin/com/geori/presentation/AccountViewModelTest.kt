package com.geori.presentation
import androidx.lifecycle.ViewModelStore
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Test
import org.junit.Assert.*
@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {
 @Test fun confirmationCancelHasNoSideEffectsAndFailedResetOffersSameRequestRetry()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
  try{
   val time=Instant.parse("2026-10-21T00:00:00Z");val id=WordId("0");val p=WordProgress(id,1,time,LocalDate.of(2026,10,22),Rating.GOT)
   val db=MemoryStudyStore(StudyStore(owner=OwnerToken("account"),progress=mapOf(id to p)))
   val sessions=SessionService(object:SessionVault{override suspend fun read()=AuthSession("account","private@example.com","access","refresh",time.plusSeconds(3600));override suspend fun write(session:AuthSession?){}},SessionRefreshPort{error("unused")}){time}
   var failed=true;val operations=mutableListOf<String>()
   val remote=object:AccountMaintenanceRemote{override suspend fun reset(session:AuthSession,epoch:Long,operationId:String):AuthResult<Long>{operations+=operationId;return if(failed)AuthResult(failure=AuthFailure.NETWORK)else AuthResult(epoch+1)};override suspend fun logout(session:AuthSession):AuthResult<Unit> = error("cancel must not log out");override suspend fun delete(session:AuthSession,operationId:String):AuthResult<Unit> = error("cancel must not delete");override suspend fun deletionConfirmed(operationId:String,ownerId:String):AuthResult<Boolean> = error("unused")}
   val entropy=AuthEntropyPort{"a".repeat(43)};val elapsed=ElapsedTimePort{0};val google=GoogleSignInService(GoogleAuthRemote{_,_->error("unused")},entropy,elapsed,false)
   val browser=BrowserAuthService(object:BrowserAuthRemote{override fun appleAuthorizationUrl(redirect:String,challenge:String):String?=null;override suspend fun requestEmailLink(email:String,redirect:String,challenge:String):AuthResult<Unit> = error("unused");override suspend fun exchange(code:String,verifier:String):AuthResult<AuthSession> = error("unused")},entropy,elapsed)
   val vm=AuthViewModel(google,browser,sessions=sessions,studies=db,maintenance=AccountMaintenanceService(db,sessions,remote,object:IdGeneratorPort{override fun next()="request"}));models.put("auth",vm)
   runCurrent();vm.open();assertEquals(AuthPage.ACCOUNT,vm.ui.value.page);assertFalse(vm.ui.value.label.contains("private"))
   val before=db.changes.value;vm.askAction(AccountActionKind.DELETE);vm.cancelAction();assertEquals(before,db.changes.value)
   vm.askAction(AccountActionKind.RESET);vm.confirmAction();runCurrent();assertEquals(AuthFailure.NETWORK,vm.ui.value.failure);assertEquals(p,db.changes.value.progress[id]);assertEquals(AccountActionKind.RESET,vm.ui.value.pendingKind)
   failed=false;vm.recover();runCurrent();assertTrue(db.changes.value.progress.isEmpty());assertNull(vm.ui.value.pendingKind);assertEquals(listOf("request","request"),operations)
  }finally{models.clear();Dispatchers.resetMain()}
 }
 @Test fun closingAccountScreenMustRetainExpiredSessionWarning()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
  try{
   val store=MemoryStudyStore(StudyStore(owner=OwnerToken("account")))
   val sessions=SessionService(object:SessionVault{override suspend fun read():AuthSession?=null;override suspend fun write(session:AuthSession?){}},SessionRefreshPort{error("unused")}){Instant.EPOCH}
   val entropy=AuthEntropyPort{"a".repeat(43)};val elapsed=ElapsedTimePort{0}
   val google=GoogleSignInService(GoogleAuthRemote{_,_->error("unused")},entropy,elapsed,false)
   val browser=BrowserAuthService(object:BrowserAuthRemote{override fun appleAuthorizationUrl(redirect:String,challenge:String):String?=null;override suspend fun requestEmailLink(email:String,redirect:String,challenge:String):AuthResult<Unit> = error("unused");override suspend fun exchange(code:String,verifier:String):AuthResult<AuthSession> = error("unused")},entropy,elapsed)
   val vm=AuthViewModel(google,browser,sessions=sessions,studies=store);models.put("auth",vm)
   runCurrent();assertTrue(vm.ui.value.requiresReauth)
   vm.open();vm.close();vm.open()
   assertTrue(vm.ui.value.requiresReauth)
   assertEquals(AuthPage.ACCOUNT,vm.ui.value.page)
   assertEquals("account",store.changes.value.owner.ownerId)
  }finally{models.clear();Dispatchers.resetMain()}
 }
}
