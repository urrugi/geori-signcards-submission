package com.geori.testing
import com.geori.application.*
import kotlinx.coroutines.flow.*
class MemoryPreferences(initial:Preferences=Preferences()):PreferencesPort {
 private val state=MutableStateFlow(initial)
 override val changes=state.asStateFlow()
 override suspend fun update(transform:(Preferences)->Preferences){state.update(transform)}
}
class FakePlatformLocale(var selected:String?=null,var device:List<String> = listOf("en-US")):PlatformLocalePort {
 override fun appLanguageTag()=selected
 override fun deviceLanguageTags()=device
 override suspend fun applyAppLanguage(tag:String){selected=tag}
}
