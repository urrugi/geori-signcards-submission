package com.geori.application

import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class StudyServiceTest {
    private val db = MemoryStudyStore()
    private var sequence = 0
    private val catalog = object: ContentCatalogPort {
        override fun words() = listOf(WordDefinition(WordId("0"),"출구","chulgu",Category.TRANSPORT,0,"출구예요","chulguyeyo"))
    }
    private val clock = object: ClockPort {
        override fun instant() = Instant.parse("2026-10-20T23:30:00Z")
        override fun zone() = ZoneId.of("Asia/Seoul")
    }
    private val service = StudyService(db,catalog,clock,object: IdGeneratorPort { override fun next()="session-${++sequence}" })
    private fun input(id:String="cmd-${++sequence}", version:Long=db.changes.value.version, word:WordId?=db.changes.value.session?.business?.let { it.detailId ?: it.queue.firstOrNull() }, owner:OwnerToken=db.changes.value.owner) =
        StudyInput(id,owner,version,db.changes.value.session?.id,word)
    private suspend fun start() { assertNull(service.execute(input(),StudyAction.Start(StudyMode.LEARN)).failure) }
    @Test fun `start reveal AGAIN detail continue GOT result`() = runTest {
        start()
        assertNull(service.execute(input(),StudyAction.Reveal).failure)
        service.execute(input(),StudyAction.Rate(Rating.AGAIN))
        assertEquals(StudyPhase.DETAIL,db.changes.value.session!!.business.phase)
        assertEquals(0,db.changes.value.progress.getValue(WordId("0")).stage)
        service.execute(input(),StudyAction.Continue)
        assertEquals(StudyPhase.CARD,db.changes.value.session!!.business.phase)
        service.execute(input(),StudyAction.Reveal)
        service.execute(input(),StudyAction.Rate(Rating.GOT))
        assertEquals(StudyPhase.RESULT,db.changes.value.session!!.business.phase)
        assertEquals("2026-10-22",db.changes.value.progress.getValue(WordId("0")).due.toString())
        assertEquals(StudyTotals(1,0,1),db.changes.value.session!!.business.let { ResultPolicy.totals(it.latest,it.appearances) })
    }
    @Test fun `rate locked before reveal and rejects wrong word version and owner`() = runTest {
        start(); val before=db.changes.value
        assertEquals(StudyFailure.NOT_REVEALED,service.execute(input(),StudyAction.Rate(Rating.GOT)).failure)
        assertEquals(StudyFailure.STALE_INPUT,service.execute(input(word=WordId("1")),StudyAction.Reveal).failure)
        assertEquals(StudyFailure.STALE_INPUT,service.execute(input(version=0),StudyAction.Reveal).failure)
        assertEquals(StudyFailure.OWNER_CHANGED,service.execute(input(owner=OwnerToken("guest",0,1)),StudyAction.Reveal).failure)
        assertEquals(before,db.changes.value)
    }
    @Test fun `duplicate command does not apply twice including after response loss`() = runTest {
        start(); service.execute(input(),StudyAction.Reveal)
        val command=input(); service.execute(command,StudyAction.Rate(Rating.GOT)); val before=db.changes.value
        assertEquals(StudyFailure.DUPLICATE,service.execute(command,StudyAction.Rate(Rating.GOT)).failure)
        assertEquals(before,db.changes.value)
    }
    @Test fun `no candidates never destroys ongoing session and replacement requires consent`() = runTest {
        start(); val before=db.changes.value
        assertEquals(StudyFailure.NO_CANDIDATES,service.execute(input(),StudyAction.Start(StudyMode.REVIEW)).failure)
        assertEquals(before,db.changes.value)
        assertEquals(StudyFailure.REPLACE_REQUIRED,service.execute(input(),StudyAction.Start(StudyMode.LEARN)).failure)
    }
    @Test fun `pause resume preserves revealed card and rollback preserves all data`() = runTest {
        start(); service.execute(input(),StudyAction.Reveal)
        service.execute(input(),StudyAction.Pause)
        assertTrue(db.changes.value.session!!.business.paused)
        service.execute(input(),StudyAction.Resume)
        assertTrue(db.changes.value.session!!.business.revealed)
        val before=db.changes.value; db.failBeforeCommit=true
        assertEquals(StudyFailure.STORAGE,service.execute(input(),StudyAction.Rate(Rating.GOT)).failure)
        assertEquals(before,db.changes.value)
    }
    @Test fun `third AGAIN still shows detail before result`() = runTest {
        start()
        repeat(3) {
            service.execute(input(),StudyAction.Reveal); service.execute(input(),StudyAction.Rate(Rating.AGAIN))
            assertEquals(StudyPhase.DETAIL,db.changes.value.session!!.business.phase)
            service.execute(input(),StudyAction.Continue)
        }
        assertEquals(StudyPhase.RESULT,db.changes.value.session!!.business.phase)
        assertEquals(3,db.changes.value.session!!.business.appearances[WordId("0")])
        assertEquals(1,db.changes.value.outbox.size)
        assertEquals(3L,db.changes.value.outbox.single().localVersion)
        assertEquals(db.changes.value.progress[WordId("0")],db.changes.value.outbox.single().progress)
    }
}
