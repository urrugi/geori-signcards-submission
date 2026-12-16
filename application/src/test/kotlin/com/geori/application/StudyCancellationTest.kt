package com.geori.application

import com.geori.testing.MemoryStudyStore
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StudyCancellationTest {
    @Test fun `cancelled transaction cannot publish pending snapshot`() = runTest {
        val db = MemoryStudyStore()
        val before = db.changes.value
        val task = async {
            db.transact {
                write(read().copy(version=1))
                currentCoroutineContext().cancel()
            }
        }
        try { task.await() } catch (_: CancellationException) { }
        assertEquals(before,db.changes.value)
    }
}
