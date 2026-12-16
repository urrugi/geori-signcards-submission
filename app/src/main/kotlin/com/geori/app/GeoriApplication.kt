package com.geori.app
import android.app.Application
import androidx.work.*
import dagger.hilt.android.HiltAndroidApp
@HiltAndroidApp class GeoriApplication : Application(),Configuration.Provider {
 override val workManagerConfiguration:Configuration get()=Configuration.Builder().build()
 override fun onCreate(){
  super.onCreate()
  WorkManager.getInstance(this).cancelUniqueWork("geori-progress-sync")
 }
}
