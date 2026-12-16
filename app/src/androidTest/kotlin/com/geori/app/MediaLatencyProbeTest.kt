package com.geori.app
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.AssetAudioCatalog
import com.geori.adapters.platform.Media3Audio
import com.geori.application.*
import com.geori.domain.*
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.*
import org.junit.*
import dagger.hilt.android.testing.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
@HiltAndroidTest class MediaLatencyProbeTest {
 @get:Rule(order=0)val hilt=HiltAndroidRule(this)
 @get:Rule(order=1)val ui=createAndroidComposeRule<MainActivity>()
 @Before fun inject(){hilt.inject()}
 @Test fun measureBundledAudioUntilMedia3PlayingWithoutClaimingAudibleLatency()=runBlocking {
  ui.waitUntil(10000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
  val player=PlaybackCoordinator(AssetAudioCatalog(context,Dispatchers.IO),Media3Audio(context,Dispatchers.Main.immediate),scope)
  val samples=mutableListOf<Long>()
  try{
   repeat(20){index->
    val start=SystemClock.elapsedRealtimeNanos();val kind=ClipKind.entries[index%2]
    player.play(WordId("30"),kind)
    val state=withTimeout(15000){player.state.first{it.kind==kind && it.status in listOf(AudioStatus.PLAYING,AudioStatus.FAILED)}}
    assertEquals(AudioStatus.PLAYING,state.status);samples+=(SystemClock.elapsedRealtimeNanos()-start)/1000000
    player.stop()
   }
   File(context.getExternalFilesDir(null),"phase45-media.json").writeText(JSONObject().put("buildType","debug").put("scope","Emulator Media3 PLAYING callback; not acoustic first sound or human listening").put("samplesMs",JSONArray(samples)).put("p95Ms",samples.sorted()[18]).put("firstMs",samples.first()).toString(2))
  }finally{player.stop();scope.cancel()}
 }
}
