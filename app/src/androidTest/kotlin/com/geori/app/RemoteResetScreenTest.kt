package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.RecordingPlayback
import dagger.hilt.android.testing.*
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.*

@HiltAndroidTest class RemoteResetScreenTest {
 @get:Rule(order=0)val hilt=HiltAndroidRule(this)
 @get:Rule(order=1)val ui=createAndroidComposeRule<MainActivity>()
 @Inject lateinit var store:StudyUnitOfWork
 @Inject lateinit var audio:PlaybackCommands
 @Before fun inject(){hilt.inject()}
 @Test fun remoteEpochResetLeavesStudyWithoutBlankScreenAndStopsAudio(){
  ui.waitUntil(10000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
  startStudyForTest(ui,com.geori.domain.StudyMode.LEARN)
  ui.waitUntil(5000){ui.onAllNodesWithTag("screen-study").fetchSemanticsNodes().isNotEmpty()}
  val before=runBlocking{store.transact{read()}}
  ui.runOnIdle{(audio as RecordingPlayback).state.value=PlaybackState(audio.state.value.request+1,before.session!!.business.queue.first(),ClipKind.WORD,AudioStatus.PLAYING)}
  runBlocking{store.transact{write(read().copy(owner=before.owner.copy(progressEpoch=before.owner.progressEpoch+1,generation=before.owner.generation+1),version=before.version+1,session=null,progress=emptyMap(),fences=emptyMap(),undo=null,outbox=emptyList()))}}
  ui.waitUntil(5000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("screen-study").assertDoesNotExist()
  ui.waitUntil(5000){audio.state.value.status==AudioStatus.IDLE}
  startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
  ui.waitUntil(5000){ui.onAllNodesWithTag("screen-study").fetchSemanticsNodes().isNotEmpty()}
 }
}
