package com.geori.domain

data class OwnerToken(val ownerId: String, val progressEpoch: Long = 0, val generation: Long = 0) {
    init { require(ownerId.isNotBlank()); require(progressEpoch >= 0 && generation >= 0) }
}
enum class StudyPhase { CARD, DETAIL, RESULT }
data class StudyBusinessState(
    val selectedIds: List<WordId>, val queue: List<WordId>, val mode: StudyMode, val category: Category?,
    val stagesAtStart: Map<WordId,Int>, val appearances: Map<WordId,Int> = emptyMap(),
    val hadAgain: Set<WordId> = emptySet(), val latest: Map<WordId,Rating> = emptyMap(),
    val phase: StudyPhase = StudyPhase.CARD, val revealed: Boolean = false,
    val detailId: WordId? = null, val paused: Boolean = false, val lessonId:String?=null
) {
    init {
        require(selectedIds.isNotEmpty() && selectedIds.size <= 10 && selectedIds.distinct().size == selectedIds.size)
        require(queue.all { it in selectedIds } && queue.distinct().size == queue.size)
        require(stagesAtStart.keys == selectedIds.toSet() && stagesAtStart.values.all { it in 0..4 })
        require(appearances.keys.all { it in selectedIds } && appearances.values.all { it in 1..3 })
        require(latest.keys == appearances.keys && hadAgain.all { it in selectedIds })
        require(when (phase) { StudyPhase.CARD -> queue.isNotEmpty() && detailId == null
            StudyPhase.DETAIL -> detailId in selectedIds
            StudyPhase.RESULT -> queue.isEmpty() && detailId == null })
    }
}
data class StudySession(val id: String, val business: StudyBusinessState, val spentLastFreeStamina: Boolean = false,
    val recordedLessonCompletion: Boolean = false) {
    init { require(id.isNotBlank()) }
}
