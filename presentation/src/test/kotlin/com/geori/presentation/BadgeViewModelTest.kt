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
import java.time.*

@OptIn(ExperimentalCoroutinesApi::class)
class BadgeViewModelTest {
 @Test fun badgesNavigateWithoutSpendingAndCelebrationsClearOnUndoAndOwnerChange()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
  try {
   val words=(0..9).map{WordDefinition(WordId("$it"),"단어","daneo",Category.FOOD,it,"예문","yemun")}
   val lesson=LessonDefinition("food-one",LessonTopic.FOOD,words.map{it.id},0)
   val db=MemoryStudyStore(StudyStore(progress=words.take(9).associate{it.id to WordProgress(it.id,1,Instant.EPOCH,LocalDate.of(2099,1,1),Rating.GOT)}))
   val catalog=object:ContentCatalogPort{override fun words()=words;override fun lessons()=listOf(lesson)}
   val queries=object:CatalogQueries{override suspend fun load()=CatalogSnapshot(words,emptyMap(),emptyMap(),listOf(lesson));override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()}
   val clock=object:ClockPort{override fun instant()=Instant.parse("2026-10-27T00:00:00Z");override fun zone()=ZoneId.of("Asia/Seoul")}
   var n=0;val ids=object:IdGeneratorPort{override fun next()="id-${++n}"}
   val reads=object:StudyQueries{override fun observeHome(category:Category?)=db.changes.map{HomeSnapshot(it,10,it.progress.size,0,0,emptyMap())}}
   val saved=SavedStateHandle();val settings=SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale())
   fun model(handle:SavedStateHandle)=GeoriViewModel(queries,settings,handle,StudyService(db,catalog,clock,ids),reads,ids,EmptyWordbookQueries,RecordingPlayback())
   val vm=model(saved);models.put("badges",vm);runCurrent();val before=db.changes.value
   vm.navigate(Route.BADGES);vm.openBadgeTopic(LessonTopic.FOOD);runCurrent();assertEquals(Route.LESSONS,vm.ui.value.route);assertEquals(LessonTopic.FOOD,vm.ui.value.lessonTopic)
   vm.back();assertEquals(Route.BADGES,vm.ui.value.route);vm.back();vm.openLessons();vm.back();assertEquals(Route.HOME,vm.ui.value.route);assertEquals(before,db.changes.value)
   vm.start(StudyMode.UNSEEN);runCurrent();vm.studyAction(StudyAction.Reveal);runCurrent();vm.studyAction(StudyAction.Rate(Rating.GOT));runCurrent()
   assertTrue("words-all" in vm.ui.value.newBadgeIds);assertTrue(vm.badges().first{it.id=="topic-food"}.earned)
   val recreated=model(SavedStateHandle(mapOf("route" to Route.STUDY.name)));models.put("recreated",recreated);runCurrent();assertTrue(recreated.ui.value.newBadgeIds.isEmpty())
   vm.reload();runCurrent();assertTrue(vm.ui.value.newBadgeIds.isEmpty())
   vm.studyAction(StudyAction.Undo);runCurrent();assertTrue(vm.ui.value.newBadgeIds.isEmpty());assertFalse(vm.badges().first{it.id=="topic-food"}.earned)
   vm.studyAction(StudyAction.Rate(Rating.GOT));runCurrent();assertTrue(vm.ui.value.newBadgeIds.isEmpty())
   db.transact{write(read().copy(owner=OwnerToken("account",generation=1),version=read().version+1,session=null,progress=emptyMap(),announcedBadgeIds=emptySet()))};runCurrent()
   assertTrue(vm.ui.value.newBadgeIds.isEmpty());assertFalse(vm.badges().any{it.earned});assertEquals(Route.HOME,vm.ui.value.route)
  }finally{models.clear();Dispatchers.resetMain()}
 }
}
