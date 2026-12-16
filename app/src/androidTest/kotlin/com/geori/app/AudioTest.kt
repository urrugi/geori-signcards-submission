package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.adapters.local.AssetAudioCatalog
import com.geori.adapters.platform.Media3Audio
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.*
import dagger.hilt.android.testing.*
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*

@HiltAndroidTest class AudioTest {
    @get:Rule(order=0) val hilt=HiltAndroidRule(this)
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Inject lateinit var playback:PlaybackCommands
    @Inject lateinit var store:StudyUnitOfWork
    @Before fun inject(){hilt.inject()}
    @Test fun hiddenCardHasNoAudioThenWordAndExampleUseSeparateCommands() {
        ui.waitUntil(10000) {ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
        startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
        ui.waitUntil(5000) {ui.onAllNodesWithTag("reveal-meaning").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithTag("listen-WORD").assertDoesNotExist()
        ui.onNodeWithTag("reveal-meaning").performClick()
        ui.onNodeWithTag("listen-WORD").performScrollTo().performClick()
        Assert.assertEquals(ClipKind.WORD,(playback as RecordingPlayback).requests.last().second)
        Assert.assertTrue((store as MemoryStudyStore).changes.value.progress.isEmpty())
        ui.onNodeWithTag("rate-AGAIN").performClick()
        ui.waitUntil(5000) {ui.onAllNodesWithTag("screen-again").fetchSemanticsNodes().isNotEmpty()}
        val before=(store as MemoryStudyStore).changes.value
        ui.onNodeWithTag("listen-EXAMPLE").performScrollTo().performClick()
        Assert.assertEquals(ClipKind.EXAMPLE,(playback as RecordingPlayback).requests.last().second)
        Assert.assertEquals(before,(store as MemoryStudyStore).changes.value)
    }
    @Test fun bundledWordAndExampleReachRealMedia3PlayingState()=runBlocking {
        ui.waitUntil(10000) {ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
        val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
        val player=PlaybackCoordinator(AssetAudioCatalog(ui.activity.applicationContext,Dispatchers.IO),Media3Audio(ui.activity.applicationContext,Dispatchers.Main.immediate),scope)
        try {
            for(kind in ClipKind.entries) {
                player.play(WordId("30"),kind)
                val value=withTimeout(15000){player.state.first { it.wordId==WordId("30") && it.kind==kind && it.status in listOf(AudioStatus.PLAYING,AudioStatus.FAILED) }}
                Assert.assertEquals(AudioStatus.PLAYING,value.status)
            }
            player.stop();Assert.assertEquals(AudioStatus.IDLE,player.state.value.status)
        } finally {player.stop();scope.cancel()}
    }
}
