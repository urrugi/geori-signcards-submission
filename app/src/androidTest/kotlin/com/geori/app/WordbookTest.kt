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

@HiltAndroidTest class WordbookTest {
    @get:Rule(order=0) val hilt=HiltAndroidRule(this)
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Inject lateinit var store:StudyUnitOfWork
    @Before fun inject(){hilt.inject()}
    @Test fun searchFiltersDatesAndTabsAreReadOnlyAndRestored() {
        ui.waitUntil(10000) { ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty() }
        val catalog=runBlocking { ui.activity.queries.load() }
        runBlocking { ui.activity.preferences.chooseLanguage(AppLanguage.EN,false) }
        ui.waitUntil(10000) { ui.onAllNodesWithText(AppLanguage.EN.tag.uppercase()).fetchSemanticsNodes().isNotEmpty() }
        runBlocking { store.transact { write(read().copy(progress=mapOf(WordId("15") to WordProgress(WordId("15"),1,Instant.parse("2026-10-21T00:00:00Z"),LocalDate.of(2026,10,22),Rating.GOT)))) } }
        val before=(store as MemoryStudyStore).changes.value
        ui.onNodeWithTag("tab-wordbook").performClick()
        ui.onNodeWithTag("book-count").assertTextContains("300",substring=true)
        ui.onNodeWithTag("book-filter-open").performScrollTo().performClick()
        ui.onNodeWithTag("book-status-GOT").performScrollTo().performClick()
        ui.onNodeWithTag("book-filter-close").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("word-row-15").fetchSemanticsNodes().isNotEmpty() && ui.onAllNodesWithTag("word-row-30").fetchSemanticsNodes().isEmpty() }
        ui.onNodeWithTag("book-filter-open").performScrollTo().performClick()
        ui.onNodeWithTag("category-TRANSPORT").performScrollTo().performClick()
        ui.onNodeWithTag("book-filter-close").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("book-empty").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("book-clear").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("word-row-30").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("book-search").performTextReplacement(" YAKGUK ")
        ui.onNodeWithTag("book-search").performImeAction()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("word-row-15").fetchSemanticsNodes().size==1 && ui.onAllNodesWithTag("word-row-30").fetchSemanticsNodes().isEmpty() }
        ui.onNodeWithTag("book-count").assertTextContains("1",substring=true)
        ui.onNodeWithTag("book-count").assertTextEquals("1 word")
        ui.onNodeWithTag("last-15",useUnmergedTree=true).assertExists()
        ui.onNodeWithTag("tab-settings").performClick();ui.onNodeWithTag("tab-wordbook").performClick()
        ui.onNodeWithTag("book-search").assertTextContains(" YAKGUK ",substring=true)
        ui.onNodeWithTag("book-search").performTextReplacement("no-such-word")
        ui.onNodeWithTag("book-search").performImeAction()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("book-empty").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("book-clear").performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("word-row-15").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("book-count").assertTextContains("300",substring=true)
        ui.onNodeWithTag("screen-wordbook").performScrollToNode(hasTestTag("word-row-100"))
        ui.onNodeWithTag("word-row-100").assertIsDisplayed()
        ui.onNodeWithTag("tab-settings").performClick();ui.onNodeWithTag("tab-wordbook").performClick()
        ui.onNodeWithTag("word-row-100").assertIsDisplayed()
        Assert.assertEquals(before,(store as MemoryStudyStore).changes.value)
    }
}
