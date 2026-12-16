package com.geori.adapters.remote
import com.geori.application.*
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
class SupabaseAccountMaintenanceTest {
 private val config=SupabaseConfig("https://fixture.supabase.co","sb_publishable_fixture");private val session=AuthSession("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa","a@example.com","private-token","refresh",Instant.MAX)
 @Test fun resetRequiresHigherEpochAndCorrectServerStatus()=runBlocking {var body="""{"status":"RESET","epoch":1}""";val remote=SupabaseAccountMaintenance(config,JsonHttpPort{JsonHttpResponse(200,body)});assertEquals(1L,remote.reset(session,0,"op").value);for(bad in listOf("""{"status":"RESET","epoch":0}""","""{"status":"APPLIED","epoch":2}""","""{"status":"RESET","epoch":"2"}""")){body=bad;assertEquals(AuthFailure.SERVER,remote.reset(session,0,"op").failure)}}
 @Test fun deleteRequiresStrictTrueAndRecoveryDoesNotNeedBearer()=runBlocking {var sent:JsonHttpRequest?=null;var body="true";val remote=SupabaseAccountMaintenance(config,JsonHttpPort{sent=it;JsonHttpResponse(200,body)});assertNull(remote.delete(session,"op").failure);assertEquals("Bearer private-token",sent!!.headers["Authorization"]);assertFalse(sent.toString().contains("private-token"));assertEquals(true,remote.deletionConfirmed("op",session.ownerId).value);assertNull(sent!!.headers["Authorization"]);body="false";assertEquals(AuthFailure.SERVER,remote.delete(session,"op").failure);assertEquals(false,remote.deletionConfirmed("op",session.ownerId).value);body="\"true\"";assertEquals(AuthFailure.SERVER,remote.delete(session,"op").failure)}
 @Test fun failuresCannotBeMistakenForLogoutOrDeletionSuccess()=runBlocking {for(status in listOf(401,403,429,503)){val remote=SupabaseAccountMaintenance(config,JsonHttpPort{JsonHttpResponse(status,"{}")});assertNotNull(remote.logout(session).failure);assertNotNull(remote.delete(session,"op").failure);assertNotNull(remote.deletionConfirmed("op",session.ownerId).failure)}}
}
