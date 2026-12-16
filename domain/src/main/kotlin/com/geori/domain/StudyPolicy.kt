package com.geori.domain

import java.time.Instant
import java.time.LocalDate

enum class StudyMode { LEARN, REVIEW, UNSEEN, OLDEST }
enum class Rating { AGAIN, GOT }

data class WordProgress(val wordId: WordId, val stage: Int, val lastLearnedAt: Instant, val due: LocalDate, val rating: Rating) {
    init { require(stage in 0..4); require(if (rating == Rating.AGAIN) stage == 0 else stage in 1..4) }
}

data class Candidates(val ids: List<WordId>) {
    val count: Int get() = ids.size
    val selected: List<WordId> get() = ids.take(10)
}

object CandidatePolicy {
    fun select(words: List<WordDefinition>, progress: Map<WordId, WordProgress>, today: LocalDate,
               mode: StudyMode, category: Category? = null): Candidates {
        val stable = compareBy<WordDefinition> { it.order }.thenBy { it.id.value.toInt() }
        val active = words.filter { it.active && (category == null || it.category == category) }.distinctBy { it.id }
        val due = active.filter { progress[it.id]?.due?.let { date -> date <= today } == true }
            .sortedWith(compareBy<WordDefinition> { progress.getValue(it.id).due }.then(stable))
        val unseen = active.filter { it.id !in progress }.sortedWith(stable)
        val ordered = when (mode) {
            StudyMode.LEARN -> due + unseen
            StudyMode.REVIEW -> due
            StudyMode.UNSEEN -> unseen
            StudyMode.OLDEST -> active.filter { it.id in progress }.sortedWith(
                compareBy<WordDefinition> { progress.getValue(it.id).lastLearnedAt }.then(stable))
        }
        return Candidates(ordered.map { it.id })
    }
}
