package com.geori.app
import android.app.AlarmManager
import android.content.Context
import android.content.ContextWrapper
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.platform.SystemStudyClock
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import org.junit.Assert.*
import org.junit.Test
import java.util.TimeZone

class TimeSignalTest {
 @Test fun registeredClockReceiverInvalidatesQueriesAndUnregistersOnAllSupportedApis()=runBlocking {
  val base=InstrumentationRegistry.getInstrumentation().targetContext
  var registered:BroadcastReceiver?=null;var actions:IntentFilter?=null;var removed=false
  val context=object:ContextWrapper(base){
   override fun getApplicationContext():Context=this
   override fun registerReceiver(receiver:BroadcastReceiver?,filter:IntentFilter?):Intent?{registered=receiver;actions=filter;return null}
   override fun registerReceiver(receiver:BroadcastReceiver?,filter:IntentFilter?,flags:Int):Intent?=registerReceiver(receiver,filter)
   override fun unregisterReceiver(receiver:BroadcastReceiver){assertSame(registered,receiver);removed=true}
  }
  val clock=SystemStudyClock(context);val signals=Channel<Unit>(Channel.UNLIMITED)
  val original=TimeZone.getDefault();val other=if(original.id=="Asia/Seoul")"UTC"else "Asia/Seoul"
  val job=launch(Dispatchers.Default){clock.changes.collect{signals.send(Unit)}}
  try{
   withTimeout(5000){signals.receive()}
   for(action in listOf(Intent.ACTION_DATE_CHANGED,Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED))assertTrue(actions!!.hasAction(action))
   // Process-local default only: this contract test does not change the device setting.
   TimeZone.setDefault(TimeZone.getTimeZone(other));registered!!.onReceive(context,Intent(Intent.ACTION_TIMEZONE_CHANGED))
   withTimeout(2500){signals.receive()};assertEquals(other,clock.zone().id)
  }finally{job.cancelAndJoin();TimeZone.setDefault(original)}
  assertTrue(removed)
 }
 // UiAutomation.adoptShellPermissionIdentity is available from API 29.
 @SdkSuppress(minSdkVersion=29)
 @Test fun systemTimezoneChangeImmediatelyInvalidatesDateQueries()=runBlocking {
  val instrumentation=InstrumentationRegistry.getInstrumentation();val context=instrumentation.targetContext
  val original=TimeZone.getDefault().id;val other=if(original=="Asia/Seoul")"UTC"else "Asia/Seoul"
  val signals=Channel<Unit>(Channel.UNLIMITED)
  val clock=SystemStudyClock(context)
  val job=launch(Dispatchers.Default){clock.changes.collect{signals.send(Unit)}}
  instrumentation.uiAutomation.adoptShellPermissionIdentity("android.permission.SET_TIME_ZONE")
  val alarms=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
  try {
   withTimeout(5000){signals.receive()}
   alarms.setTimeZone(other)
   withTimeout(2500){signals.receive()}
   assertEquals(other,clock.zone().id)
  }finally {alarms.setTimeZone(original);job.cancelAndJoin();instrumentation.uiAutomation.dropShellPermissionIdentity()}
 }
}
