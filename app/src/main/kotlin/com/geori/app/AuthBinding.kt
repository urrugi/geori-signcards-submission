package com.geori.app

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.geori.adapters.remote.*
import com.geori.adapters.platform.*
import com.geori.application.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class) object AuthBinding {
 private fun settings():SupabaseConfig?=runCatching {
  SupabaseConfig(BuildConfig.SUPABASE_URL,BuildConfig.SUPABASE_PUBLISHABLE_KEY)
 }.getOrNull()
 @Provides @Singleton fun maintenanceRemote(http:JsonHttpPort):AccountMaintenanceRemote=SupabaseAccountMaintenance(settings(),http)
 @Provides @Singleton fun maintenance(store:StudyUnitOfWork,sessions:SessionService,remote:AccountMaintenanceRemote,ids:IdGeneratorPort)=AccountMaintenanceService(store,sessions,remote,ids)
 @Provides @Singleton fun syncRemote(http:JsonHttpPort):ProgressSyncRemote=SupabaseProgressSync(settings(),http)
 @Provides @Singleton fun sync(store:StudyUnitOfWork,sessions:SessionService,remote:ProgressSyncRemote,accounts:AccountRemote,clock:ClockPort)=ProgressSyncService(store,sessions,remote,accounts,clock::instant)
 @Provides @Singleton fun accountRemote(http:JsonHttpPort):AccountRemote=SupabaseAccounts(settings(),http)
 @Provides @Singleton fun accounts(store:StudyUnitOfWork,sessions:SessionService,remote:AccountRemote)=AccountSwitchService(store,sessions,remote)
 @Provides @Singleton fun vault(@ApplicationContext context:Context):SessionVault=AndroidSessionVault(context)
 @Provides @Singleton fun refresh(http:JsonHttpPort,clock:ClockPort):SessionRefreshPort=SupabaseSessionRefresh(settings(),http,clock::instant)
 @Provides @Singleton fun sessions(vault:SessionVault,remote:SessionRefreshPort,clock:ClockPort)=SessionService(vault,remote,clock::instant)
 @Provides @Singleton fun http():JsonHttpPort=UrlConnectionJsonHttp()
 @Provides @Singleton fun emailRemote(http:JsonHttpPort,clock:ClockPort):EmailAuthRemote {
  val config=settings()
  return SupabaseEmailAuth(config,http,clock::instant)
 }
 @Provides @Singleton fun elapsed():ElapsedTimePort=AndroidElapsedTime()
 @Provides @Singleton fun emailOtp(remote:EmailAuthRemote,elapsed:ElapsedTimePort)=EmailOtpService(remote,elapsed)
 @Provides @Singleton fun entropy():AuthEntropyPort=AndroidAuthEntropy()
 @Provides @Singleton fun googleRemote(http:JsonHttpPort,clock:ClockPort):GoogleAuthRemote=SupabaseGoogleAuth(settings(),http,clock::instant)
 @Provides @Singleton fun googleService(remote:GoogleAuthRemote,entropy:AuthEntropyPort,elapsed:ElapsedTimePort)=GoogleSignInService(remote,entropy,elapsed,BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank() && settings()!=null)
 @Provides @Singleton fun browserRemote(http:JsonHttpPort,clock:ClockPort):BrowserAuthRemote=SupabaseBrowserAuth(settings(),http,clock::instant,BuildConfig.APPLE_ENABLED)
 @Provides @Singleton fun browserService(remote:BrowserAuthRemote,entropy:AuthEntropyPort,elapsed:ElapsedTimePort)=BrowserAuthService(remote,entropy,elapsed)
}
