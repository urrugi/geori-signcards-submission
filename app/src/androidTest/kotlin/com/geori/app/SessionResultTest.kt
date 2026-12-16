package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import java.time.*
import org.junit.*

@HiltAndroidTest class SessionResultTest {
    @get:Rule(order=0) val hilt=HiltAndroidRule(this)
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Inject lateinit var store:StudyUnitOfWork
    @Before fun inject(){hilt.inject()}
    @Test fun resultCountsUniqueWordsAndContinuesOriginalMode() {
        val catalog=runBlocking { ui.activity.queries.load() }
        runBlocking { store.transact { write(read().copy(progress=catalog.words.filter { it.id.value!="30" }.associate { it.id to WordProgress(it.id,4,Instant.parse("2026-10-20T00:00:00Z"),LocalDate.of(2099,1,1),Rating.GOT) })) } }
        ui.waitUntil(10000) { ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty() }
        startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
        ui.waitUntil(5000) { ui.onAllNodesWithTag("reveal-meaning").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("reveal-meaning").performClick()
        ui.onNodeWithTag("rate-GOT").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("result-unique").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("result-unique").assertTextEquals("1")
        ui.onNodeWithTag("result-got").assertTextEquals("1")
        ui.onNodeWithTag("result-again").assertTextEquals("0")
        ui.onNodeWithTag("result-extra").assertTextEquals("0")
        ui.activityRule.scenario.recreate()
        ui.waitUntil(10000) { ui.onAllNodesWithTag("result-unique").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("result-continue").assertIsDisplayed().performClick()
        ui.onNodeWithTag("empty-study").assertExists()
        ui.onNodeWithTag("empty-close").performClick()
        ui.onNodeWithTag("study-undo").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("rate-GOT").fetchSemanticsNodes().isNotEmpty() }
        Assert.assertEquals(catalog.words.size-1,(store as MemoryStudyStore).changes.value.progress.size)
    }
    @Test fun pauseConfirmationAndResumePreserveAgainPhaseAcrossRecreation() {
        ui.waitUntil(10000) { ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty() }
        startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
        ui.waitUntil(5000) { ui.onAllNodesWithTag("reveal-meaning").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("reveal-meaning").performClick()
        ui.onNodeWithTag("rate-AGAIN").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("screen-again").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("study-close").performClick()
        ui.onNodeWithTag("pause-dialog").assertExists()
        ui.onNodeWithTag("pause-confirm").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("resume-study").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("resume-study").performScrollTo().performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("screen-again").fetchSemanticsNodes().isNotEmpty() }
        ui.activityRule.scenario.recreate()
        ui.waitUntil(10000) { ui.onAllNodesWithTag("screen-again").fetchSemanticsNodes().isNotEmpty() }
        Assert.assertEquals(1,(store as MemoryStudyStore).changes.value.session!!.business.appearances.values.sum())
    }
}
