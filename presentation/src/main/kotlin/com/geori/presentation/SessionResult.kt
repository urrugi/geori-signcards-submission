package com.geori.presentation
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.geori.application.StudyAction
import com.geori.domain.*

@Composable internal fun SessionResult(s:GeoriUiState,vm:GeoriViewModel) {
    val c=s.catalog!!;val home=s.home!!;val store=home.store;val session=store.session!!;val b=session.business;val totals=ResultPolicy.totals(b.latest,b.appearances)
    val t={key:String->c.text(s.language,key)}
    val purchase=LocalStaminaPurchase.current
    val firstLessonResult=s.preferences?.value?.firstLessonResult
    val lastFreeLesson=session.spentLastFreeStamina && purchase?.state?.owned!=true &&
        StaminaPolicy.available(store.stamina,home.now.atZone(home.zone).toLocalDate())==0
    val firstLessonOffer=purchase?.state?.owned==false && b.lessonId!=null && firstLessonResult==session.id
    if(purchase!=null && b.lessonId!=null && firstLessonResult==null){
        LaunchedEffect(session.id){vm.recordFirstLessonResult(session.id)}
    }
    Column(Modifier.fillMaxSize()){
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp).testTag("screen-result"),verticalArrangement=Arrangement.spacedBy(20.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            TextButton(onClick=vm::back,enabled=!s.saving,modifier=Modifier.testTag("study-close")){Text(t("close"))}
            TextButton(onClick={vm.studyAction(StudyAction.Undo)},enabled=store.undo!=null && !s.saving,modifier=Modifier.testTag("study-undo")){Text(t("undo"))}
        }
        BadgeCelebration(s,vm)
        Text(t("complete"),fontSize=30.sp,fontWeight=FontWeight.ExtraBold)
        Text(t("practiced"),fontSize=20.sp)
        Text("${b.latest.size}",fontSize=48.sp,fontWeight=FontWeight.Bold,modifier=Modifier.testTag("result-unique"))
        if(firstLessonOffer || lastFreeLesson){
            OutlinedCard(Modifier.fillMaxWidth().testTag("stamina-travel-pitch")){
                Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    if(lastFreeLesson){
                        Text(stringResource(R.string.stamina_finished_title),fontWeight=FontWeight.Bold,modifier=Modifier.testTag("stamina-finished-title"))
                        Text(stringResource(R.string.stamina_finished_body))
                    }
                    if(purchase!=null){
                        Text(stringResource(R.string.stamina_travel_pitch))
                        TextButton(onClick={vm.navigate(Route.SETTINGS)},modifier=Modifier.testTag("stamina-unlimited-details")){
                            Text(stringResource(R.string.stamina_view_unlimited)+" →")
                        }
                    }
                }
            }
        }
        for((key,count,tag) in listOf(Triple("got",totals.got,"got"),Triple("again",totals.again,"again"),Triple("extra",totals.extra,"extra"))) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {Text(t(key),Modifier.weight(1f).padding(end=12.dp));Text("$count",fontWeight=FontWeight.Bold,modifier=Modifier.testTag("result-$tag"))}
        }
        for(id in b.selectedIds) {val word=c.word(id)
            Column(Modifier.fillMaxWidth().clickable{vm.openWord(id)}.padding(vertical=8.dp)) {
                Text(word.korean+"  "+word.romanization,fontSize=22.sp,fontWeight=FontWeight.Bold)
                Text(t("last")+": "+vm.lastDate(id),fontSize=12.sp,color=Muted)
                Text(c.copy(id,s.language).meaning)
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        if(lastFreeLesson){
            PrimaryButton(t("homeBack"),vm::back,Modifier.fillMaxWidth().testTag("result-home"),enabled=!s.saving)
        }else{
            PrimaryButton(t(if(b.lessonId==null)"continueLearn" else if(vm.nextLesson()!=null)"nextLesson" else "repeatLesson"),vm::continueLearning,Modifier.fillMaxWidth().testTag("result-continue"),enabled=!s.saving)
            OutlinedButton(onClick=vm::back,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(t("homeBack"))}
        }
    }
    }
}
