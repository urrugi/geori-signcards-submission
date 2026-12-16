package com.geori.adapters.local
import com.geori.domain.*
import com.geori.application.*
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
import java.io.File
class LessonCatalogTest {
 private fun source()=File(System.getProperty("catalog.native.fixture")).readText()
 @Test fun all300WordsAnd34LessonsAreLocalizedAndReferenceActiveWords(){
  val catalog=LocalizedCatalog(source());assertEquals(300,catalog.words().size);assertEquals(34,catalog.lessons().size)
  assertEquals(catalog.words().map{it.id}.toSet(),catalog.lessons().flatMap{it.wordIds}.toSet())
  for(lesson in catalog.lessons())for(language in AppLanguage.entries)assertTrue(catalog.labels(language).getValue(lesson.titleKey).isNotBlank())
 }
 @Test fun malformedLessonMembershipAndTitlesFailRatherThanDisappear(){
  for(edit in listOf<(JSONObject)->Unit>(
   {it.getJSONArray("lessons").getJSONObject(0).getJSONArray("wordIds").put(0,"9999")},
   {it.getJSONArray("lessons").getJSONObject(0).getJSONArray("wordIds").put(0,it.getJSONArray("lessons").getJSONObject(0).getJSONArray("wordIds").getString(1))},
   {it.getJSONArray("lessons").getJSONObject(0).put("order",1.5)},
   {it.getJSONObject("ui").getJSONObject("ja").remove("lesson.food-find")}
  )){val json=JSONObject(source());edit(json);assertThrows(IllegalArgumentException::class.java){LocalizedCatalog(json.toString())}}
 }
 @Test fun lessonSessionAndUndoRoundTripAndOldSessionsRemainReadable(){
  val ids=(0..9).map{WordId("$it")};val business=StudyBusinessState(ids,ids,StudyMode.LEARN,null,ids.associateWith{0},lessonId="food-find")
  val session=StudySession("session",business);val json=StudyJson.session(session)!!;assertEquals(session,StudyJson.session(json))
  val old=JSONObject(json);old.getJSONObject("business").remove("lessonId");assertNull(StudyJson.session(old.toString())!!.business.lessonId)
  val undo=UndoBusinessSnapshot("session",business,ids.first(),null);assertEquals(undo,StudyJson.undo(StudyJson.undo(undo)))
 }
}
