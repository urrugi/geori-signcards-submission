package com.geori.application

import java.time.Instant
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthFailureBoundaryTest {
 private fun session()=AuthSession("a","a@example.com","access","refresh",Instant.MAX)
 private class Browser {
  var n=0;var time=0L;var callback="";var emailCalls=0;var exchangeCalls=0
  var send:suspend()->AuthResult<Unit> = {AuthResult(Unit)}
  var exchange:suspend()->AuthResult<AuthSession> = {AuthResult(AuthSession("a","a@example.com","access","refresh",Instant.MAX))}
  val service=BrowserAuthService(object:BrowserAuthRemote{
   override fun appleAuthorizationUrl(redirect:String,challenge:String):String{callback=redirect;return "https://example.invalid/auth"}
   override suspend fun requestEmailLink(email:String,redirect:String,challenge:String):AuthResult<Unit>{callback=redirect;emailCalls++;return send()}
   override suspend fun exchange(code:String,verifier:String):AuthResult<AuthSession>{exchangeCalls++;return exchange()}
  },AuthEntropyPort{("fixture-${++n}").padEnd(43,'x')},ElapsedTimePort{time})
 }
 @Test fun callbackRejectsEveryAmbiguousComponentWithoutConsumingValidAttempt()=runTest {
  val f=Browser();f.service.startApple()
  val malformed=listOf(f.callback.replace("auth/","user@auth/"),f.callback.replace("auth/","auth:443/"),f.callback,
   f.callback+"?code",f.callback+"?code=%ZZ",f.callback+"?code=",f.callback+"?code="+"x".repeat(4097),
   f.callback+"?code=x&error=denied",f.callback+"?error_description=only",f.callback+"?code=x&%63ode=y")
  for(uri in malformed)assertEquals(AuthFailure.INVALID_CREDENTIAL,f.service.complete(uri).failure,uri.take(100))
  assertEquals(0,f.exchangeCalls);assertNull(f.service.complete(f.callback+"?code=ok").failure)
 }
 @Test fun serverErrorAndExchangeExceptionAreTerminalButDifferentFailures()=runTest {
  val f=Browser();f.service.startApple()
  assertEquals(AuthFailure.SERVER,f.service.complete(f.callback+"?error=server_error").failure)
  f.service.startApple();f.exchange={error("offline")}
  assertEquals(AuthFailure.NETWORK,f.service.complete(f.callback+"?code=x").failure)
  assertEquals(AuthFailure.CANCELLED,f.service.complete(f.callback+"?code=x").failure)
 }
 @Test fun emailSendRejectsInvalidAddressesAndFailedSendsAreImmediatelyRetryable()=runTest {
  val f=Browser()
  for(address in listOf("bad","a".repeat(255)+"@example.com"))assertEquals(AuthFailure.INVALID_EMAIL,f.service.emailLink(address).failure)
  assertEquals(0,f.emailCalls)
  f.send={error("offline")};assertEquals(AuthFailure.NETWORK,f.service.emailLink("a@example.com").failure)
  f.send={AuthResult(Unit)};assertNull(f.service.emailLink("a@example.com").failure)
  for(i in 1..17)assertNull(f.service.emailLink("u$i@example.com").failure)
  assertNull(f.service.emailLink("a@example.com").failure) // bounded cooldown cache evicts oldest
 }
 @Test fun inFlightSendCanBeSupersededOrCancelledWithoutStickingSendingFlag()=runTest {
  val f=Browser();val gate=CompletableDeferred<Unit>();f.send={gate.await();AuthResult(Unit)}
  val pending=async{f.service.emailLink("a@example.com")};runCurrent()
  assertEquals(AuthFailure.RATE_LIMIT,f.service.emailLink("b@example.com").failure)
  f.service.startApple();gate.complete(Unit);assertEquals(AuthFailure.CANCELLED,pending.await().failure)
  f.send={awaitCancellation()};val cancelled=launch{f.service.emailLink("b@example.com")};runCurrent();cancelled.cancelAndJoin()
  f.send={AuthResult(Unit)};assertNull(f.service.emailLink("b@example.com").failure)
 }
 @Test fun cancellingExchangeConsumesOnlyItsOwnAttempt()=runTest {
  val f=Browser();f.service.startApple();val callback=f.callback
  f.exchange={awaitCancellation()};val pending=launch{f.service.complete(callback+"?code=x")};runCurrent()
  assertEquals(AuthFailure.CANCELLED,f.service.complete(callback+"?code=x").failure)
  val next=f.service.startApple().value!!;f.service.cancel("unrelated")
  pending.cancelAndJoin();f.exchange={AuthResult(session())}
  assertNull(f.service.complete(f.callback+"?code=next").failure);f.service.cancel(next.attemptId)
 }
 @Test fun googleWrongAttemptOversizedTokenAndCancellationNeverReplaceSession()=runTest {
  var n=0;var mode=0
  val service=GoogleSignInService(GoogleAuthRemote{_,_->when(mode){0->throw IllegalStateException("offline");else->awaitCancellation()}},AuthEntropyPort{"n${++n}"},ElapsedTimePort{0},true)
  val first=service.start().value!!
  assertEquals(AuthFailure.CANCELLED,service.complete("wrong","token").failure)
  assertEquals(AuthFailure.INVALID_CREDENTIAL,service.complete(first.attemptId,"x".repeat(16385)).failure)
  val second=service.start().value!!;assertEquals(AuthFailure.NETWORK,service.complete(second.attemptId,"token").failure)
  val third=service.start().value!!;mode=1;val pending=launch{service.complete(third.attemptId,"token")};runCurrent()
  assertEquals(AuthFailure.CANCELLED,service.complete(third.attemptId,"token").failure)
  pending.cancelAndJoin();assertEquals(AuthFailure.CANCELLED,service.complete(third.attemptId,"token").failure)
 }
 @Test fun otpValidationRetryAndExpiryBoundariesDoNotSendInvalidInput()=runTest {
  var now=0L;var calls=0;var fails=false
  val remote=object:EmailAuthRemote{
   override suspend fun request(email:String):AuthResult<Unit>{calls++;if(fails)error("offline");return AuthResult(Unit)}
   override suspend fun verify(email:String,code:String):AuthResult<AuthSession>{calls++;if(fails)throw CancellationException();return AuthResult(session())}
  }
  for(length in listOf(5,11))assertThrows(IllegalArgumentException::class.java){EmailOtpService(remote,ElapsedTimePort{now},length)}
  val otp=EmailOtpService(remote,ElapsedTimePort{now})
  assertEquals(AuthFailure.INVALID_EMAIL,otp.request("x".repeat(255)).failure)
  assertEquals(AuthFailure.INVALID_EMAIL,otp.verify("bad","12345678").failure)
  assertEquals(AuthFailure.INVALID_CODE,otp.verify("a@example.com","1234567x").failure)
  assertEquals(0,calls)
  fails=true;assertEquals(AuthFailure.NETWORK,otp.request("a@example.com").failure)
  fails=false;for(i in 0..17)assertNull(otp.request("u$i@example.com").failure)
  assertNull(otp.request("u0@example.com").failure)
  now=600000;assertEquals(AuthFailure.EXPIRED,otp.verify("u0@example.com","12345678").failure)
  assertNull(otp.verify("fresh@example.com","12345678").failure)
  fails=true;try{otp.verify("fresh@example.com","12345678");fail("cancellation")}catch(_:CancellationException){}
 }
}
