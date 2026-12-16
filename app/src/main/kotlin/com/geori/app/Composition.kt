package com.geori.app
import android.content.Context
import com.geori.domain.AppIdentity
import com.geori.application.*
import com.geori.adapters.local.*
import com.geori.adapters.platform.AndroidLocales
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
@Module @InstallIn(SingletonComponent::class) object Composition {
 @Provides fun identity()=AppIdentity()
 @Provides @Singleton fun catalog(@ApplicationContext context:Context)=LazyAssetCatalog { context.assets.open("catalog.json").bufferedReader().use{it.readText()} }
 @Provides @Singleton fun images(@ApplicationContext context:Context):ImageAssetPort=AssetImages(context,Dispatchers.IO)
 @Provides @Singleton fun queries(catalog:LazyAssetCatalog,images:ImageAssetPort):CatalogQueries{
  val service=CatalogService(catalog,catalog,catalog,images,Dispatchers.IO)
  return object:CatalogQueries{
   override suspend fun load()=startupTiming("catalog"){service.load()}
   override suspend fun image(id:com.geori.domain.WordId,thumbnail:Boolean)=service.image(id,thumbnail)
  }
 }
 @Provides @Singleton fun locales(@ApplicationContext context:Context):PlatformLocalePort=AndroidLocales(context,Dispatchers.Main.immediate)
 @Provides @Singleton fun settings(port:PreferencesPort,locales:PlatformLocalePort):PreferencesCommands{
  val service=SettingsService(port,locales)
  return object:PreferencesCommands by service{override suspend fun initialize()=startupTiming("preferences"){service.initialize()}}
 }
}
