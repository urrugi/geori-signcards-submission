package com.geori.adapters.platform
import android.os.SystemClock
import com.geori.application.ElapsedTimePort
class AndroidElapsedTime:ElapsedTimePort { override fun millis():Long=SystemClock.elapsedRealtime() }
