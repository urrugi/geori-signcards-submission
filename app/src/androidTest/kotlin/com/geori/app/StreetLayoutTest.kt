package com.geori.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dagger.hilt.android.testing.*
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest class StreetLayoutTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 private fun home(){ui.waitUntil(15000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}}
 @Test fun homeShowsOnlyStudiedAndBadgesAndKeepsBadgeNavigation(){
  home()
  ui.onNodeWithTag("mode-REVIEW").assertDoesNotExist()
  ui.onNodeWithTag("home-summary").onChildren().assertCountEquals(2)
  ui.onNodeWithTag("home-studied").assertIsDisplayed()
  ui.onNodeWithTag("open-badges").performClick()
  ui.waitUntil(10000){ui.onAllNodesWithTag("screen-badges").fetchSemanticsNodes().isNotEmpty()}
 }
 @Test fun startIsVisibleAndStaminaRulesAreAvailableOnDemand(){
  home()
  ui.onNodeWithTag("home-primary").assertIsDisplayed()
  ui.onNodeWithTag("stamina-rules").assertDoesNotExist()
  ui.onNodeWithTag("stamina-info").performClick()
  ui.onNodeWithTag("stamina-rules").assertIsDisplayed()
  ui.onNodeWithTag("info-close").performClick()
  ui.onNodeWithTag("stamina-rules").assertDoesNotExist()
 }
 @Test fun meaningAndReviewDetailsExpandWithoutLosingTheExample(){
  home();ui.onNodeWithTag("home-start").performClick()
  ui.waitUntil(10000){ui.onAllNodesWithTag("reveal-meaning").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("rate-GOT").assertDoesNotExist()
  ui.onNodeWithTag("reveal-meaning").performClick()
  ui.onNodeWithTag("study-context").assertDoesNotExist()
  ui.onNodeWithTag("study-context-toggle").performScrollTo().performClick()
  ui.onNodeWithTag("study-context").assertExists()
  ui.onNodeWithTag("rate-AGAIN").performClick()
  ui.waitUntil(10000){ui.onAllNodesWithTag("screen-again").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("detail-example").performScrollTo().assertIsDisplayed()
  ui.onNodeWithTag("detail-context").assertDoesNotExist()
  ui.onNodeWithTag("detail-context-toggle").performScrollTo().performClick()
  ui.onNodeWithTag("detail-context").performScrollTo().assertIsDisplayed()
  ui.onNodeWithTag("detail-tip-toggle").performScrollTo().performClick()
  ui.onNodeWithTag("detail-tip").performScrollTo().assertIsDisplayed()
  ui.onNodeWithTag("detail-continue").assertIsDisplayed()
 }
 @Test fun wordbookFiltersRemainAccessibleAndSelectedAcrossTabs(){
  home();ui.onNodeWithTag("tab-wordbook").performClick()
  ui.onNodeWithTag("book-status-UNSEEN").assertDoesNotExist()
  ui.onNodeWithTag("book-filter-open").performClick()
  ui.onNodeWithTag("book-status-UNSEEN").performScrollTo().performClick()
  ui.onNodeWithTag("category-FOOD").performScrollTo().performClick()
  ui.onNodeWithTag("book-filter-close").performClick()
  ui.onNodeWithTag("book-filter-summary").assertExists()
  ui.onNodeWithTag("tab-settings").performClick()
  ui.onNodeWithTag("tab-wordbook").performClick()
  ui.onNodeWithTag("book-filter-open").performClick()
  ui.onNodeWithTag("book-status-UNSEEN").assertIsSelected()
  ui.onNodeWithTag("category-FOOD").assertIsSelected()
 }
 @Test fun resettingFiltersKeepsTheSearchAndUsesAnAccurateLabel(){
  home();ui.onNodeWithTag("tab-wordbook").performClick()
  ui.onNodeWithTag("book-search").performTextReplacement("yakguk")
  ui.onNodeWithTag("book-search").performImeAction()
  ui.onNodeWithTag("book-filter-open").performClick()
  ui.onNodeWithTag("book-status-GOT").performScrollTo().performClick()
  ui.onNodeWithTag("book-filter-reset").assertTextEquals(ui.activity.getString(com.geori.presentation.R.string.reset_filters)).performClick()
  ui.onNodeWithTag("book-status-ALL").assertIsSelected()
  ui.onNodeWithTag("category-ALL").assertIsSelected()
  ui.onNodeWithTag("book-filter-close").performClick()
  ui.onNodeWithTag("book-search").assertTextContains("yakguk",substring=true)
 }
}
