package com.geori.app

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.lifecycle.*
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.*
import com.geori.application.*
import com.geori.domain.*
import com.geori.presentation.*
import com.geori.testing.*
import kotlinx.coroutines.*
import org.junit.*
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.*
import java.util.UUID

@RunWith(Parameterized::class)
class WordbookReadingLayoutTest(private val width:Int,private val scale:Float){
 companion object{@JvmStatic @Parameterized.Parameters(name="{0}dp-{1}x")fun cases()=listOf(320,390).flatMap{w->listOf(1f,1.6f,2f).map{arrayOf<Any>(w,it)}}}
 @get:Rule val ui=createComposeRule()
 @Test fun longKoreanWordsKeepTheirPronunciationVisible(){
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  val catalog=LazyAssetCatalog{context.assets.open("catalog.json").bufferedReader().use{it.readText()}}
  val queries=CatalogService(catalog,catalog,catalog,AssetImages(context,Dispatchers.IO),Dispatchers.IO)
  val clock=object:ClockPort{override fun instant()=Instant.parse("2026-10-29T00:00:00Z");override fun zone()=ZoneId.of("Asia/Seoul")}
  val store=MemoryStudyStore();val reads=StudyReadService(store,catalog,catalog,clock,Dispatchers.IO)
  val ids=object:IdGeneratorPort{override fun next()=UUID.randomUUID().toString()}
  val prefs=SettingsService(MemoryPreferences(Preferences(language="en",intro=IntroStep.COMPLETE)),FakePlatformLocale("en"))
  val models=ViewModelStore();lateinit var vm:GeoriViewModel
  ui.runOnUiThread{vm=GeoriViewModel(queries,prefs,SavedStateHandle(mapOf("route" to Route.WORDBOOK.name)),StudyService(store,catalog,clock,ids),reads,ids,reads,RecordingPlayback());models.put("vm",vm)}
  val density=ui.density.density
  ui.setContent{CompositionLocalProvider(LocalDensity provides Density(density,scale)){Box(Modifier.requiredSize(width.dp,844.dp)){GeoriApp("거리",vm)}}}
  try{
   ui.waitUntil(15000){vm.ui.value.catalog!=null && vm.ui.value.home!=null}
   for(id in listOf(WordId("124"),WordId("293"),WordId("229"),WordId("201"),WordId("283"))){
    val word=vm.ui.value.catalog!!.word(id)
    ui.runOnUiThread{vm.bookFilter(BookFilter(query=word.korean))}
    ui.waitUntil(10000){ui.onAllNodesWithTag("word-row-${id.value}").fetchSemanticsNodes().isNotEmpty()}
    val reading=ui.onNode(hasText(word.romanization,substring=true),useUnmergedTree=true).assertIsDisplayed()
    val layouts=mutableListOf<TextLayoutResult>()
    reading.performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(layouts)}
    ui.onRoot().captureToImage().asAndroidBitmap().let{bitmap->java.io.File(context.getExternalFilesDir("review"),"reading-$width-$scale-${id.value}.png").outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}}
    for(layout in layouts)Assert.assertFalse("${word.korean}: pronunciation size=${layout.size}, paragraph=${layout.multiParagraph.width}x${layout.multiParagraph.height}, widthOverflow=${layout.didOverflowWidth}, lines=${(0 until layout.lineCount).map{layout.getLineRight(it)}}",layout.multiParagraph.height-layout.size.height>1f || (0 until layout.lineCount).any{layout.getLineRight(it)>layout.size.width+1f})
    for(layout in layouts)Assert.assertTrue("${word.korean}: pronunciation is fragmented into ${layout.lineCount} lines",layout.lineCount<=2)
   }
   val label=ui.onNodeWithText("Search",useUnmergedTree=true).assertIsDisplayed()
   val labelLayouts=mutableListOf<TextLayoutResult>();label.performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(labelLayouts)}
   for(layout in labelLayouts)Assert.assertEquals("Search label must stay on one line",1,layout.lineCount)
  }finally{ui.runOnUiThread{models.clear()}}
 }
}
