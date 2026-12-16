package com.geori.application

import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.time.*

class LessonCompletionTest {
    private val ids = (0..9).map { WordId("$it") }
    private val first = LessonDefinition("first-lesson", LessonTopic.FOOD, ids, 0)
    private val second = LessonDefinition("second-lesson", LessonTopic.TRANSPORT, ids, 1)

    @Test fun `legacy history is inferred but explicit completion wins over overlapping words`() {
        val progress = ids.associateWith { WordProgress(it, 1, Instant.EPOCH, LocalDate.of(2026, 1, 1), Rating.GOT) }
        val legacy = StudyStore(progress = progress)
        assertNull(LessonCompletionPolicy.nextIncomplete(legacy, listOf(second, first)))
        val explicit = legacy.copy(completedLessonIds = setOf(first.id))
        assertEquals(second, LessonCompletionPolicy.nextIncomplete(explicit, listOf(second, first)))
        assertEquals(first, LessonCompletionPolicy.nextIncomplete(StudyStore(), listOf(second, first)))
    }

    @Test fun `completion undo replay and reset keep lesson selection consistent`() = runTest {
        val store = MemoryStudyStore()
        var serial = 0
        val catalog = object : ContentCatalogPort {
            override fun words() = ids.mapIndexed { index, id -> WordDefinition(id, "word", "word", Category.FOOD, index, "example", "example") }
            override fun lessons() = listOf(first, second)
        }
        val clock = object : ClockPort {
            override fun instant() = Instant.EPOCH
            override fun zone() = ZoneOffset.UTC
        }
        val service = StudyService(store, catalog, clock, object : IdGeneratorPort {
            override fun next() = "id-${++serial}"
        })
        suspend fun action(action: StudyAction) {
            val state = store.changes.value
            val session = state.session
            val input = StudyInput("cmd-${++serial}", state.owner, state.version, session?.id,
                session?.business?.let { it.detailId ?: it.queue.firstOrNull() })
            assertNull(service.execute(input, action).failure)
        }
        suspend fun finish() {
            repeat(ids.size) {
                action(StudyAction.Reveal)
                action(StudyAction.Rate(Rating.GOT))
            }
        }
        action(StudyAction.Start(StudyMode.LEARN, lessonId = first.id))
        finish()
        assertEquals(setOf(first.id), store.changes.value.completedLessonIds)
        assertEquals(second, LessonCompletionPolicy.nextIncomplete(store.changes.value, catalog.lessons()))
        action(StudyAction.Undo)
        assertEquals(emptySet<String>(), store.changes.value.completedLessonIds)
        action(StudyAction.Rate(Rating.GOT))
        assertEquals(setOf(first.id), store.changes.value.completedLessonIds)
        action(StudyAction.Start(StudyMode.LEARN, lessonId = first.id))
        finish()
        action(StudyAction.Undo)
        assertEquals(setOf(first.id), store.changes.value.completedLessonIds)
        action(StudyAction.Reset)
        assertEquals(emptySet<String>(), store.changes.value.completedLessonIds)
    }
}
