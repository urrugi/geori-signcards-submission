package com.geori.domain
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
class LessonDefinitionTest {
 private val ids=(0..9).map{WordId("$it")}
 @Test fun `lesson identifiers sizes and duplicate words are validated`() {
  assertEquals("lesson.order-food",LessonDefinition("order-food",LessonTopic.FOOD,ids,0).titleKey)
  assertEquals(8,LessonDefinition("short-lesson",LessonTopic.SAFETY,ids.take(8),1).wordIds.size)
  for(id in listOf("","A bad id","a","a".repeat(65)))assertThrows(IllegalArgumentException::class.java){LessonDefinition(id,LessonTopic.FOOD,ids,0)}
  for(list in listOf(ids.take(7),ids+WordId("10"),ids.dropLast(1)+ids.first()))assertThrows(IllegalArgumentException::class.java){LessonDefinition("valid-id",LessonTopic.FOOD,list,0)}
  assertThrows(IllegalArgumentException::class.java){LessonDefinition("valid-id",LessonTopic.FOOD,ids,-1)}
 }
}
