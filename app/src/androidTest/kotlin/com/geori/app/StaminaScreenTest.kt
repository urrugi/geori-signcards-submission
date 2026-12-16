package com.geori.app

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.*

@HiltAndroidTest class StaminaScreenTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 private var originalLanguage:AppLanguage?=null
 @Before fun rememberLanguage(){originalLanguage=runBlocking{ui.activity.preferences.initialize()}.language}
 @After fun restoreLanguage(){originalLanguage?.let{language->runBlocking{ui.activity.preferences.chooseLanguage(language,false)}}}
 private fun waitTag(tag:String){ui.waitUntil(15000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()}}
 private fun balance(n:Int){
  waitTag("screen-home")
  val expected=hasTestTag("stamina-count") and hasContentDescription("$n / 3",substring=true)
  ui.waitUntil(15000){ui.onAllNodes(expected).fetchSemanticsNodes().isNotEmpty()}
 }
 private fun leave(){ui.onNodeWithTag("study-close").performClick();ui.onNodeWithTag("pause-confirm").performClick();waitTag("screen-home")}
 private fun start(){startStudyForTest(ui,com.geori.domain.StudyMode.LEARN)}
 private fun finishLesson(lesson:String,store:MemoryStudyStore){
  ui.onNodeWithTag("open-lessons").performScrollTo().performClick()
  waitTag("screen-lessons")
  ui.onNodeWithTag("lesson-list").performScrollToNode(hasTestTag("lesson-$lesson"))
  ui.onNodeWithTag("lesson-start-$lesson").performScrollTo().performClick()
  waitTag("screen-study")
  Assert.assertEquals(lesson,store.changes.value.session?.business?.lessonId)
  ui.onNodeWithTag("stamina-finished-title").assertDoesNotExist()
  repeat(store.changes.value.session!!.business.selectedIds.size){
   waitTag("reveal-meaning")
   ui.onNodeWithTag("reveal-meaning").performClick()
   waitTag("rate-GOT")
   ui.onNodeWithTag("rate-GOT").performClick()
  }
  waitTag("screen-result")
 }
 private fun captureResult(filename:String){
  if(InstrumentationRegistry.getArguments().getString("captureTravelStamina")=="true"){
   val instrumentation=InstrumentationRegistry.getInstrumentation()
   val screenshot=checkNotNull(instrumentation.uiAutomation.takeScreenshot())
   val destination=File(instrumentation.targetContext.cacheDir,filename)
   destination.outputStream().use{check(screenshot.compress(Bitmap.CompressFormat.PNG,100,it))}
  }
 }
 @Test fun firstAndLastFreeLessonResultsShowOffersButMiddleLessonDoesNot(){
  balance(3)
  val store=ui.activity.studyStore as MemoryStudyStore
  finishLesson("food-find",store)
  waitTag("stamina-travel-pitch")
  ui.onNodeWithTag("stamina-finished-title").assertDoesNotExist()
  ui.activityRule.scenario.recreate()
  waitTag("stamina-travel-pitch")
  ui.onNodeWithTag("stamina-unlimited-details").performScrollTo().performClick()
  waitTag("screen-settings")
  ui.onNodeWithTag("stamina-purchase").performScrollTo().assertIsDisplayed()
  ui.onNodeWithTag("tab-home").performClick()
  balance(2)
  finishLesson("food-order",store)
  ui.onNodeWithTag("stamina-travel-pitch").assertDoesNotExist()
  ui.onNodeWithTag("study-close").performClick()
  balance(1)
  finishLesson("food-meals",store)
  Assert.assertTrue(store.changes.value.session!!.spentLastFreeStamina)
  Assert.assertEquals(0,store.changes.value.stamina.remaining)
  ui.onNodeWithTag("stamina-travel-pitch").performScrollTo().assertIsDisplayed()
  ui.onNodeWithTag("stamina-finished-title").assertIsDisplayed()
  ui.onNodeWithTag("result-continue").assertDoesNotExist()
  captureResult("last-free-lesson.png")
  ui.onNodeWithTag("result-home").performClick()
  balance(0)
 }
 @Test fun firstCompletedLessonOnLastFreeStaminaCombinesBothNotices(){
  waitTag("screen-home")
  val store=ui.activity.studyStore as MemoryStudyStore
  val date=java.time.LocalDate.now()
  runBlocking{store.transact{write(read().copy(version=read().version+1,stamina=DailyStamina(date,1)))}}
  balance(1)
  finishLesson("food-find",store)
  waitTag("stamina-finished-title")
  ui.waitUntil(10000){runBlocking{ui.activity.preferences.initialize()}.value.firstLessonResult==store.changes.value.session?.id}
  ui.onAllNodesWithTag("stamina-travel-pitch").assertCountEquals(1)
  ui.onAllNodesWithTag("stamina-unlimited-details").assertCountEquals(1)
  ui.onNodeWithTag("stamina-travel-pitch").performScrollTo().assertIsDisplayed()
  captureResult("first-and-last-free-lesson.png")
 }
 @Test fun consumesOnlyOnNewSessionWarnsOnExitAndAllowsResumeAtZero(){
  balance(3);val catalog=runBlocking{ui.activity.queries.load()};val language=runBlocking{ui.activity.preferences.initialize()}.language
  start();waitTag("screen-study")
  ui.onNodeWithTag("study-close").performClick();ui.onNodeWithText(catalog.text(language,"staminaLeave"),substring=true).assertExists()
  ui.onNodeWithText(catalog.text(language,"keep")).performClick();waitTag("screen-study")
  leave();balance(2);ui.activityRule.scenario.recreate();balance(2)
  ui.onNodeWithTag("resume-study").performScrollTo().performClick();waitTag("screen-study");leave();balance(2)
  repeat(2){start();ui.onNodeWithTag("replace-confirm").performClick();waitTag("screen-study");leave();balance(1-it)}
  start();ui.onNodeWithTag("replace-confirm").performClick();waitTag("stamina-empty")
  ui.onNodeWithText(catalog.text(language,"staminaEmpty")).assertExists();ui.onNodeWithTag("stamina-travel-pitch").assertDoesNotExist();ui.onNodeWithTag("study-error-close").performClick();balance(0)
  ui.onNodeWithTag("resume-study").performScrollTo().performClick();waitTag("screen-study")
  Assert.assertEquals(0,(ui.activity.studyStore as MemoryStudyStore).changes.value.stamina.remaining)
 }
 @Test fun staminaAndEmptyExplanationAreLocalizedInEverySupportedLanguage(){
  waitTag("screen-home");val catalog=runBlocking{ui.activity.queries.load()};val db=ui.activity.studyStore as MemoryStudyStore
  val h=java.time.LocalDate.now()
  runBlocking{db.transact{write(read().copy(version=read().version+1,stamina=DailyStamina(h,0)))}}
  for(language in AppLanguage.entries){
   runBlocking{ui.activity.preferences.chooseLanguage(language,false)}
   ui.waitUntil(15000){ui.onAllNodesWithText(language.tag.uppercase()).fetchSemanticsNodes().isNotEmpty()}
   balance(0);start();waitTag("stamina-empty");ui.onNodeWithText(catalog.text(language,"staminaEmpty")).assertExists()
   ui.onNodeWithTag("study-error-close").performClick()
  }
 }
}
