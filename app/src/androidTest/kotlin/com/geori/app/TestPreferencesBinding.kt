package com.geori.app
import com.geori.application.*
import com.geori.testing.MemoryPreferences
import dagger.Module
import dagger.Provides
import dagger.hilt.testing.TestInstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
@Module @TestInstallIn(components=[SingletonComponent::class],replaces=[PreferencesBinding::class]) object TestPreferencesBinding {
 @Provides @Singleton fun preferences():PreferencesPort=MemoryPreferences(Preferences(intro=IntroStep.COMPLETE))
}
