package com.geori.adapters.remote

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Bounded HTTPS transport. The caller supplies tokens; this adapter never logs requests. */
class UrlConnectionJsonHttp(private val open:(URL)->HttpURLConnection={it.openConnection() as HttpURLConnection}):JsonHttpPort {
 override suspend fun execute(request:JsonHttpRequest):JsonHttpResponse = withContext(Dispatchers.IO){
  val url=URL(request.url);require(url.protocol=="https")
  val connection=open(url)
  try {
   connection.instanceFollowRedirects=false
   connection.connectTimeout=10000;connection.readTimeout=10000;connection.requestMethod=request.method
   for((key,value) in request.headers)connection.setRequestProperty(key,value)
   val bytes=request.body.toByteArray(Charsets.UTF_8)
   if(bytes.isNotEmpty()){connection.doOutput=true;connection.setFixedLengthStreamingMode(bytes.size);connection.outputStream.use { it.write(bytes) }}
   currentCoroutineContext().ensureActive()
   val status=connection.responseCode
   val stream=if(status in 200..299)connection.inputStream else connection.errorStream
   val output=ByteArrayOutputStream()
   stream?.use { input->
    val chunk=ByteArray(8192)
    while(true){currentCoroutineContext().ensureActive();val count=input.read(chunk);if(count<0)break;if(output.size()+count>262144)throw IOException("Response too large");output.write(chunk,0,count)}
   }
   JsonHttpResponse(status,output.toString("UTF-8"),parseRetryAfter(connection.getHeaderField("Retry-After"),java.time.Instant.now()))
  }finally{connection.disconnect()}
 }
}

internal fun parseRetryAfter(value:String?,now:java.time.Instant):Long? {
 if(value==null)return null
 val seconds=value.trim().toLongOrNull() ?: runCatching{val duration=java.time.Duration.between(now,java.time.ZonedDateTime.parse(value,java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant());if(duration.isNegative)0L else Math.addExact(duration.seconds,if(duration.nano>0)1L else 0L)}.getOrNull()
 return seconds?.takeIf{it in 0..31536000}
}
