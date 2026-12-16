package com.geori.application
import com.geori.domain.*
import java.time.Instant
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class AcknowledgementPolicyTest {
    @Test fun `stale ACK after first learning undo never resurrects progress`() {
        val word=WordId("0")
        val prior=WordProgress(word,1,Instant.EPOCH,LocalDate.of(2026,10,21),Rating.GOT)
        val state=StudyStore(fences=mapOf(word to RevisionFence(2)),outbox=listOf(
            PendingOperation("old",word,1,OperationKind.UPSERT,prior,inFlight=true),
            PendingOperation("undo",word,2,OperationKind.UNDO,null,dependsOn="old")))
        val next=AcknowledgementPolicy.apply(state,state.owner,"old",word,1,10)
        assertTrue(next.progress.isEmpty())
        assertEquals(RevisionFence(2,10),next.fences[word])
        assertEquals(1,next.outbox.size)
        assertEquals(10L,next.outbox.single().expectedServerRevision)
        assertNull(next.outbox.single().dependsOn)
        assertEquals(next,AcknowledgementPolicy.apply(next,state.owner,"old",word,1,10))
        assertEquals(state,AcknowledgementPolicy.apply(state,state.owner.copy(generation=1),"old",word,1,10))
    }
}
