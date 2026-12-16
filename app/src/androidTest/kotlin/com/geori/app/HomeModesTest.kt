package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dagger.hilt.android.testing.*
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest class HomeModesTest {
    @get:Rule(order=0) val hilt=HiltAndroidRule(this)
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Test fun modesEmptyStateAndResumeAreUsable() {
        ui.waitUntil(10000) { ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty() }
        startStudyForTest(ui,com.geori.domain.StudyMode.REVIEW)
        ui.onNodeWithTag("empty-study").assertExists()
        ui.onNodeWithTag("empty-close").performClick()
        startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
        ui.waitUntil(5000) { ui.onAllNodesWithTag("screen-study").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("study-close").performClick()
        ui.onNodeWithTag("pause-confirm").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("resume-study").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("resume-study").performScrollTo().assertExists()
        startStudyForTest(ui,com.geori.domain.StudyMode.LEARN)
        ui.onNodeWithTag("replace-study").assertExists()
        ui.onNodeWithTag("replace-cancel").performClick()
        ui.onNodeWithTag("resume-study").performScrollTo().performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("screen-study").fetchSemanticsNodes().isNotEmpty() }
    }
}
