package com.geori.adapters.remote
import java.net.URI
class SupabaseConfig(val url:String,val publishableKey:String) {
 init { val uri=URI(url);require(uri.scheme=="https" && uri.host?.endsWith(".supabase.co")==true && uri.port==-1 && uri.userInfo==null && uri.query==null && uri.fragment==null && uri.path.isNullOrEmpty());require(publishableKey.matches(Regex("sb_publishable_[A-Za-z0-9_-]+"))) }
 override fun toString()="SupabaseConfig(REDACTED)"
}
class JsonHttpRequest(val method:String,val url:String,val headers:Map<String,String>,val body:String) {override fun toString()="JsonHttpRequest(REDACTED)"}
class JsonHttpResponse(val status:Int,val body:String,val retryAfterSeconds:Long?=null)
fun interface JsonHttpPort { suspend fun execute(request:JsonHttpRequest):JsonHttpResponse }
