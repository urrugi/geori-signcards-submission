package com.geori.presentation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable fun StudyHeader(title:String,close:String,undo:String,busy:Boolean,canUndo:Boolean,onClose:()->Unit,onUndo:()->Unit){
 Row(Modifier.fillMaxWidth().background(Blue).padding(horizontal=12.dp,vertical=4.dp).heightIn(min=56.dp).testTag("study-header"),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
  TextButton(colors=ButtonDefaults.textButtonColors(contentColor=Color.White),onClick=onClose,enabled=!busy,modifier=Modifier.testTag("study-close")){Text(close)}
  Text(title,Modifier.weight(1f).padding(horizontal=8.dp),color=Color.White,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
  TextButton(colors=ButtonDefaults.textButtonColors(contentColor=Color.White,disabledContentColor=Color.White.copy(alpha=.5f)),onClick=onUndo,enabled=canUndo && !busy,modifier=Modifier.testTag("study-undo")){Text(undo)}
 }
}
