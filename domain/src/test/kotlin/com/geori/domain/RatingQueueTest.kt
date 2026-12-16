package com.geori.domain

import java.time.LocalDate
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class RatingQueueTest {
    private val date = LocalDate.of(2026,10,21)
    private val ids = (0..9).map { WordId("$it") }
    @Test fun `STG01 stage intervals including ceiling`() {
        listOf(1L,3L,7L,14L,14L).forEachIndexed { start, interval ->
            assertEquals(ReviewSchedule(minOf(start+1,4),date.plusDays(interval)),RatingPolicy.schedule(start,false,Rating.GOT,date))
        }
    }
    @Test fun `STG02 AGAIN resets all starting stages`() {
        (0..4).forEach { assertEquals(ReviewSchedule(0,date),RatingPolicy.schedule(it,false,Rating.AGAIN,date)) }
    }
    @Test fun `STG03 prior AGAIN forces stage one`() {
        (0..4).forEach { assertEquals(ReviewSchedule(1,date.plusDays(1)),RatingPolicy.schedule(it,true,Rating.GOT,date)) }
    }
    @Test fun `STG04 repeated GOT uses session start not previous result`() {
        val first = RatingPolicy.schedule(2,false,Rating.GOT,date)
        assertEquals(3,first.stage)
        assertEquals(first,RatingPolicy.schedule(2,false,Rating.GOT,date))
    }
    @Test fun `STG05 repeat comes after two other cards`() {
        val update = QueuePolicy.rate(ids.take(4),emptyMap(),Rating.AGAIN)
        assertEquals(listOf(ids[1],ids[2],ids[0],ids[3]),update.remaining)
        assertEquals(1,update.appearances[ids[0]])
    }
    @Test fun `STG06 short queues append including last card`() {
        for (size in 1..2) {
            assertEquals(ids.take(size).drop(1)+ids[0],QueuePolicy.rate(ids.take(size),emptyMap(),Rating.AGAIN).remaining)
        }
    }
    @Test fun `STG07 repeated AGAIN terminates at thirty ratings`() {
        var queue = ids
        var appearances = emptyMap<WordId,Int>()
        var ratings = 0
        while (queue.isNotEmpty() && ratings < 31) {
            val result = QueuePolicy.rate(queue,appearances,Rating.AGAIN)
            queue=result.remaining; appearances=result.appearances; ratings++
        }
        assertTrue(queue.isEmpty()); assertEquals(30,ratings)
        assertTrue(appearances.values.all { it==3 })
    }
    @Test fun `STG08 totals are unique latest rating with repeat count`() {
        assertEquals(StudyTotals(1,1,3),ResultPolicy.totals(mapOf(ids[0] to Rating.GOT,ids[1] to Rating.AGAIN),mapOf(ids[0] to 2,ids[1] to 3)))
    }
    @Test fun `invalid stage is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { RatingPolicy.schedule(5,false,Rating.GOT,date) }
    }
}
