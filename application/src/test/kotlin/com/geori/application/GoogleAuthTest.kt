package com.geori.application
import java.time.Instant
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
class GoogleAuthTest {
 private class Fixture {var n=0;var time=0L;var calls=0;var nonce="";var gate:CompletableDeferred<Unit>?=null;val remote=GoogleAuthRemote{_,raw->calls++;nonce=raw;gate?.await();AuthResult(AuthSession("user","user@example.com","access","refresh",Instant.MAX))};val service=GoogleSignInService(remote,AuthEntropyPort{"random-secure-fixture-${++n}"},ElapsedTimePort{time},true)}
 @Test fun sendsHashedNonceToProviderAndRawNonceToServer()=runTest {val f=Fixture();val start=f.service.start().value!!;assertTrue(start.hashedNonce.matches(Regex("[a-f0-9]{64}")));assertNull(f.service.complete(start.attemptId,"id-token").failure);assertFalse(start.hashedNonce==f.nonce);assertEquals(1,f.calls);assertEquals(AuthFailure.CANCELLED,f.service.complete(start.attemptId,"id-token").failure);assertEquals(1,f.calls)}
 @Test fun cancellationAndExpiryDoNotCallServer()=runTest {val f=Fixture();val a=f.service.start().value!!;f.service.cancel(a.attemptId);assertEquals(AuthFailure.CANCELLED,f.service.complete(a.attemptId,"token").failure);val b=f.service.start().value!!;f.time=300000;assertEquals(AuthFailure.EXPIRED,f.service.complete(b.attemptId,"token").failure);assertEquals(0,f.calls)}
 @Test fun delayedSuccessCannotReplaceNewAttempt()=runTest {val f=Fixture();f.gate=CompletableDeferred();val a=f.service.start().value!!;val pending=async{f.service.complete(a.attemptId,"token")};runCurrent();val b=f.service.start().value!!;f.gate!!.complete(Unit);assertEquals(AuthFailure.CANCELLED,pending.await().failure);assertNull(f.service.complete(b.attemptId,"token").failure)}
 @Test fun lateCancelDoesNotCancelNewRequest()=runTest {val f=Fixture();val a=f.service.start().value!!;val b=f.service.start().value!!;f.service.cancel(a.attemptId);assertNull(f.service.complete(b.attemptId,"token").failure)}
 @Test fun missingConfigurationAndBlankTokenCannotAuthenticate()=runTest {val f=Fixture();val off=GoogleSignInService(f.remote,AuthEntropyPort{"nonce"},ElapsedTimePort{0},false);assertEquals(AuthFailure.NOT_CONFIGURED,off.start().failure);val a=f.service.start().value!!;assertEquals(AuthFailure.INVALID_CREDENTIAL,f.service.complete(a.attemptId,"").failure);assertEquals(0,f.calls)}
}
