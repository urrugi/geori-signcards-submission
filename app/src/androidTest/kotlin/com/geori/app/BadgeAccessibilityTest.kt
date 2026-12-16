package com.geori.app

import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.geori.adapters.local.*
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import java.time.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.*
import com.geori.domain.*
import com.geori.application.*
import com.geori.presentation.*
import com.geori.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.*

/** Real landscape viewport; font density is scoped to this composition, never system settings. */
class BadgeAccessibilityTest {
 @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()
 private fun waitTag(tag:String){ui.waitUntil(15000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()}}
 @Test fun landscapeDefaultFont(){checkLandscape(1f)}
 @Test fun landscapeLargeFont(){checkLandscape(1.6f)}
 @Test fun landscapeLargestFont(){checkLandscape(2f)}
 private fun checkLandscape(scale:Float){
  val a=ui.activity
  val orientation=a.requestedOrientation;val models=ViewModelStore()
  try {
   ui.activityRule.scenario.onActivity{it.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE}
   ui.waitUntil(15000){ui.activity.resources.configuration.screenWidthDp>ui.activity.resources.configuration.screenHeightDp}
   val current=ui.activity
   val context=InstrumentationRegistry.getInstrumentation().targetContext
   val catalogPort=LazyAssetCatalog{context.assets.open("catalog.json").bufferedReader().use{it.readText()}}
   val queries=CatalogService(catalogPort,catalogPort,catalogPort,AssetImages(context,Dispatchers.IO),Dispatchers.IO)
   val catalog=runBlocking{queries.load()}
   val store=MemoryStudyStore()
   val clock=object:ClockPort{override fun instant()=Instant.parse("2026-10-27T00:00:00Z");override fun zone()=ZoneId.of("Asia/Seoul")}
   var n=0;val ids=object:IdGeneratorPort{override fun next()="layout-${++n}"}
   val reads=StudyReadService(store,catalogPort,catalogPort,clock,Dispatchers.IO)
   val studies=StudyService(store,catalogPort,clock,ids)
   val preferences=SettingsService(MemoryPreferences(Preferences(language="en",platformLanguage="en",intro=IntroStep.COMPLETE,sound=false)),FakePlatformLocale("en"))
   lateinit var vm:GeoriViewModel
   ui.runOnIdle{
    vm=GeoriViewModel(queries,preferences,SavedStateHandle(),studies,reads,ids,reads,RecordingPlayback())
    models.put("badges-layout",vm)
    current.setContent{
     val density=LocalDensity.current
     CompositionLocalProvider(LocalDensity provides Density(density.density,scale)){
      GeoriApp("거리 · GEORI",vm)
     }
    }
   }
   waitTag("screen-home")
   val before=store.changes.value
   // Start with Filipino: the report's fully inaccessible case must fail before the fix.
   val languages=AppLanguage.entries.sortedBy{if(it.tag=="fil")0 else 1}
   for(language in languages){
    runBlocking{preferences.chooseLanguage(language,false)}
    ui.waitUntil(15000){vm.ui.value.language==language}
    ui.runOnIdle{vm.navigate(Route.BADGES)};waitTag("screen-badges");waitTag("badge-list")
    val viewport=ui.onNodeWithTag("badge-list").fetchSemanticsNode().boundsInRoot
    Assert.assertTrue("$language/$scale: list must have room for a 48dp touch target, was ${viewport.height}px",viewport.height>=48*ui.density.density)
    val ids=if(language.tag=="fil")BadgePolicy.evaluate(catalog.words,catalog.lessons,emptySet()).map{it.id} else listOf("words-1","topic-safety")
    for(id in ids){
     ui.onNodeWithTag("badge-list").performScrollToNode(hasTestTag("badge-status-$id"))
     ui.onNodeWithTag("badge-status-$id").assertIsDisplayed().assertTextEquals(catalog.text(language,"badgeLocked"))
     ui.onNodeWithTag("badge-progress-$id").performScrollTo().assertIsDisplayed()
     ui.onNodeWithTag("badge-action-$id").performScrollTo().assertIsDisplayed().performClick()
     waitTag(if(id.startsWith("topic-"))"screen-lessons" else "screen-wordbook")
     if(id.startsWith("topic-"))ui.onNodeWithTag("lesson-topic-${id.removePrefix("topic-").uppercase()}").assertIsSelected()
     ui.runOnIdle{vm.navigate(Route.BADGES)};waitTag("screen-badges");waitTag("badge-list")
    }
   }
   Assert.assertEquals("Browsing badges must not mutate progress or stamina",before,store.changes.value)
  } finally {
   ui.runOnIdle{models.clear()}
   ui.activityRule.scenario.onActivity{it.requestedOrientation=orientation}
  }
 }
}
