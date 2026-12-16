package com.geori.adapters.platform
import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.geori.application.PlatformLocalePort
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
class AndroidLocales(private val context:Context,private val main:CoroutineDispatcher):PlatformLocalePort {
 override fun appLanguageTag():String?=if(Build.VERSION.SDK_INT>=33)context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags().ifBlank{null}else AppCompatDelegate.getApplicationLocales().toLanguageTags().ifBlank{null}
 override fun deviceLanguageTags():List<String> {val locales=if(Build.VERSION.SDK_INT>=33)context.getSystemService(LocaleManager::class.java).systemLocales else Resources.getSystem().configuration.locales;return (0 until locales.size()).map{locales[it].toLanguageTag()} }
 override suspend fun applyAppLanguage(tag:String)=withContext(main) {AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))}
}
