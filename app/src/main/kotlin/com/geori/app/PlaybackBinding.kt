package com.geori.app
import android.content.Context
import com.geori.adapters.local.AssetAudioCatalog
import com.geori.adapters.platform.Media3Audio
import com.geori.application.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.*

@Module @InstallIn(SingletonComponent::class) object PlaybackBinding {
    @Provides @Singleton fun playback(@ApplicationContext context:Context):PlaybackCommands=PlaybackCoordinator(
        AssetAudioCatalog(context,Dispatchers.IO),Media3Audio(context,Dispatchers.Main.immediate),CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate))
}
