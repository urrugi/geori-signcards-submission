package com.geori.presentation
import androidx.lifecycle.*
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeRetryTest {
    @Test fun remoteSessionRemovalReturnsHomeAndStopsPreviousAudio()=runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
        try {
            val word=WordId("0");val session=StudySession("remote-reset",StudyBusinessState(listOf(word),listOf(word),StudyMode.LEARN,null,mapOf(word to 0)))
            val before=StudyStore(owner=OwnerToken("account"),session=session)
            fun home(store:StudyStore)=HomeSnapshot(store,1,0,0,0,emptyMap())
            val snapshots=MutableStateFlow(home(before));val reads=object:StudyQueries{override fun observeHome(category:Category?)=snapshots}
            val catalog=object:CatalogQueries{override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap());override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()}
            val playback=RecordingPlayback();val saved=SavedStateHandle()
            val vm=GeoriViewModel(catalog,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),saved,object:StudyCommands{override suspend fun execute(input:StudyInput,action:StudyAction)=StudyOutcome()},reads,object:IdGeneratorPort{override fun next()="reset"},EmptyWordbookQueries,playback)
            models.put("remote-reset",vm);runCurrent();vm.navigate(Route.STUDY);vm.play(word,ClipKind.WORD);runCurrent();assertEquals(AudioStatus.PLAYING,vm.audio.value.status)
            snapshots.value=home(before.copy(owner=before.owner.copy(progressEpoch=1,generation=1),version=1,session=null));runCurrent()
            assertEquals(Route.HOME,vm.ui.value.route);assertEquals("HOME",saved.get<String>("route"));assertEquals(AudioStatus.IDLE,vm.audio.value.status)
        }finally{models.clear();Dispatchers.resetMain()}
    }
    @Test fun delayedAcceptedCommandCannotReplaceNewerOwnerOrBusinessSnapshot()=runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
        try {
            for(changeOwner in listOf(false,true)) {
                val gate=CompletableDeferred<Unit>();val word=WordId("0")
                val session=StudySession("old-owner-session",StudyBusinessState(listOf(word),listOf(word),StudyMode.LEARN,null,mapOf(word to 0)))
                val before=StudyStore(version=7);val accepted=before.copy(version=8,session=session)
                val newer=before.copy(version=9,owner=if(changeOwner)OwnerToken("new-account",generation=1)else before.owner)
                fun home(s:StudyStore)=HomeSnapshot(s,1,0,0,0,emptyMap())
                val snapshots=MutableStateFlow(home(before));val reads=object:StudyQueries{override fun observeHome(category:Category?)=snapshots}
                val catalog=object:CatalogQueries{override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap());override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()}
                val commands=object:StudyCommands{override suspend fun execute(input:StudyInput,action:StudyAction):StudyOutcome{gate.await();return StudyOutcome(state=accepted)}}
                val vm=GeoriViewModel(catalog,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),SavedStateHandle(),commands,reads,object:IdGeneratorPort{override fun next()="late-start"},EmptyWordbookQueries,RecordingPlayback())
                models.put("late-$changeOwner",vm);runCurrent();vm.start(StudyMode.LEARN);runCurrent();assertTrue(vm.ui.value.saving)
                snapshots.value=home(newer);runCurrent();assertEquals(newer,vm.ui.value.home!!.store)
                gate.complete(Unit);runCurrent();assertEquals(newer,vm.ui.value.home!!.store);assertEquals(Route.HOME,vm.ui.value.route);assertFalse(vm.ui.value.saving)
            }
        }finally{models.clear();Dispatchers.resetMain()}
    }
    @Test fun navigationAndPhotoMetadataStayPutUntilAcceptedRatingFinishes()=runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
        try {
            val gate=CompletableDeferred<Unit>();val word=WordId("0")
            val session=StudySession("pending",StudyBusinessState(listOf(word),listOf(word),StudyMode.LEARN,null,mapOf(word to 0),revealed=true))
            val before=StudyStore(session=session);val accepted=before.copy(version=1)
            val reads=object:StudyQueries{override fun observeHome(category:Category?)=flowOf(HomeSnapshot(before,1,0,0,0,emptyMap()))}
            val definition=WordDefinition(word,"출구","chulgu",Category.TRANSPORT,0,"출구예요","chulguyeyo")
            val catalog=object:CatalogQueries{override suspend fun load()=CatalogSnapshot(listOf(definition),emptyMap(),emptyMap());override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()}
            val commands=object:StudyCommands{override suspend fun execute(input:StudyInput,action:StudyAction):StudyOutcome{gate.await();return StudyOutcome(state=accepted)}}
            val saved=SavedStateHandle();val vm=GeoriViewModel(catalog,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),saved,commands,reads,object:IdGeneratorPort{override fun next()="pending-command"},EmptyWordbookQueries,RecordingPlayback())
            models.put("pending-navigation",vm);runCurrent();vm.navigate(Route.STUDY)
            vm.studyAction(StudyAction.Rate(Rating.GOT));runCurrent();assertTrue(vm.ui.value.saving)
            vm.navigate(Route.WORDBOOK);vm.zoom(word);vm.openWord(word);vm.openLanguage();vm.showGuide()
            assertEquals(Route.STUDY,vm.ui.value.route)
            assertNull(saved.get<String>("photoWord"));assertNull(saved.get<String>("detailWord"));assertNull(saved.get<String>("languageOrigin"));assertNull(saved.get<Boolean>("guideReplay"))
            gate.complete(Unit);runCurrent();assertFalse(vm.ui.value.saving);assertEquals(accepted,vm.ui.value.home!!.store);assertEquals(Route.STUDY,vm.ui.value.route)
            vm.zoom(word);assertEquals(Route.PHOTO,vm.ui.value.route)
        }finally{models.clear();Dispatchers.resetMain()}
    }
    @Test fun delayedHomeSnapshotCannotUndoAcceptedCommitOrOwnerSwitch()=runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
        try {
            for(changeOwner in listOf(false,true)) {
                val before=StudyStore(version=7)
                val accepted=before.copy(version=8,owner=if(changeOwner)before.owner.copy(progressEpoch=1,generation=1)else before.owner)
                fun home(store:StudyStore)=HomeSnapshot(store,134,0,0,0,emptyMap())
                val snapshots=MutableSharedFlow<HomeSnapshot>(replay=1).apply{tryEmit(home(before))}
                val reads=object:StudyQueries {override fun observeHome(category:Category?)=snapshots}
                val catalog=object:CatalogQueries {
                    override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap())
                    override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()
                }
                val commands=object:StudyCommands {override suspend fun execute(input:StudyInput,action:StudyAction)=StudyOutcome(state=accepted)}
                val ids=object:IdGeneratorPort {override fun next()="cmd"}
                val vm=GeoriViewModel(catalog,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),SavedStateHandle(),commands,reads,ids,EmptyWordbookQueries,RecordingPlayback())
                models.put("vm-$changeOwner",vm);runCurrent()
                vm.studyAction(if(changeOwner)StudyAction.Reset else StudyAction.Rate(Rating.GOT));runCurrent()
                snapshots.emit(home(before));runCurrent()
                assertEquals(accepted,vm.ui.value.home!!.store)
                val next=accepted.copy(version=9)
                snapshots.emit(home(next));runCurrent();assertEquals(next,vm.ui.value.home!!.store)
            }
        }finally{models.clear();Dispatchers.resetMain()}
    }
    @Test fun systemBackCannotLeaveWhileRatingIsCommitting()=runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler));val models=ViewModelStore()
        try {
            val gate=CompletableDeferred<Unit>()
            val word=WordId("0");val session=StudySession("visible",StudyBusinessState(listOf(word),listOf(word),StudyMode.LEARN,null,mapOf(word to 0),revealed=true))
            val reads=object:StudyQueries { override fun observeHome(category:Category?)=flowOf(HomeSnapshot(StudyStore(session=session),134,0,0,0,emptyMap())) }
            val catalog=object:CatalogQueries {
                override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap())
                override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()
            }
            val commands=object:StudyCommands { override suspend fun execute(input:StudyInput,action:StudyAction):StudyOutcome {gate.await();return StudyOutcome(state=StudyStore(version=1))} }
            val ids=object:IdGeneratorPort { override fun next()="cmd" }
            val vm=GeoriViewModel(catalog,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),SavedStateHandle(),commands,reads,ids,EmptyWordbookQueries,RecordingPlayback())
            models.put("vm",vm);runCurrent();vm.navigate(Route.STUDY)
            vm.studyAction(StudyAction.Rate(Rating.GOT));runCurrent()
            assertTrue(vm.ui.value.saving)
            vm.back()
            assertEquals(Route.STUDY,vm.ui.value.route)
            gate.complete(Unit);runCurrent()
        } finally {models.clear();Dispatchers.resetMain()}
    }
    @Test fun failedHomeObserverIsRestartedByRetry()=runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val models=ViewModelStore()
        try {
            val gate=CompletableDeferred<Unit>(); var attempts=0
            val reads=object:StudyQueries {
                override fun observeHome(category:Category?)=flow {
                    if(attempts++==0){gate.await();throw IOException("injected")}
                    emit(HomeSnapshot(StudyStore(),134,0,0,0,StudyMode.entries.associateWith { 0 }))
                }
            }
            val catalog=object:CatalogQueries {
                override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap())
                override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()
            }
            val commands=object:StudyCommands { override suspend fun execute(input:StudyInput,action:StudyAction)=StudyOutcome() }
            val ids=object:IdGeneratorPort { override fun next()="unused" }
            val vm=GeoriViewModel(catalog,SettingsService(MemoryPreferences(Preferences(intro=IntroStep.COMPLETE)),FakePlatformLocale()),SavedStateHandle(),commands,reads,ids,EmptyWordbookQueries,RecordingPlayback())
            models.put("vm",vm)
            runCurrent();gate.complete(Unit);runCurrent()
            assertEquals(UiFailure.CONTENT,vm.ui.value.error)
            vm.reload();runCurrent()
            assertEquals(134,vm.ui.value.home?.total)
            assertNull(vm.ui.value.error)
        } finally { models.clear();Dispatchers.resetMain() }
    }
}
