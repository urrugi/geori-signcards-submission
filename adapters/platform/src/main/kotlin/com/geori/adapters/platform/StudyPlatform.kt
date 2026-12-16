package com.geori.adapters.platform
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.geori.application.*
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.channels.awaitClose

class SystemStudyClock(private val context:Context):ClockPort {
    override fun instant():Instant=Instant.now()
    override fun zone():ZoneId=ZoneId.systemDefault()
    override val changes=callbackFlow {
        val app=context.applicationContext
        val receiver=object:BroadcastReceiver(){override fun onReceive(context:Context?,intent:Intent?){trySend(Unit)}}
        val filter=IntentFilter().apply{addAction(Intent.ACTION_DATE_CHANGED);addAction(Intent.ACTION_TIME_CHANGED);addAction(Intent.ACTION_TIMEZONE_CHANGED)}
        if(Build.VERSION.SDK_INT>=33)app.registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED)
        else {@Suppress("DEPRECATION") app.registerReceiver(receiver,filter)}
        trySend(Unit)
        val ticker=launch {while(isActive){delay(30_000);trySend(Unit)}}
        awaitClose{ticker.cancel();app.unregisterReceiver(receiver)}
    }
}
class UuidIds:IdGeneratorPort { override fun next():String=UUID.randomUUID().toString() }
