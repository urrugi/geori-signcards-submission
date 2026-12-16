package com.geori.application
import com.geori.domain.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
enum class IntroStep { LANGUAGE, GUIDE, COMPLETE }
data class Preferences(val language:String?=null,val platformLanguage:String?=null,val intro:IntroStep=IntroStep.LANGUAGE,val sound:Boolean=true,val firstLessonResult:String?=null)
data class EffectivePreferences(val value:Preferences,val language:AppLanguage)
interface PreferencesPort { val changes:Flow<Preferences>;suspend fun update(transform:(Preferences)->Preferences) }
interface PlatformLocalePort { fun appLanguageTag():String?;fun deviceLanguageTags():List<String>;suspend fun applyAppLanguage(tag:String) }
interface PreferencesCommands {
 val changes:Flow<EffectivePreferences>
 suspend fun initialize():EffectivePreferences
 suspend fun chooseLanguage(language:AppLanguage,onboarding:Boolean)
 suspend fun finishGuide()
 suspend fun restartIntro()
 suspend fun setSound(enabled:Boolean)
 suspend fun recordFirstLessonResult(sessionId:String)
}
class SettingsService(private val port:PreferencesPort,private val platform:PlatformLocalePort):PreferencesCommands {
 private val lock=Mutex()
 override val changes=port.changes.map { EffectivePreferences(it,LocaleSelectionPolicy.select(it.language,platform.deviceLanguageTags())) }
 override suspend fun initialize():EffectivePreferences = lock.withLock {
  val before=port.changes.first();val actual=platform.appLanguageTag()?.takeIf{it.isNotBlank()}
  if(before.platformLanguage!=actual)port.update { it.copy(language=actual?.let{tag->LocaleSelectionPolicy.select(null,listOf(tag)).tag},platformLanguage=actual) }
  changes.first()
 }
 override suspend fun chooseLanguage(language:AppLanguage,onboarding:Boolean) = lock.withLock {
  val before=port.changes.first();val wantedIntro=if(onboarding)IntroStep.GUIDE else before.intro
  port.update { it.copy(language=language.tag,platformLanguage=language.tag,intro=wantedIntro) }
  try { platform.applyAppLanguage(language.tag) }
  catch(e:Exception) {
   withContext(NonCancellable) {
    if(platform.appLanguageTag()!=language.tag)port.update { current ->
     if(current.language==language.tag && current.platformLanguage==language.tag && current.intro==wantedIntro)current.copy(language=before.language,platformLanguage=before.platformLanguage,intro=before.intro)else current
    }
   }
   throw e
  }
 }
 override suspend fun finishGuide() = lock.withLock { port.update{it.copy(intro=IntroStep.COMPLETE)} }
 override suspend fun restartIntro() = lock.withLock { port.update{it.copy(intro=IntroStep.LANGUAGE)} }
 override suspend fun setSound(enabled:Boolean) = lock.withLock { port.update{it.copy(sound=enabled)} }
 override suspend fun recordFirstLessonResult(sessionId:String) = lock.withLock {
  port.update { current -> if(current.firstLessonResult==null)current.copy(firstLessonResult=sessionId) else current }
 }
}
