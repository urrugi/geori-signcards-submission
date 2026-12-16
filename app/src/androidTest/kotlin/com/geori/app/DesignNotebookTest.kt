package com.geori.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import java.time.*

@HiltAndroidTest class DesignNotebookTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 private fun waitTag(tag:String){ui.waitUntil(15000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()}}
 @Test fun notebookUsesLatestRatingSurvivesRecreationAndReturnsFromDetails(){
  waitTag("screen-home")
  ui.onNodeWithTag("mode-UNSEEN").assertDoesNotExist()
  ui.onNodeWithTag("open-mistakes").performScrollTo().performClick();waitTag("screen-mistakes")
  ui.onNodeWithTag("mistakes-empty").assertExists()
  val db=ui.activity.studyStore as MemoryStudyStore
  val ids=runBlocking{ui.activity.queries.load()}.words.take(2).map{it.id}
  fun seed(rating:Rating){runBlocking{db.transact{val old=read();write(old.copy(version=old.version+1,progress=mapOf(ids[0] to WordProgress(ids[0],if(rating==Rating.AGAIN)0 else 1,Instant.now(),LocalDate.now().plusDays(2),rating),ids[1] to WordProgress(ids[1],1,Instant.now(),LocalDate.now(),Rating.GOT))))}}}
  seed(Rating.AGAIN);waitTag("mistake-${ids[0].value}")
  ui.onNodeWithTag("mistake-${ids[1].value}").assertDoesNotExist()
  val before=db.changes.value
  ui.onNodeWithTag("mistake-${ids[0].value}").performClick();waitTag("screen-word-detail")
  ui.activityRule.scenario.recreate();waitTag("screen-word-detail")
  ui.onNodeWithTag("word-detail-back").performClick();waitTag("screen-mistakes")
  Assert.assertEquals(before,db.changes.value)
  seed(Rating.GOT);waitTag("mistakes-empty")
 }
 @Test fun lessonPreviewListsEveryWordAndDoesNotConsumeStamina(){
  waitTag("screen-home");val db=ui.activity.studyStore as MemoryStudyStore;val before=db.changes.value
  ui.onNodeWithTag("open-lessons").performScrollTo().performClick();waitTag("screen-lessons")
  ui.onNodeWithTag("lesson-words-food-find").performScrollTo().performClick();waitTag("lesson-word-dialog")
  val lesson=runBlocking{ui.activity.queries.load()}.lessons.first{it.id=="food-find"}
  for(id in lesson.wordIds)ui.onNodeWithTag("lesson-preview-list").performScrollToNode(hasTestTag("lesson-word-${id.value}"))
  ui.onNodeWithTag("lesson-preview-close").performClick()
  Assert.assertEquals(before,db.changes.value)
 }
}
