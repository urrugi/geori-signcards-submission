package com.geori.app
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.flow.*
internal suspend fun <T> startupTiming(name:String,block:suspend()->T):T {
 if(!BuildConfig.DEBUG)return block()
 val started=SystemClock.elapsedRealtime()
 try{return block()}finally{Log.d("GeoriStartup",name+"Ms="+(SystemClock.elapsedRealtime()-started))}
}
internal fun <T> Flow<T>.startupTiming(name:String):Flow<T> = if(!BuildConfig.DEBUG)this else flow {
 val started=SystemClock.elapsedRealtime();var first=true
 collect{if(first){first=false;Log.d("GeoriStartup",name+"Ms="+(SystemClock.elapsedRealtime()-started))};emit(it)}
}
