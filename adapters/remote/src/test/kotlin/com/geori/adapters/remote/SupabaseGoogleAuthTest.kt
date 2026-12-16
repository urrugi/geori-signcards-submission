package com.geori.adapters.remote
import com.geori.application.*
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
class SupabaseGoogleAuthTest {
 private val config=SupabaseConfig("https://fixture.supabase.co","sb_publishable_fixture")
 @Test fun credentialAndRawNonceAreValidatedByServer()=runBlocking {var sent:JsonHttpRequest?=null;val auth=SupabaseGoogleAuth(config,JsonHttpPort{sent=it;JsonHttpResponse(400,"{\"error_code\":\"validation_failed\"}")}){Instant.EPOCH};assertEquals(AuthFailure.INVALID_CREDENTIAL,auth.exchange("fake-jwt","raw-nonce").failure);assertTrue(sent!!.url.endsWith("/token?grant_type=id_token"));assertTrue(sent!!.body.contains("raw-nonce"));assertFalse(sent.toString().contains("fake-jwt"))}
 @Test fun missingProviderAndMissingProjectAreNotSuccess()=runBlocking {val auth=SupabaseGoogleAuth(config,JsonHttpPort{JsonHttpResponse(400,"{\"error_code\":\"provider_disabled\"}")}){Instant.EPOCH};assertEquals(AuthFailure.NOT_CONFIGURED,auth.exchange("token","nonce").failure);val off=SupabaseGoogleAuth(null,JsonHttpPort{error("no request")}){Instant.EPOCH};assertEquals(AuthFailure.NOT_CONFIGURED,off.exchange("token","nonce").failure)}
 @Test fun malformedSuccessfulSessionIsRejected()=runBlocking {val auth=SupabaseGoogleAuth(config,JsonHttpPort{JsonHttpResponse(200,"{}")}){Instant.EPOCH};assertEquals(AuthFailure.SERVER,auth.exchange("token","nonce").failure)}
}
