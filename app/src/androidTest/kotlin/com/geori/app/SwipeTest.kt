package com.geori.app
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.application.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import javax.inject.Inject
import org.junit.*

@HiltAndroidTest class SwipeTest {
    @get:Rule(order=0) val hilt=HiltAndroidRule(this)
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Inject lateinit var store:StudyUnitOfWork
    @Before fun inject(){hilt.inject()}
    @Test fun photoDragLockedThenRevealedSwipeRatesOnce() {
        ui.waitUntil(10000) { ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty() }
        startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
        ui.waitUntil(5000) { ui.onAllNodesWithTag("screen-study").fetchSemanticsNodes().isNotEmpty() }
        val db=store as MemoryStudyStore
        fun drag(){ui.onNodeWithTag("swipe-card").performTouchInput { swipe(Offset(width*.2f,height*.25f),Offset(width*.85f,height*.25f),300) }}
        ui.onNodeWithTag("swipe-card").performScrollTo();drag()
        Assert.assertTrue(db.changes.value.progress.isEmpty())
        ui.onNodeWithTag("reveal-meaning").performClick()
        ui.onNodeWithTag("swipe-card").performScrollTo()
        ui.onNodeWithTag("swipe-card").performTouchInput {
            down(Offset(width*.2f,height*.25f));moveTo(Offset(width*.85f,height*.25f));cancel()
        }
        Assert.assertTrue(db.changes.value.progress.isEmpty())
        ui.onNodeWithTag("swipe-card").performTouchInput {
            down(Offset(width*.2f,height*.25f));moveTo(Offset(width*.85f,height*.25f))
        }
        ui.onNodeWithTag("swipe-feedback").assertTextContains("✓",substring=true)
        ui.onNodeWithTag("swipe-card").performTouchInput { up() }
        ui.waitUntil(5000) { db.changes.value.progress.size==1 }
        Assert.assertEquals(1,db.changes.value.session!!.business.appearances.values.sum())
        ui.onNodeWithTag("screen-study").assertExists()
        ui.onNodeWithTag("screen-photo").assertDoesNotExist()
    }
}
