package com.geori.application
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.time.*

class BadgeAwardsTest {
 private val db=MemoryStudyStore();private var sequence=0
 private val words=(0..9).map{WordDefinition(WordId("$it"),"단어","daneo",Category.FOOD,it,"예문","yemun")}
 private val catalog=object:ContentCatalogPort{override fun words()=words;override fun lessons()=listOf(LessonDefinition("food-one",LessonTopic.FOOD,words.map{it.id},0))}
 private val clock=object:ClockPort{override fun instant()=Instant.parse("2026-10-27T00:00:00Z");override fun zone()=ZoneId.of("Asia/Seoul")}
 private val service=StudyService(db,catalog,clock,object:IdGeneratorPort{override fun next()="id-${++sequence}"})
 private fun input():StudyInput{val s=db.changes.value;return StudyInput("cmd-${++sequence}",s.owner,s.version,s.session?.id,s.session?.business?.let{it.detailId?:it.queue.firstOrNull()})}
 private suspend fun finish():StudyOutcome {if(db.changes.value.session?.business?.revealed!=true)assertNull(service.execute(input(),StudyAction.Reveal).failure);return service.execute(input(),StudyAction.Rate(Rating.GOT))}
 private suspend fun seedNine(){db.transact{write(read().copy(progress=words.take(9).associate{it.id to WordProgress(it.id,1,clock.instant(),LocalDate.of(2026,10,28),Rating.GOT)}))}}
 @Test fun `completion announces earned milestones and topic once without spending extra stamina`()=runTest {
  seedNine();service.execute(input(),StudyAction.Start(StudyMode.UNSEEN));val paid=db.changes.value.stamina
  val result=finish();assertEquals(setOf("words-1","words-10","words-all","topic-food"),result.newBadgeIds)
  assertEquals(result.newBadgeIds,db.changes.value.announcedBadgeIds);assertEquals(paid,db.changes.value.stamina)
  service.execute(input(),StudyAction.Undo)
  assertFalse(BadgePolicy.evaluate(words,catalog.lessons(),db.changes.value.progress.keys).first{it.id=="topic-food"}.earned)
  assertTrue(finish().newBadgeIds.isEmpty());assertEquals(result.newBadgeIds,db.changes.value.announcedBadgeIds)
  service.execute(input(),StudyAction.Reset);assertTrue(db.changes.value.announcedBadgeIds.isEmpty());assertTrue(db.changes.value.progress.isEmpty())
 }
 @Test fun `partial lessons earn progress but do not announce until the result and failed writes roll back`()=runTest {
  service.execute(input(),StudyAction.Start(StudyMode.LEARN));val first=finish();assertTrue(first.newBadgeIds.isEmpty());assertTrue(db.changes.value.announcedBadgeIds.isEmpty())
  repeat(8){finish()};service.execute(input(),StudyAction.Reveal);val before=db.changes.value;db.failBeforeCommit=true
  assertEquals(StudyFailure.STORAGE,service.execute(input(),StudyAction.Rate(Rating.GOT)).failure);assertEquals(before,db.changes.value)
  db.failBeforeCommit=false;val result=service.execute(input(),StudyAction.Rate(Rating.GOT));assertTrue("topic-food" in result.newBadgeIds)
  assertEquals(10,db.changes.value.progress.size)
 }
 @Test fun `again detail can complete and duplicate commands never repeat celebrations`()=runTest {
  seedNine();service.execute(input(),StudyAction.Start(StudyMode.UNSEEN))
  repeat(3){service.execute(input(),StudyAction.Reveal);assertTrue(service.execute(input(),StudyAction.Rate(Rating.AGAIN)).newBadgeIds.isEmpty());if(it<2)service.execute(input(),StudyAction.Continue)}
  val command=input();val result=service.execute(command,StudyAction.Continue);assertTrue("words-10" in result.newBadgeIds)
  assertEquals(StudyFailure.DUPLICATE,service.execute(command,StudyAction.Continue).failure)
  assertEquals(result.newBadgeIds,db.changes.value.announcedBadgeIds)
 }
}
