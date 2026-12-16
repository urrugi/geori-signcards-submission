package com.geori.application

import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class LocalProgressMigrationTest {
    @Test fun `merge on-device records once and continue as guest`() = runTest {
        val day = LocalDate.parse("2026-11-11")
        fun progress(id: String, date: String) =
            WordProgress(WordId(id), 1, Instant.parse(date), day, Rating.GOT)
        val guestOnly = progress("0", "2026-11-10T00:00:00Z")
        val newer = progress("1", "2026-11-11T00:00:00Z")
        val older = progress("1", "2026-11-10T00:00:00Z")
        val activeOnly = progress("2", "2026-11-11T00:00:00Z")
        val store = MemoryStudyStore(StudyStore(progress = listOf(guestOnly, newer).associateBy { it.wordId }))
        val stamina = DailyStamina(day, 1)
        store.transact {
            write(StudyStore(owner = OwnerToken("legacy", generation = 1),
                progress = listOf(older, activeOnly).associateBy { it.wordId }, stamina = stamina))
        }
        val migration = LocalProgressMigration(store)
        migration.run()
        val local = store.changes.value
        assertEquals("guest", local.owner.ownerId)
        assertEquals(listOf(guestOnly, newer, activeOnly).associateBy { it.wordId }, local.progress)
        assertEquals(stamina, local.stamina)
        assertTrue(local.outbox.isEmpty())
        migration.run()
        assertEquals(local, store.changes.value)
    }
}
