package com.geori.app
import com.geori.application.PlaybackCommands
import com.geori.testing.RecordingPlayback
import dagger.Module
import dagger.Provides
import dagger.hilt.testing.TestInstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
@Module @TestInstallIn(components=[SingletonComponent::class],replaces=[PlaybackBinding::class]) object TestPlaybackBinding {
    @Provides @Singleton fun playback():PlaybackCommands=RecordingPlayback()
}
