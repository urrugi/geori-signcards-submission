package com.geori.application
import java.time.Instant
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
class SessionServiceTest {
 private val now=Instant.parse("2026-10-21T00:00:00Z")
 private fun session(token:String="old",expiry:Instant=now.plusSeconds(3600),owner:String="a")=AuthSession(owner,"a@example.com",token,"refresh",expiry)
 private class Vault:SessionVault {var value:AuthSession?=null;var fail=false;override suspend fun read()=value;override suspend fun write(session:AuthSession?){if(fail)error("disk");value=session}}
 @Test fun concurrentUnauthorizedRefreshesRotateOnce()=runTest {
  val v=Vault();v.value=session();var calls=0
  val s=SessionService(v,SessionRefreshPort {calls++;delay(100);AuthResult(session("new"))},{now})
  val replies=(1..10).map {async {s.grant("old")}}.awaitAll()
  assertEquals(1,calls);assertTrue(replies.all{it.value?.accessToken=="new"});assertEquals("new",v.value!!.accessToken)
 }
 @Test fun freshSessionDoesNotRefreshButExpiryDoes()=runTest {val v=Vault();v.value=session();var calls=0;val s=SessionService(v,SessionRefreshPort{calls++;AuthResult(session("new"))},{now});assertEquals("old",s.grant().value!!.accessToken);assertEquals(0,calls);v.value=session(expiry=now.plusSeconds(30));assertEquals("new",s.grant().value!!.accessToken);assertEquals(1,calls)}
 @Test fun networkFailurePreservesVaultAndInvalidRefreshClearsIt()=runTest {val v=Vault();v.value=session(expiry=now);var reason=AuthFailure.NETWORK;val s=SessionService(v,SessionRefreshPort{AuthResult(failure=reason)},{now});assertEquals(AuthFailure.NETWORK,s.grant().failure);assertNotNull(v.value);reason=AuthFailure.INVALID_CREDENTIAL;assertEquals(AuthFailure.INVALID_CREDENTIAL,s.grant().failure);assertNull(v.value)}
 @Test fun crossOwnerAndExpiredRefreshNeverBecomeSession()=runTest {val v=Vault();v.value=session(expiry=now);val s=SessionService(v,SessionRefreshPort{AuthResult(session(owner="b"))},{now});assertEquals(AuthFailure.INVALID_CREDENTIAL,s.grant().failure);assertNull(v.value);assertEquals(AuthFailure.EXPIRED,s.adopt(session(expiry=now)).failure)}
 @Test fun storageFailureCannotClaimAdoptionOrLogoutSuccess()=runTest {val v=Vault();v.fail=true;val s=SessionService(v,SessionRefreshPort{error("unused")},{now});assertEquals(AuthFailure.STORAGE,s.adopt(session()).failure);assertEquals(AuthFailure.STORAGE,s.clear().failure)}
 @Test fun cancelledRefreshDoesNotClearTokens()=runTest {val v=Vault();v.value=session(expiry=now);val s=SessionService(v,SessionRefreshPort{throw CancellationException()},{now});try{s.grant();fail("cancellation expected")}catch(_:CancellationException){};assertNotNull(v.value);assertFalse(v.value.toString().contains("refresh"))}
}
