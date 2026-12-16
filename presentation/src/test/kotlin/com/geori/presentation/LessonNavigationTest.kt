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
class LessonNavigationTest {
 @Test fun replacementKeepsLessonIdentityAndCancelClearsIt()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
  try {
   val ids=(0..7).map{WordId("$it")};val lesson=LessonDefinition("food-first",LessonTopic.FOOD,ids,0)
   val catalog=object:CatalogQueries {override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap(),listOf(lesson));override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()}
   val actions=mutableListOf<StudyAction>();val commands=object:StudyCommands{override suspend fun execute(input:StudyInput,action:StudyAction):StudyOutcome{actions+=action;return StudyOutcome(failure=StudyFailure.REPLACE_REQUIRED)}}
   val reads=object:StudyQueries{override fun observeHome(category:Category?)=flowOf(HomeSnapshot(StudyStore(),8,0,0,0,emptyMap()))}
   val saved=SavedStateHandle();val vm=GeoriViewModel(catalog,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),saved,commands,reads,object:IdGeneratorPort{override fun next()="test"},EmptyWordbookQueries,RecordingPlayback())
   models.put("lessons",vm);runCurrent();vm.startLesson(lesson.id);runCurrent()
   assertEquals(lesson.id,vm.ui.value.replaceLessonId);vm.replaceStudy();runCurrent()
   assertEquals(StudyAction.Start(StudyMode.LEARN,replace=true,lessonId=lesson.id),actions.last())
   vm.dismissStudyDialog();assertNull(vm.ui.value.replaceLessonId);assertNull(vm.ui.value.replaceMode)
   vm.lessonTopic(LessonTopic.SAFETY);assertEquals("SAFETY",saved.get<String>("lessonTopic"))
  }finally{models.clear();Dispatchers.resetMain()}
 }
 @Test fun nextLessonStaysInTopicAndExistingUnfinishedLessonResumes()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
  try {
   val ids=(0..7).map{WordId("$it")};val first=LessonDefinition("food-first",LessonTopic.FOOD,ids,0);val next=LessonDefinition("food-next",LessonTopic.FOOD,ids,2);val other=LessonDefinition("stay-first",LessonTopic.STAY,ids,1)
   val catalog=object:CatalogQueries{override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap(),listOf(first,other,next));override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()}
   val business=StudyBusinessState(ids,ids,StudyMode.LEARN,null,ids.associateWith{0},lessonId=first.id)
   val snapshots=MutableStateFlow(HomeSnapshot(StudyStore(session=StudySession("session",business)),8,0,0,0,emptyMap()))
   val reads=object:StudyQueries{override fun observeHome(category:Category?)=snapshots}
   val actions=mutableListOf<StudyAction>();val commands=object:StudyCommands{override suspend fun execute(input:StudyInput,action:StudyAction):StudyOutcome{actions+=action;return StudyOutcome()}}
   val vm=GeoriViewModel(catalog,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),SavedStateHandle(),commands,reads,object:IdGeneratorPort{override fun next()="test"},EmptyWordbookQueries,RecordingPlayback())
   models.put("next",vm);runCurrent();assertEquals(next,vm.nextLesson())
   vm.startLesson(first.id);runCurrent();assertEquals(StudyAction.Resume,actions.last())
   vm.continueLearning();runCurrent();assertEquals(StudyAction.Start(StudyMode.LEARN,replace=true,lessonId=next.id),actions.last())
   snapshots.value=snapshots.value.copy(store=snapshots.value.store.copy(version=1,session=StudySession("next",business.copy(lessonId=next.id,phase=StudyPhase.RESULT,queue=emptyList()))));runCurrent();assertNull(vm.nextLesson())
   vm.continueLearning();runCurrent();assertEquals(StudyAction.Start(StudyMode.LEARN,replace=true,lessonId=next.id),actions.last())
  }finally{models.clear();Dispatchers.resetMain()}
 }
}
