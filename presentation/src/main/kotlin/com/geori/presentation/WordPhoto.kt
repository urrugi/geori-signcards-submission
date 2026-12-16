package com.geori.presentation
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.geori.domain.*
import kotlinx.coroutines.*
@Composable fun WordPhoto(word:WordDefinition,vm:GeoriViewModel,modifier:Modifier=Modifier,thumbnail:Boolean=false,showTargetFrame:Boolean=false,cover:Boolean=false) {
 var attempt by remember(word.id,thumbnail){mutableIntStateOf(0)}
 var failed by remember(word.id,thumbnail,attempt){mutableStateOf(false)}
 var image by remember(word.id,thumbnail,attempt){mutableStateOf<ImageBitmap?>(null)}
 LaunchedEffect(word.id,thumbnail,attempt) {
  try { val bytes=vm.image(word.id,thumbnail);image=withContext(Dispatchers.Default){BitmapFactory.decodeByteArray(bytes,0,bytes.size)?.asImageBitmap() ?: throw java.io.IOException("Invalid image")} }
  catch(e:CancellationException){throw e}catch(_:Exception){failed=true;image=null}
 }
 Box(modifier.background(Color.White).clip(RoundedCornerShape(8.dp)).border(1.dp,Ink,RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center) {
  if(failed)Column(Modifier.testTag("photo-error"),horizontalAlignment=Alignment.CenterHorizontally) {
   Text(stringResource(R.string.photo_error));TextButton(onClick={attempt++},modifier=Modifier.testTag("photo-retry")){Text(stringResource(R.string.retry_label))}
  }else image?.let { bitmap ->
   // Target coordinates are based on Fit. Decorative covers must never change that mapping.
   Image(bitmap,word.korean,Modifier.fillMaxSize(),contentScale=if(cover && !showTargetFrame)ContentScale.Crop else ContentScale.Fit)
   if(showTargetFrame)Canvas(Modifier.matchParentSize()) {
    val fit=minOf(size.width/bitmap.width,size.height/bitmap.height)
    val width=bitmap.width*fit;val height=bitmap.height*fit
    drawRect(Yellow,Offset((size.width-width)/2+width*.17f,(size.height-height)/2+height*.25f),Size(width*.66f,height*.35f),style=Stroke(3.dp.toPx()))
   }
  } ?: CircularProgressIndicator(Modifier.size(24.dp))
 }
}
