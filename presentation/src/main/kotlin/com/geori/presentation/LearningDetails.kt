package com.geori.presentation
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.geori.application.*
import com.geori.domain.*

@Composable internal fun LearningDetails(s:GeoriUiState,vm:GeoriViewModel,id:WordId) {
 val catalog=s.catalog!!;val word=catalog.word(id);val copy=catalog.copy(id,s.language);val t={key:String->catalog.text(s.language,key)}
 WordPhoto(word,vm,Modifier.fillMaxWidth().height(210.dp).clickable { vm.zoom(id) })
 Surface(color=Yellow,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()){
  Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Row(Modifier.fillMaxWidth(),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Column(Modifier.weight(1f)){
   Text(word.korean,fontSize=32.sp,fontWeight=FontWeight.ExtraBold)
   Text(word.romanization,color=Ink,fontSize=18.sp)
   };AudioControls(s,vm,id,ClipKind.WORD,compact=true)}
   Text(copy.meaning,fontSize=25.sp,fontWeight=FontWeight.Bold,color=Blue)
  }
 }
 Surface(color=androidx.compose.ui.graphics.Color.White,shape=RoundedCornerShape(12.dp)){
  Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Text(t("phrase"),fontWeight=FontWeight.Bold,fontSize=18.sp)
   Text(word.example,fontSize=23.sp,fontWeight=FontWeight.Bold,modifier=Modifier.testTag("detail-example"))
   Text(word.exampleRomanization,color=Muted,modifier=Modifier.testTag("detail-example-reading"))
   Text(copy.exampleMeaning,modifier=Modifier.testTag("detail-example-meaning"))
   AudioControls(s,vm,id,ClipKind.EXAMPLE)
  }
 }
 val disclosureKey=id.value+s.language.tag
 DetailDisclosure(t("where"),"detail-context",disclosureKey){Text(copy.context,modifier=Modifier.testTag("detail-context"))}
 DetailDisclosure(t("tip"),"detail-tip",disclosureKey){Text(copy.readingTip,modifier=Modifier.testTag("detail-tip"))}
 VoiceAttribution(s)
 Spacer(Modifier.height(8.dp))
}
@Composable internal fun AgainDetail(s:GeoriUiState,vm:GeoriViewModel) {
 val store=s.home!!.store;val business=store.session!!.business;val id=business.detailId!!
 val t={key:String->s.catalog!!.text(s.language,key)}
 Column(Modifier.fillMaxSize().testTag("screen-study")) {
  StudyHeader(t("again"),t("close"),t("undo"),s.saving,store.undo!=null,vm::back,{vm.studyAction(StudyAction.Undo)})
  val scroll=key(store.session!!.id,id){rememberScrollState()}
  Column(Modifier.weight(1f).verticalScroll(scroll).padding(12.dp).testTag("screen-again"),verticalArrangement=Arrangement.spacedBy(12.dp)) {
   LearningDetails(s,vm,id)
   DetailDisclosure(t("guide"),"review-rule",store.session!!.id+id.value){Text(t(if((business.appearances[id] ?: 0)>=3)"nextSession" else "more"))}
  }
  Column(Modifier.fillMaxWidth().background(Paper).padding(16.dp)) {
   PrimaryButton(t("continue"),{vm.studyAction(StudyAction.Continue)},Modifier.fillMaxWidth().testTag("detail-continue"),enabled=!s.saving)
  }
 }
}
