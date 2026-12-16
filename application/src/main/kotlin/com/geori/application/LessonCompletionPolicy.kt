package com.geori.application

import com.geori.domain.LessonDefinition
import com.geori.domain.StudyPhase

object LessonCompletionPolicy {
    fun completed(store: StudyStore, lessons: List<LessonDefinition>): Set<String> {
        store.completedLessonIds?.let { return it }
        // Older installations have word history and at most one saved lesson result.
        val current = store.session?.business
        return lessons.filter { lesson ->
            if (current?.lessonId == lesson.id) current.phase == StudyPhase.RESULT
            else lesson.wordIds.all(store.progress::containsKey)
        }.mapTo(mutableSetOf()) { it.id }
    }

    fun nextIncomplete(store: StudyStore, lessons: List<LessonDefinition>): LessonDefinition? {
        val completed = completed(store, lessons)
        return lessons.filterNot { it.id in completed }.minByOrNull { it.order }
    }
}
