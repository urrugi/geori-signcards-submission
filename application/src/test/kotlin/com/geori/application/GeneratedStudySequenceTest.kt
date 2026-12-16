package com.geori.application

import com.geori.domain.*
import com.geori.testing.*
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GeneratedStudySequenceTest {
 @Test fun oneThousandReproducibleSequencesMaintainInvariants()=runTest {
  repeat(1000) { seed ->
   val random=Random(seed);var serial=0;var now=Instant.parse("2026-10-21T00:00:00Z")
   val words=(0..13).map { WordDefinition(WordId("$it"),"단어","daneo",Category.entries[it%4],it,"예문","yemun",it!=13) }
   val db=MemoryStudyStore();val preferences=MemoryPreferences();val settings=SettingsService(preferences,FakePlatformLocale())
   val service=StudyService(db,object:ContentCatalogPort{override fun words()=words},object:ClockPort{override fun instant()=now;override fun zone()=ZoneId.of("Asia/Seoul")},object:IdGeneratorPort{override fun next()="s${seed}-${++serial}"})
   val events=MutableSharedFlow<AudioEvent>(extraBufferCapacity=16);val scope=CoroutineScope(backgroundScope.coroutineContext+Job(backgroundScope.coroutineContext[Job]))
   var activePlayers=0
   val player=PlaybackCoordinator(object:AudioCatalogPort{override suspend fun clip(wordId:WordId,kind:ClipKind)=AudioAsset(wordId,kind,"asset", "sha")},object:AudioOutputPort{
    override val events=events
    override suspend fun play(request:Long,asset:AudioAsset){activePlayers++;assertEquals(1,activePlayers)}
    override suspend fun stop(){activePlayers=0}
   },scope);runCurrent()
   val trace=mutableListOf<String>()
   fun input(state:StudyStore=db.changes.value)=StudyInput("c${seed}-${++serial}",state.owner,state.version,state.session?.id,state.session?.business?.let{it.detailId?:it.queue.firstOrNull()})
   try {
    repeat(80) { step ->
     val before=db.changes.value;val priorAudio=player.state.value;val action=when(random.nextInt(14)) {
      0->StudyAction.Start(StudyMode.entries.random(random),replace=true)
      1->StudyAction.Undo;2->StudyAction.Pause;3->StudyAction.Resume;4->StudyAction.Reset
      else->before.session?.business?.let { b -> when {b.paused->StudyAction.Resume;b.phase==StudyPhase.DETAIL->StudyAction.Continue;b.phase==StudyPhase.RESULT->StudyAction.Start(StudyMode.LEARN);!b.revealed->StudyAction.Reveal;else->StudyAction.Rate(if(random.nextBoolean())Rating.GOT else Rating.AGAIN)} }?:StudyAction.Start(StudyMode.LEARN)
     }
     trace+="$step:$action";val command=input(before)
     val result=service.execute(command,action);val after=db.changes.value
     if(result.failure!=null)assertEquals(before,after) else {
      assertEquals(before.version+1,after.version)
      if(action !is StudyAction.Rate && action!=StudyAction.Undo && action!=StudyAction.Reset)assertEquals(before.progress,after.progress)
      if(action!=StudyAction.Reset)before.fences.forEach { (id,fence)->assertTrue(after.fences.getValue(id).localVersion>=fence.localVersion) }
      if(action is StudyAction.Rate){val id=before.session!!.business.queue.first();val p=after.progress.getValue(id);assertEquals(now,p.lastLearnedAt);assertEquals(action.rating,p.rating);assertEquals(before.fences[id]?.localVersion?.plus(1)?:1,after.fences.getValue(id).localVersion)}
      if(action==StudyAction.Undo){val undo=before.undo!!;assertEquals(undo.progress,after.progress[undo.wordId]);assertEquals(undo.business.copy(revealed=true,paused=false),after.session!!.business);assertTrue(after.fences.getValue(undo.wordId).localVersion>before.fences.getValue(undo.wordId).localVersion)}
      assertEquals(if(after.owner==before.owner)StudyFailure.DUPLICATE else StudyFailure.OWNER_CHANGED,service.execute(command,action).failure);assertEquals(after,db.changes.value)
     }
     val guarded=input(after).copy(owner=after.owner.copy(generation=after.owner.generation+1))
     assertEquals(StudyFailure.OWNER_CHANGED,service.execute(guarded,StudyAction.Reset).failure);assertEquals(after,db.changes.value)
     after.session?.business?.let { b ->
      assertTrue(b.selectedIds.size in 1..10);assertEquals(b.selectedIds.size,b.selectedIds.distinct().size);assertTrue(b.selectedIds.all { id->words.any{it.id==id&&it.active} })
      assertTrue(b.queue.all{it in b.selectedIds});assertEquals(b.queue.size,b.queue.distinct().size);assertTrue(b.appearances.values.all{it in 1..3});assertTrue(b.appearances.values.sum()<=30)
      if(b.latest.isNotEmpty()){val totals=ResultPolicy.totals(b.latest,b.appearances);assertEquals(b.latest.size,totals.got+totals.again);assertEquals(b.appearances.values.sum()-b.latest.size,totals.extra)}
     }
     after.progress.forEach { (id,p)->assertEquals(id,p.wordId);assertTrue(p.stage in 0..4);assertEquals(p.rating==Rating.AGAIN,p.stage==0) }
     settings.chooseLanguage(AppLanguage.entries.random(random),false);assertEquals(after,db.changes.value)
     val id=WordId("${random.nextInt(13)}");player.play(id,ClipKind.entries.random(random));val current=player.state.value
     events.emit(AudioEvent(priorAudio.request,AudioStatus.FAILED));runCurrent();assertEquals(current,player.state.value)
     player.stop();events.emit(AudioEvent(current.request,AudioStatus.PLAYING));runCurrent();assertEquals(AudioStatus.IDLE,player.state.value.status);assertEquals(0,activePlayers)
     now=now.plusSeconds(random.nextLong(1,90000))
    }
   } catch(failure:Throwable){throw AssertionError("seed=$seed; actions=${trace.joinToString(" | ")}",failure)} finally {scope.cancel()}
  }
 }
}
