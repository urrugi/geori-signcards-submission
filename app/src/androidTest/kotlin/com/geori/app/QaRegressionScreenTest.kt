package com.geori.app
import androidx.activity.compose.setContent
import androidx.lifecycle.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.application.*
import com.geori.domain.*
import com.geori.presentation.*
import com.geori.testing.*
import dagger.hilt.android.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import java.time.*
@HiltAndroidTest class QaRegressionScreenTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 private fun home(){ui.waitUntil(15000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}}
 @Test fun availableCountsUseZeroOneAndManyForms(){
  home();val activity=ui.activity;val db=activity.studyStore as MemoryStudyStore
  runBlocking{activity.preferences.chooseLanguage(AppLanguage.EN,false)};home()
  for(count in listOf(0,1,2)){
   runBlocking{db.transact{write(read().copy(version=read().version+1,progress=(0 until count).associate { val id=WordId("$it");id to WordProgress(id,1,Instant.EPOCH,LocalDate.of(2026,10,21),Rating.GOT)}))}}
   ui.onNodeWithTag("available-OLDEST",useUnmergedTree=true).performScrollTo()
   ui.waitUntil(10000){ui.onAllNodesWithText("$count available ${if(count==1)"word" else "words"}").fetchSemanticsNodes().isNotEmpty()}
  }
 }
 @Test fun languageCancelReturnsToAllThreeOriginTabs(){
  home();runBlocking{ui.activity.preferences.chooseLanguage(AppLanguage.EN,false)};home()
  for(tab in listOf("home","wordbook","settings")){
   ui.onNodeWithTag("tab-$tab").performClick();ui.onNodeWithText("EN").performClick()
   ui.runOnIdle{ui.activity.onBackPressedDispatcher.onBackPressed()}
   ui.onNodeWithTag("screen-$tab").assertExists()
  }
 }
 @Test fun authScreenShowsDeviceCredentialHelpAddressLabelAndResendLinkWithoutSendingMail(){
  home();val activity=ui.activity
  runBlocking{activity.preferences.chooseLanguage(AppLanguage.EN,false)};home()
  val models=ViewModelStore()
  try {
   val a=ui.activity
   var n=0;val entropy=AuthEntropyPort{("${++n}").padEnd(43,'a')};val elapsed=ElapsedTimePort{0}
   val remote=object:BrowserAuthRemote{override fun appleAuthorizationUrl(redirect:String,challenge:String)="https://fixture.supabase.co/auth/v1/authorize";override suspend fun requestEmailLink(email:String,redirect:String,challenge:String)=AuthResult(Unit);override suspend fun exchange(code:String,verifier:String):AuthResult<AuthSession> = error("unused")}
   lateinit var auth:AuthViewModel
   ui.runOnIdle {
    val vm=GeoriViewModel(a.queries,a.preferences,SavedStateHandle(),a.studies,a.studyQueries,a.ids,a.wordbookQueries,a.playback,a.reconciliation)
    auth=AuthViewModel(GoogleSignInService(GoogleAuthRemote{_,_->error("no exchange")},entropy,elapsed,true),BrowserAuthService(remote,entropy,elapsed))
    models.put("qa-vm",vm);models.put("qa-auth",auth)
    a.setContent { GeoriApp("거리 · GEORI",vm,auth,GoogleCredentialPort{GoogleCredentialResult.Unavailable},ExternalBrowserPort{false}) }
   }
   home();ui.onNodeWithTag("open-auth").performClick();ui.onNodeWithTag("auth-google").performClick()
   ui.waitUntil(10000){ui.onAllNodesWithTag("auth-error").fetchSemanticsNodes().isNotEmpty()}
   ui.onNodeWithTag("auth-error").assertTextContains("No Google sign-in credential",substring=true)
   ui.onNodeWithTag("auth-email").performScrollTo().performClick()
   ui.onNodeWithText("Email address").assertExists()
   ui.onNodeWithTag("auth-email-input").performTextInput("qa@example.invalid")
   ui.onNodeWithTag("auth-send").performClick()
   ui.waitUntil(10000){ui.onAllNodesWithText("Resend sign-in link").fetchSemanticsNodes().isNotEmpty()}
   ui.onNodeWithText("Resend sign-in link").assertExists()
  } finally{ui.runOnIdle{models.clear()}}
 }
}
