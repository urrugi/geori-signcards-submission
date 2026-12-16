package com.geori.domain

import java.time.LocalDate

data class ReviewSchedule(val stage: Int, val due: LocalDate)
object RatingPolicy {
    fun schedule(stageAtStart: Int, hadAgain: Boolean, rating: Rating, date: LocalDate): ReviewSchedule {
        require(stageAtStart in 0..4)
        if (rating == Rating.AGAIN) return ReviewSchedule(0,date)
        val stage = if (hadAgain) 1 else minOf(stageAtStart+1,4)
        return ReviewSchedule(stage,date.plusDays(listOf(1L,3L,7L,14L)[stage-1]))
    }
}

data class QueueUpdate(val remaining: List<WordId>, val appearances: Map<WordId, Int>)
object QueuePolicy {
    fun rate(queue: List<WordId>, appearances: Map<WordId,Int>, rating: Rating): QueueUpdate {
        require(queue.isNotEmpty())
        require(appearances.values.all { it in 0..3 })
        val current = queue.first()
        val count = (appearances[current] ?: 0) + 1
        require(count <= 3)
        val remaining = queue.drop(1).toMutableList()
        if (rating == Rating.AGAIN && count < 3) remaining.add(minOf(2,remaining.size),current)
        return QueueUpdate(remaining,appearances + (current to count))
    }
}

data class StudyTotals(val got: Int, val again: Int, val extra: Int)
object ResultPolicy {
    fun totals(latest: Map<WordId,Rating>, appearances: Map<WordId,Int>): StudyTotals {
        require(latest.keys == appearances.keys)
        require(appearances.values.all { it in 1..3 })
        return StudyTotals(latest.values.count { it == Rating.GOT },latest.values.count { it == Rating.AGAIN },
            appearances.values.sum()-latest.size)
    }
}
