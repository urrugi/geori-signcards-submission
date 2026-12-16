package com.geori.adapters.remote
import com.geori.application.*
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
class SupabaseAccountsTest {
 private val owner="aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"
 private val session=AuthSession(owner,"a@example.com","private-token","refresh",Instant.MAX)
 private val config=SupabaseConfig("https://fixture.supabase.co","sb_publishable_fixture")
 @Test fun accountOnlyUsesBearerAndStrictlyChecksOwnerCountersAndTypes()=runBlocking {var sent:JsonHttpRequest?=null;var body="""{"owner_id":"$owner","epoch":0,"revision":0,"progress":[],"fences":[]}""";val remote=SupabaseAccounts(config,JsonHttpPort{sent=it;JsonHttpResponse(200,body)});assertNotNull(remote.load(session).value);assertEquals("Bearer private-token",sent!!.headers["Authorization"]);assertFalse(sent.toString().contains("private-token"));for(bad in listOf(body.replace(owner,"bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"),body.replace("\"epoch\":0","\"epoch\":-1"),body.replace("\"revision\":0","\"revision\":\"0\""))){body=bad;assertEquals(AuthFailure.SERVER,remote.load(session).failure)}}
 @Test fun invalidCredentialAndNetworkAreTypedAndNotSuccessful()=runBlocking {assertEquals(AuthFailure.INVALID_CREDENTIAL,SupabaseAccounts(config,JsonHttpPort{JsonHttpResponse(401,"{}")}).load(session).failure);assertEquals(AuthFailure.NETWORK,SupabaseAccounts(config,JsonHttpPort{throw java.io.IOException()}).load(session).failure)}
}
