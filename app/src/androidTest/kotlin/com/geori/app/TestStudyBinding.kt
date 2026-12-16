package com.geori.app
import com.geori.application.*
import com.geori.testing.MemoryStudyStore
import dagger.Module
import dagger.Provides
import dagger.hilt.testing.TestInstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @TestInstallIn(components=[SingletonComponent::class],replaces=[StudyPersistenceBinding::class]) object TestStudyBinding {
    @Provides @Singleton fun store():StudyUnitOfWork=MemoryStudyStore()
}
