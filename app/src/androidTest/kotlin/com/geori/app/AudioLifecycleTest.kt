package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.geori.application.*
import com.geori.domain.*
import dagger.hilt.android.testing.*
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.*

@HiltAndroidTest class AudioLifecycleTest {
    @get:Rule(order=0) val hilt=HiltAndroidRule(this)
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Inject lateinit var playback:PlaybackCommands
    @Inject lateinit var preferences:PreferencesCommands
    @Before fun inject(){hilt.inject()}
    @Test fun backgroundAndMuteStopAndResumeDoesNotAutoplay() {
        ui.waitUntil(10000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
        runBlocking{playback.play(WordId("0"),ClipKind.WORD)}
        ui.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        Assert.assertEquals(AudioStatus.IDLE,playback.state.value.status)
        ui.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        Assert.assertEquals(AudioStatus.IDLE,playback.state.value.status)
        runBlocking{playback.play(WordId("0"),ClipKind.WORD);preferences.setSound(false)}
        ui.waitUntil(5000){playback.state.value.status==AudioStatus.IDLE}
    }
}
