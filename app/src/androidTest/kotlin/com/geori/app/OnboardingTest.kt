package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import com.geori.application.*
import dagger.hilt.android.testing.*
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.*
@HiltAndroidTest class OnboardingTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createEmptyComposeRule()
 @Inject lateinit var prefs:PreferencesPort
 private var scenario:ActivityScenario<MainActivity>?=null
 @Before fun launch(){hilt.inject();runBlocking{prefs.update{Preferences()}};scenario=ActivityScenario.launch(MainActivity::class.java)}
 @After fun close(){scenario?.close()}
 @Test fun chooseJapaneseCompleteGuideAndRecreate(){
  ui.waitUntil(10000){ui.onAllNodesWithTag("screen-language").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("language-list").performScrollToNode(hasTestTag("language-ja"));ui.onNodeWithTag("language-ja").performClick()
  ui.onNodeWithTag("language-confirm").performClick()
  ui.waitUntil(10000){ui.onAllNodesWithTag("screen-guide").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("guide-complete").performClick()
  ui.waitUntil(10000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
  scenario!!.recreate()
  ui.waitUntil(10000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
  runBlocking{Assert.assertEquals(IntroStep.COMPLETE,prefs.changes.first().intro);Assert.assertEquals("ja",prefs.changes.first().language)}
 }
}
