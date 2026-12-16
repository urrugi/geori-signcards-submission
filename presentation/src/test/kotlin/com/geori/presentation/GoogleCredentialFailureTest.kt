package com.geori.presentation
import androidx.lifecycle.*
import com.geori.application.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Test
import org.junit.Assert.*
@OptIn(ExperimentalCoroutinesApi::class)
class GoogleCredentialFailureTest {
 @Test fun unavailableDeviceCredentialIsDifferentFromDisabledProvider()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
  try{for(enabled in listOf(true,false)){
   var n=0;var calls=0;val entropy=AuthEntropyPort{("${++n}").padEnd(43,'a')};val elapsed=ElapsedTimePort{0}
   val remote=object:BrowserAuthRemote{override fun appleAuthorizationUrl(redirect:String,challenge:String)="https://fixture.supabase.co/auth/v1/authorize";override suspend fun requestEmailLink(email:String,redirect:String,challenge:String)=AuthResult(Unit);override suspend fun exchange(code:String,verifier:String):AuthResult<AuthSession> = error("unused")}
   val vm=AuthViewModel(GoogleSignInService(GoogleAuthRemote{_,_->error("must not exchange")},entropy,elapsed,enabled),BrowserAuthService(remote,entropy,elapsed));models.put("$enabled",vm);vm.open()
   vm.google(GoogleCredentialPort{calls++;GoogleCredentialResult.Unavailable});advanceUntilIdle()
   assertEquals(if(enabled)"NO_CREDENTIALS" else "NOT_CONFIGURED",vm.ui.value.failure?.name);assertEquals(if(enabled)1 else 0,calls);assertFalse(vm.ui.value.busy)
  }}finally{models.clear();Dispatchers.resetMain()}
 }
}
