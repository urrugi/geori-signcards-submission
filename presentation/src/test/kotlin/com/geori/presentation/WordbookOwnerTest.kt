package com.geori.presentation
import androidx.lifecycle.*
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.*
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WordbookOwnerTest {
 @Test fun changingOwnerCannotKeepPreviousOwnersLearningDatesVisible()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
  try {
   val id=WordId("0");val word=WordDefinition(id,"출구","chulgu",Category.TRANSPORT,0,"출구예요","chulguyeyo")
   val copy=LearningCopy(id,AppLanguage.EN,"Exit","context","example","tip")
   val progress=WordProgress(id,1,Instant.EPOCH,LocalDate.of(2026,10,21),Rating.GOT)
   val before=StudyStore(owner=OwnerToken("old",generation=1),version=4,progress=mapOf(id to progress))
   fun home(s:StudyStore)=HomeSnapshot(s,1,0,0,0,emptyMap())
   val homes=MutableStateFlow(home(before));val oldRows=WordbookSnapshot(before.owner,before.version,AppLanguage.EN,listOf(WordbookEntry(word,copy,progress)));val rows=MutableStateFlow(oldRows)
   val book=object:WordbookQueries{override fun observe(language:AppLanguage,query:String,category:Category?,status:WordStatus)=rows}
   val queries=object:CatalogQueries{override suspend fun load()=CatalogSnapshot(listOf(word),emptyMap(),emptyMap());override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()}
   val vm=GeoriViewModel(queries,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),SavedStateHandle(),object:StudyCommands{override suspend fun execute(input:StudyInput,action:StudyAction)=StudyOutcome()},object:StudyQueries{override fun observeHome(category:Category?)=homes},object:IdGeneratorPort{override fun next()="unused"},book,RecordingPlayback())
   models.put("owner-book",vm);runCurrent();assertEquals(progress,vm.ui.value.book!!.single().progress)
   val newer=before.copy(owner=OwnerToken("new",generation=2),version=5,progress=emptyMap())
   homes.value=home(newer);runCurrent()
   assertNull(vm.ui.value.book)
   rows.value=oldRows.copy(version=3);runCurrent();assertNull(vm.ui.value.book)
   val newRows=WordbookSnapshot(newer.owner,newer.version,AppLanguage.EN,listOf(WordbookEntry(word,copy,null)))
   rows.value=newRows;runCurrent();assertNull(vm.ui.value.book!!.single().progress)
   rows.value=oldRows;runCurrent();assertNull(vm.ui.value.book!!.single().progress);assertEquals(newer.owner,vm.ui.value.bookOwner)
   // A future query can arrive before the matching home snapshot; it must be reconsidered later.
   val progressAgain=progress.copy(stage=0,rating=Rating.AGAIN)
   rows.value=newRows.copy(version=6,entries=listOf(WordbookEntry(word,copy,progressAgain)));runCurrent();assertNull(vm.ui.value.book!!.single().progress)
   homes.value=home(newer.copy(version=6,progress=mapOf(id to progressAgain)));runCurrent();assertEquals(progressAgain,vm.ui.value.book!!.single().progress)
   rows.value=newRows;runCurrent();assertEquals(progressAgain,vm.ui.value.book!!.single().progress)
  }finally{models.clear();runCurrent();Dispatchers.resetMain()}
 }
}
