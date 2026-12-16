package com.geori.application
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.time.*

class StaminaTest {
 private val db=MemoryStudyStore();private var sequence=0
 private var now=Instant.parse("2026-10-26T14:59:59Z")
 private val clock=object:ClockPort{override fun instant()=now;override fun zone()=ZoneId.of("Asia/Seoul")}
 private val catalog=object:ContentCatalogPort{override fun words()=(0..9).map{WordDefinition(WordId("$it"),"단어","daneo",Category.FOOD,it,"예문","yemun")}}
 private var unlimited=false
 private val service=StudyService(db,catalog,clock,object:IdGeneratorPort{override fun next()="id-${++sequence}"},UnlimitedStaminaPort{unlimited})
 private fun input():StudyInput{val s=db.changes.value;return StudyInput("command-${++sequence}",s.owner,s.version,s.session?.id,s.session?.business?.let{it.detailId?:it.queue.firstOrNull()})}
 @Test fun `three starts allowed and fourth blocked until local midnight`()=runTest {
  repeat(3){assertNull(service.execute(input(),StudyAction.Start(StudyMode.LEARN,replace=true)).failure)}
  val before=db.changes.value
  assertEquals(DailyStamina(LocalDate.of(2026,10,26),0),before.stamina)
  assertEquals(StudyFailure.NO_STAMINA,service.execute(input(),StudyAction.Start(StudyMode.LEARN,replace=true)).failure)
  assertEquals(before,db.changes.value)
  now=Instant.parse("2026-10-26T15:00:00Z")
  assertNull(service.execute(input(),StudyAction.Start(StudyMode.LEARN,replace=true)).failure)
  assertEquals(DailyStamina(LocalDate.of(2026,10,27),2),db.changes.value.stamina)
 }
 @Test fun `resume undo failed starts and progress reset do not refund or spend`()=runTest {
  val command=input();assertNull(service.execute(command,StudyAction.Start(StudyMode.LEARN)).failure)
  val paid=db.changes.value.stamina
  assertEquals(StudyFailure.DUPLICATE,service.execute(command,StudyAction.Start(StudyMode.LEARN)).failure)
  assertEquals(StudyFailure.REPLACE_REQUIRED,service.execute(input(),StudyAction.Start(StudyMode.LEARN)).failure)
  assertEquals(StudyFailure.NO_CANDIDATES,service.execute(input(),StudyAction.Start(StudyMode.REVIEW)).failure)
  service.execute(input(),StudyAction.Pause);service.execute(input(),StudyAction.Resume)
  service.execute(input(),StudyAction.Reveal);service.execute(input(),StudyAction.Rate(Rating.GOT));service.execute(input(),StudyAction.Undo)
  assertEquals(paid,db.changes.value.stamina)
  service.execute(input(),StudyAction.Reset);assertEquals(paid,db.changes.value.stamina)
 }
 @Test fun `failed storage rolls back both session and stamina`()=runTest {
  db.failBeforeCommit=true;val before=db.changes.value
  assertEquals(StudyFailure.STORAGE,service.execute(input(),StudyAction.Start(StudyMode.LEARN)).failure)
  assertEquals(before,db.changes.value);db.failBeforeCommit=false
  assertNull(service.execute(input(),StudyAction.Start(StudyMode.LEARN)).failure)
  assertEquals(2,db.changes.value.stamina.remaining)
 }
 @Test fun `owner archives expose the current installation stamina`()=runTest {
  val day=LocalDate.of(2026,10,26)
  db.transact{write(read().copy(stamina=DailyStamina(day,2)))}
  db.transact{write(read().copy(owner=OwnerToken("account",generation=1),stamina=DailyStamina(day,1)))}
  assertEquals(DailyStamina(day,1),db.transact{archived("guest")}!!.stamina)
 }
 @Test fun `owned pass allows unlimited starts and preserves the daily balance`()=runTest {
  repeat(3){assertNull(service.execute(input(),StudyAction.Start(StudyMode.LEARN,replace=true)).failure)}
  val depleted=db.changes.value.stamina
  unlimited=true
  repeat(5){assertNull(service.execute(input(),StudyAction.Start(StudyMode.LEARN,replace=true)).failure)}
  assertEquals(depleted,db.changes.value.stamina)
  unlimited=false
  assertEquals(StudyFailure.NO_STAMINA,service.execute(input(),StudyAction.Start(StudyMode.LEARN,replace=true)).failure)
 }
}
