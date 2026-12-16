package com.geori.presentation
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.geori.domain.*
@Composable internal fun LessonsScreen(s:GeoriUiState,vm:GeoriViewModel){
 val catalog=s.catalog!!;val t={key:String->catalog.text(s.language,key)}
 val progress=s.home?.store?.progress.orEmpty();val current=s.home?.store?.session?.business
 var info by rememberSaveable{mutableStateOf(false)}
 var preview by rememberSaveable{mutableStateOf<String?>(null)}
 Column(Modifier.fillMaxSize().testTag("screen-lessons"),verticalArrangement=Arrangement.spacedBy(12.dp)){
  StreetBar(t("lessons"),t("back"),vm::back,t("lessons")+" · "+t("guide"),{info=true},busy=s.saving)
  Row(Modifier.fillMaxWidth().padding(horizontal=12.dp).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   FilterChip(s.lessonTopic==null,onClick={vm.lessonTopic(null)},label={Text(t("allTopics"))},modifier=Modifier.testTag("lesson-topic-all"))
   for(topic in LessonTopic.entries)FilterChip(s.lessonTopic==topic,onClick={vm.lessonTopic(topic)},label={Text(t("topic."+topic.name.lowercase()))},modifier=Modifier.testTag("lesson-topic-${topic.name}"))
  }
  LazyColumn(Modifier.weight(1f).padding(horizontal=12.dp).testTag("lesson-list"),verticalArrangement=Arrangement.spacedBy(12.dp)){
   items(catalog.lessons.filter{s.lessonTopic==null || it.topic==s.lessonTopic}.sortedBy{it.order},key={it.id}){lesson->
    val learned=lesson.wordIds.count{it in progress};val resume=current?.lessonId==lesson.id && current.phase!=StudyPhase.RESULT
    OutlinedCard(Modifier.fillMaxWidth().testTag("lesson-${lesson.id}"),shape=RoundedCornerShape(14.dp)){
     Row(Modifier.padding(10.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){
      WordPhoto(catalog.word(lesson.wordIds.first()),vm,Modifier.width(108.dp).height(190.dp),thumbnail=true,cover=true)
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
       Text(t("topic."+lesson.topic.name.lowercase()),fontSize=11.sp,color=Blue)
       Text(t(lesson.titleKey),fontSize=18.sp,fontWeight=FontWeight.Bold,lineHeight=21.sp)
       Text(lesson.wordIds.take(3).joinToString(" · "){catalog.word(it).korean},fontSize=12.sp,color=Muted)
       Text("$learned / ${lesson.wordIds.size} · "+t("studiedWords"),fontSize=11.sp,modifier=Modifier.testTag("lesson-progress-${lesson.id}"))
       TextButton(onClick={preview=lesson.id},modifier=Modifier.testTag("lesson-words-${lesson.id}"),contentPadding=PaddingValues(0.dp)){Text(androidx.compose.ui.res.stringResource(R.string.view_words)+" ›",fontSize=12.sp)}
       PrimaryButton(t(if(resume)"resume" else if(learned==lesson.wordIds.size)"repeatLesson" else "startLesson"),{vm.startLesson(lesson.id)},Modifier.fillMaxWidth().testTag("lesson-start-${lesson.id}"),enabled=s.home!=null && !s.saving)
      }
     }
    }
   }
   item{Spacer(Modifier.height(16.dp))}
  }
 }
 preview?.let{id->catalog.lessons.find{it.id==id}?.let{lesson->
  AlertDialog(onDismissRequest={preview=null},modifier=Modifier.testTag("lesson-word-dialog"),title={Text(t(lesson.titleKey))},text={
   LazyColumn(Modifier.heightIn(max=350.dp).testTag("lesson-preview-list"),verticalArrangement=Arrangement.spacedBy(12.dp)){
    items(lesson.wordIds,key={it.value}){wordId->Column(Modifier.fillMaxWidth().testTag("lesson-word-${wordId.value}")){Text(catalog.word(wordId).korean,fontWeight=FontWeight.Bold,fontSize=20.sp);Text(catalog.copy(wordId,s.language).meaning,fontSize=13.sp,color=Muted)}}
   }
  },confirmButton={TextButton(onClick={preview=null},modifier=Modifier.testTag("lesson-preview-close")){Text(t("close"))}})
 }}
 if(info)AlertDialog(onDismissRequest={info=false},title={Text(t("lessons"))},text={Text(t("lessonSharedProgress"))},confirmButton={TextButton(onClick={info=false}){Text(t("close"))}})
}
