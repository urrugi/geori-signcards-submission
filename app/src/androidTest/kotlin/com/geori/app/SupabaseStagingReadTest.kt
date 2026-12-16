package com.geori.app

import com.geori.adapters.remote.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Read-only staging probe; sends no email and creates no account. */
class SupabaseStagingReadTest {
 @Test fun hostedGatewayRejectsAnonymousDataAccess()=runBlocking {
  assumeTrue("Hosted probes are explicit opt-in, not part of offline regression", androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("runHostedStaging")=="true")
  assumeTrue(BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank())
  val http=UrlConnectionJsonHttp()
  val headers=mapOf("apikey" to BuildConfig.SUPABASE_PUBLISHABLE_KEY,"Content-Type" to "application/json")
  val base=BuildConfig.SUPABASE_URL
  val settings=http.execute(JsonHttpRequest("GET",base+"/auth/v1/settings",headers,""))
  assertEquals(200,settings.status)
  val read=http.execute(JsonHttpRequest("GET",base+"/rest/v1/latest_progress?select=word_id",headers,""))
  assertEquals(401,read.status)
  val write=http.execute(JsonHttpRequest("POST",base+"/rest/v1/rpc/sync_progress",headers,"""{"p_operation_id":"c0102100-0000-4000-8000-000000000002","p_epoch":0,"p_kind":"RESET","p_word_id":null,"p_snapshot":null}"""))
  assertEquals(401,write.status)
 }
}
