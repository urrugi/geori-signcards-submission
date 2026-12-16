package com.geori.application
import com.geori.domain.*
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
data class CatalogSnapshot(val words: List<WordDefinition>,val copies: Map<Pair<WordId,AppLanguage>,LearningCopy>,val ui: Map<AppLanguage,Map<String,String>>,val lessons:List<LessonDefinition> = emptyList()) {
 fun word(id:WordId)=words.first { it.id==id }
 fun copy(id:WordId,language:AppLanguage)=copies.getValue(id to language)
 fun text(language:AppLanguage,key:String)=ui.getValue(language).getValue(key)
}
interface ImageAssetPort { suspend fun image(id:WordId,thumbnail:Boolean=false):ByteArray }
interface CatalogQueries { suspend fun load():CatalogSnapshot; suspend fun image(id:WordId,thumbnail:Boolean=false):ByteArray }
class CatalogService(private val words:ContentCatalogPort,private val copies:LearningCopyPort,private val ui:UiCopyPort,private val images:ImageAssetPort,private val io:CoroutineDispatcher):CatalogQueries {
 override suspend fun load()=withContext(io) {
  val definitions=words.words()
  CatalogSnapshot(definitions,definitions.flatMap { w->AppLanguage.entries.map { l->(w.id to l) to copies.copy(w.id,l) } }.toMap(),AppLanguage.entries.associateWith{ui.labels(it)},words.lessons())
 }
 override suspend fun image(id:WordId,thumbnail:Boolean)=images.image(id,thumbnail)
}
