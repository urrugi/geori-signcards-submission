package com.geori.presentation
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.util.Locale

private val zoomSaver=listSaver<ZoomTransform,Float>(save={listOf(it.scale,it.x,it.y)},restore={ZoomTransform(it[0],it[1],it[2])})
@Composable internal fun PhotoScreen(s:GeoriUiState,vm:GeoriViewModel) {
    val c=s.catalog!!;val id=vm.photoWord() ?: return;val word=c.word(id)
    var zoom by rememberSaveable(id.value,stateSaver=zoomSaver){mutableStateOf(ZoomTransform())}
    var size by remember{mutableStateOf(IntSize.Zero)}
    val zoomIn=stringResource(R.string.zoom_in);val zoomOut=stringResource(R.string.zoom_out)
    LaunchedEffect(size) { if(size.width>0 && size.height>0)zoom=ZoomPolicy.change(zoom,1f,0f,0f,0f,0f,size.width.toFloat(),size.height.toFloat()) }
    fun change(factor:Float){zoom=ZoomPolicy.change(zoom,factor,0f,0f,0f,0f,size.width.toFloat(),size.height.toFloat())}
    Column(Modifier.fillMaxSize().padding(20.dp).testTag("screen-photo"),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        TextButton(onClick=vm::back,modifier=Modifier.testTag("photo-close")){Text(c.text(s.language,"back"))}
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().background(Ink).onSizeChanged{size=it}.testTag("zoom-viewport")
            .pointerInput(id){detectTransformGestures { centroid,pan,factor,_ -> zoom=ZoomPolicy.change(zoom,factor,pan.x,pan.y,centroid.x-size.width/2,centroid.y-size.height/2,size.width.toFloat(),size.height.toFloat()) }}
            .pointerInput(id){detectTapGestures(onDoubleTap={zoom=ZoomPolicy.doubleTap(zoom)})}) {
            WordPhoto(word,vm,Modifier.fillMaxSize().graphicsLayer{scaleX=zoom.scale;scaleY=zoom.scale;translationX=zoom.x;translationY=zoom.y})
        }
        Text(word.korean+"  "+word.romanization,fontSize=23.sp,fontWeight=FontWeight.Bold)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={change(.5f/zoom.scale+1f)},enabled=zoom.scale<3f,modifier=Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp).testTag("zoom-in").semantics { contentDescription=zoomIn }){Text("+",fontSize=24.sp)}
            Text(String.format(Locale.forLanguageTag(s.language.tag),"%.1f×",zoom.scale),modifier=Modifier.testTag("zoom-scale"))
            IconButton(onClick={change((zoom.scale-.5f).coerceAtLeast(1f)/zoom.scale)},enabled=zoom.scale>1f,modifier=Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp).testTag("zoom-out").semantics { contentDescription=zoomOut }){Text("−",fontSize=24.sp)}
            TextButton(onClick={zoom=ZoomTransform()},modifier=Modifier.heightIn(min=48.dp).testTag("zoom-reset")){Text(stringResource(R.string.zoom_reset))}
        }
    }
}
