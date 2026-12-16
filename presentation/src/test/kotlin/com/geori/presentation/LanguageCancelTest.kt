package com.geori.presentation
import androidx.lifecycle.*
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Test
import org.junit.Assert.*
@OptIn(ExperimentalCoroutinesApi::class)
class LanguageCancelTest {
 @Test fun cancelRestoresEachOriginAndKeepsLanguageAndFilters()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
  try { for(origin in listOf(Route.HOME,Route.WORDBOOK,Route.SETTINGS)){
   val saved=SavedStateHandle(mapOf("route" to origin.name,"bookQuery" to "exit","bookIndex" to 3,"bookOffset" to 12))
   val catalog=object:CatalogQueries{override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap());override suspend fun image(id:WordId,thumbnail:Boolean)=error("unused")}
   val prefs=MemoryPreferences(Preferences(language="en",platformLanguage="en",intro=IntroStep.COMPLETE))
   val vm=GeoriViewModel(catalog,SettingsService(prefs,FakePlatformLocale("en")),saved,object:StudyCommands{override suspend fun execute(input:StudyInput,action:StudyAction)=error("unused")},object:StudyQueries{override fun observeHome(category:Category?)=flowOf(HomeSnapshot(StudyStore(),0,0,0,0,emptyMap()))},object:IdGeneratorPort{override fun next()="unused"},EmptyWordbookQueries,RecordingPlayback())
   models.put(origin.name,vm);runCurrent();vm.openLanguage();vm.selectLanguage(AppLanguage.JA);vm.back();runCurrent()
   assertEquals(origin,vm.ui.value.route);assertEquals(AppLanguage.EN,vm.ui.value.language);assertEquals("exit",vm.ui.value.bookFilter.query);assertEquals(3,vm.bookIndex());assertEquals(12,vm.bookOffset())
   vm.openLanguage();assertEquals(AppLanguage.EN,vm.ui.value.pendingLanguage);vm.selectLanguage(AppLanguage.JA);vm.confirmLanguage();runCurrent();assertEquals(origin,vm.ui.value.route);assertEquals(AppLanguage.JA,vm.ui.value.language)
  }}finally{models.clear();Dispatchers.resetMain()}
 }
}
