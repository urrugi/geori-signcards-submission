package com.geori.presentation
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.geori.application.LessonCompletionPolicy
import com.geori.domain.*

@Composable internal fun ShellHome(s:GeoriUiState,vm:GeoriViewModel){
 val c=s.catalog!!;val t={k:String->c.text(s.language,k)};val h=s.home
 val session=h?.store?.session?.business;val resume=session!=null && session.phase!=StudyPhase.RESULT
 val lesson=if(resume)c.lessons.firstOrNull{it.id==session?.lessonId}
    else h?.store?.let{LessonCompletionPolicy.nextIncomplete(it,c.lessons)}
 val allLessonsComplete=h!=null && !resume && lesson==null && c.lessons.isNotEmpty()
 val fallback=lesson?.wordIds?.firstOrNull()?.let{c.word(it)} ?: c.words.first()
 val currentId=session?.detailId ?: session?.queue?.firstOrNull()
 val word=if(resume && session?.lessonId==null)c.words.firstOrNull{it.id==currentId && it.active} ?: fallback else fallback
 val heroIcon=if(resume && session?.lessonId==null)"repeat" else lesson?.topic?.name?.lowercase() ?: "list"
 val badges=vm.badges()
 BoxWithConstraints(Modifier.fillMaxSize()){
 // Leave room for the lesson button, progress, review actions, and both topic rows.
 val spaceForHomeControls = 456.dp
 val heroPhotoHeight = (maxHeight - spaceForHomeControls).coerceIn(124.dp, 174.dp)
 Column(
  Modifier.fillMaxSize()
   .testTag("screen-home")
   .verticalScroll(rememberScrollState())
   .heightIn(min=maxHeight)
   .padding(start=12.dp,top=12.dp,end=12.dp,bottom=16.dp),
  verticalArrangement=Arrangement.SpaceBetween,
 ){
  Surface(shape=RoundedCornerShape(12.dp),color=Yellow,modifier=Modifier.fillMaxWidth()){
   Column{
    WordPhoto(word,vm,Modifier.fillMaxWidth().height(heroPhotoHeight),cover=true)
    Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
     Surface(shape=RoundedCornerShape(50),color=Ink){Box(Modifier.size(48.dp),contentAlignment=Alignment.Center){UiMark(heroIcon,Yellow,Modifier.size(24.dp).testTag("home-lesson-icon-$heroIcon"))}}
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){
      val label=when {
       resume -> t("resume")
       allLessonsComplete -> stringResource(R.string.all_lessons)
       else -> t("startLesson")
      }
      Text(lesson?.let{t(it.titleKey)} ?: if(resume)t("resume") else t("learn"),fontSize=19.sp,lineHeight=21.sp,fontWeight=FontWeight.ExtraBold)
      Box(Modifier.fillMaxWidth().testTag("home-primary")){
       PrimaryButton(label+" →",{
        when {
         resume -> vm.resume()
         lesson!=null -> vm.startLesson(lesson.id)
         allLessonsComplete -> {vm.lessonTopic(null);vm.openLessons()}
         else -> vm.start(StudyMode.LEARN)
        }
       },Modifier.fillMaxWidth().testTag(when {
        resume -> "resume-study"
        allLessonsComplete -> "home-all-lessons"
        else -> "home-start"
       }),enabled=h!=null && !s.saving)
      }
     }
    }
   }
  }
  Row(Modifier.fillMaxWidth().padding(vertical=6.dp).testTag("home-summary"),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f).testTag("home-studied"),horizontalAlignment=Alignment.CenterHorizontally){Text("${h?.learned ?: 0} / ${h?.total ?: c.words.size}",fontWeight=FontWeight.Bold,fontSize=18.sp);Text(t("learned"),fontSize=11.sp,color=Muted)}
   OutlinedButton(
    onClick={vm.navigate(Route.BADGES)},
    enabled=!s.saving,
    modifier=Modifier.weight(1f).heightIn(min=48.dp).testTag("open-badges"),
    shape=RoundedCornerShape(9.dp),
    border=BorderStroke(1.dp,if(s.saving) MaterialTheme.colorScheme.outlineVariant else Blue),
    colors=ButtonDefaults.outlinedButtonColors(contentColor=Blue),
    contentPadding=PaddingValues(horizontal=10.dp,vertical=4.dp),
   ){
    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
     Text("${badges.count{it.earned}} / ${badges.size}",fontWeight=FontWeight.Bold,fontSize=18.sp,modifier=Modifier.testTag("badge-earned-count"))
     Text(t("badges"),fontSize=11.sp)
    }
    UiMark("chevron",LocalContentColor.current,Modifier.size(16.dp))
   }
  }
  HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
  Text(t("review"),fontSize=12.sp,fontWeight=FontWeight.Bold)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   OutlinedButton(onClick={vm.openMistakes()},enabled=h!=null && !s.saving,shape=RoundedCornerShape(9.dp),contentPadding=PaddingValues(10.dp),modifier=Modifier.weight(1f).heightIn(min=48.dp).testTag("open-mistakes")){UiMark("list",Ink,Modifier.size(20.dp));Spacer(Modifier.width(6.dp));Text(stringResource(R.string.mistake_notebook),fontSize=12.sp,color=Ink)}
   OutlinedButton(onClick={vm.startGlobal(StudyMode.OLDEST)},enabled=h!=null && !s.saving,shape=RoundedCornerShape(9.dp),contentPadding=PaddingValues(10.dp),modifier=Modifier.weight(1f).heightIn(min=48.dp).testTag("mode-OLDEST")){UiMark("repeat",Ink,Modifier.size(20.dp));Spacer(Modifier.width(6.dp));Text(t("oldestWords"),fontSize=12.sp,color=Ink)}
  }
  HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(stringResource(R.string.explore_topics),fontSize=12.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));TextButton(onClick={vm.lessonTopic(null);vm.openLessons()},modifier=Modifier.testTag("open-lessons")){Text(stringResource(R.string.all_lessons)+" →",fontSize=12.sp)}}
  Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
   for(topics in LessonTopic.entries.toList().chunked(3))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
   topics.forEach{topic->OutlinedCard(onClick={vm.lessonTopic(topic);vm.openLessons()},enabled=!s.saving,shape=RoundedCornerShape(9.dp),modifier=Modifier.weight(1f).heightIn(min=68.dp).testTag("home-topic-${topic.name}")){
    Column(Modifier.fillMaxWidth().padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){UiMark(topic.name.lowercase(),Ink);Text(stringResource(when(topic){LessonTopic.FOOD->R.string.topic_food_short;LessonTopic.TRANSPORT->R.string.topic_transport_short;LessonTopic.SHOPPING->R.string.topic_shopping_short;LessonTopic.STAY->R.string.topic_stay_short;LessonTopic.TOURISM->R.string.topic_tourism_short;LessonTopic.SAFETY->R.string.topic_safety_short}),fontSize=11.sp)}
   }}
  }
  }
 }
}

}
@Composable internal fun HomeHeaderTools(s:GeoriUiState){
 val h=s.home;val t={k:String->s.catalog!!.text(s.language,k)};val openAuth=LocalOpenAuth.current
 val purchase=LocalStaminaPurchase.current
 val unlimited=purchase?.state?.owned==true
 var info by rememberSaveable{mutableStateOf(false)}
 val stamina=h?.let{StaminaPolicy.available(it.store.stamina,it.now.atZone(it.zone).toLocalDate())} ?: 3
 val staminaLabel=if(unlimited)stringResource(R.string.unlimited_stamina) else t("stamina")+" · $stamina / 3"
 Row(verticalAlignment=Alignment.CenterVertically){Row(Modifier.testTag("stamina-count").androidxSemantics(staminaLabel),verticalAlignment=Alignment.CenterVertically){
  if(unlimited){BoltMark(Modifier.size(14.dp,22.dp));Text("∞",color=Yellow,fontSize=20.sp)}
  else repeat(3){BoltMark(Modifier.size(14.dp,22.dp).alpha(if(it<stamina)1f else .2f))}
 }
  IconButton(onClick={info=true},modifier=Modifier.size(48.dp).testTag("stamina-info").androidxSemantics(t("stamina"))){InfoMark(Color.White)}
  if(LocalAuthAvailable.current)IconButton(onClick=openAuth,enabled=!s.saving,modifier=Modifier.size(48.dp).testTag("open-auth").androidxSemantics(t("account")+" · "+accountStatusText(s))){AccountMark(Color.White)}
 }
 if(info)AlertDialog(onDismissRequest={info=false},title={Text(t("stamina"))},text={Text(if(unlimited)stringResource(R.string.stamina_owned) else t("staminaDaily"),modifier=Modifier.testTag("stamina-rules"))},confirmButton={TextButton(onClick={info=false},modifier=Modifier.testTag("info-close")){Text(t("close"))}})
}
