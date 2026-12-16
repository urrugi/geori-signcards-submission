package com.geori.adapters.remote
import java.io.*
import java.net.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
class JsonHttpTransportTest {
 private class Connection(val bytes:ByteArray):HttpURLConnection(URL("https://fixture.supabase.co")) {
  var released=false;var closed=false;val sent=ByteArrayOutputStream()
  override fun connect(){};override fun disconnect(){released=true};override fun usingProxy()=false
  override fun getOutputStream():OutputStream=sent
  override fun getResponseCode()=200
  override fun getInputStream():InputStream=object:ByteArrayInputStream(bytes){override fun close(){closed=true;super.close()}}
 }
 private val request=JsonHttpRequest("POST","https://fixture.supabase.co/auth/v1/verify",mapOf("apikey" to "public-key"),"{}")
 @Test fun transportDisallowsRedirectsAndClosesResources()=runBlocking {val c=Connection("{}".toByteArray());val result=UrlConnectionJsonHttp{c}.execute(request);assertEquals(200,result.status);assertFalse(c.instanceFollowRedirects);assertEquals(10000,c.readTimeout);assertTrue(c.released);assertTrue(c.closed);assertEquals("{}",c.sent.toString("UTF-8"))}
 @Test fun oversizedResponsesAreBoundedAndClosed()=runBlocking {val c=Connection(ByteArray(262145));try{UrlConnectionJsonHttp{c}.execute(request);fail("oversized response accepted")}catch(_:IOException){};assertTrue(c.released);assertTrue(c.closed)}
 @Test fun retryAfterSupportsSecondsAndHttpDateWithoutRoundingEarly(){val now=java.time.Instant.parse("2026-10-21T00:00:00.500Z");assertEquals(300L,parseRetryAfter("300",now));assertEquals(60L,parseRetryAfter("Wed, 21 Oct 2026 00:01:00 GMT",now));assertNull(parseRetryAfter("-1",now));assertNull(parseRetryAfter("invalid",now))}

}
