package com.geori.application
import com.geori.domain.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
class SettingsServiceTest {
 private class Store(p:Preferences=Preferences()):PreferencesPort {val state=MutableStateFlow(p);override val changes=state.asStateFlow();override suspend fun update(transform:(Preferences)->Preferences){state.update(transform)}}
 private class Platform(var app:String?=null,var fail:Boolean=false):PlatformLocalePort {override fun appLanguageTag()=app;override fun deviceLanguageTags()=listOf("ja-JP");override suspend fun applyAppLanguage(tag:String){if(fail)throw IllegalStateException("OS unavailable");app=tag}}
 @Test fun `choice persists guide stage and platform locale`()=runTest {val store=Store();val p=Platform();val service=SettingsService(store,p);service.chooseLanguage(AppLanguage.JA,true);assertEquals("ja",store.state.value.language);assertEquals(IntroStep.GUIDE,store.state.value.intro);assertEquals("ja",p.app);service.finishGuide();assertEquals(IntroStep.COMPLETE,store.state.value.intro)}
 @Test fun `system change overrides last app choice without resetting guide`()=runTest {val store=Store(Preferences("ja","ja",IntroStep.COMPLETE));val p=Platform("en");val settings=SettingsService(store,p).initialize();assertEquals(AppLanguage.EN,settings.language);assertEquals(IntroStep.COMPLETE,settings.value.intro)}
 @Test fun `clearing system app locale returns to device language`()=runTest {val store=Store(Preferences("en","en",IntroStep.COMPLETE));val settings=SettingsService(store,Platform(null)).initialize();assertNull(settings.value.language);assertEquals(AppLanguage.JA,settings.language)}
 @Test fun `mute and intro navigation are saved`()=runTest {val store=Store(Preferences(intro=IntroStep.COMPLETE));val service=SettingsService(store,Platform());service.setSound(false);assertFalse(store.state.value.sound);service.restartIntro();assertEquals(IntroStep.LANGUAGE,store.state.value.intro)}
 @Test fun `failed platform change rolls back only the choice`()=runTest {val before=Preferences("en","en",IntroStep.LANGUAGE,false);val store=Store(before);val service=SettingsService(store,Platform("en",true));assertNotNull(runCatching{service.chooseLanguage(AppLanguage.JA,true)}.exceptionOrNull());assertEquals(before,store.state.value)}
 @OptIn(ExperimentalCoroutinesApi::class)
 @Test fun delayedInitializationCannotOverwriteNewerUserLanguageChoice()=runTest {
  val ready=CompletableDeferred<Unit>();val gate=CompletableDeferred<Unit>()
  val port=object:PreferencesPort{
   val state=MutableStateFlow(Preferences("en","en",IntroStep.COMPLETE,false));override val changes=state.asStateFlow();var first=true
   override suspend fun update(transform:(Preferences)->Preferences){if(first){first=false;ready.complete(Unit);gate.await()};state.update(transform)}
  }
  val platform=Platform("ja");val settings=SettingsService(port,platform)
  val initial=async{settings.initialize()};ready.await()
  val chosen=async{settings.chooseLanguage(AppLanguage.VI,false)};runCurrent()
  gate.complete(Unit);initial.await();chosen.await()
  assertEquals("vi",port.state.value.language);assertEquals("vi",port.state.value.platformLanguage);assertEquals("vi",platform.app);assertEquals(IntroStep.COMPLETE,port.state.value.intro);assertFalse(port.state.value.sound)
 }
}
