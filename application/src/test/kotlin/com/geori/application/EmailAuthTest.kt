package com.geori.application
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
class EmailAuthTest {
 private class Time:ClockPort,ElapsedTimePort {var elapsed=0L;override fun millis()=elapsed;fun advance(seconds:Long){now=now.plusSeconds(seconds);elapsed+=seconds*1000};var now=Instant.parse("2026-10-21T00:00:00Z");override fun instant()=now;override fun zone()=ZoneOffset.UTC}
 private class Remote:EmailAuthRemote {var requests=0;var verifies=0;var email="";var failure:AuthFailure?=null;override suspend fun request(email:String):AuthResult<Unit>{requests++;this.email=email;return if(failure==null)AuthResult(Unit) else AuthResult(failure=failure)};override suspend fun verify(email:String,code:String):AuthResult<AuthSession>{verifies++;return AuthResult(failure=AuthFailure.INVALID_CODE)}}
 @Test fun validatesEmailAndNormalizesBeforeRequest()=runTest {val r=Remote();val service=EmailOtpService(r,Time(),6);assertEquals(AuthFailure.INVALID_EMAIL,service.request("bad").failure);assertEquals(0,r.requests);assertNull(service.request(" Visitor@Example.COM ").failure);assertEquals("visitor@example.com",r.email)}
 @Test fun resendRequiresSixtySecondsAndFailedRequestCanRetry()=runTest {val r=Remote();val time=Time();val s=EmailOtpService(r,time,6);s.request("a@example.com");time.advance(59);assertEquals(AuthFailure.RATE_LIMIT,s.request("a@example.com").failure);time.advance(1);assertNull(s.request("a@example.com").failure);r.failure=AuthFailure.NETWORK;assertEquals(AuthFailure.NETWORK,s.request("b@example.com").failure);r.failure=null;assertNull(s.request("b@example.com").failure)}
 @Test fun expiryAtTenMinutesAndDemoCodeHasNoBypass()=runTest {val r=Remote();val time=Time();val s=EmailOtpService(r,time,6);s.request("a@example.com");assertEquals(AuthFailure.INVALID_CODE,s.verify("a@example.com","111111").failure);assertEquals(1,r.verifies);time.advance(600);assertEquals(AuthFailure.EXPIRED,s.verify("a@example.com","123456").failure);assertEquals(1,r.verifies)}
 @Test fun malformedCodesDoNotReachRemote()=runTest {val r=Remote();val s=EmailOtpService(r,Time(),6);for(code in listOf("", "12345", "１２３４５６", "12a456", "1234567"))assertEquals(AuthFailure.INVALID_CODE,s.verify("a@example.com",code).failure);assertEquals(0,r.verifies)}
 @Test fun defaultEightDigitPolicyMatchesHostedServer()=runTest {val r=Remote();val s=EmailOtpService(r,Time());assertEquals(8,s.codeLength);assertEquals(AuthFailure.INVALID_CODE,s.verify("a@example.com","123456").failure);s.verify("a@example.com","12345678");assertEquals(1,r.verifies)}
 @Test fun wallClockRollbackDoesNotExtendCooldown()=runTest {val r=Remote();val t=Time();val s=EmailOtpService(r,t,6);s.request("a@example.com");t.elapsed=60000;t.now=t.now.minusSeconds(3600);assertNull(s.request("a@example.com").failure)}
 @Test fun tokensAreRedactedFromDiagnosticText(){val session=AuthSession("owner","email","access-secret","refresh-secret",Instant.EPOCH);assertFalse(session.toString().contains("secret"))}
}
