package com.geori.application

import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class StudyUndoTest {
    private var number=0
    private val db=MemoryStudyStore()
    private val service=StudyService(db,object:ContentCatalogPort {
        override fun words()=(0..2).map { WordDefinition(WordId("$it"),"단어","daneo",Category.FOOD,it,"예문","yemun") }
    },object:ClockPort {
        override fun instant()=Instant.parse("2026-10-21T00:00:00Z")
        override fun zone()=ZoneId.of("Asia/Seoul")
    },object:IdGeneratorPort { override fun next()="id-${++number}" })
    private fun input()=db.changes.value.let { StudyInput("cmd-${++number}",it.owner,it.version,it.session?.id,it.session?.business?.let { b -> b.detailId ?: b.queue.firstOrNull() }) }
    private suspend fun command(action:StudyAction)=service.execute(input(),action)
    private suspend fun beforeRate():StudyStore {
        command(StudyAction.Start(StudyMode.LEARN)); command(StudyAction.Reveal); return db.changes.value
    }
    @Test fun `UND01 first progress removed but fence retained and card revealed`()=runTest {
        val before=beforeRate(); command(StudyAction.Rate(Rating.GOT)); val rated=db.changes.value
        assertNull(command(StudyAction.Undo).failure)
        val undone=db.changes.value
        assertTrue(undone.progress.isEmpty()); assertNull(undone.undo);assertTrue(undone.outbox.isEmpty())
        assertEquals(before.session,undone.session)
        assertEquals(rated.version+1,undone.version)
        assertEquals(2L,undone.fences[WordId("0")]?.localVersion)
        assertEquals(StudyFailure.INVALID_PHASE,command(StudyAction.Undo).failure)
    }
    @Test fun `UND02 stale rated input stays stale after undo`()=runTest {
        beforeRate(); val stale=input(); service.execute(stale,StudyAction.Rate(Rating.GOT)); command(StudyAction.Undo)
        assertEquals(StudyFailure.DUPLICATE,service.execute(stale,StudyAction.Rate(Rating.GOT)).failure)
        assertEquals(StudyFailure.STALE_INPUT,service.execute(stale.copy(commandId="late"),StudyAction.Rate(Rating.GOT)).failure)
    }
    @Test fun `UND03 AGAIN queue appearances and flags restore together`()=runTest {
        val before=beforeRate(); command(StudyAction.Rate(Rating.AGAIN)); command(StudyAction.Continue)
        command(StudyAction.Undo)
        assertEquals(before.session,db.changes.value.session)
        assertTrue(db.changes.value.progress.isEmpty())
    }
    @Test fun `in flight write survives with dependent conditional undo`()=runTest {
        beforeRate(); command(StudyAction.Rate(Rating.GOT))
        val rated=db.changes.value
        db.transact { write(read().copy(outbox=rated.outbox.map { it.copy(inFlight=true) })) }
        command(StudyAction.Undo)
        val pending=db.changes.value.outbox
        assertEquals(2,pending.size)
        assertTrue(pending.first().inFlight)
        assertEquals(pending.first().id,pending.last().dependsOn)
        assertEquals(OperationKind.UNDO,pending.last().kind)
        assertNull(pending.last().progress)
    }
    @Test fun `undo of unsent repeat restores prior snapshot with LWW instead of server CAS`()=runTest {
        val word=WordId("0");val old=com.geori.domain.WordProgress(word,1,Instant.parse("2026-10-20T00:00:00Z"),java.time.LocalDate.of(2026,10,21),Rating.GOT)
        db.transact{write(StudyStore(owner=OwnerToken("account"),progress=mapOf(word to old),fences=mapOf(word to RevisionFence(1,7))))}
        beforeRate();command(StudyAction.Rate(Rating.GOT));command(StudyAction.Undo)
        val restored=db.changes.value;assertEquals(old,restored.progress[word]);val op=restored.outbox.single();assertEquals(OperationKind.UPSERT,op.kind);assertEquals(old,op.progress);assertNull(op.expectedServerRevision)
    }

}
