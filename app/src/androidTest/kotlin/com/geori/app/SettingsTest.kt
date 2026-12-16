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

@HiltAndroidTest class SettingsTest {
    @get:Rule(order=0) val hilt=HiltAndroidRule(this)
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Inject lateinit var store:StudyUnitOfWork
    @Before fun inject(){hilt.inject()}
    @Test fun soundSourcesAndConfirmedLocalResetWorkWithoutNetwork() {
        ui.waitUntil(10000){ui.onAllNodesWithTag("tab-settings").fetchSemanticsNodes().isNotEmpty()}
        runBlocking {store.transact {write(read().copy(progress=mapOf(WordId("0") to WordProgress(WordId("0"),1,Instant.EPOCH,LocalDate.of(2026,10,21),Rating.GOT)),fences=mapOf(WordId("0") to RevisionFence(4))))}}
        val db=store as MemoryStudyStore;val before=db.changes.value
        ui.onNodeWithTag("tab-settings").performClick()
        ui.onNodeWithTag("sound-toggle").performClick();ui.onNodeWithTag("sound-toggle").assertIsOff()
        ui.onNodeWithTag("settings-sources").performClick()
        ui.onNodeWithTag("screen-sources").assertExists()
        Assert.assertEquals(before,db.changes.value)
        ui.onNodeWithTag("sources-back").performClick()
        ui.onNodeWithTag("settings-reset").performScrollTo().performClick()
        ui.onNodeWithTag("reset-cancel").performClick()
        Assert.assertEquals(before,db.changes.value)
        ui.onNodeWithTag("settings-reset").performScrollTo().performClick()
        ui.onNodeWithTag("reset-confirm").performClick()
        ui.waitUntil(5000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty() && db.changes.value.progress.isEmpty()}
        Assert.assertEquals(before.owner.progressEpoch+1,db.changes.value.owner.progressEpoch)
        ui.onNodeWithTag("tab-settings").performClick();ui.onNodeWithTag("sound-toggle").assertIsOff()
    }
}
