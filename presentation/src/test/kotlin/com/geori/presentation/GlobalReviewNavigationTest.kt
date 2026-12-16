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
class GlobalReviewNavigationTest {
 @Test fun removedHomeCategoryCannotSilentlyRestrictGlobalReview()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
  try {
   val saved=SavedStateHandle(mapOf("category" to Category.FOOD.name));val actions=mutableListOf<StudyAction>()
   val catalog=object:CatalogQueries{override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap());override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()}
   val commands=object:StudyCommands{override suspend fun execute(input:StudyInput,action:StudyAction):StudyOutcome{actions+=action;return StudyOutcome()}}
   val reads=object:StudyQueries{override fun observeHome(category:Category?)=flowOf(HomeSnapshot(StudyStore(),0,0,0,0,emptyMap()))}
   val vm=GeoriViewModel(catalog,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),saved,commands,reads,object:IdGeneratorPort{override fun next()="test"},EmptyWordbookQueries,RecordingPlayback())
   models.put("global",vm);runCurrent()
   vm.startGlobal(StudyMode.OLDEST);runCurrent()
   assertEquals(StudyAction.Start(StudyMode.OLDEST,null),actions.last());assertNull(vm.ui.value.category);assertNull(saved.get<String>("category"))
  }finally{models.clear();Dispatchers.resetMain()}
 }
}
