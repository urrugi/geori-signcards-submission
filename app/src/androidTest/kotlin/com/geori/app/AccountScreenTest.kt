package com.geori.app
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.geori.application.*
import com.geori.domain.*
import com.geori.presentation.*
import dagger.hilt.android.testing.*
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import java.time.*
import org.junit.*
@HiltAndroidTest class AccountScreenTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 @Inject lateinit var store:StudyUnitOfWork
 @Inject lateinit var googleAuth:GoogleSignInService
 @Inject lateinit var browserAuth:BrowserAuthService
 @Before fun inject(){hilt.inject()}
 @Test fun resetRequiresConfirmationAndNetworkFailureKeepsProgressUntilRetry(){
  ui.waitUntil(10000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
  val time=Instant.parse("2026-10-21T00:00:00Z");val id=WordId("0");val p=WordProgress(id,1,time,LocalDate.of(2026,10,22),Rating.GOT)
  // Keep platform locale unchanged: recreation would discard the screen fixture below.
  runBlocking{store.transact{write(StudyStore(owner=OwnerToken("account",generation=1),progress=mapOf(id to p)))}}
  val sessions=SessionService(object:SessionVault{override suspend fun read()=AuthSession("account","fixture@example.com","access","refresh",time.plusSeconds(3600));override suspend fun write(session:AuthSession?){}},SessionRefreshPort{error("unused")}){time}
  var failed=true
  val remote=object:AccountMaintenanceRemote{
   override suspend fun reset(session:AuthSession,epoch:Long,operationId:String):AuthResult<Long> = if(failed)AuthResult(failure=AuthFailure.NETWORK)else AuthResult(epoch+1)
   override suspend fun logout(session:AuthSession):AuthResult<Unit> = error("unused")
   override suspend fun delete(session:AuthSession,operationId:String):AuthResult<Unit> = error("unused")
   override suspend fun deletionConfirmed(operationId:String,ownerId:String):AuthResult<Boolean> = error("unused")
  }
  lateinit var auth:AuthViewModel
  ui.runOnUiThread{
   auth=AuthViewModel(googleAuth,browserAuth,sessions=sessions,studies=store,maintenance=AccountMaintenanceService(store,sessions,remote,ui.activity.ids))
   ui.activity.viewModelStore.put("fixture-account",auth)
   val vm=ViewModelProvider(ui.activity)[GeoriViewModel::class.java]
   ui.activity.setContent{GeoriApp(ui.activity.identity.title,vm,auth)}
  }
  ui.waitUntil(10000){auth.accountSpace.value && auth.accountActive.value}
  ui.runOnUiThread{auth.open()}
  ui.waitUntil(10000){ui.onAllNodesWithTag("account-reset").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("account-reset").performScrollTo().performClick()
  ui.onNodeWithTag("account-confirm-dialog").assertIsDisplayed()
  ui.onNodeWithTag("account-cancel").performClick()
  Assert.assertEquals(p,runBlocking{store.transact{read()}}.progress[id])
  Assert.assertNull(runBlocking{store.transact{read()}}.accountAction)
  ui.onNodeWithTag("account-reset").performClick();ui.onNodeWithTag("account-confirm").performClick()
  ui.waitUntil(10000){ui.onAllNodesWithTag("account-retry").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("auth-error").assertExists()
  Assert.assertEquals(p,runBlocking{store.transact{read()}}.progress[id])
  ui.runOnUiThread{failed=false}
  ui.onNodeWithTag("account-retry").performScrollTo().performClick()
  ui.waitUntil(10000){runBlocking{store.transact{read()}}.accountAction==null}
  Assert.assertTrue(runBlocking{store.transact{read()}}.progress.isEmpty())
  Assert.assertEquals(1L,runBlocking{store.transact{read()}}.owner.progressEpoch)
 }
}
