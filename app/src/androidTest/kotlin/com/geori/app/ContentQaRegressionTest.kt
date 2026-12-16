package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.domain.*
import dagger.hilt.android.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.*

@HiltAndroidTest class ContentQaRegressionTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 private var original:AppLanguage?=null
 @Before fun rememberLanguage(){original=runBlocking{ui.activity.preferences.initialize()}.language}
 @After fun restoreLanguage(){original?.let{runBlocking{ui.activity.preferences.chooseLanguage(it,false)}}}
 private fun waitTag(tag:String){ui.waitUntil(15000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()}}
 private fun language(value:AppLanguage){runBlocking{ui.activity.preferences.chooseLanguage(value,false)};val c=runBlocking{ui.activity.queries.load()};ui.waitUntil(15000){ui.onAllNodesWithText(value.tag.uppercase()).fetchSemanticsNodes().isNotEmpty()}}
 private fun openWord(query:String,id:String){ui.onNodeWithTag("book-search").performTextClearance();ui.onNodeWithTag("book-search").performTextInput(query);waitTag("word-row-$id");ui.onNodeWithTag("word-row-$id").performClick();waitTag("screen-word-detail")}
 @Test fun nativeBrowseAndStandardReadingSearchWorkInAllEightLanguages(){
  waitTag("screen-home")
  val catalog=runBlocking{ui.activity.queries.load()}
  for(l in AppLanguage.entries){
   language(l);ui.onNodeWithTag("tab-wordbook").assertTextContains(catalog.text(l,"wordbook"),substring=true).performClick();waitTag("screen-wordbook")
   openWord("gungmul","175");ui.onNodeWithText("gungmul").assertExists()
   ui.onNodeWithTag("detail-example-reading").performScrollTo().assertTextContains("gungmul",substring=true)
   ui.onNodeWithTag("word-detail-back").performClick();ui.onNodeWithTag("tab-home").performClick();waitTag("screen-home")
  }
 }
 @Test fun correctedParticlesEnglishExamplesAndJapaneseUnitAppearOnTheDevice(){
  waitTag("screen-home");language(AppLanguage.EN);ui.onNodeWithTag("tab-wordbook").performClick();waitTag("screen-wordbook")
  openWord("추가 주문","137");ui.onNodeWithTag("detail-example").performScrollTo().assertTextEquals("표지에 “추가 주문”이라고 쓰여 있어요.")
  ui.onNodeWithTag("detail-tip-toggle").performScrollTo().performClick()
        ui.onNodeWithTag("detail-tip").performScrollTo().assertTextContains("the example shows",substring=true);ui.onNodeWithTag("word-detail-back").performClick()
  val examples=listOf(Triple("건너편","207","How do I get to the other side?"),Triple("오디오 가이드","283","Do you have an audio guide?"),Triple("구매 영수증","235","Could I have a receipt, please?"),Triple("심장충격기","293","Where is the AED?"),Triple("부가세 포함","231","The sign says “VAT included”."))
  for((query,id,english) in examples){openWord(query,id);ui.onNodeWithTag("detail-example-meaning").performScrollTo().assertTextEquals(english);ui.onNodeWithTag("word-detail-back").performClick()}
  ui.onNodeWithTag("tab-home").performClick();waitTag("screen-home");language(AppLanguage.JA);ui.onNodeWithTag("tab-wordbook").performClick();waitTag("screen-wordbook")
  openWord("인분","134");ui.onNodeWithText("～人前（料理の量を数える単位）").performScrollTo().assertExists()
  ui.onNodeWithTag("detail-example-meaning").performScrollTo().assertTextEquals("何人前ですか。")
 }
}
