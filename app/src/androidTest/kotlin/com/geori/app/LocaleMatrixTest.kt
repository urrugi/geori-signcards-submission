package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.*
import dagger.hilt.android.testing.*
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.*

@HiltAndroidTest class LocaleMatrixTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 @Inject lateinit var preferences:PreferencesCommands
 @Inject lateinit var store:StudyUnitOfWork
 @Inject lateinit var commands:StudyCommands
 @Inject lateinit var queries:CatalogQueries
 @Inject lateinit var playback:PlaybackCommands
 private var originalLanguage:AppLanguage?=null
 @Before fun inject(){hilt.inject();originalLanguage=runBlocking{preferences.initialize()}.language}
 @After fun restoreLanguage(){originalLanguage?.let{runBlocking{preferences.chooseLanguage(it,false)}}}
 @Test fun eightLocalesRenderAgainErrorsLatestDatesAndSingularCounts(){
  val catalog=runBlocking {queries.load()}
  val db=store as MemoryStudyStore
  for(language in AppLanguage.entries){
   // Each locale is an independent fixture. A production reset deliberately does
   // not refill daily stamina, so eight sessions must not share one 3-use quota.
   runBlocking{db.transact{val old=read();write(old.copy(version=old.version+1,stamina=DailyStamina()))}}
   runBlocking {preferences.chooseLanguage(language,false)}
   ui.waitUntil(10000){ui.onAllNodesWithText(language.tag.uppercase()).fetchSemanticsNodes().isNotEmpty()}
   ui.waitUntil(10000){ui.onAllNodes(hasTestTag("stamina-count") and hasContentDescription("3 / 3",substring=true)).fetchSemanticsNodes().isNotEmpty()}
   startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
   ui.waitUntil(5000){ui.onAllNodesWithTag("reveal-meaning").fetchSemanticsNodes().isNotEmpty()}
   ui.onNodeWithTag("reveal-meaning").performClick();ui.onNodeWithTag("rate-AGAIN").performClick()
   ui.waitUntil(5000){ui.onAllNodesWithTag("screen-again").fetchSemanticsNodes().isNotEmpty()}
   val id=db.changes.value.session!!.business.detailId!!
   val copy=catalog.copy(id,language)
   ui.onNodeWithTag("detail-context-toggle").performScrollTo().performClick()
        ui.onNodeWithTag("detail-context").performScrollTo().assertTextEquals(copy.context)
   ui.onNodeWithTag("detail-example-meaning").performScrollTo().assertTextEquals(copy.exampleMeaning)
   ui.onNodeWithTag("detail-tip-toggle").performScrollTo().performClick()
        ui.onNodeWithTag("detail-tip").performScrollTo().assertTextEquals(copy.readingTip)
   ui.runOnIdle{(playback as RecordingPlayback).state.value=PlaybackState(playback.state.value.request+1,id,ClipKind.EXAMPLE,AudioStatus.FAILED)}
   ui.onNodeWithTag("audio-error").performScrollTo().assertTextEquals(catalog.text(language,"audioError"))
   ui.onNodeWithTag("study-close").performClick();ui.onNodeWithTag("pause-confirm").performClick()
   ui.waitUntil(5000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
   ui.onNodeWithTag("tab-wordbook").performClick()
   ui.onNodeWithTag("book-filter-open").performScrollTo().performClick()
        ui.onNodeWithTag("book-status-AGAIN").performScrollTo().performClick()
        ui.onNodeWithTag("book-filter-close").performClick()
   ui.waitUntil(5000){ui.onAllNodesWithTag("word-row-${id.value}").fetchSemanticsNodes().isNotEmpty()}
   ui.onNodeWithTag("last-${id.value}",useUnmergedTree=true).assertTextContains(catalog.text(language,"today"),substring=true)
   if(language==AppLanguage.EN)ui.onNodeWithTag("book-count").assertTextEquals("1 word")
   ui.onNodeWithTag("tab-home").performClick()
   runBlocking{val state=db.changes.value;Assert.assertNull(commands.execute(StudyInput("locale-reset-${language.tag}",state.owner,state.version),StudyAction.Reset).failure)}
   ui.waitUntil(5000){db.changes.value.progress.isEmpty()}
  }
 }
}
