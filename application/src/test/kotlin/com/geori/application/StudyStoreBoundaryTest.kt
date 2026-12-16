package com.geori.application

import com.geori.domain.*
import java.time.Instant
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class StudyStoreBoundaryTest {
    @Test fun `invalid persisted versions and mismatched progress IDs are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { StudyStore(version=-1) }
        val progress=WordProgress(WordId("0"),1,Instant.EPOCH,LocalDate.of(2026,10,21),Rating.GOT)
        assertThrows(IllegalArgumentException::class.java) { StudyStore(progress=mapOf(WordId("1") to progress)) }
    }
    @Test fun `invalid outbox identity and revision are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { PendingOperation("",WordId("0"),1,OperationKind.UNDO,null) }
        assertThrows(IllegalArgumentException::class.java) { PendingOperation("op",WordId("0"),-1,OperationKind.UNDO,null) }
    }
}
