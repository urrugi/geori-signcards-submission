package com.geori.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

/** Fixed-size drawings remain legible inside 48dp icon buttons at large text sizes. */
@Composable internal fun InfoMark(color:Color=Blue){
 Canvas(Modifier.size(24.dp)){
  val stroke=2.dp.toPx();drawCircle(color,radius=size.minDimension/2-stroke,style=Stroke(stroke))
  drawCircle(color,radius=1.4.dp.toPx(),center=Offset(size.width*.5f,size.height*.3f))
  drawLine(color,Offset(size.width*.5f,size.height*.45f),Offset(size.width*.5f,size.height*.75f),strokeWidth=stroke)
 }
}
@Composable internal fun BoltMark(modifier:Modifier=Modifier){
 Canvas(modifier.size(24.dp,28.dp)){
  val p=Path().apply{moveTo(size.width*.6f,0f);lineTo(size.width*.12f,size.height*.57f);lineTo(size.width*.45f,size.height*.57f);lineTo(size.width*.32f,size.height);lineTo(size.width*.9f,size.height*.38f);lineTo(size.width*.57f,size.height*.38f);close()}
  drawPath(p,Yellow)
 }
}
@Composable internal fun AccountMark(color:Color=Blue){
 Canvas(Modifier.size(24.dp)){
  val stroke=2.dp.toPx()
  drawCircle(color,radius=size.width*.17f,center=Offset(size.width*.5f,size.height*.29f),style=Stroke(stroke))
  drawArc(color,180f,180f,false,Offset(size.width*.15f,size.height*.58f),Size(size.width*.7f,size.height*.6f),style=Stroke(stroke))
 }
}

/** Disclosure state belongs to a screen/word, never to the study record. */
@Composable internal fun DetailDisclosure(title:String,tag:String,stateKey:Any,content:@Composable ColumnScope.()->Unit){
 key(stateKey,tag){
 var expanded by rememberSaveable(stateKey){mutableStateOf(false)}
 val description=stringResource(if(expanded)R.string.details_expanded else R.string.details_collapsed)
 Surface(color=Color.White,shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth()){
  Column {
   TextButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("$tag-toggle").semantics{stateDescription=description}){
    Text(title,Modifier.weight(1f),color=Ink,fontWeight=FontWeight.Bold)
    Text(if(expanded)"−" else "+",color=Blue,fontSize=22.sp)
   }
   if(expanded)Column(Modifier.padding(start=16.dp,end=16.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
  }
 }
 }
}

@Composable internal fun StreetBar(title:String,back:String,onBack:()->Unit,info:String?=null,onInfo:(()->Unit)?=null,busy:Boolean=false){
 Row(Modifier.fillMaxWidth().background(Blue).padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
  TextButton(onClick=onBack,enabled=!busy,colors=ButtonDefaults.textButtonColors(contentColor=Color.White),modifier=Modifier.testTag("lessons-back")){Text(back)}
  Text(title,Modifier.weight(1f).padding(horizontal=8.dp),color=Color.White,fontSize=23.sp,fontWeight=FontWeight.ExtraBold)
  if(info!=null && onInfo!=null)IconButton(onClick=onInfo,modifier=Modifier.testTag("screen-info").semantics{contentDescription=info}){InfoMark(Yellow)}
 }
}

internal fun Modifier.androidxSemantics(label:String)=semantics{contentDescription=label}
@Composable internal fun UiMark(kind:String,color:Color=Ink,modifier:Modifier=Modifier.size(24.dp)){
 Canvas(modifier){
  val unit=size.minDimension/24;val stroke=2*unit
  fun line(x:Float,y:Float,x2:Float,y2:Float)=drawLine(color,Offset(x*unit,y*unit),Offset(x2*unit,y2*unit),stroke)
  fun rect(x:Float,y:Float,w:Float,h:Float)=drawRect(color,Offset(x*unit,y*unit),Size(w*unit,h*unit),style=Stroke(stroke))
  when(kind){
   "food"->{line(5f,2f,5f,22f);line(2f,2f,2f,9f);line(8f,2f,8f,9f);line(2f,9f,8f,9f);line(18f,2f,18f,22f);line(14f,2f,14f,12f);line(14f,12f,18f,12f)}
   "transport"->{rect(5f,2f,14f,17f);line(5f,10f,19f,10f);line(8f,19f,5f,23f);line(16f,19f,19f,23f);drawCircle(color,unit,Offset(9*unit,15*unit));drawCircle(color,unit,Offset(15*unit,15*unit))}
   "shopping"->{rect(4f,7f,16f,15f);drawArc(color,180f,180f,false,Offset(8*unit,unit),Size(8*unit,12*unit),style=Stroke(stroke))}
   "stay"->{line(3f,3f,3f,22f);rect(3f,11f,18f,7f);line(21f,18f,21f,22f);rect(5f,7f,5f,4f)}
   "tourism"->{line(3f,14f,20f,5f);line(12f,9f,8f,3f);line(12f,9f,15f,19f);line(3f,14f,5f,20f)}
   "safety"->{val p=Path().apply{moveTo(12*unit,2*unit);lineTo(20*unit,5*unit);lineTo(19*unit,15*unit);lineTo(12*unit,22*unit);lineTo(5*unit,15*unit);lineTo(4*unit,5*unit);close()};drawPath(p,color,style=Stroke(stroke))}
   "book"->{rect(2f,4f,20f,16f);line(12f,4f,12f,22f)}
   "chevron"->{line(9f,5f,16f,12f);line(16f,12f,9f,19f)}
   "check"->{line(4f,12f,9f,18f);line(9f,18f,21f,5f)}
   "repeat"->{drawArc(color,20f,300f,false,Offset(3*unit,3*unit),Size(18*unit,18*unit),style=Stroke(stroke));line(21f,2f,21f,9f);line(21f,9f,14f,9f)}
   "settings"->{drawCircle(color,9*unit,style=Stroke(stroke));drawCircle(color,3*unit,style=Stroke(stroke))}
   else->{rect(5f,3f,14f,18f);line(8f,7f,16f,7f);line(8f,11f,16f,11f);line(8f,15f,16f,15f)}
  }
 }
}
