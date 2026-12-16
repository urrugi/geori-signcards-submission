package com.geori.presentation
import androidx.compose.foundation.*
import androidx.activity.compose.BackHandler
import com.geori.application.IntroStep
import com.geori.application.StudyAction
import com.geori.application.StudyFailure
import com.geori.domain.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import com.geori.domain.AppLanguage
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
@Composable internal fun GeoriAppBody(title:String,vm:GeoriViewModel) {
 val state by vm.ui.collectAsStateWithLifecycle()
 val screens=rememberSaveableStateHolder()
 BackHandler(enabled=state.route!=Route.HOME && !(state.route==Route.LANGUAGE && state.preferences?.value?.intro!=IntroStep.COMPLETE)) { vm.back() }
 GeoriTheme {
  Scaffold(modifier=Modifier.fillMaxSize().testTag("app"),containerColor=Paper,bottomBar={if(state.catalog!=null && state.preferences?.value?.intro==IntroStep.COMPLETE && state.route in listOf(Route.HOME,Route.WORDBOOK,Route.SETTINGS,Route.LESSONS,Route.MISTAKES)) BottomTabs(state,vm)}) { padding ->
   Box(Modifier.fillMaxSize().padding(padding),contentAlignment=Alignment.TopCenter){
    if(state.loading)CircularProgressIndicator(Modifier.align(Alignment.Center))
    else if(state.error!=null)Column(Modifier.align(Alignment.Center)){Text(stringResource(if(state.error==UiFailure.SAVE)R.string.save_error else R.string.content_error));PrimaryButton(stringResource(R.string.retry_label),vm::reload)}
    else Column(Modifier.widthIn(max=480.dp).fillMaxWidth().fillMaxHeight()) {
     if(state.route in listOf(Route.HOME,Route.WORDBOOK,Route.SETTINGS,Route.LANGUAGE,Route.GUIDE))AppTitleBar(title,state,vm)
     screens.SaveableStateProvider(state.route.name){when(state.route){Route.HOME->ShellHome(state,vm);Route.WORDBOOK->WordbookScreen(state,vm);Route.SETTINGS->SettingsScreen(state,vm);Route.LANGUAGE->LanguageScreen(state,vm);Route.GUIDE->GuideScreen(state,vm);Route.STUDY->StudyEntry(state,vm);Route.PHOTO->PhotoScreen(state,vm);Route.WORD_DETAIL->WordDetailScreen(state,vm);Route.SOURCES->SourcesScreen(state,vm);Route.LESSONS->LessonsScreen(state,vm);Route.BADGES->BadgesScreen(state,vm);Route.MISTAKES->MistakesScreen(state,vm)}}
    }
   }
  }
  StudyDialogs(state,vm)
 }
}
@Composable private fun BottomTabs(state:GeoriUiState,vm:GeoriViewModel){
 val c=state.catalog!!
 NavigationBar(containerColor=Color.White){
  for((route,key) in listOf(Route.HOME to "home",Route.WORDBOOK to "wordbook",Route.SETTINGS to "settings")){
   NavigationBarItem(selected=state.route==route || (route==Route.HOME && state.route in listOf(Route.LESSONS,Route.MISTAKES)),enabled=!state.saving,onClick={vm.navigate(route)},icon={UiMark(when(route){Route.HOME->"list";Route.WORDBOOK->"book";else->"settings"},if(state.route==route)Blue else Muted)},label={Text(c.text(state.language,key))},modifier=Modifier.testTag("tab-${key}"),colors=NavigationBarItemDefaults.colors(indicatorColor=Yellow,selectedIconColor=Blue,selectedTextColor=Blue))
  }
 }
}
@Composable internal fun CategoryChips(selected:Category?,t:(String)->String,onSelect:(Category?)->Unit){
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
  for((category,key) in listOf(null to "all",Category.FOOD to "food",Category.SHOPS to "shops",Category.TRANSPORT to "transport",Category.NOTICES to "notices"))
   FilterChip(selected==category,onClick={onSelect(category)},label={Text(t(key))},modifier=Modifier.testTag("category-${category?.name ?: "ALL"}"))
 }
}
@Composable private fun StudyEntry(s:GeoriUiState,vm:GeoriViewModel){
 val c=s.catalog!!;val store=s.home?.store ?: return;val b=store.session?.business ?: return;val t={key:String->c.text(s.language,key)}
 if(b.phase==StudyPhase.DETAIL){AgainDetail(s,vm);return}
 if(b.phase==StudyPhase.RESULT){SessionResult(s,vm);return}
 val id=b.queue.first();val word=c.word(id);val copy=c.copy(id,s.language)
 val scroll=key(store.session!!.id,id){rememberScrollState()}
 Column(Modifier.testTag("screen-study").fillMaxSize()){
  StudyHeader(b.lessonId?.let{lessonId->c.lessons.firstOrNull{it.id==lessonId}?.let{c.text(s.language,it.titleKey)}} ?: t(when(b.mode){StudyMode.LEARN->"learn";StudyMode.REVIEW->"review";StudyMode.UNSEEN->"newWords";StudyMode.OLDEST->"oldestWords"}),t("close"),t("undo"),s.saving,store.undo!=null,vm::back,{vm.studyAction(StudyAction.Undo)})
  Column(Modifier.background(Blue).padding(horizontal=20.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Text(pluralStringResource(R.plurals.study_progress,b.selectedIds.size,b.latest.size,b.selectedIds.size),fontSize=12.sp,color=Color.White)
   LinearProgressIndicator(progress={b.latest.size.toFloat()/b.selectedIds.size},modifier=Modifier.fillMaxWidth(),color=Yellow,trackColor=Color.White.copy(alpha=.3f),drawStopIndicator={})
  }
  Column(Modifier.weight(1f).verticalScroll(scroll).padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   SwipeCard(store.session!!.id+id.value,b.revealed,!s.saving,t("got"),t("again"),t("swipeRevealHint"),t("zoom"),{vm.studyAction(StudyAction.Rate(it))},{vm.zoom(id)}){photoModifier->
    Column(Modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(8.dp)).border(1.dp,Ink,RoundedCornerShape(8.dp))){
     BoxWithConstraints(Modifier.fillMaxWidth()){
      WordPhoto(word,vm,photoModifier.fillMaxWidth().height(minOf(maxWidth,324.dp)),showTargetFrame=true)
      Text("⊕",Modifier.align(Alignment.BottomEnd).padding(8.dp).background(Ink.copy(alpha=.85f)).padding(8.dp).clearAndSetSemantics{},color=Color.White,fontSize=18.sp)
     }
     Column(Modifier.background(if(b.revealed)Yellow else Paper).padding(16.dp).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
      Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){
      Text(word.korean,fontSize=32.sp,fontWeight=FontWeight.ExtraBold,modifier=Modifier.testTag("word-korean"))
      Text(word.romanization,color=if(b.revealed)Ink else Muted,fontSize=16.sp)
      };if(b.revealed)AudioControls(s,vm,id,ClipKind.WORD,compact=true)}
      if(b.revealed)Text(copy.meaning,fontSize=25.sp,fontWeight=FontWeight.Bold,color=Blue,modifier=Modifier.testTag("word-meaning"))
     }
    }
   }
   if(b.revealed){
    DetailDisclosure(t("where"),"study-context",store.session!!.id+id.value){Text(copy.context,modifier=Modifier.testTag("study-context"))}
    VoiceAttribution(s)
   }
  }
  Column(Modifier.fillMaxWidth().background(Paper).padding(20.dp)){
   if(!b.revealed)Button(onClick={vm.studyAction(StudyAction.Reveal)},enabled=!s.saving,colors=ButtonDefaults.buttonColors(containerColor=Yellow,contentColor=Ink),shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth().heightIn(min=54.dp).testTag("reveal-meaning")){Text(t("reveal"),fontWeight=FontWeight.Bold)}
   else RatingButtons(s,vm,t)
  }
 }
}
@Composable private fun RatingButtons(s:GeoriUiState,vm:GeoriViewModel,t:(String)->String){
 val large=LocalDensity.current.fontScale>1.3f
 @Composable fun rate(rating:Rating,modifier:Modifier){
  val got=rating==Rating.GOT
  OutlinedButton(onClick={vm.studyAction(StudyAction.Rate(rating))},enabled=!s.saving,modifier=modifier.heightIn(min=52.dp).testTag("rate-${rating.name}"),
   border=BorderStroke(2.dp,Color(if(got)0xFF15803D else 0xFFB91C1C)),colors=ButtonDefaults.outlinedButtonColors(containerColor=Color(if(got)0xFFDCFCE7 else 0xFFFFE6E8),contentColor=Color(if(got)0xFF14532D else 0xFF991B1B))){Text((if(got)"✓ "else "↻ ")+t(if(got)"got"else "again"))}
 }
 BoxWithConstraints(Modifier.fillMaxWidth()){
  if(maxWidth<=350.dp || large)Column(verticalArrangement=Arrangement.spacedBy(10.dp)){rate(Rating.AGAIN,Modifier.fillMaxWidth());rate(Rating.GOT,Modifier.fillMaxWidth())}
  else Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){rate(Rating.AGAIN,Modifier.weight(1f));rate(Rating.GOT,Modifier.weight(1f))}
 }
}
@Composable private fun StudyDialogs(s:GeoriUiState,vm:GeoriViewModel){val c=s.catalog ?: return;val t={k:String->c.text(s.language,k)}
 if(s.pauseDialog)AlertDialog(onDismissRequest=vm::dismissStudyDialog,modifier=Modifier.testTag("pause-dialog"),title={Text(t("pause"))},text={Text(t("pauseSub")+"\n\n"+t("staminaLeave"))},confirmButton={TextButton(onClick=vm::pause,enabled=!s.saving,modifier=Modifier.testTag("pause-confirm")){Text(t("leave"))}},dismissButton={TextButton(onClick=vm::dismissStudyDialog){Text(t("keep"))}})
 s.replaceMode?.let { mode->AlertDialog(onDismissRequest=vm::dismissStudyDialog,modifier=Modifier.testTag("replace-study"),title={Text(t("newTitle"))},text={Text(t("newSub"))},confirmButton={TextButton(onClick=vm::replaceStudy,modifier=Modifier.testTag("replace-confirm")){Text(t("newSession"))}},dismissButton={TextButton(onClick=vm::dismissStudyDialog,modifier=Modifier.testTag("replace-cancel")){Text(t("cancel"))}}) }
 s.emptyMode?.let { mode->AlertDialog(onDismissRequest=vm::dismissStudyDialog,modifier=Modifier.testTag("empty-study"),title={Text(t(when(mode){StudyMode.UNSEEN->"noNewTitle";StudyMode.OLDEST->"noOldTitle";else->"noDue"}))},text={Text(t(when(mode){StudyMode.UNSEEN->"noNewBody";StudyMode.OLDEST->"noOldBody";else->"upToDate"}))},confirmButton={TextButton(onClick=vm::dismissStudyDialog,modifier=Modifier.testTag("empty-close")){Text(t("close"))}}) }
 val failure=s.studyFailure
 if(failure!=null){
  val outOfStamina=failure==StudyFailure.NO_STAMINA
  AlertDialog(
   onDismissRequest=vm::dismissStudyDialog,
   modifier=Modifier.testTag(if(outOfStamina)"stamina-empty" else "study-error"),
   title={Text(when(failure){StudyFailure.NO_CANDIDATES->t("lessonUnavailable");StudyFailure.NO_STAMINA->t("stamina");else->stringResource(R.string.save_error)})},
   text=if(outOfStamina){{Text(t("staminaEmpty"))}}else null,
   confirmButton={TextButton(onClick=vm::dismissStudyDialog,modifier=Modifier.testTag("study-error-close")){Text(t("close"))}},
  )
 }
}
@Composable private fun LanguageScreen(s:GeoriUiState,vm:GeoriViewModel){val c=s.catalog!!;val t={key:String->c.text(s.pendingLanguage,key)}
 Column(Modifier.fillMaxSize().padding(horizontal=20.dp).testTag("screen-language"),verticalArrangement=Arrangement.spacedBy(16.dp)){
  Text(t("choose"),fontSize=28.sp,fontWeight=FontWeight.Bold)
  LazyColumn(Modifier.weight(1f).testTag("language-list"),verticalArrangement=Arrangement.spacedBy(8.dp)){
   items(AppLanguage.entries,key={it.tag}){language->
    val selected=s.pendingLanguage==language
    Row(Modifier.fillMaxWidth().heightIn(min=64.dp).background(if(selected)Color(0xFFFFF7D0)else Color.White,RoundedCornerShape(6.dp)).border(if(selected)2.dp else 1.dp,if(selected)Blue else Color(0xFFDBDEDF),RoundedCornerShape(6.dp)).selectable(selected=selected,role=Role.RadioButton,onClick={vm.selectLanguage(language)}).testTag("language-${language.tag}").padding(12.dp),verticalAlignment=Alignment.CenterVertically){
     RadioButton(selected,onClick=null);Column(Modifier.padding(start=12.dp)){Text(language.nativeName,fontSize=18.sp,fontWeight=FontWeight.Bold);Text(language.englishName,color=Muted,fontSize=12.sp)}
    }
   }
  }
  PrimaryButton(t(if(s.preferences?.value?.intro==IntroStep.COMPLETE)"save" else "continue"),vm::confirmLanguage,Modifier.fillMaxWidth().testTag("language-confirm"),enabled=!s.saving)
  Spacer(Modifier.height(8.dp))
 }
}
@Composable private fun GuideScreen(s:GeoriUiState,vm:GeoriViewModel){val c=s.catalog!!;val t={key:String->c.text(s.language,key)};val word=c.words.firstOrNull{it.id.value=="30"}?:c.words.first()
 Column(Modifier.fillMaxSize().padding(horizontal=20.dp).testTag("screen-guide")){
  Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)){
   Text(t("guide"),fontSize=28.sp,fontWeight=FontWeight.Bold)
   WordPhoto(word,vm,Modifier.fillMaxWidth().height(180.dp))
   Text(word.korean+"  "+word.romanization,fontSize=24.sp,fontWeight=FontWeight.Bold)
   Text("1 · "+t("question"),fontSize=18.sp)
   Text("2 · "+t("reveal"),fontSize=18.sp)
   Text("3 · ← "+t("again")+"  ·  "+t("got")+" →",fontSize=18.sp)
   Text(t("swipeRevealHint"),color=Muted)
  }
  PrimaryButton(t("continue"),vm::finishGuide,Modifier.fillMaxWidth().testTag("guide-complete"),enabled=!s.saving)
  Spacer(Modifier.height(8.dp))
 }
}

@Composable private fun AppTitleBar(title:String,state:GeoriUiState,vm:GeoriViewModel){
 val home=state.route==Route.HOME;val large=LocalDensity.current.fontScale>1.3f
 Column(Modifier.fillMaxWidth().background(Blue).padding(horizontal=12.dp,vertical=4.dp)){
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
   Text(when(state.route){Route.WORDBOOK->state.catalog!!.text(state.language,"wordbook");Route.SETTINGS->state.catalog!!.text(state.language,"settings");else->title},Modifier.weight(1f),color=Color.White,fontWeight=FontWeight.ExtraBold,fontSize=if(home)21.sp else 24.sp)
   TextButton(onClick=vm::openLanguage,enabled=!state.saving && state.route in listOf(Route.HOME,Route.WORDBOOK,Route.SETTINGS),colors=ButtonDefaults.textButtonColors(contentColor=Color.White)){Text(state.language.tag.uppercase())}
   if(home && !large)HomeHeaderTools(state)else if(LocalAuthAvailable.current && !home && state.route in listOf(Route.WORDBOOK,Route.SETTINGS)){val openAuth=LocalOpenAuth.current;IconButton(onClick=openAuth,modifier=Modifier.androidxSemantics(state.catalog!!.text(state.language,"account"))){AccountMark(Color.White)}}
  }
  if(home && large)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){HomeHeaderTools(state)}
 }
}
