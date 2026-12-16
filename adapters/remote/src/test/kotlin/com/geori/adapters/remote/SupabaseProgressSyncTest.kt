package com.geori.adapters.remote
import com.geori.application.*
import com.geori.domain.*
import java.time.*
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
class SupabaseProgressSyncTest {
 private val id="aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";private val session=AuthSession(id,"a@example.com","secret-token","refresh",Instant.MAX);private val owner=OwnerToken(id);private val word=WordId("0");private val p=WordProgress(word,1,Instant.EPOCH,LocalDate.of(1970,1,2),Rating.GOT);private val op=PendingOperation("00000000-0000-4000-8000-000000000001",word,1,OperationKind.UPSERT,p);private val config=SupabaseConfig("https://fixture.supabase.co","sb_publishable_fixture")
 @Test fun responseCodesPreserveRetryVersusAuthenticationAndValidation()=runBlocking {for((status,reason)in listOf(429 to AuthFailure.RATE_LIMIT,503 to AuthFailure.SERVER,401 to AuthFailure.INVALID_CREDENTIAL,403 to AuthFailure.OWNER_CHANGED,422 to AuthFailure.OWNER_CHANGED)){var request:JsonHttpRequest?=null;val remote=SupabaseProgressSync(config,JsonHttpPort{request=it;JsonHttpResponse(status,"{}")});assertEquals(reason,remote.send(session,owner,op).failure);assertTrue(request!!.body.contains(op.id));assertFalse(request.toString().contains("secret-token"))}}
 @Test fun malformedReplyAndWrongWordCannotAcknowledge()=runBlocking {for(body in listOf("{}","""{"status":"APPLIED","epoch":0,"revision":"1","progress":null}""")){assertEquals(AuthFailure.SERVER,SupabaseProgressSync(config,JsonHttpPort{JsonHttpResponse(200,body)}).send(session,owner,op).failure)}}
}
