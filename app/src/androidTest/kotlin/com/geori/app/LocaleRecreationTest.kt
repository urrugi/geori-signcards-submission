package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.domain.AppLanguage
import dagger.hilt.android.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.*
@HiltAndroidTest class LocaleRecreationTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 @Test fun eightSavedLanguagesKeepCatalogAndAndroidResourcesTogetherAfterRecreation(){
  val expected=mapOf(AppLanguage.EN to "1 word",AppLanguage.JA to "1語",AppLanguage.ZH_HANS to "1 个词",AppLanguage.ZH_HANT to "1 個詞",AppLanguage.FIL to "1 salita",AppLanguage.VI to "1 từ",AppLanguage.ID to "1 kata",AppLanguage.TH to "1 คำ")
  ui.waitUntil(15000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
  val catalog=runBlocking{ui.activity.queries.load()}
  for(language in AppLanguage.entries){
   runBlocking{ui.activity.preferences.chooseLanguage(language,false)}
   ui.waitUntil(15000){ui.onAllNodesWithText(language.tag.uppercase()).fetchSemanticsNodes().isNotEmpty()}
   ui.activityRule.scenario.recreate()
   ui.waitUntil(15000){ui.onAllNodesWithText(language.tag.uppercase()).fetchSemanticsNodes().isNotEmpty()}
   Assert.assertEquals(language.tag,ui.activity.resources.configuration.locales[0].toLanguageTag())
   Assert.assertEquals(expected.getValue(language),ui.activity.resources.getQuantityString(com.geori.presentation.R.plurals.word_count,1,1))
   ui.onNodeWithTag("tab-wordbook").performClick()
   ui.onNodeWithTag("book-count").assertTextEquals(ui.activity.resources.getQuantityString(com.geori.presentation.R.plurals.word_count,300,300))
   ui.onNodeWithTag("tab-home").performClick()
  }
 }
}
