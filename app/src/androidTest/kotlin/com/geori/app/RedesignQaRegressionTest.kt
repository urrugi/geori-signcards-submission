package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import com.geori.presentation.Yellow
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import java.time.*

@HiltAndroidTest class RedesignQaRegressionTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 private fun waitTag(tag:String){ui.waitUntil(15000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()}}
 @Test fun revealedPronunciationMeetsTextContrast(){
  waitTag("screen-home");val c=runBlocking{ui.activity.queries.load()}
  val word=c.word(c.lessons.minBy{it.order}.wordIds.first())
  ui.onNodeWithTag("home-start").performClick();waitTag("reveal-meaning")
  ui.onNodeWithTag("reveal-meaning").performClick()
  val layouts=mutableListOf<TextLayoutResult>()
  ui.onNodeWithText(word.romanization,useUnmergedTree=true).performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(layouts)}
  val front=layouts.single().layoutInput.style.color.luminance();val back=Yellow.luminance()
  val contrast=(maxOf(front,back)+.05)/(minOf(front,back)+.05)
  Assert.assertTrue("Revealed pronunciation contrast: $contrast",contrast>=4.5)
 }
 @Test fun notebookOpensOnlyFromHomeAndReturnsThereInEightLanguages(){
  waitTag("screen-home");val db=ui.activity.studyStore as MemoryStudyStore
  val original=runBlocking{ui.activity.preferences.initialize()}.language
  fun progress(present:Boolean){runBlocking{db.transact{val old=read();write(old.copy(version=old.version+1,progress=if(present)mapOf(WordId("0") to WordProgress(WordId("0"),0,Instant.now(),LocalDate.now(),Rating.AGAIN))else emptyMap()))}}}
  try{for(language in AppLanguage.entries){
   runBlocking{ui.activity.preferences.chooseLanguage(language,false)}
   ui.onNodeWithTag("tab-settings").performClick();waitTag("screen-settings")
   ui.onNodeWithTag("settings-mistakes").assertDoesNotExist()
   ui.onNodeWithTag("tab-home").performClick();waitTag("screen-home")
   progress(false);ui.onNodeWithTag("open-mistakes").performScrollTo().performClick();waitTag("mistakes-empty")
   ui.onNodeWithTag("lessons-back").performClick();waitTag("screen-home")
   progress(true);ui.onNodeWithTag("open-mistakes").performScrollTo().performClick();waitTag("mistake-0")
   ui.onNodeWithTag("mistake-0").performClick();waitTag("screen-word-detail")
   ui.activityRule.scenario.recreate();waitTag("screen-word-detail")
   ui.onNodeWithTag("word-detail-back").performClick();waitTag("screen-mistakes")
   ui.runOnIdle{ui.activity.onBackPressedDispatcher.onBackPressed()};waitTag("screen-home")
   ui.onNodeWithTag("tab-wordbook").performClick();waitTag("screen-wordbook")
   ui.onNodeWithTag("book-search-label",useUnmergedTree=true).assertTextEquals(ui.activity.getString(com.geori.presentation.R.string.search_label))
   ui.onNodeWithTag("tab-home").performClick();waitTag("screen-home")
  }}finally{runBlocking{ui.activity.preferences.chooseLanguage(original,false)}}
 }
 @Test fun resumeHeroMatchesEveryLessonTopicAndUsesNeutralReviewIcon(){
  waitTag("screen-home");val c=runBlocking{ui.activity.queries.load()};val db=ui.activity.studyStore as MemoryStudyStore
  fun seed(topic:LessonTopic?,mode:StudyMode=StudyMode.LEARN){
   val lesson=c.lessons.first{it.topic==(topic ?: LessonTopic.TRANSPORT)}
   val business=StudyBusinessState(lesson.wordIds,lesson.wordIds,mode,null,lesson.wordIds.associateWith{0},lessonId=if(topic==null)null else lesson.id)
   runBlocking{db.transact{val old=read();write(old.copy(version=old.version+1,session=StudySession("hero-${topic?.name ?: mode.name}",business)))}}
  }
  for(topic in LessonTopic.entries){seed(topic);waitTag("home-lesson-icon-${topic.name.lowercase()}")}
  seed(null,StudyMode.OLDEST);waitTag("home-lesson-icon-repeat")
 }
}
