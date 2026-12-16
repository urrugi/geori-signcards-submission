package com.geori.presentation
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
val Blue=Color(0xFF1738C5);val Ink=Color(0xFF0C193A);val Paper=Color(0xFFFAF8EF);val Yellow=Color(0xFFFFD32B);val Muted=Color(0xFF5B6472)
@Composable fun GeoriTheme(content:@Composable ()->Unit){MaterialTheme(colorScheme=lightColorScheme(primary=Blue,onPrimary=Color.White,secondary=Blue,onSecondary=Color.White,secondaryContainer=Yellow,onSecondaryContainer=Ink,background=Paper,surface=Paper,onSurface=Ink,outline=Color(0xFFDBDEDF),outlineVariant=Color(0xFFDBDEDF)),typography=Typography(),content=content)}
@Composable fun PrimaryButton(label:String,onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true) {
 Button(onClick=onClick,enabled=enabled,modifier=modifier.heightIn(min=52.dp),shape=RoundedCornerShape(12.dp)){Text(label,fontWeight=FontWeight.Bold)}
}
