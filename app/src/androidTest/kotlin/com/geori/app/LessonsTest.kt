package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.*

@HiltAndroidTest class LessonsTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 private var originalLanguage:AppLanguage?=null
 @Before fun rememberLanguage(){originalLanguage=runBlocking{ui.activity.preferences.initialize()}.language}
 @After fun restoreLanguage(){originalLanguage?.let{language->runBlocking{ui.activity.preferences.chooseLanguage(language,false)}}}
 private fun waitTag(tag:String){ui.waitUntil(15000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()}}
 private fun open(){waitTag("screen-home");ui.onNodeWithTag("open-lessons").performScrollTo().performClick();waitTag("screen-lessons")}
 private fun start(id:String){ui.onNodeWithTag("lesson-list").performScrollToNode(hasTestTag("lesson-$id"));ui.onNodeWithTag("lesson-start-$id").performScrollTo().performClick()}
 @Test fun exactLessonSharesHistoryResumesAfterRecreationAndContinuesWithinTopic(){
  open();val catalog=runBlocking{ui.activity.queries.load()};val lesson=catalog.lessons.first{it.id=="food-order"}
  start(lesson.id);waitTag("screen-study")
  val db=ui.activity.studyStore as MemoryStudyStore
  Assert.assertEquals(lesson.wordIds,db.changes.value.session!!.business.selectedIds)
  ui.onNodeWithTag("reveal-meaning").performClick();ui.onNodeWithTag("rate-GOT").performClick()
  ui.waitUntil(10000){db.changes.value.progress.containsKey(lesson.wordIds.first())}
  ui.onNodeWithTag("study-close").performClick();ui.onNodeWithTag("pause-confirm").performClick();open()
  ui.onNodeWithTag("lesson-list").performScrollToNode(hasTestTag("lesson-${lesson.id}"))
  ui.onNodeWithTag("lesson-progress-${lesson.id}").assertTextContains("1 / ${lesson.wordIds.size}",substring=true)
  ui.activityRule.scenario.recreate();waitTag("screen-lessons");start(lesson.id);waitTag("screen-study")
  Assert.assertEquals(lesson.wordIds.drop(1),db.changes.value.session!!.business.queue)
  repeat(lesson.wordIds.size-1){
   waitTag("reveal-meaning");val before=db.changes.value.version
   ui.onNodeWithTag("reveal-meaning").performClick();waitTag("rate-GOT");ui.onNodeWithTag("rate-GOT").performClick()
   ui.waitUntil(10000){db.changes.value.version>before+1}
  }
  waitTag("screen-result");ui.onNodeWithTag("result-unique").assertTextEquals("${lesson.wordIds.size}")
  ui.onNodeWithTag("result-continue").performClick();waitTag("screen-study")
  Assert.assertEquals("food-meals",db.changes.value.session!!.business.lessonId)
  Assert.assertEquals(lesson.wordIds.toSet(),db.changes.value.progress.keys)
 }
 @Test fun allEightLanguagesKeepLocalizedLessonTitlesAndTopicFilterAcrossRecreation(){
  open();val catalog=runBlocking{ui.activity.queries.load()}
  for(language in AppLanguage.entries){
   runBlocking{ui.activity.preferences.chooseLanguage(language,false)}
   ui.waitUntil(15000){ui.onAllNodesWithText(catalog.text(language,"lessons")).fetchSemanticsNodes().isNotEmpty()}
   ui.onNodeWithTag("lesson-topic-SAFETY").performScrollTo().performClick()
   ui.onNodeWithText(catalog.text(language,"lesson.safety-help")).assertExists()
   ui.onNodeWithTag("lesson-food-find").assertDoesNotExist()
   ui.activityRule.scenario.recreate();waitTag("screen-lessons")
   ui.onNodeWithTag("lesson-topic-SAFETY").assertIsSelected()
  }
 }
}
