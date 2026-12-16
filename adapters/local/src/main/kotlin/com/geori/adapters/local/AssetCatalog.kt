package com.geori.adapters.local
import android.content.Context
import com.geori.application.*
import com.geori.domain.*
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
class LazyAssetCatalog(private val source:()->String):ContentCatalogPort,LearningCopyPort,UiCopyPort {
 private val catalog by lazy { LocalizedCatalog(source()) }
 override fun lessons()=catalog.lessons()
 override fun words()=catalog.words()
 override fun copy(wordId:WordId,language:AppLanguage)=catalog.copy(wordId,language)
 override fun labels(language:AppLanguage)=catalog.labels(language)
}
class AssetImages(private val context:Context,private val io:CoroutineDispatcher):ImageAssetPort {
 override suspend fun image(id:WordId,thumbnail:Boolean)=withContext(io) { val folder=if(thumbnail)"thumbs" else "images";context.assets.open("content/$folder/word_${id.value.padStart(3,'0')}.webp").use{it.readBytes()} }
}
