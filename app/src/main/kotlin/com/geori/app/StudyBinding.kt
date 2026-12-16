package com.geori.app
import android.content.Context
import com.geori.adapters.local.*
import com.geori.adapters.platform.*
import com.geori.application.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers

@Module @InstallIn(SingletonComponent::class) object StudyPersistenceBinding {
    @Provides @Singleton fun store(@ApplicationContext context:Context):StudyUnitOfWork=LocalStudyFactory.open(context).port
}
@Module @InstallIn(SingletonComponent::class) object StudyBinding {
    @Provides @Singleton fun clock(@ApplicationContext context:Context):ClockPort=SystemStudyClock(context)
    @Provides @Singleton fun ids():IdGeneratorPort=UuidIds()
    @Provides @Singleton fun reconciliation(store:StudyUnitOfWork,catalog:LazyAssetCatalog):CatalogReconciliation=CatalogReconciliationService(store,catalog)
    @Provides @Singleton fun commands(store:StudyUnitOfWork,catalog:LazyAssetCatalog,clock:ClockPort,ids:IdGeneratorPort,billing:StaminaBilling):StudyCommands=StudyService(store,catalog,clock,ids,billing)
    @Provides @Singleton fun reads(store:StudyUnitOfWork,catalog:LazyAssetCatalog,clock:ClockPort)=StudyReadService(store,catalog,catalog,clock,Dispatchers.IO)
    @Provides fun studyQueries(reads:StudyReadService):StudyQueries=object:StudyQueries{override fun observeHome(category:com.geori.domain.Category?)=reads.observeHome(category).startupTiming("home")}
    @Provides fun wordbookQueries(reads:StudyReadService):WordbookQueries=reads
}
