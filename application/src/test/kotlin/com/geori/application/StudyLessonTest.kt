package com.geori.application
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.time.*
class StudyLessonTest {
 private val db=MemoryStudyStore();private var sequence=0
 private val definitions=(0..19).map{WordDefinition(WordId("$it"),"단어$it","daneo",Category.FOOD,it,"예문이에요.","yemunieyo.")}
 private val lesson=LessonDefinition("food-order",LessonTopic.FOOD,(10..19).map{WordId("$it")},0)
 private val catalog=object:ContentCatalogPort{override fun words()=definitions;override fun lessons()=listOf(lesson)}
 private val clock=object:ClockPort{override fun instant()=Instant.parse("2026-10-26T00:00:00Z");override fun zone()=ZoneId.of("Asia/Seoul")}
 private val service=StudyService(db,catalog,clock,object:IdGeneratorPort{override fun next()="id-${++sequence}"})
 private fun input():StudyInput {val s=db.changes.value;return StudyInput("cmd-${++sequence}",s.owner,s.version,s.session?.id,s.session?.business?.let{it.detailId?:it.queue.firstOrNull()})}
 @Test fun `lesson uses its exact ordered words and shares progress with all learning modes`()=runTest{
  assertNull(service.execute(input(),StudyAction.Start(StudyMode.LEARN,lessonId=lesson.id)).failure)
  assertEquals(lesson.wordIds,db.changes.value.session!!.business.selectedIds)
  assertEquals(lesson.id,db.changes.value.session!!.business.lessonId)
  service.execute(input(),StudyAction.Reveal);service.execute(input(),StudyAction.Rate(Rating.GOT))
  assertEquals(Rating.GOT,db.changes.value.progress.getValue(WordId("10")).rating)
  assertFalse(WordId("10") in CandidatePolicy.select(definitions,db.changes.value.progress,LocalDate.of(2026,10,26),StudyMode.UNSEEN).ids)
  service.execute(input(),StudyAction.Undo);assertFalse(WordId("10") in db.changes.value.progress)
  assertEquals(lesson.id,db.changes.value.session!!.business.lessonId)
  service.execute(input(),StudyAction.Pause);service.execute(input(),StudyAction.Resume)
  assertEquals(lesson.wordIds,db.changes.value.session!!.business.selectedIds)
 }
 @Test fun `unknown incompatible or inactive lessons cannot replace an existing session`()=runTest{
  service.execute(input(),StudyAction.Start(StudyMode.LEARN));val before=db.changes.value
  assertEquals(StudyFailure.NO_CANDIDATES,service.execute(input(),StudyAction.Start(StudyMode.LEARN,replace=true,lessonId="missing")).failure)
  assertEquals(before,db.changes.value)
  assertEquals(StudyFailure.INVALID_PHASE,service.execute(input(),StudyAction.Start(StudyMode.LEARN,category=Category.FOOD,lessonId=lesson.id)).failure)
  assertEquals(StudyFailure.INVALID_PHASE,service.execute(input(),StudyAction.Start(StudyMode.UNSEEN,lessonId=lesson.id)).failure)
  assertEquals(StudyFailure.REPLACE_REQUIRED,service.execute(input(),StudyAction.Start(StudyMode.LEARN,lessonId=lesson.id)).failure)
  assertNull(service.execute(input(),StudyAction.Start(StudyMode.LEARN,replace=true,lessonId=lesson.id)).failure)
  val bad=object:ContentCatalogPort{override fun words()=definitions.map{it.copy(active=it.id!=WordId("19"))};override fun lessons()=listOf(lesson)}
  val invalid=StudyService(db,bad,clock,object:IdGeneratorPort{override fun next()="unused"})
  assertEquals(StudyFailure.NO_CANDIDATES,invalid.execute(input(),StudyAction.Start(StudyMode.LEARN,replace=true,lessonId=lesson.id)).failure)
 }
}
