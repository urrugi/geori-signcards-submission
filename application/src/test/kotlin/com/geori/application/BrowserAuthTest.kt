package com.geori.application
import java.time.Instant
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
class BrowserAuthTest {
 private class Fixture {var n=0;var time=0L;var calls=0;var callback="";var challenge="";var verifier="";var enabled=true;var gate:CompletableDeferred<Unit>?=null;val remote=object:BrowserAuthRemote{
 override fun appleAuthorizationUrl(redirect:String,challenge:String):String?{callback=redirect;this@Fixture.challenge=challenge;return if(enabled)"https://fixture.supabase.co/auth/v1/authorize" else null}
 override suspend fun requestEmailLink(email:String,redirect:String,challenge:String):AuthResult<Unit>{callback=redirect;this@Fixture.challenge=challenge;return AuthResult(Unit)}
 override suspend fun exchange(code:String,verifier:String):AuthResult<AuthSession>{calls++;this@Fixture.verifier=verifier;gate?.await();return AuthResult(AuthSession("owner","a@example.com","access","refresh",Instant.MAX))}}
 val service=BrowserAuthService(remote,AuthEntropyPort{("secure-fixture-${++n}").padEnd(43,'x')},ElapsedTimePort{time})}
 @Test fun validAppleCallbackUsesPkceAndCanOnlyCompleteOnce()=runTest{val f=Fixture();assertNull(f.service.startApple().failure);assertTrue(f.challenge.length==43);val callback=f.callback+"?code=server-code";assertNull(f.service.complete(callback).failure);assertNotEquals(f.verifier,f.challenge);assertNotNull(f.service.complete(callback).failure);assertEquals(1,f.calls)}
 @Test fun wrongStateHostSchemeFragmentAndDuplicateQueryCannotAuthenticate()=runTest{val f=Fixture();f.service.startApple();for(uri in listOf(f.callback.replace("auth/","evil/"),f.callback.replace("com.geori.signcards:","http:"),f.callback+"evil?code=x",f.callback+"?code=x&code=y",f.callback+"?code=x#access_token=x",f.callback+"?access_token=x",f.callback+"?code=x&nonce=forged")){assertNotNull(f.service.complete(uri).failure)};assertEquals(0,f.calls);assertNull(f.service.complete(f.callback+"?code=real").failure)}
 @Test fun cancelAndExpiryDoNotExchangeCode()=runTest{val f=Fixture();val a=f.service.startApple().value!!;val uri=f.callback+"?code=x";f.service.cancel(a.attemptId);assertNotNull(f.service.complete(uri).failure);f.service.startApple();f.time=600000;assertEquals(AuthFailure.EXPIRED,f.service.complete(f.callback+"?code=x").failure);assertEquals(0,f.calls)}
 @Test fun delayedSuccessIsRejectedAfterAnotherAttempt()=runTest{val f=Fixture();f.gate=CompletableDeferred();f.service.startApple();val a=f.callback+"?code=x";val pending=async{f.service.complete(a)};runCurrent();f.service.startApple();f.gate!!.complete(Unit);assertEquals(AuthFailure.CANCELLED,pending.await().failure)}
 @Test fun emailLinkUsesSameVerifiedCallbackAndRejectsWrongAccount()=runTest{val f=Fixture();assertNull(f.service.emailLink("a@example.com").failure);assertNull(f.service.complete(f.callback+"?code=email-code").failure);f.service.emailLink("b@example.com");assertEquals(AuthFailure.INVALID_CREDENTIAL,f.service.complete(f.callback+"?code=other").failure)}
 @Test fun emailResendHonorsSixtySecondWindow()=runTest{val f=Fixture();f.service.emailLink("a@example.com");assertEquals(AuthFailure.RATE_LIMIT,f.service.emailLink("a@example.com").failure);f.time=60000;assertNull(f.service.emailLink("a@example.com").failure)}
 @Test fun specificServerErrorWinsOverGenericAccessDenied()=runTest{val f=Fixture();for((code,expected) in listOf("otp_expired" to AuthFailure.EXPIRED,"provider_disabled" to AuthFailure.NOT_CONFIGURED)){f.service.startApple();assertEquals(expected,f.service.complete(f.callback+"?error=access_denied&error_code="+code).failure)};assertEquals(0,f.calls)}
 @Test fun providerCancelAndMissingConfigAreNotSuccess()=runTest{val f=Fixture();f.enabled=false;assertEquals(AuthFailure.NOT_CONFIGURED,f.service.startApple().failure);f.enabled=true;f.service.startApple();assertEquals(AuthFailure.CANCELLED,f.service.complete(f.callback+"?error=access_denied").failure);assertEquals(0,f.calls)}
}
