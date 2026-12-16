package com.geori.app
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.application.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import javax.inject.Inject
import org.junit.*

@HiltAndroidTest class PhotoDetailTest {
    @get:Rule(order=0) val hilt=HiltAndroidRule(this)
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Inject lateinit var store:StudyUnitOfWork
    @Before fun inject(){hilt.inject()}
    @Test fun hiddenCardPhotoZoomNeverRevealsMeaningOrRates() {
        ui.waitUntil(10000) { ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty() }
        startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
        ui.waitUntil(5000) { ui.onAllNodesWithTag("swipe-card").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("swipe-card").performTouchInput { click(Offset(width*.5f,height*.2f)) }
        ui.waitUntil(5000) { ui.onAllNodesWithTag("screen-photo").fetchSemanticsNodes().isNotEmpty() }
        val before=(store as MemoryStudyStore).changes.value
        ui.onNodeWithTag("zoom-in").performClick()
        ui.onNodeWithTag("zoom-scale").assertTextEquals("1.5×")
        repeat(5){ui.onNodeWithTag("zoom-in").performClick()}
        ui.onNodeWithTag("zoom-scale").assertTextEquals("3.0×")
        ui.onNodeWithTag("zoom-reset").performClick()
        ui.onNodeWithTag("zoom-scale").assertTextEquals("1.0×")
        ui.onNodeWithTag("zoom-viewport").performTouchInput { doubleClick(center) }
        ui.onNodeWithTag("zoom-scale").assertTextEquals("2.0×")
        ui.onNodeWithTag("zoom-reset").performClick()
        ui.onNodeWithTag("zoom-viewport").performTouchInput {
            down(0,Offset(width*.4f,height*.5f));down(1,Offset(width*.6f,height*.5f))
            moveTo(0,Offset(width*.2f,height*.5f));moveTo(1,Offset(width*.8f,height*.5f))
            up(0);up(1)
        }
        ui.onNodeWithTag("zoom-scale").assertTextEquals("3.0×")
        ui.onNodeWithTag("zoom-reset").performClick()
        ui.onNodeWithTag("word-meaning").assertDoesNotExist()
        ui.onNodeWithTag("photo-close").performClick()
        ui.onNodeWithTag("reveal-meaning").assertExists()
        Assert.assertEquals(before,(store as MemoryStudyStore).changes.value)
    }
    @Test fun wordbookDetailAndPhotoAreReadOnly() {
        ui.waitUntil(10000) { ui.onAllNodesWithTag("tab-wordbook").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("tab-wordbook").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("word-row-30").fetchSemanticsNodes().isNotEmpty() }
        val before=(store as MemoryStudyStore).changes.value
        ui.onNodeWithTag("word-row-30").performScrollTo().performClick()
        ui.onNodeWithTag("screen-word-detail").assertExists()
        ui.onNodeWithTag("detail-example-reading").performScrollTo().assertExists()
        ui.onNodeWithTag("word-detail-back").performClick()
        ui.onNodeWithTag("screen-wordbook").assertExists()
        Assert.assertEquals(before,(store as MemoryStudyStore).changes.value)
    }
}
