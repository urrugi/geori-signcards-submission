package com.geori.app
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsDisplayed
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
@HiltAndroidTest class BootstrapTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 @Test fun injectedIdentityRenders() { ui.waitUntil(10000){ui.onAllNodesWithText("거리 · GEORI").fetchSemanticsNodes().isNotEmpty()};ui.onNodeWithText("거리 · GEORI").assertIsDisplayed() }
}
