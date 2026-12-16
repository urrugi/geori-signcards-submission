package com.geori.application
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.*
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ResetProgressTest {
    private val word=WordId("0")
    private val initial=StudyStore(version=9,progress=mapOf(word to WordProgress(word,1,Instant.EPOCH,LocalDate.of(2026,10,21),Rating.GOT)),fences=mapOf(word to RevisionFence(4)))
    private val clock=object:ClockPort {override fun instant()=Instant.EPOCH;override fun zone()=ZoneId.of("UTC")}
    private val catalog=object:ContentCatalogPort {override fun words()=emptyList<WordDefinition>()}
    private val ids=object:IdGeneratorPort {override fun next()="id"}
    @Test fun `local reset increments owner epoch and version and rejects delayed old owner`()=runTest {
        val db=MemoryStudyStore(initial);val service=StudyService(db,catalog,clock,ids)
        assertNull(service.execute(StudyInput("reset",initial.owner,9),StudyAction.Reset).failure)
        val reset=db.changes.value
        assertEquals(10,reset.version);assertEquals(1,reset.owner.progressEpoch);assertEquals(1,reset.owner.generation)
        assertTrue(reset.progress.isEmpty());assertNull(reset.session);assertNull(reset.undo);assertTrue(reset.outbox.isEmpty())
        assertEquals(StudyFailure.OWNER_CHANGED,service.execute(StudyInput("late",initial.owner,9),StudyAction.Reset).failure)
        assertEquals(reset,AcknowledgementPolicy.apply(reset,initial.owner,"old",word,4,10))
    }
    @Test fun `disk failure keeps records and account reset requires remote success`()=runTest {
        val db=MemoryStudyStore(initial);db.failBeforeCommit=true
        assertEquals(StudyFailure.STORAGE,StudyService(db,catalog,clock,ids).execute(StudyInput("reset",initial.owner,9),StudyAction.Reset).failure)
        assertEquals(initial,db.changes.value)
        val account=initial.copy(owner=OwnerToken("account"));val remote=MemoryStudyStore(account)
        assertEquals(StudyFailure.REMOTE_REQUIRED,StudyService(remote,catalog,clock,ids).execute(StudyInput("reset",account.owner,9),StudyAction.Reset).failure)
        assertEquals(account,remote.changes.value)
    }
}
