package com.geori.domain
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
class BadgePolicyTest {
 private val words=(0..299).map{WordDefinition(WordId("$it"),"단어","daneo",Category.FOOD,it,"예문","yemun")}
 private fun lesson(id:String,topic:LessonTopic,range:IntRange)=LessonDefinition(id,topic,range.map{WordId("$it")},0)
 @Test fun `five milestones and six topic badges use unique active shared progress`() {
  val lessons=listOf(lesson("food-one",LessonTopic.FOOD,0..9),lesson("food-two",LessonTopic.FOOD,5..14),lesson("travel-one",LessonTopic.TRANSPORT,10..19))
  val badges=BadgePolicy.evaluate(words,lessons,(0..9).map{WordId("$it")}.toSet()+WordId("999"))
  assertEquals(11,badges.size);assertEquals(11,badges.map{it.id}.distinct().size)
  assertEquals(listOf(1,10,50,100,300),badges.take(5).map{it.target})
  assertEquals(listOf(true,true,false,false,false),badges.take(5).map{it.earned})
  val food=badges.first{it.topic==LessonTopic.FOOD};assertEquals(10,food.learned);assertEquals(15,food.target);assertFalse(food.earned)
  val safety=badges.first{it.topic==LessonTopic.SAFETY};assertEquals(0,safety.target);assertFalse(safety.earned)
  assertTrue(BadgePolicy.evaluate(words,lessons,(0..14).map{WordId("$it")}.toSet()).first{it.topic==LessonTopic.FOOD}.earned)
 }
 @Test fun `undo reset removed words and empty catalogs never create phantom awards`() {
  val lessons=listOf(lesson("food-one",LessonTopic.FOOD,0..9))
  for(n in listOf(0,1,9,10,49,50,99,100,299,300)){
   val badges=BadgePolicy.evaluate(words,lessons,(0 until n).map{WordId("$it")}.toSet())
   assertEquals(n,badges.last{it.topic==null}.learned)
   for(b in badges.take(5))assertEquals(n>=b.target,b.earned)
  }
  val removed=BadgePolicy.evaluate(words.map{it.copy(active=it.id!=WordId("0"))},lessons,words.map{it.id}.toSet())
  assertEquals(299,removed[4].target);assertEquals(299,removed[4].learned);assertEquals(9,removed.first{it.topic==LessonTopic.FOOD}.target)
  assertFalse(BadgePolicy.evaluate(emptyList(),emptyList(),setOf(WordId("0"))).any{it.earned})
 }
}
