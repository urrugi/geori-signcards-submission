package com.geori.adapters.platform
import android.app.Activity
import android.content.Intent
import android.net.Uri
import com.geori.application.ExternalBrowserPort
class AndroidExternalBrowser(private val activity:Activity):ExternalBrowserPort {
 override fun open(url:String):Boolean {
  val uri=Uri.parse(url)
  if(uri.scheme!="https" || uri.host?.endsWith(".supabase.co")!=true || uri.userInfo!=null)return false
  return try {activity.startActivity(Intent(Intent.ACTION_VIEW,uri).addCategory(Intent.CATEGORY_BROWSABLE));true}catch(_:android.content.ActivityNotFoundException){false}
 }
}
