package com.geori.adapters.remote
import com.geori.application.*
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
class SupabaseSessionRefreshTest {
 private val c=SupabaseConfig("https://fixture.supabase.co","sb_publishable_fixture")
 @Test fun expiredRefreshAndTransientFailureHaveDifferentOutcomes()=runBlocking {for((code,reason) in listOf(400 to AuthFailure.INVALID_CREDENTIAL,401 to AuthFailure.INVALID_CREDENTIAL,429 to AuthFailure.RATE_LIMIT,503 to AuthFailure.SERVER)){var sent:JsonHttpRequest?=null;val remote=SupabaseSessionRefresh(c,JsonHttpPort{sent=it;JsonHttpResponse(code,"{}")}){Instant.EPOCH};assertEquals(reason,remote.refresh("private-fixture").failure);assertTrue(sent!!.url.endsWith("grant_type=refresh_token"));assertTrue(sent!!.body.contains("private-fixture"));assertFalse(sent.toString().contains("private-fixture"))}}
 @Test fun malformedSuccessAndMissingConfigurationAreNotAuthentication()=runBlocking {assertEquals(AuthFailure.SERVER,SupabaseSessionRefresh(c,JsonHttpPort{JsonHttpResponse(200,"{}")}){Instant.EPOCH}.refresh("token").failure);assertEquals(AuthFailure.NOT_CONFIGURED,SupabaseSessionRefresh(null,JsonHttpPort{error("not called")}){Instant.EPOCH}.refresh("token").failure)}
}
