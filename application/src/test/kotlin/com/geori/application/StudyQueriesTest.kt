package com.geori.application

import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import kotlinx.coroutines.launch
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class StudyQueriesTest {
    private val ids=(0..134).map { WordId("$it") }
    private val db=MemoryStudyStore()
    private var count=134
    private val catalog=object:ContentCatalogPort {
        override fun words()=ids.take(count).mapIndexed { order,id -> WordDefinition(id,if(order==0)"출구" else "단어$order",if(order==0)"chulgu" else "daneo$order",if(order==0)Category.TRANSPORT else Category.FOOD,order,"예문","yemun") }
    }
    private val copies=object:LearningCopyPort {
        override fun copy(wordId:WordId,language:AppLanguage)=LearningCopy(wordId,language,if(wordId==ids[0]) if(language==AppLanguage.JA)"出口" else "Exit" else "Word ${wordId.value}","context","example","tip")
    }
    private val clock=object:ClockPort {
        var now=Instant.parse("2026-10-21T00:00:00Z")
        var zoneValue=ZoneId.of("Asia/Seoul")
        val signals=MutableSharedFlow<Unit>(replay=1).apply{tryEmit(Unit)}
        override val changes=signals
        override fun instant()=now
        override fun zone()=zoneValue
    }
    private fun progress(id:Int,rating:Rating=Rating.GOT,last:Instant=clock.instant())=WordProgress(ids[id],if(rating==Rating.GOT)1 else 0,last,LocalDate.of(2026,10,21),rating)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test fun `LIF08 timezone invalidation recalculates due without changing progress`()=runTest {
        clock.now=Instant.parse("2026-10-20T23:30:00Z");clock.zoneValue=ZoneId.of("UTC")
        db.transact {write(read().copy(progress=mapOf(ids[0] to progress(0))))};val before=db.changes.value
        val service=StudyReadService(db,catalog,copies,clock,StandardTestDispatcher(testScheduler))
        var latest:HomeSnapshot?=null
        val job=backgroundScope.launch {service.observeHome().collect {latest=it}}
        runCurrent();assertEquals(0,latest!!.due)
        clock.zoneValue=ZoneId.of("Asia/Seoul");clock.signals.emit(Unit);runCurrent()
        assertEquals(1,latest!!.due);assertEquals(before,db.changes.value)
        job.cancel()
    }
    @Test fun `CNT04 CNT05 counts are dynamic active catalog and all mode counts uncapped`()=runTest {
        db.transact { write(read().copy(progress=listOf(progress(0),progress(1,Rating.AGAIN),progress(134)).associateBy { it.wordId })) }
        val service=StudyReadService(db,catalog,copies,clock,StandardTestDispatcher(testScheduler))
        val home=service.observeHome().first()
        assertEquals(134,home.total); assertEquals(2,home.learned); assertEquals(1,home.got); assertEquals(2,home.due)
        assertEquals(132,home.candidates[StudyMode.UNSEEN])
        assertEquals(134,home.candidates[StudyMode.LEARN])
        count=135
        assertEquals(135,service.observeHome().first().total)
        assertEquals(3,service.observeHome().first().learned)
    }
    @Test fun `ACC06 search selected meaning Korean and romanization with filters has no writes`()=runTest {
        db.transact { write(read().copy(progress=mapOf(ids[0] to progress(0)))) }; val before=db.changes.value
        val service=StudyReadService(db,catalog,copies,clock,StandardTestDispatcher(testScheduler))
        val stamped=service.observe(AppLanguage.JA).first();assertEquals(before.owner,stamped.owner);assertEquals(before.version,stamped.version);assertEquals(AppLanguage.JA,stamped.language)
        for(query in listOf(" 출구 ","CHULGU","出口")) assertEquals(listOf(ids[0]),service.observe(AppLanguage.JA,query).first().entries.map { it.word.id })
        assertTrue(service.observe(AppLanguage.JA,"Exit").first().entries.isEmpty())
        assertTrue(service.observe(AppLanguage.EN,"",Category.FOOD,WordStatus.GOT).first().entries.isEmpty())
        assertEquals(133,service.observe(AppLanguage.EN,status=WordStatus.UNSEEN).first().entries.size)
        assertEquals(before,db.changes.value)
    }
    @Test fun `last date unseen today yesterday and locale date are read only`() {
        val labels=mapOf("notStudied" to "未学習","today" to "今日","yesterday" to "昨日")
        fun text(p:WordProgress?)=LastStudyText.format(p,clock.instant(),clock.zone(),AppLanguage.JA,labels)
        assertEquals("未学習",text(null)); assertEquals("今日",text(progress(0)))
        assertEquals("昨日",text(progress(0,last=clock.instant().minusSeconds(86400))))
        assertTrue(text(progress(0,last=Instant.parse("2026-10-01T00:00:00Z"))).contains("10"))
    }
}
