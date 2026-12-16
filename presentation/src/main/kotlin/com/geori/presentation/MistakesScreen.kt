package com.geori.presentation
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.geori.domain.*
import com.geori.application.CatalogSnapshot

/** A read-only projection of the current owner's latest ratings, independent of book filters and due dates. */
internal fun mistakeIds(catalog:CatalogSnapshot,progress:Map<WordId,WordProgress>):List<WordId> =
 catalog.words.filter{it.active && progress[it.id]?.rating==Rating.AGAIN}.sortedWith(compareByDescending<WordDefinition>{progress.getValue(it.id).lastLearnedAt}.thenBy{it.id.value}).map{it.id}

@Composable internal fun MistakesScreen(s:GeoriUiState,vm:GeoriViewModel){
 val c=s.catalog!!;val t={k:String->c.text(s.language,k)};val ids=mistakeIds(c,s.home?.store?.progress.orEmpty())
 Column(Modifier.fillMaxSize().testTag("screen-mistakes")){
  StreetBar(stringResource(R.string.mistake_notebook),t("back"),vm::back,busy=s.saving)
  LazyColumn(Modifier.weight(1f).padding(horizontal=12.dp).testTag("mistake-list"),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=16.dp)){
   item{Surface(color=Yellow.copy(alpha=.3f),shape=RoundedCornerShape(12.dp)){Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){UiMark("repeat",Blue);Column{Text(stringResource(R.string.mistakes_heading,ids.size),fontWeight=FontWeight.Bold);Text(stringResource(R.string.mistakes_hint),fontSize=12.sp,color=Muted)}}}}
   if(s.home==null)item{CircularProgressIndicator()}else if(ids.isEmpty())item{Column(Modifier.fillMaxWidth().padding(vertical=64.dp).testTag("mistakes-empty"),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(16.dp)){UiMark("check",Blue,Modifier.size(48.dp));Text(stringResource(R.string.mistakes_empty),fontSize=24.sp,fontWeight=FontWeight.Bold);Text(stringResource(R.string.mistakes_empty_hint),color=Muted);PrimaryButton(t("lessons"),{vm.lessonTopic(null);vm.openLessons()})}}
   items(ids,key={it.value}){id->val w=c.word(id)
    OutlinedCard(onClick={vm.openWord(id)},enabled=!s.saving,shape=RoundedCornerShape(12.dp),colors=CardDefaults.outlinedCardColors(containerColor=androidx.compose.ui.graphics.Color.White),modifier=Modifier.fillMaxWidth().testTag("mistake-${id.value}")){
     Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
      WordPhoto(w,vm,Modifier.width(83.dp).height(110.dp),thumbnail=true,cover=true)
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){Text(w.korean,fontSize=27.sp,fontWeight=FontWeight.ExtraBold);Text(w.romanization,fontSize=12.sp,color=Muted);Text(c.copy(id,s.language).meaning,fontSize=14.sp);Text(t("last")+": "+vm.lastDate(id),fontSize=11.sp,color=Muted)}
      UiMark("chevron",Blue,Modifier.size(16.dp))
     }
    }
   }
  }
 }
}
