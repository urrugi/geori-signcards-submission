package com.geori.presentation
import androidx.lifecycle.*
import com.geori.application.*
import com.geori.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
enum class UiFailure { CONTENT, SAVE }
enum class Route { HOME, WORDBOOK, SETTINGS, LANGUAGE, GUIDE, STUDY, PHOTO, WORD_DETAIL, SOURCES, LESSONS, BADGES, MISTAKES }
data class BookFilter(val query:String="",val category:Category?=null,val status:WordStatus=WordStatus.ALL)
data class GeoriUiState(val loading:Boolean=true,val catalog:CatalogSnapshot?=null,val route:Route=Route.HOME,val language:AppLanguage=AppLanguage.EN,val pendingLanguage:AppLanguage=AppLanguage.EN,val preferences:EffectivePreferences?=null,val error:UiFailure?=null,val saving:Boolean=false,
 val home:HomeSnapshot?=null,val category:Category?=null,val replaceMode:StudyMode?=null,val emptyMode:StudyMode?=null,val studyFailure:StudyFailure?=null,val pauseDialog:Boolean=false,
 val newBadgeIds:Set<String> = emptySet(),val replaceLessonId:String?=null,val lessonTopic:LessonTopic?=null,val bookFilter:BookFilter=BookFilter(),val book:List<WordbookEntry>?=null,val bookLanguage:AppLanguage?=null,val bookOwner:OwnerToken?=null,val bookVersion:Long?=null,val resetDialog:Boolean=false)
class GeoriViewModel(private val queries:CatalogQueries,private val preferences:PreferencesCommands,private val saved:SavedStateHandle,
 private val studies:StudyCommands,private val studyQueries:StudyQueries,private val ids:IdGeneratorPort,private val wordbookQueries:WordbookQueries,private val playback:PlaybackCommands,private val reconciliation:CatalogReconciliation?=null):ViewModel() {
 val audio=playback.state
 fun play(id:WordId,kind:ClipKind){viewModelScope.launch{playback.setSound(state.value.preferences?.value?.sound ?: true);playback.play(id,kind)}}
 fun stopAudio(){val request=audio.value.request;viewModelScope.launch{playback.stop(request)}}
 private val state=MutableStateFlow(GeoriUiState());val ui:StateFlow<GeoriUiState> = state.asStateFlow()
 private var loadingJob:Job?=null
 private var homeJob:Job?=null
 private var bookJob:Job?=null
 private val category=MutableStateFlow(saved.get<String>("category")?.let { runCatching{Category.valueOf(it)}.getOrNull() })
 private val bookFilters=MutableStateFlow(BookFilter(saved["bookQuery"] ?: "",saved.get<String>("bookCategory")?.let { runCatching{Category.valueOf(it)}.getOrNull() },saved.get<String>("bookStatus")?.let { runCatching{WordStatus.valueOf(it)}.getOrNull() } ?: WordStatus.ALL))
 init {
  state.update{it.copy(category=category.value,bookFilter=bookFilters.value,lessonTopic=saved.get<String>("lessonTopic")?.let{v->runCatching{LessonTopic.valueOf(v)}.getOrNull()})}
  reload()
 }
 private fun observeBook(){
  bookJob?.cancel();bookJob=viewModelScope.launch {
   @OptIn(ExperimentalCoroutinesApi::class)
   try { combine(bookFilters,state.map{it.language}.distinctUntilChanged()){filter,language->filter to language}
    .flatMapLatest { (filter,language)->wordbookQueries.observe(language,filter.query,filter.category,filter.status) }
    .combine(state.map{it.home?.store?.let{store->store.owner to store.version}}.distinctUntilChanged()){snapshot,_->snapshot}
    .collect { snapshot->state.update{current->
     val store=current.home?.store
     if(store!=null && snapshot.owner==store.owner && snapshot.version==store.version && snapshot.language==current.language)
      current.copy(book=snapshot.entries,bookLanguage=snapshot.language,bookOwner=snapshot.owner,bookVersion=snapshot.version)
     else current
    } }
   }catch(e:CancellationException){throw e}catch(_:Exception){state.update{it.copy(error=UiFailure.CONTENT)}}
  }
 }
 fun bookFilter(filter:BookFilter){if(filter==bookFilters.value)return;saved["bookQuery"]=filter.query;saved["bookCategory"]=filter.category?.name;saved["bookStatus"]=filter.status.name;saveBookScroll(0,0);state.update{it.copy(bookFilter=filter,book=null)};bookFilters.value=filter}
 fun saveBookScroll(index:Int,offset:Int){saved["bookIndex"]=index;saved["bookOffset"]=offset}
 fun bookIndex():Int=saved["bookIndex"] ?: 0
 fun bookOffset():Int=saved["bookOffset"] ?: 0
 private fun observeHome(){
  homeJob?.cancel();homeJob=viewModelScope.launch {
   @OptIn(ExperimentalCoroutinesApi::class)
   try { category.flatMapLatest { studyQueries.observeHome(it) }.collect { home ->
    val old=state.value;val incoming=home.store
    state.update { current ->
    val previous=current.home?.store
    if(previous!=null && (incoming.owner.generation<previous.owner.generation ||
      (incoming.owner.generation==previous.owner.generation && (incoming.owner!=previous.owner || incoming.version<previous.version))))current
    else current.copy(home=home,newBadgeIds=if(previous?.owner!=incoming.owner || previous?.session?.id!=incoming.session?.id)emptySet()else current.newBadgeIds,
     book=if(current.bookOwner==incoming.owner && current.bookVersion==incoming.version)current.book else null,
     route=if(current.route==Route.STUDY && incoming.session==null)Route.HOME else current.route,
     pauseDialog=if(incoming.session==null)false else current.pauseDialog)
   }
   val updated=state.value
   if(updated.home?.store==incoming && ((old.home!=null && old.home.store.owner!=incoming.owner) || updated.route!=old.route)){
    stopAudio();saved["route"]=updated.route.name
   }
   } }
   catch(e:CancellationException){throw e}catch(_:Exception){state.update{it.copy(error=UiFailure.CONTENT)}}
  }
 }
 fun badges():List<BadgeProgress>{val s=state.value;val c=s.catalog ?: return emptyList();return BadgePolicy.evaluate(c.words,c.lessons,s.home?.store?.progress?.keys.orEmpty())}
 fun openMistakes(){if(state.value.saving)return;val origin=state.value.route;saved["mistakesOrigin"]=if(origin==Route.SETTINGS)Route.SETTINGS.name else Route.HOME.name;navigate(Route.MISTAKES)}
 fun openLessons(){if(state.value.saving)return;saved["lessonOrigin"]=Route.HOME.name;navigate(Route.LESSONS)}
 fun openBadgeTopic(topic:LessonTopic){if(state.value.saving)return;lessonTopic(topic);saved["lessonOrigin"]=Route.BADGES.name;navigateTo(Route.LESSONS)}
 fun category(value:Category?){saved["category"]=value?.name;category.value=value;state.update{it.copy(category=value)}}
 fun dismissStudyDialog(){state.update{it.copy(replaceMode=null,replaceLessonId=null,emptyMode=null,studyFailure=null,pauseDialog=false)}}
 fun recordFirstLessonResult(sessionId:String){
  viewModelScope.launch {
   try{preferences.recordFirstLessonResult(sessionId)}
   catch(cancelled:kotlinx.coroutines.CancellationException){throw cancelled}
   catch(_:Exception){/* The result remains usable if the optional offer cannot be saved. */}
  }
 }
 fun pause(){state.update{it.copy(pauseDialog=false)};studyAction(StudyAction.Pause)}
 fun nextLesson():LessonDefinition? {val s=state.value;val current=s.home?.store?.session?.business?.lessonId ?: return null;val all=s.catalog?.lessons ?: return null;val topic=all.find{it.id==current}?.topic ?: return null;val lessons=all.filter{it.topic==topic}.sortedBy{it.order};val i=lessons.indexOfFirst{it.id==current};return lessons.getOrNull(i+1)}
 fun continueLearning(){state.value.home?.store?.session?.business?.let { val lesson=it.lessonId;if(lesson!=null)startLesson(nextLesson()?.id ?: lesson,true)else studyAction(StudyAction.Start(it.mode,it.category,true)) }}
 fun lessonTopic(value:LessonTopic?){if(state.value.saving)return;saved["lessonTopic"]=value?.name;state.update{it.copy(lessonTopic=value)}}
 fun startLesson(id:String,replace:Boolean=false){val current=state.value.home?.store?.session?.business;if(current?.lessonId==id && current.phase!=StudyPhase.RESULT){resume();return};studyAction(StudyAction.Start(StudyMode.LEARN,replace=replace,lessonId=id))}
 fun replaceStudy(){val s=state.value;val mode=s.replaceMode ?: return;val lesson=s.replaceLessonId;if(lesson!=null)startLesson(lesson,true)else start(mode,true)}
 fun lastDate(id:WordId):String {val s=state.value;val h=s.home ?: return "";return LastStudyText.format(h.store.progress[id],h.now,h.zone,s.language,s.catalog!!.ui.getValue(s.language))}
 fun start(mode:StudyMode,replace:Boolean=false){studyAction(StudyAction.Start(mode,state.value.category,replace))}
 fun startGlobal(mode:StudyMode){if(state.value.saving)return;category(null);start(mode)}
 fun resume(){studyAction(StudyAction.Resume)}
 fun zoom(id:WordId){if(state.value.saving)return;saved["photoWord"]=id.value;saved["photoOrigin"]=state.value.route.name;navigate(Route.PHOTO)}
 fun photoWord():WordId?=saved.get<String>("photoWord")?.let(::WordId)
 fun openWord(id:WordId){if(state.value.saving)return;saved["detailWord"]=id.value;saved["detailOrigin"]=state.value.route.name;navigate(Route.WORD_DETAIL)}
 fun detailWord():WordId?=saved.get<String>("detailWord")?.let(::WordId)
 fun backFromDetail(){navigate(saved.get<String>("detailOrigin")?.let{runCatching{Route.valueOf(it)}.getOrNull()}?:Route.WORDBOOK)}
 fun setSound(enabled:Boolean){action{preferences.setSound(enabled)}}
 fun askReset(){state.update{it.copy(resetDialog=true)}}
 fun cancelReset(){state.update{it.copy(resetDialog=false)}}
 fun resetProgress(){cancelReset();studyAction(StudyAction.Reset)}
 fun studyAction(command:StudyAction){
  val snapshot=state.value.home?.store ?: return
  val b=snapshot.session?.business
  val input=StudyInput(ids.next(),snapshot.owner,snapshot.version,snapshot.session?.id,b?.let { it.detailId ?: it.queue.firstOrNull() })
  action {
   val result=studies.execute(input,command)
   val accepted=result.state
   val latest=state.value.home?.store
   val obsolete=accepted!=null && latest!=null && (latest.owner.generation>accepted.owner.generation ||
    (latest.owner.generation==accepted.owner.generation && (latest.owner!=accepted.owner || latest.version>accepted.version)))
   if(accepted!=null && !obsolete){state.update{it.copy(home=it.home?.copy(store=accepted),newBadgeIds=when{result.newBadgeIds.isNotEmpty()->result.newBadgeIds;command==StudyAction.Undo || command==StudyAction.Reset || command is StudyAction.Start->emptySet();else->it.newBadgeIds},replaceMode=null,replaceLessonId=null,emptyMode=null,studyFailure=null,book=if(it.bookOwner==accepted.owner && it.bookVersion==accepted.version)it.book else null)};if(command==StudyAction.Reset)observeBook();navigateTo(if(command in listOf(StudyAction.Pause,StudyAction.Reset))Route.HOME else Route.STUDY)}
   else if(accepted==null)state.update{it.copy(replaceMode=if(result.failure==StudyFailure.REPLACE_REQUIRED)(command as? StudyAction.Start)?.mode else null,
    replaceLessonId=if(result.failure==StudyFailure.REPLACE_REQUIRED)(command as? StudyAction.Start)?.lessonId else null,
    emptyMode=if(result.failure==StudyFailure.NO_CANDIDATES && (command as? StudyAction.Start)?.lessonId==null)(command as? StudyAction.Start)?.mode else null,
    studyFailure=if(result.failure==StudyFailure.REPLACE_REQUIRED || (result.failure==StudyFailure.NO_CANDIDATES && (command as? StudyAction.Start)?.lessonId==null)) null else result.failure)}
  }
 }
 fun reload() { loadingJob?.cancel();homeJob?.cancel();bookJob?.cancel();loadingJob=viewModelScope.launch {
  state.update{it.copy(loading=true,error=null,newBadgeIds=emptySet())}
  try {
   val catalog=queries.load();val reconciled=reconciliation?.reconcile();if(reconciled?.failure!=null)error("Catalog reconciliation unavailable");val pref=preferences.initialize()
   val restored=saved.get<String>("route")?.let { runCatching{Route.valueOf(it)}.getOrNull() }?:Route.HOME
   val safeRestored=when{
    restored==Route.STUDY && reconciliation!=null && reconciled?.state?.session==null->Route.HOME
    restored in setOf(Route.PHOTO,Route.WORD_DETAIL) && catalog.words.none{it.active && it.id.value==saved.get<String>(if(restored==Route.PHOTO)"photoWord" else "detailWord")}->Route.WORDBOOK
    else->restored
   }
   val route=when(pref.value.intro){IntroStep.LANGUAGE->Route.LANGUAGE;IntroStep.GUIDE->Route.GUIDE;IntroStep.COMPLETE->safeRestored}
   state.update{it.copy(loading=false,catalog=catalog,route=route,language=pref.language,pendingLanguage=pref.language,preferences=pref)}
   observeHome()
   observeBook()
   preferences.changes.collect { p->state.update{it.copy(language=p.language,preferences=p)};playback.setSound(p.value.sound) }
  } catch(e:CancellationException){throw e}catch(_:Exception){state.update{it.copy(loading=false,error=UiFailure.CONTENT)}}
 } }
 fun navigate(route:Route){if(state.value.saving)return;navigateTo(route)}
 private fun navigateTo(route:Route){
  val catalog=state.value.catalog
  val target=when{
   route in setOf(Route.PHOTO,Route.WORD_DETAIL) && catalog!=null && catalog.words.none{it.active && it.id.value==saved.get<String>(if(route==Route.PHOTO)"photoWord" else "detailWord")}->Route.WORDBOOK
   route==Route.STUDY && state.value.home!=null && state.value.home?.store?.session==null->Route.HOME
   else->route
  }
  stopAudio();saved["route"]=target.name;state.update{it.copy(route=target)}
 }
 fun openLanguage(){if(state.value.saving)return;saved["languageOrigin"]=state.value.route.name;state.update{it.copy(pendingLanguage=it.language)};navigate(Route.LANGUAGE)}
 fun selectLanguage(language:AppLanguage){state.update{it.copy(pendingLanguage=language)}}
 private fun action(block:suspend ()->Unit){if(state.value.saving)return;state.update{it.copy(saving=true)};viewModelScope.launch{try{block()}catch(e:CancellationException){throw e}catch(_:Exception){state.update{it.copy(error=UiFailure.SAVE)}}finally{state.update{it.copy(saving=false)}}}}
 fun confirmLanguage(){val s=state.value;val onboarding=s.preferences?.value?.intro!=IntroStep.COMPLETE
  val target=if(onboarding)Route.GUIDE else saved.get<String>("languageOrigin")?.let{runCatching{Route.valueOf(it)}.getOrNull()}?:Route.SETTINGS
  action { saved["route"]=target.name;preferences.chooseLanguage(s.pendingLanguage,onboarding);navigateTo(target) }
 }
 fun showGuide(){if(state.value.saving)return;saved["guideReplay"]=true;navigate(Route.GUIDE)}
 fun finishGuide(){action{preferences.finishGuide();navigateTo(if(saved.get<Boolean>("guideReplay")==true)Route.SETTINGS else Route.HOME);saved["guideReplay"]=false}}
 fun back(){val s=state.value;if(s.saving)return;when(s.route){Route.HOME->Unit;Route.MISTAKES->navigate(if(saved.get<String>("mistakesOrigin")==Route.SETTINGS.name)Route.SETTINGS else Route.HOME);Route.LESSONS->navigate(if(saved.get<String>("lessonOrigin")==Route.BADGES.name)Route.BADGES else Route.HOME);Route.SOURCES->navigate(Route.SETTINGS);Route.WORD_DETAIL->backFromDetail();Route.STUDY->if(s.home?.store?.session?.business?.phase==StudyPhase.RESULT)navigate(Route.HOME)else state.update{it.copy(pauseDialog=true)};Route.PHOTO->navigate(saved.get<String>("photoOrigin")?.let{runCatching{Route.valueOf(it)}.getOrNull()}?:Route.HOME);Route.GUIDE->if(saved.get<Boolean>("guideReplay")==true)navigate(Route.SETTINGS)else action{preferences.restartIntro();navigateTo(Route.LANGUAGE)};Route.LANGUAGE->if(s.preferences?.value?.intro==IntroStep.COMPLETE)navigate(saved.get<String>("languageOrigin")?.let{runCatching{Route.valueOf(it)}.getOrNull()}?:Route.SETTINGS);else->navigate(Route.HOME)}}
 suspend fun image(id:WordId,thumbnail:Boolean)=queries.image(id,thumbnail)
}
