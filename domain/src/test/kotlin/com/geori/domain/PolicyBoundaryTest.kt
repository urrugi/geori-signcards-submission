package com.geori.domain
import java.time.Instant
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
class PolicyBoundaryTest {
 private val id=WordId("0");private val date=LocalDate.of(2026,10,21)
 @Test fun malformedQueueAndResultCannotBeAcceptedAsValidLearning() {
  assertThrows(IllegalArgumentException::class.java){QueuePolicy.rate(emptyList(),emptyMap(),Rating.GOT)}
  for(count in listOf(-1,4))assertThrows(IllegalArgumentException::class.java){QueuePolicy.rate(listOf(id),mapOf(id to count),Rating.AGAIN)}
  assertThrows(IllegalArgumentException::class.java){QueuePolicy.rate(listOf(id),mapOf(id to 3),Rating.GOT)}
  assertThrows(IllegalArgumentException::class.java){ResultPolicy.totals(mapOf(id to Rating.GOT),emptyMap())}
  for(count in listOf(0,4))assertThrows(IllegalArgumentException::class.java){ResultPolicy.totals(mapOf(id to Rating.GOT),mapOf(id to count))}
  assertEquals(StudyTotals(0,0,0),ResultPolicy.totals(emptyMap(),emptyMap()))
 }
 @Test fun malformedImportedProgressCannotCreateImpossibleRatings() {
  for(stage in listOf(-1,5))assertThrows(IllegalArgumentException::class.java){WordProgress(id,stage,Instant.EPOCH,date,Rating.GOT)}
  assertThrows(IllegalArgumentException::class.java){WordProgress(id,0,Instant.EPOCH,date,Rating.GOT)}
  assertThrows(IllegalArgumentException::class.java){WordProgress(id,1,Instant.EPOCH,date,Rating.AGAIN)}
  assertThrows(IllegalArgumentException::class.java){RatingPolicy.schedule(-1,false,Rating.GOT,date)}
 }
}
