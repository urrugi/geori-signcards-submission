package com.geori.app
import android.app.Activity
import com.geori.adapters.platform.AndroidGoogleCredential
import com.geori.adapters.platform.AndroidExternalBrowser
import com.geori.application.ExternalBrowserPort
import com.geori.application.GoogleCredentialPort
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityComponent
import dagger.hilt.android.scopes.ActivityScoped
@Module @InstallIn(ActivityComponent::class) object GoogleActivityBinding {
 @Provides @ActivityScoped fun credential(activity:Activity):GoogleCredentialPort=AndroidGoogleCredential(activity,BuildConfig.GOOGLE_WEB_CLIENT_ID)
 @Provides @ActivityScoped fun browser(activity:Activity):ExternalBrowserPort=AndroidExternalBrowser(activity)
}
