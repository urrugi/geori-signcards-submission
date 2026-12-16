package com.geori.presentation
import androidx.compose.animation.*
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.geori.domain.*

@Composable private fun BadgeEmblem(badge:BadgeProgress,size:Dp=72.dp){
 val accent=if(badge.topic==null)Yellow else when(badge.topic){LessonTopic.FOOD->Color(0xFFFFB38A);LessonTopic.TRANSPORT->Color(0xFF9AC8FF);LessonTopic.SHOPPING->Color(0xFFFFBBE0);LessonTopic.STAY->Color(0xFFB4DCC5);LessonTopic.TOURISM->Color(0xFFD4BDFF);else->Color(0xFFFFD178)}
 Box(Modifier.size(size).alpha(if(badge.earned)1f else .36f).clearAndSetSemantics{},contentAlignment=Alignment.Center){
  Canvas(Modifier.fillMaxSize()){
   val p=Path().apply{moveTo(this@Canvas.size.width*.5f,2.dp.toPx());lineTo(this@Canvas.size.width-2.dp.toPx(),this@Canvas.size.height*.18f);lineTo(this@Canvas.size.width*.88f,this@Canvas.size.height*.78f);lineTo(this@Canvas.size.width*.5f,this@Canvas.size.height-2.dp.toPx());lineTo(this@Canvas.size.width*.12f,this@Canvas.size.height*.78f);lineTo(2.dp.toPx(),this@Canvas.size.height*.18f);close()}
   drawPath(p,accent);drawPath(p,Ink,style=Stroke(2.dp.toPx()))
  }
  val sign=when(badge.topic){LessonTopic.FOOD->"음식";LessonTopic.TRANSPORT->"교통";LessonTopic.SHOPPING->"쇼핑";LessonTopic.STAY->"숙소";LessonTopic.TOURISM->"관광";LessonTopic.SAFETY->"안전";null->if(badge.id=="words-all")"완주" else badge.target.toString()}
  Text(sign,fontWeight=FontWeight.ExtraBold,fontSize=if(size<60.dp)12.sp else 19.sp,color=Ink)
 }
}
@Composable private fun BadgeMeter(badge:BadgeProgress,t:(String)->String){
 if(badge.target==0)Text(t("badgeNoWords"),color=Muted)else {
  Text("${minOf(badge.learned,badge.target)} / ${badge.target} · "+t("studiedWords"),fontSize=13.sp,modifier=Modifier.testTag("badge-progress-${badge.id}"))
  LinearProgressIndicator(progress={(badge.learned.toFloat()/badge.target).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=Blue)
 }
}
@Composable internal fun BadgeGoalCard(s:GeoriUiState,vm:GeoriViewModel){
 val c=s.catalog!!;val t={key:String->c.text(s.language,key)};val badges=vm.badges();val next=badges.firstOrNull{it.topic==null && !it.earned};val earned=badges.count{it.earned}
 OutlinedCard(onClick={vm.navigate(Route.BADGES)},enabled=!s.saving,modifier=Modifier.fillMaxWidth().testTag("open-badges")){
  Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
   Text(t("badges")+" · $earned / ${badges.size} ↗",fontWeight=FontWeight.Bold,modifier=Modifier.testTag("badge-earned-count"))
   if(next!=null)Text(t(next.titleKey)+" · ${minOf(next.learned,next.target)} / ${next.target}",fontSize=12.sp,color=Muted,modifier=Modifier.testTag("badge-progress-${next.id}"))else Text(t("badgeAll"),fontSize=12.sp)
  }
 }
}
@Composable internal fun BadgesScreen(s:GeoriUiState,vm:GeoriViewModel){
 val c=s.catalog!!;val t={key:String->c.text(s.language,key)};val badges=vm.badges()
 Column(Modifier.fillMaxSize().padding(horizontal=20.dp).testTag("screen-badges"),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
   TextButton(onClick=vm::back,enabled=!s.saving,modifier=Modifier.testTag("badges-back")){Text(t("back"))}
   TextButton(onClick=vm::openLanguage,enabled=!s.saving){Text(s.language.tag.uppercase())}
  }
  LazyColumn(Modifier.weight(1f).testTag("badge-list"),verticalArrangement=Arrangement.spacedBy(12.dp)){
   item(key="title"){Text(t("badges"),fontSize=28.sp,fontWeight=FontWeight.ExtraBold)}
   item(key="hint"){Text(t("badgeCollectionHint"),fontSize=13.sp,color=Muted)}
   if(s.home==null)item(key="loading"){CircularProgressIndicator()}else {
   for(topicSection in listOf(false,true)){
    item{Text(t(if(topicSection)"badgeTopicSection"else "badgeCountSection"),fontWeight=FontWeight.Bold,fontSize=20.sp)}
    items(badges.filter{(it.topic!=null)==topicSection},key={it.id}){badge->
     OutlinedCard(Modifier.fillMaxWidth().testTag("badge-${badge.id}")){
      Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
       Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
        BadgeEmblem(badge)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
         Text(t(badge.titleKey),fontSize=20.sp,fontWeight=FontWeight.Bold)
         Text(t(if(badge.earned)"badgeEarned"else "badgeLocked"),color=if(badge.earned)Blue else Muted,modifier=Modifier.testTag("badge-status-${badge.id}"))
        }
       }
       Text(t(if(badge.topic==null)"badgeCountRule"else "badgeTopicRule"),fontSize=13.sp,color=Muted)
       BadgeMeter(badge,t)
       val topic=badge.topic
       TextButton(onClick={if(topic!=null)vm.openBadgeTopic(topic)else vm.navigate(Route.WORDBOOK)},enabled=!s.saving && badge.target>0,modifier=Modifier.testTag("badge-action-${badge.id}")){Text(t(if(topic==null)"browse"else "lessons")+" ↗")}
      }
     }
    }
   }
   }
   item(key="bottom-space"){Spacer(Modifier.height(20.dp))}
  }
 }
}
@Composable internal fun BadgeCelebration(s:GeoriUiState,vm:GeoriViewModel){
 val c=s.catalog!!;val t={key:String->c.text(s.language,key)};val fresh=vm.badges().filter{it.earned && it.id in s.newBadgeIds}
 val visibility=remember(s.home?.store?.session?.id){MutableTransitionState(false)}.apply{targetState=fresh.isNotEmpty()}
 AnimatedVisibility(visibleState=visibility,enter=fadeIn()+expandVertically(),exit=fadeOut()){
  Column(Modifier.fillMaxWidth().background(Color(0xFFFFF5C6),RoundedCornerShape(8.dp)).border(1.dp,Ink,RoundedCornerShape(8.dp)).padding(16.dp).testTag("badge-celebration"),verticalArrangement=Arrangement.spacedBy(12.dp)){
   Text(t("badgeNew")+" · ${fresh.size}",fontWeight=FontWeight.Bold,fontSize=20.sp,modifier=Modifier.testTag("new-badge-count"))
   for(badge in fresh.sortedWith(compareBy<BadgeProgress>{it.topic!=null}.thenByDescending{it.target}).take(3))Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){BadgeEmblem(badge,48.dp);Text(t(badge.titleKey),fontWeight=FontWeight.Bold,modifier=Modifier.testTag("new-badge-${badge.id}"))}
   TextButton(onClick={vm.navigate(Route.BADGES)},modifier=Modifier.testTag("result-open-badges")){Text(t("badges")+" ↗")}
  }
 }
}
