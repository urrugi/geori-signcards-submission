package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.*

@HiltAndroidTest class AgainDetailTest {
    @get:Rule(order=0) val hilt=HiltAndroidRule(this)
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Inject lateinit var store:StudyUnitOfWork
    @Before fun inject(){hilt.inject()}
    @Test fun JapaneseDetailHasContextExampleReadingAndContinueDoesNotRate() {
        val catalog=runBlocking { ui.activity.queries.load() }
        runBlocking { ui.activity.preferences.chooseLanguage(AppLanguage.JA,false) }
        ui.waitUntil(10000) { ui.onAllNodesWithText(AppLanguage.JA.tag.uppercase()).fetchSemanticsNodes().isNotEmpty() }
        startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
        ui.waitUntil(5000) { ui.onAllNodesWithTag("reveal-meaning").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("reveal-meaning").performClick()
        ui.onNodeWithTag("rate-AGAIN").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("screen-again").fetchSemanticsNodes().isNotEmpty() }
        val db=store as MemoryStudyStore
        val rated=db.changes.value
        val word=catalog.word(rated.session!!.business.detailId!!)
        val copy=catalog.copy(word.id,AppLanguage.JA)
        ui.onNodeWithTag("detail-continue").assertIsDisplayed().assertIsEnabled()
        ui.onNodeWithTag("detail-context-toggle").performScrollTo().performClick()
        ui.onNodeWithTag("detail-context").performScrollTo().assertTextEquals(copy.context)
        ui.onNodeWithTag("detail-example").performScrollTo().assertTextEquals(word.example)
        ui.onNodeWithTag("detail-example-reading").performScrollTo().assertTextEquals(word.exampleRomanization)
        ui.onNodeWithTag("detail-example-meaning").performScrollTo().assertTextEquals(copy.exampleMeaning)
        ui.onNodeWithTag("detail-tip-toggle").performScrollTo().performClick()
        ui.onNodeWithTag("detail-tip").performScrollTo().assertTextEquals(copy.readingTip)
        ui.onNodeWithTag("detail-continue").performClick()
        ui.waitUntil(5000) { db.changes.value.session!!.business.phase==StudyPhase.CARD }
        Assert.assertEquals(rated.progress,db.changes.value.progress)
        Assert.assertEquals(rated.session!!.business.appearances,db.changes.value.session!!.business.appearances)
    }
}
