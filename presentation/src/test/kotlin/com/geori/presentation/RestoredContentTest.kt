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
class RestoredContentTest {
 @Test fun removedPhotoDetailAndSessionRoutesReturnToUsableScreens()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
  try{
   for(route in listOf(Route.PHOTO,Route.WORD_DETAIL,Route.STUDY,Route.LANGUAGE)){
    val saved=SavedStateHandle(mapOf("route" to route.name,"photoWord" to "999","detailWord" to "invalid","languageOrigin" to Route.PHOTO.name))
    val catalog=object:CatalogQueries{override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap());override suspend fun image(id:WordId,thumbnail:Boolean)=error("removed image must not load")}
    val commands=object:StudyCommands{override suspend fun execute(input:StudyInput,action:StudyAction)=error("no study command")}
    val reads=object:StudyQueries{override fun observeHome(category:Category?)=flowOf(HomeSnapshot(StudyStore(),0,0,0,0,emptyMap()))}
    val reconciliation=object:CatalogReconciliation{override suspend fun reconcile()=StudyOutcome(state=StudyStore())}
    val vm=GeoriViewModel(catalog,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),saved,commands,reads,object:IdGeneratorPort{override fun next()="unused"},EmptyWordbookQueries,RecordingPlayback(),reconciliation)
    models.put(route.name,vm);runCurrent()
    if(route==Route.LANGUAGE){vm.confirmLanguage();runCurrent()}
    assertFalse(vm.ui.value.loading);assertNull(vm.ui.value.error);assertEquals(if(route==Route.STUDY)Route.HOME else Route.WORDBOOK,vm.ui.value.route)
   }
  }finally{models.clear();Dispatchers.resetMain()}
 }
}
