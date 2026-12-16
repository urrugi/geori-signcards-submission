package com.geori.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltAndroidRule
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest class LocalModeScreenTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()

    @Test fun settingsOffersPurchaseRestoreWithoutAppLogin() {
        ui.waitUntil(15000) { ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("open-auth").assertDoesNotExist()
        ui.onNodeWithTag("tab-settings").performClick()
        ui.onNodeWithTag("restore-stamina").performScrollTo().assertIsDisplayed().performClick()
        ui.onNodeWithTag("stamina-purchase-status").assertExists()
        ui.onNodeWithTag("screen-auth").assertDoesNotExist()
    }
}
