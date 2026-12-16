package com.geori.presentation
import com.geori.application.*
import androidx.lifecycle.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Test
import org.junit.Assert.*
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
 private fun model():AuthViewModel {var n=0;val entropy=AuthEntropyPort{("${++n}").padEnd(43,'a')};val elapsed=ElapsedTimePort{0};val remote=object:BrowserAuthRemote{override fun appleAuthorizationUrl(redirect:String,challenge:String)="https://fixture.supabase.co/auth/v1/authorize";override suspend fun requestEmailLink(email:String,redirect:String,challenge:String)=AuthResult(Unit);override suspend fun exchange(code:String,verifier:String):AuthResult<AuthSession> = error("unused")};return AuthViewModel(GoogleSignInService(GoogleAuthRemote{_,_->error("unused")},entropy,elapsed,false),BrowserAuthService(remote,entropy,elapsed))}
 @Test fun failingBrowserIsTypedAndDoubleTapIsSingleFlight()=runTest {Dispatchers.setMain(StandardTestDispatcher(testScheduler));val store=ViewModelStore();try{val vm=model();store.put("auth",vm);vm.open();var calls=0;val port=ExternalBrowserPort{calls++;throw SecurityException("blocked")};vm.apple(port);vm.apple(port);advanceUntilIdle();assertEquals(1,calls);assertEquals(AuthFailure.NOT_CONFIGURED,vm.ui.value.failure);assertFalse(vm.ui.value.busy)}finally{store.clear();Dispatchers.resetMain()}}
 @Test fun closeDiscardsInputAndDiagnosticStateRedactsEmail()=runTest {Dispatchers.setMain(StandardTestDispatcher(testScheduler));val store=ViewModelStore();try{val vm=model();store.put("auth",vm);vm.open();vm.emailPage();vm.email("private@example.com");assertFalse(vm.ui.value.toString().contains("private@example.com"));vm.close();assertEquals("",vm.ui.value.email);assertNull(vm.pendingSession())}finally{store.clear();Dispatchers.resetMain()}}
}
