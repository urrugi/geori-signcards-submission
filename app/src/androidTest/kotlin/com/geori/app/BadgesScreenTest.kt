package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import java.time.*

@HiltAndroidTest class BadgesScreenTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 private var original:AppLanguage?=null
 @Before fun rememberLanguage(){original=runBlocking{ui.activity.preferences.initialize()}.language}
 @After fun restoreLanguage(){original?.let{runBlocking{ui.activity.preferences.chooseLanguage(it,false)}}}
 private fun waitTag(tag:String){ui.waitUntil(15000){ui.onAllNodesWithTag(tag,useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}}
 private fun screenshot(name:String){val image=ui.onRoot().captureToImage().asAndroidBitmap();val file=java.io.File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,name);file.outputStream().use{image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}}
 private fun open(){waitTag("screen-home");ui.onNodeWithTag("open-badges").performScrollTo().performClick();waitTag("screen-badges")}
 private fun item(id:String){ui.onNodeWithTag("badge-list").performScrollToNode(hasTestTag("badge-$id"))}
 private fun seed(ids:Collection<WordId>){val db=ui.activity.studyStore as MemoryStudyStore;runBlocking{db.transact{write(read().copy(version=read().version+1,progress=ids.associateWith{WordProgress(it,1,Instant.parse("2026-10-27T00:00:00Z"),LocalDate.of(2099,1,1),Rating.GOT)}))}}}
 @Test fun elevenBadgesShareWordHistoryAndTopicNavigationIsReadOnly(){
  open();val c=runBlocking{ui.activity.queries.load()};val language=runBlocking{ui.activity.preferences.initialize()}.language
  val badges=BadgePolicy.evaluate(c.words,c.lessons,emptySet());Assert.assertEquals(11,badges.size)
  for(b in badges){item(b.id);ui.onNodeWithTag("badge-status-${b.id}").assertTextEquals(c.text(language,"badgeLocked"))}
  val food=c.lessons.filter{it.topic==LessonTopic.FOOD}.flatMap{it.wordIds}.toSet();seed(food)
  item("topic-food");ui.waitUntil(10000){ui.onAllNodes(hasTestTag("badge-status-topic-food") and hasText(c.text(language,"badgeEarned"))).fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("badge-progress-topic-food").assertTextContains("${food.size} / ${food.size}",substring=true)
  screenshot("badges-topic-food.png")
  val db=ui.activity.studyStore as MemoryStudyStore;val before=db.changes.value
  ui.onNodeWithTag("badge-action-topic-food").performScrollTo().performClick();waitTag("screen-lessons");ui.onNodeWithTag("lesson-topic-FOOD").assertIsSelected()
  ui.activityRule.scenario.recreate();waitTag("screen-lessons");ui.onNodeWithTag("lessons-back").performClick();waitTag("screen-badges")
  ui.onNodeWithTag("badges-back").performClick();waitTag("screen-home")
  ui.onNodeWithTag("badge-earned-count",useUnmergedTree=true).performScrollTo().assertExists()
  screenshot("badges-home-goal.png");Assert.assertEquals(before,db.changes.value)
 }
 @Test fun badgesAndTitlesRemainLocalizedAcrossEightLanguagesAndRecreation(){
  waitTag("screen-home");val c=runBlocking{ui.activity.queries.load()}
  for(language in AppLanguage.entries){
   runBlocking{ui.activity.preferences.chooseLanguage(language,false)}
   ui.waitUntil(15000){ui.onAllNodesWithText(language.tag.uppercase()).fetchSemanticsNodes().isNotEmpty()}
   open();item("words-1");ui.onNodeWithText(c.text(language,"badge.words-1")).assertExists()
   item("topic-safety");ui.onNodeWithText(c.text(language,"badge.topic-safety")).assertExists()
   ui.activityRule.scenario.recreate();waitTag("screen-badges");item("words-1");ui.onNodeWithText(c.text(language,"badge.words-1")).assertExists()
   ui.onNodeWithTag("badges-back").performClick();waitTag("screen-home")
  }
 }
 @Test fun resultCelebratesOnceUndoRecalculatesAndResetClearsBadgesWithoutRefillingStamina(){
  waitTag("screen-home");val c=runBlocking{ui.activity.queries.load()};seed(c.words.filter{it.id!=WordId("134")}.map{it.id})
  waitTag("badge-earned-count");startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN);waitTag("reveal-meaning")
  ui.onNodeWithTag("reveal-meaning").performClick();ui.onNodeWithTag("rate-GOT").performClick();waitTag("screen-result");waitTag("badge-celebration")
  screenshot("badges-celebration.png");ui.onNodeWithTag("new-badge-words-all").performScrollTo().assertExists()
  val db=ui.activity.studyStore as MemoryStudyStore;Assert.assertEquals(11,db.changes.value.announcedBadgeIds.size);Assert.assertEquals(2,db.changes.value.stamina.remaining)
  ui.onNodeWithTag("study-undo").performScrollTo().performClick();waitTag("rate-GOT");Assert.assertEquals(299,db.changes.value.progress.size)
  ui.onNodeWithTag("rate-GOT").performClick();waitTag("screen-result");ui.onNodeWithTag("badge-celebration").assertDoesNotExist()
  ui.activityRule.scenario.recreate();waitTag("screen-result");ui.onNodeWithTag("badge-celebration").assertDoesNotExist()
  ui.onNodeWithTag("study-close").performScrollTo().performClick();waitTag("screen-home");ui.onNodeWithTag("tab-settings").performClick()
  ui.onNodeWithTag("settings-reset").performScrollTo().performClick();ui.onNodeWithTag("reset-confirm").performClick();waitTag("screen-home")
  ui.onNodeWithTag("badge-earned-count",useUnmergedTree=true).performScrollTo().assertTextContains("0 / 11",substring=true)
  Assert.assertTrue(db.changes.value.announcedBadgeIds.isEmpty());Assert.assertEquals(2,db.changes.value.stamina.remaining)
 }
}
