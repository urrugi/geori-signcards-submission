package com.geori.domain

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

/** Restored/imported data must fail closed before a session can reach the UI. */
class RestoredStateValidationTest {
 private val a=WordId("0");private val b=WordId("1")
 private fun base()=StudyBusinessState(listOf(a),listOf(a),StudyMode.LEARN,null,mapOf(a to 0))
 private fun invalid(block:()->Unit){assertThrows(IllegalArgumentException::class.java,block)}
 @Test fun selectedQueueAndStageMembershipAreValidatedTogether(){
  val s=base()
  invalid{s.copy(selectedIds=emptyList())}
  invalid{s.copy(selectedIds=(0..10).map{WordId(it.toString())})}
  invalid{s.copy(selectedIds=listOf(a,a))}
  invalid{s.copy(queue=listOf(b))};invalid{s.copy(queue=listOf(a,a))}
  invalid{s.copy(stagesAtStart=emptyMap())}
  for(stage in listOf(-1,5))invalid{s.copy(stagesAtStart=mapOf(a to stage))}
  assertEquals(4,s.copy(stagesAtStart=mapOf(a to 4)).stagesAtStart[a])
 }
 @Test fun appearanceAndAgainMetadataCannotReferenceAnotherWord(){
  val s=base()
  invalid{s.copy(appearances=mapOf(b to 1))}
  for(count in listOf(0,4))invalid{s.copy(appearances=mapOf(a to count))}
  invalid{s.copy(appearances=mapOf(a to 1))}
  invalid{s.copy(hadAgain=setOf(b))}
  assertEquals(setOf(a),s.copy(appearances=mapOf(a to 3),latest=mapOf(a to Rating.AGAIN),hadAgain=setOf(a)).hadAgain)
 }
 @Test fun phaseMustAgreeWithVisibleWordAndQueue(){
  val s=base()
  invalid{s.copy(queue=emptyList())};invalid{s.copy(detailId=a)}
  invalid{s.copy(phase=StudyPhase.DETAIL)};invalid{s.copy(phase=StudyPhase.DETAIL,detailId=b)}
  assertEquals(a,s.copy(phase=StudyPhase.DETAIL,detailId=a).detailId)
  invalid{s.copy(phase=StudyPhase.RESULT)}
  invalid{s.copy(phase=StudyPhase.RESULT,queue=emptyList(),detailId=a)}
  assertTrue(s.copy(phase=StudyPhase.RESULT,queue=emptyList()).queue.isEmpty())
 }
 @Test fun identifiersAndDisplayFieldsRejectCorruptPersistence(){
  invalid{OwnerToken("")};invalid{OwnerToken("a",-1)};invalid{OwnerToken("a",0,-1)}
  invalid{StudySession(" ",base())}
  for(raw in listOf("", "-1", "01", "2147483648"))invalid{WordId(raw)}
  val w=WordDefinition(a,"출구","chulgu",Category.TRANSPORT,0,"출구예요","chulgu-yeyo")
  invalid{w.copy(korean="")};invalid{w.copy(romanization=" ")};invalid{w.copy(example="")};invalid{w.copy(exampleRomanization="")};invalid{w.copy(order=-1)}
  assertNull(AppLanguage.fromTag("unknown"))
  assertEquals(AppLanguage.EN,LocaleSelectionPolicy.select("unknown",listOf("xx-YY")))
 }
}
