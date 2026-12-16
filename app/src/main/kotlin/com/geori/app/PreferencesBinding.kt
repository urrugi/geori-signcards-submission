package com.geori.app
import android.content.Context
import com.geori.application.PreferencesPort
import com.geori.adapters.local.LocalPreferencesFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Singleton
import kotlinx.coroutines.*
@Module @InstallIn(SingletonComponent::class) object PreferencesBinding {
 @Provides @Singleton fun preferences(@ApplicationContext context:Context):PreferencesPort = LocalPreferencesFactory.create(context,CoroutineScope(SupervisorJob()+Dispatchers.IO))
}
