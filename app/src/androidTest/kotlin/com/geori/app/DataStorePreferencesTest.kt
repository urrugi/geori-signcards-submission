package com.geori.app
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.LocalPreferencesFactory
import com.geori.application.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Test
import org.junit.Assert.*
import java.io.File
import java.util.UUID
class DataStorePreferencesTest {
 @Test fun savedSettingsSurviveStoreReopening()=runBlocking {
  val file=File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,"prefs-${UUID.randomUUID()}.preferences_pb")
  val first=CoroutineScope(SupervisorJob()+Dispatchers.IO)
  val port=LocalPreferencesFactory.create(file,first)
  port.update{Preferences("ja","ja",IntroStep.COMPLETE,false)}
  first.coroutineContext[Job]!!.cancelAndJoin()
  val second=CoroutineScope(SupervisorJob()+Dispatchers.IO)
  try {val saved=LocalPreferencesFactory.create(file,second).changes.first();assertEquals("ja",saved.language);assertEquals(IntroStep.COMPLETE,saved.intro);assertFalse(saved.sound)}
  finally {second.coroutineContext[Job]!!.cancelAndJoin();file.delete()}
 }
}