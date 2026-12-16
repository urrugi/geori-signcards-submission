package com.geori.adapters.local
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.*
import com.geori.application.*
import kotlinx.coroutines.flow.*
class DataStorePreferences(private val data:DataStore<androidx.datastore.preferences.core.Preferences>):PreferencesPort {
 private val language=stringPreferencesKey("language");private val platform=stringPreferencesKey("platformLanguage");private val intro=stringPreferencesKey("intro");private val sound=booleanPreferencesKey("sound")
 private val firstLessonResult=stringPreferencesKey("firstLessonResult")
 private fun decode(p:androidx.datastore.preferences.core.Preferences)=com.geori.application.Preferences(p[language],p[platform],p[intro]?.let{runCatching{IntroStep.valueOf(it)}.getOrNull()}?:IntroStep.LANGUAGE,p[sound]?:true,p[firstLessonResult])
 override val changes=data.data.map(::decode)
 override suspend fun update(transform:(com.geori.application.Preferences)->com.geori.application.Preferences) { data.edit { prefs ->
  val next=transform(decode(prefs))
  next.language?.let{prefs[language]=it}?:prefs.remove(language)
  next.platformLanguage?.let{prefs[platform]=it}?:prefs.remove(platform)
  prefs[intro]=next.intro.name;prefs[sound]=next.sound
  next.firstLessonResult?.let{prefs[firstLessonResult]=it}?:prefs.remove(firstLessonResult)
 } }
}

object LocalPreferencesFactory {
 fun create(context:android.content.Context,scope:kotlinx.coroutines.CoroutineScope):PreferencesPort = create(context.preferencesDataStoreFile("geori"),scope)
 fun create(file:java.io.File,scope:kotlinx.coroutines.CoroutineScope):PreferencesPort = DataStorePreferences(PreferenceDataStoreFactory.create(scope=scope,produceFile={file}))
}
