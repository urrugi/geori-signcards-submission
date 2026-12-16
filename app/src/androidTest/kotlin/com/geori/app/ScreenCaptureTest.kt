package com.geori.app
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.*
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.*
import com.geori.application.*
import com.geori.domain.*
import com.geori.presentation.*
import com.geori.testing.*
import java.io.File
import java.time.*
import java.util.*
import kotlinx.coroutines.*
import org.junit.*
open class ScreenCaptureFixture {
 @get:Rule val ui=createComposeRule()
 protected fun capture(language:AppLanguage,width:Int=390,fontScale:Float=1f){
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  val catalog=LazyAssetCatalog{context.assets.open("catalog.json").bufferedReader().use{it.readText()}}
  val assets=CatalogService(catalog,catalog,catalog,AssetImages(context,Dispatchers.IO),Dispatchers.IO)
  val gate=CompletableDeferred<Unit>()
  val queries=object:CatalogQueries{override suspend fun load():CatalogSnapshot{gate.await();return assets.load()};override suspend fun image(id:WordId,thumbnail:Boolean)=assets.image(id,thumbnail)}
  val now=Instant.parse("2026-10-21T00:00:00Z")
  val clock=object:ClockPort{override fun instant()=now;override fun zone()=ZoneId.of("Asia/Seoul")}
  val store=MemoryStudyStore();val preferenceStore=MemoryPreferences(Preferences(language=language.tag,platformLanguage=language.tag,intro=IntroStep.COMPLETE,sound=false));val prefs=SettingsService(preferenceStore,FakePlatformLocale(language.tag))
  val reads=StudyReadService(store,catalog,catalog,clock,Dispatchers.IO);val ids=object:IdGeneratorPort{override fun next()=UUID.randomUUID().toString()}
  val commands=StudyService(store,catalog,clock,ids);val models=ViewModelStore()
  var token:AuthSession?=null
  val sessions=SessionService(object:SessionVault{override suspend fun read()=token;override suspend fun write(session:AuthSession?){token=session}},SessionRefreshPort{error("fixture only")}){now}
  val session=AuthSession("fixture-account","phase1@example.com","fixture-access","fixture-refresh",now.plusSeconds(3600))
  val entropy=AuthEntropyPort{UUID.randomUUID().toString().replace("-","")+"a".repeat(11)}
  val browser=BrowserAuthService(object:BrowserAuthRemote{override fun appleAuthorizationUrl(redirect:String,challenge:String):String?=null;override suspend fun requestEmailLink(email:String,redirect:String,challenge:String)=AuthResult(Unit);override suspend fun exchange(code:String,verifier:String)=AuthResult(session)},entropy,ElapsedTimePort{0})
  val remote=object:AccountRemote{override suspend fun load(session:AuthSession)=AuthResult(AccountSnapshot(session.ownerId,0,emptyMap(),emptyMap()));override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>)=AuthResult(AccountSnapshot(session.ownerId,epoch,progress,progress.keys.associateWith{1L}))}
  lateinit var vm:GeoriViewModel;lateinit var auth:AuthViewModel
  ui.runOnUiThread{vm=GeoriViewModel(queries,prefs,SavedStateHandle(),commands,reads,ids,reads,RecordingPlayback());auth=AuthViewModel(GoogleSignInService(GoogleAuthRemote{_,_->AuthResult(session)},entropy,ElapsedTimePort{0},true),browser,AccountSwitchService(store,sessions,remote),sessions,store);models.put("vm",vm);models.put("auth",auth)}
  val configuration=Configuration(context.resources.configuration).apply{setLocale(Locale.forLanguageTag(language.tag));this.fontScale=fontScale}
  val localized=context.createConfigurationContext(configuration)
  val density=ui.density.density
  ui.setContent{CompositionLocalProvider(LocalDensity provides Density(density,fontScale),LocalContext provides localized,LocalConfiguration provides configuration){Box(Modifier.requiredSize(width.dp,844.dp).testTag("capture-root")){GeoriApp("거리",vm,auth,GoogleCredentialPort{GoogleCredentialResult.Token("fixture")},ExternalBrowserPort{true})}}}
  val output=File(context.getExternalFilesDir(null),if(fontScale>1f)"phase44" else "phase43").apply{mkdirs()}
  fun shot(id:String){ui.waitForIdle();ui.onNodeWithTag("capture-root").captureToImage().asAndroidBitmap().let{bitmap->File(output,"${language.tag}-$id.png").outputStream().use{bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}};
   if(fontScale>1f){
    val root=ui.onNodeWithTag("capture-root").fetchSemanticsNode().boundsInRoot
    val nodes=ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),useUnmergedTree=true).fetchSemanticsNodes()
    ui.runOnIdle{for(node in nodes){
     if(node.boundsInRoot.width<=0 || node.boundsInRoot.height<=0)continue
     var ancestor:SemanticsNode?=node;var scrollable=false
     while(ancestor!=null){if(ancestor.config.contains(SemanticsProperties.HorizontalScrollAxisRange) || ancestor.config.contains(SemanticsProperties.EditableText))scrollable=true;ancestor=ancestor.parent}
     if(scrollable)continue
     val layouts=mutableListOf<TextLayoutResult>();node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
     for(layout in layouts){
      Assert.assertFalse("${language.tag}/$id clipped text: ${layout.layoutInput.text} size=${layout.size} limits=${layout.layoutInput.constraints} width=${layout.didOverflowWidth} height=${layout.didOverflowHeight} paragraph=${layout.multiParagraph.width}x${layout.multiParagraph.height} lineRight=${layout.getLineRight(0)}",layout.multiParagraph.height-layout.size.height>1f || (0 until layout.lineCount).any{layout.isLineEllipsized(it) || layout.getLineRight(it)>layout.size.width+1f || layout.getLineLeft(it)< -1f})
      Assert.assertTrue("${language.tag}/$id text extends past screen: ${layout.layoutInput.text}",node.boundsInRoot.left+layout.size.width<=root.right+2)
     }
    }}
   }
   }
  fun touch(tag:String){val bounds=ui.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot;Assert.assertTrue("$tag width",bounds.width>=48*density-1);Assert.assertTrue("$tag height",bounds.height>=48*density-1)}
  fun go(route:Route){ui.runOnUiThread{vm.navigate(route)};ui.waitUntil(10000){vm.ui.value.route==route};ui.waitForIdle()}
  fun seed(progress:Map<WordId,WordProgress> = emptyMap()){
   runBlocking{store.transact{val before=read();write(StudyStore(owner=OwnerToken("guest",generation=before.owner.generation+1),version=before.version+1,progress=progress))}}
   ui.waitUntil(10000){vm.ui.value.home?.store?.owner==store.changes.value.owner}
  }
  fun action(action:StudyAction){val before=store.changes.value;val b=before.session?.business;val outcome=runBlocking{commands.execute(StudyInput(ids.next(),before.owner,before.version,before.session?.id,b?.let{it.detailId?:it.queue.firstOrNull()}),action)};Assert.assertNull(outcome.failure);ui.waitUntil(10000){vm.ui.value.home?.store?.version==store.changes.value.version}}
  val baseline=mapOf(WordId("30") to WordProgress(WordId("30"),1,Instant.parse("2026-10-19T03:00:00Z"),LocalDate.parse("2099-01-01"),Rating.GOT),WordId("15") to WordProgress(WordId("15"),0,Instant.parse("2026-10-18T03:00:00Z"),LocalDate.parse("2026-10-18"),Rating.AGAIN))
  try{
   shot("S00");gate.complete(Unit);ui.waitUntil(10000){vm.ui.value.home!=null}
   runBlocking{preferenceStore.update{it.copy(intro=IntroStep.LANGUAGE)}};ui.waitUntil(10000){vm.ui.value.preferences?.value?.intro==IntroStep.LANGUAGE};go(Route.LANGUAGE);touch("language-confirm");shot("S01");go(Route.GUIDE);shot("S02");runBlocking{preferenceStore.update{it.copy(intro=IntroStep.COMPLETE)}}
   seed(baseline);go(Route.HOME);ui.onNodeWithTag("home-start").assertExists();shot("S03");if(fontScale>1f){ui.onNodeWithTag("home-start").performScrollTo();touch("home-start");touch("open-auth")}
   seed();action(StudyAction.Start(StudyMode.LEARN));go(Route.STUDY);shot("S04")
   action(StudyAction.Reveal);touch("rate-GOT");touch("rate-AGAIN");action(StudyAction.Rate(Rating.AGAIN));shot("S05");if(fontScale>1f){ui.onNodeWithTag("detail-tip-toggle").performScrollTo().performClick();ui.onNodeWithTag("detail-tip").performScrollTo().assertIsDisplayed()}
   ui.runOnUiThread{vm.zoom(store.changes.value.session!!.business.detailId!!)};ui.waitForIdle();shot("S06")
   seed();action(StudyAction.Start(StudyMode.LEARN));while(store.changes.value.session!!.business.phase!=StudyPhase.RESULT){action(StudyAction.Reveal);action(StudyAction.Rate(Rating.GOT))};go(Route.STUDY);touch("result-continue");shot("S07")
   seed(baseline);go(Route.WORDBOOK);ui.waitUntil(10000){vm.ui.value.book!=null};shot("S08")
   ui.runOnUiThread{vm.openWord(WordId("30"))};ui.waitForIdle();shot("S09")
   ui.runOnUiThread{auth.open()};ui.waitForIdle();shot("S10")
   ui.runOnUiThread{auth.emailPage()};ui.waitForIdle();shot("S11")
   ui.runOnUiThread{auth.email("phase1@example.com");auth.sendLink()};ui.waitUntil(10000){auth.ui.value.page==AuthPage.LINK_SENT};shot("S12")
   ui.runOnUiThread{auth.google(GoogleCredentialPort{GoogleCredentialResult.Token("fixture")})};ui.waitUntil(10000){auth.ui.value.page==AuthPage.VERIFIED};shot("S13")
   ui.runOnUiThread{auth.close()};go(Route.SETTINGS);shot("S14")
   ui.runOnUiThread{auth.google(GoogleCredentialPort{GoogleCredentialResult.Token("fixture")})};ui.waitUntil(10000){auth.ui.value.page==AuthPage.VERIFIED};ui.runOnUiThread{auth.activate(false)};ui.waitUntil(10000){auth.ui.value.page==AuthPage.CLOSED && auth.accountSpace.value};ui.runOnUiThread{auth.open()};ui.waitForIdle();shot("S15")
   ui.runOnUiThread{auth.close()};go(Route.LANGUAGE);shot("S16");go(Route.SOURCES);shot("S17")
   Assert.assertEquals(18,output.listFiles()!!.count{it.name.startsWith(language.tag+"-")})
  }finally{ui.runOnUiThread{models.clear()}}
 }
}

class ScreenCaptureTest:ScreenCaptureFixture(){
 @Test fun englishScreens()=capture(AppLanguage.EN)
 @Test fun japaneseScreens()=capture(AppLanguage.JA)
}
@RunWith(Parameterized::class)
class LargeFontScreenTest(private val language:AppLanguage):ScreenCaptureFixture(){
 companion object{@JvmStatic @Parameterized.Parameters(name="{0}")fun cases()=AppLanguage.entries.map{arrayOf(it)}}
 @Test fun allScreensAt320dpAnd200Percent()=capture(language,320,2f)
}
