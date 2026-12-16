package com.geori.application
import com.geori.domain.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class CatalogServiceTest {
 private val word=WordDefinition(WordId("0"),"출구","chulgu",Category.TRANSPORT,0,"출구예요","chulguyeyo")
 private val words=object:ContentCatalogPort {override fun words()=listOf(word)}
 private val copies=object:LearningCopyPort {override fun copy(wordId:WordId,language:AppLanguage)=LearningCopy(wordId,language,"meaning-${language.tag}","context","example","tip")}
 private val ui=object:UiCopyPort {override fun labels(language:AppLanguage)=mapOf("home" to language.nativeName)}
 @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
 @Test fun loadKeepsEveryLanguageDistinctAndImageRequestsKeepTheirIdentity()=runTest {
  val requests=mutableListOf<Pair<WordId,Boolean>>()
  val service=CatalogService(words,copies,ui,object:ImageAssetPort{override suspend fun image(id:WordId,thumbnail:Boolean):ByteArray {requests+=id to thumbnail;return byteArrayOf(if(thumbnail)1 else 2)}},StandardTestDispatcher(testScheduler))
  val snapshot=service.load();assertEquals(word,snapshot.word(word.id));assertEquals(8,snapshot.copies.size)
  for(language in AppLanguage.entries){assertEquals(language,snapshot.copy(word.id,language).language);assertEquals("meaning-${language.tag}",snapshot.copy(word.id,language).meaning);assertEquals(language.nativeName,snapshot.text(language,"home"))}
  assertArrayEquals(byteArrayOf(2),service.image(word.id));assertArrayEquals(byteArrayOf(1),service.image(word.id,true));assertEquals(listOf(word.id to false,word.id to true),requests)
  assertEquals(ConceptDefinition(word.id,word.korean,word.category),words.concepts().single())
  assertThrows(NoSuchElementException::class.java){snapshot.copy(WordId("1"),AppLanguage.JA)}
 }
 @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
 @Test fun missingCopyFailsWholeSnapshotRatherThanFallingBackToEnglish()=runTest {
  val missing=object:LearningCopyPort{override fun copy(wordId:WordId,language:AppLanguage):LearningCopy {if(language==AppLanguage.JA)error("Missing Japanese");return copies.copy(wordId,language)}}
  val service=CatalogService(words,missing,ui,object:ImageAssetPort{override suspend fun image(id:WordId,thumbnail:Boolean)=byteArrayOf()},StandardTestDispatcher(testScheduler))
  assertTrue(runCatching{service.load()}.exceptionOrNull() is IllegalStateException)
 }
}
