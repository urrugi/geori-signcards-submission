package com.geori.adapters.remote
import com.geori.application.*
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
class SupabaseEmailAuthTest {
 private val config=SupabaseConfig("https://fixture.supabase.co","sb_publishable_fixture")
 private val now=Instant.parse("2026-10-21T00:00:00Z")
 private val session="""{"access_token":"access-secret","refresh_token":"refresh-secret","token_type":"bearer","expires_in":3600,"user":{"id":"aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa","email":"a@example.com"}}"""
 @Test fun requestsRealOtpEndpointWithoutDemoCode()=runBlocking {var sent:JsonHttpRequest?=null;val auth=SupabaseEmailAuth(config,JsonHttpPort{sent=it;JsonHttpResponse(200,"{}")}){now};assertNull(auth.request("a@example.com").failure);assertTrue(sent!!.url.endsWith("/auth/v1/otp"));assertEquals(config.publishableKey,sent!!.headers["apikey"]);assertFalse(sent!!.body.contains("111111"));assertFalse(sent.toString().contains(config.publishableKey))}
 @Test fun serverSessionRequiresValidIdentityTokensAndIntegralExpiry()=runBlocking {val auth=SupabaseEmailAuth(config,JsonHttpPort{JsonHttpResponse(200,session)}){now};val result=auth.verify("a@example.com","123456");assertNull(result.failure);assertEquals(now.plusSeconds(3600),result.value!!.expiresAt);for(body in listOf(session.replace("3600","3.5"),session.replace("a@example.com","b@example.com"),session.replace("access-secret",""),session.replace("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa","guest"))){val bad=SupabaseEmailAuth(config,JsonHttpPort{JsonHttpResponse(200,body)}){now};assertEquals(AuthFailure.SERVER,bad.verify("a@example.com","123456").failure)}}
 @Test fun mapsExpiryRateLimitsAndNonJsonServerErrors()=runBlocking {for((status,body,failure) in listOf(Triple(422,"{\"error_code\":\"otp_expired\"}",AuthFailure.EXPIRED),Triple(429,"{}",AuthFailure.RATE_LIMIT),Triple(503,"<html>upstream error</html>",AuthFailure.SERVER))){val auth=SupabaseEmailAuth(config,JsonHttpPort{JsonHttpResponse(status,body)}){now};assertEquals(failure,auth.verify("a@example.com","111111").failure)}}
 @Test fun unconfiguredDoesNotSendRequests()=runBlocking {val auth=SupabaseEmailAuth(null,JsonHttpPort{error("must not send")}){now};assertEquals(AuthFailure.NOT_CONFIGURED,auth.request("a@example.com").failure)}
 @Test fun configRejectsCleartextCredentialsAndServerSecret(){for(url in listOf("http://fixture.supabase.co","https://user@fixture.supabase.co","https://fixture.supabase.co?token=secret"))assertThrows(IllegalArgumentException::class.java){SupabaseConfig(url,"sb_publishable_fixture")};assertThrows(IllegalArgumentException::class.java){SupabaseConfig(config.url,"sb_secret_forbidden")}}
}
