package com.geori.adapters.remote
import com.geori.application.*
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
class SupabaseBrowserAuthTest {
 private val config=SupabaseConfig("https://fixture.supabase.co","sb_publishable_fixture")
 @Test fun appleAuthorizationIncludesPkceAndEncodedRedirect(){val client=SupabaseBrowserAuth(config,JsonHttpPort{error("no HTTP")},{Instant.EPOCH},true);val url=client.appleAuthorizationUrl("com.geori.signcards://auth/callback/state","challenge")!!;assertTrue(url.contains("provider=apple"));assertTrue(url.contains("code_challenge_method=s256"));assertTrue(url.contains("redirect_to=com.geori.signcards%3A%2F%2Fauth%2Fcallback%2Fstate"));assertNull(SupabaseBrowserAuth(config,JsonHttpPort{error("no request")},{Instant.EPOCH},false).appleAuthorizationUrl("redirect","challenge"))}
 @Test fun freeEmailLinkRequestBindsPkceWithoutSubmittingVerifier()=runBlocking{var sent:JsonHttpRequest?=null;val client=SupabaseBrowserAuth(config,JsonHttpPort{sent=it;JsonHttpResponse(200,"{}")},{Instant.EPOCH},false);assertNull(client.requestEmailLink("a@example.com","com.geori.signcards://auth/callback/state","challenge").failure);assertTrue(sent!!.url.contains("/otp?redirect_to="));assertTrue(sent!!.body.contains("code_challenge"));assertFalse(sent!!.body.contains("code_verifier"))}
 @Test fun codeExchangeUsesServerAndRejectsFakeCode()=runBlocking{var sent:JsonHttpRequest?=null;val client=SupabaseBrowserAuth(config,JsonHttpPort{sent=it;JsonHttpResponse(400,"{}")},{Instant.EPOCH},false);assertEquals(AuthFailure.INVALID_CREDENTIAL,client.exchange("fake-code","verifier").failure);assertTrue(sent!!.url.endsWith("token?grant_type=pkce"));assertTrue(sent!!.body.contains("auth_code"));assertTrue(sent!!.body.contains("code_verifier"))}
}
