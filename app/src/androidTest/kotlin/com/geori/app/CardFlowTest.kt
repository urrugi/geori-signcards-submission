package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import javax.inject.Inject
import kotlinx.coroutines.*
import org.junit.*

@HiltAndroidTest class CardFlowTest {
    @get:Rule(order=0) val hilt=HiltAndroidRule(this)
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Inject lateinit var store:StudyUnitOfWork
    @Before fun inject(){hilt.inject()}
    @Test fun revealDoesNotWriteProgressRatingWaitsForCommitAndUndoRestoresCard() {
        ui.waitUntil(10000) { ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty() }
        startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
        ui.waitUntil(5000) { ui.onAllNodesWithTag("screen-study").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("reveal-meaning").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("rate-GOT").fetchSemanticsNodes().isNotEmpty() }
        val db=store as MemoryStudyStore
        Assert.assertTrue(db.changes.value.progress.isEmpty())
        val word=db.changes.value.session!!.business.queue.first()
        val gate=CompletableDeferred<Unit>()
        ui.runOnIdle { db.beforeCommit={gate.await()} }
        ui.onNodeWithTag("rate-GOT").performClick()
        ui.onNodeWithTag("rate-GOT").assertIsNotEnabled()
        Assert.assertEquals(word,db.changes.value.session!!.business.queue.first())
        gate.complete(Unit)
        ui.waitUntil(5000) { db.changes.value.progress.size==1 }
        ui.runOnIdle { db.beforeCommit={} }
        ui.onNodeWithTag("study-close").assertIsDisplayed()
        ui.onNodeWithTag("study-undo").performClick()
        ui.waitUntil(5000) { db.changes.value.progress.isEmpty() }
        ui.onNodeWithTag("rate-GOT").assertExists()
        Assert.assertEquals(word,db.changes.value.session!!.business.queue.first())
    }
}
