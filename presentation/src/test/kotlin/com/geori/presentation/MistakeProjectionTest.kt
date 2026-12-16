package com.geori.presentation
import com.geori.application.CatalogSnapshot
import com.geori.domain.*
import org.junit.Test
import org.junit.Assert.*
import java.time.*
class MistakeProjectionTest {
 private fun word(n:Int,active:Boolean=true)=WordDefinition(WordId("$n"),"단어","daneo",Category.FOOD,n,"예문","yemun",active)
 private fun progress(n:Int,r:Rating,day:Long)=WordProgress(WordId("$n"),if(r==Rating.AGAIN)0 else 1,Instant.EPOCH.plusSeconds(day),LocalDate.of(2099,1,1),r)
 @Test fun onlyLatestAgainForActiveCatalogWordsRegardlessOfDueDate(){
  val c=CatalogSnapshot(listOf(word(0),word(1),word(2,false),word(3)),emptyMap(),emptyMap())
  val p=listOf(progress(0,Rating.AGAIN,1),progress(1,Rating.GOT,3),progress(2,Rating.AGAIN,5),progress(8,Rating.AGAIN,7)).associateBy{it.wordId}
  assertEquals(listOf(WordId("0")),mistakeIds(c,p))
  assertTrue(mistakeIds(c,p+(WordId("0") to progress(0,Rating.GOT,9))).isEmpty())
  assertTrue(mistakeIds(c,emptyMap()).isEmpty())
 }
 @Test fun newestFirstWithStableTieBreakAndNoMutation(){
  val c=CatalogSnapshot(listOf(word(3),word(1),word(0)),emptyMap(),emptyMap())
  val p=listOf(progress(3,Rating.AGAIN,5),progress(1,Rating.AGAIN,5),progress(0,Rating.AGAIN,2)).associateBy{it.wordId}
  val before=p.toMap();assertEquals(listOf(WordId("1"),WordId("3"),WordId("0")),mistakeIds(c,p));assertEquals(before,p)
 }
}
