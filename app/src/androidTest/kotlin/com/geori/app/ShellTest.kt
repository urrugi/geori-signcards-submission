package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
@HiltAndroidTest class ShellTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 @Test fun all3TabsNavigate() {
  ui.waitUntil(10000){ui.onAllNodesWithTag("tab-wordbook").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("tab-wordbook").performClick();ui.onNodeWithTag("screen-wordbook").assertIsDisplayed()
  ui.onNodeWithTag("tab-settings").performClick();ui.onNodeWithTag("screen-settings").assertIsDisplayed()
  ui.onNodeWithTag("tab-home").performClick();ui.onNodeWithTag("screen-home").assertIsDisplayed()
 }
}